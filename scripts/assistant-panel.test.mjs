// SPDX-License-Identifier: Apache-2.0
//
// The confirmation card must draw **the business facts this write will use**. The 2026-10-25 M7 reader
// could only say "the arguments are not shown here", so "who is about to be created" was a guess from the
// tool's name. The runtime already serves those facts in `arguments`; the page was the missing half. Run:
//
//     node --test scripts/assistant-panel.test.mjs
//
// Source-level for the same reason as `boundary-page.test.mjs`: this repository ships no Vue test runner
// and the UI checkout it builds from is disposable.
//
// 「待确认」卡要写出**这次写入要用的业务事实**。2026-10-25 的 M7 读者在这一步只能说「入参不在这里显示」，
// 于是「要建的到底是谁」只能凭工具名去猜。运行时**早已**在 `arguments` 里供出这些事实，缺的是页面把它们画出来。
// 运行：
//
//     node --test scripts/assistant-panel.test.mjs
//
// 与 `boundary-page.test.mjs` 同一条理由停在源码层：本仓不带 Vue 测试运行器，构建所依的 UI 检出是一次性的。
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const PAGE = 'keelbase-ui/host-overlay/src/views/keelbase/assistant/AssistantPanel.vue'
const PATCH = 'keelbase-ui/host-patches/0002-governance-ui.patch'
const API = 'keelbase-ui/host-overlay/src/keelbase/governanceApi.ts'
const ASSISTANT_API = 'keelbase-ui/host-overlay/src/keelbase/assistantApi.ts'

const page = readFileSync(join(ROOT, PAGE), 'utf8')
const api = readFileSync(join(ROOT, API), 'utf8')
const assistantApiSource = readFileSync(join(ROOT, ASSISTANT_API), 'utf8')
const template = page.slice(page.indexOf('<template>'), page.indexOf('<script'))
const script = page.slice(page.indexOf('<script'), page.lastIndexOf('</script>'))

/** 入参名要给读者语言的词；控制台不认识的键原样显示，故这张表只需覆盖本部署会出现的那些。 */
const KNOWN_ARGS = [
  'name', 'id', 'customerId', 'content', 'note', 'mobile', 'level', 'source', 'remark', 'requestedAt',
]

function objectAt(text, start) {
  let depth = 0
  let quote = ''
  for (let i = start; i < text.length; i += 1) {
    const ch = text[i]
    if (quote) {
      if (ch === '\\') i += 1
      else if (ch === quote) quote = ''
      continue
    }
    if (ch === "'" || ch === '"') quote = ch
    else if (ch === '{') depth += 1
    else if (ch === '}') {
      depth -= 1
      if (depth === 0) return text.slice(start, i + 1)
    }
  }
  throw new Error('unbalanced object literal')
}

function assistantCardMessages() {
  const patch = readFileSync(join(ROOT, PATCH), 'utf8')
  const marker = '+    assistantCard: {'
  const blocks = []
  for (let at = patch.indexOf(marker); at !== -1; at = patch.indexOf(marker, at + marker.length)) {
    const raw = objectAt(patch, patch.indexOf('{', at))
    const js = raw
      .split('\n')
      .map((line) => line.replace(/^\+/, ''))
      .join('\n')
    blocks.push(new Function(`return (${js})`)())
  }
  assert.equal(blocks.length, 2, 'the patch carries exactly two assistantCard message blocks (English + Chinese)')
  const en = blocks.find((b) => b.pending === 'Waiting for you')
  const zh = blocks.find((b) => b.pending === '待确认')
  assert.ok(en && zh, 'the English and Chinese assistantCard blocks exist')
  return { en, zh }
}

test('F-1: the card draws the arguments through the reader-language helpers', () => {
  assert.match(template, /t\('keelbase\.assistantCard\.argsTitle'\)/, 'the card no longer titles the arguments')
  assert.match(template, /argEntries\(c\)/, 'the card no longer lists the arguments')
  assert.match(template, /argLabel\(a\.key\)/, 'an argument key no longer goes through argLabel')
  assert.doesNotMatch(
    template,
    /入参不在这里显示/,
    'the old note is back: it tells the reader the facts are withheld when the runtime serves them',
  )
  assert.match(script, /const i18nKey = `keelbase\.assistantCard\.arg\.\$\{key\}`/, 'argLabel no longer keys off the argument name')
  assert.match(script, /te\(i18nKey\) \? t\(i18nKey\) : key/, 'argLabel no longer falls back to the raw key')
})

