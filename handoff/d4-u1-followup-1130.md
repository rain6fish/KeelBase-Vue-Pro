# D4 — U-1 usability follow-up, 2026-11-30 / D4 —— U-1 可用性后续（2026-11-30）

**Nature.** This file records D4 of the 2026-11-29 week plan, run in the worktree `claude/youthful-diffie-042e49` on top of `7316c3f7ea` (main, after C1's two merges): the confirmation cell gains the authorization basis from the 11-29 review's minimal fix, and the update-after gap is registered as a host-integration defect instead of being patched. The work is a read-face change — one overlay module, one console patch, the scripts that mirror and pin them and the tests. No contract, runtime, console id or policy was touched. Nothing is pushed.

**性质。** 本件记录 2026-11-29 周计划 D4，在 `claude/youthful-diffie-042e49` 工作树的 `7316c3f7ea`（main，C1 两次合并之后）之上完成：「谁确认」格按 11-29 评审的最小修复补上授权依据，更新类改后值缺失登记为宿主集成缺陷而非打补丁。改动属于读面——一个叠加模块、一份控制台补丁、镜像与钉住它们的脚本与测试。契约、运行时、控制台编号与策略均未动。未推送。

**Commit.** `2d5fbaefa0` — `fix(audit): the confirmation cell carries the authorization basis — 确认格附上授权依据`.

---

**English**

## 1. What the cell said, and what it says now

The fifth question ("who confirmed") already named the approver, paired from the decision row of the same operation (`approverOf`). It said only that a second person approved — it did not say on what basis.

Per the 11-29 review (minutes §6.1 review 1, ruled in §6.3 ruling 4), the minimal fix is to append the authorization basis — role, policy revision, decision position — to that cell, and to say "not recorded" for what the row does not carry. That is what was built, reading **only** the `authorization` the row itself recorded (the same column `gateFromRow` already reads; no new field, no inventory lookup, no policy as it stands today):

| Item | Source | Reading |
|---|---|---|
| decision position (risk strategy) | `authorization.riskStrategy`, mapped to a business word (`human_approval` → "the second-person tier"; the raw value is an internal name and would zero the answer set) | shown |
| risk level | `authorization.riskLevel` | shown as recorded (`R4`, `R5`) |
| policy revision | `authorization.policy.revision` | shown as recorded, else "not recorded" |
| approver's role | **nothing records it** — an audit row carries the *caller's* `role_allowed` check, not the decider's role, and no read face names a role per row | "not recorded" |

Rendered readings (Chinese cell, from a Node run of `composeSix` with a row shaped like the runtime's, policy revision `ab12cd34ef56`):

```
approval + paired approver : 周敏 批准了这次写（第二人，不是操作者本人） · 依据：风险级 R4 · 策略 第二人批准档 · 批准人角色 未记录 · 策略版本 ab12cd34ef56
approval, no approver      : 由第二人批准 —— 这一行没有记下批准人是谁 · 依据：风险级 R4 · 策略 第二人批准档 · 批准人角色 未记录 · 策略版本 ab12cd34ef56
blocked                    : 不会有人确认 —— 这个工具停在拦截档 · 依据：风险级 R5 · 策略 拦截档 · 策略版本 ab12cd34ef56
```

`leaksIn` answers `[]` for all three: the strategy is printed as a business word, never `human_approval`. English cells read identically with `Basis: risk level R4 · strategy the second-person tier · approver's role not recorded · policy revision ab12cd34ef56`.

**Scope decision.** The basis is appended on exactly two tiers: second-person approval and blocked — the two cases the acceptance criterion names, and where "why allowed / why not" is actually asked. Auto-allowed and self-confirmed cells already state their reason ("set to run on its own", "confirmed it themselves") and were left unchanged, as were pending, declined and the decision row itself. The decision row (`tool_confirmation/approved`) does not repeat the basis: it carries no `authorization` of its own, and the governed write row beside it carries the basis; duplicating it would require pairing a second row into `composeSix` for no reading the acceptance asks for.

## 2. What changed (files)

- `keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs` — `basisLine()` (exported) and the strategy vocabulary; `confirmationLine()` takes the row and appends the basis on the approval and blocked branches; `composeSix()` hands the row in. Bilingual doc blocks updated in place.
- `keelbase-ui/host-patches/0002-governance-ui.patch` — ten messages added to each of the en and zh sixQ blocks (`confirmBasis`, `basisRiskLevel`, `basisStrategy`, `basisApproverRole`, `basisPolicy`, `basisUnrecorded`, `strategyAuto`, `strategyConfirm`, `strategyApproval`, `strategyBlock`); the two hunk counts raised by ten (`+1,837` en, `+1,829` zh).
- `scripts/n5-acceptance-reading.mjs` — the zh mirror gains the same ten messages (the parity test compares it cell for cell with the patch).
- `scripts/run-audit-two-cases-scenarios.mjs` — the two-cases gate's fifth-cell checks now read the basis: ① names R5 and the blocking tier, ② names the recorded risk level, the second-person tier, the recorded policy revision (or "not recorded"), and the approver role as not recorded; the old exact-equality check on the blocked sentence became a prefix check plus basis checks.
- `scripts/yd42-six-questions.test.mjs` — four readings pinned: approver + basis; recorded policy revision shown while the role stays "not recorded"; blocked basis (R5 + blocking tier + revision); no `authorization` ⇒ "Basis: not recorded", and `auto`/`confirm` get no basis (`null`).
- `scripts/audit-chain-page.test.mjs` — the D-6 source pin updated to the new shape (`const who = approverName ? … : …`, `const basis = basisLine({ row, gate, t })`, `` `${who} · ${basis}` ``).

## 3. Readings

- `node --test "scripts/*.test.mjs"` (Node v24.22.2, 2026-11-30): **403 tests, 403 pass, 0 fail**. Of these, `yd42-six-questions.test.mjs` 39/39 and `n5-acceptance-reading.test.mjs` 12/12 (the zh mirror parity test included).
- Upstream patch: against a pristine `git archive HEAD` copy of the pinned checkout `9bd6a91286573af70874ebd9c23d73177dd8001d`, `git apply --check` and a full `git apply` both succeed; the applied tree carries the new keys in `src/locales/en.ts` and `src/locales/zh-CN.ts`.

Not run, so not claimed:

- **The real-stack two-cases gate was not run.** It needs the `n5rd-pg`/`n5rd-redis` containers and a server; this session started neither. The scenario checks above are written and consistent with the unit readings, but no live approval or blocked row was read today.
- **The host UI build (`build-host-ui.sh`) was not run.** The patch applies cleanly and the keys land in an applied copy; no `dist-prod` artefact and no browser reading were taken this session.
- No screenshot, and no N5-session reading: this is not an acceptance event.

## 4. Registered as a host-integration defect (code not changed)

### 4.1 Update writes record only the id — the after value is lost (the D4 gap)

- **Gap.** The runtime stores a tool's own result map as `afterSnapshot`. The host's update tool (`update_crm_customer`) returns `{"id": <id>}` alone, so the ledger's after for an update is an id and nothing else. The fourth cell therefore cannot print the value written; it falls back to "the host's record as it stands now", explicitly labelled as not the write-time snapshot. U-1 (2026-11-29) fixed the sibling case for `escalate_customer`, whose result map also carries `note`; an update that returns only an id still has no recorded after.
- **Trigger.** Any write whose tool result is an id only — today the host's update path (`update_crm_customer`), and any future update tool shaped the same way. A reader could take "host now" for "the after at the write" if the label were dropped.
- **Why it is registered and not fixed.** The written values exist only in the tool's result at execution time. Recovering them requires the host tool to return the updated fields (host integration), or the runtime to capture the row's after-state at the write (runtime/contract change). D4's stop condition says a contract/runtime change is registered only; the read face cannot honestly reconstruct the value, and fabricating one from the host's current row is exactly the reading the fourth question must not give.
- **Acceptance for closing it.** On a real-stack update case, the ledger's `afterSnapshot` carries the changed business fields (or the runtime records the after-state), and the fourth cell reads `Before: …; After: …` from those recorded values — with no "host now" fallback and no "values the runtime did not record are not filled in here" — pinned by one live reading and one unit fixture shaped like it.
- **Where it belongs.** The host tool implementation and/or the runtime's effect capture; the 12-05 minutes or the defect list that carries host-integration gaps should own it.

### 4.2 The approver's role has no recorded field (`decided_role`)

Review 1 asked for `decided_role` as part of the basis. No row records the decider's role: an audit row's `authorization` carries the *caller's* checks, and the decision row is written with no authorization at all. The cell therefore says "approver's role — not recorded", honestly. Filling it needs the decision row (or the approval record) to carry the decider's role — a contract/runtime addition — so it is registered only, per the same stop condition.

## 5. Boundaries respected

No contract change, no runtime change, no migration, no new console page or id; console `#1` / `#9901` untouched; no policy edits; no change to assertions that were not replaced by a stricter reading (the blocked cell's exact sentence pin became a prefix pin plus basis pins because the cell now carries more, not less). Nothing pushed, no PR opened.

---

**中文**

## 一、这一格原来答什么、现在答什么

第五问「谁确认」本来就会点名批准人（由 `approverOf` 从同一次操作的裁决行配来），但只说「第二人批准了」，不说依据。

按 11-29 评审（纪要 §6.1 评审一，§6.3 裁决 4）的最小修复：在那一格追加授权依据 —— 角色、策略版本、裁决位 —— 行上没有的写「未记录」。实现只读这一行自己记下的 `authorization`（`gateFromRow` 本来就读的那一列；不加字段、不问工具清单、不按今天的策略回补）：

| 项 | 来源 | 读数 |
|---|---|---|
| 裁决位（风险策略） | `authorization.riskStrategy`，映射成业务词（`human_approval` →「第二人批准档」；原值是内部名，会把整份答案打 0） | 显示 |
| 风险级 | `authorization.riskLevel` | 按记录显示（`R4`、`R5`） |
| 策略版本 | `authorization.policy.revision` | 按记录显示，缺失写「未记录」 |
| 批准人角色 | **没有任何一行记下** —— 审计行带的是**发起方**的 `role_allowed` 检查，不是裁决者的角色，也没有读面按行给角色 | 写「未记录」 |

渲染读数（中文格，Node 直接跑 `composeSix`，行形与运行时的行一致，策略版本取 `ab12cd34ef56`）：

```
第二人批准 + 配到批准人 : 周敏 批准了这次写（第二人，不是操作者本人） · 依据：风险级 R4 · 策略 第二人批准档 · 批准人角色 未记录 · 策略版本 ab12cd34ef56
第二人批准、未配到人     : 由第二人批准 —— 这一行没有记下批准人是谁 · 依据：风险级 R4 · 策略 第二人批准档 · 批准人角色 未记录 · 策略版本 ab12cd34ef56
被拦                    : 不会有人确认 —— 这个工具停在拦截档 · 依据：风险级 R5 · 策略 拦截档 · 策略版本 ab12cd34ef56
```

三者的 `leaksIn` 都是 `[]`：策略按业务词打印，绝不出现 `human_approval`。英文格读作 `Basis: risk level R4 · strategy the second-person tier · approver's role not recorded · policy revision ab12cd34ef56`。

**范围取舍。** 依据只加在**第二人批准**与**被拦**两档——正是验收判据点名的两条、也正是「为什么允许／为什么不让」最常被问的地方。自动放行与本人确认两格本就自述其因（「设为自动放行」「本人确认」），未动；待决、被驳回、以及裁决行本身也未动。裁决行（`tool_confirmation/approved`）不重复依据：它自己没有 `authorization`，旁边的执行行带着依据；要在它上面重印，就得往 `composeSix` 里再配一行，而验收并没有这一项读数。

## 二、改了什么（文件）

- `keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs` —— 新增 `basisLine()`（导出）与策略词表；`confirmationLine()` 接收行，在第二人批准与被拦两个分支追加依据；`composeSix()` 把行交进去。中英注释块就地更新。
- `keelbase-ui/host-patches/0002-governance-ui.patch` —— 中英两份 sixQ 块各加十条词条（`confirmBasis`、`basisRiskLevel`、`basisStrategy`、`basisApproverRole`、`basisPolicy`、`basisUnrecorded`、`strategyAuto`、`strategyConfirm`、`strategyApproval`、`strategyBlock`）；两个 hunk 计数各加十（en `+1,837`、zh `+1,829`）。
- `scripts/n5-acceptance-reading.mjs` —— zh 镜像补同样十条（对账测试逐字比对补丁）。
- `scripts/run-audit-two-cases-scenarios.mjs` —— 两档门禁的第五格改读依据：① 点名 R5 与拦截档；② 点名记下的风险级、第二人批准档、记下的策略版本（或「未记录」）以及「批准人角色未记录」；被拦那句原为全等，改为前缀 + 依据检查。
- `scripts/yd42-six-questions.test.mjs` —— 钉住四条读数：批准人 + 依据；记下的策略版本要显示、角色保持「未记录」；被拦的依据（R5 + 拦截档 + 版本）；无 `authorization` 写「依据：未记录」，且 `auto`／`confirm` 不加依据（返回 `null`）。
- `scripts/audit-chain-page.test.mjs` —— D-6 的源码钉改到新形状（`const who = approverName ? … : …`、`const basis = basisLine({ row, gate, t })`、`` `${who} · ${basis}` ``）。

## 三、读数

- `node --test "scripts/*.test.mjs"`（Node v24.22.2，2026-11-30）：**403 条，403 过，0 败**。其中 `yd42-six-questions.test.mjs` 39/39、`n5-acceptance-reading.test.mjs` 12/12（含 zh 镜像对账）。
- 上游补丁：对钉住检出 `9bd6a91286573af70874ebd9c23d73177dd8001d` 的干净 `git archive HEAD` 副本，`git apply --check` 与完整 `git apply` 均成功；应用后的树在 `src/locales/en.ts`、`src/locales/zh-CN.ts` 里带上了新词条。

未跑的、因而未主张的：

- **两档门禁未跑**：它需要 `n5rd-pg`／`n5rd-redis` 容器与一个服务端；本会话两个都没起。上面的门禁检查已写好、与单测读数一致，但今天没有真栈上的批准行或被拦行读数。
- **宿主界面构建（`build-host-ui.sh`）未跑**：补丁干净应用、词条已落在应用后的副本中；本会话没有 `dist-prod` 产物，也没有浏览器读数。
- 无截图、无 N5 场次读数：这不是一次验收事件。

## 四、登记为宿主集成缺陷（未改代码）

### 4.1 更新类只记 id，改后值没有留下（D4 的缺口）

- **缺口。** 运行时把工具自己的结果 map 记为 `afterSnapshot`。宿主的更新工具（`update_crm_customer`）只交回 `{"id": <id>}`，故一次更新的台账改后只有一个 id。第四格因此印不出写入的值，只能回落到「宿主现在的记录」，并明确标注它不是写入那一刻的快照。U-1（2026-11-29）修的是同类件 `escalate_customer`（它的结果还带 `note`）；只返回 id 的更新仍然没有记下的改后。
- **触发条件。** 任何结果里只有 id 的写 —— 今天就是宿主的更新路径（`update_crm_customer`），以及将来同形的更新工具。若那一句标注被拿掉，读者会把「宿主现在」当成「写入时的改后」。
- **为什么只登记、不修。** 写入的值只存在于工具执行那一刻的结果里。要拿回它：宿主工具交回被改后的字段（宿主集成），或运行时在写入时捕获行的改后状态（运行时／契约改动）。D4 的停止条件说需契约／运行时改动 ⇒ 只登记；读面无法诚实地重建那个值，从宿主当前行编一个出来正是第四问最不该给的读数。
- **收口验收。** 在真栈的一次更新上，台账的 `afterSnapshot` 带上被改的业务字段（或运行时记下改后状态），第四格从这些记下的值读出 `改前：…；改后：…` —— 没有「宿主现在」回落、没有「运行时没有记下的值，这里不替它补」—— 由一次真栈读数与一条同形单测夹具钉住。
- **归属。** 宿主工具实现与／或运行时的 effect 捕获；应由 12-05 纪要或承载宿主集成缺口的缺陷清单接手。

### 4.2 批准人的角色没有可记的字段（`decided_role`）

评审一要的 `decided_role` 没有任何一行记下：审计行的 `authorization` 带的是**调用方**的检查，而裁决行本身不带 `authorization`。故那一格如实写「批准人角色 —— 未记录」。要填上，需让裁决行（或确认记录）带上裁决者的角色 —— 契约／运行时加法 —— 按同一条停止条件只登记。

## 五、守住的边界

未改契约、未改运行时、未做迁移、未新增控制台页面或编号；控制台 `#1`／`#9901` 未动；未改策略；被替换的断言都换成了更强的读数（被拦那格的全等句钉改为前缀钉 + 依据钉，因为那一格现在带的东西更多、不是更少）。未推送，未开 PR。
