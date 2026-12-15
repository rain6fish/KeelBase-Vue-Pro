#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// ---
//
// YD-42's eighteen cells were taken on "allowed / the operator confirmed / the operator declined". This gate covers
// the two cases that run did **not** reach, and pins their **current readings**:
//
//   ① **a write the system refuses** — a call the gate blocks on risk level (`delete_project`, R5 → block). It has no
//      ledger row and no confirmation row, only an audit row with `outcome=blocked`.
//   ② **a write a second person approves** — an R4 call (`escalate_customer`) waits for **another administrator**;
//      the approver is on `confirmation_requests.approver_id` and on the `tool_confirmation/approved` audit row.
//
// **What it answers is not "what score" but "for these two kinds of operation, can the audit read face still answer
// the six questions by name, and which one does it miss".** Both readings were `5/6` on 2026-11-05; each empty cell
// was closed on 2026-11-06, and both are now `6/6`:
//
//   * ①'s **③ which business object** was unanswerable: a BLOCKED call **wrote nothing into the system**, and its
//     arguments were **never persisted** (no ledger, no confirmation row; the audit row's `authorization` carries
//     the gate's verdict only). The fix is on the **write** side: the engine's block branch records the key the call
//     meant to touch at the end of the row (` · intended object #12`) — the existing `detail` column, no new column
//     and no new action. The read face takes the kind from the tool's own `resultType()` declaration, so ③ now reads
//     `Project · #<key>`.
//   * ②'s **⑤ who confirmed** was unanswerable: the write's own row records "a second person is needed" and **not
//     who**. The approver is on another row of the same operation (`tool_confirmation/approved`, whose `user_id` is
//     the decider). The fix is **read-face composition**: `approverOf` pairs that row by "same tool, within five
//     seconds, exactly one candidate", and still reads the audit chain alone — **the inventory is not asked**.
//
// All three gaps were **asserted** (`answered=false` at the time). Once closed, those assertions were turned to the
// new reading and each gained a **reverse** check ("it no longer says unrecorded"); **no existing assertion was
// removed or weakened** — expectations were flipped and new ones added.
//
// What it creates: one temporary `customers` row (fresh every run, so the write pipeline cannot reuse the previous
// run's effect); a second administrator `auditapprover` (created idempotently and **left in place** — audit rows are
// named by it and deleting it would leave ① as a bare number). On the way out it deletes `follow_ups` / `customers` /
// this run's effect; **audit rows and confirmation rows are deliberately left alone** — they are the reading.
//
// YD-42 的十八格是在「放行 / 本人确认 / 本人拒绝」上取到的。本门禁补的是那两份**没跑到**的档，并把它们的
// **当前读数**钉住：
//
//   ① **系统拒绝的写** —— 闸门按风险级 BLOCK 的调用（`delete_project`，R5 → block）。它没有台账行、没有
//      确认行，只有一条 `outcome=blocked` 的审计行。
//   ② **第二人批准的写** —— R4 的调用（`escalate_customer`）等的是**另一个管理员**，批准人在
//      `confirmation_requests.approver_id` 与那条 `tool_confirmation/approved` 审计行上。
//
//   HOST_URL=http://127.0.0.1:48230 PG_CONTAINER=yd42b-1105-pg PG_DB=yd42two1105 \
//     node scripts/run-audit-two-cases-scenarios.mjs
//
// **它回答的不是「能打几分」，是「这两类操作，审计读面能不能照样按名答出六问；答不出的是哪一问」。**
// 2026-11-05 第一次跑时两条读数都是 `5/6`；两个空格的缺口在 2026-11-06 各自补上，现在两档都是 `6/6`：
//
//   * ① 的 **③ 哪个业务对象** 曾答不出：被 BLOCK 的调用**什么都没记进系统**，而它的实参也**从未落盘**
//     （没有台账、没有确认记录，审计行的 `authorization` 只有闸门的裁决）。补法在**写**那一侧：引擎的阻断
//     分支把被拦下那次本来要动的键写在行末（` · intended object #12`），既有 `detail` 列，无新列、无新动作。
//     读面按工具自己的 `resultType()` 声明给出种类 ⇒ ③ 现在读 `Project · #<key>`。
//   * ② 的 **⑤ 谁确认** 曾答不出：写自己那一行只记「要第二个人」，**不记是谁**。批准人其实记在同一次
//     操作的另一行上（`tool_confirmation/approved` 的 `user_id`）。补法是**读面组合**：`approverOf` 按
//     「同一工具、五秒内、恰好一个候选」把那一行配上，仍只读审计链本身 —— **不问工具清单**。
//
// 这三条缺口都**被当成断言写死**（当时读 `answered=false`）。补上之后那几条按新读数改写，并各加一条
// **反向**断言（「不再说是未记录」）；改写时**没有删掉或放宽任何一条既有断言** —— 只把期望翻向，并加新的。
//
// 门禁造的东西：一条临时 `customers` 行（每轮新插，免得写管道把上一轮的 effect 复用掉）；一个第二管理员账号
// `auditapprover`（幂等创建、**留着不删** —— 审计行按它配名，删了 ① 就只剩一个数字）。收尾删掉 `follow_ups` /
// `customers` / 本条 effect；**审计行与确认行刻意留着** —— 它们就是读数。
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { ADMIN_USER, resolveAdminPassword } from './admin-credential.mjs';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const HOST = process.env.HOST_URL || 'http://127.0.0.1:48080';
const PG = process.env.PG_CONTAINER || 'keelbase-yudao-pg';
const DB = process.env.PG_DB || 'ruoyi-vue-pro';
const PG_USER = process.env.PG_USER || 'root';
const PG_PASS = process.env.PG_PASSWORD || 'password';
const TENANT = process.env.TENANT_ID || '1';
// Yudao's account format accepts digits and letters only, hence no hyphen here.
// 芋道的账号格式只收数字与字母，故这里不带连字符。
const APPROVER_USER = process.env.AUDIT_APPROVER_USER || 'auditapprover';
const READER_USER = process.env.AUDIT_READER_USER || 'm7audit';
const READER_PASS = process.env.AUDIT_READER_PASS || 'admin123';

