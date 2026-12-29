#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Seed one **pending confirmation card** for the assistant panel (Q-18) without going through the model.
//
// How a card is produced (read from the code, not guessed):
//   1. The only writer of a pending row is the host's governance seam. `YudaoAi1ToolGovernor.hold()`
//      (yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoAi1ToolGovernor.java:177-186)
//      calls `ConfirmationStore.create(principal, name, CanonicalJson.json(args), riskLevel,
//      ConfirmationMode.IMMEDIATE, conversationId)`; the runtime writes one `confirmation_requests` row
//      with `status='pending'`, `mode='immediate'`, `operator_id = String.valueOf(system_users.id)` and
//      `created_at = now`.
//   2. `/ai/chat` cannot be used to raise one any more: that old route is disabled (D52①), which is why
//      this script writes the row directly.
//   3. The assistant panel reads `GET /ai/my/confirmations?status=pending`
//      (keelbase-ui/host-overlay/src/views/keelbase/assistant/AssistantPanel.vue `readCards`, line ~561;
//      keelbase-ui/host-overlay/src/keelbase/governanceApi.ts:340). The runtime's
//      `ConfirmationStore.mine(subject, status, now, 86_400_000)`
//      returns **only** rows with `mode='immediate'`, `operator_id` equal to the caller's
//      `system_users.id`, and `created_at` not older than 24h. A seeded row must satisfy all three or
//      the panel will never draw it.
//   4. The card fields come from `ConfirmationItemView.item()`: `token`, `toolName`, `arguments`
//      (parsed from `args_json`), `mode`, `riskLevel`, `status`, `createdAt`, `decidedAt`, and, while
//      pending, `expiresAt = created_at + 24h`. The name is shown in the reader's language only for the
//      tools listed in keelbase-ui/host-overlay/src/keelbase/labels.ts; an unknown name falls back to the
//      registered identifier, so pick a known tool (default `create_crm_customer`).
//
// Table and columns this depends on (keelbase4j-core 0.1.25, Flyway files inside the jar):
//   * db/keelbase-migration/postgresql/V1__governance_state.sql — `confirmation_requests` base columns
//     (token, tool_name, args_json, operator_id, risk_level, status, result_id, decided_at, created_at,
//     execution_*);
//   * V3__approval_mode.sql — `mode` (default `immediate`), `approver_id`, `operator_identity`;
//   * V11__conversation_link.sql — `conversation_id` (nullable).
// There is **no tenant column**: ownership is `operator_id`, which is a `system_users.id`.
//
// Approving a seeded card is not a UI-only act: `/ai/my/confirmations/{token}/decide` reaches
// `GovernedExecutionEngine.performApproval`, which resolves the tool by name and runs it for real. For
// the Q-18 double-click check prefer **decline** (it changes the row and nothing else), or pick a tool
// and arguments you are willing to execute. The default tool must stay registered in this host or the
// approve call can fail before any card state is written (`create_crm_customer` is registered —
// yudao-server/.../CrmCustomerTools.java:188 and :267).
//
// Usage:
//   node scripts/seed-pending-confirmation.mjs                         # plan only, no connection
//   node scripts/seed-pending-confirmation.mjs --apply                 # write (needs PGPASSWORD or --dsn)
//   node scripts/seed-pending-confirmation.mjs --apply --expires-in=120
//   node scripts/seed-pending-confirmation.mjs --rollback-after=<maxIdBefore> --apply
//   node scripts/seed-pending-confirmation.mjs --rollback-token=<token> --apply
//   node scripts/seed-pending-confirmation.mjs --dsn postgres://user@host:54329/db --apply
//
//   --operator-id <id>   `operator_id` to write; default: resolved at apply time as the first
//                        non-deleted `system_users.id` whose `username` is `--username`
//   --username <name>    username used for that lookup, default `admin`
//   --tenant-id <id>     optional `system_users.tenant_id` filter for the lookup
//   --tool-name <name>   default `create_crm_customer` (a name labels.ts translates)
//   --args '<json>'      arguments JSON object, default a harmless CRM-customer proposal
//   --risk-level <code>  default `R2`
//   --expires-in <secs>  how long the card stays decidable, default 86400 (the runtime's window).
//                        Lower values backdate `created_at` so the card expires while it is on screen:
//                        `--expires-in=120` gives a card that expires ~2 minutes after insertion.
//   --token <token>      default `q18-seed-<uuid>`
//   --journal <path>     where `--apply` stores its rollback journal,
//                        default `../_run/q18-pending-<token>.json` (outside the checkout, so no
//                        run artifact can be swept into a commit)
//   --rollback-token <t> delete exactly the row with this token; takes priority over
//                        `--rollback-after`. Prefer it on a shared deployment, where an id range can
//                        also cover rows another caller raised in the meantime.
//   --dsn <url>          connection string; otherwise Q18_DSN / DATABASE_URL, otherwise PGHOST,
//                        PGPORT, PGUSER, PGDATABASE, PGPASSWORD (defaults 127.0.0.1:54329, `root`,
//                        `ruoyi-vue-pro`). No password is hard-coded here.
//
// Rollback is an id range: `--apply` records `max(id)` before inserting, and `--rollback-after` deletes
// exactly `id > that`. The journal also stores the exact inserted id and token, so a shared id segment
// can be checked before deleting by range; `--rollback-token` deletes only that one row. The journal
// default lives outside the checkout (`../_run/`); both rollback options take their values from the
// journal as printed, never by reading the file back, so moving it changes nothing about rollback.
//
// 回滚按 id 段：`--apply` 插入前记下 `max(id)`，`--rollback-after` 只删 `id > 该值`。journal 里还记了
// 精确的插入 id 与 token，共享 id 段可以先核对再按段删；`--rollback-token` 只删那一行。journal 默认
// 落在检出目录**之外**（`../_run/`）；两个回滚选项的值都取自 journal 打印出来的内容、脚本从不回读
// 文件，所以挪动位置不影响回滚。
//
// Options are strict: an unknown `--option` and an option without a value are both errors, so a typo
// cannot silently turn `--apply` into a dry run. Every value is validated before any connection is
// opened, and a failed connection reports the target and that nothing was written.
//
// 给助手面板造一张**待确认卡**（Q-18），不经过模型。
//
// 卡的来源（读代码得出，不是猜的）：
//   1. 待确认行唯一的写入方是宿主的治理缝：`YudaoAi1ToolGovernor.hold()`
//      （yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoAi1ToolGovernor.java:177-186）
//      调 `ConfirmationStore.create(principal, name, CanonicalJson.json(args), riskLevel,
//      ConfirmationMode.IMMEDIATE, conversationId)`，运行时往 `confirmation_requests` 写一行：
//      `status='pending'`、`mode='immediate'`、`operator_id = String.valueOf(system_users.id)`、
//      `created_at = now`。
//   2. 不能靠 `/ai/chat` 造卡：那条旧路由已停用（D52①），所以本脚本直接写这一行。
//   3. 助手面板读 `GET /ai/my/confirmations?status=pending`（AssistantPanel.vue 的 `readCards`，
//      约 561 行；governanceApi.ts:340）。运行时的
//      `ConfirmationStore.mine(subject, status, now, 86_400_000)` **只**返回同时满足三点的行：
//      `mode='immediate'`、`operator_id` 等于调用方的 `system_users.id`、`created_at` 不早于 24 小时
//      前。缺任一条，面板都不会画出这张卡。
//   4. 卡上的字段来自 `ConfirmationItemView.item()`：`token`、`toolName`、`arguments`（由 `args_json`
//      解析）、`mode`、`riskLevel`、`status`、`createdAt`、`decidedAt`；pending 时还有
//      `expiresAt = created_at + 24h`。工具名只有出现在
//      keelbase-ui/host-overlay/src/keelbase/labels.ts 的清单里才会译成读者语言，不认识的会回落到
//      注册名，所以默认选已知的 `create_crm_customer`。
//
// 依赖的表与列（keelbase4j-core 0.1.25，Flyway 文件在 jar 内）：
//   * db/keelbase-migration/postgresql/V1__governance_state.sql —— `confirmation_requests` 基础列；
//   * V3__approval_mode.sql —— `mode`（默认 `immediate`）、`approver_id`、`operator_identity`；
//   * V11__conversation_link.sql —— `conversation_id`（可空）。
// 这张表**没有租户列**：归属就是 `operator_id`，它是一个 `system_users.id`。
//
// 批准一张灌出来的卡不是纯界面动作：`/ai/my/confirmations/{token}/decide` 会走到
// `GovernedExecutionEngine.performApproval`，按名字取工具并**真执行**。Q-18 的连点检查优先点
// **拒绝**（只改这一行、不碰业务），或者选一个你愿意执行的工具与入参。默认工具必须在本宿主注册，
// 否则批准可能在写入任何卡状态之前就失败（`create_crm_customer` 已注册 ——
// yudao-server/.../CrmCustomerTools.java:188 与 :267）。
//
// 用法：
//   node scripts/seed-pending-confirmation.mjs                         # 只出计划，不连库
//   node scripts/seed-pending-confirmation.mjs --apply                 # 真写（需要 PGPASSWORD 或 --dsn）
//   node scripts/seed-pending-confirmation.mjs --apply --expires-in=120
//   node scripts/seed-pending-confirmation.mjs --rollback-after=<maxIdBefore> --apply
//   node scripts/seed-pending-confirmation.mjs --rollback-token=<token> --apply
//   node scripts/seed-pending-confirmation.mjs --dsn postgres://user@host:54329/db --apply
//
//   --operator-id <id>   写入的 `operator_id`；默认在 `--apply` 时按 `--username` 查第一条未删除的
//                        `system_users.id`
//   --username <name>    上面那条查询用的用户名，默认 `admin`
//   --tenant-id <id>     可选的 `system_users.tenant_id` 过滤
//   --tool-name <name>   默认 `create_crm_customer`（labels.ts 能译的名字）
//   --args '<json>'      入参 JSON 对象，默认是一条无副作用的 CRM 客户提议
//   --risk-level <code>  默认 `R2`
//   --expires-in <secs>  卡还能被裁决多久，默认 86400（运行时的窗口）。调小会把 `created_at` 往前
//                        挪，让卡在屏幕上过期：`--expires-in=120` 大约插入后 2 分钟过期。
//   --token <token>      默认 `q18-seed-<uuid>`
//   --journal <path>     `--apply` 写回滚凭据的路径，默认 `../_run/q18-pending-<token>.json`
//                        （仓外，任何运行产物都不会被卷进提交）
//   --rollback-token <t> 只删 token 等于它的那一行；优先于 `--rollback-after`。共享部署上请优先用它
//                        —— id 段可能连带删掉别人在这期间写下的确认行。
//   --dsn <url>          连接串；否则读 Q18_DSN / DATABASE_URL，再否则读 PGHOST、PGPORT、PGUSER、
//                        PGDATABASE、PGPASSWORD（默认 127.0.0.1:54329、`root`、`ruoyi-vue-pro`）。
//                        本文件不写死任何口令。
//
// 回滚粒度是 id 段：`--apply` 在插入前记下 `max(id)`，`--rollback-after` 只删 `id > 那个值`。
// 日志里同时存了本次插入的精确 id 与 token，遇到共享 id 段时先对一遍再按段删；
// `--rollback-token` 只删那一行。
//
// 参数是严格的：不认识的 `--option` 与缺值的选项都直接报错，拼错不会把 `--apply` 悄悄降级成预演。
// 所有取值在打开连接之前就校验完；连接失败会报出目标并说明什么都没写。

