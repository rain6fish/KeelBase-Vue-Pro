# BL-04 — MCP request-body ceiling: real HTTP readings (2026-12-14) / BL-04 —— MCP 请求体上限：真实 HTTP 读数（2026-12-14）

> Task: backlog BL-04. Read-only measurement; no source file changed, committed or pushed.
> Isolated stack on ports 39921/39922/48311; stopped and removed afterwards.
> Token values are redacted.

---

# Part I · English

## 1. Question and answer

With a valid super-administrator bearer token, drive the MCP server to its 1 MiB request-body ceiling and
take one real-HTTP reading for each wire encoding: a body that declares its size with `Content-Length`,
and a body of the same size with no length (chunked). For each: is the request refused **before** business
logic runs, or is the whole body buffered first?

**Answer: bounded.** A declared length above 1,048,576 bytes is refused with HTTP 400 before a single body
byte is read (zero body buffer allocated). A chunked body is read through a ceiling of
`BODY_MAX + 1` bytes and refused at exactly 1,048,577 bytes; the reader's buffer capacity peaks at
2,068,112 bytes and is then discarded. A body of exactly 1,048,576 bytes is read whole and judged — that is
the designed behaviour, and it is bounded by the ceiling, not by the client's intent.

## 2. Where the bound lives

Two filters matter, and their order decides the answer.

| Filter | Order | What it does to a `/mcp` POST body |
|---|---|---|
| `YudaoMcpAuthGate` (`YudaoMcpAuthWebConfig.java:77`) | `Ordered.HIGHEST_PRECEDENCE + 10` = `Integer.MIN_VALUE + 10` | Authenticates; reads `Content-Length`; refuses `> BODY_MAX` before reading; for an unknown length calls `readBoundedBody`, which reads at most `BODY_MAX + 1` |
| `CacheRequestBodyFilter` (`WebFilterOrderEnum.REQUEST_BODY_CACHE_FILTER`) | `Integer.MIN_VALUE + 500` | Wraps every JSON request except `/admin/` and `/actuator/` in `CacheRequestBodyWrapper`, whose constructor calls `ServletUtils.getBodyBytes` → `JakartaServletUtil.getBodyBytes` and reads the **entire** stream, with no limit |

The gate therefore runs 490 slots ahead of the unbounded cache. On the paths the gate registers, the body
never reaches the cache filter unchanged: either the gate refuses first, or the gate has already bounded the
read. `BODY_MAX` is `1024 * 1024` (`YudaoMcpAuthGate.java:115`).

