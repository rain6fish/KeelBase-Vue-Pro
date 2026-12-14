# BL-26 — the AI execution path registry, and "unregistered is red" (2026-12-14)

> Task: backlog BL-26 (`YD-24`). Branch `claude/vigilant-jackson-6de3de` (worktree
> `D:\Rain6fish\KeelBase-Vue-Pro\.claude\worktrees\vigilant-jackson-6de3de`).
> Committed on that branch; not pushed, not merged into `main`. Only the gate, its keeper test and the
> new registry file changed.

## 1. What was missing

`YD-24` claimed "the script's set equals every AI execution path", and `check-governance-registry.mjs`
did report 79 paths (32 module / 47 tool). Two holes survived route B (`47f5eeb96e`):

- Route B's publisher — `@Bean GovernedPublisher mcpGovernedToolCallbacks` — is not one of the registry
  gate's five shapes, so the "every path" set did not contain it.
- The tool-bean gate (`check-ungoverned-tool-beans.mjs`) could say "this bean is forbidden", but it had
  no **denominator**: it never asserted that the paths it can see are the registered ones. A new
  `@Bean AiTool` method was green in that gate (the registry gate would catch it separately as an
  undeclared tool face), and a new Spring AI provider bean was red but unregistered — two gates, two
  half-answers, no single set to compare against.

BL-26 asks for the opposite order: the registry first, then a gate that asserts the scanned set equals
it, so an unregistered tool bean is red **and named**.

## 2. The change

Files:

- `conformance/ai-execution-paths.tsv` (new) — 153 rows: 32 `module`, 47 `tool`, 69 `tool-bean`,
  5 `published-tool`.
- `scripts/check-ungoverned-tool-beans.mjs` (modified) — reads the registry, scans every AI execution
  path in the same two production roots, asserts set equality both ways.
- `scripts/check-ungoverned-tool-beans.test.mjs` (modified) — 4 new cases (13 total).

What the registry covers: the existing governed tools and the runtime-seam paths — the engine face
(`YudaoGovernedAgentTools`), the adapter that hands ai1 external tools to the engine
(`Ai1ExternalToolAdapter`), ai1's two assembling ends (`Ai1McpToolFactory`, `Ai1SkillToolFactory`), the
chat governor (`YudaoChatToolGovernor`), every `@Bean AiTool` method, route B's publisher bean, and the
five names it publishes (`ps_*`).

How the gate derives the set (the same two roots it already guarded,
`yudao-server/src/main` and `yudao-module-ai1-springai/src/main`):

| key | shape |
|---|---|
| `module:<class>` | a file whose aspect pointcut names `cn.iocoder.yudao.module.<x>.service.` |
| `tool:<class>` | `implements AiTool`, `implements Ai1LocalToolProvider`, `public List<…> buildTools(…)`, or a non-module `@Aspect`/`@Around` |
| `tool-bean:<class>#<method>` | any `@Bean` whose declaration hands out `AiTool`, a Spring AI tool type, or a provider subtype |
| `published-tool:<name>` | a name in route B's `PUBLISHED` list |

The assertion is `scanned == registry ∪ allowlist`, in both directions. A path in the sources with no
row is `UNREGISTERED`; a row with no path under it is `STALE`; a missing registry is
`REGISTRY-MISSING`. Each run prints the reading, including the green one:

```
AI execution paths: 153 declared / 153 scanned (32 module / 47 tool / 69 tool-bean / 5 published-tool) — 0 unregistered, 0 stale, 0 allowlisted
```

Under `--json`, the reading moves to stderr so stdout still carries the boundary object alone. The
boundary rule from BL-02/route B is unchanged: a `@Bean` handing out a Spring AI tool type is still an
offender unless it is the route B publisher. The registry is about **coverage**; the boundary is about
**reachability**.

## 3. Readings

Before (branch tip `HEAD`, no registry), after (working tree), on the real checkout:

| Run | Before | After |
|---|---|---|
| default | `278 file(s) over 2 root(s)`, `1 ok / 0 failed`, exit 0 | same plus `AI execution paths: 153 declared / 153 scanned … — 0 unregistered, 0 stale`, exit 0 |
| `--whole-build` | `2 tool @Bean(s) over 7115 main-source file(s)`, `2 ok / 0 failed`, exit 0 | same plus the registry reading, exit 0 |

Reverse proof, on the real tree: add a `TempProbeToolConfig` with `@Bean public AiTool tempProbeTool()`
under the guarded root, run both gates, delete it.

