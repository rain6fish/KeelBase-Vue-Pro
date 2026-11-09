// SPDX-License-Identifier: Apache-2.0

// 待第二人批准的 R4 行，**是谁发起的** —— 读侧配对，纯函数，不依赖 Vue、也不发请求，故可以当测试直接跑。
//
// 队列投影（`my-confirmation-item` v2）不带发起人 id：契约 schema 是 `additionalProperties: false`，加一个
// 字段就是契约变更，比这一片能顺手做的重。但这次挂起在审计链上留下了自己的行 —— 运行时的引擎在扣下 R4 时
// 写一行 `tool_call/pending`，`detail` 是「<工具> awaiting a second person」，`user_id` 就是发起人。
// 所以这里按**同一条**已被接受的配对规则把它找出来：同一工具、五秒之内、恰好一个候选。
//
// 为什么 `detail` 也是判据。同一个端点也会为「本人确认」的待决写一行 `tool_call/pending`，句末是
// `pending confirmation` 而不是 `awaiting a second person`（两串都在 0.1.17 的引擎里）。只有后者才是
// 第二人批准那一档；把前者配进来，就是把一次「等你本人」说成「某人请你批」。
//
// 配不上（没有、不止一个、或行上的时刻读不出来）就回 `null`，调用方那一格明说「这一窗里定不出发起人」，
// **绝不**点一个猜的名字 —— 与 `approverOf` 对批准人的规矩是同一条。
//
// Who **initiated** a pending R4 row — a read-side join, as pure functions with no Vue and no request, so it
// can be run as a test.
//
// The queue projection (`my-confirmation-item` v2) carries no initiator id: the contract schema is
// `additionalProperties: false`, and adding a field is a contract change — heavier than this slice. But
// holding the row left its own row on the audit chain: when the runtime's engine holds an R4 call it writes
// a `tool_call/pending` row whose `detail` is "<tool> awaiting a second person" and whose `user_id` is the
// initiator. So this finds it with the **same** pairing rule already accepted elsewhere: same tool, within
// five seconds, exactly one candidate.
//
// Why `detail` is part of the criterion. The same endpoint also writes a `tool_call/pending` row for an
// "immediate" hold, whose sentence ends in `pending confirmation` rather than `awaiting a second person`
// (both strings live in 0.1.17's engine). Only the latter is the second-person tier; pairing the former in
// would report a "waiting for you" row as "someone asks you to approve this".
//
// No match (none, more than one, or an unreadable timestamp) returns `null`, and the caller's cell says
// "the requester is not determinable from this window" rather than naming a guess — the same rule
// `approverOf` already applies to the approver.

/** The window every two-trail pairing uses — five seconds, as the ledger, the audit page and YD-45 do. */
/** 所有两条轨配对用的窗口 —— 五秒，与台账、审计页、YD-45 同一条。 */
export const PAIR_WINDOW_MS = 5000

/** The runtime's own sentence for a hold that waits for a second person (0.1.17, `GovernedExecutionEngine`). */
/** 运行时对「等第二个人」的扣下自己写的那句话（0.1.17，`GovernedExecutionEngine`）。 */
export const AWAITING_SECOND_PERSON = 'awaiting a second person'

/** Yudao's super administrator role code — the host's own definition of an administrator. */
/** 芋道的超级管理员角色码 —— 宿主自己对「管理员」的定义。 */
export const SUPER_ADMIN_ROLE = 'super_admin'

/** The seed administrator id, kept as a fallback exactly as `YudaoAdministrator` keeps it. */
/** 种子管理员 id，作回落保留，与 `YudaoAdministrator` 同一条。 */
export const SEED_ADMIN_ID = 1

/**
 * 这个调用方在本宿主算不算管理员：角色里有芋道的超级管理员，或者就是种子管理员（id 1）。读不出来时
 * 收窄成「不是」—— 与 `YudaoAdministrator` 的口径一致，故前端这道判据不会比服务端更宽。
 *
 * 它只决定**取不取**全局队列、**画不画**这张卡；服务端仍是权威，`GET /ai/confirmations` 对普通用户答 403。
 *
 * Whether this caller is an administrator here: the host's super administrator role, or the seed
 * administrator (id 1). An unanswerable read narrows to "no" — the same rule as `YudaoAdministrator`, so the
 * client predicate is never wider than the server's. It only decides whether the global queue is fetched and
 * the card drawn; the server remains the authority and answers 403 to an ordinary user.
 */
export function isAdministrator(roles, userId) {
  if (Array.isArray(roles) && roles.includes(SUPER_ADMIN_ROLE)) return true
  if (userId === null || userId === undefined || userId === '') return false
  return String(userId) === String(SEED_ADMIN_ID)
}

/**
 * 这条待批的确认记录，发起人是审计链上哪一行的那个人。命中时回 `{ userId, row }`，其中 `userId`
 * 已转成字符串（页面拿它与当前用户比）；没有、多个、或时刻读不出来时回 `null`。
 *
 * The initiator of this pending confirmation, as read off the audit chain. A hit returns
 * `{ userId, row }` with `userId` already a string (the page compares it with the current user); no
 * candidate, several, or an unreadable timestamp returns `null`.
 */
export function pendingInitiatorOf(confirmation, auditRows, windowMs = PAIR_WINDOW_MS) {
  if (!confirmation || !Array.isArray(auditRows)) return null
  const tool = confirmation.toolName ?? null
  if (!tool) return null
  const at = Date.parse(confirmation.createdAt)
  if (Number.isNaN(at)) return null
  const near = auditRows.filter((row) => {
    if (!row || row.action !== 'tool_call' || row.outcome !== 'pending') return false
    if ((row.tool ?? null) !== tool) return false
    if (!String(row.detail ?? '').includes(AWAITING_SECOND_PERSON)) return false
    if (row.userId === null || row.userId === undefined || row.userId === '') return false
    const when = Date.parse(row.createdAt)
    return !Number.isNaN(when) && Math.abs(when - at) <= windowMs
  })
  return near.length === 1 ? { userId: String(near[0].userId), row: near[0] } : null
}
