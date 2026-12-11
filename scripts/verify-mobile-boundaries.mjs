#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Re-runnable wire-boundary probe matrix for the mobile BFF and the two keelbase name-lookup endpoints.
//
//   node scripts/verify-mobile-boundaries.mjs --base-url http://127.0.0.1:48281 --token "$TOKEN"
//
// Every probe sends one request to a running host and prints PASS/FAIL with the expected and the observed
// status. Exit code 1 means at least one probe failed; 2 means the run could not start. Nothing here reads a
// database, writes a file, pushes or tags; the matrix is the same one a one-off real-stack run used on
// 2026-12-10 (`D:/Rain6fish/handoff/endpoint-fixes-e2e-1210.md`), made repeatable.
//
// Inputs:
//   --base-url <url>       host origin, e.g. http://127.0.0.1:48281        (env KEELBASE_BASE_URL)
//   --token <jwt>          access token of a user with bpm:task:query and
//                          bpm:task:update                               (env KEELBASE_TOKEN)
//   --tenant-id <id>       tenant header, default 1                      (env KEELBASE_TENANT_ID)
//   --task-id <id>         an existing todo task of that user; the real-task probes use it and
//                          never complete it                             (env KEELBASE_TASK_ID)
//   --seed-task            create a one-node BPM fixture and start one instance per real-task probe;
//                          the tasks are completed at the end unless --keep-task is given
//   --keep-task            leave tasks created by --seed-task open
//   --norole-token <jwt>   token of a user with no role, for the two F7 scope probes
//   --timeout-ms <ms>      per-request timeout, default 30000
//   --dry-run              print the matrix without sending anything; no token required
//   --help                 print this usage
//
// Prerequisites:
//   - The host must run a revision that contains the mobile input-boundary fixes (F1-F7), the reject-reason
//     truncation and the two name-lookup refusals. An older host fails those probes, which is the point.
//   - A real task is needed for the whitespace-reason probe and for the accepted 81-/2000-character reject
//     probes: the reason check runs inside the service, after the task lookup, so a fake task answers 404
//     before reaching it. Pass --task-id, pass --seed-task, or leave a pending todo; with none of these those
//     probes print SKIP.
//   - The accepted side of `messages/read` marks the named messages read, and an accepted real-task probe
//     completes that task. Run this against a disposable stack, not a shared one.
//   - No credential, no host and no database command is built in. Pass the token from the environment.
//
// ---
//
// 移动 BFF 与两条 keelbase 补名端点的可重跑线缆边界探针矩阵。
//
//   node scripts/verify-mobile-boundaries.mjs --base-url http://127.0.0.1:48281 --token "$TOKEN"
//
// 每条探针对运行中的宿主发一个请求，逐条打印 PASS/FAIL 与期望、实际状态。退出码 1 表示至少一条失败；
// 2 表示这次运行根本没能开始。本脚本不读数据库、不写文件、不推送、不打 tag；矩阵就是 2026-12-10
// 一次性真栈运行用过的那一套（`D:/Rain6fish/handoff/endpoint-fixes-e2e-1210.md`），这里把它固化成可重跑。
//
// 输入：
//   --base-url <url>       宿主源，例如 http://127.0.0.1:48281             （环境变量 KEELBASE_BASE_URL）
//   --token <jwt>          具备 bpm:task:query 与 bpm:task:update 的访问令牌（环境变量 KEELBASE_TOKEN）
//   --tenant-id <id>       租户请求头，默认 1                            （环境变量 KEELBASE_TENANT_ID）
//   --task-id <id>         该用户一条现有待办任务；真任务探针用它，且**绝不**办结它（环境变量 KEELBASE_TASK_ID）
//   --seed-task            建一个单节点 BPM 夹具，每条真任务探针起一个实例；结尾会办结这些任务，
//                          除非给了 --keep-task
//   --keep-task            保留 --seed-task 建出的任务
//   --norole-token <jwt>   无角色用户的令牌，供两条 F7 作用域探针使用
//   --timeout-ms <ms>      单请求超时，默认 30000
//   --dry-run              只打印矩阵、不发任何请求；不需要令牌
//   --help                 打印用法
//
// 前置条件：
//   - 宿主必须运行含移动端入参边界修复（F1–F7）、驳回理由截断与两条补名端点拒收的版本。旧宿主会让这些探针
//     失败，而这正是本脚本的用途。
//   - 纯空格理由探针与「81 / 2000 字符驳回放行」探针需要真任务：理由检查在服务层、任务查询之后，假任务会先答
//     404。给 --task-id、给 --seed-task，或留一条待办；三者都没有时这些探针打印 SKIP。
//   - `messages/read` 的放行侧会把点名的消息标为已读，真任务放行探针会办结该任务。请在一次性栈上跑，不要对着
//     共享宿主流。
//   - 脚本不内置任何凭据、地址或数据库命令；令牌从环境变量传。

import http from 'node:http';
import https from 'node:https';

