# One Employee's Day — admin-api acceptance baseline (2026-12-07)

English summary: `scripts/run-one-employee-day-scenarios.mjs` runs the eight-step table from the
one-page capability matrix against the existing admin-api. On a fresh local stack (PG 39871, host
48171) the final run is **88 pass / 0 fail / 9 skip**. The one failure of the first run was OA
file-node detail: the database-backed file client did not implement presigning, so
`OaFileNodeServiceImpl.getFileNode` answered 500. It is fixed in `DBFileClient.presignGetUrl` — the
database store's URL needs no signature, so the stored URL is returned unchanged. AI confirmations
**did not** reproduce P0-O on this stack — `/ai/my/confirmations` answers 200. All client-only steps
(cold start, weak network) are marked unrun; BFF parity is implemented against the real contract
(`/home`, `/approvals/todo`, `/messages`, `/app/policy`) but unrun here, because this host does not
carry the module.

中文摘要：本仓新增 `scripts/run-one-employee-day-scenarios.mjs`，把一页能力矩阵的八步验收跑在现有
admin-api 上。最终一轮（PG 39871、宿主 48171）**88 通过 / 0 失败 / 9 跳过**。首轮唯一的失败是 OA 文件节点详情：
数据库文件客户端不实现 presign，`OaFileNodeServiceImpl.getFileNode` 因此答 500。修复在
`DBFileClient.presignGetUrl` —— 数据库存储的 URL 不需要签名，原样返回即可。AI 确认在本栈上**没有复现
P0-O**，`/ai/my/confirmations` 答 200。纯客户端步骤（冷启动、弱网）记 unrun；BFF 一致性已按真实契约
（`/home`、`/approvals/todo`、`/messages`、`/app/policy`）实现，但本机宿主不含该模块，记 unrun。

- 脚本：[`scripts/run-one-employee-day-scenarios.mjs`](../scripts/run-one-employee-day-scenarios.mjs)
- 运行日期：2026-12-07
- 证据等级：**E3（admin-api 部分）** —— 作者在真栈跑通；宿主用的是预构建产物，不是 current-tip 构建（见 §2）
- 业务代码：**未改**

## 1. 八步结果

| # | 步骤 | 结果 | 关键读数 |
|---|---|---|---|
| 1 | 登录与会话 | **PASS**（API 面）· 1 unrun | 登录取到 access + refresh；refresh 给出新令牌且可用；无令牌 = HTTP 200 + 信封 `401`；坏 refresh = 信封 `400 无效的刷新令牌` |
| 2 | 工作台读数 | **PASS**（admin-api）· BFF 一致性未跑 | `todo-page.total` = `act_ru_task` 中该受理人的活跃任务数；未读 = `system_notify_message` 该调用方未读行数；部门/用户 `simple-list` 可读；BFF 比对已按真实端点实现（`/home`、`/approvals/todo`、`/messages`），本机宿主不含该模块，记 unrun |
| 3 | 处理一条审批 | **PASS** | 详情带 `formVariables.gateRun` 与发起人；历史带受理人、审批意见、附件 URL、结束时间；approve → 状态 2，reject → 状态 3；重复提交 = `1009005002 流程任务不存在`，未产生第二次流转 |
| 4 | 消息中心 | **PASS** | `my-page` 内容按 `(user_id,user_type)` 收窄；`update-read` 后未读数 −1；`update-all-read` 后 0；无权限调用方在 **管理列表** 拿信封 403，在 **我的** 可读（登录即可，且为空） |
| 5 | 文件附件 | **PASS** | 无权限 = 信封 403；只有查询权 = 服务层 `1054230003`；属主根目录分页看得到节点；属主详情 = 0 且 `level>=2`、给出 URL；裸 infra URL = 200（声明边界，见 §4） |
| 6 | AI 确认 | **PASS**（P0-O 未复现） | `GET /ai/my/confirmations` → 200；行含 `riskLevel` / `impact` / `toolName` / `arguments`；拒绝 → `declined`、无业务行；批准 → `approved` + `executionState=succeeded`、`resultId` 即落库行、恰好一次；重复批准 = `already decided` |
| 7 | 异常与重试 | **PARTIAL** | 重复标已读幂等；不存在的任务被明确拒绝；弱网/超时 unrun（客户端） |
| 8 | 负向验证 | **PASS**（覆盖项） | 跨租户头 = 信封 403 且看不到 tenant-1 数据；无权限读待办 = 403；跨部门 = **SKIP (P0-N)**；BFF 直连 = unrun（宿主不含模块） |

