# MCP tool-level `isError: true` audited as `outcome: 'executed'` — 2026-12-15

Read-only investigation. No source change, no commit, no push. The test run below wrote only
`yudao-module-ai1-springai/target/surefire-reports`.

Source note: the task points at `handoff/bl35-real-mcp-2026-12-15.md`. That file is not present in
this checkout (checked the repo and every worktree). The observation is reconstructed from the code
and from the existing test that pins the current behaviour.

Decision (2026-12-15): Option A adopted.

## 1. Finding

The governed MCP call path is:

1. `Ai1McpToolFactory.buildTools` registers the body
   `arguments -> mcpClientTool.callTool(mcp, tool.name(), arguments)`
   (`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/mcp/Ai1McpToolFactory.java:100-102`).
2. `Ai1McpClientTool.callTool` calls `client.callTool(request)` and returns `readText(result)`
   (`.../harness/mcp/Ai1McpClientTool.java:126-151`, return at `:149`).
3. `readText` reads `content()`, `structuredContent()` and `toString()` and **never reads
   `result.isError()`** (`.../harness/mcp/Ai1McpClientTool.java:415-428`). In the MCP SDK
   (`io.modelcontextprotocol.sdk:mcp-core:2.0.1`) `CallToolResult.isError()` is a nullable `Boolean`;
   no production code in this repo reads `CallToolResult.isError()`.
4. `Ai1ExternalToolAdapter.execute` wraps any non-throwing body result in `ToolResult.ok(...)`; only a
   thrown `RuntimeException` becomes `ToolResult.fail(...)`
   (`yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/Ai1ExternalToolAdapter.java:76-82`,
   `ok` at `:78`, `fail` at `:80`).
5. `YudaoAi1ToolGovernor.execute` hands the call to `GovernedExecutionEngine.execute`
   (`yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoAi1ToolGovernor.java:144-153`).
6. `GovernedExecutionEngine.run` writes the final audit row with
   `outcome = ToolResult.success() ? "executed" : "failed"` and `error = !ToolResult.success()`, and
   returns `ExecutionOutcome.executed(data, effectId)` on success or
   `new ExecutionOutcome("error", null, null, null, error)` on failure. This class is not in the repo;
   it is `cn.com.keelbase:keelbase4j-core:0.1.22`, class
   `cn.com.keelbase.runtime.engine.GovernedExecutionEngine`, method
   `run(AiTool, Map, Principal, String, String, String)`. The bytecode evidence is at offsets
   `426-441` (audit outcome ternary) and `457-493` (returned outcome). A prior ADR records the same
   terminal append at source lines `GovernedExecutionEngine.run:732-736`
   (`handoff/w44-l2l3-adr-1212.md:42`).

So the `isError` bit is dropped at step 3 and cannot reach steps 4-6. The audit is internally
consistent, but its premise — "`ToolResult.ok` means the tool succeeded" — is false for an MCP
tool-level error.

A useful contrast: a JSON-RPC business error is **not** dropped. `callTool` rethrows `McpError`
(`Ai1McpClientTool.java:135-137`); `McpError extends RuntimeException`, so the adapter turns it into
`ToolResult.fail` and the engine records `failed`. Only the tool-level `isError: true` result — a
successful JSON-RPC response carrying an error flag — is recorded as `executed`.

## 2. What `executed` means

`executed` is the completion verdict, not the "was invoked" marker:

- The engine writes a separate `attempted` row before it calls the tool (`outcome="attempted"`,
  detail `<tool> attempted`). The read face states explicitly that `attempted` is **not a verdict**
  (`keelbase-ui/host-overlay/src/keelbase/labels.ts:368-374`).
- The final row's `outcome` is `executed` only when `ToolResult.success()` is true; otherwise
  `failed` (engine `run`, bytecode `426-441`).
- The read face renders `executed` as success and `failed` as danger
  (`keelbase-ui/host-overlay/src/keelbase/labels.ts:375-394`), and `resultText` / `effectiveOutcome`
  prefer `outcome` over `isError` (`keelbase-ui/host-overlay/src/views/keelbase/governance/AuditChainPage.vue:881-894`).