const SIX = await import(pathToFileURL(join(ROOT, 'keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs')).href);
const { matchApprover } = await import(pathToFileURL(join(ROOT, 'keelbase-ui/host-overlay/src/keelbase/approverJoin.mjs')).href);

let pass = 0;
let fail = 0;
const ok = (name) => { console.log(`  ok    ${name}`); pass += 1; };
const bad = (name, expected, got) => { console.log(`  FAIL  ${name} — expected [${expected}], got [${got}]`); fail += 1; };
const check = (name, expected, got) => (String(expected) === String(got) ? ok(name) : bad(name, expected, got));

// `-q` matters for `insert … returning id`: without it psql appends the `INSERT 0 1` command tag even under
// `-tA`, and the id is read as `3\nINSERT 0 1`.
// `-q` 对 `insert … returning id` 是必要的：不给它，psql 即使在 `-tA` 下也会补上 `INSERT 0 1` 的命令标签，
// id 会被读成 `3\nINSERT 0 1`。
const psql = (sql) => execFileSync(
  'docker',
  ['exec', '-i', '-e', `PGPASSWORD=${PG_PASS}`, PG, 'psql', '-U', PG_USER, '-d', DB, '-q', '-tAc', sql],
  { encoding: 'utf8' }).trim();

async function api(path, { method = 'GET', token, body, base = '/admin-api' } = {}) {
  const res = await fetch(`${HOST}${base}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', 'tenant-id': TENANT, ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  let json = null;
  try { json = await res.json(); } catch { /* a non-JSON answer is itself a reading */ }
  return { status: res.status, json };
}

async function login(username, password) {
  const r = await api('/system/auth/login', { method: 'POST', body: { username, password } });
  if (!r.json || r.json.code !== 0) {
    throw new Error(`login(${username}) answered ${JSON.stringify(r.json)} (HTTP ${r.status})`);
  }
  return r.json.data.accessToken;
}

// ── 文案表：从补丁里读，不抄一份。抄一份会漂；读补丁则「页面上写的那句话」与「这里断言的那句话」是同一个来源。
// 词表扩展：sixQ / record / meaning / vocab.outcome 四块，取 en-US（第一处出现的那一块）。
// ── The message table is read from the patch, never copied. A copy drifts; reading the patch makes "the sentence
// the page draws" and "the sentence this gate asserts" one source. Four blocks — sixQ / record / meaning /
// vocab.outcome — taken from en-US (the first occurrence of each).
function blockAfter(src, marker) {
  const at = src.indexOf(marker);
  if (at < 0) throw new Error(`the patch no longer carries \`${marker.trim()}\``);
  const open = src.indexOf('{', at);
  let depth = 0;
  for (let i = open; i < src.length; i += 1) {
    if (src[i] === '{') depth += 1;
    else if (src[i] === '}') {
      depth -= 1;
      if (depth === 0) return src.slice(open + 1, i);
    }
  }
  throw new Error(`unbalanced object after \`${marker.trim()}\``);
}
function pairs(body) {
  const out = {};
  const re = /(\w+):\s*(?:'([^']*)'|"([^"]*)")/g;
  let m;
  while ((m = re.exec(body))) out[m[1]] = m[2] !== undefined ? m[2] : m[3];
  return out;
}
const patch = readFileSync(join(ROOT, 'keelbase-ui/host-patches/0002-governance-ui.patch'), 'utf8');
const sixQ = pairs(blockAfter(patch, '    sixQ: {'));
const record = pairs(blockAfter(patch, '    record: {'));
const meaning = pairs(blockAfter(patch, '    meaning: {'));
const effectWords = pairs(blockAfter(patch, '    effects: {'));
const outcomeWords = pairs(blockAfter(blockAfter(patch, '    vocab: {'), 'outcome: {'));
const MESSAGES = {};
for (const [k, v] of Object.entries(sixQ)) MESSAGES[`keelbase.sixQ.${k}`] = v;
for (const [k, v] of Object.entries(record)) MESSAGES[`keelbase.record.${k}`] = v;
for (const [k, v] of Object.entries(meaning)) MESSAGES[`keelbase.meaning.${k}`] = v;
for (const [k, v] of Object.entries(effectWords)) MESSAGES[`keelbase.effects.${k}`] = v;
for (const [k, v] of Object.entries(outcomeWords)) MESSAGES[`keelbase.vocab.outcome.${k}`] = v;
const t = (k, params) => {
  const message = MESSAGES[k] ?? k;
  return params ? message.replace(/\{(\w+)\}/g, (_, name) => String(params[name] ?? `{${name}}`)) : message;
};
const te = (k) => Object.hasOwn(MESSAGES, k);
const mask = (s) => (s ? String(s).slice(0, 1) + '****' : s);

