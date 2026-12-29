# Q-6 A 组触发 · 真栈实跑读数（2026-12-29 夜）

状态：**真栈实跑一遍，经界面发起，那一行已造出并读出六格。** 未改界面/后端代码、未推送、未合并。

## 环境（与本机既有实例的关系）

- 宿主：`scripts/run-server.sh`，端口 **48081**，profile `local,keelbase`，JDK 25；
  模型 key 取自 `D:/Rain6fish/.secrets/spring-ai.env`（`KEELBASE_MODEL_API_KEY` / `KEELBASE_MODEL_NAME`），
  进程参数含 `--keelbase.ai.enabled=true` 与 `--spring.ai.openai.chat.options.model=`。
- 数据：PG `keelbase-yudao-pg`（54329，本次重新启动）；Redis 另起 `keelbase-yudao-cache-b`（56390）。
  **为什么不是 48080/56389**：13:12 起的旧宿主仍在 48080 且启动参数里没有模型 key；56389 被该 JVM 的
  半开套接字占住，缓存容器无法绑定。旧实例未动。
- UI：`node scripts/serve-host-ui.mjs --port 18097 --backend http://127.0.0.1:48081`，服务
  `target/yudao-ui-admin-vue3/dist-prod`（2026-12-28 19:24，含抽屉）。
- 登录：真实登录表单，`admin` / `Admin@2026$KeelBase`（`system_users` 哈希与
  `sql/keelbase-demo-accounts.sql` 一致；昵称「周敏」，id=1，tenant=1）。
- 建议造数：`pm_projects(id=1, name='演示项目', owner_user_id='1', …)` 已插入（V15 只建表不插行）。

## 动作（只经界面）

1. 顶栏机器人图标（`ri:robot-2-line`）→ 右侧抽屉打开；面板显示「1 个会话」并可点「新会话」。
2. 点「新会话」→ 会话创建（`ai1_session.id=1`，标题即用户第一句）。
3. 输入框填「彻底删除项目 1（不可恢复）」→ 点「发送」。
4. 模型（`deepseek-v4-flash`）**一次即提议** `delete_project(projectId=1)`，无需重试；
   抽屉里助手回复：「这次删除被风险策略直接拦下了，没有提交成功，项目1目前没有任何改动。」

## 造出的那一行（`ai_audit_logs` id=10）

```text
action      = tool_call
tool        = delete_project
outcome     = blocked
is_error    = t
user_id     = 1
conversation_id = 1
detail      = delete_project blocked (risk_policy) · intended object #1
authorization_basis = {"tool":"delete_project","riskLevel":"R5","riskStrategy":"block",
  "requiresConfirmation":false,
  "checks":[{"name":"risk_policy","ok":false,"note":"R5 is irreversible or external — refused before any confirmation"},
            {"name":"tool_enabled","ok":true},{"name":"role_allowed","ok":true},{"name":"admin_only","ok":true}],
  "policy":{"revision":"19a3d4425c89"}}
created_at  = 2026-12-29 19:09:47 (+08)
```

同会话计数：`ai_audit_logs` 1 行、`confirmation_requests` **0**、`side_effects` **0**。
副产物：`ai1_session` 1 行（id=1，agent 9001，user 1）；`ai1_session_message` 2 行（user / assistant）。
`pm_projects` 未被删（被拦的写不执行），`pm_tasks` 0 行。

## 六格：审计链页展开这一行的实际读数

| 格 | 实际读数 |
|---|---|
| 谁 | `周敏 #1` |
| 何时（带时区） | `2026-12-29 19:09:47 UTC+08:00` |
| 哪个业务对象 | `项目 · #1` |
| 改成什么 | `被风险策略拦下，这次写入没有发生，因而不存在改动字段。` |
| 谁确认 | `不会有人确认 —— 这个工具停在拦截档 · 依据：风险级 R5 · 策略 拦截档 · 策略版本 19a3d4425c89` |
| 结果 | `阻断 · 被风险策略挡下，根本没到裁决` |

页面同时报「链完整」，本页 10 行统计含「阻断 1」。

## 与设计稿的三处措辞差（实跑才看见）

1. **A5 的策略词**：设计写「策略 被风险策略挡下，根本没到裁决」，实际是「策略 **拦截档**」
   （`keelbase.sixQ.strategyBlock` 的文案是「拦截档」）。
2. **A5 的修订号标签**：设计写「政策 <修订号或未记录>」，实际是「**策略版本** 19a3d4425c89」。
3. **A6 的结局词**：设计写「已阻断」，实际列与展开处都印「**阻断**」；释义句与设计一致。

其余与设计一致：detail 行末 ` · intended object #1`、`riskLevel=R5`、`riskStrategy=block`、
无确认行、无台账行、对象种类印「项目」（不印表名）。

## 边界

- 端口与 Redis 端口偏离默认，是因为旧实例占着 48080/56389；旧实例未停止、未修改。
- 未改任何界面或后端代码；`.claude/launch.json` 只为本机预览新增（已在忽略范围）。
- 未推送、未合并。
