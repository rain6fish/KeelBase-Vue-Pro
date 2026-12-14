# W16 `ps_*` Governance Boundary — Decision Sheet (2026-12-14) / W16 `ps_*` 治理边界——决定单（2026-12-14）

---

# Part I · English

## 1. Scope and method

This sheet answers three questions left by W16 and does not change code, commit or push:

1. Is the W16 residual content in `main` as `4fce2d6d03`, and what is `f8ce123545`?
2. What does a real HTTP request show for an administrator and an ordinary console user on current `main`?
3. With `keelbase.coverage.host-own-ai-path=true` explicitly set, can the eight `ps_*` tools still bypass governance? What are the bypass boundary, the impact, and two minimal fixes?

Method: `git` ancestry and tree comparison; static reading of the chat path, the MCP surface and the declaration guard; one real HTTP run on a dedicated stack built from a jar whose relevant classes are identical to `main`.

## 2. Item 1 — the residual is in `main` as `4fce2d6d03`; `f8ce123545` is not an ancestor

```
$ git merge-base --is-ancestor 4fce2d6d03 main; echo exit=$?
exit=0
$ git merge-base --is-ancestor f8ce123545 main; echo exit=$?
exit=1
$ git cherry main f8ce123545
+ f8ce12354555da52fbc1525a5bb23354f6a1237b
```

Both commits carry the same subject — *check the body ceiling before buffering and accept JSON-RPC responses* — and the same diffstat (2 files, 362 insertions, 25 deletions). They are the same change on two different bases:

- The tree of `4fce2d6d03` contains the super-administrator role check (`isSuperAdministrator`: 2 occurrences) and is byte-identical to `main`'s `YudaoMcpAuthGate.java` (`cmp` equal; `git log 4fce2d6d03..main -- <that file>` is empty).
- The tree of `f8ce123545` does **not** contain the role check (`isSuperAdministrator`: 0 occurrences). Its parent base predates the role-check merge.

So the residual (body ceiling before buffering, bounded chunked read, JSON-RPC response acceptance) is present in `main` through `4fce2d6d03`. The previous weekly report recorded it as "not in `main`"; that was wrong because it looked for `f8ce123545`. The delivery SHA to record is `4fce2d6d03`; `f8ce123545` itself is not an ancestor and must not be cited as the delivery.

## 3. Item 2 — real HTTP reading on current `main`

Stack: `yudao-server/target/yudao-server.jar` (548,940,115 bytes, 2026-12-11 08:48). Every relevant source file was last changed on or before 2026-12-10 23:32 — `YudaoChatToolGovernor` and `AiChatMessageServiceImpl` at `5592f77ecf`, `YudaoMcpAuthGate` at `4fce2d6d03`, `YudaoMcpGovernanceDeclarationGuard` at `ba7c787566`, `AiAutoConfiguration` at `95bed44cd1`, `PersonToolCallbacks` at `e71503a2fc`, `YudaoAiModuleSurfaceGuard` at `fd3c381293` — all before the jar was built, and no later commit touches them. So the jar's behaviour on these classes is `main`'s behaviour.

Datastore: dedicated `w16b-pg` / `w16b-redis` (ports 39991/39992), 212 tables. Host on port 48291, started in 101.8 s, with `spring.ai.mcp.server.enabled=true`, `protocol=streamable`, `keelbase.coverage.host-own-ai-path=true`. Accounts from the demo seed: `admin` (id 1) holds `common,super_admin`; `alex` (id 9003) holds `common` only. Tokens came from the real login API (`POST /admin-api/system/auth/login`, `tenant-id: 1`) and are redacted here.

| # | Request | Status | Response |
|---|---|---|---|
| a | `POST /mcp`, no `Authorization` | **401** | `WWW-Authenticate`; `missing the Authorization bearer token` |
| b | `POST /mcp`, `Bearer <admin>` + `initialize` | **200** | `Mcp-Session-Id` issued; JSON-RPC `initialize` result |
| c | `POST /mcp`, `Bearer <alex>` + `initialize` | **401** | `the bearer token does not name a super administrator` — no session |
| d | admin `tools/list` with the session | **200** | `{"tools":[]}` — **zero tools** |
| e | `POST /admin-api/ai/chat/message/send`, admin | **404** | host 404 envelope (`请求的路径不存在`) |
| f | admin `tools/call` `ps_get_all_persons` with the session | **200** | JSON-RPC error: `Unknown tool: invalid_tool_name` / `Tool not found: ps_get_all_persons` |

