// SPDX-License-Identifier: Apache-2.0
//
// YD-19 ②: the decision-trace page must name every step type the frozen `trace-step` v3 contract can
// send, and must say what a tool call, a decision and a side effect actually did — not print the raw
// code and a dash. This gate pins the three places that decide it: the closed word set (`labels.ts`),
// the words themselves in both locales (`host-patches/0002`), and the line composer (`traceStepText.ts`).
// A type dropped from the set, a word dropped from a locale, or a composer branch removed turns red.
//
// YD-19 ②：决策轨迹页要认得出 `trace-step` v3 冻结词表能送的**每一种**步，并且说清工具调用、裁决、
// 副作用各做了什么 —— 不能只印原码和一个破折号。本门禁钉住决定这件事的三处：封闭词集（`labels.ts`）、
// 两种语言里的词（`host-patches/0002`）、以及拼行器（`traceStepText.ts`）。集合里少一类、某个语言少
// 一个词、或拼行分支被删，都会红。
//
// Run with: node --test scripts/trace-step-vocab.test.mjs
// 运行：node --test scripts/trace-step-vocab.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const read = (p) => readFileSync(join(ROOT, p), 'utf8')

const labels = read('keelbase-ui/host-overlay/src/keelbase/labels.ts')
const stepText = read('keelbase-ui/host-overlay/src/keelbase/traceStepText.ts')
const page = read('keelbase-ui/host-overlay/src/views/keelbase/governance/ConversationTracePage.vue')
const patch = read('keelbase-ui/host-patches/0002-governance-ui.patch')

const TYPES = ['input', 'assistant', 'tool_call', 'confirmation', 'effect', 'notice']

test('the closed step set carries all six contract values', () => {
  const line = labels.split('\n').find((l) => l.includes('const TRACE_STEPS'))
  assert.ok(line, 'TRACE_STEPS is gone')
  for (const type of TYPES) {
    assert.ok(line.includes(`'${type}'`), `TRACE_STEPS no longer names ${type}`)
  }
})

test('both locales carry a word for each of the six step types', () => {
  // Two traceStep blocks: the English one and the Chinese one. Each must name every type, or the page
  // falls back to the raw code in that language.
  // 两个 traceStep 块：英文与中文各一。每块都要有全部六类，否则那一种语言里页面会回落到原码。
  for (const type of TYPES) {
    const hits = patch.split('\n').filter((l) => new RegExp(`^\\+\\s+${type}:\\s*'`).test(l))
    assert.ok(hits.length >= 2, `the i18n patch names ${type} ${hits.length} time(s), expected both locales`)
  }
})

test('the composer says what a tool call, a decision and a side effect did', () => {
  for (const branch of ["case 'tool_call'", "case 'confirmation'", "case 'effect'"]) {
    assert.ok(stepText.includes(branch), `traceStepText no longer handles ${branch}`)
  }
  // The page must ask the composer instead of printing the raw type or a bare dash.
  // 页面要问拼行器，而不是印原类型或裸破折号。
  assert.match(page, /stepTextOf\(s\)/, 'the page no longer renders the composed step line')
  assert.match(page, /stepTypeText\(s\.type\)/, 'the page no longer renders the step-type word')
})

test('the coverage statement does not claim the old three-type shape', () => {
  // The statement describes what the page cannot reach (rows outside a conversation, the argument
  // string) — never a narrower step vocabulary. A sentence naming only input/assistant/notice is the
  // stale claim this gate exists to catch.
  // 覆盖声明只说这一页**到不了**什么（会话外的行、参数串），从不宣告更窄的步词表。只列
  // input/assistant/notice 的句子，正是本门禁要抓的过时主张。
  const lines = patch.split('\n').filter((l) => /^\+\s+trace: '/.test(l))
  assert.ok(lines.length >= 2, 'the trace coverage statement is missing from a locale')
  for (const line of lines) {
    assert.ok(!/input[\s/、,]*assistant[\s/、,]*notice/i.test(line), `coverage statement still names the old three types: ${line.slice(0, 80)}`)
  }
})
