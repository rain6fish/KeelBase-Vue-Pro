#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Keeper for `scripts/embedding-stub.mjs`: the vectors must stay deterministic, unit-length and fixed at
// the dimension the host's pgvector table is created with, and the query must keep document A ahead of
// document B. The HTTP case uses the real route shape, because the host talks to it over HTTP.
//
// `scripts/embedding-stub.mjs` 的看门测试：向量必须保持确定性、单位长度、维度等于宿主建 pgvector 表用的
// 那个数，且查询必须让文档 A 排在文档 B 前面。HTTP 那一条走真实路由形状 —— 宿主就是经 HTTP 来问的。
import test from 'node:test';
import assert from 'node:assert/strict';

import { DIM, cosine, embed, startEmbeddingStub, tokenize } from './embedding-stub.mjs';

const QUERY = '年假怎么算';
const DOC_A = 'gate-selftest 年假按工龄计算：满一年五天，满三年十天，满十年十五天。年假需提前在系统提交申请。';
const DOC_B = 'gate-selftest-b 会议室通过日历系统预订，超过两小时的会议需提前一天预订。';

test('the tokenizer keeps CJK bigrams together', () => {
  const tokens = tokenize('年假 Annual Leave');
  for (const expected of ['c:年', 'c:假', 'b:年假', 'w:annual', 'w:leave']) {
    assert.ok(tokens.includes(expected), `missing ${expected}: ${tokens.join(' ')}`);
  }
});

test('the same text always produces the same fixed-dimension unit vector', () => {
  const first = embed(DOC_A);
  assert.equal(first.length, DIM);
  assert.deepEqual(first, embed(DOC_A), 'the vector must not depend on anything but the text');
  const norm = Math.sqrt(first.reduce((sum, x) => sum + x * x, 0));
  assert.ok(Math.abs(norm - 1) < 1e-3, `norm ${norm} should be 1`);
});

test('the gate query is closer to document A than to document B', () => {
  const query = embed(QUERY);
  const a = cosine(query, embed(DOC_A));
  const b = cosine(query, embed(DOC_B));
  assert.ok(a > b + 0.1, `cosine(query, A)=${a} must exceed cosine(query, B)=${b} by 0.1`);
});

test('the HTTP surface answers the OpenAI embeddings shape for a batch', async () => {
  const stub = await startEmbeddingStub({ port: 0 });
  try {
    const res = await fetch(`${stub.url}/v1/embeddings`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ input: [DOC_A, DOC_B], model: 'keeper' }),
    });
    assert.equal(res.status, 200);
    const json = await res.json();
    assert.equal(json.object, 'list');
    assert.equal(json.model, 'keeper');
    assert.equal(json.data.length, 2);
    assert.equal(json.data[0].embedding.length, DIM);
    assert.equal(json.data[1].index, 1);
    const query = embed(QUERY);
    assert.ok(cosine(query, json.data[0].embedding) > cosine(query, json.data[1].embedding));
  } finally {
    await stub.close();
  }
});

test('the health route reports the dimension', async () => {
  const stub = await startEmbeddingStub({ port: 0 });
  try {
    const res = await fetch(`${stub.url}/health`);
    assert.equal(res.status, 200);
    assert.deepEqual(await res.json(), { status: 'ok', dim: DIM });
  } finally {
    await stub.close();
  }
});
