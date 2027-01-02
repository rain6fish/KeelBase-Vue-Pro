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
import { readFileSync } from 'node:fs';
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
  'redis', 'build', 'swagger',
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