Reading c is the required non-administrator reading: the ordinary console user (`common` only) is refused with 401 after authentication, while the super administrator is admitted with 200. Reading d is the new fact: an MCP-enabled host on current `main` publishes zero tools, so the eight `ps_*` are not on the MCP surface at all. Reading f confirms the same at the call level. Reading e confirms the chat HTTP surface is off.

## 4. Item 3 — does `host-ai-path=true` let the eight `ps_*` bypass governance?

**No live bypass exists in this deployment.** `keelbase.coverage.host-own-ai-path` is a **coverage declaration**, not a governance switch: its only in-repository consumer is `YudaoMcpGovernanceDeclarationGuard`, and it neither wraps nor routes a tool call. Setting it `true` makes the guard step aside; it does not open a path by itself.

The three model-facing routes for the eight `ps_*` are all closed or governed:

1. **MCP surface — closed.** `AiAutoConfiguration.toolCallbacks` exists only while `spring.ai.mcp.server.enabled` is explicitly `false` (`AiAutoConfiguration.java:509-510`). With the MCP server on, Spring AI's aggregation sees zero `ToolCallback` / `List<ToolCallback>` / `ToolCallbackProvider` beans. The eight callbacks live in `PersonToolCallbacks`, a plain holder that is deliberately none of those shapes (`PersonToolCallbacks.java:9-21`), and the chat resolver falls back to it (`YudaoToolCallbackResolver.java:35-38`). Reading d measures the result: `tools: []`.
2. **Chat surface — governed but unreachable.** The eight callbacks reach a model only through `AiChatMessageServiceImpl.getToolCallbackListByRoleId` (`:403-446`), which wraps each resolved name with `ChatToolGovernor` when the bean is present (`:422-423`). In this deployment `YudaoChatToolGovernor` routes every call to `GovernedExecutionEngine`: five reads at R1 run and leave audit rows; three writes at R2 are disabled by default (`YudaoChatToolGovernor.java:87-88`, `:107-115`). The identity comes from the host directory, never from the caller (`:178-184`). But the AI HTTP surface is switched off at the host: `/admin-api/ai/**` answers 404 (D52 ①; `YudaoAiModuleSurfaceGuard`, registered for those paths at `YudaoAuditReaderWebConfig.java:133-134`), so this route cannot be exercised over HTTP in this deployment. Reading e measures the 404.
3. **Deployment catalogue — closed.** The eight adapters are registered as `ToolRegistry.Origin.HOST_ASSEMBLED` (`YudaoChatToolGovernor.java:141`), so `catalogue()` — the list every ai1 agent gets — does not gain them. Tests pin `tools.catalogue().isEmpty()`.

Therefore the premise "the eight `ps_*` still bypass governance under `host-ai-path=true`" holds only as a **latent regression risk**, not as a current hole. The boundary is where a bypass could reappear:

| Edge | Where | What re-opens it |
|---|---|---|
| E1 — ownership gap | `YudaoChatToolGovernor.govern` returns the raw delegate for any name not in `owned` (`:120-121`); `register` skips a name already present in the registry (`:138-140`) | Another component registers a `ps_*` name first; the chat path then hands the raw callback to the model |
| E2 — raw MCP-client callbacks | `AiChatMessageServiceImpl:428-443` adds `SyncMcpToolCallbackProvider` callbacks directly, never through the governor | The AI HTTP surface is re-enabled (reversing D52 ①) and a role carries `mcpClientNames` |
| E3 — declaration excuses a tool bean | `YudaoMcpGovernanceDeclarationGuard.afterSingletonsInstantiated` returns on `hostOwnAiPath` before checking tool beans (`:98-101`) | An MCP-on host publishes any `ToolCallback` bean while the declaration is `true`; the bean becomes directly callable over MCP |

Impact if an edge triggers: the five reads expose the 100 seeded person records to the model or caller; the three writes mutate the in-memory store. E3 additionally removes the engine, the identity check, the confirmation and the audit row; the only remaining gate is the MCP super-administrator gate, so the caller is privileged but unaudited. E1 and E2 require the AI HTTP surface to be re-enabled, which is a product decision.

## 5. Two minimal fixes

**Fix A — fail closed on a lost sample name (host side, one class, recommended).**
Add a static set of the eight sample names. In `YudaoChatToolGovernor.govern`, when the name is one of the eight but `owned` does not contain it, return a refusing callback instead of the delegate. One file plus one test. This closes E1 without touching upstream or changing the treatment of non-`ps_*` tools. It does not close E2 or E3.

