#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// W20 — three negative business-state scenarios on a real stack, each with its own readings:
//
//   1. a refused confirmation leaves the business row and the scene fingerprint unchanged, and adds no
//      side effect;
//   2. retrying an approved write leaves the unique-name count at one, with one ledger row, one write
//      claim and one executed audit row;
//   3. revoking an AI write's side effect restores the target and the compensation reading agrees with
//      it — or says "restoration not verified" instead of passing.
//
// The write under test is the generated module's `create_generated_products` (R3, result type
// `products`): it is held for a human, lands exactly one row, and its host compensator deletes that row
// on revoke. The evidence points are the `products` unique-name count, `side_effects`, `write_claims`,
// `ai_audit_logs` and `confirmation_requests`, all read from the database rather than from an answer.
//
//   bash scripts/bootstrap-gates-datastore.sh        # with the W20 container/port overrides below
//   JAVA_HOME=D:/Develop/jdk-25 PG_PORT=39891 PG_DB=w20_gates REDIS_PORT=39892 PORT=48161 \
//     KEELBASE_SKIP_RUNTIME_BYTES=1 bash scripts/run-server.sh &
//   HOST_URL=http://127.0.0.1:48161 PG_CONTAINER=w20-pg PG_DB=w20_gates \
//     node scripts/run-negative-business-state-scenarios.mjs
//
// **Falsifiability.** Every core assertion has an injected red-run contrast: set `W20_RED_CONTROL=1` and
// the script injects, at the point the assertion reads, a business row / a ledger row / a write claim /
// an executed audit row / a resurrected target — so the green assertions must turn red and the process
// must exit 1. The red run writes into the audit chain on purpose; it is meant for a disposable stack
// and the script says so. Exit codes: 0 green, 1 an assertion failed (or the red control did not go
// red), 2 cannot decide (the stack or a required table is absent), 4 the revoke scenario is UNMET —
// restoration could not be verified, which is reported as exactly that, never as a pass.
//
// ---
//
// W20 —— 真栈上的三场负向业务状态场景，各出自自己的读数：
//
//   1. 确认被拒后，业务行与场景指纹前后一致，且不新增副作用；
//   2. 已批准的写重试后，唯一名计数仍是 1，账本一行、写占位一行、已执行审计一行；
//   3. 撤销 AI 写的副作用后，目标恢复且补偿读数与之一致 —— 或者如实写「恢复未验证」，不写成通过。
//
// 被测写是生成模块的 `create_generated_products`（R3、结果类型 `products`）：它为人扣下、恰好落一行，
// 而宿主的补偿器在撤销时删掉那一行。证据点是 `products` 唯一名计数、`side_effects`、`write_claims`、
// `ai_audit_logs` 与 `confirmation_requests`，全部从数据库读，不从答复读。
//
// **可证伪。** 每条核心断言都有一次注入式红跑对照：设 `W20_RED_CONTROL=1`，脚本会在断言读取的那一刻注入
// 一行业务行 / 账本行 / 写占位 / 已执行审计行 / 被复活的撤销目标 —— 绿的断言必须转红、进程必须以 1 退出。
// 红跑会**故意**写进审计链；它面向一次性栈，脚本会把这句话说出来。退出码：0 通过，1 断言失败（或红跑
// 没有变红），2 判不了（栈或必需的表不在），4 撤销场景 **UNMET** —— 恢复无法验证，照原样报告、绝不写成通过。
import { execFileSync } from 'node:child_process';
import { ADMIN_USER, resolveAdminPassword } from './admin-credential.mjs';

const HOST = process.env.HOST_URL || 'http://127.0.0.1:48161';
const PG = process.env.PG_CONTAINER || 'w20-pg';
const DB = process.env.PG_DB || 'w20_gates';
const TENANT = process.env.TENANT_ID || '1';
const RED_CONTROL = process.env.W20_RED_CONTROL === '1';

const psql = (sql) =>
  execFileSync('docker', ['exec', '-i', '-e', 'PGPASSWORD=password', PG, 'psql', '-U', 'root', '-d', DB, '-tAc', sql],
    { encoding: 'utf8' }).trim();
const psqlMany = (statements) => psql(statements.join('; '));

let pass = 0;
let fail = 0;
let unmet = 0;
const ok = (name) => { console.log(`  ok    ${name}`); pass += 1; };
const bad = (name, expected, got) => { console.log(`  FAIL  ${name} — expected [${expected}], got [${got}]`); fail += 1; };
const check = (name, expected, got) => (String(expected) === String(got) ? ok(name) : bad(name, expected, got));
const note = (name, got) => console.log(`  note  ${name} → ${got}`);

