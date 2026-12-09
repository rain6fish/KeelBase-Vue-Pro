#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
// Enumerate every job of one or more GitHub Actions runs — never just the first page.
//
// Why this exists (user-level CLAUDE.md, settled 2026-12-08): GitHub's web page lists only the first
// twelve jobs of a run in its JOBS table. A job below that fold can be red while the table looks
// clean, and a run can redden several jobs from one root cause — so the red-cell count is not the
// problem count. `gh run view <id> --json jobs` returns the full array; this script is the one place
// that reads it, prints every job, and names the red ones.
//
// What is judged, per run:
//   1. every job — its name, status and conclusion, in the order `gh` returns them;
//   2. a job whose conclusion is failure, cancelled, timed_out or startup_failure is red;
//   3. a run whose own conclusion is red counts as red even if no job row carries it;
//   4. a run that has not completed, or reports zero jobs, is incomplete — never green.
//
// It is read-only: it starts no run, reruns nothing, and writes no file.
//
//   node scripts/check-ci-jobs.mjs 47714832266
//   node scripts/check-ci-jobs.mjs --repo owner/name 47714832266 47714832267
//   node scripts/check-ci-jobs.mjs --json 47714832266
//   node scripts/check-ci-jobs.mjs --from-json fixture.json
//
// Exit: 0 every run green, 1 at least one red job or red run, 3 no red but at least one run is not
// complete or reported no jobs, 2 a usage error or a `gh` call that failed (nothing was judged).
//
// 逐个 GitHub Actions 运行枚举**全部** job —— 不只看 GitHub 网页表格的第一页。
//
// 为什么有这个脚本（用户级 CLAUDE.md，2026-12-08 定）：GitHub 网页的 JOBS 表只列一次运行的前 12 个
// job。折线以下的 job 可能已经红了，表格却看着干净；而一次运行也可能因同一个根因打红多个 job —— 所以
// 红格数不等于问题数。`gh run view <id> --json jobs` 返回的是完整数组；这个脚本是唯一读它的地方，
// 逐 job 打印、逐个点名红色 job。
//
// 判什么（逐次运行）：
//   1. 每个 job —— 名字、状态、结论，按 `gh` 返回的顺序；
//   2. 结论是 failure、cancelled、timed_out 或 startup_failure 的 job 判红；
//   3. 运行自身的结论为红也算红，即使没有任何 job 行承载它；
//   4. 运行尚未完成、或上报了零个 job，判「未完成」—— 绝不判绿。
//
// 纯只读：不起运行、不重跑、不写任何文件。
//
//   node scripts/check-ci-jobs.mjs 47714832266
//   node scripts/check-ci-jobs.mjs --repo owner/name 47714832266 47714832267
//   node scripts/check-ci-jobs.mjs --json 47714832266
//   node scripts/check-ci-jobs.mjs --from-json fixture.json
//
// 退出码：0 全部运行绿，1 至少一个红色 job 或红色运行，3 无红但至少一次运行未完成或上报零个 job，
// 2 用法错误或 `gh` 调用失败（什么都没判）。