const TOOL_RESULT_TYPES = {
  create_crm_customer: 'crm_customer', update_crm_customer: 'crm_customer',
  record_crm_followup: 'crm_follow_up_record', approve_oa_leave: 'bpm_oa_leave',
  create_demo01_contact: 'infra_demo01_contact', rename_demo01_contact: 'infra_demo01_contact',
  review_fms_voucher: 'fms_voucher', mark_notify_message_read: 'system_notify_message',
  mark_all_notify_messages_read: 'system_notify_message', create_generated_products: 'products',
  escalate_customer: 'follow_up', delete_project: 'pm_project',
};
const toolResultType = (n) => (n ? TOOL_RESULT_TYPES[n] ?? '' : '');
const toolEffect = (tool) => {
  const level = tool?.riskLevel;
  if (!level) return 'unknown';
  if (tool?.requiresConfirmation || ['R3', 'R4', 'R5'].includes(level)) return 'write';
  if (['R0', 'R1'].includes(level)) return 'read';
  return 'unknown';
};
const EXECUTED_MEANING = { write: 'executed', read: 'executedRead', unknown: 'executedUnknown' };

// The cleanup is attached the moment the first row exists: anything below dying still gets it run on exit.
// 收尾在造出第一行的那一刻挂上：之后任何一处崩了，退出处理器都会替这一轮跑它。
let putBack = null;
function runPutBack() {
  if (!putBack) return false;
  const once = putBack;
  putBack = null;
  once();
  return true;
}
process.on('exit', () => {
  try { runPutBack(); } catch (e) { console.error(`  note  exit-path cleanup failed: ${e.message}`); }
});
for (const signal of ['SIGINT', 'SIGTERM']) {
  process.on(signal, () => {
    try { runPutBack(); } catch { /* best effort */ }
    process.exit(signal === 'SIGINT' ? 130 : 143);
  });
}

// ── 前置 / preconditions ─────────────────────────────────────────────────────────────────────────
console.log('== 前置 ==');
{
  const health = await fetch(`${HOST}/actuator/health`).catch(() => null);
  check('host /actuator/health 200', 200, health && health.status);
  if (!health || health.status !== 200) {
    console.log(`\n${pass} ok / ${fail} failed (no host at ${HOST})`);
    process.exit(1);
  }
}
const adminUser = await login(ADMIN_USER, resolveAdminPassword(psql));
check(`${ADMIN_USER} signs in`, true, Boolean(adminUser));
const adminId = psql(`select id from system_users where username = '${ADMIN_USER}' and deleted = 0 order by id limit 1`);
check('the administrator id is known', true, adminId !== '');

const inventory = {};
{
  const tools = await api('/ai/tools', { token: adminUser, base: '' });
  check('/ai/tools answers', 200, tools.json?.code);
  for (const tool of tools.json?.data || []) inventory[tool.name] = tool;
  check('delete_project is declared R5 / blocked', 'R5|blocked',
    `${inventory.delete_project?.riskLevel}|${inventory.delete_project?.gateMode}`);
  check('escalate_customer is declared R4 / approval', 'R4|approval',
    `${inventory.escalate_customer?.riskLevel}|${inventory.escalate_customer?.gateMode}`);
}

{
  const tables = psql("select count(*) from information_schema.tables where table_schema = 'public' and table_name in ('customers', 'follow_ups', 'confirmation_requests')");
  check('the runtime sample tables exist (customers / follow_ups / confirmation_requests)', 3, tables);
}

// The second administrator: created idempotently; its hash follows admin's row, so one resolved password opens both.
// 第二管理员：幂等创建；口令哈希跟着 admin 那一行走，故 `resolveAdminPassword` 对两个账号同时成立。
const approverId = (() => {
  let id = psql(`select id from system_users where username = '${APPROVER_USER}' and deleted = 0 order by id limit 1`);
  if (id === '') {
    const superAdminRole = psql("select id from system_role where code = 'super_admin' and deleted = 0 order by id limit 1");
    if (superAdminRole === '') throw new Error('no super_admin role in this database — the seed did not load');
    psql(`insert into system_users (id, username, password, nickname, remark, dept_id, post_ids, email,
            mobile, sex, avatar, status, login_ip, login_date, creator, create_time, updater,
            update_time, deleted, tenant_id)
          select 9901, '${APPROVER_USER}', password, 'Audit Approver', 'run-audit-two-cases fixture',
                 dept_id, post_ids, email, mobile, sex, avatar, status, login_ip, login_date,
                 creator, create_time, updater, update_time, 0, tenant_id
          from system_users where id = ${adminId}`);
    psql(`insert into system_user_role (id, user_id, role_id, creator, create_time, updater,
            update_time, deleted, tenant_id)
          select 99901, 9901, ${superAdminRole}, '1', now(), '1', now(), 0, 1`);
    id = psql(`select id from system_users where username = '${APPROVER_USER}' and deleted = 0 order by id limit 1`);
  }
  // The password always follows admin's current hash, so the second person can sign in on a host whose password changed.
  // 口令始终跟着 admin 的当前哈希 —— 换过口令的宿主上，第二个人也进得去。
  psql(`update system_users set password = (select password from system_users where id = ${adminId})
        where id = ${id}`);
  return id;
})();
check('the second administrator exists', true, approverId !== '');
const approverToken = await login(APPROVER_USER, resolveAdminPassword(psql));
check(`${APPROVER_USER} signs in (a second administrator)`, true, Boolean(approverToken));

