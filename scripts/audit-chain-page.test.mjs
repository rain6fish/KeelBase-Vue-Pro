// SPDX-License-Identifier: Apache-2.0
//
// 审计链页展开一行时必须真的画出来。2026-10-25 的缺陷是：展开块调用了 `toolRisk(row)`，而它既没有
// 定义也没有导入 —— 编译成渲染上下文上一个不存在的成员，展开任意一行时抛 TypeError，Element Plus 的
// 表体整块不渲染（数据仍在、摘要与分页仍说 4 行），而构建与既有门禁全绿。运行：
//
//     node --test scripts/audit-chain-page.test.mjs
//
// 与 `boundary-page.test.mjs` 同一条理由停在源码层：本仓不带 Vue 测试运行器，而它构建所依的 UI 检出
// 是一次性的（`target/`），故挂载 SFC 的测试只会在本机绿、下次取树就没了。这里钉两件事：展开块里每个
// 被调用的 helper 都能在同一文件里找到定义或导入；以及 Q3 依赖的那几条规则（恰好一个候选、读
// `targetExists`、风险级取自清单）。
//
// The audit chain page's expanded row has to actually draw. The defect of 2026-10-25: the expand block
// called `toolRisk(row)`, which was neither defined nor imported — compiled into a render-context member
// that did not exist, so expanding any row threw a TypeError and Element Plus rendered no table body
// (the data was still there; the summary and pager still read 4 rows), while the build and every
// existing gate stayed green. Run with:
//
//     node --test scripts/audit-chain-page.test.mjs
//
// Source-level for the same reason as `boundary-page.test.mjs`: this repository ships no Vue test
// runner, and the UI checkout it builds from is disposable (`target/`), so a test that mounted the SFC
// would pass here and vanish on the next fetch. It pins two things: every helper the expand block calls
// resolves in the same file, and the rules Q3 leans on (exactly one candidate, read `targetExists`, the
// risk level comes from the inventory).
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const PAGE = 'keelbase-ui/host-overlay/src/views/keelbase/governance/AuditChainPage.vue'

const page = readFileSync(join(ROOT, PAGE), 'utf8')
const script = page.slice(page.indexOf('<script'), page.lastIndexOf('</script>'))

/** Template-language constructs and globals a template may call without importing them. */
const BUILTINS = new Set([
  'if', 'for', 'while', 'switch', 'catch', 'return', 'typeof', 'new', 'await', 'in', 'of', 'function',
  'String', 'Number', 'Boolean', 'Array', 'Object', 'JSON', 'Math', 'Date',
  'parseInt', 'parseFloat', 'isNaN', 'encodeURIComponent', 'decodeURIComponent',
])

/** The expand column's block, from its opening tag to its closing one. */
function expandBlock(source) {
  const template = source.slice(source.indexOf('<template>'), source.indexOf('<script'))
  const start = template.indexOf('<el-table-column type="expand">')
  if (start < 0) return ''
  const end = template.indexOf('</el-table-column>', start)
  return end < 0 ? '' : template.slice(start, end)
}

/** Names the block calls, excluding member calls (`row.foo()`) and property access. */
function calledNames(block) {
  const names = new Set()
  for (const m of block.matchAll(/(?<![\w$.])([A-Za-z_$][\w$]*)\s*\(/g)) names.add(m[1])
  return names
}

/** Names the file's script defines: imports, declarations, and destructured bindings (e.g. `t`). */
function definedNames(source) {
  const body = source.slice(source.indexOf('<script'), source.lastIndexOf('</script>'))
  const names = new Set()
  for (const m of body.matchAll(/import\s*\{([^}]*)\}\s*from/g)) {
    for (const part of m[1].split(',')) {
      const name = part.trim().split(/\s+as\s+/).pop()
      if (name) names.add(name)
    }
  }
  for (const m of body.matchAll(/\b(?:function|const|let|var)\s+([A-Za-z_$][\w$]*)/g)) names.add(m[1])
  for (const m of body.matchAll(/\b(?:const|let|var)\s*\{([^}]*)\}\s*=/g)) {
    for (const part of m[1].split(',')) {
      const name = part.trim().split(':').pop().trim()
      if (name) names.add(name)
    }
  }
  return names
}

