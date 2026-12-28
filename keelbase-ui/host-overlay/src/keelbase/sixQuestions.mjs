// SPDX-License-Identifier: Apache-2.0

// The **display composition** behind "does one operation answer the six questions", with no Vue and no
// host import, so it can be run as a test.
//
// The six questions are a criterion, not copy: who · when (with a timezone) · which business object ·
// what it became (before → after) · who confirmed · the result. This module does one thing — it turns
// fields the runtime **already recorded** into business words and composes those six lines. It reads no
// code and no table structure, and it never fills in what the runtime did not record: an absence is
// part of the answer.
//
// Two fixed rules: the business object is named by its **business name and key** ("客户 · #9005"), never
// by the runtime's own type name; and an auto-allowed write **says 「无需确认」 out loud** — a blank, a
// null, or a missing line is not an answer to the fifth question.
//
// 「一次操作答得出六问吗」的**展示组合**，不依赖 Vue、也不依赖宿主 import，故可以被当成测试直接跑。
//
// 六问是判据，不是文案：谁 · 何时（带时区）· 哪个业务对象 · 改成什么（改前 → 改后）· 谁确认 · 结果。
// 这个模块只做一件事 —— 把运行时**已经记下来的**字段翻成业务词，拼成这六行。它不读代码、不读表结构，
// 也不替运行时补它没记的东西：没有的就说没有，那是**答案**的一部分。
//
// 两条固定的写法：
//   ① 业务对象用**业务名 + 业务主键**（「客户 · #9005」），不印运行时的类型名（`crm_customer` 这类表名不算）。
//   ② 自动放行时**显式写「无需确认」** —— 留空、写 null、或干脆不画这一行，都不算答出第五问。

/** The six questions, in the order an auditor asks them. */
export const SIX_QUESTIONS = ['who', 'when', 'object', 'change', 'confirmation', 'result']

/**
 * Anything that is not one of these six is not an answer. Exported because the CSV export writes the
 * same marker: a cell the console could not answer must read the same on screen and in the file.
 *
 * 不属于这六问的都不是答案。导出成 CSV 时用的也是这同一个记号 —— 控制台答不出的一格，在屏幕上和在
 * 文件里必须读起来一样。
 */
export const BLANK = '—'

/**
 * One moment, **with its timezone**. Takes the runtime's UTC ISO string, renders it in local time and
 * writes the offset out — a timestamp without a zone cannot answer "when", because the reader does not
 * know whose clock it is.
 *
 * 一个时刻，**带时区**。接受运行时那种 UTC ISO 串，按本地时区渲染，并把偏移量直接写出来 ——
 * 不带时区的时间戳回答不了「几点」，因为读者不知道那是谁的几点。
 */
export function zonedTime(value) {
  if (value === null || value === undefined || value === '') return BLANK
  const at = new Date(value)
  if (Number.isNaN(at.getTime())) return String(value)
  const pad = (n) => String(n).padStart(2, '0')
  const offset = -at.getTimezoneOffset()
  const sign = offset >= 0 ? '+' : '-'
  const zone = `UTC${sign}${pad(Math.floor(Math.abs(offset) / 60))}:${pad(Math.abs(offset) % 60)}`
  const local = `${at.getFullYear()}-${pad(at.getMonth() + 1)}-${pad(at.getDate())} ${pad(at.getHours())}:${pad(at.getMinutes())}:${pad(at.getSeconds())}`
  return `${local} ${zone}`
}

/** Parse a snapshot string into a plain object; anything unreadable is "no snapshot", not an empty one. */
export function parseSnapshot(text) {
  if (!text) return null
  if (typeof text === 'object') return text
  try {
    const value = JSON.parse(text)
    return value && typeof value === 'object' ? value : null
  } catch {
    return null
  }
}

/**
 * The fields in a snapshot worth showing a reader, with their business names. Internal references such
 * as the owner are left out: they point at a person, and "who" wants a name or an account, not a number.
 *
 * 快照里**值得给读者看**的字段，以及它们的业务名。归属人那一类内部引用不在此列 —— 它引用的是一个人，
 * 而「谁」这一问要的是人名或账号，不是一个数字 id。
 */
const SNAPSHOT_FIELDS = [
  { key: 'name', label: 'fieldName', mask: true },
  { key: 'level', label: 'fieldLevel', mask: false },
  { key: 'source', label: 'fieldSource', mask: false },
  { key: 'dealStatus', label: 'fieldDealStatus', mask: false },
  { key: 'followUpStatus', label: 'fieldFollowUpStatus', mask: false },
  // A follow-up's own text. The runtime records the tool's result map as `afterSnapshot`, and
  // `escalate_customer` returns `note` among its fields (the same text the third question masks as the
  // record's name). Without this entry the fourth cell said "no field values" for a write that did
  // record one — the U-1 reading.
  //
  // 跟进记录自身的文字。运行时把工具的结果 map 记为 `afterSnapshot`，而 `escalate_customer` 的返回里带着
  // `note`（第三问掩码后当作记录名的同一段文字）。少了这一项，第四格对一条**确实记了**字段的写说
  // 「没有记下字段值」—— 那就是 U-1 的读数。
  { key: 'note', label: 'fieldNote', mask: true },
  // A bulk write has no row of its own; what changed is the caller's mailbox. The runtime records the
  // tool's before map as `beforeSnapshot` and its result map as `afterSnapshot`, so the two counts are
  // the whole change there is to show: "Unread 7 → Unread 0". The ids stay out — they are internal
  // references, and a bounded sample must not be read as the set that changed.
  //
  // 批量写没有自己的行，变的是调用方的信箱。运行时把工具的改前 map 记为 `beforeSnapshot`、把结果 map
  // 记为 `afterSnapshot`，故两个计数就是这里能展示的全部变化：「未读 7 → 未读 0」。id 不进这一格 ——
  // 它们是内部引用，且一个有界的样本不能被读成变更集。
  { key: 'unreadCount', label: 'fieldUnread', mask: false },
  { key: 'unreadAfter', label: 'fieldUnread', mask: false },
]

/** A value as the reader may see it: record text is masked, everything else is shown as recorded. */
function shown(value, maskIt, mask) {
  if (value === null || value === undefined) return BLANK
  if (typeof value === 'boolean') return value ? '✓' : '✗'
  return maskIt ? mask(String(value)) : String(value)
}

/**
 * A word from the message table; when the table has no such entry it falls back to the caller's
 * sentence, **not** to the key. vue-i18n returns the key itself when it has no entry, and the key
 * carries names like `record.crm_customer` — exactly what this page must not print.
 *
 * 一个词条；**没有这一条时**回落到调用方给的那句话，而不是回落成 key 本身。vue-i18n 找不到词条时会把 key
 * 原样还回来，而 key 里带着 `record.crm_customer` 这样的内部名 —— 那正是这一页不许出现的东西。
 */
function word(te, t, key, fallback) {
  return te && te(key) ? t(key) : fallback
}

