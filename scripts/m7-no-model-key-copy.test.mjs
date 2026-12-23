// SPDX-License-Identifier: Apache-2.0
//
// Offline guard for the copy the m7 pre-flight reads. Item ⑥ classifies the assistant's **rendered** `.panel-error`
// text (`scripts/m7-preflight.mjs:692`) with one regex (`:704`), and that regex is the only thing deciding whether a
// missing model key lands in `no_model_key` or in `fail`. Running item ⑥ for real needs the stack, so this file
// checks the two headlines that can reach `.panel-error` against the very criterion the script uses.
//
// a. The 401-class headline must hit the no-key word list — otherwise a missing key reads as a reader failure.
// b. The generic-failure headline must **not** hit it — otherwise a real outage reads as a configuration gap.
// c. The retired wording ("cannot reach the model service" / "连不上模型服务") must leave no trace in the patch.
//
// The criterion is parsed out of `m7-preflight.mjs`, not copied: if that regex drifts, this test follows it or
// fails to find it. Both language blocks of the host patch are checked, since the rendered locale decides which
// one the reader sees. `M7_COPY_PATCH` points the same test at another patch revision (see the red-green note in
// `handoff/m7-copy-assert-20261223.md`), which is how the pre-fix red was reproduced without touching this tree.
//
// ── 中文 ────────────────────────────────────────────────────────────────────────
//
// m7 预检第 ⑥ 项读的是助手**渲染后**的 `.panel-error` 文本（`scripts/m7-preflight.mjs:692`），只用一条正则
// （`:704`）判定；缺模型密钥算 `no_model_key` 还是 `fail`，全看这条正则。真跑第 ⑥ 项要起栈，故本文件把两条
// 可能出现在 `.panel-error` 里的 headline 拿去撞脚本自己用的那条判据。
//
// a. 401 类 headline 必须命中缺密钥词表 —— 否则缺密钥会被说成读者失败。
// b. 通用失败 headline **不得**命中 —— 否则真故障会被说成配置缺口。
// c. 退役的旧句（"cannot reach the model service" / "连不上模型服务"）在补丁里零残留。
//
// 判据从 `m7-preflight.mjs` 里解析出来，不抄一份：正则改了，这里要么跟着改，要么直接找不到而红。补丁的中英两
// 块都查 —— 渲染用哪种语言，读者就看到哪一块。`M7_COPY_PATCH` 可把同一条断言指向别的补丁版本（红绿复现见
// `handoff/m7-copy-assert-20261223.md`），本次就是靠它在不动工作树的前提下造出修改前的红。
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const PREFLIGHT = join(ROOT, 'scripts', 'm7-preflight.mjs')
const PATCH = process.env.M7_COPY_PATCH
  ? resolve(process.env.M7_COPY_PATCH)
  : join(ROOT, 'keelbase-ui', 'host-patches', '0002-governance-ui.patch')

/** The 401-class phrases the component routes to `errorUnreachable`, kept only to name the locale blocks. */
const LOCALES = ['en', 'zh-CN']

/** Parse the single no-key criterion out of the pre-flight, so a drift there is this test's failure too. */
function m7NoKeyCriterion() {
  const src = readFileSync(PREFLIGHT, 'utf8')
  const m = /const noKey = \/(.+)\/([a-z]*)\.test\(payload\)/.exec(src)
  assert.ok(
    m,
    'scripts/m7-preflight.mjs no longer declares `const noKey = /…/<flags>.test(payload)`; this guard is stale',
  )
  return new RegExp(m[1], m[2])
}

/** Pull the added `errorUnreachable` / `errorFailed` strings from each locale block of the host patch. */
function headlinesFromPatch(patchText) {
  const out = {}
  let locale = null
  for (const line of patchText.split('\n')) {
    const file = /^diff --git a\/(\S+) b\//.exec(line)
    if (file) {
      locale = /locales\/(en|zh-CN)\.ts$/.exec(file[1])?.[1] ?? null
      continue
    }
    if (!locale || !line.startsWith('+') || line.startsWith('+++')) continue
    const entry = /^\+\s*(errorUnreachable|errorFailed):\s*'(.*)',?\s*$/.exec(line)
    if (entry) (out[locale] ??= {})[entry[1]] = entry[2]
  }
  return out
}

const patchText = readFileSync(PATCH, 'utf8')
const headlines = headlinesFromPatch(patchText)
const noKey = m7NoKeyCriterion()

test('the 401-class headline hits the m7 no-model-key word list in every locale', () => {
  for (const locale of LOCALES) {
    const text = headlines[locale]?.errorUnreachable
    assert.ok(text, `no errorUnreachable headline found for ${locale} in ${PATCH}`)
    assert.ok(
      noKey.test(text),
      `${locale} errorUnreachable is not counted as a missing key by m7 (${noKey}): ${JSON.stringify(text)}`,
    )
  }
})

test('the generic-failure headline does not hit the m7 no-model-key word list in any locale', () => {
  for (const locale of LOCALES) {
    const text = headlines[locale]?.errorFailed
    assert.ok(text, `no errorFailed headline found for ${locale} in ${PATCH}`)
    assert.ok(
      !noKey.test(text),
      `${locale} errorFailed would be misread as a missing key by m7 (${noKey}): ${JSON.stringify(text)}`,
    )
  }
})

test('the retired wording has no residue in the patch', () => {
  for (const phrase of ['cannot reach the model service', '连不上模型服务']) {
    assert.ok(!patchText.includes(phrase), `retired wording ${JSON.stringify(phrase)} still appears in ${PATCH}`)
  }
})
