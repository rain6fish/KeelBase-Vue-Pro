#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Fixtures for `classifyKnowledgeRead` and `classifyKnowledgeGet`. The distinction this script exists for
// is the one the 2026-12-03 acceptance could not make — a framework header refusal (403 with
// "您无权访问该租户的数据") against a tenant-scoped row lookup that finds nothing. The two endpoints
// report the latter differently: `/search` answers 1041002000 知识库不存在, `/get` keeps its contract of
// `code 0 + data:null`; a `code 0` **with** a row is a leak. The classifiers keep these apart, so they
// are tested without a stack. The negative fixtures below feed answers that carry another tenant's row
// and assert the gate's own `row-level` comparison fails, so "a leak turns the gate red" is executed,
// not assumed.
//
// Run: node --test scripts/run-ai1-tenant-b-scenarios.test.mjs
//
// ---
//
// 给 `classifyKnowledgeRead` 与 `classifyKnowledgeGet` 的夹具。本脚本存在的意义就是做 2026-12-03 验收
// 做不出的那个区分 —— 框架头校验拒绝（403 且话是「您无权访问该租户的数据」）对「按租户收窄的行查询查不到」。
// 后者两个端点的报法不同：`/search` 答 1041002000 知识库不存在，`/get` 保持它 `code 0 + data:null` 的契约；
// `code 0` **带行** 则是泄漏。把这几者分开的正是分类函数，故它们脱离栈被测。下面的负向夹具直接喂
// 「带他租户行」的应答，并断言门自己的 `row-level` 比较不成立，于是「真泄漏时门会红」这个方向是**执行过**的，
// 不是被假定的。
//
// 运行：node --test scripts/run-ai1-tenant-b-scenarios.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { classifyKnowledgeGet, classifyKnowledgeRead } from './run-ai1-tenant-b-scenarios.mjs';

test('a successful read is ok', () => {
  assert.equal(classifyKnowledgeRead({ code: 0, data: { id: 1 } }), 'ok');
});

test('the framework header refusal is header-check, not row-level', () => {
  assert.equal(classifyKnowledgeRead({ code: 403, msg: '您无权访问该租户的数据' }), 'header-check');
});

test('a permission refusal that reuses 403 is not the header check', () => {
  assert.equal(classifyKnowledgeRead({ code: 403, msg: '没有该操作权限' }), 'other');
});

test('the tenant-scoped row lookup answers 1041002000 row-level', () => {
  assert.equal(classifyKnowledgeRead({ code: 1041002000, msg: '知识库不存在' }), 'row-level');
});

test('a search failure after the row lookup succeeded is other, not an isolation reading', () => {
  assert.equal(classifyKnowledgeRead({ code: 1041002002, msg: '向量检索失败：x' }), 'other');
});

test('/get answers code 0 with data:null when the tenant-scoped row lookup finds nothing — that is row-level', () => {
  assert.equal(classifyKnowledgeGet({ code: 0, data: null, msg: '' }), 'row-level');
  assert.equal(classifyKnowledgeGet({ code: 0 }), 'row-level');
});

test('/get answering code 0 with a row is a leak, and the gate expects row-level so it fails', () => {
  const got = classifyKnowledgeGet({ code: 0, data: { id: 9001, tenantId: 1 } });
  assert.equal(got, 'leak');
  assert.notEqual(got, 'row-level');
});

test('/get keeps the header refusal and the search-style refusal apart', () => {
  assert.equal(classifyKnowledgeGet({ code: 403, msg: '您无权访问该租户的数据' }), 'header-check');
  assert.equal(classifyKnowledgeGet({ code: 1041002000, msg: '知识库不存在' }), 'row-level');
});

test('an unreadable answer cannot be classified', () => {
  assert.equal(classifyKnowledgeRead(null), 'unreadable');
  assert.equal(classifyKnowledgeRead('nope'), 'unreadable');
});

// The tenant-B `/get` check in the gate is exactly `check(label, 'row-level', classifyKnowledgeGet(...))`,
// and `check` compares `String(expected) === String(got)`. Model that comparison here so a leak-shaped
// answer proves the gate goes red, rather than only proving the classifier has a name for it.
// 门里 tenant-B 的 `/get` 断言就是 `check(label, 'row-level', classifyKnowledgeGet(...))`，而 `check`
// 比较的是 `String(expected) === String(got)`。这里把那条比较原样建模，好让泄漏形状的应答直接证明门判红，
// 而不只是证明分类器给它起了个名字。
function gateGetPasses(answer) {
  return classifyKnowledgeGet(answer) === 'row-level';
}

// `/search` uses the general classifier and the gate also expects `row-level`; `code 0` — with hits,
// without hits, or with a null payload — is `ok`, which the gate must treat as a failure.
// `/search` 用通用分类器，门同样期望 `row-level`；`code 0` —— 有命中、无命中、或 data 为 null —— 都是
// `ok`，门必须当失败。
function gateSearchPasses(answer) {
  return classifyKnowledgeRead(answer) === 'row-level';
}

