#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Fixtures for `classifyKnowledgeRead` and `classifyKnowledgeGet`. The distinction this script exists for
// is the one the 2026-12-03 acceptance could not make — a framework header refusal (403 with
// "您无权访问该租户的数据") against a tenant-scoped row lookup that finds nothing. The two endpoints
// report the latter differently: `/search` answers 1041002000 知识库不存在, `/get` keeps its contract of
// `code 0 + data:null`; any non-null `data`, whatever the code, is a leak. The classifiers keep these
// apart, so they are tested without a stack. The negative fixtures below feed answers that carry another tenant's row
// and assert the gate's own `row-level` comparison fails, so "a leak turns the gate red" is executed,
// not assumed.
//
// Run: node --test scripts/run-ai1-tenant-b-scenarios.test.mjs
//
// ---
//
// 给 `classifyKnowledgeRead` 与 `classifyKnowledgeGet` 的夹具。本脚本存在的意义就是做 2026-12-03 验收
// 做不出的那个区分 —— 框架头校验拒绝（403 且话是「您无权访问该租户的数据」）对「按租户收窄的行查询查不到」。
// 后者两个端点的报法不同：`/search` 答 1041002000 知识库不存在，`/get` 保持它 `code 0 + data:null` 的契约；
// 任何带回非 null `data` 的应答无论 code 为何都算泄漏。把这几者分开的正是分类函数，故它们脱离栈被测。下面的负向夹具直接喂
// 「带他租户行」的应答，并断言门自己的 `row-level` 比较不成立，于是「真泄漏时门会红」这个方向是**执行过**的，
// 不是被假定的。
//
// 运行：node --test scripts/run-ai1-tenant-b-scenarios.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import { spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { classifyKnowledgeGet, classifyKnowledgeRead, sameSceneState } from './run-ai1-tenant-b-scenarios.mjs';

test('a successful read is ok', () => {
  assert.equal(classifyKnowledgeRead({ code: 0, data: { id: 1 } }), 'ok');
});

test('the framework header refusal is header-check, not row-level', () => {
  assert.equal(classifyKnowledgeRead({ code: 403, msg: '您无权访问该租户的数据' }), 'header-check');
});

test('a permission refusal that reuses 403 is not the header check', () => {
  assert.equal(classifyKnowledgeRead({ code: 403, msg: '没有该操作权限' }), 'other');
});

test('the tenant-scoped row lookup answers 1041002000 row-level', () => {
  assert.equal(classifyKnowledgeRead({ code: 1041002000, msg: '知识库不存在' }), 'row-level');
});

test('a search failure after the row lookup succeeded is other, not an isolation reading', () => {
  assert.equal(classifyKnowledgeRead({ code: 1041002002, msg: '向量检索失败：x' }), 'other');
});

test('/get answers code 0 with data:null when the tenant-scoped row lookup finds nothing — that is row-level', () => {
  assert.equal(classifyKnowledgeGet({ code: 0, data: null, msg: '' }), 'row-level');
  assert.equal(classifyKnowledgeGet({ code: 0 }), 'row-level');
});

test('/get answering code 0 with a row is a leak, and the gate expects row-level so it fails', () => {
  const got = classifyKnowledgeGet({ code: 0, data: { id: 9001, tenantId: 1 } });
  assert.equal(got, 'leak');
  assert.notEqual(got, 'row-level');
});

test('/get keeps the header refusal and the search-style refusal apart', () => {
  assert.equal(classifyKnowledgeGet({ code: 403, msg: '您无权访问该租户的数据' }), 'header-check');
  assert.equal(classifyKnowledgeGet({ code: 1041002000, msg: '知识库不存在' }), 'row-level');
});

test('an unreadable answer cannot be classified', () => {
  assert.equal(classifyKnowledgeRead(null), 'unreadable');
  assert.equal(classifyKnowledgeRead('nope'), 'unreadable');
});

// The "business state did not change" comparison: the tenant-1 row checksum, document count and vector
// chunk count must all match, and a missing snapshot is a failure rather than a pass.
// 「业务状态未变」的比对：tenant-1 行校验和、文档数与向量块数三者都要相同，缺快照算失败而非通过。
test('the scene comparison only passes when all three readings are identical', () => {
  const before = { kbRow: 'aa', docs: 2, chunks: 6 };
  assert.equal(sameSceneState(before, { ...before }), true);
  assert.equal(sameSceneState(before, { ...before, kbRow: 'bb' }), false);
  assert.equal(sameSceneState(before, { ...before, docs: 3 }), false);
  assert.equal(sameSceneState(before, { ...before, chunks: 7 }), false);
  assert.equal(sameSceneState(null, before), false);
  assert.equal(sameSceneState(before, null), false);
});

