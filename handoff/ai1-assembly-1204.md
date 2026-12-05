# AI1 assembly gaps #2 and #4 — embedding from the environment, and an idempotent assistant binding / AI1 装配缺口 #2 与 #4：嵌入走环境变量，助手绑定幂等

**Status.** Executed 2026-12-04 on branch `claude/ai1-assembly-1204`, worktree
`.claude/worktrees/ai1-assembly-1204`, cut from `origin/main` `3b7e324b17`. Local commits only: nothing
pushed, merged or tagged. No backend Java and no contract was changed. Source of the gap list:
`handoff/ai1-p0-acceptance-1203.md` §2, items #2 and #4.

---

# English

## 1. What changed

| File | Change |
|---|---|
| `scripts/seed-ai1-embedding-model.mjs` | Taken verbatim from `ai1-embedding-main-1204` (`0e4920c53a`; the same 197-line blob as `ai1-embedding-setup-1203` `bbc3ea2e`), then one addition: optional `AI1_EMBEDDING_DIMENSIONS`. When set, the probe's dimension must equal it or nothing is written. |
| `scripts/bind-ai1-console-assistant-kb.mjs` | **New.** Binds one knowledge base to agent 9001 through the host's admin API. Idempotent no-op when already bound; refuses a different binding; refuses a missing KB or missing agent; reads the binding back after the update. |
| `scripts/bind-ai1-console-assistant-kb.test.mjs` | **New.** 8 contract tests against a fake host. |
| `scripts/seed-ai1-embedding-model.test.mjs` | **New.** 5 contract tests against a fake endpoint + fake host. |
| `scripts/run-server.sh` | Optional assembly: with all three `AI1_EMBEDDING_*` variables it starts the JVM in the background, waits for `/actuator/health`, seeds, optionally binds, then waits on the JVM. With none of them, the launch is the old `exec` — byte for byte. A partial set exits 2 before the JVM starts. |
| `keelbase-docs/KEELBASE-DEV.md` / `.zh-CN.md` | New "Embedding, and the console assistant's knowledge base (optional)" section with the variable table and the deployed-container steps; the "not covered" note now points at it. |
| `deploy/demo-ecs/README.md` / `.zh-CN.md` | New short "Knowledge bases (the semantic path)" subsection with the two one-off commands. |
| `README.md` / `README.zh-CN.md` | The "semantic path unexercised" bullet now says the run recipe takes `AI1_EMBEDDING_*`; the recorded reading still excludes it. |
| `sql/keelbase-assistant-agent.sql` | Comment only: says the assistant is seeded with no KB and names the binding script. No statement changed; `check-seed-list.mjs` still green. |

## 2. Configuration keys and default behaviour

| Key | Required | Default | What it does |
|---|---|---|---|
| `AI1_EMBEDDING_BASE_URL` | all three together | none | OpenAI-compatible endpoint; a bare origin gains `/v1` |
| `AI1_EMBEDDING_API_KEY` | " | none | endpoint key; inherited through the environment, never in argv or the repository |
| `AI1_EMBEDDING_MODEL` | " | none | model id served by the endpoint |
| `AI1_EMBEDDING_DIMENSIONS` | no | unset (no check) | expected vector size; a mismatch stops before login and before any write |
| `AI1_EMBEDDING_PROVIDER_NAME` / `AI1_EMBEDDING_MODEL_NAME` | no | `Embedding · <model>` / `<model>` | display names |
| `AI1_ASSISTANT_KB_ID` | no | unset (no binding) | binds this KB to agent 9001 after the seed |
| `AI1_ASSISTANT_AGENT_ID` | no | `9001` | the seeded console assistant |
| `AI1_ASSISTANT_KB_NAME` | no | unset | if set, the KB's name must match, else the binding is refused |
| `KEELBASE_ADMIN_PASS` | with either step | none | admin login for the two scripts |
| `AI1_STARTUP_TIMEOUT_SECONDS` | no | `300` | how long `run-server.sh` waits for `/actuator/health` |

**Default behaviour, unchanged:** with none of the three embedding variables and no `AI1_ASSISTANT_KB_ID`,
`run-server.sh` still ends in `exec bash jdk25.sh java …`, so a caller's `$!` is still the JVM.

## 3. Idempotency readings

- `node --test scripts/bind-ai1-console-assistant-kb.test.mjs`: **8/8 pass**. The second run sends **no**
  update (fake host counts `updates.length === 1` after two runs) and prints `"changed": false`; a
  pre-existing different binding `[3]` yields exit 6 with zero updates; a KB that does not exist yields
  exit 3 with zero updates; an update that silently does not stick is caught by the read-back (exit 7).
