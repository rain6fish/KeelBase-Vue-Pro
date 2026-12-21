// SPDX-License-Identifier: Apache-2.0
//
// YD-19 ④: every read face names a person the same way. A named row shows the display name and nothing
// else in the primary cell; an unnamed id says "name not recorded"; an id only ever rides on its own
// muted technical line; and a CSV export carries no person's internal id. The reverse proof is built in:
// drop the display-name substitution and the named row falls to "name not recorded" — red here.
//
// YD-19 ④：各读面名字格统一。有名行主格只显示显示名；无名 id 明写「姓名未记录」；内部 id 只走它自己
// 那条次级技术行；CSV 导出不带任何人的内部 id。反向夹具内置：撤掉显示名替换，有名行就会落到
// 「姓名未记录」—— 本门禁即红。
//
//     node --test scripts/read-face-names.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'

const ROOT = process.env.KEELBASE_REPO_ROOT || join(dirname(fileURLToPath(import.meta.url)), '..')
const read = (p) => readFileSync(join(ROOT, p), 'utf8')
const load = (p) => import(pathToFileURL(join(ROOT, p)).href)

const six = await load('keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs')
const query = await load('keelbase-ui/host-overlay/src/keelbase/auditQuery.mjs')
const approverJoin = await load('keelbase-ui/host-overlay/src/keelbase/approverJoin.mjs')

/** 最小词表：只钉名字格与导出，别的答案回一个无泄漏的占位词。 / Minimal words: pin the name cell and the export only. */
const WORDS = {
  'keelbase.sixQ.account': 'account',
  'keelbase.sixQ.whoUnrecorded': 'not recorded — this row names no caller',
  'keelbase.sixQ.whoUnnamed': 'name not recorded',
}
const t = (key) => WORDS[key] ?? 'answer'
const te = () => false
const mask = (text) => text

/** 两处散文句的词条，直接从补丁里读，不在测试里另造一份。 / The two prose faces' words, read from the patch, not re-invented here. */
const patchCopy = (key) =>
  [...read('keelbase-ui/host-patches/0002-governance-ui.patch').matchAll(new RegExp(`\\b${key}: ['"]([^'"]*)['"]`, 'g'))]
    .map((match) => match[1])
const wordsAt = (index, keys) => Object.fromEntries(keys.map((key) => [key, patchCopy(key)[index]]))
const tIn = (words) => (key, params = {}) =>
  (words[key.split('.').pop()] ?? key).replace(/\{(\w+)\}/g, (_, name) => String(params[name] ?? `{${name}}`))