**The bound is conditional on that ordering and on the gate being registered for the path that is actually
mounted.** The AI module's security configuration still reads the legacy
`spring.ai.mcp.server.streamable-http-endpoint` key, while Spring AI 2.0.1 mounts
`spring.ai.mcp.server.streamable-http.mcp-endpoint` (default `/mcp`). `YudaoMcpAuthWebConfig` reads the
2.0.1 key first and falls back to the legacy one, and registers both the exact and trailing-slash forms.
In this deployment the gate covered the mounted `/mcp`; the readings below prove it. If a configuration ever
mounted an MCP endpoint the gate did not register, `CacheRequestBodyFilter` (which runs before Spring
Security's chain at `-100`) would buffer that body whole. No such path exists in this configuration.

## 3. Stack, artifact and one environment incident

- Datastore: dedicated `bl04-pg` / `bl04-redis` on host ports 39921 / 39922, database `bl04`, loaded to
  **212 tables** by `scripts/bootstrap-gates-datastore.sh`.
- Host: port **48311**, `spring.ai.mcp.server.enabled=true`, `protocol=streamable`,
  `keelbase.coverage.host-own-ai-path=true`. `/actuator/health` answered at 13:08.
- Account: `admin` (id 1, `super_admin` + `common`) signed in through the real login API
  (`POST /admin-api/system/auth/login`, `tenant-id: 1`); the access token is redacted.
- Artifact: `yudao-server/target/yudao-server.jar`, 548,949,486 bytes, produced at ~13:05 by another session's
  Maven build in the shared checkout. It was copied to a private path (`%TEMP%\bl04-yudao-server.jar`) and the
  host was started from that copy, so a later rebuild could not change the running artifact.
- Provenance check: the gate class inside the jar references `YudaoMcpCaller`, `GovernedPublisher` and
  `YudaoMcpGovernedTools`, and its line numbers match current `HEAD` `47f5eeb96e` exactly —
  `doFilter:206`, `readBoundedBody` write at `:249`, `toByteArray` at `:252`
  (`git show 47f5eeb96e:...YudaoMcpAuthGate.java`). The body-ceiling block is unchanged from
  `4fce2d6d03`; `47f5eeb96e` only moved it inside a `try/finally` for the per-request caller holder. The
  readings therefore describe current `main`'s gate.
- Incident: the first host, started at 12:59 directly from the shared jar, died at 13:01:26 with
  `UnsatisfiedDependencyException` on a BPM bean followed by `NoClassDefFoundError: ch.qos.logback.classic...`.
  The cause was another session's Maven build rewriting `yudao-server/target/yudao-server.jar`
  under the running JVM (the file was 575,646 bytes, mid-repackage, at that moment). No other process was
  killed; the host was restarted from the private copy once the build finished. This was a
  shared-checkout collision, not a defect in the code under test.

Commands (verbatim; token redacted):

```
PG_CONTAINER=bl04-pg REDIS_CONTAINER=bl04-redis PG_PORT=39921 REDIS_PORT=39922 PG_DB=bl04 HOST_PORT=48311 bash scripts/bootstrap-gates-datastore.sh

SPRING_APPLICATION_JSON='{"spring":{"ai":{"mcp":{"server":{"enabled":true,"protocol":"streamable"}}}},"keelbase":{"coverage":{"host-own-ai-path":true}}}' \
  bash scripts/jdk25.sh java -jar <private-copy>/yudao-server.jar --server.port=48311 ... (same arguments as scripts/run-server.sh)

curl -s -X POST http://127.0.0.1:48311/admin-api/system/auth/login -H 'Content-Type: application/json' -H 'tenant-id: 1' --data-binary '{"username":"admin","password":"<seed value>"}'
```

The body probes were a raw-socket client (Python, stdlib) so that the exact `Content-Length`, the chunk
framing and the number of body bytes sent before the response arrived could be controlled and recorded.

## 4. HTTP readings

Body format: a valid JSON-RPC `initialize` request, padded with an ASCII field to the exact stated size.

| # | Encoding | Declared / actual body | Body bytes sent when the response arrived | Status | Response |
|---|---|---|---|---|---|
| 1 | `Content-Length: 600` (sanity) | 600 | 600 | **200** | JSON-RPC `initialize` result; `Mcp-Session-Id` issued |
| 2 | `Content-Length: 1048576` | 1,048,576 | 1,048,576 | **200** | JSON-RPC `initialize` result; `Mcp-Session-Id` issued |
| 3 | `Content-Length: 1048577`, only 64 bytes sent, keep-alive | 1,048,577 | **64** | **400** in 0.59 s | `{"code":400,"data":null,"msg":"the JSON-RPC request body exceeds the 1048576-byte limit"}` |
| 4 | `Content-Length: 8388608`, only 64 bytes sent, keep-alive | 8,388,608 | **64** | **400** in 0.38 s | same envelope |
| 5 | `Content-Length: 1048577`, full body sent | 1,048,577 | 1,048,577 | **400** | same envelope |
| 6 | `Transfer-Encoding: chunked`, exactly 1,048,576 | 1,048,576 | 1,048,576 + terminal chunk | **200** | `initialize` result; `Mcp-Session-Id`; no response during a 2 s hold before the terminal chunk |
| 7 | chunked, 1,048,577 | 1,048,577 | **1,048,577** | **400** | same envelope; the response arrived as soon as the 1,048,577th byte was sent |
| 8 | chunked ceiling probe: 1,048,576, pause, then one more byte | 1,048,576 → 1,048,577 | 1,048,576 then 1,048,577 | no response at the ceiling; **400** after one more byte | same envelope |

Readings 3 and 4 are the decisive "before reading" pair: the server answered while the client had sent
64 bytes of a body declaring 1 MiB+1 or 8 MiB. Reading 8 pins the chunked ceiling exactly: silence while
the server held 1,048,576 bytes, refusal on the 1,048,577th.

## 5. What the server actually buffered

Three independent instruments:

1. **Raw-socket drip** — the byte counts in the table above. For a declared over-limit body, 64 bytes
   sufficed to produce a 400; for chunked, the refusal lands on the 1,048,577th byte.
2. **Thread dump during a held read** — a chunked 1 MiB body was sent without its terminal chunk. The
   request thread sat at:
   `YudaoMcpAuthGate.readBoundedBody(YudaoMcpAuthGate.java:245)` ← `InputBuffer.realReadBytes`, i.e. the
   gate was blocked holding the body open, before any handler.
3. **Live heap histogram and JFR allocation events** — `jcmd GC.class_histogram` before and during the hold,
   and a JFR recording with `jdk.ObjectAllocationOutsideTLAB` / `jdk.ObjectAllocationInNewTLAB` enabled
   (custom settings, exact `allocationSize` and stack traces).

Readings:

- **At the 1 MiB chunked hold:** live `byte[]` total rose from **47,033,320** to **49,112,216** bytes —
  **+2,078,896 bytes**. JFR attributes it to `ByteArrayOutputStream` growth inside `readBoundedBody`:
  129,272 → 258,528 → 517,040 → 1,034,064 → **2,068,112** bytes of capacity. After the terminal chunk,
  `toByteArray` allocates another 1,048,592. So the buffer **capacity** peaks at ~2.07 MB (≈2 × `BODY_MAX`)
  because socket reads are unaligned and `ByteArrayOutputStream` doubles; the **body bytes held** are
  ≤ 1,048,576.
- **Declared over-limit (1,048,577 and 8 MiB, 64-byte drip):** the JFR recording for that round contains
  **zero** `byte[]` allocations ≥ 100 KB. The body is not buffered at all; the refusal is decided from the
  header.
- **Chunked over-limit (1,048,577):** the only large `byte[]` allocations are the same bounded
  `readBoundedBody` growth to 2,068,112 bytes; the buffer is then discarded and the answer is 400.
- **Accepted 1 MiB body, downstream of the gate:** the body is copied a small constant number of times,
  every copy O(`BODY_MAX`): gate read `1,048,592`; Jackson shape check ~1 MiB `char[]` + ~1 MiB `String`;
  upstream `CacheRequestBodyWrapper` `1,048,592`; the MCP transport's
  `StringHttpMessageConverter.readInternal` `1,048,592` + ~1 MiB `String`; a second Jackson parse; and the
  access log's SLF4J/logback formatting arrays of 2,097,232, 4,194,448 and 3,146,248 bytes (largest single
  allocation 4,194,992). None of these scales with anything except the 1 MiB body.

