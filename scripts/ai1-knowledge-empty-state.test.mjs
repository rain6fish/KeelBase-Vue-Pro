// SPDX-License-Identifier: Apache-2.0
//
// The knowledge-base form must guide an operator who has no embedding model, instead of letting the
// first save fail with a bare `1041001006`. This repository ships no Vue test runner and builds the
// host from a disposable checkout (`target/`), so — exactly like `audit-chain-page.test.mjs` and
// `boundary-page.test.mjs` — the test stays at the source level and reads the patch we ship. It pins
// four things: the empty state exists and names where to configure the model, the submit button is
// blocked while no embedding model exists, the non-embedding case is turned into an actionable
// message that names the backend code, and the change touches no API file or backend source.
//
// Run with:
//
//     node --test scripts/ai1-knowledge-empty-state.test.mjs
//
// 知识库表单必须在操作员没有嵌入模型时给出引导，而不是让第一次保存失败于裸的 `1041001006`。本仓不带
// Vue 测试运行器，宿主又是从一次性检出（`target/`）构建的，故——与 `audit-chain-page.test.mjs`、
// `boundary-page.test.mjs` 完全同一条理由——测试停在源码层、读我们发出去的补丁。它钉四件事：空状态存在
// 且写明了去哪里配置模型；没有嵌入模型时提交按钮被挡住；非嵌入模型被翻译成点明后端错误码的可操作提示；
// 改动不碰任何 API 文件或后端源码。
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const PATCH_PATH = 'keelbase-ui/host-patches/0010-ai1-embedding-empty-state.patch'
const TARGETS = [
  'src/views/ai1/knowledge/KnowledgeBaseForm.vue',
  'src/views/ai1/model/components/ModelSelect.vue',
  'src/views/ai1/model/provider/components/ProviderSelect.vue'
]

// Normalize once: a Windows checkout with `core.autocrlf=true` carries `\r` in the working-tree
// patch while the committed blob is LF, which would otherwise turn an unchanged patch red.
// 一次性归一：`core.autocrlf=true` 的 Windows 检出会让工作树补丁带 `\r`，而提交的 blob 是 LF；
// 不归一的话，一个字节未变的补丁也会判红。
const patch = readFileSync(join(ROOT, PATCH_PATH), 'utf8').replace(/\r\n/g, '\n')

/** Lines the patch adds, without the leading `+` and without the `+++` header. */
const added = patch
  .split('\n')
  .filter((line) => line.startsWith('+') && !line.startsWith('+++'))
  .map((line) => line.slice(1))
  .join('\n')

/** Lines the patch removes, without the leading `-` and without the `---` header. */
const removed = patch
  .split('\n')
  .filter((line) => line.startsWith('-') && !line.startsWith('---'))
  .map((line) => line.slice(1))
  .join('\n')

/**
 * The two `keelbase:` message trees `0002` carries, one per language — the bundles the build
 * actually applies. The copy this patch renders lives there, not in the template.
 *
 * `0002` 里那两棵 `keelbase:` 消息树，英中各一 —— 构建真正应用的就是它们。这条补丁渲染的文案在那
 * 里，不在模板里。
 */
function localeBundles() {
  const text = readFileSync(join(ROOT, 'keelbase-ui/host-patches/0002-governance-ui.patch'), 'utf8')
    .replace(/\r\n/g, '\n')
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
  assert.equal(trees.length, 2, '0002 应有且只有两棵 keelbase 消息树 / expected two keelbase trees in 0002')
  const en = trees.find((tree) => tree.common?.refresh === 'Refresh')
  const zh = trees.find((tree) => tree.common?.refresh === '刷新')
  assert.ok(en && zh, '找不到中英消息树 / neither bundle was found')
  return { en: en.ai1.knowledge, zh: zh.ai1.knowledge }
}

