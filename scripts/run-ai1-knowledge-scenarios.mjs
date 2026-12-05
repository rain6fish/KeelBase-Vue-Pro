#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// The gate for AI1's knowledge path: create a knowledge base, store two documents, vectorise them, and
// check that a query returns the relevant document **first**. Every step is a request the console's own
// knowledge pages make, so a regression on this path turns this gate red — the 2026-12-03 acceptance
// (`handoff/ai1-p0-acceptance-1203.md`, assembly gap #5) recorded that nothing in the real-stack suite
// could notice one.
//
//   HOST_URL=http://127.0.0.1:48080 AI1_EMBEDDING_BASE_URL=... AI1_EMBEDDING_API_KEY=... \
//     AI1_EMBEDDING_MODEL=... node scripts/run-ai1-knowledge-scenarios.mjs
//
// **Why it skips instead of passing.** A knowledge base cannot exist without an embedding model, and a
// deployment that only carries the seeded chat model refuses to create one (`code=1041001006`, measured
// 2026-12-03). A gate that cannot obtain an embedding model has asserted nothing, so it exits **2 —
// cannot decide**, prints one `SKIP ...` line with the reason, and `scripts/run-all-scenarios.sh` records
// that as a skip — never as a pass. Two ways to give it one:
//
//   * `AI1_EMBEDDING_BASE_URL` + `AI1_EMBEDDING_API_KEY` + `AI1_EMBEDDING_MODEL` — the gate creates a
//     provider and a `type=1` model through the host's own APIs, and removes both afterwards;
//   * `AI1_EMBEDDING_MODEL_ID` — an existing, enabled `type=1` model; the gate only reads it and leaves
//     it (and its provider) in place.
//
// Everything it creates, it removes again, the knowledge base included — deleting a KB also drops its
// `knowledge_base_<id>` vector table, which is the cleanup that matters for the datastore.
//
// Exit codes: 0 green; 1 an assertion failed or the stack is not running; 2 cannot decide (no embedding
// model configured) — not a pass.
//
// ---
//
// AI1 知识库那条路的门禁：建知识库、入库两篇文档、向量化，再查一次「相关的那篇排第一」。每一步都是控制台
// 知识库页面自己会发的请求，故这条路上一有回归，本门就红 —— 2026-12-03 的验收
// （`handoff/ai1-p0-acceptance-1203.md` 装配缺口 #5）记的正是：真栈套件里没有任何东西能发现它。
//
//   HOST_URL=http://127.0.0.1:48080 AI1_EMBEDDING_BASE_URL=... AI1_EMBEDDING_API_KEY=... \
//     AI1_EMBEDDING_MODEL=... node scripts/run-ai1-knowledge-scenarios.mjs
//
// **为什么「判不了」要跳过、而不是判过。** 没有嵌入模型就没有知识库，而只灌了对话模型种子的部署连知识库都建不
// 出来（`code=1041001006`，2026-12-03 实测）。拿不到嵌入模型的门禁**什么都没断言**，故它以 **exit 2 —— 判不了**
// 收场，打印一行 `SKIP ...` 说明原因，由 `scripts/run-all-scenarios.sh` 记为**跳过** —— **绝不是通过**。两种给法：
//
//   * `AI1_EMBEDDING_BASE_URL` + `AI1_EMBEDDING_API_KEY` + `AI1_EMBEDDING_MODEL` —— 本门经宿主自己的 API 建
//     provider 与 `type=1` 模型，跑完两者都拆掉；
//   * `AI1_EMBEDDING_MODEL_ID` —— 一行已存在、已开启的 `type=1` 模型；本门只读它，不动它和它的 provider。
//
// 它建的每一样都拆掉，知识库也一样 —— 删知识库会连带删掉 `knowledge_base_<id>` 向量表，那才是数据存储上要收的尾。
//
// 退出码：0 通过；1 断言失败或宿主没在跑；2 判不了（没有配置嵌入模型）—— 不是通过。
import { execFileSync } from 'node:child_process';
import { ADMIN_USER, resolveAdminPassword } from './admin-credential.mjs';

const HOST = process.env.HOST_URL || 'http://127.0.0.1:48080';
const API = `${HOST}/admin-api`;
const PG = process.env.PG_CONTAINER || 'keelbase-yudao-pg';
const DB = process.env.PG_DB || 'ruoyi-vue-pro';
const TENANT = process.env.TENANT_ID || '1';

// ── the prerequisite this gate cannot arrange for itself ─────────────────────────────────────────────
// 门自己安排不了的那个前置。
const EMB_BASE = process.env.AI1_EMBEDDING_BASE_URL;
const EMB_KEY = process.env.AI1_EMBEDDING_API_KEY;
const EMB_MODEL = process.env.AI1_EMBEDDING_MODEL;
const EMB_MODEL_ID = process.env.AI1_EMBEDDING_MODEL_ID;

