// SPDX-License-Identifier: Apache-2.0
//
// The `YD-42` criterion, pinned to **real operations**: one auto-allowed write, one that needs
// confirmation, one that was refused — each answered along the six questions, 18 cells in all; a pass is
// ≥15 cells with at least 5 in every operation. Plus one **reverse proof**: an answer set that hands an
// internal tool name, a table name or an execution id to the reader scores **zero** for that operation —
// that is the nail in "having the page is not the point".
//
// `YD-42` 的判据，钉在**真实操作**上：一次自动放行的写 · 一次需确认的写 · 一次被拒的写，各按六问答一遍，
// 共 18 格；通过 = ≥15 格，且每一次至少 5 格。另有一条**反向可证**：一份会把内部工具名 / 表名 / 执行线程 id
// 透给读者的答案，那一次记 **0 格** —— 这一条不是补充说明，它是「不是有个页面就算」那颗钉子。
//
//     node --test scripts/yd42-six-questions.test.mjs
//     KEELBASE_REPO_ROOT=D:/Rain6fish/KeelBase-Vue-Pro node --test scripts/yd42-six-questions.test.mjs   # 改前的树：红
//
// 三条操作是 2026-10-28 在真栈上跑出来的（宿主 48086，`admin` 一次改客户走自动放行、一次走本人确认、
// 一次由本人拒绝），下面**行与台账的取值都是那次运行的原样**（`ai_audit_logs` 3454 / 3459 / 3464，
// `side_effects` 438 / 439）。**没有从代码里读过任何东西**：这正是判据要的「不得查代码或表结构」。
//
//     node --test scripts/yd42-six-questions.test.mjs
//     KEELBASE_REPO_ROOT=D:/Rain6fish/KeelBase-Vue-Pro node --test scripts/yd42-six-questions.test.mjs   # the tree before the change: red
//
// The three operations were run against a real stack on 2026-10-28 (host 48086: one customer update
// auto-allowed, one confirmed by the caller, one the caller declined). The rows and ledger values below
// are **exactly what that run wrote** (`ai_audit_logs` 3454 / 3459 / 3464, `side_effects` 438 / 439).
// **Nothing here was read out of the code**: that is precisely the criterion's "no peeking at code or at
// the table structure".
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'

const ROOT = process.env.KEELBASE_REPO_ROOT || join(dirname(fileURLToPath(import.meta.url)), '..')
const MODULE = join(ROOT, 'keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs')
const PAGE = 'keelbase-ui/host-overlay/src/views/keelbase/governance/AuditChainPage.vue'
const LABELS = 'keelbase-ui/host-overlay/src/keelbase/labels.ts'

const six = await import(pathToFileURL(MODULE).href)

/**
 * The English messages, verbatim from `0002-governance-ui.patch`. The test does not parse that patch: both
 * sides carry their own copy, so editing one shows up as a changed reading instead of following silently.
 *
 * 英文词条，与 `0002-governance-ui.patch` 里那一份逐字相同。测试**不**去解析那份 patch：两处各写一遍，
 * 谁改了另一处，这里的读数就会变，而不会悄悄跟着走。
 */
const MESSAGES = {
  'keelbase.sixQ.title': 'The six questions',
  'keelbase.sixQ.who': 'Who',
  'keelbase.sixQ.when': 'When (with the zone)',
  'keelbase.sixQ.object': 'Which business object',
  'keelbase.sixQ.change': 'What it became (before → after)',
  'keelbase.sixQ.confirmation': 'Who confirmed',
  'keelbase.sixQ.result': 'What came of it',
  'keelbase.sixQ.account': 'account',
  'keelbase.sixQ.someone': 'Someone',
  'keelbase.sixQ.whoUnrecorded': 'not recorded — this row names no caller',
  'keelbase.sixQ.whoUnnamed': 'name not recorded',
  'keelbase.sixQ.confirmNotNeeded': 'No confirmation needed — this tool is set to run on its own',
  'keelbase.sixQ.confirmSelf': 'confirmed it themselves (in-band; client not recorded)',
  'keelbase.sixQ.confirmWaiting': 'has not answered yet — the write is still waiting',
  'keelbase.sixQ.confirmDeclined': 'refused it (in-band; client not recorded)',
  'keelbase.sixQ.confirmApprovalUnrecorded': 'a second person approved it — this row does not record who',
  'keelbase.sixQ.confirmSecondPerson': 'approved it — a second person, not the operator',
  'keelbase.sixQ.confirmSourceRow': 'taken from approval record #{n} of the same operation',
  'keelbase.sixQ.confirmDecisionApproved':
    'approved this write (this row is the decision itself; the approver is the person under Who)',
  'keelbase.sixQ.confirmBlocked': 'no one can — this tool is held at a blocking risk level',
  'keelbase.sixQ.confirmBasis': 'Basis: ',
  'keelbase.sixQ.basisRiskLevel': 'risk level',
  'keelbase.sixQ.basisStrategy': 'strategy',
  'keelbase.sixQ.basisApproverRole': "approver's role",
  'keelbase.sixQ.basisPolicy': 'policy revision',
  'keelbase.sixQ.basisUnrecorded': 'not recorded',
  'keelbase.sixQ.strategyAuto': 'the auto-allow tier',
  'keelbase.sixQ.strategyConfirm': 'the operator-confirms tier',
  'keelbase.sixQ.strategyApproval': 'the second-person tier',
  'keelbase.sixQ.strategyBlock': 'the blocking tier',
  'keelbase.sixQ.objectUnrecorded': 'not recorded — this call wrote no record',
  'keelbase.sixQ.objectOutsideWindow':
    'not read here — this row is older than the ledger window this page holds, so this is not proof no record was written',
  'keelbase.sixQ.objectUnnamed': 'a business object this console has no name for',
  'keelbase.sixQ.changeOutsideWindow':
    'not read here — this row is older than the ledger window this page holds, so what changed was not shown',
  'keelbase.sixQ.confirming': 'Checking the records…',
  'keelbase.sixQ.changeNone': 'nothing was changed — no write happened',
  'keelbase.sixQ.changeBlocked': 'A risk policy stopped it, so no write happened and there is no changed field.',
  'keelbase.sixQ.changeAbsorbed':
    'No new write for this execution — no ledger row of its own (a repeated call may have been reused by idempotency)',
  'keelbase.sixQ.changeNoBefore': 'no before was recorded, and this write itself recorded no field values',
  'keelbase.sixQ.changeBefore': 'Before',
  'keelbase.sixQ.changeAfter': 'After',
  'keelbase.sixQ.changeAfterUnrecorded': 'values the runtime did not record are not filled in here',
  'keelbase.sixQ.hostNow': "the host's record as it stands now, not the snapshot taken at the write",
  'keelbase.sixQ.fieldName': 'Customer name',
  'keelbase.sixQ.fieldLevel': 'Level',
  'keelbase.sixQ.fieldSource': 'Source',
  'keelbase.sixQ.fieldDealStatus': 'Deal closed',
  'keelbase.sixQ.fieldFollowUpStatus': 'Followed up',
  'keelbase.sixQ.fieldNote': 'Note',
  'keelbase.sixQ.fieldUnread': 'Unread',
  'keelbase.record.crm_customer': 'Customer',
  'keelbase.record.follow_up': 'Sample follow-up',
  'keelbase.record.pm_project': 'Project',
  'keelbase.tool.create_crm_customer': 'Create a customer',
  'keelbase.tool.escalate_customer': 'Escalate a customer',
}

const t = (key, params) => {
  const message = MESSAGES[key] ?? key
  return params ? message.replace(/\{(\w+)\}/g, (_, name) => String(params[name] ?? `{${name}}`)) : message
}
const te = (key) => Object.hasOwn(MESSAGES, key)
const mask = (text) => `${[...String(text)].slice(0, 1).join('')}****`

/**
 * The three operations, exactly as they were written. `effect` is the ledger row each one matches (the
 * runtime's own rule: same tool, within five seconds, and exactly one candidate).
 *
 * 三条操作，按它们**实际写下的样子**。第四条 `for` 指的是这一行在台账里配到的那条副作用（运行时的配对
 * 规则：同一工具、五秒之内、且恰好一个候选）。
 */
