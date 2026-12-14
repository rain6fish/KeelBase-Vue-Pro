# BL-02 — the tool-bean gate's `ToolCallbackProvider` blind spot (2026-12-14)

> Task: backlog BL-02. Branch `claude/distracted-grothendieck-2fdb14` (worktree
> `D:\Rain6fish\KeelBase-Vue-Pro\.claude\worktrees\distracted-grothendieck-2fdb14`).
> Committed on that branch; not pushed, not merged into `main`. Only the gate script and its new test
> file changed.

## 1. The blind spot

Spring AI's MCP server aggregates tools by **assignability**, not by the literal interface name.
`ToolCallbackUtils.aggregateToolCallbacks` (spring-ai-autoconfigure-mcp-server-common 2.0.1) takes
`ObjectProvider<ToolCallbackProvider>` and `ObjectProvider<List<ToolCallbackProvider>>`, and the runtime
guard `YudaoMcpGovernanceDeclarationGuard.hasToolBearingBeans()` asks
`beanFactory.getBeanNamesForType(ToolCallbackProvider.class, true, false)`. A bean declared as
`SyncMcpToolCallbackProvider`, `AsyncMcpToolCallbackProvider`, or any class of ours implementing
`ToolCallbackProvider` is therefore published exactly like one declared as the interface itself.

The static gate `scripts/check-ungoverned-tool-beans.mjs` read the **declared return-type text** against
`/\b(ToolCallback|ToolCallbackProvider|FunctionCallback|ToolCallbacks)\b/`. Two consequences:

- `SyncMcpToolCallbackProvider` / `AsyncMcpToolCallbackProvider` did not match at all: there is no word
  boundary before `ToolCallbackProvider` inside the longer identifier.
- A `@Bean` returning a local class that `implements ToolCallbackProvider` matched nothing: the literal
  interface name is only in the class declaration, not in the bean method's signature.

The same fixture was green before the change and red after it (section 3), which is the reverse proof
BL-02 asked for.

## 2. The change

Files:

- `scripts/check-ungoverned-tool-beans.mjs` (modified)
- `scripts/check-ungoverned-tool-beans.test.mjs` (new; picked up by the `script-tests` glob in CI)

What changed in the gate:

1. `providerTypeNames(sources)` builds the transitive closure of local `class` / `interface` / `enum` /
   `record` declarations that implement or extend a provider type. A type name ending in
   `ToolCallbackProvider` counts as a provider root, so upstream's concrete providers are covered without
   a local declaration.
2. `mentionsToolProvider(decl, providers)` flags a `@Bean` declaration that names one of those types — in
   addition to the existing literal `TOOL_TYPES` check.
3. Both scan paths use it: the default scan (our two production roots) and `--whole-build` (every
   module's `src/main/java`). Each file is still read once; whole-build timing is unchanged (2.0 s warm
   before, 2.0 s warm after on this host).
4. `KEELBASE_ROOT` now redirects the gate root, the same way `check-governance-registry.mjs` does, so the
   keeper test can run the script itself against a fixture tree.
5. `computed.readsProviderSubtypes: true` records in the boundary data that the declared return type is
   resolved by assignability. The existing fields and the YD-27 page contract are unchanged.

The fix is deliberately conservative in the same direction as the runtime guard: `SyncMcp…` /
`AsyncMcp…` are filtered by Spring AI unless `spring.ai.mcp.server.expose-mcp-client-tools=true`, but a
gate that misses them when that flag flips is worse than one that reports them now. A `List<LocalProvider>`
bean is also reported even though generic invariance means the 2.0.1 inputs would not aggregate it.

## 3. Readings

Real checkout (branch tip, warm cache):

| Run | Before (`HEAD`) | After (working tree) |
|---|---|---|
| `node scripts/check-ungoverned-tool-beans.mjs` | `275 file(s) over 2 root(s)`, `1 ok / 0 failed`, exit 0 | identical, exit 0 |
| `node scripts/check-ungoverned-tool-beans.mjs --whole-build` | `1 tool @Bean(s) over 7112 main-source file(s)`, only the allow-listed `AiAutoConfiguration.toolCallbacks`, `1 ok / 0 failed`, exit 0 | identical, exit 0 |

Same fixture, both gates. The fixture holds `DemoProvider implements ToolCallbackProvider` and a
`@Bean public DemoProvider demoTools()`, plus a `@Bean public SyncMcpToolCallbackProvider clientTools()`:

