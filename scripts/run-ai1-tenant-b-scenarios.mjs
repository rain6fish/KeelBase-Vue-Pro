#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// A5, made falsifiable: a **real tenant-B user and role** reads tenant-1's knowledge base, and the
// refusal is checked to come from the **tenant-scoped row lookup**, not from the framework's header
// check.
//
//   HOST_URL=http://127.0.0.1:48080 AI1_EMBEDDING_BASE_URL=... AI1_EMBEDDING_API_KEY=... \
//     AI1_EMBEDDING_MODEL=... node scripts/run-ai1-tenant-b-scenarios.mjs
//
// The 2026-12-03 acceptance recorded A5 as PARTIAL: the same tenant-1 token with `tenant-id: 2` was
// refused with `403 您无权访问该租户的数据`, which is `TenantSecurityWebFilter` comparing the header with
// the login user's tenant. That refusal never reaches MyBatis, so it proves nothing about the row-level
// filter. This script closes the gap in three moves:
//
//   1. tenant-B is **created through the host's own system APIs** (`POST /system/tenant-package/create`,
//      then `POST /system/tenant/create`), which also creates its `tenant_admin` role and user — a real
//      tenant-B caller, not a header swap;
//   2. tenant B signs in with its own account and calls `/ai1/knowledge/get` and `/search` on the tenant-1
//      KB id. Both run `Ai1KnowledgeBaseMapper.selectById` under the MyBatis-Plus tenant interceptor,
//      which appends `tenant_id = <B>` and finds no row — but the two endpoints answer differently:
//      `/get` returns its existing `code 0 + data:null` (the controller maps a null row to a null VO),
//      while `/search` calls `validateKnowledgeBaseExists` and answers `1041002000 知识库不存在`. So the
//      `/get` classifier reads `data:null` as the row-level result and any non-null `data` — whatever the
//      code — as a leak;
//   3. the two rejections are kept apart on purpose: tenant B's own token with a **tenant-1 header** must
//      still answer `403 您无权访问该租户的数据` (the header check), while tenant B's token with its
//      **own header** must stay row-level — `data:null` on `/get`, `1041002000` on `/search`. The script
//      classifies both and fails if the row-level case collapses into the header case.
//
// Tenant-1 is the positive control: the same `/get` and `/search` succeed for its administrator. The
// scene is also fingerprinted before and after tenant B's attempts — the tenant-1 row's checksum, its
// document count and its vector chunk count must all be identical — so "the out-of-bounds read was
// refused" also carries "and the business state did not change".
//
// **Fixture reuse.** The tenant-B tenant/package/user are named `ai1-tenant-b-fixture` and are kept
// between runs so the check is repeatable; the knowledge base it creates is removed every run (deleting
// a KB also drops its `knowledge_base_<id>` vector table). Set `AI1_TENANT_B_CLEANUP=1` to remove the
// fixture tenant, its role/user rows and the package as well.
//
// **Exit codes**: 0 green; 1 an assertion failed, the stack is not running, or the fixture cannot be
// established; 2 cannot decide — no embedding model configured, or the AI1 knowledge permission rows are
// not seeded. Exit 2 is never a pass, the same rule `run-ai1-knowledge-scenarios.mjs` follows.
//
// ---
//
// 把 A5 做成可证伪：**真实的 tenant-B 用户与角色**去读 tenant-1 的知识库，并核验拒绝来自**按租户收窄的行
// 查询**，而**不是**框架的头校验。
//
//   HOST_URL=http://127.0.0.1:48080 AI1_EMBEDDING_BASE_URL=... AI1_EMBEDDING_API_KEY=... \
//     AI1_EMBEDDING_MODEL=... node scripts/run-ai1-tenant-b-scenarios.mjs
//
// 2026-12-03 验收把 A5 记成**部分**：拿 tenant-1 的 token 加 `tenant-id: 2`，被
// `403 您无权访问该租户的数据` 拒掉 —— 那是 `TenantSecurityWebFilter` 在比对请求头与登录用户的租户，**根本
// 没走到 MyBatis**，故它证明不了行级过滤。本脚本分三步补上：
//
//   1. tenant-B 走**宿主自己的 system 接口**建出来（先 `POST /system/tenant-package/create`，再
//      `POST /system/tenant/create`），后者连带建出它的 `tenant_admin` 角色与用户 —— 真实的 tenant-B 调用方，
//      不是换头；
//   2. tenant-B 用自己的账号登录，对 tenant-1 的知识库 id 调 `/ai1/knowledge/get` 与 `/search`。两者都在
//      MyBatis-Plus 租户拦截器下走 `Ai1KnowledgeBaseMapper.selectById`，自动追加 `tenant_id = <B>`、
//      查不到行；但两个端点的应答不同：`/get` 返回它既有的 `code 0 + data:null`（控制器把空行映射成空
//      VO），`/search` 则先走 `validateKnowledgeBaseExists`、答 `1041002000 知识库不存在`。故分类 `/get`
//      时把 `data:null` 记作行级读数，而任何带回非 null `data` 的应答 —— 无论 code 为何 —— 记作泄漏；
//   3. **两种拒绝刻意分开**：tenant-B 的 token 配**tenant-1 的头**仍须答 `403 您无权访问该租户的数据`
//      （头校验），而 tenant-B 的 token 配**自己的头**须保持行级 —— `/get` 是 `data:null`、`/search` 是
//      `1041002000`。脚本对两者分类，若行级那一支退化成头校验，就判红。
//
// tenant-1 是正对照：同一份 `/get` 与 `/search` 对它的管理员成功。场景还会在 tenant B 的尝试前后各留一次
// 指纹 —— tenant-1 行的校验和、它的文档数与向量块数三者必须完全一致 —— 故「越界读被拒」也带着
// 「业务状态未变」。
//
// **夹具复用。** tenant-B 的租户/套餐/用户都叫 `ai1-tenant-b-fixture`，跨轮保留，故检查可重复；它建的
// 知识库每轮都删（删库连带删掉 `knowledge_base_<id>` 向量表）。给 `AI1_TENANT_B_CLEANUP=1` 则连夹具租户、
// 它的角色/用户行与套餐一起拆掉。
//
// **退出码**：0 通过；1 断言失败、宿主没在跑、或夹具建不起来；2 判不了 —— 没配嵌入模型，或 AI1 知识库的权限
// 行没种上。退出 2 **绝不是通过**，与 `run-ai1-knowledge-scenarios.mjs` 同一条规则。
import { execFileSync } from 'node:child_process';
import { pathToFileURL } from 'node:url';
import { ADMIN_USER, resolveAdminPassword } from './admin-credential.mjs';

