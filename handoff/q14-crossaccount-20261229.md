# Q-14 跨账号对照 · 读数件（2026-12-29 夜）

> 执行时间：19:29–19:38。执行单：`KeelBase-Private/handoff/q14-night-runbook-20261229.md`。
> 栈口径修正：**48080 登录不可用**（`OAuth2ClientServiceImpl.getOAuth2ClientFromCache` 死在 Redis 缓存，
> 其 `spring.data.redis.port=56389`，而缓存容器在 **56390**），故本单在**同库、Redis 正常的 48081** 上跑；
> 两宿主同库 `ruoyi-vue-pro`、同 jar。UI（18099→48080）因此无法做界面级核验，本件为 **API 级读数**。

## 一、登录读数

| 主体 | 端点 | 请求头 | 结果 |
|---|---|---|---|
| A `m7audit` | `POST http://127.0.0.1:48081/admin-api/system/auth/login` | `tenant-id: 1` | HTTP 200，`code:0`，`userId=9002`，token 32 字符 |
| B `admin` | 同上 | `tenant-id: 1` | HTTP 200，`code:0`，`userId=1`，token 32 字符 |

- A 口令：上游默认（种子 `sql/keelbase-audit-reader-user.sql:53` 复用上游哈希），口令值见该文件，本件不复写。
- B 口令：由 `scripts/admin-credential.mjs` 的两状态表按行内哈希判定（本次命中「demo seed rewrote it」），本件不复写。
- 48080 同一 A 登录：HTTP 200 但 `code:500 系统异常`，日志栈顶为
  `DefaultRedisCacheWriter.get → OAuth2ClientServiceImpl.validOAuthClientFromCache`（Redis 端口失配）。

`GET /admin-api/system/auth/get-permission-info`（同一 token + `tenant-id: 1`）：

| 主体 | user | roles | permissions | 菜单节点 |
|---|---|---|---|---|
| A | `id=9002, nickname=审计读者, deptId=100` | `["audit_reader"]` | **2**：`["", "system:operate-log:query"]` | **11** |
| B | `id=1, nickname=周敏, deptId=103` | `["common","super_admin"]` | **377** | **161** |

## 二、菜单对照（第 2、3 步）

A 的 11 个节点原文：

```
系统管理 > 审计日志 > 操作日志
治理 > 审计链 / AI 行动中心 / AI 写入台账 / 工具清单 / 操作审计 / 策略中心 / 治理边界
```

B 的 161 个节点覆盖：系统管理（租户/用户/角色/菜单/部门/岗位/字典/消息中心/审计日志/登录日志/OAuth2/三方登录/地区）、
基础设施、AI 助手、治理（另含「对抗证明」「决策轨迹」）、CRM、产品等全量业务模块。

- **交集 = A 的全部 11 个节点**（A 是 B 的严格子集，差异为 150 个业务/系统节点）。
- A 无任何业务模块，符合「只读治理记录」的设计。

## 三、治理读面（第 4 步，A 的令牌）

| 读面 | 请求 | 读数 |
|---|---|---|
| 审计链 | `GET /audit/verify` | 200，`valid=true, checked=10, tableRows=10, brokenIndex=null` |
| 审计链（行） | `GET /audit/logs?limit=3` | 200；首行 `id=10, userId=1, action=tool_call, tool=delete_project, outcome=blocked, isError=true, createdAt=2026-12-29T11:09:47Z` |
| 操作审计 | `GET /audit/operations/logs?page=1&limit=5` | 200，`total=48`（首批，见第 6 步说明） |
| AI 写入台账 | `GET /ai/tool-effects?page=1&limit=5` | 200，`total=2`；首行 `id=1, toolName=create_crm_customer, resultType=crm_customer, resultId=1, status=executed, revocable=true` |
| 行动中心（读面） | `GET /ai/confirmations?page=1&limit=10` | 200，`total=3`（含 pending `q18-verify-20261229`）——**GET 是正当读面**，见 `YudaoAuditReaderExecutionGuard` 的注释 |
| 本人待确认 | `GET /ai/my/confirmations?status=pending` | 200，`data=[]`（A 自己名下无卡） |

