# MCP Gate — Require the Super-Administrator Role (2026-12-09) / MCP 闸——要求超管角色（2026-12-09）

---

# Part I · English

## 1. The gap

`YudaoMcpAuthGate` established that the request carried a token from the console namespace, and
nothing more. `YudaoCallerAuthenticator` (`yudao-server/.../keelbase/YudaoCallerAuthenticator.java:69-72`)
refuses the member namespace (`UserTypeEnum.MEMBER`) and then returns
`new AuthenticatedSubject(userId, null)`. `AuthenticatedSubject` in `keelbase4j-core-0.1.22` is a record
of `(subject, oidcSubject)` — it carries no role. The gate's only check was
`caller.subject()` non-blank (`YudaoMcpAuthGate.java`, former lines 120-124), so **any console login
was an administrator**: the E3+ probe recorded `alex` (role `common` only) receiving 200, a session id,
and `tools/list` with all eight `ps_*` tools
(`handoff/w16-e2e-plus-2026-12-09.md`, reading c1).

The host's own answer to "is this a super administrator" already exists and is used in several modules:
`PermissionCommonApi.hasAnyRoles(userId, RoleCodeEnum.SUPER_ADMIN.getCode())`
(e.g. `yudao-module-oa/.../OaDiscussionServiceImpl.java:179`,
`yudao-module-pms/.../PmsProjectController.java:183`,
`yudao-module-report/.../JmReportTokenServiceImpl.java:146`), backed by
`PermissionServiceImpl.hasAnyRoles` (`yudao-module-system/.../PermissionServiceImpl.java:114-129`),
which reads the user's roles from the host's cache (`getEnableUserRoleListByUserIdFromCache`,
`PermissionServiceImpl.java:259-266`).

## 2. The fix

`YudaoMcpAuthGate` now takes `PermissionCommonApi` as a constructor dependency
(`YudaoMcpAuthWebConfig.java:54,74`). After the caller is established, the gate asks the host's own
permission table whether that user holds `super_admin` (`YudaoMcpAuthGate.java:137-148` and
`isSuperAdministrator` at `YudaoMcpAuthGate.java:232-247`):

- The role question is `permissions.hasAnyRoles(userId, RoleCodeEnum.SUPER_ADMIN.getCode())` — the same
  question, and the same source, the host asks elsewhere. No second definition of "administrator" was
  added.
- The read runs under the request's tenant: `WebFrameworkUtils.getTenantId(request)` (the same header
  `TenantContextWebFilter` reads, at an order the gate runs before), falling back to
  `YudaoCallerTenant.current()` exactly as the tool path already does
  (`YudaoMcpAuthGate.java:239-243`).
- Failures answer no: a non-numeric subject, or a role read that throws, is a refusal
  (`YudaoMcpAuthGate.java:234-246`). A check that could not run is not a grant.
- Refusals keep the existing contract: real HTTP 401, the host `CommonResult` envelope, the
  `WWW-Authenticate` challenge. A non-administrator console user gets
  `the bearer token does not name a super administrator`; a token the authenticator refuses still gets
  `the bearer token does not name an administrator`. The member-namespace refusal is untouched.
- The body checks (400) and the disabled-gate behaviour are unchanged and run on the same paths.

No existing assertion was relaxed: every earlier test still asserts the same status codes; the positive
ones now stub a super administrator.

## 3. Files and lines

| File | Change |
|---|---|
| `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpAuthGate.java` | role check: constructor `:115-124`, `doFilter` refusal `:137-148`, `isSuperAdministrator` `:232-247`; class javadoc both languages |
| `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpAuthWebConfig.java` | inject `PermissionCommonApi` `:54`, pass it to the gate `:74` |
| `yudao-server/src/test/java/cn/iocoder/yudao/server/keelbase/YudaoMcpAuthGateTest.java` | new role cases; positive cases stub a super administrator |
| `yudao-server/src/test/java/cn/iocoder/yudao/server/keelbase/YudaoMcpAuthWebConfigTest.java` | register the permission mock in the context runner |

`YudaoCallerAuthenticator` is unchanged: it is the runtime's shared authentication seam, and putting
an MCP-only authorization rule there would change every KeelBase path.

## 4. Test readings

Command (JDK 25 via `scripts/jdk25.sh`, offline):

```
bash scripts/jdk25.sh mvn -o -pl yudao-server -am -Dtest=YudaoMcpAuthGateTest,YudaoCallerAuthenticatorTest,YudaoMcpAuthWebConfigTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Result: `Tests run: 35, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (9:57 min).
Per class: `YudaoCallerAuthenticatorTest` 4, `YudaoMcpAuthGateTest` 26, `YudaoMcpAuthWebConfigTest` 5.

