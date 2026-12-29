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

## 晚上用法（3 步）

```powershell
node scripts/seed-pending-confirmation.mjs --apply --dsn "postgres://root:…@127.0.0.1:54329/ruoyi-vue-pro"
node scripts/seed-pending-confirmation.mjs --apply --expires-in=120   # 可选：开屏 ~2 分钟后过期
node scripts/seed-pending-confirmation.mjs --rollback-after=<maxIdBefore> --apply
```

`--apply` 先记 `max(id)`，回滚只删 `id > 该值`；`_run/q18-pending-<token>.json` 记精确 id 与 token。

## 边界与未核

- 卡片可见性**未在真栈核**（按令不执行、不连库）；晚上打开助手面板（顶栏机器人图标）验证，
  或直接看 `GET /ai/my/confirmations?status=pending` 是否列出本 token。
- 点「批准」会经 `GovernedExecutionEngine.performApproval` **真执行**该工具；Q-18 连点检查优先点
  「拒绝」。默认入参不保证通过 CRM 校验，批准可能得到执行错误（不是卡状态错误）。
- 过期卡只能演示「开屏后过期」（`--expires-in=120`）：超过 24h 的 pending 行会被 `mine()` 直接滤掉。
- 本脚本不写 `ai_audit_logs`，Q-18 的审计链判据不依赖这张卡。
