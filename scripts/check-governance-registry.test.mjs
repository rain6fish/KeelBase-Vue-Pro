// SPDX-License-Identifier: Apache-2.0
//
// `check-governance-registry.mjs` 的绿必须来自「数到了东西」，不能来自「什么也没数到」。
//
// 每个用例在临时目录里搭一个最小的仓，把闸复制进去（闸以自身位置推 ROOT），再跑它读退出码：
// 根目录缺失、空树、以及一棵树里没有任何形状，三者都必须红；一棵有一条合法模块声明的树必须绿。
// 这样「空树判红」就不是一句声明，而是一条会被改坏的断言。
//
// English
//
// The green of `check-governance-registry.mjs` has to come from counting something, never from
// counting nothing.
//
// Each case builds a minimal repository in a temp directory, copies the gate into it (the gate derives
// ROOT from its own location), runs it and reads the exit code: a missing root, an empty tree, and a
// tree with no shape must all be red; a tree with one valid module declaration must be green. That
// turns "an empty tree is red" from a statement into an assertion an edit can break.
import test from 'node:test'
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { copyFileSync, mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const SCRIPT = join(dirname(fileURLToPath(import.meta.url)), 'check-governance-registry.mjs')
const OWN = 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase'
const HARNESS = 'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness'

function repo(t) {
  const root = mkdtempSync(join(tmpdir(), 'governance-registry-'))
  mkdirSync(join(root, 'scripts'), { recursive: true })
  copyFileSync(SCRIPT, join(root, 'scripts', 'check-governance-registry.mjs'))
  t.after(() => rmSync(root, { recursive: true, force: true }))
  return root
}

const write = (root, rel, text) => {
  const file = join(root, rel)
  mkdirSync(dirname(file), { recursive: true })
  writeFileSync(file, text)
}

const run = (root) =>
  spawnSync(process.execPath, [join(root, 'scripts', 'check-governance-registry.mjs')], { encoding: 'utf8' })

test('a missing scope root is red', (t) => {
  const root = repo(t)
  const r = run(root)
  assert.equal(r.status, 1)
  assert.match(`${r.stdout}${r.stderr}`, /scope root missing/)
})

test('an empty tree is red', (t) => {
  const root = repo(t)
  mkdirSync(join(root, OWN), { recursive: true })
  mkdirSync(join(root, HARNESS), { recursive: true })
  const r = run(root)
  assert.equal(r.status, 1)
  assert.match(`${r.stdout}${r.stderr}`, /no \.java file/)
})

test('a tree with no governed shape is red', (t) => {
  const root = repo(t)
  mkdirSync(join(root, HARNESS), { recursive: true })
  write(root, `${OWN}/Plain.java`, 'package demo;\nclass Plain {}\n')
  const r = run(root)
  assert.equal(r.status, 1)
  assert.match(`${r.stdout}${r.stderr}`, /no AI execution path/)
})

test('one declared module is green — the check is not vacuous', (t) => {
  const root = repo(t)
  mkdirSync(join(root, HARNESS), { recursive: true })
  write(root, `${OWN}/DemoAspect.java`, `package demo;

import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

@Aspect
class DemoAspect implements GovernedModule {
    @Around("execution(* cn.iocoder.yudao.module.demo.service.*.*(..))")
    public Object around() { return null; }

    public String module() { return "demo"; }
}
`)
  const r = run(root)
  assert.equal(r.status, 0, `${r.stdout}${r.stderr}`)
  assert.match(r.stdout, /1 AI execution path\(s\) declared/)
})
