#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Seed the ai1 embedding provider/model through the host's own APIs, for a local bge-m3 by default.
//
//   HOST_URL=http://127.0.0.1:48080 KEELBASE_ADMIN_PASS=... node scripts/seed-ai1-embedding-model.mjs
//
// The order matters and is the point: the script probes the embedding endpoint **first**, and when
// the endpoint does not answer it creates nothing. A provider/model row pointing at an absent service
// would let a knowledge base be created and then fail on the first document, which is worse than a
// setup step that refuses. The probe also fixes the vector dimension in the output, so the operator
// can see whether the model is the 1024-dimension bge-m3 or something else.
//
// Defaults target a local Ollama: base URL http://127.0.0.1:11434, model bge-m3, api key "ollama"
// (Ollama ignores it; the OpenAI-compatible client wants a non-empty value). Any OpenAI-compatible
// endpoint works by setting AI1_EMBEDDING_BASE_URL / AI1_EMBEDDING_API_KEY / AI1_EMBEDDING_MODEL.
//
// The script is idempotent: a provider with the same name and base URL is reused, and a type=1 model
// with the same model name under that provider is reused. It never deletes anything.
//
// ---
//
// 经宿主自己的 API 种下 ai1 的嵌入 Provider/模型，默认指向本地 bge-m3。
//
//   HOST_URL=http://127.0.0.1:48080 KEELBASE_ADMIN_PASS=... node scripts/seed-ai1-embedding-model.mjs
//
// 次序是**要点**：脚本**先探测**嵌入端点，端点不答就**什么都不建**。一条指向不存在服务的
// Provider/模型行，会让知识库建得出来、却在第一篇文档上失败——那比一个直接拒绝的装配步骤更糟。
// 探测同时把向量维度打进输出，操作员当场能看出是不是 1024 维的 bge-m3。
//
// 默认值面向本地 Ollama：地址 http://127.0.0.1:11434、模型 bge-m3、api key "ollama"
// （Ollama 不校验它；OpenAI 兼容客户端要求非空）。任何 OpenAI 兼容端点都可用
// AI1_EMBEDDING_BASE_URL / AI1_EMBEDDING_API_KEY / AI1_EMBEDDING_MODEL 改。
//
// 脚本是幂等的：同名同地址的 Provider 复用，该 Provider 下同名 `type=1` 模型复用；不删除任何东西。

const HOST = (process.env.HOST_URL || 'http://127.0.0.1:48080').replace(/\/+$/, '');
const API = `${HOST}/admin-api`;
const TENANT = process.env.TENANT_ID || '1';
const ADMIN_USER = process.env.KEELBASE_ADMIN_USER || 'admin';
const ADMIN_PASS = process.env.KEELBASE_ADMIN_PASS;

const BASE_URL = process.env.AI1_EMBEDDING_BASE_URL || 'http://127.0.0.1:11434';
const MODEL = process.env.AI1_EMBEDDING_MODEL || 'bge-m3';
const API_KEY = process.env.AI1_EMBEDDING_API_KEY || 'ollama';
const PROVIDER_NAME = process.env.AI1_EMBEDDING_PROVIDER_NAME || '本地 bge-m3';
const MODEL_NAME = process.env.AI1_EMBEDDING_MODEL_NAME || '本地 bge-m3';

function fail(code, message) {
  console.error(message);
  process.exit(code);
}

// Normalise like Ai1LlmModelFactory.normalizeBaseUrl: a bare origin gains /v1.
// 与 Ai1LlmModelFactory.normalizeBaseUrl 一致：裸地址补 /v1。
function normalizeBaseUrl(raw) {
  const url = String(raw || '').trim().replace(/\/+$/, '');
  try {
    const path = new URL(url).pathname;
    return path === '' || path === '/' ? `${url}/v1` : url;
  } catch {
    return url;
  }
}

