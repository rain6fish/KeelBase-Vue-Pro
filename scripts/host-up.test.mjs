#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Keeper for the inputs of `scripts/host-up.sh`. The wrapper and `bootstrap-gates-datastore.sh` name
// the same inputs differently, and a caller who copies the bootstrap names used to get a silent run on
// the default ports/containers — exactly the failure a non-author replay hit on 2026-12-09. These
// tests pin the two halves that need no Docker: `--help` names the wrapper's inputs, and every
// bootstrap-only name is rejected with the variable to use instead.
//
// `scripts/host-up.sh` 输入名的看门测试。包装器与 `bootstrap-gates-datastore.sh` 对同一组输入用了不同的
// 名字，照抄 bootstrap 名字的调用过去会静默跑在默认端口/容器上 —— 这正是 2026-12-09 非作者复读撞上的失败。
// 这里钉住两件不需要 Docker 的事：`--help` 列出包装器的输入名；每个只在 bootstrap 里用的名字都会被拒绝，
// 并指出该改用哪个变量。
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { spawn, spawnSync } from 'node:child_process'
import { createServer } from 'node:http'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const HERE = dirname(fileURLToPath(import.meta.url))
const WRAPPER = join(HERE, 'host-up.sh')
const STATE = join(process.env.TEMP ?? '/tmp', 'host-up-test-state')

const run = (env, ...args) =>
  spawnSync('bash', [WRAPPER, ...args], {
    cwd: HERE,
    encoding: 'utf8',
    env: { ...process.env, HOST_UP_STATE: STATE, ...env },
  })

const runAsync = (env, ...args) =>
  new Promise((resolve) => {
    const child = spawn('bash', [WRAPPER, ...args], {
      cwd: HERE,
      env: { ...process.env, HOST_UP_STATE: STATE, ...env },
    })
    let output = ''
    child.stdout.on('data', (chunk) => { output += chunk })
    child.stderr.on('data', (chunk) => { output += chunk })
    child.on('close', (status) => resolve({ status, output }))
  })

test('--help names the wrapper inputs and the foreign-200 rule', () => {
  const result = run({}, '--help')
  const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
  assert.equal(result.status, 0, `--help exited ${result.status}:\n${output}`)
  for (const name of ['GATES_PG_CONTAINER', 'GATES_REDIS_CONTAINER', 'GATES_DB', 'WAIT_SECONDS']) {
    assert.match(output, new RegExp(name), `--help does not mention ${name}`)
  }
  assert.match(output, /foreign host's 200 stops the run/, '--help does not state the foreign-200 rule')
})

test('bootstrap-only names are rejected with the wrapper name to use', () => {
  const mapping = {
    PG_CONTAINER: 'GATES_PG_CONTAINER',
    REDIS_CONTAINER: 'GATES_REDIS_CONTAINER',
    PG_DB: 'GATES_DB',
    PG_PORT: 'GATES_PG_PORT',
    REDIS_PORT: 'GATES_REDIS_PORT',
  }
  for (const [oldName, newName] of Object.entries(mapping)) {
    const result = run({ [oldName]: 'from-bootstrap' }, 'status')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 2, `${oldName} was not rejected (exit ${result.status}):\n${output}`)
    assert.match(output, new RegExp(newName), `${oldName} rejection does not name ${newName}`)
  }
})

test('a 200 without this script\'s pid file is reported as foreign, never as ours', async () => {
  const server = createServer((_req, res) => { res.writeHead(200); res.end('{}') })
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve))
  const { port } = server.address()
  try {
    const result = await runAsync({ HOST_PORT: String(port) }, 'status')
    assert.equal(result.status, 0, `status exited ${result.status}:\n${result.output}`)
    assert.match(result.output, /health: 200/, 'the 200 on the port was not seen')
    assert.match(result.output, /owner:\s+foreign/, 'a foreign 200 was not labelled foreign')
  } finally {
    server.close()
  }
})