import { createRequire } from 'node:module'
import { randomUUID } from 'node:crypto'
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

const BOOLEAN_FLAGS = new Set(['apply', 'help', 'h'])
const VALUE_OPTIONS = new Set([
  'operator-id',
  'username',
  'tenant-id',
  'tool-name',
  'args',
  'risk-level',
  'expires-in',
  'token',
  'journal',
  'dsn',
  'rollback-after',
  'rollback-token',
])

// Strict parsing: a typo must fail loudly, never fall back to a dry run that looks like a write.
// 严格解析：拼错必须立刻报错，绝不回落到「看起来像写、其实是预演」。
const options = new Map()
for (let index = 0; index < argv.length; index += 1) {
  const item = argv[index]
  if (item === '-h') {
    options.set('help', true)
    continue
  }
  if (!item.startsWith('--')) {
    fail(`unexpected argument "${item}" (options are --name or --name=value)`)
  }
  const body = item.slice(2)
  const equals = body.indexOf('=')
  const name = equals === -1 ? body : body.slice(0, equals)
  const inlineValue = equals === -1 ? null : body.slice(equals + 1)
  if (BOOLEAN_FLAGS.has(name)) {
    if (inlineValue !== null) fail(`--${name} does not take a value`)
    options.set(name, true)
    continue
  }
  if (!VALUE_OPTIONS.has(name)) {
    fail(
      `unknown option "--${name}"; known options: --apply, --operator-id, --username, --tenant-id, ` +
        '--tool-name, --args, --risk-level, --expires-in, --token, --journal, --dsn, --rollback-after, ' +
        '--rollback-token, --help',
    )
  }
  let value = inlineValue
  if (value === null) {
    const next = argv[index + 1]
    if (next === undefined || next.startsWith('--') || next === '-h') fail(`--${name} needs a value`)
    value = next
    index += 1
  }
  if (value === '') fail(`--${name} needs a value`)
  options.set(name, value)
}