Therefore recording a tool-level failure as `executed` is a semantic defect, not a naming choice.

## 3. Is the failure recorded anywhere else?

- The final audit row's `detail` is `<tool> -> ok` on success (engine recipe `\u0001 -> \u0001` with
  `ok`); on failure it would be `<tool> -> fail: <error>` (recipe `fail: \u0001`). For
  `isError: true` the detail is `ok`, so the ledger carries no trace.
- `ai1_session_message` stores only `role`, `reasoning`, `content`, `status`
  (`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/session/Ai1SessionMessageDO.java:38-58`).
  There is no tool-result or `isError` field; the model-facing text is not persisted as a tool message.
- The admin connectivity test does record a failure (`isError=true`, `outcome=null`) in its own
  `analyze` row (`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/mcp/Ai1McpServiceImpl.java:167-219`),
  but that is a different action and does not cover tool calls.

No other ledger records the tool-level failure.

## 4. Reproduction

Command (use JDK 25: this checkout's test classes are class-file 69, and JDK 17 surefire fails before
running):

```bash
export JAVA_HOME=/d/Develop/jdk-25
mvn -o -pl yudao-module-ai1-springai \
  -Dtest='Ai1McpClientToolRecoveryTest#testCallTool_resultKeepsClient' \
  -DfailIfNoTests=false test
```

Observed: `Tests run: 2, Failures: 0`; `[2]` is `isError=true`. The test asserts that `callTool`
returns `"工具结果"` for both values
(`yudao-module-ai1-springai/src/test/java/cn/iocoder/yudao/module/ai1/harness/mcp/Ai1McpClientToolRecoveryTest.java:178-195`).
That is the drop; the mapping to `executed` follows deterministically from the adapter's
`ToolResult.ok` and the engine's ternary.

For an end-to-end reading, point the stack at an MCP server that answers `tools/call` with
`{content:[...], isError:true}`, run one ai1 turn, then:

```sql
select outcome, is_error, detail
from ai_audit_logs
where tool = '<tool>'
order by id desc
limit 2;
```

Current: `executed | f | <tool> -> ok`. Expected after a fix: `failed | t | <tool> -> fail: ...`.

## 5. Options and impact

### Option A — map `isError` to the existing `failed` outcome (recommended)

Change `Ai1McpClientTool.callTool` to inspect `Boolean.TRUE.equals(result.isError())` and throw a
dedicated `RuntimeException` carrying `readText(result)` **after** the client-call try/catch, so the
failure does not evict the cached client. `Ai1ExternalToolAdapter` already maps a `RuntimeException`
to `ToolResult.fail`, and the engine already writes `outcome='failed'`, `error=true`, detail
`<tool> -> fail: <text>`. The model still sees the text through `Ai1GovernedOutcome.forModel()`
(`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/governance/Ai1GovernedOutcome.java:21-34`).

- Contract: none. `failed` and `error` already exist in the frozen `ai-audit-log-row v5`
  vocabulary (`labels.ts:37-40`).
- Read face: no change; `failed` is already red (`labels.ts:389-390`).
- Tests: `testCallTool_resultKeepsClient(true)` must be updated — it currently pins the drop. Rewrite
  it to assert the client is kept **and** the call reports a failure (catch the exception, then run a
  non-error call on the same cached client). No other test exercises the real `readText` with
  `isError`; `YudaoAi1McpWriteConfirmationTest` and the scenario scripts use bodies that return
  strings and are unaffected.
- Caveat: transport failures already land in `failed` through the adapter, so Option A groups "tool
  reported a failure" with "the call could not complete"; the detail text distinguishes them. If that
  grouping is unacceptable, see Option B.
- Blast radius: one production method (`callTool`) plus one test.

### Option B — a dedicated `tool_error` outcome value (contract-gated; listed only)

Emit a new audit outcome value (and a matching `ExecutionOutcome.status()`) for "the tool ran and
reported a failure", distinct from `failed` and `executed`.

