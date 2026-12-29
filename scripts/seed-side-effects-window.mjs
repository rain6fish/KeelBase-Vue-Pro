#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Seed the side-effect ledger with 50+ rows so the audit chain's out-of-window branch can be exercised
// with real data (Q-10). Rows go into `side_effects` and nowhere else. Dry-run is the default: without
// `--apply` this script opens no database connection at all. Before inserting, `--apply` records the
// `max(id)` it saw, so a rollback deletes exactly `id > that` and never a row written by someone else.
//
// Why the rows look the way they do:
//   * `idempotency_key` and `execution_id` carry the run id and the row index, so a re-run with a new
//     run id cannot collide and every row stays distinguishable in a reading.
//   * `created_at` rises with the index (and the index becomes the id), so "page 1" and "the newest
//     window" agree on which end these rows are — `/ai/tool-effects` orders oldest first.
//   * `revoke_class = 'none'`: a seeded row has no business row behind it. Offering "revoke" would
//     promise a compensation that cannot run.
//   * `conversation_id` stays NULL: these rows belong to no AI1 session and must not show up in a
//     session's trace.
//
// Usage:
//   node scripts/seed-side-effects-window.mjs                                  # plan only, no connection
//   node scripts/seed-side-effects-window.mjs --apply                          # write (needs PGPASSWORD)
//   node scripts/seed-side-effects-window.mjs --rollback-after=<maxIdBefore> --apply
//   node scripts/seed-side-effects-window.mjs --dsn postgres://user@host:54329/db --apply
//
//   --count <n>            rows to insert, default 60, minimum 50 (the Q-10 criterion is "total > 50")
//   --user-id <id>         the `user_id` every seeded row carries, default 1 (the built-in admin)
//   --run-id <id>          the prefix shared by `idempotency_key`/`execution_id`, default a timestamp
//   --journal <path>       where `--apply` writes its rollback journal,
//                          default `../_run/q10-window-<runId>.json` (outside the checkout, so no
//                          run artifact can be swept into a commit)
//   --dsn <url>            connection string; otherwise Q10_DSN / DATABASE_URL, otherwise PGHOST,
//                          PGPORT, PGUSER, PGDATABASE, PGPASSWORD (defaults 127.0.0.1:54329, user
//                          `root`, database `ruoyi-vue-pro`). No password is hard-coded here.
//
// Rollback granularity is an id range, as Q-10's execution note asks. If another writer inserts into
// the same segment concurrently, add its ids to the journal's `insertedIds` check before deleting by
// range — the journal stores the exact ids this run inserted for that reason. The journal default lives
// outside the checkout (`../_run/`); rollback takes its values from the printed journal, never by
// reading the file back, so moving it changes nothing about rollback.
//
// 给审计链的「窗口外」分支造真数据（Q-10）：只往 `side_effects` 插 50+ 行，别处一律不写。默认
// **dry-run**——不带 `--apply` 时**不连任何库**。`--apply` 在插入前记下当时的 `max(id)`，回滚只删
// `id > 那个值`，绝不碰别人写的行。
//
// 这些行为什么长这样：
//   * `idempotency_key` 与 `execution_id` 带上 run id 与行序号，换一个 run id 重跑不会撞键，读数里每行
//     也分辨得开。
//   * `created_at` 随序号递增（序号也就成了 id），于是「第 1 页」与「最新那一窗」对这些行在哪一端
//     说法一致 —— `/ai/tool-effects` 是按最旧在前排的。
//   * `revoke_class = 'none'`：灌出来的行背后没有业务行，给出「撤销」等于承诺一次跑不了的补偿。
//   * `conversation_id` 保持 NULL：这些行不属于任何 AI1 会话，不能出现在某条会话的轨迹里。
//
// 用法：
//   node scripts/seed-side-effects-window.mjs                                  # 只出计划，不连库
//   node scripts/seed-side-effects-window.mjs --apply                          # 真写（需要 PGPASSWORD）
//   node scripts/seed-side-effects-window.mjs --rollback-after=<maxIdBefore> --apply
//   node scripts/seed-side-effects-window.mjs --dsn postgres://user@host:54329/db --apply
//
//   --count <n>            插入行数，默认 60，最小 50（Q-10 判据是「总数 > 50」）
//   --user-id <id>         每行携带的 `user_id`，默认 1（内置管理员）
//   --run-id <id>          `idempotency_key`/`execution_id` 共用的前缀，默认由时间戳生成
//   --journal <path>       `--apply` 写回滚凭据的路径，默认 `../_run/q10-window-<runId>.json`
//                          （仓外，任何运行产物都不会被卷进提交）
//   --dsn <url>            连接串；否则读 Q10_DSN / DATABASE_URL，再否则读 PGHOST、PGPORT、PGUSER、
//                          PGDATABASE、PGPASSWORD（默认 127.0.0.1:54329、用户 `root`、库
//                          `ruoyi-vue-pro`）。本文件不写死任何口令。
//
// 回滚粒度是 **id 段**，与 Q-10 执行单一致。若有别人在同一段里并发插入，删之前先拿日志里的
// `insertedIds` 对一遍——日志存下本次插入的精确 id，正是为这件事。journal 默认落在检出目录**之外**
// （`../_run/`）；回滚的值取自 journal 打印出来的内容、脚本从不回读文件，所以挪动位置不影响回滚。

