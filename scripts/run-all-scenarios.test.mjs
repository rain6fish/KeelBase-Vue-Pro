#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Keeper for `scripts/run-all-scenarios.sh`'s third result: a gate that exits **2** ("cannot decide") is
// recorded as SKIP — with the gate's own `SKIP ` line as the reason — never as a pass and never as a
// failure. Before this the runner knew only two results, so a gate that asserted nothing because its
// prerequisite was missing was counted as red, and the only way out was to leave the gate out of the
// suite entirely (which is how the AI1 knowledge path went unguarded).
//
// The fixture is a throwaway `scripts/` directory holding a copy of the runner and three fake gates:
// one green, one self-skipping, one red. No stack, no database, no network — the runner's bookkeeping is
// what is under test here, and the real gates are exercised by `bash scripts/run-all-scenarios.sh`.
//
// ---
//
// `scripts/run-all-scenarios.sh` 的第三种结果的看门测试：以 **exit 2**（「判不了」）收场的门必须记成 SKIP ——
// 原因取门自己那行 `SKIP ` —— **既不算通过、也不算失败**。在它之前，runner 只认两种结果，于是「前置不在、
// 什么都没断言」的门被数成红，唯一的出路是干脆不把它放进套件（AI1 知识库这条路就是这样一直没被守住）。
//
// 夹具是一个一次性的 `scripts/` 目录：一份 runner 副本加三道假门（一道绿、一道自报 SKIP、一道红）。
// 不要栈、不要数据库、不要网络 —— 这里考的是 runner 的记账，真正的门由 `bash scripts/run-all-scenarios.sh` 跑。
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { mkdtempSync, mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const HERE = dirname(fileURLToPath(import.meta.url))
const RUNNER = join(HERE, 'run-all-scenarios.sh')

const GREEN = "#!/usr/bin/env node\nconsole.log('READING fake=green');\nconsole.log('\\n1 ok / 0 failed');\n"
const SELF_SKIP = "#!/usr/bin/env node\nconsole.log('SKIP  fake gate: no embedding model on this machine');\n"
  + "console.log('READING embedding=not-configured');\nprocess.exit(2);\n"
const RED = "#!/usr/bin/env node\nconsole.log('\\n0 ok / 1 failed');\nprocess.exit(1);\n"

/** A throwaway runner + the named fake gates, under one temp root. */
function fixture(gates) {
  const root = mkdtempSync(join(tmpdir(), 'scenarios-fixture-'))
  const scripts = join(root, 'scripts')
  mkdirSync(scripts)
  writeFileSync(join(scripts, 'run-all-scenarios.sh'), readFileSync(RUNNER))
  for (const [name, source] of Object.entries(gates)) {
    writeFileSync(join(scripts, name), source)
  }
  return { root, runner: join(scripts, 'run-all-scenarios.sh') }
}

function run(runner) {
  return spawnSync('bash', [runner], { encoding: 'utf8' })
}

test('a gate that exits 2 is SKIP with its own reason, and the run still exits 0', () => {
  const { root, runner } = fixture({
    'run-a-scenarios.mjs': GREEN,
    'run-b-scenarios.mjs': SELF_SKIP
  })
  try {
    const r = run(runner)
    assert.equal(r.status, 0, r.stdout + r.stderr)
    assert.match(r.stdout, /SKIP {2}run-b-scenarios\.mjs {2}— {2}fake gate: no embedding model on this machine/)
    assert.match(r.stdout, /1 passed \/ 0 failed \/ 1 skipped/)
  } finally {
    rmSync(root, { recursive: true, force: true })
  }
})

test('the third result does not swallow a real failure', () => {
  const { root, runner } = fixture({
    'run-a-scenarios.mjs': GREEN,
    'run-b-scenarios.mjs': SELF_SKIP,
    'run-c-scenarios.mjs': RED
  })
  try {
    const r = run(runner)
    assert.equal(r.status, 1, r.stdout + r.stderr)
    assert.match(r.stdout, /FAIL {2}run-c-scenarios\.mjs/)
    assert.match(r.stdout, /1 passed \/ 1 failed \/ 1 skipped/)
  } finally {
    rmSync(root, { recursive: true, force: true })
  }
})
