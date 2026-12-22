// SPDX-License-Identifier: Apache-2.0
//
// ── English ─────────────────────────────────────────────────────────────────────────────────────
//
// No hardcoded Chinese in a governance page's template.
//
// The 2026-12-22 redline audit found the assistant panel carrying its copy as literal Chinese in the
// template: a title, a session count, a placeholder, an empty state and a few labels. The i18n gates
// did not see them — `i18n-key-coverage` checks the keys a template **uses**, and a string that never
// becomes a key is not one of those; `i18n-no-markdown` reads the text of messages that do exist. So a
// page could be fully Chinese-only in one language and still pass every gate.
//
// This cell scans `<template>` blocks only: comments are stripped first, because this layer writes its
// reasoning in both languages inside `<!-- -->` and those are documentation, not copy. Attributes are
// included on purpose — a `placeholder="选择会话"` is as visible as a text node.
//
// The scan carries its own self-test: a scanner that finds nothing because it looks at nothing would
// otherwise read exactly like a clean page.
//
// ── 中文 ─────────────────────────────────────────────────────────────────────────────────────
//
// 治理页模板里不得有硬编码中文。
//
// 2026-12-22 的红线审计发现助手面板把文案直接写在模板里：标题、会话计数、占位符、空态和几个标签。
// 两道 i18n 门禁都看不见它们 —— `i18n-key-coverage` 检查的是模板**用到**的键，而一段从未变成键的
// 字符串不属于其中；`i18n-no-markdown` 读的是已有词条的内容。于是一个页面可以整段只写中文，而所有门禁全绿。
//
// 这一格只扫 `<template>` 段：先剥掉注释，因为这一层习惯在 `<!-- -->` 里用中英双语写理由，那是文档不是文案。
// 属性**算在内** —— `placeholder="选择会话"` 和文本节点一样会被读者看到。
//
// 扫描自带自检：一个因为什么都没看而什么都没找到的扫描器，读起来会和「页面干净」一模一样。

import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync, statSync } from 'node:fs';
import { dirname, join, relative } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..');
const VIEWS = join(ROOT, 'keelbase-ui', 'host-overlay', 'src', 'views', 'keelbase');
const CJK = /[\u4e00-\u9fff]/;

function walk(dir, out = []) {
  for (const entry of readdirSync(dir)) {
    const path = join(dir, entry);
    if (statSync(path).isDirectory()) walk(path, out);
    else if (entry.endsWith('.vue')) out.push(path);
  }
  return out;
}

/**
 * Chinese (or any CJK ideograph) a reader could see in a page's template, each with its line number.
 * Comments are stripped first — an `<!-- -->` block here is documentation, not copy.
 *
 * 页面模板里读者可能看到的中日韩汉字，各带行号。先剥注释 —— 这里的 `<!-- -->` 是文档，不是文案。
 */
function hardcodedInTemplate(text, where) {
  const lines = text.replace(/\r\n/g, '\n').split('\n');
  const start = lines.findIndex((line) => line.trim() === '<template>');
  if (start < 0) return [];
  let end = lines.length - 1;
  for (let i = lines.length - 1; i > start; i -= 1) {
    if (lines[i].trim() === '</template>') { end = i; break; }
  }

  const found = [];
  let inComment = false;
  for (let i = start + 1; i < end; i += 1) {
    let line = lines[i];
    if (inComment) {
      const close = line.indexOf('-->');
      if (close < 0) continue;
      line = line.slice(close + 3);
      inComment = false;
    }
    let open = line.indexOf('<!--');
    while (open >= 0) {
      const close = line.indexOf('-->', open + 4);
      if (close < 0) { line = line.slice(0, open); inComment = true; break; }
      line = line.slice(0, open) + line.slice(close + 3);
      open = line.indexOf('<!--');
    }
    if (CJK.test(line)) found.push(`${where}:${i + 1}: ${line.trim()}`);
  }
  return found;
}

const SELF_TEST = [
  '<template>',
  '  <!-- 这是注释，不算文案 -->',
  '  <!-- 多行注释',
  '       续行里也有中文 -->',
  '  <div title="帮助">Help</div>',
  '</template>',
].join('\n');

test('the scanner finds Chinese in a template and ignores it in comments', () => {
  const found = hardcodedInTemplate(SELF_TEST, 'synthetic.vue');
  assert.deepEqual(found, ['synthetic.vue:5: <div title="帮助">Help</div>']);
});

test('every governance page template is free of hardcoded Chinese', () => {
  const findings = [];
  for (const file of walk(VIEWS)) {
    const where = relative(ROOT, file).replace(/\\/g, '/');
    findings.push(...hardcodedInTemplate(readFileSync(file, 'utf8'), where));
  }
  assert.deepEqual(findings, []);
});