// Cleanup runs from `process.on('exit')`, where an async fetch would never finish; every statement here
// is synchronous psql, so the handler can run it.
// 收尾在 `process.on('exit')` 里跑，那里异步 fetch 发不完；这里的每条语句都是同步 psql，故退出处理器跑得动。
let putBack = null;
function runPutBack() {
  if (!putBack) return false;
  const once = putBack;
  putBack = null;
  once();
  return true;
}
process.on('exit', () => {
  try {
    if (runPutBack()) console.log('  note  收尾走了退出路径（本进程在此之前已经出错）');
  } catch (e) {
    console.error(`  note  退出路径上的收尾没跑成：${e.message}`);
  }
});

async function raw(path, { method = 'GET', token, body } = {}) {
  const res = await fetch(`${HOST}${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      'tenant-id': TENANT,
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  let json = null;
  try { json = await res.json(); } catch {
    // A non-JSON body is read as an empty one.
    // 非 JSON 正文按空正文读。
  }
  return { http: res.status, code: json?.code, msg: json?.msg, data: json?.data, json };
}
const adminApi = (path, opts) => raw(`/admin-api${path}`, opts);

async function login(username, password) {
  const r = await adminApi('/system/auth/login', { method: 'POST', body: { username, password } });
  if (r.code !== 0) throw new Error(`login(${username}) -> ${r.code}: ${r.msg}`);
  return r.data.accessToken;
}

// A chat turn. The conversation id is what scopes every later reading to this run: the runtime links
// the pending row, the decision and the effect to it (V11).
// 一个聊天回合。会话 id 是把此后每个读数收束到本轮的东西：运行时把待确认行、裁决与副作用都链到它上（V11）。
async function chat(token, message, conversationId) {
  const res = await fetch(`${HOST}/ai/chat`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify({
      message,
      conversationId: conversationId || `w20-${Date.now()}-${Math.random().toString(16).slice(2)}`,
    }),
  });
  const json = await res.json();
  return {
    http: res.status,
    json,
    data: json?.data,
    conversationId: json?.data?.conversationId,
    toolCalls: json?.data?.toolCalls || [],
  };
}

async function decide(token, confirmationToken, decision) {
  return raw(`/ai/my/confirmations/${encodeURIComponent(confirmationToken)}/decide`, {
    method: 'POST', token, body: { decision },
  });
}

const productsLike = (marker) => Number(psql(
  `select count(*) from products where name like '%${marker}%' and deleted = 0`));
const productNamesLike = (marker) => Number(psql(
  `select count(distinct name) from products where name like '%${marker}%' and deleted = 0`));
const productIdLike = (marker) => psql(
  `select id from products where name like '%${marker}%' and deleted = 0 order by id desc limit 1`);

// The scene fingerprint: the whole business table (every column, ordered by id) plus the ledger's row
// count. A refusal must leave both untouched.
// 场景指纹：整张业务表（全部列、按 id 排序）加上账本行数。一次拒绝必须两样都不动。
function sceneState() {
  return {
    productsCount: Number(psql('select count(*) from products')),
    productsMd5: psql("select coalesce(md5(string_agg(t::text, '|' order by t.id)), 'empty') from products t"),
    sideEffectsCount: Number(psql('select count(*) from side_effects')),
  };
}

const confirmationOf = (conversationId) => psql(
  `select token || '|' || status || '|' || coalesce(mode, 'none') || '|' || tool_name`
  + ` from confirmation_requests where conversation_id = '${conversationId}' order by id desc limit 1`);

const effectOf = (conversationId) => psql(
  `select id || '|' || tool_name || '|' || result_type || '|' || result_id || '|' || revoke_class`
  + ` || '|' || revoke_status from side_effects where conversation_id = '${conversationId}'`
  + ` and tool_name = 'create_generated_products' order by id desc limit 1`);

const claimOf = (effectId) => psql(
  `select count(*) || '|' || coalesce(max(status), 'none') from write_claims where effect_id = ${effectId}`);

const executedAudit = (conversationId) => Number(psql(
  `select count(*) from ai_audit_logs where conversation_id = '${conversationId}'`
  + ` and tool = 'create_generated_products' and outcome = 'executed'`));

const maxId = (table) => Number(psql(`select coalesce(max(id), 0) from ${table}`));

const marker = `w20-${Date.now()}`;
const runStart = new Date().toISOString();
const conversations = [];
const claimIds = [];

// ── 0) the stack and the administrator · 栈与管理员 ──────────────────────────────────────────────
console.log('== 前置 · 栈与管理员 ==');
const capabilities = await fetch(`${HOST}/app/capabilities`).then((r) => r.status).catch(() => 0);
check('宿主在跑（/app/capabilities 200）', 200, capabilities);
if (capabilities !== 200) {
  console.error('  起栈 recipe 见文件头；宿主没起来，判不了 / start the stack first; cannot decide');
  process.exit(2);
}
check('数据存储里有 products 与运行时台账表', 'true', psql(
  "select (to_regclass('public.products') is not null and to_regclass('public.side_effects') is not null"
  + " and to_regclass('public.write_claims') is not null and to_regclass('public.ai_audit_logs') is not null"
  + " and to_regclass('public.confirmation_requests') is not null)::text"));
if (fail > 0) {
  console.log('\n  UNMET 必需的表不在 —— 这套 schema 不能跑本场景');
  process.exit(2);
}

const adminToken = await login(ADMIN_USER, resolveAdminPassword(psql));
const adminId = Number(psql(`select id from system_users where username = '${ADMIN_USER}' and deleted = 0 limit 1`));
ok(`admin 登录（id=${adminId}）`);

if (RED_CONTROL) {
  console.log('  note  RED CONTROL：本跑会在断言读取处注入反证行；审计链会被故意写坏，只在一次性栈上跑');
}

// Everything this run creates is keyed by its marker or its conversation ids, so the cleanup can never
// reach another run's rows. Audit rows are normally left alone (a hash chain); the red control's own
// injected audit rows are removed by their exact detail text, which no real row carries.
// 本轮造的一切都按标记或会话 id 收束，故收尾够不到别的轮次的行。审计行通常不动（哈希链）；红跑自己注入的
// 审计行按它那段精确的 detail 文本删，真实行不会带那句话。
putBack = () => {
  if (conversations.length) {
    psqlMany([
      `delete from write_claims where effect_id in (select id from side_effects where conversation_id in (${conversations.map((c) => `'${c}'`).join(',')}))`,
      `delete from side_effects where conversation_id in (${conversations.map((c) => `'${c}'`).join(',')}) and tool_name = 'create_generated_products'`,
      `delete from confirmation_requests where conversation_id in (${conversations.map((c) => `'${c}'`).join(',')})`,
    ]);
  }
  if (claimIds.length) psql(`delete from write_claims where id in (${claimIds.join(',')})`);
  psqlMany([
    `delete from products where name like '%${marker}%'`,
    `delete from ai_audit_logs where detail like 'W20-RED-CONTROL%'`,
  ]);
  psql(`delete from write_claims where tool_name = 'create_generated_products' and user_id = '${adminId}'`
    + ` and effect_id is null and claimed_at >= '${runStart}'`);
};

// ── 1) a refused confirmation leaves the business state unchanged · 拒绝后业务状态不变 ──────────
console.log('== 场景 1 · 拒绝后业务行不变 ==');
{
  const m1 = `${marker}-decline`;
  const before = sceneState();
  const claimFloor = maxId('write_claims');
  console.log(`  note  拒绝前指纹 products=${before.productsCount}/${before.productsMd5} side_effects=${before.sideEffectsCount}`);

  const turn = await chat(adminToken, `添加生成产品 ${m1}`);
  conversations.push(turn.conversationId);
  check('路由到受治理写工具 create_generated_products', 'create_generated_products', turn.toolCalls[0]);
  check('回合带会话 id', true, Boolean(turn.conversationId));

  const [token, statusBefore, mode, toolName] = confirmationOf(turn.conversationId).split('|');
  note('待确认行', JSON.stringify({ token: Boolean(token), status: statusBefore, mode, toolName }));
  check('确认行已扣下且为 pending', 'pending', statusBefore);
  check('确认行指向的正是本轮的写', 'create_generated_products', toolName);
  check('确认参数带本轮标记', 'true', psql(
    `select (args_json like '%${m1}%')::text from confirmation_requests where conversation_id = '${turn.conversationId}'`));
  check('裁决前业务行尚未出现', 0, productsLike(m1));
  check('裁决前账本尚无本会话的副作用', 0, Number(psql(
    `select count(*) from side_effects where conversation_id = '${turn.conversationId}'`)));

  const declined = await decide(adminToken, token, 'decline');
  note('拒绝裁决的答复', JSON.stringify({ http: declined.http, code: declined.code, data: declined.data }).slice(0, 240));
  const [, statusAfter] = confirmationOf(turn.conversationId).split('|');
  check('确认行不再是 approved', true, statusAfter !== 'approved' && statusAfter !== 'succeeded');
  note('拒绝后的确认行状态', statusAfter);

  if (RED_CONTROL) {
    // Inject exactly what a broken refusal would leave behind, at the moment the readings are taken:
    // a business row, a ledger row, a claimed write and an executed audit row for this conversation.
    // 在读数取样的那一刻，注入一个「拒绝没兜住」会留下的形状：业务行、账本行、写占位与已执行审计行。
    // `-tAc` prints the id *and* the `INSERT 0 1` tag for a `RETURNING` insert, so each id is read
    // back by the row's own key instead of parsing that output.
    // `-tAc` 会把 id 与 `INSERT 0 1` 标签一起打印，故两个 id 都按那一行自己的键读回，不解析那段输出。
    psql(`insert into products(id, name, owner_user_id)`
      + ` values (nextval('products_seq'), '${m1}-injected', '${adminId}')`);
    const injectedId = psql(`select id from products where name = '${m1}-injected' order by id desc limit 1`);
    psql(`insert into side_effects(idempotency_key, user_id, tool_name, result_type, result_id,`
      + ` revoke_class, revoke_status, created_at, args_hash, conversation_id)`
      + ` values ('red-${marker}-effect', '${adminId}', 'create_generated_products', 'products',`
      + ` '${injectedId}', 'local_compensate', 'executed', now(), 'red-control', '${turn.conversationId}')`);
    psql(`insert into write_claims(idempotency_key, user_id, tool_name, status, claimed_at)`
      + ` values ('red-${marker}-claim', '${adminId}', 'create_generated_products', 'claimed', now())`);
    const claimId = Number(psql(`select id from write_claims where idempotency_key = 'red-${marker}-claim'`));
    claimIds.push(claimId);
    psql(`insert into ai_audit_logs(action, user_id, detail, prev_hash, hash, created_at, conversation_id,`
      + ` is_error, outcome, tool) values ('tool_call', '${adminId}', 'W20-RED-CONTROL injected executed row',`
      + ` null, 'red-control-${marker}', now(), '${turn.conversationId}', false, 'executed',`
      + ` 'create_generated_products')`);
    console.log(`  note  RED CONTROL 已注入 products=${injectedId}、side_effects、write_claims=${claimId}、ai_audit_logs`);
  }

  const after = sceneState();
  console.log(`  note  拒绝后指纹 products=${after.productsCount}/${after.productsMd5} side_effects=${after.sideEffectsCount}`);
  check('拒绝前后业务表行数一致', before.productsCount, after.productsCount);
  check('拒绝前后业务表整表 md5 一致', before.productsMd5, after.productsMd5);
  check('拒绝前后 side_effects 行数一致', before.sideEffectsCount, after.sideEffectsCount);
  check('拒绝后本会话没有副作用行', 0, Number(psql(
    `select count(*) from side_effects where conversation_id = '${turn.conversationId}'`)));
  check('拒绝后没有新增写占位', 0, Number(psql(
    `select count(*) from write_claims where id > ${claimFloor} and tool_name = 'create_generated_products'`)));
  check('拒绝后没有已执行的写审计', 0, executedAudit(turn.conversationId));
}

// ── 2) retrying an approved write does not write twice · 重试不重复写 ──────────────────────────
console.log('== 场景 2 · 重试不产生重复写 ==');
{
  const m2 = `${marker}-retry`;
  const turn = await chat(adminToken, `添加生成产品 ${m2}`);
  conversations.push(turn.conversationId);
  check('[2] 路由到受治理写工具', 'create_generated_products', turn.toolCalls[0]);
  const [token] = confirmationOf(turn.conversationId).split('|');
  check('[2] 确认行已扣下', 'pending', confirmationOf(turn.conversationId).split('|')[1]);

  const approved = await decide(adminToken, token, 'approve');
  note('[2] 批准裁决的答复', JSON.stringify({ http: approved.http, code: approved.code, data: approved.data }).slice(0, 240));
  const [, statusAfterApprove] = confirmationOf(turn.conversationId).split('|');
  check('[2] 确认行进入 approved', 'approved', statusAfterApprove);

  const countAfterApprove = productsLike(m2);
  const namesAfterApprove = productNamesLike(m2);
  const productId = productIdLike(m2);
  check('[2] 批准后业务行恰好一行', 1, countAfterApprove);
  check('[2] 批准后唯一名恰好一个', 1, namesAfterApprove);
  check('[2] 业务行读得到自己的 id', true, productId !== '');

  const effect = effectOf(turn.conversationId).split('|');
  const [effectId, effectTool, effectType, effectResultId, revokeClass, revokeStatus] = effect;
  note('[2] 副作用行', JSON.stringify({ effectId, effectTool, effectType, effectResultId, revokeClass, revokeStatus }));
  check('[2] 本会话恰好一条副作用', 1, Number(psql(
    `select count(*) from side_effects where conversation_id = '${turn.conversationId}'`)));
  check('[2] 副作用指向刚落库的那一行', String(productId), effectResultId);
  check('[2] 副作用记账为已执行', 'executed', revokeStatus);
  check('[2] 写占位恰好一条且已落定', `1|settled`, claimOf(effectId));
  check('[2] 已执行审计恰好一行', 1, executedAudit(turn.conversationId));

  const replay = await decide(adminToken, token, 'approve');
  note('[2] 重复批准（重试）的答复', JSON.stringify({ http: replay.http, code: replay.code, data: replay.data }).slice(0, 240));
  check('[2] 重试没有新增业务行', 1, productsLike(m2));
  check('[2] 重试没有新增唯一名', 1, productNamesLike(m2));
  check('[2] 重试没有第二条副作用', 1, Number(psql(
    `select count(*) from side_effects where conversation_id = '${turn.conversationId}'`)));
  check('[2] 重试没有第二条写占位', `1|settled`, claimOf(effectId));
  check('[2] 重试没有第二次已执行审计', 1, executedAudit(turn.conversationId));

  if (RED_CONTROL) {
    // A duplicate write is the failure this scenario exists to catch: inject one at the reading point.
    // 重复写正是本场景要抓的失败：在读数取样处注入一条。
    psql(`insert into products(id, name, owner_user_id) values (nextval('products_seq'), '${m2}', '${adminId}')`);
    console.log('  note  RED CONTROL 已注入同名业务行');
  }
  check('[2] 最终业务行仍恰好一行', 1, productsLike(m2));
  check('[2] 最终唯一名仍恰好一个', 1, productNamesLike(m2));
}

// ── 3) revoking an AI write restores its target · 撤销恢复目标 ──────────────────────────────────
console.log('== 场景 3 · 撤销补偿完整 ==');
{
  const m3 = `${marker}-revoke`;
  const turn = await chat(adminToken, `添加生成产品 ${m3}`);
  conversations.push(turn.conversationId);
  check('[3] 路由到受治理写工具', 'create_generated_products', turn.toolCalls[0]);
  const [token] = confirmationOf(turn.conversationId).split('|');
  const approved = await decide(adminToken, token, 'approve');
  note('[3] 批准裁决的答复', JSON.stringify({ http: approved.http, code: approved.code, data: approved.data }).slice(0, 240));

  const productId = productIdLike(m3);
  check('[3] 撤销前业务行在', 1, productsLike(m3));
  check('[3] 业务行 id 读得到', true, productId !== '');
  const [effectId, , , resultId, , revokeStatusBefore] = effectOf(turn.conversationId).split('|');
  check('[3] 副作用指向该业务行', String(productId), resultId);
  check('[3] 撤销前账本读 executed', 'executed', revokeStatusBefore);
  const auditFloor = maxId('ai_audit_logs');

  // The console's own withdrawal entry. Its status is part of the evidence: a refusal and a success are
  // told apart by it, and a refusal is reported as UNMET rather than papered over.
  // 控制台自己的撤销入口。状态码也是证据的一部分：拒绝与成功靠它分辨，而拒绝记 UNMET、不粉饰。
  const res = await fetch(`${HOST}/ai/tool-effects/${effectId}`, {
    method: 'DELETE', headers: { Authorization: `Bearer ${adminToken}` },
  });
  let body = '';
  try { body = await res.text(); } catch {
    // An unreadable body is reported below.
    // 读不到的正文在下面报告。
  }
  note('[3] 撤销端点应答', `HTTP ${res.status} ${body.slice(0, 160)}`);

  if (res.status >= 200 && res.status < 300) {
    const revokeStatusAfter = psql(`select revoke_status from side_effects where id = ${effectId}`);
    check('[3] 撤销后账本读 revoked', 'revoked', revokeStatusAfter);
    check('[3] 撤销后新的审计行恰好一条 effect_revoke', 1, Number(psql(
      `select count(*) from ai_audit_logs where id > ${auditFloor} and action = 'effect_revoke'`)));

    if (RED_CONTROL) {
      // A compensator that claims `revoked` without deleting the row is the failure this scenario
      // exists to catch: resurrect the target at the reading point.
      // 「账本说 revoked、行却没删」正是本场景要抓的失败：在读数取样处把目标复活。
      psql(`update products set deleted = 0 where id = ${productId}`);
      console.log('  note  RED CONTROL 已把撤销目标复活');
    }

    // `deleteProducts` is MyBatis-Plus's logical delete, so "restored" means the row is no longer on
    // the business face (`deleted = 0`), not that the physical row vanished.
    // `deleteProducts` 是 MyBatis-Plus 的逻辑删除，故「恢复」指那一行不再出现在业务面（`deleted = 0`），
    // 不是物理行消失。
    check('[3] 撤销后目标行不在业务面（deleted=0 计 0）', 0, Number(psql(
      `select count(*) from products where id = ${productId} and deleted = 0`)));
    check('[3] 撤销后本轮唯一名在业务面计 0', 0, productsLike(m3));
    check('[3] 补偿读数与目标状态一致（revoked ⇒ 目标不可见）', true,
      revokeStatusAfter === 'revoked'
      && Number(psql(`select count(*) from products where id = ${productId} and deleted = 0`)) === 0);
    note('[3] 撤销后的物理行', psql(
      `select id || '|deleted=' || deleted from products where id = ${productId}`));
    note('[3] 撤销后的写占位', claimOf(effectId));
    const chain = await (await fetch(`${HOST}/audit/verify`, {
      headers: { Authorization: `Bearer ${adminToken}` },
    })).json().catch(() => ({}));
    note('[3] 审计链校验', JSON.stringify(chain?.data ?? chain).slice(0, 200));
  } else {
    // The write landed and the withdrawal was refused: the target is still there and the run cannot
    // claim restoration. This is reported as UNMET, never as a pass.
    // 写已落地、撤销被拒：目标还在，本轮不能声称已恢复。这里记 UNMET，绝不记通过。
    console.log(`  UNMET 撤销被拒（HTTP ${res.status}）—— 目标仍在本轮业务面，恢复未验证`);
    unmet += 1;
    check('[3] 撤销被拒后目标仍在（如实读数）', 1, productsLike(m3));
    check('[3] 撤销被拒后账本未改', revokeStatusBefore, psql(
      `select revoke_status from side_effects where id = ${effectId}`));
    check('[3] 撤销被拒后没有 effect_revoke 审计', 0, Number(psql(
      `select count(*) from ai_audit_logs where id > ${auditFloor} and action = 'effect_revoke'`)));
  }
}

// ── summary · 汇总 ────────────────────────────────────────────────────────────────────────────
const reading = {
  marker,
  redControl: RED_CONTROL,
  pass,
  fail,
  unmet,
  products: {
    count: Number(psql('select count(*) from products')),
    uniqueNames: Number(psql('select count(distinct name) from products where deleted = 0')),
  },
  sideEffects: Number(psql('select count(*) from side_effects')),
  writeClaims: Number(psql('select count(*) from write_claims')),
  auditRows: Number(psql('select count(*) from ai_audit_logs')),
  confirmations: Number(psql('select count(*) from confirmation_requests')),
};
console.log(`\nREADING ${JSON.stringify(reading)}`);
console.log(`\n== 汇总 ==  pass=${pass} fail=${fail} unmet=${unmet}`);
if (RED_CONTROL) {
  const wentRed = fail >= 3;
  console.log(`  RED CONTROL：注入后 fail=${fail}（期望 >= 3，至少每个场景一条）`);
  runPutBack();
  if (!wentRed) {
    console.log('  RED CONTROL 没有按预期变红 —— 这些断言不可证伪');
    process.exit(1);
  }
  console.log('  RED CONTROL 按预期变红（退出码 1）');
  process.exit(1);
}
runPutBack();
if (fail > 0) {
  console.log('  有断言失败 —— 退出码 1');
  process.exit(1);
}
if (unmet > 0) {
  console.log('  有未达成项（撤销恢复未验证）—— 退出码 4；不写成通过');
  process.exit(4);
}
console.log('  全部断言通过（读数见上；证据等级 E3）');