test('F-1: both languages name every argument this deployment sends', () => {
  const { en, zh } = assistantCardMessages()
  for (const [lang, block] of [['en', en], ['zh', zh]]) {
    assert.ok(block.argsTitle && block.noArgs, `${lang} is missing the arguments copy`)
    for (const key of KNOWN_ARGS) {
      assert.ok(block.arg[key], `${lang} has no name for the argument \`${key}\``)
    }
  }
  assert.deepEqual(Object.keys(zh.arg).sort(), Object.keys(en.arg).sort(), 'the two languages disagree on the argument list')
  // 卡片的四个按钮同样两种语言都有 —— 这张卡不应半翻译。
  for (const key of ['pending', 'decline', 'approve', 'impact']) {
    assert.ok(en[key] && zh[key], `the card's \`${key}\` is missing in one language`)
  }
})

test('W11: "revocable" leads somewhere — the panel revokes in place under the write gate', () => {
  // W11 (2026-12-07): the label used to be a dead end; revoking meant opening the Action Center.
  // The panel now calls the existing `DELETE /ai/tool-effects/{id}` behind the same `canWrite` gate
  // the governance pages use, so an audit reader still gets no control and the server's ownership
  // check is unchanged.
  //
  // W11（2026-12-07）：这个标签过去是死路，撤销要另开行动中心。面板现在走已存在的
  // `DELETE /ai/tool-effects/{id}`，并与治理页同一道 `canWrite` 闸，故审计读者仍没有控件，
  // 服务端的归属校验也不变。
  assert.match(template, /e\.revocable && canWrite/, 'the in-place revoke is no longer behind the write gate')
  assert.match(template, /@click="revoke\(e\)"/, 'the revocable row no longer offers revoke')
  assert.match(script, /function revoke\(e: EffectRow\)/, 'the revoke handler is gone')
  assert.match(script, /effectApi\.revoke\(e\.id\)/, 'the handler no longer calls the runtime revoke')
  assert.match(script, /const \{ canWrite \} = useConsoleWriteAllowed\(\)/, 'the write gate is not read')
})

test('R2: the completed turn offers revoke — the strip calls the existing revoke', () => {
  // R2 (2026-12-16), roadmap VP:377: after the assistant executes a write, the revoke entry belongs at
  // the completion of that turn, not only in the ledger card below. The strip reads the rows this page's
  // turn wrote (ledger ids above the pre-turn floor), keeps only revocable ones, and reuses `revoke(e)`
  // so it goes through the same `DELETE /ai/tool-effects/{id}` and write gate. The ledger must be read
  // from its **last** page: `/ai/tool-effects` is oldest-first, so page 1 would never hold the new rows.
  //
  // R2（2026-12-16），roadmap VP:377：助手执行完一处写，撤销入口应当就在这一轮完成的地方，而不只在下面的
  // 台账卡里。撤销条读本页这一轮写下的行（台账 id 高于本轮起点），只留可撤的，并复用 `revoke(e)`，
  // 故走的仍是同一条 `DELETE /ai/tool-effects/{id}` 与写闸。台账必须读**末页**：`/ai/tool-effects`
  // 按最旧在前排，第 1 页永远装不下新行。
  assert.match(template, /v-for="e in turnEffects"/, 'the completed turn no longer lists its writes')
  assert.match(template, /turnEffects\.length && canWrite/, 'the turn strip is no longer behind the write gate')
  const strip = template.slice(template.indexOf('class="turn-effects"'), template.indexOf('panel-footer'))
  assert.ok(strip.length > 0, 'the turn strip block is missing from the template')
  assert.match(strip, /@click="revoke\(e\)"/, 'the turn strip does not revoke through the existing handler')
  assert.match(script, /const floor = effects\.value\.reduce/, 'the turn no longer records the pre-turn ledger floor')
  assert.match(script, /turnEffects\.value = floor === null \? \[\] : effects\.value\.filter/, 'the turn strip is no longer derived from the ledger')
  assert.match(script, /e\.id > floor && e\.revocable/, 'the turn strip no longer keeps only this turn\'s revocable rows')
  assert.match(script, /const sessionConversationId = sessionId\.value === null \? undefined : String\(sessionId\.value\)/, 'the session id is no longer turned into the ledger filter')
  assert.match(script, /effectApi\.list\(1, 1, undefined, sessionConversationId\)/, 'the ledger total is not read with the session filter')
  assert.match(script, /effectApi\.list\(lastPage, EFFECT_WINDOW, undefined, sessionConversationId\)/, 'the last page is not read with the session filter')
  assert.match(script, /Math\.ceil\(head\.total \/ EFFECT_WINDOW\)/, 'the ledger is no longer read from its last page')
})

