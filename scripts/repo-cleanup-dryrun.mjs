#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
// Read-only dry run for worktree and branch cleanup. It prints facts and suggested commands; it
// never removes a worktree, deletes a branch, prunes, stashes, switches, or writes a file.
//
// What it reads, per worktree: the checked-out branch (or detached HEAD), the tip commit, the count
// of uncommitted entries from `git status --porcelain`, whether the tip is an ancestor of main, how
// many remote-tracking refs contain it, the lock flag from `git worktree list`, and the mtime of the
// worktree's admin `.git` file as a rough "last active" proxy.
//
// Verdicts:
//   可清理          merged into main, clean, unlocked, and quiet for the threshold window;
//   保留            the root/main checkout, or a branch whose tip is not in main;
//   待裁            detached HEAD, or activity inside the threshold window — a human must decide;
//   绝不自动执行    uncommitted changes or a locked worktree — never propose a removal.
//
// Command rules:
//   `git worktree remove -- <path>`  refuses a dirty or locked worktree, so it is the default form;
//   `git branch -d <branch>`         deletes only a branch already merged into its upstream/HEAD;
//   `git branch -D <branch>`         forces deletion even when unmerged — this script never emits it.
//
// Stash is deliberately outside the model: no stash entry is ever judged cleanable, regardless of
// count. A worktree entry never stands in for a stash.
//
//   node scripts/repo-cleanup-dryrun.mjs
//   node scripts/repo-cleanup-dryrun.mjs --repo D:/Rain6fish/KeelBase --hours 24
//   node scripts/repo-cleanup-dryrun.mjs --json
//   node scripts/repo-cleanup-dryrun.mjs --from-json fixture.json
//
// Exit: 0 the scan ran (whatever the verdicts), 2 a usage error or a git call failed.

// 只读的 worktree 与分支清理干跑脚本。只打印事实和建议命令；绝不删除 worktree、删除分支、
// prune、stash、切分支或写文件。
//
// 每个 worktree 读取：检出的分支（或游离 HEAD）、尖端提交、`git status --porcelain` 的未提交条目
// 数、尖端是否为 main 的祖先、有多少远端跟踪引用包含它、`git worktree list` 里的锁标记，以及该
// worktree 管理员 `.git` 文件的修改时间，作为近似的「最近活动」。
//
// 判定：
//   可清理          已并入 main、干净、未锁定、且已静默超过阈值窗口；
//   保留            根/main 检出，或尖端不在 main 中的分支；
//   待裁            游离 HEAD，或阈值窗口内仍有活动 —— 交人决定；
//   绝不自动执行    有未提交改动或 worktree 被锁定 —— 绝不拟删除。
//
// 命令口径：
//   `git worktree remove -- <路径>`  对脏的或锁定的 worktree 会拒绝，是默认写法；
//   `git branch -d <分支>`           只删除已并入上游/HEAD 的分支；
//   `git branch -D <分支>`           即使未并入也强制删除 —— 本脚本绝不输出。
//
// stash 刻意不进入模型：无论条数多少，任何 stash 条目都不判可清理。worktree 条目不能代表 stash。
//
//   node scripts/repo-cleanup-dryrun.mjs
//   node scripts/repo-cleanup-dryrun.mjs --repo D:/Rain6fish/KeelBase --hours 24
//   node scripts/repo-cleanup-dryrun.mjs --json
//   node scripts/repo-cleanup-dryrun.mjs --from-json fixture.json
//
// 退出码：0 扫描完成（无论判定如何），2 用法错误或 git 调用失败。

import { execFileSync } from 'node:child_process'
import { readFileSync, statSync } from 'node:fs'
import { isAbsolute, join, resolve } from 'node:path'
import { pathToFileURL } from 'node:url'

export const VERDICT = {
  CLEANABLE: '可清理',
  KEEP: '保留',
  HOLD: '待裁',
  NEVER: '绝不自动执行',
}

const HOUR_MS = 60 * 60 * 1000
const DEFAULT_HOURS = 24

// --- judging --------------------------------------------------------------------------------------

