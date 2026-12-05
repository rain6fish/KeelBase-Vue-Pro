// SPDX-License-Identifier: Apache-2.0
// Contract tests for the console-assistant knowledge-base binding: exit codes, the no-op on a second
// run, the conflict that must not overwrite, and the read-back that makes "bound" a reading.
//
// The fake host answers the four routes the script uses and keeps its own state, so each test can
// assert what the script *did* (how many updates, with which payload) and not just what it printed.
//
// 控制台助手绑定知识库的契约测试：退出码、第二次运行是 no-op、不许覆盖的冲突、以及把「已绑定」变成读数的回读。
//
// 假宿主只答脚本用到的那四条路由，并自己保存状态，故每条用例都能断言脚本**做了什么**（更新几次、载荷是什么），
// 而不只是打印了什么。
//
// usage: node --test scripts/bind-ai1-console-assistant-kb.test.mjs

import test from 'node:test'
import assert from 'node:assert/strict'
import http from 'node:http'
import { spawn } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const SCRIPT = fileURLToPath(new URL('./bind-ai1-console-assistant-kb.mjs', import.meta.url))
const AGENT_ID = 9001
const KB_ID = 7

function startFakeHost({ knowledgeBaseIds = null, kbExists = true, kbName = '示例库', applyUpdate = true, agentExists = true } = {}) {
  const state = {
    agent: agentExists ? {
      id: AGENT_ID,
      name: '控制台助手',
      introduction: '抽屉里的助手',
      providerId: 9001,
      modelId: 9001,
      systemPrompt: '你是这个控制台里的助手。',
      knowledgeBaseIds,
      mcpIds: null,
      skillIds: null,
      status: 0
    } : null,
    updates: []
  }

  const server = http.createServer((req, res) => {
    const url = new URL(req.url, 'http://127.0.0.1')
    let raw = ''
    req.on('data', (chunk) => { raw += chunk })
    req.on('end', () => {
      const send = (body) => {
        res.writeHead(200, { 'Content-Type': 'application/json' })
        res.end(JSON.stringify(body))
      }
      if (req.method === 'POST' && url.pathname === '/admin-api/system/auth/login') {
        return send({ code: 0, data: { accessToken: 'fake-token' } })
      }
      if (req.method === 'GET' && url.pathname === '/admin-api/ai1/knowledge/get') {
        return send({ code: 0, data: kbExists ? { id: KB_ID, name: kbName } : null })
      }
      if (req.method === 'GET' && url.pathname === '/admin-api/ai1/agent/get') {
        return send({ code: 0, data: state.agent })
      }
      if (req.method === 'PUT' && url.pathname === '/admin-api/ai1/agent/update') {
        const body = JSON.parse(raw || '{}')
        state.updates.push(body)
        if (applyUpdate) state.agent = { ...state.agent, ...body }
        return send({ code: 0, data: true })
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
      env: { ...process.env, KEELBASE_ADMIN_PASS: 'admin-pass', ...env },
      stdio: ['ignore', 'pipe', 'pipe']
    })
    let stdout = ''
    let stderr = ''
    child.stdout.on('data', (d) => { stdout += d })
    child.stderr.on('data', (d) => { stderr += d })
    child.on('close', (code) => resolve({ code, stdout, stderr }))
  })
}

async function withHost(options, body) {
  const host = await startFakeHost(options)
  try {
    return await body(host)
  } finally {
    await host.close()
  }
}

test('an invalid AI1_ASSISTANT_KB_ID stops before touching the host', { timeout: 20000 }, async () => {
  const r = await runScript({ HOST_URL: 'http://127.0.0.1:1', AI1_ASSISTANT_KB_ID: 'not-a-number' })
  assert.equal(r.code, 2)
  assert.match(r.stderr, /AI1_ASSISTANT_KB_ID/)
  assert.equal(r.stdout, '')
})

test('binds an empty assistant, preserving its other fields', { timeout: 20000 }, () => withHost({ knowledgeBaseIds: null }, async (host) => {
  const r = await runScript({ HOST_URL: `http://127.0.0.1:${host.port}`, AI1_ASSISTANT_KB_ID: String(KB_ID) })
  assert.equal(r.code, 0, r.stderr)
  assert.equal(host.state.updates.length, 1)
  const sent = host.state.updates[0]
  assert.deepEqual(sent.knowledgeBaseIds, [KB_ID])
  assert.equal(sent.name, '控制台助手')
  assert.equal(sent.systemPrompt, '你是这个控制台里的助手。')
  assert.equal(sent.providerId, 9001)
  assert.equal(sent.modelId, 9001)
  assert.equal(sent.status, undefined)
  assert.match(r.stdout, /"changed": true/)
}))

test('a second run is a no-op: no update is sent', { timeout: 20000 }, () => withHost({ knowledgeBaseIds: null }, async (host) => {
  const env = { HOST_URL: `http://127.0.0.1:${host.port}`, AI1_ASSISTANT_KB_ID: String(KB_ID) }
  assert.equal((await runScript(env)).code, 0)
  const second = await runScript(env)
  assert.equal(second.code, 0, second.stderr)
  assert.equal(host.state.updates.length, 1)
  assert.match(second.stdout, /"changed": false/)
}))

test('an assistant bound to a different set is a conflict, not an overwrite', { timeout: 20000 }, () => withHost({ knowledgeBaseIds: [3] }, async (host) => {
  const r = await runScript({ HOST_URL: `http://127.0.0.1:${host.port}`, AI1_ASSISTANT_KB_ID: String(KB_ID) })
  assert.equal(r.code, 6)
  assert.equal(host.state.updates.length, 0)
  assert.deepEqual(host.state.agent.knowledgeBaseIds, [3])
}))

test('a missing knowledge base changes nothing', { timeout: 20000 }, () => withHost({ kbExists: false }, async (host) => {
  const r = await runScript({ HOST_URL: `http://127.0.0.1:${host.port}`, AI1_ASSISTANT_KB_ID: String(KB_ID) })
  assert.equal(r.code, 3)
  assert.equal(host.state.updates.length, 0)
}))

test('a knowledge-base name that does not match stops the binding', { timeout: 20000 }, () => withHost({ kbName: '别的库' }, async (host) => {
  const r = await runScript({
    HOST_URL: `http://127.0.0.1:${host.port}`,
    AI1_ASSISTANT_KB_ID: String(KB_ID),
    AI1_ASSISTANT_KB_NAME: '示例库'
  })
  assert.equal(r.code, 3)
  assert.equal(host.state.updates.length, 0)
}))

test('a missing assistant row stops the binding', { timeout: 20000 }, () => withHost({ agentExists: false }, async (host) => {
  const r = await runScript({ HOST_URL: `http://127.0.0.1:${host.port}`, AI1_ASSISTANT_KB_ID: String(KB_ID) })
  assert.equal(r.code, 5)
  assert.equal(host.state.updates.length, 0)
}))

test('an update that does not stick is reported from the read-back', { timeout: 20000 }, () => withHost({ knowledgeBaseIds: null, applyUpdate: false }, async (host) => {
  const r = await runScript({ HOST_URL: `http://127.0.0.1:${host.port}`, AI1_ASSISTANT_KB_ID: String(KB_ID) })
  assert.equal(r.code, 7)
  assert.equal(host.state.updates.length, 1)
}))