const SKIP_REASON = '没有嵌入模型可用 —— 给 AI1_EMBEDDING_BASE_URL + '
  + 'AI1_EMBEDDING_API_KEY + AI1_EMBEDDING_MODEL（本门经宿主 API 自建 provider/model），或给 AI1_EMBEDDING_MODEL_ID '
  + '指向一行已存在且开启的 type=1 模型；缺前置时本门退出 2（判不了），不判绿';

if (!EMB_MODEL_ID && !(EMB_BASE && EMB_KEY && EMB_MODEL)) {
  console.log(`SKIP  ${SKIP_REASON}`);
  console.log('READING embedding=not-configured');
  process.exit(2);
}

let pass = 0;
let fail = 0;
const ok = (name) => { console.log(`  ok    ${name}`); pass += 1; };
const bad = (name, expected, got) => { console.log(`  FAIL  ${name} — expected [${expected}], got [${got}]`); fail += 1; };
const check = (name, expected, got) => (String(expected) === String(got) ? ok(name) : bad(name, expected, got));

const psql = (sql) =>
  execFileSync('docker', ['exec', '-i', '-e', 'PGPASSWORD=password', PG, 'psql', '-U', 'root', '-d', DB, '-tAc', sql], { encoding: 'utf8' }).trim();

// One request, retried **once** when the host answers its transient 500 — the same rule every other gate
// in this directory follows, and for the same measured reason (see `run-ai1-crm-scenarios.mjs`).
// 一次请求；宿主答它那个瞬时 500 时**重试一次** —— 与同目录其它门禁同一条规则，理由同样是实测过的（见
// `run-ai1-crm-scenarios.mjs`）。
async function api(path, { method = 'GET', token, body } = {}) {
  for (let attempt = 1; ; attempt += 1) {
    const res = await fetch(`${API}${path}`, {
      method,
      headers: { 'Content-Type': 'application/json', 'tenant-id': TENANT, ...(token ? { Authorization: `Bearer ${token}` } : {}) },
      ...(body !== undefined ? { body: JSON.stringify(body) } : {})
    });
    const json = await res.json();
    if (json.code !== 500 || attempt > 1) {
      return json;
    }
    console.log(`  note  ${path.split('?')[0]} 第一次答 500 —— 宿主的瞬时故障，重试一次`);
    await new Promise((resolve) => setTimeout(resolve, 300));
  }
}

/** A successful response's `data`, or a throw naming the path and the host's own code. */
/** 成功应答的 `data`；不成功就抛出一条带着路径与宿主自己那个码的错误。 */
function must(json, label) {
  if (json.code !== 0) throw new Error(`${label} -> ${json.code}: ${json.msg}`);
  return json.data;
}

async function login(username, password) {
  const r = await api('/system/auth/login', { method: 'POST', body: { username, password } });
  if (r.code !== 0) throw new Error(`login(${username}) -> ${r.code}: ${r.msg}`);
  return r.data.accessToken;
}

// ── 0) the stack ─────────────────────────────────────────────────────────────────────────────────────
console.log('== 前置 ==');
const up = await fetch(`${HOST}/app/capabilities`).then((r) => r.status).catch(() => 0);
check('宿主在跑（/app/capabilities 200）', 200, up);
if (up !== 200) {
  console.error('\nstart the host first:  bash scripts/run-server.sh &');
  process.exit(1);
}

const admin = await login(ADMIN_USER, resolveAdminPassword(psql));
ok('admin 登录');

// ── 1) an embedding model, by whichever of the two ways was configured ──────────────────────────────
console.log('== 前置 · 嵌入模型 ==');
const marker = `gate-${Date.now()}`;
let providerId = null;
let modelId = null;
let createdModel = false;
let createdProvider = false;
if (EMB_MODEL_ID) {
  const got = await api(`/ai1/model/get?id=${EMB_MODEL_ID}`, { token: admin });
  const model = got.code === 0 ? got.data : null;
  if (!model) {
    console.log(`SKIP  AI1_EMBEDDING_MODEL_ID=${EMB_MODEL_ID} 读不出来（code=${got.code}: ${got.msg}），判不了`);
    console.log('READING embedding=unreadable');
    process.exit(2);
  }
  if (model.type !== 1 || model.status !== 0) {
    console.log(`SKIP  AI1_EMBEDDING_MODEL_ID=${EMB_MODEL_ID} 不是启用中的 type=1 嵌入模型（type=${model.type} status=${model.status}），判不了`);
    console.log('READING embedding=not-an-enabled-embedding-model');
    process.exit(2);
  }
  providerId = model.providerId;
  modelId = model.id;
  ok(`沿用已有嵌入模型（id=${modelId} provider=${providerId}）`);
} else {
  try {
    providerId = must(await api('/ai1/provider/create', {
      method: 'POST', token: admin,
      body: { name: `${marker}-embed`, baseUrl: EMB_BASE, apiKey: EMB_KEY, status: 0 }
    }), '/ai1/provider/create');
    createdProvider = true;
    modelId = must(await api('/ai1/model/create', {
      method: 'POST', token: admin,
      body: { providerId, name: `${marker}-embed`, model: EMB_MODEL, type: 1, status: 0 }
    }), '/ai1/model/create');
    createdModel = true;
    ok(`建出嵌入 provider/model（provider=${providerId} model=${modelId} model=${EMB_MODEL}）`);
  } catch (e) {
    bad('嵌入 provider/model 建成', 'ok', e.message);
  }
}