- `node --test scripts/seed-ai1-embedding-model.test.mjs`: **5/5 pass**. First run creates provider and
  model once each; second run reuses both (`providerCreated=false`, `modelCreated=false`, same ids) and
  the create counters stay at 1; a missing variable stops before login; a dimension mismatch stops
  before login; a non-integer dimension exits 2.
- `bash -n scripts/run-server.sh`: syntax OK.
- Dry runs of the launch gate (with `KEELBASE_SKIP_RUNTIME_BYTES=1` because the worktree has no jar):
  partial embedding set → exit **2**; all three with no `KEELBASE_ADMIN_PASS` → exit **2**; only
  `AI1_ASSISTANT_KB_ID` with no password → exit **2**; all three plus password but no jar → the JVM exits,
  the wrapper reports "host exited before answering /actuator/health", exit **3**, no process left.
- `node scripts/check-path-refs.mjs`: 1064 references over 316 files, exit 0.
- `node scripts/check-seed-list.mjs`: 25 load / 2 separate / 10 skip, every SQL file classified, exit 0.

## 4. Remaining manual steps

1. **Create the knowledge base itself.** The seed creates a provider and a `type=1` model; it does not
   create a knowledge base or documents. Those remain operator work through the console or
   `/admin-api/ai1/knowledge/*`.
2. **Name the KB when binding.** `AI1_ASSISTANT_KB_ID` (optionally `AI1_ASSISTANT_KB_NAME`) is the
   confirmation of which corpus the assistant may answer from. The script will not choose one.
3. **If the assistant already holds a different binding, clear it first.** The script treats that as a
   conflict (exit 6) rather than overwriting an operator's binding.
4. **Container deployment.** `deploy/demo-ecs/` does not go through `run-server.sh`; run the two scripts
   against the deployed host with `HOST_URL` (documented in both READMEs and KEELBASE-DEV).

## 5. Not verified

- The orchestration path in `run-server.sh` was exercised only to its failure branches (no jar in this
  worktree). It has **not** been run against a real JVM, a real `/actuator/health`, or a real embedding
  endpoint.
- The two scripts were exercised against fake hosts only. No real admin login, no real provider row in a
  real database, no real KB binding.
- The deploy READMEs' example uses `demo2.keelbase.com.cn` as the host; nothing was run against it.

---

# 中文

## 一、改了什么

| 文件 | 改动 |
|---|---|
| `scripts/seed-ai1-embedding-model.mjs` | 从 `ai1-embedding-main-1204`（`0e4920c53a`；与 `ai1-embedding-setup-1203` 的 `bbc3ea2e` 是同一个 197 行 blob）原样取入，只加一处：可选 `AI1_EMBEDDING_DIMENSIONS`。给了就要求探测维度与它一致，否则什么都不写。 |
| `scripts/bind-ai1-console-assistant-kb.mjs` | **新增。** 经宿主 admin API 把一个知识库绑到 agent 9001。已绑同一个库是 no-op；另一组绑定拒绝；库或助手不存在拒绝；更新后回读一次。 |
| `scripts/bind-ai1-console-assistant-kb.test.mjs` | **新增。** 8 条契约测试，跑在假宿主上。 |
| `scripts/seed-ai1-embedding-model.test.mjs` | **新增。** 5 条契约测试，跑在假端点 + 假宿主上。 |
| `scripts/run-server.sh` | 可选装配：三个 `AI1_EMBEDDING_*` 都给了，就后台起 JVM、等 `/actuator/health`、种嵌入、按需绑定，再等 JVM。三个都没给，启动仍是原来的 `exec`，逐字节相同。只给一部分在 JVM 起来前 exit 2。 |
| `keelbase-docs/KEELBASE-DEV.md` / `.zh-CN.md` | 新增「嵌入，以及控制台助手的知识库（可选）」一节，含变量表与容器部署步骤；「未覆盖」那段改为指向它。 |
| `deploy/demo-ecs/README.md` / `.zh-CN.md` | 新增一小节「知识库（语义路径）」，写两条一次性命令。 |
| `README.md` / `README.zh-CN.md` | 「语义路径未跑过」那条改为：起栈配方接受 `AI1_EMBEDDING_*`；此处记录的读数仍不含那一步。 |
| `sql/keelbase-assistant-agent.sql` | 只改注释：说明助手种下时不挂知识库，并点名绑定脚本。没有改语句；`check-seed-list.mjs` 仍绿。 |

## 二、配置键与默认行为

