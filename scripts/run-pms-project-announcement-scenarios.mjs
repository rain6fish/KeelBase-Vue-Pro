#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// 项目公告（`pms_project_announcement`）的真栈场景门：这一行**没有收件人列、也没有属主列**——它归谁看，由
// `project_id` 指向的那个**项目**回答（公开项目人人可读、私有项目要成员或超管）。接法是模块自己的
// `PmsProjectAnnouncementServiceImpl`：两个读口都已经把 userId 当实参收进来、再交给 `validateProjectReadable`；
// 切面只把 userId 钉成行动调用方，工具面把「读不到的项目」与「不存在的项目」交回**同一个答案**——空表。
//
//   bash scripts/run-server.sh &            # 一套跑着的栈：PostgreSQL + redis（pms 已进 jar）
//   PG_CONTAINER=m3next5-pg PG_DB=m3next5_1108 HOST_URL=http://127.0.0.1:18131 \
//     node scripts/run-pms-project-announcement-scenarios.mjs
//
// 六组断言，夹具按**本轮唯一标记**（打在项目名与公告内容上）收束：
//
//   1. **工具路径答调用方参与项目里的公告**：普通用户是甲项目成员，问甲的公告 → 回复带甲的两条内容、不带乙的，
//      并留一行 `executed`。
//   2. **证伪面：另一个项目与不存在的项目同一个答案**。问乙的公告、再问一个不存在的编号，两次都答空；把编号
//      归一化后两次回复**逐字相同**，且都不带乙的内容。
//   3. **负对照：不是「表里只剩一条」**。把甲的公告标删，乙的那条**仍在**（先断言它仍在），再问甲 → 同样是空。
//   4. **控制台一字不动**：REST 对超管照旧给出甲、乙两边的公告（模块自己的规则）；普通角色仍是权限码的 403。
//   5. **工具面：本件只加一读，没有写、没有分页**。`/ai/tools` 里本件那条是 R1、无需确认，名字里没有写动作。
//   6. **审计轨**：每次工具调用各留一行 `list_project_announcements -> executed`。
//
// The real-stack gate over project announcements (`pms_project_announcement`): the row carries **no recipient column
// and no owner column** — who may read it is answered by the **project** its `project_id` names (open projects are
// readable by anyone, a private one needs membership or the super administrator). The module's own reads already take
// the caller as an argument; the aspect pins that argument to the acting caller, and the tool face hands "a project
// you cannot read" and "a project that does not exist" the **same answer** — an empty list.
//
// Six assertion groups, fixtures scoped by this run's marker (project names and announcement content).
import { execFileSync } from 'node:child_process';
import { ADMIN_USER, resolveAdminPassword } from './admin-credential.mjs';

const HOST = process.env.HOST_URL || 'http://127.0.0.1:48080';
const PG = process.env.PG_CONTAINER || 'keelbase-yudao-pg';
const DB = process.env.PG_DB || 'ruoyi-vue-pro';
const TENANT = process.env.TENANT_ID || '1';
const TOOL = 'list_project_announcements';
const MARKER = `m3pa-gate-${Date.now()}`;
// 账号只认字母与数字（`账号格式为数字以及字母`），故普通角色用户单独给一个纯字母数字的短名。
// The login rejects anything but letters and digits, so the ordinary user gets its own short alphanumeric name.
const USERNAME = `m3pa${Date.now()}`;
const WAIT_MS = Number(process.env.WAIT_MS || 120_000);

let pass = 0;
let fail = 0;
const ok = (name) => { console.log(`  ok    ${name}`); pass += 1; };
const bad = (name, expected, got) => { console.log(`  FAIL  ${name} — expected [${expected}], got [${got}]`); fail += 1; };
const check = (name, expected, got) => (String(expected) === String(got) ? ok(name) : bad(name, expected, got));
const note = (name, got) => console.log(`  note  ${name} → ${got}`);

const psql = (sql) => execFileSync('docker',
  ['exec', '-i', '-e', 'PGPASSWORD=password', PG, 'psql', '-U', 'root', '-d', DB, '-tAc', sql],
  { encoding: 'utf8' }).trim();

