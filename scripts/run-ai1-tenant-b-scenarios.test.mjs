#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Fixtures for `classifyKnowledgeRead` and `classifyKnowledgeGet`. The distinction this script exists for
// is the one the 2026-12-03 acceptance could not make — a framework header refusal (403 with
// "您无权访问该租户的数据") against a tenant-scoped row lookup that finds nothing. The two endpoints
// report the latter differently: `/search` answers 1041002000 知识库不存在, `/get` keeps its contract of
// `code 0 + data:null`; a `code 0` **with** a row is a leak. The classifiers keep these apart, so they
// are tested without a stack.
//
// Run: node --test scripts/run-ai1-tenant-b-scenarios.test.mjs
//
// ---
//
// 给 `classifyKnowledgeRead` 与 `classifyKnowledgeGet` 的夹具。本脚本存在的意义就是做 2026-12-03 验收
// 做不出的那个区分 —— 框架头校验拒绝（403 且话是「您无权访问该租户的数据」）对「按租户收窄的行查询查不到」。
// 后者两个端点的报法不同：`/search` 答 1041002000 知识库不存在，`/get` 保持它 `code 0 + data:null` 的契约；
// `code 0` **带行** 则是泄漏。把这几者分开的正是分类函数，故它们脱离栈被测。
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