**Fix B — implemented (2026-12-14).** `YudaoMcpGovernanceDeclarationGuard.afterSingletonsInstantiated` now checks `hasToolBearingBeans()` and refuses an MCP-on context that publishes any tool-bearing bean; the `hostOwnAiPath` early return is gone, so the declaration no longer exempts a bean. The refusal message says the declaration reports the gap but does not govern the path (`:104-125`). The two raised-declaration positives are flipped into refusals (`anEnabledServerPublishingAToolRefusesEvenWithTheDeclarationRaised`, `aMissingKeyWithTheDeclarationRaisedStillRefusesAPublishedTool`), and the zero-tool case now also covers the declaration raised. Reading: `Tests run: 22, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` across `YudaoMcpGovernanceDeclarationGuardTest` (8), `YudaoMcpToolSurfaceTest` (3), `YudaoChatToolGovernorContextTest` (2) and `YudaoChatToolGovernorTest` (9); `node scripts/check-ungoverned-tool-beans.mjs --whole-build` reports the one allowed upstream sample over 7,112 main-source files. This closes E3. It does not close E1 or E2.

Adjacent, not one of the two: wrap the raw MCP-client callbacks in `AiChatMessageServiceImpl:428-443` with the governor and fail closed when the governor is absent. This closes E2 but touches the upstream module's assembly, so under this task's stop condition it is design only.

## 6. Decision and recommendation

- **Fix A** was taken first: it is host-side, one class, no product semantics change, and it removes the only path by which a `ps_*` name can silently lose governance in the chat path.
- **Fix B** was taken after the user's ruling: `host-own-ai-path=true` no longer lets an MCP-on host publish a tool bean; the declaration reports the gap, it does not govern the path.
- Keep E2 as a named condition on any future decision to re-enable the AI HTTP surface (D52 ①).

**Fix A — implemented (2026-12-14).** `YudaoChatToolGovernor` now declares the eight names in `SAMPLE_TOOLS` (`:89-100`) and `govern` returns a `RefusedSampleTool` when a sample name is not in `owned` (`:145-147`); the refusal keeps the delegate's schema and answers with the engine's blocked sentence (`RefusedSampleTool`, `:338-358`). The new regression test `aSampleNameLostToAnotherRegistrarIsRefusedInsteadOfRunRaw` pre-registers a colliding `ps_get_all_persons`, then asserts the raw delegate is never handed back and the engine is never called. Reading: `Tests run: 9, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`. Both fixes are implemented; nothing is committed or pushed.

## 7. MCP default-off is unchanged

`yudao-server/src/main/resources/application.yaml:185-187` writes `spring.ai.mcp.server.enabled: false`. `YudaoMcpAuthWebConfig` installs the gate only when the key is `true` or missing (`:48`). `AiAutoConfiguration.toolCallbacks` exists only when the key is explicitly `false` (`:509-510`). With the default off, there is no MCP surface, no gate and no published tool. The W48 change and this task's readings do not alter that.

## 8. Boundaries of this sheet

- One machine, one datastore, no CI, no second reviewer.
- The real HTTP run used the 2026-12-11 jar; the relevant classes are unchanged between that build and `main` (verified per file), but the run did not rebuild from `main`'s tip.
- No mutating `ps_*` tool was called end-to-end; reading f is a refused lookup, not an execution.
- Tokens are redacted.
- The stack was stopped and the `w16b-pg` / `w16b-redis` containers removed; ports 39991, 39992 and 48291 are free.

---

# Part II · 中文

## 1. 范围与方法

本单回答 W16 留下的三个问题，不改代码、不提交、不推送：

1. W16 残余内容是否已以 `4fce2d6d03` 进入 `main`，`f8ce123545` 又是什么？
2. 在当前 `main` 上，管理员与普通控制台用户的真实 HTTP 读数是什么？
3. 显式设置 `keelbase.coverage.host-own-ai-path=true` 时，八个 `ps_*` 工具是否仍能绕过治理？绕过边界、影响面与两种最小修法各是什么？

方法：用 `git` 核对祖先关系与树内容；静态阅读聊天路径、MCP 面与覆盖声明守卫；在一套专用栈上取一次真实 HTTP 读数，所用 jar 的相关类与 `main` 一致。

## 2. 第 1 件事——残余内容已以 `4fce2d6d03` 入 `main`，`f8ce123545` 不是祖先