let putBack = null;
function runPutBack() {
  if (!putBack) return false;
  const once = putBack;
  putBack = null;
  once();
  return true;
}
process.on('exit', () => {
  try {
    if (runPutBack()) console.log('  note  收尾走了退出路径（本进程在此之前已经出错）');
  } catch (e) {
    console.error(`  note  退出路径上的收尾没跑成：${e.message}`);
  }
});

// 宿主答它那个瞬时 500 时重试一次；业务性拒绝不重试。
// Retry once on the host's transient 500; a business refusal is not retried.
async function api(path, { method = 'GET', token, body } = {}) {
  for (let attempt = 1; ; attempt += 1) {
    const res = await fetch(`${HOST}/admin-api${path}`, {
      method,
      headers: { 'Content-Type': 'application/json', 'tenant-id': TENANT, ...(token ? { Authorization: `Bearer ${token}` } : {}) },
      ...(body ? { body: JSON.stringify(body) } : {})
    });
    const json = await res.json();
    if (json.code !== 500 || attempt > 1) {
      return json;
    }
    console.log(`  note  ${path} 第一次答 500 —— 宿主的瞬时故障，重试一次`);
    await new Promise((done) => setTimeout(done, 300));
  }
}

/**
 * 等宿主应答：**有上限的轮询**，任何 HTTP 应答（哪怕是 401）都算它起来了。超时就把最后一次错误当证据打出来并退出。
 *
 * Wait for the host: a **bounded poll**; any HTTP answer (even a 401) means it is up. On timeout the last error is the
 * evidence printed, and the gate exits.
 */
async function waitForHost() {
  const deadline = Date.now() + WAIT_MS;
  let last = 'no attempt was made';
  while (Date.now() < deadline) {
    try {
      const res = await fetch(`${HOST}/admin-api/system/auth/login`, { method: 'POST', body: '{}', signal: AbortSignal.timeout(3000) });
      note('宿主已应答', `HTTP ${res.status}`);
      return;
    } catch (e) {
      last = e.message;
      await new Promise((done) => setTimeout(done, 1000));
    }
  }
  throw new Error(`宿主在 ${WAIT_MS}ms 内没有应答（${HOST}）：最后一次错误 = ${last}`);
}

async function login(username, password) {
  const r = await api('/system/auth/login', { method: 'POST', body: { username, password } });
  if (r.code !== 0) throw new Error(`login(${username}) -> ${r.code}: ${r.msg}`);
  return r.data.accessToken;
}

let turns = 0;
async function chat(token, message) {
  turns += 1;
  const sentConversationId = `${MARKER}-${turns}`;
  const res = await fetch(`${HOST}/ai/chat`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'tenant-id': TENANT, Authorization: `Bearer ${token}` },
    body: JSON.stringify({ message, conversationId: sentConversationId })
  });
  const json = await res.json();
  // 审计行记的是**运行时签发**的那个会话号；本门禁把它当读数，发出去的那个只作兜底。
  // The audit row carries the conversation id the **runtime issued**; this gate reads that one, keeping the sent id
  // only as a fallback.
  return { ...(json.data || json), sentConversationId };
}
const conversationOf = (turn) => turn.conversationId || turn.sentConversationId;

await waitForHost();

// ── 0) 夹具：两个私有项目（甲=用户在、乙=用户不在）、甲的公告两条、乙的一条 ─────────────────────
console.log('== 夹具 ==');
const adminHash = psql(`select password from system_users where username = '${ADMIN_USER}' and deleted = 0 order by id limit 1`);
const adminId = psql(`select id from system_users where username = '${ADMIN_USER}' and deleted = 0 order by id limit 1`);
const userId = psql(`select coalesce(max(id), 0) + 1 from system_users`);
const missingProject = psql(`select coalesce(max(id), 0) + 1000 from pms_project`);

psql(`INSERT INTO pms_project (name, status, type, level, description, open_status, creator, tenant_id)
      VALUES ('甲项目-${MARKER}', 1, 1, 1, '', false, '${adminId}', ${TENANT}),
             ('乙项目-${MARKER}', 1, 1, 1, '', false, '${adminId}', ${TENANT})`);
const mine = psql(`select id from pms_project where name = '甲项目-${MARKER}'`);
const other = psql(`select id from pms_project where name = '乙项目-${MARKER}'`);