// The tenant-B `/get` check in the gate is exactly `check(label, 'row-level', classifyKnowledgeGet(...))`,
// and `check` compares `String(expected) === String(got)`. Model that comparison here so a leak-shaped
// answer proves the gate goes red, rather than only proving the classifier has a name for it.
// 门里 tenant-B 的 `/get` 断言就是 `check(label, 'row-level', classifyKnowledgeGet(...))`，而 `check`
// 比较的是 `String(expected) === String(got)`。这里把那条比较原样建模，好让泄漏形状的应答直接证明门判红，
// 而不只是证明分类器给它起了个名字。
function gateGetPasses(answer) {
  return classifyKnowledgeGet(answer) === 'row-level';
}

// `/search` uses the general classifier and the gate also expects `row-level`; `code 0` — with hits,
// without hits, or with a null payload — is `ok`, which the gate must treat as a failure.
// `/search` 用通用分类器，门同样期望 `row-level`；`code 0` —— 有命中、无命中、或 data 为 null —— 都是
// `ok`，门必须当失败。
function gateSearchPasses(answer) {
  return classifyKnowledgeRead(answer) === 'row-level';
}

// ── negative fixtures: an answer carrying another tenant's row must turn the gate red ───────────────
// ── 负向夹具：带他租户行的应答必须让门判红 ──────────────────────────────────────────────────────────

test('the row-level contract still passes the gate (positive control)', () => {
  assert.equal(gateGetPasses({ code: 0, data: null, msg: '' }), true);
  assert.equal(gateGetPasses({ code: 0 }), true);
  assert.equal(gateGetPasses({ code: 1041002000, msg: '知识库不存在' }), true);
});

test('a /get answer carrying tenant-1 rows is a leak and the gate fails', () => {
  for (const answer of [
    { code: 0, data: { id: 9001, tenantId: 1, name: 'tenant-1 kb' } },
    { code: 0, data: [{ id: 9001, tenantId: 1 }] },
    { code: 0, data: { id: 9001, tenantId: 1 }, msg: '' }
  ]) {
    assert.equal(classifyKnowledgeGet(answer), 'leak', JSON.stringify(answer));
    assert.equal(gateGetPasses(answer), false, JSON.stringify(answer));
  }
});

test('a /get answer with any non-null payload under code 0 is a leak — the contract is data:null', () => {
  // The endpoint's row-level contract is `code 0 + data:null`; any non-null `data` under `code 0` means
  // the tenant-scoped lookup was supposed to find nothing yet the response carried a payload.
  // 该端点的行级契约是 `code 0 + data:null`；`code 0` 下的任何非空 `data` 都意味着按租户收窄的查询本应
  // 查空，应答却带回了载荷。
  for (const data of [[], {}, 0, '', false, [{ id: 9001 }]]) {
    const answer = { code: 0, data };
    assert.equal(classifyKnowledgeGet(answer), 'leak', `data=${JSON.stringify(data)}`);
    assert.equal(gateGetPasses(answer), false, `data=${JSON.stringify(data)}`);
  }
});

test('a non-zero /get answer that carries a row never passes the gate', () => {
  // Codes other than the "row not found" contract cannot be read as a clean row-level result when a row
  // is attached: they classify as something other than row-level, so the gate fails.
  // 非「查不到行」那类错误码，只要带回一行，就不能被读成干净的行级结果：它们不会分类成 row-level，故门判红。
  for (const answer of [
    { code: 1041002002, msg: '向量检索失败：x', data: { id: 9001, tenantId: 1 } },
    { code: 500, msg: 'internal error', data: { id: 9001, tenantId: 1 } },
    { code: 403, msg: '没有该操作权限', data: { id: 9001, tenantId: 1 } },
    { code: 403, msg: '您无权访问该租户的数据', data: { id: 9001, tenantId: 1 } }
  ]) {
    assert.notEqual(classifyKnowledgeGet(answer), 'row-level', JSON.stringify(answer));
    assert.equal(gateGetPasses(answer), false, JSON.stringify(answer));
  }
});

