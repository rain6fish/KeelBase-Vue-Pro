// SPDX-License-Identifier: Apache-2.0
//
// 治理覆盖门的**看门测试**：`scripts/check-governance-coverage.mjs` 的 `walk()` 读不到某个目录时，必须点名
// 那条路径并判红，而不是当成「这里没有文件」跳过。
//
//     node --test scripts/governance-coverage.test.mjs
//
// 每组用例都在临时目录里铺一棵最小合法树，再用 `KEELBASE_ROOT` 指向它跑**那个脚本本身**。最小合法树是
// 一条 `exempt` 行 + 一个 `server` 模块的 service：它不依赖任何切面，故「读不到目录」这个缺陷在它上面
// **会读成绿**——正是要证的反面。红的两组只改一个变量：切面树（`walk(KEELBASE)`）不存在 / 不是目录。
//
// 为什么这个缺陷值得单独拦：`walk()` 吞掉读目录失败后，被数到的 service 集合会**缩小**，账本里属于那里的
// 行反过来被判「不在部署范围」——红在一个错的地方；若那几行恰好是 `exempt` / `tool-only`，整道门就是绿的，
// 而事实上它少读了一整棵源码树。2026-11-07 的 G1 把同样的形状收在姊妹门里，这里是按那份观察补上的另一半。
//
// ── English ─────────────────────────────────────────────────────────────────────
//
// The keeper test for the governance-coverage gate: when `walk()` in
// `scripts/check-governance-coverage.mjs` cannot read a directory, it must name that path and go red instead of
// being skipped as "no files here".
//
//     node --test scripts/governance-coverage.test.mjs
//
// Every case lays out a minimal legal tree in a temporary directory and runs **that script itself** against it
// through `KEELBASE_ROOT`. The minimal tree is one `exempt` row plus one `server` service: it needs no aspect, so
// the defect under test reads **green** on it — which is exactly the counter-case. The two red groups change one
// variable only: the advice tree (`walk(KEELBASE)`) is missing / is not a directory.
//
// Why this defect deserves its own test: once `walk()` swallows a read failure, the counted service set **shrinks**,
// and the ledger rows it held read as "outside the deployed scope" — red at the wrong place; and if those rows are
// `exempt` / `tool-only`, the gate is simply green while it read one whole source tree less. The 2026-11-07 G1 work
// closed this shape in the sibling gate; this closes the half its report recorded as a separate item.
import test from 'node:test'
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { tmpdir } from 'node:os'

const HERE = dirname(fileURLToPath(import.meta.url))
const SCRIPT = join(HERE, 'check-governance-coverage.mjs')
const ROOT = join(HERE, '..')

// 与脚本里的常量同一种写法（正斜杠）：消息里打印的就是拼出来的绝对路径，断言按字符串对得上。
// The same form as the script's constants (forward slashes): the message prints the joined absolute path, so the
// assertions match by string.
const SERVER_SOURCES = 'yudao-server/src/main/java'
const ADVICE = 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase'
const SERVICE = 'cn.iocoder.yudao.server.demo.service.DemoService'
const under = (root, rel) => join(root, ...rel.split('/'))

const SERVICE_FIXTURE = `// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.demo.service;

public class DemoService {
}
`

// 八列、`exempt`、复核日期在很久以后 —— 它不依赖切面，故切面树读不到时它照样能是一条合规的行。
// Eight columns, `exempt`, a recheck date far out — it needs no aspect, so it stays a legal row even when the
// advice tree cannot be read.
const LEDGER_ROW = ['server', 'Demo', SERVICE, 'exempt', '-', 'not governed', 'rain', '2099-12-31'].join('\t')

/**
 * 铺一棵最小合法树。`advice` 决定切面树的形态：`empty`（存在的空目录）/ `missing`（根本不存在）/ `file`
 * （同名的是个普通文件 —— 读目录会 ENOTDIR）。返回临时根，用例结束即删。
 *
 * Lay out a minimal legal tree. `advice` decides the advice tree's shape: `empty` (present, no files) / `missing`
 * (absent) / `file` (a regular file sits at that path — reading it as a directory is ENOTDIR). Returns the
 * temporary root, removed after the case.
 */
