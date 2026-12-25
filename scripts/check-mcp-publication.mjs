#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// The MCP publication surface publishes **reads only** — and that is checkable before the host starts.
//
//   node scripts/check-mcp-publication.mjs
//   KEELBASE_ROOT=<another checkout> node scripts/check-mcp-publication.mjs   # reverse proof / 反向可证
//
// **Why this exists.** BL-45 option B made the rule structural at assembly: `YudaoMcpGovernedTools`
// resolves every `PUBLISHED` name through `ToolRegistry` and refuses one that is not a read. That check
// runs when the MCP bean is built — so a change to the publication list is caught at **deploy**, not in
// review, and nothing in CI can see it. This gate reads the two declarations and states the same rule
// against the sources: every published name must be declared by the governor as a read, and must not be
// one of the host's declared writes. It adds a refusal; it does not replace the assembly keeper, which
// also sees the runtime's own `resultType()` switch and `ToolDeclaration`.
//
// `PUBLISHED` naming zero tools is **not** a pass: an unparseable or emptied list would make every
// per-name check hold vacuously, and an empty surface is always wrong here.
//
// What this does **not** restate: that the publication set equals the `published-tool:*` rows of
// `conformance/ai-execution-paths.tsv`. `check-ungoverned-tool-beans.mjs` already asserts that equality
// in both directions (a row with no path is `STALE`, a path with no row is `UNREGISTERED`); a second red
// pointer at the same fact would only make it unclear which gate owns it.
//
// 中文——MCP 发布面**只发布读**，而且这件事在宿主启动之前就能查。
//
//   node scripts/check-mcp-publication.mjs
//   KEELBASE_ROOT=<另一份检出> node scripts/check-mcp-publication.mjs   # 反向可证
//
// **为什么要有它。** BL-45 选项 B 把这条规则做成了装配期的结构：`YudaoMcpGovernedTools` 逐个经
// `ToolRegistry` 解析 `PUBLISHED` 的名字，不是读就拒绝。那道检查在 MCP bean 装配时跑 —— 于是对发布清单的
// 改动要到**部署**才被发现，评审与 CI 都看不见。本门禁读两处声明，把同一条规则落到源码上：每个发布名都
// 必须由治理器声明为读，且不得是宿主声明的写。它只增加一道拒绝，不替代装配期 keeper（后者还看运行时的
// `resultType()` 开关与 `ToolDeclaration`）。
//
// `PUBLISHED` 一个工具都没列出**不算通过**：解析不出来或清单被清空时，逐名判据都会空着成立，而这条面上
// 的空集永远是错的。
//
// 本门禁**不**重复的一件事：发布集与 `conformance/ai-execution-paths.tsv` 的 `published-tool:*` 行相等。
// `check-ungoverned-tool-beans.mjs` 已经双向断言了这一点（有行无路径 ⇒ `STALE`，有路径无行 ⇒
// `UNREGISTERED`）；同一个事实再亮一盏红灯，只会让「归哪道门」变得说不清。
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = process.env.KEELBASE_ROOT || join(dirname(fileURLToPath(import.meta.url)), '..')
const PUBLISHER = 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpGovernedTools.java'
const GOVERNOR = 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoChatToolGovernor.java'
const READ_RISK = 'R1'

function read(path) {
  try {
    return readFileSync(join(ROOT, path), 'utf8')
  } catch {
    console.error(`✗ 读不到 ${path} —— 检查根目录不对，或文件被改名`)
    console.error(`  cannot read ${path} — wrong root, or the file was renamed (root: ${ROOT})`)
    process.exit(1)
  }
}

/** The string literals of one `List.of(…)` constant, or `null` when the constant is not there. */
function listOf(source, name) {
  const m = source.match(new RegExp(`${name}\\s*=\\s*List\\.of\\(([\\s\\S]*?)\\);`))
  if (!m) return null
  return [...m[1].matchAll(/"([^"]+)"/g)].map((x) => x[1])
}