/** Slot props destructured in the block (`#default="{ row }"`), which the template may call. */
function slotAliases(block) {
  const names = new Set()
  for (const m of block.matchAll(/#default="\{([^}]*)\}"/g)) {
    for (const part of m[1].split(',')) {
      const name = part.trim().split(':').pop().trim()
      if (name) names.add(name)
    }
  }
  return names
}

/** Calls in the expand block that neither the script defines nor the template supplies. */
function undefinedCalls(source) {
  const block = expandBlock(source)
  const allowed = new Set([...definedNames(source), ...slotAliases(block), ...BUILTINS])
  return [...calledNames(block)].filter((name) => !allowed.has(name)).sort()
}

test('the expand column exists and draws the write-record line from a helper', () => {
  const block = expandBlock(page)
  assert.ok(block, 'no `type="expand"` column in the template')
  assert.match(block, /keelbase\.audit\.writeRecord/, 'the expansion no longer labels the write record')
  assert.match(block, /recordText\(row\)/, 'the expansion no longer draws the matched record')
})

test('every helper the expansion calls resolves in the same file', () => {
  assert.deepEqual(undefinedCalls(page), [])
})

test('the detector is not vacuous — an undefined helper is reported', () => {
  const broken = `<template>
  <el-table-column type="expand"><template #default="{ row }">{{ toolRisk(row) }}</template></el-table-column>
</template>
<script setup lang="ts">
const { t } = useI18n()
</script>`
  assert.deepEqual(undefinedCalls(broken), ['toolRisk'])

  const fixed = broken.replace('const { t } = useI18n()', 'const { t } = useI18n()\nfunction toolRisk(row) { return "" }')
  assert.deepEqual(undefinedCalls(fixed), [])
})

test('the write record is shown only when exactly one candidate matches', () => {
  assert.match(script, /near\.length === 1/, 'the "exactly one candidate" rule is gone')
  assert.match(
    script,
    /function recordState\(e: EffectRow\): string \{\s*if \(!e\.targetExists\)/,
    'the record state no longer reads targetExists',
  )
})

test('the risk level is read from the inventory, not typed into the page', () => {
  assert.match(
    script,
    /function toolRisk\(row: AuditRow\): string \{\s*return \(row\.tool \? inventory\.value\[row\.tool\]\?\.riskLevel : ''\) \|\| ''/,
    'toolRisk no longer takes the level from the tool inventory',
  )
})

// ── 覆盖声明卡：F-5（缺口说明双语）与 F-7（结论的参照系）────────────────────────────────────────
// ── the coverage card: F-5 (bilingual gap statements) and F-7 (what the verdict is relative to) ──

const PATCH = 'keelbase-ui/host-patches/0002-governance-ui.patch'

/** 取从 `start` 起的对象字面量，跳过引号里的花括号（与 `boundary-page.test.mjs` 同一手法）。 */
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

function coverageMessages() {
  const patch = readFileSync(join(ROOT, PATCH), 'utf8')
  const marker = '+    coverage: {'
  const blocks = []
  for (let at = patch.indexOf(marker); at !== -1; at = patch.indexOf(marker, at + marker.length)) {
    const raw = objectAt(patch, patch.indexOf('{', at))
    const js = raw
      .split('\n')
      .map((line) => line.replace(/^\+/, ''))
      .join('\n')
    blocks.push(new Function(`return (${js})`)())
  }
  assert.equal(blocks.length, 2, 'the patch carries exactly two coverage message blocks (English + Chinese)')
  const en = blocks.find((b) => b.cardTitle === 'Coverage statement')
  const zh = blocks.find((b) => b.cardTitle === '覆盖声明')
  assert.ok(en && zh, 'the English and Chinese coverage blocks exist')
  return { en, zh }
}

/**
 * 登记表的 11 条缺口（`KeelBase4J/conformance/coverage-gaps.json`，2026-10-27 核）。上游新增一条时这里
 * **应该红** —— 提醒补中文译文，或有意让它回落到运行时原句。
 *
 * The registry's eleven gaps (mirrored from `KeelBase4J/conformance/coverage-gaps.json`, checked
 * 2026-10-27). Adding one upstream **should** turn this red: either add a translation, or leave it to
 * fall back to the runtime's sentence deliberately.
 */
const REGISTERED_GAPS = [
  'chain-tail-deletion',
  'audit-granularity-off',
  'audit-granularity-write-drops-conversation-rows',
  'effect-change-not-captured',
  'chat-content-by-reference',
  'revoke-dispute-never-auto-cleared',
  'revoke-can-stall-indefinitely',
  'chain-verification-cached-without-deployment-identity',
  'risk-level-not-expressible-for-non-discrete-actions',
  'host-write-not-in-same-transaction',
  'host-ai-path-not-governed',
]

test('F-5: a gap statement and its severity go through the reader-language helpers', () => {
  const template = page.slice(page.indexOf('<template>'), page.indexOf('<script'))
  assert.match(template, /\{\{ gapText\(gap\) \}\}/, 'the gap statement no longer goes through gapText')
  assert.match(template, /\{\{ severityText\(gap\.severity\) \}\}/, 'severity no longer goes through severityText')
  assert.match(script, /const key = `keelbase\.coverage\.gap\.\$\{gap\.id\}`/, 'gapText no longer keys off the registered id')
  assert.match(script, /te\(key\) \? t\(key\) : gap\.statement/, 'gapText no longer falls back to the runtime sentence')
  assert.match(script, /const key = `keelbase\.coverage\.severity_\$\{severity\}`/, 'severityText no longer keys off the severity code')
})

test('F-5: every registered gap has a Chinese statement, and English keeps the runtime sentence', () => {
  const { en, zh } = coverageMessages()
  assert.deepEqual(Object.keys(zh.gap).sort(), [...REGISTERED_GAPS].sort(), 'the Chinese gap list and the registry disagree')
  for (const [id, text] of Object.entries(zh.gap)) {
    assert.ok(typeof text === 'string' && text.length > 20, `the translation for ${id} is too thin to stand on its own`)
  }
  // 英文不留副本：`gapText` 在 en 下回落到运行时原句，故 en.ts 里一出现 `gap` 就是一份会过期的译文。
  // English carries no copy: `gapText` falls back to the runtime sentence under en, so a `gap` table in
  // en.ts would be a translation fated to go stale.
  assert.equal('gap' in en, false, 'en must fall back to the runtime sentence, not carry its own copy')
})

test('F-7: the coverage card says what its verdict is relative to, in both languages', () => {
  const { en, zh } = coverageMessages()
  assert.match(zh.verdictWhat, /缺口登记表/, 'the Chinese note does not name the registry')
  assert.match(en.verdictWhat, /gap registry/, 'the English note does not name the registry')
  assert.match(zh.verdictWhat, /未知/, 'the Chinese note does not explain the unknown verdict')
  assert.match(en.verdictWhat, /unknown/, 'the English note does not explain the unknown verdict')
  assert.doesNotMatch(zh.verdict_unknown, /连漏了什么都说不出/, 'the old parenthetical is back')
  const template = page.slice(page.indexOf('<template>'), page.indexOf('<script'))
  assert.match(template, /t\('keelbase\.coverage\.verdictWhat'\)/, 'the note is not rendered')
})
