// SPDX-License-Identifier: Apache-2.0
//
// The ordinary role lost its administration surface, and this test keeps it lost.
//
// `OI-20270102-1`: the demo-seeded account `alex` carries the **普通角色 / common** role and nothing
// else, yet could open `/system/tenant/list` with every tenant in it, and held `system:user:*`,
// `system:role:delete|update`, `infra:codegen:*` and `system:oauth2-client:delete`. The 2027-01-02
// ruling is "fix it as a defect". `sql/keelbase-common-role-admin-scope.sql` is that fix.
//
// Three things can quietly undo it, and each is a separate assertion below:
//
//   ① the file stops being applied — a seed file that is not `load` in the manifest is never run, and
//      the row would be back on the next deployment while everything still looks green;
//   ② the file runs **before** the grant files, whose inserts would put the rows back;
//   ③ the revoke drifts — drops the tenant or user subtree, or starts touching `status` (which is a
//      different mechanism, the AI application surface, switched off on purpose by
//      `keelbase-ai-app-surface-off.sql`) or governance menus, which a normal caller is meant to keep.
//
// The judgements live in `audit()` so they can be fed a mutated copy: green on the real files, red on
// each mutation. A test that cannot go red is decoration.
//
// 普通角色失去了它的管理面，这道测试让它保持失去。
//
// `OI-20270102-1`：演示种子里的 `alex` 只带**普通角色 / common**，却能打开 `/system/tenant/list` 看到全部
// 租户，还持着 `system:user:*`、`system:role:delete|update`、`infra:codegen:*`、`system:oauth2-client:delete`。
// 2027-01-02 的裁定是「按缺陷修」，`sql/keelbase-common-role-admin-scope.sql` 就是那次修。
//
// 有三件事能悄悄把它推翻，下面各是一条断言：
//
//   ① 这份文件不再被施加——清单里不是 `load` 的种子永远不会跑，下一次部署那一行就回来了，而表面上一切照绿；
//   ② 它排在授予文件**之前**——那些插入会把行加回去；
//   ③ 收回本身漂移——丢掉租户或用户子树，或者开始碰 `status`（那是另一条机制：AI 应用面，
//      由 `keelbase-ai-app-surface-off.sql` 有意关停）或治理菜单（普通角色本应保留）。
//
// 判据写在 `audit()` 里，好喂给它一份改动过的副本：真文件绿、每种改动各红一次。**红不了的测试是装饰。**
//
//     node --test scripts/common-role-admin-scope.test.mjs
//
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const SCOPE_FILE = 'keelbase-common-role-admin-scope.sql';
const MANIFEST = 'deploy/demo-ecs/seed-manifest.txt';

// Files that hand the ordinary role rows of its own. The revoke must follow every one of them: ahead of
// them, their inserts would undo it on the same run.
// 那些把行发给普通角色的文件。收回必须排在每一份之后：排在前面，同一趟运行里它们的插入就会把它抵掉。
const GRANT_FILES = [
  'keelbase-governance-menu-grants.sql',
  'keelbase-boundary-menu.sql',
  'keelbase-trace-menu.sql',
  'keelbase-assistant-role-grants.sql',
  'keelbase-audit-reader.sql',
  'keelbase-m7-reader.sql',
];

// Every subtree the revoke must cover, in the order the rulings added them: the system-administration
// pages first, then the infrastructure pages this deployment keeps for the administrator alone.
// 收回必须覆盖的每个子树，按裁定加入的顺序：先是系统管理各页，再是本部署只留给管理员的基础设施各页。
const SUBTREES = [
  'tenant', 'user', 'dept', 'menu', 'role', 'oauth2', 'log', 'config', 'data-source-config', 'file', 'job',
  'redis', 'build', 'swagger', 'dict', 'post', 'notice', 'sms', 'druid', 'admin-server', 'skywalking',
];

const read = (rel) => readFileSync(resolve(ROOT, rel), 'utf8');

/** The manifest's `load` order, as file names. / 清单里 `load` 的顺序，按文件名。 */
function loadOrder(manifest) {
  return manifest
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line.startsWith('load '))
    .map((line) => line.slice('load '.length).split(/\s+/)[0]);
}