test('/get code 1041002000 with a row is a leak, and the gate fails', () => {
  // Fail-safe invariant (2026-12-06): any non-null `data` is a leak, whatever the code. Normally `/get`
  // answers `code 0 + data:null` when the row lookup finds nothing, and 1041002000 comes from `/search`'s
  // `validateKnowledgeBaseExists`, so `/get` does not produce this shape today. Should a proxy or a
  // future service pair "not exists" with a row, the gate must still go red — so classification is
  // narrowed on `data`, not on the code.
  // fail-safe 不变式（2026-12-06）：只要 `data` 非 null 就是泄漏，与 code 无关。正常时 `/get` 查空回
  // `code 0 + data:null`，而 1041002000 来自 `/search` 的 `validateKnowledgeBaseExists`，故今日 `/get`
  // 不产出该形状。若代理或未来的服务把「不存在」与一行配对返回，门仍须判红 —— 故这里按 `data` 收窄分类，
  // 而不是信任 code。
  const answer = { code: 1041002000, msg: '知识库不存在', data: { id: 9001, tenantId: 1 } };
  assert.equal(classifyKnowledgeGet(answer), 'leak');
  assert.equal(gateGetPasses(answer), false);
});

test('a /search answer reaching code 0 is ok, which the tenant-B gate treats as a failure', () => {
  // `/search` answering `code 0` means tenant B's scoped lookup found the knowledge base — a leak even
  // when the hit list is empty. The gate expects `row-level`, so `ok` fails it.
  // `/search` 能答 `code 0`，说明 tenant-B 收窄后的查询找到了这个知识库 —— 即便命中列表为空也算泄漏。
  // 门期望 `row-level`，故 `ok` 判红。
  for (const answer of [
    { code: 0, data: [{ documentId: 7, content: 'tenant-1 text' }] },
    { code: 0, data: [] },
    { code: 0, data: null }
  ]) {
    assert.equal(classifyKnowledgeRead(answer), 'ok', JSON.stringify(answer));
    assert.equal(gateSearchPasses(answer), false, JSON.stringify(answer));
  }
});

// ── HTTP-layer fixture: the gate's own client receives a leaking answer ─────────────────────────────
// ── HTTP 层夹具：门自己的客户端真的收到一条带行的应答 ────────────────────────────────────────────────
//
// The classifiers above can only be fed an answer that was written in the test. This fixture puts the
// gate's real `main()` behind its real HTTP client instead: a fake host answers every route the gate
// calls, and only tenant B's `/get` carries a tenant-1 row (or, in the control, the row-level contract
// `code 0 + data:null`). The gate is spawned unchanged and judged by its own exit code and `READING`
// line. Nothing in production changes, and no tenant interceptor is disabled: the leak is served by the
// fake host, which is exactly what "the gate notices a leaking response" needs.
// 上面的分类器只能喂测试里写好的应答。本夹具把门**真实的 `main()`** 放到它**真实的 HTTP 客户端**后面：
// 假宿主应答门调用的每条路由，只有 tenant-B 的 `/get` 带回 tenant-1 的行（对照里则是行级契约
// `code 0 + data:null`）。门原样起子进程，由它自己的退出码与 `READING` 行来判。生产逻辑未动、租户拦截器
// 未关：泄漏由假宿主给出 —— 而「门能发现一条泄漏的应答」要的正是这个。

const GATE_SCRIPT = fileURLToPath(new URL('./run-ai1-tenant-b-scenarios.mjs', import.meta.url));
const FIXTURE_TENANT_B_ID = '9002';

