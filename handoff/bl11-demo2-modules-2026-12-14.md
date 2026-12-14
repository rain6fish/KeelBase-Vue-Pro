# BL-11 — demo2 module pages and one governed write with revoke / demo2 三模块页与一条可撤销的受治理写

2026-12-14 · host `122.51.114.205` (`https://demo2.keelbase.com.cn`) · reading window 11:01:28–11:10:12 UTC (19:01–19:10 +08) · read-mostly; write paths used purpose-built rows only; no repository change, no commit, no push.

---

## English

### 1. Verdict

All three requested module surfaces were opened in a real browser on the live demo2 deployment and rendered their
key columns; one governed CRM write path was exercised end to end (create + update), its audit row and side-effect
row were read with their execution ids, and a revoke was performed and read back. Two points must be stated
precisely:

1. **The CRM update's revoke did not land — by design.** On this Java host only a create is compensated; an
   update revoke is refused and the refusal is recorded as `revoke_failed` plus a failed `effect_revoke` audit row.
   This run confirms that behaviour on demo2 (see §5).
2. **A revoke that lands is a logical delete (`deleted = 1`), not a physical delete.** After the revoke the row
   leaves the business face (`targetExists=false`, business list empty) while the physical row remains; no product
   restore entry exists (BL-13).

Because the update revoke cannot land, the acceptance "write path + revoke" is carried by a second, purpose-built
create whose revoke did land; the update is still exercised and reported, since the task preferred it.

### 2. Environment and access

| Item | Value |
|---|---|
| Public site | `https://demo2.keelbase.com.cn` → HTTP 200, `<title>KeelBase</title>` (11:00Z) |
| Host | `122.51.114.205` (`VM-0-4-opencloudos`), SSH key `C:\Users\6fish\.ssh\demo2_deploy_1204` |
| Containers | 8 running; `yudao-server` up 2 days (started 2026-12-12T00:27:01Z per the prior restart record) |
| Stack actions | **none** — the stack was running on arrival; no start, restart, rebuild or config change |
| Login | real form and API login, tenant `KeelBase` (id 1), user `admin` (seed credential from `scripts/admin-credential.mjs`; nickname 周敏) |
| `/app/capabilities` (11:08:43Z) | `features={crm:true, oa:true, pm:true, products:true, bpm:false, hrm:false, fms:false, report:false}`; `ai={enabled:true, providerConfigured:false, provider:""}`; `businessModules=[crm, products, oa]` |

One discrepancy is recorded, not diagnosed: `/app/capabilities` says `ai.providerConfigured=false`, yet `/ai/chat`
answered with `provider=spring-ai`, `model=deepseek-v4-flash` (probe at 11:00Z; the write calls below also returned
real tool calls). The AI path used a real model, so a model outage would change the write-path readings.

### 3. Three module pages (real browser, Chrome 143 `--headless=new` over CDP)

All three SPA routes answer HTTP 200, and each page's own data API answers 200. Key columns and values follow; the
rows for CRM and OA are purpose-built rows created in §4 (both tables were empty on demo2 before this run).

