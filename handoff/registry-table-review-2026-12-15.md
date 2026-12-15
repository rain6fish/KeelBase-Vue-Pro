# Registry table review — `conformance/ai-execution-paths.tsv`

Reviewed 2026-12-15 against `main` at `b9c3530add`. The review itself was read-only; the follow-up the verdict calls for was then applied on the same day (see the update below). Nothing committed.

## Update — the scanner was widened (2026-12-15, after this review)

Decision taken: widen the scanner rather than narrow the header. Changed, uncommitted:

- `scripts/check-ungoverned-tool-beans.mjs` — four chat-spine shapes added to `scanExecutionPaths`, read from comment-stripped code: `HANDS_TOOLS_TO_MODEL` (`.tools(...)` with an argument), `ASSEMBLES_TOOL_SETS` (`.buildTools(...)`), `BUILDS_TOOL_ADVISOR` (`buildAdvisor(...)`), `REGISTERS_EXTERNAL_TOOLS` (`class … implements Ai1ToolGovernor`). The module pointcut still cuts first; the whole-build path is untouched.
- `conformance/ai-execution-paths.tsv` — the four paths added as `tool` rows: `Ai1LlmChatTool` (governed), `Ai1SessionStreamTool` (governed), `Ai1RagTool` (governed), `YudaoAi1ToolGovernor` (partially-governed — the boundary cites it as a source of `ai1-mcp`/`ai1-skill`). The header now names the shapes and says a `partially-governed` row may be declared in the boundary object or cited there as one of its sources.
- New reading: `157 declared / 157 scanned (32 module / 51 tool / 69 tool-bean / 5 published-tool) — 0 unregistered, 0 stale, 0 allowlisted`, exit 0; `--whole-build` green (`2 ok / 0 failed`); `check-governance-registry.mjs` unchanged and green (79/79); keeper tests 15/15 (two added: each chat-spine shape is red while unregistered and green once named).
- The four shapes match exactly the four files and no others (checked against every `.java` under both roots; `.tools()` with empty parentheses — the MCP response accessors — is excluded).
- Still open, unchanged by this update: the `Ai1ExternalToolAdapter` posture ambiguity, the gate comparing ids only (not `kind`/`carrier`/`posture`), and the boundary object not yet naming the two handoff files as sources. The two handoff rows are `governed` under the header's literal rule (not declared partial in the boundary); if the posture should describe what a conduit carries, all three conduit rows — adapter, handoff, assembly — should move together.

## Verdict

**The table can serve as the gate's baseline; its header's "every path" claim needed correcting first.** (Corrected the same day by widening the scanner — see the update above; the table is now 157 rows.)

Against the gate's own shape set the table has **no difference in either direction** — 153 rows, 153 scanned paths, 0 extra, 0 missing, 0 stale, 0 carrier drift. As the denominator of `check-ungoverned-tool-beans.mjs` it is exact.

It is **not** yet "every path through which the AI reaches execution", as its header states. Four in-scope paths reach a model or the execution engine but match none of the scanner's shapes, so neither the scan nor the table sees them:

| # | Path | Evidence | Why the scan misses it |
|---|---|---|---|
| 1 | `Ai1LlmChatTool.chat` | `Ai1LlmChatTool.java:73` — `spec.tools(tools.toArray())`, the only explicit tool handoff under the two roots | plain `@Component` method; no `AiTool`, no `buildTools`, no tool-bearing `@Bean` |
| 2 | `Ai1SessionStreamTool.generate` | `Ai1SessionStreamTool.java:800-803` assembles MCP + SKILL + local tools, `:812` the RAG advisor, `:822` hands both to the model | `@Component implements SmartLifecycle`; the tools are built by factories that are registered, the handoff is not |
| 3 | `Ai1RagTool` | `Ai1RagTool.java:227` `buildAdvisor` — retrieval through the engine at R1 with audit rows | `@Component` returning an `Advisor`; no shape matches |
| 4 | `YudaoAi1ToolGovernor` | `YudaoAi1ToolGovernor.java:117` `registerAll`, `:125` `tools.register(...)` host-assembled + disabled-by-default | a registrar, not a bean/tool face |