// ── 2) the path itself: create → store → vectorise → search ────────────────────────────────────────
console.log('== 场景 · 建库 → 建文档 → 向量化 → 检索 ==');
let kbId = null;
let docA = null;
let vectorized = null;
let hitAt0 = null;
if (fail === 0) {
  // The two documents carry this run's marker, and only A answers the query — so "A is hit 0" cannot be
  // satisfied by a row an earlier run left behind.
  // 两篇文档都带**本轮的标记**，且只有 A 对着那条查询 —— 故「第 0 条是 A」不可能被更早某轮留下的行满足。
  const docAText = `${marker} 年假按工龄计算：满一年五天，满三年十天，满十年十五天。年假需提前在系统提交申请。`;
  const docBText = `${marker}-b 会议室通过日历系统预订，超过两小时的会议需提前一天预订。`;
  try {
    kbId = must(await api('/ai1/knowledge/create', {
      method: 'POST', token: admin,
      body: {
        name: `${marker}-kb`, description: 'AI1 知识库路径门禁',
        embeddingProviderId: providerId, embeddingModelId: modelId,
        chunkSize: 300, chunkOverlap: 50, topK: 3, status: 0
      }
    }), '/ai1/knowledge/create');
    ok(`知识库建成（id=${kbId}）`);
    docA = must(await api('/ai1/knowledge/document/create', {
      method: 'POST', token: admin,
      body: { knowledgeBaseId: kbId, name: `${marker}-a.txt`, content: docAText }
    }), '/ai1/knowledge/document/create (A)');
    must(await api('/ai1/knowledge/document/create', {
      method: 'POST', token: admin,
      body: { knowledgeBaseId: kbId, name: `${marker}-b.txt`, content: docBText }
    }), '/ai1/knowledge/document/create (B)');
    ok(`两篇文档已入库（A=${docA}）`);

    const v = must(await api(`/ai1/knowledge/document/vectorize-all?knowledgeBaseId=${kbId}`, { method: 'POST', token: admin }),
      '/ai1/knowledge/document/vectorize-all');
    vectorized = Number(v.successCount) === 2 && Number(v.failureCount) === 0;
    check('vectorize-all：成功 2 / 失败 0', '2/0', `${v.successCount}/${v.failureCount}`);

    const rowA = must(await api(`/ai1/knowledge/document/get?id=${docA}`, { token: admin }), '/ai1/knowledge/document/get');
    check('文档 A 已向量化（status=1 且 chunkCount>0）', '1/true', `${rowA.status}/${(rowA.chunkCount ?? 0) > 0}`);

    const q = new URLSearchParams({ id: String(kbId), query: '年假怎么算', topK: '3' });
    const found = await api(`/ai1/knowledge/search?${q}`, { token: admin });
    check('检索成功（code=0）', 0, found.code);
    const hits = Array.isArray(found.data) ? found.data : [];
    check('检索有命中', true, hits.length > 0);
    hitAt0 = hits.length > 0 && hits[0].documentId === docA;
    check('第 0 条命中是文档 A', docA, hits[0]?.documentId);
    check('第 0 条的文本带本轮标记', true, String(hits[0]?.text ?? '').includes(marker));
  } catch (e) {
    bad('知识库路径（建库/入库/向量化/检索）', 'ok', e.message);
  }
}

// ── 3) put the scene back ───────────────────────────────────────────────────────────────────────────
console.log('== 收尾 ==');
try {
  if (kbId !== null) {
    must(await api(`/ai1/knowledge/delete?id=${kbId}`, { method: 'DELETE', token: admin }), '/ai1/knowledge/delete');
    const gone = await api(`/ai1/knowledge/get?id=${kbId}`, { token: admin });
    check('知识库已删（含向量表）', 'null', String(gone.data));
  }
  // Only what this run created: a model passed in through AI1_EMBEDDING_MODEL_ID belongs to the deployment.
  // 只拆本轮自己建的：经 AI1_EMBEDDING_MODEL_ID 传进来的模型属于部署方。
  if (createdModel) must(await api(`/ai1/model/delete?id=${modelId}`, { method: 'DELETE', token: admin }), '/ai1/model/delete');
  if (createdProvider) must(await api(`/ai1/provider/delete?id=${providerId}`, { method: 'DELETE', token: admin }), '/ai1/provider/delete');
  ok(createdModel ? '本轮的 provider/model 已拆' : '沿用的模型未动（不是本轮建的）');
} catch (e) {
  bad('收尾', 'ok', e.message);
}

const kbMade = kbId !== null;
console.log(`\nREADING kbCreated=${kbMade ? 1 : 0} bothDocsVectorized=${vectorized ? 1 : 0} hitAt0IsDocA=${hitAt0 ? 1 : 0}`);
console.log(`\n${pass} ok / ${fail} failed`);
process.exit(fail === 0 ? 0 : 1);