const EXIT_PASS = 0;
const EXIT_PROBE_FAILED = 1;
const EXIT_SETUP_FAILED = 2;
const BODY_MAX = 1024 * 1024;

class NoTaskError extends Error {}
class FatalSetupError extends Error {}

const USAGE = `Usage / 用法:
  node scripts/verify-mobile-boundaries.mjs --base-url <url> --token <jwt> [options]

  --base-url <url>      host origin, e.g. http://127.0.0.1:48281   (env KEELBASE_BASE_URL)
  --token <jwt>         access token                                (env KEELBASE_TOKEN)
  --tenant-id <id>      tenant header, default 1                    (env KEELBASE_TENANT_ID)
  --task-id <id>        existing todo task for the real-task probes (env KEELBASE_TASK_ID)
  --seed-task           create and clean up a one-node BPM fixture for the real-task probes
  --keep-task           keep tasks created by --seed-task
  --norole-token <jwt>  role-less token for the two F7 scope probes
  --timeout-ms <ms>     per-request timeout, default 30000
  --dry-run             print the matrix without sending anything
  --help                this usage

  Exit / 退出码: 0 all pass, 1 at least one probe failed, 2 setup failed.`;

function parseArgs(argv) {
  const opts = {
    baseUrl: process.env.KEELBASE_BASE_URL,
    token: process.env.KEELBASE_TOKEN,
    tenantId: process.env.KEELBASE_TENANT_ID || '1',
    taskId: process.env.KEELBASE_TASK_ID,
    noroleToken: process.env.KEELBASE_NOROLE_TOKEN,
    seedTask: false,
    keepTask: false,
    dryRun: false,
    timeoutMs: 30_000,
  };
  const need = (i, flag) => {
    if (i + 1 >= argv.length) throw new Error(`${flag} needs a value`);
    return argv[i + 1];
  };
  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i];
    switch (arg) {
      case '--base-url': opts.baseUrl = need(i, arg); i += 1; break;
      case '--token': opts.token = need(i, arg); i += 1; break;
      case '--tenant-id': opts.tenantId = need(i, arg); i += 1; break;
      case '--task-id': opts.taskId = need(i, arg); i += 1; break;
      case '--norole-token': opts.noroleToken = need(i, arg); i += 1; break;
      case '--timeout-ms': {
        const value = Number(need(i, arg));
        if (!Number.isFinite(value) || value <= 0) throw new Error('--timeout-ms must be a positive number');
        opts.timeoutMs = value;
        i += 1;
        break;
      }
      case '--seed-task': opts.seedTask = true; break;
      case '--keep-task': opts.keepTask = true; break;
      case '--dry-run': opts.dryRun = true; break;
      case '--help': console.log(USAGE); process.exit(EXIT_PASS); break;
      default: throw new Error(`unknown argument: ${arg}`);
    }
  }
  if (opts.baseUrl) opts.baseUrl = opts.baseUrl.replace(/\/+$/, '');
  if (!opts.dryRun) {
    if (!opts.baseUrl) throw new Error('no host: pass --base-url or set KEELBASE_BASE_URL');
    if (!opts.token) throw new Error('no token: pass --token or set KEELBASE_TOKEN');
    try {
      const url = new URL(opts.baseUrl);
      if (url.protocol !== 'http:' && url.protocol !== 'https:') throw new Error('scheme');
    } catch {
      throw new Error(`--base-url is not an http(s) origin: ${opts.baseUrl}`);
    }
  }
  return opts;
}

function chunkedRequest(url, { method, headers, body, timeoutMs }) {
  return new Promise((resolve, reject) => {
    const lib = url.protocol === 'https:' ? https : http;
    const req = lib.request(url, { method, headers }, (res) => {
      const chunks = [];
      res.on('data', (chunk) => chunks.push(chunk));
      res.on('end', () => resolve({ status: res.statusCode, text: Buffer.concat(chunks).toString('utf8') }));
    });
    req.setTimeout(timeoutMs, () => req.destroy(new Error(`request timed out after ${timeoutMs} ms`)));
    req.on('error', reject);
    // No Content-Length: Node marks the request chunked, which is the path the body ceiling reads itself.
    // 不设 Content-Length：Node 会走块传输，正是正文上限自己读流的路径。
    for (let offset = 0; offset < body.length; offset += 8192) req.write(body.slice(offset, offset + 8192));
    req.end();
  });
}

async function request(opts, spec) {
  const url = new URL(`${opts.baseUrl}/admin-api${spec.path}`);
  const token = spec.token === null ? null : (spec.token ?? opts.token);
  const headers = {
    'tenant-id': opts.tenantId,
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(spec.body !== undefined || spec.rawBody !== undefined ? { 'Content-Type': 'application/json' } : {}),
    ...spec.headers,
  };
  let raw;
  if (spec.chunked) {
    raw = await chunkedRequest(url, {
      method: spec.method || 'GET', headers, body: spec.rawBody, timeoutMs: opts.timeoutMs,
    });
  } else {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), opts.timeoutMs);
    try {
      const response = await fetch(url, {
        method: spec.method || 'GET',
        headers,
        ...(spec.rawBody !== undefined ? { body: spec.rawBody }
          : spec.body !== undefined ? { body: JSON.stringify(spec.body) } : {}),
        signal: controller.signal,
      });
      raw = { status: response.status, text: await response.text() };
    } finally {
      clearTimeout(timer);
    }
  }
  let json = null;
  try { json = JSON.parse(raw.text); } catch { /* not an envelope */ }
  return { status: raw.status, code: json?.code, msg: json?.msg, json, text: raw.text };
}

