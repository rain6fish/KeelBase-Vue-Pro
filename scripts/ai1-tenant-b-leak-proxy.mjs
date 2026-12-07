#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// A fault-injection proxy for the tenant-B gate: it sits in front of the **real host** and, in `leak`
// mode only, rewrites the one response that matters — tenant B's own-header `GET /ai1/knowledge/get` —
// so the gate's real HTTP client receives a tenant-1 row. Every other request is forwarded untouched,
// including the administrator's `/get`, the header-check request (tenant-1 header) and every write.
//
// What this proves and what it does not: the host, the database and the tenant interceptor are all real,
// and tenant B is a real caller created through the host's own APIs; the leaked row, however, is supplied
// by this proxy, not by the server. A red run therefore says "the gate catches a leaking HTTP boundary",
// not "the server leaks". The gate's own `/search`, page and header-check assertions still exercise the
// real host unchanged.
//
//   node scripts/ai1-tenant-b-leak-proxy.mjs --port 48196 --upstream http://127.0.0.1:48195 --mode pass
//   node scripts/ai1-tenant-b-leak-proxy.mjs --port 48196 --upstream http://127.0.0.1:48195 --mode leak
//
// `pass` is a transparent forwarder (the green run); `leak` injects the row (the red run). The proxy
// never writes to the database, so the tenant-1 business-state fingerprint must be identical in both
// runs — that is the second half of the acceptance reading.
//
// ---
//
// 给租户 B 门用的故障注入代理：它坐在**真实宿主**前面，只在 `leak` 模式下改写一条应答 —— tenant B 用
// 自己请求头的 `GET /ai1/knowledge/get` —— 让门的真实 HTTP 客户端收到一条 tenant-1 的行。其余请求原样
// 转发，包括管理员的 `/get`、头校验那一例（tenant-1 头）与所有写操作。
//
// 它证明什么、不证明什么：宿主、数据库与租户拦截器都是真的，tenant B 是经宿主自己的接口建出来的真实
// 调用方；但那条泄漏的行由本代理提供，不是服务器给的。故红跑说明「门能逮住一个泄漏的 HTTP 边界」，
// **不是**「服务器在泄漏」。门自己的 `/search`、分页与头校验断言仍原样打在真实宿主上。
//
//   node scripts/ai1-tenant-b-leak-proxy.mjs --port 48196 --upstream http://127.0.0.1:48195 --mode pass
//   node scripts/ai1-tenant-b-leak-proxy.mjs --port 48196 --upstream http://127.0.0.1:48195 --mode leak
//
// `pass` 是透明转发（绿跑）；`leak` 注入那一行（红跑）。代理从不写数据库，故 tenant-1 的业务状态指纹
// 在两跑里必须一致 —— 那是验收读数的另一半。
import http from 'node:http';
import { pathToFileURL } from 'node:url';

const MODES = new Set(['pass', 'leak']);
const INJECTED_PATH = '/admin-api/ai1/knowledge/get';

/**
 * Start the proxy. `mode` picks pass-through or injection; the result carries `port`, the live `state`
 * (counts and the requests seen) and a `close()`.
 * 启动代理。`mode` 选透传或注入；结果带 `port`、实时 `state`（计数与见过的请求）和 `close()`。
 */
