# Q-18 待确认卡灌数 · 2026-12-29

## 结论

白天**可以**确认造卡路径，脚本已写好、未执行、未连库：
`scripts/seed-pending-confirmation.mjs`（默认 dry-run，`--apply` 才写库）。`node --check` 通过。

## 造卡路径（读码结论）

- 唯一写入方是宿主治理缝：`YudaoAi1ToolGovernor.hold()` 调
  `ConfirmationStore.create(principal, name, argsJson, riskLevel, IMMEDIATE, conversationId)`，
  写一行 `confirmation_requests`：`status='pending'`、`mode='immediate'`、
  `operator_id = String.valueOf(system_users.id)`、`created_at = now`。
  见 `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoAi1ToolGovernor.java:177-186`。
- `/ai/chat` 已停用（D52①），不能靠它造卡，所以直接写表。
- 助手面板读 `GET /ai/my/confirmations?status=pending`：
  `keelbase-ui/host-overlay/src/views/keelbase/assistant/AssistantPanel.vue:561`、
  `keelbase-ui/host-overlay/src/keelbase/governanceApi.ts:340`。
- 运行时 `ConfirmationStore.mine()`（keelbase4j-core 0.1.25）只返回同时满足三点的行：
  `mode='immediate'`、`operator_id` = 调用方 `system_users.id`、`created_at` 在 24 小时内
  （`MyConfirmationController` 传 86,400,000 ms；最多 50 行）。
- 卡字段来自 `ConfirmationItemView.item()`：`token / toolName / arguments / mode / riskLevel /
  status / createdAt / decidedAt`，pending 时 `expiresAt = created_at + 24h`。

## 卡片可见性依赖

| 依赖 | 值/说明 |
|---|---|
| 表 | `confirmation_requests`（keelbase4j-core 0.1.25 的 Flyway：V1 基础列、V3 `mode/approver_id/operator_identity`、V11 `conversation_id`） |
| `operator_id` | 登录人的 `system_users.id`（字符串）；本表**无租户列** |
| `mode` / `status` | 必须 `immediate` / `pending` |
| `created_at` | 必须晚于 now-24h；脚本 `--expires-in` 控制 `expiresAt` |
| `tool_name` | 必须在 `keelbase-ui/host-overlay/src/keelbase/labels.ts` 清单里才会译成读者语言；默认 `create_crm_customer`（已注册，`CrmCustomerTools.java:188/:267`） |
| `args_json` | 合法 JSON 对象，≤4000 字符；卡按 key/value 展示 |

## 晚上用法

```powershell
bash scripts/dev-up.sh                 # 19:00 后；起完 `bash scripts/dev-up.sh status` 应显示健康
node scripts/seed-pending-confirmation.mjs --apply --dsn "postgres://root:password@127.0.0.1:54329/ruoyi-vue-pro"
node scripts/seed-pending-confirmation.mjs --rollback-after=<journal 里的 maxIdBefore> --apply
```

`--apply` 先记 `max(id)`，回滚只删 `id > 该值`；`_run/q18-pending-<token>.json` 记精确 id 与 token。
DSN 可省，届时读 `PGPASSWORD`（dev-up 的默认口令见 `scripts/dev-up.sh` 的 `PG_PASSWORD`）。

### 造卡后核对（API）

```powershell
$body = @{ username='admin'; password='<admin-credential.mjs 的两种状态之一，或 KEELBASE_ADMIN_PASS>' } | ConvertTo-Json
$login = Invoke-RestMethod -Method Post -Uri http://127.0.0.1:48191/admin-api/system/auth/login `
  -Headers @{'tenant-id'='1'} -ContentType 'application/json' -Body $body
$h = @{ Authorization = "Bearer $($login.data.accessToken)"; 'tenant-id'='1' }
Invoke-RestMethod -Uri 'http://127.0.0.1:48191/ai/my/confirmations?status=pending' -Headers $h |
  Select-Object -ExpandProperty data | Where-Object token -like 'q18-seed-*'
```

宿主是 **48191**（`dev-up.sh` 的 `PORT`），不是旧场景脚本默认的 48080；运行时路由在根 `/ai/*`。

### Q-18 界面三步

1. 浏览器开 `http://127.0.0.1:48191`，登录同一账号，点顶栏机器人图标 → 卡上应出现
   「待我确认」、风险级与入参；工具名应显示为读者语言（`create_crm_customer` 不原样露注册名）。
2. 连点「拒绝」两次：第二次按钮应已禁用，**不出现**「裁决没有通过」类错误。
3. 过期卡：另跑一次 `--apply --expires-in=120`，开面板后在屏上等约 2 分钟，卡应出现
   「已过期」且两个按钮不可点。

## 边界与未核

- 卡片可见性**未在真栈核**（按令不执行、不连库）；晚上打开助手面板（顶栏机器人图标）验证，
  或直接看 `GET /ai/my/confirmations?status=pending` 是否列出本 token。
- 点「批准」会经 `GovernedExecutionEngine.performApproval` **真执行**该工具；Q-18 连点检查优先点
  「拒绝」。默认入参不保证通过 CRM 校验，批准可能得到执行错误（不是卡状态错误）。
- 过期卡只能演示「开屏后过期」（`--expires-in=120`）：超过 24h 的 pending 行会被 `mine()` 直接滤掉。
- 本脚本不写 `ai_audit_logs`，Q-18 的审计链判据不依赖这张卡。