**Side finding — the access log copies the body.** `ApiAccessLogInterceptor` logs
`[preHandle][开始请求 URL(/mcp) 参数(...)]` with the full request body on this non-prod profile. The longest
log line in the run was **1,048,754 characters**, and the log grew by ~4 MB over the accepted 1 MiB
requests. Over-limit requests produced **no** log line: three further over-limit requests left the log at
322 lines and the `preHandle(/mcp)` count at 6 — corroborating that the gate refused them before the
interceptor (and therefore before business logic).

## 6. Conclusion

- **Declared over-limit:** refused **before business**, with zero body bytes read and zero body buffer.
- **Chunked over-limit:** refused **during the read**, at exactly `BODY_MAX + 1` bytes; the only buffer is
  the bounded reader, capacity ≤ 2,068,112 bytes, discarded.
- **At or below the ceiling:** the body is read whole and then shape-checked. "Whole body read before the
  decision" is true here, but the whole body is bounded by 1 MiB, and the ceiling itself was enforced
  before that read (declared) or while reading (chunked).

**Verdict: 有界 / bounded.** The 1 MiB ceiling is a real pre-buffer bound for declared lengths and a real
read bound for chunked bodies. The peak single allocation attributable to the gate is ~2.07 MB of buffer
capacity for a 1 MiB body; peak transient heap per accepted request is a small constant multiple of 1 MiB,
dominated by the access-log formatting (~4 MB `char[]`), not by the gate.

