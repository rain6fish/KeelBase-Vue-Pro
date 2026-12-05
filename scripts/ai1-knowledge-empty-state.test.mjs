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
const TARGET = 'src/views/ai1/knowledge/KnowledgeBaseForm.vue'

const patch = readFileSync(join(ROOT, PATCH_PATH), 'utf8')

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

test('the patch edits only the knowledge-base form', () => {
  const headers = patch.split('\n').filter((line) => line.startsWith('--- a/') || line.startsWith('+++ b/'))
  assert.deepEqual(headers, [`--- a/${TARGET}`, `+++ b/${TARGET}`])
  assert.doesNotMatch(patch, /^--- a\/src\/api\//m, 'the API contract must not change')
  assert.doesNotMatch(patch, /^--- a\/yudao-module/m, 'backend sources must not change')
})

test('the empty state explains the missing embedding model and where to add one', () => {
  assert.match(added, /<el-alert/, 'the guidance has to render as an alert')
  assert.match(added, /v-if="showMissingEmbeddingModelAlert"/, 'the alert is bound to the empty-state flag')
  assert.match(added, /尚未配置可用的嵌入模型/, 'the alert states the actual problem')
  assert.match(added, /类型为「嵌入」的模型/, 'the alert names the required model type')
  assert.match(added, /AI 助手 → 供应商/, 'the alert names the page where a model is configured')
  assert.match(added, /goConfigureEmbeddingModel/, 'the alert offers a way to get there')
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
  assert.match(added, /1041001006/, 'the message names the backend code')
  assert.match(added, /ElMessageBox\.alert/, 'the message is shown, not swallowed')
  assert.match(added, /类型为「嵌入」且状态为开启的模型/, 'the message says what to choose instead')
  assert.match(added, /AI 助手 → 供应商/, 'the message says where to create one')
  assert.match(
    added,
    /if \(!\(await ensureSelectedModelIsEmbedding\(\)\)\) return/,
    'the guard runs before the request and a failed check stops the submit'
  )
})

test('the navigation target is the provider page that hosts the model list', () => {
  assert.match(added, /router\.push\(\{ name: 'Ai1Provider' \}\)/)
})