const OPERATIONS = [
  {
    name: 'A · auto-allowed write',
    row: {
      id: 3454,
      userId: '1',
      action: 'tool_call',
      detail: 'update_crm_customer -> ok',
      isError: false,
      createdAt: '2026-10-28T05:37:06.564268Z',
      outcome: 'executed',
      tool: 'update_crm_customer',
      executionId: 'fda3e3d0-2954-4c48-be60-f1e1ece29c61',
      authorization:
        '{"tool":"update_crm_customer","riskLevel":"R3","riskStrategy":"confirmation","requiresConfirmation":false,"checks":[{"name":"risk_policy","ok":true},{"name":"tool_enabled","ok":true},{"name":"role_allowed","ok":true},{"name":"admin_only","ok":true}],"policy":{"revision":"c1afaee3fde0"}}',
    },
    effect: {
      resultType: 'crm_customer',
      resultId: 9005,
      targetTitle: null,
      beforeSnapshot:
        '{"id":9005,"name":"万象商业服务有限公司","ownerUserId":1,"dealStatus":false,"followUpStatus":false,"level":3,"source":8}',
      afterSnapshot: '{"id":9005}',
    },
    hostNowName: '修改客户',
    recordState: 'still there',
    resultWord: 'Executed',
    resultMeaning: 'It really happened; the write is in the system',
  },
  {
    name: 'B · write that needed confirmation',
    row: {
      id: 3459,
      userId: '1',
      action: 'tool_call',
      detail: 'update_crm_customer -> ok',
      isError: false,
      createdAt: '2026-10-28T05:37:14.633602Z',
      outcome: 'executed',
      tool: 'update_crm_customer',
      executionId: 'f8f1bda5-246c-45b0-9fbe-88dc4131be92',
      authorization:
        '{"tool":"update_crm_customer","riskLevel":"R3","riskStrategy":"confirmation","requiresConfirmation":true,"checks":[{"name":"risk_policy","ok":true},{"name":"tool_enabled","ok":true},{"name":"role_allowed","ok":true},{"name":"admin_only","ok":true}],"policy":{"revision":"8499adb0271c"}}',
    },
    effect: {
      resultType: 'crm_customer',
      resultId: 9006,
      targetTitle: null,
      beforeSnapshot:
        '{"id":9006,"name":"江城市政信息服务有限公司","ownerUserId":1,"dealStatus":false,"followUpStatus":false,"level":2,"source":4}',
      afterSnapshot: '{"id":9006}',
    },
    hostNowName: '修改客户',
    recordState: 'still there',
    resultWord: 'Executed',
    resultMeaning: 'It really happened; the write is in the system',
  },
  {
    name: 'C · write that was refused',
    row: {
      id: 3464,
      userId: '1',
      action: 'tool_confirmation',
      detail: 'update_crm_customer declined (in_band)',
      isError: true,
      createdAt: '2026-10-28T05:37:56.165526Z',
      outcome: 'declined',
      tool: 'update_crm_customer',
      executionId: null,
      authorization: null,
    },
    effect: null,
    hostNowName: '',
    recordState: '',
    resultWord: 'Declined',
    resultMeaning: 'A person declined it, so it will not happen',
  },
]

const answersFor = (op) =>
  six.composeSix({
    row: op.row,
    callerName: 'KeelBase',
    effect: op.effect,
    proposal: op.proposal,
    hostNowName: op.hostNowName,
    recordState: op.recordState,
    mask,
    resultWord: op.resultWord,
    resultMeaning: op.resultMeaning,
    t,
    te,
  })

test('every operation answers at least five of the six questions', () => {
  for (const op of OPERATIONS) {
    const scored = six.scoreSix(answersFor(op))
    assert.equal(scored.leaked.length, 0, `${op.name}: leaked ${scored.leaked.join(', ')}`)
    assert.ok(scored.cells >= 5, `${op.name}: only ${scored.cells} of 6 answered`)
  }
})

test('the eighteen cells come to at least fifteen', () => {
  const cells = OPERATIONS.map((op) => six.scoreSix(answersFor(op)).cells)
  const total = cells.reduce((a, b) => a + b, 0)
  assert.ok(total >= 15, `total ${total} of 18 (${cells.join(' + ')})`)
})

test('the who cell names a person and keeps the account, and never prints a bare id as the name', () => {
  // N6 (2026-11-21): one operation has to read the same at the object, the time and the person. This cell
  // answers a name plus its account; when the host cannot name the id it says the name was not recorded
  // and keeps the account; with neither it says so outright — a bare number never stands in for a name,
  // and no dash is drawn.
  //
  // N6（2026-11-21）：同一操作在对象、时间、谁三处要能直接对上。「谁」这一格答名字 + 账号；宿主配不出
  // 名字时明写「姓名未记录」并保留账号；两样都没有时明写「未记录」—— 不拿一串数字冒充名字，也不画破折号。
  const base = {
    row: { ...OPERATIONS[0].row, userId: '1' },
    effect: null,
    hostNowName: '',
    recordState: '',
    mask,
    resultWord: 'Executed',
    resultMeaning: 'It really happened; the write is in the system',
    t,
    te,
  }
  const whoOf = (extra) => six.composeSix({ ...base, ...extra }).find((a) => a.key === 'who')

  const named = whoOf({ callerName: 'KeelBase' })
  assert.equal(named.text, 'KeelBase')
  assert.equal(named.account, '1', 'the account no longer rides on its own secondary value')
  assert.equal(named.answered, true)

  const unnamed = whoOf({ callerName: '' })
  assert.equal(unnamed.text, 'name not recorded', `got "${unnamed.text}"`)
  assert.equal(unnamed.account, '1', 'the account no longer rides on its own secondary value')
  assert.equal(unnamed.answered, true, 'an account still answers "who", even without a name')

  const noCaller = whoOf({ callerName: '', row: { ...base.row, userId: null } })
  assert.equal(noCaller.text, MESSAGES['keelbase.sixQ.whoUnrecorded'])
  assert.equal(noCaller.answered, false)
})

test('the auto-allowed write says 「无需确认」 out loud', () => {
  const answers = answersFor(OPERATIONS[0])
  const confirmation = answers.find((a) => a.key === 'confirmation')
  assert.equal(confirmation.answered, true, 'the auto-allowed row leaves the fifth question blank')
  assert.match(confirmation.text, /No confirmation needed/, 'the auto-allowed row does not say so')
})

test('the gate is read off the authorization the row recorded', () => {
  // The vocabulary is the protocol's own `RiskLevel`: `riskStrategy` is the level's strategy and
  // `requiresConfirmation` is the decision taken. A row with no `authorization` answers empty — the cell
  // says the row does not say, rather than filling it in from today.
  //
  // 词汇来自协议自己的 `RiskLevel`：`riskStrategy` 是风险级的策略，`requiresConfirmation` 是这一次的裁决位。
  // 没有 `authorization` 的行回空串 —— 那一格说「这一行没写」，而不是拿今天去补。
  const g = (auth) => six.gateFromRow({ authorization: auth })
  assert.equal(g('{"riskStrategy":"confirmation","requiresConfirmation":false}'), 'auto')
  assert.equal(g('{"riskStrategy":"confirmation","requiresConfirmation":true}'), 'confirm')
  assert.equal(g('{"riskStrategy":"human_approval","requiresConfirmation":true}'), 'approval')
  assert.equal(g('{"riskStrategy":"block","requiresConfirmation":false}'), 'blocked')
  assert.equal(g(null), '', 'a row that recorded no authorization must not answer a gate')
  assert.equal(six.gateFromRow({}), '')
})

test('a gate handed in from outside cannot answer the fifth question', () => {
  // The inventory says `confirm` today (the policy was restored), while this row recorded an **auto**
  // decision. Hand "today's gate" in as a parameter and the fifth question must still answer "no
  // confirmation needed" — otherwise one audit row answers differently after a policy change, which is
  // exactly what this fix cuts.
  //
  // 工具清单今天说 `confirm`（策略已还原），而这一行记下的裁决是**自动放行**。把「今天的闸」当作参数塞进来，
  // 第五问仍须答「无需确认」—— 否则同一条审计行会随策略改口，而那正是这条修复要断掉的。
  const answers = six.composeSix({
    row: OPERATIONS[0].row,
    callerName: 'KeelBase',
    gate: 'confirm',
    effect: OPERATIONS[0].effect,
    hostNowName: OPERATIONS[0].hostNowName,
    recordState: OPERATIONS[0].recordState,
    mask,
    resultWord: 'Executed',
    resultMeaning: 'It really happened; the write is in the system',
    t,
    te,
  })
  const confirmation = answers.find((a) => a.key === 'confirmation')
  assert.match(confirmation.text, /No confirmation needed/, `got "${confirmation.text}"`)
})

test('the confirmed write names who confirmed, and the refused one says a person said no', () => {
  const confirmed = answersFor(OPERATIONS[1]).find((a) => a.key === 'confirmation')
  assert.match(confirmed.text, /KeelBase confirmed it themselves/)
  const refused = answersFor(OPERATIONS[2]).find((a) => a.key === 'confirmation')
  assert.match(refused.text, /KeelBase refused it/)
})

test('an in-band confirmation does not claim which client the confirmation came from', () => {
  // The sixth reader's recheck (D-9, 2026-11-11): the host's own operation-log row for the same write
  // carried UA `curl/8.19.0` while the audit chain said "inside the conversation". The audit row records
  // no client, so that phrase is an unsupported claim. This cell may say in-band and client-not-recorded;
  // it may not answer "was it clicked in a conversation".
  //
  // 2026-11-11 第六位读者复验（D-9）：同一次写的宿主操作日志 UA 是 `curl/8.19.0`，而审计链写着
  // 「本人，对话内」。审计行没有记客户端，那句「对话内」是没有依据的断言。这一格只许说带内确认、
  // 客户端未记；问「是不是在对话里点的」不归这一格回答。
  for (const op of [OPERATIONS[1], OPERATIONS[2]]) {
    const cell = answersFor(op).find((a) => a.key === 'confirmation')
    assert.doesNotMatch(cell.text, /inside the conversation|in the conversation|对话内/i, `got "${cell.text}"`)
    assert.match(cell.text, /in-band; client not recorded/)
  }
})