test('BL-95 A: the ledger read can be narrowed to one conversation', () => {
  // BL-95 option A (2026-12-17): the server has carried and filtered `conversationId` all along
  // (`EffectController.list`); the missing half was this client, which never asked. The filter stays
  // optional so the audit pages keep their global window.
  //
  // BL-95 A（2026-12-17）：服务端一直在带、也一直能按 `conversationId` 筛选（`EffectController.list`）；
  // 缺的是这个客户端，它从没问过。筛选保持可选，审计那几页仍用全局窗口。
  assert.match(api, /conversationId\?: string/, 'the ledger call takes no conversation filter')
  assert.match(api, /\.\.\.\(conversationId \? \{ conversationId \} : \{\}\)/, 'the conversation filter is not put on the wire')
})

test('BL-95 A2: opening a session re-reads the ledger for that session', () => {
  // Switching sessions used to leave the ledger card on the previous page until the next turn. Opening is
  // a read of that session, so the card follows; `send()` opts out with `false` because it reads once more
  // after setting the turn floor, and two reads of one turn would be one too many.
  //
  // 切换会话过去会让台账卡停在上一次那一页，直到下一轮才刷新。打开就是对那条会话的读取，卡片要跟着换；
  // `send()` 传 `false` 退出这次多读，因为它在设好本轮起点后会再读一次，一轮读两次就多了一次。
  const openBody = script.slice(script.indexOf('async function open'), script.indexOf('async function startNew'))
  assert.match(script, /async function open\(id: number, refresh = true\)/, 'open no longer takes the refresh flag')
  assert.match(openBody, /if \(refresh\) await loadCards\(\)/, 'opening a session no longer refreshes the ledger')
  assert.match(openBody, /await scrollToEnd\(\)/, 'open no longer scrolls after the refresh')
  assert.match(script, /await open\(sessionId\.value, false\)/, 'send no longer opts out of the extra ledger read')
  assert.match(template, /@change="open"/, 'the session picker no longer opens through open()')
})