// The verdict depends only on the entry's facts, never on a previous snapshot's conclusion.
//
// 判定只依赖条目自己的事实，不采信任何旧快照的结论。
export function judgeEntry(entry, { now = Date.now(), hours = DEFAULT_HOURS } = {}) {
  const path = String(entry.path ?? '')
  const branch = String(entry.branch ?? '')
  const commands = []
  const note = []

  if (entry.locked) {
    return {
      path,
      branch,
      head: entry.head ?? null,
      verdict: VERDICT.NEVER,
      reason: 'worktree is locked (被 git worktree lock 锁定)',
      commands,
    }
  }
  if (branch === 'main' || entry.root) {
    return {
      path,
      branch,
      head: entry.head ?? null,
      verdict: VERDICT.KEEP,
      reason: 'root checkout / main 检出',
      commands,
    }
  }
  if (Number(entry.dirty) > 0) {
    return {
      path,
      branch,
      head: entry.head ?? null,
      verdict: VERDICT.NEVER,
      reason: `${entry.dirty} uncommitted entr${Number(entry.dirty) === 1 ? 'y' : 'ies'} (有未提交改动)`,
      commands,
    }
  }
  if (!branch) {
    return {
      path,
      branch: '(detached HEAD)',
      head: entry.head ?? null,
      verdict: VERDICT.HOLD,
      reason: 'detached HEAD: no branch to delete; removal needs an owner check (游离 HEAD，需人工确认)',
      commands,
    }
  }
  if (!entry.ancestorOfMain) {
    return {
      path,
      branch,
      head: entry.head ?? null,
      verdict: VERDICT.KEEP,
      reason: 'tip is not in main (尖端未并入 main)',
      commands,
    }
  }

  const lastActive = entry.lastActive ? Date.parse(entry.lastActive) : NaN
  if (!Number.isFinite(lastActive)) {
    return {
      path,
      branch,
      head: entry.head ?? null,
      verdict: VERDICT.HOLD,
      reason: 'last activity unknown (最近活动未知，需人工确认)',
      commands,
    }
  }
  if (now - lastActive < hours * HOUR_MS) {
    return {
      path,
      branch,
      head: entry.head ?? null,
      verdict: VERDICT.HOLD,
      reason: `activity within ${hours}h (窗口内有活动，需协调)`,
      commands,
    }
  }

  // Merged and clean: the tip is reachable from main, so `-d` is the safe form and `-D` is never needed.
  //
  // 已合入且干净：尖端可从 main 到达，因此 `-d` 是安全写法，也不需要 `-D`。
  commands.push(`git worktree remove -- "${path}"`)
  commands.push(`git branch -d -- "${branch}"`)
  note.push(
    Number(entry.remoteRefs) > 0
      ? `tip is on ${entry.remoteRefs} remote ref(s)`
      : 'tip only local, but reachable from main (仅本地，但可由 main 到达)',
  )
  return {
    path,
    branch,
    head: entry.head ?? null,
    verdict: VERDICT.CLEANABLE,
    reason: 'merged into main, clean, unlocked, quiet (已并入 main、干净、未锁定、已静默)',
    commands,
    note,
  }
}

export function summarize(results) {
  const counts = { [VERDICT.CLEANABLE]: 0, [VERDICT.KEEP]: 0, [VERDICT.HOLD]: 0, [VERDICT.NEVER]: 0 }
  for (const result of results) counts[result.verdict] += 1
  return counts
}

// --- git readers (read-only) ----------------------------------------------------------------------

function git(repo, args) {
  return execFileSync('git', ['-C', repo, ...args], { encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] })
}

