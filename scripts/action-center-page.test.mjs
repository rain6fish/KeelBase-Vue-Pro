// SPDX-License-Identifier: Apache-2.0
//
// F-18: when an action is held, the reader must see why and which step it stopped at. All four pieces
// rest on fields the runtime already returns and the pages never drew, so this gate pins that those
// fields are read and rendered — not a new contract: the decided rows are fetched (the page used to
// ask for pending only), the pending row explains itself, the decision response decides what is
// reported, and the audit/trace pages draw the basis and the record line. Run with:
//
//     node --test scripts/action-center-page.test.mjs
//
// F-18：被扣时读者要看得到「原因」与「卡在哪一步」。这四块都由**运行时已经返回、页面此前没画**的字段
// 支撑，所以门禁钉的是「这些字段真的被读、被画」而不是新契约：
//
//   ① 最近裁决：`mine()` 不带 status 取回已裁决的行（页面过去只取 pending，判决一落就消失）；
//   ② 待决行：一句「为什么需要你确认」+「停在第几步」+只读角色为何没有按钮；
//   ③ 裁决响应：`ok/success/message` 决定提示语（失败不再显示「已批准」）；
//   ④ 审计页 `authorization.checks`、轨迹页 `detail`。
//
// 运行：node --test scripts/action-center-page.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const read = (p) => readFileSync(join(ROOT, p), 'utf8')

const actionCenter = read('keelbase-ui/host-overlay/src/views/keelbase/governance/ActionCenterPage.vue')
const assistantPanel = read('keelbase-ui/host-overlay/src/views/keelbase/assistant/AssistantPanel.vue')
const auditChain = read('keelbase-ui/host-overlay/src/views/keelbase/governance/AuditChainPage.vue')
const trace = read('keelbase-ui/host-overlay/src/views/keelbase/governance/ConversationTracePage.vue')
const api = read('keelbase-ui/host-overlay/src/keelbase/governanceApi.ts')
const runtime = read('keelbase-ui/host-overlay/src/keelbase/runtime.ts')
const patch = read('keelbase-ui/host-patches/0002-governance-ui.patch')

test('the recent-decisions list asks for decided rows and drops the pending ones', () => {
  assert.match(
    actionCenter,
    /Promise\.allSettled\(\[confirmationApi\.mine\('pending'\),\s*confirmationApi\.mine\(\)\]\)/,
    'the two reads no longer settle independently — a history failure would empty the pending card',
  )
  assert.match(
    actionCenter,
    /if \(waiting\.status === 'fulfilled'\)/,
    'the pending half is no longer filled only from its own result',
  )
  assert.match(
    actionCenter,
    /\.filter\(\(r\) => r\.status !== 'pending'\)/,
    'the decided list no longer excludes rows the pending card already shows',
  )
})

test('a pending row says why it needs a person, which step it stopped at, and why a read-only role has no buttons', () => {
  assert.match(actionCenter, /reasonText\(c\)/, 'the pending row no longer explains why it is held')
  assert.match(actionCenter, /stepLine\(c\)/, 'the pending row no longer says which step it stopped at')
  assert.match(actionCenter, /keelbase\.actionCenter\.readOnlyNote/, 'a read-only role gets no explanation')
})

test('the decision response decides what is reported — a failed write is not reported as approved', () => {
  assert.match(actionCenter, /res\?\.ok === false/, 'a decision the server did not take is no longer distinguished')
  assert.match(actionCenter, /res\?\.success === false/, 'a failed execution is no longer distinguished')
  assert.match(actionCenter, /approvedNotRun/, 'the failed-execution message is gone')
})

