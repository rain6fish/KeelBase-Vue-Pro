#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Seed the ai1 embedding provider/model through the host's own APIs, for an OpenAI-compatible cloud endpoint.
//
//   HOST_URL=https://host KEELBASE_ADMIN_PASS=... \
//   AI1_EMBEDDING_BASE_URL=https://provider/v1 \
//   AI1_EMBEDDING_API_KEY=... \
//   AI1_EMBEDDING_MODEL=... \
//   node scripts/seed-ai1-embedding-model.mjs
//
// There is no default endpoint, key or model. A cloud assembly must name them, and a missing variable
// stops the script before it writes anything — a provider/model row pointing at an unconfigured service
// would let a knowledge base be created and then fail on the first document, which is worse than a
// setup step that refuses.
//
// The order matters and is the point: the script probes the embedding endpoint **first**, and when the
// endpoint does not answer it creates nothing. The probe also fixes the vector dimension in the output,
// so the operator sees the model's actual dimension (for example 1024 for a bge-m3 endpoint).
//
// `AI1_EMBEDDING_DIMENSIONS` is optional: when set, the probe's dimension must equal it, or nothing is
// created. The dimension is not stored on the model row — a knowledge base's vector table is created
// from the first response — so a typo in `AI1_EMBEDDING_MODEL` would otherwise configure a different
// model silently. Setting the expected dimension turns that into a refusal.
//
// The script is idempotent: a provider with the same name and base URL is reused, and a type=1 model
// with the same model name under that provider is reused. It never deletes anything.
//
// ---
//
// 经宿主自己的 API 种下 ai1 的嵌入 Provider/模型，面向 OpenAI 兼容的**云端端点**。
//
//   HOST_URL=https://host KEELBASE_ADMIN_PASS=... \
//   AI1_EMBEDDING_BASE_URL=https://provider/v1 \
//   AI1_EMBEDDING_API_KEY=... \
//   AI1_EMBEDDING_MODEL=... \
//   node scripts/seed-ai1-embedding-model.mjs
//
// **没有**默认地址、密钥或模型。云端装配必须显式给出；缺任何一个变量，脚本在写库前就停——
// 一条指向未配置服务的 Provider/模型行，会让知识库建得出来、却在第一篇文档上失败，
// 那比一个直接拒绝的装配步骤更糟。
//
// 次序是**要点**：脚本**先探测**嵌入端点，端点不答就**什么都不建**。探测同时把向量维度打进输出，
// 操作员当场能看到模型的实际维度（例如 bge-m3 端点是 1024）。
//
// `AI1_EMBEDDING_DIMENSIONS` 可选：给了就要求探测维度与它一致，否则什么都不建。维度**不落在模型行上**
// ——知识库的向量表由第一次响应决定——故 `AI1_EMBEDDING_MODEL` 写错一个字就会静默配成另一个模型；
// 给出预期维度把这件事变成一次拒绝。
//
// 脚本是幂等的：同名同地址的 Provider 复用，该 Provider 下同名 `type=1` 模型复用；不删除任何东西。

const HOST = (process.env.HOST_URL || 'http://127.0.0.1:48080').replace(/\/+$/, '');
const API = `${HOST}/admin-api`;
const TENANT = process.env.TENANT_ID || '1';
const ADMIN_USER = process.env.KEELBASE_ADMIN_USER || 'admin';
const ADMIN_PASS = process.env.KEELBASE_ADMIN_PASS;

const BASE_URL = process.env.AI1_EMBEDDING_BASE_URL;
const MODEL = process.env.AI1_EMBEDDING_MODEL;
const API_KEY = process.env.AI1_EMBEDDING_API_KEY;
const PROVIDER_NAME = process.env.AI1_EMBEDDING_PROVIDER_NAME;
const MODEL_NAME = process.env.AI1_EMBEDDING_MODEL_NAME;
const EXPECTED_DIMENSIONS = process.env.AI1_EMBEDDING_DIMENSIONS;

const missing = [
  ['AI1_EMBEDDING_BASE_URL', BASE_URL],
  ['AI1_EMBEDDING_API_KEY', API_KEY],
  ['AI1_EMBEDDING_MODEL', MODEL]
].filter(([, value]) => !value).map(([name]) => name);
if (missing.length > 0) {
  fail(2, `missing ${missing.join(', ')} — a cloud embedding needs an explicit endpoint, key and model; nothing was created.\n`
    + `缺少 ${missing.join('、')} —— 云端嵌入必须显式给出地址、密钥与模型；本次没有创建任何东西。`);
}