async function probe(baseUrl) {
  const url = `${normalizeBaseUrl(baseUrl)}/embeddings`;
  let res;
  try {
    res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${API_KEY}` },
      body: JSON.stringify({ model: MODEL, input: 'probe' }),
      signal: AbortSignal.timeout(10000)
    });
  } catch (e) {
    fail(3, `embedding endpoint unreachable: ${url}\n  ${e.message}\n`
      + `嵌入端点不可达：${url}\n  ${e.message}\n`
      + 'start it first (local Ollama: `ollama serve` and `ollama pull bge-m3`); nothing was created.\n'
      + '先把它跑起来（本地 Ollama：`ollama serve` 与 `ollama pull bge-m3`）；本次没有创建任何东西。');
  }
  if (!res.ok) {
    fail(3, `embedding endpoint answered HTTP ${res.status}: ${url}\n`
      + `嵌入端点答 HTTP ${res.status}：${url}\n`
      + 'nothing was created.\n本次没有创建任何东西。');
  }
  const body = await res.json();
  const embedding = body?.data?.[0]?.embedding;
  if (!Array.isArray(embedding) || embedding.length === 0) {
    fail(3, `embedding endpoint answered without a vector: ${url}\n`
      + `嵌入端点没有返回向量：${url}\n`
      + 'nothing was created.\n本次没有创建任何东西。');
  }
  return embedding.length;
}

async function api(path, { method = 'GET', token, body } = {}) {
  const res = await fetch(`${API}${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      'tenant-id': TENANT,
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    ...(body ? { body: JSON.stringify(body) } : {})
  });
  const json = await res.json();
  return json;
}

async function login() {
  if (!ADMIN_PASS) {
    fail(2, 'KEELBASE_ADMIN_PASS is required — the script never guesses an administrator password.\n'
      + '必须提供 KEELBASE_ADMIN_PASS —— 脚本不猜管理员口令。');
  }
  const r = await api('/system/auth/login', { method: 'POST', body: { username: ADMIN_USER, password: ADMIN_PASS } });
  if (r.code !== 0) {
    fail(4, `login(${ADMIN_USER}) -> ${r.code}: ${r.msg}\n` + `登录失败 -> ${r.code}：${r.msg}`);
  }
  return r.data.accessToken;
}

async function findProvider(token) {
  const r = await api(`/ai1/provider/page?pageNo=1&pageSize=100&name=${encodeURIComponent(PROVIDER_NAME)}`, { token });
  if (r.code !== 0) fail(4, `provider page -> ${r.code}: ${r.msg}`);
  const hit = (r.data?.list || []).find((p) => p.name === PROVIDER_NAME
    && String(p.baseUrl || '').replace(/\/+$/, '') === BASE_URL.replace(/\/+$/, ''));
  return hit || null;
}

async function findModel(token, providerId) {
  const r = await api(`/ai1/model/page?pageNo=1&pageSize=100&providerId=${providerId}&type=1`, { token });
  if (r.code !== 0) fail(4, `model page -> ${r.code}: ${r.msg}`);
  return (r.data?.list || []).find((m) => m.model === MODEL) || null;
}

const dimension = await probe(BASE_URL);
const token = await login();

let provider = await findProvider(token);
let providerCreated = false;
if (!provider) {
  const r = await api('/ai1/provider/create', { method: 'POST', token, body: {
    name: PROVIDER_NAME, baseUrl: BASE_URL, apiKey: API_KEY, status: 0
  } });
  if (r.code !== 0) fail(5, `provider create -> ${r.code}: ${r.msg}\n` + `创建 Provider 失败 -> ${r.code}：${r.msg}`);
  provider = { id: r.data, name: PROVIDER_NAME, baseUrl: BASE_URL };
  providerCreated = true;
}

let model = await findModel(token, provider.id);
let modelCreated = false;
if (!model) {
  const r = await api('/ai1/model/create', { method: 'POST', token, body: {
    providerId: provider.id, name: MODEL_NAME, model: MODEL, type: 1, status: 0
  } });
  if (r.code !== 0) fail(5, `model create -> ${r.code}: ${r.msg}\n` + `创建模型失败 -> ${r.code}：${r.msg}`);
  model = { id: r.data, providerId: provider.id, model: MODEL, type: 1, status: 0 };
  modelCreated = true;
}

console.log(JSON.stringify({
  host: HOST,
  baseUrl: BASE_URL,
  model: MODEL,
  dimension,
  providerId: provider.id,
  providerCreated,
  modelId: model.id,
  modelCreated,
  modelStatus: model.status
}, null, 2));