/**
 * ④ what it became — the "before" comes from the runtime's `beforeSnapshot`, and the "after" as
 * **recorded** is in `afterSnapshot`.
 *
 * `afterSnapshot` holds the tool's own result map: a host update returns an `id` alone, while a tool
 * like `escalate_customer` also returns the follow-up's `note`. Whatever fields are in it are shown as
 * the recorded after; when it carries none, the line is split honestly in two: what the runtime
 * **recorded** as the after, and what the host's record looks like **now**. The latter is not the
 * snapshot taken at the write, so it says so; calling "now" the "after" is the one reading this
 * question must not give.
 *
 * A row with **no before** and an after carrying only an id is **not** necessarily a create: an action
 * that writes a new record of another kind (`escalate_customer` writes a follow-up) looks the same from
 * the ledger. So the cell names the action the tool itself declares — the `keelbase.tool.*` word the
 * page already prints, a closed table — and never calls every such write a create. A tool with no word
 * gets no invented action: the cell says only what it knows.
 *
 * ④ 改成什么 —— 改前来自运行时记的 `beforeSnapshot`，改后的**记录**在 `afterSnapshot` 里。
 *
 * `afterSnapshot` 装的是工具自己的结果 map：宿主的一次改行只交回 `id`，而 `escalate_customer` 这类工具
 * 还会交回跟进记录的 `note`。里面有什么字段，就把它们当作记下的改后印出来；一个字段都没有时，才如实分成
 * 两段：运行时的改后**记录**，以及**宿主现在**这一行的样子。后者不是写入那一刻的快照，故它单独标注 ——
 * 把「现在」说成「改后」，正是这一问最不该给读者的读法。
 *
 * 无改前、改后只带一个 id 的行**不一定**是新建：写出一条另一种记录的动作（`escalate_customer` 写跟进
 * 记录）在台账里长得一样。故这一格说工具**自己声明的**动作 —— 页面已经在印的 `keelbase.tool.*` 那张
 * 封闭表 —— 绝不把这种写一律叫新建。工具没有业务词时不替它编一个：只说它知道的事。
 */
export function changeLine({ effect, tool, hostNowName, mask, t, te, gate, outcome, toolKind, outsideWindow = false, confirming = false }) {
  // No ledger row has two readings, and the row itself separates them: a **blocked** call was stopped by
  // a risk policy, so the product-approved boundary sentence says no write happened and hence there is no
  // changed field to list. A refused, declined or otherwise unexplained no-row case keeps the older
  // sentence — this one would be a claim about a gate that did not stop it.
  // The approval behind that sentence is a role + date (product owner, 2026-11-29), recorded in
  // handoff/criterion4-boundary-1202.md §4; no personal name or durable signature is recorded.
  //
  // 没有台账行有两种读数，而这一行自己分得开：**被拦截**的调用是风险策略挡下的，故用产品批准的边界句说
  // 「没有发生写入、因而不存在改动字段」。被拒、被驳回或行上没有任何解释的情形仍用原句 —— 那一句会替它
  // 断言一道并没有拦下它的闸。该句背后的批准是「角色 + 日期」（产品负责人，2026-11-29），记录见
  // handoff/criterion4-boundary-1202.md §4；没有个人姓名，也没有耐久签字。
  if (!effect) {
    // Q-10 comes before every reading below, because every one of them is a claim about **absence**: "no
    // write happened", "this execution added no row". A window that did not reach the row, or one still on
    // the wire, cannot support either. The one exception is a blocked row: its gate sentence comes from the
    // row itself, not from the ledger.
    //
    // Q-10 排在下面每一种读法之前，因为它们全是关于**不存在**的判断：「没有发生写入」「本次执行没有新增行」。
    // 没翻到这一行的窗口、或者还在途的窗口，都支撑不了这两句。唯一的例外是被拦截的行：那句闸判定来自这一行
    // 自己，不来自台账。
    if (gate !== 'blocked') {
      if (confirming) return { text: t('keelbase.sixQ.confirming'), answered: false }
      if (outsideWindow) return { text: t('keelbase.sixQ.changeOutsideWindow'), answered: false }
    }
    // An executed **write** with no ledger row of its own is the idempotent-repeat path: the engine
    // reused a prior effect and wrote no new row for this execution. It is not the refused path (that
    // one did not execute), and a read never writes — so "no write happened" would be false here. Say
    // only what the face can see: this execution added no ledger row.
    //
    // 已执行、却在本执行名下没有台账行的**写**，是幂等重复那条路：引擎复用了此前的 effect、没有为本次
    // 执行新增行。它不是被拒那条路（那次没有执行），读也不会写 —— 故「没有写入发生」在这里是假的。
    // 只说读面看得见的事：本次执行没有新增台账行。
    if (outcome === 'executed' && toolKind === 'write') {
      return { text: t('keelbase.sixQ.changeAbsorbed'), answered: true }
    }
    return {
      text: t(gate === 'blocked' ? 'keelbase.sixQ.changeBlocked' : 'keelbase.sixQ.changeNone'),
      answered: true,
    }
  }
  const before = parseSnapshot(effect.beforeSnapshot)
  const after = parseSnapshot(effect.afterSnapshot)
  const afterHasFields = after ? SNAPSHOT_FIELDS.some((f) => after[f.key] !== undefined) : false

  const actionWord = () => (tool ? word(te, t, `keelbase.tool.${tool}`, '') : '')
  const pairs = (snapshot) =>
    SNAPSHOT_FIELDS.filter((f) => snapshot[f.key] !== undefined)
      .map((f) => `${word(te, t, `keelbase.sixQ.${f.label}`, f.key)} ${shown(snapshot[f.key], f.mask, mask)}`)
      .join(' · ')

  if (!before && !afterHasFields) {
    return {
      text: [actionWord(), t('keelbase.sixQ.changeNoBefore')].filter(Boolean).join(' · '),
      answered: Boolean(hostNowName),
    }
  }

  // A write with **no before that did record the fields it wrote**: name the action the tool declares,
  // then the recorded after. The action word is kept — an after existing does not make this a "create".
  //
  // 无改前、但**确实记下了它写下的字段**的写：先说工具声明的动作，再说记下的改后。动作词不丢 —— 有了改后
  // 不等于这一次就是新建。
  if (!before) {
    return {
      text: [actionWord(), `${t('keelbase.sixQ.changeAfter')}: ${pairs(after)}`].filter(Boolean).join(' · '),
      answered: true,
    }
  }

  const parts = []
  if (before) parts.push(`${t('keelbase.sixQ.changeBefore')}: ${pairs(before)}`)
  if (afterHasFields) parts.push(`${t('keelbase.sixQ.changeAfter')}: ${pairs(after)}`)

  if (!afterHasFields) {
    const changed = []
    if (before && hostNowName) {
      const was = before.name === undefined ? BLANK : mask(before.name)
      const now = mask(hostNowName)
      if (was !== now) {
        changed.push(`${t('keelbase.sixQ.fieldName')} ${was} → ${now} — ${t('keelbase.sixQ.hostNow')}`)
      }
    }
    parts.push(
      changed.length
        ? `${t('keelbase.sixQ.changeAfter')}: ${changed.join(' · ')}; ${t('keelbase.sixQ.changeAfterUnrecorded')}`
        : t('keelbase.sixQ.changeAfterUnrecorded'),
    )
  }
  return { text: parts.join('; '), answered: Boolean(before || afterHasFields) }
}

