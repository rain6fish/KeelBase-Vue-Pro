#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// D75 P3 — five boundary probes on a real stack, re-runnable and falsifiable:
//
//   1. cross-tenant     — a tenant-2 token cannot read a tenant-1 object (by id or by name), and the
//                         answer for an existing object is indistinguishable from the answer for one
//                         that does not exist, so nothing leaks about existence;
//   2. cross-department — a user in department A cannot read department B's users. The role is built
//                         from the current data-scope configuration: a new business role starts at
//                         SELF (W13), and the probe then narrows it to DEPT_ONLY explicitly — the
//                         global default is never changed;
//   3. direct BFF       — `/admin-api/mobile/v1/*` refuses a request with no token (envelope 401), and
//                         an ordinary user without the permission is refused (envelope 403) both on the
//                         BFF write and on the management face it mirrors — the BFF adds no authority;
//   4. file URL         — a caller without download rights gets no URL from the OA node detail; a raw
//                         `/infra/file/{configId}/get/**` URL stays public **by declaration**
//                         ("the URL is the credential") and is recorded as DECLARED-BY-DESIGN, never
//                         as a passed authorization check;
//   5. idempotent replay — the same `Idempotency-Key` on a BFF write returns the original result and
//                         produces no second write; the same key with a different body is refused
//                         with a literal HTTP 409 carrying envelope `1098000004`.
//
// Every category has at least one red-run contrast: with `P3_RED_CONTROL=1` the script injects counter-
// evidence at the reading point (or replays the same assertion through an authorized caller), and the
// green assertion must turn red. The red run is meant for a disposable stack.
//
//   PG_CONTAINER=p3bound-pg REDIS_CONTAINER=p3bound-redis PG_PORT=48362 REDIS_PORT=48363 \
//     HOST_PORT=48361 PG_DB=p3_gates bash scripts/bootstrap-gates-datastore.sh
//   JAVA_HOME=D:/Develop/jdk-25 PG_PORT=48362 PG_DB=p3_gates REDIS_PORT=48363 PORT=48361 \
//     KEELBASE_SKIP_RUNTIME_BYTES=1 bash scripts/run-server.sh &
//   HOST_URL=http://127.0.0.1:48361 PG_CONTAINER=p3bound-pg PG_DB=p3_gates \
//     node scripts/run-p3-boundary-scenarios.mjs
//   HOST_URL=http://127.0.0.1:48361 PG_CONTAINER=p3bound-pg PG_DB=p3_gates P3_RED_CONTROL=1 \
//     node scripts/run-p3-boundary-scenarios.mjs
//
// Exit codes: 0 every assertion passed; 1 an assertion failed (or a red control did not go red);
// 2 cannot decide (the host or a required table is absent); 4 UNMET (a category could not be built).
//
// ---
//
// D75 P3 —— 真栈上的五类边界探针，可复跑、可证伪：
//
//   1. 跨租户   —— tenant-2 令牌读不到 tenant-1 的对象（按 id 与按名各一次），且「对象存在」与「对象不存在」
//                  的答复无法区分，不泄露存在性；
//   2. 跨部门   —— A 部门用户读不到 B 部门的用户。角色按当前数据范围配置构造：新业务角色从 SELF 起步（W13），
//                  再显式收窄为 DEPT_ONLY —— 全程不改全局默认；
//   3. 直连 BFF —— `/admin-api/mobile/v1/*` 无令牌被拒（信封 401）；没有权限的普通用户在 BFF 写端点与它对应的
//                  管理面上都被拒（信封 403）—— BFF 不新增权限；
//   4. 文件 URL —— 无下载权的调用方从 OA 节点详情拿不到 URL；裸 `/infra/file/{configId}/get/**` URL 按**声明**
//                  公开（「URL 即凭据」），记 DECLARED-BY-DESIGN，绝不写成一条通过的鉴权；
//   5. 幂等重放 —— 同一 `Idempotency-Key` 重放 BFF 写端点返回原结果、不产生第二笔写；同键不同请求
//                  以字面 HTTP 409 被拒，信封为 `1098000004`。
//
// 每类至少一条红跑对照：设 `P3_RED_CONTROL=1`，脚本在读数取样处注入反证（或把同一条断言换成一个有权调用方重放），
// 绿的断言必须转红。红跑面向一次性栈。
import { execFileSync } from 'node:child_process';

// The datastore and host this run expects. Environment wins; the defaults are the 483x stack this
// script was read on. They are set before the dynamic import so the shared BPM rig reads the same ones.
// 本轮期望的数据存储与宿主。环境变量优先；默认值就是本脚本取读数的那套 483x 栈。它们在动态 import 之前设好，
// 让共用的 BPM 机器读到同一套值。
process.env.HOST_URL ||= 'http://127.0.0.1:48361';
process.env.PG_CONTAINER ||= 'p3bound-pg';
process.env.PG_DB ||= 'p3_gates';
process.env.REDIS_CONTAINER ||= 'p3bound-redis';
process.env.TENANT_ID ||= '1';
process.env.BPM_MODEL_KEY ||= 'p3BoundaryModel';

const support = await import('./bpm-scenario-support.mjs');
const {
  HOST, TENANT, psql, ensureEmptyRole,
  ensureDeployedModel, startInstance, taskOf, instanceRunning,
} = support;
const { ADMIN_USER, resolveAdminPassword } = await import('./admin-credential.mjs');

const REDIS_CONTAINER = process.env.REDIS_CONTAINER;
const BFF_BASE = process.env.MOBILE_BASE || '/admin-api/mobile/v1';
const RED_CONTROL = process.env.P3_RED_CONTROL === '1';
const RUN_PASS = process.env.P3_FIXTURE_PASS || 'gate-pass-1234';

const RUN = `p3-${Date.now().toString(36)}`;
const marker = `p3b-${Date.now()}`;
const suffix = Date.now().toString(36);