const HOST = process.env.HOST_URL || 'http://127.0.0.1:48080';
const API = `${HOST}/admin-api`;
const PG = process.env.PG_CONTAINER || 'keelbase-yudao-pg';
const DB = process.env.PG_DB || 'ruoyi-vue-pro';
const TENANT_A = process.env.TENANT_ID || '1';

const FIXTURE_TENANT_NAME = process.env.AI1_TENANT_B_NAME || 'ai1-tenant-b-fixture';
const FIXTURE_PACKAGE_NAME = process.env.AI1_TENANT_B_PACKAGE || 'ai1-tenant-b-fixture-package';
const FIXTURE_USER = process.env.AI1_TENANT_B_USER || 'ai1tenantb';
const FIXTURE_PASSWORD = process.env.AI1_TENANT_B_PASSWORD || 'TenantB1204';
const CLEANUP_TENANT = process.env.AI1_TENANT_B_CLEANUP === '1';

const EMB_BASE = process.env.AI1_EMBEDDING_BASE_URL;
const EMB_KEY = process.env.AI1_EMBEDDING_API_KEY;
const EMB_MODEL = process.env.AI1_EMBEDDING_MODEL;
const EMB_MODEL_ID = process.env.AI1_EMBEDDING_MODEL_ID;

// The two error codes this script tells apart. 403 is `GlobalErrorCodeConstants.FORBIDDEN`; the tenant
// header check writes it with a specific message, which is what separates it from a plain permission
// refusal that reuses the same code.
// 本脚本要分开的两个错误码。403 是 `GlobalErrorCodeConstants.FORBIDDEN`；租户头校验带着一句特定的话写它，
// 这就是它与同样复用 403 的「没有该操作权限」的分界。
export const FRAMEWORK_FORBIDDEN = 403;
export const KNOWLEDGE_BASE_NOT_EXISTS = 1_041_002_000; // 1041002000
const TENANT_FORBIDDEN_MSG = '无权访问该租户的数据';