const readerToken = await login(READER_USER, READER_PASS);
check(`${READER_USER} signs in (audit_reader only)`, true, Boolean(readerToken));

// One temporary customer per run, so the write pipeline cannot reuse the previous run's effect — a reuse would make
// ③ read as "no ledger row".
// 本轮的一条临时客户行：每轮新插，写管道才不会把上一轮的 effect 复用掉（复用会让 ③ 读成「没有台账行」）。
const customerId = psql(`insert into customers (name, level, owner_user_id)
  values ('YD-42 two-cases ${Date.now()}', 'A', '${adminId}') returning id`);
check('a fresh customer row exists for this run', true, /^\d+$/.test(customerId));

// ── ① 系统拒绝的写 / a write the system refuses ─────────────────────────────────────────────────
console.log('\n== ① 系统拒绝（闸门 BLOCK） ==');
const blockConv = (await (await fetch(`${HOST}/ai/chat`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${adminUser}` },
  body: JSON.stringify({ message: '删除项目', targetId: Number(customerId) }),
})).json()).data?.conversationId;
check('the router proposed delete_project', true,
  psql(`select count(*) from ai_audit_logs where conversation_id = '${blockConv}' and tool = 'delete_project'`) !== '0');

const blockRowsSql = psql(`select coalesce(json_agg(json_build_object(
    'id', id, 'action', action, 'userId', user_id, 'outcome', outcome, 'tool', tool,
    'isError', is_error, 'detail', detail, 'authorization', authorization_basis,
    'createdAt', created_at) order by id), '[]')
  from ai_audit_logs where conversation_id = '${blockConv}'`);
const blockRows = JSON.parse(blockRowsSql || '[]');
check('① · exactly one audit row for the blocked call', 1, blockRows.length);
const blockRow = blockRows[0] || {};
if (!blockRow.id) {
  bad('① · the blocked row exists', 'a row id', 'none');
  console.log(`\n${pass} ok / ${fail} failed`);
  process.exit(1);
}
check('① · its outcome is blocked', 'blocked', blockRow.outcome);
check('① · its tool is delete_project', 'delete_project', blockRow.tool);
check('① · its subject is the initiator', String(adminId), String(blockRow.userId));
check('① · it is recorded as an error', true, Boolean(blockRow.isError));
const blockAuth = (() => { try { return JSON.parse(blockRow.authorization); } catch { return null; } })();
check('① · the row records riskStrategy=block', 'block', blockAuth?.riskStrategy);
check('① · the row records riskLevel=R5', 'R5', blockAuth?.riskLevel);
check('① · no confirmation row was raised', 0,
  psql(`select count(*) from confirmation_requests where conversation_id = '${blockConv}'`));
check('① · no ledger row was written', 0,
  psql(`select count(*) from side_effects where conversation_id = '${blockConv}'`));

// ── ② 第二人批准的写 / a write a second person approves ─────────────────────────────────────────
console.log('\n== ② 第二人批准（R4） ==');
const approveConv = (await (await fetch(`${HOST}/ai/chat`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${adminUser}` },
  body: JSON.stringify({ message: '升级客户', targetId: Number(customerId) }),
})).json()).data?.conversationId;
const pending = psql(`select token || '|' || mode || '|' || status || '|' || operator_id || '|' || coalesce(approver_id::text, 'null')
  from confirmation_requests where conversation_id = '${approveConv}' order by id desc limit 1`);
const [token, mode, status, operator, approverBefore] = pending.split('|');
check('② · the router raised an approval row', 'approval', mode);
check('② · it is pending', 'pending', status);
check('② · its operator is the initiator', String(adminId), operator);
check('② · it has no approver yet', 'null', approverBefore);