| 键 | 是否必须 | 默认 | 作用 |
|---|---|---|---|
| `AI1_EMBEDDING_BASE_URL` | 三者同给 | 无 | OpenAI 兼容端点；裸地址补 `/v1` |
| `AI1_EMBEDDING_API_KEY` | 同上 | 无 | 端点密钥；经环境继承，不进 argv、不进仓 |
| `AI1_EMBEDDING_MODEL` | 同上 | 无 | 端点提供的模型标识 |
| `AI1_EMBEDDING_DIMENSIONS` | 否 | 未设（不校验） | 预期向量维度；对不上在登录前、写库前停下 |
| `AI1_EMBEDDING_PROVIDER_NAME` / `AI1_EMBEDDING_MODEL_NAME` | 否 | `Embedding · <model>` / `<model>` | 展示名 |
| `AI1_ASSISTANT_KB_ID` | 否 | 未设（不绑定） | 种完嵌入后把它绑到 agent 9001 |
| `AI1_ASSISTANT_AGENT_ID` | 否 | `9001` | 种下的控制台助手 |
| `AI1_ASSISTANT_KB_NAME` | 否 | 未设 | 给了就要求知识库名字一致，否则拒绝绑定 |
| `KEELBASE_ADMIN_PASS` | 任一步启用时 | 无 | 两条脚本的管理员登录 |
| `AI1_STARTUP_TIMEOUT_SECONDS` | 否 | `300` | `run-server.sh` 等 `/actuator/health` 的时长 |

**默认行为不变：** 三个嵌入变量与 `AI1_ASSISTANT_KB_ID` 都没给时，`run-server.sh` 仍以
`exec bash jdk25.sh java …` 收尾，故调用方的 `$!` 仍是 JVM。

## 三、幂等读数

- `node --test scripts/bind-ai1-console-assistant-kb.test.mjs`：**8/8 通过**。第二次运行**不发**更新
  （假宿主数到两次运行后 `updates.length === 1`），输出 `"changed": false`；助手已绑了另一组 `[3]`
  时 exit 6、零次更新；知识库不存在 exit 3、零次更新；更新「看似成功却没落」由回读抓到（exit 7）。
- `node --test scripts/seed-ai1-embedding-model.test.mjs`：**5/5 通过**。第一次各建一次 Provider 与模型；
  第二次两者都复用（`providerCreated=false`、`modelCreated=false`、id 相同），创建计数仍为 1；缺变量在登录前停；
  维度不符在登录前停；维度非整数 exit 2。
- `bash -n scripts/run-server.sh`：语法 OK。
- 启动闸干跑（因本 worktree 无 jar，带 `KEELBASE_SKIP_RUNTIME_BYTES=1`）：嵌入只给一部分 → exit **2**；
  三个都给但没 `KEELBASE_ADMIN_PASS` → exit **2**；只给 `AI1_ASSISTANT_KB_ID`、没口令 → exit **2**；
  三个变量加口令但无 jar → JVM 退出，包装脚本报「宿主在应答 /actuator/health 之前就退出了」，exit **3**，
  没有残留进程。
- `node scripts/check-path-refs.mjs`：316 个文件 1064 处引用，exit 0。
- `node scripts/check-seed-list.mjs`：25 load / 2 separate / 10 skip，每份 SQL 已归类，exit 0。

## 四、剩余人工步骤

1. **知识库本身仍要操作员建。** 种子只建 Provider 与 `type=1` 模型，不建知识库与文档；那些仍走控制台或
   `/admin-api/ai1/knowledge/*`。
2. **绑定时要显式点名知识库。** `AI1_ASSISTANT_KB_ID`（可选加 `AI1_ASSISTANT_KB_NAME`）就是「助手能拿哪份
   语料回答」的确认；脚本不会自己挑一个。
3. **助手已绑别的库时先清掉。** 脚本按冲突处理（exit 6），不覆盖操作员的绑定。
4. **容器部署。** `deploy/demo-ecs/` 不经 `run-server.sh`；带 `HOST_URL` 对着已起的部署跑那两条脚本
   （两份 README 与 KEELBASE-DEV 都写了）。

## 五、未验证

- `run-server.sh` 的装配编排只跑到失败分支（本 worktree 无 jar）。**没有**对着真 JVM、真 `/actuator/health`、
  真嵌入端点跑过。
- 两条脚本只在假宿主上跑过。没有真管理员登录、没有在真库里落下 Provider 行、没有真的绑定知识库。
- 部署 README 的示例用 `demo2.keelbase.com.cn` 作宿主；没有对它跑过任何东西。
