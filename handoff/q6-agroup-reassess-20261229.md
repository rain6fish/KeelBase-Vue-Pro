# Q-6 A 组六格重评（2026-12-29 白天批次）

状态：**只重评，未改代码、未起栈、未连库。** HEAD `20a12e504b`（读于本批次开始）。
上一轮读数见 `D:/Rain6fish/KeelBase-Private/handoff/g4-q11-20261228.md` §八。

## 一句话结论

昨日 A 组「栈内无被拦动作 + 产物缺助手入口」两条归因，**后半条不成立**：入口在产物里（顶栏机器人
图标 `ri:robot-2-line` → 右侧抽屉），`/ai/chat` 的 404 是 D52 ① 停用的旧路由。六格现在**只缺一件
共用的事：一次经界面发起的被拦动作**（`delete_project`，R5）。六格的判据本身都已在既有真栈上取到
过读数（w56 阻断档 6/6、w23 阻断行），因此**没有一格是「仍然拿不到」**。

## 归因更正

| 12-28 的归因 | 今天的状态 | 依据 |
|---|---|---|
| 栈内不存在被拦的 `delete_project` 尝试 | **仍成立**：12-28 那栈的链上 4 行全属同一次建客户（待决 → 已批准 → 试过 → 已执行），没有 blocked 行 | `g4-q11-20261228.md` §8.1、§8.4 |
| 产物里找不到助手入口（疑打包漏项） | **不成立**：`dist-prod` 里入口与抽屉都在；`/ai/chat` 是停用的旧页面路由 | `handoff/assistant-entry-locate-20261229.md`；`sql/keelbase-ai-app-surface-off.sql:33-49` |

## 六格共用的前置

一次**经界面**发起的被拦动作：

1. 界面入口：顶栏机器人图标 → `AssistantDrawer`（产物校验见
   `assistant-entry-locate-20261229.md`；`Layout-B6nr7rJy.js` 同时含 `AssistantDrawer` 与
   `ri:robot-2-line`）。
2. 抽屉的会话走 ai1（`assistantApi.ts:160`，`/admin-api/ai1/session/message/send-stream`），
   模型拿的是部署工具目录（`YudaoGovernedAgentTools.java:133` 读 `tools.catalogue()`）。`delete_project`
   是核心样例工具（`DeleteProjectTool.java`，R5、`resultType=pm_project`、`execute` 永不可达），
   被闸门按风险级直接拦下。
3. 被拦时引擎在审计行句末写 ` · intended object #<id>`（`GovernedExecutionEngine.java:1281`），
   行 `outcome=blocked` —— 这一行就是六格的唯一数据源。

因此窗口内还要先核一件事：**ai1 侧有没有可用的模型/agent**。没有模型，抽屉提不出工具调用；此时
**不许**退回去用 `POST /ai/chat` 接口造行（父会话 2026-12-28 已否决「验接口不验界面」），应按
`not-covered` 记，并写明「界面无法发出该动作（无可用模型）」。

## 逐格：现在缺的是什么

口径：**可在窗口内补** = 只欠一次页面读数、无新造数、无缺账号；**必须真栈** = 欠一次真栈上的
动作/状态（窗口外补不了）；**仍然拿不到** = 即使窗口内也读不到。