function fixture(t, { advice = 'empty' } = {}) {
  const root = mkdtempSync(join(tmpdir(), 'governance-coverage-'))
  t.after(() => rmSync(root, { recursive: true, force: true }))
  const write = (rel, body) => {
    const path = under(root, rel)
    mkdirSync(dirname(path), { recursive: true })
    writeFileSync(path, body)
  }
  write('yudao-server/pom.xml', '<project></project>\n')
  write(`${SERVER_SOURCES}/cn/iocoder/yudao/server/demo/service/DemoService.java`, SERVICE_FIXTURE)
  write('conformance/governance-coverage.tsv', `${LEDGER_ROW}\n`)
  if (advice === 'empty') mkdirSync(under(root, ADVICE), { recursive: true })
  if (advice === 'file') write(ADVICE, 'not a directory\n')
  return root
}

/** 跑那个脚本本身，返回真实退出码与两个流。 / Run the script itself; return its real exit code and both streams. */
function run(root, args = []) {
  const result = spawnSync(process.execPath, [SCRIPT, ...args], {
    encoding: 'utf8',
    env: { ...process.env, KEELBASE_ROOT: root },
  })
  return { status: result.status, stdout: result.stdout ?? '', stderr: result.stderr ?? '' }
}

test('the real repository: the reading is green and non-empty', () => {
  for (const args of [[], ['--require-full']]) {
    const { status, stdout, stderr } = run(ROOT, args)
    // 空的集合会让退出码 0 空着成立 —— 先证明真的数到了东西。 / An empty set would make exit 0 vacuous — prove something was counted.
    const total = Number(/合计 (\d+) 个 service/.exec(stdout)?.[1])
    assert.ok(total > 0, `the reading must be a number, not a shrug (${args.join(' ')}): ${stdout}${stderr}`)
    assert.equal(status, 0, `the real tree must be green (${args.join(' ')}):\n${stderr}`)
    assert.match(stdout, /账本与源码一致/, 'the green line must still be printed')
  }
})

test('a minimal legal tree stays green — the tightening only catches read failures', (t) => {
  const { status, stdout, stderr } = run(fixture(t, { advice: 'empty' }))
  assert.equal(status, 0, `one exempt row and one service are a legal tree:\n${stdout}${stderr}`)
  assert.match(stdout, /合计 1 个 service · seam 0 · tool-only 0 · gap 0 · exempt 1/, 'the counts must still be printed as before')
  assert.match(stdout, /账本与源码一致/, 'the green line must still be printed')
})

test('a missing advice tree is red and names the path', (t) => {
  const root = fixture(t, { advice: 'missing' })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `a directory that cannot be read is not a pass:\n${stdout}${stderr}`)
  assert.match(stderr, /不是「这里没有文件」|not "no files here"/, 'the message must say this is a read failure')
  assert.ok(stderr.includes(under(root, ADVICE)), `the message must name the unreadable path:\n${stderr}`)
  assert.match(stderr, /ENOENT/, 'the message must carry the failure code')
  assert.doesNotMatch(stdout, /账本与源码一致/, 'the green line must not be printed')
})

test('a regular file where a directory is expected is red and names the path', (t) => {
  const root = fixture(t, { advice: 'file' })
  const { status, stdout, stderr } = run(root)
  assert.equal(status, 1, `reading a file as a directory is not a pass:\n${stdout}${stderr}`)
  assert.ok(stderr.includes(under(root, ADVICE)), `the message must name the unreadable path:\n${stderr}`)
  assert.match(stderr, /ENOTDIR/, 'the message must carry the failure code')
  assert.doesNotMatch(stdout, /账本与源码一致/, 'the green line must not be printed')
})
