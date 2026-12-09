// SPDX-License-Identifier: Apache-2.0
// CLI contract tests for the CI job enumerator: the four shapes it must tell apart (all green, a red
// job, a run still moving, an empty job list), the exit codes, and the usage errors. Every case drives
// the built command through `--from-json`, so no test touches the network or calls `gh`.
//
// CI 作业枚举器的 CLI 契约测试：它必须分清的四类形状（全绿、有红、运行未完成、空 job 列表），
// 退出码，以及用法错误。每个用例都通过 `--from-json` 驱动**真正会跑的那个命令**，因此没有测试
// 碰网络，也不调用 `gh`。
//
// usage: node --test scripts/check-ci-jobs.test.mjs

import test from 'node:test'
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { judgeRun, exitCodeOf } from './check-ci-jobs.mjs'

const SCRIPT = fileURLToPath(new URL('./check-ci-jobs.mjs', import.meta.url))

// The job names come from `.github/workflows/ci.yml`, in its own order. Thirteen jobs is the point:
// GitHub's page folds after twelve, so `real-stack-gates` is the row a table-only reading cannot see.
//
// job 名照抄 `.github/workflows/ci.yml` 的顺序。13 个 job 正是关键：GitHub 网页在第 12 个之后折起来，
// `real-stack-gates` 就是「只看表格」读不到的那一行。
const JOB_NAMES = [
  'path-refs',
  'sql-aliases',
  'script-tests',
  'commit-order',
  'governance-boundary',
  'rendered-copy',
  'governance-registry',
  'generator',
  'family-block',
  'object-key',
  'governance-tests',
  'conformance',
  'real-stack-gates',
]

const jobsWith = (overrides = {}) =>
  JOB_NAMES.map((name) => ({
    name,
    status: 'completed',
    conclusion: 'success',
    ...overrides[name],
  }))

const GREEN = { status: 'completed', conclusion: 'success', jobs: jobsWith() }

const RED = {
  status: 'completed',
  conclusion: 'failure',
  jobs: jobsWith({
    'sql-aliases': { conclusion: 'failure' },
    'real-stack-gates': { conclusion: 'failure' },
  }),
}

const INCOMPLETE = {
  status: 'in_progress',
  conclusion: null,
  jobs: jobsWith({
    'path-refs': { status: 'in_progress', conclusion: null },
    'sql-aliases': { status: 'queued', conclusion: null },
    'real-stack-gates': { status: 'in_progress', conclusion: null },
  }),
}

const EMPTY = { status: 'completed', conclusion: 'success', jobs: [] }

let counter = 0

// A fixture is a file the CLI would have received from `gh run view --json …`; writing it to a temp
// directory keeps the repository free of test data.
//
// 夹具就是 CLI 本应从 `gh run view --json …` 收到的文件；写到临时目录，仓库里不留测试数据。
function fixtureFile(payload) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'ci-jobs-'))
  const file = path.join(dir, `run-${++counter}.json`)
  fs.writeFileSync(file, JSON.stringify(payload), 'utf8')
  return { dir, file }
}

function run(args) {
  const r = spawnSync(process.execPath, [SCRIPT, ...args], { encoding: 'utf8' })
  return { status: r.status, stdout: r.stdout ?? '', stderr: r.stderr ?? '' }
}

function withFixture(payload, body) {
  const { dir, file } = fixtureFile(payload)
  try {
    return body(file)
  } finally {
    fs.rmSync(dir, { recursive: true, force: true })
  }
}

test('all jobs green exits 0 and prints every job, including the thirteenth', () =>
  withFixture(GREEN, (file) => {
    const r = run(['--from-json', file])
    assert.equal(r.status, 0, r.stdout + r.stderr)
    assert.match(r.stdout, /GREEN — every job succeeded/)
    assert.match(r.stdout, /jobs=13/)
    assert.match(r.stdout, /real-stack-gates\s+success/)
    assert.match(r.stdout, /13 succeeded, 0 red, 0 not finished/)
  }))