function readOption(name) {
  return options.has(name) ? options.get(name) : null
}

// A token ends up in a journal filename and in rollback logs, so keep it to a filename-safe alphabet.
// token 会进日志文件名与回滚输出，因此限制在文件名安全的字符集内。
const TOKEN_PATTERN = /^[A-Za-z0-9][A-Za-z0-9._:-]{0,254}$/

const apply = options.has('apply')
const dsn = readOption('dsn') || process.env.Q18_DSN || process.env.DATABASE_URL || null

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

const DEFAULT_ARGS = { name: 'Q18 seed customer', level: 'A', source: 'q18-seed' }

function parseArgsOption(raw) {
  if (raw === null) return DEFAULT_ARGS
  let parsed
  try {
    parsed = JSON.parse(raw)
  } catch (error) {
    fail(`--args is not valid JSON: ${error.message}`)
  }
  if (parsed === null || typeof parsed !== 'object' || Array.isArray(parsed)) {
    fail('--args must be a JSON object (the card renders its key/value pairs)')
  }
  return parsed
}

const WINDOW_MS = 86_400_000

// Insert targets `confirmation_requests` only. Columns not listed keep their defaults/nulls; that is
// the same shape `ConfirmationStore.create` produces for an immediate hold.
// 只写 `confirmation_requests`。没列出的列走默认值/空值 —— 与 `ConfirmationStore.create` 为 immediate
// 扣下时产生的形状一致。
const INSERT_SQL = `
INSERT INTO confirmation_requests (
  token, tool_name, args_json, operator_id, risk_level, mode, status, created_at, conversation_id
) VALUES (
  $1, $2, $3, $4, $5, 'immediate', 'pending',
  now() - make_interval(secs => $6::int), NULL
)
RETURNING id, token, operator_id, created_at
`

