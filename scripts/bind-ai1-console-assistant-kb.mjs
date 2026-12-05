#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Bind one knowledge base to the seeded console assistant, through the host's own API, idempotently.
//
//   HOST_URL=https://host KEELBASE_ADMIN_PASS=... AI1_ASSISTANT_KB_ID=1 \
//   node scripts/bind-ai1-console-assistant-kb.mjs
//
// Why the knowledge base is an explicit input rather than "the first one that exists": the assistant
// is what every console user talks to, and its knowledge base decides what it can answer from. Picking
// a corpus automatically would make a deployment's answers depend on whichever KB happened to be created
// first — a product and data-scope decision nobody confirmed. `AI1_ASSISTANT_KB_ID` is that confirmation.
//
// The script refuses rather than guesses in three places: a knowledge base that does not exist, an
// assistant row that is missing (the seed was not loaded), and an assistant already bound to a
// *different* set. That last one is a conflict, not something to overwrite — silently replacing a
// binding an operator made is worse than stopping. An assistant bound to exactly this KB is a no-op.
//
// The update sends the assistant's current fields back unchanged (the API validates name, provider and
// model on update), so only the knowledge-base list moves. Status is not part of the update payload.
//
// ---
//
// 把一个知识库绑到种下的控制台助手上，经宿主自己的 API，幂等。
//
//   HOST_URL=https://host KEELBASE_ADMIN_PASS=... AI1_ASSISTANT_KB_ID=1 \
//   node scripts/bind-ai1-console-assistant-kb.mjs
//
// **为什么知识库是显式输入、而不是「库里存在的第一个」**：助手是每个控制台用户都在对话的那一个，它的知识库
// 决定了它拿什么回答。自动挑一个语料，会让一个部署的答案取决于「哪个库恰好先被建出来」—— 那是一个没人确认过的
// 产品与数据范围决定。`AI1_ASSISTANT_KB_ID` 就是那次确认。
//
// 脚本在**三处拒绝**而不是猜：知识库不存在；助手行不存在（种子没灌）；助手已经绑了**另一组**。最后一条是**冲突**，
// 不是该覆盖的东西 —— 悄悄换掉操作员亲手做的绑定，比停下来更坏。已绑的恰好就是这个库，是 no-op。
//
// 更新会把助手现有的字段原样送回（更新接口会校验名称、Provider 与模型），故只有知识库列表会动。状态不在更新载荷里。

const HOST = (process.env.HOST_URL || 'http://127.0.0.1:48080').replace(/\/+$/, '');
const API = `${HOST}/admin-api`;
const TENANT = process.env.TENANT_ID || '1';
const ADMIN_USER = process.env.KEELBASE_ADMIN_USER || 'admin';
const ADMIN_PASS = process.env.KEELBASE_ADMIN_PASS;
const AGENT_ID = process.env.AI1_ASSISTANT_AGENT_ID || '9001';
const KB_ID = process.env.AI1_ASSISTANT_KB_ID;
const KB_NAME = process.env.AI1_ASSISTANT_KB_NAME;

function fail(code, message) {
  console.error(message);
  process.exit(code);
}

for (const [name, value] of [['AI1_ASSISTANT_KB_ID', KB_ID], ['AI1_ASSISTANT_AGENT_ID', AGENT_ID]]) {
  if (!/^[1-9][0-9]*$/.test(String(value || ''))) {
    fail(2, `${name} must be a positive integer, got "${value}"; nothing was changed.\n`
      + `${name} 必须是正整数，实际是 "${value}"；本次没有改动任何东西。`);
  }
}
if (!ADMIN_PASS) {
  fail(2, 'KEELBASE_ADMIN_PASS is required — the script never guesses an administrator password.\n'
    + '必须提供 KEELBASE_ADMIN_PASS —— 脚本不猜管理员口令。');
}