// ── negative fixtures: an answer carrying another tenant's row must turn the gate red ───────────────
// ── 负向夹具：带他租户行的应答必须让门判红 ──────────────────────────────────────────────────────────

test('the row-level contract still passes the gate (positive control)', () => {
  assert.equal(gateGetPasses({ code: 0, data: null, msg: '' }), true);
  assert.equal(gateGetPasses({ code: 0 }), true);
  assert.equal(gateGetPasses({ code: 1041002000, msg: '知识库不存在' }), true);
});

test('a /get answer carrying tenant-1 rows is a leak and the gate fails', () => {
  for (const answer of [
    { code: 0, data: { id: 9001, tenantId: 1, name: 'tenant-1 kb' } },
    { code: 0, data: [{ id: 9001, tenantId: 1 }] },
    { code: 0, data: { id: 9001, tenantId: 1 }, msg: '' }
  ]) {
    assert.equal(classifyKnowledgeGet(answer), 'leak', JSON.stringify(answer));
    assert.equal(gateGetPasses(answer), false, JSON.stringify(answer));
  }
});

test('a /get answer with any non-null payload under code 0 is a leak — the contract is data:null', () => {
  // The endpoint's row-level contract is `code 0 + data:null`; any non-null `data` under `code 0` means
  // the tenant-scoped lookup was supposed to find nothing yet the response carried a payload.
  // 该端点的行级契约是 `code 0 + data:null`；`code 0` 下的任何非空 `data` 都意味着按租户收窄的查询本应
  // 查空，应答却带回了载荷。
  for (const data of [[], {}, 0, '', false, [{ id: 9001 }]]) {
    const answer = { code: 0, data };
    assert.equal(classifyKnowledgeGet(answer), 'leak', `data=${JSON.stringify(data)}`);
    assert.equal(gateGetPasses(answer), false, `data=${JSON.stringify(data)}`);
  }
});

test('a non-zero /get answer that carries a row never passes the gate', () => {
  // Codes other than the "row not found" contract cannot be read as a clean row-level result when a row
  // is attached: they classify as something other than row-level, so the gate fails.
  // 非「查不到行」那类错误码，只要带回一行，就不能被读成干净的行级结果：它们不会分类成 row-level，故门判红。
  for (const answer of [
    { code: 1041002002, msg: '向量检索失败：x', data: { id: 9001, tenantId: 1 } },
    { code: 500, msg: 'internal error', data: { id: 9001, tenantId: 1 } },
    { code: 403, msg: '没有该操作权限', data: { id: 9001, tenantId: 1 } },
    { code: 403, msg: '您无权访问该租户的数据', data: { id: 9001, tenantId: 1 } }
  ]) {
    assert.notEqual(classifyKnowledgeGet(answer), 'row-level', JSON.stringify(answer));
    assert.equal(gateGetPasses(answer), false, JSON.stringify(answer));
  }
});

test('KNOWN GAP (todo): /get code 1041002000 with a row classifies row-level, so the gate would pass', { todo: true }, () => {
  // Found while adding the negative fixtures (2026-12-06); left unfixed because this task must not
  // change classification semantics. `classifyKnowledgeGet` decides on `code` first, so a 1041002000
  // answer that nevertheless carries a row falls through to `classifyKnowledgeRead`, which maps
  // 1041002000 to row-level. If `/get` (or a proxy in front of it) ever paired "not exists" with a row,
  // the gate would stay green while a row leaked. Today's `/get` service returns null instead of
  // throwing 1041002000, so this shape is not one the endpoint produces — hence a todo, not a red.
  // 补负向夹具时发现（2026-12-06），未修：本任务不得改判定语义。`classifyKnowledgeGet` 先看 `code`，
  // 于是带行的 1041002000 应答落回 `classifyKnowledgeRead`，而它把 1041002000 映射成 row-level。若
  // `/get`（或它前面的代理）真把「不存在」与一行配对返回，门会在泄漏时仍判绿。今天的 `/get` 服务查空
  // 回 null、不抛 1041002000，故该形状不是本端点会产出的 —— 这也是它记作 todo 而非红的原因。
  const answer = { code: 1041002000, msg: '知识库不存在', data: { id: 9001, tenantId: 1 } };
  assert.equal(classifyKnowledgeGet(answer), 'leak');
  assert.equal(gateGetPasses(answer), false);
});

test('a /search answer reaching code 0 is ok, which the tenant-B gate treats as a failure', () => {
  // `/search` answering `code 0` means tenant B's scoped lookup found the knowledge base — a leak even
  // when the hit list is empty. The gate expects `row-level`, so `ok` fails it.
  // `/search` 能答 `code 0`，说明 tenant-B 收窄后的查询找到了这个知识库 —— 即便命中列表为空也算泄漏。
  // 门期望 `row-level`，故 `ok` 判红。
  for (const answer of [
    { code: 0, data: [{ documentId: 7, content: 'tenant-1 text' }] },
    { code: 0, data: [] },
    { code: 0, data: null }
  ]) {
    assert.equal(classifyKnowledgeRead(answer), 'ok', JSON.stringify(answer));
    assert.equal(gateSearchPasses(answer), false, JSON.stringify(answer));
  }
});