async function resolveOperatorId(client, username, tenantId) {
  const values = [username]
  let sql = 'SELECT id FROM system_users WHERE username = $1 AND deleted = 0'
  if (tenantId !== null) {
    values.push(tenantId)
    sql += ` AND tenant_id = $2`
  }
  sql += ' ORDER BY id LIMIT 1'
  const result = await client.query({ text: sql, values })
  if (result.rows.length === 0) {
    throw new Error(
      `no non-deleted system_users row named "${username}"` +
        (tenantId !== null ? ` in tenant ${tenantId}` : '') +
        '; pass --operator-id explicitly (nothing was written)',
    )
  }
  return String(result.rows[0].id)
}

async function runRollback(maxIdBefore, rollbackToken) {
  const byToken = rollbackToken !== null
  const deleteSql = byToken
    ? 'DELETE FROM confirmation_requests WHERE token = $1 RETURNING id'
    : `DELETE FROM confirmation_requests WHERE id > ${maxIdBefore} RETURNING id`
  const shownSql = byToken
    ? `DELETE FROM confirmation_requests WHERE token = '${rollbackToken}' RETURNING id`
    : deleteSql
  if (!apply) {
    console.log('rollback plan (no connection made):')
    console.log(`  target: ${describeTarget()}`)
    console.log(`  ${shownSql}`)
    if (!byToken && maxIdBefore === 0) {
      console.log('  warning: max(id) 0 means the table was empty when the seed ran; this deletes every row')
    }
    console.log('  run again with --apply to execute')
    return
  }

  const { Client } = loadPg()
  const client = new Client(connection)
  try {
    await client.connect()
  } catch (error) {
    throw new Error(`cannot connect to ${describeTarget()}: ${error.message} (nothing was deleted)`)
  }
  try {
    await client.query('BEGIN')
    const deleted = await client.query(
      byToken ? { text: deleteSql, values: [rollbackToken] } : { text: deleteSql },
    )
    await client.query('COMMIT')
    console.log(
      `rollback applied: deleted ${deleted.rowCount} row(s) ` +
        (byToken ? `with token ${rollbackToken}` : `with id > ${maxIdBefore}`),
    )
    if (!byToken && deleted.rowCount > 1) {
      console.log(
        '  warning: more than one row matched the id range — another caller may have written a',
      )
      console.log('           confirmation since max(id) was recorded; check the journal before relying on it')
    }
  } catch (error) {
    await client.query('ROLLBACK').catch(() => {})
    throw error
  } finally {
    await client.end()
  }
}

