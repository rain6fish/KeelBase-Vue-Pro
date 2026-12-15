# Posture definition for `conformance/ai-execution-paths.tsv` (2026-12-15)

The analysis was read-only. After it, the user authorized the three-row change on the same day; it was
applied to `conformance/ai-execution-paths.tsv` and `scripts/check-ungoverned-tool-beans.mjs` (uncommitted).
The analysis below is the pre-change reading; the update section records what was applied.

## Update — applied (2026-12-15)

Authorized after the report: "按规则 P 改这三行". Applied, uncommitted:

- `conformance/ai-execution-paths.tsv` — three cells moved `governed` → `partially-governed`:
  `Ai1ExternalToolAdapter`, `Ai1LlmChatTool`, `Ai1SessionStreamTool`.
- `scripts/check-ungoverned-tool-beans.mjs` — `Ai1LlmChatTool.java:73` and
  `Ai1SessionStreamTool.java:822` added to both `ai1-mcp.sources` and `ai1-skill.sources`.
- Header — the positive definition of `governed` was added to the TSV on a later request the same day
  (lines 17-22 English, 39-43 Chinese). The gate logic is unchanged.
- Readings: gate `157 declared / 157 scanned — 0 unregistered, 0 stale, 0 allowlisted`, exit 0; Rule P
  audit 0 mismatches; keeper test 15/15; posture tally `32 seam / 118 governed / 7 partially-governed`.

## 1. The question

`tool:Ai1ExternalToolAdapter` is recorded `governed`, but the boundary object (the `--json` output of
`scripts/check-ungoverned-tool-beans.mjs`, `stated.paths`) declares the external-tool paths `ai1-mcp` and
`ai1-skill` `partially-governed` and cites the adapter as one of their sources. Is the row wrong, or does
the column ask a different question than "is this path fully governed"?

## 2. What the contract already says

Three statements already fix most of the answer:

- TSV header, line 17: `posture  seam (module aspect) | governed | partially-governed (declared in the
  boundary object, or cited there as one of its sources)`.
- `handoff/bl26-full-coverage-2026-12-14.md` §5: "The `posture` column is documentary. The enforcement is
  set equality; the per-path governance posture remains declared in the boundary object (`stated.paths`)."
- `scripts/check-governance-registry.mjs` lines 57-59: "is this path governed?" is *not* in this shape —
  it is a **declaration** in `stated.paths`.

So the column is not a property derived from the row's own code. It is a copy of the boundary's declared
posture for the path(s) the row belongs to. That is the only reading under which the parenthetical in the
header is load-bearing.

## 3. The two candidate readings

| id | the column asks | `governed` means | adapter | handoff / assembly | table effect |
|---|---|---|---|---|---|
| R-ENGINE | does the call pass through `GovernedExecutionEngine`? | the engine is on the call chain | `governed` (the engine invokes the shell) | `governed` (the callbacks call the engine) | 0 rows change |
| R-PATH | is the path the row participates in fully governed — does it hold every control the boundary declares? | every boundary path that names or cites the row is `governed` | `partially-governed` | `partially-governed` | 3 rows change |

R-ENGINE cannot be the table's operative rule, because the table already contains non-executing
`partially-governed` rows. `Ai1McpToolFactory` and `Ai1SkillToolFactory` build callbacks but execute
nothing; `YudaoChatToolGovernor` builds the governed callback. They are partial only because the paths
they serve are partial. Under "the row's own execution", a factory has no execution to describe; under
"the engine is somewhere downstream", all three would be `governed`, erasing the fact the boundary records
(`external-effect-no-ledger`, and for SKILL also no confirmation). Either way, R-ENGINE contradicts rows
that are already in the table. The column has already committed to the path, not the code.

## 4. Rule P — the mechanical criterion

Definitions:

- `P` is an entry of `stated.paths[]`: `{ id, posture, sources[] }`, `sources` items are `file:line`.
- `files(P)` = `sources` with the `:line` suffix stripped.
- `r` is a non-`seam` row: `{ id, kind, carrier, posture }`.
- `participates(r, P)` ⇔ `r.id` names `P.id`, or `r.carrier ∈ files(P)`.
- Posture order, weakest first: `not-governed` < `partially-governed` < `governed`.

Rule:

> `posture(r) = weakest{ P.posture | participates(r, P) }`.
>
> In the table's three-value vocabulary this is: `r` is `partially-governed` iff at least one boundary path
> that names or cites `r` is declared `partially-governed`; otherwise `r` is `governed`. A `not-governed`
> citation is a defect to report, because the TSV has no such value and such a row should not be in the
> table at all.
>
> The boundary object is required to cite every carrier on a path. A carrier that participates in a partial
> path but is absent from that path's `sources` is a **boundary defect**, not a `governed` row.

Executable procedure — no dataflow analysis, no code reading beyond the boundary object:

1. `node scripts/check-ungoverned-tool-beans.mjs --json > boundary.json`
2. `partial = { files(P) | P.posture ≠ governed } ∪ { P.id | P.posture ≠ governed }`
3. For every non-`seam` row: expected = `partial.has(carrier) ? 'partially-governed' : 'governed'`.
4. Diff expected against the declared cell. A difference is either a row to fix or a citation to add.

