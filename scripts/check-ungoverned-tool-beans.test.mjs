// SPDX-License-Identifier: Apache-2.0
//
// The keeper test for the ungoverned-tool-beans gate: `scripts/check-ungoverned-tool-beans.mjs` must
// really go green on the real sources and really go red on the shape it used to be blind to — a `@Bean`
// whose declared return type is a concrete `ToolCallbackProvider`, not the interface named literally.
//
//     node --test scripts/check-ungoverned-tool-beans.test.mjs
//
// Each case lays a tree in a temporary directory and runs **that script itself** against it through
// `KEELBASE_ROOT` — the thing going red is the thing CI runs, not a copy of its criterion.
//
// Why this shape needs a reverse proof (BL-02, 2026-12-14): the runtime guard
// (`YudaoMcpGovernanceDeclarationGuard`) asks the bean factory by **assignable type**, so
// `SyncMcpToolCallbackProvider`, `AsyncMcpToolCallbackProvider` and any class implementing the interface
// are published. The static gate read the literal names `ToolCallback` / `ToolCallbackProvider` only, and
// the regex word boundary meant `SyncMcpToolCallbackProvider` did not even match the substring — a bean
// of that shape read as green while the MCP server would publish it. The cases below pin each of those.
//
// Green on the real checkout (default scan), green on a tree with a plain `@Bean`, red on: a local
// class implementing `ToolCallbackProvider`, a transitive local interface, and upstream's
// `SyncMcpToolCallbackProvider` returned directly. `--whole-build`'s code path is covered by the
// minimal legal tree and by a provider-subtype bean joining the allow-listed sample; the real
// 7112-file whole-build reading belongs to the gate step CI already runs, not to this suite.
//
// 这道门自己的看门测试：`scripts/check-ungoverned-tool-beans.mjs` 在真源码上必须真的绿，而在它此前
// **看不见**的那个形状上必须真的红 —— `@Bean` 的声明返回类型是一个**具体的 `ToolCallbackProvider`**，
// 而不是字面写着接口名。
//
//     node --test scripts/check-ungoverned-tool-beans.test.mjs
//
// 每个用例在临时目录里铺一棵树，用 `KEELBASE_ROOT` 指向它跑**那个脚本本身** —— 红的是 CI 里跑的那东西，
// 不是另写的一份判据副本。
//
// 为什么这个形状需要反证（BL-02，2026-12-14）：运行期守卫
// （`YudaoMcpGovernanceDeclarationGuard`）按**可赋值类型**向 bean 工厂查，故
// `SyncMcpToolCallbackProvider`、`AsyncMcpToolCallbackProvider` 与任何实现该接口的类都会被发布。
// 静态门只读 `ToolCallback` / `ToolCallbackProvider` 字面名，而正则的词边界让
// `SyncMcpToolCallbackProvider` 连子串都对不上 —— 这种形状的 bean 读成绿，而 MCP 服务端会把它发布出去。
// 下面每组用例各钉住一种。
//
// Green：真检出（默认扫描）、只有普通 `@Bean` 的树。Red：本地类实现 `ToolCallbackProvider`、
// 可传递的本地接口、直接返回上游 `SyncMcpToolCallbackProvider`。`--whole-build` 的代码路径由最小合法树
// 与「provider 子类型 bean 混入白名单示例」两组覆盖；真构建那 7112 个文件的 whole-build 读数属于 CI 已有的
// 门禁步骤，不放进这个测试套件。
import test from 'node:test'
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { tmpdir } from 'node:os'

const HERE = dirname(fileURLToPath(import.meta.url))
const SCRIPT = join(HERE, 'check-ungoverned-tool-beans.mjs')
const ROOT = join(HERE, '..')

/** 跑那个脚本本身，返回真实退出码与两个流。 / Run the script itself; return its real exit code and both streams. */
function run(root, args = []) {
  const result = spawnSync(process.execPath, [SCRIPT, ...args], {
    encoding: 'utf8',
    env: { ...process.env, KEELBASE_ROOT: root },
  })
  return { status: result.status, stdout: result.stdout ?? '', stderr: result.stderr ?? '' }
}