async function api(path, { method = 'GET', token, body } = {}) {
  let res;
  try {
    res = await fetch(`${API}${path}`, {
      method,
      headers: {
        'Content-Type': 'application/json',
        'tenant-id': TENANT,
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      ...(body ? { body: JSON.stringify(body) } : {})
    });
  } catch (e) {
    fail(4, `host unreachable: ${HOST}\n  ${e.message}\n宿主机不可达：${HOST}\n  ${e.message}`);
  }
  try {
    return await res.json();
  } catch {
    fail(4, `${method} ${path} answered HTTP ${res.status} without JSON; nothing was changed.\n`
      + `${method} ${path} 答 HTTP ${res.status} 且不是 JSON；本次没有改动任何东西。`);
  }
}

async function login() {
  const r = await api('/system/auth/login', { method: 'POST', body: { username: ADMIN_USER, password: ADMIN_PASS } });
  if (r.code !== 0) {
    fail(4, `login(${ADMIN_USER}) -> ${r.code}: ${r.msg}\n登录失败 -> ${r.code}：${r.msg}`);
  }
  return r.data.accessToken;
}

function readAgent(r) {
  if (r.code !== 0) fail(4, `agent get(${AGENT_ID}) -> ${r.code}: ${r.msg}\n读取助手(${AGENT_ID}) 失败 -> ${r.code}：${r.msg}`);
  if (!r.data) {
    fail(5, `agent ${AGENT_ID} does not exist — load sql/keelbase-assistant-agent.sql first; nothing was changed.\n`
      + `助手 ${AGENT_ID} 不存在 —— 请先灌 sql/keelbase-assistant-agent.sql；本次没有改动任何东西。`);
  }
  return r.data;
}

const token = await login();

const kb = await api(`/ai1/knowledge/get?id=${KB_ID}`, { token });
if (kb.code !== 0 || !kb.data) {
  fail(3, `knowledge base ${KB_ID} does not exist: ${kb.code} ${kb.msg || ''}; nothing was changed.\n`
    + `知识库 ${KB_ID} 不存在：${kb.code} ${kb.msg || ''}；本次没有改动任何东西。`);
}
if (KB_NAME && kb.data.name !== KB_NAME) {
  fail(3, `knowledge base ${KB_ID} is named "${kb.data.name}", not "${KB_NAME}"; nothing was changed.\n`
    + `知识库 ${KB_ID} 的名字是 "${kb.data.name}"，不是 "${KB_NAME}"；本次没有改动任何东西。`);
}

const agent = readAgent(await api(`/ai1/agent/get?id=${AGENT_ID}`, { token }));
const existing = Array.isArray(agent.knowledgeBaseIds) ? agent.knowledgeBaseIds.map(Number) : [];
const kbId = Number(KB_ID);

if (existing.includes(kbId)) {
  console.log(JSON.stringify({
    host: HOST, agentId: Number(AGENT_ID), knowledgeBaseId: kbId,
    knowledgeBaseName: kb.data.name, knowledgeBaseIds: existing, changed: false
  }, null, 2));
  process.exit(0);
}
if (existing.length > 0) {
  fail(6, `agent ${AGENT_ID} is already bound to [${existing.join(', ')}], which does not include ${kbId}.\n`
    + `This is treated as a conflict, not an overwrite: clear the binding in the console first if it should change.\n`
    + `助手 ${AGENT_ID} 已绑定 [${existing.join(', ')}]，其中不含 ${kbId}。这是**冲突**、不是该覆盖的东西：\n`
    + `若确实要换，请先在控制台里清掉原有绑定。`);
}

const update = await api('/ai1/agent/update', { method: 'PUT', token, body: {
  id: Number(AGENT_ID),
  name: agent.name,
  introduction: agent.introduction,
  providerId: agent.providerId,
  modelId: agent.modelId,
  systemPrompt: agent.systemPrompt,
  knowledgeBaseIds: [kbId],
  mcpIds: agent.mcpIds,
  skillIds: agent.skillIds
} });
if (update.code !== 0) {
  fail(4, `agent update(${AGENT_ID}) -> ${update.code}: ${update.msg}\n更新助手(${AGENT_ID}) 失败 -> ${update.code}：${update.msg}`);
}

// Read back, so "bound" is a reading and not the update call's own word.
// 回读一次 —— 「已绑定」是一条读数，不是更新接口自己的说法。
const after = readAgent(await api(`/ai1/agent/get?id=${AGENT_ID}`, { token }));
const afterIds = Array.isArray(after.knowledgeBaseIds) ? after.knowledgeBaseIds.map(Number) : [];
if (!afterIds.includes(kbId)) {
  fail(7, `read-back after update does not list ${kbId}: [${afterIds.join(', ')}]\n`
    + `更新后回读没有 ${kbId}：[${afterIds.join(', ')}]`);
}

console.log(JSON.stringify({
  host: HOST, agentId: Number(AGENT_ID), knowledgeBaseId: kbId,
  knowledgeBaseName: kb.data.name, knowledgeBaseIds: afterIds, changed: true
}, null, 2));