```
$ git merge-base --is-ancestor 4fce2d6d03 main; echo exit=$?
exit=0
$ git merge-base --is-ancestor f8ce123545 main; echo exit=$?
exit=1
$ git cherry main f8ce123545
+ f8ce12354555da52fbc1525a5bb23354f6a1237b
```

两条提交的标题相同——*MCP 闸先判正文上限再缓冲，并放行 JSON-RPC 响应*——diffstat 也相同（2 个文件、362 行新增、25 行删除）。它们是同一处改动落在两个不同的基线上：

- `4fce2d6d03` 的树含超管角色判据（`isSuperAdministrator` 出现 2 次），且其 `YudaoMcpAuthGate.java` 与 `main` 的该文件逐字节相同（`cmp` 相等；`git log 4fce2d6d03..main -- <该文件>` 为空）。
- `f8ce123545` 的树**不含**角色判据（`isSuperAdministrator` 出现 0 次），其父基线早于角色校验那次合入。

故残余内容（先判正文上限再缓冲、块传输读取加上界、放行 JSON-RPC 响应）是通过 `4fce2d6d03` 存在于 `main` 的。周报曾把它记成「未入 `main`」，那是因为按 `f8ce123545` 去找。应记录的交付 SHA 是 `4fce2d6d03`；`f8ce123545` 本身不是祖先，不得作为交付 SHA 引用。

## 3. 第 2 件事——当前 `main` 的真实 HTTP 读数

栈：`yudao-server/target/yudao-server.jar`（548,940,115 字节，2026-12-11 08:48）。相关源码文件的最后改动都在 2026-12-10 23:32 或更早——`YudaoChatToolGovernor` 与 `AiChatMessageServiceImpl` 在 `5592f77ecf`、`YudaoMcpAuthGate` 在 `4fce2d6d03`、`YudaoMcpGovernanceDeclarationGuard` 在 `ba7c787566`、`AiAutoConfiguration` 在 `95bed44cd1`、`PersonToolCallbacks` 在 `e71503a2fc`、`YudaoAiModuleSurfaceGuard` 在 `fd3c381293`——都早于打 jar 的时间，且之后没有提交动过它们。故这些类在 jar 里的行为就是 `main` 的行为。

数据存储：专用 `w16b-pg` / `w16b-redis`（端口 39991/39992），212 张表。宿主在 48291 端口，101.8 秒启动，配置为 `spring.ai.mcp.server.enabled=true`、`protocol=streamable`、`keelbase.coverage.host-own-ai-path=true`。账号取自演示种子：`admin`（id 1）持 `common,super_admin`；`alex`（id 9003）仅持 `common`。令牌来自真实登录接口（`POST /admin-api/system/auth/login`，`tenant-id: 1`），此处已抹去。

| # | 请求 | 状态 | 响应 |
|---|---|---|---|
| a | `POST /mcp`，无 `Authorization` | **401** | 带 `WWW-Authenticate`；`missing the Authorization bearer token` |
| b | `POST /mcp`，`Bearer <admin>` + `initialize` | **200** | 签发 `Mcp-Session-Id`；JSON-RPC `initialize` 结果 |
| c | `POST /mcp`，`Bearer <alex>` + `initialize` | **401** | `the bearer token does not name a super administrator`——未签发会话 |
| d | 管理员带会话 `tools/list` | **200** | `{"tools":[]}`——**零工具** |
| e | `POST /admin-api/ai/chat/message/send`，管理员 | **404** | 宿主 404 信封（`请求的路径不存在`） |
| f | 管理员带会话 `tools/call` `ps_get_all_persons` | **200** | JSON-RPC 错误：`Unknown tool: invalid_tool_name` / `Tool not found: ps_get_all_persons` |

读数 c 是本次要求的非管理员读数：普通控制台用户（仅 `common`）在通过认证之后仍被 401 拒绝，而超管被 200 放行。读数 d 是新事实：当前 `main` 上开 MCP 的宿主发布**零个**工具，八个 `ps_*` 根本不在 MCP 面上。读数 f 在调用层再次确认这一点。读数 e 确认聊天 HTTP 面已关停。

## 4. 第 3 件事——`host-ai-path=true` 下八个 `ps_*` 是否仍绕过治理？

**本部署不存在活的绕过。** `keelbase.coverage.host-own-ai-path` 是一份**覆盖声明**，不是治理开关：本仓内它唯一的消费方是 `YudaoMcpGovernanceDeclarationGuard`，它既不包装、也不路由任何工具调用。把它设为 `true` 只是让守卫让开，本身并不打开一条路。