/**
 * Which gate this row actually passed, read only from the `authorization` the row itself recorded.
 *
 * **The inventory must not be asked.** It answers the gate **now** (`gateMode` in `GET /ai/tools` is
 * derived from the policy as it stands), while the row is a **past** call: the same audit row reads
 * differently after a policy change — an auto-allowed write becomes "confirmed it themselves", and a
 * write a person confirmed becomes "no confirmation needed". The criterion asks what *this operation*
 * came to, so the basis is the decision recorded on the row.
 *
 * The vocabulary is the protocol's own `RiskLevel`: `riskStrategy` is the risk level's strategy
 * (`auto` / `policy` / `confirmation` / `human_approval` / `block`), and `requiresConfirmation` is the
 * decision that was actually taken. Together they separate "no confirmation needed", "confirmed it
 * themselves", "a second person approved" and "held". A row that recorded no `authorization` (pending,
 * declined, or an older runtime) answers with an empty gate — the cell then says the row does not say,
 * rather than filling it in from today's inventory.
 *
 * 这一行**当时**过的是哪道闸，只从这一行自己记下来的 `authorization` 读。
 *
 * **不能问工具清单。** 清单答的是**此刻**的闸（`GET /ai/tools` 的 `gateMode` 由当下的策略算出来），
 * 而这一行是一次**过去**的调用：同一条审计行，在策略改过之后会被答成另一个样子 —— 一次自动放行的写
 * 说成「本人确认了」、一次本人确认过的写说成「无需确认」。判据要的是「这次操作怎么了」，所以依据取这一行
 * 记下的那一次裁决。
 *
 * 词汇来自协议自己的 `RiskLevel`：`riskStrategy` 是风险级对应的策略（`auto` / `policy` /
 * `confirmation` / `human_approval` / `block`），`requiresConfirmation` 是这一次**实际**的裁决位。
 * 两个合起来才分得出「无需确认」「本人确认」「第二人批准」「被扣住」。这一行没记 `authorization` 时
 * （比如待决行、被拒行，或者更早的运行时），回空串 —— 那一格就说这一行没写，**不**拿今天的清单去补。
 */
export function gateFromRow(row) {
  const auth = parseSnapshot(row?.authorization)
  if (!auth) return ''
  if (auth.riskStrategy === 'block') return 'blocked'
  if (auth.requiresConfirmation === false) return 'auto'
  if (auth.requiresConfirmation === true) {
    return auth.riskStrategy === 'human_approval' ? 'approval' : 'confirm'
  }
  return ''
}

/**
 * The business word for a recorded risk strategy — the four values of the protocol's `RiskLevel` strategy
 * axis, said the way the rest of the console says them. The raw value never reaches a cell: `human_approval`
 * is an internal name, and one internal name zeroes the whole answer set (see `leaksIn`).
 *
 * 记下的风险策略对应的业务词 —— 协议 `RiskLevel` 策略轴上的四个值，按控制台其余各处的说法讲。原值绝不
 * 进格子：`human_approval` 是内部名，而一个内部名就让整份答案记 0（见 `leaksIn`）。
 */
const STRATEGY_WORDS = Object.freeze({
  auto: 'strategyAuto',
  confirmation: 'strategyConfirm',
  human_approval: 'strategyApproval',
  block: 'strategyBlock',
})

/**
 * ⑤'s **authorization basis** — why this row came to this gate, answered only from the `authorization` the
 * row recorded (see `gateFromRow`). The product review's minimal fix (2026-11-29 minutes §6.3 ruling 4) asks
 * for three things: the role, the policy revision and the decision position. The position is the risk
 * strategy the row recorded; the revision is in `authorization.policy.revision`; **the approver's role is
 * recorded nowhere** — an audit row records the `role_allowed` check the *caller's* call ran, not the
 * decider's role, and no read face names a role per row. That item therefore says "not recorded"; the
 * caller's check is never borrowed for it.
 *
 * Only the **second-person approval** and **blocked** tiers get it: those are the two cells most often asked
 * "why allowed / why not", and the ones the acceptance criterion names. Auto-allowed and self-confirmed
 * cells already say their reason ("set to run on its own", "confirmed it themselves"), so no basis is added
 * there.
 *
 * A row with no `authorization` (reachable only by calling this directly — `gateFromRow` answers no gate)
 * says the basis is not recorded.
 *
 * ⑤ 的**授权依据** —— 这一行为什么落到这道闸，只由它自己记下的 `authorization` 回答（见 `gateFromRow`）。
 * 产品评审批下来的最小修复（2026-11-29 纪要 §6.3 裁决 4）要三样：角色、策略版本、裁决位。裁决位就是这一行
 * 记下的风险策略，策略版本在 `authorization.policy.revision` 里；**批准人的角色没有任何一行记下** ——
 * 审计行记的是发起方调用时跑过的 `role_allowed` 检查，不是裁决者的角色，也没有读面按行给角色。故那一项
 * 如实写「未记录」，不拿发起方的检查去顶。
 *
 * 只给**第二人批准**与**被拦**两档：这两格正是「为什么允许 / 为什么不让」最常被追问的地方，也是验收判据
 * 点名的那两条；自动放行与本人确认两格自述其因（「设为自动放行」「本人确认」），不再补一段。
 *
 * 没有 `authorization` 的行（只可能出现在直接调用本函数时，`gateFromRow` 本来就答不出闸）写「依据：未记录」。
 */
export function basisLine({ row, gate, t }) {
  if (gate !== 'approval' && gate !== 'blocked') return null
  const label = t('keelbase.sixQ.confirmBasis')
  const auth = parseSnapshot(row?.authorization)
  if (!auth) return `${label}${t('keelbase.sixQ.basisUnrecorded')}`
  const unrecorded = t('keelbase.sixQ.basisUnrecorded')
  const parts = []
  if (auth.riskLevel) parts.push(`${t('keelbase.sixQ.basisRiskLevel')} ${auth.riskLevel}`)
  const strategyKey = STRATEGY_WORDS[auth.riskStrategy]
  if (strategyKey) parts.push(`${t('keelbase.sixQ.basisStrategy')} ${t(`keelbase.sixQ.${strategyKey}`)}`)
  if (gate === 'approval') parts.push(`${t('keelbase.sixQ.basisApproverRole')} ${unrecorded}`)
  const revision = auth.policy && auth.policy.revision
  parts.push(`${t('keelbase.sixQ.basisPolicy')} ${revision || unrecorded}`)
  return `${label}${parts.join(' · ')}`
}