- Contract: **requires an audit contract version bump**. The outcome vocabulary is frozen in
  `ai-audit-log-row v5` (`labels.ts:35-40`), and the runtime engine (`keelbase4j-core`) must learn
  the new value. Bump `keelbase4j-core` and the audit schema to a new version.
- Read face: new i18n word, tag colour and meaning, six-question text, CSV/export mapping, and any
  validator that rejects unknown outcomes. An unknown audit outcome has no label key and falls
  through to the `default` tag branch (`labels.ts:391-392`), so the contract still needs the enum.
- Tests/goldens: every consumer that enumerates outcomes, plus a new scenario assertion. No in-repo
  test asserts an MCP `isError` row today, so the change is additive, but the version bump is real.
- Semantics: the cleanest machine-readable answer; the most work and the only option that hits the
  stop condition.

### Option C — keep `executed`, carry `isError` + text in `detail`, annotate the read face

- Requires a runtime change first: `ToolResult` has no "ok but reported error" field
  (`success`/`data`/`error`/`beforeSnapshot` only), and the engine's success detail is always `ok`.
  Either add a field to `ToolResult` and teach the engine to write it, or include `data` in the detail
  (not recommended: it changes every executed row and may persist large or sensitive output).
- Audit contract: unchanged if the change is confined to the free-text `detail`; a structured
  `reportedError` field would bump `ai-audit-log-row`.
- Read face: the outcome tag and six-question result stay green `executed` unless the UI learns a new
  caveat rule; the machine-readable `outcome` remains success, which misleads consumers that key on
  it.
- Blast radius: runtime API + engine + host version bump + read-face rule + tests. Larger than
  Option A, with a weaker machine-readable verdict.

### "Keep the status quo and only annotate the read face" is not viable on its own

The current row contains no trace of the tool-level error (`outcome=executed`, `is_error=false`,
`detail=ok`), and `ai1_session_message` has no tool-result field. A read-face-only change has nothing
to read; it collapses into Option C (record the bit first, then annotate).

## 6. Recommendation

Option A. It fixes the verdict with no contract change, reuses the existing failure path and
vocabulary, keeps the model-facing text, and touches one production method (`callTool`) plus one test.
If the team needs "tool reported a failure" to be distinct from "the call failed to complete", take
Option B as a versioned follow-up rather than adding a silent value.

Open points for the owning session:

1. Does the ledger need to distinguish "tool reported a failure" from "the call could not complete"?
   If yes, Option B; if no, Option A.
2. Should the MCP error text be clipped or redacted before it reaches the audit detail? The
   connect-test path already clips (`Ai1McpServiceImpl.java`, `clip(message)` at `:206`).
3. The referenced `handoff/bl35-real-mcp-2026-12-15.md` is not in this checkout; the observation was
   reconstructed from the code and the existing test.

## 7. Implementation (2026-12-15)

Option A applied in `Ai1McpClientTool.java`:

- `callTool` now reads `CallToolResult.isError()`; when it is `true`, it throws
  `McpToolReportedFailureException(readText(result))` **after** the client-call try/catch
  (`Ai1McpClientTool.java:149-159`). The eviction branch is not entered, so the cached client
  survives a tool-level error.
- The exception is a `RuntimeException`, so `Ai1ExternalToolAdapter:76-82` already turns it into
  `ToolResult.fail`; the engine writes `outcome='failed'`, `error=true`, detail
  `<tool> -> fail: <text>`, and `Ai1GovernedOutcome.forModel()` still returns the text to the model.
- `Ai1McpClientToolRecoveryTest.testCallTool_resultKeepsClient` now asserts the failure is reported
  and the same cached client serves the next call.

Tests: `Ai1McpClientToolRecoveryTest` (18) and `Ai1McpToolFactoryTest` (10) pass on JDK 25 — 28/28.
No commit, no push.

---

# MCP 工具级 `isError: true` 被审计成 `outcome: 'executed'` —— 2026-12-15

只读调查。未改源码、未提交、未推送。下面的测试运行只写了
`yudao-module-ai1-springai/target/surefire-reports`。

来源说明：任务指向 `handoff/bl35-real-mcp-2026-12-15.md`。本检出（仓库与全部 worktree）都没有这个文件。
观察段由代码与那条钉住现状的测试重建。