/** Every judgement in one place, so a mutated copy can be fed to it. / 判据集中在一处，好喂改动过的副本。 */
function audit({ sql, manifest }) {
  const errors = [];
  const order = loadOrder(manifest);

  // ① Applied at all. / ① 是否被施加。
  if (!order.includes(SCOPE_FILE)) {
    errors.push(`${MANIFEST}: ${SCOPE_FILE} must be \`load\` — a seed file that is not loaded never runs`);
  }

  // ② After the grants. / ② 排在授予之后。
  const at = order.indexOf(SCOPE_FILE);
  for (const g of GRANT_FILES) {
    const gi = order.indexOf(g);
    if (at >= 0 && gi >= 0 && at < gi) {
      errors.push(`${MANIFEST}: ${SCOPE_FILE} must follow ${g} — its inserts would put the rows back`);
    }
  }

  // ③ The revoke itself. / ③ 收回本身。
  if (/\brole_id\s*=\s*2\b/.test(sql) === false) errors.push(`${SCOPE_FILE}: must target role 2 (the ordinary role)`);
  if (!/DELETE\s+FROM\s+system_role_menu/i.test(sql)) errors.push(`${SCOPE_FILE}: must delete grants`);
  // Each named subtree must appear in one of the `path IN (...)` lists the recursive walk starts from
  // — there are two, one per top-level branch.
  // 每一个点名子树都必须出现在递归遍历起点的**某一份** `path IN (...)` 清单里——有两份，各挂一个顶层分支。
  const roots = [...sql.matchAll(/path\s+IN\s*\(([^)]*)\)/gi)].map((mm) => mm[1]).join(' ');
  for (const sub of SUBTREES) {
    if (!new RegExp(`'${sub}'`).test(roots)) errors.push(`${SCOPE_FILE}: must revoke the ${sub} subtree`);
  }
  for (const perm of ['infra:codegen:%', 'system:oauth2-client:delete']) {
    // Quoted, so a mention in the header comment does not count as a revoke.
    // 必须带引号：写在文件头注释里的提及**不算**收回。
    if (!sql.includes(`'${perm}'`)) errors.push(`${SCOPE_FILE}: must revoke \`${perm}\` (named in the issue reading)`);
  }

  // And it must not reach past the ruling: no `status` (a different mechanism), no governance menus,
  // no inserts, no updates.
  // 也不能越过裁定：不碰 `status`（另一条机制）、不碰治理菜单、不插入、不更新。
  if (/\bUPDATE\s+/i.test(sql)) errors.push(`${SCOPE_FILE}: must not UPDATE anything — this file only revokes`);
  if (/\bINSERT\s+INTO\b/i.test(sql)) errors.push(`${SCOPE_FILE}: must not INSERT — this file only revokes`);
  if (/\bstatus\s*=/i.test(sql)) errors.push(`${SCOPE_FILE}: must not touch \`status\` — that is the AI application surface, not this ruling`);
  for (const menu of ['20001', '20003', '20004', '20007', '20029']) {
    if (new RegExp(`\\b${menu}\\b`).test(sql)) {
      errors.push(`${SCOPE_FILE}: must not revoke governance menu ${menu} — a normal caller keeps those`);
    }
  }

  return errors;
}

test('the real tree: the ordinary role stays stripped', () => {
  const errors = audit({ sql: read(`sql/${SCOPE_FILE}`), manifest: read(MANIFEST) });
  assert.deepEqual(errors, []);
});

