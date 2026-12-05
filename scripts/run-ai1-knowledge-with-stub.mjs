#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// ── English ─────────────────────────────────────────────────────────────────────
// Run `scripts/run-ai1-knowledge-scenarios.mjs` against the committed deterministic embedding stub.
//
// The gate needs a running host *and* an embedding endpoint. The host is the CI job's job; the endpoint is
// `scripts/embedding-stub.mjs`, started here in this process, on an OS-chosen port. This wrapper:
//
//   1. starts the stub and waits until it answers a real embedding request with `DIM` dimensions;
//   2. points `AI1_EMBEDDING_BASE_URL` / `AI1_EMBEDDING_API_KEY` / `AI1_EMBEDDING_MODEL` at it, unless the
//      caller already configured an embedding model (then the caller's real provider is used untouched);
//   3. runs the gate with inherited stdio;
//   4. stops the stub in a `finally`, and exits with the gate's own code.
//
// Exit codes are the gate's: 0 green, 1 a failed assertion or no stack, 2 cannot decide. A failure to start
// the stub is exit 1 — infrastructure, not an undecided gate. This is what makes the gate an ordinary
// stack-bound gate in CI instead of a local-only one.
//
// 用入库的确定性嵌入 stub 跑 `scripts/run-ai1-knowledge-scenarios.mjs`。
//
// 门禁既要一个跑着的宿主，也要一个嵌入端点。宿主由 CI job 负责；端点就是 `scripts/embedding-stub.mjs`，
// 由本文件在自身进程里、用系统分配的端口启动。本包装脚本：
//
//   1. 起 stub，并等它对一次真实嵌入请求答出 `DIM` 维；
//   2. 把 `AI1_EMBEDDING_BASE_URL` / `AI1_EMBEDDING_API_KEY` / `AI1_EMBEDDING_MODEL` 指向它 —— 除非调用方
//      自己已经配好嵌入模型，那就原样用调用方的真 provider；
//   3. 以继承的 stdio 跑门禁；
//   4. 在 `finally` 里停掉 stub，并把门禁自己的退出码原样传出。
//
// 退出码就是门禁的：0 通过，1 断言失败或没有栈，2 判不了。stub 起不来是 exit 1 —— 基础设施问题，不是「判
// 不了」。正因如此，这道门在 CI 里是一道普通的栈门，而不是只在本地跑的门。
import { spawn } from 'node:child_process';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

import { DIM, startEmbeddingStub } from './embedding-stub.mjs';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const GATE = path.join(HERE, 'run-ai1-knowledge-scenarios.mjs');
const PROBE_TIMEOUT_MS = 10_000;

function configured(env) {
  const has = (name) => typeof env[name] === 'string' && env[name].trim() !== '';
  if (has('AI1_EMBEDDING_MODEL_ID')) return true;
  return ['AI1_EMBEDDING_BASE_URL', 'AI1_EMBEDDING_API_KEY', 'AI1_EMBEDDING_MODEL'].every(has);
}

/**
 * Send one real embedding request until the stub answers `DIM` dimensions or the timeout expires.
 * 反复发一次真实嵌入请求，直到 stub 答出 `DIM` 维或超时。
 */
async function waitUntilAnswering(baseUrl) {
  const deadline = Date.now() + PROBE_TIMEOUT_MS;
  let last = 'no attempt made';
  while (Date.now() < deadline) {
    try {
      const res = await fetch(`${baseUrl}/embeddings`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ input: 'readiness', model: 'probe' }),
      });
      if (res.ok) {
        const json = await res.json();
        const dim = json?.data?.[0]?.embedding?.length;
        if (dim === DIM) return;
        last = `answered ${dim ?? 'no'} dimensions, expected ${DIM}`;
      } else {
        last = `HTTP ${res.status}`;
      }
    } catch (e) {
      last = e.message;
    }
    await new Promise((resolve) => setTimeout(resolve, 100));
  }
  throw new Error(`the embedding stub did not answer with ${DIM} dimensions in ${PROBE_TIMEOUT_MS} ms (${last})`);
}

function runGate(env) {
  const child = spawn(process.execPath, [GATE], { env, stdio: 'inherit' });
  for (const signal of ['SIGINT', 'SIGTERM']) {
    process.on(signal, () => child.kill(signal));
  }
  return new Promise((resolve, reject) => {
    child.on('error', reject);
    child.on('exit', (code, signal) => resolve(code ?? (signal ? 1 : 1)));
  });
}

async function main() {
  const env = { ...process.env };
  let stub = null;
  try {
    if (configured(env)) {
      console.log('embedding model configured by the caller; the committed stub is not started');
    } else {
      stub = await startEmbeddingStub({ port: 0 });
      const baseUrl = `${stub.url}/v1`;
      await waitUntilAnswering(baseUrl);
      env.AI1_EMBEDDING_BASE_URL = baseUrl;
      env.AI1_EMBEDDING_API_KEY = 'deterministic-stub-not-a-secret';
      env.AI1_EMBEDDING_MODEL = 'deterministic-stub-1024';
      console.log(`embedding stub ready at ${baseUrl} (deterministic, dim=${DIM})`);
    }
    return await runGate(env);
  } finally {
    if (stub) await stub.close();
  }
}

main()
  .then((code) => {
    process.exitCode = code;
  })
  .catch((e) => {
    console.error(e);
    process.exitCode = 1;
  });
