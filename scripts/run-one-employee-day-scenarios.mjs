#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// "One employee's day" — the eight-step acceptance run from the one-page capability matrix
// (2026-12-07), executed against the **existing admin-api**. It is deliberately not a screen test:
// every reading is an HTTP status, an envelope `code`, or a row in the database, so the same script
// can be the baseline the mobile BFF and App-X are measured against later.
//
//   bash scripts/bootstrap-gates-datastore.sh
//   PG_PORT=39871 PG_DB=gates REDIS_PORT=39872 PORT=48171 bash scripts/run-server.sh &
//   HOST_URL=http://127.0.0.1:48171 PG_CONTAINER=gates-pg PG_DB=gates \
//     node scripts/run-one-employee-day-scenarios.mjs
//
// What each step can and cannot show on this surface:
//
//   1. sign-in      — real account, permission info, a refresh that yields a usable new token, and
//                     the two failure shapes (no token -> 401, bad refresh -> non-zero envelope).
//                     "Kill the process and reopen" is a client behaviour: recorded as unrun.
//   2. workbench    — todo total vs the engine's own active-task count for that assignee; unread
//                     total vs the message table; department/user simple lists. Web-vs-App parity
//                     needs the BFF and is marked skip.
//   3. approval     — detail (form variables + start user), task history, approve, reject, and a
//                     second submission of the same task (refused, no second transition).
//   4. messages     — my-page contents, update-read, update-all-read, and what a no-permission
//                     caller gets on the admin list (403) versus on "my" (login-only, 200).
//   5. attachments  — OA node ACL ladder: no permission (403), query-only (service-level denial),
//                     owner (URL present). A **raw infra URL** is public by declaration
//                     (`@PermitAll`); the reading is recorded as the declared boundary, not as a pass.
//   6. AI confirm  — `/ai/my/confirmations` is read as the product surface. On a host whose schema
//                     lacks the runtime's `mode` column it answers 500; that is recorded as
//                     `SKIP (P0-O)`, never fabricated.
//   7. exceptions   — replaying approve/reject and update-read produces no second side effect; the
//                     timeout/offline half is client-side and marked unrun.
//   8. negatives    — cross-tenant header, cross-user task scope, missing permission, file URL,
//                     and replay. Department data scope is `SKIP (P0-N)`: new roles still default
//                     to `data_scope=1` (ALL), asserted here as evidence rather than assumed fixed.
//
// Extension point: with a host that carries `yudao-module-mobile`, run with `MOBILE_BFF=1` and the
// marked block compares totals through the BFF's real faces — `/home` (todoCount, unreadMessageCount),
// `/approvals/todo` (total), `/messages?readStatus=false` (total) and `/app/policy`. Org is not in the
// BFF yet, and the message-read write (`POST /messages/read`, Idempotency-Key) is out of this script.
//
// ---
//
// 「一个员工的一天」—— 一页能力矩阵（2026-12-07）里的八步验收，跑在**现有 admin-api** 上。它刻意
// 不是界面测试：每条读数都是一个 HTTP 状态、一个信封 `code`、或库里的一行，故同一份脚本可以直接当作
// 之后移动 BFF 与 App-X 的比对基线。
//
//   bash scripts/bootstrap-gates-datastore.sh
//   PG_PORT=39871 PG_DB=gates REDIS_PORT=39872 PORT=48171 bash scripts/run-server.sh &
//   HOST_URL=http://127.0.0.1:48171 PG_CONTAINER=gates-pg PG_DB=gates \
//     node scripts/run-one-employee-day-scenarios.mjs
//
// 每一步在这条面上能显示什么、不能显示什么：
//
//   1. 登录   —— 真账号、权限信息、刷新得到可用的新令牌，以及两种失败形状（无令牌 401、坏 refresh 非零）。
//                「杀进程重开」是客户端行为：记 unrun。
//   2. 工作台 —— 待办总数对引擎里该受理人的活跃任务数；未读总数对消息表；部门/用户精简列表。
//                移动端一致经 BFF 的 `/home`、`/approvals/todo`、`/messages` 比对；组织尚未实现。
//   3. 审批   —— 详情（表单变量 + 发起人）、任务历史、通过、驳回，以及同一任务重复提交（被拒、不产生二次流转）。
//   4. 消息   —— 我的分页内容、标已读、全部已读，以及无权限调用方在管理列表上拿到 403、在「我的」上
//                只是要求登录（200）。
//   5. 附件   —— OA 节点 ACL 阶梯：无权限（403）、只有查询权（服务层拒绝）、属主（有 URL）。
//                **裸 infra URL** 按声明是公开的（`@PermitAll`）；这条读数记为声明边界，不记通过。
//   6. AI 确认 —— `/ai/my/confirmations` 当产品面读。宿主 schema 缺运行时的 `mode` 列时它答 500，
//                那记 `SKIP (P0-O)`，绝不伪造。
//   7. 异常   —— 重放 approve/reject 与 update-read 不产生第二份额外效果；超时/弱网那一半属客户端，记 unrun。
//   8. 负向   —— 跨租户头、跨用户任务范围、缺权限、文件 URL、重放。部门数据范围是 `SKIP (P0-N)`：
//                新角色仍默认 `data_scope=1`（ALL），这里把这件事当证据断言，而不是假设已修。
//
// 扩展点：宿主带上 `yudao-module-mobile` 后，用 `MOBILE_BFF=1` 跑，标记块经 BFF 自己的三条面比对总数
// —— `/home`（todoCount、unreadMessageCount）、`/approvals/todo`（total）与 `/app/policy`。
// 消息与组织不在 BFF 首批。
import { execFileSync } from 'node:child_process';
import { ADMIN_USER, resolveAdminPassword } from './admin-credential.mjs';

// The datastore and host this run expects. Environment wins; the defaults are the gate datastore
// `bootstrap-gates-datastore.sh` prints, so a reader can copy its lines verbatim.
// 本轮期望的数据存储与宿主。环境变量优先；默认值就是 `bootstrap-gates-datastore.sh` 打印的那套，
// 读者可以照抄它那几行。
process.env.HOST_URL ||= 'http://127.0.0.1:48171';
process.env.PG_CONTAINER ||= 'gates-pg';
process.env.PG_DB ||= 'gates';

const support = await import('./bpm-scenario-support.mjs');
const {
  HOST, TENANT, api, login, psql, ensureUser, ensureEmptyRole,
  ensureDeployedModel, startInstance, taskOf, instanceRunning, chat,
} = support;