test('a red job exits 1 and names both failures, the folded row included', () =>
  withFixture(RED, (file) => {
    const r = run(['--from-json', file])
    assert.equal(r.status, 1, r.stdout + r.stderr)
    assert.match(r.stdout, /RED — red jobs: sql-aliases \(failure\), real-stack-gates \(failure\)/)
    assert.match(r.stdout, /FAIL\s+sql-aliases/)
    assert.match(r.stdout, /FAIL\s+real-stack-gates/)
  }))

test('a run still moving exits 3, distinct from red', () =>
  withFixture(INCOMPLETE, (file) => {
    const r = run(['--from-json', file])
    assert.equal(r.status, 3, r.stdout + r.stderr)
    assert.match(r.stdout, /INCOMPLETE — 3 job\(s\) not finished yet/)
  }))

test('an empty job list exits 3 — nothing enumerated is never green', () =>
  withFixture(EMPTY, (file) => {
    const r = run(['--from-json', file])
    assert.equal(r.status, 3, r.stdout + r.stderr)
    assert.match(r.stdout, /0 job\(s\) reported; refusing to call an empty enumeration green/)
  }))

test('several runs are judged together, and one red run reddens the exit code', () => {
  const green = fixtureFile(GREEN)
  const red = fixtureFile(RED)
  try {
    const r = run(['--from-json', green.file, '--from-json', red.file])
    assert.equal(r.status, 1, r.stdout + r.stderr)
    assert.match(r.stdout, /1 green, 1 red, 0 incomplete/)
  } finally {
    fs.rmSync(green.dir, { recursive: true, force: true })
    fs.rmSync(red.dir, { recursive: true, force: true })
  }
})

test('--json prints JSON and nothing else', () =>
  withFixture(RED, (file) => {
    const r = run(['--from-json', file, '--json'])
    assert.equal(r.status, 1)
    const report = JSON.parse(r.stdout)
    assert.equal(report.exit, 1)
    assert.equal(report.red, 1)
    assert.deepEqual(report.runs[0].redJobs.map((j) => j.name), ['sql-aliases', 'real-stack-gates'])
    assert.equal(report.runs[0].jobs.length, 13)
  }))

test('a red run conclusion with green job rows still counts as red', () => {
  const result = judgeRun({ status: 'completed', conclusion: 'startup_failure', jobs: jobsWith() }, 'x')
  assert.equal(result.verdict, 'red')
  assert.equal(result.redJobs.length, 0)
  assert.equal(result.runRed, true)
  assert.equal(exitCodeOf([result]), 1)
})

test('cancelled and timed_out jobs are red; skipped and neutral are not', () => {
  const result = judgeRun({
    status: 'completed',
    conclusion: 'failure',
    jobs: [
      { name: 'a', status: 'completed', conclusion: 'cancelled' },
      { name: 'b', status: 'completed', conclusion: 'timed_out' },
      { name: 'c', status: 'completed', conclusion: 'skipped' },
      { name: 'd', status: 'completed', conclusion: 'neutral' },
    ],
  }, 'x')
  assert.deepEqual(result.redJobs.map((j) => j.name), ['a', 'b'])
  assert.equal(result.verdict, 'red')
})

test('a completed run with a job still not completed is incomplete, not green', () => {
  const result = judgeRun({
    status: 'completed',
    conclusion: 'success',
    jobs: [
      { name: 'a', status: 'completed', conclusion: 'success' },
      { name: 'b', status: 'in_progress', conclusion: null },
    ],
  }, 'x')
  assert.equal(result.verdict, 'incomplete')
  assert.equal(exitCodeOf([result]), 3)
})

test('a payload without a jobs array is refused', () => {
  assert.throws(() => judgeRun({ status: 'completed', conclusion: 'success' }, 'x'), /no `jobs` array/)
  assert.throws(() => judgeRun([], 'x'), /expected a JSON object/)
})

test('a non-numeric run id, a malformed --repo, no arguments and an unknown flag are usage errors', () => {
  assert.equal(run([]).status, 2)
  assert.equal(run(['abc']).status, 2)
  assert.equal(run(['--repo', 'not-a-repo', '123']).status, 2)
  assert.equal(run(['--nope']).status, 2)
  assert.equal(run(['--from-json']).status, 2)
  assert.equal(run(['--from-json', path.join(os.tmpdir(), 'does-not-exist-ci-jobs.json')]).status, 2)
})