/** Every `new PersonTool("name", …)` with the read/write token that follows its description. */
function personTools(source) {
  const out = new Map()
  for (const m of source.matchAll(/new PersonTool\(\s*"([^"]+)"/g)) {
    const after = source.slice(m.index, m.index + 400)
    const risk = after.match(/,\s*(READ|WRITE)\s*,/)
    if (!out.has(m[1])) out.set(m[1], risk ? risk[1] : null)
  }
  return out
}

const publisher = read(PUBLISHER)
const governor = read(GOVERNOR)

const published = listOf(publisher, 'PUBLISHED')
const writes = listOf(governor, 'WRITE_TOOLS')
const tools = personTools(governor)

const errors = []
const ok = []

if (!published) {
  errors.push(`${PUBLISHER}: \`PUBLISHED\` not found — the list was renamed or removed / \`PUBLISHED\` 不见了：被改名或删除`)
}
if (!writes) {
  errors.push(`${GOVERNOR}: \`WRITE_TOOLS\` not found — the host's write declaration is gone / 宿主的写声明不见了`)
}
if (published && published.length === 0) {
  errors.push(
    `${PUBLISHER}: \`PUBLISHED\` names no tool — an empty reading is not a pass / \`PUBLISHED\` 一个工具都没有：空读数不算通过`,
  )
}

for (const name of published ?? []) {
  const declared = tools.get(name)
  const isDeclaredWrite = declared === 'WRITE'
  const inWriteSet = (writes ?? []).includes(name)
  if (declared === undefined) {
    errors.push(`${PUBLISHER}: publishes \`${name}\`, which ${GOVERNOR} never registers / 发布了治理器从未注册的名字`)
    continue
  }
  if (declared === null) {
    errors.push(`${GOVERNOR}: \`${name}\` carries no READ/WRITE token this check can read / 读不出该工具的读写声明`)
    continue
  }
  if (isDeclaredWrite) {
    errors.push(`${PUBLISHER}: publishes \`${name}\`, which ${GOVERNOR} declares a write (\`WRITE\`) / 发布了一个被声明为写的工具`)
    continue
  }
  if (inWriteSet) {
    errors.push(`${PUBLISHER}: publishes \`${name}\`, which is listed in ${GOVERNOR} \`WRITE_TOOLS\` / 该名字在宿主的写集合里`)
    continue
  }
  ok.push(name)
}

const keeperCall = /requireReadOnly\s*\(\s*name\s*,\s*registered\s*,\s*governor\s*\)/.test(publisher)
const riskConstant = new RegExp(`READ_RISK\\s*=\\s*"${READ_RISK}"`).test(publisher)
if (!keeperCall) {
  errors.push(
    `${PUBLISHER}: the assembly keeper call is gone — the runtime refusal this check backs no longer runs / 装配期 keeper 的调用不见了`,
  )
} else if (!riskConstant) {
  errors.push(`${PUBLISHER}: \`READ_RISK = "${READ_RISK}"\` is gone — the read level the keeper compares against moved / 读的风险级常量不见了`)
} else {
  ok.push('keeper')
}

if (errors.length) {
  console.error(`${errors.length} 处发布面与只读裁定不一致 / publication surface disagrees with the read-only ruling:\n`)
  for (const e of errors) console.error(`  ✗ ${e}`)
  console.error('\n见 BL-45 选项 B：MCP 面只发布读，写只走宿主 AI 路径。\nSee BL-45 option B: the MCP surface publishes reads only; writes run only on the host AI path.')
  console.log(`${ok.length} ok / ${errors.length} failed`)
  process.exit(1)
}

console.log(
  `✓ ${ok.length - 1} 个发布读 + keeper 已接线 / ${ok.length - 1} published read(s) and the keeper is wired` +
    `\n  ${published.length} published: ${published.join(', ')}` +
    `\n  ${tools.size} tool(s) declared, ${(writes ?? []).length} declared write(s)`,
)
console.log(`${ok.length} ok / 0 failed`)