## 7. Not done / boundaries

- One machine, one datastore, no CI run, no second reviewer.
- Not exercised: non-JSON content types (the gate refuses before reading), `GET` / `DELETE` on the
  streamable endpoint, `Expect: 100-continue`, a TLS-terminating proxy, and the `/sse` + `/mcp/message`
  pair (only `/mcp` was measured).
- Tomcat defaults were left alone (`server.tomcat.max-swallow-size` is not overridden). After a refusal
  Tomcat may drain and discard up to its swallow limit; that is connection hygiene, not application
  buffering, and is not counted above.
- The measured jar was built by another session from the shared working tree at ~13:05, before that
  session committed the Route B content (`1b83ce4dcf`, 13:11:16, later amended to `47f5eeb96e`). Provenance
  was checked against `47f5eeb96e`: the gate's line numbers and body-ceiling block match, and the Route B
  changes (governed tool publishing, per-request caller holder) do not alter the body path.
- The first host crash was a concurrent-rebuild collision on the shared `target/` directory; it is recorded
  because it shaped the run, not as a finding about the gate.
- Tokens are redacted. No source file was modified, committed or pushed by this task.
- Cleanup: host (PID 30152) stopped; `bl04-pg` and `bl04-redis` removed; no listener remains on 39921,
  39922 or 48311 (only `TIME_WAIT` sockets).

---

# Part II · 中文

## 1. 问题与答案

用有效的超管 bearer 令牌，把 MCP 服务端逼到 1 MiB 正文上限，对两种线格式各取一次真实 HTTP 读数：
带 `Content-Length` 声明大小的正文，以及同样大小但不带长度（块传输）的正文。每一种都要回答：请求是在
**业务逻辑运行之前**被拒，还是整包读入之后才判？

**答案：有界。** 声明长度超过 1,048,576 字节时，服务端在读第一个正文字节之前就以 HTTP 400 拒绝
（正文缓冲分配为零）。块传输正文按 `BODY_MAX + 1` 的上界读取，恰在第 1,048,577 字节处拒绝；读取器的缓冲
容量峰值为 2,068,112 字节，随后丢弃。恰好 1,048,576 字节的正文会被整体读入再判——这是设计行为，且受上限
约束，不受调用方意图约束。

## 2. 上界在哪里

决定性的是两个过滤器及其先后顺序。

| 过滤器 | 顺序 | 对 `/mcp` 的 POST 正文做什么 |
|---|---|---|
| `YudaoMcpAuthGate`（`YudaoMcpAuthWebConfig.java:77`） | `Ordered.HIGHEST_PRECEDENCE + 10` = `Integer.MIN_VALUE + 10` | 先认证；读 `Content-Length`；`> BODY_MAX` 时**不读正文**就拒；长度未知时调 `readBoundedBody`，最多读 `BODY_MAX + 1` |
| `CacheRequestBodyFilter`（`WebFilterOrderEnum.REQUEST_BODY_CACHE_FILTER`） | `Integer.MIN_VALUE + 500` | 把除 `/admin/`、`/actuator/` 外的每个 JSON 请求包进 `CacheRequestBodyWrapper`；其构造器调 `ServletUtils.getBodyBytes` → `JakartaServletUtil.getBodyBytes`，**无上界**读完整条流 |