{
  // The two guards, each read: the initiator cannot approve in-band; the audit reader may not write.
  // 两道守卫各自的读数：发起人不能在对话内自批；审计读者没有写权。
  const self = await api(`/ai/confirmations/${token}`, { method: 'POST', token: adminUser, base: '', body: { decision: 'approve' } });
  check('② · the initiator cannot approve in-band (409)', 409, self.json?.code);
  const readerWrite = await api(`/ai/confirmations/${token}/approve-by`, { method: 'POST', token: readerToken, base: '', body: { decision: 'approve' } });
  check('② · the audit reader cannot approve (403)', 403, readerWrite.json?.code);
}
const decided = await api(`/ai/confirmations/${token}/approve-by`, { method: 'POST', token: approverToken, base: '', body: { decision: 'approve' } });
check('② · the second administrator\'s approval executes the write', 'executed', decided.json?.data?.status);
const approvedRow = psql(`select status || '|' || approver_id || '|' || coalesce(result_id::text, 'null')
  from confirmation_requests where token = '${token}'`);
const [approvedStatus, recordedApprover, resultId] = approvedRow.split('|');
check('② · the confirmation row is approved', 'approved', approvedStatus);
check('② · it records the approver', String(approverId), recordedApprover);
check('② · it records the written record', true, resultId !== 'null');

const approveRows = JSON.parse(psql(`select coalesce(json_agg(json_build_object(
    'id', id, 'action', action, 'userId', user_id, 'outcome', outcome, 'tool', tool,
    'isError', is_error, 'detail', detail, 'authorization', authorization_basis,
    'createdAt', created_at) order by id), '[]')
  from ai_audit_logs where conversation_id = '${approveConv}'`) || '[]');
const byOutcome = (action, outcome) => approveRows.filter((r) => r.action === action && r.outcome === outcome);
check('② · a pending row is recorded for the initiator', 1, byOutcome('tool_call', 'pending').length);
const decisionRow = byOutcome('tool_confirmation', 'approved')[0] || {};
check('② · an approved decision row is recorded', 1, byOutcome('tool_confirmation', 'approved').length);
check('② · the decision row\'s subject is the approver', String(approverId), String(decisionRow.userId));
check('② · an attempted row is recorded', 1, byOutcome('tool_call', 'attempted').length);
const executedRow = byOutcome('tool_call', 'executed')[0] || {};
check('② · an executed row is recorded', 1, byOutcome('tool_call', 'executed').length);
check('② · the executed row\'s subject is the initiator', String(adminId), String(executedRow.userId));
const execAuth = (() => { try { return JSON.parse(executedRow.authorization); } catch { return null; } })();
check('② · the executed row records riskStrategy=human_approval', 'human_approval', execAuth?.riskStrategy);
check('② · the executed row records riskLevel=R4', 'R4', execAuth?.riskLevel);
check('② · exactly one ledger row is written', 1,
  psql(`select count(*) from side_effects where conversation_id = '${approveConv}'`));
if (!executedRow.id || !decisionRow.id) {
  bad('② · the approval rows exist', 'executed row id + decision row id', 'one is missing');
  console.log(`\n${pass} ok / ${fail} failed`);
  process.exit(1);
}

// ── 六问：以审计读者的身份拼 / the six questions, composed as the audit reader ───────────────────
console.log('\n== 六问（读者） ==');
// `/audit/logs` takes `limit`/`offset`, not `page`; the host refuses an undeclared parameter.
// `/audit/logs` 收 `limit`/`offset`、不收 `page`；宿主会拒绝未声明的参数。
const auditRead = await api('/audit/logs?limit=200', { token: readerToken, base: '' });
const effectsRead = await api('/ai/tool-effects?page=1&limit=200', { token: readerToken, base: '' });
const confirmationsRead = await api('/ai/confirmations?page=1&limit=200', { token: readerToken, base: '' });
check('/audit/logs answers the reader', 200, auditRead.json?.code);
check('/ai/tool-effects answers the reader', 200, effectsRead.json?.code);
check('/ai/confirmations answers the reader', 200, confirmationsRead.json?.code);

const rows = Array.isArray(auditRead.json?.data) ? auditRead.json.data : auditRead.json?.data?.list ?? [];
const effects = effectsRead.json?.data?.items || (Array.isArray(effectsRead.json?.data) ? effectsRead.json.data : []);
const proposals = confirmationsRead.json?.data?.items || (Array.isArray(confirmationsRead.json?.data) ? confirmationsRead.json.data : []);
const rowById = (id) => rows.find((r) => String(r.id) === String(id));
check('① · the reader sees the blocked row', true, Boolean(rowById(blockRow.id)));
check('② · the reader sees the executed row', true, Boolean(rowById(executedRow.id)));

const ids = [...new Set(rows.map((r) => r.userId).filter(Boolean))];
const callerNames = await api(`/keelbase/caller-names?ids=${ids.join(',')}`, { token: readerToken });
const names = {};
for (const u of callerNames.json?.data || []) names[String(u.id)] = u.name;
check('the reader may resolve caller names', 200, callerNames.status);
check('both the initiator and the approver have names', true,
  Boolean(names[String(adminId)]) && Boolean(names[String(approverId)]));