test('BL-95 B: read-only tool calls are listed per session and per turn', () => {
  // BL-95 option B (2026-12-27): the runtime ledger records writes only, so the panel asks the host for
  // the session's read-only calls (the host projects them from the audit chain). The session card lists
  // the newest reads; the completed turn lists the ones above the pre-turn audit-row floor, the same
  // monotonic key the revoke strip uses. A read has no revoke action, so its strip is not behind the
  // write gate.
  //
  // BL-95 选项 B（2026-12-27）：运行时台账只记写，故面板向宿主问该会话的只读调用（宿主从审计链投影）。
  // 会话卡列最新的读；完成的那一轮列高于「本轮之前审计行下限」的那些，与撤销条同一个单调键。读没有可撤
  // 动作，故它的条不进写闸。
  assert.match(assistantApiSource, /toolCalls: \(sessionId: number, limit = 10\)/, 'the read-call face is missing from the API')
  assert.match(assistantApiSource, /url: '\/keelbase\/assistant\/tool-calls'/, 'the read-call face uses the wrong route')
  assert.match(assistantApiSource, /params: \{ sessionId, limit \}/, 'the read-call face does not narrow by session')
  assert.match(script, /assistantApi\.toolCalls\(sessionId\.value, EFFECT_WINDOW\)/, 'the panel no longer reads this session\'s tool calls')
  assert.match(script, /const readFloor = readCalls\.value\.reduce/, 'the turn no longer records the pre-turn read floor')
  assert.match(script, /turnReads\.value = readFloor === null \? \[\] : readCalls\.value\.filter/, 'the turn reads are not derived from the read face')
  assert.match(script, /c\.id > readFloor/, 'the turn reads do not keep only this turn\'s rows')
  assert.match(template, /v-for="c in turnReads"/, 'the completed turn no longer lists what it read')
  assert.match(template, /v-for="c in readCalls"/, 'the session card no longer lists reads')
  assert.match(template, /t\('keelbase\.assistant\.panel\.readCalls'/, 'the read card has no title')
  assert.match(template, /t\('keelbase\.assistant\.panel\.turnReads'/, 'the turn read strip has no title')
  const patch = readFileSync(join(ROOT, PATCH), 'utf8').replace(/\r\n/g, '\n')
  for (const key of ['readCalls', 'turnReads', 'readsNote']) {
    const hits = patch.match(new RegExp(`\\+\\s*${key}: `, 'g')) || []
    assert.equal(hits.length, 2, `\`${key}\` must be in both language blocks`)
  }
})

test('Q-18: a confirmation is decided once, and the card says when it has expired', () => {
  // Measured usability review (2026-12-27): a double click on 「批准」 sent two decisions; the second lost
  // the race and surfaced a raw 「裁决没有通过」 to the reader. The in-flight set makes the second click a
  // no-op and the button carries its own loading state. An expired card is a card that can no longer be
  // decided: it says so instead of offering two live buttons.
  //
  // 可用性评审实测（2026-12-27）：连点两次「批准」会发出两条裁决，后到的那条输掉，读者看到的是一句原始的
  // 「裁决没有通过」。在途集合让第二次点击成为空操作，按钮自带 loading。过期的卡已经不能裁决：它直接说出来，
  // 而不是摆着两个还能点的按钮。
  assert.match(script, /const deciding = reactive\(new Map<string, 'approve' \| 'decline'>\(\)\)/, 'there is no in-flight set')
  assert.match(script, /if \(deciding\.has\(token\)\) return/, 'a second click is still sent')
  assert.match(script, /deciding\.set\(token, decision\)/, 'the in-flight set is never filled')
  assert.match(script, /finally \{\s*deciding\.delete\(token\)\s*\}/, 'the in-flight set is never released')
  assert.match(template, /:loading="deciding\.get\(c\.token\) === 'approve'"/, 'the approve button carries no loading state')
  assert.match(template, /:disabled="deciding\.has\(c\.token\) \|\| expiredCard\(c\)"/, 'the buttons stay live while deciding or after expiry')
  assert.match(script, /function expiredCard\(c: ConfirmationItem\): boolean/, 'expiry is not computed')
  assert.match(template, /t\('keelbase\.assistantCard\.expired'\)/, 'the expired card has no wording')
  // Wall clock: a card can pass its expiry while it sits on screen, and nothing else on the panel
  // changes at that moment. `Date.now()` in the render path is not reactive, so the panel keeps its own
  // tick; without it the card held two live buttons (and no 「已超时」) until some unrelated re-render.
  //
  // 墙钟：一张卡可能在**停在屏幕上**时越过有效期，而那一刻面板上没有别的东西会变。渲染路径里的
  // `Date.now()` 不进响应式，故面板自带一拍；没有它，卡片会一直摆着两个还能点的按钮（也不显示「已超时」），
  // 直到某次无关的重画。
  assert.match(script, /const nowMs = ref\(Date\.now\(\)\)/, 'expiry reads a clock that never ticks')
  assert.match(script, /at <= nowMs\.value/, 'expiry still reads Date.now() on the render path')
  assert.match(script, /setInterval\(/, 'the panel has no tick to notice a card expiring on screen')
  assert.match(script, /onUnmounted\(\(\) => \{[\s\S]*?clearInterval/, 'the tick outlives the panel')
})

test('Q-18: a write card names the record in the reader’s words, not the table name', () => {
  // The review saw `crm_customer · #15` on the card. The console already owns a word per record type
  // (`keelbase.record.*`, used by the audit page); the card now takes the same road and falls back to the
  // runtime's own word only for a type this console has no name for.
  //
  // 评审看到的卡片上写着 `crm_customer · #15`。控制台本来就有每种记录的词条（`keelbase.record.*`，审计页
  // 在用）；卡片改走同一条路，只有控制台没有名字的类型才回落到运行时自己的写法。
  assert.match(script, /const typeKey = e\.resultType \? `keelbase\.record\.\$\{e\.resultType\}` : ''/, 'the card no longer looks the record type up')
  assert.match(script, /te\(typeKey\) \? t\(typeKey\) : \(e\.resultType \|\| '—'\)/, 'the card no longer falls back when the type has no name')
  assert.doesNotMatch(script, /const parts = \[e\.resultType \|\| '—'/, 'the raw table name is still printed first')
  const patch = readFileSync(join(ROOT, PATCH), 'utf8').replace(/\r\n/g, '\n')
  // Two namespaces carry a `crm_customer` word (`keelbase.resultType.*` and `keelbase.record.*`); the card
  // reads the **record** one, so the block is what is checked, not a bare line count.
  // 两个命名空间都有 `crm_customer` 的词（`keelbase.resultType.*` 与 `keelbase.record.*`）；卡片读的是
  // **record** 那个，故按块查，不按行数。
  const recordBlocks = [...patch.matchAll(/^\+ {4}record: \{\n([\s\S]*?)^\+ {4}\},$/gm)].map((m) => m[1])
  assert.equal(recordBlocks.length, 2, 'the patch carries exactly two `record` word blocks (English + Chinese)')
  assert.ok(recordBlocks.some((b) => /crm_customer: 'Customer'/.test(b)), 'the English record word is missing')
  assert.ok(recordBlocks.some((b) => /crm_customer: '客户'/.test(b)), 'the Chinese record word is missing')
  // The internal identifiers still have a home — the hover title — where a maintainer can read them and a
  // reader is not shown them: the registered tool name on the confirmation card, the runtime type on the
  // write row. `#<id>` stays on the face because it is what tells two writes of one kind apart.
  //
  // 内部标识仍有一个去处 —— 悬浮标题 —— 维护者读得到，读者不会被动看到：确认卡上的注册工具名、写那一行的
  // 运行时类型。`#<id>` 留在面上，因为同类两笔写要靠它才分得开。
  assert.match(template, /:title="c\.toolName \|\| ''"/, 'the confirmation card keeps no maintainer handle on the tool')
  assert.match(template, /:title="e\.resultType \|\| ''"/, 'the write row keeps no maintainer handle on the record type')
})

test('Q-18: a failed card read is an error state, not yesterday’s cards', () => {
  // `loadCards` had no error path: a fault left the previous cards on screen, looking current, and the
  // rejection surfaced nowhere. The panel now says the read failed and keeps the reason to itself.
  //
  // `loadCards` 没有错误路径：一次故障会把上一批卡片留在屏幕上、看着像最新的，而拒绝无人接住。面板现在
  // 说出来读失败了，原因不外露。
  const body = script.slice(script.indexOf('async function loadCards'), script.indexOf('async function loadSessions'))
  assert.match(body, /try \{/, 'loadCards still has no error path')
  assert.match(body, /cardsError\.value = /, 'the failure is not recorded')
  assert.match(body, /catch/, 'the failure is not caught')
  assert.match(script, /const cardsError = ref\(''\)/, 'there is no error state')
  assert.match(template, /t\('keelbase\.assistant\.panel\.cardsFailed'\)/, 'the panel has no sentence for a failed card read')
  // A fault that leaves only a sentence and no way forward makes the page look dead until the next turn.
  // The reader can ask again from the error block, and the button carries the read's own loading state.
  //
  // 一次故障若只留一句话、不给去路，页面在下一轮之前看着就像死了。读者能从错误块再问一次，按钮带这次读取
  // 自己的 loading 状态。
  assert.match(template, /@click="loadCards\(\)"/, 'the error block offers no way to ask again')
  assert.match(template, /:loading="cardsLoading"/, 'the retry button has no loading state')
  assert.match(script, /const cardsLoading = ref\(false\)/, 'there is no loading state for the card read')
})