test('both locale dictionaries drop the unverified client claim', () => {
  // The dictionaries are pinned too: updating the test's own vocabulary is not enough — both copies in
  // `0002-governance-ui.patch` have to change together.
  // 词条本身也钉住：只改模块里的测试词表不够，`0002-governance-ui.patch` 里的中英两份必须一起改。
  const patch = readFileSync(join(ROOT, 'keelbase-ui/host-patches/0002-governance-ui.patch'), 'utf8')
  assert.doesNotMatch(patch, /inside the conversation/)
  assert.doesNotMatch(patch, /（本人，对话内）|（对话内）/)
  assert.match(patch, /confirmSelf: 'confirmed it themselves \(in-band; client not recorded\)'/)
  assert.match(patch, /confirmSelf: '确认了这次写（本人确认；客户端未记）'/)
  assert.match(patch, /confirmDeclined: 'refused it \(in-band; client not recorded\)'/)
  assert.match(patch, /confirmDeclined: '拒绝了这次写（本人拒绝；客户端未记）'/)
})

test('the time carries a zone', () => {
  const when = answersFor(OPERATIONS[0]).find((a) => a.key === 'when')
  assert.match(when.text, /^2026-10-28 \d{2}:\d{2}:\d{2} UTC[+-]\d{2}:\d{2}$/, `got "${when.text}"`)
})