async function runSeed() {
  const username = readOption('username') || 'admin'
  const tenantId = readOption('tenant-id')
  if (tenantId !== null && !/^\d+$/.test(tenantId)) {
    fail(`--tenant-id must be an integer >= 0; got "${tenantId}"`)
  }
  const explicitOperatorId = readOption('operator-id')
  if (explicitOperatorId !== null && !/^[1-9]\d*$/.test(explicitOperatorId)) {
    fail(`--operator-id must be the numeric system_users.id (e.g. 1); got "${explicitOperatorId}"`)
  }
  const toolName = readOption('tool-name') || 'create_crm_customer'
  const argsObject = parseArgsOption(readOption('args'))
  const argsJson = JSON.stringify(argsObject)
  const riskLevel = readOption('risk-level') || 'R2'
  const providedToken = readOption('token')
  if (providedToken !== null && !TOKEN_PATTERN.test(providedToken)) {
    fail('--token may use letters, digits and ".", "_", ":" or "-" only (at most 255 characters)')
  }
  const token = providedToken || `q18-seed-${randomUUID()}`
  // Default journal goes outside the checkout; a relative --journal is still resolved against ROOT.
  // journal 默认落在检出目录之外；相对的 --journal 仍按仓根解析。
  const journalPath = resolve(ROOT, readOption('journal') || `../_run/q18-pending-${token}.json`)

  const expiresInRaw = readOption('expires-in')
  let expiresIn = WINDOW_MS / 1000
  if (expiresInRaw !== null) {
    if (!/^\d+$/.test(expiresInRaw) || Number(expiresInRaw) > WINDOW_MS / 1000) {
      fail(`--expires-in must be an integer between 0 and ${WINDOW_MS / 1000}; got "${expiresInRaw}"`)
    }
    expiresIn = Number(expiresInRaw)
  }
  // Backdate by (window - expiresIn) so the runtime's 24h filter still keeps the row, while its
  // expiresAt (= created_at + 24h) lands only `expiresIn` seconds from now.
  // 往前挪 (窗口 - expiresIn) 秒：运行时的 24 小时过滤仍会保留这行，而 expiresAt（created_at + 24h）
  // 落在从现在起 expiresIn 秒之后。
  const backdateSeconds = WINDOW_MS / 1000 - expiresIn

  if (argsJson.length > 4000) {
    fail(`--args serializes to ${argsJson.length} characters; args_json is VARCHAR(4000)`)
  }
  if (toolName.length > 255) {
    fail('--tool-name is longer than VARCHAR(255)')
  }
  if (riskLevel.length > 255) {
    fail('--risk-level is longer than VARCHAR(255)')
  }

  const plan = [
    ['target', describeTarget()],
    ['table', 'confirmation_requests (one row)'],
    ['token', token],
    ['tool_name', toolName],
    ['args_json', argsJson],
    ['risk_level', riskLevel],
    [
      'operator_id',
      explicitOperatorId !== null ? `${explicitOperatorId} (explicit)` : `<resolved at apply: system_users.username="${username}"${tenantId !== null ? `, tenant_id=${tenantId}` : ''}>`,
    ],
    ['mode / status', "immediate / pending (mine() lists immediate rows only)"],
    [
      'created_at',
      backdateSeconds === 0 ? 'now()' : `now() - ${backdateSeconds}s (card expires ~${expiresIn}s after insertion)`,
    ],
    ['journal', `${journalPath} (written only by --apply)`],
  ]

  if (!apply) {
    console.log('Q-18 pending-card seed plan (dry-run: no database connection made):')
    for (const [key, value] of plan) console.log(`  ${key.padEnd(13)} ${value}`)
    console.log('  sql:          INSERT INTO confirmation_requests (...) VALUES ($1 … $6) RETURNING id, token')
    console.log('  rollback:     --apply records max(id) first; rollback deletes exactly id > that')
    console.log('  add --apply to write. PGPASSWORD (or --dsn) is required at that point.')
    return
  }

  const { Client } = loadPg()
  const client = new Client(connection)
  try {
    await client.connect()
  } catch (error) {
    throw new Error(`cannot connect to ${describeTarget()}: ${error.message} (nothing was written)`)
  }
  try {
    await client.query('BEGIN')

    const before = await client.query('SELECT COALESCE(MAX(id), 0) AS max_id FROM confirmation_requests')
    const maxIdBefore = Number(before.rows[0].max_id)

    const operatorId = explicitOperatorId !== null
      ? String(explicitOperatorId)
      : await resolveOperatorId(client, username, tenantId)

    const duplicate = await client.query({
      text: 'SELECT id FROM confirmation_requests WHERE token = $1',
      values: [token],
    })
    if (duplicate.rows.length !== 0) {
      throw new Error(`token "${token}" already exists (id ${duplicate.rows[0].id}); nothing was written`)
    }

    const inserted = await client.query({
      text: INSERT_SQL,
      values: [token, toolName, argsJson, operatorId, riskLevel, backdateSeconds],
    })
    const row = inserted.rows[0]

    await client.query('COMMIT')

    const journal = {
      runId: token,
      appliedAt: new Date().toISOString(),
      target: describeTarget(),
      maxIdBefore,
      inserted: {
        id: Number(row.id),
        token: row.token,
        operatorId: row.operator_id,
        createdAt: row.created_at,
      },
      expiresInSeconds: expiresIn,
      rollback: {
        sql: `DELETE FROM confirmation_requests WHERE id > ${maxIdBefore}`,
        tokenSql: `DELETE FROM confirmation_requests WHERE token = '${token}'`,
        command: `node scripts/seed-pending-confirmation.mjs --rollback-after=${maxIdBefore} --apply`,
        tokenCommand: `node scripts/seed-pending-confirmation.mjs --rollback-token=${token} --apply`,
      },
    }
    mkdirSync(dirname(journalPath), { recursive: true })
    writeFileSync(journalPath, `${JSON.stringify(journal, null, 2)}\n`, 'utf8')

    console.log('Q-18 pending-card seed applied:')
    console.log(`  inserted id:   ${row.id}`)
    console.log(`  token:         ${row.token}`)
    console.log(`  operator_id:   ${row.operator_id}`)
    console.log(`  created_at:    ${row.created_at}`)
    console.log(`  max(id) before:${maxIdBefore}`)
    console.log(`  journal:       ${journalPath}`)
    console.log(`  rollback:      ${journal.rollback.sql}`)
    console.log(`                 ${journal.rollback.command}`)
    console.log('  or exactly:    ' + journal.rollback.tokenCommand)
    console.log('  verify:        sign in as that user and open the assistant panel;')
    console.log('                 GET /ai/my/confirmations?status=pending must list this token.')
    if (expiresIn < WINDOW_MS / 1000) {
      console.log(`  note:          this card stops being decidable ~${expiresIn}s after insertion.`)
    }
  } catch (error) {
    await client.query('ROLLBACK').catch(() => {})
    throw error
  } finally {
    await client.end()
  }
}