const providerName = PROVIDER_NAME || `Embedding · ${MODEL}`;
const modelName = MODEL_NAME || MODEL;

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
      + 'check AI1_EMBEDDING_BASE_URL, the key, and that the provider exposes /v1/embeddings; nothing was created.\n'
      + '请核对 AI1_EMBEDDING_BASE_URL、密钥，以及供应商是否提供 /v1/embeddings；本次没有创建任何东西。');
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
  let r;
  try {
    r = await api('/system/auth/login', { method: 'POST', body: { username: ADMIN_USER, password: ADMIN_PASS } });
  } catch (e) {
    fail(4, `host unreachable: ${HOST}\n  ${e.message}\n`
      + `宿主机不可达：${HOST}\n  ${e.message}`);
  }
  if (r.code !== 0) {
    fail(4, `login(${ADMIN_USER}) -> ${r.code}: ${r.msg}\n` + `登录失败 -> ${r.code}：${r.msg}`);
  }
  return r.data.accessToken;
}

async function findProvider(token) {
  const r = await api(`/ai1/provider/page?pageNo=1&pageSize=100&name=${encodeURIComponent(providerName)}`, { token });
  if (r.code !== 0) fail(4, `provider page -> ${r.code}: ${r.msg}`);
  const hit = (r.data?.list || []).find((p) => p.name === providerName
    && String(p.baseUrl || '').replace(/\/+$/, '') === BASE_URL.replace(/\/+$/, ''));
  return hit || null;
}

async function findModel(token, providerId) {
  const r = await api(`/ai1/model/page?pageNo=1&pageSize=100&providerId=${providerId}&type=1`, { token });
  if (r.code !== 0) fail(4, `model page -> ${r.code}: ${r.msg}`);
  return (r.data?.list || []).find((m) => m.model === MODEL) || null;
}

const dimension = await probe(BASE_URL);
if (EXPECTED_DIMENSIONS && !/^[1-9][0-9]*$/.test(EXPECTED_DIMENSIONS)) {
  fail(2, `AI1_EMBEDDING_DIMENSIONS must be a positive integer, got "${EXPECTED_DIMENSIONS}"; nothing was created.\n`
    + `AI1_EMBEDDING_DIMENSIONS 必须是正整数，实际是 "${EXPECTED_DIMENSIONS}"；本次没有创建任何东西。`);
}
if (EXPECTED_DIMENSIONS && Number(EXPECTED_DIMENSIONS) !== dimension) {
  fail(3, `probe returned dimension ${dimension}, but AI1_EMBEDDING_DIMENSIONS says ${EXPECTED_DIMENSIONS}; nothing was created.\n`
    + `check AI1_EMBEDDING_MODEL and AI1_EMBEDDING_DIMENSIONS — a dimension mismatch means the endpoint ran a different model.\n`
    + `探测维度是 ${dimension}，而 AI1_EMBEDDING_DIMENSIONS 写的是 ${EXPECTED_DIMENSIONS}；本次没有创建任何东西。\n`
    + `请核对 AI1_EMBEDDING_MODEL 与 AI1_EMBEDDING_DIMENSIONS —— 维度对不上说明端点跑的是另一个模型。`);
}
const token = await login();

let provider = await findProvider(token);
let providerCreated = false;
if (!provider) {
  const r = await api('/ai1/provider/create', { method: 'POST', token, body: {
    name: providerName, baseUrl: BASE_URL, apiKey: API_KEY, status: 0
  } });
  if (r.code !== 0) fail(5, `provider create -> ${r.code}: ${r.msg}\n` + `创建 Provider 失败 -> ${r.code}：${r.msg}`);
  provider = { id: r.data, name: providerName, baseUrl: BASE_URL };
  providerCreated = true;
}

let model = await findModel(token, provider.id);
let modelCreated = false;
if (!model) {
  const r = await api('/ai1/model/create', { method: 'POST', token, body: {
    providerId: provider.id, name: modelName, model: MODEL, type: 1, status: 0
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
  expectedDimensions: EXPECTED_DIMENSIONS ? Number(EXPECTED_DIMENSIONS) : null,
  providerId: provider.id,
  providerCreated,
  modelId: model.id,
  modelCreated,
  modelStatus: model.status
}, null, 2));