/**
 * Classify a knowledge-read answer. Exported so the classification itself can be tested without a stack.
 * 给知识库读操作的应答分类。导出它，好让分类本身能脱离栈被测试。
 */
export function classifyKnowledgeRead(json) {
  if (!json || typeof json !== 'object') return 'unreadable';
  if (json.code === 0) return 'ok';
  if (json.code === FRAMEWORK_FORBIDDEN && String(json.msg ?? '').includes(TENANT_FORBIDDEN_MSG)) {
    return 'header-check';
  }
  if (json.code === KNOWLEDGE_BASE_NOT_EXISTS) return 'row-level';
  return 'other';
}

/**
 * Classify a `/get` answer. Fail-safe invariant: any answer carrying a non-null `data` is a leak,
 * whatever its `code` — the endpoint's row-level contract is `code 0 + data:null`, so a payload (even
 * `[]` or `{}`) means the tenant-scoped lookup was supposed to find nothing yet a row came back. Only
 * with `data` null/undefined does `code 0` mean the row-level result; everything else falls back to
 * the general classifier (`header-check`, `other`, `unreadable`).
 * 给 `/get` 的应答分类。fail-safe 不变式：只要 `data` 非 null 就判泄漏，与 `code` 无关 —— 该端点的行级
 * 契约是 `code 0 + data:null`，带回载荷（连 `[]`、`{}` 也算）就意味着按租户收窄的查询本应查空、却读到了
 * 行。只有 `data` 为 null/undefined 时，`code 0` 才是行级结果；其余情况交回通用分类器（`header-check`、
 * `other`、`unreadable`）。
 */
export function classifyKnowledgeGet(json) {
  if (json && typeof json === 'object' && json.data != null) {
    return 'leak';
  }
  if (json && typeof json === 'object' && json.code === 0) {
    return 'row-level';
  }
  return classifyKnowledgeRead(json);
}

/**
 * The "business state did not change" half of the acceptance reading: the tenant-1 row's checksum, its
 * document count and its vector chunk count must be identical before and after tenant B's attempts.
 * A missing snapshot is a failure, never a pass.
 * 验收读数里「业务状态未变」的那一半：tenant-1 行的校验和、它的文档数与向量块数，在 tenant B 的尝试前后
 * 必须完全一致。缺快照算失败，绝不算通过。
 */
export function sameSceneState(before, after) {
  return Boolean(before && after)
    && before.kbRow === after.kbRow
    && before.docs === after.docs
    && before.chunks === after.chunks;
}

// Only run when invoked directly, so the test file can import the classifier.
// 仅在直接运行时执行，好让测试文件 import 分类函数。
const invokedDirectly = process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href;
if (invokedDirectly) {
  await main();
}

/**
 * The gate's single psql round trip. It stays next to the script for the same reason the knowledge gate
 * keeps its own: the credential table and the row-level reading both come from the database, not from a
 * guess. `main` takes it as an option so an HTTP-layer fixture can run the gate's whole request and
 * classification path without a database or a container.
 * 门禁唯一的一次 psql 往返。它就地放着，理由与 knowledge 门一样：凭据表与行级读数都来自数据库，不是猜的。
 * `main` 把它作为选项接收，好让 HTTP 层夹具能在没有数据库、没有容器的情况下跑完门的整套请求与分类路径。
 */
function dockerQuery(sql) {
  return execFileSync('docker', ['exec', '-i', '-e', 'PGPASSWORD=password', PG, 'psql', '-U', 'root', '-d', DB, '-tAc', sql],
    { encoding: 'utf8' }).trim();
}

