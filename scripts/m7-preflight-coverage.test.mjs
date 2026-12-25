// SPDX-License-Identifier: Apache-2.0
//
// The pre-flight's own falsification for ⑤: the expectation must follow the coverage declaration, and
// the comparison must go red in both directions — one declared gap restored, one removed.
//
// Run with: node --test scripts/m7-preflight-coverage.test.mjs
//
// ⑤ 的自我证伪：期望必须跟着覆盖声明走，且比对两个方向都要红 —— 恢复一条声明说适用的缺口、少一条。
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import {
  DECLARATION,
  compareGaps,
  declaredCoverageFacts,
  expectedGapsFor,
  readCoverageExpectation
} from './m7-preflight-coverage.mjs'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')

// The declaration this deployment ships. Its facts are read, not typed: flipping one below is how the
// reverse case is built. / 本部署随仓发布的声明；事实是读出来的，反转用例就在下面翻其中一个。
const DECLARED = readCoverageExpectation()

test('the shipped declaration is read as the deployment facts it states', () => {
  assert.equal(DECLARED.facts.host, 'yudao')
  assert.equal(DECLARED.facts.hostOwnsBusinessWrite, true)
  assert.equal(DECLARED.facts.hostOwnAiPath, false)
})

test('the expectation for the shipped declaration is exactly the two gaps the card answers', () => {
  assert.deepEqual([...DECLARED.mustInclude].sort(), [
    'chain-tail-deletion',
    'host-write-not-in-same-transaction'
  ])
  // The third gap the old script demanded: declared away on 2026-10-27 by 63bbba70a1.
  // 旧脚本要的第三条：2026-10-27 由 63bbba70a1 被声明掉了。
  assert.ok(DECLARED.mustExclude.includes('host-ai-path-not-governed'))
  assert.equal(DECLARED.mustInclude.length, 2)
})

test('reverse: declaring the host AI path again restores the third gap', () => {
  const restored = expectedGapsFor({ ...DECLARED.facts, hostOwnAiPath: true })
  assert.ok(restored.mustInclude.includes('host-ai-path-not-governed'))
  assert.ok(!restored.mustExclude.includes('host-ai-path-not-governed'))
  assert.equal(restored.mustInclude.length, 3)
})

test('reverse: a standalone runtime declares both host gaps away', () => {
  const standalone = expectedGapsFor({
    host: 'none',
    hostOwnsBusinessWrite: false,
    hostOwnAiPath: false,
    nonDiscreteActionSurfacesExposed: false,
    sharedCacheAcrossDeployments: false,
    externalWriteTargetWithoutStatusQuery: false
  })
  assert.deepEqual(standalone.mustInclude, ['chain-tail-deletion'])
  assert.ok(standalone.mustExclude.includes('host-write-not-in-same-transaction'))
  assert.ok(standalone.mustExclude.includes('host-ai-path-not-governed'))
})

test('the card passes only when the declared gaps are all there and the declared-away ones are not', () => {
  const card = ['chain-tail-deletion', 'host-write-not-in-same-transaction']
  assert.deepEqual(compareGaps(card, DECLARED), { ok: true, missing: [], forbidden: [] })

  // Restoring one gap ⇒ the count changes and the check goes red.
  // 恢复一条缺口 ⇒ 数变化、检查变红。
  const withThird = [...card, 'host-ai-path-not-governed']
  const extra = compareGaps(withThird, DECLARED)
  assert.equal(extra.ok, false)
  assert.deepEqual(extra.forbidden, ['host-ai-path-not-governed'])

  // Dropping one ⇒ red, and the missing one is named.
  // 少一条 ⇒ 红，且点名缺的那条。
  const dropped = compareGaps(['chain-tail-deletion'], DECLARED)
  assert.equal(dropped.ok, false)
  assert.deepEqual(dropped.missing, ['host-write-not-in-same-transaction'])
})

test('policy- and data-driven gaps are neither required nor forbidden', () => {
  // Audit granularity comes from the policy store and row facts from the tables; the pre-flight reads
  // neither, so an extra one of those is not evidence the card is wrong.
  // 审计粒度来自策略表、行事实来自数据表；预检两样都不读，故多出一条这样的不是卡片错的证据。
  const card = [
    'chain-tail-deletion',
    'host-write-not-in-same-transaction',
    'audit-granularity-write-drops-conversation-rows',
    'chat-content-by-reference'
  ]
  assert.equal(compareGaps(card, DECLARED).ok, true)
})

test('the block reader takes the keys it names and keeps the runtime defaults for the rest', () => {
  const text = [
    'keelbase:',
    '  coverage:',
    '    host: "ruoyi"   # inline comment',
    '    host-owns-business-write: true',
    '  other:',
    '    host: yudao'
  ].join('\n')
  const facts = declaredCoverageFacts(text)
  assert.equal(facts.host, 'ruoyi')
  assert.equal(facts.hostOwnsBusinessWrite, true)
  assert.equal(facts.hostOwnAiPath, false)

  const absent = declaredCoverageFacts('keelbase:\n  assistant:\n    agent-id: 9001\n')
  assert.equal(absent.host, 'none')
  assert.equal(absent.hostOwnsBusinessWrite, false)
})

test('the declaration file the module reads is the one this repository ships', () => {
  const text = readFileSync(join(ROOT, DECLARATION), 'utf8')
  assert.match(text, /^\s*coverage:\s*$/m)
  assert.match(text, /^\s{4}host-own-ai-path:\s*(true|false)\s*$/m)
})
