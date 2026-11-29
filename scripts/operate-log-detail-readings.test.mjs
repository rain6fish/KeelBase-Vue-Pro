// SPDX-License-Identifier: Apache-2.0
//
// N5 §K.2 (reader 2026-11-25): the native operation log's detail left 「操作人名字」 blank, so the
// reader could only identify the person by the number 「操作人编号」. The list was not blank because
// the same page's operator cell falls back to the narrow caller directory when the host's own
// `userName` is absent (`0008`); the detail renders `detailData.userName` and nothing else.
//
// The detail is handed the **list row** (`openDetail(scope.row)` → `detailRef.open(data)`); it never
// calls `/system/operate-log/get`. So the fix cannot be the server-side `@TransMethodResult` the 11-27
// hand-off proposed — that annotation would fill a field this dialog does not read. The fix is to give
// the detail the same fallback the list already has: name the row's `userId` through the one narrow
// directory, and say the name was not recorded rather than leaving the cell empty.
//
// Main's U-3 later added `@TransMethodResult` to `getOperateLog` anyway (`1d734cedd4`). It neither
// duplicates nor conflicts with this patch: `/page` already carried the annotation, so the row the
// dialog opens is translated the same way it always was, and `/get` is a path this dialog never takes.
//
// The same dialog also renders the time without a zone (D-3, 11-27 §3.2). The time cell now takes the
// six questions' own `zonedTime`, so it carries `UTC±HH:MM` like the list column, the console's
// second-entry panel and the audit chain — the fourth surface, made to agree with the other three.
//
// Run: node --test scripts/operate-log-detail-readings.test.mjs
//
// N5 §K.2（读者 2026-11-25）：宿主操作日志的详情里「操作人名字」是空的，读者只能靠「操作人编号」认人。
// 列表不空，是因为同一页的操作人格在宿主自己的 `userName` 缺失时会回落到窄名录（`0008`）；详情只渲染
// `detailData.userName`，没有回落。
//
// 详情拿到的是**列表那一行**（`openDetail(scope.row)` → `detailRef.open(data)`），从不调
// `/system/operate-log/get`。故 11-27 交接件提出的服务端 `@TransMethodResult` 修不了它 —— 那个注解填的
// 字段这个弹窗根本不读。改法是给详情补上列表已有的那条回落：按行的 `userId` 问同一条窄名录，配不出名字
// 时明写「姓名未记录」，而不是留一格空白。
//
// 主线 U-3 后来仍给 `getOperateLog` 补了 `@TransMethodResult`（`1d734cedd4`）。它与本补丁既不重复、也不
// 冲突：`/page` 本来就带着这个注解，故弹窗打开的那一行翻译方式未变；而 `/get` 是弹窗从不走的路径。
//
// 同一弹窗的时间还不带时区（D-3，11-27 §3.2）。时间格现在走六问自己的 `zonedTime`，因此带上
// `UTC±HH:MM`，与列表列、控制台第二入口面板、审计链一致 —— 第四个面，向另外三个看齐。
//
// 运行：node --test scripts/operate-log-detail-readings.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'
import { readdirSync, readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const read = (p) => readFileSync(join(ROOT, p), 'utf8').replace(/\r\n/g, '\n')

const PATCH_FILE = '0009-operate-log-detail.patch'
const PATCH = `keelbase-ui/host-patches/${PATCH_FILE}`
const UPSTREAM = 'src/views/system/operatelog/OperateLogDetail.vue'

/** 补丁新增的行，去掉 `+++` 文件头。 / The lines a patch adds, minus the `+++` file header. */
const added = (text) =>
  text
    .split('\n')
    .filter((line) => line.startsWith('+') && !line.startsWith('+++'))
    .map((line) => line.slice(1))
    .join('\n')

const existing = () => readFileSync(join(ROOT, PATCH), 'utf8')

test('the patch touches exactly one upstream file — the detail dialog beside the list', () => {
  const patch = existing()
  const targets = [...patch.matchAll(/^diff --git a\/(.+?) b\/(.+)$/gm)].map((m) => m[2])
  assert.deepEqual(targets, [UPSTREAM], 'the detail patch must edit the detail dialog and nothing else')
})

test('the name cell resolves through the same directory the list and the audit chain use', () => {
  const lines = added(existing())
  assert.match(lines, /import \{ resolveCallerNames \} from '@\/keelbase\/callerNames'/, 'the dialog does not use the shared directory')
  assert.match(lines, /await resolveCallerNames\(\[data\.userId\]\)/, 'the dialog never asks the directory for the row it opened')
  assert.match(lines, /const whoText = computed\(/, 'the name cell is not derived from the resolved names')
})

test('the name cell prefers the host’s own name, falls back to the directory, and never shows a blank or a bare id', () => {
  const lines = added(existing())
  assert.match(lines, /if \(row\.userName\) return row\.userName/, 'the host’s own name is no longer preferred')
  assert.match(lines, /if \(!row\.userId\) return '未记录'/, 'a row with no caller no longer says so')
  assert.match(lines, /name && name !== String\(row\.userId\) \? name : '姓名未记录'/, 'an unnamed id may still be printed as the name')
  assert.match(lines, /\{\{ whoText \}\}/, 'the name cell no longer renders whoText')
})

test('the time goes through the six questions’ formatter, and the zone-less formatter is gone', () => {
  const lines = added(existing())
  assert.match(lines, /import \{ zonedTime \} from '@\/keelbase\/sixQuestions\.mjs'/, 'the dialog does not import the shared formatter')
  assert.match(lines, /\{\{ zonedTime\(detailData\.createTime\) \}\}/, 'the detail time no longer goes through zonedTime')
  assert.doesNotMatch(lines, /formatDate/, 'a zone-less formatter is still imported or used')
  assert.match(existing(), /^-\s*\{\{ formatDate\(detailData\.createTime\) \}\}/m, 'the zone-less time cell is not replaced')
})

test('the blank cell is replaced, and the keys around it are kept', () => {
  const patch = existing()
  assert.match(patch, /^-\s*\{\{ detailData\.userName \}\}/m, 'the blank upstream cell is not replaced')
  assert.doesNotMatch(patch, /^-\s*\{\{ detailData\.userId \}\}/m, 'the operator id was deleted with the blank name')
  assert.doesNotMatch(patch, /^-\s*\{\{ detailData\.bizId \}\}/m, 'the business key was deleted with the blank name')
})

test('one patch, no structural change: no new file, no rename', () => {
  const patches = readdirSync(join(ROOT, 'keelbase-ui/host-patches')).filter((name) => name.endsWith('.patch'))
  assert.ok(patches.includes(PATCH_FILE), 'the detail patch is not in host-patches/')
  const own = existing()
  assert.doesNotMatch(own, /^rename (from|to) /m, 'a rename is more than a reading fix')
  assert.doesNotMatch(own, /^new file mode/m, 'the patch adds a file where a reading fix should not')
})
