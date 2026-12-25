// SPDX-License-Identifier: Apache-2.0
//
// The keeper test for `scripts/check-mcp-publication.mjs`: the gate must really go green on the real
// sources and really go red on each way the read-only publication can stop being true.
//
//   node --test scripts/mcp-publication.test.mjs
//
// Every case lays out a tree in a temporary directory holding the two declarations the gate reads, and
// runs **that script itself** through `KEELBASE_ROOT` — the same convention as
// `governance-registry.test.mjs` — so what goes red here is what CI runs.
//
// Why this gate needs its own keeper: its failure mode is a **reading**, not a typo. An emptied or
// unparseable `PUBLISHED` makes every per-name check hold vacuously; a governor that stops declaring a
// name makes the "declared as read" claim disappear rather than turn false. Both would print green. The
// six cases below are the ways that could happen.
//
// 中文——`scripts/check-mcp-publication.mjs` 的看门测试：这道门在真源码上必须真的会绿，而在「只读发布」
// 不成立的每一种写法上必须真的会红。
//
//   node --test scripts/mcp-publication.test.mjs
//
// 每一组用例在临时目录里铺一棵树，只放门禁读的那两处声明，并用 `KEELBASE_ROOT` 指向它跑**那个脚本本身**
// （与 `governance-registry.test.mjs` 同一个约定）—— 于是红的东西就是 CI 里跑的东西。
//
// 为什么它自己也要被证伪：它的失效方式是**读数**，不是笔误。`PUBLISHED` 被清空或解析不出来时，逐名判据
// 全部空着成立；治理器不再声明某个名字时，「声明为读」这半句话是**消失**而不是变假。两种都印绿。下面六组
// 就是这些情形。
import test from 'node:test'
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { tmpdir } from 'node:os'

const HERE = dirname(fileURLToPath(import.meta.url))
const SCRIPT = join(HERE, 'check-mcp-publication.mjs')
const ROOT = join(HERE, '..')
const PUBLISHER = 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoMcpGovernedTools.java'
const GOVERNOR = 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoChatToolGovernor.java'

/** A temp tree holding the two files, each possibly rewritten by `mutate(text, rel)`. */
function tree(mutate = (text) => text) {
  const dir = mkdtempSync(join(tmpdir(), 'mcp-publication-'))
  for (const rel of [PUBLISHER, GOVERNOR]) {
    mkdirSync(dirname(join(dir, rel)), { recursive: true })
    writeFileSync(join(dir, rel), mutate(readFileSync(join(ROOT, rel), 'utf8'), rel))
  }
  return dir
}

function run(root) {
  const result = spawnSync(process.execPath, [SCRIPT], {
    encoding: 'utf8',
    env: { ...process.env, KEELBASE_ROOT: root },
  })
  return { code: result.status, out: `${result.stdout ?? ''}${result.stderr ?? ''}` }
}

function withTree(mutate, fn) {
  const dir = tree(mutate)
  try {
    return fn(dir)
  } finally {
    rmSync(dir, { recursive: true, force: true })
  }
}

test('the real checkout publishes reads only', () => {
  const { code, out } = run(ROOT)
  assert.equal(code, 0, out)
  assert.match(out, /5 ok \/ 0 failed|6 ok \/ 0 failed/, `got "${out}"`)
})

test('a write added to the publication list turns it red, naming the tool', () => {
  withTree(
    (text, rel) =>
      rel === PUBLISHER ? text.replace('"ps_get_person_by_id",', '"ps_get_person_by_id",\n            "ps_create_person",') : text,
    (dir) => {
      const { code, out } = run(dir)
      assert.equal(code, 1, out)
      assert.match(out, /ps_create_person/, `got "${out}"`)
      assert.match(out, /declares a write/, `got "${out}"`)
    },
  )
})

test('a published name the governor declares WRITE turns it red', () => {
  withTree(
    (text, rel) =>
      rel === GOVERNOR
        ? text.replace(
            '"Retrieve all person records from the in-memory store.", READ,',
            '"Retrieve all person records from the in-memory store.", WRITE,',
          )
        : text,
    (dir) => {
      const { code, out } = run(dir)
      assert.equal(code, 1, out)
      assert.match(out, /ps_get_all_persons/, `got "${out}"`)
      assert.match(out, /declares a write/, `got "${out}"`)
    },
  )
})

test('a published name the governor never registers turns it red', () => {
  withTree(
    (text, rel) => (rel === PUBLISHER ? text.replace('"ps_get_person_by_id",', '"ps_ghost_person",') : text),
    (dir) => {
      const { code, out } = run(dir)
      assert.equal(code, 1, out)
      assert.match(out, /ps_ghost_person/, `got "${out}"`)
      assert.match(out, /never registers/, `got "${out}"`)
    },
  )
})

test('an emptied publication list is red, not vacuously green', () => {
  withTree(
    (text, rel) =>
      rel === PUBLISHER
        ? text.replace(/static final List<String> PUBLISHED = List\.of\([\s\S]*?\);/, 'static final List<String> PUBLISHED = List.of();')
        : text,
    (dir) => {
      const { code, out } = run(dir)
      assert.equal(code, 1, out)
      assert.match(out, /empty reading is not a pass/, `got "${out}"`)
    },
  )
})

test('losing the assembly keeper call turns it red', () => {
  withTree(
    (text, rel) => (rel === PUBLISHER ? text.replace('requireReadOnly(name, registered, governor);', '// keeper removed') : text),
    (dir) => {
      const { code, out } = run(dir)
      assert.equal(code, 1, out)
      assert.match(out, /keeper call is gone/, `got "${out}"`)
    },
  )
})
