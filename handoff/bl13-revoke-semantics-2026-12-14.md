# BL-13 — W20 revoke semantics: logical delete, not physical restoration

2026-12-14 · `KeelBase-Vue-Pro` @ `acb4db586c` · read-only note · no product change · not committed

**One-line rule.** A W20 revoke writes `deleted = 1`; it does not remove the row. Outward, say
“已撤销 / revoked”, never “已恢复 / restored” and never “已删除 / deleted” (which reads as physical
erasure). Technical text may say “logical delete (`deleted = 1`); the physical row is retained”.

Scope: the Java host in this repository (yudao + MyBatis-Plus). The NestJS runtime has its own revoke
contract (`docs/revoke-contract.spec.md` in `D:/Rain6fish/KeelBase`); its `deleted_at` and
admin-trash restore statements do **not** apply to this host.

---

## 1. What a revoke actually writes

The endpoint is `DELETE /ai/tool-effects/{id}` (`keelbase-ui/host-overlay/src/keelbase/governanceApi.ts:549`).
For a `local_compensate` effect the runtime calls the host’s compensator; the compensator calls the
module’s own delete service; that service calls `mapper.deleteById(...)`. MyBatis-Plus turns that into
an `UPDATE ... SET deleted = 1 WHERE id = ? AND deleted = 0`, because the base entity carries
`@TableLogic` and the host configures the 0/1 values.

| Fact | Code location |
|---|---|
| `deleted` is a logical-delete flag | `yudao-framework/yudao-spring-boot-starter-mybatis/src/main/java/cn/iocoder/yudao/framework/mybatis/core/dataobject/BaseDO.java:53-54` |
| deleted value is `1`, live value is `0` | `yudao-server/src/main/resources/application.yaml:65-66` |
| `products` delete goes through `deleteById` | `yudao-server/src/main/java/cn/iocoder/yudao/module/products/service/products/ProductsServiceImpl.java:55-59` |
| `products.deleted` column, default `0` | `sql/keelbase-products.sql:22` |
| `crm_customer` delete goes through `deleteById` | `yudao-module-crm/src/main/java/cn/iocoder/yudao/module/crm/service/customer/CrmCustomerServiceImpl.java:190-200` |
| `crm_customer.deleted` column, default `0` | `sql/keelbase-crm.sql:62` |
| `products` compensator calls `deleteProducts` | `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoLocalCompensators.java:131-138` |
| `crm_customer` compensator calls `deleteCustomer` | `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoLocalCompensators.java:105-113` |
| only a create is compensated; an update is refused | `YudaoLocalCompensators.java:91-93, 191-194` |
| the delete itself is a governed call | `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/generated/ProductsGovernance.java:98-100` |

W20 read this on a real stack (E3, 2026-12-09): after `DELETE /ai/tool-effects/2`, the `products` row
went `deleted=0 → 1`; the business face went `1 → 0`; the physical row stayed. See
`handoff/w20-negative-verify-2026-12-08.md:100-110` and `handoff/w20-merge-ready-2026-12-09.md:108-111`.

What a revoke does **not** do:

- It does not issue a physical `DELETE`; the row and its columns remain in the table.
- It does not restore the “before” state of an update. The runtime records no before-snapshot for the
  host’s update tools, so an update revoke is refused rather than guessed
  (`YudaoLocalCompensators.java:23-27, 191-194`).
- It does not reverse every secondary effect. `CrmCustomerServiceImpl.deleteCustomer` also deletes the
  customer’s data-permission rows (`CrmCustomerServiceImpl.java:199-200`); flipping the customer row
  back would not bring those rows back.

## 2. Retention and recoverability

There is **no product-level TTL and no automatic purge** for `products` / `crm_customer` soft-deleted
rows. The host config only sets the logical-delete values; no scheduled job references those tables.
The only recycle-bin retention **job** in this repository is the PMS knowledge-base recycle bin:

- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/job/kb/PmsKnowledgeRecycleCleanJob.java:21`
  sets `RETAIN_DAYS = 30`, and the seeded `pmsKnowledgeRecycleCleanJob` runs nightly and **physically
  purges** expired recycle records (`PmsKnowledgeRecycleServiceImpl.deleteExpiredRecycleRecords`).
- That job is scoped to PMS knowledge objects. It does not touch `products` or `crm_customer`.

Therefore, for a W20 revoke target, the retention period is the **physical lifetime of the row**,
determined by the deployment’s database operations and backup policy — not by a product setting.
`deploy/customer-env/README.md:99` documents a whole-database `pg_dump`; a backup is disaster
recovery, not a per-record restore path.

Recoverability, stated precisely:

- **Product level:** no restore API or UI exists for `products` / `crm_customer` revoked rows. The
  mappers filter `deleted = 1` out, so normal application flows cannot see the row, let alone restore it.
- **Operator level:** because the physical row remains, a DBA can `UPDATE ... SET deleted = 0`, and a
  backup can restore the database. Neither is a product capability; neither restores deleted permission
  rows or other derived effects; and neither is covered by the revoke contract.
- **External systems:** KeelBase has no restore path; the target system owns both the outcome and any
  restore.

So write “业务上不提供恢复入口 / no product restore path”, not an absolute “不可恢复 / unrecoverable”,
unless the deployment itself physically erases the row.

## 3. How the ledger and audit rows read after a revoke

| Row / surface | Before | After a successful local revoke | Note |
|---|---|---|---|
| `side_effects` | `revoke_status=executed` | `revoke_status=revoked` | The ledger row is **updated, never deleted**; snapshots remain. |
| `ai_audit_logs` | the execution’s rows | exactly one new `effect_revoke` row with outcome `revoked` | The chain verifies afterwards; a revoke is not “delete an audit row”. |
| business row | `deleted=0` | `deleted=1` | The physical row remains; the business face hides it. |
| `write_claims` | `settled` | `settled` | W20 read this before and after; revoke does not rewrite the claim. |
| target read | `targetExists=true` | `targetExists=false`, `targetSoftDeleted=false` | See the host probe note below. |
| business list | visible | not visible | `@TableLogic` adds `deleted=0` to reads. |

The host probe is `YudaoEffectTargetExistence.java:192-194`: a mapper cannot see a soft-deleted row
either, so the advice reports “not there” and forces `targetSoftDeleted=false`. In other words, this
host cannot distinguish “physically gone” from “logically deleted” at read time; both read as gone.
The console’s `stateText` therefore shows “已不在 / no longer there”
(`ActionCenterPage.vue:578-582`), not “已删除（回收站可恢复）”.

A failed revoke reads differently: the target stays visible; the ledger is marked `revoke_failed`
(`SideEffectService.recordFailedAttempt` / `RevocationTransactions.markFailed`), and the runtime may
append an `effect_revoke` row with outcome `failed`. It must never write outcome `revoked` for an
attempt that did not land. W20’s refusal branch deliberately reports `UNMET`, never a pass
(`scripts/run-negative-business-state-scenarios.mjs:412-421`).

## 4. Outward wording boundaries

### 4.1 Allowed / forbidden

| Situation | Internal truth | Say | Do not say |
|---|---|---|---|
| Local revoke landed | `deleted=1`; ledger `revoked`; audit `effect_revoke` | 已撤销 / 撤销完成 / 已从业务面移除 · revoked / removed from the business face | 已恢复 / 业务已恢复 / 数据已恢复 / 已还原 / 恢复原状 / 已删除 / 彻底删除 / 物理删除 / 可恢复 · restored / business restored / data restored / restored to its previous state / deleted / physically deleted / permanently deleted / recoverable from the recycle bin |
| Local revoke refused | ledger `revoke_failed`; target still visible | 撤销未完成 / 撤销被拒（并给出原因） · revoke not completed / refused, with the reason | 已撤销 / 已恢复 · revoked / restored |
| External compensation requested | `revoke_status=compensating`; outcome on the target | 补偿已请求，结果以目标系统回执或状态核对为准 · compensation requested; the target system settles it | 已撤销 / 已恢复 / 跨系统回滚 · revoked / restored / one-click rollback |
| External compensation failed / unknown | no local verdict | 补偿失败 / 结果未知 · compensation failed / outcome unknown | 已撤销 / 已恢复 · revoked / restored |
| `none` class | no revoke path by design | 该工具不提供撤销 · this tool declares no revoke path | 可撤销 / 可恢复 · revocable / recoverable |

Technical audiences are allowed the precise sentence “逻辑删除（`deleted=1`），物理行保留 / logical
delete (`deleted = 1`); the physical row is retained”. The ban on “已删除 / deleted” applies to the
**revoke result**, not to genuinely hard-deleting flows elsewhere (for example the AI1 knowledge-base
delete confirmations, which say `且不可恢复`).

### 4.2 The four states (P1-14 boundary #2)

Keep these apart; never collapse them into “restored”:

1. **撤销已完成 / revoke completed** — local soft delete: off the business face, row retained.
2. **补偿已请求 / compensation requested** — external: the request was accepted; the target decides.
3. **补偿失败 / compensation failed**.
4. **结果未知 / outcome unknown**.

In this host no tool currently declares `governed_external`; tools declare `none` (for example
`BpmProcessInstanceTools.java:237-238`) or default to `local_compensate`. The UI still carries the
external label, and the four-state discipline applies the day such a tool is onboarded.

### 4.3 P1-14’s three boundaries, applied to revoke

P1-14’s authoritative text is `D:/Rain6fish/KeelBase/docs/manual/product-language.md:36-38` and
`D:/Rain6fish/KeelBase/docs/manual/product-language-en.md:38-40`:

1. **Log integrity is not behavioural completeness.** `audit/verify` answering `valid=true` only says
   the records **it covers** satisfy the chain rules. It does not cover unrecorded events, collection
   failures, bypass execution, or missing external-system logs. Say “审计链通过（覆盖 N 行）”, not
   “因此所有动作都被记下了”, and never use the green chain as proof that the business was restored.
2. **A successful revoke request is not a restored business.** Use the four states above. For a local
   revoke, “completed” means the soft delete landed; it does **not** mean the business state was put
   back. Even the stored row is not the business state: concurrent changes are not reversed, and
   secondary rows (CRM permissions) are not restored.
3. **A self-generated report is not independent audit proof.** The `effect_revoke` row and
   `audit/verify` output are produced by the same runtime and host that performed the revoke. Say it
   supports independent verification, and give the signing key, trusted timestamp, storage boundary,
   and the risks it does not cover. Do not call the console’s green check “independent proof that the
   revoke restored the business”.

### 4.4 Executable check for reviewers

For outward text, a match on the left is a **candidate**, not an automatic failure; read the context
and apply the table in 4.1.

```
rg -n "业务已恢复|业务恢复|数据已恢复|已还原|恢复原状|已删除|彻底删除|物理删除|可恢复|跨系统回滚|撤销成功.{0,4}恢复" README*.md CHANGELOG.md keelbase-docs keelbase-ui
rg -n -i "business (has been )?restored|data restored|restored to|physically deleted|permanently deleted|recoverable from the recycle bin|one-click rollback|all .* reversible|undone" README*.md CHANGELOG.md keelbase-docs keelbase-ui
```

## 5. Existing outward materials: the “restored” wording list

**Literal result:** no occurrence of `业务已恢复`, `业务恢复`, `数据已恢复`, `已还原`, `恢复原状`,
`撤销成功 = 恢复`, `business restored`, or `data restored` in repository-tracked outward text
(README, CHANGELOG, `keelbase-docs/`, `keelbase-ui/`, `handoff/`). The following are the nearest
matches; they are the ones to clean before any of them is reused outward.

| # | Location | Current text | Status | Why / suggested replacement |
|---|---|---|---|---|
| 1 | `keelbase-ui/host-patches/0002-governance-ui.patch:223` | `stateDeleted: 'deleted (recoverable from the recycle bin)'` | **Must fix** (product UI) | Promises a recycle-bin restore. This host has no restore endpoint for revoke targets; the probe also forces `targetSoftDeleted=false`. Use “not on the business face; cause not recorded” or drop the key in favour of `stateGone`. |
| 2 | `keelbase-ui/host-patches/0002-governance-ui.patch:1457` | `stateDeleted: '已删除（回收站可恢复）'` | **Must fix** (product UI) | Same false promise in Chinese; also uses the forbidden “已删除”. Use “已不在业务面（原因未记录）” or `已不在`. |
| 3 | `keelbase-ui/host-patches/0002-governance-ui.patch:696` | `revoked: 'That write has been undone'` | **Must fix** (product UI) | “Undone” reads as restoration; the Chinese counterpart at `:1923` correctly says `那次写入已被撤销`. Use “That write has been revoked”. |
| 4 | `keelbase-ui/host-patches/0002-governance-ui.patch:183` | `'governed-external': 'Reversible via the external system'` | **Must fix** (product UI) | KeelBase only requests compensation; the target decides. Use “Compensation requested from the external system”. |
| 5 | `keelbase-ui/host-patches/0002-governance-ui.patch:176, 179` | “How far this write can be undone … by the external system” | **Must fix** (product UI) | Same overbroad “undone” for external writes. Use “which revoke path this write declares: none / local compensation / external compensation request / transaction”. |
| 6 | `keelbase-ui/host-patches/0002-governance-ui.patch:1410, 1413` | “这次写入能撤到什么程度 … 由外部系统撤” | Thin (product UI) | Less strong than the English, but still implies the external system completes the undo. Use “声明了哪种撤销路径：无 / 本地补偿 / 外部补偿请求 / 随事务”. |
| 7 | `handoff/w20-negative-verify-2026-12-08.md:109-110` | “恢复是逻辑删除层面的恢复” | Internal record; correct wording | Equates revoke with “恢复”. Change to “撤销写入的是 `deleted=1`；物理行仍在，不是物理恢复”. |
| 8 | `handoff/w20-merge-ready-2026-12-09.md:164` | “撤销口径：恢复按逻辑删除验证” | Internal record; correct wording | Same. Change “恢复” to “撤销”. |
| 9 | `scripts/run-negative-business-state-scenarios.mjs:395-396` | “「恢复」指那一行不再出现在业务面” | Internal gate comment; correct wording | This is the source of the drift. Change to “「撤销」指该行不再出现在业务面”. |

Correct usages to keep:

- `handoff/w20-negative-verify-2026-12-08.md:103-107` — `deleted=0 → 1`, physical row retained.
- `handoff/w20-merge-ready-2026-12-09.md:168-170` — “物理行消失未验证”.
- `scripts/run-negative-business-state-scenarios.mjs:413` — “不能声称已恢复” (negative usage).
- `keelbase-docs/KEELBASE-DEV.zh-CN.md:189` — the host’s logical-delete values are `0/1`.
- `keelbase-docs/KEELBASE-MODULE-ONBOARDING.zh-CN.md:42` — “这个模块的写可以被撤销” is scoped to
  modules that ship a compensator; acceptable.
- `keelbase-ui/host-overlay/src/views/keelbase/assistant/AssistantPanel.vue:171` — “可撤销” means
  revocable, not restorable; only an i18n gap.

Outside this checkout, published pages, articles, slides, released video and social posts were not
scanned; see §7.

## 6. Stop condition and files that would change

No product semantics are changed here. If the product wants a **physical delete**, a **trash/restore**
feature, or a **per-record retention period** for revoke targets, that is a semantic and schema/UX
change: stop at this note and open a separate decision. This note does not propose it.

If the wording fixes above are approved later, the files to change are (listed only; none was touched):

- `keelbase-ui/host-patches/0002-governance-ui.patch` (entries 1-6).
- `scripts/n5-acceptance-reading.mjs:208` — this harness expects the old
  `已删除（回收站可恢复）` label and would need to move with it.
- `handoff/w20-negative-verify-2026-12-08.md:109-110` and
  `handoff/w20-merge-ready-2026-12-09.md:164` (internal records).
- `scripts/run-negative-business-state-scenarios.mjs:395-396` (comment only).

## 7. Not verified

- No new stack was run for this note. W20 remains **E3** (author-run, same machine); there is no E4
  second-person reproduction.
- W20 exercised the `products` path. The `crm_customer` path, including the permission-row side effect,
  was read from code, not re-run.
- The UI patch was read, not built or rendered; no browser check was made of the labels.
- Outward materials outside this checkout (published site, articles, slides, released video, social
  posts) were not scanned.
- Full bilingual parity of every outward document was not re-audited; only revoke wording was.
- A sibling page at `D:/Rain6fish/handoff/bl13-revoke-semantics-1214.md` covers the NestJS runtime
  (`D:/Rain6fish/KeelBase`). Its `deleted_at` and “restore from the admin trash” statements do not
  apply to this Java host, which has no trash/restore for these types.

---

# BL-13 —— W20 撤销语义：逻辑删除，不是物理恢复

2026-12-14 · `KeelBase-Vue-Pro` @ `acb4db586c` · 只读说明 · 未改产品语义 · 未提交

**一句话口径。** W20 的撤销写的是 `deleted = 1`，不会删掉那一行。对外说「已撤销 / revoked」，
不说「已恢复 / restored」，也不说「已删除 / deleted」（后者会被读成物理抹除）。技术文本可以写
「逻辑删除（`deleted = 1`）；物理行仍在」。

范围：本仓的 Java 宿主（yudao + MyBatis-Plus）。NestJS 运行时另有一套撤销契约
（`D:/Rain6fish/KeelBase/docs/revoke-contract.spec.md`）；它的 `deleted_at` 与管理端回收站恢复**不**适用于本宿主。

---

## 1. 撤销到底写了什么

端点是 `DELETE /ai/tool-effects/{id}`（`keelbase-ui/host-overlay/src/keelbase/governanceApi.ts:549`）。
对 `local_compensate` 档，运行时调用宿主的补偿器；补偿器调用模块自己的删除服务；删除服务调用
`mapper.deleteById(...)`。由于基础实体带 `@TableLogic`、宿主又把取值配成 0/1，MyBatis-Plus 把它翻成
`UPDATE ... SET deleted = 1 WHERE id = ? AND deleted = 0`。

| 事实 | 代码位置 |
|---|---|
| `deleted` 是逻辑删除标志 | `yudao-framework/yudao-spring-boot-starter-mybatis/src/main/java/cn/iocoder/yudao/framework/mybatis/core/dataobject/BaseDO.java:53-54` |
| 删除值是 `1`、存活值是 `0` | `yudao-server/src/main/resources/application.yaml:65-66` |
| `products` 删除走 `deleteById` | `yudao-server/src/main/java/cn/iocoder/yudao/module/products/service/products/ProductsServiceImpl.java:55-59` |
| `products.deleted` 列，默认 `0` | `sql/keelbase-products.sql:22` |
| `crm_customer` 删除走 `deleteById` | `yudao-module-crm/src/main/java/cn/iocoder/yudao/module/crm/service/customer/CrmCustomerServiceImpl.java:190-200` |
| `crm_customer.deleted` 列，默认 `0` | `sql/keelbase-crm.sql:62` |
| `products` 补偿器调用 `deleteProducts` | `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoLocalCompensators.java:131-138` |
| `crm_customer` 补偿器调用 `deleteCustomer` | `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoLocalCompensators.java:105-113` |
| 只补偿「建」，更新被拒 | `YudaoLocalCompensators.java:91-93, 191-194` |
| 删除本身也受治理 | `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/generated/ProductsGovernance.java:98-100` |

W20 在真栈上读到（E3，2026-12-09）：`DELETE /ai/tool-effects/2` 之后，`products` 行的
`deleted=0 → 1`；业务面 `1 → 0`；物理行仍在。见 `handoff/w20-negative-verify-2026-12-08.md:100-110`
与 `handoff/w20-merge-ready-2026-12-09.md:108-111`。

撤销**不**做这些：

- 不发物理 `DELETE`；行和它的列都留在表里。
- 不恢复更新的「之前」状态。运行时对宿主的更新工具不记 before 快照，故更新的撤销是**被拒**，
  不是猜着补偿（`YudaoLocalCompensators.java:23-27, 191-194`）。
- 不反向消除每一处次级效果。`CrmCustomerServiceImpl.deleteCustomer` 还会删掉该客户的数据权限行
  （`CrmCustomerServiceImpl.java:199-200`）；把客户行翻回去并不会把权限行带回来。

## 2. 留存期与可恢复性

`products` / `crm_customer` 的软删行**没有产品级 TTL，也没有自动物理清除**。宿主配置只设了逻辑删除
取值；没有任何定时任务引用这两张表。本仓唯一带到期清理的回收站**作业**是 PMS 知识库：

- `yudao-module-pms/src/main/java/cn/iocoder/yudao/module/pms/job/kb/PmsKnowledgeRecycleCleanJob.java:21`
  设 `RETAIN_DAYS = 30`，种子作业 `pmsKnowledgeRecycleCleanJob` 每晚运行，到期后**物理清理**
  （`PmsKnowledgeRecycleServiceImpl.deleteExpiredRecycleRecords`）。
- 该作业只作用于 PMS 知识对象，不碰 `products` / `crm_customer`。

因此，对 W20 的撤销目标，留存期就是**那一行的物理寿命**，由部署方的数据库运维与备份策略决定，
不是某个产品配置。`deploy/customer-env/README.md:99` 只写了整库 `pg_dump`；备份是灾难恢复入口，
不是单条记录的恢复路径。

可恢复性，精确地说：

- **产品层：** `products` / `crm_customer` 的撤销行没有恢复 API 或界面。mapper 会把 `deleted = 1`
  滤掉，正常应用流程连这一行都看不见，更谈不上恢复。
- **运维层：** 物理行还在，DBA 可以 `UPDATE ... SET deleted = 0`，备份也可以整库恢复。两者都不是
  产品能力；都不会带回被删的权限行或其它派生效果；也都不在撤销契约的承诺内。
- **外部系统：** KeelBase 没有恢复入口；终态与恢复都在目标系统。

所以写「业务上不提供恢复入口 / no product restore path」，而不是绝对的「不可恢复 / unrecoverable」，
除非部署方自己把行物理抹掉了。

## 3. 撤销后，账本行与审计行怎么读

| 行 / 读面 | 撤销前 | 本地撤销成功后 | 说明 |
|---|---|---|---|
| `side_effects` | `revoke_status=executed` | `revoke_status=revoked` | 账本行**只更新、从不删除**；快照字段仍在。 |
| `ai_audit_logs` | 该次执行的行 | 恰好新增一条 `effect_revoke`，结局 `revoked` | 之后审计链仍校验通过；撤销不是「删掉一行审计」。 |
| 业务行 | `deleted=0` | `deleted=1` | 物理行仍在；业务面看不见。 |
| `write_claims` | `settled` | `settled` | W20 前后都读到 `settled`；撤销不改写占位。 |
| 目标读数 | `targetExists=true` | `targetExists=false`、`targetSoftDeleted=false` | 见下面的探针说明。 |
| 业务列表 | 可见 | 不可见 | `@TableLogic` 在读上补 `deleted=0`。 |

宿主探针是 `YudaoEffectTargetExistence.java:192-194`：mapper 同样看不见软删行，故通知报「不在」并把
`targetSoftDeleted` 强制成 `false`。也就是说，本宿主在读数上分不清「物理没了」与「逻辑删了」——
两者都读成不在。控制台的 `stateText` 因此显示「已不在 / no longer there」
（`ActionCenterPage.vue:578-582`），而不是「已删除（回收站可恢复）」。

撤销失败读起来不同：目标仍可见；账本被标成 `revoke_failed`
（`SideEffectService.recordFailedAttempt` / `RevocationTransactions.markFailed`），运行时可能追加一条
结局为 `failed` 的 `effect_revoke` 行。它**绝不能**为一次没落成的尝试写 `revoked`。W20 的拒绝分支
刻意记 `UNMET`，绝不记通过（`scripts/run-negative-business-state-scenarios.mjs:412-421`）。

## 4. 对外措辞边界

### 4.1 可说 / 不可说

| 情形 | 内部事实 | 该说 | 不许说 |
|---|---|---|---|
| 本地撤销落成 | `deleted=1`；账本 `revoked`；审计 `effect_revoke` | 已撤销 / 撤销完成 / 已从业务面移除 · revoked / removed from the business face | 已恢复 / 业务已恢复 / 数据已恢复 / 已还原 / 恢复原状 / 已删除 / 彻底删除 / 物理删除 / 可恢复 · restored / business restored / data restored / restored to its previous state / deleted / physically deleted / permanently deleted / recoverable from the recycle bin |
| 本地撤销被拒 | 账本 `revoke_failed`；目标仍可见 | 撤销未完成 / 撤销被拒（并给出原因） · revoke not completed / refused, with the reason | 已撤销 / 已恢复 · revoked / restored |
| 外部补偿已请求 | `revoke_status=compensating`；终态在目标 | 补偿已请求，结果以目标系统回执或状态核对为准 · compensation requested; the target system settles it | 已撤销 / 已恢复 / 跨系统回滚 · revoked / restored / one-click rollback |
| 外部补偿失败 / 未知 | 本地不给终局 | 补偿失败 / 结果未知 · compensation failed / outcome unknown | 已撤销 / 已恢复 · revoked / restored |
| `none` 档 | 设计上无撤销路径 | 该工具不提供撤销 · this tool declares no revoke path | 可撤销 / 可恢复 · revocable / recoverable |

技术受众可以用精确句：「逻辑删除（`deleted=1`），物理行保留 / logical delete (`deleted = 1`); the
physical row is retained」。禁用「已删除 / deleted」这条只管**撤销结果**，不管别处真正硬删的流程
（例如 AI1 知识库的删除确认文案写「且不可恢复」）。

### 4.2 四种状态（P1-14 边界 #2）

分开说，绝不合并成「已恢复」：

1. **撤销已完成 / revoke completed** —— 本地软删：离开业务面，行仍保留。
2. **补偿已请求 / compensation requested** —— 外部：请求被接受；终态在目标系统。
3. **补偿失败 / compensation failed**。
4. **结果未知 / outcome unknown**。

本宿主目前没有工具声明 `governed_external`；工具要么声明 `none`（例如
`BpmProcessInstanceTools.java:237-238`），要么落到 `local_compensate`。界面仍带着外部档的文案，
四种状态的纪律在该档工具接入那天就生效。

### 4.3 P1-14 三条边界，逐条落到撤销上

P1-14 的权威文本是 `D:/Rain6fish/KeelBase/docs/manual/product-language.md:36-38` 与
`D:/Rain6fish/KeelBase/docs/manual/product-language-en.md:38-40`：

1. **日志完整性不等于行为完整性。** `audit/verify` 答 `valid=true`，只说明**它覆盖的**记录符合链规则；
   它不覆盖未记录的事件、采集失败、旁路执行、外部系统日志缺失。说「审计链通过（覆盖 N 行）」，
   不说「因此所有动作都被记下了」，更不拿这条绿链当作「业务已恢复」的证明。
2. **撤销请求成功不等于业务已恢复。** 用上面的四种状态。对本地撤销，「完成」指软删落成；它**不**表示
   业务状态被放回去了。连库里的那一行都不是业务状态：并发改动没有被反向消除，次级行（CRM 权限）
   也没有被恢复。
3. **系统自产报告不等于独立审计证明。** `effect_revoke` 行与 `audit/verify` 的输出，由执行撤销的同一套
   运行时与宿主产生。说它支持独立核验，并同时给出签名密钥、可信时间戳、存储边界，以及它不覆盖的风险。
   不要把控制台的绿勾称作「证明撤销已恢复业务的独立证据」。

### 4.4 复核用的可执行检索

对外文本命中左边是**候选**，不是自动判错；读上下文，按 4.1 的表判。

```
rg -n "业务已恢复|业务恢复|数据已恢复|已还原|恢复原状|已删除|彻底删除|物理删除|可恢复|跨系统回滚|撤销成功.{0,4}恢复" README*.md CHANGELOG.md keelbase-docs keelbase-ui
rg -n -i "business (has been )?restored|data restored|restored to|physically deleted|permanently deleted|recoverable from the recycle bin|one-click rollback|all .* reversible|undone" README*.md CHANGELOG.md keelbase-docs keelbase-ui
```

## 5. 现有对外材料：「已恢复」类措辞清单

**字面结果：** 仓内受跟踪的对外文本（README、CHANGELOG、`keelbase-docs/`、`keelbase-ui/`、`handoff/`）
里，没有出现 `业务已恢复`、`业务恢复`、`数据已恢复`、`已还原`、`恢复原状`、`撤销成功 = 恢复`、
`business restored`、`data restored`。下面是**最接近**的命中，是再对外使用前要清掉的那批。

| # | 位置 | 现有文字 | 状态 | 为什么 / 建议改法 |
|---|---|---|---|---|
| 1 | `keelbase-ui/host-patches/0002-governance-ui.patch:223` | `stateDeleted: 'deleted (recoverable from the recycle bin)'` | **必须改**（产品界面） | 承诺了回收站恢复。本宿主对撤销目标没有恢复入口；探针还会把 `targetSoftDeleted` 强制成 `false`。改成「不在业务面；原因未记录」，或删掉该键改用 `stateGone`。 |
| 2 | `keelbase-ui/host-patches/0002-governance-ui.patch:1457` | `stateDeleted: '已删除（回收站可恢复）'` | **必须改**（产品界面） | 同一个假承诺的中文侧；还用了禁用的「已删除」。改成「已不在业务面（原因未记录）」或 `已不在`。 |
| 3 | `keelbase-ui/host-patches/0002-governance-ui.patch:696` | `revoked: 'That write has been undone'` | **必须改**（产品界面） | 「undone」会被读成恢复；中文侧 `:1923` 已正确写作「那次写入已被撤销」。改成 “That write has been revoked”。 |
| 4 | `keelbase-ui/host-patches/0002-governance-ui.patch:183` | `'governed-external': 'Reversible via the external system'` | **必须改**（产品界面） | KeelBase 只发补偿请求，终态在目标系统。改成 “Compensation requested from the external system”。 |
| 5 | `keelbase-ui/host-patches/0002-governance-ui.patch:176, 179` | “How far this write can be undone … by the external system” | **必须改**（产品界面） | 对外部写同样用了过宽的 “undone”。改成「这次写声明了哪种撤销路径：无 / 本地补偿 / 外部补偿请求 / 随事务」。 |
| 6 | `keelbase-ui/host-patches/0002-governance-ui.patch:1410, 1413` | 「这次写入能撤到什么程度 … 由外部系统撤」 | 偏宽（产品界面） | 比英文轻，但仍暗示外部系统会完成撤销。改成「声明了哪种撤销路径：无 / 本地补偿 / 外部补偿请求 / 随事务」。 |
| 7 | `handoff/w20-negative-verify-2026-12-08.md:109-110` | 「恢复是逻辑删除层面的恢复」 | 内部记录；措辞要改 | 把撤销说成「恢复」。改成「撤销写入的是 `deleted=1`；物理行仍在，不是物理恢复」。 |
| 8 | `handoff/w20-merge-ready-2026-12-09.md:164` | 「撤销口径：恢复按逻辑删除验证」 | 内部记录；措辞要改 | 同上，把「恢复」改成「撤销」。 |
| 9 | `scripts/run-negative-business-state-scenarios.mjs:395-396` | 「「恢复」指那一行不再出现在业务面」 | 内部门禁注释；措辞要改 | 这正是漂移的源头。改成「「撤销」指该行不再出现在业务面」。 |

可以保留的正确用法：

- `handoff/w20-negative-verify-2026-12-08.md:103-107` —— `deleted=0 → 1`，物理行仍在。
- `handoff/w20-merge-ready-2026-12-09.md:168-170` —— 「物理行消失未验证」。
- `scripts/run-negative-business-state-scenarios.mjs:413` —— 「不能声称已恢复」（否定用法）。
- `keelbase-docs/KEELBASE-DEV.zh-CN.md:189` —— 宿主的逻辑删除取值是 `0/1`。
- `keelbase-docs/KEELBASE-MODULE-ONBOARDING.zh-CN.md:42` —— 「这个模块的写可以被撤销」有补偿器这个前提，
  可接受。
- `keelbase-ui/host-overlay/src/views/keelbase/assistant/AssistantPanel.vue:171` —— 「可撤销」指 revocable，
  不是 restorable；只是 i18n 缺口。

本检出之外的已发布页面、文章、幻灯片、已发布视频与社交平台未扫；见 §7。

## 6. 停止条件与将来要改的文件

本页不改产品语义。若产品要**物理删除**、要**回收站/恢复**功能、或要给撤销目标设**单条留存期**，
那是语义与 schema/交互的改动：停在这页，另立决定。本页不建议这么做。

若上面这些措辞修复将来获批，要动的文件如下（只列，未碰）：

- `keelbase-ui/host-patches/0002-governance-ui.patch`（第 1-6 条）。
- `scripts/n5-acceptance-reading.mjs:208` —— 这个验收脚本仍期待旧文案 `已删除（回收站可恢复）`，要跟着改。
- `handoff/w20-negative-verify-2026-12-08.md:109-110` 与
  `handoff/w20-merge-ready-2026-12-09.md:164`（内部记录）。
- `scripts/run-negative-business-state-scenarios.mjs:395-396`（仅注释）。

## 7. 未核项

- 本页没有新起栈。W20 仍是 **E3**（作者自跑、同机）；没有 E4 第二人复现。
- W20 跑的是 `products` 路径。`crm_customer` 路径（含权限行这个次级效果）是读代码得出的，未重跑。
- UI patch 只读、未构建、未渲染；没有在浏览器里核过这些文案。
- 本检出之外的对外材料（已发布站点、文章、幻灯片、已发布视频、社交平台）未扫描。
- 全部对外文档的中英逐篇对等未重审；只审撤销措辞。
- 仓外另有一页 `D:/Rain6fish/handoff/bl13-revoke-semantics-1214.md`，写的是 NestJS 运行时
  （`D:/Rain6fish/KeelBase`）。它的 `deleted_at` 与「从管理端回收站恢复」不适用于本 Java 宿主——
  本宿主对这些类型没有回收站/恢复入口。