| Module | Route / read at | Page title | Data API | Key columns rendered | Values read |
|---|---|---|---|---|---|
| CRM | `/crm/customer` · 2026-12-14T11:04:39Z | `KeelBase - 客户管理` | `GET /admin-api/crm/customer/page?…sceneType=1` → 200 | 客户名称, 客户来源, 手机, 电话, 邮箱, 客户级别, 客户行业, 锁定状态, 成交状态, 负责人, 所属部门, 更新时间, 创建时间, 操作 (21 columns) | 客户名称=`新建客户 bl11-20261214-page`; 锁定状态=`否`; 成交状态=`否`; 负责人=`周敏`; 所属部门=`研发部门`; 创建/更新时间=`2026-12-14 19:03:45`; 操作=`编辑 / 删除`; footer `共 1 条` |
| OA | `/oa/contact` · 2026-12-14T11:04:46Z | `KeelBase - 通讯录` | `GET /admin-api/oa/contact/my-page?…` → 200 | 姓名, 头像, 性别, 分类, 手机号码, 邮箱, 公司名称, 创建人, 操作 | 姓名=`BL11 测试联系人 Bl11-20261214-Page`; 分类=`未分类`; 手机号码=`13800001234`; 邮箱=`bl11-contact@example.com`; 公司名称=`BL11 演示公司`; 创建人=`周敏`; 操作=`共享 / 修改 / 删除`; footer `共 1 条` |
| AI 助手 | `/ai1/agent` · 2026-12-14T11:04:53Z | `KeelBase - 智能体` | `GET /admin-api/ai1/agent/page` → 200 | 编号, Agent 名称, 介绍, 模型供应商, 对话模型, 状态, 创建时间, 操作 | 编号=`9001`; Agent 名称=`控制台助手`; 介绍=`控制台右侧抽屉里的助手：能读本部署的业务数据、能发起需要人工确认的写`; 模型供应商=`控制台助手 · DeepSeek`; 对话模型=`控制台助手 · chat`; 创建时间=`2026-11-20 13:17:37`; 操作=`前往会话 / 会话记录 / 编辑 / 删除`; footer `共 1 条`. The 状态 cell carries no text in the DOM (rendered as a control), so no value is claimed for it. |

Screenshots and DOM/JSON dumps: `bl11-evidence-2026-12-14/{crm-customer,oa-contact,ai1-agent}.png|.json`.
Re-run after the revoke and cleanup (`*-post.*`, 11:10Z) shows the same three pages still 200; CRM and OA are then
empty (`暂无数据`, `共 0 条`), which is the expected post-revoke/post-cleanup state.

### 4. Write path (governed AI tool path, purpose-built rows)

