#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// ── English ─────────────────────────────────────────────────────────────────────
// A deterministic, OpenAI-compatible embedding endpoint for the AI1 knowledge gate.
//
// The gate needs an embedding model before it can assert anything, and CI has no provider credential.
// This stub is the committed answer: zero dependencies, one HTTP surface (`POST /v1/embeddings`), and a
// vector that depends only on the input text — same text, same vector, on every machine and every run.
// It is not an embedding model; it only proves the host's provider → embed → pgvector → search path works.
//
// Vector recipe: lowercase the text, split ASCII words, take CJK characters plus adjacent bigrams, hash
// each token into a fixed 1024 dimensions (FNV-1a), weight by term frequency (1 + ln tf), then L2-normalise.
// The gate's query ("年假怎么算") shares 年/假/算 and the 年假 bigram with document A and nothing with
// document B, so cosine(query, A) is comfortably above cosine(query, B) and hit 0 is A. `--selftest`
// asserts exactly that through the HTTP surface, not just through the vector function.
//
// Usage:
//   node scripts/embedding-stub.mjs                 # listen on $STUB_PORT, default 48191
//   node scripts/embedding-stub.mjs --port 0        # let the OS pick, prints the port
//   node scripts/embedding-stub.mjs --selftest      # deterministic checks, then exit
//
// `scripts/run-ai1-knowledge-with-stub.mjs` imports this module and starts it in-process, so the CI step
// never needs to parse a port out of stdout.
//
// 一条确定性的、OpenAI 兼容的嵌入端点，供 AI1 知识库门禁使用。
//
// 门禁拿不到嵌入模型就什么都断言不了，而 CI 没有 provider 凭据。本 stub 就是入库的答案：零依赖、一个 HTTP
// 接口（`POST /v1/embeddings`）、向量只由输入文本决定 —— 同一段文本，在任何机器、任何一轮都得到同一个向量。
// 它不是嵌入模型，只证明宿主那条 provider → 嵌入 → pgvector → 检索的路走得通。
//
// 向量配方：文本转小写、切 ASCII 单词、取 CJK 单字与相邻双字、每个 token 哈希进固定的 1024 维（FNV-1a）、
// 按词频加权（1 + ln tf），再做 L2 归一化。门禁的查询「年假怎么算」与文档 A 共享 年/假/算 与「年假」双字，
// 与文档 B 一无所共享，故 cosine(查询, A) 明显高于 cosine(查询, B)，第 0 条命中就是 A。`--selftest` 经 HTTP
// 接口断言这一点，而不只是测向量函数。
//
// 用法：
//   node scripts/embedding-stub.mjs                 # 监听 $STUB_PORT，默认 48191
//   node scripts/embedding-stub.mjs --port 0        # 交给系统选端口，并打印出来
//   node scripts/embedding-stub.mjs --selftest      # 跑确定性自检后退出
//
// `scripts/run-ai1-knowledge-with-stub.mjs` 以模块方式导入本文件、在自身进程里启动它，故 CI 那一步不需要从
// stdout 解析端口。
import http from 'node:http';
import path from 'node:path';
import { pathToFileURL } from 'node:url';

export const DIM = 1024;

const CJK = /[一-鿿]/;

/**
 * Tokens for the bag-of-words vector: ASCII words as `w:`, CJK characters as `c:`, and adjacent CJK
 * character pairs as `b:`. Pairs are what make 年假 count as a unit instead of two unrelated symbols.
 *
 * 词袋向量的 token：ASCII 单词记作 `w:`，CJK 单字记作 `c:`，相邻 CJK 双字记作 `b:`。双字让「年假」作为一个
 * 单位计数，而不是两个互不相干的符号。
 */
export function tokenize(text) {
  const s = String(text ?? '').toLowerCase();
  const tokens = [];
  for (const word of s.match(/[a-z0-9]+/g) ?? []) tokens.push(`w:${word}`);
  const cjk = [...s].filter((ch) => CJK.test(ch));
  for (const ch of cjk) tokens.push(`c:${ch}`);
  for (let i = 0; i + 1 < cjk.length; i += 1) tokens.push(`b:${cjk[i]}${cjk[i + 1]}`);
  return tokens;
}

