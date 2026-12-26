// SPDX-License-Identifier: Apache-2.0
//
// What the audit chain's coverage card must show for **this** deployment, read from the deployment's
// own coverage declaration rather than typed as a number.
//
// The pre-flight used to assert "exactly 3 gaps". That was true on 2026-10-26, when the host declared
// `host-own-ai-path: true`. On 2026-10-27 `63bbba70a1` routed all four ai1 tool sources through
// `GovernedExecutionEngine` and flipped the declaration to `false`, so `host-ai-path-not-governed`
// stopped applying and the card has answered 2 since — while the script kept demanding 3. The number
// was a copy of a declaration, and it drifted the moment the declaration moved.
//
// So this module derives the expectation instead. Config-declared facts decide a subset of the
// registry's gaps; those the declaration says apply must be on the card and those it says cannot apply
// must not be. Policy- and data-driven gaps (audit granularity, row facts) are neither: the pre-flight
// cannot read the policy table or count rows, so it does not predict them — an extra one of those is
// allowed, and is not evidence the card is wrong.
//
// 审计链覆盖卡对**本部署**应显示什么 —— 从部署自己的覆盖声明读出，而不是写死一个数字。
//
// 预检原先断言「恰好 3 条」。那在 2026-10-26 成立，当时宿主声明 `host-own-ai-path: true`。2026-10-27
// `63bbba70a1` 把 ai1 的四路工具源全部接入 `GovernedExecutionEngine`，并把该声明改成 `false`，
// `host-ai-path-not-governed` 于是不再适用、卡片至今答 2 条 —— 而脚本仍要 3。那个数字是声明的副本，
// 声明一动它就漂了。
//
// 故本模块改为**推导**期望。配置声明的部署事实决定登记表里的一部分缺口：声明说适用的必须在卡上，
// 声明说不可能适用的必须不在。策略与数据驱动的缺口（审计粒度、行事实）两边都不列 —— 预检读不到策略表、
// 也数不了行，故不预测它们：多出一条这样的缺口是允许的，不是卡片错的证据。

import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')

/** The host's declaration file, relative to this repository's root. / 宿主的声明文件，相对本仓根。 */
export const DECLARATION = 'yudao-server/src/main/resources/application-keelbase.yaml'

/** Defaults mirror `CoverageProperties`: a standalone runtime answers none/false/false. */
const FACT_DEFAULTS = {
  host: 'none',
  hostOwnsBusinessWrite: false,
  hostOwnAiPath: false,
  nonDiscreteActionSurfacesExposed: false,
  sharedCacheAcrossDeployments: false,
  externalWriteTargetWithoutStatusQuery: false
}

/** `host-owns-business-write` → `hostOwnsBusinessWrite`. / 短横线键名转事实名。 */
const camel = (key) => key.replace(/-([a-z])/g, (_, c) => c.toUpperCase())

const scalar = (raw) => {
  const v = raw.trim().replace(/^["']|["']$/g, '')
  if (v === 'true') return true
  if (v === 'false') return false
  return v
}

/**
 * Reads the `coverage:` block of a declaration document. Keys it does not name keep the runtime's
 * defaults, so a shorter block is a narrower declaration, not a parse failure.
 *
 * 读声明文档里的 `coverage:` 块。没写到的键保持运行时默认值 —— 更短的块是一份更窄的声明，不是解析失败。
 */
export function declaredCoverageFacts(text) {
  const facts = { ...FACT_DEFAULTS }
  const lines = text.split(/\r?\n/)
  const start = lines.findIndex((line) => /^\s*coverage:\s*(#.*)?$/.test(line))
  if (start < 0) return facts
  const indent = lines[start].match(/^\s*/)[0].length
  for (const line of lines.slice(start + 1)) {
    if (!line.trim() || /^\s*#/.test(line)) continue
    const own = line.match(/^\s*/)[0].length
    if (own <= indent) break
    const m = line.match(/^\s*([a-z][a-z-]*):\s*(\S+)\s*(#.*)?$/)
    if (!m) continue
    const fact = camel(m[1])
    if (fact in facts) facts[fact] = scalar(m[2])
  }
  return facts
}

/**
 * The registry entries whose `appliesWhen` reads only config-declared facts, in the same shape the
 * registry uses: `when(facts)` is that predicate. Entry ids and conditions are the registry's
 * (`KeelBase4J/conformance/coverage-gaps.json`); this list is the subset a declaration can decide.
 *
 * 登记表里 `appliesWhen` 只读配置声明事实的那些条目，形状与登记表一致：`when(facts)` 就是那条谓词。
 * 条目 id 与条件取自登记表（`KeelBase4J/conformance/coverage-gaps.json`）；本表是其中声明能决定的那部分。
 */
const CONFIG_GAPS = [
  // The runtime has no anchor endpoint, so `packageHasExternalAnchor` is always false.
  // 运行时没有锚端点，故 `packageHasExternalAnchor` 恒为 false。
  { id: 'chain-tail-deletion', when: () => true },
  { id: 'host-write-not-in-same-transaction', when: (f) => f.hostOwnsBusinessWrite === true },
  { id: 'host-ai-path-not-governed', when: (f) => f.hostOwnAiPath === true },
  {
    id: 'risk-level-not-expressible-for-non-discrete-actions',
    when: (f) => f.nonDiscreteActionSurfacesExposed === true
  },
  {
    id: 'chain-verification-cached-without-deployment-identity',
    when: (f) => f.sharedCacheAcrossDeployments === true
  },
  { id: 'target-status-unavailable', when: (f) => f.externalWriteTargetWithoutStatusQuery === true }
]

/**
 * Splits the config-decidable gaps into the two lists a check can hold the card to: must be on it, or
 * must not be. / 把声明能决定的缺口分成两张清单：卡上必须有、或必须没有。
 */
export function expectedGapsFor(facts) {
  const mustInclude = []
  const mustExclude = []
  for (const gap of CONFIG_GAPS) (gap.when(facts) ? mustInclude : mustExclude).push(gap.id)
  return { mustInclude, mustExclude }
}

/**
 * Compares the card's gap ids with that split. Sets, not sequences: the registry orders by severity
 * then id, and a count alone would pass when one gap silently replaced another. A gap in neither list
 * is a policy- or data-driven one the pre-flight does not predict — it neither passes nor fails.
 *
 * 把卡上的缺口 id 与那两张清单比对。比集合不比顺序：登记表按严重度再按 id 排，而只比个数会在一条缺口
 * 悄悄换掉另一条时照样通过。两张清单都没有的缺口，是预检不预测的策略或数据驱动缺口 —— 它不加分也不减分。
 */
export function compareGaps(actualIds, { mustInclude, mustExclude }) {
  const actual = new Set(actualIds)
  const missing = mustInclude.filter((id) => !actual.has(id))
  const forbidden = mustExclude.filter((id) => actual.has(id))
  return { ok: missing.length === 0 && forbidden.length === 0, missing, forbidden }
}

/**
 * Reads the declaration from this checkout and returns the expectation plus the facts it came from.
 * A missing or unreadable file is an error: an expectation that cannot be derived must not silently
 * become "anything goes".
 *
 * 从本次检出读声明，返回期望与推出它的事实。文件缺失或读不到是错误 —— 推不出来的期望不能悄悄变成
 * 「什么都行」。
 */
export function readCoverageExpectation(root = ROOT) {
  const facts = declaredCoverageFacts(readFileSync(join(root, DECLARATION), 'utf8'))
  return { facts, ...expectedGapsFor(facts) }
}