```
--- BEFORE (HEAD script inside the fixture) ---
no bean in our own sources hands tools to Spring AI (2 file(s) over 2 root(s))
1 ok / 0 failed
EXIT=0
--- AFTER (working-tree script, KEELBASE_ROOT) ---
  UNGOVERNED  yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/DemoConfig.java:4  <- a @Bean hands tools to Spring AI by name
  UNGOVERNED  yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/DemoConfig.java:6  <- a @Bean hands tools to Spring AI by name

2 bean(s) would make our tools reachable by a model without KeelBase seeing the call.
0 ok / 2 failed
EXIT=1
```

`--whole-build` on a fixture that also carries the allow-listed upstream sample: before reports
`1 tool @Bean(s)` and exit 0; after reports `2 tool @Bean(s)`, names `DemoConfig.java:4 demoTools()`, and
exits 1.

## 4. Test

```
node --test scripts/check-ungoverned-tool-beans.test.mjs
```

Seven cases, all passing: real checkout green under the default scan; plain POJO `@Bean` green; local
class implementing `ToolCallbackProvider` red; transitive local interface red; `SyncMcpToolCallbackProvider`
returned directly red; minimal legal tree green under `--whole-build`; provider-subtype bean joining the
allow-listed sample red under `--whole-build`. The real 7112-file whole-build reading is taken by the gate
step in CI (and recorded in section 3), not repeated inside this suite.

## 5. Limits

- The gate still reads the **declared return type** of a `@Bean` method. A method declared as `Object` or
  a supertype while returning a provider instance is not statically distinguishable. Spring's own
  `@Bean` type matching also works from the declared type, so this mirrors the aggregation rather than
  leaving a known hole.
- The closure spans the scanned roots only. In the default run, a provider class declared outside our
  two roots is invisible unless its name ends in `ToolCallbackProvider`; `--whole-build` closes over all
  modules and covers that case.
- Single `ToolCallback` implementation beans are not an analogous hole in Spring AI 2.0.1: the
  aggregation inputs are `ObjectProvider<List<ToolCallback>>` and `List<ToolCallback>`, neither of which
  accepts a single callback subtype. The provider input is the single-instance assignable one, which is
  why BL-02 is scoped to it.

---

# BL-02 —— 工具 bean 门禁的 `ToolCallbackProvider` 盲点（2026-12-14）

> 任务：backlog BL-02。分支 `claude/distracted-grothendieck-2fdb14`（worktree
> `D:\Rain6fish\KeelBase-Vue-Pro\.claude\worktrees\distracted-grothendieck-2fdb14`）。
> 只提交到该分支；未 push、未合入 `main`。仅改动门禁脚本与其新测试文件。

## 1. 盲点

Spring AI 的 MCP 服务端按**可赋值性**聚合工具，而不是按接口字面名。
`ToolCallbackUtils.aggregateToolCallbacks`（spring-ai-autoconfigure-mcp-server-common 2.0.1）取的是
`ObjectProvider<ToolCallbackProvider>` 与 `ObjectProvider<List<ToolCallbackProvider>>`；运行期守卫
`YudaoMcpGovernanceDeclarationGuard.hasToolBearingBeans()` 也是按
`beanFactory.getBeanNamesForType(ToolCallbackProvider.class, true, false)` 查。故一个声明为
`SyncMcpToolCallbackProvider`、`AsyncMcpToolCallbackProvider`，或我们自己的实现类的 bean，与声明为接口本身的
bean 一样会被发布。

静态门 `scripts/check-ungoverned-tool-beans.mjs` 原先拿**声明返回类型的文本**去匹配
`/\b(ToolCallback|ToolCallbackProvider|FunctionCallback|ToolCallbacks)\b/`。后果有二：

- `SyncMcpToolCallbackProvider` / `AsyncMcpToolCallbackProvider` 完全匹配不上：长标识符里
  `ToolCallbackProvider` 前面没有词边界。
- 返回本地实现类的 `@Bean` 什么都不匹配：接口字面名只出现在类声明里，不在 bean 方法签名里。

同一份 fixture 改前判绿、改后判红（见第 3 节），这就是 BL-02 要的反证。

## 2. 改动

文件：

- `scripts/check-ungoverned-tool-beans.mjs`（改）
- `scripts/check-ungoverned-tool-beans.test.mjs`（新增；CI 的 `script-tests` glob 会自动收进来）

门禁改动：

1. `providerTypeNames(sources)` 对本地 `class` / `interface` / `enum` / `record` 声明做**可传递闭包**，
   收集实现或继承了 provider 类型的那些。名字以 `ToolCallbackProvider` 结尾的类型直接算 provider 根，
   故上游的具体 provider 无需本地声明也覆盖得到。