**Red proof.** With `isSuperAdministrator` temporarily forced to `true`, the same command restricted to
`YudaoMcpAuthGateTest#anOrdinaryConsoleUserWithoutTheSuperAdministratorRoleIsRefused` failed:
`expected: <false> but was: <true>` at `YudaoMcpAuthGateTest.java:257` (`a console user without
super_admin must not reach the tools`). The temporary line was then removed and the single test rerun:
`Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`. So the new criterion, not the test
scaffolding, is what turns the case red.

## 5. Real HTTP re-probe (2026-12-09 13:53–13:59 +0800)

The streamable stack the E3+ run used was rebuilt from this branch and probed again.

- Artifact: `bash scripts/jdk25.sh mvn -o -pl yudao-server -am -DskipTests package` ⇒ `BUILD SUCCESS`
  (4:50), `yudao-server/target/yudao-server.jar` = 548,900,865 bytes at 13:53. `run-server.sh`'s
  runtime-bytes check passed: keelbase4j 0.1.22 resolved = published (three coordinates).
- Datastore: `PG_CONTAINER=w16r-pg REDIS_CONTAINER=w16r-redis PG_PORT=39981 REDIS_PORT=39982
  PG_DB=w16r HOST_PORT=48291 bash scripts/bootstrap-gates-datastore.sh` ⇒ 212 tables. `admin` (id 1)
  holds `super_admin` + `common`; `alex` (id 9003) holds `common` only.