test('falsifiable: each way of undoing the fix turns it red', () => {
  const sql = read(`sql/${SCOPE_FILE}`);
  const manifest = read(MANIFEST);

  // ① not loaded / ① 未被施加
  const unloaded = manifest.replace(`load ${SCOPE_FILE}\n`, '');
  assert.notEqual(unloaded, manifest, 'fixture: the manifest line must be removable');
  assert.ok(audit({ sql, manifest: unloaded }).some((e) => e.includes('must be `load`')));

  // ② ahead of a grant file / ② 排在授予之前
  const moved = manifest.replace(`load ${SCOPE_FILE}\n`, '').replace(
    `load ${GRANT_FILES[0]}\n`,
    `load ${SCOPE_FILE}\nload ${GRANT_FILES[0]}\n`,
  );
  assert.ok(audit({ sql, manifest: moved }).some((e) => e.includes('must follow')));

  // ③ drift: a subtree drops out of the walk / ③ 漂移：某个子树从遍历起点里掉了
  // One case per subtree, so "dept / menu / role were added too" is guarded as tightly as tenant/user.
  // 每个子树各一例，好让「部门 / 菜单 / 角色也加进来了」与租户/用户受到同样紧的守护。
  for (const sub of SUBTREES) {
    // Takes the quoted path name plus a trailing comma if there is one, so a single-element list
    // (`path IN ('redis')`) is removable too.
    // 去掉带引号的 path 名，后面若有逗号一并去掉——这样单元素清单（`path IN ('redis')`）也删得掉。
    const dropped = sql.replace(new RegExp(`'${sub}'\\s*,?`, 'g'), '');
    assert.notEqual(dropped, sql, `fixture: '${sub}' must be removable from the path list`);
    assert.ok(
      audit({ sql: dropped, manifest }).some((e) => e.includes(`${sub} subtree`)),
      `dropping the ${sub} subtree must turn the test red`,
    );
  }

  // ③ drift: a permission dropped / ③ 漂移：少收一条权限
  assert.ok(
    audit({ sql: sql.replace(/'system:oauth2-client:delete'/g, ''), manifest }).some((e) =>
      e.includes('system:oauth2-client:delete'),
    ),
  );

  // ③ drift: starts touching `status` / ③ 漂移：开始碰 status
  assert.ok(
    audit({ sql: `${sql}\nUPDATE system_menu SET status = 1 WHERE id = 791;\n`, manifest }).some((e) =>
      e.includes('must not touch `status`'),
    ),
  );

  // ③ drift: takes a governance menu with it / ③ 漂移：把治理菜单一起收了
  assert.ok(
    audit({ sql: `${sql}\nDELETE FROM system_role_menu WHERE role_id = 2 AND menu_id = 20003;\n`, manifest }).some((e) =>
      e.includes('governance menu 20003'),
    ),
  );
});

// ── The assumption behind C7, pinned ────────────────────────────────────────────
//
// C7 (`infra:swagger:list`, `infra:build:list`) is revoked on a claim that is *about the code*, not
// about the revoke: these two strings are **menu-only**, so taking them away hides a button and changes
// no API reachability. A normal "the endpoint still answers" falsification would be green forever and
// prove nothing. So three separate ways to refute it, and one guard against a vacuous fixture:
//
//   ① the claim itself — no `@PreAuthorize` anywhere mentions the two strings;
//   ② the fixture — both strings really are seeded, so there is something to revoke;
//   ③ the revoke — putting the two paths back in the walk turns the audit red.
//
// And the opposite direction for C3/C4, whose claim is "the endpoints *do* carry a gate": if someone
// deletes one of those annotations, that test goes red and the reasoning behind the batch expires.
//
// C7（`infra:swagger:list`、`infra:build:list`）被收回，依据是一条**关于代码**而不是关于收回的主张：
// 这两个串**只存在于菜单**，收走它们只是让按钮消失，不改变任何 API 可达性。用常规的「接口仍能答」去证伪
// 会永远绿、什么也证明不了。故拆成三条互不相同的推翻路径，外加一条防空跑：
//
//   ① 主张本身——全仓没有一处 `@PreAuthorize` 提到这两个串；
//   ② 夹具——两个串确实在种子里，确有东西可收；
//   ③ 收回——把两条 path 放回遍历，审计应变红。
//
// C3/C4 反过来：它们的主张是「端点**确实**带闸」，谁删掉了那条注解，测试就红，该批次的推理也就过期。

const JAVA_ROOTS = ['yudao-module-system', 'yudao-module-infra', 'yudao-server'];

function collectJava() {
  const out = [];
  const walk = (dir) => {
    let entries;
    try {
      entries = readdirSync(dir, { withFileTypes: true });
    } catch {
      return;
    }
    for (const e of entries) {
      const p = resolve(dir, e.name);
      if (e.isDirectory()) walk(p);
      else if (e.name.endsWith('.java')) out.push({ rel: p.slice(ROOT.length + 1), text: readFileSync(p, 'utf8') });
    }
  };
  for (const r of JAVA_ROOTS) walk(resolve(ROOT, r));
  return out;
}

const JAVA = collectJava();