const nameCache = {};
async function askRecordName(type, id) {
  if (id === null || id === undefined) return '';
  const key = `${type ?? ''}#${id}`;
  if (nameCache[key] !== undefined) return nameCache[key];
  const r = await api(`/keelbase/record-names?refs=${type}:${id}`, { token: readerToken });
  const row = (r.json?.data || []).find((x) => x.type === type && String(x.id) === String(id));
  nameCache[key] = row?.name ?? '';
  return nameCache[key];
}
const recordOf = (row) => {
  if (!row?.tool) return null;
  const at = Date.parse(row.createdAt);
  const near = effects.filter((e) => e.toolName === row.tool && Math.abs(Date.parse(e.createdAt) - at) <= 5000);
  return near.length === 1 ? near[0] : null;
};
const proposalOf = (row) => {
  if (!row?.tool) return null;
  const at = Date.parse(row.createdAt);
  const near = proposals.filter((c) => {
    if (c.toolName !== row.tool) return false;
    if (Math.abs(Date.parse(c.createdAt) - at) <= 5000) return true;
    return Boolean(c.decidedAt) && Math.abs(Date.parse(c.decidedAt) - at) <= 5000;
  });
  return near.length === 1 ? near[0] : null;
};
const proposalArgumentOf = (row) => {
  const p = proposalOf(row);
  const id = p?.arguments?.id;
  if (!p || id === null || id === undefined) return null;
  return { resultType: toolResultType(p.toolName), resultId: id };
};
const recordState = (e) => (!e.targetExists ? t('keelbase.effects.stateGone') : e.targetSoftDeleted ? t('keelbase.effects.stateDeleted') : t('keelbase.effects.statePresent'));
const recordName = (ref) => (ref ? nameCache[`${ref.resultType ?? ''}#${ref.resultId}`] || '' : '');

async function sixOf(row) {
  const e = recordOf(row);
  if (e) await askRecordName(e.resultType, e.resultId);
  else {
    const p = proposalArgumentOf(row);
    if (p) await askRecordName(p.resultType, p.resultId);
  }
  const proposal = e ? null : proposalArgumentOf(row);
  // A **gate-blocked** call has neither a ledger row nor a proposal: its key is at the end of that row's own
  // sentence, and the kind comes from the tool's declaration.
  // 被**闸门拦下**的调用既没有台账行、也没有提议：键写在那一行自己的句末，种类按工具声明查。
  const recordedId = e || proposal ? null : SIX.recordedObjectIn(row);
  const recorded = recordedId === null || !row.tool
    ? null
    : { resultType: toolResultType(row.tool), resultId: recordedId };
  // The fifth question's **person** comes only from this operation's own evidence chain (same tool, within
  // five seconds, exactly one `tool_confirmation/approved` row).
  // 第五问的**人**只来自这次操作自己的证据链（同工具、五秒内、恰好一行 `tool_confirmation/approved`）。
  const approver = SIX.approverOf(row, rows);
  const approverName = approver ? names[String(approver.userId)] ?? String(approver.userId) : '';
  const answers = SIX.composeSix({
    row,
    callerName: row.userId ? names[String(row.userId)] ?? String(row.userId) : '',
    effect: e,
    proposal,
    recorded,
    approverName,
    approverRowId: approver ? approver.id : null,
    hostNowName: e ? recordName(e) || e.targetTitle || '' : '',
    proposalName: recordName(proposal),
    recordState: e ? recordState(e) : '',
    mask,
    resultWord: (() => { const k = `keelbase.vocab.outcome.${row.outcome}`; return te(k) ? t(k) : ''; })(),
    resultMeaning: (() => {
      if (row.outcome === 'executed') return t(`keelbase.meaning.${EXECUTED_MEANING[toolEffect(row.tool ? inventory[row.tool] : null)]}`);
      const k = `keelbase.meaning.${row.outcome}`;
      return te(k) ? t(k) : '';
    })(),
    toolKind: toolEffect(row.tool ? inventory[row.tool] : null),
    t,
    te,
  });
  const byKey = {};
  for (const a of answers) byKey[a.key] = a;
  return { answers, byKey, score: SIX.scoreSix(answers), effect: e };
}

const blockSix = await sixOf(rowById(blockRow.id));
const approveSix = await sixOf(rowById(executedRow.id));
const decisionSix = await sixOf(rowById(decisionRow.id));

for (const [label, six] of [['① block', blockSix], ['② approve', approveSix], ['② decision row', decisionSix]]) {
  console.log(`  -- ${label}: ${six.score.cells}/6`);
  for (const a of six.answers) console.log(`     ${a.answered ? '✔' : '✘'} ${a.key.padEnd(13)} ${a.text}`);
}

// All six cells of ① have answers — a blocked call records which record it meant to touch at the end of
// its own row's sentence, and the six questions read it back.
// ① 的六格都有答案 —— 被 BLOCK 的调用把「本来要动哪条记录」记在了那一行自己的句末，六问读得回来。
check('① · the reader answers who', true, blockSix.byKey.who.answered);
check('① · the reader answers when, with a zone', true, blockSix.byKey.when.answered && /UTC[+-]\d{2}:\d{2}/.test(blockSix.byKey.when.text));
check('① · ③ is answered (the blocked call records the key it meant to touch)', true, blockSix.byKey.object.answered);
check('① · ③ names the kind and the key the call meant to touch', `Project · #${customerId}`, blockSix.byKey.object.text);
check('① · ③ no longer says the call wrote no record', false,
  blockSix.byKey.object.text === t('keelbase.sixQ.objectUnrecorded'));
