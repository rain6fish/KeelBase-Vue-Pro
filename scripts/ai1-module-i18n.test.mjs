// SPDX-License-Identifier: Apache-2.0
//
// The AI1 module's pages carry no user-visible Chinese of their own any more: every string in the
// module's views is an i18n key, and both bundles define the keys the patch renders. This pins the
// module-wide slice the way `ai1-knowledge-empty-state.test.mjs` pins the knowledge-base dialog:
// which files the patch edits, that no Chinese string is added, that the three files already covered
// by patch 0010 are not edited twice, and that every key used has both a Chinese and an English entry.
//
// The check reads this repository's own sources, never a checkout: the patch is what the build lays
// down, and 0002 is where the bundles live.
//
// Run with:
//
//     node --test scripts/ai1-module-i18n.test.mjs
//
// AI1 模块的页面不再自带用户可见中文：模块视图里的每一条文案都是 i18n 键，且补丁渲染的每个键在中英
// 两套词条里都有。本测试按 `ai1-knowledge-empty-state.test.mjs` 钉知识库弹窗的同一方式钉住这次模块级
// 切片：补丁改哪些文件、不新增中文串、不重复编辑 0010 已覆盖的三个文件、用到的每个键在中英两边都有。
//
// 判据只读本仓自己的源，不读任何检出：补丁就是构建铺下去的东西，0002 是词条所在。
//
// 运行方式：
//
//     node --test scripts/ai1-module-i18n.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const PATCH_PATH = 'keelbase-ui/host-patches/0011-ai1-module-i18n.patch'
const LOCALE_PATCH = 'keelbase-ui/host-patches/0002-governance-ui.patch'
const CJK = /[一-龥]/

/** Files patch 0010 already covers; 0011 must not touch them. / 0010 已覆盖的文件，0011 不得再动。 */
const COVERED_BY_0010 = new Set([
  'src/views/ai1/knowledge/KnowledgeBaseForm.vue',
  'src/views/ai1/model/components/ModelSelect.vue',
  'src/views/ai1/model/provider/components/ProviderSelect.vue'
])

/** Every other AI1 view, pinned so a page cannot be silently dropped. / 其余 AI1 视图，逐个钉住，防止页面被悄悄漏掉。 */
const EXPECTED = [
  'src/views/ai1/agent/AgentForm.vue',
  'src/views/ai1/agent/index.vue',
  'src/views/ai1/agent/session/SessionDetail.vue',
  'src/views/ai1/agent/session/index.vue',
  'src/views/ai1/home/components/Ai1HomeMessageAgentChart.vue',
  'src/views/ai1/home/components/Ai1HomeMessageTrendChart.vue',
  'src/views/ai1/home/components/Ai1HomeSummaryCards.vue',
  'src/views/ai1/home/index.vue',
  'src/views/ai1/knowledge/KnowledgeSearchForm.vue',
  'src/views/ai1/knowledge/components/KnowledgeBaseSelect.vue',
  'src/views/ai1/knowledge/document/KnowledgeDocumentForm.vue',
  'src/views/ai1/knowledge/document/index.vue',
  'src/views/ai1/knowledge/index.vue',
  'src/views/ai1/mcp/McpForm.vue',
  'src/views/ai1/mcp/McpTestForm.vue',
  'src/views/ai1/mcp/components/McpSelect.vue',
  'src/views/ai1/mcp/index.vue',
  'src/views/ai1/model/ModelForm.vue',
  'src/views/ai1/model/ModelImportForm.vue',
  'src/views/ai1/model/index.vue',
  'src/views/ai1/model/provider/ProviderForm.vue',
  'src/views/ai1/model/provider/ProviderTestForm.vue',
  'src/views/ai1/model/provider/index.vue',
  'src/views/ai1/session/SessionList.vue',
  'src/views/ai1/session/SessionMessageList.vue',
  'src/views/ai1/session/SessionMessageReasoning.vue',
  'src/views/ai1/session/index.vue',
  'src/views/ai1/skill/SkillForm.vue',
  'src/views/ai1/skill/components/SkillSelect.vue',
  'src/views/ai1/skill/file/SkillFileEditor.vue',
  'src/views/ai1/skill/file/SkillFileTree.vue',
  'src/views/ai1/skill/file/index.vue',
  'src/views/ai1/skill/index.vue'
]

const read = (rel) => readFileSync(join(ROOT, rel), 'utf8').replace(/\r\n/g, '\n')
const patch = read(PATCH_PATH)

/** Lines the patch adds, without the leading `+` and without the `+++` header. */
const added = patch
  .split('\n')
  .filter((line) => line.startsWith('+') && !line.startsWith('+++'))
  .map((line) => line.slice(1))
  .join('\n')

/** The two `keelbase:` message trees in 0002. / 0002 的两棵 keelbase 消息树。 */
function localeBundles() {
  const text = read(LOCALE_PATCH)
  const marker = '+  keelbase: {'
  const trees = []
  for (let at = text.indexOf(marker); at !== -1; at = text.indexOf(marker, at + marker.length)) {
    let depth = 0
    let quote = ''
    const start = text.indexOf('{', at)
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
        if (depth === 0) {
          const js = text
            .slice(start, i + 1)
            .split('\n')
            .map((line) => line.replace(/^\+/, ''))
            .join('\n')
          trees.push(new Function(`return (${js})`)())
          break
        }
      }
    }
  }
  assert.equal(trees.length, 2, '0002 应有且只有两棵 keelbase 消息树 / expected two keelbase trees')
  const en = trees.find((tree) => tree.common?.refresh === 'Refresh')
  const zh = trees.find((tree) => tree.common?.refresh === '刷新')
  assert.ok(en && zh, '找不到中英消息树 / neither bundle was found')
  return { en, zh }
}

const leaves = (node, prefix = '', out = []) => {
  if (typeof node === 'string') out.push(`keelbase.${prefix}`)
  else for (const [key, value] of Object.entries(node)) leaves(value, prefix ? `${prefix}.${key}` : key, out)
  return out
}

test('the patch edits only AI1 views, and never the three files 0010 already covers', () => {
  const files = patch
    .split('\n')
    .filter((line) => line.startsWith('+++ b/'))
    .map((line) => line.slice('+++ b/'.length))
    .sort()
  assert.deepEqual(files, EXPECTED.slice().sort())
  for (const file of files) assert.doesNotMatch(file, /^src\/(api|locales)\//, 'only views are edited')
  for (const file of COVERED_BY_0010) assert.ok(!files.includes(file), `${file} belongs to patch 0010`)
})

test('the patch adds no user-visible Chinese', () => {
  assert.doesNotMatch(added, CJK, 'every string the patch adds has to be an i18n key')
})

test('every key the patch renders exists in both bundles', () => {
  const used = new Set()
  for (const match of added.matchAll(/\bt\(\s*'(keelbase\.ai1\.[A-Za-z0-9_.]+)'/g)) used.add(match[1])
  assert.ok(used.size > 100, `only ${used.size} AI1 keys read from the patch — the scan is off`)
  const { en, zh } = localeBundles()
  const enKeys = new Set(leaves(en))
  const zhKeys = new Set(leaves(zh))
  const missingEn = [...used].filter((key) => !enKeys.has(key)).sort()
  const missingZh = [...used].filter((key) => !zhKeys.has(key)).sort()
  assert.deepEqual(missingEn, [], `en bundle is missing:\n${missingEn.join('\n')}`)
  assert.deepEqual(missingZh, [], `zh bundle is missing:\n${missingZh.join('\n')}`)
})