决定（2026-12-15）：采用选项 A。

## 1. 结论

受治理的 MCP 调用路径是：

1. `Ai1McpToolFactory.buildTools` 注册执行体
   `arguments -> mcpClientTool.callTool(mcp, tool.name(), arguments)`
   （`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/mcp/Ai1McpToolFactory.java:100-102`）。
2. `Ai1McpClientTool.callTool` 调 `client.callTool(request)`，返回 `readText(result)`
   （`.../harness/mcp/Ai1McpClientTool.java:126-151`，返回在 `:149`）。
3. `readText` 只读 `content()`、`structuredContent()` 与 `toString()`，**从不读 `result.isError()`**
   （`.../harness/mcp/Ai1McpClientTool.java:415-428`）。MCP SDK
   （`io.modelcontextprotocol.sdk:mcp-core:2.0.1`）的 `CallToolResult.isError()` 是可空 `Boolean`；
   本仓生产代码没有任何一处读 `CallToolResult.isError()`。
4. `Ai1ExternalToolAdapter.execute` 把不抛异常的返回一律包成 `ToolResult.ok(...)`；只有抛出的
   `RuntimeException` 才变成 `ToolResult.fail(...)`
   （`yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/Ai1ExternalToolAdapter.java:76-82`，
   `ok` 在 `:78`，`fail` 在 `:80`）。
5. `YudaoAi1ToolGovernor.execute` 把调用交给 `GovernedExecutionEngine.execute`
   （`yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoAi1ToolGovernor.java:144-153`）。
6. `GovernedExecutionEngine.run` 写最后一条审计行：`outcome = ToolResult.success() ? "executed" : "failed"`、
   `error = !ToolResult.success()`；成功返回 `ExecutionOutcome.executed(data, effectId)`，失败返回
   `new ExecutionOutcome("error", null, null, null, error)`。该类不在仓内，属
   `cn.com.keelbase:keelbase4j-core:0.1.22` 的
   `cn.com.keelbase.runtime.engine.GovernedExecutionEngine`，方法
   `run(AiTool, Map, Principal, String, String, String)`；字节码证据在偏移 `426-441`（审计结局三元式）
   与 `457-493`（返回的 outcome）。早先的 ADR 把同一条终局追加记在源码
   `GovernedExecutionEngine.run:732-736`（`handoff/w44-l2l3-adr-1212.md:42`）。

于是 `isError` 位在第 3 步被丢掉，到不了第 4-6 步。审计自身是自洽的，但它的前提——「`ToolResult.ok`
即工具成功」——对 MCP 工具级错误并不成立。

一个有用的对照：JSON-RPC 业务错误**没有**被丢掉。`callTool` 会把 `McpError` 重抛
（`Ai1McpClientTool.java:135-137`）；`McpError extends RuntimeException`，故适配器把它转成
`ToolResult.fail`，引擎记 `failed`。只有工具级 `isError: true` 这一种——JSON-RPC 成功、结果里带错误
标志——被记成 `executed`。

## 2. `executed` 指什么

`executed` 是完成后的裁决，不是「已发起」的标记：

- 引擎在真正调用之前另写一条 `attempted` 行（`outcome="attempted"`，detail 为 `<tool> attempted`）。
  读面明说 `attempted` **不是一个判定**（`keelbase-ui/host-overlay/src/keelbase/labels.ts:368-374`）。
- 最后一行的 `outcome` 只在 `ToolResult.success()` 为真时才是 `executed`，否则是 `failed`
  （引擎 `run`，字节码 `426-441`）。
- 读面把 `executed` 画成成功、`failed` 画成危险色（`keelbase-ui/host-overlay/src/keelbase/labels.ts:375-394`），
  `resultText` / `effectiveOutcome` 优先取 `outcome` 而不是 `isError`
  （`keelbase-ui/host-overlay/src/views/keelbase/governance/AuditChainPage.vue:881-894`）。

因此把工具级失败记成 `executed` 是语义缺陷，不是命名取舍。

## 3. 别处有没有记录失败