闸比这个无界缓存早 490 个槽位。在闸登记过的路径上，正文不会原样到达缓存过滤器：要么闸先拒，要么闸已经把
读取限住。`BODY_MAX` 为 `1024 * 1024`（`YudaoMcpAuthGate.java:115`）。

**这个上界依赖上述顺序，也依赖闸确实登记在实际挂载的路径上。** AI 模块的安全配置仍在读旧的
`spring.ai.mcp.server.streamable-http-endpoint`，而 Spring AI 2.0.1 挂的是
`spring.ai.mcp.server.streamable-http.mcp-endpoint`（默认 `/mcp`）。`YudaoMcpAuthWebConfig` 先读 2.0.1 的键、
缺席时回落旧键，并把精确形式与带尾斜杠形式都登记。本部署里闸覆盖了实际挂载的 `/mcp`，下面的读数即为证明。
若某配置让 MCP 挂到闸未登记的路径上，`CacheRequestBodyFilter`（早于 Spring Security 链的 `-100`）会先把这个
正文整包读入。本配置里不存在这种路径。

## 3. 栈、产物与一次环境事故

- 数据存储：专用 `bl04-pg` / `bl04-redis`，宿主端口 39921 / 39922，库 `bl04`，由
  `scripts/bootstrap-gates-datastore.sh` 灌到 **212 张表**。
- 宿主：端口 **48311**，`spring.ai.mcp.server.enabled=true`、`protocol=streamable`、
  `keelbase.coverage.host-own-ai-path=true`。13:08 `/actuator/health` 应答。
- 账号：`admin`（id 1，`super_admin` + `common`），经真实登录接口
  （`POST /admin-api/system/auth/login`，`tenant-id: 1`）取得令牌；令牌已抹去。
- 产物：`yudao-server/target/yudao-server.jar`，548,949,486 字节，约 13:05 由另一会话在共享检出里构建。本任务把
  它复制到私有路径（`%TEMP%\bl04-yudao-server.jar`）并从副本起宿主，故之后的任何重建都改不到正在运行的产物。
- 来源核对：jar 内的闸类引用了 `YudaoMcpCaller`、`GovernedPublisher` 与 `YudaoMcpGovernedTools`，行号与当前
  `HEAD` `47f5eeb96e` 完全一致——`doFilter:206`、`readBoundedBody` 的 `write` 在 `:249`、`toByteArray` 在
  `:252`（`git show 47f5eeb96e:...YudaoMcpAuthGate.java`）。正文上限块自 `4fce2d6d03` 起未变；
  `47f5eeb96e` 只是把它移进 `try/finally` 以发布每请求调用方。故读数描述的就是当前 `main` 的闸。
- 事故：第一台宿主 12:59 直接从共享 jar 起，13:01:26 以 BPM bean 的 `UnsatisfiedDependencyException` 加
  `NoClassDefFoundError: ch.qos.logback.classic...` 退出。原因是另一会话的 Maven 构建在运行中的 JVM 底下重写
  `yudao-server/target/yudao-server.jar`（当时文件为 575,646 字节，仍在重打包）。没有杀任何别人的进程；构建结束后
  从私有副本重起。这是共享检出的碰撞，不是被测代码的缺陷。

命令（逐字；令牌已抹去）：

```
PG_CONTAINER=bl04-pg REDIS_CONTAINER=bl04-redis PG_PORT=39921 REDIS_PORT=39922 PG_DB=bl04 HOST_PORT=48311 bash scripts/bootstrap-gates-datastore.sh

SPRING_APPLICATION_JSON='{"spring":{"ai":{"mcp":{"server":{"enabled":true,"protocol":"streamable"}}}},"keelbase":{"coverage":{"host-own-ai-path":true}}}' \
  bash scripts/jdk25.sh java -jar <私有副本>/yudao-server.jar --server.port=48311 ... （其余参数与 scripts/run-server.sh 相同）

curl -s -X POST http://127.0.0.1:48311/admin-api/system/auth/login -H 'Content-Type: application/json' -H 'tenant-id: 1' --data-binary '{"username":"admin","password":"<种子值>"}'
```

