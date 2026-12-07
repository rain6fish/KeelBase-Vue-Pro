#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Fixtures for the tenant-B leak proxy: only tenant B's own-header `/get` is rewritten in `leak` mode,
// every other request reaches the upstream untouched, and `pass` mode forwards that request too. The
// upstream here is a fake, so these are unit-level checks of the proxy's rewriting rule — the live
// red/green runs against the real host are recorded in the W6 hand-off.
//
// Run: node --test scripts/ai1-tenant-b-leak-proxy.test.mjs
//
// ---
//
// 给租户 B 泄漏代理的夹具：`leak` 模式下只改写 tenant B 自己请求头的 `/get`，其余请求原样到达上游，
// `pass` 模式下连那一条也转发。这里的上游是假的，故这些是代理改写规则的单元级检查 —— 打在真实宿主上的
// 红/绿两跑记在 W6 交接件里。
//
// 运行：node --test scripts/ai1-tenant-b-leak-proxy.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import { startLeakProxy } from './ai1-tenant-b-leak-proxy.mjs';

function startUpstream() {
  const state = { requests: [] };
  const server = http.createServer(async (req, res) => {
    const chunks = [];
    for await (const chunk of req) chunks.push(chunk);
    const url = new URL(req.url, 'http://127.0.0.1');
    state.requests.push({
      method: req.method,
      path: url.pathname,
      tenant: String(req.headers['tenant-id'] ?? ''),
      body: Buffer.concat(chunks).toString('utf8')
    });
    res.writeHead(200, { 'content-type': 'application/json' });
    res.end(JSON.stringify({ code: 0, msg: '', data: null, upstream: true }));
  });
  return new Promise((resolve) => {
    server.listen(0, '127.0.0.1', () => {
      resolve({ port: server.address().port, state, close: () => new Promise((done) => server.close(done)) });
    });
  });
}

test('pass mode forwards tenant B\'s /get untouched', async () => {
  const upstream = await startUpstream();
  const proxy = await startLeakProxy({ upstream: `http://127.0.0.1:${upstream.port}`, mode: 'pass' });
  try {
    const res = await fetch(`http://127.0.0.1:${proxy.port}/admin-api/ai1/knowledge/get?id=42`, {
      headers: { 'tenant-id': '9002', Authorization: 'Bearer token-B' }
    });
    const json = await res.json();
    assert.equal(json.upstream, true);
    assert.equal(json.data, null);
    assert.equal(proxy.state.injected, 0);
    assert.equal(proxy.state.forwarded, 1);
    assert.equal(upstream.state.requests.length, 1);
    assert.equal(upstream.state.requests[0].tenant, '9002');
  } finally {
    await proxy.close();
    await upstream.close();
  }
});

test('leak mode rewrites only tenant B\'s own-header /get and does not reach the upstream', async () => {
  const upstream = await startUpstream();
  const proxy = await startLeakProxy({ upstream: `http://127.0.0.1:${upstream.port}`, mode: 'leak' });
  try {
    const res = await fetch(`http://127.0.0.1:${proxy.port}/admin-api/ai1/knowledge/get?id=42`, {
      headers: { 'tenant-id': '9002', Authorization: 'Bearer token-B' }
    });
    const json = await res.json();
    assert.equal(json.code, 0);
    assert.deepEqual(json.data, {
      id: 42,
      tenantId: 1,
      name: 'tenant-1 kb (injected by the leak proxy)'
    });
    assert.equal(proxy.state.injected, 1);
    assert.equal(proxy.state.forwarded, 0);
    assert.equal(upstream.state.requests.length, 0);
  } finally {
    await proxy.close();
    await upstream.close();
  }
});

test('the administrator\'s /get and the header-check request still reach the upstream', async () => {
  const upstream = await startUpstream();
  const proxy = await startLeakProxy({ upstream: `http://127.0.0.1:${upstream.port}`, mode: 'leak' });
  try {
    const admin = await fetch(`http://127.0.0.1:${proxy.port}/admin-api/ai1/knowledge/get?id=42`, {
      headers: { 'tenant-id': '1', Authorization: 'Bearer token-admin' }
    }).then((r) => r.json());
    const headerCheck = await fetch(`http://127.0.0.1:${proxy.port}/admin-api/ai1/knowledge/get?id=42`, {
      headers: { 'tenant-id': '1', Authorization: 'Bearer token-B' }
    }).then((r) => r.json());
    assert.equal(admin.upstream, true, 'the administrator request must not be rewritten');
    assert.equal(headerCheck.upstream, true, 'the header-check request must not be rewritten');
    assert.equal(proxy.state.injected, 0);
    assert.equal(proxy.state.forwarded, 2);
    assert.equal(upstream.state.requests.length, 2);
  } finally {
    await proxy.close();
    await upstream.close();
  }
});

test('other routes and methods are forwarded, with their bodies intact', async () => {
  const upstream = await startUpstream();
  const proxy = await startLeakProxy({ upstream: `http://127.0.0.1:${upstream.port}`, mode: 'leak' });
  try {
    await fetch(`http://127.0.0.1:${proxy.port}/admin-api/ai1/knowledge/search?id=42&query=x`, {
      headers: { 'tenant-id': '9002' }
    });
    await fetch(`http://127.0.0.1:${proxy.port}/admin-api/system/auth/login`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', 'tenant-id': '9002' },
      body: JSON.stringify({ username: 'ai1tenantb', password: 'x' })
    });
    assert.equal(proxy.state.injected, 0);
    assert.equal(proxy.state.forwarded, 2);
    const login = upstream.state.requests.find((r) => r.path === '/admin-api/system/auth/login');
    assert.equal(login.method, 'POST');
    assert.deepEqual(JSON.parse(login.body), { username: 'ai1tenantb', password: 'x' });
  } finally {
    await proxy.close();
    await upstream.close();
  }
});

test('an unreachable upstream answers 502 instead of hanging', async () => {
  const proxy = await startLeakProxy({ upstream: 'http://127.0.0.1:1', mode: 'pass' });
  try {
    const res = await fetch(`http://127.0.0.1:${proxy.port}/app/capabilities`);
    assert.equal(res.status, 502);
    const json = await res.json();
    assert.equal(json.code, 502);
  } finally {
    await proxy.close();
  }
});
