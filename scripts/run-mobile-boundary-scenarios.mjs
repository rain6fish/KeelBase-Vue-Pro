#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// The stack gate for the mobile BFF input boundaries. It signs in as the administrator the seed wrote,
// creates (or reuses) a role-less account for the two F7 scope probes, and then runs
// `scripts/verify-mobile-boundaries.mjs` with a token for each. The probe matrix itself stays a
// standalone script so it can also be pointed at any host by hand; this wrapper only supplies what a
// gate in this repository gets from its datastore: the administrator's password and the role-less token.
//
//   HOST_URL=http://127.0.0.1:18090 PG_CONTAINER=… PG_DB=… node scripts/run-mobile-boundary-scenarios.mjs
//
// `HOST_URL` is required: without it the suite would silently target the helper's development default.
// The account name and password for the negative control are overridable (`MOBILE_BOUNDARY_NOROLE_USER`,
// `MOBILE_BOUNDARY_NOROLE_PASS`) and are not administrator credentials. The administrator's password is
// read off the `admin` row by `resolveAdminPassword`, never written here.
//
// The probe script creates its own one-node BPM fixture for the three real-task probes and completes the
// tasks it seeded before it exits; the model, its deployment and the completed instances remain. The
// accepted side of `messages/read` marks the named messages read. That is why this runs only against the
// disposable CI stack (or a local stack of the same shape). `--require-all` is passed so a SKIP turns the
// gate red instead of looking green.
//
// ---
//
// 移动 BFF 入参边界的栈门。它以种子写下的管理员身份登录，建一个（或复用）无角色账号供两条 F7 作用域探针
// 使用，然后分别带两枚令牌跑 `scripts/verify-mobile-boundaries.mjs`。探针矩阵本身仍是独立脚本，可手动指向
// 任意宿主；本包装只补上本仓门禁从数据存储拿得到的两样：管理员口令与无角色令牌。
//
//   HOST_URL=http://127.0.0.1:18090 PG_CONTAINER=… PG_DB=… node scripts/run-mobile-boundary-scenarios.mjs
//
// `HOST_URL` 必填：不给的话整套会悄悄打向助手的开发默认地址。负对照的账号与口令可覆盖
// （`MOBILE_BOUNDARY_NOROLE_USER`、`MOBILE_BOUNDARY_NOROLE_PASS`），它们不是管理员凭据。管理员口令由
// `resolveAdminPassword` 从 `admin` 那一行读，绝不写在这里。
//
// 探针脚本会为三条真任务探针自建单节点 BPM 夹具，并在退出前办结它自己起的任务；模型、部署与已完成的实例都会
// 留下。`messages/read` 的放行侧会把点名的消息标为已读。故本门只对着一次性 CI 栈（或同形的本地栈）跑。
// 包装会传 `--require-all`，故出现 SKIP 是红，而不是看起来全绿。
import { spawnSync } from 'node:child_process';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { ADMIN_USER, resolveAdminPassword } from './admin-credential.mjs';
import { ensureUser, login, psql } from './bpm-scenario-support.mjs';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const NOROLE_USER = process.env.MOBILE_BOUNDARY_NOROLE_USER || 'gatemobileboundary';
const NOROLE_PASS = process.env.MOBILE_BOUNDARY_NOROLE_PASS || 'gate-pass-1234';

const host = process.env.HOST_URL;
if (!host) {
  console.error('HOST_URL is not set — point it at the running host this gate drives / 未设置 HOST_URL，请指向被测宿主');
  process.exit(1);
}

let adminToken;
let noroleToken;
try {
  adminToken = await login(ADMIN_USER, resolveAdminPassword(psql));
  await ensureUser(adminToken, NOROLE_USER, NOROLE_PASS, []);
  noroleToken = await login(NOROLE_USER, NOROLE_PASS);
} catch (error) {
  console.error(`mobile-boundaries setup failed: ${error.message}`);
  process.exit(1);
}

const result = spawnSync(process.execPath, [
  path.join(ROOT, 'scripts', 'verify-mobile-boundaries.mjs'),
  '--base-url', host,
  '--token', adminToken,
  '--norole-token', noroleToken,
  '--seed-task',
  '--require-all',
], { cwd: ROOT, stdio: 'inherit' });

if (result.error) {
  console.error(`could not start the probe script: ${result.error.message}`);
  process.exit(1);
}
process.exit(result.status ?? 1);
