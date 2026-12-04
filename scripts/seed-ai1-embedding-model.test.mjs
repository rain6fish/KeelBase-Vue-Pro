// SPDX-License-Identifier: Apache-2.0
// Contract tests for the embedding provider/model seed: the fail-closed checks, the probe that writes
// nothing when it fails, the optional dimension assertion, and the second run that reuses both rows.
//
// The fake host answers the embedding probe and the four admin routes the script uses, and counts the
// creates — so "nothing was created" and "reused" are readings, not claims.
//
// 嵌入 Provider/模型种子的契约测试：失败关闭那几处、探测失败时什么都不写、可选的维度断言、以及第二次运行复用两行。
//
// 假宿主应答嵌入探测与脚本用到的四条管理路由，并数下创建次数 —— 于是「什么都没建」与「复用了」都是读数，不是说法。
//
// usage: node --test scripts/seed-ai1-embedding-model.test.mjs

import test from 'node:test'
import assert from 'node:assert/strict'
import http from 'node:http'
import { spawn } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const SCRIPT = fileURLToPath(new URL('./seed-ai1-embedding-model.mjs', import.meta.url))
const DIMENSION = 4
const VECTOR = [0.1, 0.2, 0.3, 0.4]

const BASE_ENV = {
  AI1_EMBEDDING_API_KEY: 'embedding-key',
  AI1_EMBEDDING_MODEL: 'test-embedding',
  KEELBASE_ADMIN_PASS: 'admin-pass'
}

function startFake({ dimension = DIMENSION } = {}) {
  const state = {
    providers: [],
    models: [],
    creates: { provider: 0, model: 0 },
    logins: 0
  }

  const server = http.createServer((req, res) => {
    const url = new URL(req.url, 'http://127.0.0.1')
    let raw = ''
    req.on('data', (chunk) => { raw += chunk })
    req.on('end', () => {
      const send = (code, body) => {
        res.writeHead(code, { 'Content-Type': 'application/json' })
        res.end(JSON.stringify(body))
      }
      if (req.method === 'POST' && url.pathname === '/v1/embeddings') {
        return send(200, { data: [{ embedding: Array.from({ length: dimension }, (_, i) => VECTOR[i % VECTOR.length]) }] })
      }
      if (req.method === 'POST' && url.pathname === '/admin-api/system/auth/login') {
        state.logins++
        return send(200, { code: 0, data: { accessToken: 'fake-token' } })
      }
      if (req.method === 'GET' && url.pathname === '/admin-api/ai1/provider/page') {
        return send(200, { code: 0, data: { list: state.providers.map((p) => ({ ...p })) } })
      }
      if (req.method === 'POST' && url.pathname === '/admin-api/ai1/provider/create') {
        state.creates.provider++
        const body = JSON.parse(raw || '{}')
        const id = state.providers.length + 1
        state.providers.push({ id, name: body.name, baseUrl: body.baseUrl, status: body.status })
        return send(200, { code: 0, data: id })
      }
      if (req.method === 'GET' && url.pathname === '/admin-api/ai1/model/page') {
        return send(200, { code: 0, data: { list: state.models.map((m) => ({ ...m })) } })
      }
      if (req.method === 'POST' && url.pathname === '/admin-api/ai1/model/create') {
        state.creates.model++
        const body = JSON.parse(raw || '{}')
        const id = state.models.length + 1
        state.models.push({ id, providerId: body.providerId, model: body.model, type: body.type, status: body.status })
        return send(200, { code: 0, data: id })
      }
      res.writeHead(404)
      res.end()
    })
  })

  return new Promise((resolve) => {
    server.listen(0, '127.0.0.1', () => {
      const { port } = server.address()
      resolve({ port, state, close: () => new Promise((done) => server.close(done)) })
    })
  })
}

function runScript(env) {
  return new Promise((resolve) => {
    const child = spawn(process.execPath, [SCRIPT], {
      env: { ...process.env, ...env },
      stdio: ['ignore', 'pipe', 'pipe']
    })
    let stdout = ''
    let stderr = ''
    child.stdout.on('data', (d) => { stdout += d })
    child.stderr.on('data', (d) => { stderr += d })
    child.on('close', (code) => resolve({ code, stdout, stderr }))
  })
}

function envFor(host, extra = {}) {
  return {
    HOST_URL: `http://127.0.0.1:${host.port}`,
    AI1_EMBEDDING_BASE_URL: `http://127.0.0.1:${host.port}/v1`,
    ...BASE_ENV,
    ...extra
  }
}

async function withHost(options, body) {
  const host = await startFake(options)
  try {
    return await body(host)
  } finally {
    await host.close()
  }
}

test('a missing variable stops before the probe and before login', { timeout: 20000 }, () => withHost({}, async (host) => {
  const env = envFor(host)
  delete env.AI1_EMBEDDING_MODEL
  const r = await runScript(env)
  assert.equal(r.code, 2)
  assert.match(r.stderr, /AI1_EMBEDDING_MODEL/)
  assert.equal(host.state.logins, 0)
  assert.deepEqual(host.state.creates, { provider: 0, model: 0 })
}))

test('an unreachable embedding endpoint creates nothing and never signs in', { timeout: 20000 }, async () => {
  const r = await runScript({
    ...BASE_ENV,
    HOST_URL: 'http://127.0.0.1:1',
    AI1_EMBEDDING_BASE_URL: 'http://127.0.0.1:1/v1'
  })
  assert.equal(r.code, 3)
  assert.match(r.stderr, /nothing was created|没有创建任何东西/)
})

test('a dimension mismatch stops before login', { timeout: 20000 }, () => withHost({}, async (host) => {
  const r = await runScript(envFor(host, { AI1_EMBEDDING_DIMENSIONS: String(DIMENSION + 1) }))
  assert.equal(r.code, 3)
  assert.match(r.stderr, /AI1_EMBEDDING_DIMENSIONS/)
  assert.equal(host.state.logins, 0)
  assert.deepEqual(host.state.creates, { provider: 0, model: 0 })
}))

test('a non-integer dimension is a usage error', { timeout: 20000 }, () => withHost({}, async (host) => {
  const r = await runScript(envFor(host, { AI1_EMBEDDING_DIMENSIONS: 'big' }))
  assert.equal(r.code, 2)
  assert.equal(host.state.logins, 0)
}))

test('the first run creates provider and model; the second reuses both', { timeout: 20000 }, () => withHost({}, async (host) => {
  const env = envFor(host, { AI1_EMBEDDING_DIMENSIONS: String(DIMENSION) })

  const first = await runScript(env)
  assert.equal(first.code, 0, first.stderr)
  const firstOut = JSON.parse(first.stdout)
  assert.equal(firstOut.dimension, DIMENSION)
  assert.equal(firstOut.providerCreated, true)
  assert.equal(firstOut.modelCreated, true)
  assert.deepEqual(host.state.creates, { provider: 1, model: 1 })

  const second = await runScript(env)
  assert.equal(second.code, 0, second.stderr)
  const secondOut = JSON.parse(second.stdout)
  assert.equal(secondOut.providerCreated, false)
  assert.equal(secondOut.modelCreated, false)
  assert.equal(secondOut.providerId, firstOut.providerId)
  assert.equal(secondOut.modelId, firstOut.modelId)
  assert.deepEqual(host.state.creates, { provider: 1, model: 1 })
}))