- 最后一条审计行的 `detail` 成功时是 `<tool> -> ok`（引擎配方 `\u0001 -> \u0001` 配合 `ok`）；失败时会是
  `<tool> -> fail: <error>`（配方 `fail: \u0001`）。`isError: true` 时 detail 是 `ok`，台账上没有痕迹。
- `ai1_session_message` 只存 `role`、`reasoning`、`content`、`status`
  （`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/dal/dataobject/session/Ai1SessionMessageDO.java:38-58`）。
  没有工具结果字段或 `isError` 字段；给模型看的那段文字没有作为工具消息落库。
- 管理端的连通测试确实记失败（`isError=true`、`outcome=null`），写在自己的 `analyze` 行
  （`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/service/mcp/Ai1McpServiceImpl.java:167-219`），
  但那是另一个动作，不覆盖工具调用。

没有其它台账记录工具级失败。

## 4. 复现

命令（用 JDK 25：本检出的测试类是 class-file 69，JDK 17 的 surefire 在跑之前就会失败）：

```bash
export JAVA_HOME=/d/Develop/jdk-25
mvn -o -pl yudao-module-ai1-springai \
  -Dtest='Ai1McpClientToolRecoveryTest#testCallTool_resultKeepsClient' \
  -DfailIfNoTests=false test
```

实测：`Tests run: 2, Failures: 0`；`[2]` 即 `isError=true`。该测试断言两种取值下 `callTool` 都返回
`"工具结果"`
（`yudao-module-ai1-springai/src/test/java/cn/iocoder/yudao/module/ai1/harness/mcp/Ai1McpClientToolRecoveryTest.java:178-195`）。
这就是丢弃点；映射到 `executed` 由适配器的 `ToolResult.ok` 与引擎的三元式确定性推出。

端到端读数：让栈指向一个对 `tools/call` 回 `{content:[...], isError:true}` 的 MCP 服务，跑一轮 ai1，
然后：

```sql
select outcome, is_error, detail
from ai_audit_logs
where tool = '<tool>'
order by id desc
limit 2;
```

现状：`executed | f | <tool> -> ok`。修好后应为：`failed | t | <tool> -> fail: ...`。

## 5. 选项与影响面

### 选项 A —— 把 `isError` 映射到既有的 `failed`（推荐）

让 `Ai1McpClientTool.callTool` 检查 `Boolean.TRUE.equals(result.isError())`，在客户端调用的
try/catch **之后**抛出专用 `RuntimeException`，携带 `readText(result)`，这样失败不会驱逐缓存的客户端。
`Ai1ExternalToolAdapter` 已把 `RuntimeException` 转成 `ToolResult.fail`，引擎已会写 `outcome='failed'`、
`error=true`、detail `<tool> -> fail: <text>`。模型仍通过 `Ai1GovernedOutcome.forModel()` 看到那段文字
（`yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/governance/Ai1GovernedOutcome.java:21-34`）。

- 契约：不需要改。`failed` 与 `error` 已在冻结的 `ai-audit-log-row v5` 词表里（`labels.ts:37-40`）。
- 读面：不用改；`failed` 已是红色（`labels.ts:389-390`）。
- 测试：必须更新 `testCallTool_resultKeepsClient(true)`——它现在钉住的正是丢弃行为。改成断言客户端仍被保留
  **且**这次调用报失败（捕获异常后，用同一个缓存客户端再跑一次非错误调用）。没有别的测试用真实
  `readText` 跑 `isError`；`YudaoAi1McpWriteConfirmationTest` 与场景脚本用的执行体返回字符串，不受影响。
- 注意：传输失败经适配器本来就落在 `failed`，故选项 A 会把「工具报了失败」与「调用没能完成」放在同一个
  结局里；detail 文字区分两者。若不能接受这种合并，见选项 B。
- 影响面：一个生产方法（`callTool`）加一条测试。

### 选项 B —— 新增专用的 `tool_error` 结局值（要契约，只列不实施）

为「工具跑了并报了失败」发一个新的审计结局值（以及对应的 `ExecutionOutcome.status()`），与 `failed`、
`executed` 都区分开。