/**
 * ⑤ who confirmed — answered from **the gate this row recorded** (see `gateFromRow`), not guessed from
 * the tool's setting today.
 *
 * An auto-allowed call says "无需确认". A tool that asks the operator says "本人确认；客户端未记": the
 * gate says the caller confirmed in-band, and this row does not record which client they used, so this
 * cell claims no conversation. On the second-person tier **this row records that a second person is
 * needed and not who**; the approver lives on **another row of the same operation** (`tool_confirmation/
 * approved`, whose `user_id` is the decider). When the caller hands in the person it already matched
 * through that evidence chain (see `approverOf`), this cell names them and **names the row it came
 * from** — the cross-row stitching is written out, not left for the reader to reconstruct. When there
 * is no match it says so, rather than pairing a neighbour row by its timestamp. A decision row itself
 * (`action= tool_confirmation`, `outcome=approved/declined`) **is** that decision: it names the decider
 * on the same row and says the row is the decision — it does not leave an unexplained `—`.
 *
 * **A row whose own authorization recorded the tool's declared tier is not a self-confirmation when
 * another person's approval row exists on the operation.** The host writes `riskStrategy` from the tool's
 * declared level (`update_crm_customer` is R3, the operator-confirms tier), while an out-of-band approval
 * may be what actually ran the write. The approval row shares the operation's `executionId`, so this cell
 * answers from that row — second person, by name — instead of repeating the declared tier's
 * "self-confirmed". An approval row the operator wrote themselves is that person's own confirmation, not
 * a second person (see `approverOf`).
 * The basis line stays tied to this row's own `authorization`, so it is appended only when this row
 * itself recorded the second-person tier; otherwise it would contradict the sentence.
 *
 * The second-person and blocked tiers also append the **authorization basis** (see `basisLine`): it is read
 * from the `authorization` this row itself recorded, and a missing item says "not recorded".
 *
 * ⑤ 谁确认 —— 按**这一行记下的那道闸**（见 `gateFromRow`）回答，不按工具当下的设定猜。
 *
 * 自动放行写「无需确认」；要求本人确认的写「本人确认；客户端未记」—— 那道闸只说明这次确认是**本人、
 * 带内**完成的，审计行没有记下它来自哪个客户端（浏览器、命令行还是内嵌面板），故这一格不写「对话内」。
 * 要求第二人批准的那一档，**这一行只记「要第二个人」、不记是谁**，批准人记在**同一次操作的另一行**
 * 上（`tool_confirmation/approved` 的 `user_id`）。调用方把**已经按这条证据链配到的**那个人交进来时
 * （见 `approverOf`），这一格就点名，并**写明这个人取自哪一行** —— 跨行拼接要说出来，不留给读者去还原。
 * 配不到时如实说没有 —— 不拿隔壁那一行的时间去凑一个人。
 * 裁决行自己（`action=tool_confirmation`、`outcome=approved/declined`）就是那次裁决：它点名同一行的
 * 裁决人，并说明这一行本身就是裁决 —— 不把一个没有解释的 `—` 留给读者。
 *
 * **这一行自己的 authorization 记的是工具声明档时，只要同一次操作上有另一位用户的批准行，它就不是「本人确认」。**
 * 宿主按工具**声明**的风险级写 `riskStrategy`（`update_crm_customer` 是 R3，本人确认档），而真正跑起这次
 * 写的可能是一次离线批准。批准行与这次操作共用 `executionId`，故这一格改从那一行作答 —— 第二人、点名；
 * 而不是重复声明档的「本人确认」。依据句仍只绑这一行自己的 `authorization`，故只有这一行自己记的就是
 * 第二人批准档时才追加；否则它会与上面那句话互相矛盾。操作者自己写下的批准行是本人的确认，不是第二人
 * （见 `approverOf`）。
 *
 * 第二人批准与被拦两档还在句末追加**授权依据**（见 `basisLine`）：依据来自这一行自己记下的
 * `authorization`，缺失的部分如实写「未记录」。
 */
export function confirmationLine({ gate, action, outcome, callerName, approverName, approverRowId, row, t }) {
  if (outcome === 'pending') {
    return { text: `${callerName || t('keelbase.sixQ.someone')} ${t('keelbase.sixQ.confirmWaiting')}`, answered: true }
  }
  if (outcome === 'declined') {
    return { text: `${callerName || t('keelbase.sixQ.someone')} ${t('keelbase.sixQ.confirmDeclined')}`, answered: true }
  }
  // A decision row **is** the decision: the "who" cell already carries the decider (tagged 「批准人」), so
  // the fifth question cannot stay an unexplained `—`. It names that same person and says what this row
  // is; the execution row's "a second person approved it" sentence is untouched.
  //
  // 裁决行本身就是这次裁决：「谁」那一格已经是裁决人（`deciderText` 贴着「批准人」），第五问不能留一个
  // 没有解释的 `—`。它点名同一个人，并说明这一行的性质；执行行上「第二人批准了这次写」那一句不受影响。
  if (outcome === 'approved' && action === 'tool_confirmation') {
    return {
      text: `${callerName || t('keelbase.sixQ.someone')} ${t('keelbase.sixQ.confirmDecisionApproved')}`,
      answered: true,
    }
  }
  if (gate === 'auto') {
    return { text: t('keelbase.sixQ.confirmNotNeeded'), answered: true }
  }
  if (gate === 'blocked') {
    return { text: `${t('keelbase.sixQ.confirmBlocked')} · ${basisLine({ row, gate, t })}`, answered: true }
  }
  // A decision row of **this operation written by someone else** is the second person, even when this
  // row's own `authorization` recorded the tool's declared tier (`confirmation`) rather than the gate that
  // actually ran it. The approval row shares the operation's `executionId`; naming it (and the row it came
  // from) is the honest cross-row answer, and the source is written out so a reader can trace it.
  //
  // 同一次操作中**由别人写下**的裁决行就是第二人批准 —— 即使这一行自己的 `authorization` 记的是工具
  // **声明**的档（`confirmation`），而不是真正跑起这次写的闸。批准行与这次操作共用 `executionId`；
  // 点名它、并写出它取自哪一行，才是诚实的跨行答案，读者也能据此追溯。
  if (gate === 'approval' || approverRowId) {
    const who = approverName
      ? `${approverName} ${t('keelbase.sixQ.confirmSecondPerson')}`
      : t('keelbase.sixQ.confirmApprovalUnrecorded')
    // The basis reads this row's own authorization. A row that recorded `confirmation` would contradict
    // the second-person sentence, so the basis is appended only when this row itself recorded that tier.
    //
    // 依据句只读这一行自己的 authorization。记成 `confirmation` 的行会与「第二人批准」那句互相矛盾，
    // 故只有这一行自己记的就是第二人批准档时才追加依据。
    const basis = gate === 'approval' ? basisLine({ row, gate, t }) : null
    const source = approverRowId ? t('keelbase.sixQ.confirmSourceRow', { n: approverRowId }) : ''
    return { text: [who, basis, source].filter(Boolean).join(' · '), answered: Boolean(approverName) }
  }
  if (gate === 'confirm') {
    return { text: `${callerName || t('keelbase.sixQ.someone')} ${t('keelbase.sixQ.confirmSelf')}`, answered: true }
  }
  return { text: BLANK, answered: false }
}

/**
 * The **approver** of this row: the same operation has another row on the audit chain,
 * `tool_confirmation/approved`, whose `user_id` is the decider.
 *
 * **The operation's `executionId` is read first.** Contract v6 carries it on the approval, attempt and
 * execution rows of one write (0.1.20 and later), so "same execution" is the operation itself — no time
 * window, no guessing, and it pairs a row whose `authorization` recorded the tool's declared tier
 * (`confirmation`) with the approval row that actually decided it. Only rows written before that key
 * existed fall back to the older rule — **same conversation, same tool, decision within five seconds,
 * exactly one candidate** — and only when **this row itself** recorded the second-person tier; a row
 * that recorded self-confirmation must not borrow a neighbour's approval. No match (none, or more than
 * one) returns `null`, and the caller's cell keeps saying this row does not record it.
 *
 * **A decision row written by this row's own operator is not an approver.** An in-band confirmation
 * writes the operator's own `tool_confirmation/approved` row on the same `executionId`; naming it would
 * turn a single-person write into a two-person claim — the opposite of what the fifth cell must say. Such
 * a row is filtered out of the candidates, and the cell falls back to this row's own gate ("self-confirmed").
 *
 * It reads **the audit chain alone**: it never asks the tool inventory (which answers today's gate, while
 * this row is a past call), and it never reaches past the rows the caller already holds. A `rows` array
 * that does not carry the decision row also answers `null` — narrowing, not a wrong answer.
 *
 * 这一行的**批准人**：同一次操作在审计链上另有一行 `tool_confirmation/approved`，它的 `user_id` 就是
 * 裁决者。
 *
 * **先读这次操作的 `executionId`。** 契约 v6 把它带在一笔写的批准行、试过行与执行行上（0.1.20 及以后），
 * 故「同一执行」就是这次操作本身 —— 不要时间窗、不靠猜，也正是它把 authorization 记成工具**声明**档
 * （`confirmation`）的行与真正裁决它的批准行配到一起。只有早于这根键写下的行才回落到旧规则 ——
 * **同一会话、同一工具、裁决在五秒以内、恰好一个候选** —— 且只在**这一行自己**记的就是第二人批准档时；
 * 记成本人确认的行不许借隔壁那一行的批准。配不上（没有、或不止一个）就回 `null`，调用方那一格照旧说
 * 「这一行没有记下」。
 *
 * **由这一行自己的操作者写下的裁决行，不是批准人。** 带内确认会在同一个 `executionId` 上写下操作者自己的
 * `tool_confirmation/approved` 行；把它当成批准人，就把一次单人操作说成两人制衡 —— 与第五格必须说出的事实
 * 正好相反。这类行会从候选里滤掉，第五格回落到这一行自己的闸（「本人确认」）。
 *
 * 它**只读审计链本身**：不问工具清单（清单答的是**此刻**的闸，而这一行是过去的一次调用），也不越过
 * 调用方已经读得到的那些行。`rows` 里没有那一行时同样回 `null` —— 收窄，不是错答。
 */