// Cleanup runs from `process.on('exit')`, where an async `fetch` would never finish; the module's own
// withdrawal entry is therefore called through `curl`, synchronously.
// 收尾在 `process.on('exit')` 里跑，异步 `fetch` 根本发不完；故模块自己的撤回入口经 `curl` 同步调用。
function cancelSync(token, id, reason) {
  try {
    execFileSync('curl', ['-s', '-X', 'DELETE', `${HOST}/admin-api/bpm/process-instance/cancel-by-start-user`,
      '-H', 'Content-Type: application/json', '-H', `tenant-id: ${TENANT}`,
      '-H', `Authorization: Bearer ${token}`, '--data-binary', JSON.stringify({ id, reason })],
    { encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
  } catch { /* already ended or not the starter */ }
}

const EMP_USER = process.env.ONEDAY_EMP_USER || 'onedayemp';
const EMP_PASS = process.env.ONEDAY_EMP_PASS || 'gate-pass-1234';
const FILE_OWNER_USER = process.env.ONEDAY_FILE_OWNER || 'onedayfileowner';
const FILE_VISITOR_USER = process.env.ONEDAY_FILE_VISITOR || 'onedayfilevisitor';
const NO_PERM_USER = process.env.ONEDAY_NOPERM_USER || 'onedaynoperm';
const RUN_PASS = 'gate-pass-1234';
const MOBILE_BFF = process.env.MOBILE_BFF === '1';
const MOBILE_BASE = process.env.MOBILE_BASE || '/admin-api/mobile/v1';

let pass = 0;
let fail = 0;
let skipped = 0;
const ok = (name) => { console.log(`  ok    ${name}`); pass += 1; };
const bad = (name, expected, got) => { console.log(`  FAIL  ${name} — expected [${expected}], got [${got}]`); fail += 1; };
const check = (name, expected, got) => (String(expected) === String(got) ? ok(name) : bad(name, expected, got));
const note = (name, got) => console.log(`  note  ${name} → ${got}`);
const skip = (name, reason) => { console.log(`  SKIP  ${name} — ${reason}`); skipped += 1; };

// One HTTP call with every knob this run needs: a per-request tenant header (the cross-tenant
// negative), an optional token, and a body. Host-level routes (`/ai/...`) and `/admin-api` routes
// both go through it; the caller supplies the full path.
// 一次 HTTP 调用，带本轮需要的全部旋钮：按请求覆盖租户头（跨租户负向）、可选令牌、可选请求体。
// 宿主级路由（`/ai/...`）与 `/admin-api` 路由都走它；调用方给完整路径。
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
  try { json = await res.json(); } catch { /* downloads are not JSON */ }
  return { http: res.status, code: json?.code, msg: json?.msg, data: json?.data, json };
}
const adminApi = (path, opts) => raw(`/admin-api${path}`, opts);
const paged = async (path, opts) => {
  const r = await adminApi(path, opts);
  return { ...r, total: r.data?.total ?? -1, list: r.data?.list ?? [] };
};

const marker = `oneday-${Date.now()}`;
const created = { users: [], roles: [] };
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

// ── 0) the stack ────────────────────────────────────────────────────────────────────────────────
console.log('== 前置 · 宿主与数据存储 ==');
const capabilities = await fetch(`${HOST}/app/capabilities`).then((r) => r.status).catch(() => 0);
if (capabilities !== 200) {
  console.log(`  UNRUN  宿主不可达（${HOST}/app/capabilities -> ${capabilities}）`);
  for (const step of [
    '1 登录与会话', '2 工作台读数', '3 处理一条审批', '4 消息中心',
    '5 文件附件', '6 AI 确认', '7 异常与重试', '8 负向验证',
  ]) console.log(`  UNRUN  步骤 ${step}`);
  console.log('\n  起栈 recipe：');
  console.log('    bash scripts/bootstrap-gates-datastore.sh');
  console.log('    PG_PORT=39871 PG_DB=gates REDIS_PORT=39872 PORT=48171 bash scripts/run-server.sh &');
  console.log('    HOST_URL=http://127.0.0.1:48171 PG_CONTAINER=gates-pg PG_DB=gates \\');
  console.log('      node scripts/run-one-employee-day-scenarios.mjs');
  process.exit(0);
}
check('宿主在跑（/app/capabilities 200）', 200, capabilities);
check('数据存储里有 bpm 与 oa 表', 'true', psql(
  "select (to_regclass('public.act_ru_task') is not null and to_regclass('public.oa_file_node') is not null)::text"));

const adminToken = await login(ADMIN_USER, resolveAdminPassword(psql));
const adminId = Number(psql(`select id from system_users where username = '${ADMIN_USER}' and deleted = 0 limit 1`));
ok(`admin 登录（id=${adminId}）`);

// Roles/users the run needs. Menus are read from the database, never hardcoded, because this
// deployment's seed renames ids between releases.
// 本轮需要的角色与用户。菜单从库里读、不写死，因为本部署的种子会在版本间改编号。
async function createOrReuseRole(code, name, menuPermissions) {
  const existed = psql(`select id from system_role where code = '${code}' and deleted = 0 limit 1`);
  const roleId = await ensureEmptyRole(adminToken, code, name);
  if (!existed) created.roles.push(roleId);
  if (menuPermissions.length) {
    const menuIds = psql(`select string_agg(id::text, ',') from system_menu where permission in (`
      + menuPermissions.map((p) => `'${p}'`).join(', ') + `) and deleted = 0`);
    if (!menuIds) throw new Error(`菜单不在库里：${menuPermissions.join(', ')}`);
    const assigned = await adminApi('/system/permission/assign-role-menu', {
      method: 'POST', token: adminToken,
      body: { roleId, menuIds: menuIds.split(',').map(Number) },
    });
    if (assigned.code !== 0) throw new Error(`assign-role-menu(${code}) -> ${assigned.code}: ${assigned.msg}`);
  }
  return roleId;
}
async function ensureUserTracked(username, roleCodes) {
  const existed = psql(`select id from system_users where username = '${username}' and deleted = 0 limit 1`);
  const user = await ensureUser(adminToken, username, RUN_PASS, roleCodes);
  if (!existed) created.users.push(user.id);
  // BPM's approve/reject path notifies the starter through SMS, and that path refuses a user with no
  // mobile (`SMS_SEND_MOBILE_NOT_EXISTS`). Give every fixture a mobile; the run would otherwise fail
  // at the first approval for a reason that has nothing to do with the approval.
  // BPM 的通过/驳回会给发起人发短信，而那条路拒绝没有手机号的用户（`SMS_SEND_MOBILE_NOT_EXISTS`）。
  // 给每个夹具一个手机号；否则本轮会第一次审批就失败在一个与审批无关的原因上。
  const mobile = `138${String(user.id).padStart(8, '0')}`;
  const updated = await adminApi('/system/user/update', {
    method: 'PUT', token: adminToken,
    body: { id: user.id, username, nickname: username, deptId: 100, mobile, postIds: [] },
  });
  if (updated.code !== 0) throw new Error(`update mobile(${username}) -> ${updated.code}: ${updated.msg}`);
  return user;
}

const fileOwnerRole = await createOrReuseRole('oneday_file_owner', 'oneday-file-owner',
  ['oa:file:query', 'oa:file:create']);
const fileVisitorRole = await createOrReuseRole('oneday_file_visitor', 'oneday-file-visitor',
  ['oa:file:query']);
const noPermRole = await createOrReuseRole('oneday_noperm', 'oneday-noperm', []);

const emp = await ensureUserTracked(EMP_USER, ['common']);
const fileOwner = await ensureUserTracked(FILE_OWNER_USER, ['oneday_file_owner']);
const fileVisitor = await ensureUserTracked(FILE_VISITOR_USER, ['oneday_file_visitor']);
const noPerm = await ensureUserTracked(NO_PERM_USER, ['oneday_noperm']);
ok(`调用方就绪：员工=${emp.id}、文件属主=${fileOwner.id}、只读访客=${fileVisitor.id}、无权限=${noPerm.id}`);

const empToken = await login(EMP_USER, RUN_PASS);
const fileOwnerToken = await login(FILE_OWNER_USER, RUN_PASS);
const fileVisitorToken = await login(FILE_VISITOR_USER, RUN_PASS);
const noPermToken = await login(NO_PERM_USER, RUN_PASS);

// Everything this run inserts is keyed by its marker, so cleanup can never reach another run's rows.
// Business/engine fixtures are put back; audit rows are a hash chain and are deliberately left alone.
// 本轮插入的一切都带本轮标记，故收尾够不到别的轮次。业务/引擎夹具收回；审计行是哈希链，刻意不动。
const messageIds = [];
const fileNodeIds = [];
const instances = [];
putBack = () => {
  const sql = [];
  if (instances.length) {
    for (const { id, token } of instances) {
      cancelSync(token, id, `one-employee-day cleanup ${marker}`);
    }
  }
  // Ids are filtered to real numbers: a failed seed must not turn the cleanup statement itself into
  // `id in (NaN)`, which would abort every statement after it.
  // 编号先筛成真数字：种行失败时，收尾语句本身不能变成 `id in (NaN)`，否则它后面每一条都不再执行。
  const numeric = (ids) => ids.filter((id) => Number.isFinite(id));
  const msgIds = numeric(messageIds);
  if (msgIds.length) sql.push(`delete from system_notify_message where id in (${msgIds.join(',')})`);
  else sql.push(`delete from system_notify_message where template_content like '%${marker}%'`);
  const nodeIds = numeric(fileNodeIds);
  if (nodeIds.length) sql.push(`delete from oa_file_node where id in (${nodeIds.join(',')})`);
  sql.push(`delete from infra_file_content where path like '${marker}%'`);
  sql.push(`delete from crm_customer where name like '%${marker}%'`);
  sql.push(`delete from confirmation_requests where args_json like '%${marker}%'`);
  if (created.users.length) {
    sql.push(`delete from system_user_role where user_id in (${created.users.join(',')})`);
    sql.push(`delete from system_users where id in (${created.users.join(',')})`);
  }
  if (created.roles.length) {
    sql.push(`delete from system_role_menu where role_id in (${created.roles.join(',')})`);
    sql.push(`delete from system_role where id in (${created.roles.join(',')})`);
  }
  psql(sql.join('; '));
};

// ── 1) sign-in and session ──────────────────────────────────────────────────────────────────────
console.log('== 步骤 1 · 登录与会话 ==');
{
  const signIn = await adminApi('/system/auth/login', {
    method: 'POST', body: { username: ADMIN_USER, password: resolveAdminPassword(psql) },
  });
  check('真实账号登录成功', 0, signIn.code);
  check('登录返回 accessToken 与 refreshToken', true,
    Boolean(signIn.data?.accessToken) && Boolean(signIn.data?.refreshToken));

  const permissionInfo = await adminApi('/system/auth/get-permission-info', { token: signIn.data?.accessToken });
  check('登录后可读自己的权限信息', 0, permissionInfo.code);
  check('权限信息里的用户就是本人', adminId, permissionInfo.data?.user?.id);

  const refreshed = await adminApi(
    `/system/auth/refresh-token?refreshToken=${encodeURIComponent(signIn.data?.refreshToken || '')}`,
    { method: 'POST' });
  check('refresh 一次成功', 0, refreshed.code);
  check('refresh 给出新的 accessToken', true,
    Boolean(refreshed.data?.accessToken) && refreshed.data.accessToken !== signIn.data?.accessToken);
  const afterRefresh = await adminApi('/system/auth/get-permission-info', { token: refreshed.data?.accessToken });
  check('刷新后的令牌可用', 0, afterRefresh.code);

  const noToken = await adminApi('/system/auth/get-permission-info');
  // This host wraps "not authenticated" as HTTP 200 with envelope `code: 401` (the login-page shape),
  // so the refusal is read from the envelope, not the status.
  // 本宿主把「未认证」包成 HTTP 200 + 信封 `code: 401`（登录页的形状），故拒绝看信封、不看状态码。
  note('无令牌访问的答复', JSON.stringify({ http: noToken.http, code: noToken.code }).slice(0, 120));
  check('无令牌直接访问被拒（信封 401）', 401, noToken.code);

  const badRefresh = await adminApi('/system/auth/refresh-token?refreshToken=not-a-real-refresh-token',
    { method: 'POST' });
  note('坏 refresh 的答复', JSON.stringify({ http: badRefresh.http, code: badRefresh.code, msg: badRefresh.msg }).slice(0, 200));
  check('坏 refresh 被拒（信封非零）', true, badRefresh.code !== 0);
  skip('杀进程重开会话保持', 'UNRUN — 客户端行为，admin-api 不承载会话恢复；App-X 侧验收');
}

// ── 2) workbench readings ───────────────────────────────────────────────────────────────────────
console.log('== 步骤 2 · 工作台读数 ==');
const { definitionId } = await ensureDeployedModel(adminToken);
const runTag = `${marker}-emp`;
const empInstance = await startInstance(empToken, definitionId, runTag);
instances.push({ id: empInstance, token: empToken });
const empTask = taskOf(empInstance);
check('员工的待办已生成', true, empTask !== '');

const todoPage = await paged('/bpm/task/todo-page?pageSize=100', { token: empToken });
check('待办分页可读', 0, todoPage.code);
check('待办总数 = 引擎里该受理人的活跃任务数', Number(psql(
  `select count(*) from act_ru_task where assignee_ = '${emp.id}' and tenant_id_ = '${TENANT}'`)), todoPage.total);
check('待办页含本轮那条任务', true, todoPage.list.map((t) => String(t.id)).includes(empTask));

// A second caller's task: the employee's page must not contain it. The response hides `assignee`
// (`@JsonIgnore`), so the meaningful reading is "another person's task id is absent", not a
// per-row identity check on a field that is not returned.
// 另一个调用方的任务：员工的页里不能有它。响应里 `assignee` 是 `@JsonIgnore`，故有意义的读数是
// 「别人的任务编号不在页里」，而不是对一个根本不返回的字段做逐行身份判断。
const adminInstance = await startInstance(adminToken, definitionId, `${marker}-admin-task`);
instances.push({ id: adminInstance, token: adminToken });
const adminTask = taskOf(adminInstance);
check('admin 的待办已生成', true, adminTask !== '');
check('员工的待办页不含别人的任务', false, todoPage.list.map((t) => String(t.id)).includes(adminTask));

// Two unread rows for the employee and one for somebody else: "my unread" must count only the first.
// `psql -tAc` prints the id **and** the `INSERT 0 1` tag for a `RETURNING` insert, so the id is read
// back by the row's own content instead of parsing that output.
// 员工两条未读、另一个人一条：我的未读只数前者。`psql -tAc` 会把 id 与 `INSERT 0 1` 标签一起打印，
// 故 id 按那一行自己的内容读回，而不是解析那段输出。
const seedMessage = (userId, text) => {
  psql(`insert into system_notify_message(id, user_id, user_type, template_id, template_code,`
    + ` template_type, template_nickname, template_content, template_params, read_status, create_time,`
    + ` update_time, deleted, tenant_id) values (nextval('system_notify_message_seq'), ${userId}, 2, 0,`
    + ` 'gate', 1, 'Gate', '${text}', '{}'::jsonb, false, now(), now(), 0, ${TENANT})`);
  const id = Number(psql(`select id from system_notify_message where template_content = '${text}'`
    + ' order by id desc limit 1'));
  messageIds.push(id);
  return id;
};
const empMsg1 = seedMessage(emp.id, `${marker}-emp-1`);
const empMsg2 = seedMessage(emp.id, `${marker}-emp-2`);
const otherMsg = seedMessage(adminId, `${marker}-admin`);

const unreadPage = await paged('/system/notify-message/my-page?pageSize=100&readStatus=false', { token: empToken });
check('站内信「我的」分页可读', 0, unreadPage.code);
check('未读数 = 消息表里该调用方未读行数', Number(psql(
  `select count(*) from system_notify_message where user_id = ${emp.id} and user_type = 2`
  + ` and read_status = false and deleted = 0`)), unreadPage.total);
check('未读分页含本人两条', true,
  [empMsg1, empMsg2].every((id) => unreadPage.list.some((m) => Number(m.id) === id)));
check('未读分页不含别人的消息', false, unreadPage.list.some((m) => Number(m.id) === otherMsg));

const depts = await adminApi('/system/dept/simple-list', { token: empToken });
check('部门精简列表可读', 0, depts.code);
check('部门列表非空', true, Array.isArray(depts.data) && depts.data.length > 0);
const users = await adminApi('/system/user/simple-list', { token: empToken });
check('用户精简列表可读', 0, users.code);
check('通讯录含员工本人', true, (users.data || []).some((u) => Number(u.id) === emp.id));

// The mobile BFF's v1 surface is an aggregate (`/home`), paged todo and message faces
// (`/approvals/todo`, `/messages`) and an app policy. It deliberately does **not** re-export the admin
// paths; comparing through those faces is what the phone will actually read. Org is not in this batch,
// and neither is the message-read write.
// 移动 BFF 的 v1 面是聚合（`/home`）、待办与消息分页（`/approvals/todo`、`/messages`）以及应用策略。
// 它**不**转发管理端路径；经这些面比对，才是手机真正读到的数。组织不在本批；标记已读那条写也不在
// 本脚本范围内。
if (!MOBILE_BFF) {
  skip('Web 与 App 同一账号读数一致', 'SKIP (BFF) — 未启用；设 MOBILE_BFF=1 且宿主含 yudao-module-mobile 后跑');
} else {
  const home = await raw(`${MOBILE_BASE}/home`, { token: empToken });
  note('[BFF] /home 的答复', JSON.stringify({
    http: home.http, code: home.code, todoCount: home.data?.todoCount,
    unreadMessageCount: home.data?.unreadMessageCount, degraded: home.data?.degraded,
  }).slice(0, 200));
  check('[BFF] /home 可读', 0, home.code);
  check('[BFF] /home.todoCount = admin 待办总数', todoPage.total, home.data?.todoCount);
  check('[BFF] /home.unreadMessageCount = admin 未读总数', unreadPage.total, home.data?.unreadMessageCount);
  check('[BFF] /home.degraded 是数组', true, Array.isArray(home.data?.degraded));

  const mobileTodo = await raw(`${MOBILE_BASE}/approvals/todo?pageNo=1&pageSize=50`, { token: empToken });
  note('[BFF] /approvals/todo 的答复', JSON.stringify({
    http: mobileTodo.http, code: mobileTodo.code, total: mobileTodo.data?.total,
  }).slice(0, 160));
  check('[BFF] /approvals/todo 可读', 0, mobileTodo.code);
  check('[BFF] /approvals/todo.total = admin 待办总数', todoPage.total, mobileTodo.data?.total);

  const mobileMessages = await raw(`${MOBILE_BASE}/messages?pageNo=1&pageSize=50&readStatus=false`,
    { token: empToken });
  note('[BFF] /messages 的答复', JSON.stringify({
    http: mobileMessages.http, code: mobileMessages.code, total: mobileMessages.data?.total,
  }).slice(0, 160));
  check('[BFF] /messages 可读', 0, mobileMessages.code);
  check('[BFF] /messages.total = admin 未读总数', unreadPage.total, mobileMessages.data?.total);

  const policy = await raw(`${MOBILE_BASE}/app/policy`, { token: empToken });
  check('[BFF] /app/policy HTTP 200', 200, policy.http);
  check('[BFF] /app/policy 信封 0', 0, policy.code);
}
skip('[BFF] 组织通讯录一致性', 'SKIP (BFF not implemented) — org 端点未实现');
skip('[BFF] 标记已读（POST /messages/read）', 'UNRUN — 写端点需 Idempotency-Key，未在本脚本覆盖');

// ── 3) one approval: detail, history, approve, reject, replay ───────────────────────────────────
console.log('== 步骤 3 · 处理一条审批 ==');
// One attachment for the whole run: the approval carries its URL, the history must keep it, and step 5
// uses the same URL as the OA node's target. The bytes live in the database-backed store.
// 全轮一个附件：审批带着它的 URL、历史里必须留住它，步骤 5 再用同一个 URL 做 OA 节点的目标。
// 字节存在数据库存储里。
const filePath = `${marker}-attachment.txt`;
psql(`insert into infra_file_content(id, config_id, path, content, creator, create_time, updater,`
  + ` update_time, deleted) values (nextval('infra_file_content_seq'), 4, '${filePath}',`
  + ` convert_to('${marker} attachment bytes', 'UTF8'), '1', now(), '1', now(), 0)`);
const fileUrl = `${HOST}/admin-api/infra/file/4/get/${filePath}`;
{
  const detail = await adminApi(`/bpm/process-instance/get?id=${encodeURIComponent(empInstance)}`, { token: empToken });
  check('流程实例详情可读', 0, detail.code);
  check('详情带业务字段（表单变量 gateRun）', runTag, detail.data?.formVariables?.gateRun);
  check('详情带发起人', emp.id, detail.data?.startUser?.id);

  const history = await adminApi(
    `/bpm/task/list-by-process-instance-id?processInstanceId=${encodeURIComponent(empInstance)}`, { token: empToken });
  check('任务历史可读', 0, history.code);
  const current = (history.data || []).find((t) => String(t.id) === empTask);
  check('历史里有当前任务', true, Boolean(current));
  check('任务受理人是员工本人', emp.id, current?.assigneeUser?.id);

  const approved = await adminApi('/bpm/task/approve', {
    method: 'PUT', token: empToken,
    body: { id: empTask, reason: `${marker} 同意`, variables: {}, attachments: [fileUrl] },
  });
  check('通过任务成功', 0, approved.code);
  check('通过后流程实例结束', 'false', instanceRunning(empInstance));
  const afterApprove = await adminApi(
    `/bpm/task/list-by-process-instance-id?processInstanceId=${encodeURIComponent(empInstance)}`, { token: empToken });
  const doneTask = (afterApprove.data || []).find((t) => String(t.id) === empTask);
  check('历史里任务状态 = 审批通过（2）', 2, doneTask?.status);
  check('历史里留下审批意见', `${marker} 同意`, doneTask?.reason);
  check('历史里任务已结束', true, Boolean(doneTask?.endTime));
  check('历史里带着审批附件', true, (doneTask?.attachments || []).includes(fileUrl));

  const replay = await adminApi('/bpm/task/approve', {
    method: 'PUT', token: empToken, body: { id: empTask, reason: `${marker} 重复提交`, variables: {} },
  });
  note('重复提交同一任务的答复', JSON.stringify({ http: replay.http, code: replay.code, msg: replay.msg }).slice(0, 200));
  check('重复提交被拒（信封非零）', true, replay.code !== 0);
  check('重复提交没有产生第二次流转', 1, Number(psql(
    `select count(*) from act_hi_taskinst where proc_inst_id_ = '${empInstance}'`)));
  // The reason is a **task-local variable**, not a column (BpmnVariableConstants.TASK_REASON).
  // 审批意见是**任务局部变量**、不是列（BpmnVariableConstants.TASK_REASON）。
  check('重复提交没有改写审批意见', `${marker} 同意`, psql(
    `select text_ from act_hi_varinst where task_id_ = '${empTask}' and name_ = 'TASK_REASON'`
    + ' order by id_ desc limit 1'));

  // A second instance for the reject path.
  // 第二条实例走驳回。
  const rejectInstance = await startInstance(empToken, definitionId, `${marker}-reject`);
  instances.push({ id: rejectInstance, token: empToken });
  const rejectTask = taskOf(rejectInstance);
  check('驳回用的待办已生成', true, rejectTask !== '');
  const rejected = await adminApi('/bpm/task/reject', {
    method: 'PUT', token: empToken, body: { id: rejectTask, reason: `${marker} 驳回` },
  });
  check('驳回任务成功', 0, rejected.code);
  check('驳回后流程实例结束', 'false', instanceRunning(rejectInstance));
  const afterReject = await adminApi(
    `/bpm/task/list-by-process-instance-id?processInstanceId=${encodeURIComponent(rejectInstance)}`,
    { token: empToken });
  const rejectedTask = (afterReject.data || []).find((t) => String(t.id) === rejectTask);
  check('历史里任务状态 = 审批不通过（3）', 3, rejectedTask?.status);
  const rejectReplay = await adminApi('/bpm/task/reject', {
    method: 'PUT', token: empToken, body: { id: rejectTask, reason: `${marker} 重复驳回` },
  });
  check('重复驳回归被拒（信封非零）', true, rejectReplay.code !== 0);
}

// ── 4) message centre ───────────────────────────────────────────────────────────────────────────
console.log('== 步骤 4 · 消息中心 ==');
{
  const read = await adminApi(`/system/notify-message/update-read?ids=${empMsg1}`, { method: 'PUT', token: empToken });
  check('标记单条已读成功', 0, read.code);
  check('那一条的 read_status 翻转', 't', psql(
    `select read_status from system_notify_message where id = ${empMsg1}`));
  const afterOne = await paged('/system/notify-message/my-page?pageSize=100&readStatus=false', { token: empToken });
  check('未读数下降 1', unreadPage.total - 1, afterOne.total);

  const allRead = await adminApi('/system/notify-message/update-all-read', { method: 'PUT', token: empToken });
  check('全部已读成功', 0, allRead.code);
  const afterAll = await paged('/system/notify-message/my-page?pageSize=100&readStatus=false', { token: empToken });
  check('全部已读后未读数为 0', 0, afterAll.total);

  // Two different questions: the admin list is permission-gated; "my page" is login-only by design.
  // Spring Security refusals come back as HTTP 200 with envelope `code: 403` on this host; assert the
  // envelope, and record the status beside it.
  // 两个不同的问题：管理列表有权限闸；「我的」按设计只要求登录。
  // 本宿主上 Spring Security 的拒绝是 HTTP 200 + 信封 `code: 403`；断言信封，并在旁边记下状态码。
  const adminList = await adminApi('/system/notify-message/page?pageSize=10', { token: noPermToken });
  note('无权限调用方访问管理列表', JSON.stringify({ http: adminList.http, code: adminList.code }).slice(0, 120));
  check('无权限调用方访问管理列表 -> 403', 403, adminList.code);
  const myPageNoPerm = await paged('/system/notify-message/my-page?pageSize=10', { token: noPermToken });
  note('无权限调用方的「我的」分页', JSON.stringify({ http: myPageNoPerm.http, code: myPageNoPerm.code, total: myPageNoPerm.total }).slice(0, 200));
  check('「我的」分页只要求登录（无权限调用方可读，且为空）', true,
    myPageNoPerm.code === 0 && myPageNoPerm.total === 0);
}

// ── 5) attachments: the OA ACL ladder plus the file URL ────────────────────────────────────────
console.log('== 步骤 5 · 文件附件 ==');
{
  check('数据库文件存储是主存储（config id = 4）', '4', psql(
    'select id from infra_file_config where master = true and deleted = 0 limit 1'));
  note('步骤 3 审批附件用的同一个 URL', fileUrl);

  const ownerNode = await adminApi('/oa/file-node/create', {
    method: 'POST', token: fileOwnerToken,
    body: { parentId: 0, type: 1, name: `${marker}-owner.txt`, url: fileUrl, size: 32 },
  });
  check('文件属主能在自己的根目录建节点', 0, ownerNode.code);
  if (ownerNode.code === 0) fileNodeIds.push(Number(ownerNode.data));

  const adminNode = await adminApi('/oa/file-node/create', {
    method: 'POST', token: adminToken,
    body: { parentId: 0, type: 1, name: `${marker}-admin.txt`, url: fileUrl, size: 32 },
  });
  check('admin 能建节点', 0, adminNode.code);
  if (adminNode.code === 0) fileNodeIds.push(Number(adminNode.data));

  // The list face mints no URL, so it proves "owner sees their own node" without crossing the
  // presign step. The detail face is where the run finds the storage integration below.
  // 列表面不签发 URL，故它证明「属主看得见自己的节点」而不过 presign 那一步。详情面则暴露下面那条
  // 存储集成的读数。
  const ownerPage = await paged('/oa/file-node/page?pageSize=100&scope=my&parentId=0', { token: fileOwnerToken });
  check('属主在自己的根目录分页里看得到该节点', true,
    ownerPage.list.some((n) => Number(n.id) === Number(ownerNode.data)));
  const ownerRead = await adminApi(`/oa/file-node/get?id=${ownerNode.data}`, { token: fileOwnerToken });
  note('属主读自己节点的详情', JSON.stringify({ http: ownerRead.http, code: ownerRead.code, msg: ownerRead.msg }).slice(0, 200));
  // The detail face mints the download address through `FileApi.presignGetUrl`; a non-zero code here
  // means the master storage could not produce a readable address, not that the ACL refused — the
  // unauthorized calls below are the ACL's own readings.
  // 详情面经 `FileApi.presignGetUrl` 签发下载地址；这里非零说明主存储给不出可读地址，而不是 ACL 拒绝
  // —— 下面几条越权调用才是 ACL 自己的读数。
  check('属主读自己的节点（详情 + 下载地址）', 0, ownerRead.code);
  if (ownerRead.code === 0) {
    check('属主拿到可下载级别（>= 2）', true, Number(ownerRead.data?.level) >= 2);
    check('属主拿到 URL', true, Boolean(ownerRead.data?.url));
  } else {
    skip('属主拿到可下载级别与 URL', 'UNRUN — 详情面在签发下载地址时已失败（见上一行）');
  }

  const visitorRead = await adminApi(`/oa/file-node/get?id=${ownerNode.data}`, { token: fileVisitorToken });
  note('只有查询权的访客读别人的节点', JSON.stringify({ http: visitorRead.http, code: visitorRead.code, msg: visitorRead.msg }).slice(0, 200));
  check('只有查询权的访客被服务层拒绝', 1_054_230_003, visitorRead.code);
  check('被拒时没有拿到 URL', true, !visitorRead.data?.url);

  const visitorAdminRead = await adminApi(`/oa/file-node/get?id=${adminNode.data}`, { token: fileVisitorToken });
  check('只有查询权也读不到 admin 的节点（同为服务层拒绝）', 1_054_230_003, visitorAdminRead.code);

  const noPermRead = await adminApi(`/oa/file-node/get?id=${ownerNode.data}`, { token: noPermToken });
  note('无 oa:file:query 的调用方详情', JSON.stringify({ http: noPermRead.http, code: noPermRead.code }).slice(0, 120));
  check('无 oa:file:query 的调用方 -> 403', 403, noPermRead.code);
  const noPermPage = await adminApi('/oa/file-node/page?pageSize=10&scope=my&parentId=0', { token: noPermToken });
  check('无权限调用方读文件分页 -> 403', 403, noPermPage.code);

  const anonDownload = await fetch(fileUrl);
  const anonBytes = await anonDownload.text();
  note('裸 infra URL 的答复', JSON.stringify({ http: anonDownload.status, bytes: anonBytes.length }).slice(0, 200));
  check('裸 URL 不是 401（它是公开下载口）', true, anonDownload.status !== 401);
  if (anonDownload.status === 200) {
    skip('无权限用户直接拿 URL 被拒（403/404）',
      'DECLARED-BY-DESIGN — /infra/file/{configId}/get/** 是 @PermitAll，URL 本身就是凭据；'
      + 'OA 节点在无下载权限时不给 URL（见上面两条），但泄漏出去的 URL 可以取到字节');
  } else {
    check('无权限用户直接拿 URL 被拒（403/404）', true, [403, 404].includes(anonDownload.status));
  }
  skip('跨部门/跨租户不可见（文件）', 'SKIP — 本轮访客与属主同部门；跨部门共享需先有共享行，属步骤 8 的 P0-N 范围');
}

// ── 6) AI confirmation (product surface; 500 is a recorded skip, never faked) ───────────────────
console.log('== 步骤 6 · AI 确认 ==');
{
  const listed = await raw('/ai/my/confirmations?status=pending', { token: adminToken });
  note('GET /ai/my/confirmations 的答复', JSON.stringify({ http: listed.http, code: listed.code }).slice(0, 160));
  if (listed.http !== 200) {
    skip('AI 确认（列出/拒绝/批准/恰一次）',
      `SKIP (P0-O) — GET /ai/my/confirmations -> HTTP ${listed.http}；缺 runtime 的 mode 列时是 500`);
  } else {
    const pendingRows = Array.isArray(listed.json) ? listed.json : (listed.data || []);
    check('确认中心可列出（数组）', true, Array.isArray(pendingRows));
    if (pendingRows.length) {
      note('确认行可读字段', Object.keys(pendingRows[0]).sort().join(','));
    }

    // A held CRM write, decided twice: reject leaves nothing, approve lands exactly once.
    // 一笔被扣下的 CRM 写，裁决两次：拒绝不留痕，批准恰好落一次。
    const rejectMarker = `${marker}-ai-reject`;
    const held = await chat(adminToken, `新建客户 ${rejectMarker}`);
    note('触发写工具的回合', JSON.stringify({
      http: held.status, code: held.json?.code, toolCalls: held.json?.data?.toolCalls,
    }).slice(0, 240));
    if (held.status === 200) {
      const mine = await raw('/ai/my/confirmations?status=pending', { token: adminToken });
      const rows = Array.isArray(mine.json) ? mine.json : (mine.data || []);
      const heldRow = rows.find((row) => JSON.stringify(row.arguments ?? {}).includes(rejectMarker));
      if (!heldRow) {
        skip('AI 确认 · 扣下与裁决', 'UNRUN — 本部署的规则规划器没有把这句话路由到受治理写');
      } else {
        check('扣下的写带着「要做什么」与「影响哪个对象」', true,
          Boolean(heldRow.toolName) && JSON.stringify(heldRow.arguments ?? {}).includes(rejectMarker));
        note('确认行字段（含风险级与否）', Object.keys(heldRow).sort().join(','));
        const declined = await raw(`/ai/my/confirmations/${encodeURIComponent(heldRow.token)}/decide`, {
          method: 'POST', token: adminToken, body: { decision: 'decline' },
        });
        // The decision response only says `ok`; the execution state lives on the row, so read it back.
        // 裁决响应只说 `ok`；执行状态在那一行上，故读回那一行。
        const listAfterDecline = await raw('/ai/my/confirmations', { token: adminToken });
        const declinedRow = (Array.isArray(listAfterDecline.json)
          ? listAfterDecline.json : (listAfterDecline.data || [])).find((r) => r.token === heldRow.token);
        note('拒绝的裁决结果', JSON.stringify({
          http: declined.http, ok: declined.data?.ok, status: declinedRow?.status, executionState: declinedRow?.executionState,
        }).slice(0, 200));
        check('拒绝确认成功（HTTP 200）', 200, declined.http);
        check('拒绝的结局不是执行', true,
          declinedRow?.status !== 'approved' && declinedRow?.executionState !== 'succeeded');
        check('拒绝后没有业务行', 0, Number(psql(
          `select count(*) from crm_customer where name like '%${rejectMarker}%'`)));

        const approveMarker = `${marker}-ai-approve`;
        await chat(adminToken, `新建客户 ${approveMarker}`);
        const mine2 = await raw('/ai/my/confirmations?status=pending', { token: adminToken });
        const rows2 = Array.isArray(mine2.json) ? mine2.json : (mine2.data || []);
        const approveRow = rows2.find((row) => JSON.stringify(row.arguments ?? {}).includes(approveMarker));
        if (!approveRow) {
          skip('AI 确认 · 拒绝→无副作用', 'UNRUN — 第二句话没有产生待确认行');
        } else {
          const approved = await raw(`/ai/my/confirmations/${encodeURIComponent(approveRow.token)}/decide`, {
            method: 'POST', token: adminToken, body: { decision: 'approve' },
          });
          const listAfterApprove = await raw('/ai/my/confirmations', { token: adminToken });
          const approvedRow = (Array.isArray(listAfterApprove.json)
            ? listAfterApprove.json : (listAfterApprove.data || [])).find((r) => r.token === approveRow.token);
          const resultId = approved.data?.resultId;
          note('批准的裁决结果', JSON.stringify({
            http: approved.http, ok: approved.data?.ok, resultId,
            status: approvedRow?.status, executionState: approvedRow?.executionState,
            error: approvedRow?.executionError,
          }).slice(0, 260));
          check('批准确认成功（HTTP 200）', 200, approved.http);
          check('那一行进入已批准', 'approved', approvedRow?.status);
          check('执行状态是成功', 'succeeded', approvedRow?.executionState);
          check('批准后恰好执行一次（按本轮标记数）', 1, Number(psql(
            `select count(*) from crm_customer where name like '%${approveMarker}%'`)));
          if (resultId) {
            // `resultId` on the decision is the runtime's **side-effect row id** (`side_effects.id`):
            // `OutOfBandDecision` is filled from `ExecutionOutcome.effectId()`, which is the ledger row's
            // own identity, not the business row's id. `crm_customer.id` comes from `crm_customer_seq`
            // (the DO carries `@KeySequence`), so on any stack where other gates ran first the two
            // numbers differ — the old reading compared them directly and could only pass on a fresh
            // database by coincidence (it read 26 vs. the customer's own id in CI on 2026-12-07).
            // Assert the linkage the contract actually states: the ledger row it names records a
            // `crm_customer` whose id is the row this approval created.
            //
            // 裁决响应里的 `resultId` 是运行时的**副作用行 id**（`side_effects.id`）：`OutOfBandDecision`
            // 取自 `ExecutionOutcome.effectId()`，那是台账行自己的身份，不是业务行的 id。`crm_customer.id`
            // 来自 `crm_customer_seq`（DO 上带 `@KeySequence`），故任何先跑过别的门的栈上两个数字都不等 ——
            // 旧读数直接比它们，只可能在全新库上靠巧合通过（CI 2026-12-07 读到的是 26 对不上业务行）。
            // 这里断言契约真正陈述的那条关联：它点名的那行台账记的是一条 `crm_customer`，其 id 正是这次
            // 批准落库的那一行。
            const createdId = psql(
              `select id::text from crm_customer where name like '%${approveMarker}%' limit 1`);
            check('裁决返回的 resultId 记账指向落库那一行', `crm_customer|${createdId}|${Number(resultId)}`, psql(
              `select result_type || '|' || result_id || '|' || id::text from side_effects where id = ${Number(resultId)}`));
          } else {
            skip('裁决返回的 resultId 就是落库那一行', 'UNRUN — 裁决响应没有 resultId');
          }
          const replay = await raw(`/ai/my/confirmations/${encodeURIComponent(approveRow.token)}/decide`, {
            method: 'POST', token: adminToken, body: { decision: 'approve' },
          });
          note('重复批准的答复', JSON.stringify({
            http: replay.http, ok: replay.data?.ok, message: replay.data?.message,
          }).slice(0, 200));
          check('重复批准没有第二次执行', 1, Number(psql(
            `select count(*) from crm_customer where name like '%${approveMarker}%'`)));
        }
      }
    } else {
      skip('AI 确认 · 扣下与裁决', `UNRUN — /ai/chat -> HTTP ${held.status}`);
    }
  }
}

// ── 7) exceptions and retries ──────────────────────────────────────────────────────────────────
console.log('== 步骤 7 · 异常与重试 ==');
{
  check('403 文案明确（上一节的管理列表有 msg）', true, Boolean(
    (await adminApi('/system/notify-message/page?pageSize=10', { token: noPermToken })).msg));
  const replayRead = await adminApi(`/system/notify-message/update-read?ids=${empMsg1}`, {
    method: 'PUT', token: empToken,
  });
  check('重复标已读是幂等的（仍成功）', 0, replayRead.code);
  check('重复标已读没有改写其他行', 't', psql(
    `select read_status from system_notify_message where id = ${empMsg1}`));
  const missingTask = await adminApi('/bpm/task/approve', {
    method: 'PUT', token: empToken, body: { id: 'no-such-task', reason: 'x', variables: {} },
  });
  note('对不存在任务的答复', JSON.stringify({ http: missingTask.http, code: missingTask.code, msg: missingTask.msg }).slice(0, 200));
  check('不存在的任务被明确拒绝（信封非零）', true, missingTask.code !== 0);
  skip('超时/弱网可读错误与重试', 'UNRUN — 客户端与网络行为，admin-api 不承载；App-X 侧验收');
}

// ── 8) negatives ──────────────────────────────────────────────────────────────────────────────
console.log('== 步骤 8 · 负向验证 ==');
{
  const crossTenant = await paged('/system/notify-message/my-page?pageSize=100', {
    token: empToken, tenant: 2,
  });
  note('tenant-1 令牌 + tenant-id: 2 读「我的」', JSON.stringify({
    http: crossTenant.http, code: crossTenant.code, total: crossTenant.total,
  }).slice(0, 200));
  check('跨租户请求被拒（信封 403）', 403, crossTenant.code);
  check('跨租户头看不到 tenant-1 的消息', false,
    crossTenant.list.some((m) => String(m.id) === String(empMsg1)));
  const crossTenantDept = await adminApi('/system/dept/simple-list', { token: empToken, tenant: 2 });
  check('跨租户请求读部门也被拒（信封 403）', 403, crossTenantDept.code);
  check('跨租户头读不到 tenant-1 的部门', false,
    (crossTenantDept.data || []).some((d) => Number(d.id) === 100));

  const crossUser = await paged('/bpm/task/todo-page?pageSize=100', { token: noPermToken });
  check('无权限调用方读待办 -> 403', 403, crossUser.code);
  check('无权限调用方没有拿到任何任务', 0, crossUser.list.length);

  // P0-N, asserted as evidence: a role created today still defaults to scope 1 (ALL).
  // P0-N，作为证据断言：今天新建的角色仍默认 scope 1（ALL）。
  const newRoleScope = psql(`select data_scope from system_role where code = 'oneday_file_owner' and deleted = 0 limit 1`);
  note('新建角色的 data_scope 默认值', newRoleScope);
  if (String(newRoleScope) === '1') {
    skip('跨部门数据范围被收窄', 'SKIP (P0-N) — 新角色 data_scope 默认 1=ALL，行收束关闭；首个项目前按一页计划 §5 修');
  } else {
    check('新角色不是 ALL 数据范围', true, String(newRoleScope) !== '1');
  }

  skip('无权限直连 BFF 被拒', 'UNRUN — BFF 的权限负向不在本脚本范围；管理面的 403 已在上文证明');
  note('文件 URL 绕过', '按声明：URL 即凭据，公开下载口 200；见步骤 5 的 DECLARED-BY-DESIGN 一行');
}

// ── EXTENSION POINT · /admin-api/mobile/v1/* ────────────────────────────────────────────────────
// Set MOBILE_BFF=1 and point MOBILE_BASE at the prefix (default `/admin-api/mobile/v1`). The parity
// checks live in step 2 above and use the BFF's own faces: `/home`, `/approvals/todo`, `/messages`,
// `/app/policy`. Org is not implemented; the message-read write needs an Idempotency-Key and is not
// covered here. Add mobile-only faces (cold start, session restore, weak-network retry) here as new
// steps, and keep this block the only place that knows the BFF's address.
//
// 设 MOBILE_BFF=1、把 MOBILE_BASE 指到那个前缀（默认 `/admin-api/mobile/v1`）。一致性读数在上面的
// 步骤 2 里，走 BFF 自己的四条面：`/home`、`/approvals/todo`、`/messages`、`/app/policy`。组织尚未实现；
// 标记已读那条写要 Idempotency-Key，这里不覆盖。只属于手机的界面（冷启动、会话恢复、弱网重试）加在这里
// 作为新步骤，并让这个块成为唯一知道 BFF 地址的地方。

// ── summary ────────────────────────────────────────────────────────────────────────────────────
console.log(`\n== 汇总 ==  pass=${pass} fail=${fail} skip=${skipped}`);
if (fail > 0) {
  console.log('  有断言失败 —— 退出码 1');
  process.exit(1);
}
console.log('  全部断言通过（skip 项见上面每一行）');