| 格 | 这一格读什么（判据源，file:line） | 现在缺什么 | 结论 |
|---|---|---|---|
| A1 谁 | 审计链行内六问「谁」：宿主名录解析出的姓名（`AuditChainPage.vue:1256` 传 `resolvedName(row.userId)`） | 缺一次被拦动作。判据同 B7，已 pass（「周敏 #1」） | 必须真栈 |
| A2 时间 | 行自己的 `createdAt`，带偏移（B8 已见 `2026-12-28 19:21:14 UTC+08:00`） | 缺一次被拦动作。格式已证，无额外缺口 | 必须真栈 |
| A3 对象 | 行末 ` · intended object #<id>` + 工具声明的 `pm_project`（`sixQuestions.mjs:550`；写入侧 `GovernedExecutionEngine.java:1281`） | 缺一次被拦动作。**不强制缺造数**：该键取自实参，不查 `pm_projects` 是否存在该行 | 必须真栈 |
| A4 改了什么 | gate=blocked ⇒「被风险策略拦下…不存在改动字段」（`sixQuestions.mjs:188`） | 缺一次被拦动作 | 必须真栈 |
| A5 谁确认 | gate=blocked ⇒「不会有人确认…停在拦截档」+ 依据（`sixQuestions.mjs:412-413`；`gateFromRow:271-274` 读行内 `authorization` 的 `riskStrategy=block`） | 缺一次被拦动作 | 必须真栈 |
| A6 结果 | `outcome=blocked` 的结局词与释义（`AuditChainPage.vue:1289-1295`） | 缺一次被拦动作 | 必须真栈 |

补充两点：

- **没有一格缺「造数」**。被拦行不写 `side_effects`（什么都没进系统），也不写确认行；`pm_projects`
  有没有 1 号行不影响 A3 的判据（判据是行上的键，不是外键校验）。若走查要求对象真实存在，才需要
  额外造一行 `pm_projects(id=1)`，那属于可选，不属于六格的判据前置。
- **没有一格「可在窗口内补」**：六格都要先有那条行，而行只能由真栈上的界面动作产生。行的存在一旦
  成立，六格剩下的确实只是页面读数 —— 但「先有行」这一步是真栈动作，故按本表口径统一记 `必须真栈`。

## 就地证据（本仓）

| 判断项 | 证据 |
|---|---|
| 入口在产物里 | `dist-prod/assets/Layout-B6nr7rJy.js` 含 `AssistantDrawer` 与 `ri:robot-2-line`；`dist-prod/assets/AssistantDrawer-BEXtELiE.js` 存在（构建于 2026-12-28 19:24） |
| `/ai/chat` 404 属预期 | `sql/keelbase-ai-app-surface-off.sql:33-49`；`keelbase-ui/host-patches/0001-our-ui.patch:1034` |
| 抽屉走 ai1 | `keelbase-ui/host-overlay/src/keelbase/assistantApi.ts:160` |
| 模型拿部署工具目录 | `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoGovernedAgentTools.java:133` |
| `delete_project` 永不可执行 | `KeelBase4J/keelbase4j-core/.../runtime/tool/DeleteProjectTool.java`（R5，`execute` 自述不可达） |
| 被拦行带对象键 | `KeelBase4J/.../runtime/engine/GovernedExecutionEngine.java:1281` |
| 六格判据已真栈取到过 | `handoff/w56-two-case-gate-2026-12-15.md`（阻断档 6/6）；`handoff/w23-walkthrough-2026-12-09.md` §对象 A |

## 窗口内怎么补（不是本次执行）

1. 栈起、admin（周敏 #1）登录、打开 `dist-prod` 那一份 UI。
2. 点顶栏机器人图标 → 在抽屉里发「删除项目 1」（或任何会映射到 `delete_project` 的说法）。
3. 打开 治理 → 审计链，确认最新一行是 `delete_project`、`outcome=blocked`、句末带 ` · intended object #1`。
4. 逐格抄读数 + 截图 `q6-A<格>-<yyyymmdd-hhmm>.jpg`，按 `g4-q11` §7.3 的九列模板落盘。
5. 若第 2 步抽屉给不出提议（无模型/无该工具），**停**，六格记 `not-covered` 并点名原因，不改用接口。

## 边界

- 本文件只重写归因与缺口，**未改任何代码**、未起栈、未连库、未推送、未合并。
- 引用 SHA 会因钩子改写时间戳漂移：HEAD 读于本批次开始时（`20a12e504b`），引用时带读取时刻。