八个 `ps_*` 的三条面向模型的路径要么关闭、要么受治理：

1. **MCP 面——已关闭。** `AiAutoConfiguration.toolCallbacks` 仅在 `spring.ai.mcp.server.enabled` 显式为 `false` 时存在（`AiAutoConfiguration.java:509-510`）。开 MCP 时，Spring AI 的聚合看到的 `ToolCallback` / `List<ToolCallback>` / `ToolCallbackProvider` bean 均为零。八个回调放在 `PersonToolCallbacks` 里，那是一个刻意不属于这三种形状的普通 holder（`PersonToolCallbacks.java:9-21`），聊天解析器回退到它（`YudaoToolCallbackResolver.java:35-38`）。读数 d 量到的正是结果：`tools: []`。
2. **聊天面——受治理但不可达。** 八个回调只经 `AiChatMessageServiceImpl.getToolCallbackListByRoleId`（`:403-446`）到达模型；该处在 governor bean 存在时对每个解析出的名字做包装（`:422-423`）。本部署的 `YudaoChatToolGovernor` 把每次调用送进 `GovernedExecutionEngine`：五个读工具按 R1 执行并留下审计行；三个写工具按 R2 默认禁用（`YudaoChatToolGovernor.java:87-88`、`:107-115`）。身份取自宿主名录，从不由调用方自述（`:178-184`）。但 AI 的 HTTP 面在宿主处已关停：`/admin-api/ai/**` 答 404（D52 ①；`YudaoAiModuleSurfaceGuard` 为这些路径注册于 `YudaoAuditReaderWebConfig.java:133-134`），故本部署里这条路由无法经 HTTP 触发。读数 e 量到 404。
3. **部署目录——已关闭。** 八个适配器以 `ToolRegistry.Origin.HOST_ASSEMBLED` 注册（`YudaoChatToolGovernor.java:141`），故 `catalogue()`——每个 ai1 agent 拿到的那份清单——不会多出它们。测试钉住 `tools.catalogue().isEmpty()`。

因此「`host-ai-path=true` 下八个 `ps_*` 仍绕过治理」这一前提，只在**回归风险**的意义上成立，不是当下的洞。边界在于绕过可能在何处复活：

| 边界 | 位置 | 重新打开的条件 |
|---|---|---|
| E1——所有权缺口 | `YudaoChatToolGovernor.govern` 对不在 `owned` 里的名字原样返回 delegate（`:120-121`）；`register` 遇到注册表已存在的名字就跳过（`:138-140`） | 别的组件先注册了某个 `ps_*` 名字；聊天路径随后把原始回调交给模型 |
| E2——原始 MCP 客户端回调 | `AiChatMessageServiceImpl:428-443` 把 `SyncMcpToolCallbackProvider` 的回调直接加入，从不经 governor | AI HTTP 面被重新打开（逆转 D52 ①），且某个角色带 `mcpClientNames` |
| E3——声明为工具 bean 放行 | `YudaoMcpGovernanceDeclarationGuard.afterSingletonsInstantiated` 在检查工具 bean **之前**就因 `hostOwnAiPath` 返回（`:98-101`） | 开 MCP 的宿主在声明为 `true` 时发布了任意 `ToolCallback` bean；该 bean 便可在 MCP 上直接调用 |

若某条边界被触发：五个读工具会把 100 条种子人员记录暴露给模型或调用方；三个写工具会改动内存存储。E3 还会同时拿掉引擎、身份校验、确认与审计行，只剩 MCP 超管闸——调用方仍是特权方，但**无审计**。E1 与 E2 都需要先重新打开 AI HTTP 面，那是产品决定。

## 5. 两种最小修法

**修法 A——对丢失的示例名失败关闭（宿主侧，一个类，推荐）。**
增加一个包含八个示例名的静态集合。在 `YudaoChatToolGovernor.govern` 中，当名字属于这八个、但 `owned` 不含它时，返回一个拒绝回调，而不是 delegate。一个文件加一条测试。它关闭 E1，不碰上游，也不改变非 `ps_*` 工具的处理。它不关闭 E2、E3。

