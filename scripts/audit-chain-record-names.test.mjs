// SPDX-License-Identifier: Apache-2.0
//
// BL-144 (2026-12-27): an audit row opened **before** the ledger and the confirmation queue arrive used
// to stay nameless for good. The rows render first; those two windows land 0.4–0.6 s later; `onExpand`
// composed the record reference only at the moment of the click, so an early expand found none, sent no
// `record-names` request, and nothing ever ran it again. Measured on the real stack on 2026-12-26: expand
// at +37 ms ⇒ zero requests, still unnamed at +3 s (`handoff/bl79-timing-20261226.md` §4.2).
//
// The fix keeps the open rows beside the name cache and replays them once the windows land. This test
// drives that ordering directly — windows absent at open, present at replay — and pins the count at
// exactly one request, including a second replay and a double open. Run with:
//
//     node --test scripts/audit-chain-record-names.test.mjs
//     KEELBASE_ROOT=<checkout with the replay removed> node --test scripts/audit-chain-record-names.test.mjs
//
// 审计行在台账与确认队列到达**之前**被摊开时，原本会永远缺记录名。行先渲染，那两窗晚 0.4–0.6 秒才到；
// `onExpand` 只在点击那一刻组合引用，早展开时一个都取不到，于是不发 `record-names` 请求，也没有任何东西
// 再跑它一次。2026-12-26 真栈实测：+37 ms 展开 ⇒ 0 次请求，+3 秒仍无名（`handoff/bl79-timing-20261226.md`
// §4.2）。
//
// 修法把已展开的行与名字缓存放在一起，两窗落地后重放一次。本用例直接驱动那个顺序 —— 摊开时两窗不在、
// 重放时已在 —— 并把请求数钉死在恰好 1 次（含第二次重放与同一行的重复摊开）。运行：
//
//     node --test scripts/audit-chain-record-names.test.mjs
//     KEELBASE_ROOT=<撤掉重取的检出> node --test scripts/audit-chain-record-names.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'

const ROOT = process.env.KEELBASE_ROOT || join(dirname(fileURLToPath(import.meta.url)), '..')
const MODULE = 'keelbase-ui/host-overlay/src/keelbase/recordNameLookup.mjs'
const PAGE = 'keelbase-ui/host-overlay/src/views/keelbase/governance/AuditChainPage.vue'

const { createRecordNameLookup } = await import(pathToFileURL(join(ROOT, MODULE)).href)

/** A lookup plus the list of references the host was actually asked about. */
function buildLookup() {
  const asked = []
  const lookup = createRecordNameLookup({
    resolveName: async (type, id) => {
      asked.push(`${type ?? ''}#${id}`)
      return '修****'
    },
  })
  return { lookup, asked }
}

const row = { id: 7 }

test('an early expand asks nothing, and the replay asks exactly once', async () => {
  const { lookup, asked } = buildLookup()
  // The two windows: `effect` is the ledger row, `proposal` the confirmation record. Both absent at the
  // moment the reader opens the row.
  // 两窗：`effect` 是台账行，`proposal` 是确认记录。读者摊开那一刻两样都还没有。
  const windows = { effect: null, proposal: null }
  const refOf = () =>
    windows.effect
      ? { resultType: 'crm_customer', resultId: windows.effect.id }
      : windows.proposal
        ? { resultType: windows.proposal.resultType, resultId: windows.proposal.resultId }
        : null

  lookup.sync([row.id])
  await lookup.resolveRow(row, refOf) // +37 ms: the expand
  assert.deepEqual(asked, [], 'an expand before the windows must not invent a reference')

  // +0.5 s: the ledger lands; the page replays the open row.
  // +0.5 秒：台账到了，页面重放这行摊开的行。
  windows.effect = { id: 3 }
  await lookup.replay({ rowOf: (id) => (id === row.id ? row : undefined), refOf })
  assert.deepEqual(asked, ['crm_customer#3'], 'the replay must ask exactly once')
  assert.equal(lookup.nameOf('crm_customer', 3), '修****')

  // A second replay (another window landing, or a refresh) costs no request.
  // 第二次重放（另一窗落地或刷新）不再发请求。
  await lookup.replay({ rowOf: (id) => (id === row.id ? row : undefined), refOf })
  assert.deepEqual(asked, ['crm_customer#3'], 'the answer is cached — a second replay must not re-ask')
})

test('a held call is picked up when the confirmation queue is the one that lands', async () => {
  const { lookup, asked } = buildLookup()
  const windows = { proposal: null }
  const refOf = () =>
    windows.proposal ? { resultType: windows.proposal.resultType, resultId: windows.proposal.resultId } : null

  lookup.sync([row.id])
  await lookup.resolveRow(row, refOf)
  assert.deepEqual(asked, [])

  windows.proposal = { resultType: 'crm_customer', resultId: 9 }
  await lookup.replay({ rowOf: () => row, refOf })
  assert.deepEqual(asked, ['crm_customer#9'])
})

test('two opens racing one lookup still cost one request', async () => {
  const { lookup, asked } = buildLookup()
  const ref = { resultType: 'crm_customer', resultId: 3 }
  lookup.sync([row.id])
  await Promise.all([lookup.resolveRow(row, () => ref), lookup.resolveRow(row, () => ref)])
  assert.deepEqual(asked, ['crm_customer#3'], 'the in-flight map must collapse two asks into one')
})

test('a collapsed row is not replayed', async () => {
  const { lookup, asked } = buildLookup()
  lookup.sync([row.id])
  lookup.sync([]) // the reader collapsed it
  await lookup.resolveRow(row, () => null)
  await lookup.replay({ rowOf: () => row, refOf: () => ({ resultType: 'crm_customer', resultId: 3 }) })
  assert.deepEqual(asked, [], 'a row the reader closed must not cost a request')
})

test('a batch answer merged elsewhere blocks a later replay from re-asking', async () => {
  const { lookup, asked } = buildLookup()
  lookup.merge({ 'crm_customer#3': '修****' })
  lookup.sync([row.id])
  await lookup.resolveRow(row, () => ({ resultType: 'crm_customer', resultId: 3 }))
  await lookup.replay({ rowOf: () => row, refOf: () => ({ resultType: 'crm_customer', resultId: 3 }) })
  assert.deepEqual(asked, [])
})

// ── Wiring: the page must actually replay, and only after both windows are in hand ─────────────────
// ── 接线：页面真的重放，且在两窗都到手之后 ─────────────────────────────────────────────────────────

test('the page replays open rows once the ledger and the confirmation queue land', () => {
  const page = readFileSync(join(ROOT, PAGE), 'utf8')
  assert.match(
    page,
    /proposals\.value = held\.items[\s\S]{0,600}?void retryOpenRecordNames\(\)/,
    'loadRows no longer replays the open rows after the two windows arrive — BL-144 returns',
  )
  assert.match(
    page,
    /async function retryOpenRecordNames\(\) \{\s*await recordNameLookup\.replay\(/,
    'there is no replay of the open rows',
  )
  assert.match(
    page,
    /@expand-change="\(row: AuditRow, expandedRows: AuditRow\[\]\) => onExpandChange\(row, expandedRows\)"/,
    'the expand event no longer hands the table\'s own open-row list to the page',
  )
  assert.match(
    page,
    /recordNameLookup\.sync\(expandedRows\.map\(\(open\) => open\.id\)\)/,
    'the page does not keep the lookup in step with what is open',
  )
})