Rows 1–2 are the ai1 chat spine; rows 3–4 are named by the gate's own `stated.paths` (`ai1-rag`, `ai1-mcp`/`ai1-skill`) as sources, yet have no table row. Two registries inside one file disagree about what counts as a path.

Adding those rows without widening the scanner would turn the gate **red** (`STALE` — the registry is the denominator, and `REGISTRY_ALLOWED` is empty). So the fix is a decision, not an edit: widen `scanExecutionPaths` to the chat spine, or narrow the header to "every path the gate's shapes can see".

## Method (scripted, full population — no sampling)

Every one of the 153 rows was checked; nothing was sampled.

1. **Structural check** (`scripts/verify-registry.mjs`, scratch): duplicate ids; id-prefix vs `kind`; `posture` vocabulary; `carrier` exists and is repo-relative; the type named in `id` is declared in `carrier`; `tool-bean` methods are actually `@Bean`-annotated in `carrier`; `module` carriers carry a module-service pointcut; `published-tool` names are in `PUBLISHED`.
2. **Independent re-scan**: a second implementation of the shape rules (its own comment stripper and a paren-balanced `@Bean` signature parser instead of the gate's 15-line cut) re-derived the path set; compared by id and by carrier.
3. **Blind-spot hunt**: every `.java` under both roots that mentions `AiTool`, `ToolCallback*`, `FunctionCallback`, `ToolCallbackProvider`, `@Tool`, `@Aspect`/`@Around`, `ChatModel`/`ChatClient`, or tool-resolution APIs, and has no row — 12 candidates, each read and classified.
4. **Handoff-call inventory**: grep for `spec.tools(`, `ToolCallbacks.from`, `defaultToolCallbacks`, `defaultTools`, `toolCallbacks(`, `ToolCallingManager`, `Prompt.chatClient.prompt()` across both roots. One handoff call site exists (`Ai1LlmChatTool:73`); one `ToolCallbacks.from` (`Ai1SkillToolFactory:144`, already registered).
5. **Boundary cross-check**: ran the gate with `--json` and compared every `stated.paths[].sources` file against the table's carriers.
6. **Posture semantics**: read the execution wiring (`YudaoGovernedAgentTools.buildTools` → `tools.catalogue()` → `engine.execute`; `YudaoChatToolGovernor`; `YudaoMcpGovernedTools`; the two ai1 factories; `Ai1ExternalToolAdapter`) and checked each posture class against it.

## Extra rows (table → code): 0

| Check | Result |
|---|---|
| duplicate ids | 0 |
| `kind` ≠ id prefix | 0 |
| posture outside `{seam, governed, partially-governed}` | 0 |
| carrier missing on disk | 0 |
| named type not declared in carrier | 0 (the 5 `published-tool` ids are names, not types — not applicable) |
| `@Bean` method absent from carrier | 0 |
| module carrier without `@Aspect`+`@Around`+pointcut | 0 / 32 |
| published name absent from `PUBLISHED` | 0 / 5 |
| `tool:` / `tool-bean:` carrier not a Spring component and not an `AiTool` implementer | 0 / 48 classes |
| `tool:` row matched only by the loose `@Aspect` shape (i.e. a false tool face) | 0 / 47 |
| `tool-bean:` row whose declared return type is not a tool type | 0 / 69 (`mcpGovernedToolCallbacks` returns `GovernedPublisher`, a `ToolCallbackProvider` subtype via the gate's provider closure — legitimate) |

No row points at deleted or unreachable code.

## Missing rows (code → table): 0 against the gate, 4 semantically

0 against the scanner's shape set (that is what the gate's set equality measures). The 4 semantic gaps are the table above. Each candidate from the blind-spot hunt that is **not** counted, with the reason:

- `YudaoToolFaceConfiguration` — its `@Bean ToolCallPlanner` builds the runtime's `SpringAiToolCallPlanner`; inspected at the jar (`keelbase4j-springai:0.1.22`), its `plan()` writes tool **names** into the system prompt and parses a JSON intent — it attaches no `ToolCallback`. The model chooses, the runtime executes. Not a tool-handoff path.
- `YudaoChatClientConfiguration` — supplies `ChatClient.Builder`/primary `ChatModel`; wiring.
- `Ai1LlmModelFactory`, `Ai1ChatModelResolver` — model construction.
- `TraceScopedToolCallback` — a wrapper used only along path 1.
- `Ai1LocalToolProvider`, `GovernedPublisher` — interfaces; `Ai1SkillExecutionContext` — a ThreadLocal carrier; `YudaoMcpGovernanceDeclarationGuard` — a guard; `YudaoRecordNames`, `GovernedToolFaces` — read the catalogue.
- `AiChatMessageServiceImpl` (`yudao-module-ai`, the `ai-chat` path) — a declared path but outside both scan roots by design; a scope statement, not a table defect.

## Posture mismatches: 0 definite, 1 ambiguous

- 32 `module` rows are `seam` and every carrier is genuinely an `@Aspect` with `@Around` and a module pointcut.
- 3 `partially-governed` rows (`Ai1McpToolFactory`, `Ai1SkillToolFactory`, `YudaoChatToolGovernor`) match the boundary's `ai1-mcp`, `ai1-skill`, `ai-chat` postures one for one.
- 113 `tool`/`tool-bean` `governed` rows (44 tool + 69 tool-bean) execute through `GovernedExecutionEngine` (catalogue tools are wrapped in `YudaoGovernedAgentTools.buildTools` and routed to `engine.execute`; the MCP publisher's callbacks do the same).
- 5 `published-tool` rows are the five read tools in `PUBLISHED`; writes are deliberately absent.
- **Ambiguity**: `tool:Ai1ExternalToolAdapter` is `governed`, while the external tools it executes are declared `partially-governed` in the boundary (no confirmation, no side-effect ledger). Under the header's letter ("`partially-governed` = declared in the boundary object") `governed` is defensible — the call does go through the engine. Under a plain reading of "fully governed" it should not be. One row, one decision needed.

## Gate-coverage observations

These are properties of the gate, not the table, but they decide what a green run proves:

1. The gate compares only `id` sets (`runRegistryCheck`). `kind`, `carrier` and `posture` are read but never asserted. A row with the right id and a wrong carrier or posture stays green — today the first two happen to be correct (0 drift), the third is unverified by any check and by any test (`check-ungoverned-tool-beans.test.mjs` writes `governed` in fixtures and asserts nothing about it).
2. `REGISTRY_ALLOWED` is empty, so there is no sanctioned way to declare a path the scanner cannot derive — which is why the four semantic gaps cannot be closed by rows alone.
3. There are two path registries — this TSV and `GovernedToolFaces.all()` / `check-governance-registry.mjs` — and they agree on the 47 tool faces only because `Demo01ContactTools` self-declares through `GovernedPath` instead of the hand catalogue. That is by design, but it means neither file alone is the full inventory.

## Reproduce

```
node scripts/check-ungoverned-tool-beans.mjs
node scripts/check-ungoverned-tool-beans.mjs --json
node scripts/check-governance-registry.mjs
node <scratch>/scripts/verify-registry.mjs
```

Readings at review time: gate `153 declared / 153 scanned — 0 unregistered, 0 stale, 0 allowlisted`, exit 0; governance registry `79 ok / 0 failed`; independent re-scan `153 paths, 0 extra, 0 missing, 0 carrier drift`. After the widening: gate `157 / 157 — 0 / 0 / 0`, `--whole-build` `2 ok / 0 failed`, keeper tests 15/15.

---

# 登记表复核 —— `conformance/ai-execution-paths.tsv`

复核日期 2026-12-15，对照 `main` 的 `b9c3530add`。复核本身全程只读；结论要求的后续改动于同日实施（见下方更新）。未提交。

## 更新 —— 扫描器已扩充（2026-12-15，复核之后）

已定方向：扩扫描器，而非收窄表头。改动（未提交）：

- `scripts/check-ungoverned-tool-beans.mjs` —— 在 `scanExecutionPaths` 里加入四条聊天主干形状，均从去掉注释的代码里读：`HANDS_TOOLS_TO_MODEL`（带参数的 `.tools(...)`）、`ASSEMBLES_TOOL_SETS`（`.buildTools(...)`）、`BUILDS_TOOL_ADVISOR`（`buildAdvisor(...)`）、`REGISTERS_EXTERNAL_TOOLS`（`class … implements Ai1ToolGovernor`）。模块 pointcut 仍先切；whole-build 路径未动。
- `conformance/ai-execution-paths.tsv` —— 四条路径作为 `tool` 行补入：`Ai1LlmChatTool`（governed）、`Ai1SessionStreamTool`（governed）、`Ai1RagTool`（governed）、`YudaoAi1ToolGovernor`（partially-governed——边界对象把它引为 `ai1-mcp`/`ai1-skill` 的出处）。表头现写明这些形状，并说明 `partially-governed` 行可以在边界对象里声明、或在其中被引为出处。
- 新读数：`157 declared / 157 scanned（32 module / 51 tool / 69 tool-bean / 5 published-tool）— 0 unregistered, 0 stale, 0 allowlisted`，exit 0；`--whole-build` 绿（`2 ok / 0 failed`）；`check-governance-registry.mjs` 不变且绿（79/79）；keeper 测试 15/15（新增两条：每条聊天主干形状未登记时红、点名后绿）。
- 四条形状恰好只命中这四个文件、没有别的（两个根下全部 `.java` 核过；空括号的 `.tools()`——MCP 响应读取器——已排除）。
- 本次更新未动、仍然待定的：`Ai1ExternalToolAdapter` 的姿态存疑；门禁只比 id（不比 `kind`/`carrier`/`posture`）；边界对象尚未把两个交接文件列为出处。两条交接行按表头字面规则记为 `governed`（未在边界里声明 partial）；若姿态要描述「通道携带什么」，三条通道行——adapter、交接、装配——应一起改。

## 结论

**表可作门禁的基线；但表头「每条路径」的全量断言，需先修正。**（已于同日通过扩扫描器修正——见上方更新；表现为 157 行。）

对着门禁自己的形状集合，表在两个方向上**都没有差集**——153 行、153 条扫描路径、多余 0、缺失 0、过期 0、carrier 漂移 0。作为 `check-ungoverned-tool-beans.mjs` 的分母，它是准的。

但它**还不是**表头所写的「AI 到达执行的每一条路径」。两条根目录内、共 4 条路径能到达模型或执行引擎，却不匹配扫描器的任何形状，于是扫描和表都看不见它们：

| # | 路径 | 证据 | 扫描漏掉的原因 |
|---|---|---|---|
| 1 | `Ai1LlmChatTool.chat` | `Ai1LlmChatTool.java:73` —— `spec.tools(tools.toArray())`，两个根下唯一一处显式工具交接 | 普通 `@Component` 方法；无 `AiTool`、无 `buildTools`、无工具型 `@Bean` |
| 2 | `Ai1SessionStreamTool.generate` | `Ai1SessionStreamTool.java:800-803` 装配 MCP + SKILL + 本地工具，`:812` 装配 RAG advisor，`:822` 一并交给模型 | `@Component implements SmartLifecycle`；工厂被登记了，交接点没有 |
| 3 | `Ai1RagTool` | `Ai1RagTool.java:227` `buildAdvisor` —— 检索经引擎走 R1、留审计行 | `@Component` 返回 `Advisor`；没有形状能匹配 |
| 4 | `YudaoAi1ToolGovernor` | `YudaoAi1ToolGovernor.java:117` `registerAll`、`:125` `tools.register(...)` 宿主装配且默认禁用 | 它是注册端，不是 bean/工具面 |

第 1–2 条是 ai1 聊天主干；第 3–4 条由门禁自己的 `stated.paths`（`ai1-rag`、`ai1-mcp`/`ai1-skill`）作为出处点名，却没有表行。同一份文件里的两套登记对「什么算一条路径」不一。

只加行而不扩扫描会让门禁**变红**（`STALE`——登记表是分母，且 `REGISTRY_ALLOWED` 为空）。所以这是一条待裁的决定，不是一次改表：要么把 `scanExecutionPaths` 扩到聊天主干，要么把表头收窄成「扫描器形状能看见的每条路径」。

## 方法（脚本化、全量普查，未抽样）

153 行逐行核对，没有抽样。

1. **结构核对**（`scripts/verify-registry.mjs`，草稿目录）：重复 id；id 前缀与 `kind`；`posture` 取值；`carrier` 存在且为仓库相对路径；`id` 里的类型在该文件里有声明；`tool-bean` 方法确为 `carrier` 里的 `@Bean`；`module` 的 carrier 带模块 service pointcut；`published-tool` 名在 `PUBLISHED` 里。
2. **独立重扫**：用第二套实现（自写去注释、按括号配平解析 `@Bean` 签名，而非门禁的 15 行截断）重新推出路径集合，按 id 与 carrier 双向比对。
3. **盲区普查**：两个根下所有提到 `AiTool`、`ToolCallback*`、`FunctionCallback`、`ToolCallbackProvider`、`@Tool`、`@Aspect`/`@Around`、`ChatModel`/`ChatClient` 或工具解析 API 的 `.java` 文件，凡无表行者——12 个候选，逐个读判。
4. **交接调用清点**：在两个根内 grep `spec.tools(`、`ToolCallbacks.from`、`defaultToolCallbacks`、`defaultTools`、`toolCallbacks(`、`ToolCallingManager`、`ChatClient.prompt()`。根内只有一处交接调用（`Ai1LlmChatTool:73`）；一处 `ToolCallbacks.from`（`Ai1SkillToolFactory:144`，已登记）。
5. **边界交叉核对**：以 `--json` 跑门禁，把 `stated.paths[].sources` 的每个文件与表的 carrier 对照。
6. **姿态语义**：读执行接线（`YudaoGovernedAgentTools.buildTools` → `tools.catalogue()` → `engine.execute`；`YudaoChatToolGovernor`；`YudaoMcpGovernedTools`；ai1 两个工厂；`Ai1ExternalToolAdapter`），按姿态类别逐一核对。

## 多余行（表 → 代码）：0

| 核对项 | 结果 |
|---|---|
| 重复 id | 0 |
| `kind` 与 id 前缀不符 | 0 |
| posture 不在 `{seam, governed, partially-governed}` | 0 |
| carrier 在磁盘上不存在 | 0 |
| id 里的类型未在 carrier 声明 | 0（5 条 `published-tool` 的名字不是类型，不适用） |
| carrier 里没有该 `@Bean` 方法 | 0 |
| module carrier 缺 `@Aspect`+`@Around`+pointcut | 0 / 32 |
| 发布名不在 `PUBLISHED` | 0 / 5 |
| `tool:` / `tool-bean:` 的 carrier 既非 Spring 组件、也不实现 `AiTool` | 0 / 48 个类 |
| 仅靠宽松 `@Aspect` 形状命中的 `tool:` 行（即假工具面） | 0 / 47 |
| 声明返回类型不是工具类型的 `tool-bean:` 行 | 0 / 69（`mcpGovernedToolCallbacks` 返回 `GovernedPublisher`，按门禁的 provider 闭包是 `ToolCallbackProvider` 子类型，成立） |

没有一行指向已删除或不可达的代码。

## 缺失行（代码 → 表）：对门禁 0，语义上 4

对扫描器形状集合是 0（这正是门禁集合相等所测的）。4 条语义缺口即上表。盲区普查中**不计入**的候选及理由：

- `YudaoToolFaceConfiguration` —— 它的 `@Bean ToolCallPlanner` 建的是运行时的 `SpringAiToolCallPlanner`；在 jar 里核过（`keelbase4j-springai:0.1.22`），`plan()` 把工具**名字**写进系统提示、解析 JSON 意图，不挂任何 `ToolCallback`。模型只选，执行仍在运行时。不算工具交接路径。
- `YudaoChatClientConfiguration` —— 提供 `ChatClient.Builder` 与 primary `ChatModel`，属接线。
- `Ai1LlmModelFactory`、`Ai1ChatModelResolver` —— 模型构造。
- `TraceScopedToolCallback` —— 仅在第 1 条路径上用的包装。
- `Ai1LocalToolProvider`、`GovernedPublisher` —— 接口；`Ai1SkillExecutionContext` —— ThreadLocal 载体；`YudaoMcpGovernanceDeclarationGuard` —— 守卫；`YudaoRecordNames`、`GovernedToolFaces` —— 读目录。
- `AiChatMessageServiceImpl`（`yudao-module-ai`，`ai-chat` 路）—— 已声明的路径，但按设计在两个扫描根之外；属射程声明，不是表的缺陷。

## 状态不符：确定 0 条，存疑 1 条

- 32 条 `module` 行 posture 为 `seam`，且每个 carrier 确为带 `@Around` 与模块 pointcut 的 `@Aspect`。
- 3 条 `partially-governed` 行（`Ai1McpToolFactory`、`Ai1SkillToolFactory`、`YudaoChatToolGovernor`）与边界的 `ai1-mcp`、`ai1-skill`、`ai-chat` 姿态一一对应。
- 113 条 `tool`/`tool-bean` 的 `governed` 行（44 条 tool + 69 条 tool-bean）都经 `GovernedExecutionEngine` 执行（目录工具在 `YudaoGovernedAgentTools.buildTools` 里被包成回调、走 `engine.execute`；MCP 发布器的回调同样如此）。
- 5 条 `published-tool` 是 `PUBLISHED` 里的五个读工具；写工具刻意不在其中。
- **存疑**：`tool:Ai1ExternalToolAdapter` 记 `governed`，而它执行的外部工具在边界里是 `partially-governed`（无确认、无副作用台账）。按表头字面（`partially-governed` = 在边界对象里声明过），`governed` 说得通——调用确实过引擎；按「完全受治理」的通俗读法，它不该是。一行，一个待定的口径。

## 门禁覆盖面观察

这些是门禁的性质、不是表的属性，但决定了绿色读数证明了什么：

1. 门禁只比 `id` 集合（`runRegistryCheck`）。`kind`、`carrier`、`posture` 被读出、却从不比对。id 对、carrier 或 posture 错的行照样绿——今天前两者恰好正确（漂移 0），第三列没有任何检查、也没有任何测试盯（`check-ungoverned-tool-beans.test.mjs` 在 fixture 里写 `governed`，却对它没有任何断言）。
2. `REGISTRY_ALLOWED` 为空，故不存在「声明一条扫描器推不出来的路径」的合法通道——这正是 4 条语义缺口无法只靠加行关上的原因。
3. 仓里有两套路径登记——本 TSV 与 `GovernedToolFaces.all()` / `check-governance-registry.mjs`；它们只在 47 个工具面上一致，且靠 `Demo01ContactTools` 经 `GovernedPath` 自报、而不进手写目录才对齐。这是设计如此，但也意味着任何单独一份都不是完整清单。

## 复现

```
node scripts/check-ungoverned-tool-beans.mjs
node scripts/check-ungoverned-tool-beans.mjs --json
node scripts/check-governance-registry.mjs
node <草稿目录>/scripts/verify-registry.mjs
```

复核时读数：门禁 `153 declared / 153 scanned — 0 unregistered, 0 stale, 0 allowlisted`、exit 0；治理登记处 `79 ok / 0 failed`；独立重扫 `153 paths, 0 extra, 0 missing, 0 carrier drift`。扩充后：门禁 `157 / 157 — 0 / 0 / 0`，`--whole-build` `2 ok / 0 failed`，keeper 测试 15/15。