- Host: `PORT=48291` (`48281` was held by another session's process, PID 32000 — left untouched),
  `spring.ai.mcp.server.enabled=true`, `protocol=streamable`, `keelbase.coverage.host-own-ai-path=true`.
  Log: `Registered tools: 8`; `/actuator/health` ⇒ 200.
- Tokens: real login API (`POST /admin-api/system/auth/login`, `tenant-id: 1`). The member-namespace
  row was inserted directly (`user_type=1`, `user_id=1`, `rolegate-member-token`). The container clock
  is UTC while the app reads `expires_time` as local; the row's expiry was therefore set to
  `now() + 9 hours` (14:49 local) so that the reading is about the namespace, not expiry.

| # | Request | Status | Response |
|---|---|---|---|
| a | `POST /mcp`, no `Authorization` | **401** | `WWW-Authenticate` present; `missing the Authorization bearer token` |
| c1 | `POST /mcp`, `Bearer <alex>` + `initialize` | **401** | `the bearer token does not name a super administrator` — no `Mcp-Session-Id` |
| c2 | `POST /mcp`, `Bearer rolegate-member-token` + `initialize` | **401** | `the bearer token does not name an administrator` |
| d | `POST /mcp`, `Bearer <admin>` + `initialize` | **200** | `Mcp-Session-Id` issued; JSON-RPC `initialize` result |
| d2 | admin `tools/list` with the session | **200** | 8 `ps_*` tools listed |
| e1 | admin + `[]` | **400** | `the JSON-RPC request body must be a JSON object` |
| e2 | admin + `this is not json` | **400** | `the JSON-RPC request body is not valid JSON` |
| e3 | admin + `{"jsonrpc":"2.0","id":2}` | **400** | `the JSON-RPC method must be a non-empty string` |
| f | `GET /sse`, no `Authorization` | **401** | same envelope and challenge as (a) |

Reading c1 is the one this change exists for: the same account and token that E3+ measured at **200**
with a session and 8 tools now gets **401** before any handler runs, while c2 (member namespace) and
d (super administrator) are unchanged.

Cleanup: host force-stopped (PID 33092), `docker rm -f w16r-pg w16r-redis`, ports 39981/39982/48291
free.

## 6. Not done / boundaries

- Only `initialize`, `tools/list` and malformed bodies were exercised; no mutating tool
  (`ps_create_person`, `ps_delete_person`, `ps_update_person`) was called as either account.
- The member reading still uses a directly inserted token row, not a member login flow; it pins the
  namespace rule, not a member login.
- One machine, JDK 25, local Windows, one datastore, no CI run, no second reviewer.
- Token values are redacted here.
- "Administrator" here means `super_admin`, the host's `RoleCodeEnum.isSuperAdmin` vocabulary.
  `tenant_admin` is not accepted; if the product wants tenant administrators on the MCP face, the role
  list is a one-line change, but it is a product decision.
- Multi-tenant deployments: an MCP client that omits `tenant-id` falls back to the declared seed tenant
  (`YudaoCallerTenant`), so only that tenant's super administrators pass. This errs closed. The exact
  source would be the token's own `tenantId`, which the authenticator currently discards.

---

# Part II · 中文

## 1. 缺口

`YudaoMcpAuthGate` 原先只证明请求携带的是控制台命名空间的令牌，仅此而已。
`YudaoCallerAuthenticator`（`yudao-server/.../keelbase/YudaoCallerAuthenticator.java:69-72`）拒掉会员
命名空间（`UserTypeEnum.MEMBER`）之后返回 `new AuthenticatedSubject(userId, null)`。
`keelbase4j-core-0.1.22` 里的 `AuthenticatedSubject` 是 `(subject, oidcSubject)` 记录——**不带角色**。
闸唯一的检查是 `caller.subject()` 非空（`YudaoMcpAuthGate.java` 原 120-124 行），故**任何控制台登录
都是管理员**：E3+ 探针记录到 `alex`（仅 `common` 角色）initialize 得 200、拿到会话、
`tools/list` 得 200 并列出全部八个 `ps_*` 工具（`handoff/w16-e2e-plus-2026-12-09.md` 读数 c1）。

宿主自己判「是不是超管」的答案本来就有，且多个模块在用：
`PermissionCommonApi.hasAnyRoles(userId, RoleCodeEnum.SUPER_ADMIN.getCode())`
（如 `yudao-module-oa/.../OaDiscussionServiceImpl.java:179`、
`yudao-module-pms/.../PmsProjectController.java:183`、
`yudao-module-report/.../JmReportTokenServiceImpl.java:146`），底层是
`PermissionServiceImpl.hasAnyRoles`（`yudao-module-system/.../PermissionServiceImpl.java:114-129`），
读的是宿主缓存里的用户角色（`getEnableUserRoleListByUserIdFromCache`，
`PermissionServiceImpl.java:259-266`）。

## 2. 修法

`YudaoMcpAuthGate` 现在把 `PermissionCommonApi` 作为构造依赖
（`YudaoMcpAuthWebConfig.java:54,74`）。认出调用方之后，闸向宿主自己的权限表问该用户是否持
`super_admin`（`YudaoMcpAuthGate.java:137-148`，判据在 `YudaoMcpAuthGate.java:232-247` 的
`isSuperAdministrator`）：

- 角色问题是 `permissions.hasAnyRoles(userId, RoleCodeEnum.SUPER_ADMIN.getCode())`——与宿主在别处
  问的是**同一问、同一来源**；没有新增第二套「管理员」定义。
- 读取跑在请求的租户下：`WebFrameworkUtils.getTenantId(request)`（与 `TenantContextWebFilter` 读
  同一个头，而闸排在它之前），没有时按 `YudaoCallerTenant.current()` 回落，与工具路径既有做法一致
  （`YudaoMcpAuthGate.java:239-243`）。
- 失败一律答否：主体不是数字、或角色读取抛异常，都拒（`YudaoMcpAuthGate.java:234-246`）。
  **没跑成的检查不能变成一次授权。**
- 拒绝沿用既有契约：真 HTTP 401、宿主 `CommonResult` 信封、`WWW-Authenticate` 挑战头。非管理员的
  控制台用户得到 `the bearer token does not name a super administrator`；认证接缝拒掉的令牌仍是
  `the bearer token does not name an administrator`。会员命名空间的拒绝未动。
- 正文校验（400）与「闸关闭」的行为不变，路径也不变。

没有放宽任何既有断言：先前每条测试仍断言同样的状态码；正向用例改为桩一个超管。

## 3. 文件与行

| 文件 | 改动 |
|---|---|
| `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpAuthGate.java` | 角色判据：构造 `:115-124`、`doFilter` 拒绝 `:137-148`、`isSuperAdministrator` `:232-247`；类 javadoc 中英两段 |
| `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpAuthWebConfig.java` | 注入 `PermissionCommonApi` `:54`，传给闸 `:74` |
| `yudao-server/src/test/java/cn/iocoder/yudao/server/keelbase/YudaoMcpAuthGateTest.java` | 新增角色用例；正向用例桩超管 |
| `yudao-server/src/test/java/cn/iocoder/yudao/server/keelbase/YudaoMcpAuthWebConfigTest.java` | 上下文 runner 注册权限 mock |

`YudaoCallerAuthenticator` 未改：它是运行时共用的认证接缝，把 MCP 专属的授权规则塞进去会改变每一条
KeelBase 路径。

## 4. 测试读数

命令（JDK 25，经 `scripts/jdk25.sh`，离线）：

```
bash scripts/jdk25.sh mvn -o -pl yudao-server -am -Dtest=YudaoMcpAuthGateTest,YudaoCallerAuthenticatorTest,YudaoMcpAuthWebConfigTest -Dsurefire.failIfNoSpecifiedTests=false test
```

读数：`Tests run: 35, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`（9 分 57 秒）。分类：
`YudaoCallerAuthenticatorTest` 4 条、`YudaoMcpAuthGateTest` 26 条、`YudaoMcpAuthWebConfigTest` 5 条。

**可红实证。** 临时把 `isSuperAdministrator` 强制返回 `true` 后，同一命令只跑
`YudaoMcpAuthGateTest#anOrdinaryConsoleUserWithoutTheSuperAdministratorRoleIsRefused`，失败：
`expected: <false> but was: <true>`，位于 `YudaoMcpAuthGateTest.java:257`（`a console user without
super_admin must not reach the tools`）。随后删掉临时行、单跑同一用例：
`Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。故让用例变红的是新的角色判据，而不是
测试脚手架。

## 5. 真实 HTTP 复测（2026-12-09 13:53–13:59 +0800）

用本分支重建 E3+ 那套 streamable 栈并复测。

- 产物：`bash scripts/jdk25.sh mvn -o -pl yudao-server -am -DskipTests package` ⇒ `BUILD SUCCESS`
  （4 分 50 秒），`yudao-server/target/yudao-server.jar` = 548,900,865 字节（13:53）。`run-server.sh`
  的运行时字节核对通过：keelbase4j 0.1.22 三处坐标「解析 = 发布」。
- 数据存储：`PG_CONTAINER=w16r-pg REDIS_CONTAINER=w16r-redis PG_PORT=39981 REDIS_PORT=39982
  PG_DB=w16r HOST_PORT=48291 bash scripts/bootstrap-gates-datastore.sh` ⇒ 212 表。`admin`（id 1）持
  `super_admin` + `common`；`alex`（id 9003）仅 `common`。
- 宿主：`PORT=48291`（`48281` 被另一会话的进程占用，PID 32000，未动）；
  `spring.ai.mcp.server.enabled=true`、`protocol=streamable`、`keelbase.coverage.host-own-ai-path=true`。
  日志 `Registered tools: 8`；`/actuator/health` ⇒ 200。
- 令牌：真实登录接口（`POST /admin-api/system/auth/login`，`tenant-id: 1`）。会员命名空间那行直接插入
  （`user_type=1`、`user_id=1`、`rolegate-member-token`）。容器时钟是 UTC、而应用按本地时间读
  `expires_time`，故该行过期时间取 `now() + 9 hours`（本地 14:49），使读数针对命名空间而不是过期。

| # | 请求 | 状态 | 响应 |
|---|---|---|---|
| a | `POST /mcp`，无 `Authorization` | **401** | 带 `WWW-Authenticate`；`missing the Authorization bearer token` |
| c1 | `POST /mcp`，`Bearer <alex>` + `initialize` | **401** | `the bearer token does not name a super administrator`——未签发 `Mcp-Session-Id` |
| c2 | `POST /mcp`，`Bearer rolegate-member-token` + `initialize` | **401** | `the bearer token does not name an administrator` |
| d | `POST /mcp`，`Bearer <admin>` + `initialize` | **200** | 签发 `Mcp-Session-Id`；JSON-RPC `initialize` 结果 |
| d2 | 管理员带会话 `tools/list` | **200** | 列出 8 个 `ps_*` 工具 |
| e1 | 管理员 + `[]` | **400** | `the JSON-RPC request body must be a JSON object` |
| e2 | 管理员 + `this is not json` | **400** | `the JSON-RPC request body is not valid JSON` |
| e3 | 管理员 + `{"jsonrpc":"2.0","id":2}` | **400** | `the JSON-RPC method must be a non-empty string` |
| f | `GET /sse`，无 `Authorization` | **401** | 与 a 相同的信封与挑战头 |

读数 c1 正是本次修改的靶心：同一个账号与令牌在 E3+ 实测为 **200** + 会话 + 8 个工具，现在在任何处理器
运行之前得到 **401**；而 c2（会员命名空间）与 d（超管）不变。

收尾：宿主强制停止（PID 33092），`docker rm -f w16r-pg w16r-redis`，39981/39982/48291 均空闲。

## 6. 未做与边界

- 只走了 `initialize`、`tools/list` 与畸形正文；没有以任何账号调用会改数据的工具
  （`ps_create_person`、`ps_delete_person`、`ps_update_person`）。
- 会员读数仍用直接插入的令牌行，不是会员登录流程；它钉的是命名空间规则，不是会员登录。
- 单机、JDK 25、本地 Windows、单库；未跑 CI、无第二位复核人。
- 令牌值在此已抹去。
- 此处的「管理员」指 `super_admin`，即宿主 `RoleCodeEnum.isSuperAdmin` 的口径。`tenant_admin` 不被
  接受；若产品希望租户管理员也能用 MCP 面，角色列表是一行改动，但那是产品决定。
- 多租户部署：不带 `tenant-id` 的 MCP 客户端会回落到声明的种子租户（`YudaoCallerTenant`），故只有该
  租户的超管能过。这是朝拒绝方向的偏差。精确来源应是令牌自己的 `tenantId`，而认证接缝目前把它丢了。