/**
 * FNV-1a, 32-bit. Stable across runs and platforms, which is the whole point.
 * FNV-1a，32 位。跨轮次、跨平台稳定 —— 这正是它存在的意义。
 */
function fnv1a(str) {
  let h = 0x811c9dc5;
  for (let i = 0; i < str.length; i += 1) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 0x01000193) >>> 0;
  }
  return h >>> 0;
}

/**
 * The embedding for one text: term-frequency weights hashed into `dim` buckets, then L2-normalised.
 * Rounded to six decimals so a selftest can compare exact arrays.
 *
 * 单段文本的嵌入：词频权重哈希进 `dim` 个桶，再做 L2 归一化。保留六位小数，使自检可以逐元素精确比较。
 */
export function embed(text, dim = DIM) {
  const counts = new Map();
  for (const token of tokenize(text)) counts.set(token, (counts.get(token) ?? 0) + 1);
  const v = new Float64Array(dim);
  for (const [token, tf] of counts) v[fnv1a(token) % dim] += 1 + Math.log(tf);
  let norm = 0;
  for (const x of v) norm += x * x;
  norm = Math.sqrt(norm) || 1;
  return Array.from(v, (x) => Number((x / norm).toFixed(6)));
}

/**
 * Cosine similarity of two equal-length vectors.
 * 两个等长向量的余弦相似度。
 */
export function cosine(a, b) {
  let dot = 0;
  let na = 0;
  let nb = 0;
  const n = Math.min(a.length, b.length);
  for (let i = 0; i < n; i += 1) {
    dot += a[i] * b[i];
    na += a[i] * a[i];
    nb += b[i] * b[i];
  }
  return dot / (Math.sqrt(na * nb) || 1);
}

function embeddingsPayload(input, model) {
  const texts = Array.isArray(input) ? input.map((t) => String(t ?? '')) : [String(input ?? '')];
  return {
    object: 'list',
    data: texts.map((text, index) => ({ object: 'embedding', index, embedding: embed(text) })),
    model: model || 'deterministic-stub-1024',
    usage: {
      prompt_tokens: texts.reduce((n, t) => n + tokenize(t).length, 0),
      total_tokens: texts.reduce((n, t) => n + tokenize(t).length, 0),
    },
  };
}

function sendJson(res, status, body) {
  const json = JSON.stringify(body);
  res.writeHead(status, { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(json) });
  res.end(json);
}

export function createEmbeddingServer() {
  return http.createServer((req, res) => {
    const { pathname } = new URL(req.url ?? '/', 'http://127.0.0.1');
    if (req.method === 'GET' && pathname === '/health') {
      sendJson(res, 200, { status: 'ok', dim: DIM });
      return;
    }
    if (req.method === 'POST' && (pathname === '/v1/embeddings' || pathname === '/embeddings')) {
      let body = '';
      req.on('data', (chunk) => {
        body += chunk;
        if (body.length > 10 * 1024 * 1024) req.destroy();
      });
      req.on('end', () => {
        try {
          const parsed = JSON.parse(body || '{}');
          if (parsed.input === undefined) {
            sendJson(res, 400, { error: { message: 'missing `input`', type: 'invalid_request_error' } });
            return;
          }
          sendJson(res, 200, embeddingsPayload(parsed.input, parsed.model));
        } catch (e) {
          sendJson(res, 400, { error: { message: String(e), type: 'invalid_request_error' } });
        }
      });
      return;
    }
    sendJson(res, 404, { error: { message: `no route for ${req.method} ${pathname}`, type: 'not_found' } });
  });
}

/**
 * Start the server and resolve once it is listening; `port: 0` lets the OS choose.
 * 启动服务并在监听后 resolve；`port: 0` 交给系统选端口。
 */