test('the trace approver line names the person with no id in the primary prose', () => {
  // Reverse fixture: while the named copy still appends " · #id" and the unnamed copy still says "User #id",
  // the assertions below are red. This gate exists to catch exactly that.
  // 反向夹具：名字词条仍挂着「· #id」、无名词条仍写「用户 #id」时，下面几条断言即红。这门禁为捉它而设。
  const keys = ['approverLabel', 'declinerLabel', 'approverLine', 'approverNamed', 'approverIdOnly']
  assert.deepEqual(patchCopy('approverNamed'), ['{name}', '{name}'], 'the approver copy still appends the internal id')
  assert.deepEqual(patchCopy('approverIdOnly'), ['name not recorded', '姓名未记录'], 'an unnamed approver no longer says "name not recorded"')
  assert.deepEqual(patchCopy('initiatorNamed'), ['{name}', '{name}'], 'the initiator copy still appends the internal id')
  assert.deepEqual(patchCopy('initiatorIdOnly'), ['name not recorded', '姓名未记录'], 'an unnamed initiator no longer says "name not recorded"')

  const step = { type: 'confirmation', outcome: 'approve', time: '2026-12-21T00:00:00Z', toolName: 'x', detail: 'y' }
  const levels = [wordsAt(0, keys), wordsAt(1, keys)]
  for (const [index, words] of levels.entries()) {
    const t = tIn(words)
    const named = approverJoin.approverText(step, { kind: 'read', id: '7', name: 'KeelBase' }, { mask, t })
    assert.equal(
      named,
      words.approverLine.replace('{label}', words.approverLabel).replace('{who}', 'KeelBase'),
      `level ${index + 1}: the approver line no longer leads with the display name alone`,
    )
    assert.doesNotMatch(named, /#7/, `level ${index + 1}: the internal id is back inside the approver prose`)
    const unnamed = approverJoin.approverText(step, { kind: 'read', id: '7', name: '7' }, { mask, t })
    const expected = words.approverLine
      .replace('{label}', words.approverLabel)
      .replace('{who}', words.approverIdOnly)
    assert.equal(
      unnamed,
      expected,
      `level ${index + 1}: the unnamed approver line no longer says "name not recorded"`,
    )
  }
})

test('the trace approver and the pending initiator draw the id on a muted secondary line', () => {
  const trace = read('keelbase-ui/host-overlay/src/views/keelbase/governance/ConversationTracePage.vue')
  assert.match(
    trace,
    /class="step-approver muted"[^>]*>#\{\{ approverId\(s\) \}\}/,
    'the trace no longer keeps the approver id on a muted secondary line',
  )
  const action = read('keelbase-ui/host-overlay/src/views/keelbase/governance/ActionCenterPage.vue')
  assert.match(
    action,
    /class="muted">#\{\{ approvalInitiators\[c\.token\] \}\}/,
    'the pending card no longer keeps the initiator id on a muted secondary line',
  )
})

test('a named row prints the display name alone, and the internal id is a separate account value', () => {
  // Removing the display-name substitution — e.g. always returning "name not recorded" — turns the first
  // assertion red. That is this gate's reverse fixture.
  // 撤掉显示名替换（例如永远回「姓名未记录」）会让第一条断言变红 —— 这就是本门禁的反向夹具。
  const named = six.whoLine({ callerName: 'KeelBase', callerId: '7', t })
  assert.equal(named.text, 'KeelBase', 'the display name is no longer the primary text')
  assert.equal(named.account, '7', 'the internal id is no longer kept as its own secondary value')
  assert.doesNotMatch(named.text, /#|7/, 'the internal id is back inside the primary text')
})

test('an unnamed id says "name not recorded" and keeps the id only as the account', () => {
  const unnamed = six.whoLine({ callerName: '', callerId: '7', t })
  assert.equal(unnamed.text, WORDS['keelbase.sixQ.whoUnnamed'])
  assert.equal(unnamed.account, '7')
  assert.doesNotMatch(unnamed.text, /#7|（/, 'the unnamed cell prints the id as if it were the name')
})

test('a row with no caller says so and carries no account', () => {
  const none = six.whoLine({ callerName: '', callerId: '', t })
  assert.equal(none.text, WORDS['keelbase.sixQ.whoUnrecorded'])
  assert.equal(none.account, '')
})

test('the export composition drops the account, and the CSV carries no person id', () => {
  const answers = six.composeSix({
    row: { userId: '7' },
    callerName: 'KeelBase',
    callerId: '7',
    showAccount: false,
    effect: null,
    proposal: null,
    recorded: null,
    hostNowName: '',
    proposalName: '',
    approverName: '',
    approverRowId: null,
    recordState: '',
    mask,
    resultWord: 'Executed',
    resultMeaning: '',
    toolKind: '',
    t,
    te,
  })
  const who = answers.find((a) => a.key === 'who')
  assert.equal(who.text, 'KeelBase', 'the exported who cell still prints the account')
  assert.equal(who.account, '', 'the exported who cell still carries the account value')
  const text = query.csvText([{ answers }], ['Who', 'When', 'Object', 'Change', 'Confirmation', 'Result'])
  assert.doesNotMatch(text, /#7/, `the CSV carries the person's internal id:\n${text}`)
})

test('the audit chain composes the export answer without the account, and the screen keeps it secondary', () => {
  const chain = read('keelbase-ui/host-overlay/src/views/keelbase/governance/AuditChainPage.vue')
  assert.match(chain, /v-if="a\.account"/, 'the screen no longer draws the account on its own line')
  assert.match(chain, /class="muted">#\{\{ a\.account \}\}/, 'the account is no longer a muted technical line')
  const exportCalls = chain.match(/sixOf\(row, true\)/g) ?? []
  assert.ok(exportCalls.length >= 2, `both CSV exports must ask for the export shape (found ${exportCalls.length})`)
})

test('every read-face name column keeps the id only on a muted secondary line', () => {
  const pages = {
    chain: ['keelbase-ui/host-overlay/src/views/keelbase/governance/AuditChainPage.vue', /class="muted">#\{\{ row\.userId \}\}/],
    operation: ['keelbase-ui/host-overlay/src/views/keelbase/governance/OperationAuditPage.vue', /class="muted">#\{\{ row\.userId \}\}/],
    boundary: ['keelbase-ui/host-overlay/src/views/keelbase/governance/BoundaryPage.vue', /class="muted">#\{\{ row\.userId \}\}/],
    actionCentre: ['keelbase-ui/host-overlay/src/views/keelbase/governance/ActionCenterPage.vue', /class="muted">#\{\{ (?:callerOf\(row\)|r\.userId) \}\}/],
    tools: ['keelbase-ui/host-overlay/src/views/keelbase/governance/ToolsPage.vue', /class="muted">#\{\{ row\.userId \}\}/],
  }
  for (const [where, [path, muted]] of Object.entries(pages)) {
    const source = read(path)
    assert.match(source, muted, `${where}: the id is no longer a muted secondary line`)
    assert.match(source, /t\('keelbase\.audit\.userUnnamed'\)/, `${where}: an unnamed id no longer says "name not recorded"`)
    assert.match(source, /t\('keelbase\.audit\.userUnrecorded'\)/, `${where}: a row with nobody no longer says "not recorded"`)
  }
})

test('the host business log keeps the id out of the name cell', () => {
  const action = read('keelbase-ui/host-overlay/src/views/keelbase/governance/ActionCenterPage.vue')
  assert.match(action, /row\.userName \|\| callerName\(String\(id\)\)/, 'the host log no longer prefers the host name, then the directory')
  assert.doesNotMatch(
    action,
    /`\$\{name\}（\$\{t\('keelbase\.sixQ\.account'\)\} #\$\{id\}）`/,
    'the host business log prints the account inside the name cell again',
  )
})

test('the display-name substitution is still the first branch on every read face', () => {
  // This is the same reverse proof in source form: a page that stopped consulting the resolved name
  // would no longer match.
  // 同一反向证明的源码形态：不再查名录配名的页面会匹配不上。
  const chain = read('keelbase-ui/host-overlay/src/views/keelbase/governance/AuditChainPage.vue')
  assert.match(chain, /return resolvedName\(id\) \|\| t\('keelbase\.audit\.userUnnamed'\)/, 'the audit chain stopped preferring the resolved name')
  const tools = read('keelbase-ui/host-overlay/src/views/keelbase/governance/ToolsPage.vue')
  assert.match(tools, /names\.value\[String\(id\)\] \?\? t\('keelbase\.audit\.userUnnamed'\)/, 'the tool-effects page stopped preferring the resolved name')
  const operation = read('keelbase-ui/host-overlay/src/views/keelbase/governance/OperationAuditPage.vue')
  assert.match(operation, /names\.value\[String\(row\.userId\)\] \|\| t\('keelbase\.audit\.userUnnamed'\)/, 'the operation audit stopped preferring the resolved name')
})