- 契约：**需要审计契约版本升级**。结局词表冻结在 `ai-audit-log-row v5`（`labels.ts:35-40`），运行时引擎
  （`keelbase4j-core`）也必须认识这个新值。要升 `keelbase4j-core` 与审计 schema 的版本。
- 读面：新 i18n 词、颜色与含义、六问文字、CSV/导出映射，以及任何拒绝未知结局的校验器。未知的审计结局
  没有词表键，会落到标签的 `default` 分支（`labels.ts:391-392`），故契约仍要补这个枚举。
- 测试/基准：所有枚举结局的消费方，外加一条新场景断言。仓内目前没有断言 MCP `isError` 行的测试，故改动是
  增量式的，但版本升级是实打实的。
- 语义：机器可读答案最干净；工作量最大，也是唯一撞上停止条件的选项。

### 选项 C —— 维持 `executed`，把 `isError` 与错误文本放进 `detail`，读面加标注

- 先得改运行时：`ToolResult` 没有「成功但报了错」的字段（只有
  `success`/`data`/`error`/`beforeSnapshot`），而引擎成功时的 detail 恒为 `ok`。要么给 `ToolResult`
  加字段并让引擎写出来，要么把 `data` 塞进 detail（不推荐：会改变每一条 executed 行，并可能把大段或敏感
  输出落进台账）。
- 审计契约：若只改自由文本 `detail`，契约不变；若新增结构化的 `reportedError` 字段，则要升
  `ai-audit-log-row`。
- 读面：除非 UI 学会一条新的提示规则，否则结局标签与六问结果仍是绿色 `executed`；机器可读的 `outcome`
  仍是成功，会误导按它取值的消费方。
- 影响面：运行时 API + 引擎 + 宿主版本升级 + 读面规则 + 测试。比选项 A 大，机器可读裁决却更弱。

### 「维持现状、只在读面标注」单独不可行

当前行里没有任何工具级错误的痕迹（`outcome=executed`、`is_error=false`、`detail=ok`），
`ai1_session_message` 也没有工具结果字段。只改读面就没有东西可读；它只能并进选项 C（先记下这一位，再加
标注）。

## 6. 建议

选选项 A。它不改契约就修正了裁决，复用既有失败路径与词表，保留给模型看的文字，只动一个生产方法
（`callTool`）加一条测试。若团队需要把「工具报了失败」与「调用没能完成」区分开，再把选项 B 作为带版本号
的后续，而不是悄悄加一个值。

给归属会话的待决点：

1. 台账是否需要区分「工具报了失败」与「调用没能完成」？需要则选项 B，不需要则选项 A。
2. MCP 错误文本进审计 detail 前要不要截断或脱敏？连通测试那条路径已经截断
   （`Ai1McpServiceImpl.java`，`:206` 的 `clip(message)`）。
3. 任务引用的 `handoff/bl35-real-mcp-2026-12-15.md` 不在本检出；观察段由代码与既有测试重建。

## 7. 实施（2026-12-15）

选项 A 已落在 `Ai1McpClientTool.java`：

- `callTool` 读 `CallToolResult.isError()`；为 `true` 时在客户端调用 try/catch **之后**抛出
  `McpToolReportedFailureException(readText(result))`（`Ai1McpClientTool.java:149-159`）。驱逐分支
  不会进入，故工具级错误不会丢掉缓存的客户端。
- 该异常是 `RuntimeException`，`Ai1ExternalToolAdapter:76-82` 已会把它转成 `ToolResult.fail`；引擎写
  `outcome='failed'`、`error=true`、detail `<tool> -> fail: <text>`，`Ai1GovernedOutcome.forModel()`
  仍把这段文字交给模型。
- `Ai1McpClientToolRecoveryTest.testCallTool_resultKeepsClient` 改为断言失败被报出，且下一次调用复用
  同一个缓存客户端。

测试：`Ai1McpClientToolRecoveryTest`（18 条）与 `Ai1McpToolFactoryTest`（10 条）在 JDK 25 上通过，
28/28。未提交、未推送。