test('the business object is a business name and a key, never the type name', () => {
  const object = answersFor(OPERATIONS[0]).find((a) => a.key === 'object')
  assert.match(object.text, /^Customer · #9005/, `got "${object.text}"`)
  assert.doesNotMatch(object.text, /crm_customer/)
})

test('the change shows the before it recorded and says what the after lacks', () => {
  const change = answersFor(OPERATIONS[0]).find((a) => a.key === 'change')
  assert.match(change.text, /Before: Customer name 万\*\*\*\* · Level 3 · Source 8/)
  assert.match(change.text, /Customer name 万\*\*\*\* → 修\*\*\*\*/, 'the changed field is not named')
  assert.match(change.text, /not filled in here/, 'the runtime-missing after is not disclosed')
})

test('a write with no before names the action the tool declares, not "a new record"', () => {
  // N5 (2026-11-25): the list called the operation "Escalate a customer to a review" while the change
  // cell said "a new record" — the reader caught it on the spot. An absent before is shared by a create
  // and by an action that writes a *new* record of another kind (`escalate_customer` writes a
  // follow-up), so the row alone cannot call every such write a create. The cell takes the action word
  // from the tool's own declared purpose, the same closed message table the page already prints; a tool
  // with no word gets no invented one.
  //
  // N5（2026-11-25）：列表叫「升级客户到会审」，④ 却写「新建」—— 读者当场指出。新建与「写出一条另一种
  // 记录」的动作（`escalate_customer` 写跟进记录）都没有改前，只看这一行不能把这种写一律叫新建。这一格
  // 的动作词取自工具自己声明的用途 —— 页面已经在印的那张封闭消息表；工具没有业务词时也不替它编一个。
  const noBefore = (resultType) => ({
    resultType,
    resultId: 1,
    targetTitle: 'Sample follow-up',
    beforeSnapshot: null,
    afterSnapshot: '{"id":1}',
  })
  const escalated = six.changeLine({
    effect: noBefore('follow_up'),
    tool: 'escalate_customer',
    hostNowName: 'Sample follow-up',
    mask,
    t,
    te,
  })
  assert.match(escalated.text, /^Escalate a customer · no before was recorded/)
  assert.doesNotMatch(escalated.text, /new record/)

  const created = six.changeLine({
    effect: noBefore('crm_customer'),
    tool: 'create_crm_customer',
    hostNowName: 'Customer name',
    mask,
    t,
    te,
  })
  assert.match(created.text, /^Create a customer · no before was recorded/)

  const unknown = six.changeLine({
    effect: noBefore('follow_up'),
    tool: 'a_tool_this_console_does_not_name',
    hostNowName: 'Sample follow-up',
    mask,
    t,
    te,
  })
  assert.doesNotMatch(unknown.text, /new record|a_tool_this_console_does_not_name/)
  assert.match(unknown.text, /^no before was recorded/)
})

test('a write with no before shows the fields it recorded, instead of saying none were (U-1)', () => {
  // U-1 (2026-11-29): the gate's approve case is `escalate_customer`, and the runtime records the tool's
  // own result map as `afterSnapshot` — `{id, customerId, note}`. The fourth cell said "recorded no field
  // values" only because the field list knew five CRM customer names and not this one. The recorded
  // field is shown, masked like every other business text; a tool that returns only an id still reads
  // the way the test above pins.
  //
  // U-1（2026-11-29）：门禁的 approve 档是 `escalate_customer`，运行时把工具自己的结果 map 记进
  // `afterSnapshot` —— `{id, customerId, note}`。第四格此前写「没有记下字段值」，只是因为字段表只认得五个
  // CRM 客户字段、不认得这一个。现在把记下的字段印出来（与别的业务文本一样掩码）；只回一个 id 的工具
  // 仍按上一条测试钉住的样子读。
  const change = six.changeLine({
    effect: {
      resultType: 'follow_up',
      resultId: 1,
      targetTitle: 'Sample follow-up',
      beforeSnapshot: null,
      afterSnapshot: '{"id":1,"customerId":9001,"note":"Escalated for management review"}',
    },
    tool: 'escalate_customer',
    hostNowName: 'Sample follow-up',
    mask,
    t,
    te,
  })
  assert.match(change.text, /^Escalate a customer · After: Note E\*\*\*\*$/, `got "${change.text}"`)
  assert.doesNotMatch(change.text, /no before was recorded/, 'the no-field sentence is the U-1 reading')
  assert.equal(change.answered, true)
})

test('a bulk mailbox write shows both counts and never the id sample (BL-44)', () => {
  // BL-44 (2026-12-25): a bulk write has no row of its own; the runtime records the tool's before map
  // `{unreadCount, firstIds, idsTruncated}` and its result map `{id, changed, requestedAt, unreadAfter}`.
  // The fourth cell shows the two counts — "Before: Unread 7 · After: Unread 0" — and must not print the
  // id sample: it is a bounded sample of internal references, not the change set.
  //
  // BL-44（2026-12-25）：批量写没有自己的行；运行时把改前 map `{unreadCount, firstIds, idsTruncated}` 与
  // 结果 map `{id, changed, requestedAt, unreadAfter}` 记下来。第四格印两个计数 ——「改前: 未读 7 ·
  // 改后: 未读 0」—— 且不得印 id 样本：那是有界的内部引用，不是变更集。
  const change = six.changeLine({
    effect: {
      resultType: 'notify_mailbox',
      resultId: 42,
      targetTitle: '',
      beforeSnapshot: '{"unreadCount":7,"firstIds":[1042,1041,1040],"idsTruncated":false}',
      afterSnapshot: '{"id":42,"changed":7,"requestedAt":"2026-12-15T09:30:00Z","unreadAfter":0}',
    },
    tool: 'mark_all_notify_messages_read',
    hostNowName: '',
    mask,
    t,
    te,
  })
  assert.equal(change.text, 'Before: Unread 7; After: Unread 0', `got "${change.text}"`)
  assert.equal(change.answered, true)
  assert.doesNotMatch(change.text, /1042|firstIds/, 'the id sample must not reach the fourth cell')
})

test('a create row whose tool recorded its fields answers the fourth question with them (W56)', () => {
  // W56 (2026-12-14): `create_crm_customer` now re-reads the row it just wrote and returns
  // `{id, name, level, source}`, the same way `update_crm_customer` does. The runtime records that map
  // as the ledger's after snapshot, so a create row reads "Create a customer · After: …" instead of
  // "this write itself recorded no field values". No before is expected on a create: nothing existed.
  //
  // W56（2026-12-14）：`create_crm_customer` 现在像 `update_crm_customer` 一样，写后重读并交回
  // `{id, name, level, source}`；运行时把它记成台账改后快照，新建行遂读作「Create a customer · After: …」，
  // 不再是「没有记下字段值」。新建没有改前是预期：此前什么都不存在。
  const created = six.changeLine({
    effect: {
      resultType: 'crm_customer',
      resultId: 7,
      targetTitle: '新客户',
      beforeSnapshot: null,
      afterSnapshot: '{"id":7,"name":"新客户","level":2,"source":3}',
    },
    tool: 'create_crm_customer',
    hostNowName: '新客户',
    mask,
    t,
    te,
  })
  assert.match(
    created.text,
    /^Create a customer · After: Customer name 新\*\*\*\* · Level 2 · Source 3$/,
    `got "${created.text}"`
  )
  assert.doesNotMatch(created.text, /recorded no field values|not filled in here/)
  assert.equal(created.answered, true)
})

test('an executed create row answers object, change and result with one story (W56)', () => {
  // W56 (2026-12-14): a create row used to say ④ "recorded no field values" while ③ named the row and
  // ⑥ said the write is in the system — the result cell claimed a write the change cell said left no
  // fields. With the tool returning what it wrote, the three cells tell one story.
  //
  // W56（2026-12-14）：新建行此前 ④ 说「没有记下字段值」，而 ③ 已点名该行、⑥ 说写已在系统里 ——
  // 结果格说的写入，改动格说没有字段。工具交回写入值后，三格讲的是同一件事。
  const cells = answersFor({
    row: {
      id: 3470,
      userId: '1',
      action: 'tool_call',
      detail: 'create_crm_customer -> ok',
      isError: false,
      createdAt: '2026-12-14T02:10:00.000000Z',
      outcome: 'executed',
      tool: 'create_crm_customer',
      executionId: 'w56-create-0000',
      authorization:
        '{"tool":"create_crm_customer","riskLevel":"R3","riskStrategy":"confirmation","requiresConfirmation":false,"checks":[{"name":"risk_policy","ok":true},{"name":"tool_enabled","ok":true},{"name":"role_allowed","ok":true},{"name":"admin_only","ok":true}],"policy":{"revision":"8499adb0271c"}}',
    },
    effect: {
      resultType: 'crm_customer',
      resultId: 7,
      targetTitle: '新客户',
      beforeSnapshot: null,
      afterSnapshot: '{"id":7,"name":"新客户","level":2,"source":3}',
    },
    hostNowName: '新客户',
    recordState: 'still there',
    resultWord: 'Executed',
    resultMeaning: 'It really happened; the write is in the system',
  })
  const byKey = Object.fromEntries(cells.map((cell) => [cell.key, cell]))
  assert.match(byKey.object.text, /^Customer · #7/)
  assert.match(
    byKey.change.text,
    /^Create a customer · After: Customer name 新\*\*\*\* · Level 2 · Source 3$/,
    `got "${byKey.change.text}"`
  )
  assert.match(byKey.result.text, /^Executed/)
  assert.doesNotMatch(byKey.change.text, /no before was recorded|no field values/)
  assert.equal(six.scoreSix(cells).cells, 6)
})

test('a blocked write answers with the product-approved boundary sentence (U-1)', () => {
  // The other gate case is a risk-blocked write: nothing landed, and the runtime persists neither the
  // arguments nor a snapshot. Its fourth cell is a fact, not a missing reading: no write, hence no field.
  // The sentence below is the one the product approved on 2026-11-29; it is used only when **this row**
  // recorded `riskStrategy=block`, because a refused or unexplained no-row case was not stopped by a gate.
  //
  // 另一档是风险级拦截的写：什么都没落盘，运行时既不留实参也不留快照。它的第四格是一条事实、不是缺失的读数：
  // 没有写入，因此没有字段。下面这句是产品 2026-11-29 批准的边界句；只在**这一行**记下
  // `riskStrategy=block` 时用 —— 被拒或行上没有任何解释的情形并没有被哪道闸拦下。
  const blocked = six.changeLine({ effect: null, tool: 'delete_project', hostNowName: '', mask, t, te, gate: 'blocked' })
  assert.equal(blocked.text, t('keelbase.sixQ.changeBlocked'))
  assert.match(blocked.text, /no write happened and there is no changed field/)
  assert.doesNotMatch(blocked.text, /recorded no field values/)
  assert.equal(blocked.answered, true)

  const declined = six.changeLine({ effect: null, tool: 'update_crm_customer', hostNowName: '', mask, t, te, gate: '' })
  assert.equal(declined.text, t('keelbase.sixQ.changeNone'))
})

test('an executed write with no ledger row of its own is not "no write happened"', () => {
  // The idempotent-repeat path: the row executed, but the engine reused a prior effect and wrote no row
  // for this execution. It must not borrow the refused sentence — that one asserts a write did not happen,
  // which is false here. A read has the same `effect:null` + `executed` shape and keeps the old sentence.
  //
  // 幂等重复那条路：这一行执行了，但引擎复用了此前的 effect、本次执行没有新增行。它不能借用被拒那句 ——
  // 那句断言的是没有发生写入，在这里是假的。读同样是 `effect:null` + `executed`，仍用原句。
  const absorbed = six.changeLine({
    effect: null, tool: 'update_crm_customer', hostNowName: '', mask, t, te, gate: '',
    outcome: 'executed', toolKind: 'write',
  })
  assert.equal(absorbed.text, t('keelbase.sixQ.changeAbsorbed'))
  assert.equal(absorbed.answered, true)
  assert.doesNotMatch(absorbed.text, /nothing was changed|no write happened/)

  const read = six.changeLine({
    effect: null, tool: 'get_crm_customer', hostNowName: '', mask, t, te, gate: '',
    outcome: 'executed', toolKind: 'read',
  })
  assert.equal(read.text, t('keelbase.sixQ.changeNone'))
})

// ---------------------------------------------------------------------------------------------------
// Q-10: a row older than the window the page holds. The ledger is read as its **last** page (bounded),
// so an old row has no matching ledger row for a reason that is not "nothing was written". Absence of a
// reading must not be spoken as a finding — this is the false negative measured at t=47 ms.
//
// Q-10：比本页所持窗口更早的行。台账只读**末页**（有界），故一条老行配不上台账行的原因并不是「什么都没写」。
// 没读到不能当成结论说 —— 这就是 t=47 ms 量到的那次假否定。
test('Q-10: outside the window the cell says it was not read, not that nothing happened', () => {
  const outside = six.changeLine({
    effect: null, tool: 'update_crm_customer', hostNowName: '', mask, t, te, gate: '', outsideWindow: true,
  })
  assert.equal(outside.text, t('keelbase.sixQ.changeOutsideWindow'))
  assert.equal(outside.answered, false)
  assert.doesNotMatch(outside.text, /nothing was changed|no write happened|no new write/)

  const object = six.objectLine({
    effect: null, proposal: null, recorded: null, hostNowName: '', proposalName: '', state: '',
    mask, t, te, outsideWindow: true,
  })
  assert.equal(object.text, t('keelbase.sixQ.objectOutsideWindow'))
  assert.equal(object.answered, false)
  assert.doesNotMatch(object.text, /wrote no record/)

  // The blocked sentence is a fact about **this row** (the gate it recorded), not about the window.
  // 被拦截那句说的是**这一行**记下的闸，与窗口无关，故窗口外也不换掉它。
  const blocked = six.changeLine({
    effect: null, tool: 'delete_project', hostNowName: '', mask, t, te, gate: 'blocked', outsideWindow: true,
  })
  assert.equal(blocked.text, t('keelbase.sixQ.changeBlocked'))

  // Inside the window the old sentences stay exactly as they were.
  // 窗口内，原来的两句话一个字都不变。
  const inside = six.changeLine({
    effect: null, tool: 'update_crm_customer', hostNowName: '', mask, t, te, gate: '', outsideWindow: false,
  })
  assert.equal(inside.text, t('keelbase.sixQ.changeNone'))
})

test('Q-10: while the ledger window is still on the wire the cell says it is checking', () => {
  const change = six.changeLine({
    effect: null, tool: 'update_crm_customer', hostNowName: '', mask, t, te, gate: '', confirming: true,
  })
  assert.equal(change.text, t('keelbase.sixQ.confirming'))
  assert.equal(change.answered, false)

  const object = six.objectLine({
    effect: null, proposal: null, recorded: null, hostNowName: '', proposalName: '', state: '',
    mask, t, te, confirming: true,
  })
  assert.equal(object.text, t('keelbase.sixQ.confirming'))
  assert.equal(object.answered, false)

  // A blocked row needs no window at all: its sentence comes from the row itself.
  // 被拦截的行根本不需要窗口：那句话来自这一行自己。
  const blocked = six.changeLine({
    effect: null, tool: 'delete_project', hostNowName: '', mask, t, te, gate: 'blocked', confirming: true,
  })
  assert.equal(blocked.text, t('keelbase.sixQ.changeBlocked'))
})

test('Q-10: windowCovers answers only what the window actually proves', () => {
  const window = { firstInWindow: '2026-12-02T00:00:00Z' }
  assert.equal(six.windowCovers({ ...window, rowAt: '2026-12-01T00:00:00Z', exhaustive: true }), true, 'a window that holds everything covers the row')
  assert.equal(six.windowCovers({ ...window, rowAt: '2026-12-01T00:00:00Z', exhaustive: false }), false, 'an old row under a bounded window is not covered')
  assert.equal(six.windowCovers({ ...window, rowAt: '2026-12-03T00:00:00Z', exhaustive: false }), true, 'a row inside the window is covered')
  assert.equal(six.windowCovers({ ...window, rowAt: '2026-12-02T00:00:00Z', exhaustive: false }), true, 'the window floor itself is covered')
  assert.equal(six.windowCovers({ ...window, rowAt: '', exhaustive: false }), false, 'an unknown row time proves nothing')
  assert.equal(six.windowCovers({ ...window, rowAt: 'not-a-date', exhaustive: false }), false, 'an unreadable row time proves nothing')
  assert.equal(six.windowCovers({ firstInWindow: '', rowAt: '2026-12-03T00:00:00Z', exhaustive: false }), false, 'an empty window proves nothing')
})

test('a refused write says nothing in the system changed', () => {
  const change = answersFor(OPERATIONS[2]).find((a) => a.key === 'change')
  assert.match(change.text, /nothing was changed/)
})

// ---------------------------------------------------------------------------------------------------
// C's third question: the refused call **was** recorded, just never read — its confirmation record
// carries the arguments of the proposal.
// C 的第三问：被拒的那次调用**记了**，只是没人读 —— 确认记录里带着这次提议的参数。
// ---------------------------------------------------------------------------------------------------

/**
 * The same refusal, exactly as that retest of 2026-10-29 wrote the two rows: audit row #8 (`declined`, no
 * ledger row, no authorization basis) and the confirmation record #2 it pairs with (`args_json` =
 * `{"id":9004,"name":"改客户 明远置业集团有限公司"}`, its `decided_at` in the same second). Both parts the
 * third question wants are there: the record type from the tool's own declaration
 * (`update_crm_customer` → `crm_customer`), the key from the `id` among the proposed arguments.
 *
 * 同一次拒绝，按 2026-10-29 那次重测在库里**实际**写下的两行：审计行 #8（`declined`、无台账行、无名录依据）
 * 与它配上的确认记录 #2（`args_json` = `{"id":9004,"name":"改客户 明远置业集团有限公司"}`、`decided_at` 与那
 * 一行同一秒）。第三问要的两样都在：记录类型来自工具自己的声明（`update_crm_customer` → `crm_customer`），
 * 主键来自提议参数里的 `id`。
 */
const REFUSED_WITH_PROPOSAL = {
  row: {
    id: 8,
    userId: '1',
    action: 'tool_confirmation',
    detail: 'update_crm_customer declined (in_band)',
    isError: true,
    createdAt: '2026-10-29T00:56:19Z',
    outcome: 'declined',
    tool: 'update_crm_customer',
    executionId: null,
  },
  proposal: { resultType: 'crm_customer', resultId: 9004 },
}

const refusedAnswers = (proposal, proposalName = '') =>
  six.composeSix({
    row: REFUSED_WITH_PROPOSAL.row,
    callerName: 'KeelBase',
    gate: 'confirm',
    effect: null,
    proposal,
    hostNowName: '',
    proposalName,
    recordState: '',
    mask,
    resultWord: 'Declined',
    resultMeaning: 'A person declined it, so it will not happen',
    t,
    te,
  })

test('the refused call names the record its proposal was about', () => {
  const object = refusedAnswers(REFUSED_WITH_PROPOSAL.proposal).find((a) => a.key === 'object')
  assert.equal(object.text, 'Customer · #9004', `got "${object.text}"`)
  assert.equal(object.answered, true, 'the refused call still answers the third question with 「未记录」')
  assert.doesNotMatch(object.text, /crm_customer/)
})

test('the refused call carries the record name the host answered, masked', () => {
  // The refused call has no ledger row, so the name can only come from its proposal; the host answers it
  // **already masked**, and masking again is idempotent. The name is an addition, not a precondition — the
  // case above still holds `Customer · #9004` without it.
  //
  // 被拒那次没有台账行，记录名只能来自确认记录那条提议；宿主回的是**已掩码**的名字（`YudaoRecordNames`），
  // 这里再掩一次是幂等的。名字是补充，不是答案的前提——没有它时上一块用例的 `Customer · #9004` 仍成立。
  const object = refusedAnswers(REFUSED_WITH_PROPOSAL.proposal, '改****').find((a) => a.key === 'object')
  assert.equal(object.text, 'Customer · #9004 · 改****', `got "${object.text}"`)
  assert.deepEqual(six.leaksIn(object.text), [], 'a masked record name must not read as a leak')
})

test('with the proposal the refused operation answers all six questions', () => {
  const scored = six.scoreSix(refusedAnswers(REFUSED_WITH_PROPOSAL.proposal))
  assert.deepEqual(scored.leaked, [])
  assert.equal(scored.cells, 6, `only ${scored.cells} of 6 answered`)
})

test('without a paired proposal the same row still says it was not recorded', () => {
  const object = refusedAnswers(null).find((a) => a.key === 'object')
  assert.equal(object.text, MESSAGES['keelbase.sixQ.objectUnrecorded'])
  assert.equal(object.answered, false)
})

// ---------------------------------------------------------------------------------------------------
// The reverse proof: hand back the answers the face gave before the change, and it has to score zero.
// 反向可证：把改前那一面的答案交回来，必须记 0 格。
// ---------------------------------------------------------------------------------------------------

/**
 * What the face answered before the change, item by item as it **drew** them: `recordText`'s first part
 * is the runtime's type name (`crm_customer`, a table), the time is local but carries **no zone**, and
 * the fourth and fifth questions were not drawn at all.
 *
 * 改前那一面答出来的东西 —— 逐项照着它当时**画**的东西写：`recordText` 第一条就是运行时的类型名
 * （`crm_customer`，一张表），时间是本地时间但**不带时区**，第四问与第五问根本不画。
 */
function preChangeAnswers(op) {
  const e = op.effect
  return [
    { key: 'who', text: 'KeelBase（account #1）', answered: true },
    { key: 'when', text: '2026-10-28 13:37:06', answered: true },
    {
      key: 'object',
      text: e ? `${e.resultType} · #${e.resultId} · 万**** · still there` : '—',
      answered: Boolean(e),
    },
    { key: 'change', text: '', answered: false },
    { key: 'confirmation', text: '', answered: false },
    { key: 'result', text: op.resultWord, answered: true },
  ]
}

test('the pre-change face scores zero for the operation it leaks on', () => {
  const scored = six.scoreSix(preChangeAnswers(OPERATIONS[0]))
  assert.equal(scored.cells, 0, 'a version that prints the table name still scored cells')
  assert.deepEqual(scored.leaked, ['crm_customer'], `leak reported as ${JSON.stringify(scored.leaked)}`)
  assert.equal(scored.answer, 'object')
})

test('the leak detector is not vacuous, and prose is not a leak', () => {
  assert.deepEqual(six.leaksIn('crm_customer · #9005'), ['crm_customer'])
  assert.deepEqual(six.leaksIn('update_crm_customer'), ['update_crm_customer'])
  assert.deepEqual(six.leaksIn('fda3e3d0-2954-4c48-be60-f1e1ece29c61'), ['fda3e3d0-2954-4c48-be60-f1e1ece29c61'])
  assert.deepEqual(six.leaksIn('{"ownerUserId":1}'), ['ownerUserId'])
  assert.deepEqual(six.leaksIn('declined'), ['declined'])
  // camelCase identifiers are internal names too: if the check vocabulary widens with one, the export
  // must not carry it out unchanged.
  //
  // 驼峰标识符同样是内部名：检查名词表若以这种词形扩项，导出不能把它原样带出去。
  assert.deepEqual(six.leaksIn('crmCustomerScope'), ['crmCustomerScope'])
  assert.deepEqual(six.leaksIn('passed crmCustomerScope ok'), ['crmCustomerScope'])
  assert.deepEqual(six.leaksIn('updateCrmCustomer'), ['updateCrmCustomer'])
  // ordinary sentences are not leaks
  assert.deepEqual(six.leaksIn('A person declined it, so it will not happen'), [])
  assert.deepEqual(six.leaksIn('Customer · #9005 · 万**** · still there'), [])
  // One hump is prose or a brand, not an identifier's shape: iPhone / macOS / eBay / a person's login /
  // a mask must not fire.
  //
  // 单段驼峰是行文或品牌，不是标识符的形状：iPhone / macOS / eBay / 人名 / 掩码都不该命中。
  for (const prose of ['iPhone', 'macOS', 'iOS', 'eBay', 'pValue is 0.03', 'KeelBase（account #1）', 'E****', 'johnSmith']) {
    assert.deepEqual(six.leaksIn(prose), [], `"${prose}" was read as a leak`)
  }
})

test('camelCase internal names are refused, legitimate camelCase words are not', () => {
  // Coverage matrix 4-G (2026-11-17): with `crmCustomerScope` injected into a verification row the
  // whole file was still written and carried the name — the rules knew underscores and seven column
  // names, and both camelCase shapes went through.
  //
  // 2026-11-17 的覆盖矩阵 4-G：把 `crmCustomerScope` 注入核对行后**整份照常导出**、文件里就是那个名字
  // —— 规则只认下划线与七名列名，camelCase 形态两类都漏过。
  assert.deepEqual(six.leaksIn('通过 crmCustomerScope'), ['crmCustomerScope'])
  assert.deepEqual(six.leaksIn('通过 riskPolicy'), ['riskPolicy'])
  assert.deepEqual(six.leaksIn('updateCrmCustomer'), ['updateCrmCustomer'])
  assert.deepEqual(six.leaksIn('bpmTask'), ['bpmTask'])
  // The reverse: legitimate camelCase is not refused — a brand, an ordinary word form, a person's
  // name (two words with a single inner capital).
  // 反向：合法 camelCase 不拒 —— 品牌、普通词形、人名（只有一个内部大写的两段写法）。
  assert.deepEqual(six.leaksIn('iPhone · eCommerce · boardGame · johnSmith'), [])
  assert.deepEqual(six.leaksIn('Follow-up · Customer · #9005 · 万****'), [])
})

test('the camelCase rule follows the declared vocabulary instead of guessing', () => {
  // Same-source: `sixQuestions.mjs` cannot import `labels.ts` (it stays runnable under `node --test`),
  // so the heads are mirrored; this holds the mirror against the **declaration itself** — the camelCase
  // form of every multi-word result type must be refused. A namespace added to the table without a head
  // in the mirror turns this red.
  //
  // 判据同源：`sixQuestions.mjs` 拿不到 `labels.ts`（保持可被 `node --test` 直接跑），首词是镜像的；
  // 这条把镜像与**声明本身**对账 —— 结果类型表里每一个多词名字的 camelCase 写法都必须被拒。表里新增
  // 一个命名空间而镜像没跟上时，这里红。
  const labels = readFileSync(join(ROOT, LABELS), 'utf8')
  const at = labels.indexOf('const RESULT_TYPES = [')
  assert.notEqual(at, -1, 'labels.ts no longer declares the RESULT_TYPES table')
  const body = labels.slice(at, labels.indexOf(']', at))
  const declared = [...body.matchAll(/'([a-z0-9_]+)'/g)]
    .map((m) => m[1])
    .filter((name) => name.includes('_'))
  assert.ok(declared.length > 5, 'the RESULT_TYPES table is empty or unreadable')
  const camel = (name) =>
    name
      .split('_')
      .map((part, i) => (i === 0 ? part : part[0].toUpperCase() + part.slice(1)))
      .join('')
  for (const name of declared) {
    assert.ok(six.leaksIn(camel(name)).length, `${camel(name)} — the camelCase of ${name} — is not refused`)
  }
})

// ---------------------------------------------------------------------------------------------------
// The reader's face: the page no longer draws the registered tool name, nor the runtime's raw `detail`.
// 读者那一面：页面上不再画工具注册名，也不再画运行时原文的 `detail`。
// ---------------------------------------------------------------------------------------------------

const page = readFileSync(join(ROOT, PAGE), 'utf8')
const template = page.slice(0, page.indexOf('<script'))

test('the expanded row is the six questions', () => {
  const start = template.indexOf('<el-table-column type="expand">')
  const block = start < 0 ? '' : template.slice(start, template.indexOf('</el-table-column>', start))
  assert.ok(block, 'no expand column')
  assert.match(block, /sixOf\(row\)/, 'the expansion does not draw the six answers')
  assert.match(block, /keelbase\.sixQ\.title/)
})

test('the reader-facing template draws no internal tool name and no raw detail', () => {
  assert.doesNotMatch(template, /row\.tool\b/, 'the template still prints the registered tool name')
  assert.doesNotMatch(template, /row\.detail\b/, "the template still prints the runtime's raw detail")
})

test('the caller name comes from the audit read face, not from the user administration', () => {
  // The "who" question has to name a person or an account. The directory is read through the host's narrow
  // face `/keelbase/caller-names` (any signed-in caller may ask; `YudaoCallerDirectory` bounds the answer to
  // people this caller could already meet in a ledger); it is **not** read through `/system/user/list`,
  // which needs `system:user:query` and is narrowed by Yudao's table-keyed department data permission, so an
  // account holding only `audit_reader` gets itself.
  // Normalise line endings first: an `autocrlf` checkout is CRLF, and `//.*$` below does not match before a
  // `\r`, which would leave the comments in — the assertion itself is unchanged.
  //
  // 「谁」这一问要能答出人名或账号。名录走宿主的窄读面 `/keelbase/caller-names`（已登录即可问、由
  // `YudaoCallerDirectory` 裁到「这个调用方本来就能在台账里遇到的人」）；**不**走 `/system/user/list` ——
  // 那条要 `system:user:query`，且 `system_users` 受芋道按表名的部门数据权限收窄，一个只挂 `audit_reader`
  // 的账号在那里只拿得到它自己。
  // 行尾先归一：`autocrlf` 的检出是 CRLF，而下面的 `//.*$` 遇 `\r` 不匹配，注释会留下 —— 断言本身不变。
  const source = readFileSync(join(ROOT, 'keelbase-ui/host-overlay/src/keelbase/callerNames.ts'), 'utf8')
    .replace(/\r\n/g, '\n')
  // Assertions read the **code** only: the file's comments mention the old path (to say why it moved),
  // and that is not the file calling it.
  // 断言只看**代码**：这个文件的注释里会提到旧路径（讲清为什么换掉），那不是它在调它。
  const code = source
    .replace(/\/\*[\s\S]*?\*\//g, '')
    .split('\n')
    .map((line) => line.replace(/\/\/.*$/, ''))
    .join('\n')
  assert.match(code, /'\/keelbase\/caller-names'/, 'the caller name no longer comes from the caller-name read face')
  assert.doesNotMatch(code, /getUserList/, 'the caller name is read from the user administration again')
  assert.doesNotMatch(code, /\/system\/user\//, 'the caller name is read from a /system/user endpoint again')
})

// ── G1: a gate-blocked call records which record it meant to touch at the end of its own row ──────────
// ── G1：被闸门拦下的调用把「本来要动哪条记录」记在行末 ────────────────────────────────────────────────
test('a blocked row reads back the key the runtime recorded, and nothing when it did not', () => {
  assert.equal(
    six.recordedObjectIn({ detail: 'delete_project blocked (risk_policy) · intended object #12' }),
    12,
    'the key the engine appends is not read back',
  )
  assert.equal(
    six.recordedObjectIn({ detail: 'delete_project blocked (risk_policy)' }),
    null,
    'a row that recorded no key must not yield one',
  )
  assert.equal(
    six.recordedObjectIn({ detail: 'x · intended object #12 · later' }),
    null,
    'the key is only read at the end of the sentence, where the engine writes it',
  )
  assert.equal(six.recordedObjectIn({}), null)
  assert.equal(six.recordedObjectIn(null), null)
})

test('a blocked operation answers ③ from its own row, in business words', () => {
  const answers = six.composeSix({
    row: {
      id: 36,
      userId: '1',
      action: 'tool_call',
      detail: 'delete_project blocked (risk_policy) · intended object #12',
      isError: true,
      createdAt: '2026-11-05T11:11:18.774211Z',
      outcome: 'blocked',
      tool: 'delete_project',
      authorization:
        '{"riskLevel":"R5","riskStrategy":"block","requiresConfirmation":true,"checks":[{"name":"risk_policy","ok":false}]}',
    },
    callerName: 'KeelBase',
    effect: null,
    proposal: null,
    recorded: { resultType: 'pm_project', resultId: 12 },
    hostNowName: '',
    recordState: '',
    mask,
    resultWord: 'Blocked',
    resultMeaning: 'A risk policy stopped it before anyone was asked',
    t,
    te,
  })
  const object = answers.find((a) => a.key === 'object')
  assert.equal(object.answered, true, 'the blocked operation still cannot name its object')
  assert.equal(object.text, 'Project · #12', `the kind and the key are not both drawn: ${object.text}`)
  assert.equal(six.scoreSix(answers).cells, 6, 'the blocked operation no longer answers all six')
  assert.deepEqual(six.scoreSix(answers).leaked, [], 'the blocked answer leaks an internal name')
})

test('without the recorded key the blocked operation still says it was not recorded', () => {
  const object = six.objectLine({
    effect: null,
    proposal: null,
    recorded: null,
    hostNowName: '',
    proposalName: '',
    state: '',
    mask,
    t,
    te,
  })
  assert.equal(object.answered, false, 'a row that recorded no key must not be answered from elsewhere')
  assert.equal(object.text, t('keelbase.sixQ.objectUnrecorded'))
})

// ── G2: the approval row's ⑤ comes from the decision row of the same operation ───────────────────────
// ── G2：第二人批准那一行，⑤ 由同一次操作的裁决行补上 ────────────────────────────────────────────────
const WRITE_ROW = {
  id: 40,
  userId: '1',
  action: 'tool_call',
  detail: 'escalate_customer -> ok',
  isError: false,
  createdAt: '2026-11-05T11:11:20.226058Z',
  outcome: 'executed',
  tool: 'escalate_customer',
  authorization: '{"riskLevel":"R4","riskStrategy":"human_approval","requiresConfirmation":true,"checks":[]}',
}
const DECISION_ROW = {
  id: 38,
  userId: '9901',
  action: 'tool_confirmation',
  detail: 'escalate_customer approved (out_of_band)',
  isError: false,
  createdAt: '2026-11-05T11:11:19.900000Z',
  outcome: 'approved',
  tool: 'escalate_customer',
  authorization: null,
}

test('the approver is paired from the decision row of the same operation', () => {
  const paired = six.approverOf(WRITE_ROW, [DECISION_ROW, WRITE_ROW])
  assert.ok(paired, 'the decision row of the same operation was not paired')
  assert.equal(String(paired.userId), '9901', 'the paired row is not the decision')
})

test('an ambiguous or far-away decision is not resolved — no guessing', () => {
  assert.equal(six.approverOf(WRITE_ROW, []), null, 'no decision row must not yield a person')
  assert.equal(
    six.approverOf(WRITE_ROW, [DECISION_ROW, { ...DECISION_ROW, id: 39 }]),
    null,
    'two candidates must not resolve to one',
  )
  assert.equal(
    six.approverOf(WRITE_ROW, [{ ...DECISION_ROW, createdAt: '2026-11-05T11:11:40.000000Z' }]),
    null,
    'a decision outside the five-second window is not the same write',
  )
  assert.equal(
    six.approverOf(WRITE_ROW, [{ ...DECISION_ROW, tool: 'update_crm_customer' }]),
    null,
    "another tool's decision is not this write's approver",
  )
  assert.equal(
    six.approverOf(WRITE_ROW, [{ ...DECISION_ROW, outcome: 'attempted' }]),
    null,
    'a retry row is not a decision',
  )
})

test('the approval row answers ⑤ with the person, once the caller has paired them', () => {
  const answers = six.composeSix({
    row: WRITE_ROW,
    callerName: 'KeelBase',
    effect: null,
    proposal: null,
    recorded: null,
    approverName: 'Audit Approver',
    hostNowName: '',
    recordState: '',
    mask,
    resultWord: 'Executed',
    resultMeaning: 'It really happened; the write is in the system',
    t,
    te,
  })
  const confirmation = answers.find((a) => a.key === 'confirmation')
  assert.equal(confirmation.answered, true, 'the approval row still cannot name who approved it')
  // The fifth cell: the approver plus the authorization basis. The basis is read from this row's own
  // `authorization` (there is no `policy` here, so the revision says not recorded).
  // 第五格：批准人 + 授权依据。依据来自这一行自己记下的 `authorization`（这里没有 `policy`，故版本写未记录）。
  assert.equal(
    confirmation.text,
    `Audit Approver ${t('keelbase.sixQ.confirmSecondPerson')} · ${t('keelbase.sixQ.confirmBasis')}`
      + [
        `${t('keelbase.sixQ.basisRiskLevel')} R4`,
        `${t('keelbase.sixQ.basisStrategy')} ${t('keelbase.sixQ.strategyApproval')}`,
        `${t('keelbase.sixQ.basisApproverRole')} ${t('keelbase.sixQ.basisUnrecorded')}`,
        `${t('keelbase.sixQ.basisPolicy')} ${t('keelbase.sixQ.basisUnrecorded')}`,
      ].join(' · '),
    `the second person or the basis is not named: ${confirmation.text}`,
  )
  assert.deepEqual(six.leaksIn(confirmation.text), [], 'the approval answer leaks an internal name')
})

// ── W22: the executed row's ⑤ answers from the approval row of the same execution ───────────────────
// The host writes `riskStrategy` from the tool's declared level (`update_crm_customer` is R3), while the
// write actually ran after an out-of-band approval. The approval row shares the `executionId`; it is the
// second person, and the cell must name them **and the row it came from** instead of repeating the
// declared tier's "self-confirmed".
//
// W22：执行行的 ⑤ 由同一执行的批准行作答。宿主按工具**声明**级（`update_crm_customer` 是 R3）写
// `riskStrategy`，而这次写实际是在一次离线批准之后跑的。批准行与它共用 `executionId`，那才是第二人；
// 这一格必须点名这个人、并写明**取自哪一行**，而不是重复声明档的「本人确认」。
const DECLARED_TIER_WRITE = {
  ...WRITE_ROW,
  id: 40,
  executionId: 'exec-w22',
  authorization: '{"riskLevel":"R3","riskStrategy":"confirmation","requiresConfirmation":true,"checks":[]}',
}
const SAME_EXECUTION_DECISION = {
  ...DECISION_ROW,
  id: 38,
  executionId: 'exec-w22',
  createdAt: '2026-11-05T10:55:00.000000Z',
}

test('the approval row is paired by executionId even when it is far outside five seconds', () => {
  assert.equal(six.approverOf(DECLARED_TIER_WRITE, [SAME_EXECUTION_DECISION]), SAME_EXECUTION_DECISION)
})

test('two approval rows on one execution are ambiguous, not guessed', () => {
  assert.equal(
    six.approverOf(DECLARED_TIER_WRITE, [SAME_EXECUTION_DECISION, { ...SAME_EXECUTION_DECISION, id: 39 }]),
    null,
  )
})

test('a self-confirmed row does not borrow an approval without a shared execution', () => {
  const noExecution = { ...DECLARED_TIER_WRITE, executionId: null }
  assert.equal(six.approverOf(noExecution, [{ ...DECISION_ROW, id: 39, executionId: null }]), null)
})

test('the executed row names the second person and the approval row it came from', () => {
  const answers = six.composeSix({
    row: DECLARED_TIER_WRITE,
    callerName: 'KeelBase',
    effect: null,
    proposal: null,
    recorded: null,
    approverName: 'Audit Approver',
    approverRowId: 38,
    hostNowName: '',
    recordState: '',
    mask,
    resultWord: 'Executed',
    resultMeaning: 'It really happened; the write is in the system',
    t,
    te,
  })
  const confirmation = answers.find((a) => a.key === 'confirmation')
  assert.equal(confirmation.answered, true)
  assert.match(confirmation.text, /^Audit Approver approved it — a second person/)
  assert.match(confirmation.text, /taken from approval record #38 of the same operation/)
  assert.ok(!confirmation.text.includes(t('keelbase.sixQ.confirmSelf')), 'the declared tier still reads as self-confirmation')
  // The basis reads this row's own authorization, which recorded `confirmation`; appending it would
  // contradict the second-person sentence, so it must be absent.
  // 依据读的是这一行自己的 authorization（记成 `confirmation`）；追加它会与「第二人批准」矛盾，故不得出现。
  assert.ok(!confirmation.text.includes(t('keelbase.sixQ.confirmBasis')))
  assert.deepEqual(six.leaksIn(confirmation.text), [])
})

// ── W22 regression: the operator's own confirmation is not a "second person" ────────────────────────
// The W23 walkthrough ran on `ba10588` and found an in-band self-confirmation on `create_crm_customer`
// (R3, the operator-confirms tier) named as "a second person, not the operator": its own
// `tool_confirmation/approved` row shares the operation's `executionId`, and the matcher paired it without
// checking that both rows name the same user. The decision row is far outside five seconds here, so only
// the execution key could have paired it — the exact shape that regressed.
//
// W22 回归：本人确认不是「第二人」。W23 走查在 `ba10588` 上发现，`create_crm_customer`（R3，本人确认档）
// 的一次带内确认被写成「第二人，不是操作者本人」：操作者自己的 `tool_confirmation/approved` 行与这次操作
// 共用 `executionId`，配对时没有检查两行的用户是不是同一个人。这里的裁决行远在五秒之外，只有执行键配得上
// 它 —— 正是回归发生的那一种形状。
const SELF_CONFIRM_WRITE = {
  ...WRITE_ROW,
  id: 9,
  userId: '1',
  tool: 'create_crm_customer',
  executionId: 'exec-self',
  authorization: '{"riskLevel":"R3","riskStrategy":"confirmation","requiresConfirmation":true,"checks":[]}',
}
const SELF_CONFIRM_DECISION = {
  ...DECISION_ROW,
  id: 7,
  userId: '1',
  tool: 'create_crm_customer',
  executionId: 'exec-self',
  detail: 'create_crm_customer approved (in_band)',
  createdAt: '2026-11-05T10:00:00.000000Z',
}

test("the operator's own confirmation row is not an approver", () => {
  assert.equal(
    six.approverOf(SELF_CONFIRM_WRITE, [SELF_CONFIRM_DECISION, SELF_CONFIRM_WRITE]),
    null,
    'a decision row written by the operator themselves was taken for a second person',
  )
})

test('a self-confirmed row says the operator confirmed it themselves, never a second person', () => {
  const rows = [SELF_CONFIRM_DECISION, SELF_CONFIRM_WRITE]
  const approver = six.approverOf(SELF_CONFIRM_WRITE, rows)
  const answers = six.composeSix({
    row: SELF_CONFIRM_WRITE,
    callerName: 'Audit Operator',
    effect: null,
    proposal: null,
    recorded: null,
    approverName: approver ? 'Audit Operator' : '',
    approverRowId: approver ? approver.id : null,
    hostNowName: '',
    recordState: '',
    mask,
    resultWord: 'Executed',
    resultMeaning: 'It really happened; the write is in the system',
    t,
    te,
  })
  const confirmation = answers.find((a) => a.key === 'confirmation')
  assert.equal(confirmation.answered, true)
  assert.equal(confirmation.text, `Audit Operator ${t('keelbase.sixQ.confirmSelf')}`)
  assert.ok(
    !confirmation.text.includes(t('keelbase.sixQ.confirmSecondPerson')),
    'a self-confirmed write is still called a second-person approval',
  )
  assert.ok(
    !confirmation.text.includes(t('keelbase.sixQ.confirmSourceRow', { n: 7 })),
    'a self-confirmed write still points at its own approval row',
  )
  assert.deepEqual(six.leaksIn(confirmation.text), [])
})

test('the basis names the policy revision the row recorded, and the role is never borrowed', () => {
  // The product review's minimal fix (11-29 minutes §6.3 ruling 4): role / policy revision / decision
  // position. The revision is read from this row's own `authorization.policy.revision`; the approver's
  // role is recorded nowhere (the row records the caller's `role_allowed` check), so it says "not
  // recorded" rather than borrowing the caller's check.
  //
  // 产品评审批下来的最小修复（11-29 纪要 §6.3 裁决 4）：角色 / 策略版本 / 裁决位。策略版本读这一行自己记下的
  // `authorization.policy.revision`；批准人的角色**没有任何一行记下**（审计行记的是发起方那次调用的
  // `role_allowed` 检查），故那一项写「未记录」，不拿发起方的检查去顶。
  const row = {
    ...WRITE_ROW,
    authorization: JSON.stringify({
      riskLevel: 'R4',
      riskStrategy: 'human_approval',
      requiresConfirmation: true,
      checks: [{ name: 'role_allowed', ok: true }],
      policy: { revision: 'ab12cd34ef56' },
    }),
  }
  const answers = six.composeSix({
    row,
    callerName: 'KeelBase',
    effect: null,
    proposal: null,
    recorded: null,
    approverName: 'Audit Approver',
    hostNowName: '',
    recordState: '',
    mask,
    resultWord: 'Executed',
    resultMeaning: 'It really happened; the write is in the system',
    t,
    te,
  })
  const confirmation = answers.find((a) => a.key === 'confirmation')
  assert.match(
    confirmation.text,
    new RegExp(`${t('keelbase.sixQ.basisPolicy')} ab12cd34ef56`),
    `the recorded policy revision is not shown: ${confirmation.text}`,
  )
  assert.match(
    confirmation.text,
    new RegExp(`${t('keelbase.sixQ.basisApproverRole')} ${t('keelbase.sixQ.basisUnrecorded')}`),
    'the approver role is not marked as not recorded',
  )
  assert.match(confirmation.text, new RegExp(`${t('keelbase.sixQ.basisRiskLevel')} R4`))
  assert.deepEqual(six.leaksIn(confirmation.text), [])
})

test('a blocked write states the basis it was blocked on', () => {
  const answers = six.composeSix({
    row: {
      ...WRITE_ROW,
      outcome: 'blocked',
      isError: true,
      detail: 'delete_project blocked (risk_policy) · intended object #12',
      tool: 'delete_project',
      authorization: JSON.stringify({
        riskLevel: 'R5',
        riskStrategy: 'block',
        requiresConfirmation: true,
        checks: [{ name: 'risk_policy', ok: false }],
        policy: { revision: 'ab12cd34ef56' },
      }),
    },
    callerName: 'KeelBase',
    effect: null,
    proposal: null,
    recorded: null,
    hostNowName: '',
    recordState: '',
    mask,
    resultWord: 'Blocked',
    resultMeaning: 'A risk policy stopped it before anyone was asked',
    t,
    te,
  })
  const confirmation = answers.find((a) => a.key === 'confirmation')
  assert.equal(confirmation.answered, true)
  assert.equal(
    confirmation.text,
    `${t('keelbase.sixQ.confirmBlocked')} · ${t('keelbase.sixQ.confirmBasis')}`
      + [
        `${t('keelbase.sixQ.basisRiskLevel')} R5`,
        `${t('keelbase.sixQ.basisStrategy')} ${t('keelbase.sixQ.strategyBlock')}`,
        `${t('keelbase.sixQ.basisPolicy')} ab12cd34ef56`,
      ].join(' · '),
    `the blocked cell does not say what blocked it: ${confirmation.text}`,
  )
  assert.deepEqual(six.leaksIn(confirmation.text), [])
})

test('a basis with no authorization says it is not recorded', () => {
  assert.equal(
    six.basisLine({ row: { authorization: null }, gate: 'approval', t }),
    `${t('keelbase.sixQ.confirmBasis')}${t('keelbase.sixQ.basisUnrecorded')}`,
  )
  assert.equal(six.basisLine({ row: WRITE_ROW, gate: 'auto', t }), null, 'an auto row must not grow a basis')
  assert.equal(six.basisLine({ row: WRITE_ROW, gate: 'confirm', t }), null, 'a self-confirmed row must not grow a basis')
})

test('with no paired approver the approval row still says the row does not record who', () => {
  const answers = six.composeSix({
    row: WRITE_ROW,
    callerName: 'KeelBase',
    effect: null,
    proposal: null,
    recorded: null,
    approverName: '',
    hostNowName: '',
    recordState: '',
    mask,
    resultWord: 'Executed',
    resultMeaning: 'It really happened; the write is in the system',
    t,
    te,
  })
  const confirmation = answers.find((a) => a.key === 'confirmation')
  assert.equal(confirmation.answered, false, 'an unpaired approval row must not be answered from elsewhere')
  // The basis is still read from the row itself; only the person is unrecorded.
  // 依据仍读这一行自己；缺的只是那个人。
  assert.equal(
    confirmation.text,
    `${t('keelbase.sixQ.confirmApprovalUnrecorded')} · ${t('keelbase.sixQ.confirmBasis')}`
      + [
        `${t('keelbase.sixQ.basisRiskLevel')} R4`,
        `${t('keelbase.sixQ.basisStrategy')} ${t('keelbase.sixQ.strategyApproval')}`,
        `${t('keelbase.sixQ.basisApproverRole')} ${t('keelbase.sixQ.basisUnrecorded')}`,
        `${t('keelbase.sixQ.basisPolicy')} ${t('keelbase.sixQ.basisUnrecorded')}`,
      ].join(' · '),
  )
})

// ── D-6: the decision row's own fifth question ─────────────────────────────────────────────────────
// ── D-6：裁决行自己的第五问 ─────────────────────────────────────────────────────────────────────────
test('a decision row answers ⑤ with its own decider, not a bare —', () => {
  // Expanding `#29` (approved), the reader saw the approver under "who" while the fifth question was a
  // bare `—`. A decision row **is** that decision: the fifth question names its own decider and says the
  // row is the decision.
  //
  // 读者展开 `#29`（已批准）时，列表「谁」写着批准人，而第五问是一个 `—`。裁决行**就是**那次裁决：
  // 第五问点名同一行的裁决人，并说明这一行本身就是裁决。
  const answers = six.composeSix({
    row: DECISION_ROW,
    callerName: 'Audit Approver',
    effect: null,
    proposal: null,
    recorded: null,
    hostNowName: '',
    recordState: '',
    mask,
    resultWord: 'Approved',
    resultMeaning: 'A person approved it, so it will run',
    t,
    te,
  })
  const confirmation = answers.find((a) => a.key === 'confirmation')
  assert.equal(confirmation.answered, true, 'the decision row still leaves the fifth question unanswered')
  assert.equal(
    confirmation.text,
    `Audit Approver ${t('keelbase.sixQ.confirmDecisionApproved')}`,
    `the decision row does not name its own decider: ${confirmation.text}`,
  )
  assert.doesNotMatch(confirmation.text, /^\s*—\s*$/, 'the cell is still an unexplained marker')
  assert.deepEqual(six.leaksIn(confirmation.text), [], 'the decision answer leaks an internal name')
})

// ── G3: `follow_up` and `pm_project` have business words ───────────────────────────────────────────
// ── G3：`follow_up` 与 `pm_project` 有业务名 ─────────────────────────────────────────────────────
test('follow_up and pm_project carry business words, and an unknown kind still says so', () => {
  assert.equal(te('keelbase.record.follow_up'), true, 'follow_up has no business word')
  assert.equal(t('keelbase.record.follow_up'), 'Sample follow-up')
  assert.equal(te('keelbase.record.pm_project'), true, 'pm_project has no business word')
  assert.equal(t('keelbase.record.pm_project'), 'Project')
  assert.equal(
    te('keelbase.record.some_future_type'),
    false,
    'a kind with no word must stay unknown rather than borrowing one',
  )
})