test('C7: swagger/build are menu-only — no @PreAuthorize mentions them', () => {
  // A walker that found nothing would make the assertion below vacuous; pin its floor first.
  // 遍历若一个文件都没找到，下面的断言就成了空跑；先把下限钉住。
  assert.ok(JAVA.length > 500, `fixture: expected to walk the Java tree, found ${JAVA.length} files`);

  const offenders = JAVA.filter((f) => /@PreAuthorize[^\n]*infra:(swagger|build):/.test(f.text)).map((f) => f.rel);
  assert.deepEqual(
    offenders,
    [],
    'these files now gate the two supposedly menu-only strings — C7 no longer removes only a menu entry',
  );
});

test('C7: the fixture is not vacuous — both strings are actually seeded', () => {
  const seed = read('sql/postgresql/ruoyi-vue-pro.sql');
  for (const perm of ['infra:swagger:list', 'infra:build:list']) {
    assert.ok(seed.includes(perm), `fixture: ${perm} must exist in the seed, otherwise there is nothing to revoke`);
  }
});

test('C7: restoring the two paths turns the revoke red', () => {
  const sql = read(`sql/${SCOPE_FILE}`);
  const manifest = read(MANIFEST);
  for (const sub of ['swagger', 'build']) {
    const restored = sql.replace(new RegExp(`'${sub}'\\s*,?`, 'g'), '');
    assert.notEqual(restored, sql, `fixture: '${sub}' must be removable from the path lists`);
    assert.ok(
      audit({ sql: restored, manifest }).some((e) => e.includes(`${sub} subtree`)),
      `dropping the ${sub} path must turn the test red`,
    );
  }
});

test('C3/C4: the endpoints the ruling leans on do carry @PreAuthorize', () => {
  assert.ok(JAVA.length > 500, `fixture: expected to walk the Java tree, found ${JAVA.length} files`);

  const required = [
    'system:oauth2-client:create',
    'system:login-log:query',
    'system:operate-log:query',
    'infra:api-access-log:query',
    'infra:api-error-log:query',
    'infra:redis:get-monitor-info',
  ];
  for (const perm of required) {
    const hit = JAVA.some((f) => new RegExp(`@PreAuthorize[^\\n]*${perm}`).test(f.text));
    assert.ok(hit, `the annotation for ${perm} is gone — the reasoning behind batch 2 no longer holds`);
  }
});

// ── C5 / C6: the two halves that must be tested together ────────────────────────
//
// Revoking the dictionary, post, notice and SMS maintenance pages is only safe because the path an
// ordinary caller actually uses carries **no** permission: the `simple-list` dropdown feeds and "my
// notifications". Testing only "the maintenance page now answers 403" would miss the failure that
// matters most — having taken the dropdown data away with it. So this pins the other half at the source:
// the reading path must still have no `@PreAuthorize`, and the maintenance path must still have one.
//
// 收回字典、岗位、通知与短信的维护页之所以安全，只因为普通调用方真正走的那条路**没有权限**：`simple-list`
// 下拉数据源与「我的通知」。只测「维护页现在回 403」会漏掉最要命的那种坏法——把下拉数据也一起收没了。
// 故这一条把另一半钉在源码上：读路径必须仍然没有 `@PreAuthorize`，维护路径必须仍然有。
const READING_PATHS = [
  {
    file: 'yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dict/DictDataController.java',
    marker: '@GetMapping(value = {"/list-all-simple", "simple-list"})',
    label: 'dict dropdown feed',
    maintenance: 'system:dict:query',
  },
  {
    file: 'yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/dept/PostController.java',
    marker: '@GetMapping(value = {"/list-all-simple", "simple-list"})',
    label: 'post dropdown feed',
    maintenance: 'system:post:query',
  },
  {
    file: 'yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/notify/NotifyMessageController.java',
    marker: '@GetMapping("/my-page")',
    label: 'my notifications',
    maintenance: null, // its maintenance sibling is a different string, outside this batch
  },
];

/** The text of one endpoint: from its mapping up to the next one. */
function blockAfter(text, marker) {
  const at = text.indexOf(marker);
  if (at < 0) return null;
  const next = text.indexOf('@GetMapping', at + marker.length);
  return text.slice(at, next < 0 ? at + 1200 : next);
}