export function startLeakProxy({ upstream, mode = 'pass', port = 0, host = '127.0.0.1', tenantAId = '1' } = {}) {
  if (!upstream) throw new Error('upstream is required');
  if (!MODES.has(mode)) throw new Error(`mode must be one of ${[...MODES].join(', ')}`);
  const target = new URL(upstream);
  const state = { mode, injected: 0, forwarded: 0, requests: [] };

  const server = http.createServer(async (req, res) => {
    const chunks = [];
    for await (const chunk of req) chunks.push(chunk);
    const body = Buffer.concat(chunks);
    const url = new URL(req.url, 'http://127.0.0.1');
    const tenant = String(req.headers['tenant-id'] ?? '');
    state.requests.push({ method: req.method, path: url.pathname, tenant });

    // Only tenant B's own-header `/get` is rewritten. The administrator and the header-check request
    // carry tenant 1 and must keep reaching the real host.
    // 只改写 tenant B 自己请求头下的 `/get`。管理员与头校验那一例带的是 tenant 1，必须继续打到真实宿主。
    const isTenantBGet = req.method === 'GET' && url.pathname === INJECTED_PATH && tenant !== tenantAId;
    if (state.mode === 'leak' && isTenantBGet) {
      state.injected += 1;
      const id = Number(url.searchParams.get('id'));
      console.log(`  injected ${req.method} ${url.pathname}?id=${id} (tenant=${tenant})`);
      res.writeHead(200, { 'content-type': 'application/json' });
      res.end(JSON.stringify({
        code: 0,
        msg: '',
        data: { id, tenantId: Number(tenantAId), name: 'tenant-1 kb (injected by the leak proxy)' }
      }));
      return;
    }

    state.forwarded += 1;
    const headers = {};
    for (const [key, value] of Object.entries(req.headers)) {
      if (key === 'host' || key === 'connection' || key === 'content-length' || key === 'content-encoding') continue;
      headers[key] = value;
    }
    headers.host = target.host;
    if (body.length) headers['content-length'] = String(body.length);
    try {
      const upstreamRes = await fetch(new URL(req.url, target), {
        method: req.method,
        headers,
        body: body.length ? body : undefined,
        redirect: 'manual'
      });
      // fetch decompresses the payload, so `content-encoding` must not be copied onto the plain bytes.
      // fetch 已解压载荷，故不能把 `content-encoding` 抄到这份明文上。
      const payload = Buffer.from(await upstreamRes.arrayBuffer());
      const outHeaders = {};
      upstreamRes.headers.forEach((value, key) => {
        if (key === 'content-encoding' || key === 'content-length' || key === 'transfer-encoding') return;
        outHeaders[key] = value;
      });
      outHeaders['content-length'] = String(payload.length);
      res.writeHead(upstreamRes.status, outHeaders);
      res.end(payload);
    } catch (e) {
      res.writeHead(502, { 'content-type': 'application/json' });
      res.end(JSON.stringify({ code: 502, msg: `leak proxy cannot reach ${target.origin}: ${e.message}` }));
    }
  });

  return new Promise((resolve) => {
    server.listen(port, host, () => {
      resolve({ port: server.address().port, state, close: () => new Promise((done) => server.close(done)) });
    });
  });
}

// Only run when invoked directly, so the test file can import the factory.
// 仅在直接运行时执行，好让测试文件 import 这个工厂。
const invokedDirectly = process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href;
if (invokedDirectly) {
  const args = process.argv.slice(2);
  const arg = (name, fallback) => {
    const i = args.indexOf(`--${name}`);
    return i >= 0 && args[i + 1] !== undefined ? args[i + 1] : fallback;
  };
  const port = Number(arg('port', process.env.AI1_LEAK_PROXY_PORT || '48196'));
  const upstream = arg('upstream', process.env.AI1_LEAK_PROXY_UPSTREAM || 'http://127.0.0.1:48080');
  const mode = arg('mode', process.env.AI1_LEAK_PROXY_MODE || 'pass');
  if (!MODES.has(mode)) {
    console.error(`mode must be one of ${[...MODES].join(', ')} (got ${mode})`);
    process.exit(2);
  }
  const proxy = await startLeakProxy({ upstream, mode, port });
  console.log(`ai1 leak proxy listening on http://127.0.0.1:${proxy.port} -> ${upstream} (mode=${mode})`);
  console.log(`watching ${INJECTED_PATH}; tenant ${'1'} is never rewritten`);
  const shutdown = async () => {
    await proxy.close();
    console.log(`SUMMARY mode=${mode} injected=${proxy.state.injected} forwarded=${proxy.state.forwarded}`);
    process.exit(0);
  };
  process.on('SIGINT', shutdown);
  process.on('SIGTERM', shutdown);
}