const randomTag = () => Math.random().toString(16).slice(2, 10);
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

const counters = { pass: 0, fail: 0, skip: 0 };

function record(name, group, pass, detail) {
  counters[pass ? 'pass' : 'fail'] += 1;
  console.log(`${pass ? 'PASS' : 'FAIL'}  | ${group} | ${name} | ${detail}`);
}

function skip(name, group, reason) {
  counters.skip += 1;
  console.log(`SKIP  | ${group} | ${name} | ${reason}`);
}

const attachmentUrls = (count, length) => Array.from({ length: count }, (_, i) => {
  const prefix = `http://a/${i}/`;
  return prefix + 'x'.repeat(Math.max(0, length - prefix.length));
});
const mapOfSize = (count) => Object.fromEntries(Array.from({ length: count }, (_, i) => [`k${i}`, i]));
const assignees = (nodes, users, keyLength = 4) => Object.fromEntries(Array.from({ length: nodes }, (_, i) => [
  `n${String(i).padStart(keyLength, '0')}`, Array.from({ length: users }, () => '1'),
]));
const urlOfLength = (length) => 'http://' + 'a'.repeat(length - 'http://'.length);
const jsonBodyOfSize = (bytes) => {
  const head = '{"action":"approve","variables":{"pad":"';
  const tail = '"}}';
  return head + 'x'.repeat(bytes - Buffer.byteLength(head) - Buffer.byteLength(tail)) + tail;
};
const quote = (value) => encodeURIComponent(value);
const actionPath = (taskId) => `/mobile/v1/approvals/${encodeURIComponent(taskId)}/actions`;