import { execFileSync } from 'node:child_process'
import { readFileSync } from 'node:fs'
import { basename, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const RED_CONCLUSIONS = new Set(['failure', 'cancelled', 'timed_out', 'startup_failure'])
const RUN_ID = /^[1-9]\d*$/
const REPO = /^[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+$/

// --- judging --------------------------------------------------------------------------------------

// A job with no conclusion yet is not red and not green; its status (queued, in_progress, waiting) is
// what tells a finished run from one still moving.
//
// 还没有结论的 job 既不算红也不算绿；它的状态（queued、in_progress、waiting）才是区分「已完成」和
// 「还在跑」的依据。
const jobState = (job) => ({
  name: typeof job.name === 'string' && job.name ? job.name : '(unnamed job)',
  status: typeof job.status === 'string' ? job.status : null,
  conclusion: typeof job.conclusion === 'string' ? job.conclusion : null,
})

function parsePayload(payload, label) {
  if (!payload || typeof payload !== 'object' || Array.isArray(payload)) {
    throw new Error(`${label}: expected a JSON object from \`gh run view --json jobs,status,conclusion\``)
  }
  if (!Array.isArray(payload.jobs)) {
    throw new Error(`${label}: the payload has no \`jobs\` array`)
  }
  return payload
}

// `judgeRun` is the whole judgement, pure: fixtures and live `gh` output take the same path.
//
// `judgeRun` 承载全部判据，且是纯函数：夹具与 `gh` 的实时输出走同一条路径。
function judgeRun(payload, label) {
  const run = parsePayload(payload, label)
  const status = typeof run.status === 'string' ? run.status : null
  const conclusion = typeof run.conclusion === 'string' ? run.conclusion : null
  const jobs = run.jobs.map(jobState)
  const redJobs = jobs.filter((job) => RED_CONCLUSIONS.has(job.conclusion))
  const pendingJobs = jobs.filter((job) => job.status !== 'completed')
  // An empty array on a completed run is not evidence of green: nothing was enumerated, and this tool
  // exists so that "nothing enumerated" never passes for clean.
  //
  // 已完成的运行上报空数组不能当作绿：什么都没枚举到，而这个工具存在的意义就是不让「没枚举」冒充干净。
  const runRed = RED_CONCLUSIONS.has(conclusion)

  let verdict
  if (jobs.length === 0) verdict = 'incomplete'
  else if (redJobs.length > 0 || runRed) verdict = 'red'
  else if (status !== 'completed' || pendingJobs.length > 0) verdict = 'incomplete'
  else verdict = 'green'

  return { label, status, conclusion, jobs, redJobs, pendingJobs, runRed, verdict }
}

function exitCodeOf(results) {
  if (results.some((r) => r.verdict === 'red')) return 1
  if (results.some((r) => r.verdict === 'incomplete')) return 3
  return 0
}

// --- sources --------------------------------------------------------------------------------------

function loadGhRun(id, repo) {
  const args = ['run', 'view', id, '--json', 'jobs,status,conclusion']
  if (repo) args.push('--repo', repo)
  let stdout
  try {
    stdout = execFileSync('gh', args, { encoding: 'utf8', maxBuffer: 64 * 1024 * 1024 })
  } catch (error) {
    const detail = (error.stderr || error.message || '').toString().trim()
    throw new Error(`gh run view ${id} failed: ${detail || 'no detail'}`)
  }
  try {
    return JSON.parse(stdout)
  } catch {
    throw new Error(`gh run view ${id} returned something that is not JSON`)
  }
}

function loadFixture(file) {
  const path = resolve(file)
  let text
  try {
    text = readFileSync(path, 'utf8')
  } catch (error) {
    throw new Error(`--from-json cannot read ${file}: ${error.message}`)
  }
  try {
    return JSON.parse(text)
  } catch {
    throw new Error(`--from-json ${file} is not JSON`)
  }
}

// --- report ---------------------------------------------------------------------------------------

const pad = (text, width) => (text.length >= width ? text : text + ' '.repeat(width - text.length))

function printRun(result) {
  const counts = { success: 0, red: 0, pending: 0 }
  for (const job of result.jobs) {
    if (RED_CONCLUSIONS.has(job.conclusion)) counts.red++
    else if (job.status !== 'completed') counts.pending++
    else counts.success++
  }

  console.log(`\nrun ${result.label}  status=${result.status ?? 'unknown'}  conclusion=${result.conclusion ?? 'none'}  jobs=${result.jobs.length}`)
  for (const job of result.jobs) {
    const mark = RED_CONCLUSIONS.has(job.conclusion) ? 'FAIL' : (job.status === 'completed' ? 'ok  ' : '....')
    const label = job.conclusion ?? job.status ?? 'unknown'
    console.log(`  ${mark}  ${pad(job.name, 46)} ${label}`)
  }
  console.log(`  ${counts.success} succeeded, ${counts.red} red, ${counts.pending} not finished`)

  if (result.verdict === 'red') {
    const names = result.redJobs.map((job) => `${job.name} (${job.conclusion})`)
    if (result.runRed && names.length === 0) {
      console.log(`  RED — the run concluded ${result.conclusion}; no job row carries it, read the annotations`)
    } else {
      console.log(`  RED — red jobs: ${names.join(', ')}`)
    }
  } else if (result.verdict === 'incomplete') {
    console.log(result.jobs.length === 0
      ? '  INCOMPLETE — 0 job(s) reported; refusing to call an empty enumeration green'
      : `  INCOMPLETE — ${result.pendingJobs.length} job(s) not finished yet`)
  } else {
    console.log('  GREEN — every job succeeded')
  }
}

function summarize(results, exitCode) {
  const green = results.filter((r) => r.verdict === 'green').length
  const red = results.filter((r) => r.verdict === 'red').length
  const incomplete = results.filter((r) => r.verdict === 'incomplete').length
  return { runs: results, green, red, incomplete, exit: exitCode }
}

// --- cli ------------------------------------------------------------------------------------------

function main(rawArgv) {
  const opts = { repo: null, json: false }
  const sources = []
  const argv = rawArgv.flatMap((a) => {
    const m = a.match(/^(--repo|--from-json)=(.*)$/)
    return m ? [m[1], m[2]] : [a]
  })

  for (let i = 0; i < argv.length; i++) {
    const a = argv[i]
    const value = (name) => {
      if (i + 1 >= argv.length || argv[i + 1].startsWith('-')) {
        console.error(`${name} needs a value`)
        return null
      }
      return argv[++i]
    }
    if (a === '--json') opts.json = true
    else if (a === '--repo') {
      const v = value(a)
      if (v === null) return 2
      if (!REPO.test(v)) {
        console.error(`--repo wants owner/name, got: ${v}`)
        return 2
      }
      opts.repo = v
    } else if (a === '--from-json') {
      const v = value(a)
      if (v === null) return 2
      sources.push({ kind: 'file', file: v })
    } else if (a === '-h' || a === '--help') {
      // The header comment is the help text: one copy, in the house order, both languages.
      //
      // 头部注释就是帮助文本：只有一份，按仓内顺序，两种语言。
      const body = []
      for (const line of readFileSync(fileURLToPath(import.meta.url), 'utf8').split(/\r?\n/).slice(1)) {
        if (!line.startsWith('//')) break
        body.push(line.replace(/^\/\/ ?/, ''))
      }
      console.log(body.join('\n').trim())
      return 0
    } else if (a.startsWith('-')) {
      console.error(`unknown argument: ${a} (try --help)`)
      return 2
    } else if (RUN_ID.test(a)) {
      sources.push({ kind: 'gh', id: a })
    } else {
      console.error(`a run id is numeric, got: ${a}`)
      return 2
    }
  }

  if (sources.length === 0) {
    console.error('give at least one run id (or --from-json <fixture.json>); try --help')
    return 2
  }

  const results = []
  for (const source of sources) {
    const label = source.kind === 'gh' ? source.id : basename(source.file)
    try {
      const payload = source.kind === 'gh'
        ? loadGhRun(source.id, opts.repo)
        : loadFixture(source.file)
      results.push(judgeRun(payload, label))
    } catch (error) {
      console.error(error.message)
      return 2
    }
  }

  const exitCode = exitCodeOf(results)
  if (opts.json) {
    console.log(JSON.stringify(summarize(results, exitCode), null, 2))
    return exitCode
  }

  for (const result of results) printRun(result)
  const totals = summarize(results, exitCode)
  console.log(`\nci jobs (${results.length} run(s)): ${totals.green} green, ${totals.red} red, ${totals.incomplete} incomplete`)
  return exitCode
}

export { judgeRun, exitCodeOf, RED_CONCLUSIONS }

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  process.exit(main(process.argv.slice(2)))
}