// Answers every route `main()` uses with the smallest workable payload. `getB` picks what tenant B's
// own-header `/get` returns: `leak` carries a tenant-1 row, `row-level` is `code 0 + data:null`.
// 用最小可用载荷应答 `main()` 用到的每条路由。`getB` 决定 tenant-B 用自己的请求头调 `/get` 时回什么：
// `leak` 带回 tenant-1 的行，`row-level` 是 `code 0 + data:null`。
function startFakeHost({ getB = 'leak' } = {}) {
  const state = { deleted: false, getB, getsB: 0, requests: [] };
  const server = http.createServer((req, res) => {
    const url = new URL(req.url, 'http://127.0.0.1');
    const tenant = String(req.headers['tenant-id'] ?? '');
    const token = String(req.headers.authorization ?? '');
    state.requests.push({ method: req.method, path: url.pathname, tenant, token });
    req.resume();
    const send = (body) => {
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify(body));
    };

    if (req.method === 'GET' && url.pathname === '/app/capabilities') return send({ code: 0, data: {} });
    if (req.method === 'POST' && url.pathname === '/admin-api/system/auth/login') {
      return send({ code: 0, data: { accessToken: tenant === FIXTURE_TENANT_B_ID ? 'token-B' : 'token-admin' } });
    }
    if (req.method === 'GET' && url.pathname === '/admin-api/ai1/model/get') {
      return send({ code: 0, data: { id: 5, providerId: 9, type: 1, status: 0 } });
    }
    if (req.method === 'POST' && url.pathname === '/admin-api/ai1/knowledge/create') return send({ code: 0, data: 42 });
    if (req.method === 'POST' && url.pathname === '/admin-api/ai1/knowledge/document/create') return send({ code: 0, data: 7 });
    if (req.method === 'POST' && url.pathname === '/admin-api/ai1/knowledge/document/vectorize-all') {
      return send({ code: 0, data: { successCount: 1, failureCount: 0 } });
    }
    if (req.method === 'GET' && url.pathname === '/admin-api/ai1/knowledge/search') {
      if (token === 'Bearer token-B') return send({ code: 1041002000, msg: '知识库不存在' });
      return send({ code: 0, data: [{ documentId: 7, content: '年假按工龄计算' }] });
    }
    if (req.method === 'GET' && url.pathname === '/admin-api/ai1/knowledge/get') {
      // The same tenant-B token with a tenant-1 header is the framework header check, kept as the
      // contrast the gate itself asserts.
      // 同一个 tenant-B token 配 tenant-1 的头，是框架头校验 —— 门自己也断言的那个对照。
      if (token === 'Bearer token-B' && tenant === '1') return send({ code: 403, msg: '您无权访问该租户的数据' });
      if (token === 'Bearer token-B') {
        state.getsB += 1;
        return send(state.getB === 'leak'
          ? { code: 0, msg: '', data: { id: 42, tenantId: 1, name: 'tenant-1 kb' } }
          : { code: 0, msg: '', data: null });
      }
      return send({ code: 0, data: state.deleted ? null : { id: 42, tenantId: 1 } });
    }
    if (req.method === 'GET' && url.pathname === '/admin-api/ai1/knowledge/page') {
      return send({ code: 0, data: { list: [], total: 0 } });
    }
    if (req.method === 'GET' && url.pathname === '/admin-api/ai1/knowledge/document/page') {
      return send({ code: 0, data: { list: [], total: 0 } });
    }
    if (req.method === 'DELETE' && url.pathname === '/admin-api/ai1/knowledge/delete') {
      state.deleted = true;
      return send({ code: 0, data: true });
    }
    res.writeHead(404);
    res.end();
  });

  return new Promise((resolve) => {
    server.listen(0, '127.0.0.1', () => {
      const { port } = server.address();
      resolve({ port, state, close: () => new Promise((done) => server.close(done)) });
    });
  });
}

// `main()` calls `process.exit`, so it runs in a child. The child imports the gate and hands it a fake
// psql for the handful of statements `main()` issues; every other step goes over HTTP to the fake host.
// `main()` 会调 `process.exit`，故在子进程里跑。子进程导入门，为 `main()` 发的那几条语句给出假 psql；
// 其余每一步都走 HTTP 到假宿主。
const GATE_DRIVER = String.raw`
import { pathToFileURL } from 'node:url';
const { main } = await import(pathToFileURL(process.env.AI1_GATE_SCRIPT).href);
const answers = [
  ['password from system_users', '$2a$04$JYSak0bHskc5uLm2LEDXoeXpGczBqVoPgaCkwwkZ6pv4RjtUtYRzK'],
  ['FROM system_menu', '20020\n20021\n20022\n20023'],
  ['SELECT id FROM system_tenant WHERE name', '9002'],
  ['SELECT package_id FROM system_tenant', '9001'],
  ['FROM system_users WHERE tenant_id', '9003'],
  ['FROM system_user_role', '9004'],
  ['tenant_id = 9002', '0'],
  ['FROM ai1_knowledge_base WHERE id', '1'],
  ['FROM ai1_knowledge_document', '2'],
  ['FROM knowledge_base_', '6']
];
let md5Calls = 0;
const query = (sql) => {
  // The scene fingerprint: identical across the two snapshots unless the test asks for drift, which
  // is how the "business state did not change" assertion is shown to be able to go red.
  // 场景指纹：两次快照一致，除非测试要求漂移 —— 那是「业务状态未变」这条断言能被证伪的方式。
  if (sql.includes('SELECT md5(t::text)')) {
    md5Calls += 1;
    return md5Calls === 1 || process.env.AI1_FIXTURE_SCENE_DRIFT !== '1' ? 'aa'.repeat(16) : 'bb'.repeat(16);
  }
  const hit = answers.find(([needle]) => sql.includes(needle));
  if (!hit) throw new Error('the HTTP fixture has no psql answer for: ' + sql);
  return hit[1];
};
await main({ query });
`;

