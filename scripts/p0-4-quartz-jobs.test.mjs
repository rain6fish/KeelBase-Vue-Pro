// SPDX-License-Identifier: Apache-2.0
//
// P0-4's two inert Quartz AI jobs, registered where a check can see them.
//
// The P0-4 inventory (`D:/Rain6fish/handoff/p0-4-reconcile-1122.md` section 3) already carries
// `AiMidjourneySyncJob` and `AiSunoSyncJob` as U16 and U17. This test reads their static registration
// (`conformance/p0-4-quartz-jobs.json`) and pins four facts that the inventory states in prose:
//
//   ① the two handler classes exist, are Spring `@Component`s and implement `JobHandler`, and the
//      registered handler name is the bean name the scheduler will look up (decapitalised simple name);
//   ② they are inert: no tracked `sql/` file names either handler, so no `infra_job` row can schedule
//      them. A seed appearing later turns this red instead of silently arming an ungoverned write;
//   ③ they are **not** in `EXECUTION_PATHS`: that list is HTTP path patterns only, and adding a job
//      name there would change the audit reader's refusal set and hand Spring MVC a non-path pattern;
//   ④ the `ai1:knowledge-document:vectorize` prohibition still holds: the permission exists only as a
//      menu row and two controller guards, and no `system_role_menu` insert grants menu 20054.
//
// No stack is started and no database is queried; every reading is from tracked sources. The gate
// wiring is the repository's existing `scripts/*.test.mjs` glob, in `scripts/gates.mjs` and CI alike.
//
//     node --test scripts/p0-4-quartz-jobs.test.mjs
//
// P0-4 的两个惰性 Quartz AI job，登记在检查看得见的地方。
//
// P0-4 盘点件（`D:/Rain6fish/handoff/p0-4-reconcile-1122.md` 第三节）已把 `AiMidjourneySyncJob` 与
// `AiSunoSyncJob` 记作 U16、U17。本测试读它们的静态登记（`conformance/p0-4-quartz-jobs.json`），
// 把盘点件用散文写下的四件事钉死：
//
//   ① 两个 handler 类存在、是 Spring `@Component`、实现 `JobHandler`，且登记的 handler 名就是调度器
//      会去找的 bean 名（简单类名首字母小写）；
//   ② 它们是惰性的：受版本控制的 `sql/` 没有任何文件出现这两个 handler 名，故没有 `infra_job` 行能
//      调度它们。以后若冒出种子，这里变红，而不是静默武装一条未治理的写；
//   ③ 它们**不在** `EXECUTION_PATHS` 里：该清单只放 HTTP 路径模式，把 job 名加进去会改变审计读者的
//      拒绝集合，还会把一个非路径模式交给 Spring MVC；
//   ④ `ai1:knowledge-document:vectorize` 禁令仍成立：该权限只存在于一条菜单行与两处控制器守卫里，
//      没有任何 `system_role_menu` 插入把菜单 20054 授出去。
//
// 不起栈、不查库；每个读数都来自受版本控制的源码。门禁接线沿用本仓既有的 `scripts/*.test.mjs`
// glob —— `scripts/gates.mjs` 与 CI 两处都是同一条。
//
//     node --test scripts/p0-4-quartz-jobs.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync, readdirSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = process.env.KEELBASE_ROOT || join(dirname(fileURLToPath(import.meta.url)), '..')

const ANNEX = 'conformance/p0-4-quartz-jobs.json'
const WEB_CONFIG = 'yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoAuditReaderWebConfig.java'
const VECTORIZE_CONTROLLER =
  'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/controller/admin/knowledge/Ai1KnowledgeDocumentController.java'
const PERMISSIONS_SEED = 'sql/keelbase-ai1-permissions.sql'
const VECTORIZE = 'ai1:knowledge-document:vectorize'

const read = (rel) => readFileSync(join(ROOT, rel), 'utf8')

/** Every `*.sql` under `sql/`, relative to the root. / `sql/` 下的每一个 `*.sql`，相对根目录。 */
function sqlFiles(dir = 'sql') {
  const out = []
  for (const entry of readdirSync(join(ROOT, dir), { withFileTypes: true })) {
    const rel = `${dir}/${entry.name}`
    if (entry.isDirectory()) out.push(...sqlFiles(rel))
    else if (entry.name.endsWith('.sql')) out.push(rel)
  }
  return out
}

/** Split SQL text on `;`, keeping each statement's own text. / 按 `;` 切 SQL，保留每条语句原文。 */
const statements = (text) => text.split(';')

/** Split a comma list at top level, ignoring commas inside parentheses or string literals. / 按顶层逗号切列，括号与字符串内的逗号不算。 */
function splitTopLevel(text) {
  const out = []
  let depth = 0
  let quote = false
  let current = ''
  for (const ch of text) {
    if (quote) {
      current += ch
      if (ch === "'") quote = false
      continue
    }
    if (ch === "'") {
      quote = true
      current += ch
      continue
    }
    if (ch === '(') depth += 1
    if (ch === ')') depth -= 1
    if (ch === ',' && depth === 0) {
      out.push(current)
      current = ''
      continue
    }
    current += ch
  }
  out.push(current)
  return out
}