const main = async () => {
  if (options.has('help')) {
    console.log('usage: node scripts/seed-pending-confirmation.mjs [--apply] [--operator-id <id>]')
    console.log('       [--username <name>] [--tenant-id <id>] [--tool-name <name>] [--args <json>]')
    console.log('       [--risk-level <code>] [--expires-in <secs>] [--token <token>] [--journal <path>]')
    console.log('       [--dsn <url>] [--rollback-after <maxIdBefore>] [--rollback-token <token>]')
    return
  }
  const rollbackAfterRaw = readOption('rollback-after')
  let maxIdBefore = null
  if (rollbackAfterRaw !== null) {
    if (!/^\d+$/.test(rollbackAfterRaw) || !Number.isSafeInteger(Number(rollbackAfterRaw))) {
      fail(`--rollback-after must be an integer >= 0; got "${rollbackAfterRaw}"`)
    }
    maxIdBefore = Number(rollbackAfterRaw)
  }
  const rollbackToken = readOption('rollback-token')
  if (rollbackToken !== null && !TOKEN_PATTERN.test(rollbackToken)) {
    fail('--rollback-token may use letters, digits and ".", "_", ":" or "-" only (at most 255 characters)')
  }
  if (maxIdBefore !== null || rollbackToken !== null) {
    if (maxIdBefore !== null && rollbackToken !== null) {
      console.log('note: --rollback-token takes priority over --rollback-after')
    }
    await runRollback(maxIdBefore, rollbackToken)
    return
  }
  await runSeed()
}

main().catch((error) => {
  process.stderr.write(`${error && error.message ? error.message : error}\n`)
  process.exit(1)
})