const REGISTRY_PATH = 'conformance/ai-execution-paths.tsv'
const REGISTRY_HEADER = '# fixture registry\nid\tkind\tcarrier\tposture\n'

/**
 * The registry is part of the fixture: the gate now asserts set equality, so a tree without one reads as
 * "the denominator is gone". Cases that expect green get an empty registry; cases that exercise the
 * registry write their own rows. / 登记表属于 fixture 的一部分：门禁现在断言集合相等，没有它就读成
 * 「分母没了」。期望绿的用例给一份空登记表；要考登记表的用例自己写行。
 */
function fixture(t, files) {
  const root = mkdtempSync(join(tmpdir(), 'ungoverned-tool-beans-'))
  t.after(() => rmSync(root, { recursive: true, force: true }))
  const all = files[REGISTRY_PATH] === undefined
    ? { ...files, [REGISTRY_PATH]: REGISTRY_HEADER }
    : files
  for (const [rel, body] of Object.entries(all)) {
    const p = join(root, ...rel.split('/'))
    mkdirSync(dirname(p), { recursive: true })
    writeFileSync(p, body)
  }
  return root
}

const SERVER = 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase'

/** 一个普通配置类，`@Bean` 返回任意类型。 / A plain configuration class whose `@Bean` returns any type. */
const configFixture = (method, type, name = 'DemoConfig') => `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import org.springframework.context.annotation.Bean;

public class ${name} {

    @Bean
    public ${type} ${method}() {
        return null;
    }
}
`

/** 一个本地类实现 ToolCallbackProvider。 / A local class implementing ToolCallbackProvider. */
const providerImpl = (impl, extendsClause = 'implements ToolCallbackProvider') => `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import org.springframework.ai.tool.ToolCallbackProvider;

public class ${impl} ${extendsClause} {
}
`

/** 一个本地接口继承 ToolCallbackProvider。 / A local interface extending ToolCallbackProvider. */
const providerInterface = (name) => `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import org.springframework.ai.tool.ToolCallbackProvider;

public interface ${name} extends ToolCallbackProvider {
}
`

const ALLOWED_SAMPLE = 'yudao-module-ai/src/main/java/cn/iocoder/yudao/module/ai/framework/ai/config/AiAutoConfiguration.java'

const allowedSampleFixture = `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.module.ai.framework.ai.config;

import org.springframework.ai.support.ToolCallbacks;
import org.springframework.context.annotation.Bean;

public class AiAutoConfiguration {

    @Bean
    public ToolCallbacks toolCallbacks() {
        return null;
    }
}
`

test('the real checkout is green under the default scan', () => {
  const { status, stdout, stderr } = run(ROOT)
  assert.equal(status, 0, `the real tree must be green:\n${stderr}`)
  assert.match(stdout, /no bean in our own sources hands tools to Spring AI/)
  // The registry is the denominator: declared and scanned must be the same number, and both differences
  // must be zero. A green run still prints that reading.
  // 登记表是分母：声明数与扫描数必须相等，两个差集都必须为 0。绿的那次也照样打印这条读数。
  assert.match(stdout,
    /AI execution paths: (\d+) declared \/ \1 scanned \([^)]*\) — 0 unregistered, 0 stale/)
  assert.match(stdout, /— 0 unregistered, 0 stale, 0 drift, 0 posture, 0 allowlisted/)
  assert.match(stdout, /1 ok \/ 0 failed/)
})

test('a plain @Bean returning a POJO is green — the gate is not red on any bean', (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoConfig.java`]: configFixture('demo', 'String'),
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 0, `a non-tool bean is not a violation:\n${stdout}${stderr}`)
  assert.match(stdout, /1 ok \/ 0 failed/)
})

test('a @Bean whose declared type implements ToolCallbackProvider is red — BL-02 reverse proof', (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoConfig.java`]: configFixture('demoTools', 'DemoProvider'),
    [`${SERVER}/DemoProvider.java`]: providerImpl('DemoProvider'),
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `a concrete provider bean must be reported:\n${stdout}${stderr}`)
  assert.match(stderr, /UNGOVERNED {2}\S*DemoConfig\.java:\d+ {2}<- a @Bean hands tools to Spring AI by name/)
  // Two checks fail here: the bean boundary, and the registry (the bean is not declared either).
  // 这里红了两道：bean 边界，以及登记表（这个 bean 也没登记）。
  assert.match(stderr, /UNREGISTERED\s+tool-bean\s+tool-bean:DemoConfig#demoTools/)
  assert.match(stdout, /0 ok \/ 2 failed/)
})

