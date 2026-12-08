#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Real-stack verification for the mobile BFF: policy, home, approvals (todo/detail/actions), messages
// (list/read), and the read-only org directory. It logs in as the seeded administrator, deploys a real
// one-user-task BPMN model through the module's own REST, starts real instances, seeds real
// `system_notify_message` rows, and then reads every endpoint over HTTP.
//
//   bash scripts/dev-up.sh up --no-ui          # a running stack
//   node scripts/run-mobile-bff-scenarios.mjs
//
// Overrides: HOST_URL (default http://127.0.0.1:48191), TENANT_ID, PG_CONTAINER, PG_DB.
// Everything it creates is marked with this run's id; messages are removed at the end. BPM instances
// are completed by the actions under test (approve/reject) or cancelled at the end (transfer).
//
// 移动 BFF 的真栈验证：policy、home、审批（待办/详情/动作）、站内信（列表/已读）与只读通讯录。
// 它以种子管理员登录，经模块自己的 REST 部署一个真的单用户任务 BPMN 模型、起真实例、种真实的
// `system_notify_message` 行，然后逐个端点走 HTTP。
//
//   bash scripts/dev-up.sh up --no-ui          # 一套跑着的栈
//   node scripts/run-mobile-bff-scenarios.mjs
//
// 可覆盖：HOST_URL（默认 http://127.0.0.1:48191）、TENANT_ID、PG_CONTAINER、PG_DB。
// 它造的东西都带本轮标记；站内信收尾删除。BPM 实例由被测动作走完（通过/驳回），或收尾撤回（转办）。
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { ADMIN_USER, resolveAdminPassword } from './admin-credential.mjs';

const HOST = process.env.HOST_URL || 'http://127.0.0.1:48191';
const TENANT = process.env.TENANT_ID || '1';
const PG = process.env.PG_CONTAINER || 'keelbase-yudao-pg';
const DB = process.env.PG_DB || 'ruoyi-vue-pro';
const MODEL_KEY = process.env.MOBILE_BFF_MODEL || 'mobileBffVerify';
const RUN = `mobile-bff-${Date.now()}`;

const psql = (sql) => execFileSync('docker', [
  'exec', '-i', '-e', 'PGPASSWORD=password', PG, 'psql', '-U', 'root', '-d', DB, '-tAc', sql,
], { encoding: 'utf8' }).trim();

// `insert ... returning` is followed by psql's “INSERT 0 1” status line; take the returned value only.
// `insert ... returning` 后面 psql 还会打一行「INSERT 0 1」状态；只取返回的值。
const psqlOne = (sql) => psql(sql).split(/\r?\n/)[0].trim();

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

// The local dev schema is upstream's main SQL, which has no `bpm_*` extension tables; the deploy seed
// skips `sql/keelbase-bpm.sql` on purpose. Load that idempotent file when the table is absent, so a
// fresh dev stack can still deploy the real BPM fixture this verification needs.
// 本地 dev schema 是上游主 SQL，不含 `bpm_*` 扩展表；部署清单刻意跳过 `sql/keelbase-bpm.sql`。
// 表不在时加载这份幂等文件，让新起的 dev 栈也能建出本验证需要的真实 BPM 夹具。
function ensureBpmSchema() {
  const present = psql("select (to_regclass('bpm_process_definition_info') is not null)::text");
  if (present === 'true') {
    return;
  }
  console.log('  note  local schema lacks bpm extension tables; loading sql/keelbase-bpm.sql');
  execFileSync('docker', ['exec', '-i', '-e', 'PGPASSWORD=password', PG,
    'psql', '-U', 'root', '-d', DB, '-v', 'ON_ERROR_STOP=1'], {
    input: readFileSync(new URL('../sql/keelbase-bpm.sql', import.meta.url), 'utf8'),
    encoding: 'utf8',
  });
}