The audit used here is the scratch script `posture-audit.mjs` in this session's notes folder
(`C:\Users\6fish\AppData\Local\Claude-3p\side-session-notes\local_9b43f88f-1471-4ebf-b3e5-3ba6a86a7f79\scripts\`).

## 5. Applied to all 125 non-seam rows

The registry has 157 rows: 32 `seam`, 121 `governed`, 4 `partially-governed`. Of the 125 non-seam rows:

- With the boundary as it stands today: **1 mismatch** — `tool:Ai1ExternalToolAdapter`.
- With the boundary completed by the two chat-spine carriers (§6): **3 mismatches** — the adapter, the
  handoff, the assembly. These are exactly the three conduit rows the review named.

| # | row | current | expected | why |
|---|---|---|---|---|
| 1 | `tool:Ai1ExternalToolAdapter` | governed | partially-governed | Cited source of `ai1-mcp` and `ai1-skill`, both partial; it is the execution shell of those paths and declares `resultType() == null`, so no side-effect ledger row is kept. |
| 2 | `tool:Ai1LlmChatTool` | governed | partially-governed | `:73 spec.tools(tools.toArray())` is the model handoff for the set assembled by `Ai1SessionStreamTool`, which includes the MCP/SKILL callbacks. |
| 3 | `tool:Ai1SessionStreamTool` | governed | partially-governed | `:800-803` assembles MCP + SKILL + local tools, `:822` hands them to the model; the MCP/SKILL part is partial. |

Every other non-seam row matches Rule P. The four existing partial rows (`Ai1McpToolFactory`,
`Ai1SkillToolFactory`, `YudaoAi1ToolGovernor`, `YudaoChatToolGovernor`) are already correct; note that
`YudaoAi1ToolGovernor` is cited by the `governed` RAG path as well, and weakest-wins still yields partial.
The five `published-tool` rows stay `governed`: only the five read tools are in `PUBLISHED`, and a read
needs no side-effect ledger while the engine still holds authorization, identity and audit. No other row
shares a carrier with the three affected rows, so there is no collateral.

## 6. Conclusion — define the criterion in the contract; the diff is then forced

Chosen at report time: **write Rule P into the TSV header (the registry contract), and apply its
mechanical consequence** — the three posture cells plus the two boundary citations. The user authorized the
cells and the citations first, then the header definition (see the update section).

Reasons:

1. The ambiguity is in the definition, not in the data. Editing the three cells without writing the rule
   leaves the next factory or conduit row to re-litigate the same question.
2. The table's existing factory rows already commit the column to "the path the row participates in".
   Rule P is the only wording that explains both those rows and the adapter under one rule.
3. The criterion is a lookup over `stated.paths`, so it can be evaluated without dataflow analysis and
   without new gate code.

### The diff (applied 2026-12-15)

`conformance/ai-execution-paths.tsv` — three cells:

```
- tool:Ai1ExternalToolAdapter    ... governed
+ tool:Ai1ExternalToolAdapter    ... partially-governed
- tool:Ai1LlmChatTool            ... governed
+ tool:Ai1LlmChatTool            ... partially-governed
- tool:Ai1SessionStreamTool      ... governed
+ tool:Ai1SessionStreamTool      ... partially-governed
```

Header, line 17 (and the Chinese mirror at line 39) — applied 2026-12-15. The positive rule now reads:

```
#   posture  seam (module aspect) | governed | partially-governed
#            partially-governed  = named by, or cited in the `sources` of, at least one `stated.paths`
#                                  entry declared `partially-governed`; the weakest posture wins
#            governed            = no boundary path that names or cites this row is partially governed
#            A carrier that participates in a partial path but is absent from its `sources` is a boundary
#            defect; fix the boundary, then the row follows mechanically.
```

`scripts/check-ungoverned-tool-beans.mjs` — add to both `ai1-mcp.sources` and `ai1-skill.sources`:

```
'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/llm/Ai1LlmChatTool.java:73',
'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/session/Ai1SessionStreamTool.java:822',
```

`:822` is the model handoff (`llmChatTool.chat(...)`); the assembly is at `:800-803`. One coordinate per
file is enough for a citation; add the assembly line as well if a reader prefers the pair. Completing the
boundary is factual, not a judgment: `Ai1SessionStreamTool.generate` builds the MCP/SKILL callbacks and
passes them through `Ai1LlmChatTool.chat` to the model, so both files are on the `ai1-mcp` / `ai1-skill`
delivery path.

Safety of the diff: `runRegistryCheck` compares `id` sets only, so the three posture-cell changes leave the
gate at `157 / 157 — 0 / 0 / 0`, unchanged. The boundary `sources` change does not touch the id set either.
No gate or test asserts `posture` today (review observation 1), so the changes are documentary until an
assertion is added.

### Alternative, if the product owner rules R-ENGINE

Consequences: 0 table cells change; the adapter stays `governed`. But then `partially-governed` must be
redefined for non-executing rows, and the four existing partial rows lose their current justification —
they must either be relabeled `governed` (losing the `external-effect-no-ledger` and no-confirmation facts)
or carry a second meaning ("the tools it assembles are partial", which is Rule P again). Under R-ENGINE the
column can no longer say, for a conduit, that the call it carries lacks a control. That cost is why
R-PATH is recommended.

## 7. The one point that is the product owner's

Whether a **conduit** inherits the posture of what it carries. Rule P says yes, and the table's existing
factory rows already assume yes. If the product owner says no, the minimal consistent change is the
adapter row only (1 row), and the two chat-spine rows stay `governed` with the boundary left as it is.
Everything else in this document is unaffected by that choice.

Separately, and not done here: no gate or test asserts the posture column. Making Rule P enforced — a small
assertion comparing each row's cell to the boundary lookup, in the gate or its keeper test — is its own
code change.

## Reproduce

```
node scripts/check-ungoverned-tool-beans.mjs --json > boundary.json
node <notes>/scripts/posture-audit.mjs
```

Readings: 157 rows; 125 non-seam (121 governed / 4 partially-governed); Rule P mismatches 1 today, 3 after
the boundary completion. Gate unaffected: `157 declared / 157 scanned — 0 unregistered, 0 stale`.

---

# `conformance/ai-execution-paths.tsv` 的 posture 口径（2026-12-15）

分析阶段只读。分析之后，用户于同日授权改这三行；改动已落到 `conformance/ai-execution-paths.tsv` 与
`scripts/check-ungoverned-tool-beans.mjs`（未提交）。下面的分析是改前读数；更新一节记录实际改动。

## 更新 —— 已应用（2026-12-15）

报告之后获授权：「按规则 P 改这三行」。已应用、未提交：

- `conformance/ai-execution-paths.tsv` —— 三个单元由 `governed` 改为 `partially-governed`：
  `Ai1ExternalToolAdapter`、`Ai1LlmChatTool`、`Ai1SessionStreamTool`。
- `scripts/check-ungoverned-tool-beans.mjs` —— 在 `ai1-mcp.sources` 与 `ai1-skill.sources` 中各加
  `Ai1LlmChatTool.java:73` 与 `Ai1SessionStreamTool.java:822`。
- 表头 —— 同日稍后按要求把 `governed` 的正面定义写进了 TSV（英文第 17-22 行、中文第 39-43 行）。
  门禁逻辑未动。
- 读数：门禁 `157 declared / 157 scanned — 0 unregistered, 0 stale, 0 allowlisted`、exit 0；规则 P
  审计 0 条不符；看门测试 15/15；姿态合计 `32 seam / 118 governed / 7 partially-governed`。

## 1. 问题

`tool:Ai1ExternalToolAdapter` 记为 `governed`，但边界对象（`scripts/check-ungoverned-tool-beans.mjs`
的 `--json` 输出，`stated.paths`）把外部工具路径 `ai1-mcp` 与 `ai1-skill` 声明为 `partially-governed`，
并把该 adapter 引为出处之一。究竟是这一行记错了，还是这一列问的根本不是「这条路是否全程受治理」？

## 2. 契约里其实已经写明的部分

有三处已经定了大半：

- TSV 表头第 17 行：`posture  seam（模块切面）| governed | partially-governed（在边界对象里声明，或在其中被引为出处）`。
- `handoff/bl26-full-coverage-2026-12-14.md` 第 5 节：「`posture` 列是记述性的。判据是集合相等；逐条治理
  姿态仍由边界对象（`stated.paths`）声明。」
- `scripts/check-governance-registry.mjs` 第 57–59 行：「这条路受不受治理」**不在**形状里 —— 它是
  `stated.paths` 里的一条**声明**。

所以这一列不是从该行自身代码推出来的属性，而是边界对象对该行所属路径所声明姿态的**抄录**。表头括号
里那句话只有在这样读时才有意义。

## 3. 两种候选读法

| 代号 | 这一列问的是 | `governed` 的含义 | adapter | 交接 / 装配 | 表的影响 |
|---|---|---|---|---|---|
| R-ENGINE | 调用是否经过 `GovernedExecutionEngine`？ | 引擎在调用链上 | `governed`（引擎调这个外壳） | `governed`（回调调引擎） | 0 行要改 |
| R-PATH | 该行参与的路径是否全程受治理——是否持有边界声明的全部控制？ | 该行被点名或被引用的每条边界路径都是 `governed` | `partially-governed` | `partially-governed` | 3 行要改 |

R-ENGINE 当不了本表的实际口径，因为表里已经有**不执行任何东西**的 `partially-governed` 行。
`Ai1McpToolFactory` 与 `Ai1SkillToolFactory` 只构造回调、从不执行；`YudaoChatToolGovernor` 构造受治理
的回调。它们之所以是 partial，只因为它们所服务的**路径**是 partial。按「看这行自己的执行」，工厂没有
执行可描述；按「引擎在下游某处」，这三行都该是 `governed`，那就把边界记下的那个事实
（`external-effect-no-ledger`，SKILL 还多一个无确认）抹掉了。两种读法都与表里已有的行冲突。也就是说，
这一列早已把口径押在**路径**上，而不是**代码自身**。

## 4. 规则 P —— 可机械执行的口径

定义：

- `P` 是 `stated.paths[]` 的一条：`{ id, posture, sources[] }`，`sources` 每项形如 `文件:行`。
- `files(P)` = 去掉 `:行` 后缀后的 `sources`。
- `r` 是一条非 `seam` 行：`{ id, kind, carrier, posture }`。
- `participates(r, P)` ⇔ `r.id` 点中 `P.id`，或 `r.carrier ∈ files(P)`。
- 姿态由弱到强：`not-governed` < `partially-governed` < `governed`。

规则：

> `posture(r) = weakest{ P.posture | participates(r, P) }`（取最弱）。
>
> 在表的三值词汇里即：只要有一条点名或引用 `r` 的边界路径是 `partially-governed`，`r` 就是
> `partially-governed`；否则是 `governed`。若某条 `not-governed` 路径引用了 `r`，那是要报出的缺陷 ——
> TSV 没有这个取值，这样的行本就不该出现在表里。
>
> 边界对象**有义务**把路径上的每个载体都列入 `sources`。一个参与了 partial 路径、却没被列入
> `sources` 的载体，是**边界缺陷**，不是一条 `governed` 行。

可执行步骤 —— 不需要数据流分析，除了边界对象之外不用读代码：

1. `node scripts/check-ungoverned-tool-beans.mjs --json > boundary.json`
2. `partial = { files(P) | P.posture ≠ governed } ∪ { P.id | P.posture ≠ governed }`
3. 对每条非 `seam` 行：expected = `partial.has(carrier) ? 'partially-governed' : 'governed'`。
4. 与表中声明的单元逐行比对；差异要么是待改的行，要么是待补的出处。

本次审计用的是会话笔记目录里的草稿脚本 `posture-audit.mjs`
（`C:\Users\6fish\AppData\Local\Claude-3p\side-session-notes\local_9b43f88f-1471-4ebf-b3e5-3ba6a86a7f79\scripts\`）。

## 5. 逐条套到全部 125 条非 seam 行

登记表 157 行：32 条 `seam`、121 条 `governed`、4 条 `partially-governed`。125 条非 seam 行中：

- 按**现行**边界：**1 条不符** —— `tool:Ai1ExternalToolAdapter`。
- 按**补全后**的边界（第 6 节）：**3 条不符** —— adapter、交接、装配。正是复核报告点名的那三条通道行。

| # | 行 | 现记 | 应记 | 理由 |
|---|---|---|---|---|
| 1 | `tool:Ai1ExternalToolAdapter` | governed | partially-governed | 被 `ai1-mcp` 与 `ai1-skill` 两条 partial 路径引为出处；它是这两条路径的执行外壳，`resultType() == null`，故不留副作用台账行。 |
| 2 | `tool:Ai1LlmChatTool` | governed | partially-governed | `:73 spec.tools(tools.toArray())` 是 `Ai1SessionStreamTool` 装好的工具集交给模型的交接点，其中含 MCP/SKILL 回调。 |
| 3 | `tool:Ai1SessionStreamTool` | governed | partially-governed | `:800-803` 装配 MCP + SKILL + 本地工具，`:822` 一并交给模型；MCP/SKILL 那部分本是 partial。 |

其余非 seam 行全部符合规则 P。现有 4 条 partial 行（`Ai1McpToolFactory`、`Ai1SkillToolFactory`、
`YudaoAi1ToolGovernor`、`YudaoChatToolGovernor`）本就正确；注意 `YudaoAi1ToolGovernor` 同时被
`governed` 的 RAG 路径引用，取最弱之后仍是 partial。5 条 `published-tool` 仍记 `governed`：`PUBLISHED`
里只有五个读工具，读不需要副作用台账，而引擎仍持有授权、身份与审计。被改的三条行没有与其它行共用
carrier，故不会连带改到别行。

## 6. 结论 —— 在契约里定义判据，表的变化是它的机械后果

报告时的选择：**把规则 P 写进 TSV 表头（登记表的契约），并执行它推出来的后果** —— 三个 posture 单元，
加上边界的出处。用户先授权了单元与出处，随后补上了表头定义（见更新一节）。

理由：

1. 含糊出在定义上，不在数据上。只改三个单元而不写规则，下一条工厂行或通道行还得重新裁一遍。
2. 表里现有的工厂行已经把这一列押在「该行参与的路径」上。规则 P 是唯一能同时解释那些行与 adapter 的
   写法。
3. 判据是对 `stated.paths` 的一次查表，不需要数据流分析，也不需要新的门禁代码。

### 该 diff（已于 2026-12-15 应用）

`conformance/ai-execution-paths.tsv` —— 三个单元：

```
- tool:Ai1ExternalToolAdapter    ... governed
+ tool:Ai1ExternalToolAdapter    ... partially-governed
- tool:Ai1LlmChatTool            ... governed
+ tool:Ai1LlmChatTool            ... partially-governed
- tool:Ai1SessionStreamTool      ... governed
+ tool:Ai1SessionStreamTool      ... partially-governed
```

表头第 17 行（及第 39 行的中文镜像）—— 已于 2026-12-15 应用。正面规则现为：

```
#   posture  seam（模块切面）| governed | partially-governed
#            partially-governed  = 被至少一条声明为 `partially-governed` 的 `stated.paths` 条目
#                                  点名，或其 `sources` 引用了本行；取最弱
#            governed            = 没有任何点名或引用本行的边界路径是 partial
#            参与了 partial 路径却未列入其 `sources` 的载体，是边界缺陷；先修边界，行再机械跟上。
```

`scripts/check-ungoverned-tool-beans.mjs` —— 在 `ai1-mcp.sources` 与 `ai1-skill.sources` 里各加：

```
'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/llm/Ai1LlmChatTool.java:73',
'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/session/Ai1SessionStreamTool.java:822',
```

`:822` 是交给模型的那次调用（`llmChatTool.chat(...)`），装配在 `:800-803`。每个文件一个坐标足够作
出处；若读者希望成对，也可把装配那行一并加上。补全边界是**事实**、不是判断：
`Ai1SessionStreamTool.generate` 构造 MCP/SKILL 回调并经 `Ai1LlmChatTool.chat` 交给模型，故这两个文件
就在 `ai1-mcp` / `ai1-skill` 的交付路径上。

这次 diff 的安全性：`runRegistryCheck` 只比 `id` 集合，故三个 posture 单元的变化不改变门禁读数，
仍是 `157 / 157 — 0 / 0 / 0`；边界 `sources` 的变化同样不动 id 集合。今天没有任何门禁或测试断言
`posture`（复核观察 1），故这些改动在加上断言之前都是记述性的。

### 若产品方裁定 R-ENGINE

后果：0 个表单元要改，adapter 保持 `governed`。但那样一来，`partially-governed` 对非执行行必须重新定义，
现有 4 条 partial 工厂/治理器行会失去当前依据 —— 要么改记为 `governed`（丢掉
`external-effect-no-ledger` 与无确认这两个事实），要么承载第二重含义（「它装配的工具是 partial」，那又
回到规则 P）。在 R-ENGINE 下，这一列再也没法表达「某条通道携带的调用缺一项控制」。这就是推荐 R-PATH
的理由。

## 7. 唯一需要产品方点头的一点

**通道**是否继承它所携带之物的姿态。规则 P 说继承，表里现有的工厂行也已经这样假设。若产品方说不继承，
最小的一致改法只改 adapter 一行（1 行），两条聊天主干行保持 `governed`、边界不动。本文件其余结论不受
这一选择影响。

另外，本次未做：今天没有任何门禁或测试断言 posture 列。让规则 P 成为**被强制**的判据 —— 在门禁或看门
测试里加一条「逐行与边界查表结果比对」的断言 —— 是另一项代码改动。

## 复现

```
node scripts/check-ungoverned-tool-beans.mjs --json > boundary.json
node <笔记目录>/scripts/posture-audit.mjs
```

读数：157 行；125 条非 seam（121 governed / 4 partially-governed）；规则 P 不符项今日 1 条、补全边界后
3 条。门禁不受影响：`157 declared / 157 scanned — 0 unregistered, 0 stale`。
