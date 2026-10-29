// SPDX-License-Identifier: Apache-2.0
//
// 「待确认」卡要写出**这次写入要用的业务事实**。2026-10-25 的 M7 读者在这一步只能说「入参不在这里显示」，
// 于是「要建的到底是谁」只能凭工具名去猜。运行时**早已**在 `arguments` 里供出这些事实，缺的是页面把它们画出来。
// 运行：
//
//     node --test scripts/assistant-panel.test.mjs
//
// 与 `boundary-page.test.mjs` 同一条理由停在源码层：本仓不带 Vue 测试运行器，构建所依的 UI 检出是一次性的。
//
// The confirmation card must draw **the business facts this write will use**. The 2026-10-25 M7 reader
// could only say "the arguments are not shown here", so "who is about to be created" was a guess from the
// tool's name. The runtime already serves those facts in `arguments`; the page was the missing half. Run:
//
//     node --test scripts/assistant-panel.test.mjs
//
// Source-level for the same reason as `boundary-page.test.mjs`: this repository ships no Vue test runner
// and the UI checkout it builds from is disposable.
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const PAGE = 'keelbase-ui/host-overlay/src/views/keelbase/assistant/AssistantPanel.vue'
const API = 'keelbase-ui/host-overlay/src/keelbase/governanceApi.ts'
const PATCH = 'keelbase-ui/host-patches/0002-governance-ui.patch'

const page = readFileSync(join(ROOT, PAGE), 'utf8')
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

/**
 * YD-30 ②：工具卡按会话读。
 *
 * 运行时那一面（`/ai/tool-effects`）按调用方收束、再按 `conversationId` 收窄，而宿主早已把 ai1 会话号
 * 当 `conversationId` 传下去（`YudaoGovernedAgentTools`）。缺的最后一环在本仓的**读面**：面板此前从不带这个
 * 参数，于是卡片画的是调用方最近整本账、头一行还写着「我最近的写」。这组断言钉住接线本身 —— **撤掉它会红**。
 *
 * YD-30 ②: the tool card reads per conversation. The runtime face narrows by the caller and then by
 * `conversationId`, and the host has long passed the ai1 session id as that value. What was missing was
 * this repository's read side: the panel never named the conversation, so the card drew the caller's
 * whole recent ledger while its head said "my recent writes". These assertions pin the wiring itself —
 * **removing it turns them red**.
 */
const api = readFileSync(join(ROOT, API), 'utf8')

test('YD-30 ②: the ledger read can be narrowed to one conversation', () => {
  assert.match(
    api,
    /list:\s*\([^)]*conversationId\?:\s*string/,
    'effectApi.list no longer accepts a conversation id — the card can only ask for the whole ledger again',
  )
  assert.match(
    api,
    /\.\.\.\(conversationId \? \{ conversationId \} : \{\}\)/,
    'effectApi.list accepts a conversation id but no longer puts it on the query',
  )
})

test('YD-30 ②: the panel asks for the conversation it is showing', () => {
  assert.match(
    script,
    /const conversationId = sessionId\.value === null \? null : String\(sessionId\.value\)/,
    'the panel no longer derives the conversation id from the shown session',
  )
  assert.match(
    script,
    /effectApi\.list\(1, 10, undefined, conversationId\)/,
    'the panel reads the ledger without naming the conversation — the card is the caller\'s whole ledger again',
  )
  assert.match(
    script,
    /conversationId \? effectApi\.list/,
    'the panel reads the ledger even when no conversation is selected, so it can only draw another one\'s rows',
  )
})

test('YD-30 ②: switching sessions re-reads the card', () => {
  const start = script.indexOf('async function open(')
  assert.ok(start !== -1, 'open() is gone')
  // CRLF-tolerant: a checkout with `\r\n` must not silently widen this slice to the rest of the script.
  // 容忍 CRLF：否则 `\r\n` 检出会让这段切片悄悄扩到整个脚本，断言就永远是绿的。
  const end = script.slice(start).search(/\r?\n\}\r?\n/)
  assert.ok(end !== -1, 'could not find the end of open()')
  const openBody = script.slice(start, start + end)
  assert.match(
    openBody,
    /await loadCards\(\)/,
    'open() no longer re-reads the cards, so a switched session keeps drawing the previous one\'s writes',
  )
})

test('YD-30 ②: the copy stops claiming the card is the caller\'s recent ledger', () => {
  assert.doesNotMatch(template, /我最近的写/, 'the head still says "my recent writes"')
  assert.doesNotMatch(
    template,
    /只列写：本运行时按调用方只供写那一面/,
    'the stale note is back: it excuses a per-caller read when the card is now per-conversation',
  )
  assert.match(template, /本会话的写/, 'the card no longer says whose writes it is drawing')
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
