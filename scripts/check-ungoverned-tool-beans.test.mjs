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
// ── English ─────────────────────────────────────────────────────────────────────
//
// Green on the real checkout (default and `--whole-build`), green on a tree with a plain `@Bean`, red on:
// a local class implementing `ToolCallbackProvider`, a transitive local interface, and upstream's
// `SyncMcpToolCallbackProvider` returned directly. `--whole-build` is also red when one of those joins
// the allow-listed upstream sample.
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
// Green：真检出（默认与 `--whole-build`）、只有普通 `@Bean` 的树。Red：本地类实现
// `ToolCallbackProvider`、可传递的本地接口、直接返回上游 `SyncMcpToolCallbackProvider`。
// `--whole-build` 在这些 bean 与白名单里的上游示例同时出现时也红。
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

/** 在临时根下铺 `相对路径 -> 内容`；用例结束即删。 / Lay files under a temporary root; removed after the case. */
function fixture(t, files) {
  const root = mkdtempSync(join(tmpdir(), 'ungoverned-tool-beans-'))
  t.after(() => rmSync(root, { recursive: true, force: true }))
  for (const [rel, body] of Object.entries(files)) {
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

test('the real checkout is green, default and whole-build', () => {
  const def = run(ROOT)
  assert.equal(def.status, 0, `the real tree must be green:\n${def.stderr}`)
  assert.match(def.stdout, /no bean in our own sources hands tools to Spring AI/)
  assert.match(def.stdout, /1 ok \/ 0 failed/)

  const whole = run(ROOT, ['--whole-build'])
  assert.equal(whole.status, 0, `the stated fact must hold:\n${whole.stderr}`)
  assert.match(whole.stdout, /2 tool @Bean\(s\)/)
  assert.match(whole.stdout, /ALLOWED .*AiAutoConfiguration\.java:\d+ +toolCallbacks\(\)/)
  assert.match(whole.stdout, /ALLOWED .*YudaoMcpGovernedTools\.java:\d+ +mcpGovernedToolCallbacks\(\)/)
  assert.match(whole.stdout, /2 ok \/ 0 failed/)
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
  assert.match(stdout, /0 ok \/ 1 failed/)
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
  })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `shape alone is not a grant:\n${stdout}${stderr}`)
  assert.match(stderr, /UNGOVERNED {2}\S*YudaoMcpGovernedTools\.java:\d+/)
  assert.match(stdout, /0 ok \/ 1 failed/)
})