All writes went through `/ai/chat` → held confirmation → human approval → execution. A held write returned a
confirmation token; approval answered with `resultId`, which is the `side_effects.id` (the execution's ledger row).
`side_effects.execution_id` is the execution id recorded on both the ledger and `ai_audit_logs`.

| Write | Chat / approve (UTC) | Confirmation token | `side_effects.id` | `execution_id` | Audit rows (id · action · outcome) |
|---|---|---|---|---|---|
| W1 create customer `新建客户 bl11-20261214-1059` | 11:01:28 / 11:01:30 | `2253f83b-0e65-4a17-b01d-b9913f146a75` | 1 | `aee9b8f7-8aa5-4363-a36f-c34f74045718` | 10 `tool_confirmation` approved · 11 `tool_call` attempted · 12 `tool_call` executed |
| W2 update the same row to `修改客户 bl11-20261214-1059` (preferred path) | 11:01:33 / 11:01:36 | `55415985-4515-4358-bb59-a651b00b4622` | 2 | `ef075eef-eac2-4dce-9249-8f6485c962a5` | 14 `tool_confirmation` approved · 15 `tool_call` attempted · 16 `tool_call` executed |
| W3 create customer `新建客户 bl11-20261214-page` (row used for the CRM page reading) | 11:03:44 / 11:03:45 | `9e5ac4c9-eac9-4c5b-b160-9275fb5740ec` | 3 | `e1a0a7e4-563b-4bf4-ad27-aea912484e1b` | 20 `tool_confirmation` approved · 21 `tool_call` attempted · 22 `tool_call` executed |

Ledger before revoke: effect 1 `create_crm_customer | local_compensate | executed`; effect 2
`update_crm_customer | local_compensate | executed` with `before_snapshot={"id":1,"name":"新建客户 bl11-20261214-1059",…}`
and `after_snapshot={"id":1,"name":"修改客户 bl11-20261214-1059",…}`; effect 3 `create_crm_customer | executed`.
`write_claims` rows 1–3 were `settled`.

### 5. Revoke attempts and post-revoke state

| Attempt (UTC) | Endpoint | HTTP | Ledger after | Audit after | Target row after |
|---|---|---|---|---|---|
| Revoke W2 (update), 11:02:06Z | `DELETE /ai/tool-effects/2` | 200 (envelope carries the refusal) | effect 2 → `revoke_failed` | new audit 17 `effect_revoke` outcome `failed`, `is_error=true`, detail: `cannot compensate update_crm_customer locally: this runtime records no before-snapshot, so the row cannot be put back` | customer id 1 still `deleted=0` at that moment (visible) |
| Revoke W1 (create), 11:02:09Z | `DELETE /ai/tool-effects/1` | 200 | effect 1 → `revoked` | new audit 18 `effect_revoke` outcome `revoked` | customer id 1 → `deleted=1`; business face count 0 |
| Revoke W3 (create), 11:07:11Z | `DELETE /ai/tool-effects/3` | 200; body `{"revoked":true,"effectId":3,"revokeStatus":"revoked"}` | effect 3 → `revoked` | new audit 23 `effect_revoke` outcome `revoked` | customer id 2 → `deleted=1`; business face count 0; effect view `targetExists=false, targetSoftDeleted=false, revocable=false` |

`GET /audit/verify` after the last revoke: `valid=true`, `checked=23`, `tableRows=23` (the chain grew from 8 rows to
23; the revoke did not delete an audit row). The CRM page re-read at 2026-12-14T11:08:15Z renders all 21 headers and
0 rows with `暂无数据`; its list API is 200. So the write is off the business face; the physical row remains
(`crm_customer` id 2, `deleted=1`) — logical delete, not physical restore.

The console ledger (`GET /ai/tool-effects?page=1&limit=20`) reads effect 1 `status=revoked`, effect 2
`status=revoke_failed` (with its before/after snapshots), effect 3 `status=revoked`. That is the same surface the
Action Center reads.

### 6. Data hygiene and residual state

Before this run, `crm_customer` and `oa_contact` were empty (0 rows each, checked 10:57Z). This run created exactly
two CRM customers and one OA contact, all carrying the `bl11-20261214` marker:

- CRM: ids 1 and 2, both now `deleted=1` (`create_time` 11:01:30 and 11:03:45); 0 live rows.
- OA: one contact created at 11:04Z for the page reading and then deleted through `DELETE /admin-api/oa/contact/delete?id=1` at 11:07Z; 0 live rows.
- Governance residue kept deliberately: 3 `confirmation_requests`, 3 `side_effects`, 3 `write_claims`, and 15 new
  `ai_audit_logs` rows (ids 9–23). The audit chain is a record; the ledger points at rows that are now logically
  deleted. No physical delete was issued.

No existing business row was modified: the two writes targeted only rows this run created.

### 7. Not covered / boundaries

1. **No stack restart or rebuild**; the running deployment was used as-is. No fresh bootstrap was exercised.
2. **Only the `admin` caller**; the non-admin data-scope path was not walked this run.
3. **One browser** (headless Chrome 143 on Windows); screenshots were saved, but no pixel-level visual review was made.
4. **The update revoke is refused by design**; "revoked" cannot be written for it. The landed revoke belongs to creates only.
5. **The AI write path used a real model** (`deepseek-v4-flash` via `spring-ai`); a model outage or a different
   provider could change the tool-call behaviour. `/app/capabilities` reporting `providerConfigured=false` while the
   model answers is recorded as-is, not explained.
6. **Audit six-questions page and mobile BFF** were not read; the governance Action Center page itself was not
   re-opened this run (only its data API surface through `/ai/tool-effects`).
7. **No physical-delete verification**: the soft-deleted rows were intentionally left in place.

### 8. Compliance

- No repository source changed; nothing committed or pushed.
- No deploy action: no restart, rebuild, config or schema change.
- Writes used only purpose-built rows; existing CRM/OA data was empty and untouched.
- Evidence: `D:/Rain6fish/handoff/bl11-evidence-2026-12-14/` (page JSON + PNG for each module and the post-revoke
  re-read, run logs, CDP network log, flow scripts).

---

## 中文

### 1. 结论

三个指定模块面都在运行中的 demo2 上用真实浏览器打开，关键列均渲染；一条 CRM 受治理写路径被完整走过（建 + 改），
其审计行与副作用行连同 execution id 一并读出，并做了撤销与撤销后读数。有两点必须说清：

1. **CRM「改」的撤销没有落成，这是设计使然。** 本 Java 宿主只补偿「建」，「改」的撤销被拒，拒绝记录为
   `revoke_failed` 外加一条失败结局的 `effect_revoke` 审计行。本轮在 demo2 上实证了这一点（见 §5）。
2. **落成的撤销是逻辑删除（`deleted = 1`），不是物理删除。** 撤销后该行离开业务面（`targetExists=false`、业务列表为空），
   物理行仍在；产品层没有恢复入口（BL-13）。

因为「改」的撤销不可能落成，验收里的「写路径 + 撤销」由第二条专用「建」承担，它的撤销确实落成；「改」仍按要求走了并如实报告。

### 2. 环境与访问

| 项 | 值 |
|---|---|
| 公网站点 | `https://demo2.keelbase.com.cn` → HTTP 200，`<title>KeelBase</title>`（11:00Z） |
| 主机 | `122.51.114.205`（`VM-0-4-opencloudos`），SSH 私钥 `C:\Users\6fish\.ssh\demo2_deploy_1204` |
| 容器 | 8 个运行中；`yudao-server` 已运行 2 天（按上轮重启记录，启动于 2026-12-12T00:27:01Z） |
| 栈动作 | **无** —— 到达时栈已在运行；未启动、未重启、未重建、未改配置 |
| 登录 | 真实表单与 API 登录，租户 `KeelBase`（id 1），账号 `admin`（种子凭据取自 `scripts/admin-credential.mjs`；昵称周敏） |
| `/app/capabilities`（11:08:43Z） | `features={crm:true, oa:true, pm:true, products:true, bpm:false, hrm:false, fms:false, report:false}`；`ai={enabled:true, providerConfigured:false, provider:""}`；`businessModules=[crm, products, oa]` |

这里只记一处不一致、不作诊断：`/app/capabilities` 写 `ai.providerConfigured=false`，但 `/ai/chat` 实际答的是
`provider=spring-ai`、`model=deepseek-v4-flash`（11:00Z 探针；下面的写调用也返回了真实工具调用）。AI 写路径用的是真模型，
故模型故障会改变写路径的读数。

### 3. 三个模块页（真实浏览器，Chrome 143 `--headless=new` 经 CDP）

三条 SPA 路由均 HTTP 200，且各页自身的数据接口均 200。关键列与取值如下；CRM 与 OA 的行是本轮 §4 造的专用行
（本轮之前这两张表在 demo2 上都是空的）。

| 模块 | 路由 / 读数时刻 | 页面标题 | 数据接口 | 渲染出的关键列 | 读到的值 |
|---|---|---|---|---|---|
| CRM | `/crm/customer` · 2026-12-14T11:04:39Z | `KeelBase - 客户管理` | `GET /admin-api/crm/customer/page?…sceneType=1` → 200 | 客户名称、客户来源、手机、电话、邮箱、客户级别、客户行业、锁定状态、成交状态、负责人、所属部门、更新时间、创建时间、操作（共 21 列） | 客户名称=`新建客户 bl11-20261214-page`；锁定状态=`否`；成交状态=`否`；负责人=`周敏`；所属部门=`研发部门`；创建/更新时间=`2026-12-14 19:03:45`；操作=`编辑 / 删除`；页脚 `共 1 条` |
| OA | `/oa/contact` · 2026-12-14T11:04:46Z | `KeelBase - 通讯录` | `GET /admin-api/oa/contact/my-page?…` → 200 | 姓名、头像、性别、分类、手机号码、邮箱、公司名称、创建人、操作 | 姓名=`BL11 测试联系人 Bl11-20261214-Page`；分类=`未分类`；手机号码=`13800001234`；邮箱=`bl11-contact@example.com`；公司名称=`BL11 演示公司`；创建人=`周敏`；操作=`共享 / 修改 / 删除`；页脚 `共 1 条` |
| AI 助手 | `/ai1/agent` · 2026-12-14T11:04:53Z | `KeelBase - 智能体` | `GET /admin-api/ai1/agent/page` → 200 | 编号、Agent 名称、介绍、模型供应商、对话模型、状态、创建时间、操作 | 编号=`9001`；Agent 名称=`控制台助手`；介绍=`控制台右侧抽屉里的助手：能读本部署的业务数据、能发起需要人工确认的写`；模型供应商=`控制台助手 · DeepSeek`；对话模型=`控制台助手 · chat`；创建时间=`2026-11-20 13:17:37`；操作=`前往会话 / 会话记录 / 编辑 / 删除`；页脚 `共 1 条`。状态列在 DOM 文本里没有值（渲染成控件），故不对它声明取值。 |

截图与 DOM/JSON 落盘：`bl11-evidence-2026-12-14/{crm-customer,oa-contact,ai1-agent}.png|.json`。撤销与清理后的复跑
（`*-post.*`，11:10Z）显示三页仍为 200；此时 CRM 与 OA 为空（`暂无数据`、`共 0 条`），这正是撤销后/清理后的预期状态。

### 4. 写路径（受治理的 AI 工具路径，只用专用数据）

所有写都走 `/ai/chat` → 扣下确认 → 人工批准 → 执行。被扣下的写返回确认 token；批准应答里的 `resultId` 就是
`side_effects.id`（这次执行的账本行）。`side_effects.execution_id` 是同时记在账本与 `ai_audit_logs` 上的 execution id。

| 写 | 发话 / 批准（UTC） | 确认 token | `side_effects.id` | `execution_id` | 审计行（id · action · outcome） |
|---|---|---|---|---|---|
| W1 建客户 `新建客户 bl11-20261214-1059` | 11:01:28 / 11:01:30 | `2253f83b-0e65-4a17-b01d-b9913f146a75` | 1 | `aee9b8f7-8aa5-4363-a36f-c34f74045718` | 10 `tool_confirmation` approved · 11 `tool_call` attempted · 12 `tool_call` executed |
| W2 把同一行改成 `修改客户 bl11-20261214-1059`（任务优先项） | 11:01:33 / 11:01:36 | `55415985-4515-4358-bb59-a651b00b4622` | 2 | `ef075eef-eac2-4dce-9249-8f6485c962a5` | 14 `tool_confirmation` approved · 15 `tool_call` attempted · 16 `tool_call` executed |
| W3 建客户 `新建客户 bl11-20261214-page`（CRM 页面读数用行） | 11:03:44 / 11:03:45 | `9e5ac4c9-eac9-4c5b-b160-9275fb5740ec` | 3 | `e1a0a7e4-563b-4bf4-ad27-aea912484e1b` | 20 `tool_confirmation` approved · 21 `tool_call` attempted · 22 `tool_call` executed |

撤销前账本：effect 1 `create_crm_customer | local_compensate | executed`；effect 2
`update_crm_customer | local_compensate | executed`，带 `before_snapshot={"id":1,"name":"新建客户 bl11-20261214-1059",…}`
与 `after_snapshot={"id":1,"name":"修改客户 bl11-20261214-1059",…}`；effect 3 `create_crm_customer | executed`。
`write_claims` 1–3 均为 `settled`。

### 5. 撤销尝试与撤销后状态

| 尝试（UTC） | 端点 | HTTP | 之后账本 | 之后审计 | 之后目标行 |
|---|---|---|---|---|---|
| 撤 W2（改），11:02:06Z | `DELETE /ai/tool-effects/2` | 200（拒绝放在信封里） | effect 2 → `revoke_failed` | 新增审计 17 `effect_revoke` 结局 `failed`、`is_error=true`，明细：`cannot compensate update_crm_customer locally: this runtime records no before-snapshot, so the row cannot be put back` | 客户 id 1 当时仍 `deleted=0`（可见） |
| 撤 W1（建），11:02:09Z | `DELETE /ai/tool-effects/1` | 200 | effect 1 → `revoked` | 新增审计 18 `effect_revoke` 结局 `revoked` | 客户 id 1 → `deleted=1`；业务面计数 0 |
| 撤 W3（建），11:07:11Z | `DELETE /ai/tool-effects/3` | 200；正文 `{"revoked":true,"effectId":3,"revokeStatus":"revoked"}` | effect 3 → `revoked` | 新增审计 23 `effect_revoke` 结局 `revoked` | 客户 id 2 → `deleted=1`；业务面计数 0；效果视图 `targetExists=false, targetSoftDeleted=false, revocable=false` |

最后一次撤销后 `GET /audit/verify`：`valid=true`、`checked=23`、`tableRows=23`（链从 8 行长到 23 行；撤销没有删审计行）。
2026-12-14T11:08:15Z 复读 CRM 页：21 个表头全部渲染、0 行、`暂无数据`；列表接口 200。可见这笔写已离开业务面；物理行仍在
（`crm_customer` id 2，`deleted=1`）—— 是逻辑删除，不是物理恢复。

控制台账本（`GET /ai/tool-effects?page=1&limit=20`）读到：effect 1 `status=revoked`，effect 2 `status=revoke_failed`
（带改前/改后快照），effect 3 `status=revoked`。这与行动中心读的是同一面。

### 6. 数据卫生与残留

本轮之前 `crm_customer` 与 `oa_contact` 都是空的（各 0 行，10:57Z 核对）。本轮恰好造了 2 条 CRM 客户与 1 条 OA 联系人，
全部带 `bl11-20261214` 标记：

- CRM：id 1 与 id 2，现均 `deleted=1`（`create_time` 分别为 11:01:30 与 11:03:45）；存活 0 行。
- OA：11:04Z 为页面读数造了一条联系人，11:07Z 经 `DELETE /admin-api/oa/contact/delete?id=1` 删除；存活 0 行。
- 治理残留是刻意保留的：3 条 `confirmation_requests`、3 条 `side_effects`、3 条 `write_claims`，以及 15 条新增
  `ai_audit_logs`（id 9–23）。审计链是记录；账本指向的行现已逻辑删除。未发任何物理删除。

没有改动任何既有业务行：两笔写只打在本轮自己造的行上。

### 7. 未覆盖 / 边界

1. **未起栈、未重启、未重建**；用的就是运行中的部署，也没有走全新 bootstrap。
2. **只用 `admin` 调用方**；非管理员的数据范围路径本轮未走。
3. **只有一台浏览器**（Windows 上的无头 Chrome 143）；存了截图，但未做像素级目视核对。
4. **「改」的撤销按设计被拒**；不能为它写 `revoked`。落成的撤销只属于「建」。
5. **AI 写路径用了真模型**（`spring-ai` 上的 `deepseek-v4-flash`）；模型故障或换供应商会改变工具调用行为。
   `/app/capabilities` 报 `providerConfigured=false` 而模型实际可用，只记录、不解释。
6. **审计六问页面与移动 BFF** 未读；本轮没有重开治理行动中心页本身（只经 `/ai/tool-effects` 读了它的数据面）。
7. **未验证物理删除**：软删行是刻意留在库里的。

### 8. 合规声明

- 未改仓内源码；未提交、未推送。
- 未做部署动作：未重启、未重建、未改配置或 schema。
- 写只打在专用行上；既有 CRM/OA 数据本轮前为空，未被触碰。
- 证据：`D:/Rain6fish/handoff/bl11-evidence-2026-12-14/`（各模块与撤销后复读的页面 JSON + PNG、运行日志、CDP 网络日志、流程脚本）。