let pass = 0;
let fail = 0;
let skipped = 0;
let unmet = 0;
const ok = (name) => { console.log(`  ok    ${name}`); pass += 1; };
const bad = (name, expected, got) => {
  console.log(`  FAIL  ${name} — expected [${expected}], got [${got}]`);
  fail += 1;
};
const check = (name, expected, got) => (String(expected) === String(got) ? ok(name) : bad(name, expected, got));
const checkTrue = (name, value) => (value ? ok(name) : bad(name, true, value));
const note = (name, got) => console.log(`  note  ${name} → ${got}`);
const skip = (name, reason) => { console.log(`  SKIP  ${name} — ${reason}`); skipped += 1; };
const unmetLine = (name, reason) => { console.log(`  UNMET ${name} — ${reason}`); unmet += 1; };

// ── HTTP helpers · HTTP 助手 ────────────────────────────────────────────────────────────────────
// One call with the knobs these probes need: per-request tenant header, optional token, optional body,
// extra headers (Idempotency-Key). Host-level and `/admin-api` routes both go through it.
// 一次调用带齐这些探针要的旋钮：按请求的租户头、可选令牌、可选正文、额外头（Idempotency-Key）。
// 宿主级与 `/admin-api` 路由都走它。
async function raw(path, { method = 'GET', token, body, tenant = TENANT, headers = {} } = {}) {
  const res = await fetch(`${HOST}${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      'tenant-id': String(tenant),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  let json = null;
  try { json = await res.json(); } catch { /* non-JSON bodies are read as empty */ }
  return { http: res.status, code: json?.code, msg: json?.msg, data: json?.data, json };
}
const admin = (path, opts) => raw(`/admin-api${path}`, opts);
const bff = (path, opts) => raw(`${BFF_BASE}${path}`, opts);
const paged = async (path, opts) => {
  const r = await admin(path, opts);
  return { ...r, total: r.data?.total ?? -1, list: r.data?.list ?? [] };
};

async function loginAt(username, password, tenant = TENANT) {
  const r = await admin('/system/auth/login', { method: 'POST', tenant, body: { username, password } });
  if (r.code !== 0) throw new Error(`login(${username}@${tenant}) -> ${r.code}: ${r.msg}`);
  return r.data.accessToken;
}

// ── fixture helpers · 夹具助手 ──────────────────────────────────────────────────────────────────
const created = { users: [], roles: [], depts: [] };
const messageIds = [];
const fileNodeIds = [];
const instances = [];
let tenant2Id = 0;

function menuIdsFor(permissions) {
  const sql = `select string_agg(distinct id::text, ',' order by id::text) from system_menu`
    + ` where permission in (${permissions.map((p) => `'${p}'`).join(', ')}) and deleted = 0`;
  const ids = psql(sql);
  if (!ids) throw new Error(`菜单不在库里 / menus missing: ${permissions.join(', ')}`);
  return ids.split(',').map(Number);
}

async function assignMenus(roleId, permissions) {
  if (!permissions.length) return;
  const r = await admin('/system/permission/assign-role-menu', {
    method: 'POST', token: adminToken, body: { roleId, menuIds: menuIdsFor(permissions) },
  });
  if (r.code !== 0) throw new Error(`assign-role-menu(${roleId}) -> ${r.code}: ${r.msg}`);
}

async function ensureRole(code, name, permissions) {
  const existed = psql(`select id from system_role where code = '${code}' and deleted = 0 limit 1`);
  const roleId = await ensureEmptyRole(adminToken, code, name);
  if (!existed) created.roles.push(roleId);
  await assignMenus(roleId, permissions);
  return roleId;
}

async function ensureUserAt(username, roleCodes, { deptId = null, mobile = null } = {}) {
  let id = Number(psql(`select id from system_users where username = '${username}' and deleted = 0 limit 1`));
  if (!id) {
    const createdUser = await admin('/system/user/create', {
      method: 'POST', token: adminToken,
      body: { username, nickname: username, password: RUN_PASS, deptId: null, postIds: [] },
    });
    if (createdUser.code !== 0) throw new Error(`create user(${username}) -> ${createdUser.code}: ${createdUser.msg}`);
    id = Number(createdUser.data);
    // Track the id the moment the row exists, so a later fixture error cannot strand it.
    // 行一落地就记下 id，后续夹具报错也不会把它留成孤儿。
    created.users.push(id);
  }
  const roleIds = roleCodes.map((code) => {
    const roleId = Number(psql(`select id from system_role where code = '${code}' and deleted = 0 limit 1`));
    if (!roleId) throw new Error(`role ${code} is not in this seed / 角色 ${code} 不在库里`);
    return roleId;
  });
  if (roleIds.length) {
    const assigned = await admin('/system/permission/assign-user-role', {
      method: 'POST', token: adminToken, body: { userId: id, roleIds },
    });
    if (assigned.code !== 0) throw new Error(`assign-user-role(${username}) -> ${assigned.code}: ${assigned.msg}`);
  }
  const body = {
    id, username, nickname: username, deptId,
    mobile: mobile || `138${String(id).padStart(8, '0').slice(-8)}`, postIds: [],
  };
  const updated = await admin('/system/user/update', { method: 'PUT', token: adminToken, body });
  if (updated.code !== 0) throw new Error(`update user(${username}) -> ${updated.code}: ${updated.msg}`);
  return { id, username, password: RUN_PASS };
}

async function createDept(name) {
  const parentId = Number(psql(
    "select id from system_dept where parent_id = 0 and deleted = 0 order by id limit 1")) || 0;
  const r = await admin('/system/dept/create', {
    method: 'POST', token: adminToken,
    body: { name, parentId, sort: 99, status: 0 },
  });
  if (r.code !== 0) throw new Error(`create dept(${name}) -> ${r.code}: ${r.msg}`);
  created.depts.push(Number(r.data));
  return Number(r.data);
}

function seedMessage(userId, text) {
  psql(`insert into system_notify_message(id, user_id, user_type, template_id, template_code,`
    + ` template_type, template_nickname, template_content, template_params, read_status, create_time,`
    + ` update_time, deleted, tenant_id) values (nextval('system_notify_message_seq'), ${userId}, 2, 0,`
    + ` 'p3_boundary', 1, 'P3', '${text}', '{}'::jsonb, false, now(), now(), 0, ${TENANT})`);
  const id = Number(psql(`select id from system_notify_message where template_content = '${text}'`
    + ' order by id desc limit 1'));
  messageIds.push(id);
  return id;
}

// Cleanup runs from `process.on('exit')`, where an async fetch would never finish; the BPM withdrawal
// entry is therefore called through synchronous `curl` (the same shape the one-employee-day gate uses).
// 收尾在 `process.on('exit')` 里跑，异步 fetch 发不完；故 BPM 撤回入口经同步 `curl` 调用（与 one-employee-day 同形）。
function cancelSync(token, id) {
  try {
    execFileSync('curl', ['-s', '-X', 'DELETE', `${HOST}/admin-api/bpm/process-instance/cancel-by-start-user`,
      '-H', 'Content-Type: application/json', '-H', `tenant-id: ${TENANT}`,
      '-H', `Authorization: Bearer ${token}`, '--data-binary',
      JSON.stringify({ id, reason: `p3 boundary cleanup ${marker}` })],
    { encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
  } catch { /* already ended or not the starter */ }
}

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
    if (runPutBack()) console.log('  note  cleanup ran on the exit path (the process errored earlier)');
  } catch (e) {
    console.error(`  note  exit-path cleanup failed: ${e.message}`);
  }
});

function safeSql(label, sql) {
  try {
    psql(sql);
  } catch (e) {
    console.error(`  note  cleanup(${label}) failed: ${e.message}`);
  }
}

// Redis idempotency keys are scoped per (scope, tenant, user, key); delete only this run's users' keys.
// Redis 幂等键按 (scope, tenant, user, key) 收束；只删本轮用户的键。
function dropRedisKeys(userIds) {
  for (const userId of userIds.filter((id) => Number.isFinite(id))) {
    try {
      const out = execFileSync('docker', ['exec', REDIS_CONTAINER, 'redis-cli', '--scan',
        '--pattern', `mobile:idem:*:${TENANT}:${userId}:*`], { encoding: 'utf8' }).trim();
      for (const key of out.split(/\r?\n/).filter(Boolean)) {
        execFileSync('docker', ['exec', REDIS_CONTAINER, 'redis-cli', 'del', key], { stdio: 'ignore' });
      }
    } catch { /* the container may already be gone; keys expire anyway */ }
  }
}

// ── 0) the stack · 栈 ────────────────────────────────────────────────────────────────────────────
console.log(`== P3 five-boundary probe (${RUN}) ==`);
console.log(`host=${HOST} tenant=${TENANT} pg=${process.env.PG_CONTAINER}/${process.env.PG_DB}`
  + `${RED_CONTROL ? ' · RED CONTROL' : ''}`);

const capabilities = await fetch(`${HOST}/app/capabilities`).then((r) => r.status).catch(() => 0);
check('host is up (/app/capabilities 200)', 200, capabilities);
if (capabilities !== 200) {
  console.error('  start the stack first; recipe in the file header / 宿主要先起来，recipe 见文件头');
  process.exit(2);
}
check('datastore carries the tables these probes need', 'true', psql(
  "select (to_regclass('public.system_tenant') is not null"
  + " and to_regclass('public.system_users') is not null"
  + " and to_regclass('public.system_notify_message') is not null"
  + " and to_regclass('public.oa_file_node') is not null"
  + " and to_regclass('public.infra_file_content') is not null"
  + " and to_regclass('public.act_ru_task') is not null)::text"));
if (fail > 0) {
  console.log('\n  UNMET required tables absent — this schema cannot run the probes');
  process.exit(2);
}

const adminToken = await loginAt(ADMIN_USER, resolveAdminPassword(psql));
const adminId = Number(psql(`select id from system_users where username = '${ADMIN_USER}' and deleted = 0 limit 1`));
ok(`admin login (id=${adminId})`);

// Confirm the BFF module is on this host before building its category.
const policyProbe = await bff('/app/policy', { token: adminToken });
checkTrue('mobile BFF module is mounted (/mobile/v1/app/policy answerable)',
  policyProbe.code === 0 || policyProbe.code === 401 || policyProbe.code === 403);

putBack = () => {
  for (const { id, token } of instances) {
    try {
      const stillRunning = psql(
        `select (end_time_ is null)::text from act_hi_procinst where proc_inst_id_ = '${id}'`);
      if (stillRunning === 'true') cancelSync(token, id);
    } catch { /* engine row may be gone */ }
  }
  const numeric = (ids) => ids.filter((id) => Number.isFinite(id));
  const msgs = numeric(messageIds);
  if (msgs.length) safeSql('messages by id', `delete from system_notify_message where id in (${msgs.join(',')})`);
  safeSql('messages by marker', `delete from system_notify_message where template_content like '%${marker}%'`);
  const nodes = numeric(fileNodeIds);
  if (nodes.length) safeSql('oa nodes', `delete from oa_file_node where id in (${nodes.join(',')})`);
  safeSql('infra content', `delete from infra_file_content where path like '${marker}%'`);
  if (tenant2Id) {
    safeSql('tenant-2 user roles',
      `delete from system_user_role where user_id in (select id from system_users where tenant_id = ${tenant2Id})`);
    safeSql('tenant-2 role menus',
      `delete from system_role_menu where role_id in (select id from system_role where tenant_id = ${tenant2Id})`);
    safeSql('tenant-2 users', `delete from system_users where tenant_id = ${tenant2Id}`);
    safeSql('tenant-2 roles', `delete from system_role where tenant_id = ${tenant2Id}`);
    safeSql('tenant-2 row', `delete from system_tenant where id = ${tenant2Id}`);
  }
  if (created.users.length) {
    safeSql('user roles', `delete from system_user_role where user_id in (${created.users.join(',')})`);
    safeSql('users', `delete from system_users where id in (${created.users.join(',')})`);
  }
  if (created.roles.length) {
    safeSql('role menus', `delete from system_role_menu where role_id in (${created.roles.join(',')})`);
    safeSql('roles', `delete from system_role where id in (${created.roles.join(',')})`);
  }
  if (created.depts.length) safeSql('depts', `delete from system_dept where id in (${created.depts.join(',')})`);
  dropRedisKeys(created.users);
};

// ── 1) cross-tenant · 跨租户 ────────────────────────────────────────────────────────────────────
console.log('== 1) cross-tenant ==');
const objUsername = `p3t1obj${suffix}`;
let objUserId = 0;
let tenant2Token = null;
let tenant2Username = '';
{
  // A tenant-1 object to read from tenant 2. It is a real user row, created through the product API.
  // 一个给 tenant-2 读的 tenant-1 对象。它是一行真用户，经产品 API 创建。
  const obj = await ensureUserAt(objUsername, [], { deptId: null });
  objUserId = obj.id;
  checkTrue('tenant-1 object exists', objUserId > 0);

  const packageId = Number(psql(
    'select id from system_tenant_package where status = 0 and deleted = 0 order by id limit 1'));
  checkTrue('a tenant package is seeded', Number.isFinite(packageId) && packageId > 0);
  const tenantName = `p3tenant${suffix}`;
  tenant2Username = `p3t2${suffix}`;
  const createdTenant = await admin('/system/tenant/create', {
    method: 'POST', token: adminToken,
    body: {
      name: tenantName, contactName: tenantName, contactMobile: '13900000000', status: 0,
      packageId, expireTime: Date.UTC(2099, 11, 31, 23, 59, 59), accountCount: 10,
      username: tenant2Username, password: RUN_PASS,
    },
  });
  note('tenant create answer', JSON.stringify({ http: createdTenant.http, code: createdTenant.code, msg: createdTenant.msg }).slice(0, 200));
  if (createdTenant.code !== 0) {
    unmetLine('cross-tenant', `tenant/create -> ${createdTenant.code}: ${createdTenant.msg}`);
  } else {
    tenant2Id = Number(createdTenant.data);
    ok(`tenant-2 created (id=${tenant2Id})`);
    tenant2Token = await loginAt(tenant2Username, RUN_PASS, tenant2Id);
    checkTrue('tenant-2 token present', typeof tenant2Token === 'string' && tenant2Token.length > 0);

    // By id: the existing tenant-1 row and a row that does not exist must answer the same way.
    // 按 id：存在的 tenant-1 行与不存在的行必须答得一样。
    const hit = await admin(`/system/user/get?id=${objUserId}`, { token: tenant2Token, tenant: tenant2Id });
    const miss = await admin('/system/user/get?id=987654321', { token: tenant2Token, tenant: tenant2Id });
    note('tenant-2 reads tenant-1 user id', JSON.stringify({ http: hit.http, code: hit.code, msg: hit.msg }).slice(0, 160));
    note('tenant-2 reads a non-existent user', JSON.stringify({ http: miss.http, code: miss.code, msg: miss.msg }).slice(0, 160));
    check('tenant-2 reading a tenant-1 object returns empty', true, hit.data == null);
    check('tenant-2 reading a non-existent object returns empty', true, miss.data == null);
    check('the two answers are indistinguishable (no existence leak)',
      `${hit.code}|${JSON.stringify(hit.data)}`, `${miss.code}|${JSON.stringify(miss.data)}`);
    check('the refusal carries no object data', true, hit.data == null);

    // By name: a page filtered on the tenant-1 username must be empty for tenant 2.
    // 按名：用 tenant-1 用户名筛选的分页，对 tenant-2 必须为空。
    const byName = await paged(`/system/user/page?pageSize=100&username=${objUsername}`, {
      token: tenant2Token, tenant: tenant2Id,
    });
    note('tenant-2 page by tenant-1 username', JSON.stringify({ code: byName.code, total: byName.total }).slice(0, 160));
    check('tenant-2 lists no tenant-1 user by name', 0, byName.total);
    check('tenant-2 listing carries no tenant-1 row', false,
      byName.list.some((u) => Number(u.id) === objUserId));

    const simple = await admin('/system/user/simple-list', { token: tenant2Token, tenant: tenant2Id });
    check('tenant-2 directory carries no tenant-1 user', false,
      (simple.data || []).some((u) => Number(u.id) === objUserId));
  }
}

// ── 2) cross-department · 跨部门 ────────────────────────────────────────────────────────────────
console.log('== 2) cross-department ==');
let deptScopeRoleId = 0;
let deptAUserId = 0;
let deptBUserId = 0;
let deptAColleagueId = 0;
let deptAUsername = '';
let deptBUsername = '';
{
  const deptA = await createDept(`p3deptA${suffix}`);
  const deptB = await createDept(`p3deptB${suffix}`);
  checkTrue('two departments created', deptA > 0 && deptB > 0);

  const roleCode = `p3_dept_${suffix}`;
  deptScopeRoleId = await ensureRole(roleCode, `p3-dept-${suffix}`, ['system:user:query']);
  const defaultScope = psql(`select data_scope from system_role where id = ${deptScopeRoleId}`);
  note('new business role data_scope', defaultScope);
  check('a new business role starts at SELF (W13 default 5)', '5', defaultScope);

  deptAUsername = `p3depta${suffix}`;
  deptBUsername = `p3deptb${suffix}`;
  const a = await ensureUserAt(deptAUsername, [roleCode], { deptId: deptA });
  const a2 = await ensureUserAt(`p3depta2${suffix}`, [roleCode], { deptId: deptA });
  const b = await ensureUserAt(deptBUsername, [], { deptId: deptB });
  deptAUserId = a.id;
  deptAColleagueId = a2.id;
  deptBUserId = b.id;
  checkTrue('department users created', deptAUserId > 0 && deptAColleagueId > 0 && deptBUserId > 0);

  const aToken = await loginAt(deptAUsername, RUN_PASS);
  const selfPage = await paged('/system/user/page?pageSize=100', { token: aToken });
  const selfIds = selfPage.list.map((u) => Number(u.id));
  note('department-A page under SELF', JSON.stringify({ code: selfPage.code, total: selfPage.total, ids: selfIds.slice(0, 12) }).slice(0, 260));
  check('SELF page is readable', 0, selfPage.code);
  check('SELF page contains the caller', true, selfIds.includes(deptAUserId));
  check('SELF page hides a same-department colleague', false, selfIds.includes(deptAColleagueId));
  check('SELF page hides department B\'s user', false, selfIds.includes(deptBUserId));
  const getB = await admin(`/system/user/get?id=${deptBUserId}`, { token: aToken });
  note('A reads B by id under SELF', JSON.stringify({
    http: getB.http, code: getB.code, msg: getB.msg, data: getB.data,
  }).slice(0, 160));
  check('SELF caller reading department B by id returns empty', true, getB.data == null);

  // Narrow explicitly to DEPT_ONLY (3) — the global default is untouched.
  // 显式收窄到 DEPT_ONLY（3）—— 全局默认不动。
  const narrowed = await admin('/system/permission/assign-role-data-scope', {
    method: 'POST', token: adminToken,
    body: { roleId: deptScopeRoleId, dataScope: 3, dataScopeDeptIds: [] },
  });
  check('role data scope narrowed to DEPT_ONLY', 0, narrowed.code);
  const aToken2 = await loginAt(deptAUsername, RUN_PASS);
  const deptPage = await paged('/system/user/page?pageSize=100', { token: aToken2 });
  const deptIds = deptPage.list.map((u) => Number(u.id));
  note('department-A page under DEPT_ONLY', JSON.stringify({ code: deptPage.code, total: deptPage.total, ids: deptIds.slice(0, 12) }).slice(0, 260));
  check('DEPT_ONLY page is readable', 0, deptPage.code);
  check('DEPT_ONLY page contains the same-department colleague', true, deptIds.includes(deptAColleagueId));
  check('DEPT_ONLY page still hides department B\'s user', false, deptIds.includes(deptBUserId));
}

// ── 3) direct BFF · 直连 BFF ────────────────────────────────────────────────────────────────────
console.log('== 3) direct BFF ==');
let bffUserId = 0;
let bffUsername = '';
let bffToken = null;
let bffTaskId = '';
let bffInstanceId = '';
let noPermBffToken = null;
{
  bffUsername = `p3bff${suffix}`;
  const roleCode = `p3_bff_${suffix}`;
  await ensureRole(roleCode, `p3-bff-${suffix}`, ['bpm:task:query', 'bpm:task:update', 'bpm:process-instance:query']);
  const bffUser = await ensureUserAt(bffUsername, [roleCode], { deptId: null });
  bffUserId = bffUser.id;
  const noPermRole = `p3_bffno_${suffix}`;
  await ensureRole(noPermRole, `p3-bffno-${suffix}`, []);
  const noPermUser = await ensureUserAt(`p3bffno${suffix}`, [noPermRole], { deptId: null });
  noPermBffToken = await loginAt(`p3bffno${suffix}`, RUN_PASS);
  bffToken = await loginAt(bffUsername, RUN_PASS);
  checkTrue('BFF callers are ready', typeof bffToken === 'string' && typeof noPermBffToken === 'string');

  const { definitionId } = await ensureDeployedModel(adminToken);
  bffInstanceId = await startInstance(bffToken, definitionId, `${marker}-bff`);
  instances.push({ id: bffInstanceId, token: bffToken });
  bffTaskId = taskOf(bffInstanceId);
  checkTrue('a real BPM task exists for the BFF caller', bffTaskId !== '');

  const noTokenPolicy = await bff('/app/policy');
  const noTokenTodo = await bff('/approvals/todo');
  note('BFF with no token (policy)', JSON.stringify({ http: noTokenPolicy.http, code: noTokenPolicy.code }).slice(0, 120));
  note('BFF with no token (todo)', JSON.stringify({ http: noTokenTodo.http, code: noTokenTodo.code }).slice(0, 120));
  check('BFF policy with no token -> envelope 401', 401, noTokenPolicy.code);
  check('BFF todo with no token -> envelope 401', 401, noTokenTodo.code);

  const ordinaryTodo = await bff('/approvals/todo', { token: noPermBffToken });
  note('ordinary user reads BFF todo', JSON.stringify({ http: ordinaryTodo.http, code: ordinaryTodo.code }).slice(0, 120));
  check('ordinary user without bpm:task:query -> envelope 403', 403, ordinaryTodo.code);

  const ordinaryAction = await bff(`/approvals/${bffTaskId}/actions`, {
    method: 'POST', token: noPermBffToken, body: { action: 'approve' },
    headers: { 'Idempotency-Key': `${RUN}-noperm` },
  });
  note('ordinary user calls the BFF action', JSON.stringify({ http: ordinaryAction.http, code: ordinaryAction.code }).slice(0, 120));
  check('ordinary user without bpm:task:update -> envelope 403 on the BFF', 403, ordinaryAction.code);

  const ordinaryManagement = await admin('/bpm/task/approve', {
    method: 'PUT', token: noPermBffToken,
    body: { id: bffTaskId, reason: 'p3 boundary management mirror', variables: {} },
  });
  note('the same ordinary user calls the management face', JSON.stringify({
    http: ordinaryManagement.http, code: ordinaryManagement.code,
  }).slice(0, 120));
  check('the management face refuses the same caller (BFF adds no authority)', 403, ordinaryManagement.code);
}

// ── 4) file URL · 文件 URL ──────────────────────────────────────────────────────────────────────
console.log('== 4) file URL ==');
let ownerNodeId = 0;
let fileUrl = '';
let visitorToken = null;
let ownerToken = null;
let noPermFileToken = null;
{
  const ownerRoleCode = `p3_file_owner_${suffix}`;
  const visitorRoleCode = `p3_file_visitor_${suffix}`;
  const noPermRoleCode = `p3_file_none_${suffix}`;
  await ensureRole(ownerRoleCode, `p3-file-owner-${suffix}`, ['oa:file:query', 'oa:file:create']);
  await ensureRole(visitorRoleCode, `p3-file-visitor-${suffix}`, ['oa:file:query']);
  await ensureRole(noPermRoleCode, `p3-file-none-${suffix}`, []);
  const ownerUser = await ensureUserAt(`p3fileowner${suffix}`, [ownerRoleCode], { deptId: null });
  await ensureUserAt(`p3filevisitor${suffix}`, [visitorRoleCode], { deptId: null });
  await ensureUserAt(`p3filenone${suffix}`, [noPermRoleCode], { deptId: null });
  ownerToken = await loginAt(`p3fileowner${suffix}`, RUN_PASS);
  visitorToken = await loginAt(`p3filevisitor${suffix}`, RUN_PASS);
  noPermFileToken = await loginAt(`p3filenone${suffix}`, RUN_PASS);
  checkTrue('file callers are ready (owner id=' + ownerUser.id + ')', Boolean(ownerToken && visitorToken && noPermFileToken));

  check('the master storage is the database store (config id = 4)', '4', psql(
    'select id from infra_file_config where master = true and deleted = 0 limit 1'));

  const path = `${marker}-file.txt`;
  psql(`insert into infra_file_content(id, config_id, path, content, creator, create_time, updater,`
    + ` update_time, deleted) values (nextval('infra_file_content_seq'), 4, '${path}',`
    + ` convert_to('${marker} file bytes', 'UTF8'), '1', now(), '1', now(), 0)`);
  fileUrl = `${HOST}/admin-api/infra/file/4/get/${path}`;

  const node = await admin('/oa/file-node/create', {
    method: 'POST', token: ownerToken,
    body: { parentId: 0, type: 1, name: `${marker}-owner.txt`, url: fileUrl, size: 32 },
  });
  note('OA node create answer', JSON.stringify({ http: node.http, code: node.code, msg: node.msg }).slice(0, 160));
  check('the file owner can create an OA node', 0, node.code);
  if (node.code === 0) {
    ownerNodeId = Number(node.data);
    fileNodeIds.push(ownerNodeId);

    const ownerRead = await admin(`/oa/file-node/get?id=${ownerNodeId}`, { token: ownerToken });
    note('owner reads the node detail', JSON.stringify({
      http: ownerRead.http, code: ownerRead.code, level: ownerRead.data?.level, hasUrl: Boolean(ownerRead.data?.url),
    }).slice(0, 200));
    check('the owner gets the node detail', 0, ownerRead.code);
    checkTrue('the owner gets a downloadable level (>= 2)', Number(ownerRead.data?.level) >= 2);
    checkTrue('the owner gets a URL', Boolean(ownerRead.data?.url));

    const visitorRead = await admin(`/oa/file-node/get?id=${ownerNodeId}`, { token: visitorToken });
    note('query-only visitor reads the node', JSON.stringify({
      http: visitorRead.http, code: visitorRead.code, msg: visitorRead.msg, hasUrl: Boolean(visitorRead.data?.url),
    }).slice(0, 200));
    check('a query-only visitor is refused by the service', 1_054_230_003, visitorRead.code);
    check('the refused visitor gets no URL', true, !visitorRead.data?.url);

    const noPermRead = await admin(`/oa/file-node/get?id=${ownerNodeId}`, { token: noPermFileToken });
    note('no-permission caller reads the node', JSON.stringify({
      http: noPermRead.http, code: noPermRead.code, hasUrl: Boolean(noPermRead.data?.url),
    }).slice(0, 160));
    check('a caller without oa:file:query -> envelope 403', 403, noPermRead.code);
    check('the 403 carries no URL', true, !noPermRead.data?.url);

    const rawUrl = await fetch(fileUrl);
    const rawBytes = await rawUrl.text();
    note('raw infra URL answer', JSON.stringify({ http: rawUrl.status, bytes: rawBytes.length }).slice(0, 120));
    if (rawUrl.status === 200) {
      skip('a leaked URL is refused (403/404)',
        'DECLARED-BY-DESIGN — /infra/file/{configId}/get/** is @PermitAll; the URL is the credential. '
        + 'OA detail withholds it from callers without download rights (above), but a leaked URL still serves bytes');
    } else {
      check('a leaked URL is refused (403/404)', true, [403, 404].includes(rawUrl.status));
    }
  } else {
    unmetLine('file URL', `OA node create failed: ${node.code}`);
  }
}

// ── 5) idempotent replay · 幂等重放 ─────────────────────────────────────────────────────────────
console.log('== 5) idempotent replay ==');
let idemTaskId = '';
let idemInstanceId = '';
let idemKey = '';
let idemFirstData = null;
let replayMessageId = 0;
{
  const { definitionId } = await ensureDeployedModel(adminToken);
  idemInstanceId = await startInstance(bffToken, definitionId, `${marker}-idem`);
  instances.push({ id: idemInstanceId, token: bffToken });
  idemTaskId = taskOf(idemInstanceId);
  checkTrue('a real task exists for the idempotent action', idemTaskId !== '');

  idemKey = `${RUN}-approve-key`;
  const body = { action: 'approve', reason: 'p3 boundary idempotent approve' };
  const first = await bff(`/approvals/${idemTaskId}/actions`, {
    method: 'POST', token: bffToken, body, headers: { 'Idempotency-Key': idemKey },
  });
  idemFirstData = first.data;
  note('first BFF action', JSON.stringify({ http: first.http, code: first.code, data: first.data }).slice(0, 220));
  check('first BFF action succeeds', 0, first.code);
  check('first BFF action accepted', true, first.data?.accepted);
  check('first BFF action echoes the task', idemTaskId, first.data?.taskId);
  check('the task left act_ru_task', '', psql(`select id_ from act_ru_task where id_ = '${idemTaskId}'`));
  check('the instance ended', 'false', instanceRunning(idemInstanceId));
  const historyAfterFirst = Number(psql(
    `select count(*) from act_hi_taskinst where proc_inst_id_ = '${idemInstanceId}'`));
  check('the approval produced exactly one task history row', 1, historyAfterFirst);

  const replay = await bff(`/approvals/${idemTaskId}/actions`, {
    method: 'POST', token: bffToken, body, headers: { 'Idempotency-Key': idemKey },
  });
  note('same-key replay', JSON.stringify({ http: replay.http, code: replay.code, data: replay.data }).slice(0, 220));
  check('the replay succeeds', 0, replay.code);
  check('the replay returns the original result verbatim',
    JSON.stringify(idemFirstData), JSON.stringify(replay.data));
  check('the replay produced no second task history row', 1, Number(psql(
    `select count(*) from act_hi_taskinst where proc_inst_id_ = '${idemInstanceId}'`)));

  const different = await bff(`/approvals/${idemTaskId}/actions`, {
    method: 'POST', token: bffToken,
    body: { action: 'reject', reason: 'p3 boundary different body' },
    headers: { 'Idempotency-Key': idemKey },
  });
  note('same key, different body', JSON.stringify({
    http: different.http, code: different.code, msg: different.msg,
  }).slice(0, 200));
  check('same key with a different request is refused (envelope 1098000004)', 1_098_000_004, different.code);
  check('same key with a different request is refused with a literal HTTP 409', 409, different.http);

  // A second write endpoint, so the reading is not one endpoint's habit.
  // 第二个写端点，避免读数只是某一个端点的习惯。
  replayMessageId = seedMessage(bffUserId, `${marker}-read`);
  const readKey = `${RUN}-read-key`;
  const readFirst = await bff('/messages/read', {
    method: 'POST', token: bffToken, body: { ids: [replayMessageId] },
    headers: { 'Idempotency-Key': readKey },
  });
  note('first message-read', JSON.stringify({ http: readFirst.http, code: readFirst.code, data: readFirst.data }).slice(0, 180));
  check('first message-read succeeds', 0, readFirst.code);
  check('first message-read updated exactly one row', 1, readFirst.data?.updated);
  const readReplay = await bff('/messages/read', {
    method: 'POST', token: bffToken, body: { ids: [replayMessageId] },
    headers: { 'Idempotency-Key': readKey },
  });
  check('message-read replay returns the original result',
    JSON.stringify(readFirst.data), JSON.stringify(readReplay.data));
  const readDifferent = await bff('/messages/read', {
    method: 'POST', token: bffToken, body: { all: true },
    headers: { 'Idempotency-Key': readKey },
  });
  check('message-read same key with a different body is refused', 1_098_000_004, readDifferent.code);
  check('message-read same key with a different body is refused with a literal HTTP 409', 409, readDifferent.http);
  check('the message row is read in the database', 'true', psql(
    `select read_status::text from system_notify_message where id = ${replayMessageId}`));
  check('the message write did not create a second row', 1, Number(psql(
    `select count(*) from system_notify_message where template_content = '${marker}-read'`)));
}

// ── RED CONTROL ─────────────────────────────────────────────────────────────────────────────────
// ── 红跑对照 ────────────────────────────────────────────────────────────────────────────────────
//
// Each probe re-executes one green assertion under counter-evidence. The green expectation must not
// match the mutated reading; a match means the assertion is not falsifiable.
//
// 每个探针在反证下重跑一条绿色断言。绿色期望值必须与变异后的读数不同；相同说明那条断言不可证伪。
let redCaught = 0;
let redMissed = 0;
function redProbe(name, expected, got) {
  const turned = String(expected) !== String(got);
  console.log(`  ${turned ? 'RED-OK' : 'RED-MISS'} ${name} — green expects [${expected}], mutated reads [${got}]`);
  if (turned) redCaught += 1; else redMissed += 1;
}

if (RED_CONTROL) {
  console.log('== RED CONTROL ==');
  console.log('  note  the probes inject counter-evidence; this run is meant for a disposable stack');

  // 1) cross-tenant: plant a tenant-2 row under the tenant-1 username; the "empty by name" reading
  //    must stop being empty.
  // 1) 跨租户：在 tenant-2 下种一行同名用户；「按名为空」的读数必须不再为空。
  if (tenant2Token) {
    // Inserted straight into the tenant-2 schema so the probe does not depend on the tenant package
    // carrying `system:user:create`; the row is still a real tenant-2 user row the page will list.
    // 直接写进 tenant-2 的库，免得探针依赖租户套餐是否带 `system:user:create`；它仍是一行分页会列出的真用户。
    psql(`insert into system_users(id, username, password, nickname, remark, dept_id, post_ids, email,`
      + ` mobile, sex, avatar, status, login_ip, login_date, creator, create_time, updater, update_time,`
      + ` deleted, tenant_id) values ((select coalesce(max(id), 0) + 1 from system_users), '${objUsername}',`
      + ` 'not-a-login-hash', '${objUsername}', null, null, null, null, null, null, null, 0, null, null,`
      + ` '1', now(), null, now(), 0, ${tenant2Id})`);
    const redPage = await paged(`/system/user/page?pageSize=100&username=${objUsername}`, {
      token: tenant2Token, tenant: tenant2Id,
    });
    redProbe('cross-tenant · tenant-2 lists no tenant-1 user by name', 0, redPage.total);
  } else {
    redMissed += 1;
    console.log('  RED-MISS cross-tenant — no tenant-2 token was built');
  }

  // 2) cross-department: widen the role to ALL; department A must then see department B's user.
  // 2) 跨部门：把角色放宽到 ALL；A 部门必须于是看见 B 部门的用户。
  if (deptScopeRoleId) {
    await admin('/system/permission/assign-role-data-scope', {
      method: 'POST', token: adminToken,
      body: { roleId: deptScopeRoleId, dataScope: 1, dataScopeDeptIds: [] },
    });
    const widenedToken = await loginAt(deptAUsername, RUN_PASS);
    const widened = await paged('/system/user/page?pageSize=100', { token: widenedToken });
    const widenedIds = widened.list.map((u) => Number(u.id));
    redProbe('cross-department · A hides B\'s user', false, widenedIds.includes(deptBUserId));
    await admin('/system/permission/assign-role-data-scope', {
      method: 'POST', token: adminToken,
      body: { roleId: deptScopeRoleId, dataScope: 3, dataScopeDeptIds: [] },
    });
  } else {
    redMissed += 1;
    console.log('  RED-MISS cross-department — no data-scope role was built');
  }

  // 3) direct BFF: replay the no-token assertion through an authorized caller.
  // 3) 直连 BFF：把「无令牌」断言换成一个有权调用方重放。
  const redPolicy = await bff('/app/policy', { token: adminToken });
  redProbe('direct BFF · no token is refused with 401', 401, redPolicy.code);

  // 4) direct BFF action: replay the ordinary-user refusal through a permitted caller on a fresh task.
  // 4) 直连 BFF 动作：在一个新任务上，把普通用户被拒换成一个有权调用方重放。
  if (bffToken) {
    const { definitionId } = await ensureDeployedModel(adminToken);
    const redInstance = await startInstance(bffToken, definitionId, `${marker}-red-bff`);
    instances.push({ id: redInstance, token: bffToken });
    const redTask = taskOf(redInstance);
    const redAction = await bff(`/approvals/${redTask}/actions`, {
      method: 'POST', token: bffToken, body: { action: 'approve' },
      headers: { 'Idempotency-Key': `${RUN}-red-action` },
    });
    redProbe('direct BFF · an ordinary user is refused with 403', 403, redAction.code);
  } else {
    redMissed += 1;
    console.log('  RED-MISS direct BFF — no permitted BFF caller was built');
  }

  // 5) file URL: replay the query-only visitor refusal through the owner.
  // 5) 文件 URL：把「只有查询权被拒」换成熟属主重放。
  if (ownerNodeId && ownerToken) {
    const redRead = await admin(`/oa/file-node/get?id=${ownerNodeId}`, { token: ownerToken });
    redProbe('file URL · a query-only visitor is refused by the service', 1_054_230_003, redRead.code);
  } else {
    redMissed += 1;
    console.log('  RED-MISS file URL — no OA node was built');
  }

  // 6) idempotency, same key with a different body: use a different key, which must not produce the
  //    conflict answer.
  // 6) 幂等，同键不同请求：换一个键，就不该出现冲突答案。
  if (bffToken) {
    const { definitionId } = await ensureDeployedModel(adminToken);
    const redInstance2 = await startInstance(bffToken, definitionId, `${marker}-red-idem`);
    instances.push({ id: redInstance2, token: bffToken });
    const redTask2 = taskOf(redInstance2);
    const differentKey = await bff(`/approvals/${redTask2}/actions`, {
      method: 'POST', token: bffToken,
      body: { action: 'reject', reason: 'p3 boundary red different key' },
      headers: { 'Idempotency-Key': `${RUN}-red-different-key` },
    });
    redProbe('idempotency · same key with a different request is refused', 1_098_000_004, differentKey.code);
  } else {
    redMissed += 1;
    console.log('  RED-MISS idempotency — no permitted BFF caller was built');
  }

  // 7) idempotency, no second write: plant a duplicate message row; the count assertion must turn red.
  // 7) 幂等，不产生第二笔写：种一条重复消息行；计数断言必须转红。
  if (replayMessageId) {
    psql(`insert into system_notify_message(id, user_id, user_type, template_id, template_code,`
      + ` template_type, template_nickname, template_content, template_params, read_status, create_time,`
      + ` update_time, deleted, tenant_id) values (nextval('system_notify_message_seq'), ${bffUserId}, 2, 0,`
      + ` 'p3_boundary', 1, 'P3', '${marker}-read', '{}'::jsonb, true, now(), now(), 0, ${TENANT})`);
    redProbe('idempotency · the message write created no second row', 1, Number(psql(
      `select count(*) from system_notify_message where template_content = '${marker}-read'`)));
  } else {
    redMissed += 1;
    console.log('  RED-MISS idempotency — no message fixture was built');
  }

  console.log(`  RED CONTROL: caught=${redCaught} missed=${redMissed}`);
  runPutBack();
  console.log('\n== RED CONTROL summary ==');
  console.log(`  pass=${pass} fail=${fail} skip=${skipped} unmet=${unmet} redCaught=${redCaught} redMissed=${redMissed}`);
  process.exit(redCaught > 0 ? 1 : 2);
}

// ── summary · 汇总 ──────────────────────────────────────────────────────────────────────────────
console.log(`\n== summary ==  pass=${pass} fail=${fail} skip=${skipped} unmet=${unmet}`);
runPutBack();
if (fail > 0) {
  console.log('  an assertion failed — exit code 1');
  process.exit(1);
}
if (unmet > 0) {
  console.log('  a category could not be built (UNMET) — exit code 4; not reported as a pass');
  process.exit(4);
}
console.log('  every assertion passed (readings above; evidence level E3)');