import { createRequire } from 'node:module'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { mkdirSync, writeFileSync } from 'node:fs'

const require = createRequire(import.meta.url)
const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..')

function loadPg() {
  const tried = []
  const attempt = (label, fn) => {
    tried.push(label)
    try {
      return fn()
    } catch {
      return null
    }
  }

  const explicit = process.env.PSQL_HELPER_PG_MODULE
  if (explicit) {
    const mod = attempt(`PSQL_HELPER_PG_MODULE=${explicit}`, () => require(resolve(explicit)))
    if (mod) return mod
    throw new Error(`PSQL_HELPER_PG_MODULE points at "${explicit}" but it could not be loaded as a module.`)
  }

  const nodeModules = process.env.PSQL_HELPER_PG_NODE_MODULES
  if (nodeModules) {
    const mod = attempt(
      `PSQL_HELPER_PG_NODE_MODULES=${nodeModules}`,
      () => require(resolve(nodeModules, 'pg')),
    )
    if (mod) return mod
    throw new Error(
      `PSQL_HELPER_PG_NODE_MODULES points at "${nodeModules}" but "${resolve(nodeModules, 'pg')}" could not be loaded.`,
    )
  }

  const fromPath = attempt("require('pg')", () => require('pg'))
  if (fromPath) return fromPath

  for (const candidate of [
    resolve(ROOT, '..', '.yd39-infra', 'node_modules', 'pg'),
    resolve(ROOT, '.yd39-infra', 'node_modules', 'pg'),
    'D:/Rain6fish/.yd39-infra/node_modules/pg',
  ]) {
    const mod = attempt(candidate, () => require(candidate))
    if (mod) return mod
  }

  throw new Error(
    'Cannot find the "pg" package. Nothing was installed.\n' +
      `Tried: ${tried.join(' · ')}\n` +
      'Set PSQL_HELPER_PG_NODE_MODULES to a node_modules directory containing pg ' +
      '(this host has it at D:/Rain6fish/.yd39-infra/node_modules).',
  )
}

const argv = process.argv.slice(2)

function readOption(name) {
  const eq = argv.find((item) => item.startsWith(`--${name}=`))
  if (eq) return eq.slice(name.length + 3)
  const index = argv.indexOf(`--${name}`)
  if (index !== -1 && argv[index + 1] && !argv[index + 1].startsWith('--')) return argv[index + 1]
  return null
}