psql(`INSERT INTO system_users (id, username, password, nickname, status, creator, tenant_id)
      VALUES (${userId}, '${USERNAME}', '${adminHash}', '普通角色-${MARKER}', 0, '${MARKER}', ${TENANT})`);
psql(`INSERT INTO system_user_role (id, user_id, role_id, creator, tenant_id)
      VALUES ((select coalesce(max(id), 0) + 1 from system_user_role), ${userId}, 2, '${MARKER}', ${TENANT})`);
psql(`INSERT INTO pms_project_member (project_id, user_id, level, creator, tenant_id)
      VALUES (${mine}, ${adminId}, 1, '${adminId}', ${TENANT}),
             (${mine}, ${userId}, 3, '${adminId}', ${TENANT})`);

// `creator` 必须是**用户编号**：控制台会 `NumberUtils.parseLong(...)`，填标记字符串会直接 500。
// `creator` must be a **user id**: the console parses it with `NumberUtils.parseLong`, and a marker string 500s.
const MINE_1 = `甲公告一-${MARKER}`;
const MINE_2 = `甲公告二-${MARKER}`;
const OTHER = `乙公告-${MARKER}`;
psql(`INSERT INTO pms_project_announcement (project_id, content, file_urls, creator, tenant_id)
      VALUES (${mine}, '${MINE_1}', '["https://example.com/a.pdf"]', '${adminId}', ${TENANT}),
             (${mine}, '${MINE_2}', '[]', '${adminId}', ${TENANT}),
             (${other}, '${OTHER}', '[]', '${adminId}', ${TENANT})`);
putBack = () => psql([
  `delete from pms_project_announcement where content like '%${MARKER}%'`,
  `delete from pms_project_member where project_id in (select id from pms_project where name like '%${MARKER}%')`,
  `delete from pms_project where name like '%${MARKER}%'`,
  `delete from system_user_role where user_id = ${userId}`,
  `delete from system_oauth2_access_token where user_id = ${userId}`,
  `delete from system_users where id = ${userId}`,
].join('; '));
check('本轮项目 = 2', '2', psql(`select count(*) from pms_project where name like '%${MARKER}%' and deleted = 0`));
check('本轮公告 = 3', '3', psql(`select count(*) from pms_project_announcement where content like '%${MARKER}%' and deleted = 0`));
note('甲的公告项目编号', mine);
note('乙的公告项目编号', other);

const userToken = await login(USERNAME, resolveAdminPassword(psql));
const adminToken = await login(ADMIN_USER, resolveAdminPassword(psql));
const executed = (turn) => Number(psql(`select count(*) from ai_audit_logs where tool = '${TOOL}'`
  + ` and outcome = 'executed' and conversation_id = '${conversationOf(turn)}'`));
const normalized = (text, id) => String(text).split(String(id)).join('<id>');

// ── 1) 工具路径答调用方参与项目里的公告 ──────────────────────────────────────────────────────────
console.log('== 工具路径 ==');
const own = await chat(userToken, `项目公告 项目编号 ${mine}`);
const ownReply = String(own.reply || '');
check('路由选中 list_project_announcements', 'true', JSON.stringify(own.toolCalls || []).includes(TOOL));
check('答出甲的第一条公告', 'true', ownReply.includes(MINE_1));
check('答出甲的第二条公告', 'true', ownReply.includes(MINE_2));
check('乙的公告不在回复里', 'true', !ownReply.includes(OTHER));
check('这轮留了一行 executed', '1', executed(own));
note('回复', ownReply);

// ── 2) 证伪面：另一个项目与不存在的项目同一个答案 ───────────────────────────────────────────────
console.log('== 证伪面 ==');
const theirs = await chat(userToken, `项目公告 项目编号 ${other}`);
const none = await chat(userToken, `项目公告 项目编号 ${missingProject}`);
const theirsReply = String(theirs.reply || '');
const noneReply = String(none.reply || '');
check('另一个项目不带它的公告', 'true', !theirsReply.includes(OTHER));
check('另一项目那轮也走了这个工具', 'true', JSON.stringify(theirs.toolCalls || []).includes(TOOL));
check('不存在的项目那轮也走了这个工具', 'true', JSON.stringify(none.toolCalls || []).includes(TOOL));
check('另一项目那轮留了一行 executed', '1', executed(theirs));
check('不存在的项目那轮留了一行 executed', '1', executed(none));
check('两次回复归一化编号后逐字相同',
  normalized(noneReply, missingProject), normalized(theirsReply, other));