2. `mentionsToolProvider(decl, providers)` 在原有 `TOOL_TYPES` 检查之外，把 `@Bean` 声明里出现这些类型的
   也报出来。
3. 两条扫描路径都用了它：默认扫描（我们的两个生产源码根）与 `--whole-build`（全部模块的
   `src/main/java`）。每个文件仍只读一次；whole-build 耗时不变（本机改前热缓存 2.0 s，改后 2.0 s）。
4. `KEELBASE_ROOT` 可重定向门禁根，与 `check-governance-registry.mjs` 同一套写法；看门测试因此能拿临时树
   跑**脚本本身**。
5. `computed.readsProviderSubtypes: true` 在边界数据里记下「声明返回类型按可赋值性解析」。既有字段与
   YD-27 页面契约不变。

这个修法与运行期守卫同样刻意偏保守：Spring AI 在
`spring.ai.mcp.server.expose-mcp-client-tools=true` 之外会过滤 `SyncMcp…` / `AsyncMcp…`，但门禁在开关翻转时
漏报，比现在多报更糟。`List<LocalProvider>` 的 bean 也会被报，尽管泛型不变性意味着 2.0.1 的输入并不会聚合它。

## 3. 读数

真检出（分支尖端，热缓存）：

| 运行 | 改前（`HEAD`） | 改后（工作区） |
|---|---|---|
| `node scripts/check-ungoverned-tool-beans.mjs` | `275 file(s) over 2 root(s)`，`1 ok / 0 failed`，exit 0 | 相同，exit 0 |
| `node scripts/check-ungoverned-tool-beans.mjs --whole-build` | `1 tool @Bean(s) over 7112 main-source file(s)`，仅白名单里的 `AiAutoConfiguration.toolCallbacks`，`1 ok / 0 failed`，exit 0 | 相同，exit 0 |

同一 fixture 跑两道门。fixture 里有 `DemoProvider implements ToolCallbackProvider`、一个
`@Bean public DemoProvider demoTools()`，以及一个 `@Bean public SyncMcpToolCallbackProvider clientTools()`：

```
--- 改前（把 HEAD 脚本放进 fixture 里跑） ---
no bean in our own sources hands tools to Spring AI (2 file(s) over 2 root(s))
1 ok / 0 failed
EXIT=0
--- 改后（工作区脚本，KEELBASE_ROOT） ---
  UNGOVERNED  yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/DemoConfig.java:4  <- a @Bean hands tools to Spring AI by name
  UNGOVERNED  yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/DemoConfig.java:6  <- a @Bean hands tools to Spring AI by name

2 bean(s) would make our tools reachable by a model without KeelBase seeing the call.
0 ok / 2 failed
EXIT=1
```

`--whole-build` 在同一 fixture 另加白名单上游示例时：改前报 `1 tool @Bean(s)`、exit 0；改后报
`2 tool @Bean(s)`，点名 `DemoConfig.java:4 demoTools()`，exit 1。

## 4. 测试

```
node --test scripts/check-ungoverned-tool-beans.test.mjs
```

七个用例全过：真检出在默认扫描下绿；普通 POJO `@Bean` 绿；实现 `ToolCallbackProvider` 的本地类红；
可传递的本地接口红；直接返回 `SyncMcpToolCallbackProvider` 红；最小合法树在 `--whole-build` 下绿；
provider 子类型 bean 与白名单示例并存时 `--whole-build` 红。真构建那 7112 个文件的 whole-build 读数由 CI 的
门禁步骤取（见第 3 节），不在这个套件里重复。

## 5. 边界

- 门禁读的仍是 `@Bean` 方法的**声明返回类型**。声明成 `Object` 或某个父类型、实际返回 provider 实例的方法，
  静态上分不出来。Spring 自己的 `@Bean` 类型匹配同样从声明类型出发，故这里是**与聚合一致**，不是已知漏洞。
- 闭包只在被扫的根内展开。默认运行里，声明在我们两个根之外的 provider 类，除非名字以
  `ToolCallbackProvider` 结尾，否则看不见；`--whole-build` 跨全部模块展开，覆盖那种情况。
- 单个 `ToolCallback` 实现类的 bean 不是 Spring AI 2.0.1 里同类的漏洞：聚合输入是
  `ObjectProvider<List<ToolCallback>>` 与 `List<ToolCallback>`，二者都不接受单个回调子类型。可以单实例
  按可赋值性聚合的输入是 provider，这就是 BL-02 只圈定它的原因。