**修法 B——已实施（2026-12-14）。** `YudaoMcpGovernanceDeclarationGuard.afterSingletonsInstantiated` 现在检查 `hasToolBearingBeans()`，开 MCP 的上下文只要发布任何工具型 bean 就拒绝启动；`hostOwnAiPath` 的提前返回已删除，声明不再为 bean 豁免。拒绝文案写明：声明只上报缺口，不治理这条路径（`:104-125`）。两个抬高声明的正向用例翻成拒绝（`anEnabledServerPublishingAToolRefusesEvenWithTheDeclarationRaised`、`aMissingKeyWithTheDeclarationRaisedStillRefusesAPublishedTool`），零工具用例也覆盖了「声明为 true」这一格。读数：`Tests run: 22, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`，覆盖 `YudaoMcpGovernanceDeclarationGuardTest`（8）、`YudaoMcpToolSurfaceTest`（3）、`YudaoChatToolGovernorContextTest`（2）与 `YudaoChatToolGovernorTest`（9）；`node scripts/check-ungoverned-tool-beans.mjs --whole-build` 在 7,112 个生产源文件中仍只报那一个允许的上游示例。它关闭 E3，不关闭 E1、E2。

相邻但不计入这两种：把 `AiChatMessageServiceImpl:428-443` 里的原始 MCP 客户端回调也用 governor 包起来，并在 governor 缺席时失败关闭。它关闭 E2，但动到上游模块的装配，按本任务的停止条件只出设计。

## 6. 裁定与建议

- **修法 A** 先落：宿主侧、一个类、不改产品语义，且它移除了聊天路径里 `ps_*` 名字悄悄失去治理的唯一路径。
- **修法 B** 在用户裁定后落：`host-own-ai-path=true` 不再让开 MCP 的宿主发布工具 bean；声明只上报缺口，不治理路径。
- 把 E2 记为「日后若决定重新打开 AI HTTP 面（D52 ①）」的前置条件。

**修法 A——已实施（2026-12-14）。** `YudaoChatToolGovernor` 现在在 `SAMPLE_TOOLS` 里声明八个名字（`:89-100`），`govern` 在示例名不在 `owned` 里时返回 `RefusedSampleTool`（`:145-147`）；拒绝件保留 delegate 的 schema，并答引擎的「被拦住」那句话（`RefusedSampleTool`，`:338-358`）。新增回归用例 `aSampleNameLostToAnotherRegistrarIsRefusedInsteadOfRunRaw` 先注册一个同名的 `ps_get_all_persons`，再断言原始 delegate 从未被交回、引擎从未被调用。读数：`Tests run: 9, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。两种修法均已落地；未提交、未推送。

## 7. MCP 默认关的结论不变

`yudao-server/src/main/resources/application.yaml:185-187` 写死 `spring.ai.mcp.server.enabled: false`。`YudaoMcpAuthWebConfig` 仅在该键为 `true` 或缺失时安装闸（`:48`）。`AiAutoConfiguration.toolCallbacks` 仅在该键显式为 `false` 时存在（`:509-510`）。默认关时没有 MCP 面、没有闸、也不发布任何工具。W48 的改动与本单读数都不改变这一点。

## 8. 本单边界

- 单机、单库、未跑 CI、无第二位复核人。
- 真实 HTTP 读数用的是 2026-12-11 的 jar；相关类与该次构建到 `main` 之间没有变化（逐文件核过），但不是从 `main` 最新提交重新构建的。
- 没有端到端调用任何会改数据的 `ps_*` 工具；读数 f 是一次被拒的查找，不是执行。
- 令牌已抹去。
- 栈已停、`w16b-pg` / `w16b-redis` 容器已删；39991、39992、48291 三个端口空闲。

## 9. 裁定：保留修法 B（2026-12-14）

**English.** The user ruled on 2026-12-14 to **keep 修法 B** as landed in `53b5c055`: an MCP-enabled host is refused at startup while it publishes any tool-bearing bean, and `keelbase.coverage.host-own-ai-path=true` no longer exempts that bean — the declaration reports the gap, it does not govern the path. The §6 item "B lands after the user's ruling" is therefore closed as ruled rather than pending; no code change follows from this ruling.

**中文。** 用户 2026-12-14 裁定**保留修法 B**，即 `53b5c055` 中已落地的形态：开 MCP 的宿主只要发布任何工具型 bean 即在启动时被拒，且 `keelbase.coverage.host-own-ai-path=true` 不再为其豁免——声明只上报缺口，不治理这条路径。§6 中「修法 B 在用户裁定后落」一项据此关闭为「已裁定」，不再待裁；本裁定不引起代码改动。
