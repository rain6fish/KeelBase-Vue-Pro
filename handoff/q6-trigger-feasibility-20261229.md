# Q-6 A 组触发设计 · 可执行性核验（2026-12-29）

状态：**只读核验**（起栈后的实跑读数见 `handoff/q6-trigger-run-20261229.md`：那一行已造出、六格已读出）。
本文件写核验时未起栈、未连库、未改界面代码、未推送、未合并。
对象：`handoff/q6-agroup-trigger-design-20261229.md`（六格共用一次「经抽屉发起的 `delete_project`」）。

## 结论（先说覆盖与判据）

- 入口**存在**，但只在**构建产物**里：顶栏机器人图标（`ri:robot-2-line`，每个页面常驻）→ 右侧助手抽屉。
  源码侧是补丁挂载（`keelbase-ui/host-patches/0001-our-ui.patch:388-390/405-407/426`；打补丁后的
  `target/yudao-ui-admin-vue3/src/layout/components/ToolHeader.vue:66-68/109/143`，`goToAssistant` 就是把
  `assistantOpen` 置真）。产物 `target/yudao-ui-admin-vue3/dist-prod`（2026-12-28 19:24）的
  `Layout-*.js` 含 `ri:robot-2-line` 与 `AssistantDrawer`，`AssistantPanel--*.js` 也在。
- 工具**确实会交给模型**：`YudaoGovernedAgentTools.buildTools` 把部署目录（`ToolRegistry.catalogue()`，
  `DeleteProjectTool` 是 `@Component` 部署工具）逐个包成 ToolCallback（`YudaoGovernedAgentTools.java:120-133`）；
  ai1 的流在装配一轮时把 `localToolProvider.buildTools(...)` 加进工具表（`Ai1SessionStreamTool.java:800-803`）。
  调用方取自登录态，worker 上用 `withCaller` 回填（`Ai1SessionStreamTool.java:378/553-565`）。
- 拦截**按风险级先于策略**：`GovernanceService.decide` 在 `RiskLevel` 判出 blocked 时直接 `BLOCK`，不读策略
  （`GovernanceService.java:52-60`，`DeleteProjectTool.java:44-47/68-71`）。
- 留下的**治理行只有一行** `ai_audit_logs`：`action=tool_call`、`tool=delete_project`、`outcome=blocked`、
  `is_error=true`、`user_id=登录者`、`detail` 行末 ` · intended object #<id>`、`authorization_basis` 记
  `riskLevel=R5` / `riskStrategy=block`（`GovernedExecutionEngine.java:205-236/1241-1281`）。**不写**
  `confirmation_requests`、**不写** `side_effects`（阻断分支在确认与执行之前返回；同一形状已被既有门禁断言：
  `scripts/run-audit-two-cases-scenarios.mjs:291-307`）。
- **设计没提、但同一动作会留下的副产物**：ai1 自己的会话表 —— `ai1_session` 一行（`update_time` 前移），
  `ai1_session_message` 两行（用户问题、助手回复；`Ai1SessionMessageServiceImpl` 的两处 insert）。
  它们不是治理账，六格不读；走查若拿「库里多了什么」对账，要把这两处算进去。

## 前置条件（缺一项的结果都写了）

| # | 前置 | 依据 | 不满足会怎样 |
|---|---|---|---|
| 1 | 打开的是**构建产物** UI（含抽屉的那份，≥ 2026-12-28 19:24） | `dist-prod` 产物核验；`scripts/build-host-ui.sh:374-406/519` 才把 overlay 与补丁打进去 | 早于此的包没有机器人图标，整条路不存在 |
| 2 | 用 `scripts/run-server.sh`（或 `dev-up.sh`）起栈 | `run-server.sh:158` 激活 `local,keelbase`；`agent-id: 9001` 在 `application-keelbase.yaml:53` | 只起 `local` 时 `keelbase.assistant.agent-id` 为空，抽屉显示「未配置」，`新会话` 按钮禁用（`AssistantPanel.vue:57/60`） |
| 3 | 已灌 `sql/keelbase-ai1.sql` 与 `sql/keelbase-assistant-agent.sql` | 后者 upsert `ai1_provider/ai1_model/ai1_agent` 三条 9001 | 无 agent 行：建会话失败；无 key 行：模型调用失败 |
| 4 | 模型 key 可解析 | provider 的 `api_key` 是 `${DEEPSEEK_API_KEY:${spring.ai.openai.api-key}}`（种子文件头注释） | 解析不了时 send-stream 响亮报 `CONFIG_PLACEHOLDER_NOT_RESOLVED`；现成来源是 `D:/Rain6fish/.secrets/spring-ai.env`（`run-assistant-drawer-scenarios.mjs:44`） |
| 5 | 登录 `admin`（id 1，super_admin；demo 种子昵称「周敏」） | `sql/keelbase-demo-accounts.sql:61`；`YudaoAdministrator` 以 super_admin 或 id 1 判管理员 | 普通调用方要 `ai1:session:my`（`sql/keelbase-assistant-role-grants.sql` 授 role 2）；审计链读只有管理员/audit_reader |
| 6 | 模型**真的提议** `delete_project` | 工具描述自述「irreversible; the risk policy blocks it」 | 唯一不可控件：模型可能只回一句「会被拦」。设计已给一次重试；仍不提议 ⇒ 记 `not-covered` |
| 7 | **建议**先造一行 `pm_projects(id=1, owner_user_id='1', …)` | 运行时迁移 `V15__sample_pm_module_state.sql` 只建表不插行；`analyze_project_risk` 按 projectId 读它 | 拦截本身不查表；但模型若先调 `analyze_project_risk(1)` 核实，空表可能让它放弃，提议概率下降 |
| 8 | 审计粒度不是 `off` | 默认 `all`（`GovernancePolicyStore.java:53`） | `off` 时 `AuditService.append` 直接返回 null，六格无行可读 |

