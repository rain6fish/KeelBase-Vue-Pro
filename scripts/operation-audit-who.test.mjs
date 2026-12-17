// SPDX-License-Identifier: Apache-2.0
//
// YD-19 ④: the operation-audit page must state the caller from what the row actually carries — the
// host's directory name for a numeric `userId`, the runtime-preserved identity string in `username`
// when the id is null, and an honest "not recorded" when neither exists. A row must never print the
// bare id as a name, and never invent an id beside a string identity.
//
// YD-19 ④：操作审计页要按这一行**实际带着的**东西说调用方 —— 数字 `userId` 走宿主名录配名；
// `userId` 为空时用运行时保留在 `username` 里的身份字符串；两者都没有就说「未记录」。不得把裸 id
// 当名字印，也不得在字符串身份旁编一个 id。
//
// Run with: node --test scripts/operation-audit-who.test.mjs
// 运行：node --test scripts/operation-audit-who.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const read = (p) => readFileSync(join(ROOT, p), 'utf8')

const page = read('keelbase-ui/host-overlay/src/views/keelbase/governance/OperationAuditPage.vue')
const api = read('keelbase-ui/host-overlay/src/keelbase/governanceApi.ts')

test('the row type carries the runtime-preserved identity string', () => {
  const block = api.slice(api.indexOf('export interface OperationAuditRow'), api.indexOf('export interface OperationAuditPage'))
  assert.match(block, /username: string \| null/, 'OperationAuditRow no longer declares `username`')
})

test('the caller cell prefers the directory name, then the preserved string, then says not recorded', () => {
  const who = page.slice(page.indexOf('function whoText'), page.indexOf('function whoText') + 400)
  assert.match(who, /if \(row\.userId\) return names\.value\[String\(row\.userId\)\] \|\| t\('keelbase\.audit\.userUnnamed'\)/, 'a numeric id no longer goes through the host directory')
  assert.match(who, /return row\.username \|\| t\('keelbase\.audit\.userUnrecorded'\)/, 'the preserved identity string is no longer the fallback, or a row with neither no longer says so')
})

test('a string identity gets no invented id beside it', () => {
  // Both the detail block and the table cell draw the account line only when `userId` exists.
  // 明细块与表格单元格都只在 `userId` 存在时画账号行。
  const accountLines = page.match(/v-if="row\.userId"/g) ?? []
  assert.ok(accountLines.length >= 2, 'an account line is drawn without a numeric id')
  assert.doesNotMatch(page, /v-if="row\.username"[^>]*>#/, 'a username is drawn as if it were an id')
})