export function startEmbeddingStub({ host = '127.0.0.1', port = 0 } = {}) {
  const server = createEmbeddingServer();
  return new Promise((resolve, reject) => {
    server.once('error', reject);
    server.listen(port, host, () => {
      const actual = server.address().port;
      resolve({
        server,
        host,
        port: actual,
        url: `http://${host}:${actual}`,
        close: () =>
          new Promise((done) => {
            server.close(() => done());
            // Keep-alive connections from the host would otherwise hold `close()` open.
            // 宿主留下的 keep-alive 连接否则会拖住 `close()`。
            server.closeAllConnections?.();
          }),
      });
    });
  });
}

const QUERY = '年假怎么算';
const DOC_A = 'gate-selftest 年假按工龄计算：满一年五天，满三年十天，满十年十五天。年假需提前在系统提交申请。';
const DOC_B = 'gate-selftest-b 会议室通过日历系统预订，超过两小时的会议需提前一天预订。';

function fail(message) {
  console.error(`FAIL  ${message}`);
  return 1;
}

export async function selftest() {
  const a = embed(DOC_A);
  const again = embed(DOC_A);
  if (a.length !== DIM) return fail(`vector length ${a.length}, expected ${DIM}`);
  if (JSON.stringify(a) !== JSON.stringify(again)) return fail('the same text produced two different vectors');
  const norm = Math.sqrt(a.reduce((s, x) => s + x * x, 0));
  if (Math.abs(norm - 1) > 1e-3) return fail(`vector norm ${norm}, expected 1`);
  const directA = cosine(embed(QUERY), a);
  const directB = cosine(embed(QUERY), embed(DOC_B));
  if (!(directA > directB + 0.1)) return fail(`cosine(query, A)=${directA} is not above cosine(query, B)=${directB} by 0.1`);

  const stub = await startEmbeddingStub({ port: 0 });
  try {
    const res = await fetch(`${stub.url}/v1/embeddings`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ input: [DOC_A, DOC_B], model: 'selftest' }),
    });
    if (res.status !== 200) return fail(`HTTP ${res.status} from the embeddings route`);
    const json = await res.json();
    if (json.object !== 'list' || json.data?.length !== 2) return fail('response is not an OpenAI embeddings list');
    if (json.data[0].embedding.length !== DIM) return fail(`HTTP vector length ${json.data[0].embedding.length}, expected ${DIM}`);
    const httpA = cosine(embed(QUERY), json.data[0].embedding);
    const httpB = cosine(embed(QUERY), json.data[1].embedding);
    if (!(httpA > httpB)) return fail(`over HTTP cosine(query, A)=${httpA} is not above B=${httpB}`);
    const health = await fetch(`${stub.url}/health`);
    if (health.status !== 200) return fail(`HTTP ${health.status} from /health`);
  } finally {
    await stub.close();
  }

  console.log(`PASS  dim=${DIM} norm≈1 deterministic; cosine(query,A)=${directA.toFixed(4)} > cosine(query,B)=${directB.toFixed(4)}; HTTP surface answers`);
  console.log('READING embeddingStub=1 hitAt0IsDocA=1');
  return 0;
}

function usage() {
  console.log('usage: node scripts/embedding-stub.mjs [--port N] [--selftest]');
}

async function main() {
  const args = process.argv.slice(2);
  if (args.includes('--help') || args.includes('-h')) {
    usage();
    return 0;
  }
  if (args.includes('--selftest')) return selftest();

  const portAt = args.indexOf('--port');
  const port = portAt >= 0 ? Number(args[portAt + 1]) : Number(process.env.STUB_PORT || 48191);
  if (!Number.isInteger(port) || port < 0 || port > 65535) {
    console.error('the port must be an integer between 0 and 65535');
    return 64;
  }
  const stub = await startEmbeddingStub({ port });
  console.log(`embedding stub listening on ${stub.url}/v1 (dim=${DIM}, deterministic)`);
  // stay alive until killed
  // 保持存活直到被关掉
  return null;
}

const invokedDirectly = process.argv[1] && import.meta.url === pathToFileURL(path.resolve(process.argv[1])).href;
if (invokedDirectly) {
  main()
    .then((code) => {
      if (code !== null) process.exitCode = code;
    })
    .catch((e) => {
      console.error(e);
      process.exitCode = 1;
    });
}