// U2: the second approval of an R4 write. `/ai/my/confirmations` answers `mode=immediate` only, which is why
// a pending R4 row was invisible in everyone's action centre. This card reads the global queue, and reads it
// **only when an administrator is signed in** — the request an ordinary user or audit reader would get a 403
// for is never made, and their refresh is never turned into an error toast.
//
// U2：R4 的第二次批准。`/ai/my/confirmations` 只答 `mode=immediate`，故待批的 R4 行过去在任何人的
// 行动中心里都看不到；这张卡读全局队列，且**只在管理员登录时**读 —— 普通用户/审计读者吃 403 的那次请求
// 根本不该发出去，也不该把人家的刷新变成一条报错。
test('the second-approver card reads the global queue behind the administrator predicate and filters to pending approvals', () => {
  assert.match(actionCenter, /confirmationApi\.listAll\(/, 'the card no longer reads the global confirmation queue')
  assert.match(actionCenter, /if \(!isAdmin\.value \|\| approvalLoading\.value\) return/, 'the queue read is no longer behind the administrator predicate')
  assert.match(
    actionCenter,
    /c\.mode === 'approval' && c\.status === 'pending'/,
    'the queue is no longer filtered to pending approval rows',
  )
  assert.match(actionCenter, /status === 403/, 'a refused queue read is no longer put away without a toast')
})

test('the second-approver card pairs the initiator or says it cannot, and masks the name', () => {
  assert.match(actionCenter, /initiatorOf\(c, rows\)/, 'the queue row is no longer paired with its pending audit row')
  assert.match(actionCenter, /resolveCallerNames\(Object\.values\(joined\)/, 'the initiator name is never resolved through the host directory')
  assert.match(actionCenter, /maskTitle\(name\)/, 'the initiator name is no longer masked')
  assert.match(actionCenter, /initiatorUnknown/, 'the honest fallback is gone — a guess may be drawn instead')
})

test('the second-approver decision goes to approveBy and branches on the execution outcome', () => {
  assert.match(actionCenter, /confirmationApi\.approveBy\(/, 'the second approval no longer calls approve-by')
  assert.match(actionCenter, /status === 'executed'/, 'an executed approval is no longer recognised')
  assert.match(actionCenter, /status === 'declined'/, 'a decline is no longer recognised')
  assert.match(actionCenter, /status === 'error' \|\| status === 'blocked'/, 'a refusal is no longer distinguished from success')
  assert.match(actionCenter, /approvalUnknown/, 'an unknown outcome is no longer reported as itself')
  assert.match(api, /approveBy: \(token: string, decision: 'approve' \| 'decline'\)/, 'the API no longer offers approve-by')
  assert.match(api, /\/ai\/confirmations\/\$\{encodeURIComponent\(token\)\}\/approve-by/, 'the approve-by path is gone')
  assert.ok(api.includes('export interface ExecutionOutcome'), 'the runtime record is no longer declared as ExecutionOutcome')
})

test('both locale dictionaries carry every U2 key', () => {
  const [en, zh] = patch.split('diff --git a/src/locales/zh-CN.ts')
  assert.ok(zh, 'the Chinese locale hunk is gone')
  const keys = (segment) =>
    new Set([...segment.matchAll(/^\+\s+([A-Za-z_$][\w$]*):/gm)].map((m) => m[1]))
  const enKeys = keys(en)
  const zhKeys = keys(zh)
  const required = [
    'approvalTitle', 'approvalCount', 'approvalHint',
    'initiatorLabel', 'initiatorNamed', 'initiatorIdOnly', 'initiatorUnknown',
    'approvalOwnRow', 'approvalExecuted', 'approvalDeclined', 'approvalRefused',
    'approvalUnknown', 'approvalFailed', 'approvalScanBound',
    'historyApproverNote', 'historyApproverUnread',
  ]
  for (const key of required) {
    assert.ok(enKeys.has(key), `en.ts is missing ${key}`)
    assert.ok(zhKeys.has(key), `zh-CN.ts is missing ${key}`)
  }
})

test('the audit page draws the checks the runtime already records on the row', () => {
  assert.match(auditChain, /checksOf\(row\)/, 'the expansion no longer reads authorization.checks')
  assert.match(auditChain, /checkText\(c\.name\)/, 'check names are no longer rendered from their own key')
  assert.match(
    auditChain,
    /typeof raw !== 'string'/,
    'the basis stored as a JSON string is no longer parsed — this host sends exactly that shape',
  )
  assert.ok(
    api.includes('authorization?: AuthorizationBasis | string | null'),
    'the audit row type no longer declares the authorization basis',
  )
})

test('the trace page draws the runtime record line for a failed step', () => {
  assert.match(trace, /s\.detail && s\.success === false/, 'the trace step no longer draws its record line')
  assert.match(trace, /keelbase\.trace\.detailLine/, 'the record line is no longer labelled')
  assert.ok(api.includes('detail?: string | null'), 'the trace step type no longer declares detail')
})

test('both locale dictionaries carry every F-18 key', () => {
  const [en, zh] = patch.split('diff --git a/src/locales/zh-CN.ts')
  assert.ok(zh, 'the Chinese locale hunk is gone')
  const keys = (segment) =>
    new Set([...segment.matchAll(/^\+\s+([A-Za-z_$][\w$]*):/gm)].map((m) => m[1]))
  const enKeys = keys(en)
  const zhKeys = keys(zh)
  const required = [
    'reasonImmediate', 'reasonApproval', 'reasonRun',
    'stepConfirm', 'stepExecute', 'stepLedger', 'stepHere', 'stepWaitingYou', 'stepWaitingOther',
    'stepRunning', 'stepFailed',
    'historyTitle', 'historyCount', 'historyEmpty', 'historyHint',
    'stepReached', 'reasonLabel', 'decidedLabel',
    'outcomeApproved', 'outcomeDeclined', 'outcomeTimeout', 'outcomeExecuted', 'outcomeFailed',
    'approvedNotRun', 'approvedNotRunUnknown', 'unknownReason', 'executedOk', 'approvedNoResult',
    'readOnlyNote', 'notHereNote',
    'colChecks', 'checkPassed', 'checkFailed', 'checksNote', 'checkUnregistered',
    'maskedNote', 'maskedNoteHostLog',
    'risk_policy', 'tool_enabled', 'role_allowed', 'feature_flag', 'admin_only', 'agent_read_only',
    'detailLine',
  ]
  for (const key of required) {
    assert.ok(enKeys.has(key), `en.ts is missing ${key}`)
    assert.ok(zhKeys.has(key), `zh-CN.ts is missing ${key}`)
  }
})

test('the masking note does not contradict the host leg beside it', () => {
  // The sixth reader's recheck (D-10, 2026-11-11): the target cell said "this console does not print what
  // a record is about" while the business leg in the same drawer printed the full name. That leg is the
  // host's own log (`YD-T18` / `D50`) and its scope is the host's, so the note may only speak for itself:
  // the record name is masked, and the host log below is shown under the host's read permission.
  //
  // 2026-11-11 第六位读者复验（D-10）：目标格写「本控制台不打印记录的内容」，同一个抽屉下方的业务腿
  // 却把全名 `SixthReaderFormal 20261111` 印了出来。业务腿是**宿主自己的日志**（`YD-T18` / `D50`），
  // 谁能读由宿主说；故目标格那句话只能说自己：记录名已掩码，下方宿主日志按宿主的读权限显示。
  assert.doesNotMatch(actionCenter, /keelbase\.effects\.maskedNote'/, 'the action center still uses the leg-blind note')
  assert.match(actionCenter, /keelbase\.effects\.maskedNoteHostLog/, 'the action center no longer names the host leg')
  assert.match(actionCenter, /maskTitle\(row\.targetTitle\)/, 'the record name is no longer masked')
  assert.match(actionCenter, /prop="action"/, 'the business leg no longer draws the host row it is describing')

  assert.doesNotMatch(patch, /does not print what a record is about/, 'the English note still promises the console prints nothing')
  assert.doesNotMatch(patch, /本控制台不打印记录的内容/, 'the Chinese note still promises the console prints nothing')
  assert.match(
    patch,
    /maskedNoteHostLog: '\(record name masked; the host log below is shown under the host\\'s read permission\)'/,
    'the English host-leg note is gone',
  )
  assert.match(
    patch,
    /maskedNoteHostLog: '（记录名已掩码；下方宿主业务日志按宿主的读权限显示）'/,
    'the Chinese host-leg note is gone',
  )
  assert.match(patch, /maskedNote: '\(record name masked\)'/, 'the ledger page lost its neutral note')
  assert.match(patch, /maskedNote: '（记录名已掩码）'/, 'the ledger page lost its neutral Chinese note')
})

test('the business-leg hint promises the word the cell writes, not a blank cell', () => {
  // N6 gap #8 (2026-11-22): the hint promised a blank cell where the host logged nobody, while `whoText`
  // writes "not recorded" — a reader told to look for a blank finds two words, as if the two were
  // different states. The hint now names the words the cell actually writes, the id-only case included,
  // so the copy and the code can no longer drift apart.
  //
  // N6 缺口 #8（2026-11-22）：提示语说「宿主没记的行如实留空」，而 `whoText` 在无人可认时写的是「未记录」——
  // 读者照提示去找空白格，看到的却是两个字，像是两种状态。提示语现在明写格子真的会写的词，
  // 「只记了编号」那一档也一并说了，两处不再各说各的。
  assert.match(
    actionCenter,
    /if \((?:row\.userId|id) === null \|\| (?:row\.userId|id) === undefined\) return t\('keelbase\.audit\.userUnrecorded'\)/,
    'a business-log row with no caller no longer says so',
  )
  assert.doesNotMatch(patch, /a row it logged with nobody stays blank/, 'the English hint still promises a blank cell')
  assert.doesNotMatch(patch, /它没记的行如实留空/, 'the Chinese hint still promises a blank cell')
  assert.match(
    patch,
    /a row it logged with no caller says "not recorded", and one that kept only an id says "name not recorded" — never a dash or a bare id\.'/,
    'the English hint no longer names the words the cell writes',
  )
  assert.match(
    patch,
    /它没记人时写「未记录」，只记了编号时写「姓名未记录」—— 不拿破折号或裸编号冒充。'/,
    'the Chinese hint no longer names the words the cell writes',
  )
})

test('a failed runtime envelope is an error, not data', () => {
  // Measured on the real stack: the host answers a failed decision as HTTP 200 with
  // `{code:500,data:null,msg:'系统异常'}`. Unwrapping that without checking the code handed the page
  // `null`, and it announced "approved" for a write the server had refused.
  //
  // 真栈实测：宿主把一次失败的裁决答成 HTTP 200 + `{code:500,data:null,msg:'系统异常'}`。不看码就拆信封
  // 会把 `null` 交给页面，于是它对一次服务端已拒绝的写宣布了「已批准」。
  assert.match(runtime, /ENVELOPE_OK_CODES/, 'the accepted success codes are no longer declared')
  assert.match(
    runtime,
    /if \(!ENVELOPE_OK_CODES\.has\(p\.code\)\)/,
    'a non-success envelope code is no longer rejected',
  )
  assert.match(actionCenter, /keelbase\.actionCenter\.approvedNoResult/, 'an empty answer is no longer reported honestly')
  assert.match(
    assistantPanel,
    /t\('keelbase\.assistant\.panel\.decisions\.approvedNoAnswer'\)/,
    'the assistant panel no longer reads the approved-without-result message',
  )
  assert.match(
    patch,
    /approvedNoAnswer: '已批准，但没有拿到执行结果。'/,
    'the approved-without-result message no longer stops short of claiming success',
  )
})

test('the page no longer reports "approved" before the server answered', () => {
  // The old code awaited the decision and then unconditionally announced success; a failure left the
  // reader with "approved" and no row. Pin the absence of that shape.
  //
  // 旧写法是：等裁决返回，然后无条件宣布成功 —— 失败时读者只看到「已批准」，而台账里什么都没有。
  assert.doesNotMatch(
    actionCenter,
    /await confirmationApi\.decide\([^)]*\)\s*\n\s*ElMessage\.success\(t\(decision === 'approve'/,
    'the unconditional "approved" announcement is back',
  )
})

test('the effect-audit read is retired until the runtime serves it, and the expansion says why', () => {
  // W11 (2026-12-07): `GET /ai/my/tool-effects/{id}/audit` has no mapping in the runtime this
  // console calls (KeelBase4J) at any head; the only same-named route is in the legacy NestJS
  // server, which this console does not call. So the expansion either met the SPA fallback or a
  // 404. The page must not send a call that cannot succeed; it says the face is not served yet.
  // Restoring the six answers waits on KeelBase4J shipping the route.
  //
  // W11（2026-12-07）：`GET /ai/my/tool-effects/{id}/audit` 在本控制台所调的运行时（KeelBase4J）
  // 的任何 head 上都没有映射；家族里唯一一条同名路由在旧的 NestJS 服务端，本控制台并不调它。
  // 故展开时要么撞上 SPA 兜底、要么 404。页面不得再发一次注定失败的调用，而是说明这条读面尚未提供；
  // 恢复六问要等 KeelBase4J 把这条路由发出来。
  assert.doesNotMatch(actionCenter, /effectApi\.audit\(/, 'the retired audit read is called again')
  assert.doesNotMatch(api, /\/ai\/my\/tool-effects\/\$\{id\}\/audit/, 'the dead scoped audit read is back in the API')
  assert.doesNotMatch(actionCenter, /composeSix\(/, 'the six answers are composed from evidence the page cannot read')
  assert.doesNotMatch(actionCenter, /approverOf\(/, 'the approver pairing still assumes the audit read')
  assert.match(actionCenter, /keelbase\.sixQ\.unserved/, 'the expansion no longer explains why the answers are empty')
  assert.doesNotMatch(actionCenter, /audit\/answers/, 'an ordinary caller is sent to the audit export')
})

test('目标那一格问宿主要名字，答不上时说「未登记名称」', () => {
  // The runtime's `targetTitle` recognises only its own sample domain's follow-ups
  // (`EffectController.target()` matches `result_type='follow_up'` and nothing else), so a customer or
  // contract row's target cell used to carry `— #1`. The cell now asks the host's narrow read face
  // (`record-names`) per row, and when the host cannot answer it **says** "name not registered" instead of
  // drawing a dash over "never asked".
  //
  // 运行时的 `targetTitle` 只认它自己样例域的跟进记录（`EffectController.target()` 只匹配
  // `result_type='follow_up'`），故客户、合同这些行的「目标」格过去只剩「— #1」。这一格现在按行问宿主那条
  // 窄读面（`record-names`）；宿主答不上时**明说**「未登记名称」，而不是把「没问」画成一个破折号。
  assert.match(actionCenter, /import \{ resolveRecordNames \}/, 'the page no longer asks the host for record names')
  assert.match(actionCenter, /resolveRecordNames\(res\.items\.map/, 'the ledger is drawn without asking the host')
  assert.match(actionCenter, /\{\{ targetText\(row\) \}\}/, 'the target cell no longer goes through targetText')
  assert.doesNotMatch(actionCenter, /\{\{ maskTitle\(row\.targetTitle\) \}\}/, 'the dash-only target cell is back')
  assert.match(patch, /targetUnnamed: '未登记名称'/, 'the Chinese fallback word is gone')
  assert.match(patch, /targetUnnamed: 'name not registered'/, 'the English fallback word is gone')
})