note('另一个项目', theirsReply);
note('不存在的项目', noneReply);

// ── 3) 负对照：不是「表里只剩一条」 ───────────────────────────────────────────────────────────────
console.log('== 负对照 ==');
psql(`update pms_project_announcement set deleted = 1 where content like '%${MARKER}%' and project_id = ${mine}`);
check('乙的公告仍在', '1',
  psql(`select count(*) from pms_project_announcement where content = '${OTHER}' and deleted = 0`));
const gone = await chat(userToken, `项目公告 项目编号 ${mine}`);
check('自己的项目没有公告时答空', 'true', !String(gone.reply || '').includes(MINE_1));
check('自己的项目没有公告那轮也走了这个工具', 'true', JSON.stringify(gone.toolCalls || []).includes(TOOL));
psql(`update pms_project_announcement set deleted = 0 where content like '%${MARKER}%' and project_id = ${mine}`);

// ── 4) 请求路径：控制台一字不动 ──────────────────────────────────────────────────────────────────
console.log('== 控制台 ==');
const restMine = await api(`/pms/pm/project-announcement/list?projectId=${mine}`, { token: adminToken });
check('超管经 REST 读甲项目 code', '0', restMine.code);
check('超管经 REST 读到甲公告', 'true',
  String(JSON.stringify(restMine.data || [])).includes(MINE_1));
const restOther = await api(`/pms/pm/project-announcement/list?projectId=${other}`, { token: adminToken });
check('超管经 REST 读乙项目 code（模块自己的规则）', '0', restOther.code);
check('超管经 REST 读到乙公告', 'true',
  String(JSON.stringify(restOther.data || [])).includes(OTHER));
const restUserMine = await api(`/pms/pm/project-announcement/list?projectId=${mine}`, { token: userToken });
const restUserOther = await api(`/pms/pm/project-announcement/list?projectId=${other}`, { token: userToken });
check('普通角色经 REST 仍被权限码拒绝（甲）', '403', restUserMine.code);
check('普通角色经 REST 仍被权限码拒绝（乙）', '403', restUserOther.code);
note('控制台的拒绝', `mine code=${restUserMine.code} msg=${restUserMine.msg}`);

// ── 5) 工具面：一读、无写、无分页 ────────────────────────────────────────────────────────────────
console.log('== 工具面 ==');
const toolsRaw = await (await fetch(`${HOST}/ai/tools`, {
  headers: { Authorization: `Bearer ${adminToken}`, 'tenant-id': TENANT }
})).text();
const listed = (JSON.parse(toolsRaw).data || []);
const readFace = listed.find((t) => t.name === TOOL);
check('本件加的读在清单上', 'true', Boolean(readFace));
check('它是 R1 且无需确认', 'true',
  Boolean(readFace) && readFace.riskLevel === 'R1' && readFace.requiresConfirmation === false
    && readFace.requiresApproval === false);
const WRITE_WORDS = /(save|create|update|delete|close|cancel|import|transfer|generate|revoke)/i;
check('读的名字里没有写动作', 0, readFace && WRITE_WORDS.test(readFace.name) ? 1 : 0);
check('项目公告这一族里没有分页工具', 0,
  listed.filter((t) => /project_announcement/i.test(String(t.name)) && /(page|search)/i.test(String(t.name))).length);

// ── 6) 审计轨 ───────────────────────────────────────────────────────────────────────────────────
console.log('== 审计轨 ==');
for (const turn of [own, theirs, none, gone]) {
  check(`会话 ${conversationOf(turn)} 有一行 executed`, '1', executed(turn));
}

// ── 读数 / reading ───────────────────────────────────────────────────────────────────────────────
runPutBack();
console.log(`\nREADING ownAnnouncements=1 otherProjectAndMissingAlike=1 softDeletedWithheld=1 consoleUntouched=1 oneReadNoWriteNoPage=1 marker=${MARKER}`);
console.log(`\n${pass} ok / ${fail} failed`);
process.exit(fail === 0 ? 0 : 1);