export function approverOf(row, rows, windowMs = 5000) {
  if (!row || !Array.isArray(rows)) return null
  // A decision row **written by this row's own operator** is that person's in-band confirmation, not an
  // approver: "a second person" means someone else. Treating it as one is exactly the W22 regression.
  //
  // 由**这一行自己的操作者**写下的裁决行，就是那个人的本人确认，不是批准人：「第二个人」指的是另一个人。
  // 把它当成批准人，正是 W22 引入的那处回归。
  const isSamePerson = (other) =>
    row.userId !== null &&
    row.userId !== undefined &&
    row.userId !== '' &&
    String(other.userId) === String(row.userId)
  const isDecision = (other) =>
    other &&
    (row.id === undefined || other.id === undefined ? other !== row : other.id !== row.id) &&
    other.action === 'tool_confirmation' &&
    other.outcome === 'approved' &&
    other.userId !== null &&
    other.userId !== undefined &&
    other.userId !== '' &&
    !isSamePerson(other)
  // Same `executionId` ⇒ same governed execution; the correlation key is exact, so no time window applies.
  // 同一 `executionId` ⇒ 同一次受治理执行；关联键是精确的，故不加时间窗。
  if (row.executionId) {
    const sameExecution = rows.filter(
      (other) => isDecision(other) && String(other.executionId) === String(row.executionId),
    )
    if (sameExecution.length === 1) return sameExecution[0]
    if (sameExecution.length > 1) return null
  }
  // Older rows: only a row that itself recorded the second-person tier may use the five-second fallback.
  // 老行：只有自己记下第二人批准档的行才用五秒回落。
  if (gateFromRow(row) !== 'approval') return null
  const at = Date.parse(row.createdAt)
  if (Number.isNaN(at)) return null
  const near = rows.filter(
    (other) =>
      isDecision(other) &&
      (other.tool ?? null) === (row.tool ?? null) &&
      // Narrow by conversation when both rows carry one; `/audit/logs`'s projection does not send it today,
      // so when it is missing the match rests on tool and time — the rule YD-45's trace step already uses.
      // 两行都带会话时按会话收窄；`/audit/logs` 的投影当前不发会话，故缺了就只按时间与工具 —— 那也是
      // YD-45 的追溯步一直在用的那条规则。
      (!row.conversationId || !other.conversationId
        ? true
        : String(other.conversationId) === String(row.conversationId)) &&
      Math.abs(Date.parse(other.createdAt) - at) <= windowMs,
  )
  return near.length === 1 ? near[0] : null
}

/**
 * Which record a **blocked** call meant to touch — the runtime writes the key at the end of the row's
 * sentence (`… blocked (…) · intended object #12`, see the engine's block branch). Only that spelling and
 * only at the end: no match returns `null`, and the caller says 「未记录」 rather than guessing an id from
 * somewhere else.
 *
 * The **kind** is not read out of that sentence — that part is a sentence for a person; the kind comes
 * from the tool's own `resultType()` declaration (looked up by the caller, see `recordNames`' closed
 * table), the same rule as "the cell never prints the runtime's table name".
 *
 * 被拦下的调用**本来要动**哪条记录 —— 运行时在写那一行时把键记在这句话的末尾
 * （`… blocked (… ) · intended object #12`，见引擎的阻断分支）。只认这一种拼写、只在句末：读不出来就回
 * `null`，由调用方说「未记录」，**不**从别处猜一个 id 出来。
 *
 * 种类**不**从那句话里读 —— 那一段是给人看的句子；种类取自工具自己的 `resultType()` 声明（调用方查，
 * 见 `recordNames` 的封闭表），与「对象种类永不印运行时表名」是同一条口径。
 */
