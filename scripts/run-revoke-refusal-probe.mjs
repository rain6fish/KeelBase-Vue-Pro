// SPDX-License-Identifier: Apache-2.0

/**
 * The refusal half of the revocation gate.
 *
 * `run-revoke-scenario.mjs` accepts either outcome but, since the host's compensators landed, a real
 * tool call lands. The refusal branch is still reachable — the runtime refuses any `local_compensate`
 * type that has no registered compensator — so this probe seeds one such row, tries the withdrawal, and
 * asserts the refusal is honest: HTTP 409, it names the type, the ledger reads `revoke_failed`
 * (attempted, not landed), and exactly one `effect_revoke` row with outcome=failed is appended. The probe row is removed afterwards.
 *
 * This is a fixture-seeded probe on purpose: every tool this host exposes with `local_compensate`
 * already has a compensator, so there is no product path left that reaches the refusal. The assertion
 * is about the runtime's refusal behaviour, not about a tool.
 *
 * 撤销门禁的「拒绝」一半。宿主的补偿器落地后，真实工具调用会走「落成」；拒绝分支仍可达——运行时对任何
 * 没有注册补偿器的 `local_compensate` 类型都会拒绝。本探针造这样一行、试一次撤销，并断言拒绝是诚实的：
 * HTTP 409、点名类型、账本读 `revoke_failed`（尝试过、未落地）、且恰追加一行 `outcome=failed` 的
 * `effect_revoke` 审计行。跑完删除探针行。
 *
 * 刻意用造数探针：本宿主所有声明 `local_compensate` 的工具都已有补偿器，产品路径已到不了拒绝分支。
 * 断言的是**运行时的拒绝行为**，不是某个工具。
 */
import { execFileSync } from 'node:child_process';
import { ADMIN_USER, resolveAdminPassword } from './admin-credential.mjs';

const HOST = process.env.HOST_URL || 'http://127.0.0.1:48080';
const PG = process.env.PG_CONTAINER || 'keelbase-yudao-pg';
const DB = process.env.PG_DB || 'ruoyi-vue-pro';
const TENANT = process.env.TENANT_ID || '1';
const PROBE_TYPE = 'probe_no_compensator';

const psql = (sql) =>
  execFileSync('docker', ['exec', '-i', '-e', 'PGPASSWORD=password', PG, 'psql', '-q', '-U', 'root', '-d', DB, '-tAc', sql], {
    encoding: 'utf8',
  }).trim();

let pass = 0;
let fail = 0;
const ok = (name) => {
  console.log(`  ok    ${name}`);
  pass += 1;
};
const bad = (name, expected, got) => {
  console.log(`  FAIL  ${name} — expected [${expected}], got [${got}]`);
  fail += 1;
};
const check = (name, expected, got) => (String(expected) === String(got) ? ok(name) : bad(name, expected, got));

const api = async (path, { method = 'GET', token, body } = {}) => {
  const res = await fetch(`${HOST}/admin-api${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      'tenant-id': TENANT,
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  return { status: res.status, json: await res.json().catch(() => null), text: '' };
};

const revokeRows = () => Number(psql("select count(*) from ai_audit_logs where action = 'effect_revoke'"));

async function main() {
  const password = resolveAdminPassword(psql);
  const login = await api('/system/auth/login', {
    method: 'POST',
    body: { username: ADMIN_USER, password },
  });
  if (login.json?.code !== 0) throw new Error(`admin login failed: ${login.text || JSON.stringify(login.json)}`);
  const token = login.json.data.accessToken;
  ok('admin 登录');

  const adminId = psql(`select id from system_users where username = '${ADMIN_USER}' and deleted = 0 order by id limit 1`);
  if (!adminId) throw new Error('admin row not found');

  // A previous run that died before cleanup leaves its row behind; this probe owns its type.
  // 上一次中途死掉会留下行；这个类型归本探针所有。
  psql(`delete from side_effects where result_type = '${PROBE_TYPE}'`);

  const marker = `revoke-refusal-${Date.now()}`;
  const id = psql(
    `insert into side_effects (idempotency_key, user_id, tool_name, result_type, result_id, revoke_class, revoke_status, created_at, args_hash)
     values ('${marker}', '${adminId}', '${PROBE_TYPE}', '${PROBE_TYPE}', '${marker}', 'local_compensate', 'executed', now(), '${marker}')
     returning id`,
  );
  if (!id) throw new Error('probe row not created');

  const beforeAudit = revokeRows();
  const beforeStatus = psql(`select revoke_status from side_effects where id = ${id}`);
  check('探针行落库且账本 executed', 'executed', beforeStatus);

  const res = await fetch(`${HOST}/ai/tool-effects/${id}`, {
    method: 'DELETE',
    headers: { Authorization: `Bearer ${token}` },
  });
  const body = await res.text().catch(() => '');
  console.log(`  note  撤销端点应答 → HTTP ${res.status} ${body.slice(0, 160)}`);

  check('拒绝的 HTTP 状态是 409', 409, res.status);
  check('拒绝理由点名了没有补偿器的类型', true, body.includes(`resultType=${PROBE_TYPE}`));
  check('拒绝时账本记 revoke_failed（尝试过、未落地）', 'revoke_failed', psql(`select revoke_status from side_effects where id = ${id}`));
  check('拒绝时审计恰追加一行 effect_revoke', beforeAudit + 1, revokeRows());
  const failedRow = psql(
    `select outcome || '|' || is_error || '|' || (detail like '%revoke failed%') from ai_audit_logs where action='effect_revoke' order by id desc limit 1`,
  );
  check('那行明确写 failed，不声称撤销发生', 'failed|true|true', failedRow);
  const verify = await (await fetch(`${HOST}/audit/verify`, { headers: { Authorization: `Bearer ${token}` } })).json();
  check('链校验仍通过', true, !!(verify.data && verify.data.valid));

  psql(`delete from side_effects where id = ${id}`);
  ok('探针行已收回');

  console.log(`\n${pass} ok / ${fail} failed`);
  process.exit(fail ? 1 : 0);
}

main().catch((e) => {
  console.error(`probe failed: ${e.message}`);
  process.exit(1);
});