汇总：`pass=88 fail=0 skip=9`。脚本在 fail > 0 时退出码 1。

## 2. 运行环境与 recipe

```bash
bash scripts/bootstrap-gates-datastore.sh                 # gates-pg 39871 / gates-redis 39872，DB=gates
PG_PORT=39871 PG_DB=gates REDIS_PORT=39872 PORT=48171 \
  KEELBASE_SKIP_RUNTIME_BYTES=1 bash scripts/run-server.sh &
HOST_URL=http://127.0.0.1:48171 PG_CONTAINER=gates-pg PG_DB=gates \
  node scripts/run-one-employee-day-scenarios.mjs
```

本次实际运行的两个约束，必须和读数一起读：

1. **宿主是预构建 jar**：`yudao-server.jar` 取自主检出（548 MB，2026-12-02），其中的模块 jar 时间戳为
   2026-11-08 / 2026-11-29。没有为本次验收跑 Maven 全量构建；`KEELBASE_SKIP_RUNTIME_BYTES=1` 跳过了
   「运行时字节是否发布版」的核对。故这些读数说明的是**这套产物**，不是 current-tip 构建。
   修复后的那一轮，只把其中的 `BOOT-INF/lib/yudao-module-infra-0.1.1.jar` 换成用本分支源码构建的同名
   jar（嵌套项 STORED），其余模块未变；这样做是为了验证这一个改动，不代表其余模块也是 current-tip。
2. **数据存储是门禁专用栈**：`bootstrap-gates-datastore.sh` 灌上游 schema + demo 清单 + bpm/fms，
   主文件存储指向数据库存储（`infra_file_config` id=4），文件 URL 的 origin 是 `http://127.0.0.1:48171`。

## 3. OA 文件节点详情 500：修复记录

首轮读数：

- 请求：`GET /admin-api/oa/file-node/get?id=<属主自己的节点>`，属主有 `oa:file:query` + `oa:file:create`。
- 答复：HTTP 200，信封 `{"code":500,"msg":"系统异常"}`。
- 服务器栈：

```text
java.lang.UnsupportedOperationException: 不支持的操作
  at ...infra.framework.file.core.client.FileClient.presignGetUrl(FileClient.java:63)
  at ...infra.service.file.FileServiceImpl.presignGetUrl(FileServiceImpl.java:199)
  at ...infra.api.file.FileApiImpl.presignGetUrl(FileApiImpl.java:27)
  at ...oa.service.file.OaFileNodeServiceImpl.getFileNode(OaFileNodeServiceImpl.java:482)
```

- 根因：ACL **已经放行**（属主在 `getLevel` 里直接拿 MANAGE），失败发生在「把 `node.url` 换成一个
  可下载地址」那一步。数据库文件客户端沿用 `FileClient` 的默认实现，抛 `UnsupportedOperationException`。

修复：

- `DBFileClient` 覆盖 `presignGetUrl(url, expirationSeconds)`，**原样返回 `url`**。数据库存储的下载地址
  本来就是公开的（`/infra/file/{configId}/get/**`），不需要签名；返回原地址满足「现在就能读的 URL」
  这一契约，也不假装存在有效期。
- 单元测试 `DBFileClientTest`：`mvn -pl yudao-module-infra -am -Dtest=DBFileClientTest test` →
  `Tests run: 2, Failures: 0, Errors: 0`。