test('the subtype is found through a local interface, transitively', (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoConfig.java`]: configFixture('demoTools', 'DemoProvider'),
    [`${SERVER}/DemoTools.java`]: providerInterface('DemoTools'),
    [`${SERVER}/DemoProvider.java`]: providerImpl('DemoProvider', 'implements DemoTools'),
  })
  const { status, stderr } = run(root)
  assert.equal(status, 1, `a transitive provider subtype must be reported:\n${stderr}`)
  assert.match(stderr, /DemoConfig\.java:\d+/)
})

test("upstream's SyncMcpToolCallbackProvider returned directly is red — no local declaration needed", (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoMcpConfig.java`]: configFixture('clientTools', 'SyncMcpToolCallbackProvider'),
  })
  const { status, stderr } = run(root)
  assert.equal(status, 1, `the upstream concrete provider must be reported:\n${stderr}`)
  assert.match(stderr, /DemoMcpConfig\.java:\d+/)
})

test('whole-build stays green on the minimal legal tree (the upstream sample alone)', (t) => {
  const root = fixture(t, {
    [ALLOWED_SAMPLE]: allowedSampleFixture,
  })
  const { status, stdout, stderr } = run(root, ['--whole-build'])
  assert.equal(status, 0, `one allowed sample is the stated fact:\n${stdout}${stderr}`)
  assert.match(stdout, /1 tool @Bean\(s\)/)
  assert.match(stdout, /1 ok \/ 0 failed/)
})

test('whole-build is red when a provider-subtype bean joins the allowed sample', (t) => {
  const root = fixture(t, {
    [ALLOWED_SAMPLE]: allowedSampleFixture,
    [`${SERVER}/DemoConfig.java`]: configFixture('demoTools', 'DemoProvider'),
    [`${SERVER}/DemoProvider.java`]: providerImpl('DemoProvider'),
  })
  const { status, stderr } = run(root, ['--whole-build'])
  assert.equal(status, 1, `an extra tool bean breaks the stated fact:\n${stderr}`)
  assert.match(stderr, /UNGOVERNED {2}\S*DemoConfig\.java:\d+/)
})

const GOVERNED_FILE = `${SERVER}/YudaoMcpGovernedTools.java`
const GOVERNED_INTERFACE = `${SERVER}/GovernedPublisher.java`

const governedInterfaceFixture = `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import org.springframework.ai.tool.ToolCallbackProvider;

public interface GovernedPublisher extends ToolCallbackProvider {
}
`

/** The publisher file. `marker` is what makes it the governed exception, or leaves it a plain provider. */
const governedPublisherFixture = (marker = 'implements GovernedPublisher') => `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import org.springframework.context.annotation.Bean;

public class YudaoMcpGovernedTools {

    @Bean
    public GovernedPublisher mcpGovernedToolCallbacks() {
        return null;
    }

    private record Provider() ${marker} {
    }
}
`

test('route B: the governed publisher is allowed by file, method and marker', (t) => {
  const root = fixture(t, {
    [ALLOWED_SAMPLE]: allowedSampleFixture,
    [GOVERNED_FILE]: governedPublisherFixture(),
    [GOVERNED_INTERFACE]: governedInterfaceFixture,
    [REGISTRY_PATH]: `${REGISTRY_HEADER}tool-bean:YudaoMcpGovernedTools#mcpGovernedToolCallbacks`
      + `\ttool-bean\t${GOVERNED_FILE}\tgoverned\n`,
  })
  const def = run(root)
  assert.equal(def.status, 0, `a governed publisher is not a violation:\n${def.stdout}${def.stderr}`)
  assert.match(def.stdout, /1 ok \/ 0 failed/)

  const whole = run(root, ['--whole-build'])
  assert.equal(whole.status, 0, `sample plus governed publisher is a legal tree:\n${whole.stderr}`)
  assert.match(whole.stdout, /2 ok \/ 0 failed/)
})

