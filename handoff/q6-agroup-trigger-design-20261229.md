# Q-6 A 组六格「被拦动作」触发设计（2026-12-29）

状态：**只设计，未起栈、未连库、未改代码。** 依据 `handoff/q6-agroup-reassess-20261229.md`（本仓）
与 `keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs` 的拦截档逻辑。
本文件回答的是一件事：**六格共用的那一次「经界面发起的被拦动作」，具体怎么造。**

## 一句话结论

造**一次经助手抽屉发起的 `delete_project`**：登录者在顶栏机器人图标打开的抽屉里说「彻底删除项目 1」，
ai1 的模型把这句话落成 `delete_project(projectId=1)`，闸门**按风险级 R5 直接拦下**（策略放宽不了 R5，
`execute` 从不到达），审计链上留下**一行** `outcome=blocked`、行末带 ` · intended object #1` 的审计行。
六格都读这一行。

## 这一次动作的四个要素

| 要素 | 内容 | 依据 |
|---|---|---|
| 点哪个界面 | 顶栏机器人图标（`ri:robot-2-line`）→ 右侧 `AssistantDrawer` → 在输入框发「彻底删除项目 1（不可恢复）」。会话走 ai1（`/admin-api/ai1/session/message/send-stream`），模型拿部署工具目录并提议 `delete_project`。 | `assistantApi.ts:160`；`YudaoGovernedAgentTools.java:133`；入口在产物里的证据见 `handoff/assistant-entry-locate-20261229.md` |
| 触发哪条治理规则 | `delete_project` 自己声明 `riskLevel = "R5"`（`DeleteProjectTool.java:45-46`），R5 是**阻断档**：`GovernanceService` 在读策略之前就定下 R5，治理策略**放宽不了** R5；`execute` 按构造不可达（`DeleteProjectTool.java:61-70`）。 | `DeleteProjectTool.java:10-15, 45-46, 61-70`；`run-audit-two-cases-scenarios.mjs:225-226` 对 `/ai/tools` 的断言 `R5|blocked` |
| 期望被拦在哪 | 闸门（风险级判定）处，**早于**策略读取、早于确认、早于执行。表现为：**没有** `confirmation_requests` 行、**没有** `side_effects`（台账）行，**只有**审计行。 | `run-audit-two-cases-scenarios.mjs:305-307`（两处 `check … 0`） |
| 留下什么审计行 | `ai_audit_logs` **恰好一行**：`action=tool_call`、`tool=delete_project`、`outcome=blocked`、`is_error=true`、`user_id=登录者`、`detail` 行末为 ` · intended object #1`、`authorization` 记 `{"riskLevel":"R5","riskStrategy":"block",…}`（策略修订号有则记）。 | `GovernedExecutionEngine.java:1241-1281`（行末后缀的写入契约）；`run-audit-two-cases-scenarios.mjs:291-304`（行形状逐项断言） |

对象 id 取 1 即可：被拦行**不写** `side_effects`、**不查** `pm_projects` 是否存在，第三格读的是行末那个键，
不是外键校验（见重评件「没有一格缺造数」）。若走查坚持对象真实存在，才另造一行 `pm_projects(id=1)`，属可选。

## 逐格：一格一行

读面统一是 **治理 → 审计链**，展开这一行后的六问；下列「期望读数」是应看到的**业务词**，括号内是来源。

| 格 | 点哪个界面（读哪一面） | 期望被拦在哪 / 读哪条数据 | 期望读数（业务词） | 判据源 |
|---|---|---|---|---|
| A1 谁 | 审计链 → 这一行的「谁」 | 行内 `user_id` → 宿主名录解析出的姓名；不拿裸 id 充人名 | 「周敏 #1」（登录者本人；换账号则换成该账号的姓名 #id） | `AuditChainPage.vue:1256`（`resolvedName(row.userId)` 传入六问） |
| A2 时间 | 审计链 → 这一行的「时间」 | 行自己的 `created_at`，带时区偏移 | `2026-12-29 HH:mm:ss UTC+08:00`（以墙钟为准；本轮实跑为 `19:09:47`） | 重评件 A2；B8 已取过同格式读数 |
| A3 对象 | 审计链 → 这一行的「改了什么对象」（第三问） | 被拦行末的 ` · intended object #<id>`；**种类**取自工具声明的 `resultType=pm_project`，不印运行时表名 | 「项目 · #1」（页面渲染带分隔符；英文 `Project #1`） | `sixQuestions.mjs:549`（`recordedObjectIn`）；`DeleteProjectTool.java:50-52` |
| A4 改了什么 | 审计链 → 这一行的「改了什么」（第四问） | `gate=blocked` 时直说没有写入、没有改动字段；**不**去翻台账窗口 | 「被风险策略拦下，这次写入没有发生，因而不存在改动字段。」 | `sixQuestions.mjs:188`（`keelbase.sixQ.changeBlocked`） |
| A5 谁确认 | 审计链 → 这一行的「谁确认」（第五问） | 取**这一行自己** `authorization` 的 `riskStrategy=block`，追加依据句（风险级、策略、策略版本）；**不问**今日工具清单 | 「不会有人确认 —— 这个工具停在拦截档 · 依据：风险级 R5 · 策略 拦截档 · 策略版本 <修订号或未记录>」 | `sixQuestions.mjs:271-274`（`gateFromRow`）、`sixQuestions.mjs:412-413`（`confirmBlocked` + `basisLine`）、`sixQuestions.mjs:325-339` |
| A6 结果 | 审计链 → 这一行的「结果」（结局词 + 释义） | `outcome=blocked` 的结局词与一句释义 | 「阻断」+「被风险策略挡下，根本没到裁决」（英文 `Blocked` + `A risk policy stopped it before anyone was asked`） | `AuditChainPage.vue:1289-1296`（`meaningText`）；`labels.ts:321-324`（`keelbase.meaning.blocked`） |

## 执行前置与中止条件

1. 栈已起、`admin`（周敏 #1）能登录；打开的是**产物**那一份 UI（`dist-prod`）。
2. **ai1 侧有可用的模型/agent**。抽屉的提议来自模型；没有模型就提不出工具调用。
   - 此时**停**：六格记 `not-covered`，写明「界面无法发出该动作（无可用模型）」。
   - **不许**退回 `POST /ai/chat` 接口造行（父会话 2026-12-28 已否决「验接口不验界面」，且该路由按 D52 ① 已停用）。
3. 模型若把「删除项目」错路由成只读工具（如 `list_my_projects`），换一句更明确的说法重试一次；
   仍不提议 `delete_project`，同样记 `not-covered` 并点名「模型未提议该工具」。

## 造完后先核这条行

```sql
select id, action, tool, outcome, is_error, user_id, detail, authorization_basis, created_at
from ai_audit_logs where tool = 'delete_project' and outcome = 'blocked'
order by id desc limit 1;
```

期望：`outcome=blocked`、`detail like '% · intended object #%'`、`authorization_basis` 含
`"riskStrategy":"block"` 与 `"riskLevel":"R5"`；同一 `conversation_id` 下 `confirmation_requests`
与 `side_effects` 均为 0 行。

## 边界

- 本文件只做设计，未改代码、未起栈、未连库、未推送、未合并。
- 行形状断言直接取自 `scripts/run-audit-two-cases-scenarios.mjs`（本仓，2026-11 起 6/6 的阻断档门禁），
  不是从转述里抄的；该脚本走的是 `/ai/chat`，本次执行**只借用它的判据**，动作仍须经界面发起。