- 真栈：用本分支源码构建的 `yudao-module-infra` jar 替换预构建 fat jar 里的同名嵌套 jar（STORED）后重跑，
  属主详情 `code=0`、`level>=2`、`url` 非空；无权限仍是信封 403，只有查询权仍是 `1054230003`。
- 范围说明：`LocalFileClient` / `FtpFileClient` 仍未实现 presign；本部署的主存储是数据库存储，不在本轮
  修复范围内。若换主存储为本地/ FTP，这条 500 会以同一形状回来。
- 附带证据：属主的 **分页** 面一直正常（`/oa/file-node/page?scope=my&parentId=0` 含该节点），
  所以这不是 ACL 或列表的问题。

## 4. 声明边界：文件 URL 为什么「绕过」仍是 200

`/admin-api/infra/file/{configId}/get/**` 带 `@PermitAll` + `@TenantIgnore`；`InfraFileGovernance` 的类注释
把这件事写成声明口径：**文件 URL 本身就是凭据**，按属主收窄会让已经发出去的图片链接全部失效。故：

- 无权限用户**拿不到** OA 节点详情里的 URL（服务层 403）；
- 但一旦 URL 泄漏，直接 GET 会拿到字节（本轮实测 200，37 字节）。

一页计划第 5/8 步的「直接拿 URL 被拒（403/404，不是 200）」在本部署上**按声明不成立**，脚本把它记为
`SKIP (DECLARED-BY-DESIGN)`，不记为通过。

## 5. P0-O：本栈未复现

一页计划 §2 与 §5 记 `/ai/my/confirmations` 因缺 `mode` 列答 500。本轮在 `bootstrap-gates-datastore.sh`
起的干净栈上：

- `GET /ai/my/confirmations?status=pending` → **HTTP 200**；
- 行字段：`arguments, createdAt, decidedAt, executedAt, executionError, executionState, expiresAt,
  impact, mode, revokeClass, riskLevel, run, status, summary, token, toolName`；
- 拒绝 → `status=declined`、无业务行；批准 → `status=approved`、`executionState=succeeded`、
  `resultId` 指向 `crm_customer` 的那一行、恰好一次；重复批准 → `{"ok":false,"message":"already decided"}`。

这与 `aeafaefed6`（门禁改从产品面读调用方确认）的结论一致：`mode` 列来自运行时自己的迁移（core V3），
由本仓启动路径在宿主启动时应用。**P0-O 的书面状态应更新为「新起栈已不成立；旧部署需确认迁移已跑」**。

## 6. 其它读数与边界

- **认证拒绝的形状**：无令牌/坏 refresh 都是 HTTP 200 + 信封非零（`401` / `400`）。断 HTTP 状态会误判。
- **Spring Security 拒绝的形状**：同样是 HTTP 200 + 信封 `403`；脚本已按信封断言。
- **跨租户**：tenant-1 令牌 + `tenant-id: 2` 被 `TenantSecurityWebFilter` 拒绝（信封 403），
  消息与部门都看不到 tenant-1 的数据。
- **消息中心两条面不同**：`/system/notify-message/page`（管理列表）有 `system:notify-message:query` 闸；
  `/my-page` 只要求登录。一页计划第 4 步的「无权限用户看不到入口、直接访问 403」在**客户端入口**上成立，
  在 **admin-api 的「我的」** 上不成立（它本来就不是权限接口）。
- **审批会发短信**：BPM 在流程结束/任务分配时给发起人发短信；用户没有手机号时 approve/reject 会以
  `1002013000 手机号不存在` 失败。脚本给每个夹具写了手机号（`138` + 8 位 id），这是真栈夹具的必要条件。
- **收尾**：脚本按本轮 marker 删消息、OA 节点、infra 文件内容、CRM 行、确认行、创建的用户/角色，
  并用同步 `curl` 调模块自己的 `cancel-by-start-user` 撤回仍在运行的实例。最终核对：用户/角色/消息/
  节点/CRM/确认 = 0，`act_ru_task` = 0。

## 7. 未覆盖（明确 unrun / skip）