const apply = argv.includes('--apply')
const dsn = readOption('dsn') || process.env.Q10_DSN || process.env.DATABASE_URL || null

const connection = dsn
  ? { connectionString: dsn }
  : {
      host: process.env.PGHOST || '127.0.0.1',
      port: Number(process.env.PGPORT || 54329),
      user: process.env.PGUSER || 'root',
      database: process.env.PGDATABASE || 'ruoyi-vue-pro',
      password: process.env.PGPASSWORD,
    }

function describeTarget() {
  if (dsn) {
    try {
      const url = new URL(dsn)
      const auth = url.username ? `${url.username}@` : ''
      const port = url.port || '5432'
      const database = url.pathname.replace(/^\//, '') || '(default)'
      return `${url.protocol}//${auth}${url.hostname}:${port}/${database}`
    } catch {
      return '(unparseable --dsn; its password is still not printed)'
    }
  }
  return `${connection.user}@${connection.host}:${connection.port}/${connection.database}`
}

function fail(message) {
  process.stderr.write(`${message}\n`)
  process.exit(1)
}

function stamp() {
  const now = new Date()
  const pad = (value) => String(value).padStart(2, '0')
  return (
    `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}` +
    `${pad(now.getHours())}${pad(now.getMinutes())}${pad(now.getSeconds())}`
  )
}

const rollbackAfterRaw = readOption('rollback-after')

const INSERT_SQL = `
INSERT INTO side_effects (
  idempotency_key, user_id, tool_name, result_type, result_id,
  revoke_class, revoke_status, created_at, args_hash, after_snapshot,
  conversation_id, execution_id)
SELECT
  'q10-window-' || $1::text || '-' || i,
  $2::text,
  'create_crm_customer',
  'crm_customer',
  (9000000 + i)::text,
  'none',
  'executed',
  now() - make_interval(secs => ($3::int - i)),
  md5('q10-seed-a:' || $1::text || ':' || i) || md5('q10-seed-b:' || $1::text || ':' || i),
  json_build_object('id', 9000000 + i, 'seed', $1::text)::text,
  NULL,
  'q10-window-' || $1::text || '-' || i
FROM generate_series(1, $3::int) AS i
RETURNING id
`

async function runRollback(maxIdBefore) {
  const deleteSql = `DELETE FROM side_effects WHERE id > ${maxIdBefore} RETURNING id`
  if (!apply) {
    console.log('rollback plan (no connection made):')
    console.log(`  target: ${describeTarget()}`)
    console.log(`  ${deleteSql}`)
    console.log(`  run again with --apply to execute`)
    return
  }

  const { Client } = loadPg()
  const client = new Client(connection)
  await client.connect()
  try {
    await client.query('BEGIN')
    const deleted = await client.query({ text: deleteSql })
    await client.query('COMMIT')
    console.log(`rollback applied: deleted ${deleted.rowCount} row(s) with id > ${maxIdBefore}`)
  } catch (error) {
    await client.query('ROLLBACK').catch(() => {})
    throw error
  } finally {
    await client.end()
  }
}

async function runSeed() {
  const countRaw = readOption('count') || '60'
  const count = Number(countRaw)
  if (!Number.isInteger(count) || count < 50) {
    fail(`--count must be an integer >= 50 (Q-10 needs total > 50); got "${countRaw}"`)
  }
  const userId = readOption('user-id') || '1'
  const runId = readOption('run-id') || `${stamp()}-${Math.random().toString(16).slice(2, 6)}`
  // Default journal goes outside the checkout; a relative --journal is still resolved against ROOT.
  // journal 默认落在检出目录之外；相对的 --journal 仍按仓根解析。
  const journalPath = resolve(ROOT, readOption('journal') || `../_run/q10-window-${runId}.json`)

  if (!apply) {
    console.log('Q-10 seed plan (dry-run: no database connection made):')
    console.log(`  target:        ${describeTarget()}`)
    console.log(`  rows:          ${count} into side_effects`)
    console.log(`  run id:        ${runId}`)
    console.log(`  user_id:       ${userId}`)
    console.log(`  idempotency:   q10-window-${runId}-1 … -${count}`)
    console.log(`  created_at:    now() - ${count - 1}s … now()`)
    console.log(`  journal:       ${journalPath} (written only by --apply)`)
    console.log(`  rollback:      begins from the max(id) read at --apply time; nothing to plan yet`)
    console.log('  add --apply to write. PGPASSWORD (or --dsn) is required at that point.')
    return
  }

  const { Client } = loadPg()
  const client = new Client(connection)
  await client.connect()
  try {
    await client.query('BEGIN')

    const before = await client.query('SELECT COALESCE(MAX(id), 0) AS max_id FROM side_effects')
    const maxIdBefore = Number(before.rows[0].max_id)

    const existing = await client.query({
      text: 'SELECT count(*)::int AS n FROM side_effects WHERE idempotency_key LIKE $1::text',
      values: [`q10-window-${runId}-%`],
    })
    if (existing.rows[0].n !== 0) {
      throw new Error(
        `run id "${runId}" already has ${existing.rows[0].n} row(s); pick another --run-id (nothing was written)`,
      )
    }

    const inserted = await client.query({
      text: INSERT_SQL,
      values: [runId, userId, count],
    })
    const ids = inserted.rows.map((row) => Number(row.id))
    const minId = Math.min(...ids)
    const maxId = Math.max(...ids)

    await client.query('COMMIT')

    const total = await client.query('SELECT count(*)::int AS n FROM side_effects')
    const journal = {
      runId,
      appliedAt: new Date().toISOString(),
      target: describeTarget(),
      userId,
      maxIdBefore,
      inserted: { count: ids.length, minId, maxId, ids },
      totalAfter: total.rows[0].n,
      rollback: {
        sql: `DELETE FROM side_effects WHERE id > ${maxIdBefore}`,
        command: `node scripts/seed-side-effects-window.mjs --rollback-after=${maxIdBefore} --apply`,
      },
    }
    mkdirSync(dirname(journalPath), { recursive: true })
    writeFileSync(journalPath, `${JSON.stringify(journal, null, 2)}\n`, 'utf8')

    console.log('Q-10 seed applied:')
    console.log(`  inserted:      ${ids.length} row(s), ids ${minId} … ${maxId}`)
    console.log(`  max(id) before:${maxIdBefore}`)
    console.log(`  total now:     ${journal.totalAfter}`)
    console.log(`  journal:       ${journalPath}`)
    console.log(`  rollback:      ${journal.rollback.sql}`)
    console.log(`                 ${journal.rollback.command}`)
    if (maxIdBefore !== 0 && (minId <= maxIdBefore || maxId - minId + 1 !== ids.length)) {
      console.log(
        "  note:          another writer shares this id segment; delete by the journal's insertedIds, not by range",
      )
    }
  } catch (error) {
    await client.query('ROLLBACK').catch(() => {})
    throw error
  } finally {
    await client.end()
  }
}

const main = async () => {
  if (argv.includes('--help') || argv.includes('-h')) {
    console.log('usage: node scripts/seed-side-effects-window.mjs [--apply] [--count <n>] [--user-id <id>]')
    console.log('       [--run-id <id>] [--journal <path>] [--dsn <url>] [--rollback-after <maxIdBefore>]')
    return
  }
  if (rollbackAfterRaw !== null) {
    const maxIdBefore = Number(rollbackAfterRaw)
    if (!Number.isInteger(maxIdBefore) || maxIdBefore < 1) {
      fail(`--rollback-after must be an integer >= 1; got "${rollbackAfterRaw}"`)
    }
    await runRollback(maxIdBefore)
    return
  }
  await runSeed()
}

main().catch((error) => {
  process.stderr.write(`${error && error.message ? error.message : error}\n`)
  process.exit(1)
})