async function main() {
  let opts;
  try {
    opts = parseArgs(process.argv.slice(2));
  } catch (error) {
    console.error(`FATAL ${error.message}\n\n${USAGE}`);
    process.exit(EXIT_SETUP_FAILED);
  }

  let seq = 0;
  const idem = (tag) => `mbound-${tag}-${Date.now()}-${seq++}`;
  const fakeTask = `no-such-task-${randomTag()}`;
  const seededTasks = [];

  // ---- fixture and task acquisition -------------------------------------------------------------
  let fixture = null;
  async function ensureFixture() {
    if (fixture) return fixture;
    const profile = await request(opts, { path: '/system/user/profile/get' });
    const userId = profile.json?.data?.id;
    if (profile.code !== 0 || userId === undefined || userId === null) {
      throw new FatalSetupError(`cannot read the signed-in user id: HTTP ${profile.status} code ${profile.code} ${profile.msg || ''}`);
    }
    const key = `mbound${Date.now()}${randomTag()}`;
    const bpmnXml = `<?xml version="1.0" encoding="UTF-8"?>
<definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
             xmlns:flowable="http://flowable.org/bpmn"
             targetNamespace="http://mbound.local/bpmn">
  <process id="${key}" name="boundary probe" isExecutable="true">
    <startEvent id="start"/>
    <sequenceFlow id="f1" sourceRef="start" targetRef="approve"/>
    <userTask id="approve" name="审批" flowable:candidateStrategy="30" flowable:candidateParam="${userId}"/>
    <sequenceFlow id="f2" sourceRef="approve" targetRef="end"/>
    <endEvent id="end"/>
  </process>
</definitions>`;
    const created = await request(opts, {
      method: 'POST', path: '/bpm/model/create',
      body: {
        key, name: 'boundary probe', category: '1', type: 10, formType: 20,
        formCustomCreatePath: '/mbound/create', formCustomViewPath: '/mbound/view',
        visible: true, managerUserIds: [userId], bpmnXml,
      },
    });
    if (created.code !== 0) throw new FatalSetupError(`model create failed: HTTP ${created.status} code ${created.code} ${created.msg || ''}`);
    const modelId = created.json?.data;
    const deployed = await request(opts, { method: 'POST', path: `/bpm/model/deploy?id=${quote(String(modelId))}` });
    if (deployed.code !== 0) throw new FatalSetupError(`model deploy failed: HTTP ${deployed.status} code ${deployed.code} ${deployed.msg || ''}`);
    const definitions = await request(opts, { path: '/bpm/process-definition/simple-list' });
    const definition = definitions.json?.data?.find((row) => row.key === key);
    if (!definition) throw new FatalSetupError('the deployed model is not in /bpm/process-definition/simple-list');
    fixture = { definitionId: String(definition.id), userId };
    return fixture;
  }

  async function seedTask() {
    const current = await ensureFixture();
    const instance = await request(opts, {
      method: 'POST', path: '/bpm/process-instance/create',
      body: { processDefinitionId: current.definitionId, variables: {} },
    });
    if (instance.code !== 0) throw new FatalSetupError(`process instance create failed: HTTP ${instance.status} code ${instance.code} ${instance.msg || ''}`);
    const processInstanceId = String(instance.json?.data);
    for (let attempt = 0; attempt < 10; attempt += 1) {
      const todo = await request(opts, { path: '/mobile/v1/approvals/todo?pageNo=1&pageSize=50' });
      const item = todo.json?.data?.list?.find((row) => String(row.processInstanceId) === processInstanceId);
      if (item) {
        seededTasks.push(item.taskId);
        return { taskId: item.taskId, processInstanceId };
      }
      await sleep(200);
    }
    throw new FatalSetupError(`the instance ${processInstanceId} did not appear in the todo list`);
  }

  let discoveredTask;
  let discoveryAttempted = false;
  async function acquireTask() {
    if (opts.taskId) return { taskId: opts.taskId, owned: false };
    if (opts.seedTask) { const seeded = await seedTask(); return { taskId: seeded.taskId, owned: true }; }
    if (!discoveryAttempted) {
      discoveryAttempted = true;
      const todo = await request(opts, { path: '/mobile/v1/approvals/todo?pageNo=1&pageSize=1' });
      discoveredTask = todo.json?.data?.list?.[0]?.taskId || null;
    }
    if (!discoveredTask) throw new NoTaskError('no pending task; pass --task-id or --seed-task, or leave one todo');
    return { taskId: discoveredTask, owned: false };
  }

  async function finishTask(taskId) {
    await request(opts, {
      method: 'POST', path: actionPath(taskId),
      headers: { 'Idempotency-Key': idem('cleanup') },
      body: { action: 'reject', reason: 'boundary probe cleanup' },
    });
  }

  const fake = (name, group, method, path, body, expect, describe, extra = {}) => ({
    name, group, method, path, body, expect, describe,
    req: () => ({ method, path, body, ...extra.req }),
    ...(extra.verify ? { verify: extra.verify } : {}),
  });
  const real = (name, group, describe, build, expect, extra = {}) => ({
    name, group, describe, expect,
    req: async () => {
      const task = await acquireTask();
      return { ...build(task.taskId), context: { taskId: task.taskId } };
    },
    ...(extra.verify ? { verify: extra.verify } : {}),
  });

  const probes = [];
  const add = (...list) => probes.push(...list);

  // ---- approvals: reason ------------------------------------------------------------------------
  add(
    fake('reason exactly 2000 accepted (validation)', 'approvals — reason', 'POST', actionPath(fakeTask),
      { action: 'approve', reason: 'x'.repeat(2000) }, { status: 404, code: 1098000008 },
      'POST actions reason=2000 chars -> 404 task-not-found (validation passed)',
      { req: { headers: { 'Idempotency-Key': idem('r2000') } } }),
    fake('reason 2001 refused', 'approvals — reason', 'POST', actionPath(fakeTask),
      { action: 'approve', reason: 'x'.repeat(2001) }, { status: 400, code: 400, message: /2000/ },
      'POST actions reason=2001 chars -> 400 (审批理由最长 2000)',
      { req: { headers: { 'Idempotency-Key': idem('r2001') } } }),
    real('reason 81 accepted on a real task (SMS truncation)', 'approvals — reason (real task)',
      'POST actions action=reject reason=81 chars -> 200 code 0 accepted',
      (taskId) => ({ method: 'POST', path: actionPath(taskId), headers: { 'Idempotency-Key': idem('r81') }, body: { action: 'reject', reason: 'x'.repeat(81) } }),
      { status: 200, code: 0 },
      { verify: (response) => [response.json?.data?.accepted === true, `accepted=${response.json?.data?.accepted}`] }),
    real('reason exactly 2000 accepted on a real task', 'approvals — reason (real task)',
      'POST actions action=reject reason=2000 chars -> 200 code 0 accepted',
      (taskId) => ({ method: 'POST', path: actionPath(taskId), headers: { 'Idempotency-Key': idem('r2000-real') }, body: { action: 'reject', reason: 'x'.repeat(2000) } }),
      { status: 200, code: 0 },
      { verify: (response) => [response.json?.data?.accepted === true, `accepted=${response.json?.data?.accepted}`] }),
    real('whitespace-only reject reason refused on a real task', 'approvals — reason (real task)',
      'POST actions action=reject reason="   " -> 400 code 1098000006, task still present',
      (taskId) => ({ method: 'POST', path: actionPath(taskId), headers: { 'Idempotency-Key': idem('ws') }, body: { action: 'reject', reason: '   ' } }),
      { status: 400, code: 1098000006 },
      {
        verify: async (response, context) => {
          const detail = await request(opts, { path: `/mobile/v1/approvals/${encodeURIComponent(context.taskId)}` });
          return [detail.status === 200 && detail.code === 0, `task detail HTTP ${detail.status}`];
        },
      }),
  );

  // ---- approvals: attachments -------------------------------------------------------------------
  add(
    fake('attachments 20 x 2048 accepted (validation)', 'approvals — attachments', 'POST', actionPath(fakeTask),
      { action: 'approve', attachments: attachmentUrls(20, 2048) }, { status: 404, code: 1098000008 },
      'POST actions attachments=20 x 2048 chars -> 404 task-not-found (validation passed)',
      { req: { headers: { 'Idempotency-Key': idem('att20') } } }),
    fake('attachments 21 refused', 'approvals — attachments', 'POST', actionPath(fakeTask),
      { action: 'approve', attachments: attachmentUrls(21, 2048) }, { status: 400, code: 400, message: /20/ },
      'POST actions attachments=21 -> 400 (附件最多 20 条)',
      { req: { headers: { 'Idempotency-Key': idem('att21') } } }),
    fake('attachment URL 2049 refused', 'approvals — attachments', 'POST', actionPath(fakeTask),
      { action: 'approve', attachments: [attachmentUrls(1, 2049)[0]] }, { status: 400, code: 400, message: /2048/ },
      'POST actions one attachment URL=2049 chars -> 400 (单个附件地址最长 2048)',
      { req: { headers: { 'Idempotency-Key': idem('att2049') } } }),
  );

  // ---- approvals: signPicUrl --------------------------------------------------------------------
  add(
    fake('signPicUrl 2048 accepted (validation)', 'approvals — signPicUrl', 'POST', actionPath(fakeTask),
      { action: 'approve', signPicUrl: urlOfLength(2048) }, { status: 404, code: 1098000008 },
      'POST actions signPicUrl=2048 chars -> 404 task-not-found (validation passed)',
      { req: { headers: { 'Idempotency-Key': idem('sign2048') } } }),
    fake('signPicUrl 2049 refused', 'approvals — signPicUrl', 'POST', actionPath(fakeTask),
      { action: 'approve', signPicUrl: urlOfLength(2049) }, { status: 400, code: 400, message: /2048/ },
      'POST actions signPicUrl=2049 chars -> 400 (签名图地址最长 2048)',
      { req: { headers: { 'Idempotency-Key': idem('sign2049') } } }),
    fake('signPicUrl non-URL refused', 'approvals — signPicUrl', 'POST', actionPath(fakeTask),
      { action: 'approve', signPicUrl: 'not-a-url' }, { status: 400, code: 400, message: /http/ },
      'POST actions signPicUrl=not-a-url -> 400 (must start with http:// or https://)',
      { req: { headers: { 'Idempotency-Key': idem('signbad') } } }),
  );

  // ---- approvals: variables ---------------------------------------------------------------------
  add(
    fake('variables 100 accepted (validation)', 'approvals — variables', 'POST', actionPath(fakeTask),
      { action: 'approve', variables: mapOfSize(100) }, { status: 404, code: 1098000008 },
      'POST actions variables=100 entries -> 404 task-not-found (validation passed)',
      { req: { headers: { 'Idempotency-Key': idem('var100') } } }),
    fake('variables 101 refused', 'approvals — variables', 'POST', actionPath(fakeTask),
      { action: 'approve', variables: mapOfSize(101) }, { status: 400, code: 400, message: /100/ },
      'POST actions variables=101 entries -> 400 (表单变量最多 100 项)',
      { req: { headers: { 'Idempotency-Key': idem('var101') } } }),
  );

  // ---- approvals: nextAssignees -----------------------------------------------------------------
  add(
    fake('nextAssignees 64 nodes x 64 users accepted (validation)', 'approvals — nextAssignees', 'POST', actionPath(fakeTask),
      { action: 'approve', nextAssignees: assignees(64, 64) }, { status: 404, code: 1098000008 },
      'POST actions nextAssignees=64 nodes x 64 users -> 404 task-not-found (validation passed)',
      { req: { headers: { 'Idempotency-Key': idem('next6464') } } }),
    fake('nextAssignees 65 nodes refused', 'approvals — nextAssignees', 'POST', actionPath(fakeTask),
      { action: 'approve', nextAssignees: assignees(65, 1) }, { status: 400, code: 400, message: /64/ },
      'POST actions nextAssignees=65 nodes -> 400 (下一节点最多 64 个)',
      { req: { headers: { 'Idempotency-Key': idem('next65n') } } }),
    fake('nextAssignees 65 users per node refused', 'approvals — nextAssignees', 'POST', actionPath(fakeTask),
      { action: 'approve', nextAssignees: assignees(1, 65) }, { status: 400, code: 400, message: /64/ },
      'POST actions nextAssignees=one node with 65 users -> 400 (每个节点最多 64 名审批人)',
      { req: { headers: { 'Idempotency-Key': idem('next65u') } } }),
    fake('nextAssignees 65-character node id refused', 'approvals — nextAssignees', 'POST', actionPath(fakeTask),
      { action: 'approve', nextAssignees: { [ 'n'.repeat(65) ]: ['1'] } }, { status: 400, code: 400, message: /64/ },
      'POST actions nextAssignees=one 65-char node id -> 400 (节点编号最长 64 个字符)',
      { req: { headers: { 'Idempotency-Key': idem('next65k') } } }),
  );

  // ---- approvals: assigneeUserId ----------------------------------------------------------------
  add(
    fake('assigneeUserId 64 accepted (validation)', 'approvals — assigneeUserId', 'POST', actionPath(fakeTask),
      { action: 'transfer', reason: 'x', assigneeUserId: '1'.repeat(64) }, { status: 404, code: 1098000008 },
      'POST actions transfer assigneeUserId=64 chars -> 404 task-not-found (validation passed)',
      { req: { headers: { 'Idempotency-Key': idem('uid64') } } }),
    fake('assigneeUserId 65 refused', 'approvals — assigneeUserId', 'POST', actionPath(fakeTask),
      { action: 'transfer', reason: 'x', assigneeUserId: '1'.repeat(65) }, { status: 400, code: 400, message: /64/ },
      'POST actions transfer assigneeUserId=65 chars -> 400 (转办目标用户编号最长 64 个字符)',
      { req: { headers: { 'Idempotency-Key': idem('uid65') } } }),
  );

  // ---- approvals: taskId and action -------------------------------------------------------------
  add(
    fake('taskId 64 characters accepted (GET)', 'approvals — taskId', 'GET', `/mobile/v1/approvals/${'a'.repeat(64)}`,
      undefined, { status: 404, code: 1098000008 },
      'GET approvals/{64 chars} -> 404 task-not-found (path length accepted)'),
    fake('taskId 65 characters refused (GET)', 'approvals — taskId', 'GET', `/mobile/v1/approvals/${'a'.repeat(65)}`,
      undefined, { status: 400, code: 400, message: /64/ },
      'GET approvals/{65 chars} -> 400 (任务编号最长 64 个字符)'),
    fake('taskId 65 characters refused (POST)', 'approvals — taskId', 'POST', actionPath('a'.repeat(65)),
      { action: 'approve' }, { status: 400, code: 400, message: /64/ },
      'POST approvals/{65 chars}/actions -> 400 (任务编号最长 64 个字符)',
      { req: { headers: { 'Idempotency-Key': idem('task65post') } } }),
    fake('illegal action refused', 'approvals — action', 'POST', actionPath(fakeTask),
      { action: 'delete', reason: 'x' }, { status: 400, code: 400, message: /approve/ },
      'POST actions action=delete -> 400 (审批动作只能是 approve、reject 或 transfer)',
      { req: { headers: { 'Idempotency-Key': idem('badaction') } } }),
  );

  // ---- approvals: body ceiling ------------------------------------------------------------------
  add(
    fake('body exactly 1 MiB accepted (validation)', 'approvals — body ceiling', 'POST', actionPath(fakeTask),
      undefined, { status: 404, code: 1098000008 },
      'POST actions body=1048576 bytes -> 404 task-not-found (ceiling accepted)',
      { req: { headers: { 'Idempotency-Key': idem('body1m') }, rawBody: jsonBodyOfSize(BODY_MAX) } }),
    fake('body 1 MiB + 1 byte refused', 'approvals — body ceiling', 'POST', actionPath(fakeTask),
      undefined, { status: 400, code: 400, message: /1048576/ },
      'POST actions body=1048577 bytes -> 400 (请求正文超过 1048576 字节上限)',
      { req: { headers: { 'Idempotency-Key': idem('body1m1') }, rawBody: jsonBodyOfSize(BODY_MAX + 1) } }),
    fake('body above 1 MiB refused', 'approvals — body ceiling', 'POST', actionPath(fakeTask),
      undefined, { status: 400, code: 400, message: /1048576/ },
      'POST actions body=1,100,000 bytes -> 400 (请求正文超过 1048576 字节上限)',
      { req: { headers: { 'Idempotency-Key': idem('bodybig') }, rawBody: jsonBodyOfSize(1_100_000) } }),
    fake('chunked body above 1 MiB refused', 'approvals — body ceiling', 'POST', actionPath(fakeTask),
      undefined, { status: 400, code: 400, message: /1048576/ },
      'POST actions chunked body=1 MiB + 4 KiB -> 400 (请求正文超过 1048576 字节上限)',
      { req: { headers: { 'Idempotency-Key': idem('bodychunk') }, rawBody: jsonBodyOfSize(BODY_MAX + 4096), chunked: true } }),
  );

  // ---- messages/read ----------------------------------------------------------------------------
  add(
    fake('missing Idempotency-Key refused', 'messages/read', 'POST', '/mobile/v1/messages/read',
      { ids: ['1'] }, { status: 400, code: 1098000001 },
      'POST messages/read without Idempotency-Key -> 400 code 1098000001'),
    fake('ids 201 refused', 'messages/read', 'POST', '/mobile/v1/messages/read',
      { ids: Array.from({ length: 201 }, () => '1') }, { status: 400, code: 400, message: /200/ },
      'POST messages/read ids=201 -> 400 (message id list bound)',
      { req: { headers: { 'Idempotency-Key': idem('read201') } } }),
    fake('ids + all refused', 'messages/read', 'POST', '/mobile/v1/messages/read',
      { ids: ['1'], all: true }, { status: 400, code: 1098000010 },
      'POST messages/read ids + all=true -> 400 code 1098000010',
      { req: { headers: { 'Idempotency-Key': idem('readboth') } } }),
    fake('neither ids nor all refused', 'messages/read', 'POST', '/mobile/v1/messages/read',
      {}, { status: 400, code: 1098000009 },
      'POST messages/read {} -> 400 code 1098000009',
      { req: { headers: { 'Idempotency-Key': idem('readnone') } } }),
    fake('whitespace-only id refused', 'messages/read', 'POST', '/mobile/v1/messages/read',
      { ids: ['   '] }, { status: 400, code: 1098000011 },
      'POST messages/read ids=["   "] -> 400 code 1098000011',
      { req: { headers: { 'Idempotency-Key': idem('readws') } } }),
    fake('non-numeric id refused', 'messages/read', 'POST', '/mobile/v1/messages/read',
      { ids: ['abc'] }, { status: 400, code: 1098000011 },
      'POST messages/read ids=["abc"] -> 400 code 1098000011',
      { req: { headers: { 'Idempotency-Key': idem('readabc') } } }),
    fake('exactly 200 ids accepted', 'messages/read', 'POST', '/mobile/v1/messages/read',
      { ids: Array.from({ length: 200 }, () => '1') }, { status: 200, code: 0 },
      'POST messages/read ids=200 -> 200 code 0 (marks the named messages read)',
      { req: { headers: { 'Idempotency-Key': idem('read200') } } }),
  );

  // ---- keelbase name lookup ---------------------------------------------------------------------
  add(
    fake('caller-names malformed id refused', 'name lookup — caller-names', 'GET',
      `/keelbase/caller-names?ids=${quote('abc')}`, undefined, { status: 400, code: 400 },
      'GET caller-names?ids=abc -> 400 (ids must be positive decimal, <=18 digits)'),
    fake('caller-names malformed piece in a batch refused', 'name lookup — caller-names', 'GET',
      `/keelbase/caller-names?ids=${quote('1,abc')}`, undefined, { status: 400, code: 400 },
      'GET caller-names?ids=1,abc -> 400 (one malformed piece fails the batch)'),
    fake('caller-names zero id refused', 'name lookup — caller-names', 'GET',
      `/keelbase/caller-names?ids=${quote('0')}`, undefined, { status: 400, code: 400 },
      'GET caller-names?ids=0 -> 400 (ids must be positive)'),
    fake('caller-names 19-digit id refused', 'name lookup — caller-names', 'GET',
      `/keelbase/caller-names?ids=${quote('1'.repeat(19))}`, undefined, { status: 400, code: 400 },
      'GET caller-names?ids=19 digits -> 400 (ids must be <=18 digits)'),
    fake('caller-names valid id accepted', 'name lookup — caller-names', 'GET',
      `/keelbase/caller-names?ids=${quote('1')}`, undefined, { status: 200, code: 0 },
      'GET caller-names?ids=1 -> 200 code 0'),
    fake('record-names missing colon refused', 'name lookup — record-names', 'GET',
      `/keelbase/record-names?refs=${quote('crm_customer')}`, undefined, { status: 400, code: 400 },
      'GET record-names?refs=crm_customer -> 400 (shape is type:key)'),
    fake('record-names non-numeric key refused', 'name lookup — record-names', 'GET',
      `/keelbase/record-names?refs=${quote('crm_customer:abc')}`, undefined, { status: 400, code: 400 },
      'GET record-names?refs=crm_customer:abc -> 400 (key must be positive decimal)'),
    fake('record-names uppercase type refused', 'name lookup — record-names', 'GET',
      `/keelbase/record-names?refs=${quote('CRM_CUSTOMER:1')}`, undefined, { status: 400, code: 400 },
      'GET record-names?refs=CRM_CUSTOMER:1 -> 400 (type must match [a-z][a-z0-9_]{0,63})'),
    fake('record-names 19-digit key refused', 'name lookup — record-names', 'GET',
      `/keelbase/record-names?refs=${quote(`crm_customer:${'1'.repeat(19)}`)}`, undefined, { status: 400, code: 400 },
      'GET record-names?refs=crm_customer:19 digits -> 400 (key must be <=18 digits)'),
    fake('record-names valid ref accepted', 'name lookup — record-names', 'GET',
      `/keelbase/record-names?refs=${quote('crm_customer:1')}`, undefined, { status: 200, code: 0 },
      'GET record-names?refs=crm_customer:1 -> 200 code 0'),
  );

  // ---- F7 scope, only with a role-less token ----------------------------------------------------
  const noRoleSkip = opts.noroleToken ? undefined : 'no --norole-token';
  add(
    {
      name: 'mobile @PreAuthorize denial is wire 403', group: 'F7 scope', skip: noRoleSkip,
      describe: 'POST mobile actions as a role-less user -> 403 wire status',
      req: () => ({
        method: 'POST', path: actionPath(fakeTask), token: opts.noroleToken,
        headers: { 'Idempotency-Key': idem('norole-mobile') }, body: { action: 'approve' },
      }),
      expect: { status: 403, code: 403 },
    },
    {
      name: 'console denial keeps 200 + envelope 403', group: 'F7 scope', skip: noRoleSkip,
      describe: 'GET /system/user/page as a role-less user -> HTTP 200, envelope 403',
      req: () => ({ path: '/system/user/page?pageNo=1&pageSize=10', token: opts.noroleToken }),
      expect: { status: 200, code: 403 },
    },
  );

  // ---- dry run ----------------------------------------------------------------------------------
  if (opts.dryRun) {
    for (const probe of probes) {
      const target = probe.skip ? 'SKIP' : 'DRY';
      const skipNote = probe.skip ? ` (${probe.skip})` : '';
      const want = `HTTP ${probe.expect.status}`
        + (probe.expect.code !== undefined ? ` code ${probe.expect.code}` : '')
        + (probe.expect.message ? ` msg /${probe.expect.message.source}/` : '');
      console.log(`${target} | ${probe.group} | ${probe.name} | ${probe.describe} | want ${want}${skipNote}`);
    }
    console.log(`\nDRY-RUN total=${probes.length} (no request was sent)`);
    return EXIT_PASS;
  }

  // ---- run --------------------------------------------------------------------------------------
  console.log(`# host=${opts.baseUrl}, tenant=${opts.tenantId}, real-task mode=`
    + `${opts.taskId ? 'task-id' : opts.seedTask ? 'seed-task' : 'discovered todo'}`);
  if (opts.seedTask) {
    try {
      await ensureFixture();
    } catch (error) {
      console.error(`FATAL ${error.message}`);
      return EXIT_SETUP_FAILED;
    }
  }

  try {
    for (const probe of probes) {
      if (probe.skip) { skip(probe.name, probe.group, probe.skip); continue; }
      let spec;
      try {
        spec = typeof probe.req === 'function' ? await probe.req() : probe.req;
      } catch (error) {
        if (error instanceof NoTaskError) { skip(probe.name, probe.group, error.message); continue; }
        record(probe.name, probe.group, false, `could not build the request: ${error.message}`);
        continue;
      }
      let response;
      try {
        response = await request(opts, spec);
      } catch (error) {
        record(probe.name, probe.group, false, `request failed: ${error.message}`);
        continue;
      }
      const want = `want HTTP ${probe.expect.status}`
        + (probe.expect.code !== undefined ? ` code ${probe.expect.code}` : '')
        + (probe.expect.message ? ` msg /${probe.expect.message.source}/` : '');
      let pass = response.status === probe.expect.status
        && (probe.expect.code === undefined || response.code === probe.expect.code);
      if (pass && probe.expect.message) pass = probe.expect.message.test(response.msg || '');
      let extra = response.msg ? ` msg="${response.msg}"` : '';
      if (pass && probe.verify) {
        try {
          const [verified, detail] = await probe.verify(response, spec.context || {});
          pass = verified;
          if (detail) extra += `, ${detail}`;
        } catch (error) {
          pass = false;
          extra += `, verify failed: ${error.message}`;
        }
      }
      record(probe.name, probe.group, pass,
        `${want}; got HTTP ${response.status}`
        + (response.code !== undefined ? ` code ${response.code}` : '') + extra);
    }
  } finally {
    if (seededTasks.length && !opts.keepTask) {
      for (const taskId of seededTasks) {
        try { await finishTask(taskId); } catch { /* the task may already be completed */ }
      }
      console.log(`cleanup: completed ${seededTasks.length} seeded task(s)`);
    } else if (seededTasks.length) {
      console.log(`cleanup skipped (--keep-task): ${seededTasks.length} seeded task(s) left open`);
    }
  }

  console.log(`\nSUMMARY pass=${counters.pass} fail=${counters.fail} skip=${counters.skip} `
    + `total=${probes.length}`);
  if (counters.fail > 0) return EXIT_PROBE_FAILED;
  if (counters.skip > 0 && counters.skip === probes.length) {
    console.error('every probe was skipped; nothing was verified');
    return EXIT_SETUP_FAILED;
  }
  return EXIT_PASS;
}

main()
  .then((code) => { process.exitCode = code; })
  .catch((error) => {
    console.error(`FATAL ${error.stack || error.message}`);
    process.exitCode = EXIT_SETUP_FAILED;
  });