async function api(path, { method = 'GET', token, body, headers = {} } = {}) {
  const res = await fetch(`${HOST}/admin-api${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      'tenant-id': TENANT,
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  return { http: res.status, json: await res.json() };
}

let pass = 0;
let fail = 0;
const ok = (name) => { console.log(`  ok    ${name}`); pass += 1; };
const bad = (name, expected, got) => {
  console.log(`  FAIL  ${name} — expected [${expected}], got [${got}]`);
  fail += 1;
};
const check = (name, expected, got) => (String(expected) === String(got) ? ok(name) : bad(name, expected, got));
const checkTrue = (name, value) => (value ? ok(name) : bad(name, true, value));
const isIso = (value) => typeof value === 'string' && /T.*(Z|[+-]\d{2}:\d{2})$/.test(value);

const runningInstances = [];

async function startInstance(marker) {
  const created = await api('/bpm/process-instance/create', {
    method: 'POST', token,
    body: { processDefinitionId: definitionId, variables: { mobileBffRun: marker } },
  });
  if (created.json.code !== 0) throw new Error(`start instance(${marker}) -> ${created.json.code}: ${created.json.msg}`);
  const instanceId = String(created.json.data);
  runningInstances.push(instanceId);
  let taskId = '';
  for (let i = 0; i < 40 && !taskId; i += 1) {
    taskId = psql(`select id_ from act_ru_task where proc_inst_id_ = '${instanceId}'`);
    if (!taskId) await sleep(250);
  }
  if (!taskId) throw new Error(`instance ${instanceId} produced no task`);
  return { instanceId, taskId };
}

async function cancelInstance(instanceId) {
  const r = await api('/bpm/process-instance/cancel-by-start-user', {
    method: 'DELETE', token, body: { id: instanceId, reason: 'mobile BFF verification cleanup' },
  });
  return r.json.code;
}

const BPMN = '<?xml version="1.0" encoding="UTF-8"?>'
  + '<definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"'
  + ' xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"'
  + ' xmlns:flowable="http://flowable.org/bpmn" targetNamespace="http://keelbase.local/mobile">'
  + `<process id="${MODEL_KEY}" name="Mobile BFF Verify" isExecutable="true">`
  + '<startEvent id="start" name="Start"/>'
  + '<sequenceFlow id="f1" sourceRef="start" targetRef="review"/>'
  + '<userTask id="review" name="Review" flowable:assignee="${assignee}">'
  + '<extensionElements><flowable:candidateStrategy>36</flowable:candidateStrategy></extensionElements>'
  + '</userTask>'
  + '<sequenceFlow id="f2" sourceRef="review" targetRef="end"/>'
  + '<endEvent id="end" name="End"/>'
  + '</process></definitions>';

let token;
let definitionId;

try {
  console.log(`== mobile BFF real-stack verification (${RUN}) ==`);
  console.log(`host=${HOST} tenant=${TENANT} pg=${PG}/${DB}`);

  // ── 0) health + login / 健康与登录 ────────────────────────────────────────────────────────────
  console.log('== 0) health + login ==');
  const capabilities = await fetch(`${HOST}/app/capabilities`);
  check('/app/capabilities HTTP', 200, capabilities.status);
  const password = resolveAdminPassword(psql);
  const login = await api('/system/auth/login', { method: 'POST', body: { username: ADMIN_USER, password } });
  check('admin login code', 0, login.json.code);
  token = login.json.data?.accessToken;
  checkTrue('admin login token present', typeof token === 'string' && token.length > 0);

  // ── 1) fixture: BPM model + instances, notify rows / 夹具 ─────────────────────────────────────
  console.log('== 1) fixture ==');
  ensureBpmSchema();
  let modelId = psql(`select id_ from act_re_model where key_ = '${MODEL_KEY}' order by version_ desc limit 1`);
  if (!modelId) {
    const created = await api('/bpm/model/create', {
      method: 'POST', token,
      body: {
        key: MODEL_KEY, name: 'Mobile BFF Verify', category: '', type: 10, formType: 20,
        formCustomCreatePath: '/mobile/create', formCustomViewPath: '/mobile/view', visible: true,
        managerUserIds: [1], startUserIds: [], startDeptIds: [], bpmnXml: BPMN,
      },
    });
    check('create BPM model code', 0, created.json.code);
    modelId = created.json.data;
  }
  let deployment = psql(`select deployment_id_ from act_re_model where id_ = '${modelId}'`);
  if (!deployment) {
    const deployed = await api(`/bpm/model/deploy?id=${encodeURIComponent(modelId)}`, { method: 'POST', token });
    check('deploy BPM model code', 0, deployed.json.code);
    deployment = psql(`select deployment_id_ from act_re_model where id_ = '${modelId}'`);
  }
  definitionId = psql(`select id_ from act_re_procdef where key_ = '${MODEL_KEY}' order by version_ desc limit 1`);
  checkTrue('process definition id present', Boolean(definitionId));

  const messageIds = [];
  for (let i = 1; i <= 3; i += 1) {
    const id = psqlOne(`insert into system_notify_message (id, user_id, user_type, template_id, template_code, `
      + `template_nickname, template_content, template_type, template_params, read_status, creator, `
      + `create_time, updater, update_time, deleted, tenant_id) values `
      + `(nextval('system_notify_message_seq'), 1, 2, 0, 'mobile_bff_verify', 'verify', `
      + `'${RUN} message ${i}', 2, '{}', false, '1', now(), '1', now(), 0, 1) returning id`);
    messageIds.push(String(id));
  }
  check('seeded notify messages', 3, messageIds.length);

  const approveTarget = await startInstance(`${RUN}-approve`);
  const rejectTarget = await startInstance(`${RUN}-reject`);
  const transferTarget = await startInstance(`${RUN}-transfer`);
  checkTrue('three real BPM tasks created', Boolean(approveTarget.taskId && rejectTarget.taskId && transferTarget.taskId));

  // ── 2) policy / 应用策略 ─────────────────────────────────────────────────────────────────────
  console.log('== 2) GET /app/policy ==');
  const policy = await api('/mobile/v1/app/policy', { token });
  check('policy code', 0, policy.json.code);
  const policyData = policy.json.data || {};
  checkTrue('minSupportedVersion is a string', typeof policyData.minSupportedVersion === 'string');
  checkTrue('features is an object', policyData.features && typeof policyData.features === 'object');
  check('org feature is on', true, policyData.features?.org);
  checkTrue('serverTime is ISO 8601 with zone', isIso(policyData.serverTime));

  // ── 3) home / 首页聚合 ───────────────────────────────────────────────────────────────────────
  console.log('== 3) GET /home ==');
  const home = await api('/mobile/v1/home', { token });
  check('home code', 0, home.json.code);
  const homeData = home.json.data || {};
  checkTrue('todoCount >= 3', Number(homeData.todoCount) >= 3);
  checkTrue('unreadMessageCount >= 3', Number(homeData.unreadMessageCount) >= 3);
  checkTrue('degraded is an array', Array.isArray(homeData.degraded));
  checkTrue('home serverTime is ISO', isIso(homeData.serverTime));

  // ── 4) approvals todo + detail / 审批待办与详情 ──────────────────────────────────────────────
  console.log('== 4) GET /approvals/todo + detail ==');
  const todo = await api('/mobile/v1/approvals/todo?pageSize=50', { token });
  check('todo code', 0, todo.json.code);
  const todoIds = (todo.json.data?.list || []).map((row) => String(row.taskId));
  checkTrue('todo contains the approve task', todoIds.includes(approveTarget.taskId));
  checkTrue('todo contains the reject task', todoIds.includes(rejectTarget.taskId));
  checkTrue('todo contains the transfer task', todoIds.includes(transferTarget.taskId));
  checkTrue('todo pageSize echoed', todo.json.data?.pageSize === 50);
  checkTrue('todo item ids are strings', (todo.json.data?.list || []).every((row) => typeof row.taskId === 'string'));

  const detail = await api(`/mobile/v1/approvals/${approveTarget.taskId}`, { token });
  check('detail code', 0, detail.json.code);
  const detailData = detail.json.data || {};
  check('detail taskId', approveTarget.taskId, detailData.taskId);
  check('detail processInstanceId', approveTarget.instanceId, detailData.processInstanceId);
  checkTrue('detail actions include approve/reject/transfer',
    ['approve', 'reject', 'transfer'].every((a) => (detailData.actions || []).includes(a)));
  checkTrue('detail has processInstance', Boolean(detailData.processInstance?.id));
  checkTrue('detail history is an array', Array.isArray(detailData.history));
  checkTrue('detail serverTime is ISO', isIso(detailData.serverTime));
  checkTrue('detail form is present', detailData.form && typeof detailData.form === 'object');

  // ── 5) approval actions + idempotency / 审批动作与幂等 ────────────────────────────────────────
  console.log('== 5) POST /approvals/{taskId}/actions ==');
  const noKey = await api(`/mobile/v1/approvals/${approveTarget.taskId}/actions`, {
    method: 'POST', token, body: { action: 'approve' },
  });
  check('action without Idempotency-Key', 1098000001, noKey.json.code);

  const approveKey = `${RUN}-approve-key`;
  const approveBody = { action: 'approve', reason: 'mobile bff verification' };
  const approved = await api(`/mobile/v1/approvals/${approveTarget.taskId}/actions`, {
    method: 'POST', token, body: approveBody, headers: { 'Idempotency-Key': approveKey },
  });
  check('approve code', 0, approved.json.code);
  check('approve accepted', true, approved.json.data?.accepted);
  check('approve action echoed', 'approve', approved.json.data?.action);
  const replayed = await api(`/mobile/v1/approvals/${approveTarget.taskId}/actions`, {
    method: 'POST', token, body: approveBody, headers: { 'Idempotency-Key': approveKey },
  });
  check('approve replay code', 0, replayed.json.code);
  check('approve replay returns the same taskId', approved.json.data?.taskId, replayed.json.data?.taskId);
  check('approve replay returns the same accepted', approved.json.data?.accepted, replayed.json.data?.accepted);
  const reusedKey = await api(`/mobile/v1/approvals/${approveTarget.taskId}/actions`, {
    method: 'POST', token, body: { action: 'reject', reason: 'different body' },
    headers: { 'Idempotency-Key': approveKey },
  });
  check('same key with a different body is refused', 1098000004, reusedKey.json.code);
  check('approve task is gone from act_ru_task', '', psql(`select id_ from act_ru_task where id_ = '${approveTarget.taskId}'`));
  checkTrue('approve instance ended', psql(
    `select (end_time_ is not null)::text from act_hi_procinst where proc_inst_id_ = '${approveTarget.instanceId}'`) === 'true');

  const rejected = await api(`/mobile/v1/approvals/${rejectTarget.taskId}/actions`, {
    method: 'POST', token, body: { action: 'reject', reason: 'mobile bff verification reject' },
    headers: { 'Idempotency-Key': `${RUN}-reject-key` },
  });
  check('reject code', 0, rejected.json.code);
  check('reject accepted', true, rejected.json.data?.accepted);
  check('reject task is gone', '', psql(`select id_ from act_ru_task where id_ = '${rejectTarget.taskId}'`));

  const transferred = await api(`/mobile/v1/approvals/${transferTarget.taskId}/actions`, {
    method: 'POST', token,
    body: { action: 'transfer', reason: 'mobile bff verification transfer', assigneeUserId: '100' },
    headers: { 'Idempotency-Key': `${RUN}-transfer-key` },
  });
  check('transfer code', 0, transferred.json.code);
  check('transfer accepted', true, transferred.json.data?.accepted);
  check('transfer moved the task to user 100', '100',
    psql(`select assignee_ from act_ru_task where id_ = '${transferTarget.taskId}'`));

  const foreignDetail = await api(`/mobile/v1/approvals/${transferTarget.taskId}`, { token });
  check('a task transferred away is not readable', 1098000008, foreignDetail.json.code);
  const foreignAction = await api(`/mobile/v1/approvals/${transferTarget.taskId}/actions`, {
    method: 'POST', token, body: { action: 'approve' },
    headers: { 'Idempotency-Key': `${RUN}-foreign` },
  });
  check('a task transferred away is not actionable', 1098000008, foreignAction.json.code);

  // ── 6) messages list + read / 站内信列表与已读 ───────────────────────────────────────────────
  console.log('== 6) GET /messages + POST /messages/read ==');
  const unread = await api('/mobile/v1/messages?pageSize=50&readStatus=false', { token });
  check('messages code', 0, unread.json.code);
  const unreadIds = (unread.json.data?.list || []).map((row) => String(row.id));
  checkTrue('messages contain the seeded rows', messageIds.every((id) => unreadIds.includes(id)));
  const seeded = (unread.json.data?.list || []).find((row) => String(row.id) === messageIds[0]);
  checkTrue('message id is a string', typeof seeded?.id === 'string');
  check('message content carries the run marker', true, String(seeded?.content || '').includes(RUN));
  check('message readStatus starts false', false, seeded?.readStatus);
  checkTrue('message createTime is ISO', isIso(seeded?.createTime));

  const readNoKey = await api('/mobile/v1/messages/read', { method: 'POST', token, body: { ids: [messageIds[0]] } });
  check('read without Idempotency-Key', 1098000001, readNoKey.json.code);
  const readBoth = await api('/mobile/v1/messages/read', {
    method: 'POST', token, body: { ids: [messageIds[0]], all: true },
    headers: { 'Idempotency-Key': `${RUN}-read-both` },
  });
  check('read rejects ids + all', 1098000010, readBoth.json.code);
  const readEmpty = await api('/mobile/v1/messages/read', {
    method: 'POST', token, body: {}, headers: { 'Idempotency-Key': `${RUN}-read-empty` },
  });
  check('read requires a target', 1098000009, readEmpty.json.code);

  const readKey = `${RUN}-read-ids`;
  const readIds = await api('/mobile/v1/messages/read', {
    method: 'POST', token, body: { ids: [messageIds[0]] }, headers: { 'Idempotency-Key': readKey },
  });
  check('read ids code', 0, readIds.json.code);
  check('read ids updated', 1, readIds.json.data?.updated);
  const readReplay = await api('/mobile/v1/messages/read', {
    method: 'POST', token, body: { ids: [messageIds[0]] }, headers: { 'Idempotency-Key': readKey },
  });
  check('read replay returns the same updated', readIds.json.data?.updated, readReplay.json.data?.updated);
  const readReused = await api('/mobile/v1/messages/read', {
    method: 'POST', token, body: { all: true }, headers: { 'Idempotency-Key': readKey },
  });
  check('a read key reused for a different body is refused', 1098000004, readReused.json.code);
  check('message row is read in the database', 'true',
    psql(`select read_status::text from system_notify_message where id = '${messageIds[0]}'`));

  const readAll = await api('/mobile/v1/messages/read', {
    method: 'POST', token, body: { all: true }, headers: { 'Idempotency-Key': `${RUN}-read-all` },
  });
  check('read all code', 0, readAll.json.code);
  checkTrue('read all updated >= 1', Number(readAll.json.data?.updated) >= 1);
  check('all seeded rows read', '0',
    psql(`select count(*) from system_notify_message where id in (${messageIds.join(',')}) and read_status = false`));

  // ── 7) org tree + search / 通讯录树与搜索 ────────────────────────────────────────────────────
  console.log('== 7) GET /org/tree + /org/search ==');
  const tree = await api('/mobile/v1/org/tree', { token });
  check('org tree code', 0, tree.json.code);
  const treeText = JSON.stringify(tree.json.data || {});
  checkTrue('org tree has nodes', (tree.json.data?.list || []).length > 0);
  checkTrue('org tree exposes no phone/email', !treeText.includes('"phone"') && !treeText.includes('"email"'));
  check('org tree root id', '100', tree.json.data?.list?.[0]?.id);
  check('org tree truncated flag', false, tree.json.data?.truncated);

  // The directory searches by nickname, and the seeded administrator's nickname is **deployment data**:
  // upstream's `芋道源码` on a dev schema, `周敏` once the deploy seed's `keelbase-demo-accounts.sql` has
  // run. Pinning either literal makes the gate pass on the stack it was written on and fall over on the
  // other — CI found exactly that on 2026-12-07. Read it back and search for that.
  // 通讯录按昵称搜索，而种子管理员的昵称是**部署数据**：dev 的上游 schema 是「芋道源码」，部署种子跑过
  // `keelbase-demo-accounts.sql` 之后是「周敏」。钉死任何一个字面量，这道门就只在写它的那套栈上通过、
  // 在另一套上翻车——2026-12-07 的 CI 正是如此。把它读回来，按它搜。
  const adminNickname = psqlOne(
    `select nickname from system_users where id = 1 and tenant_id = ${Number(TENANT)} and deleted = 0`);
  const search = await api(`/mobile/v1/org/search?keyword=${encodeURIComponent(adminNickname)}&pageSize=50`, { token });
  check('org search code', 0, search.json.code);
  const searchList = search.json.data?.list || [];
  checkTrue('org search has users', searchList.length > 0);
  const adminRow = searchList.find((row) => String(row.userId) === '1');
  checkTrue('org search finds admin', Boolean(adminRow));
  check('admin mobile is masked', '188****0272', adminRow?.mobile);
  checkTrue('org search exposes no email', !JSON.stringify(searchList).includes('"email"'));
  checkTrue('org search exposes no username', !JSON.stringify(searchList).includes('"username"'));
  checkTrue('org search total is a number', typeof search.json.data?.total === 'number');

  const emptyKeyword = await api('/mobile/v1/org/search?keyword=', { token });
  check('org search empty keyword', 1098000012, emptyKeyword.json.code);
  const longKeyword = await api(`/mobile/v1/org/search?keyword=${'x'.repeat(51)}`, { token });
  check('org search long keyword', 1098000013, longKeyword.json.code);
  const secondPage = await api(`/mobile/v1/org/search?keyword=${encodeURIComponent(adminNickname)}&pageNo=2&pageSize=1`, { token });
  checkTrue('org search page size is clamped/echoed', (secondPage.json.data?.list || []).length <= 1);
} catch (error) {
  console.error(`  FATAL ${error.message}`);
  fail += 1;
} finally {
  // ── cleanup / 收尾 ────────────────────────────────────────────────────────────────────────────
  try {
    psql(`delete from system_notify_message where template_content like '${RUN}%'`);
  } catch (error) {
    console.error(`  note  message cleanup failed: ${error.message}`);
  }
  for (const instanceId of runningInstances) {
    try {
      const stillRunning = psql(
        `select (end_time_ is null)::text from act_hi_procinst where proc_inst_id_ = '${instanceId}'`);
      if (stillRunning === 'true') {
        const code = await cancelInstance(instanceId);
        console.log(`  note  cancelled ${instanceId} (code ${code})`);
      }
    } catch (error) {
      console.error(`  note  cancel ${instanceId} failed: ${error.message}`);
    }
  }
  console.log(`\n== result: ${pass} passed, ${fail} failed ==`);
  process.exit(fail === 0 ? 0 : 1);
}
