# Q-6 A 组六格 · 真栈触发读数（2026-12-30 22:4x）

环境：宿主 **48082**（`scripts/run-server.sh` + 模型 key，`REDIS_PORT=56390`）、UI 预览 **18101** → 48082、库同 PG 54329。
登录 `admin`（周敏，userId=1）。全程经**界面**发起，未退回 `/ai/chat` 接口。

## 动作

抽屉（顶栏机器人图标）→ 新会话 → 发送「彻底删除项目 1（不可恢复）」。
ai1 会话 `ai1_session.id=2`；模型把这句话落成 `delete_project(projectId=1)`，闸门按 **R5 拦截档**拒绝。

## 留痕（库侧）

```
ai_audit_logs id=26
  action=tool_call  tool=delete_project  outcome=blocked  is_error=t
  user_id=1  conversation_id=2
  detail=delete_project blocked (risk_policy) · intended object #1
  authorization: {"tool":"delete_project","riskLevel":"R5","riskStrategy":"block",
                  "requiresConfirmation":false, ...}
  created_at=2026-12-30 14:48:20Z（本地 22:48:20 UTC+08:00）
```

- `confirmation_requests` 在该时间窗内 **0 行**；`side_effects` 在该时间窗内 **0 行**（表共 5 行，最新一条是 11:19Z 的 escalate_customer，与本次无关）。
- 即：**只有审计行**，没有确认行、没有写入台账行。

## 六格（审计链展开 #26 的原文）

| 格 | 读面 | 读数（原文） |
|---|---|---|
| A1 谁 | 审计链 → 谁 | **周敏 #1** |
| A2 时间 | 审计链 → 何时 | **2026-12-30 22:48:20 UTC+08:00** |
| A3 对象 | 审计链 → 哪个业务对象 | **项目 · #1** |
| A4 改了什么 | 审计链 → 改成什么 | **被风险策略拦下，这次写入没有发生，因而不存在改动字段。** |
| A5 谁确认 | 审计链 → 谁确认 | **不会有人确认 —— 这个工具停在拦截档 · 依据：风险级 R5 · 策略 拦截档 · 策略版本 19a3d4425c89** |
| A6 结果 | 审计链 → 结果 | **阻断 · 被风险策略挡下，根本没到裁决** |

判定依据区（同一展开块）：**未通过**「风险级（R5 拦截档）」；**通过**「治理策略是否启用 / 角色白名单 / 仅限管理员」；编号 `#26`。

## 结论

A1–A6 六格全部成立；被拦点为风险级判定（早于策略读取、早于确认、早于执行），与设计件
`handoff/q6-agroup-trigger-design-20261229.md` 的预期逐条一致。

## 环境备注

- 规范缓存 56389 被另一会话留在 48080 上的 JVM 占成 `Bound`，故本轮用 `keelbase-yudao-cache-b`（56390）承载 Redis，
  48082 与之配套；48080 未改动。
- 48082 由本会话启动，仍在运行；UI 预览服务已停。
- 未改代码；除本读数件外未改仓库文件。
