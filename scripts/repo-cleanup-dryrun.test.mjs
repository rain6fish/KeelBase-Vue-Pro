// SPDX-License-Identifier: Apache-2.0
// CLI contract tests for the read-only cleanup dry run: which facts produce 可清理 / 保留 / 待裁 /
// 绝不自动执行, that `git branch -D` is never emitted, and that the CLI never deletes anything.
// Every case drives the real script through `--from-json`, so no test touches a repository.
//
// 只读清理干跑的 CLI 契约测试：哪些事实得出「可清理 / 保留 / 待裁 / 绝不自动执行」、绝不输出
// `git branch -D`、以及 CLI 不删除任何东西。每个用例都通过 `--from-json` 驱动真正会跑的那个
// 脚本，因此没有测试碰任何仓库。
//
// usage: node --test scripts/repo-cleanup-dryrun.test.mjs

import test from 'node:test'
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { judgeEntry, summarize, VERDICT } from './repo-cleanup-dryrun.mjs'

const SCRIPT = fileURLToPath(new URL('./repo-cleanup-dryrun.mjs', import.meta.url))
const NOW = Date.parse('2026-12-10T12:00:00+08:00')
const QUIET = '2026-12-01T09:00:00+08:00'
const RECENT = '2026-12-10T11:30:00+08:00'

const entry = (overrides = {}) => ({
  path: 'D:/Rain6fish/worktrees/sample',
  branch: 'claude/sample',
  head: '0123456789abcdef0123456789abcdef01234567',
  dirty: 0,
  ancestorOfMain: true,
  remoteRefs: 4,
  locked: false,
  lastActive: QUIET,
  ...overrides,
})

const judge = (overrides = {}) => judgeEntry(entry(overrides), { now: NOW })

let counter = 0

function writeFixture(entries) {
  counter += 1
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'repo-cleanup-dryrun-'))
  const file = path.join(dir, `entries-${counter}.json`)
  fs.writeFileSync(file, JSON.stringify(entries))
  return { dir, file }
}

function runCli(args) {
  return spawnSync(process.execPath, [SCRIPT, ...args], { encoding: 'utf8' })
}

test('merged, clean, quiet entry is cleanable and gets -d, never -D', () => {
  const result = judge()
  assert.equal(result.verdict, VERDICT.CLEANABLE)
  assert.deepEqual(result.commands, [
    'git worktree remove -- "D:/Rain6fish/worktrees/sample"',
    'git branch -d -- "claude/sample"',
  ])
  assert.ok(!result.commands.some((command) => command.includes('branch -D')))
})

test('a local-only tip is still cleanable when it is reachable from main', () => {
  const result = judge({ remoteRefs: 0 })
  assert.equal(result.verdict, VERDICT.CLEANABLE)
  assert.match(result.note.join('\n'), /only local/)
})

test('uncommitted changes are never proposed for removal', () => {
  const result = judge({ dirty: 2 })
  assert.equal(result.verdict, VERDICT.NEVER)
  assert.deepEqual(result.commands, [])
})

test('a locked worktree is never proposed for removal', () => {
  const result = judge({ locked: true })
  assert.equal(result.verdict, VERDICT.NEVER)
  assert.deepEqual(result.commands, [])
})

test('a branch whose tip is not in main is kept', () => {
  const result = judge({ ancestorOfMain: false })
  assert.equal(result.verdict, VERDICT.KEEP)
  assert.deepEqual(result.commands, [])
})

test('a detached HEAD is a hold even when merged', () => {
  const result = judge({ branch: '' })
  assert.equal(result.verdict, VERDICT.HOLD)
  assert.deepEqual(result.commands, [])
})

test('activity inside the window is a hold', () => {
  const result = judge({ lastActive: RECENT })
  assert.equal(result.verdict, VERDICT.HOLD)
  assert.deepEqual(result.commands, [])
})

test('unknown last activity is a hold, not a cleanable', () => {
  const result = judge({ lastActive: null })
  assert.equal(result.verdict, VERDICT.HOLD)
  assert.deepEqual(result.commands, [])
})

test('the root checkout on main is always kept', () => {
  const result = judge({ root: true, branch: 'main' })
  assert.equal(result.verdict, VERDICT.KEEP)
  assert.deepEqual(result.commands, [])
})

test('summarize counts every verdict', () => {
  const results = [
    judge(),
    judge({ dirty: 1 }),
    judge({ ancestorOfMain: false }),
    judge({ branch: '' }),
  ]
  assert.deepEqual(summarize(results), {
    [VERDICT.CLEANABLE]: 1,
    [VERDICT.KEEP]: 1,
    [VERDICT.HOLD]: 1,
    [VERDICT.NEVER]: 1,
  })
})

test('CLI --from-json prints counts and every entry, and emits no -D', () => {
  const { dir, file } = writeFixture([entry(), entry({ dirty: 1 })])
  try {
    const result = runCli(['--from-json', file, '--hours', '24'])
    assert.equal(result.status, 0, result.stderr)
    assert.match(result.stdout, /可清理 1/)
    assert.match(result.stdout, /绝不自动执行 1/)
    assert.match(result.stdout, /git worktree remove -- "D:\/Rain6fish\/worktrees\/sample"/)
    assert.ok(!result.stdout.includes('branch -D'))
    assert.match(result.stdout, /stash: no entry is ever judged cleanable/)
  } finally {
    fs.rmSync(dir, { recursive: true, force: true })
  }
})

test('CLI --json returns the counts and results as JSON', () => {
  const { dir, file } = writeFixture([entry()])
  try {
    const result = runCli(['--from-json', file, '--json'])
    assert.equal(result.status, 0, result.stderr)
    const payload = JSON.parse(result.stdout)
    assert.equal(payload.counts[VERDICT.CLEANABLE], 1)
    assert.equal(payload.results.length, 1)
  } finally {
    fs.rmSync(dir, { recursive: true, force: true })
  }
})

test('CLI rejects an unknown argument with exit 2', () => {
  const result = runCli(['--bogus'])
  assert.equal(result.status, 2)
  assert.match(result.stderr, /unknown argument/)
})