test('the patch edits only the form and the two selectors it renders', () => {
  const headers = patch.split('\n').filter((line) => line.startsWith('--- a/') || line.startsWith('+++ b/'))
  assert.deepEqual(headers, TARGETS.flatMap((target) => [`--- a/${target}`, `+++ b/${target}`]))
  assert.doesNotMatch(patch, /^--- a\/src\/api\//m, 'the API contract must not change')
  assert.doesNotMatch(patch, /^--- a\/yudao-module/m, 'backend sources must not change')
})

test('the empty state explains the missing embedding model and where to add one', () => {
  assert.match(added, /<el-alert/, 'the guidance has to render as an alert')
  assert.match(added, /v-if="showMissingEmbeddingModelAlert"/, 'the alert is bound to the empty-state flag')
  assert.match(added, /t\('keelbase\.ai1\.knowledge\.emptyTitle'\)/, 'the alert title is an i18n key')
  assert.match(added, /t\('keelbase\.ai1\.knowledge\.emptyBody'\)/, 'the alert body is an i18n key')
  assert.doesNotMatch(added, /尚未配置可用的嵌入模型/, 'the copy lives in the bundle, not the template')
  const { en, zh } = localeBundles()
  assert.match(zh.emptyTitle, /尚未配置可用的嵌入模型/, 'the zh title states the actual problem')
  assert.match(zh.emptyBody, /类型为「嵌入」的模型/, 'the zh body names the required model type')
  assert.match(zh.emptyBody, /AI 助手 → 供应商/, 'the zh body names the page where a model is configured')
  assert.doesNotMatch(en.emptyTitle, /[一-龥]/, 'the en title is English')
  assert.doesNotMatch(en.emptyBody, /[一-龥]/, 'the en body is English')
  assert.match(en.emptyBody, /AI Assistant → Provider/, 'the en body names the same page')
  assert.match(added, /goConfigureEmbeddingModel/, 'the alert offers a way to get there')
  assert.match(added, /t\('keelbase\.ai1\.knowledge\.emptyAction'\)/, 'the link label is an i18n key')
  const hunks = patch.split('\n').filter((line) => line.startsWith('@@'))
  assert.ok(hunks.length >= 2, 'the change spans template and script, not one hunk')
})

test('the empty state is computed from a successfully loaded embedding-model list', () => {
  assert.match(added, /ModelApi\.getModelSimpleList/, 'the list comes from the model API')
  assert.match(added, /Ai1ModelTypeEnum\.EMBEDDING/, 'only embedding models count')
  assert.match(added, /embeddingModelsLoaded/, 'a failed load must not be mistaken for “no model”')
  assert.match(
    added,
    /const isCreateBlocked = computed\(/,
    'the block flag has to be a computed value'
  )
  const blocked = added.slice(added.indexOf('const isCreateBlocked'))
  assert.match(blocked, /formType\.value === 'create'/, 'only creation is blocked')
  assert.match(blocked, /embeddingModelsLoaded\.value/, 'the flag waits for the list')
  assert.match(blocked, /embeddingModels\.value\.length === 0/, 'the flag reads emptiness')
})

test('the submit button is blocked while no embedding model exists', () => {
  assert.match(added, /:disabled="formLoading \|\| isCreateBlocked"/)
  assert.doesNotMatch(removed, /isCreateBlocked/, 'the guard is added, not replacing an existing one')
})

test('the non-embedding model is turned into an actionable message naming 1041001006', () => {
  assert.match(added, /const ensureSelectedModelIsEmbedding = async/, 'the pre-submit check exists')
  assert.match(added, /t\('keelbase\.ai1\.knowledge\.nonEmbeddingTitle'\)/, 'the dialog title is an i18n key')
  assert.match(added, /t\('keelbase\.ai1\.knowledge\.nonEmbeddingBody'\)/, 'the dialog body is an i18n key')
  assert.match(added, /t\('keelbase\.ai1\.knowledge\.nonEmbeddingConfirm'\)/, 'the button label is an i18n key')
  assert.doesNotMatch(added, /所选模型不是嵌入模型/, 'the copy lives in the bundle, not the script')
  const { en, zh } = localeBundles()
  assert.match(zh.nonEmbeddingBody, /1041001006/, 'the zh message names the backend code')
  assert.match(zh.nonEmbeddingBody, /类型为「嵌入」且状态为开启的模型/, 'the zh message says what to choose instead')
  assert.match(zh.nonEmbeddingBody, /AI 助手 → 供应商/, 'the zh message says where to create one')
  assert.match(en.nonEmbeddingBody, /1041001006/, 'the en message names the backend code')
  assert.doesNotMatch(en.nonEmbeddingBody, /[一-龥]/, 'the en message is English')
  assert.match(added, /ElMessageBox\.alert/, 'the message is shown, not swallowed')
  assert.match(
    added,
    /if \(!\(await ensureSelectedModelIsEmbedding\(\)\)\) return/,
    'the guard runs before the request and a failed check stops the submit'
  )
})

test('the navigation target is the provider page that hosts the model list', () => {
  assert.match(added, /router\.push\(\{ name: 'Ai1Provider' \}\)/)
})