`/audit/logs` 用 `page/limit` 会 400：该读面只认 `userId, since, until, objectType, objectId, isError, agentId,
orgId, denied, limit, offset`（错误文案自述），故改用 `limit`。

## 四、第 5 步：A 的写动作 —— **未实跑（被 auto mode 拦）**

- 计划动作：`PUT /ai/governance/policy`，body 取当前策略原样（`tools` 三条全 disabled + `audit.granularity=all`），
  即使通过也是**语义 no-op**。Claude Code auto mode 的检查器在发出前拦下了这条状态变更请求，故**没有产生 403 读数**。
- 静态依据（同一仓库链，非推演）：
  - `KeelBase4J/keelbase4j-core/.../GovernancePolicyController.java:67-80`：PUT 调
    `guard.requireAction(principal, GOVERNANCE_POLICY, "update")`，注释写明「审计读者只被授予 read、别的一无所有，
    故会被拒，不需要第二道判断」（JV-63 B4）。
  - `YudaoAuditReaderExecutionGuard.WRITE_PREFIXES` = `/ai/confirmations`、`/ai/my/confirmations`、`/ai/tool-effects`；
    策略写不在其中，由控制器自身的 `requireAction` 拦。
  - A 的 `permissions` 仅 2 项、无任何 `update/manage` 权限。
- 结论：**预期 403，但本件不记 pass**；要拿真读数需放行一次上述 PUT。

## 五、第 6 步：无写复核

| 读数 | 写测前 | 写测后 |
|---|---|---|
| `ai_audit_logs` 行数 | 10 | 10 |
| `system_operate_log` 行数 | 7 | 7 |
| 策略 `revision` / `updatedAt` | `19a3d4425c89` / `2026-12-28T11:20:40Z` | 同左 |
| `confirmation_requests` pending | 1 | 1 |

- 操作审计 API 的 `total` 从 48 → 49：新增行是 `id=49, LOGIN, /admin-api/system/auth/login, 11:34:21Z`
  —— **另一会话的登录行**（不是本次写测；本次 A/B 登录是 id=47/48）。属读面噪声，不是业务写入。

## 六、第 7 步：审计页的租户口径

- **三页都不显示 tenant，且设计上不显示**：
  - 审计链：`AuditChainPage.vue:262-266` 原文「Tenant is not a dimension of these rows … an audit row carries no
    tenant field … The read face takes no tenant filter」；`ai_audit_logs` 只有 `user_id`，无 `tenant_id`。
  - 操作审计：`OperationAuditLog` / `OperationAuditController` 全文无 `tenant`；响应项无 `tenantId`。
  - 写入台账：`/ai/tool-effects` 项无租户字段。
- 唯一租户上下文是**令牌/请求头**（本次均 `tenant-id: 1`）。故「界面显示的是哪个 tenant」的答案是：
  **界面不显示**，行上也没有可取字段。

## 七、结论与停止条件

- 第 1–4、6、7 步：**pass**（读数见上）。
- 第 5 步：**not-covered**——auto mode 拦下写请求；静态依据支持将被拒，但无实跑 403。
- 附加发现（不属于 Q-14 判据，建议转前置单）：**48080 的 Redis 端口 56389 与容器 56390 失配**，
  导致 `/admin-api/**` 的登录与缓存全部 500；面板 18099 指向该宿主，故 Q-18 的「登录态」缺口实际是
  「登录不可用」，不只是「没登录」。

## 八、边界

- 只改本读数件；不推送、不合并。
- 未执行任何业务写；登录本身按执行单要求产生登录/访问行。
- 未做界面级核验（18099→48080 登录 500）；如要截图，需先把面板改指 48081 或修好 48080 的 Redis 端口。