export function readWorktrees(repo) {
  const raw = git(repo, ['worktree', 'list', '--porcelain'])
  const blocks = raw.split(/\r?\n\r?\n/).filter((block) => block.trim())
  return blocks.map((block, index) => {
    const entry = { root: index === 0 }
    for (const line of block.split(/\r?\n/)) {
      if (line.startsWith('worktree ')) entry.path = line.slice('worktree '.length)
      else if (line.startsWith('HEAD ')) entry.head = line.slice('HEAD '.length)
      else if (line.startsWith('branch ')) entry.branch = line.slice('branch '.length).replace(/^refs\/heads\//, '')
      else if (line === 'detached') entry.branch = ''
      else if (line === 'locked' || line.startsWith('locked ')) entry.locked = true
    }
    return entry
  })
}

export function collectEntry(repo, entry) {
  const dirty = git(entry.path, ['status', '--porcelain']).split(/\r?\n/).filter(Boolean).length
  let ancestorOfMain = false
  try {
    git(repo, ['merge-base', '--is-ancestor', entry.head, 'main'])
    ancestorOfMain = true
  } catch {
    ancestorOfMain = false
  }
  let remoteRefs = 0
  try {
    remoteRefs = git(repo, ['branch', '-r', '--contains', entry.head]).split(/\r?\n/).filter(Boolean).length
  } catch {
    remoteRefs = 0
  }
  // The admin index is the per-worktree operations log; its mtime is the closest proxy for the last
  // git operation in that worktree. The `.git` pointer file and the directory mtime are fallbacks.
  //
  // 管理员 index 是该 worktree 的操作记录；它的修改时间最接近最后一次 git 操作。`.git` 指针文件
  // 与目录修改时间是后备。
  let lastActive = null
  const candidates = []
  try {
    const indexPath = git(entry.path, ['rev-parse', '--git-path', 'index']).trim()
    candidates.push(isAbsolute(indexPath) ? indexPath : join(entry.path, indexPath))
  } catch {
    // fall through to the fallbacks
    // 落到后备候选。
  }
  candidates.push(join(entry.path, '.git'), entry.path)
  for (const candidate of candidates) {
    try {
      lastActive = new Date(statSync(candidate).mtimeMs).toISOString()
      break
    } catch {
      // try the next candidate; a missing path is reported as "unknown activity"
      // 试下一个候选；路径缺失记为「活动未知」。
    }
  }
  return { ...entry, dirty, ancestorOfMain, remoteRefs, lastActive }
}

// --- rendering ------------------------------------------------------------------------------------

export function renderText(results, counts) {
  const lines = []
  lines.push('Repo cleanup dry run — read only / 仓库清理干跑 —— 只读')
  lines.push('')
  lines.push(
    `可清理 ${counts[VERDICT.CLEANABLE]} | 保留 ${counts[VERDICT.KEEP]} | 待裁 ${counts[VERDICT.HOLD]} | 绝不自动执行 ${counts[VERDICT.NEVER]}`,
  )
  lines.push('')
  for (const result of results) {
    lines.push(`[${result.verdict}] ${result.path}`)
    lines.push(`  branch: ${result.branch || '(none)'}  head: ${result.head ? result.head.slice(0, 10) : '(unknown)'}`)
    lines.push(`  reason: ${result.reason}`)
    for (const note of result.note ?? []) lines.push(`  note:   ${note}`)
    for (const command of result.commands) lines.push(`  run:    ${command}`)
  }
  lines.push('')
  lines.push('stash: no entry is ever judged cleanable (任何 stash 条目一律不判可清理).')
  lines.push('branch -d vs -D: -d refuses an unmerged branch; -D forces deletion and is never suggested.')
  lines.push('分支 -d 与 -D：-d 对未并入分支会拒绝；-D 强制删除，本脚本绝不建议。')
  return `${lines.join('\n')}\n`
}

// --- CLI ------------------------------------------------------------------------------------------

function parseArgs(argv) {
  const options = { repo: process.cwd(), hours: DEFAULT_HOURS, json: false, fromJson: null }
  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i]
    if (arg === '--repo') options.repo = argv[++i]
    else if (arg === '--hours') options.hours = Number(argv[++i])
    else if (arg === '--json') options.json = true
    else if (arg === '--from-json') options.fromJson = argv[++i]
    else throw new UsageError(`unknown argument: ${arg}`)
  }
  if (!Number.isFinite(options.hours) || options.hours < 0) throw new UsageError('--hours must be a non-negative number')
  return options
}

class UsageError extends Error {}

function main() {
  let options
  try {
    options = parseArgs(process.argv.slice(2))
  } catch (error) {
    process.stderr.write(`repo-cleanup-dryrun: ${error.message}\n`)
    process.exitCode = 2
    return
  }
  try {
    const entries = options.fromJson
      ? JSON.parse(readFileSync(options.fromJson, 'utf8'))
      : readWorktrees(options.repo).map((entry) => collectEntry(options.repo, entry))
    if (!Array.isArray(entries)) throw new Error('input is not an array of worktree entries')
    const results = entries.map((entry) => judgeEntry(entry, { hours: options.hours }))
    const counts = summarize(results)
    if (options.json) {
      process.stdout.write(`${JSON.stringify({ counts, results }, null, 2)}\n`)
    } else {
      process.stdout.write(renderText(results, counts))
    }
  } catch (error) {
    process.stderr.write(`repo-cleanup-dryrun: ${error.message}\n`)
    process.exitCode = 2
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  main()
}