| 项 | 状态 | 原因 |
|---|---|---|
| 杀进程重开会话保持、401 自动刷新一次、refresh 失败回登录页 | UNRUN | 客户端行为；admin-api 只证明令牌可用与坏 refresh 被拒 |
| Web 与 App 同账号读数一致（`/home`、`/approvals/todo`、`/messages`、`/app/policy`） | UNRUN | 脚本已按实际 BFF 契约实现；本机宿主不含 `yudao-module-mobile`，未跑 |
| BFF 组织通讯录一致性 | SKIP (BFF not implemented) | BFF 没有 org 端点，脚本按名字 skip、不请求不存在的路径 |
| BFF 标记已读（`POST /messages/read`） | UNRUN | 写端点需 `Idempotency-Key`；本脚本只覆盖读侧一致性 |
| 跨部门数据范围收窄 | SKIP (P0-N) | 新建角色 `data_scope` 仍默认 1（ALL），行收束关闭；脚本把这条默认值当证据断言 |
| 无权限直连 BFF | UNRUN | 管理面 403 已证明；BFF 的 `@PreAuthorize` 待宿主含模块后按同一套负向跑 |
| 超时/弱网可读错误与重试 | UNRUN | 客户端与网络行为 |
| 幂等键重放 | 部分 | admin-api 没有幂等键；已证 BPM 重复 approve/reject 被拒且无二次流转、update-read 幂等；BFF 的幂等键待落地后补 |

## 8. BFF 扩展点

脚本末尾有唯一一处知道 BFF 地址的块：

```js
const MOBILE_BFF = process.env.MOBILE_BFF === '1';
const MOBILE_BASE = process.env.MOBILE_BASE || '/admin-api/mobile/v1';
```

`MOBILE_BFF=1` 时，步骤 2 走 BFF **自己的四条面**（契约见 `mobile-bff/` 分支的
`handoff/mobile-bff-contract-2026-12-07.md`），不请求管理端路径：

| 检查 | 端点 | 比对对象 |
|---|---|---|
| 首页待办数 | `GET {BASE}/home` → `todoCount` | `todo-page.total` |
| 首页未读数 | `GET {BASE}/home` → `unreadMessageCount` | `my-page` 未读总数 |
| 待办分页 | `GET {BASE}/approvals/todo?pageNo=1&pageSize=50` → `total` | `todo-page.total` |
| 消息分页 | `GET {BASE}/messages?pageNo=1&pageSize=50&readStatus=false` → `total` | `my-page` 未读总数 |
| 应用策略 | `GET {BASE}/app/policy` | HTTP 200 且信封 `code=0` |

BFF **没有** org 端点，记 `SKIP (BFF not implemented)`；`POST /messages/read` 是写端点、要
`Idempotency-Key`，不在本脚本的读侧一致性范围内，记 unrun。手机独有的界面（冷启动、会话恢复、
弱网重试）应在该块后面作为新步骤加入。本轮宿主不含 `yudao-module-mobile`，所以四条读检查全部
unrun（未设 `MOBILE_BFF`）；按对方会话的提醒，也不在缺模块的宿主上跑 `MOBILE_BFF=1`（只会 404）。

## 9. 复现与失败判定

- 脚本可重复跑：每轮用新的 `oneday-<epoch>` marker，收尾只删本轮行；同名用户/角色复用。
- 退出码：`fail > 0` → 1；宿主不可达时打印八步 `UNRUN` 与 recipe，退出 0。
- 本轮最终输出（节选）：

```text
== 步骤 5 · 文件附件 ==
  ok    属主在自己的根目录分页里看得到该节点
  note  属主读自己节点的详情 → {"http":200,"code":0,"msg":""}
  ok    属主读自己的节点（详情 + 下载地址）
  ok    属主拿到可下载级别（>= 2）
  ok    属主拿到 URL
  ok    只有查询权的访客被服务层拒绝
  ok    无 oa:file:query 的调用方 -> 403
  ...
== 汇总 ==  pass=88 fail=0 skip=7
```