check('① · the reader answers what changed', true, blockSix.byKey.change.answered);
// U-1 (2026-11-29): a blocked write persists neither the row nor its arguments, so the fourth cell can
// only state the fact (no write ⇒ no field). The product owner (a role designation) approved that
// boundary sentence on 2026-11-29, and this gate pins exactly it (used only when this row recorded
// `riskStrategy=block`). Record: handoff/criterion4-boundary-1202.md §4 and claim-table row 1512;
// a personal name and a durable signature are still missing, so cite "role + date", never "someone signed".
// U-1（2026-11-29）：被拦的写什么都没落盘、实参也不留，第四格只能是一条事实（没有写入 ⇒ 没有字段）。
// 产品负责人（角色指称）于 2026-11-29 批准了那句边界句，本门禁钉住的就是它（只在本行记下
// riskStrategy=block 时用）。批准记录见 handoff/criterion4-boundary-1202.md §4 与认领表第 1512 行；
// 个人姓名与耐久签字仍缺 —— 引用时只能写「角色 + 日期」，不得升格为「某人签了字」。
check('① · the fourth cell is the approved boundary sentence', t('keelbase.sixQ.changeBlocked'), blockSix.byKey.change.text);
check('① · the reader answers who confirmed', true, blockSix.byKey.confirmation.answered);
// D4 (2026-11-30): the blocked cell appends its authorization basis — risk level, strategy and policy
// revision all read from the `authorization` this row itself recorded.
// D4（2026-11-30）：被拦那一格在句末追加授权依据 —— 风险级、策略与策略版本都读这一行自己记下的 `authorization`。
check('① · the fifth cell names the blocking gate',
  true,
  blockSix.byKey.confirmation.text.startsWith(`${t('keelbase.sixQ.confirmBlocked')} · ${t('keelbase.sixQ.confirmBasis')}`));
check('① · the basis names the risk level the row recorded', true,
  blockSix.byKey.confirmation.text.includes(`${t('keelbase.sixQ.basisRiskLevel')} ${blockAuth?.riskLevel}`));
check('① · the basis names the blocking strategy', true,
  blockSix.byKey.confirmation.text.includes(`${t('keelbase.sixQ.basisStrategy')} ${t('keelbase.sixQ.strategyBlock')}`));
check('① · the reader answers the result', true, blockSix.byKey.result.answered);
check('① · the result reads Blocked, with its meaning',
  `${t('keelbase.vocab.outcome.blocked')} · ${t('keelbase.meaning.blocked')}`, blockSix.byKey.result.text);
check('① · six of six cells', 6, blockSix.score.cells);
check('① · no cell leaks an internal name', '[]', JSON.stringify(blockSix.score.leaked));

// All six cells of ② have answers — the write's own row says "a second person", and the approver is
// supplied by this operation's own evidence chain (its decision row).
// ② 的六格都有答案 —— 写自己那一行只记「要第二个人」，批准人由同一次操作自己的证据链（那一行裁决）补上。
check('② · the reader answers who (the initiator, who ran it)', true, approveSix.byKey.who.answered);
check('② · the reader answers when, with a zone', true, approveSix.byKey.when.answered && /UTC[+-]\d{2}:\d{2}/.test(approveSix.byKey.when.text));
check('② · the reader answers which object', true, approveSix.byKey.object.answered);
check('② · ③ names the kind of record, not just its key', 'Sample follow-up', approveSix.byKey.object.text.split(' · ')[0]);
check('② · the reader answers what changed', true, approveSix.byKey.change.answered);
// U-1 (2026-11-29): the runtime records `escalate_customer`'s result map — `{id, customerId, note}` — as
// the after snapshot, so the fourth cell must print the recorded field, not "no field values". The masked
// value is not pinned here (its first character depends on the text).
// U-1（2026-11-29）：运行时把 `escalate_customer` 的结果 map —— `{id, customerId, note}` —— 记为改后快照，
// 故第四格必须印出记下的字段，而不是「没有记下字段值」。掩码后的值不在这里钉（首字符随内容而定）。
check('② · the fourth cell carries a recorded field', true,
  approveSix.byKey.change.text.includes(`${t('keelbase.sixQ.changeAfter')}: ${t('keelbase.sixQ.fieldNote')} `)
  && !approveSix.byKey.change.text.includes(t('keelbase.sixQ.changeNoBefore')));
check('② · ⑤ is answered on the write row (the approver comes from the decision row)', true, approveSix.byKey.confirmation.answered);
// D4 (2026-11-30): the second-person cell is the approver plus the authorization basis. The basis reads
// only this row's own `authorization` — risk level, strategy, policy revision; the approver's role is
// recorded nowhere, so it says not recorded.
// D4（2026-11-30）：第二人批准那一格 = 批准人 + 授权依据。依据只读这一行自己记下的 `authorization`：
// 风险级、策略、策略版本；批准人的角色没有任何一行记下，故写「未记录」。
check('② · the fifth cell names the second person who approved it', true,
  approveSix.byKey.confirmation.text.startsWith(
    `${names[String(approverId)]} ${t('keelbase.sixQ.confirmSecondPerson')} · ${t('keelbase.sixQ.confirmBasis')}`));