test('C5/C6: what an ordinary caller reads carries no permission — the other half of the revoke', () => {
  for (const rp of READING_PATHS) {
    const text = read(rp.file);
    const block = blockAfter(text, rp.marker);
    assert.ok(block !== null, `fixture: ${rp.file} no longer contains \`${rp.marker}\` — re-point this test`);
    assert.ok(
      !/@PreAuthorize/.test(block),
      `${rp.label} now carries a @PreAuthorize — revoking the maintenance pages may empty it for a normal caller`,
    );
    if (rp.maintenance) {
      assert.ok(
        new RegExp(`@PreAuthorize[^\\n]*${rp.maintenance}`).test(text),
        `${rp.maintenance} is no longer enforced in ${rp.file} — the maintenance half of this batch expired`,
      );
    }
  }
});

// ── The monitor pages: the gate and the menu are one change ─────────────────────
//
// These three pages carry no permission string, so their visibility follows the parent directory; each
// reads its address from `/infra/config/get-value-by-key`, which had no gate at all. Revoking the menu
// without gating the endpoint leaves the door open to any signed-in caller; gating without revoking the
// menu leaves a page whose data call is refused. Both, so this asserts both.
//
// 这三页没有权限串，可见性随父目录；它们各自从 `/infra/config/get-value-by-key` 读地址，而那条端点此前
// 完全没有闸。只收菜单不加闸，门对任何登录用户敞开；只加闸不收菜单，就剩一页「点了数据被拒」。故两件一起做，
// 这条同时钉住两边。
test('monitor pages: the config gate and the menu revoke move together', () => {
  const cfg =
    'yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/controller/admin/config/ConfigController.java';
  const text = read(cfg);
  const block = blockAfter(text, '@GetMapping(value = "/get-value-by-key")');
  assert.ok(block !== null, `fixture: ${cfg} no longer contains the endpoint — re-point this test`);
  assert.ok(
    /@PreAuthorize[^\n]*infra:config:query/.test(block),
    'get-value-by-key lost its gate — any signed-in caller reads every visible config value again',
  );

  const sql = read(`sql/${SCOPE_FILE}`);
  const manifest = read(MANIFEST);
  const seed = read('sql/postgresql/ruoyi-vue-pro.sql');
  for (const p of ['druid', 'admin-server', 'skywalking']) {
    // The fixture is not vacuous only if both halves really exist: the seed lays the menu row, and the
    // revoke names the path. Asserting only the second would pass on a seed that no longer has them.
    // 夹具不空跑的前提是两边都真的存在：种子落下那一行菜单，收回语句点出那条 path。只断言后者，会在
    // 种子已经没有这些菜单时仍然通过。
    assert.ok(seed.includes(`'${p}'`), `fixture: ${p} must exist in the seed, otherwise there is nothing to revoke`);
    assert.ok(sql.includes(`'${p}'`), `fixture: the revoke must name ${p}`);

    const restored = sql.replace(new RegExp(`'${p}'\\s*,?`, 'g'), '');
    assert.ok(
      audit({ sql: restored, manifest }).some((e) => e.includes(`${p} subtree`)),
      `dropping ${p} from the walk must turn the test red — otherwise the menu comes back unnoticed`,
    );
  }
});

// ── Business administration, module by module ───────────────────────────────────
//
// These are revoked by exact permission string, so the danger is the opposite of the path-based groups:
// not "did the revoke drift" but "did it reach one string too far". `bpm:task:query` is the "my todo"
// page — one string serving both a self-service page and a menu whose page does not exist in this build.
// A prefix match would take the todo list away with the modelling tools, so both directions are asserted:
// every management string is in the revoke list, and **no** self-service string is.
//
// 这些是按权限串精确收回，故危险与按 path 的那几组相反：不是「收回漂了没有」，而是「多收了一个串没有」。
// `bpm:task:query` 就是「我的待办」——一个串同时服务一个自助页和一个在本构建里页面不存在的菜单。按前缀收会
// 把待办连同建模工具一起拿走。所以两个方向都断言：管理串一个都不能漏，自助串一个都不能进。
const BIZ_MGMT_BPM = [
  'bpm:category:create', 'bpm:category:delete', 'bpm:category:query', 'bpm:category:update',
  'bpm:form:create', 'bpm:form:delete', 'bpm:form:export', 'bpm:form:query', 'bpm:form:update',
  'bpm:model:clean', 'bpm:model:create', 'bpm:model:delete', 'bpm:model:deploy', 'bpm:model:query',
  'bpm:model:update', 'bpm:process-definition:query', 'bpm:process-expression:create',
  'bpm:process-expression:delete', 'bpm:process-expression:query', 'bpm:process-expression:update',
  'bpm:process-instance:cancel-by-admin', 'bpm:process-instance:manager-query',
  'bpm:process-listener:create', 'bpm:process-listener:delete', 'bpm:process-listener:query',
  'bpm:process-listener:update', 'bpm:task-assign-rule:create', 'bpm:task-assign-rule:query',
  'bpm:task-assign-rule:update', 'bpm:task:manager-query', 'bpm:user-group:create',
  'bpm:user-group:delete', 'bpm:user-group:query', 'bpm:user-group:update',
];