/** The `menu_id` literal of a `system_role_menu` insert, or null when it cannot be read. / 读出 `system_role_menu` 插入的 `menu_id` 字面量；读不出则 null。 */
function grantedMenuId(statement) {
  const head = statement.match(/insert\s+into\s+`?system_role_menu`?\s*\(([^)]*)\)/i)
  if (!head) return null
  const columns = head[1].split(',').map((c) => c.replace(/[`\s]/g, '').toLowerCase())
  const index = columns.indexOf('menu_id')
  if (index < 0) return null
  const rest = statement.slice(head.index + head[0].length)
  const values = rest.match(/^\s*values\s*\(([\s\S]*?)\)\s*$/i)
  const select = rest.match(/^\s*select\s+([\s\S]*?)\s+from\b/i)
  const list = values ? values[1] : select ? select[1] : null
  if (list === null) return null
  const items = splitTopLevel(list)
  return items[index] === undefined ? null : items[index].trim()
}

const annex = JSON.parse(read(ANNEX))
const jobs = annex.jobs

test('the two Quartz jobs are registered once each as U16 and U17', () => {
  assert.equal(annex.inventory.entries, 26, 'the P0-4 inventory is 26 entries; this annex adds no row')
  assert.deepEqual(
    jobs.map((job) => job.id),
    ['U16', 'U17']
  )
  assert.deepEqual(
    jobs.map((job) => job.handler).sort(),
    ['aiMidjourneySyncJob', 'aiSunoSyncJob']
  )
})

test('each handler class exists, is a @Component JobHandler, and its bean name is the registered handler', () => {
  for (const job of jobs) {
    const source = read(job.class)
    assert.match(source, /@Component\b/, `${job.class} is not a @Component`)
    assert.match(source, /implements\s+JobHandler\b/, `${job.class} does not implement JobHandler`)
    const simple = job.class.split('/').pop().replace(/\.java$/, '')
    const beanName = simple[0].toLowerCase() + simple.slice(1)
    assert.equal(beanName, job.handler, `${job.class} resolves to bean ${beanName}, not ${job.handler}`)
  }
})

test('both jobs stay inert: no tracked sql/ file names either handler', () => {
  const files = sqlFiles()
  assert.ok(files.length > 0, 'sql/ read no files — the reader is wrong, not the tree')
  for (const job of jobs) {
    const named = files.filter((file) => read(file).toLowerCase().includes(job.handler.toLowerCase()))
    assert.deepEqual(
      named,
      [],
      `${job.handler} is named in ${named.join(', ')} — a seed appeared, so update the annex and the P0-4 read`
    )
  }
})

test('the audit-reader list stays path-only and does not carry either job', () => {
  const source = read(WEB_CONFIG)
  const match = source.match(/EXECUTION_PATHS\s*=\s*List\.of\(([\s\S]*?)\);/)
  assert.ok(match, `${WEB_CONFIG}: EXECUTION_PATHS not found`)
  const paths = [...match[1].matchAll(/"([^"]+)"/g)].map((m) => m[1])
  assert.ok(paths.length > 0, 'EXECUTION_PATHS is empty')
  for (const path of paths) {
    assert.ok(path.startsWith('/'), `EXECUTION_PATHS entry ${path} is not an HTTP path pattern`)
  }
  for (const job of jobs) {
    const hit = paths.filter((path) => path.toLowerCase().includes(job.handler.toLowerCase()))
    assert.deepEqual(hit, [], `${job.handler} leaked into EXECUTION_PATHS — the audit-reader decision changed`)
  }
})

test('the vectorize prohibition still holds in tracked sources', () => {
  assert.equal(
    (read(PERMISSIONS_SEED).match(new RegExp(VECTORIZE, 'g')) || []).length,
    1,
    `${PERMISSIONS_SEED}: the permission must exist as exactly one menu row`
  )
  assert.equal(
    (read(VECTORIZE_CONTROLLER).match(new RegExp(VECTORIZE, 'g')) || []).length,
    2,
    `${VECTORIZE_CONTROLLER}: the permission must guard exactly the two vectorize endpoints`
  )

  const files = sqlFiles()
  let parsed = 0
  for (const file of files) {
    for (const statement of statements(read(file))) {
      if (!/insert\s+into\s+`?system_role_menu`?/i.test(statement)) continue
      assert.ok(
        !statement.includes(VECTORIZE),
        `${file}: a system_role_menu insert carries ${VECTORIZE} — the prohibition is broken`
      )
      const menuId = grantedMenuId(statement)
      if (menuId === null) continue
      parsed += 1
      assert.notEqual(menuId, '20054', `${file}: a system_role_menu insert grants menu 20054 (vectorize)`)
    }
  }
  assert.ok(parsed > 0, 'no system_role_menu insert could be parsed — the reader is wrong, not the tree')
})