test('route B reverse proof: the same @Bean without the marker is red', (t) => {
  const root = fixture(t, {
    [GOVERNED_FILE]: governedPublisherFixture(''),
    [GOVERNED_INTERFACE]: governedInterfaceFixture,
    [REGISTRY_PATH]: `${REGISTRY_HEADER}tool-bean:YudaoMcpGovernedTools#mcpGovernedToolCallbacks`
      + `\ttool-bean\t${GOVERNED_FILE}\tgoverned\n`,
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `shape alone is not a grant:\n${stdout}${stderr}`)
  assert.match(stderr, /UNGOVERNED {2}\S*YudaoMcpGovernedTools\.java:\d+/)
  assert.match(stdout, /0 ok \/ 1 failed/)
})

// ── BL-26: the registry is the denominator ─────────────────────────────────────────────────────────
// ── 登记表就是分母 ──────────────────────────────────────────────────────────────────────────────────
//
// The gate now asserts `scanned == registry ∪ allowlist`, so the reverse proof is no longer "a Spring AI
// bean is always red" (that was BL-02). It is "a tool bean the registry does not name is red — and the
// same bean is green once the registry names it". A registry row with nothing under it is red too, so a
// deleted path cannot leave a stale declaration reading like coverage.
//
// 门禁现在断言 `扫描集合 == 登记表 ∪ 白名单`，故反证不再是「Spring AI bean 恒红」（那是 BL-02），而是
// 「登记表没点名的工具 bean ⇒ 红 —— 登记表点名之后，同一个 bean ⇒ 绿」。登记表里有行、底下没路径也红，
// 故删掉一条路径不会留下一句读起来像覆盖的过期声明。

/** `@Bean AiTool` — a runtime tool bean, the shape BL-26 counts per method. / 运行时工具 bean，BL-26 按方法计数。 */
const aiToolBeanFixture = (method = 'demoTool', name = 'DemoConfig') => `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.tool.AiTool;
import org.springframework.context.annotation.Bean;

public class ${name} {

    @Bean
    public AiTool ${method}() {
        return null;
    }
}
`

test('BL-26 reverse proof: a tool bean the registry does not name is red, and it is named', (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoConfig.java`]: aiToolBeanFixture(),
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `an unregistered tool bean must be red:\n${stdout}${stderr}`)
  assert.match(stderr, /UNREGISTERED\s+tool-bean\s+tool-bean:DemoConfig#demoTool\s+\S*DemoConfig\.java:\d+/)
  assert.match(stdout, /AI execution paths: 0 declared \/ 1 scanned/)
  assert.match(stdout, /— 1 unregistered, 0 stale/)
  assert.match(stdout, /0 ok \/ 1 failed/)
})

test('BL-26 forward proof: the same tool bean is green once the registry names it', (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoConfig.java`]: aiToolBeanFixture(),
    [REGISTRY_PATH]: `${REGISTRY_HEADER}tool-bean:DemoConfig#demoTool\ttool-bean\t${SERVER}/DemoConfig.java\tgoverned\n`,
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 0, `a registered tool bean is covered:\n${stdout}${stderr}`)
  assert.match(stdout, /AI execution paths: 1 declared \/ 1 scanned .* — 0 unregistered, 0 stale/)
  assert.match(stdout, /1 ok \/ 0 failed/)
})

test('BL-26: a registry row with no path under it is red — the denominator cannot shrink', (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoConfig.java`]: configFixture('demo', 'String'),
    [REGISTRY_PATH]: `${REGISTRY_HEADER}tool-bean:Ghost#gone\ttool-bean\t${SERVER}/Ghost.java\tgoverned\n`,
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `a stale row must be red:\n${stdout}${stderr}`)
  assert.match(stderr, /STALE\s+tool-bean\s+tool-bean:Ghost#gone/)
  assert.match(stdout, /— 0 unregistered, 1 stale/)
})