function runGate(port, { sceneDrift = false } = {}) {
  return new Promise((resolve) => {
    const child = spawn(process.execPath, ['--input-type=module', '-e', GATE_DRIVER], {
      env: {
        ...process.env,
        HOST_URL: `http://127.0.0.1:${port}`,
        AI1_GATE_SCRIPT: GATE_SCRIPT,
        AI1_EMBEDDING_MODEL_ID: '5',
        AI1_TENANT_B_CLEANUP: '0',
        AI1_FIXTURE_SCENE_DRIFT: sceneDrift ? '1' : '0',
        KEELBASE_ADMIN_PASS: 'fixture-admin-pass'
      },
      stdio: ['ignore', 'pipe', 'pipe']
    });
    let stdout = '';
    let stderr = '';
    child.stdout.on('data', (chunk) => { stdout += chunk; });
    child.stderr.on('data', (chunk) => { stderr += chunk; });
    child.on('close', (code) => resolve({ code, stdout, stderr }));
  });
}

test('a /get answer carrying a tenant-1 row over HTTP turns the gate red', { timeout: 30000 }, async () => {
  const host = await startFakeHost({ getB: 'leak' });
  try {
    const r = await runGate(host.port);
    assert.equal(r.code, 1, `the gate should exit 1\nstdout:\n${r.stdout}\nstderr:\n${r.stderr}`);
    assert.match(r.stdout, /READING[^\n]*getB=leak/);
    assert.match(r.stdout, /READING[^\n]*stateUnchanged=true/);
    assert.match(r.stdout, /FAIL\s+tenant-B \/get 看不到 tenant-1 的行/);
    assert.equal(host.state.getsB, 1, 'the gate asked tenant B\'s own-header /get exactly once');
    assert.ok(
      host.state.requests.some((q) => q.path === '/admin-api/ai1/knowledge/get'
        && q.tenant === FIXTURE_TENANT_B_ID && q.token === 'Bearer token-B'),
      'the leaking answer crossed HTTP; it was not a classifier input written in the test'
    );
  } finally {
    await host.close();
  }
});

test('the row-level contract (code 0 + data:null) over HTTP keeps the gate green', { timeout: 30000 }, async () => {
  const host = await startFakeHost({ getB: 'row-level' });
  try {
    const r = await runGate(host.port);
    assert.equal(r.code, 0, `the gate should exit 0\nstdout:\n${r.stdout}\nstderr:\n${r.stderr}`);
    assert.match(r.stdout, /READING[^\n]*getB=row-level/);
    assert.match(r.stdout, /READING[^\n]*stateUnchanged=true/);
    assert.doesNotMatch(r.stdout, /FAIL/);
    assert.equal(host.state.getsB, 1);
  } finally {
    await host.close();
  }
});

test('a tenant-1 scene that changed under tenant B\'s attempts turns the gate red', { timeout: 30000 }, async () => {
  // Falsifiability of the business-state half: tenant B's answer stays the clean row-level contract, so
  // the only failure is the changed fingerprint — the gate must not pass an out-of-bounds read that
  // moved tenant-1's row.
  // 「业务状态」那一半的可证伪性：tenant B 的应答仍是干净的行级契约，唯一的失败是变化的指纹 —— 门不得让
  // 一次动过 tenant-1 行的越界读通过。
  const host = await startFakeHost({ getB: 'row-level' });
  try {
    const r = await runGate(host.port, { sceneDrift: true });
    assert.equal(r.code, 1, `the gate should exit 1\nstdout:\n${r.stdout}\nstderr:\n${r.stderr}`);
    assert.match(r.stdout, /READING[^\n]*stateUnchanged=false/);
    assert.match(r.stdout, /FAIL\s+越界读前后 tenant-1 的 KB 行未变/);
  } finally {
    await host.close();
  }
});
