# Q-18 待确认卡 · 真栈读数（2026-12-29 20:3x–20:5x）

环境：面板 18099 → 宿主 48080（Redis 已恢复 56389）→ PG 54329。账号 `admin`（userId=1，卡片的 `operator_id`）。
构建产物 `dist-prod` 为 2026-12-28 19:23；**早于** `0237b26`（面板 15s 时钟与读失败重试按钮），下述读数以该产物为准。

## 造卡

`node scripts/seed-pending-confirmation.mjs --apply --token q18-run-20261229`
→ 插入 **id=9**、`operator_id=1`、`mode=immediate`、`status=pending`、`R2`、`create_crm_customer`。
`GET /ai/my/confirmations?status=pending`（admin）列出该 token。

## 判据 1：卡片文案（无内部类型名）

抽屉（顶栏 20px 机器人图标）读到的卡片原文：

```
待确认  R2  新建客户
这次写入要用的入参
名称 Q18 seed customer   级别 A   来源 q18-seed
拒绝  批准
```

- 工具名显示为读者语言「新建客户」，**未出现**注册名 `create_crm_customer`。
- 入参三键完整。

## 判据 2：连点两次「拒绝」

- 第一次点击后按钮即 `disabled=true`（第二次点击发生在 80ms 后，读到的已是禁用态）。
- toast 只有「**已拒绝**」，**没有**「裁决没有通过」类错误。
- 库：`id=9` → `status=declined`、`decided_at=2026-12-29 12:42:01Z`，只结算一次。

## 判据 3：过期卡

- `--apply --expires-in=120` 造 `id=10`、token `q18-expire-20261229`。
- 服务端在到期时把行置为 `status=timeout`；`GET /ai/my/confirmations?status=pending` 随后为 **0** 行。
- 当前产物**没有** 15s 时钟（`0237b26` 未进该构建），卡停在屏上不会自己变；触发一次重画后显示
  「**已超时 —— 这笔请求不能再裁决了**」，**拒绝/批准均 disabled**。
- 判据成立，但依赖一次重画；修复后的产物应无需重画（未在本产物上验证）。

## 未覆盖

- 「读失败显示错误态、可重试」：重试按钮来自 `0237b26`，**不在**本产物里，本轮不记 pass。

## 回滚

```
--rollback-token=q18-expire-20261229  → deleted 1
--rollback-token=q18-run-20261229     → deleted 1
```

`confirmation_requests` 回到 4 行（id 1/2/7/8，均为 approved），与造卡前一致。

## 环境事件

运行中途 datastore（pg + 两个 cache）被另一会话整体停止，宿主随之退出；本轮重启容器与宿主后继续，造卡数据未丢。

## 补验：重建产物后的判据 3、4（2026-12-29 22:1x–22:3x）

- 重建：`bash scripts/build-host-ui.sh` → `dist-prod` 于 **22:19** 产出（exit 0）；新 `AssistantPanel` chunk 含
  `assistant.panel.cardsFailed` 与 `setInterval`（15s 时钟）。
- **读失败**：在页面内拦截 XHR 对 `/ai/my/confirmations` 的请求后开抽屉 → 显示
  「**刚才没能读到确认卡，故不显示卡片 —— 下面的列表可能少了写入。**」+「**刷新**」，**不显示旧卡**；
  恢复网络后点「刷新」→ 错误块消失、面板恢复正常（`beforeHasError=true → afterHasError=false`）。
- **过期卡（时钟）**：造 `--expires-in=120` 卡（**id=11**），开抽屉后在屏上等 ~125s、**全程不交互** →
  自动变为「**已超时 —— 这笔请求不能再裁决了**」，拒绝/批准均 `disabled`。
- 回滚：`--rollback-token=q18-clock-20261229` 删除 1 行；`confirmation_requests` 仍为 4 行（id 1/2/7/8）。
- 结论：判据 3、4 在新产物上均 **pass**；上一节的「未覆盖」不再适用。