test('BL-26: a missing registry is red, not "nothing to declare"', (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoConfig.java`]: configFixture('demo', 'String'),
  })
  rmSync(join(root, 'conformance', 'ai-execution-paths.tsv'), { force: true })
  const { status, stderr } = run(root)
  assert.equal(status, 1, 'a missing denominator must not read as green')
  assert.match(stderr, /REGISTRY-MISSING {2}conformance\/ai-execution-paths\.tsv/)
})

// ── BL-26 review: the chat spine ──────────────────────────────────────────────────────────────────
// ── BL-26 复核：聊天主干 ────────────────────────────────────────────────────────────────────────────
//
// Four places hand execution to a model or to the engine without being a tool face or a bean. Each is
// a shape of its own, and each must be red while unregistered — otherwise the 2026-12-15 widening can
// be undone by deleting a shape and its row together, and the denominator shrinks quietly.
//
// 四处地方把执行交给模型或引擎，却不是工具面、也不是 bean。每条各是一个形状，未登记时必须红——否则
// 2026-12-15 的扩充可以被「删形状又删行」一起撤掉，分母就悄悄缩小了。
const chatSpineFixtures = [
  ['ChatCaller', `${SERVER}/ChatCaller.java`, `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;

public class ChatCaller {

    public void chat(ChatClient chatClient, List<Object> tools) {
        chatClient.prompt().tools(tools.toArray());
    }

    public void read(McpResult result) {
        result.tools();
    }
}
`],
  ['StreamCaller', `${SERVER}/StreamCaller.java`, `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

public class StreamCaller {

    public void assemble(Factory factory) {
        factory.buildTools();
    }
}
`],
  ['AdvisorCaller', `${SERVER}/AdvisorCaller.java`, `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

public class AdvisorCaller {

    public Object build(Rag rag) {
        return rag.buildAdvisor();
    }
}
`],
  ['DemoGovernor', `${SERVER}/DemoGovernor.java`, `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

public class DemoGovernor implements Ai1ToolGovernor {

    public void registerAll(java.util.List<Object> governed) {
    }
}
`],
]

test('BL-26 review: each chat-spine shape is a path, and an unregistered one is red', (t) => {
  for (const [cls, rel, body] of chatSpineFixtures) {
    const root = fixture(t, { [rel]: body })
    const { status, stdout, stderr } = run(root)
    assert.equal(status, 1, `${cls} must be red while unregistered:\n${stdout}${stderr}`)
    assert.match(stderr, new RegExp(`UNREGISTERED\\s+tool\\s+tool:${cls}\\s+`), `${cls} must be named`)
    assert.match(stdout, /AI execution paths: 0 declared \/ 1 scanned/)
  }
})

test('BL-26 review: the chat spine is green once the registry names it', (t) => {
  const [cls, rel, body] = chatSpineFixtures[0]
  const root = fixture(t, {
    [rel]: body,
    [REGISTRY_PATH]: `${REGISTRY_HEADER}tool:${cls}\ttool\t${rel}\tgoverned\n`,
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 0, `a registered chat-spine path is covered:\n${stdout}${stderr}`)
  assert.match(stdout, /AI execution paths: 1 declared \/ 1 scanned .* — 0 unregistered, 0 stale/)
})

// ── field drift and posture ───────────────────────────────────────────────────────────────────────
// ── 字段漂移与姿态 ──────────────────────────────────────────────────────────────────────────────────
//
// Set equality catches a missing row and an extra row; it never catches a row that names the right path
// and writes the wrong column. These four cases make each column fail on its own: a wrong `kind`, a
// wrong `carrier`, a `posture` outside the enum, and `partially-governed` for a class the boundary never
// declares. The forward case pins the other side — a `partially-governed` row the boundary does cite is
// green, so the check is a declaration test rather than a blanket refusal.
//
// 集合相等能抓缺行、多行，却抓不到「路径点对了、列写错了」的行。下面四条各让一列单独变红：写错 `kind`、
// 写错 `carrier`、`posture` 落在枚举外、以及给一个边界从未声明的类写 `partially-governed`。正向用例钉住
// 另一面 —— 边界确实引用的 `partially-governed` 行是绿的，故这是声明校验，不是一律拒绝。

const toolBeanRow = (kind, carrier, posture = 'governed') =>
  `${REGISTRY_HEADER}tool-bean:DemoConfig#demoTool\t${kind}\t${carrier}\t${posture}\n`

test('field drift: a row with the wrong kind is red', (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoConfig.java`]: aiToolBeanFixture(),
    [REGISTRY_PATH]: toolBeanRow('tool', `${SERVER}/DemoConfig.java`),
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `a wrong kind must be red:\n${stdout}${stderr}`)
  assert.match(stderr, /DRIFT\s+tool-bean:DemoConfig#demoTool\s+kind: registry=tool scanned=tool-bean/)
  assert.match(stdout, /— 0 unregistered, 0 stale, 1 drift, 0 posture/)
  assert.match(stdout, /0 ok \/ 1 failed/)
})

test('field drift: a row with the wrong carrier is red', (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoConfig.java`]: aiToolBeanFixture(),
    [REGISTRY_PATH]: toolBeanRow('tool-bean', `${SERVER}/Wrong.java`),
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `a wrong carrier must be red:\n${stdout}${stderr}`)
  assert.match(stderr,
    new RegExp(`DRIFT\\s+tool-bean:DemoConfig#demoTool\\s+carrier: registry=\\S*Wrong\\.java scanned=\\S*DemoConfig\\.java`))
  assert.match(stdout, /— 0 unregistered, 0 stale, 1 drift, 0 posture/)
})

