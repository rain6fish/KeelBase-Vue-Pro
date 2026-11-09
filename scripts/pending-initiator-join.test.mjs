// SPDX-License-Identifier: Apache-2.0
//
// U2：待第二人批准的 R4 行「是谁发起的」，只能从审计链上那一行 `tool_call/pending` 配出来。这里钉住那条
// 配对的四个方向：恰好一个候选 ⇒ 点名；没有、多个、结局不对（本人确认的那一档）、工具不同、或时刻读不出来
// ⇒ 明说定不出来，绝不猜。另钉住管理员判据与 `YudaoAdministrator` 同口径（超级管理员角色，或种子 id 1）。
//
// U2: "who initiated" a pending R4 row can only be paired out of its `tool_call/pending` audit row. This
// pins the four directions of that rule: exactly one candidate ⇒ name it; none, several, the wrong outcome
// (the immediate tier), a different tool, or an unreadable timestamp ⇒ say it cannot be determined, never
// guess. It also pins the administrator predicate to `YudaoAdministrator`'s own rule (the super
// administrator role, or the seed id 1).
//
//     node --test scripts/pending-initiator-join.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'

import {
  isAdministrator,
  pendingInitiatorOf,
  PAIR_WINDOW_MS,
} from '../keelbase-ui/host-overlay/src/keelbase/pendingJoin.mjs'

const T0 = '2026-11-08T10:00:00.000Z'

/** One confirmation row as the queue projection answers it. / 一行确认记录，按队列投影的形状。 */
const confirmation = (overrides = {}) => ({
  token: 'tok-1',
  toolName: 'escalate_customer',
  mode: 'approval',
  status: 'pending',
  createdAt: T0,
  ...overrides,
})

/**
 * One audit row. The default is the R4 hold the engine writes: `tool_call` / `pending` and a sentence that
 * ends in "awaiting a second person".
 *
 * 一行审计行。默认就是引擎对 R4 扣下写的那一行：`tool_call` / `pending`，句末是「awaiting a second person」。
 */
const auditRow = (overrides = {}) => ({
  id: 1,
  action: 'tool_call',
  outcome: 'pending',
  tool: 'escalate_customer',
  userId: '7',
  detail: 'escalate_customer awaiting a second person',
  createdAt: T0,
  isError: false,
  ...overrides,
})

test('U2: exactly one matching hold names its initiator', () => {
  const hit = pendingInitiatorOf(confirmation(), [auditRow()])
  assert.ok(hit, 'a single matching tool_call/pending row was not paired')
  assert.equal(hit.userId, '7')
  assert.equal(hit.row.id, 1)
})

test('U2: no candidate says it cannot be determined', () => {
  assert.equal(pendingInitiatorOf(confirmation(), []), null)
  assert.equal(pendingInitiatorOf(confirmation(), [auditRow({ tool: 'something_else' })]), null)
})

test('U2: the immediate tier is not taken for the second-person tier', () => {
  // The same endpoint writes `<tool> pending confirmation` for a hold that waits for the caller himself;
  // pairing that in would report a "waiting for you" row as "someone asks you to approve this".
  // 同一个端点也会为「等本人」写 `<tool> pending confirmation`；把它配进来，就是把「等你本人」说成「某人请你批」。
  const immediate = auditRow({ detail: 'escalate_customer pending confirmation' })
  assert.equal(pendingInitiatorOf(confirmation(), [immediate]), null)
})

test('U2: several candidates are ambiguous, not a vote', () => {
  const a = auditRow({ id: 1, userId: '7' })
  const b = auditRow({ id: 2, userId: '8', createdAt: '2026-11-08T10:00:02.000Z' })
  assert.equal(pendingInitiatorOf(confirmation(), [a, b]), null)
})

test('U2: a row outside the five-second window is not paired', () => {
  const late = auditRow({ createdAt: '2026-11-08T10:00:06.000Z' })
  assert.equal(pendingInitiatorOf(confirmation(), [late]), null)
  const edge = auditRow({ createdAt: '2026-11-08T10:00:05.000Z' })
  assert.ok(pendingInitiatorOf(confirmation(), [edge]), 'the window boundary is inclusive')
  assert.equal(PAIR_WINDOW_MS, 5000)
})

test('U2: wrong action or outcome is not an initiator', () => {
  assert.equal(pendingInitiatorOf(confirmation(), [auditRow({ action: 'tool_confirmation' })]), null)
  assert.equal(pendingInitiatorOf(confirmation(), [auditRow({ outcome: 'executed' })]), null)
})

test('U2: a hold with no user is not an initiator', () => {
  assert.equal(pendingInitiatorOf(confirmation(), [auditRow({ userId: null })]), null)
  assert.equal(pendingInitiatorOf(confirmation(), [auditRow({ userId: '' })]), null)
})

test('U2: an unreadable timestamp cannot be paired', () => {
  assert.equal(pendingInitiatorOf(confirmation({ createdAt: 'not a time' }), [auditRow()]), null)
  assert.equal(pendingInitiatorOf(confirmation(), [auditRow({ createdAt: 'not a time' })]), null)
})

test('U2: missing inputs answer null rather than throw', () => {
  assert.equal(pendingInitiatorOf(null, [auditRow()]), null)
  assert.equal(pendingInitiatorOf(confirmation(), null), null)
  assert.equal(pendingInitiatorOf(confirmation({ toolName: null }), [auditRow()]), null)
})

test('U2: the administrator predicate follows YudaoAdministrator', () => {
  // The server's own rule: the super administrator role, or the seed id 1; anything unreadable narrows.
  // 服务端自己的规则：超级管理员角色，或种子 id 1；读不出来就收窄。
  assert.equal(isAdministrator(['super_admin'], 2), true)
  assert.equal(isAdministrator(['common', 'super_admin'], 2), true)
  assert.equal(isAdministrator([], 1), true)
  assert.equal(isAdministrator(['common', 'tenant_admin'], 2), false)
  assert.equal(isAdministrator(['audit_reader'], 2), false)
  assert.equal(isAdministrator(null, null), false)
  assert.equal(isAdministrator(undefined, undefined), false)
})