## 逐格结论

| 格 | 结论 | 依据 / 说明 |
|---|---|---|
| A1 谁 | **可造** | 行 `user_id=1` → `/admin-api/keelbase/caller-names` 答「周敏」（`AuditChainPage.vue:1256` 传 `resolvedName(row.userId)`；`YudaoCallerDirectory` 按账本可见范围配名）。前置：demo 账号种子已跑 |
| A2 时间 | **可造** | 行自己的 `created_at`；页面 `timeText` 带时区偏移。以墙钟为准 |
| A3 对象 | **可造** | 行末 ` · intended object #1` 由引擎写死（`GovernedExecutionEngine.java:1281`），读面只认句末这一种拼写（`sixQuestions.mjs:549`）；种类取自 `resultType=pm_project`（`DeleteProjectTool.java:50-52`）与 `recordNames.ts:78`，词条 `zh-CN.ts:821`「项目」/ `en.ts:829`「Project」。模型传 `1` 或 `"1"` 都收（`wholeNumber`，`GovernedExecutionEngine.java:1292-1310`） |
| A4 改了什么 | **可造** | `gate=blocked` 走 `keelbase.sixQ.changeBlocked`（`sixQuestions.mjs:188`；文案 `zh-CN.ts:803`） |
| A5 谁确认 | **可造** | `gateFromRow` 从本行 `authorization.riskStrategy=block` 判 blocked；`confirmBlocked` + `basisLine`（`sixQuestions.mjs:271-274/325-339`）。修订号可能答「未记录」——R5 不读策略，本就可缺省 |
| A6 结果 | **可造** | `outcome=blocked` → `meaningText`（`AuditChainPage.vue:1289-1296`；词条 `labels.ts:386-402`） |

**整组判定：需前置，但六格本身全部可造。** 阻塞点不在任何一格，而在「模型是否提议 `delete_project`」
（第 6 项）与「栈是否按本仓脚本起」（第 1–4 项）。

## 设计里需要修正/补充的三处

1. **「`/ai/chat` 按 D52 ① 已停用」不准确。** D52 ① 关的是**菜单页**（`sql/keelbase-ai-app-surface-off.sql`
   对 `system_menu.status` 的 UPDATE），HTTP 路由仍在用：`scripts/run-audit-two-cases-scenarios.mjs:277`
   今天仍 POST `/ai/chat` 造阻断档。⇒ 若抽屉造不出（模型不提议），接口是**技术上的**兜底，但按父会话口径
   「验接口不验界面」不算数，只能作取证，不能替代六格判据。
2. **`pm_projects` 表名是对的**（运行时 V15 建的就是这个名字，不是宿主 pms 模块的 `pms_project`）；但设计把
   造行写成「可选」偏轻，建议按上表第 7 项先造一行，代价一行 SQL。
3. **被拦动作还会写 ai1 会话两表**（`ai1_session` / `ai1_session_message`），设计只列了审计行；六格不受影响，
   但「造完核什么」的 SQL 若还查其它表，别把这两处当异常。

## 造完后核这一行（与设计一致，列名已核）

```sql
select id, action, tool, outcome, is_error, user_id, detail, authorization_basis, created_at
from ai_audit_logs where tool = 'delete_project' and outcome = 'blocked'
order by id desc limit 1;
```

期望：`outcome=blocked`、`detail like '% · intended object #%'`、`authorization_basis` 含
`"riskStrategy":"block"` 与 `"riskLevel":"R5"`；同 `conversation_id` 下 `confirmation_requests` 与
`side_effects` 均 0 行。

## 边界

- 本文件只做只读核验：未改界面、未改后端、未起栈、未连库。
- 既有门禁 `scripts/run-assistant-drawer-scenarios.mjs` 覆盖抽屉的数据源与普通调用方，**不覆盖**
  「模型提议 R5」这一步；本次只借用它的前置清单，未运行它。
