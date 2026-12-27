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