const BPM_SELF_SERVICE = [
  'bpm:task:query', 'bpm:task:update', 'bpm:process-instance:create', 'bpm:process-instance:cancel',
  'bpm:process-instance:query', 'bpm:process-instance-cc:query', 'bpm:oa-leave:create', 'bpm:oa-leave:query',
];

/** The permission list of the business revoke statement — comments excluded by construction. */
function bizRevokeList(text) {
  // Strip whole-line `--` comments first. A comment is prose: it may contain `);` and it did — one of
  // this file's own comments ended a sentence with `);`, which truncated the slice and made the list look
  // 33 strings shorter than it is. Analysing code should not depend on how the prose is punctuated.
  // 先剥掉整行的 `--` 注释。注释是散文：它可能含 `);`，而这次真的含了——本文件自己的一条注释用 `);` 结尾，
  // 把切片截断，使清单看起来少了 33 个串。分析代码不该取决于散文怎么断句。
  const code = text
    .split('\n')
    .filter((line) => !line.trimStart().startsWith('--'))
    .join('\n');
  const at = code.lastIndexOf('AND m.permission IN (');
  assert.notEqual(at, -1, 'fixture: the business revoke statement must exist');
  const end = code.indexOf(');', at);
  return code.slice(at, end);
}

test('bpm: the 34 management strings are revoked and no self-service string is', () => {
  const sql = read(`sql/${SCOPE_FILE}`);
  const list = bizRevokeList(sql);

  assert.equal(BIZ_MGMT_BPM.length, 34, 'fixture: the ruling named 34 bpm management strings');
  for (const perm of BIZ_MGMT_BPM) {
    assert.ok(list.includes(`'${perm}'`), `${perm} is missing from the revoke list — the modelling page stays open`);
  }
  for (const perm of BPM_SELF_SERVICE) {
    assert.ok(
      !list.includes(`'${perm}'`),
      `${perm} is a self-service string and must not be revoked — this would take "my todo" away`,
    );
  }

  // Falsifiable: slipping one self-service string into the list must turn the check red.
  // 可证伪：往清单里塞一个自助串，检查必须变红。
  const polluted = sql.replace(`'bpm:model:query',`, `'bpm:model:query', 'bpm:task:query',`);
  assert.notEqual(polluted, sql, 'fixture: the anchor for the pollution case must still exist');
  assert.ok(
    bizRevokeList(polluted).includes(`'bpm:task:query'`),
    'the pollution case is vacuous — it must really place a self-service string in the list',
  );
});

test('business modules: each module contributes exactly the number of strings the ruling named', () => {
  const sql = read(`sql/${SCOPE_FILE}`);
  const list = bizRevokeList(sql);

  // The rulings named 153 management strings in total: 34 bpm + 3 promotion + 4 fms + 4 wms + 10 pay
  // + 16 product + 82 hrm — the hrm figure is 49 from the first classification plus the 33 batch H
  // added under a stricter reading. Counting per prefix catches a missing block and a stray string.
  // 各裁定合计点名 153 条管理串。hrm 那个数是分类第一版的 49 加批次 H 按更严口径补的 33。按前缀计数
  // 既能抓漏掉整个块，也能抓从隔壁混进来的多余串。
  const expected = { bpm: 34, promotion: 3, fms: 4, wms: 4, pay: 10, product: 16, hrm: 82 };
  const actual = {};
  for (const m of list.matchAll(/'([a-z0-9-]+):[a-z0-9:-]*'/g)) {
    actual[m[1]] = (actual[m[1]] || 0) + 1;
  }
  assert.deepEqual(actual, expected, 'the revoke list must carry exactly the strings the rulings named');
  assert.equal(
    Object.values(actual).reduce((a, b) => a + b, 0),
    153,
    'the module blocks must add up to the 153 management strings the rulings named',
  );
});