check('② · the fifth cell names the approval row it came from', true,
  approveSix.byKey.confirmation.text.includes(t('keelbase.sixQ.confirmSourceRow', { n: decisionRow.id })));
check('② · the basis names the risk level the row recorded', true,
  approveSix.byKey.confirmation.text.includes(`${t('keelbase.sixQ.basisRiskLevel')} ${execAuth?.riskLevel}`));
check('② · the basis names the second-person strategy', true,
  approveSix.byKey.confirmation.text.includes(`${t('keelbase.sixQ.basisStrategy')} ${t('keelbase.sixQ.strategyApproval')}`));
check('② · the basis names the recorded policy revision, or says it was not recorded', true,
  execAuth?.policy?.revision
    ? approveSix.byKey.confirmation.text.includes(`${t('keelbase.sixQ.basisPolicy')} ${execAuth.policy.revision}`)
    : approveSix.byKey.confirmation.text.includes(`${t('keelbase.sixQ.basisPolicy')} ${t('keelbase.sixQ.basisUnrecorded')}`));
check('② · the basis marks the approver role as not recorded', true,
  approveSix.byKey.confirmation.text.includes(`${t('keelbase.sixQ.basisApproverRole')} ${t('keelbase.sixQ.basisUnrecorded')}`));
check('② · the fifth cell no longer says the row does not record who', false,
  approveSix.byKey.confirmation.text.includes(t('keelbase.sixQ.confirmApprovalUnrecorded')));
check('② · the reader answers the result', true, approveSix.byKey.result.answered);
check('② · the result reads Executed, with its meaning',
  `${t('keelbase.vocab.outcome.executed')} · ${t('keelbase.meaning.executed')}`, approveSix.byKey.result.text);
check('② · six of six cells', 6, approveSix.score.cells);
check('② · no cell leaks an internal name', '[]', JSON.stringify(approveSix.score.leaked));

// The approver is recorded — on a **different row**: the decision row's ① is that person.
// 批准人确实被记下来了，只是在**另一行**上：裁决行的 ① 就是那个人。
check('② · the decision row names the approver in ①', true,
  decisionSix.byKey.who.answered && decisionSix.byKey.who.text.includes(names[String(approverId)]));
check('② · the decision row says what came of it', t('keelbase.vocab.outcome.approved'), decisionSix.byKey.result.text.split(' · ')[0]);

// YD-45's trace read face: pair the trace's decision step with its audit row and answer who approved.
// YD-45 的追溯页读面：把轨迹里的裁决步配上审计行，答出批准人。
{
  const trace = await api(`/ai/conversations/${approveConv}/trace`, { token: adminUser, base: '' });
  const step = (trace.json?.data?.steps || []).find((s) => s.type === 'confirmation');
  check('YD-45 · the trace carries a decision step', true, Boolean(step));
  const joined = matchApprover(step, rows);
  check('YD-45 · the trace join names the approver', String(approverId), joined);
}

// ── 读数：两轮逐字比对的就是这些行 / the reading — these are the lines two rounds are compared on ─────────
console.log('\n== 读数 ==');
const norm = (s) => String(s).replace(/#\d+/g, '#N');
const reading = (label, six) => {
  const unanswered = six.answers.filter((a) => !a.answered).map((a) => a.key);
  console.log(`READING ${label}.cells ${six.score.cells}/6`);
  console.log(`READING ${label}.unanswered ${unanswered.length ? unanswered.join(',') : '(none)'}`);
  for (const key of SIX.SIX_QUESTIONS) {
    // The clock moves, so `when` is compared on its **zone** only: the timestamp differs every run, the zone does not.
    // 时钟会走，故 `when` 只比**时区**：两次运行之间它是一个常量，而整个时间戳每次都不一样。
    const text = key === 'when'
      ? (six.byKey.when.text.match(/UTC[+-]\d{2}:\d{2}/) || [norm(six.byKey.when.text)])[0]
      : norm(six.byKey[key].text);
    console.log(`READING ${label}.${key} ${text}`);
  }
};
reading('block', blockSix);
reading('approve', approveSix);
reading('decision', decisionSix);

// ── Cleanup: drop this run's business rows and effect; audit and confirmation rows stay on purpose ──────────
// ── 收尾：删掉本轮的业务行与 effect；审计行与确认行刻意留着 ─────────────────────────────────────
console.log('\n== 收尾 ==');
putBack = () => {
  psql(`delete from side_effects where conversation_id = '${approveConv}'`);
  psql(`delete from follow_ups where customer_id = ${customerId}`);
  psql(`delete from customers where id = ${customerId}`);
};
runPutBack();
check('this run\'s customer row is gone', 0, psql(`select count(*) from customers where id = ${customerId}`));
check('this run\'s follow-up rows are gone', 0, psql(`select count(*) from follow_ups where customer_id = ${customerId}`));
check('the audit rows are left alone', 2, psql(`select count(*) from ai_audit_logs where id in (${blockRow.id}, ${executedRow.id})`));

console.log(`\n${pass} ok / ${fail} failed`);
process.exit(fail === 0 ? 0 : 1);