```
--- BEFORE (HEAD gate, real tree + probe) ---
no bean in our own sources hands tools to Spring AI (279 file(s) over 2 root(s))
1 ok / 0 failed
EXIT=0

--- AFTER (working-tree gate, same tree) ---
  UNREGISTERED  tool-bean      tool-bean:TempProbeToolConfig#tempProbeTool  yudao-server/.../TempProbeToolConfig.java:8
AI execution paths: 153 declared / 154 scanned (32 module / 47 tool / 70 tool-bean / 5 published-tool) — 1 unregistered, 0 stale, 0 allowlisted
0 ok / 1 failed
EXIT=1
```

Removing the probe restores `153 declared / 153 scanned — 0 unregistered, 0 stale`, exit 0.

## 4. Tests

```
node --test scripts/check-ungoverned-tool-beans.test.mjs
```

13 cases, all passing: the 9 existing ones (real checkout green in both modes; plain POJO green; BL-02
provider-subtype reverse proofs; route B marker proofs) plus the 4 BL-26 cases — an unregistered
`@Bean AiTool` is red and named; the same bean is green once the registry names it; a stale row is red;
a missing registry is red. The fixtures now carry a registry because the gate treats its absence as a
failure.

## 5. Limits

- The scan is static and reads declared shapes, exactly like the aggregation it mirrors: a `@Bean`
  declared as `Object` while returning a tool instance is not distinguishable statically.
- The registry equality covers **our own two roots**. `--whole-build` keeps its own stated-fact check;
  the framework aspects and upstream modules it can see are not AI execution paths of ours and are not
  folded into the registry (scanning them would produce a batch of style false positives, not a
  coverage gap).
- The `posture` column is documentary. The enforcement is set equality; the per-path governance posture
  remains declared in the boundary object (`stated.paths`) and in `check-governance-registry.mjs`.
- `generated/ProductsTools` is registered by class in the TSV, as it is in `GovernedToolFaces.java`;
  making the generator emit the declaration remains `YD-25`.
- The allowlist is empty in our own scope: the answer here is "everything the scanner can see is
  registered". The upstream sample that `--whole-build` permits stays in `WHOLE_BUILD_ALLOWED`.

---

# BL-26 —— AI 执行路径登记表，以及「未登记即红」（2026-12-14）

> 任务：backlog BL-26（`YD-24`）。分支 `claude/vigilant-jackson-6de3de`（worktree
> `D:\Rain6fish\KeelBase-Vue-Pro\.claude\worktrees\vigilant-jackson-6de3de`）。
> 只提交到该分支；未 push、未合入 `main`。仅改动门禁、其看门测试与新增的登记表文件。

## 1. 缺的是什么

`YD-24` 声称「脚本报出的集合等于宿主上全部 AI 执行路径」，`check-governance-registry.mjs` 也确实报出
79 条（32 module / 47 tool）。路线 B（`47f5eeb96e`）之后仍有两个洞：

- 路线 B 的发布器——`@Bean GovernedPublisher mcpGovernedToolCallbacks`——不在登记处门的五种形状里，
  故「全部路径」那个集合里没有它。
- 工具 bean 门（`check-ungoverned-tool-beans.mjs`）能说「这个 bean 禁止」，但它**没有分母**：它从不断言
  自己看得见的路径就是登记过的那些。新加一个 `@Bean AiTool` 方法，在这道门里是绿的（登记处门会另以
  「未声明的工具面」判红）；新加一个 Spring AI provider bean 是红的、却没登记 —— 两道门、两个半个答案，
  没有一个可比的集合。

BL-26 要的是相反的顺序：先有登记表，再让门禁断言扫描集合等于它，于是未登记的工具 bean **既红、又被点名**。

## 2. 改动

文件：

- `conformance/ai-execution-paths.tsv`（新增）—— 153 行：32 `module`、47 `tool`、69 `tool-bean`、
  5 `published-tool`。
- `scripts/check-ungoverned-tool-beans.mjs`（改）—— 读登记表，扫同两个生产源码根里的每一条 AI 执行路径，
  两个方向断言集合相等。
- `scripts/check-ungoverned-tool-beans.test.mjs`（改）—— 新增 4 个用例（共 13 个）。

登记表覆盖什么：现有受治理工具与经运行时缝的路径——引擎工具面（`YudaoGovernedAgentTools`）、把 ai1
外部工具交给引擎的外壳（`Ai1ExternalToolAdapter`）、ai1 的两个装配端（`Ai1McpToolFactory`、
`Ai1SkillToolFactory`）、聊天治理器（`YudaoChatToolGovernor`）、每个 `@Bean AiTool` 方法、路线 B 的
发布器 bean，以及它发布的五个名字（`ps_*`）。