test('posture outside the enum is red', (t) => {
  const root = fixture(t, {
    [`${SERVER}/DemoConfig.java`]: aiToolBeanFixture(),
    [REGISTRY_PATH]: toolBeanRow('tool-bean', `${SERVER}/DemoConfig.java`, 'mostly-governed'),
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `an invalid posture must be red:\n${stdout}${stderr}`)
  assert.match(stderr,
    /POSTURE-BAD\s+tool-bean:DemoConfig#demoTool\s+posture=mostly-governed is not one of seam \| governed \| partially-governed/)
  assert.match(stdout, /— 0 unregistered, 0 stale, 0 drift, 1 posture/)
})

test('partially-governed for a class the boundary never declares is red', (t) => {
  const root = fixture(t, {
    [`${SERVER}/GhostFactory.java`]: `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

public class GhostFactory implements AiTool {
}
`,
    [REGISTRY_PATH]: `${REGISTRY_HEADER}tool:GhostFactory\ttool\t${SERVER}/GhostFactory.java`
      + '\tpartially-governed\n',
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `an unbacked partial claim must be red:\n${stdout}${stderr}`)
  assert.match(stderr,
    /POSTURE-BAD\s+tool:GhostFactory\s+partially-governed but GhostFactory is cited by no partially-governed boundary path/)
  assert.match(stdout, /— 0 unregistered, 0 stale, 0 drift, 1 posture/)
})

test('partially-governed backed by the boundary is green', (t) => {
  const root = fixture(t, {
    // `GOVERNANCE_PATHS` cites `Ai1McpToolFactory.java` under the `ai1-mcp` entry, whose posture is
    // partially-governed — that citation is what makes this row valid.
    // `GOVERNANCE_PATHS` 的 `ai1-mcp` 条目姿态为 partially-governed 并引用了 `Ai1McpToolFactory.java`，
    // 正是这条引用让本行成立。
    [`${SERVER}/Ai1McpToolFactory.java`]: `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import java.util.List;

public class Ai1McpToolFactory {

    public List<Object> buildTools() {
        return null;
    }
}
`,
    [REGISTRY_PATH]: `${REGISTRY_HEADER}tool:Ai1McpToolFactory\ttool\t${SERVER}/Ai1McpToolFactory.java`
      + '\tpartially-governed\n',
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 0, `a backed partial claim is covered:\n${stdout}${stderr}`)
  assert.match(stdout, /— 0 unregistered, 0 stale, 0 drift, 0 posture/)
  assert.match(stdout, /1 ok \/ 0 failed/)
})

