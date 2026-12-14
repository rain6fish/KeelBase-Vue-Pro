# BL-01 — Route A negative reading on the real stack (2026-12-14) / BL-01——路线 A 真栈负向读数（2026-12-14）

---

# Part I · English

## 1. Scope, SHAs, and the branch change that happened mid-run

This sheet takes the three real-stack readings BL-01 asks for, plus the static boundary gate, and records them against the exact SHA they describe. No source file is modified, committed or pushed.

Two SHAs matter, because `main` moved while the readings were being taken:

| Point | SHA | What it is |
|---|---|---|
| Reading-time HEAD (Route A) | `d877f30d0327d16f9378d04593a103e970d0d68e` | The guard hardening (`53b5c05517` / `8c2ef7d190`) is present through merges. An MCP-enabled host publishes no tool, and refuses to start when the context publishes any tool-bearing bean. |
| Current HEAD after the run (Route B) | `47f5eeb96eea24472678aadc187d27f0341bf213` | *feat(mcp): publish only governed tools over MCP — 路线 B*. The guard now refuses only **ungoverned** tool-bearing beans and admits a `GovernedPublisher`; the host publishes five governed read tools over MCP. Committed during this run (commit timestamp 23:40:16 +0800 is the repository's hook-rewritten time; the wall-clock landing was around 13:2x). |

The three BL-01 readings are therefore recorded twice: first against `d877f30d03`, where Route A is the design, and then against `47f5eeb96e`, which is what `main` is now. Section 7 states the consequence and the decision it leaves.

## 2. Environment and method

- Datastore: dedicated `bl01-pg` / `bl01-redis` containers (host ports 39951 / 39952), database `bl01`, loaded to **212 tables** by `scripts/bootstrap-gates-datastore.sh`.
- Host: port **48341**. Accounts from the demo seed: `admin` (id 1, `super_admin` + `common`) and `alex` (id 9003, `common` only). Tokens came from the real login API (`POST /admin-api/system/auth/login`, `tenant-id: 1`) and are redacted.
- Jar: built from the exact SHA inside an isolated `git worktree` at `C:/Users/6fish/AppData/Local/Temp/bl01/wt`, then run from that worktree. The shared checkout's `yudao-server/target/yudao-server.jar` was rebuilt to a thin 575 KB jar by another session at 13:01 while a second session was running a server from it; the isolated worktree avoided that contention. `KEELBASE_SKIP_RUNTIME_BYTES=1` was set because a fresh local build is not the published runtime (recorded as a boundary, not a behaviour change).
- MCP properties for the negative probe: `spring.ai.mcp.server.enabled=true`, `protocol=streamable`, `keelbase.coverage.host-own-ai-path=true`. To make the context **publish** a tool-bearing bean without touching source, the probe enabled Spring AI's MCP client (`spring.ai.mcp.client.enabled=true`, `spring.ai.mcp.client.toolcallback.enabled=true`) while excluding `McpClientAutoConfiguration`; that leaves Spring AI's `SyncMcpToolCallbackProvider` bean (`mcpToolCallbacks`) with an empty client list. This is a property-only deployment configuration.
- The `spring.autoconfigure.exclude` list from `application-local.yaml` had to be **replicated** in `SPRING_APPLICATION_JSON` whenever that key was overridden, because a property list replaces rather than merges the profile's list. The two failed attempts before this was understood are not used as readings.

## 3. Group 1 — MCP on and a tool-bearing bean published: the host refuses to start (Route A, `d877f30d03`)

Command (exact; `$EXCLUDES` is the fourteen classes from `application-local.yaml` plus `org.springframework.ai.mcp.client.common.autoconfigure.McpClientAutoConfiguration`):

```
EXCLUDES='org.springframework.boot.quartz.autoconfigure.QuartzAutoConfiguration,org.springframework.ai.vectorstore.qdrant.autoconfigure.QdrantVectorStoreAutoConfiguration,org.springframework.ai.vectorstore.redis.autoconfigure.RedisVectorStoreAutoConfiguration,org.springframework.ai.vectorstore.milvus.autoconfigure.MilvusVectorStoreAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeChatAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAgentAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeImageAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeVideoAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAudioSpeechAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAudioTranscriptionAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeRerankAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeEmbeddingAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeMultimodalEmbeddingAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAsyncToolCallingManagerAutoConfiguration,org.springframework.ai.mcp.client.common.autoconfigure.McpClientAutoConfiguration'

KEELBASE_SKIP_RUNTIME_BYTES=1 PG_PORT=39951 PG_DB=bl01 REDIS_PORT=39952 PORT=48341 \
SPRING_APPLICATION_JSON="{\"spring\":{\"autoconfigure\":{\"exclude\":\"$EXCLUDES\"},\"ai\":{\"mcp\":{\"server\":{\"enabled\":true,\"protocol\":\"streamable\"},\"client\":{\"enabled\":true,\"toolcallback\":{\"enabled\":true}}}}},\"keelbase\":{\"coverage\":{\"host-own-ai-path\":true}}}" \
timeout 300 bash scripts/run-server.sh > read1-final.log 2>&1; echo "exit=$?"
```

Reading: `exit=1`. The guard refuses during `afterSingletonsInstantiated`, before Tomcat starts.

- `read1-final.log:212` — the warning that cancels context refresh, beginning: *"Exception encountered during context initialization … java.lang.IllegalStateException: MCP server is enabled (spring.ai.mcp.server.enabled is true, or the key is absent and Spring AI's default is true) and the context publishes tool-bearing beans. The MCP server exposes those tool callbacks on a path that does not pass through the governance engine, so the host must not publish them. Remove the tool-bearing beans or keep the MCP server off. keelbase.coverage.host-own-ai-path does not exempt a tool-bearing bean: the declaration reports the gap, it does not govern the path."*
- `read1-final.log:229` — the same exception under `Application run failed`.
- `read1-final.log:232` — the frame `at cn.iocoder.yudao.server.keelbase.YudaoMcpGovernanceDeclarationGuard.afterSingletonsInstantiated(YudaoMcpGovernanceDeclarationGuard.java:113)`.

Conclusion: with MCP explicitly on and `keelbase.coverage.host-own-ai-path=true`, any published tool-bearing bean makes the host fail its launch. The old acceptance wording — "MCP on plus the declaration gives a `tools/list` with zero ungoverned tools" — now appears as a **startup refusal** whenever such a bean exists. The declaration does not exempt it.

## 4. Group 2 — MCP on with no tool-bearing bean: the host starts and publishes zero tools (Route A, `d877f30d03`)

Command:

```
KEELBASE_SKIP_RUNTIME_BYTES=1 PG_PORT=39951 PG_DB=bl01 REDIS_PORT=39952 PORT=48341 \
SPRING_APPLICATION_JSON='{"spring":{"ai":{"mcp":{"server":{"enabled":true,"protocol":"streamable"}}}},"keelbase":{"coverage":{"host-own-ai-path":true}}}' \
nohup bash scripts/run-server.sh > read2.log 2>&1 &
```

Startup evidence:

- `read2.log:192` — `Started YudaoServerApplication in 165.829 seconds`.
- `read2.log:179` — `SyncMcpToolProvider: No tool methods found in the provided tool objects: []`.

HTTP readings (all with `Content-Type: application/json`, `Accept: application/json, text/event-stream`, `tenant-id: 1`):

| # | Request | Status / headers | Body |
|---|---|---|---|
| a | `POST /mcp`, **no** `Authorization` | **401**, `WWW-Authenticate: Bearer realm="keelbase-mcp", error="invalid_token"` | `{"code":401,"data":null,"msg":"missing the Authorization bearer token"}` |
| b | `POST /mcp`, `Authorization: Bearer <admin, 32 chars>`, `initialize` | **200**, `Mcp-Session-Id: 0d1ff634-55c7-4023-b68a-a4aaa6ab33f2` | JSON-RPC `initialize` result, `serverInfo.name=yudao-mcp-server` |
| c | `POST /mcp`, `Authorization: Bearer <alex>`, `initialize` | **401**, same `WWW-Authenticate` | `{"code":401,"data":null,"msg":"the bearer token does not name a super administrator"}` |
| d | admin `tools/list` with the session | **200** | SSE frame `data:{"jsonrpc":"2.0","id":2,"result":{"tools":[]}}` |

The admin `tools/list` is the required reading: **zero tools**, hence zero ungoverned tools. Reading (c) is the ordinary-console-user control: authentication succeeds, the super-administrator check fails. Reading (a) shows the gate's own 401 envelope and challenge header.

## 5. Group 3 — is a `ps_*` path callable under Route A? No

With `tools/list` empty, every one of the eight `ps_*` names was called with `tools/call` using the admin session. Result: **HTTP 200** and a JSON-RPC error, not a 4xx and not an audit row.

```
ps_create_person        status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_create_person"}}
ps_get_person_by_id     status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_get_person_by_id"}}
ps_get_all_persons      status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_get_all_persons"}}
ps_update_person        status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_update_person"}}
ps_delete_person        status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_delete_person"}}
ps_search_by_job_title  status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_search_by_job_title"}}
ps_filter_by_sex        status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_filter_by_sex"}}
ps_filter_by_age        status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_filter_by_age"}}
```

`ai_audit_logs` held **0 rows** before and after the eight calls; the calls never entered the governance engine.

Conclusion: **under Route A no `ps_*` path is reachable**. The task's fallback wording applies: "路线 A 下不可达". The requested "4xx plus one refusal audit row" criterion has no subject here — the MCP handler rejects the name before any governance code runs, and the streamable transport answers HTTP 200 with a JSON-RPC `-32602` error. The evidence is the empty `tools/list`, `read2.log:179` (`No tool methods found … []`), the eight `Unknown tool` bodies above, and the zero audit rows.

## 6. Group 4 — the static boundary gate

Against a clean checkout of `d877f30d03`:

```
$ node scripts/check-ungoverned-tool-beans.mjs --whole-build
whole build: 1 tool @Bean(s) over 7112 main-source file(s)
  ALLOWED  yudao-module-ai/src/main/java/cn/iocoder/yudao/module/ai/framework/ai/config/AiAutoConfiguration.java:508  toolCallbacks()  — upstream's sample (see the header)
1 ok / 0 failed
exit=0
```

Against the current tree at `47f5eeb96e`:

```
$ node scripts/check-ungoverned-tool-beans.mjs --whole-build
whole build: 2 tool @Bean(s) over 7115 main-source file(s)
  ALLOWED  yudao-module-ai/src/main/java/cn/iocoder/yudao/module/ai/framework/ai/config/AiAutoConfiguration.java:508  toolCallbacks()  — upstream's sample (see the header)
  ALLOWED  yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpGovernedTools.java:77  mcpGovernedToolCallbacks()  — the governed publisher (every callback runs through the engine)
2 ok / 0 failed
exit=0
```

Both runs exit 0. The second allowed bean is Route B's governed publisher, which the gate allows by file, method and marker.

## 7. Current `main` after `47f5eeb96e` (Route B) — the same three readings re-taken

Route B changes what an MCP-enabled host does. Its guard refuses only **ungoverned** tool-bearing beans; a `GovernedPublisher` is admitted, and the host publishes five read tools whose callbacks execute through `GovernedExecutionEngine`. The readings below were taken on a jar built from `47f5eeb96e` in the same isolated worktree.

### 7.1 Ungoverned bean still refuses the launch

The same command as §3 (MCP client provider published, `host-own-ai-path=true`) gives `exit=1`, and the refusal now names the bean:

- `routeb-b1.log:187` — *"… the context publishes tool-bearing beans outside the governance engine: [mcpToolCallbacks]. … Remove the tool-bearing beans, publish through a GovernedPublisher, or keep the MCP server off. keelbase.coverage.host-own-ai-path does not exempt a tool-bearing bean: the declaration reports the gap, it does not govern the path."*
- `routeb-b1.log:204` — the same exception under `Application run failed`.
- `routeb-b1.log:207` — the frame `YudaoMcpGovernanceDeclarationGuard.afterSingletonsInstantiated(YudaoMcpGovernanceDeclarationGuard.java:123)`.

So the Route A negative fact survives in Route B: an ungoverned provider is still a launch failure, declaration or not. The exception is narrower than "a bean of the right shape": it must be a `GovernedPublisher`.

### 7.2 MCP on, default Route B: five governed read tools, no ungoverned tool

Command:

```
KEELBASE_SKIP_RUNTIME_BYTES=1 PG_PORT=39951 PG_DB=bl01 REDIS_PORT=39952 PORT=48341 \
SPRING_APPLICATION_JSON='{"spring":{"ai":{"mcp":{"server":{"enabled":true,"protocol":"streamable"}}}},"keelbase":{"coverage":{"host-own-ai-path":true}}}' \
nohup bash scripts/run-server.sh > routeb-b2.log 2>&1 &
```

- `routeb-b2.log:193` — `Started YudaoServerApplication in 140.594 seconds`.
- `routeb-b2.log:180` — `Registered tools: 5`.

`tools/list` (admin, 200) returns exactly five read tools:

```
ps_filter_by_sex, ps_search_by_job_title, ps_get_all_persons, ps_get_person_by_id, ps_filter_by_age
```

No write tool is listed. `ps_update_person` returns the same `-32602 Unknown tool: invalid_tool_name` as in §5, so writes remain off the MCP surface.

A governed read executes and writes audit rows:

- `tools/call ps_get_all_persons` → HTTP **200**, `isError=false`, body `{"count":100,"items":[…]}` (8,859 characters).
- `ai_audit_logs` after the call:

```
 id |  action   | user_id |        tool        |  outcome  | is_error |            detail
----+-----------+---------+--------------------+-----------+----------+-------------------------------
  1 | tool_call | 1       | ps_get_all_persons | attempted | f        | ps_get_all_persons attempted
  2 | tool_call | 1       | ps_get_all_persons | executed  | f        | ps_get_all_persons -> ok
```

The auth gate is unchanged in its decision: no `Authorization` → 401 `missing the Authorization bearer token`; `alex` (role `common`) → 401 `the bearer token does not name a super administrator`; admin → 200 with a session.

### 7.3 What this does to the BL-01 acceptance

The three requested readings describe **Route A**, and they are complete and internally consistent at `d877f30d03`. On current `main` (`47f5eeb96e`) the same probes give a different design:

| BL-01 reading | `d877f30d03` (Route A) | `47f5eeb96e` (Route B, current) |
|---|---|---|
| 1. MCP on + tool-bearing bean | Refused; exit 1 | Refused only if the bean is **ungoverned**; a `GovernedPublisher` starts |
| 2. MCP on, no tool bean | Starts; `tools/list` = `[]` | Starts; `tools/list` = five governed read tools; zero ungoverned |
| 3. `ps_*` call | Not reachable; all eight `Unknown tool`, 0 audit rows | Five reads are reachable and execute through the engine with audit rows; writes are not published |
| 4. Static gate | 1 allowed / 0 failed | 2 allowed / 0 failed |

## 8. Conclusion and decision sheet

**What is established.** At `d877f30d03`, the Route A negative reading is complete: with MCP on, any tool-bearing bean refuses the launch (`exit=1`, guard frame at line 113); with no tool-bearing bean, the host starts and publishes zero tools; no `ps_*` path is callable, and the static gate is green with one allowed upstream sample. Every conclusion above points to a log line or a response body.

**What changed.** `main` is now `47f5eeb96e`, which implements Route B: the host publishes five governed read tools over MCP, every call lands in `GovernedExecutionEngine` and writes audit rows, writes stay off the surface, and an ungoverned bean is still a launch failure. The original negative acceptance ("`tools/list` has zero tools"; "`tools/call` must answer 4xx and audit a refusal") no longer describes current `main`; the reachable calls are governed and succeed by design.

**Decision needed (no code change in this task):**

1. Close BL-01 against `d877f30d03` as the completed Route A negative reading, and record `47f5eeb96e` (Route B) as the design that supersedes it; or
2. Re-scope BL-01's acceptance to Route B — five governed reads published, every call audited, writes off pending a product ruling on R2 without confirmation — and use the §7 readings as the new baseline.

Recommendation: do (1) plus a separate acceptance item for Route B. Route A's claim is now proven; Route B is a different claim (governed publication) and carries its own product decision, which the Route B commit itself flags for writes. That is a backlog/product decision, not an upstream-assembly change.

## 9. Boundaries

- One machine, one datastore, no CI, no second reviewer.
- The jars were built from the exact SHAs in an isolated worktree, not from the shared checkout's target; the shared jar was replaced by another session at 13:01 during the run.
- `main` advanced from `d877f30d03` to `47f5eeb96e` during the run; both SHAs and both sets of readings are recorded above.
- `KEELBASE_SKIP_RUNTIME_BYTES=1`: a fresh local build is not the published runtime; this run does not claim it ran the published bytes.
- Tokens are redacted.
- No source file was modified, committed or pushed. The containers `bl01-pg` / `bl01-redis` and the isolated worktree were removed; ports 39951, 39952 and 48341 are free.

---

# Part II · 中文

## 1. 范围、SHA，以及取证期间主分支的移动

本单取 BL-01 要求的三组真栈读数，外加静态边界门，并把它们记在各自对应的确切 SHA 上。本任务不改任何源码、不提交、不推送。

有两个 SHA 必须同时记下，因为取证期间 `main` 动了：

| 时点 | SHA | 是什么 |
|---|---|---|
| 取证起点（路线 A） | `d877f30d0327d16f9378d04593a103e970d0d68e` | 声明守卫硬化（`53b5c05517` / `8c2ef7d190`）已经合入。开 MCP 的宿主不发布工具；上下文只要发布任何工具型 bean 就拒绝启动。 |
| 取证结束后的当前 HEAD（路线 B） | `47f5eeb96eea24472678aadc187d27f0341bf213` | *feat(mcp): publish only governed tools over MCP — 路线 B*。守卫改为只拒**未受治理**的工具型 bean，并放行 `GovernedPublisher`；宿主经 MCP 发布五个受治理读工具。该提交在本次取证期间落地（提交时间 23:40:16 +0800 是仓库钩子改写后的时间，实际落地约在 13:2x）。 |

因此三组读数记两遍：先记 `d877f30d03`（路线 A 的设计），再记 `47f5eeb96e`（当前 main）。第 7 节说明由此留下的结论与决定。

## 2. 环境与方法

- 数据存储：专用 `bl01-pg` / `bl01-redis` 容器（宿主端口 39951 / 39952），库 `bl01`，由 `scripts/bootstrap-gates-datastore.sh` 灌到 **212 张表**。
- 宿主：端口 **48341**。账号取自演示种子：`admin`（id 1，`super_admin` + `common`）与 `alex`（id 9003，仅 `common`）。令牌走真实登录接口（`POST /admin-api/system/auth/login`，`tenant-id: 1`），此处已抹去。
- jar：在 `C:/Users/6fish/AppData/Local/Temp/bl01/wt` 的独立 `git worktree` 里按确切 SHA 构建并运行。共享检出的 `yudao-server/target/yudao-server.jar` 在 13:01 被另一会话重打成 575 KB 瘦包，同时还有第二个会话在用它跑服务；独立 worktree 避开了这处争用。因本地新构建不是发布版字节，设了 `KEELBASE_SKIP_RUNTIME_BYTES=1`；这记为边界，不改变被测行为。
- 负向探针的 MCP 属性：`spring.ai.mcp.server.enabled=true`、`protocol=streamable`、`keelbase.coverage.host-own-ai-path=true`。要在不改源码的前提下让上下文**发布**工具型 bean，探针打开了 Spring AI 的 MCP client（`spring.ai.mcp.client.enabled=true`、`spring.ai.mcp.client.toolcallback.enabled=true`），同时排除 `McpClientAutoConfiguration`；这样留下的是 Spring AI 的 `SyncMcpToolCallbackProvider` bean（`mcpToolCallbacks`），客户端列表为空。这是纯属性配置。
- 只要覆盖 `spring.autoconfigure.exclude`，就必须把 `application-local.yaml` 的那份列表**整份复制**到 `SPRING_APPLICATION_JSON` 里——属性列表是替换、不是合并。此前两次失败尝试因此不作读数。

## 3. 第 1 组——开 MCP 且发布工具型 bean：宿主拒绝启动（路线 A，`d877f30d03`）

命令（原样；`$EXCLUDES` 为 `application-local.yaml` 的十四个类，加上 `org.springframework.ai.mcp.client.common.autoconfigure.McpClientAutoConfiguration`）：

```
EXCLUDES='org.springframework.boot.quartz.autoconfigure.QuartzAutoConfiguration,org.springframework.ai.vectorstore.qdrant.autoconfigure.QdrantVectorStoreAutoConfiguration,org.springframework.ai.vectorstore.redis.autoconfigure.RedisVectorStoreAutoConfiguration,org.springframework.ai.vectorstore.milvus.autoconfigure.MilvusVectorStoreAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeChatAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAgentAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeImageAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeVideoAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAudioSpeechAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAudioTranscriptionAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeRerankAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeEmbeddingAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeMultimodalEmbeddingAutoConfiguration,com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAsyncToolCallingManagerAutoConfiguration,org.springframework.ai.mcp.client.common.autoconfigure.McpClientAutoConfiguration'

KEELBASE_SKIP_RUNTIME_BYTES=1 PG_PORT=39951 PG_DB=bl01 REDIS_PORT=39952 PORT=48341 \
SPRING_APPLICATION_JSON="{\"spring\":{\"autoconfigure\":{\"exclude\":\"$EXCLUDES\"},\"ai\":{\"mcp\":{\"server\":{\"enabled\":true,\"protocol\":\"streamable\"},\"client\":{\"enabled\":true,\"toolcallback\":{\"enabled\":true}}}}},\"keelbase\":{\"coverage\":{\"host-own-ai-path\":true}}}" \
timeout 300 bash scripts/run-server.sh > read1-final.log 2>&1; echo "exit=$?"
```

读数：`exit=1`。守卫在 `afterSingletonsInstantiated` 阶段、Tomcat 启动之前拒绝。

- `read1-final.log:212`——取消上下文刷新的警告，指向 `java.lang.IllegalStateException`。
- `read1-final.log:214`——该异常的中文文案：*「MCP 服务端已启用（spring.ai.mcp.server.enabled 为 true，或该键缺失而 Spring AI 默认启用），且上下文发布了工具型 bean。MCP 服务端会在一条不经治理引擎的路径上暴露这些工具回调，故宿主不得发布它们。请移除工具型 bean，或关闭 MCP 服务端。keelbase.coverage.host-own-ai-path 不为工具型 bean 提供豁免：该声明只上报缺口，不治理这条路径。」*
- `read1-final.log:229`——同一异常出现在 `Application run failed` 下；`:231` 是其中文文案。
- `read1-final.log:232`——栈帧 `at cn.iocoder.yudao.server.keelbase.YudaoMcpGovernanceDeclarationGuard.afterSingletonsInstantiated(YudaoMcpGovernanceDeclarationGuard.java:113)`。

结论：显式开 MCP、且 `keelbase.coverage.host-own-ai-path=true` 时，只要上下文发布工具型 bean，宿主就启动失败。旧验收口径——「开 MCP 加声明 ⇒ `tools/list` 里未受治理工具为 0」——在这种 bean 存在时，实际以**启动被拒**的形式出现；声明不为它豁免。

## 4. 第 2 组——开 MCP 但不发布工具型 bean：宿主正常启动、发布零工具（路线 A，`d877f30d03`）

命令：

```
KEELBASE_SKIP_RUNTIME_BYTES=1 PG_PORT=39951 PG_DB=bl01 REDIS_PORT=39952 PORT=48341 \
SPRING_APPLICATION_JSON='{"spring":{"ai":{"mcp":{"server":{"enabled":true,"protocol":"streamable"}}}},"keelbase":{"coverage":{"host-own-ai-path":true}}}' \
nohup bash scripts/run-server.sh > read2.log 2>&1 &
```

启动证据：

- `read2.log:192`——`Started YudaoServerApplication in 165.829 seconds`。
- `read2.log:179`——`SyncMcpToolProvider: No tool methods found in the provided tool objects: []`。

HTTP 读数（均带 `Content-Type: application/json`、`Accept: application/json, text/event-stream`、`tenant-id: 1`）：

| # | 请求 | 状态 / 头 | 响应体 |
|---|---|---|---|
| a | `POST /mcp`，**无** `Authorization` | **401**，`WWW-Authenticate: Bearer realm="keelbase-mcp", error="invalid_token"` | `{"code":401,"data":null,"msg":"missing the Authorization bearer token"}` |
| b | `POST /mcp`，`Authorization: Bearer <admin，32 字符>`，`initialize` | **200**，`Mcp-Session-Id: 0d1ff634-55c7-4023-b68a-a4aaa6ab33f2` | JSON-RPC `initialize` 结果，`serverInfo.name=yudao-mcp-server` |
| c | `POST /mcp`，`Authorization: Bearer <alex>`，`initialize` | **401**，同一 `WWW-Authenticate` | `{"code":401,"data":null,"msg":"the bearer token does not name a super administrator"}` |
| d | 管理员带会话 `tools/list` | **200** | SSE 帧 `data:{"jsonrpc":"2.0","id":2,"result":{"tools":[]}}` |

管理员 `tools/list` 是本组要的读数：**零工具**，故未受治理工具也为零。读数 c 是普通控制台用户对照：认证通过、超管判据不通过。读数 a 给出闸自己的 401 信封与挑战头。

## 5. 第 3 组——路线 A 下 `ps_*` 是否可调用？不可达

`tools/list` 为空，故用管理员会话把八个 `ps_*` 名字逐个走 `tools/call`。结果：**HTTP 200** 加 JSON-RPC 错误，既不是 4xx，也没有审计行。

```
ps_create_person        status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_create_person"}}
ps_get_person_by_id     status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_get_person_by_id"}}
ps_get_all_persons      status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_get_all_persons"}}
ps_update_person        status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_update_person"}}
ps_delete_person        status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_delete_person"}}
ps_search_by_job_title  status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_search_by_job_title"}}
ps_filter_by_sex        status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_filter_by_sex"}}
ps_filter_by_age        status=200  {"jsonrpc":"2.0","id":10,"error":{"code":-32602,"message":"Unknown tool: invalid_tool_name","data":"Tool not found: ps_filter_by_age"}}
```

`ai_audit_logs` 在八次调用前后都是 **0 行**；这些调用从未进入治理引擎。

结论：**路线 A 下没有任何可调用的 `ps_*` 路径**，适用任务里的兜底写法「路线 A 下不可达」。要求的「4xx 加一行拒绝审计」在这里没有主体——MCP 处理器在治理代码之前就拒绝了名字，streamable 传输以 HTTP 200 加 JSON-RPC `-32602` 作答。依据是空的 `tools/list`、`read2.log:179`（`No tool methods found … []`）、上面八条 `Unknown tool` 响应体，以及零审计行。

## 6. 第 4 组——静态边界门

在 `d877f30d03` 的干净检出上：

```
$ node scripts/check-ungoverned-tool-beans.mjs --whole-build
whole build: 1 tool @Bean(s) over 7112 main-source file(s)
  ALLOWED  yudao-module-ai/src/main/java/cn/iocoder/yudao/module/ai/framework/ai/config/AiAutoConfiguration.java:508  toolCallbacks()  — upstream's sample (see the header)
1 ok / 0 failed
exit=0
```

在 `47f5eeb96e` 的当前树上：

```
$ node scripts/check-ungoverned-tool-beans.mjs --whole-build
whole build: 2 tool @Bean(s) over 7115 main-source file(s)
  ALLOWED  yudao-module-ai/src/main/java/cn/iocoder/yudao/module/ai/framework/ai/config/AiAutoConfiguration.java:508  toolCallbacks()  — upstream's sample (see the header)
  ALLOWED  yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpGovernedTools.java:77  mcpGovernedToolCallbacks()  — the governed publisher (every callback runs through the engine)
2 ok / 0 failed
exit=0
```

两次都退出 0。第二个允许项是路线 B 的受治理发布器，门禁按文件、方法与标记放行这一处。

## 7. `47f5eeb96e` 之后的当前 `main`（路线 B）——三组读数重取

路线 B 改变了开 MCP 宿主的行为：守卫只拒**未受治理**的工具型 bean，放行 `GovernedPublisher`；宿主发布五个读工具，回调经 `GovernedExecutionEngine` 执行。以下读数在同一独立 worktree 里、用按 `47f5eeb96e` 构建的 jar 取得。

### 7.1 未受治理 bean 仍拒启动

与 §3 同一条命令（发布 MCP client provider、`host-own-ai-path=true`）得 `exit=1`，拒绝文案现在点名 bean：

- `routeb-b1.log:187`——取消上下文刷新的警告，指向 `java.lang.IllegalStateException`。
- `routeb-b1.log:189`——该异常的中文文案：*「MCP 服务端已启用（spring.ai.mcp.server.enabled 为 true，或该键缺失而 Spring AI 默认启用），且上下文发布了治理引擎之外的工具型 bean：[mcpToolCallbacks]。MCP 服务端会在一条不经治理引擎的路径上暴露这些工具回调，故宿主不得发布它们。请移除工具型 bean、改经受治理发布器发布，或关闭 MCP 服务端。keelbase.coverage.host-own-ai-path 不为工具型 bean 提供豁免：该声明只上报缺口，不治理这条路径。」*
- `routeb-b1.log:204`——同一异常出现在 `Application run failed` 下；`:206` 是其中文文案。
- `routeb-b1.log:207`——栈帧 `YudaoMcpGovernanceDeclarationGuard.afterSingletonsInstantiated(YudaoMcpGovernanceDeclarationGuard.java:123)`。

故路线 A 的负向事实在路线 B 里仍在：未受治理的 provider 照样启动失败，声明不豁免。例外比「形状对的 bean」更窄——必须是 `GovernedPublisher`。

### 7.2 开 MCP、路线 B 默认形态：五个受治理读工具，零个未受治理工具

命令：

```
KEELBASE_SKIP_RUNTIME_BYTES=1 PG_PORT=39951 PG_DB=bl01 REDIS_PORT=39952 PORT=48341 \
SPRING_APPLICATION_JSON='{"spring":{"ai":{"mcp":{"server":{"enabled":true,"protocol":"streamable"}}}},"keelbase":{"coverage":{"host-own-ai-path":true}}}' \
nohup bash scripts/run-server.sh > routeb-b2.log 2>&1 &
```

- `routeb-b2.log:193`——`Started YudaoServerApplication in 140.594 seconds`。
- `routeb-b2.log:180`——`Registered tools: 5`。

管理员 `tools/list`（200）恰好返回五个读工具：

```
ps_filter_by_sex, ps_search_by_job_title, ps_get_all_persons, ps_get_person_by_id, ps_filter_by_age
```

没有任何写工具。`ps_update_person` 仍返回与 §5 相同的 `-32602 Unknown tool: invalid_tool_name`，故写工具不在 MCP 发布面。

一次受治理读会执行并写审计行：

- `tools/call ps_get_all_persons` → HTTP **200**，`isError=false`，正文 `{"count":100,"items":[…]}`（8,859 字符）。
- 调用后的 `ai_audit_logs`：

```
 id |  action   | user_id |        tool        |  outcome  | is_error |            detail
----+-----------+---------+--------------------+-----------+----------+-------------------------------
  1 | tool_call | 1       | ps_get_all_persons | attempted | f        | ps_get_all_persons attempted
  2 | tool_call | 1       | ps_get_all_persons | executed  | f        | ps_get_all_persons -> ok
```

认证闸的裁决不变：无 `Authorization` → 401 `missing the Authorization bearer token`；`alex`（角色 `common`）→ 401 `the bearer token does not name a super administrator`；管理员 → 200 并签发会话。

### 7.3 这对 BL-01 验收意味着什么

三组读数描述的是**路线 A**，它们在 `d877f30d03` 上完整且自洽。当前 `main`（`47f5eeb96e`）上同样的探针给出的是另一种设计：

| BL-01 读数 | `d877f30d03`（路线 A） | `47f5eeb96e`（路线 B，当前） |
|---|---|---|
| 1. 开 MCP + 工具型 bean | 拒绝启动，exit 1 | 只有**未受治理**的 bean 才拒；`GovernedPublisher` 照常启动 |
| 2. 开 MCP、无工具 bean | 正常启动；`tools/list` = `[]` | 正常启动；`tools/list` = 五个受治理读工具；未受治理为零 |
| 3. `ps_*` 调用 | 不可达；八个全 `Unknown tool`，零审计行 | 五个读可达、经引擎执行并落审计行；写不发布 |
| 4. 静态门 | 1 允许 / 0 失败 | 2 允许 / 0 失败 |

## 8. 结论与决定单

**已确立的事实。** 在 `d877f30d03` 上，路线 A 的负向读数完整：开 MCP 时，上下文发布任何工具型 bean 就拒启动（`exit=1`，守卫栈帧在 113 行）；不发布工具型 bean 时宿主正常启动、发布零工具；没有任何可调用的 `ps_*` 路径；静态门绿、只允许一个上游示例。上面每条结论都能指到具体日志行或响应体。

**变了什么。** `main` 现在是 `47f5eeb96e`，落地的是路线 B：宿主经 MCP 发布五个受治理读工具，每次调用落进 `GovernedExecutionEngine` 并写审计行；写工具留在发布面之外；未受治理 bean 仍使启动失败。原来的负向验收（「`tools/list` 零工具」「`tools/call` 必须 4xx 并落一行拒绝审计」）已不再描述当前 `main`；可达的调用是受治理的，按设计成功。

**需要裁定（本任务不改码）：**

1. 按 `d877f30d03` 关闭 BL-01，记为已完成的路线 A 负向读数，并把 `47f5eeb96e`（路线 B）记为取代它的设计；或
2. 把 BL-01 的验收改挂到路线 B——发布五个受治理读工具、每次调用有审计、写工具待产品裁定——并以 §7 读数作为新基线。

建议：做 (1)，另立一条路线 B 的验收项。路线 A 的主张已经证完；路线 B 是另一个主张（受治理发布），自带一项产品裁定，路线 B 的提交本身也已把写工具标注为待裁。这是待办/产品决定，不是上游装配改动。

## 9. 本单边界

- 单机、单库、未跑 CI、无第二位复核人。
- jar 在独立 worktree 里按确切 SHA 构建，不是共享检出的 target；共享 jar 在取证期间 13:01 被另一会话替换过。
- `main` 在取证期间从 `d877f30d03` 前进到 `47f5eeb96e`；两个 SHA 与两套读数都记在上面。
- `KEELBASE_SKIP_RUNTIME_BYTES=1`：本地新构建不是发布版字节；本次读数不声称跑的是发布版。
- 令牌已抹去。
- 未修改、未提交、未推送任何源码。容器 `bl01-pg` / `bl01-redis` 与独立 worktree 已删除；39951、39952、48341 三个端口空闲。