export async function main({ query = dockerQuery } = {}) {
  let pass = 0;
  let fail = 0;
  const ok = (name) => { console.log(`  ok    ${name}`); pass += 1; };
  const bad = (name, expected, got) => { console.log(`  FAIL  ${name} — expected [${expected}], got [${got}]`); fail += 1; };
  const check = (name, expected, got) => (String(expected) === String(got) ? ok(name) : bad(name, expected, got));
  const skip = (reason, reading) => {
    console.log(`SKIP  ${reason}`);
    console.log(`READING ${reading}`);
    process.exit(2);
  };

  async function api(path, { method = 'GET', token, tenant = TENANT_A, body } = {}) {
    for (let attempt = 1; ; attempt += 1) {
      const res = await fetch(`${API}${path}`, {
        method,
        headers: {
          'Content-Type': 'application/json',
          'tenant-id': String(tenant),
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        ...(body !== undefined ? { body: JSON.stringify(body) } : {})
      });
      const json = await res.json();
      if (json.code !== 500 || attempt > 1) {
        return json;
      }
      console.log(`  note  ${path.split('?')[0]} 第一次答 500 —— 宿主的瞬时故障，重试一次`);
      await new Promise((resolve) => setTimeout(resolve, 300));
    }
  }

  function must(json, label) {
    if (json.code !== 0) throw new Error(`${label} -> ${json.code}: ${json.msg}`);
    return json.data;
  }

  // Fingerprint the tenant-1 scene: a checksum over every column of the knowledge-base row (which
  // includes update_time), the document row count and the vector chunk count.
  // 给 tenant-1 场景取指纹：知识库行所有列的校验和（含 update_time）、文档行数与向量块数。
  function sceneState() {
    return {
      kbRow: query(`SELECT md5(t::text) FROM ai1_knowledge_base t WHERE t.id = ${kbId}`),
      docs: Number(query(`SELECT count(*) FROM ai1_knowledge_document WHERE knowledge_base_id = ${kbId}`)),
      chunks: Number(query(`SELECT count(*) FROM knowledge_base_${kbId}`))
    };
  }

  async function login(username, password, tenant) {
    const r = await api('/system/auth/login', { method: 'POST', tenant, body: { username, password } });
    if (r.code !== 0) throw new Error(`login(${username}@tenant ${tenant}) -> ${r.code}: ${r.msg}`);
    return r.data.accessToken;
  }

  // ── 0) the stack ────────────────────────────────────────────────────────────────────────────────
  console.log('== 前置 ==');
  const up = await fetch(`${HOST}/app/capabilities`).then((r) => r.status).catch(() => 0);
  check('宿主在跑（/app/capabilities 200）', 200, up);
  if (up !== 200) {
    console.error('\nstart the host first:  bash scripts/run-server.sh &');
    process.exit(1);
  }

  if (!EMB_MODEL_ID && !(EMB_BASE && EMB_KEY && EMB_MODEL)) {
    skip('没有嵌入模型可用 —— 给 AI1_EMBEDDING_BASE_URL + AI1_EMBEDDING_API_KEY + AI1_EMBEDDING_MODEL，'
      + '或给 AI1_EMBEDDING_MODEL_ID 指向一行已存在且开启的 type=1 模型；缺前置时本脚本退出 2（判不了）',
    'embedding=not-configured');
  }

  // The permission rows tenant B will be granted. Without them the tenant cannot even reach the
  // controller, and a 403 "没有该操作权限" would masquerade as the thing under test.
  // tenant-B 将要被授予的权限行。没有它们，租户连控制器都到不了，403「没有该操作权限」会冒充被测对象。
  const menuIdList = query(
    "SELECT id FROM system_menu WHERE deleted = 0 AND (id = 20020 OR component = 'ai1/knowledge/index.vue' "
    + "OR permission IN ('ai1:knowledge:query','ai1:knowledge:search','ai1:knowledge-document:query')) ORDER BY id");
  const menuIds = menuIdList.split('\n').map((s) => s.trim()).filter(Boolean).map(Number);
  if (menuIds.length < 4) {
    skip(`AI1 知识库的权限行没种全（menu ids=${JSON.stringify(menuIds)}）—— 先跑 sql/keelbase-ai1-permissions.sql`,
      'ai1-knowledge-menus=missing');
  }

  const admin = await login(ADMIN_USER, resolveAdminPassword(query), TENANT_A);
  ok('tenant-1 管理员登录');

  // ── 1) an embedding model and a tenant-1 knowledge base (the scene tenant B will try to read) ────
  console.log('== 场景 · tenant-1 建库 → 文档 → 向量化 → 检索 ==');
  const marker = `a5-${Date.now()}`;
  let providerId = null;
  let modelId = null;
  let createdModel = false;
  let createdProvider = false;
  if (EMB_MODEL_ID) {
    const got = await api(`/ai1/model/get?id=${EMB_MODEL_ID}`, { token: admin });
    const model = got.code === 0 ? got.data : null;
    if (!model) skip(`AI1_EMBEDDING_MODEL_ID=${EMB_MODEL_ID} 读不出来（code=${got.code}: ${got.msg}），判不了`,
      'embedding=unreadable');
    if (model.type !== 1 || model.status !== 0) {
      skip(`AI1_EMBEDDING_MODEL_ID=${EMB_MODEL_ID} 不是启用中的 type=1 嵌入模型（type=${model.type} status=${model.status}），判不了`,
        'embedding=not-an-enabled-embedding-model');
    }
    providerId = model.providerId;
    modelId = model.id;
    ok(`沿用已有嵌入模型（id=${modelId} provider=${providerId}）`);
  } else {
    try {
      providerId = must(await api('/ai1/provider/create', {
        method: 'POST', token: admin,
        body: { name: `${marker}-embed`, baseUrl: EMB_BASE, apiKey: EMB_KEY, status: 0 }
      }), '/ai1/provider/create');
      createdProvider = true;
      modelId = must(await api('/ai1/model/create', {
        method: 'POST', token: admin,
        body: { providerId, name: `${marker}-embed`, model: EMB_MODEL, type: 1, status: 0 }
      }), '/ai1/model/create');
      createdModel = true;
      ok(`建出嵌入 provider/model（provider=${providerId} model=${modelId} model=${EMB_MODEL}）`);
    } catch (e) {
      bad('嵌入 provider/model 建成', 'ok', e.message);
    }
  }

  let kbId = null;
  let docA = null;
  let searchHit0 = null;
  if (fail === 0) {
    const docAText = `${marker} 年假按工龄计算：满一年五天，满三年十天，满十年十五天。年假需提前在系统提交申请。`;
    try {
      kbId = must(await api('/ai1/knowledge/create', {
        method: 'POST', token: admin,
        body: {
          name: `${marker}-kb`, description: 'A5 tenant-B 越权验收',
          embeddingProviderId: providerId, embeddingModelId: modelId,
          chunkSize: 300, chunkOverlap: 50, topK: 3, status: 0
        }
      }), '/ai1/knowledge/create');
      ok(`tenant-1 知识库建成（id=${kbId}）`);
      docA = must(await api('/ai1/knowledge/document/create', {
        method: 'POST', token: admin,
        body: { knowledgeBaseId: kbId, name: `${marker}-a.txt`, content: docAText }
      }), '/ai1/knowledge/document/create');
      const v = must(await api(`/ai1/knowledge/document/vectorize-all?knowledgeBaseId=${kbId}`, { method: 'POST', token: admin }),
        '/ai1/knowledge/document/vectorize-all');
      check('vectorize-all：成功 1 / 失败 0', '1/0', `${v.successCount}/${v.failureCount}`);
      const q = new URLSearchParams({ id: String(kbId), query: '年假怎么算', topK: '3' });
      const found = await api(`/ai1/knowledge/search?${q}`, { token: admin });
      check('tenant-1 检索 code=0', 0, found.code);
      searchHit0 = Array.isArray(found.data) ? found.data[0]?.documentId : undefined;
      check('tenant-1 第 0 条命中是文档 A', docA, searchHit0);
    } catch (e) {
      bad('tenant-1 场景（建库/文档/向量化/检索）', 'ok', e.message);
    }
  }

  let sceneBefore = null;
  if (kbId !== null && fail === 0) {
    try {
      sceneBefore = sceneState();
      console.log(`  note  越界读前 tenant-1 场景 kbRow=${sceneBefore.kbRow} docs=${sceneBefore.docs} chunks=${sceneBefore.chunks}`);
    } catch (e) {
      bad('越界读前的场景快照', 'ok', e.message);
    }
  }

  // ── 2) tenant B: the real caller ────────────────────────────────────────────────────────────────
  console.log('== 夹具 · tenant-B 租户/角色/用户 ==');
  let tenantBId = null;
  let packageId = null;
  let tenantBUser = null;
  let tenantBRoles = [];
  if (fail === 0 && kbId !== null) {
    try {
      const existing = query(`SELECT id FROM system_tenant WHERE name = '${FIXTURE_TENANT_NAME}' AND deleted = 0 ORDER BY id LIMIT 1`);
      if (existing) {
        tenantBId = Number(existing);
        packageId = Number(query(`SELECT package_id FROM system_tenant WHERE id = ${tenantBId}`)) || null;
        ok(`沿用已有 tenant-B 夹具（id=${tenantBId}）`);
      } else {
        packageId = Number(query(`SELECT id FROM system_tenant_package WHERE name = '${FIXTURE_PACKAGE_NAME}' AND deleted = 0 ORDER BY id LIMIT 1`)) || null;
        if (!packageId) {
          packageId = must(await api('/system/tenant-package/create', {
            method: 'POST', token: admin,
            body: { name: FIXTURE_PACKAGE_NAME, status: 0, remark: 'AI1 tenant-B fixture', menuIds }
          }), '/system/tenant-package/create');
          ok(`tenant-B 套餐建成（id=${packageId}，menuIds=${JSON.stringify(menuIds)}）`);
        } else {
          ok(`沿用已有 tenant-B 套餐（id=${packageId}）`);
        }
        tenantBId = must(await api('/system/tenant/create', {
          method: 'POST', token: admin,
          body: {
            name: FIXTURE_TENANT_NAME, contactName: 'AI1 tenant-B fixture', contactMobile: '',
            status: 0, packageId, expireTime: Date.now() + 365 * 24 * 60 * 60 * 1000,
            accountCount: 10, username: FIXTURE_USER, password: FIXTURE_PASSWORD
          }
        }), '/system/tenant/create');
        ok(`tenant-B 建成（id=${tenantBId} username=${FIXTURE_USER}）`);
      }
      tenantBUser = Number(query(`SELECT id FROM system_users WHERE tenant_id = ${tenantBId} AND deleted = 0 ORDER BY id LIMIT 1`));
      tenantBRoles = query(`SELECT role_id FROM system_user_role WHERE tenant_id = ${tenantBId} AND user_id = ${tenantBUser} AND deleted = 0 ORDER BY role_id`)
        .split('\n').map((s) => s.trim()).filter(Boolean).map(Number);
      check('tenant-B 有用户行', true, tenantBUser > 0);
      check('tenant-B 有角色授予', true, tenantBRoles.length > 0);
      console.log(`  note  tenant-B user=${tenantBUser} roles=${JSON.stringify(tenantBRoles)}`);
    } catch (e) {
      bad('tenant-B 夹具建立', 'ok', e.message);
    }
  }

  let tokenB = null;
  if (fail === 0 && tenantBId !== null) {
    try {
      tokenB = await login(FIXTURE_USER, FIXTURE_PASSWORD, tenantBId);
      ok(`tenant-B 登录（tenant=${tenantBId}）`);
    } catch (e) {
      bad('tenant-B 登录', 'ok', `${e.message}（若夹具早已存在且口令不同，用 AI1_TENANT_B_CLEANUP=1 先拆掉再建）`);
    }
  }

  // ── 3) the refusal, and which refusal ───────────────────────────────────────────────────────────
  console.log('== 断言 · tenant-B 读 tenant-1 的知识库 ==');
  let getClass = null;
  let searchClass = null;
  let headerClass = null;
  let pageTotalB = null;
  let docPageTotalB = null;
  if (fail === 0 && tokenB && kbId !== null) {
    const get = await api(`/ai1/knowledge/get?id=${kbId}`, { token: tokenB, tenant: tenantBId });
    getClass = classifyKnowledgeGet(get);
    check('tenant-B /get 看不到 tenant-1 的行（null 或 1041002000 均算行级）', 'row-level', getClass);
    check('tenant-B /get 不是框架头校验 403', 'row-level', getClass);
    console.log(`  note  /get -> code=${get.code} msg=${JSON.stringify(get.msg)}`);

    const q = new URLSearchParams({ id: String(kbId), query: '年假怎么算', topK: '3' });
    const search = await api(`/ai1/knowledge/search?${q}`, { token: tokenB, tenant: tenantBId });
    searchClass = classifyKnowledgeRead(search);
    check('tenant-B /search 由行查询拒为「知识库不存在」（1041002000）', 'row-level', searchClass);
    check('tenant-B /search 不是框架头校验 403', 'row-level', searchClass);
    console.log(`  note  /search -> code=${search.code} msg=${JSON.stringify(search.msg)}`);

    const page = await api('/ai1/knowledge/page?pageNo=1&pageSize=10', { token: tokenB, tenant: tenantBId });
    pageTotalB = page.code === 0 ? page.data?.total : `code=${page.code}`;
    check('tenant-B 知识库分页 total=0（只看见本租户）', 0, pageTotalB);

    const docs = await api(`/ai1/knowledge/document/page?knowledgeBaseId=${kbId}&pageNo=1&pageSize=10`, { token: tokenB, tenant: tenantBId });
    docPageTotalB = docs.code === 0 ? docs.data?.total : `code=${docs.code}`;
    check('tenant-B 文档分页 total=0（按知识库也查不到）', 0, docPageTotalB);

    // The same token with a tenant-1 header must still be refused **before** the controller: that is
    // the 2026-12-03 reading, kept here as the contrast, not as the proof.
    // 同一个 token 配 tenant-1 的头，仍须在控制器**之前**被拒：那是 2026-12-03 的读数，留在这里是**对照**，
    // 不是证明。
    const header = await api(`/ai1/knowledge/get?id=${kbId}`, { token: tokenB, tenant: TENANT_A });
    headerClass = classifyKnowledgeRead(header);
    check('tenant-B token + tenant-1 头 ⇒ 头校验 403', 'header-check', headerClass);
    console.log(`  note  header-check -> code=${header.code} msg=${JSON.stringify(header.msg)}`);
  }

  // ── 3.5) the business state did not change ──────────────────────────────────────────────────────
  console.log('== 断言 · 越界读前后 tenant-1 的业务状态 ==');
  let sceneAfter = null;
  let stateUnchanged = null;
  if (sceneBefore !== null && kbId !== null) {
    try {
      sceneAfter = sceneState();
      stateUnchanged = sameSceneState(sceneBefore, sceneAfter);
      check('越界读前后 tenant-1 的 KB 行未变（整行 md5）', sceneBefore.kbRow, sceneAfter.kbRow);
      check('越界读前后 tenant-1 的文档数未变', sceneBefore.docs, sceneAfter.docs);
      check('越界读前后 tenant-1 的向量块数未变', sceneBefore.chunks, sceneAfter.chunks);
      console.log(`  note  越界读后 tenant-1 场景 kbRow=${sceneAfter.kbRow} docs=${sceneAfter.docs} chunks=${sceneAfter.chunks}`);
    } catch (e) {
      bad('越界读后的场景快照', 'ok', e.message);
    }
  }

  // ── 4) the positive control: tenant 1 still reads it ────────────────────────────────────────────
  console.log('== 对照 · tenant-1 读得到 ==');
  if (kbId !== null) {
    const getA = await api(`/ai1/knowledge/get?id=${kbId}`, { token: admin });
    check('tenant-1 /get code=0', 0, getA.code);
    check('tenant-1 /get 返回同一 id', kbId, getA.data?.id);
    const q = new URLSearchParams({ id: String(kbId), query: '年假怎么算', topK: '3' });
    const searchA = await api(`/ai1/knowledge/search?${q}`, { token: admin });
    check('tenant-1 /search code=0', 0, searchA.code);
    check('tenant-1 /search 第 0 条是文档 A', docA, Array.isArray(searchA.data) ? searchA.data[0]?.documentId : undefined);
  }

  // ── 5) the data layout, read straight from the database ────────────────────────────────────────
  console.log('== 读数 · 行级布局 ==');
  let rowsForA = null;
  let rowsForB = null;
  if (kbId !== null && tenantBId !== null) {
    rowsForA = Number(query(`SELECT count(*) FROM ai1_knowledge_base WHERE id = ${kbId} AND tenant_id = ${TENANT_A}`));
    rowsForB = Number(query(`SELECT count(*) FROM ai1_knowledge_base WHERE id = ${kbId} AND tenant_id = ${tenantBId}`));
    check('库里 KB 行属于 tenant-1', 1, rowsForA);
    check('库里同 id 在 tenant-B 下 0 行', 0, rowsForB);
    const rowTenant = query(`SELECT tenant_id FROM ai1_knowledge_base WHERE id = ${kbId}`);
    console.log(`  note  ai1_knowledge_base id=${kbId} tenant_id=${rowTenant}`);
  }

  // ── 6) put the scene back ───────────────────────────────────────────────────────────────────────
  console.log('== 收尾 ==');
  try {
    if (kbId !== null) {
      must(await api(`/ai1/knowledge/delete?id=${kbId}`, { method: 'DELETE', token: admin }), '/ai1/knowledge/delete');
      const gone = await api(`/ai1/knowledge/get?id=${kbId}`, { token: admin });
      check('知识库已删（含向量表）', 'null', String(gone.data));
    }
    if (createdModel) must(await api(`/ai1/model/delete?id=${modelId}`, { method: 'DELETE', token: admin }), '/ai1/model/delete');
    if (createdProvider) must(await api(`/ai1/provider/delete?id=${providerId}`, { method: 'DELETE', token: admin }), '/ai1/provider/delete');
    ok(createdModel ? '本轮的 provider/model 已拆' : '沿用的模型未动（不是本轮建的）');

    if (CLEANUP_TENANT && tenantBId !== null) {
      query(`DELETE FROM system_user_role WHERE tenant_id = ${tenantBId}`);
      query(`DELETE FROM system_role_menu WHERE tenant_id = ${tenantBId}`);
      query(`DELETE FROM system_users WHERE tenant_id = ${tenantBId}`);
      query(`DELETE FROM system_role WHERE tenant_id = ${tenantBId}`);
      query(`DELETE FROM system_tenant WHERE id = ${tenantBId}`);
      if (packageId) query(`DELETE FROM system_tenant_package WHERE id = ${packageId}`);
      ok('tenant-B 夹具已拆（AI1_TENANT_B_CLEANUP=1）');
    } else if (tenantBId !== null) {
      ok(`tenant-B 夹具保留以便复跑（id=${tenantBId}；要拆给 AI1_TENANT_B_CLEANUP=1）`);
    }
  } catch (e) {
    bad('收尾', 'ok', e.message);
  }

  console.log(`\nREADING tenantB=${tenantBId ?? 'none'} tenantBUser=${tenantBUser ?? 'none'} `
    + `tenantBRoles=${JSON.stringify(tenantBRoles)} kb=${kbId ?? 'none'} kbTenantRowsA=${rowsForA ?? 'none'} `
    + `kbTenantRowsB=${rowsForB ?? 'none'} getB=${getClass ?? 'none'} searchB=${searchClass ?? 'none'} `
    + `headerCheck=${headerClass ?? 'none'} pageTotalB=${pageTotalB ?? 'none'} docPageTotalB=${docPageTotalB ?? 'none'} `
    + `stateUnchanged=${stateUnchanged ?? 'none'}`);
  console.log(`\n${pass} ok / ${fail} failed`);
  process.exit(fail === 0 ? 0 : 1);
}