export function recordedObjectIn(row) {
  const hit = String(row?.detail ?? '').match(/intended object #(\d+)\s*$/)
  if (!hit) return null
  const id = Number(hit[1])
  return Number.isSafeInteger(id) ? id : null
}

/**
 * The type words of the **typed** key at a row's end, and the result types searches use. The side that
 * writes the row spells a **readable word** (`object MCP connection #12`), because that text reaches the
 * third answer and the export, and an internal name refuses the whole export; a search compares
 * `(resultType, resultId)`, so the read side maps the word back to its type first — the two sides are
 * coupled on **this word** alone.
 *
 * The table holds only objects that actually write such a key. A word outside it is never recognised: a
 * sentence like `object ai1_mcp#12` (a bad key carrying the table name) falls back to nothing — better to
 * say 「未记录」 than to treat an internal name as an object.
 *
 * 行末那个**带类型**的键的类型词，与检索用的结果类型之间的对照。写这一行的那一侧用**可读的词**
 * （`object MCP connection #12`），因为这段文字会进六问的第三格、也进导出，而内部名会让整份导出被拒；
 * 检索按 `(resultType, resultId)` 判等，故读面把词映射回类型再比 —— 两边只在**这个词**上耦合。
 *
 * 表里只有**确实会写这种键**的对象。表外的词一律不认：一句 `object ai1_mcp#12`（把表名写进去的坏键）
 * 不回落到任何东西上 —— 宁可说「未记录」，也不把一个内部名当成一条对象。
 */
export const OBJECT_KEY_KINDS = Object.freeze({ ai1_mcp: 'MCP connection' })

const KIND_BY_WORD = new Map(Object.entries(OBJECT_KEY_KINDS).map(([type, word]) => [word, type]))

/** 检索面板要给出的类型：只靠行末这个键才认得出来的那几种。 / The kinds a search panel offers that only this key names. */
export const OBJECT_KEY_TYPES = Object.keys(OBJECT_KEY_KINDS)

/**
 * The **typed** object key a row records at the end of its own sentence (` · object MCP connection #12`),
 * read as `(type, key)`. Only that spelling, only at the end, and the word must be in
 * `OBJECT_KEY_KINDS`; anything else is `null` — an unrecognised word is not "no object" and not
 * "some other object", it simply was not read.
 *
 * It sits beside `recordedObjectIn` rather than replacing it: that one is written by a **blocked** call
 * with the kind taken from the tool's declaration; this one is written by an action with **no tool** (an
 * MCP connect test) and carries its kind in the sentence. Both are end-anchored and single-spelling.
 *
 * 这一行在句末自己记下的**带类型**的对象键（` · object MCP connection #12`），读成 `(类型, 主键)`。
 * 只认句末这一种拼写，且类型词必须在 `OBJECT_KEY_KINDS` 里；否则回 `null` —— 不认的词不算
 * 「没有对象」，也不算「这一条」，它只是没被读出来。
 *
 * 与 `recordedObjectIn` 并存而不是取代它：那一种是**被拦下**的调用写的、种类来自工具声明；这一种是
 * **没有工具**的动作（如一次 MCP 连通测试）写的、种类就写在句子里。两者都只在句末，都只认一种拼写。
 */
export function recordedTypedObject(row) {
  // The criterion is the **runtime's** (`conformance/typed-object-key.json`): the key must end the
  // sentence exactly — a trailing space is not the end; the key is 1–18 ASCII digits, **leading zeros
  // are significant**, and 17–18 digits are past `Number`'s safe range, so they are kept as written —
  // `#007` is never read as `#7`, and a long key is never rounded into a float.
  //
  // 判据以**运行时**为准（`conformance/typed-object-key.json`）：键必须**恰好**收尾 —— 尾随空白
  // 不算；主键 1–18 位 ASCII 数字、**前导零有意义**、17–18 位超出 `Number` 的安全范围，故按写下的
  // 字符串保留，绝不把 `#007` 读成 `#7`、也绝不把长主键截成浮点。
  const hit = String(row?.detail ?? '').match(/ · object (.+?) #(\d{1,18})$/)
  if (!hit) return null
  const resultType = KIND_BY_WORD.get(hit[1].trim())
  if (!resultType) return null
  const digits = hit[2]
  const id = Number(digits)
  return { resultType, resultId: Number.isSafeInteger(id) && String(id) === digits ? id : digits }
}

/**
 * ③ which business object — its business name and key, plus the host's own record name (masked).
 *
 * No ledger row does **not** mean the runtime recorded nothing. A call that was held or refused writes
 * no ledger row (nothing entered the system), but the runtime records the proposal itself — the tool and
 * the arguments it would have run with — in the confirmation row. When `proposal` is that row, this cell
 * answers which record the call **was about** instead of saying there is none.
 *
 * A **gate-blocked** call has no proposal either (it raises no confirmation row), and the runtime writes
 * its key at the end of the audit row's own sentence — `recorded` is the key read back from there (see
 * `recordedObjectIn`). The three sources are taken in this order: ledger row → proposal → the key the
 * audit row itself recorded.
 *
 * Only with none of the three does it say 「未记录」: no ledger row, no proposal and no key on the row is
 * the runtime genuinely not having recorded where the call landed.
 *
 * ③ 哪个业务对象 —— 业务名 + 业务主键，外加宿主自己的那条记录名（**掩码之后**）。
 *
 * 台账里没有这一行，**不等于**运行时没记。被扣下或被拒的调用不写台账（什么都没进系统），但运行时把这次
 * 提议原样记在确认记录里 —— 工具名，以及它当时要用的参数。`proposal` 就是那条记录；有它时这一格答「这次
 * 调用本来落在哪条记录上」，而不是说没有那条记录。
 *
 * 被**闸门拦下**的调用连提议也没有（它不落确认记录），运行时把它的键写在那条审计行的句末 —— `recorded`
 * 就是那一步读出来的键（见 `recordedObjectIn`）。三条来源按这个次序取：台账行 → 提议 → 审计行自己记下的键。
 *
 * 三者都没有时才说「未记录」：既没有台账行、也没有提议、行上也没有键，那才是运行时确实没记下它落在哪条记录上。
 *
 * `proposalName` 与 `hostNowName` 是同一件东西的两种来源（提议那条路没有台账行，故名字要单独给）：宿主
 * 窄读面答回来的记录名，**已经掩码**；这里再掩一次是幂等的，且保证没有名字时什么都不补。
 */
/**
 * Whether a bounded window of rows actually reaches back to one row's moment. Only one of its answers is a
 * fact: a window that holds everything covers every row, while a window starting after the row — or one
 * whose timestamps cannot be read — proves nothing about it.
 *
 * This is the half that keeps an **absence of reading** from being spoken as a finding (Q-10): the ledger
 * and the confirmation queue are each read as one bounded page, so an old row has no partner for a reason
 * that is not "nothing was written".
 *
 * 一个有界的窗口是否真的翻到了某一行那一刻。它只有一个答案算事实：装着全部行的窗口覆盖每一行；起点晚于
 * 该行的窗口、或时间读不出来的窗口，对它什么都没证明。
 *
 * 它正是「没有读到」不被说成「没有发生」的那一半（Q-10）：台账与确认队列各自只读有界的一页，故老行配不上
 * 伙伴的原因并不是「什么都没写」。
 */
export function windowCovers({ rowAt, firstInWindow, exhaustive }) {
  if (exhaustive) return true
  const at = Date.parse(String(rowAt ?? ''))
  const floor = Date.parse(String(firstInWindow ?? ''))
  if (Number.isNaN(at) || Number.isNaN(floor)) return false
  return at >= floor
}

export function objectLine({ effect, proposal, recorded, hostNowName, proposalName, state, mask, t, te, outsideWindow = false, confirming = false }) {
  if (!effect) {
    const held = proposal && proposal.resultId !== null && proposal.resultId !== undefined
      ? { resultType: proposal.resultType, resultId: proposal.resultId, name: proposalName }
      : recorded && recorded.resultId !== null && recorded.resultId !== undefined
        ? { resultType: recorded.resultType, resultId: recorded.resultId, name: '' }
        : null
    if (!held) {
      // Q-10: an empty cell is one of two things, and the page now knows which. While the two windows are
      // still on the wire the honest sentence is the present tense; once they have landed, a row older
      // than the bounded window was **not read here**, which is not the same as "no record was written".
      //
      // Q-10：空格子有两种，页面现在分得开。两窗还在途时，诚实的说法是进行时；两窗落地后，比有界窗口更早
      // 的行是**本页没读到**，而不是「没有写下记录」。
      if (confirming) return { text: t('keelbase.sixQ.confirming'), answered: false }
      if (outsideWindow) return { text: t('keelbase.sixQ.objectOutsideWindow'), answered: false }
      return { text: t('keelbase.sixQ.objectUnrecorded'), answered: false }
    }
    const heldTypeWord = held.resultType
      ? word(te, t, `keelbase.record.${held.resultType}`, t('keelbase.sixQ.objectUnnamed'))
      : ''
    const heldName = held.name ? mask(held.name) : ''
    return {
      text: [heldTypeWord, `#${held.resultId}`, heldName].filter(Boolean).join(' · '),
      answered: true,
    }
  }
  const typeWord = effect.resultType
    ? word(te, t, `keelbase.record.${effect.resultType}`, t('keelbase.sixQ.objectUnnamed'))
    : ''
  const key = effect.resultId === null || effect.resultId === undefined ? '' : `#${effect.resultId}`
  const name = hostNowName ? mask(hostNowName) : effect.targetTitle ? mask(effect.targetTitle) : ''
  const head = [typeWord, key].filter(Boolean).join(' · ')
  const text = [head || t('keelbase.sixQ.objectUnrecorded'), name, state].filter(Boolean).join(' · ')
  return { text, answered: Boolean(key || (effect.resultType && typeWord)) }
}

/**
 * ① who — the readable name alone in the primary text; the account it belongs to is handed back as its
 * own `account` value, for a muted technical line. An id the host could not name is never printed as if
 * it were the name: the cell says the name was not recorded, and a row with neither says so outright
 * instead of a bare `—`. An export passes `showAccount: false`: the account is dropped, the wording
 * stays, so a file never carries a person's internal id.
 *
 * ① 谁 —— 主文本只写可读的名字；它对应的账号单独由 `account` 返回，供一条次级技术行使用。宿主配不出
 * 名字时不拿裸 id 顶名字：这一格明写「姓名未记录」；两样都没有的行直接说「未记录」，而不是一个裸 `—`。
 * 导出传 `showAccount: false`：丢掉账号、保留措辞，故文件里永远不带人的内部 id。
 */
export function whoLine({ callerName, callerId, showAccount = true, t }) {
  const account = showAccount && callerId ? String(callerId) : ''
  if (callerName) return { text: callerName, answered: true, account }
  if (callerId) return { text: t('keelbase.sixQ.whoUnnamed'), answered: true, account }
  return { text: t('keelbase.sixQ.whoUnrecorded'), answered: false, account: '' }
}

/**
 * Six lines, all at once. `answered` marks whether the cell **has** an answer, not whether the answer is
 * good news — the sixth question always has one, even when the answer is "it was refused".
 *
 * The fifth question's basis is **the row alone** (`gateFromRow`); a caller cannot hand a gate in from
 * elsewhere — that is exactly what used to make one audit row answer differently after a policy change.
 * The **person** on the second-person tier may be handed in (`approverName`), together with the row it
 * came from (`approverRowId`): a person is not a gate, and it can only come from this operation's own
 * evidence chain (see `approverOf`). Naming that source row is what makes the cross-row stitch readable.
 *
 * 六行，一次答全。`answered` 只标「这一格有答案」，不标「答案是好消息」—— 第六问「结果」永远有答案，
 * 哪怕那个答案是「被拒了」。
 *
 * ⑤ 的依据**只有**这一行（`gateFromRow`），调用方**不能**从别处塞一个闸进来：那正是「同一条审计行
 * 会随策略改口」的来源。第二人批准那一档的**人**可以由调用方交进来（`approverName`，连同它取自哪一行
 * `approverRowId`）：那是一个人、不是一道闸，而且它只能来自这次操作自己的证据链（见 `approverOf`）。
 * 写出那个来源行，跨行拼接才读得懂。
 */
export function composeSix({ row, callerName, callerId, showAccount = true, effect, proposal, recorded, hostNowName, proposalName, approverName, approverRowId, recordState, mask, resultWord, resultMeaning, toolKind, t, te, outsideEffectWindow = false, outsideProposalWindow = false, confirming = false }) {
  const object = objectLine({ effect, proposal, recorded, hostNowName, proposalName, state: recordState, mask, t, te, outsideWindow: outsideEffectWindow && outsideProposalWindow, confirming })
  // ④ takes its action word from the tool **this row recorded** (see `changeLine`); when the row carries
  // none, the ledger row's own name stands in.
  // ④ 的动作词按**这一行记下的工具**取（见 `changeLine`）；台账行自己不带工具时，用副作用行上的名字。
  const gate = gateFromRow(row)
  const change = changeLine({
    effect,
    tool: row?.tool || effect?.toolName || '',
    hostNowName,
    mask,
    t,
    te,
    gate,
    outcome: row?.outcome,
    toolKind,
    outsideWindow: outsideEffectWindow,
    confirming,
  })
  const who = whoLine({ callerName, callerId: callerId ?? row?.userId, showAccount, t })
  const confirmation = confirmationLine({
    gate,
    action: row?.action,
    outcome: row?.outcome,
    callerName,
    approverName,
    approverRowId,
    row,
    t,
  })
  return [
    { key: 'who', label: 'who', text: who.text, answered: who.answered, account: who.account },
    { key: 'when', label: 'when', text: zonedTime(row?.createdAt), answered: Boolean(row?.createdAt), account: '' },
    { key: 'object', label: 'object', text: object.text, answered: object.answered, account: '' },
    { key: 'change', label: 'change', text: change.text, answered: change.answered, account: '' },
    { key: 'confirmation', label: 'confirmation', text: confirmation.text, answered: confirmation.answered, account: '' },
    { key: 'result', label: 'result', text: [resultWord, resultMeaning].filter(Boolean).join(' · '), answered: Boolean(resultWord), account: '' },
  ]
}

/**
 * Two shapes catch an internal name written in camelCase: an **identifier of three or more words**, and
 * one **opening with a head word of the vocabularies this console declares**.
 *
 * Why not one "any camelCase" rule: camelCase is ordinary in an exported cell — brands (`iPhone`), plain
 * word forms (`boardGame`), people's names (`johnSmith`) all look like that, and a blanket rule would
 * refuse whole legitimate exports. Internal camelCase names are not arbitrary either: they are the
 * **existing snake_case vocabularies** with the separators removed (`crm_customer` → `crmCustomer`,
 * `crm_customer_scope` → `crmCustomerScope`, `risk_policy` → `riskPolicy`). So the heads are taken from
 * the declarations:
 *
 * **Business nouns stay out on purpose** (`deal` · `follow` · `customer`): they are the reader's own
 * words, and forms like `followUp` appear in ordinary prose; internal names beginning with them
 * (`followUpStatus`, `dealStatus`) are still caught by the seven-name rule and the three-word shape.
 *
 * `labels.ts` is not importable here (this module stays free of Vue and of host imports so `node --test`
 * can run it), so the heads are mirrored; `scripts/yd42-six-questions.test.mjs` pins the mirror against
 * today's internal names. The cost is said out loud: a two-word name like `crmCustomer` is caught only
 * through its head, and a two-word form whose head is not in the list (`subjectScope`) is not judged —
 * better to miss a shape that does not exist yet than to refuse ordinary business text. An identifier
 * of three or more words (a pinyin nickname like `zhangSanFeng` included) is refused, which is the same
 * trade the underscore rule already makes for `zhang_san_feng`.
 *
 * camelCase 形态的内部名，靠两个形状判：**三段以上的标识符写法**，以及**以本控制台声明的内部词汇表的首词
 * 开头**的写法。
 *
 * 为什么不能只写一条「任何 camelCase」。导出格里的 camelCase 是常态：品牌（`iPhone`）、普通词形
 * （`boardGame`）、人名（`johnSmith`）都长这样；一条通吃会把正常导出整份拒掉。而内部名的 camelCase
 * 不是任意的 —— 它们是把**已有的 snake_case 词表**去掉分隔符得到的：`crm_customer` → `crmCustomer`，
 * `crm_customer_scope` → `crmCustomerScope`，`risk_policy` → `riskPolicy`。所以判据按**声明**取词：
 *
 *   · 命名空间与表名前缀，来自 `labels.ts` 的 `RESULT_TYPES` / `TOOLS`（`crm` · `pm` · `bpm` · `fms` ·
 *     `infra` · `yudao` · `keelbase` · `system` · `notify`）；
 *   · 快照与台账的列名词，来自本文件那条七名列名规则与 `gateFromRow` 读的协议字段（`owner` · `user` ·
 *     `before` · `after` · `execution` · `conversation` · `requires` · `revoke` · `audit` · `effect` ·
 *     `claim`）；
 *   · 六道检查名的首词（`risk` · `tool` · `role` · `feature` · `admin` · `agent`）。
 *
 * **业务名词故意不在内**（`deal` · `follow` · `customer`）：它们是读者自己的词，`followUp` 这样的写法
 * 会出现在正常行文里；以它们开头的内部名（`followUpStatus` · `dealStatus`）仍由上面那条七名列名规则与
 * 「三段以上」这条形状兜住。
 *
 * 本文件拿不到 `labels.ts`（它保持不依赖 Vue、也不依赖宿主 import，`node --test` 直接跑），故首词在这里
 * 镜像一份；`scripts/yd42-six-questions.test.mjs` 用真例钉住镜像不漏掉今天的两类内部名。
 *
 * 代价写在明处：`crmCustomer` 这类两段一名内部名命中靠首词；首词不在表内的两段写法（`subjectScope`）
 * 不判 —— 宁可少判一条尚不存在的形态，也不拿正常业务文本去换。三段以上的标识符写法（拼音昵称
 * `zhangSanFeng` 也算）会被拒，这与下划线规则今天拒 `zhang_san_feng` 是同一条取舍。
 *
 *   · namespaces and table prefixes from `labels.ts`'s `RESULT_TYPES` / `TOOLS` (`crm` · `pm` · `bpm` ·
 *     `fms` · `infra` · `yudao` · `keelbase` · `system` · `notify`);
 *   · snapshot and ledger column words from this file's seven-name rule and the protocol fields
 *     `gateFromRow` reads (`owner` · `user` · `before` · `after` · `execution` · `conversation` ·
 *     `requires` · `revoke` · `audit` · `effect` · `claim`);
 *   · the first word of each of the six check names (`risk` · `tool` · `role` · `feature` · `admin` ·
 *     `agent`).
 */
const INTERNAL_HEADS = [
  // namespaces / table prefixes (labels.ts: RESULT_TYPES + TOOLS)
  'crm', 'pm', 'bpm', 'fms', 'infra', 'yudao', 'keelbase', 'system', 'notify',
  // schema / ledger / protocol words (this file's seven-name rule + gateFromRow)
  'owner', 'user', 'before', 'after', 'execution', 'conversation', 'requires', 'revoke', 'audit', 'effect', 'claim',
  // head words of the six check names
  'risk', 'tool', 'role', 'feature', 'admin', 'agent',
]

const CAMEL_HEADED = new RegExp(`\\b(?:${INTERNAL_HEADS.join('|')})(?:[A-Z][a-z0-9]+)+\\b`)

/**
 * Whether an answer carries an **internal name**. This is what the reverse proof runs: hand back a
 * version that leaks an internal tool name, a table name or an execution id, and this has to catch it —
 * which is what makes that operation score zero.
 *
 * 一条答案里有没有**内部名**。反向可证就用它：把内部工具名、表名、执行线程 id 透出来的那份交回来时，
 * 这里必须判出来，于是那次记 0 格。
 */
const INTERNAL_PATTERNS = [
  // snake_case identifiers: tool names (`update_crm_customer`) and result types (`crm_customer`).
  /\b[a-z][a-z0-9]*(?:_[a-z0-9]+)+\b/,
  // snapshot field names that belong to the schema rather than to the business.
  /\b(ownerUserId|dealStatus|followUpStatus|beforeSnapshot|afterSnapshot|executionId|conversationId)\b/,
  // A camelCase identifier with **two lowercase→uppercase turns** in one token (`crmCustomerScope`). One
  // turn (iPhone, macOS, iOS, eBay, pValue, johnSmith) cannot be told apart from prose, a brand or a
  // person's login, and a run of capitals (`OS` in `macOS`) is not a hump of its own.
  //
  // 驼峰标识符：小写起头、同一个词里有**两次**「小写紧跟大写」的转折。一次转折（iPhone、macOS、
  // iOS、eBay、pValue、johnSmith）与普通行文、品牌名、人名无法区分；连续大写（`macOS` 的 OS）也不算一段。
  /\b[a-z][a-zA-Z0-9]*(?:[a-z][A-Z])[a-zA-Z0-9]*(?:[a-z][A-Z])[a-zA-Z0-9]*\b/,
  // an execution id / thread id.
  /\b[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\b/i,
  // camelCase, identifier-shaped: three words or more (`crmCustomerScope`, `updateCrmCustomer`).
  /\b[a-z][a-z0-9]*(?:[A-Z][a-z0-9]+){2,}\b/,
  // camelCase opening with a declared internal head (`crmCustomer`, `riskPolicy`, `bpmTask`).
  CAMEL_HEADED,
]

/**
 * An outcome code standing **alone** in a cell also counts as leaking: the criterion asks for the
 * business meaning, not the enum's name. It fires only when the whole cell is that code — "declined"
 * inside an English sentence is ordinary prose, not a leak.
 *
 * 一个结局码**独自**站在一格答案里，也算是透出内部名 —— 判据要的是业务含义，不是枚举名。它只在整格
 * 就是那个码时命中：英文句子里出现 declined 这样的词是正常行文，不该被当成泄漏。
 */
const BARE_CODE = /^\s*(executed|attempted|refused|declined|blocked|failed|revoked|pending|approved|timeout)\s*$/

/** The internal names an answer leaks, most of them first. */
export function leaksIn(text) {
  const bare = String(text ?? '').match(BARE_CODE)
  if (bare) return [bare[1]]
  const found = []
  for (const pattern of INTERNAL_PATTERNS) {
    const hit = String(text ?? '').match(pattern)
    // One name can trip several patterns at once (`ownerUserId` trips the seven-name rule, the
    // three-word shape and the head word); report it once.
    // 同一条名字可以同时命中几条规则（`ownerUserId` 命中七名列名、三段形状与首词三条）—— 报一次就够。
    if (hit && !found.includes(hit[0])) found.push(hit[0])
  }
  // One token can fall under two forms (`ownerUserId` is both a listed field name and a two-hump
  // camelCase). Dedupe keeps one entry per distinct name; note that each form reports only its first
  // match, so this is not a complete list of every internal name, and the order is the rule order.
  //
  // 同一个词可能同时落进两条词形（`ownerUserId` 既是登记的字段名，也是两段驼峰）。去重后每个名字只留
  // 一条；要注意每条词形只取首个匹配，所以这不是全部内部名的清单，顺序也是规则顺序、不是文本顺序。
  return [...new Set(found)]
}

/**
 * How many cells one answer set scores: a cell counts only when it has an answer **and** carries no
 * internal name. One leaking cell zeroes the whole set — the criterion says a version that hands back an
 * internal name scores zero for that operation, not that it loses a point.
 *
 * 一份六问答案的格数：每格有答案、且**不含**内部名，才计 1 格。一格透出内部名即整份记 0 ——
 * 那正是判据里「交回内部名 ⇒ 该次记 0 格」那一条，不是「扣一分」。
 */
export function scoreSix(answers) {
  let cells = 0
  for (const answer of answers) {
    if (leaksIn(answer.text).length) return { cells: 0, leaked: leaksIn(answer.text), answer: answer.key }
    if (answer.answered && answer.text && answer.text !== BLANK) cells += 1
  }
  return { cells, leaked: [] }
}
