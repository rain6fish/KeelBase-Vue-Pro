#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// No tool of ours may be handed to Spring AI as a bean.
//
//   node scripts/check-ungoverned-tool-beans.mjs
//   node scripts/check-ungoverned-tool-beans.mjs --json          # the boundary as data, on stdout
//   node scripts/check-ungoverned-tool-beans.mjs --emit <path>   # …and written where the UI build reads it
//   node scripts/check-ungoverned-tool-beans.mjs --whole-build   # re-check the stated fact across every module
//
// `--json` / `--emit` exist for `YD-27`: the governance console is supposed to *present* this boundary —
// which AI paths are held back and which are not — and to do that from **the same computation the gate
// runs**, not from a description written by hand next to it. The deployment carries a jar and no sources,
// so the boundary has to be settled when the artefact is built; this is where it settles.
// They do not change the exit code: a violation still fails, and it still fails loudly.
//
// `YD-T14` (D42) ruled that this host keeps a boundary rather than a guard: `yudao-module-ai` carries a
// model-to-tool path of its own — its chat takes a role's `toolIds`, resolves the registered names
// through Spring AI's own `ToolCallbackResolver` and hands the callbacks to the model — and KeelBase's
// governance does not see any of it. The aspect points at
// `cn.iocoder.yudao.module.ai1.harness.mcp.Ai1McpClientTool.callTool`, and nothing in that module
// references KeelBase at all.
//
// What keeps that path harmless today is not a check but a fact: the only tool-bearing bean in this
// build is upstream's own sample, so the resolver has nothing of ours to find. That fact is the whole
// boundary, and it is one `@Bean` away from no longer being true — a governed tool registered that way
// would become reachable by a model, with no engine, no identity check, no confirmation and no audit.
// This is the check that reads it.
//
// The scope is a stated boundary, not an implied one:
//
//   - only **our own production** sources: `yudao-server` and the `ai1` variant this line carries and
//     patches, under `src/main`; test sources do not ship and are not scanned;
//   - **not** upstream's `yudao-module-ai`, which declares the sample bean on purpose and is not ours
//     to change — its presence is the fact the boundary rests on, not a violation of it;
//   - the shape is what is read, not a name: an `@Bean` method whose **declared return type** hands out
//     a `ToolCallback`, `ToolCallbackProvider`, `FunctionCallback` or `ToolCallbacks` — the three bean
//     shapes Spring AI's MCP server aggregates (single callbacks, their lists, and providers). A method
//     that merely *returns* one —
//     `Ai1McpToolFactory.buildTools` does — is not a bean, is never resolved by name, and must not be
//     reported: the seam this line relies on goes through exactly that method.
//   - **assignability, not only the literal type name** (added 2026-12-14, BL-02). Spring AI's
//     aggregation asks the bean factory for `ToolCallbackProvider` *instances*, so a `@Bean` whose
//     declared return type is a concrete provider — `SyncMcpToolCallbackProvider`,
//     `AsyncMcpToolCallbackProvider`, or a class of ours implementing the interface — is published
//     exactly like one declared `ToolCallbackProvider`. The runtime guard
//     (`YudaoMcpGovernanceDeclarationGuard`) already asks by assignable type; the static gate used to
//     read only the literal name and went blind on those beans. It now closes over every local type that
//     implements/extends a provider type (transitively) and every type name ending in
//     `ToolCallbackProvider`, so those beans are named rather than missed.
//   - **one governed exception, by file, method and shape** (added 2026-12-14, route B). Route B
//     publishes tools over MCP through `YudaoMcpGovernedTools.mcpGovernedToolCallbacks`; every callback
//     it builds executes through the governance engine. The entry is honoured only while that file
//     declares `implements GovernedPublisher` — a bean of the right shape without the marker is still
//     an offender, and no other file or method is allowed. Removing the marker therefore turns this
//     gate red rather than leaving a governed claim nothing checks.
//   - **the set is the registry, not a hand-kept list of denials** (added 2026-12-14, BL-26). The gate
//     also scans every AI execution path in the same two roots — module aspects, tool faces, every
//     `@Bean` that hands out an `AiTool` or a Spring AI tool type, the names route B publishes, and
//     the chat spine (the call that attaches a tool set to a model request, the component that
//     assembles the sets, the RAG advisor, and the external-tool registrar) — and asserts that set
//     **equals** `conformance/ai-execution-paths.tsv` plus an explicit allowlist.
//     A path in the sources but not in the registry is red (`UNREGISTERED`); a registry row with no
//     path under it is red too (`STALE`). That is what makes "governed" a full-coverage claim: the
//     registry is the denominator, and deleting a row cannot turn the check green by shrinking it.
//   - **the row is read, not only its key** (added 2026-12-15). Set equality catches a missing row and an
//     extra row; it cannot catch a row that names the right path and writes the wrong column. The gate
//     now pairs rows with the scan by `id` and compares `kind` and `carrier` (`DRIFT`), and checks
//     `posture` against its enum — `partially-governed` is valid only when the boundary object itself
//     cites the row: a `stated.paths` entry with that posture names its class, or the runtime declaration
//     guard does.
//
// 我们自己写的工具，一个都不许以 bean 的形式交给 Spring AI。
//
//   node scripts/check-ungoverned-tool-beans.mjs
//   node scripts/check-ungoverned-tool-beans.mjs --json          # 边界的数据形态，打到标准输出
//   node scripts/check-ungoverned-tool-beans.mjs --emit <路径>    # ……并写到 UI 构建要去读的地方
//   node scripts/check-ungoverned-tool-beans.mjs --whole-build   # 跨全部模块复核那条写明的事实
//
// `--json` / `--emit` 是为 `YD-27` 加的：治理控制台要**呈现**这条边界（哪些 AI 路径会被扣下、哪些不会），
// 且必须由**门禁跑的那同一次计算**给出，而不是旁边手写一段描述。部署物是 jar、没有源码，故边界只能在**构建
// 产物时**定型；这里就是它定型的地方。两者**都不改退出码**：有违反仍然失败，且仍然响亮地失败。
//
// `YD-T14`（`D42`）裁的是**记边界**而不是加守卫：`yudao-module-ai` 自带一条模型→工具的路——它的 chat 取角色的
// `toolIds`、经 Spring AI 自己的 `ToolCallbackResolver` 把注册名解析成 callback 交给模型——而 KeelBase 的治理
// 一点都看不见。切面的切点是 `cn.iocoder.yudao.module.ai1.harness.mcp.Ai1McpClientTool.callTool`，而那个模块
// 里**没有任何东西引用 KeelBase**。
//
// 让那条路今天无害的**不是检查、是一个事实**：本构建里唯一的工具型 bean 是**上游自己的示例**，故解析器
// 找不到我们的东西。**那个事实就是整条边界**，而它离「不再成立」只差一个 `@Bean` —— 以那种方式注册的受治理工具
// 会变得**模型够得到，且不经引擎、不经身份、不经确认、不留审计**。这个脚本就是读它的那道检查。
//
// 射程是**写明的边界**，不是暗示的：
//
//   - 只扫**我们自己的生产源码**：`yudao-server` 与本线携带并打过补丁的 `ai1` 变体，且限于 `src/main`；
//     测试源码不进构建，不扫；
//   - **不扫**上游的 `yudao-module-ai` —— 它**刻意**声明那个示例 bean，且不是我们该改的；它的存在正是边界所倚的
//     那个事实，**不是**对边界的违反；
//   - 读的是**形状**不是名字：`@Bean` 方法的**声明返回类型**交出 `ToolCallback`、`ToolCallbackProvider`、
//     `FunctionCallback` 或 `ToolCallbacks`——Spring AI 的 MCP 服务端聚合的三种 bean 形状（单个回调、
//     其列表、以及 provider）。仅仅**返回**一个的方法——`Ai1McpToolFactory.buildTools` 就是——**不是 bean**、
//     永不被按名解析，**不得**被报出来：本线所倚的那条缝正是走那个方法的。
//   - **按可赋值性读，而不是只认类型字面名**（2026-12-14 加，BL-02）。Spring AI 的聚合向 bean 工厂要的是
//     `ToolCallbackProvider` 的**实例**，故一个**声明返回具体 provider 类型**的 `@Bean`——如
//     `SyncMcpToolCallbackProvider`、`AsyncMcpToolCallbackProvider`，或我们自己的实现类——与声明成
//     `ToolCallbackProvider` 的 bean 一样会被发布。运行期守卫（`YudaoMcpGovernanceDeclarationGuard`）
//     本就按可赋值类型查；静态门此前只读字面名，对这些 bean 是盲的。现在它会把在本线源码里
//     **实现/继承 provider 类型的本地类**（可传递）以及**名字以 `ToolCallbackProvider` 结尾的类型**
//     一并算进来，于是这些 bean 被点名，而不会漏掉。
//   - **一处受治理的例外，按文件、方法与形状**（2026-12-14 加，路线 B）。路线 B 经 MCP 发布工具，走
//     `YudaoMcpGovernedTools.mcpGovernedToolCallbacks`；它构造的每个回调都经治理引擎执行。该条目只有在
//     那个文件声明了 `implements GovernedPublisher` 时才生效——形状对、没有标记的 bean 仍算违反，其它
//     文件与方法一律不放行。故删掉这个标记会让门变红，而不是留下一句没人检查的「受治理」声明。
//   - **集合就是登记表，而不是一份靠人记的拒绝清单**（2026-12-14 加，BL-26）。门禁还扫同一两个根里的
//     **每一条 AI 执行路径**——模块切面、工具面、每个交出 `AiTool` 或 Spring AI 工具类型的 `@Bean`、
//     路线 B 发布的名字、以及聊天主干（把工具集挂到模型请求上的调用、装配各工具集的组件、RAG advisor、
//     外部工具注册端）——并断言这个集合**等于** `conformance/ai-execution-paths.tsv` 加一份明确
//     白名单。源码里有、登记表里没有 ⇒ 红（`UNREGISTERED`）；登记表有、源码里没有 ⇒ 也红（`STALE`）。
//     这才让「受治理」成为全量口径：登记表是分母，删掉一行不会靠缩小分母变绿。
//   - **读整行，不只读键**（2026-12-15 加）。集合相等能抓缺行、多行，抓不到「路径点对了、列写错了」的行。
//     门禁现在按 `id` 把行与扫描配对，逐项比 `kind` 与 `carrier`（`DRIFT`），并把 `posture` 对照枚举校验：
//     `partially-governed` 只有在边界对象自己引用了该行时才成立 —— `stated.paths` 中同姿态的条目点名其类，
//     或运行期声明守卫点名。
//
// **上面那半条事实现在由 `--whole-build` 复核**（2026-10-20 加）。默认运行只能确认「我们的生产源码里没有」，推不出
// 「全构建里唯一的那个是上游示例」—— 因为默认射程**刻意**不含 `yudao-module-ai`。`--whole-build` 扫**全部模块的
// 生产源码**（`src/main/java`）并对那条事实负责：恰好一个工具 `@Bean`、且它就是白名单里的**上游示例**
// `AiAutoConfiguration.toolCallbacks`（`ToolCallbacks.from(personService)`，照 MCP client boot-starter 文档写的示例；
// 不是我们的、不该改，它的存在正是边界所倚的事实）。多出任何一处 ⇒ 非零退出并点名 `文件:行`；连那一处也不见了
// ⇒ 同样非零（事实变了，要人来重新陈述，而不是让 `stated.notHeld` 悄悄过期）。`--whole-build` 不改变默认运行、
// `--json` / `--emit` 的任何输出与退出码。
//
// **That half of the fact is now re-checked by `--whole-build`** (added 2026-10-20). The default run can only
// confirm "nothing in our production sources"; it cannot derive "the only one in the whole build is upstream's sample",
// because the default scope deliberately omits `yudao-module-ai`. `--whole-build` scans **every module's
// production sources** (`src/main/java`) and answers for that fact: exactly one tool `@Bean`, and it is the
// allow-listed **upstream sample** `AiAutoConfiguration.toolCallbacks` (`ToolCallbacks.from(personService)`,
// straight from the MCP client boot-starter docs; not ours to change, and its presence is the fact the boundary
// rests on). Any extra one ⇒ non-zero exit naming `file:line`; the sample disappearing ⇒ also non-zero (the fact
// changed and a person must restate it, rather than letting `stated.notHeld` go quietly stale). `--whole-build`
// changes nothing about the default run, `--json` or `--emit`.
import { readFileSync, readdirSync, statSync, writeFileSync } from 'node:fs'
import { join, relative, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { dirname } from 'node:path'

// `KEELBASE_ROOT` lets the keeper test run this script itself against a fixture tree; the default is
// the checkout this file lives in. Same form as `check-governance-registry.mjs`.
// `KEELBASE_ROOT` 让看门测试拿一份临时树跑**这个脚本本身**；缺省即本文件所在的检出。与
// `check-governance-registry.mjs` 同一套写法。
const ROOT = process.env.KEELBASE_ROOT
  ? resolve(process.env.KEELBASE_ROOT)
  : join(dirname(fileURLToPath(import.meta.url)), '..')

/** Our own production sources. Upstream's modules and our tests are deliberately absent — see the header. */
const ROOTS = ['yudao-server/src/main', 'yudao-module-ai1-springai/src/main']

/** What a bean handing tools to Spring AI looks like in a signature. */
const TOOL_TYPES = /\b(ToolCallback|ToolCallbackProvider|FunctionCallback|ToolCallbacks)\b/

// ── the AI execution path registry (BL-26) ─────────────────────────────────────────────────────────
// ── AI 执行路径登记表（BL-26） ─────────────────────────────────────────────────────────────────────
//
// The registry is data, one row per path: `id`, `kind`, `carrier`, `posture`. `id` is the key the scan
// produces (`module:<class>`, `tool:<class>`, `tool-bean:<class>#<method>`, `published-tool:<name>`);
// `carrier` is the repo-relative file it lives in. A row with no scanned path is stale; a scanned path
// with no row is unregistered. Both are red.
//
// 登记表是数据，一条路径一行：`id`、`kind`、`carrier`、`posture`。`id` 就是扫描产出的键
// （`module:<类>`、`tool:<类>`、`tool-bean:<类>#<方法>`、`published-tool:<名>`）；`carrier` 是它所在的
// 仓库相对路径。有行无路径 ⇒ 过期；有路径无行 ⇒ 未登记。两者都红。
const REGISTRY = 'conformance/ai-execution-paths.tsv'

/**
 * Paths that may be absent from the registry on purpose, with the reason. Empty in our own scope: this
 * line's answer is "everything the scanner can see is registered". The upstream sample that
 * `--whole-build` allows lives outside these roots and is handled by `WHOLE_BUILD_ALLOWED`.
 *
 * 可以**刻意**不登记的白名单，逐条写理由。我们自己的射程里为空：本线的回答是「扫描看得见的全登记」。
 * `--whole-build` 放行的上游示例不在这些根里，由 `WHOLE_BUILD_ALLOWED` 处理。
 */
const REGISTRY_ALLOWED = []

// The shape rules are the ones `check-governance-registry.mjs` reads, plus the Spring AI bean rules
// above. Kept in step deliberately: one path counted by one gate and missed by the other is the hole
// BL-26 closes. / 形状规则与 `check-governance-registry.mjs` 一致，另加上面的 Spring AI bean 规则。
// 刻意保持同步：一道门数到、另一道门漏掉的路径，正是 BL-26 要堵的洞。
const MODULE_SERVICE = /execution\(\*\s*cn\.iocoder\.yudao\.module\.([a-z0-9]+)\.service\./g
const HAS_MODULE_SERVICE = /execution\(\*\s*cn\.iocoder\.yudao\.module\.([a-z0-9]+)\.service\./
const IMPLEMENTS_AI_TOOL = /\bclass\s+\w+[^{;]*\bimplements\b[^{;]*\bAiTool\b/
const IMPLEMENTS_LOCAL_PROVIDER = /\bclass\s+\w+[^{;]*\bimplements\b[^{;]*\bAi1LocalToolProvider\b/
const DECLARES_BUILD_TOOLS = /\bpublic\s+List<[^>]+>\s+buildTools\s*\(/
const DECLARES_AI_TOOL_BEAN = /\bAiTool\s+\w+\s*\(/

// ── the chat spine (added 2026-12-15, BL-26 review) ─────────────────────────────────────────────────
// ── 聊天主干（2026-12-15 加，BL-26 复核） ───────────────────────────────────────────────────────────
//
// The shapes above name tool *faces*. The ai1 chat path also reaches execution through four places
// that are not faces: the call that attaches a tool set to a model request (`spec.tools(...)`), the
// component that assembles the sets (it calls `buildTools`), the RAG advisor whose retrieval goes
// through the engine (`buildAdvisor`), and the registrar that installs external tools host-assembled
// (`implements Ai1ToolGovernor`). They were invisible to the scan, so the registry was blind to them
// too — the same gap on both sides, which is exactly what set equality cannot catch. Each shape is
// read from code with comments blanked out: a shape lives in code, not in prose about it.
//
// 上面那些形状点的是工具**面**。ai1 聊天路另有四处不是面、却也到达执行的地方：把工具集挂到模型请求上的
// 那次调用（`spec.tools(...)`）、装配各工具集的组件（调用 `buildTools`）、检索经引擎的 RAG advisor
// （`buildAdvisor`），以及把外部工具按宿主装配注册进去的注册端（`implements Ai1ToolGovernor`）。它们此前
// 对扫描不可见，于是登记表也对它们不可见——两边同一个洞，而这正是「集合相等」捕不到的。每条形状都从
// **去掉注释后的代码**里读：形状长在代码里，不长在讲它的散文里。
const HANDS_TOOLS_TO_MODEL = /\.tools\s*\(\s*[^)\s]/
const ASSEMBLES_TOOL_SETS = /\.buildTools\s*\(/
const BUILDS_TOOL_ADVISOR = /\bbuildAdvisor\s*\(/
const REGISTERS_EXTERNAL_TOOLS = /\bclass\s+\w+[^{;]*\bimplements\b[^{;]*\bAi1ToolGovernor\b/

/** Comments blanked out (newlines kept), so a mention in prose cannot become a path. / 注释抹空（保留换行），散文里的提及不会变成一条路径。 */
const codeOnly = (text) => text
  .replace(/\/\*[\s\S]*?\*\//g, (m) => m.replace(/[^\n]/g, ' '))
  .replace(/\/\/[^\n]*/g, (m) => m.replace(/[^\n]/g, ' '))

/**
 * Local type names a `@Bean` may declare as its return type and still be a tool provider: every class,
 * interface and record in the scanned sources that implements or extends a provider type, transitively.
 * Spring AI's aggregation asks the bean factory for `ToolCallbackProvider` *instances*, so the runtime
 * shape is assignability, not the literal interface name. Upstream's `SyncMcpToolCallbackProvider` /
 * `AsyncMcpToolCallbackProvider` are not in our sources and are matched by their name suffix.
 *
 * 本地类型名：`@Bean` 即使声明返回这些类型，也仍是工具 provider —— 即被扫源码里**实现或继承**某
 * provider 类型（可传递）的全部类、接口与 record。Spring AI 的聚合向 bean 工厂要的是
 * `ToolCallbackProvider` 的**实例**，故运行期形状是**可赋值性**而非接口字面名。上游的
 * `SyncMcpToolCallbackProvider` / `AsyncMcpToolCallbackProvider` 不在本线源码里，按名字后缀匹配。
 */
const providerTypeNames = (sources) => {
  const isProvider = (name) => name.endsWith('ToolCallbackProvider')
  const supers = new Map()
  for (const text of sources) {
    const decl = /\b(?:class|interface|enum|record)\s+([A-Za-z_$][\w$]*)[^{;]*/g
    let m
    while ((m = decl.exec(text)) !== null) {
      const list = /(?:implements|extends)\s+([^{]*)/.exec(m[0])
      if (!list) continue
      const refs = list[1]
        .split(',')
        .map((s) => s.trim().replace(/<.*$/, '').split('.').pop())
        .filter(Boolean)
      supers.set(m[1], refs)
    }
  }
  const known = new Set()
  let changed = true
  while (changed) {
    changed = false
    for (const [name, refs] of supers) {
      if (known.has(name)) continue
      if (refs.some((r) => isProvider(r) || known.has(r))) {
        known.add(name)
        changed = true
      }
    }
  }
  return known
}

/** Whether a `@Bean` declaration names a provider type (literally or through the local closure). */
const mentionsToolProvider = (decl, providers) =>
  (decl.match(/[A-Za-z_$][\w$]*/g) ?? []).some((id) => id.endsWith('ToolCallbackProvider') || providers.has(id))

const javaFiles = []
const walk = (dir) => {
  let entries
  try {
    entries = readdirSync(dir)
  } catch {
    return
  }
  for (const e of entries) {
    const p = join(dir, e)
    if (statSync(p).isDirectory()) walk(p)
    else if (e.endsWith('.java')) javaFiles.push(p)
  }
}
for (const r of ROOTS) walk(join(ROOT, r))

// ── `--whole-build`: re-check the stated fact ────────────────────────────────────────────────────────
//
// `stated.notHeld` below claims "the only tool-bearing bean in this build is upstream's own sample".
// The default scan cannot check that (it deliberately omits `yudao-module-ai`), so this mode does: it
// reads **every** module's production sources and allows exactly one bean — the one named here.
//
// 下面 `stated.notHeld` 声称「本构建里唯一的工具型 bean 是上游自己的示例」。默认扫描**刻意**不含
// `yudao-module-ai`，推不出这条；本模式负责复核：读**全部**模块的生产源码，只放行这里点名的唯一一个。
const WHOLE_BUILD_ALLOWED = [
  {
    // Upstream's MCP sample: `ToolCallbacks.from(personService)`, straight from the Spring AI MCP client
    // boot-starter docs. It is upstream's, not ours to change, and its presence is the fact the boundary
    // rests on. Allowed by file and **method** — a line number would drift; a method name is the identity.
    //
    // 上游的 MCP 示例：`ToolCallbacks.from(personService)`，照 Spring AI MCP client boot-starter 文档写的。
    // 它属于上游、不归我们改；它的存在正是边界所倚的那条事实。按文件与**方法**放行（行号会漂，故不按行号）。
    file: 'yudao-module-ai/src/main/java/cn/iocoder/yudao/module/ai/framework/ai/config/AiAutoConfiguration.java',
    method: 'toolCallbacks',
    label: "upstream's sample (see the header)"
  },
  {
    // Route B's governed publisher. The marker is checked in the same file: without
    // `implements GovernedPublisher` the bean is an ordinary provider and stays an offender.
    //
    // 路线 B 的受治理发布器。标记在同一文件里检查：没有 `implements GovernedPublisher`，这个 bean 就是
    // 普通 provider，仍算违反。
    file: 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpGovernedTools.java',
    method: 'mcpGovernedToolCallbacks',
    requires: 'implements GovernedPublisher',
    label: 'the governed publisher (every callback runs through the engine)'
  }
]

/** The one governed publication entry, also read by the default scan. / 唯一受治理发布条目，默认扫描也读它。 */
const GOVERNED_PUBLICATION_ALLOWED = WHOLE_BUILD_ALLOWED[1]

/** The declaration that starts on `lines[i]`: annotation, modifiers, return type, name, parameters. */
const declarationAt = (lines, i) => {
  let decl = ''
  for (let j = i; j < lines.length && j < i + 15; j += 1) {
    decl += `${lines[j]}\n`
    if (/[{;]\s*$/.test(lines[j])) break
  }
  return decl
}

/** The method name in a declaration — annotations (and their arguments) removed first. */
const methodNameOf = (decl) => {
  const m = decl.replace(/@[\w.]+(?:\s*\([^)]*\))?/g, ' ').match(/([A-Za-z_$][\w$]*)\s*\(/)
  return m ? m[1] : null
}

/**
 * The registry as rows. A missing file is not "nothing declared" — it is the denominator gone.
 *
 * 登记表按行读。缺文件不是「没有声明」—— 是分母没了。
 */
const readRegistry = () => {
  let text
  try {
    text = readFileSync(join(ROOT, REGISTRY), 'utf8')
  } catch {
    return { entries: [], missing: true }
  }
  const entries = []
  for (const line of text.split(/\r?\n/)) {
    if (line.trim() === '' || line.startsWith('#')) continue
    const [id, kind, carrier, posture] = line.split('\t')
    if (!id || id === 'id') continue
    entries.push({ id, kind, carrier, posture })
  }
  return { entries, missing: false }
}

/**
 * The names route B publishes, read from the list itself rather than restated here.
 *
 * 路线 B 发布的名字，从清单本身读，不在这里复述。
 */
const publishedToolNames = (files) => {
  const publisher = files.find(({ rel }) => rel.endsWith('/YudaoMcpGovernedTools.java'))
  if (!publisher) return []
  const block = publisher.text.match(/static final List<String> PUBLISHED = List\.of\(([\s\S]*?)\);/)
  return block ? [...block[1].matchAll(/"([^"]+)"/g)].map((m) => m[1]) : []
}

/**
 * Every AI execution path in files under our roots, as the registry keys it. A file with a module
 * pointcut is a module path and is not read for tool shapes (the registry gate makes the same cut); a
 * tool face is keyed by its class; every `@Bean` handing out an `AiTool` or a Spring AI tool type is
 * keyed by class and method, so adding one method to an already-registered class still has to declare
 * itself; the published names are keyed by name. The chat spine (attach / assemble / advisor /
 * registrar) is keyed by class too: it hands execution to a model or to the engine without being a
 * bean or a face, and it was the blind spot the review found.
 *
 * 两个根下每一条 AI 执行路径，按登记表的键给出。带模块 pointcut 的文件是模块路径、不再按工具形状读
 * （登记处门禁同样这样切）；工具面按类名；每个交出 `AiTool` 或 Spring AI 工具类型的 `@Bean` 按
 * 类与方法来键，故在已登记的类里**加一个方法**也仍要自报；发布名按名字。聊天主干（挂载／装配／advisor／
 * 注册端）同样按类键：它把执行交给模型或引擎，却不是 bean、也不是面，正是复核查出的盲区。
 */
const scanExecutionPaths = (files) => {
  const sources = files.map(({ text }) => text)
  const providers = providerTypeNames(sources)
  const found = []
  for (const { rel, text } of files) {
    const cls = rel.split('/').pop().replace(/\.java$/, '')
    if ([...text.matchAll(MODULE_SERVICE)].length > 0) {
      found.push({ id: `module:${cls}`, kind: 'module', carrier: rel })
      continue
    }
    const code = codeOnly(text)
    const faceShape = IMPLEMENTS_AI_TOOL.test(text) || IMPLEMENTS_LOCAL_PROVIDER.test(text)
      || DECLARES_BUILD_TOOLS.test(text)
      || (/@Aspect\b/.test(text) && /@Around\b/.test(text) && !HAS_MODULE_SERVICE.test(text))
      || HANDS_TOOLS_TO_MODEL.test(code) || ASSEMBLES_TOOL_SETS.test(code)
      || BUILDS_TOOL_ADVISOR.test(code) || REGISTERS_EXTERNAL_TOOLS.test(code)
    if (faceShape) found.push({ id: `tool:${cls}`, kind: 'tool', carrier: rel })
    const lines = text.split(/\r?\n/)
    lines.forEach((line, i) => {
      // A shape lives in code, not in prose about it. / 形状长在代码里，不长在讲它的散文里。
      if (/^\s*(\*|\/\/|\/\*)/.test(line)) return
      if (!/@Bean\b/.test(line)) return
      const decl = declarationAt(lines, i)
      const method = methodNameOf(decl)
      if (!method) return
      if (DECLARES_AI_TOOL_BEAN.test(decl) || TOOL_TYPES.test(decl) || mentionsToolProvider(decl, providers)) {
        found.push({ id: `tool-bean:${cls}#${method}`, kind: 'tool-bean', carrier: rel, line: i + 1 })
      }
    })
  }
  for (const name of publishedToolNames(files)) {
    found.push({ id: `published-tool:${name}`, kind: 'published-tool', carrier: 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpGovernedTools.java' })
  }
  return found
}

// ── the governance paths table ────────────────────────────────────────────────────────────────────
// ── 治理路径表 ─────────────────────────────────────────────────────────────────────────────────────
//
// `boundary.stated.paths` is emitted as data for `YD-27`, and it is also the privileged authority for a
// registry row's `posture: partially-governed`: such a row is only valid when one of these entries cites
// its class in `sources`. The array therefore has to be defined before `runRegistryCheck`, not inside the
// object literal below.
//
// `boundary.stated.paths` 作为数据发给 `YD-27`，同时也是登记行 `posture: partially-governed` 的特权出处：
// 只有当这里的某个条目在 `sources` 中引用了该行的类，那一行才成立。故数组定义在 `runRegistryCheck`
// 之前，而不是下面那个对象字面量里。
// `defaults` is also a **design fact** rather than a scan result: it answers "what can this path do in
// a deployment nobody has written a policy for yet". At registration `YudaoAi1ToolGovernor.registerAll`
// writes `enabled:false` for every non-read external tool (`GovernancePolicyStore.ensureDisabled`), so
// ai1 MCP and SKILL are `writes-off`; MCP tool names come from the far side and cannot be listed
// statically, while SKILL's seven names are fixed (`onTools` / `offTools`). The three read tools
// (Glob / Grep / ListDirectory) are R1 and get no default entry, so they run. `Skill` — the tool that
// only loads `SKILL.md` — is among the seven disabled, so a new deployment cannot read skill content
// at all. That is the **declared** state (whether `Skill` belongs in R1 is an open product decision),
// not a judgement made by this row.
//
// Every AI path's governance posture — a **design fact** a run can only *confirm*, never derive. The
// four paths are named by `D57`: `D42`'s upstream resolver, `D44`-B (ai1 MCP), SKILL and ai1 RAG
// (plus this deployment's governed runtime seam as the baseline). `ai-chat` is the chat path this
// change puts through the engine: the module's sample `ps_*` tools were resolved straight to the
// model before, and now every call goes to `GovernedExecutionEngine` with reads at R1 and writes
// R2 + disabled-by-default. Each entry carries identifiers and
// enums only: `posture`, `holds` / `doesNotHold` (the same vocabulary as `held.holds`), one `gap`
// enum, `actions` (ids of the business actions callable on that path), and `sources` — the code
// coordinates (`file:line`). The console supplies the prose through
// its i18n, in the reader's language. Coordinates were checked on 2026-10-26; `ai-chat`'s on 2026-12-10.
//   · ai1-mcp / ai1-skill now go through the engine (`YudaoAi1ToolGovernor` → `Ai1ExternalToolAdapter`);
//     they hold authorization, identity and audit. An enabled **MCP** write is also **held for a
//     person** by the host seam; a SKILL write is not, because its body needs the turn that proposed
//     the call. An external tool has no result id, so neither has a side-effect ledger row — the
//     declared `external-effect-no-ledger` gap.
//     `actions` names business actions, not controls: the M7 reader answered with controls because the
//     page only offered control names.
//   · ai1 RAG's retrieval is a governed R1 read: every search writes an audit row.
//
// 每一条 AI 路径的治理姿态 —— 运行**推不出来**、只能**确认**的**设计事实**。四路由 `D57` 点名：
// `D42` 上游解析器路、`D44`-B（ai1 MCP）、SKILL、ai1 RAG（另加本部署受治理的运行时那条缝作基线）。
// `ai-chat` 是本次改动纳入引擎的聊天路径：模块的示例 `ps_*` 工具原先直接解析给模型，现在每次调用都进
// `GovernedExecutionEngine`，读走 R1、写走 R2 且默认禁用。
// 每个条目只带**标识与枚举**：`posture`、`holds` / `doesNotHold`（与 `held.holds` 同一套词）、一个
// `gap` 枚举，以及**代码出处** `sources`（`文件:行`）。散文由控制台 i18n 按读者语言给。
// 这些姿态的出处（逐条核于 2026-10-26；`ai-chat` 核于 2026-12-10）：
//   · runtime-seam —— `YudaoGovernedAgentTools.java` 实现 `Ai1LocalToolProvider`，调用经
//     `GovernedExecutionEngine`；`GovernedToolFaces.java` 写明它受确认与审计管住。
//   · upstream-resolver —— `GovernedToolFaces.java` 写明治理看不见它；本文件头与那条边界的门禁。
//   · ai1-mcp —— `YudaoAi1ToolGovernor.java:114` 把工具注册成宿主装配、并把写默认禁用；
//     `Ai1McpToolFactory.java:99` 按 `readOnlyHint` 定读/写；`Ai1ExternalToolAdapter.java:76` 交给引擎执行。
//     审计与授权由引擎给；**MCP 写**在管理员放开之后由 `YudaoAi1ToolGovernor.java:173` 扣下等人
//     （确认行、批准后恰执行一次、拒绝零执行都由引擎给）；外部工具没有结果 id，故仍**无副作用台账**。
//   · SKILL —— `Ai1SkillToolFactory.java:122` 装配；工具经同一个外壳进引擎。shell 仍在**本机**跑，
//     但每次调用先被引擎判过、并留下审计行；SKILL 写没有确认（执行体需要提出调用的那一轮），
//     而 MCP 写在管理员放开之后由 `YudaoAi1ToolGovernor.java:173` 扣下等人。两者都没有副作用台账。
//   · ai1 RAG —— `Ai1RagTool.java:227` 的 `buildAdvisor` 把检索交给引擎（R1 读），每次检索两行审计。
//
// `defaults` 也是**设计事实**，不是扫描结果：它回答「这个部署刚起来、还没人写过策略时，这条路能做什么」。
// 外部工具在注册时由 `YudaoAi1ToolGovernor.registerAll` 把**非只读**的那些写成 `enabled:false`
// （`GovernancePolicyStore.ensureDisabled`），故 ai1 MCP 与 SKILL 的写类是 `writes-off`；MCP 的工具名
// 由对端给、静态列不出来，只有 SKILL 的七个名字是固定的（`onTools` / `offTools`）。三条读工具
// （Glob / Grep / ListDirectory）是 R1、不落默认条目，故照常可用。`Skill` —— 只加载 `SKILL.md` 的那个
// 工具 —— 也在被禁的七个里：新部署里模型连技能说明都拿不到。这是**已声明**的现状（是否把 `Skill`
// 放进 R1 是一条待裁的产品决定），不是这一行的判断。
const GOVERNANCE_PATHS = [
      {
        id: 'runtime-seam',
        posture: 'governed',
        holds: ['authorization', 'identity', 'confirmation', 'audit', 'side-effect-ledger'],
        doesNotHold: [],
        gap: 'none',
        actions: ['write-records', 'approve-records'],
        defaults: 'on',
        sources: [
          'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoGovernedAgentTools.java:81',
          'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/GovernedToolFaces.java:30',
        ],
      },
      {
        id: 'upstream-resolver',
        posture: 'not-governed',
        holds: [],
        doesNotHold: ['authorization', 'identity', 'confirmation', 'audit', 'refusal', 'side-effect-ledger'],
        gap: 'one-bean-away',
        actions: ['model-tool-call'],
        defaults: 'on',
        sources: [
          'scripts/check-ungoverned-tool-beans.mjs:16',
          'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/GovernedToolFaces.java:30',
        ],
      },
      {
        id: 'ai1-mcp',
        posture: 'partially-governed',
        holds: ['authorization', 'identity', 'confirmation', 'audit'],
        doesNotHold: ['side-effect-ledger'],
        gap: 'external-effect-no-ledger',
        actions: ['mcp-read', 'mcp-write'],
        defaults: 'writes-off',
        sources: [
          'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoAi1ToolGovernor.java:114',
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/mcp/Ai1McpToolFactory.java:99',
          'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/Ai1ExternalToolAdapter.java:76',
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/llm/Ai1LlmChatTool.java:73',
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/session/Ai1SessionStreamTool.java:822',
        ],
      },
      {
        id: 'ai1-skill',
        posture: 'partially-governed',
        holds: ['authorization', 'identity', 'audit'],
        doesNotHold: ['confirmation', 'side-effect-ledger'],
        gap: 'external-effect-no-ledger',
        actions: ['shell', 'file-read', 'file-write'],
        defaults: 'writes-off',
        onTools: ['Glob', 'Grep', 'ListDirectory'],
        offTools: ['Bash', 'BashOutput', 'Edit', 'KillShell', 'Read', 'Skill', 'Write'],
        sources: [
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/skill/Ai1SkillToolFactory.java:122',
          'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoAi1ToolGovernor.java:114',
          'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/Ai1ExternalToolAdapter.java:76',
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/llm/Ai1LlmChatTool.java:73',
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/session/Ai1SessionStreamTool.java:822',
        ],
      },
      {
        id: 'ai1-rag',
        posture: 'governed',
        holds: ['authorization', 'identity', 'audit'],
        doesNotHold: [],
        gap: 'none',
        actions: ['knowledge-search'],
        defaults: 'on',
        sources: [
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/rag/Ai1RagTool.java:227',
          'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoAi1ToolGovernor.java:142',
        ],
      },
      {
        id: 'ai-chat',
        posture: 'partially-governed',
        holds: ['authorization', 'identity', 'audit'],
        doesNotHold: ['confirmation', 'side-effect-ledger'],
        gap: 'host-write-no-result-id',
        actions: ['person-read', 'person-write'],
        defaults: 'writes-off',
        sources: [
          'yudao-module-ai/src/main/java/cn/iocoder/yudao/module/ai/service/chat/AiChatMessageServiceImpl.java:403',
          'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoChatToolGovernor.java:76',
        ],
      },
]

/**
 * The registry assertion: `scanned == registry ∪ allowlist`, both directions, and now row by row too.
 * Prints a reading either way — the differences are the denominator proof, so a green run says 0 and 0
 * rather than nothing. Returns 0/1 without exiting, so the caller can combine it with the bean boundary.
 *
 * Since 2026-12-15 the check reads the columns as well as the keys: a row that names a real path but
 * writes the wrong `kind` or `carrier` is red (`DRIFT`). `posture` is checked twice — it must be one of
 * `seam | governed | partially-governed`, and `partially-governed` must be declared in the boundary
 * object (the `GOVERNANCE_PATHS` entry with that posture cites the row's class, or the declaration guard
 * names it). The scanner produces no posture, so that half can only be confirmed against the boundary,
 * never derived from source.
 *
 * 登记表断言：`scanned == registry ∪ allowlist`，两个方向，现在还逐行比对。两种情况都打印读数 ——
 * 两个差集就是分母的证明，绿的那次也要说出 0 与 0，而不是什么都不说。返回 0/1 而不直接退出，交由调用方
 * 与 bean 边界合并。
 *
 * 自 2026-12-15 起，检查除键之外还读各列：行点到的路径真实存在、却把 `kind` 或 `carrier` 写错 ⇒ 红
 * （`DRIFT`）。`posture` 校验两道 —— 必须是 `seam | governed | partially-governed` 之一，且
 * `partially-governed` 必须在边界对象里声明（`GOVERNANCE_PATHS` 中姿态为 `partially-governed` 的条目
 * 引用了该行的类，或声明守卫点了名）。扫描器不产出 posture，故这半边只能对着边界确认，推不出来。
 */
const POSTURES = ['seam', 'governed', 'partially-governed']
const BOUNDARY_GUARD = 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpGovernanceDeclarationGuard.java'

/** `tool:SomeClass` / `tool-bean:SomeClass#method` → `SomeClass`; `published-tool:name` → `name`. */
const classOf = (id) => id.replace(/^[a-z-]+:/, '').split('#')[0]

/** Whether `text` names `cls` as a whole identifier, not as part of a longer one. */
const cites = (text, cls) => new RegExp(`(^|[^\\w$])${cls.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}([^\\w$]|$)`)
  .test(text)

/**
 * The text a `partially-governed` row must be cited in: the boundary paths that themselves declare
 * `partially-governed`, plus the runtime declaration guard. A `governed` path citing the class does not
 * back a `partially-governed` claim — the posture has to match.
 *
 * `partially-governed` 行必须被引用的文本：本身声明 `partially-governed` 的边界路径，加上运行期声明守卫。
 * 一条 `governed` 路径引用该类并不能支撑 `partially-governed` 的申报 —— 姿态要一致。
 */
const partialBacking = () => {
  const fromPaths = GOVERNANCE_PATHS.filter((p) => p.posture === 'partially-governed')
    .map((p) => [p.id, ...(p.sources ?? [])].join('\n')).join('\n')
  let guard = ''
  try {
    guard = readFileSync(join(ROOT, BOUNDARY_GUARD), 'utf8')
  } catch {
    // No guard in this tree: the boundary paths above are then the only source of backing.
    // 这棵树里没有守卫：上面的边界路径就是唯一的出处。
  }
  return `${fromPaths}\n${guard}`
}

const runRegistryCheck = (files) => {
  const { entries, missing } = readRegistry()
  const scanned = scanExecutionPaths(files)
  const scannedById = new Map(scanned.map((p) => [p.id, p]))
  const scannedIds = new Set(scannedById.keys())
  const registryIds = new Set(entries.map((e) => e.id))
  const allowedIds = new Set(REGISTRY_ALLOWED.map((a) => a.id))
  const unregistered = scanned.filter((p) => !registryIds.has(p.id) && !allowedIds.has(p.id))
  const stale = entries.filter((e) => !scannedIds.has(e.id))
  // Field drift: the row names a real path but describes it wrongly. A set comparison cannot see this.
  // 字段漂移：行点到的路径真实存在，但描述写错了。集合比较看不见这一点。
  const drift = []
  for (const e of entries) {
    const p = scannedById.get(e.id)
    if (!p) continue
    if (e.kind !== p.kind) drift.push({ id: e.id, field: 'kind', registry: e.kind ?? '—', scanned: p.kind })
    if (e.carrier !== p.carrier) {
      drift.push({ id: e.id, field: 'carrier', registry: e.carrier || '—', scanned: p.carrier })
    }
  }
  // Posture: an enum every row must be in, and `partially-governed` must be declared in the boundary.
  // 姿态：所有行都必须落在枚举内；`partially-governed` 必须在边界里被声明。
  const backing = partialBacking()
  const posture = []
  for (const e of entries) {
    const value = (e.posture ?? '').trim()
    if (!POSTURES.includes(value)) {
      posture.push({ id: e.id, why: `posture=${value || '—'} is not one of ${POSTURES.join(' | ')}` })
      continue
    }
    if (value === 'partially-governed') {
      const cls = classOf(e.id)
      if (!cites(backing, cls)) {
        posture.push({
          id: e.id,
          why: `partially-governed but ${cls} is cited by no partially-governed boundary path`
            + ` and is not named in ${BOUNDARY_GUARD.split('/').pop()}`,
        })
      }
    }
  }
  const tally = (list) => ['module', 'tool', 'tool-bean', 'published-tool']
    .map((kind) => `${list.filter((p) => p.kind === kind).length} ${kind}`).join(' / ')

  if (missing) {
    console.error(`  REGISTRY-MISSING  ${REGISTRY}`)
    console.error('  the registry is the denominator; an absent one would read as "nothing to declare"')
    console.error('  登记表是分母；它不在，就等于说「没有要声明的」 —— 这不通过。')
    return 1
  }
  for (const p of unregistered) {
    console.error(`  UNREGISTERED  ${p.kind.padEnd(14)} ${p.id}  ${p.carrier}${p.line ? `:${p.line}` : ''}`)
  }
  for (const e of stale) {
    console.error(`  STALE         ${String(e.kind).padEnd(14)} ${e.id}  ${e.carrier ?? '—'}`)
  }
  for (const d of drift) {
    console.error(`  DRIFT         ${d.id}  ${d.field}: registry=${d.registry} scanned=${d.scanned}`)
  }
  for (const p of posture) {
    console.error(`  POSTURE-BAD   ${p.id}  ${p.why}`)
  }
  // `--json` keeps stdout for the boundary object alone, so the reading moves to stderr like the rest of
  // the prose. / `--json` 时 stdout 只留给边界对象，故读数与其它散文一样挪到 stderr。
  const read = process.argv.includes('--json') ? console.error : console.log
  read(`AI execution paths: ${entries.length} declared / ${scanned.length} scanned `
    + `(${tally(scanned)}) — ${unregistered.length} unregistered, ${stale.length} stale, `
    + `${drift.length} drift, ${posture.length} posture, ${allowedIds.size} allowlisted`)
  const failed = unregistered.length + stale.length + drift.length + posture.length
  return failed === 0 ? 0 : 1
}

const runWholeBuild = () => {
  // Production sources only: a jar carries `src/main/java`, not tests, and the stated fact is about the
  // build. Directories that are not the build itself are skipped so a stray checkout or copy cannot vote.
  // 只看生产源码：jar 带的是 `src/main/java` 而不是测试，而那条事实讲的是构建。非构建目录一并跳过，
  // 免得一份另起的检出或拷贝来投票。
  const SKIP_DIRS = new Set(['.git', '.claude', 'target', 'node_modules', 'dist', 'build'])
  const wholeBuildFiles = []
  const walkWhole = (dir) => {
    let entries
    try {
      entries = readdirSync(dir)
    } catch {
      return
    }
    for (const e of entries) {
      const p = join(dir, e)
      let st
      try {
        st = statSync(p)
      } catch {
        continue
      }
      if (st.isDirectory()) {
        if (!SKIP_DIRS.has(e)) walkWhole(p)
      } else if (e.endsWith('.java')) {
        const rel = relative(ROOT, p).split('\\').join('/')
        if (rel.includes('/src/main/java/')) wholeBuildFiles.push({ file: p, rel })
      }
    }
  }
  walkWhole(ROOT)

  // Read each file once: the closure needs every declaration, and the scan needs the same text.
  // 每个文件只读一次：闭包要所有声明，扫描用同一份文本。
  const wholeBuildSources = wholeBuildFiles.map(({ file }) => readFileSync(file, 'utf8'))
  const wholeProviders = providerTypeNames(wholeBuildSources)

  const beans = []
  wholeBuildFiles.forEach(({ rel }, k) => {
    const lines = wholeBuildSources[k].split(/\r?\n/)
    lines.forEach((line, i) => {
      // An annotation starts the line; `{@code @Bean}` in a javadoc does not. / 注解在行首；javadoc 里的
      // `{@code @Bean}` 不算。
      if (!/^\s*@Bean\b/.test(line)) return
      const decl = declarationAt(lines, i)
      if (!TOOL_TYPES.test(decl) && !mentionsToolProvider(decl, wholeProviders)) return
      beans.push({
        file: rel,
        line: i + 1,
        method: methodNameOf(decl),
        // The marker is read from the same file, not inferred from the bean's type name.
        // 标记读自同一份文件，不从 bean 的类型名推断。
        governedShape: wholeBuildSources[k].includes('implements GovernedPublisher')
      })
    })
  })

  const matches = (bean, entry) => bean.file === entry.file && bean.method === entry.method
    && (!entry.requires || bean.governedShape)
  const allowed = beans.filter((bean) => WHOLE_BUILD_ALLOWED.some((entry) => matches(bean, entry)))
  const extras = beans.filter((bean) => !allowed.includes(bean))

  console.log(`whole build: ${beans.length} tool @Bean(s) over ${wholeBuildFiles.length} main-source file(s)`)
  for (const b of allowed) {
    const entry = WHOLE_BUILD_ALLOWED.find((candidate) => candidate.file === b.file && candidate.method === b.method)
    console.log(`  ALLOWED  ${b.file}:${b.line}  ${b.method}()  — ${entry.label}`)
  }
  for (const b of extras) {
    console.error(`  UNGOVERNED  ${b.file}:${b.line}  ${b.method}()  <- a @Bean hands tools to Spring AI by name`)
  }

  if (extras.length > 0) {
    console.error()
    console.error(`${extras.length} bean(s) beyond the allow-listed shapes would make tools reachable by a model`
      + ' without KeelBase seeing the call. Route them through the runtime instead (see YD-T14 / D42).')
    console.error(`0 ok / ${extras.length} failed`)
    return 1
  }
  // Upstream's sample is the fact the boundary rests on; it must still be there, exactly once. The
  // governed publisher is allowed when present but is not required: with it removed the host is back
  // to publishing zero tools (route A), and that is not a broken fact.
  //
  // 上游示例是边界所倚的那条事实，必须仍在、且只出现一次。受治理发布器在场时放行，但不要求它存在：移除它
  // 宿主就回到发布零个工具（路线 A），那不是一条坏掉的事实。
  const sample = WHOLE_BUILD_ALLOWED[0]
  if (beans.filter((b) => b.file === sample.file && b.method === sample.method).length !== 1) {
    console.error()
    console.error('the stated fact no longer holds: the allow-listed upstream sample'
      + ` (${sample.file} ${sample.method}()) is gone or ambiguous;`
      + ' re-review `stated.notHeld` in this script and the header above.')
    console.error('0 ok / 1 failed')
    return 1
  }
  console.log(`${allowed.length} ok / 0 failed`)
  return 0
}

// Our own sources, read once: the boundary scan, the provider closure and the registry scan all read
// the same text. / 我们自己的源码只读一次：边界扫描、provider 闭包与登记表扫描读同一份文本。
const ourFiles = javaFiles.map((file) => ({
  file,
  rel: relative(ROOT, file).split('\\').join('/'),
  text: readFileSync(file, 'utf8'),
}))

if (process.argv.includes('--whole-build')) {
  // The registry is about our own paths in both modes; `--whole-build` adds the stated-fact check.
  // 两种模式下登记表都只看我们自己的路径；`--whole-build` 另加那条事实的复核。
  const registryStatus = runRegistryCheck(ourFiles)
  const wholeStatus = runWholeBuild()
  process.exit(registryStatus === 0 && wholeStatus === 0 ? 0 : 1)
}

const offenders = []
const sources = ourFiles.map(({ text }) => text)
const providers = providerTypeNames(sources)
ourFiles.forEach(({ rel, text }) => {
  const lines = text.split(/\r?\n/)
  lines.forEach((line, i) => {
    if (!/@Bean\b/.test(line)) return
    // The declaration runs from the annotation to the method's body or its `;`. Everything between is
    // its signature — annotations, modifiers, return type, name, parameters.
    let decl = ''
    for (let j = i; j < lines.length && j < i + 15; j += 1) {
      decl += `${lines[j]}\n`
      if (/[{;]\s*$/.test(lines[j])) break
    }
    if (TOOL_TYPES.test(decl) || mentionsToolProvider(decl, providers)) {
      // Route B's publisher is the one allowed publication, and only while its file carries the marker.
      // 路线 B 的发布器是唯一放行的发布面，且仅当其文件带标记。
      const governedHere = rel === GOVERNED_PUBLICATION_ALLOWED.file
        && methodNameOf(decl) === GOVERNED_PUBLICATION_ALLOWED.method
        && text.includes(GOVERNED_PUBLICATION_ALLOWED.requires)
      if (!governedHere) {
        offenders.push({ file: rel, line: i + 1, decl })
      }
    }
  })
})

const registryStatus = runRegistryCheck(ourFiles)

// The onboarding-coverage ledger (`conformance/governance-coverage.tsv`) — M0's book: one posture per business
// service in the deployed scope. **Identifiers and enums only**: the ledger's `reason` column is Chinese prose
// and does not go into the artefact; the console supplies the words. `null` means this build carries no ledger
// and the page draws no such section — the ledger's own gate is what judges it missing, not this one.
//
// 边界的**数据形态** —— `YD-27` 的页面原样渲染这个对象，而它上面那两半正是门禁自己查到的东西。`computed`
// 由本次运行推出（射程、发现、结论）；`stated` 是这次运行只能**确认**、推不出来的**设计事实**：运行时的缝扣住
// 哪些路径、以及上游自己那条路为什么无害。两样都留在这里就是要点 —— CI 与控制台于是读的是**同一个对象**。
//
// The boundary as data — `YD-27`'s page renders this object as it stands, and the two halves above are
// what the gate itself found. `computed` comes out of this run (scope, findings, verdict); `stated` is the
// design fact a run can only *confirm*, never derive: which paths the runtime's seam holds, and why
// upstream's own path stays harmless. Keeping both here is the point — CI and the console then read one
// object rather than two descriptions of it.
// 边界的**数据形态** —— `YD-27` 的页面读它。**这里不放散文**：管理台双语是红线，词必须由控制台按读者语言
// 给，故产物只带**标识与枚举**（`verdict` / 路径 id / `holds` 的每一格 / `offenders` 的坐标），散文的落点
// 是控制台的 i18n。`computed` 由本次运行推出；`stated` 是运行只能**确认**、推不出来的**设计事实**。
//
// The boundary as data, for `YD-27`'s page. **No prose lives here**: the console is bilingual by a standing
// rule, so its words have to come from its own i18n and this object carries identifiers and enums only —
// `verdict`, the path ids, each entry in `holds`, and the coordinates of any offender. `computed` comes out
// of this run; `stated` is the design fact a run can only *confirm*, never derive.
// 治理覆盖账本（`conformance/governance-coverage.tsv`）—— M0 的那本账：部署范围里每个业务 service 一个姿态。
// **只带标识与枚举**：账本里的 `reason` 是中文散文，不进产物；词由控制台按读者语言给。`null` 表示这一构建没带
// 账本，页面据此不画那一节 —— 判「账本缺了」的是它自己的门 `check-governance-coverage.mjs`，不是这里。
const coverage = (() => {
  let text
  try {
    text = readFileSync(join(ROOT, 'conformance/governance-coverage.tsv'), 'utf8')
  } catch {
    return null
  }
  const rows = []
  for (const line of text.split(/\r?\n/)) {
    if (line.trim() === '' || line.startsWith('#')) continue
    const cols = line.split('\t')
    if (cols.length < 4) continue
    rows.push({ module: cols[0], object: cols[1], posture: cols[3] })
  }
  const tally = (subset) => ({
    services: subset.length,
    seam: subset.filter((r) => r.posture === 'seam').length,
    'tool-only': subset.filter((r) => r.posture === 'tool-only').length,
    gap: subset.filter((r) => r.posture === 'gap').length,
    exempt: subset.filter((r) => r.posture === 'exempt').length,
  })
  return {
    schema: 'keelbase-governance-coverage/1',
    totals: tally(rows),
    modules: [...new Set(rows.map((r) => r.module))].sort().map((module) => ({
      module,
      ...tally(rows.filter((r) => r.module === module)),
    })),
    rows,
  }
})()

const boundary = {
  schema: 'keelbase-governance-boundary/1',
  // The onboarding ledger: a design fact like `stated.paths`; the page draws it and recomputes nothing.
  // 治理覆盖账本：与 `stated.paths` 同性质 —— 设计事实，页面只画、不重算。
  coverage,
  computed: {
    scope: {
      // The roots are read from the same constant the walk uses, so the page cannot report a scope the
      // check did not actually visit. / 射程取自上面那次遍历用的同一个常量，故页面报不出门禁没真扫过的范围。
      roots: ROOTS,
      filesScanned: javaFiles.length,
      excludedPaths: ['yudao-module-ai', 'src/test'],
    },
    // What the check reads, as an enum rather than a sentence. / 门禁读的是什么，用枚举而不是一句话。
    reads: 'declared-return-type',
    readsTypes: ['ToolCallback', 'ToolCallbackProvider', 'FunctionCallback', 'ToolCallbacks'],
    // The declared return type is resolved by assignability too: a bean of a provider subtype counts.
    // 声明返回类型还按可赋值性解析：provider 子类型的 bean 同样计入。
    readsProviderSubtypes: true,
    offenders: offenders.map((o) => ({ file: o.file, line: o.line })),
    verdict: offenders.length === 0 ? 'ok' : 'violated',
  },
  stated: {
    held: {
      id: 'runtime-seam',
      holds: ['authorization', 'identity', 'confirmation', 'audit', 'side-effect-ledger'],
    },
    notHeld: {
      id: 'upstream-resolver',
      whyHarmlessNow: 'no-tool-callback-bean-of-ours',
      oneBeanAway: true,
    },
    paths: GOVERNANCE_PATHS,
  },
}

const args = process.argv.slice(2)
const emitArg = args.indexOf('--emit') >= 0 ? args[args.indexOf('--emit') + 1] : null
// With `--json` stdout carries the object **and nothing else**: a reader that parses it must not have to
// skip a line of prose, and the prose is worth keeping — so it moves to stderr rather than being dropped.
// `--json` 时 stdout 只承载那个对象、**别无他物**：解析它的人不该先跳掉一行散文；而散文本身值得留着，故它
// 挪到 stderr，而不是被丢掉。
const jsonOnly = args.includes('--json')
const say = (...line) => (jsonOnly ? console.error(...line) : console.log(...line))
if (args.includes('--json') || emitArg) {
  const text = `${JSON.stringify(boundary, null, 2)}\n`
  // A path that is already absolute is taken as given; anything else is relative to the repository root.
  // 已经是绝对路径的按原样用；其余一律按仓库根相对。
  if (emitArg) writeFileSync(/^([A-Za-z]:[\\/]|[\\/])/.test(emitArg) ? emitArg : join(ROOT, emitArg), text)
  if (args.includes('--json')) process.stdout.write(text)
}

if (offenders.length > 0) {
  for (const o of offenders) {
    console.error(`  UNGOVERNED  ${o.file}:${o.line}  <- a @Bean hands tools to Spring AI by name`)
  }
  console.error()
  console.error(`${offenders.length} bean(s) would make our tools reachable by a model without KeelBase`
    + ' seeing the call. Route them through the runtime instead (see YD-T14 / D42).')
  say(`0 ok / ${offenders.length + (registryStatus === 0 ? 0 : 1)} failed`)
  process.exit(1)
}

if (registryStatus !== 0) {
  say('0 ok / 1 failed')
  process.exit(1)
}

say(`no bean in our own sources hands tools to Spring AI`
  + ` (${javaFiles.length} file(s) over ${ROOTS.length} root(s))`);
say(`1 ok / 0 failed`);