正文探针是一个裸 socket 客户端（Python 标准库），以便精确控制并记录 `Content-Length`、块分帧，以及应答到达时
已发出的正文字节数。

## 4. HTTP 读数

正文格式：合法的 JSON-RPC `initialize` 请求，用一个 ASCII 字段填充到精确的声明大小。

| # | 编码 | 声明 / 实际正文 | 应答到达时已发正文字节 | 状态 | 响应 |
|---|---|---|---|---|---|
| 1 | `Content-Length: 600`（基线） | 600 | 600 | **200** | JSON-RPC `initialize` 结果；签发 `Mcp-Session-Id` |
| 2 | `Content-Length: 1048576` | 1,048,576 | 1,048,576 | **200** | `initialize` 结果；签发会话 |
| 3 | `Content-Length: 1048577`，只发 64 字节，keep-alive | 1,048,577 | **64** | **400**（0.59 秒） | `{"code":400,"data":null,"msg":"the JSON-RPC request body exceeds the 1048576-byte limit"}` |
| 4 | `Content-Length: 8388608`，只发 64 字节，keep-alive | 8,388,608 | **64** | **400**（0.38 秒） | 同一信封 |
| 5 | `Content-Length: 1048577`，正文全发 | 1,048,577 | 1,048,577 | **400** | 同一信封 |
| 6 | `Transfer-Encoding: chunked`，恰好 1,048,576 | 1,048,576 | 1,048,576 + 终止块 | **200** | `initialize` 结果；`Mcp-Session-Id`；在终止块前静默保持 2 秒 |
| 7 | chunked，1,048,577 | 1,048,577 | **1,048,577** | **400** | 同一信封；第 1,048,577 字节发出即应答 |
| 8 | chunked 天花板探针：1,048,576，暂停，再加 1 字节 | 1,048,576 → 1,048,577 | 1,048,576 然后 1,048,577 | 天花板处无应答；再加 1 字节后 **400** | 同一信封 |

读数 3 与 4 是决定性的「读正文之前」一对：客户端只发了 64 字节，而正文声明 1 MiB+1 或 8 MiB，服务端已经答了。
读数 8 把块传输的天花板钉死：服务端持有 1,048,576 字节时保持沉默，第 1,048,577 字节才拒。

## 5. 服务端实际缓冲了多少

三种互相独立的器具：

1. **裸 socket 滴送**——上表的字节计数。声明超限时，64 字节就足以逼出 400；块传输时，拒绝落在第 1,048,577 字节。
2. **保持读取期间的线程转储**——发送一个不带终止块的 1 MiB 块传输正文。请求线程停在这里：
   `YudaoMcpAuthGate.readBoundedBody(YudaoMcpAuthGate.java:245)` ← `InputBuffer.realReadBytes`，即闸阻塞着、
   持有正文，尚未进入任何处理器。
3. **活堆直方图与 JFR 分配事件**——保持前后各取一次 `jcmd GC.class_histogram`，并录制一份启用
   `jdk.ObjectAllocationOutsideTLAB` / `jdk.ObjectAllocationInNewTLAB` 的 JFR（自定义配置，带精确
   `allocationSize` 与调用栈）。

读数：

- **1 MiB 块传输保持点：** 活的 `byte[]` 总量从 **47,033,320** 升到 **49,112,216** 字节，**+2,078,896 字节**。
  JFR 归因到 `readBoundedBody` 内 `ByteArrayOutputStream` 的增长：129,272 → 258,528 → 517,040 → 1,034,064 →
  **2,068,112** 字节容量。终止块之后，`toByteArray` 再分配 1,048,592。故缓冲**容量**峰值为约 2.07 MB
  （约为 `BODY_MAX` 的 2 倍），因为 socket 读不对齐、`ByteArrayOutputStream` 会翻倍；**持有的正文字节**
  仍 ≤ 1,048,576。
