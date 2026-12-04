#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Fixtures for `classifyKnowledgeRead`. The distinction this script exists for is the one the 2026-12-03
// acceptance could not make — a framework header refusal (403 with "您无权访问该租户的数据") against a
// tenant-scoped row lookup that finds nothing (1041002000 知识库不存在). The classifier is what keeps the
// two apart, so it is tested without a stack.
//
// Run: node --test scripts/run-ai1-tenant-b-scenarios.test.mjs
//
// ---
//
// 给 `classifyKnowledgeRead` 的夹具。本脚本存在的意义就是做 2026-12-03 验收做不出的那个区分 —— 框架头
// 校验拒绝（403 且话是「您无权访问该租户的数据」）对「按租户收窄的行查询查不到」（1041002000 知识库不存在）。
// 把两者分开的正是这个分类函数，故它脱离栈被测。
//
// 运行：node --test scripts/run-ai1-tenant-b-scenarios.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { classifyKnowledgeRead } from './run-ai1-tenant-b-scenarios.mjs';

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

test('an unreadable answer cannot be classified', () => {
  assert.equal(classifyKnowledgeRead(null), 'unreadable');
  assert.equal(classifyKnowledgeRead('nope'), 'unreadable');
});