test('hrm: the portal and clock strings stay out of the revoke list', () => {
  const sql = read(`sql/${SCOPE_FILE}`);
  const list = bizRevokeList(sql);

  // Both are boundary cases that a name-based rule gets wrong: the portal strings are the employee
  // self-service pages, and the clock strings sit on the administrator's attendance page but were
  // classed as operator work. Neither may be revoked.
  // 两个都是「按名字判必错」的边界：portal 是员工自助页，clock 挂在管理端考勤页但被判为经办。两者都不许收。
  // Only the two families that are genuinely kept may be forbidden. `hrm:portal:*` is the employee
  // self-service surface; `hrm:attendance:clock:*` is the administrator's attendance-record page that was
  // classed as operator work. An earlier note here claimed an open conflict because `hrm:recruit:*`
  // looked fully revoked — that was wrong, and the way it went wrong is worth keeping: the check behind
  // it read a `head -40` of an alphabetical listing, and `recruit` sorts after `performance`, so it was
  // never in the window. `hrm:recruit:candidate:*` and `:interview:*` (8 strings) are still bound; batch
  // G took `channel|post|config`, a different family.
  // 只有真正保留的两族才禁止出现。`hrm:portal:*` 是员工自助面；`hrm:attendance:clock:*` 是被判为经办的
  // 管理端打卡记录页。这里原先写过一段「已知未决冲突」，说 `hrm:recruit:*` 已被收光——那是错的，而错的方式
  // 值得留下：判据读的是一份按字母序排的清单的 `head -40`，而 `recruit` 排在 `performance` 之后，根本没进
  // 窗口。`hrm:recruit:candidate:*` 与 `:interview:*`（8 串）仍在；批次 G 收的是 `channel|post|config`，
  // 另一个子族。
  const forbidden = [...list.matchAll(/'([a-z0-9-]+:[a-z0-9:-]*)'/g)]
    .map((m) => m[1])
    .filter((p) => /^hrm:portal:/.test(p) || /^hrm:attendance:clock:/.test(p));
  assert.deepEqual(forbidden, [], 'the self-service portal and the attendance-clock strings must never be revoked');
});

// ── The cms subtree: revoke the grants, leave `status` to module-scope ──────────
//
// `yudao-module-cms` does not exist in this repository, so its 211 menu rows are dead weight. The menus
// are already switched off by `deploy/demo-ecs/module-scope.sql` (every branch whose top-level path is
// not on its keep list, and `/cms` is not). That mechanism does **not** remove grants, which is why the
// ordinary role kept 188 bindings to rows nobody can reach. This file revokes the grants and nothing
// else — touching `status` here would duplicate a mechanism that already runs.
//
// `yudao-module-cms` 在本仓不存在，那 211 行菜单是死重量。菜单早已被 `deploy/demo-ecs/module-scope.sql`
// 停用（凡顶级路径不在保留清单里的整支都停，`/cms` 不在其中）。那套机制**不**移除授予，所以普通角色留着
// 188 条指向「谁都到不了的行」的绑定。本文件只收授予、别的不动——在这里碰 `status` 等于重复一个已在跑的机制。
test('cms: the grants are revoked by both predicates and status is left alone', () => {
  const sql = read(`sql/${SCOPE_FILE}`);
  const at = sql.lastIndexOf("AND (m.permission LIKE 'cms:%'");
  assert.notEqual(at, -1, 'fixture: the cms revoke statement must exist');

  // The buttons carry a permission string; the pages carry only a component. Dropping either predicate
  // silently leaves half the subtree granted.
  // 按钮带权限串、页面只带组件。少一个谓词，就会悄悄留下半支。
  const stmt = sql.slice(at, sql.indexOf(';', at));
  assert.ok(stmt.includes("m.component LIKE 'cms%'"), 'the page half (component `cms**`) must be matched too');

  // And the statement must not touch `status`: that is module-scope.sql's job.
  // 而且这条语句不许碰 `status`——那是 module-scope.sql 的活。
  assert.ok(!/status\s*=/i.test(stmt), 'the cms revoke must not set status — module-scope.sql already does');
});