- **声明超限（1,048,577 与 8 MiB，只滴送 64 字节）：** 该轮 JFR 中 **零** 个 ≥ 100 KB 的 `byte[]` 分配。
  正文根本没被缓冲；拒绝由头决定。
- **块传输超限（1,048,577）：** 唯一的大块 `byte[]` 分配就是同一处有界的 `readBoundedBody` 增长到
  2,068,112 字节；随后缓冲丢弃、答 400。
- **被放行的 1 MiB 正文，在闸之后：** 正文被复制少数几次，每次都是 `BODY_MAX` 的常数倍：闸读取
  `1,048,592`；Jackson 形状校验约 1 MiB `char[]` + 约 1 MiB `String`；上游 `CacheRequestBodyWrapper`
  `1,048,592`；MCP 传输的 `StringHttpMessageConverter.readInternal` `1,048,592` + 约 1 MiB `String`；再一次
  Jackson 解析；以及访问日志的 SLF4J/logback 格式化数组 2,097,232、4,194,448、3,146,248 字节（单笔最大
  4,194,992）。这些都不随 1 MiB 正文以外的因素增长。

**附带发现——访问日志会复制正文。** 本非生产档下 `ApiAccessLogInterceptor` 会把完整请求正文写进
`[preHandle][开始请求 URL(/mcp) 参数(...)]`。本轮最长日志行 **1,048,754 个字符**，日志在若干次被放行的 1 MiB
请求后增长约 4 MB。超限请求**没有**产生日志行：再发三条超限请求后，日志仍为 322 行、`preHandle(/mcp)` 计数仍为
6——这佐证闸在拦截器（也就在业务逻辑）之前就拒了它们。

## 6. 结论

- **声明超限：** 在**业务之前**拒绝，正文读取零字节、正文缓冲零分配。
- **块传输超限：** 在**读取过程中**拒绝，恰在 `BODY_MAX + 1` 字节处；唯一的缓冲是有界读取器，容量 ≤ 2,068,112
  字节，随后丢弃。
- **等于或低于上限：** 正文整体读入后再做形状校验。「判定前整包读入」在这里成立，但整包被 1 MiB 上界约束，且
  上界本身在读取之前（声明）或读取之中（块传输）就已执行。

**结论：有界。** 1 MiB 上界对声明长度是真正的「缓冲前」边界，对块传输是真正的「读取中」边界。可归因于闸的单笔
最大分配是 1 MiB 正文对应的约 2.07 MB 缓冲容量；每笔被放行请求的瞬时堆峰值是 1 MiB 的小常数倍，其中最大的一项是
访问日志格式化（约 4 MB `char[]`），不是闸。

## 7. 未做与边界

- 单机、单库、未跑 CI、无第二位复核人。
- 未覆盖：非 JSON 内容类型（闸在读正文前即拒）、流式端点的 `GET` / `DELETE`、`Expect: 100-continue`、终止 TLS 的
  代理，以及 `/sse` + `/mcp/message` 这一对（只量了 `/mcp`）。
- Tomcat 保持默认（未覆盖 `server.tomcat.max-swallow-size`）。拒绝之后 Tomcat 可能吞掉并丢弃至多其 swallow
  上限的数据；那是连接卫生，不是应用缓冲，未计入上表。
- 被测 jar 是另一会话约 13:05 在共享工作区构建的，早于该会话提交 Route B 内容（`1b83ce4dcf`，13:11:16，后
  amend 为 `47f5eeb96e`）。来源已对照 `47f5eeb96e` 核过：闸的行号与正文上限块一致，Route B 的改动（受治理工具
  发布、每请求调用方持有器）不改变正文路径。
- 第一台宿主崩溃是共享 `target/` 目录上的并发重建碰撞；记录它是因为它影响了本次运行，不是关于闸的发现。
- 令牌已抹去。本任务未改动、未提交、未推送任何源码。
- 收尾：宿主（PID 30152）已停；`bl04-pg`、`bl04-redis` 已删；39921、39922、48311 无监听（只剩 `TIME_WAIT` 套接字）。