门禁怎么推集合（仍是它原本看守的两个根：`yudao-server/src/main` 与
`yudao-module-ai1-springai/src/main`）：

| 键 | 形状 |
|---|---|
| `module:<类>` | 切面 pointcut 点了 `cn.iocoder.yudao.module.<x>.service.` 的文件 |
| `tool:<类>` | `implements AiTool`、`implements Ai1LocalToolProvider`、`public List<…> buildTools(…)`，或非模块的 `@Aspect`/`@Around` |
| `tool-bean:<类>#<方法>` | 任何交出 `AiTool`、Spring AI 工具类型或 provider 子类型的 `@Bean` |
| `published-tool:<名>` | 路线 B `PUBLISHED` 清单里的名字 |

断言是 `扫描集合 == 登记表 ∪ 白名单`，两个方向都读。源码里有、表里没有 ⇒ `UNREGISTERED`；表里有、
底下没路径 ⇒ `STALE`；登记表缺文件 ⇒ `REGISTRY-MISSING`。每次运行都打印读数，绿的也打印：

```
AI execution paths: 153 declared / 153 scanned (32 module / 47 tool / 69 tool-bean / 5 published-tool) — 0 unregistered, 0 stale
```

`--json` 时读数挪到 stderr，stdout 仍只承载边界对象。BL-02 / 路线 B 的边界判据不变：交出 Spring AI
工具类型的 `@Bean` 仍算违反，除非它是路线 B 的发布器。登记表管**覆盖**，边界管**可达**。

## 3. 读数

改前（分支尖端 `HEAD`，无登记表）、改后（工作区），真检出：

| 运行 | 改前 | 改后 |
|---|---|---|
| 默认 | `278 file(s) over 2 root(s)`，`1 ok / 0 failed`，exit 0 | 相同，另加 `AI execution paths: 153 declared / 153 scanned … — 0 unregistered, 0 stale, 0 allowlisted`，exit 0 |
| `--whole-build` | `2 tool @Bean(s) over 7115 main-source file(s)`，`2 ok / 0 failed`，exit 0 | 相同，另加登记表读数，exit 0 |

真树反证：在受看守的根下加一个 `TempProbeToolConfig`，内含 `@Bean public AiTool tempProbeTool()`，
两道门各跑一次，随后删除。

```
--- 改前（HEAD 脚本，真树 + 探针） ---
no bean in our own sources hands tools to Spring AI (279 file(s) over 2 root(s))
1 ok / 0 failed
EXIT=0

--- 改后（工作区脚本，同一棵树） ---
  UNREGISTERED  tool-bean      tool-bean:TempProbeToolConfig#tempProbeTool  yudao-server/.../TempProbeToolConfig.java:8
AI execution paths: 153 declared / 154 scanned (32 module / 47 tool / 70 tool-bean / 5 published-tool) — 1 unregistered, 0 stale, 0 allowlisted
0 ok / 1 failed
EXIT=1
```

删掉探针后恢复 `153 declared / 153 scanned — 0 unregistered, 0 stale, 0 allowlisted`、exit 0。

## 4. 测试

```
node --test scripts/check-ungoverned-tool-beans.test.mjs
```

13 个用例全过：原有 9 个（真检出两种模式都绿；普通 POJO 绿；BL-02 provider 子类型反证；路线 B 标记反证）
加上 BL-26 的 4 个 —— 未登记的 `@Bean AiTool` 红且被点名；同一个 bean 登记后即绿；过期行红；登记表缺失红。
fixture 现在自带登记表，因为门禁把「缺登记表」当失败。

## 5. 边界

- 扫描是静态的、读声明的形状，与它镜像的聚合一致：声明成 `Object`、实际返回工具实例的 `@Bean`，静态上分不出来。
- 登记表等值只覆盖**我们自己的两个根**。`--whole-build` 保留自己那条事实复核；它看得见的 framework 切面与
  上游模块不是我们的 AI 执行路径，不并进登记表（并进来会得到一批风格误报，而不是覆盖缺口）。
- `posture` 列是记述性的。判据是集合相等；逐条治理姿态仍由边界对象（`stated.paths`）与
  `check-governance-registry.mjs` 声明。
- `generated/ProductsTools` 在 TSV 里按类登记，与 `GovernedToolFaces.java` 一致；让生成器发出声明仍属
  `YD-25`。
- 我们自己射程内的白名单为空：这里的回答是「扫描看得见的全登记」。`--whole-build` 放行的上游示例仍在
  `WHOLE_BUILD_ALLOWED` 里。
