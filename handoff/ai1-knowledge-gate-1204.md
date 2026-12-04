# AI1 knowledge gate — first cut and the runner's third result / AI1 知识库门禁：首版与 runner 的第三种结果

**Status.** Written 2026-12-04 on branch `claude/ai1-knowledge-gate-1204`, cut from `origin/main`
`3b7e324b17`. Local commit only; nothing pushed, merged or tagged. No product code, schema, seed or
container was changed. This closes the Vue-Pro side of assembly gap #5 in
`handoff/ai1-p0-acceptance-1203.md`: the real-stack suite had no knowledge scenario and
`scripts/gates.mjs` runs ai1 **unit** tests only (`ai1-tests`, `job: conformance`).

## 1. What changed

| File | Change |
|---|---|
| `scripts/run-ai1-knowledge-scenarios.mjs` | **New.** The gate: log in → resolve an embedding provider/model (create one, or reuse `AI1_EMBEDDING_MODEL_ID`) → `POST /ai1/knowledge/create` → two `document/create` → `document/vectorize-all` → `GET /ai1/knowledge/search?query=年假怎么算&topK=3`, asserting hit 0 is document A and carries this run's marker. Cleans up the KB (its `knowledge_base_<id>` vector table goes with it) and, when it created them, the provider/model. |
| `scripts/run-all-scenarios.sh` | Records a gate's **exit 2** as SKIP, with the reason taken from the gate's own `SKIP ` line, into the per-gate output and the summary; it is neither a pass nor a failure. Header, `ORDER` (the gate is last, after `run-model-loop`) and the round bookkeeping all updated. |
| `scripts/run-all-scenarios.test.mjs` | **New.** Fixture with a copied runner and three fake gates (green / self-skipping / red): exit 2 lands as `SKIP … — <reason>` while the run still exits 0; a red gate is still counted as `FAIL`. |

## 2. The SKIP condition, exactly

The gate checks the embedding prerequisite **before** anything else and exits **2 — cannot decide** when
neither shape is configured:

- `AI1_EMBEDDING_BASE_URL` + `AI1_EMBEDDING_API_KEY` + `AI1_EMBEDDING_MODEL` — the gate creates a
  provider and a `type=1` model through the host's own APIs and removes both afterwards; or
- `AI1_EMBEDDING_MODEL_ID` — an existing, enabled `type=1` row; the gate reads it and leaves it, and its
  provider, in place.

Two further SKIPs use the same exit: `AI1_EMBEDDING_MODEL_ID` unreadable, or pointing at a row that is
not an enabled `type=1` model. It prints one line:

```
SKIP  没有嵌入模型可用 —— 给 AI1_EMBEDDING_BASE_URL + AI1_EMBEDDING_API_KEY + AI1_EMBEDDING_MODEL（本门经宿主 API 自建 provider/model），或给 AI1_EMBEDDING_MODEL_ID 指向一行已存在且开启的 type=1 模型；缺前置时本门退出 2（判不了），不判绿
READING embedding=not-configured
```

A missing **stack** is not a skip: `/app/capabilities` not 200 is exit 1 with the usual
`start the host first:` line. Exit codes: 0 green, 1 an assertion failed (or no stack), 2 cannot decide.

## 3. Readings taken 2026-12-04 (local, 12:52–13:0x +08)

| Check | Reading |
|---|---|
| `bash -n scripts/run-all-scenarios.sh` | OK |
| `node --check` on both new files | OK |
| `node --test scripts/run-all-scenarios.test.mjs` | **2 pass, 0 fail** (2.3 s) |
| Gate, no `AI1_EMBEDDING_*` | exit **2**; the `SKIP` line above + `READING embedding=not-configured` |
| Gate, `AI1_EMBEDDING_MODEL_ID=1`, `HOST_URL=http://127.0.0.1:48199` (closed) | exit **1**: `FAIL 宿主在跑（/app/capabilities 200） — expected [200], got [0]`, then `start the host first:` |
| `bash scripts/run-all-scenarios.sh --list` | 45 gates; the new gate is #31, after `run-model-loop-scenarios.mjs` |
| Full run, closed host, logs kept | exit 1; **0 passed / 43 failed / 2 skipped** (5 m 12 s, final code). The knowledge gate printed SKIP in its own block and in the summary: `SKIP  run-ai1-knowledge-scenarios.mjs  —  没有嵌入模型可用 …`; `readings.txt` holds `run-ai1-knowledge-scenarios.mjs<TAB>READING embedding=not-configured`. Logs: `D:/Rain6fish/tmp/kb-gate-1204/` |
| Containers | none started; `docker ps -a` before and after identical (8 rows: `n5rd-*`, `cl18-*`, `rsv1109-*` exited; `keelbase-yudao-pg` / `keelbase-yudao-cache` up, both belong to another session) |

## 4. What was NOT run

The **green path** — KB create through search — has no reading yet. It needs a live host and an
embedding endpoint, and on this machine `docker run` / `exec` are refused by the nightly guard between
05:00 and 19:00 for a bypass-permissions session (2026-12-04 reading), so no stack was started this
session. Reproduce after 19:00 or from a session that may start containers:

```bash
PG_CONTAINER=ai1kg-pg REDIS_CONTAINER=ai1kg-redis PG_PORT=39895 REDIS_PORT=39896 PG_DB=ai1kg \
  HOST_PORT=48195 bash scripts/bootstrap-gates-datastore.sh
STUB_PORT=48193 node D:/Rain6fish/tmp/ai1-p0-1203/embed-stub.mjs &        # outside the repo
PG_PORT=39895 PG_DB=ai1kg REDIS_PORT=39896 PORT=48195 KEELBASE_SKIP_RUNTIME_BYTES=1 \
  bash scripts/run-server.sh &
HOST_URL=http://127.0.0.1:48195 PG_CONTAINER=ai1kg-pg PG_DB=ai1kg \
  AI1_EMBEDDING_BASE_URL=http://127.0.0.1:48193/v1 AI1_EMBEDDING_API_KEY=stub AI1_EMBEDDING_MODEL=stub \
  node scripts/run-ai1-knowledge-scenarios.mjs
# cleanup
docker rm -f ai1kg-pg ai1kg-redis
```

The host jar at `yudao-server/target/yudao-server.jar` was built at `fd0e450e33`; `git log 3b7e324b17..fd0e450e33`
over the ai1 module is empty, so it matches this branch's knowledge code. The stub proves the pgvector
path only — a reading against it is not a reading against a production embedding provider.

## 5. Wiring advice for `scripts/gates.mjs` (suggestion only — nothing implemented)

First, a naming correction: there is no `scripts/gates.mjs` in the `KeelBase` repository (its tree carries
`Server-NestJS`, `Web-Admin-*`, `Front-Flutter`, no `scripts/`). The file the acceptance names —
`scripts/gates.mjs:328-342`, the `ai1-tests` entry that runs `-Dtest=cn.iocoder.yudao.module.ai1.**.*Test` —
is **Vue-Pro's own**. The advice below is for that file; it is not applied here.

1. **Entry shape.** Add a sibling to `ai1-tests`:

   ```js
   { id: 'ai1-knowledge', job: 'real-stack-gates', prereq: 'ai1-embedding',
     undecidedExitCode: 2,
     cmd: ['node', 'scripts/run-ai1-knowledge-scenarios.mjs'] },
   ```

   `undecidedExitCode: 2` reuses the mechanism `runtime-pin-bytes` already uses: "cannot decide" is
   recorded as not verified, and `--require-all` still turns it red (exit 2). Without the declaration the
   gate's honest skip would be recorded as a failed assertion.
2. **A `prereq` class, not just the gate's own check.** Add `ai1-embedding` to the prerequisite table so
   the runner can SKIP **before** spawning, with `detail` + `fix` like the other classes (`stack`,
   `built`, ...). Condition: `AI1_EMBEDDING_MODEL_ID` set, or all three of `AI1_EMBEDDING_BASE_URL` /
   `AI1_EMBEDDING_API_KEY` / `AI1_EMBEDDING_MODEL` set. The gate keeps its own check as defence in depth
   (it must be safe to run by hand), and the two conditions must stay word-for-word in sync — a drift
   here would make `--list` claim a gate will run that then skips.
3. **Key handling.** Pass the embedding variables through the environment; do not add them, or their
   values, to the manifest or to any committed file. `gates.mjs` already spreads `gate.env` — leave the
   key out of `env` and read it from the caller's environment.
4. **CI, the constraint that decides the timing.** `scripts/gates.test.mjs` asserts **both directions**:
   every entry in `gates.mjs` is a `run:` step in `.github/workflows/ci.yml`, and every CI step is an
   entry. So adding the entry above without a CI step turns `gates.test.mjs` red. CI's `real-stack-gates`
   job runs seven named scenario gates and has **no** embedding endpoint; adding the knowledge gate there
   means also running a deterministic stub in CI and pointing `AI1_EMBEDDING_*` at it — a committed
   helper, since the one used for the 2026-12-03 acceptance lives outside the repository. Until that
   step exists, the gate should stay out of `gates.mjs` and CI, and be reached through
   `bash scripts/run-all-scenarios.sh` (which already discovers it).
5. **One source of order.** `run-all-scenarios.sh`'s `ORDER` already lists the gate last (it needs an
   external endpoint, the same reason `run-model-loop` is last). If it is later added to `gates.mjs`,
   keep the basename identical in all three places (`ORDER`, `gates.mjs`, the CI `run:` line) — the
   cross-checks match by name, and a rename in one place reads as a missing gate in the other.

---

# 中文

## 一、改了什么

| 文件 | 改动 |
|---|---|
| `scripts/run-ai1-knowledge-scenarios.mjs` | **新增。** 门禁本体：登录 → 取得嵌入 provider/model（自建，或沿用 `AI1_EMBEDDING_MODEL_ID`）→ `POST /ai1/knowledge/create` → 两次 `document/create` → `document/vectorize-all` → `GET /ai1/knowledge/search?query=年假怎么算&topK=3`，断言第 0 条命中是文档 A 且带本轮标记。收尾删知识库（连带 `knowledge_base_<id>` 向量表），自建的 provider/model 一并拆掉。 |
| `scripts/run-all-scenarios.sh` | 把门的 **exit 2** 记为 SKIP：原因取门自己打印的 `SKIP ` 行，写进逐门输出与汇总；既不算通过、也不算失败。文件头、`ORDER`（本门排在最后，接在 `run-model-loop` 之后）与轮次记账同步更新。 |
| `scripts/run-all-scenarios.test.mjs` | **新增。** 夹具是 runner 副本 + 三道假门（绿 / 自报 SKIP / 红）：exit 2 记为 `SKIP … — <原因>` 且整轮仍 exit 0；红门照旧记 `FAIL`。 |

## 二、SKIP 条件（原文）

门在任何请求之前先查嵌入前置，两种给法都没有时退出 **2 —— 判不了**：

- `AI1_EMBEDDING_BASE_URL` + `AI1_EMBEDDING_API_KEY` + `AI1_EMBEDDING_MODEL` —— 门经宿主自己的 API 建 provider 与 `type=1` 模型，跑完两者都拆；或
- `AI1_EMBEDDING_MODEL_ID` —— 一行已存在、已开启的 `type=1` 模型；门只读它，不动它和它的 provider。

另有两种情况同样用这个退出码：`AI1_EMBEDDING_MODEL_ID` 读不出来，或指向的不是启用中的 `type=1` 模型。它打印一行：

```
SKIP  没有嵌入模型可用 —— 给 AI1_EMBEDDING_BASE_URL + AI1_EMBEDDING_API_KEY + AI1_EMBEDDING_MODEL（本门经宿主 API 自建 provider/model），或给 AI1_EMBEDDING_MODEL_ID 指向一行已存在且开启的 type=1 模型；缺前置时本门退出 2（判不了），不判绿
READING embedding=not-configured
```

**缺宿主不是跳过**：`/app/capabilities` 不是 200 就是 exit 1，照旧打印 `start the host first:`。退出码：0 通过；1 断言失败（或宿主没在跑）；2 判不了。

## 三、2026-12-04 取的读数（本机 12:52–13:0x +08）

| 检查 | 读数 |
|---|---|
| `bash -n scripts/run-all-scenarios.sh` | 通过 |
| 两个新文件的 `node --check` | 通过 |
| `node --test scripts/run-all-scenarios.test.mjs` | **2 通过 / 0 失败**（2.3 秒） |
| 门，无 `AI1_EMBEDDING_*` | exit **2**；上面那行 `SKIP` + `READING embedding=not-configured` |
| 门，`AI1_EMBEDDING_MODEL_ID=1`、`HOST_URL=http://127.0.0.1:48199`（关着） | exit **1**：`FAIL 宿主在跑（/app/capabilities 200） — expected [200], got [0]`，随后 `start the host first:` |
| `bash scripts/run-all-scenarios.sh --list` | 45 道门；本门第 31 位，接在 `run-model-loop-scenarios.mjs` 之后 |
| 全量干跑（宿主关闭，日志保留） | exit 1；**0 passed / 43 failed / 2 skipped**（5 分 12 秒，最终代码）。本门在逐门输出与汇总里都打 SKIP：`SKIP  run-ai1-knowledge-scenarios.mjs  —  没有嵌入模型可用 …`；`readings.txt` 里是 `run-ai1-knowledge-scenarios.mjs<TAB>READING embedding=not-configured`。日志：`D:/Rain6fish/tmp/kb-gate-1204/` |
| 容器 | 未启任何容器；跑前跑后 `docker ps -a` 相同（8 行：`n5rd-*`、`cl18-*`、`rsv1109-*` 已退出；`keelbase-yudao-pg` / `keelbase-yudao-cache` 在跑，属别的会话） |

## 四、没跑的部分

**绿路径**（建库到检索）还没有读数。它要活的宿主与一个嵌入端点，而本机对 bypass 权限会话在 05:00–19:00 由夜间守卫拒绝 `docker run` / `exec`（2026-12-04 读数），故本轮没有起栈。19:00 之后、或由允许起容器的会话来复现：

```bash
PG_CONTAINER=ai1kg-pg REDIS_CONTAINER=ai1kg-redis PG_PORT=39895 REDIS_PORT=39896 PG_DB=ai1kg \
  HOST_PORT=48195 bash scripts/bootstrap-gates-datastore.sh
STUB_PORT=48193 node D:/Rain6fish/tmp/ai1-p0-1203/embed-stub.mjs &        # 仓外
PG_PORT=39895 PG_DB=ai1kg REDIS_PORT=39896 PORT=48195 KEELBASE_SKIP_RUNTIME_BYTES=1 \
  bash scripts/run-server.sh &
HOST_URL=http://127.0.0.1:48195 PG_CONTAINER=ai1kg-pg PG_DB=ai1kg \
  AI1_EMBEDDING_BASE_URL=http://127.0.0.1:48193/v1 AI1_EMBEDDING_API_KEY=stub AI1_EMBEDDING_MODEL=stub \
  node scripts/run-ai1-knowledge-scenarios.mjs
# 收尾
docker rm -f ai1kg-pg ai1kg-redis
```

宿主 jar（`yudao-server/target/yudao-server.jar`）建于 `fd0e450e33`；`git log 3b7e324b17..fd0e450e33` 在 ai1 模块下为空，故它与本分支的知识库代码一致。stub 只证 pgvector 那条路 —— 拿它测出的读数**不是**生产嵌入 provider 的读数。

## 五、`scripts/gates.mjs` 接线建议（只建议，未实现）

先纠一个名字：`KeelBase` 仓里**没有** `scripts/gates.mjs`（它的树是 `Server-NestJS`、`Web-Admin-*`、`Front-Flutter`，没有 `scripts/`）。验收所指 `scripts/gates.mjs:328-342` 那个只跑
`-Dtest=cn.iocoder.yudao.module.ai1.**.*Test` 的 `ai1-tests` 条目，在 **Vue-Pro 自己的** `scripts/gates.mjs` 里。以下建议针对那个文件，**本会话未改它**。

1. **条目形状。** 在 `ai1-tests` 旁边加：

   ```js
   { id: 'ai1-knowledge', job: 'real-stack-gates', prereq: 'ai1-embedding',
     undecidedExitCode: 2,
     cmd: ['node', 'scripts/run-ai1-knowledge-scenarios.mjs'] },
   ```

   `undecidedExitCode: 2` 用的是 `runtime-pin-bytes` 已经在用的机制：判不了记为**未核验**，而 `--require-all` 照样红（exit 2）。不声明它，门那句诚实的跳过会被记成断言失败。
2. **加一个 `prereq` 类，而非只靠门自己查。** 把 `ai1-embedding` 加进前置表，runner 就能在 spawn **之前** SKIP，并给出 `detail` + `fix`（与 `stack`、`built` 等一致）。条件：`AI1_EMBEDDING_MODEL_ID` 有值，或 `AI1_EMBEDDING_BASE_URL` / `AI1_EMBEDDING_API_KEY` / `AI1_EMBEDDING_MODEL` 三者齐。门保留自己的检查作纵深（手动跑也必须安全），两处条件要**逐字同义**——这里一漂，`--list` 会宣称有的门跑起来却自己跳过。
3. **密钥处理。** 嵌入变量走环境传入；不要把它们或它们的值写进清单或任何入库文件。`gates.mjs` 本来就会展开 `gate.env` —— 密钥不要放进 `env`，从调用方环境读。
4. **CI：决定时机的那个约束。** `scripts/gates.test.mjs` 是**双向**断言：`gates.mjs` 里的每个条目都得是 `.github/workflows/ci.yml` 里的一条 `run:`，CI 的每一步也得有条目。故只加条目、不加 CI 步骤，`gates.test.mjs` 就红。CI 的 `real-stack-gates` job 跑七道具名场景门，**没有**嵌入端点；要把它加进 CI，就得同时让 CI 跑一个确定性 stub 并把 `AI1_EMBEDDING_*` 指过去——而且得是**入库的** helper，因为 2026-12-03 验收用的 stub 在仓外。那一步存在之前，本门应留在 `gates.mjs` 与 CI 之外，由 `bash scripts/run-all-scenarios.sh`（已经自动发现它）覆盖。
5. **顺序只留一处。** `run-all-scenarios.sh` 的 `ORDER` 已把本门排在最后（它要外部端点，与 `run-model-loop` 排最后同理）。将来若加进 `gates.mjs`，三处（`ORDER`、`gates.mjs`、CI 的 `run:` 行）保持**同一 basename**——交叉检查按名字配，一处改名，另一处就表现为「少了一道门」。

---

# Green-run addendum, 2026-12-04 20:45 / 绿路径追加，2026-12-04 20:45

## Green run (scheduled task `ai1-knowledge-green-1204`)

**Green.** Host at `127.0.0.1:48195` pointing at `ai1kg` (PG `39895`, Redis `39896`), embeddings pointed at
a deterministic 1024-dim stub at `127.0.0.1:48193`. The gate ran green:

```
13 ok / 0 failed
READING kbCreated=1 bothDocsVectorized=1 hitAt0IsDocA=1
exit 0
```

Hit 0 is document A and carries this run's marker; `vectorize-all` was 2/0; the KB and its vector table
were removed at cleanup.

**Environment.** `docker ps -a` before: 8 containers, no `ai1kg-*`. Bootstrap: exit 0, **212 tables**,
master storage id = 4. The host jar was copied from the main checkout
(`D:/Rain6fish/KeelBase-Vue-Pro/yudao-server/target/yudao-server.jar`, file mtime **2026-12-02 08:32:19
+08**, 548,814,788 bytes, Java 25 / Spring Boot 4.1.0). The tenant-B handoff's claim that it was built at
`fd0e450e33` is contradicted by that mtime (the commit is dated 2026-12-02 23:30), so the exact commit is
unconfirmed; what is certain is that it is **not** a build of this branch (`9785d9ac18`).
`KEELBASE_SKIP_RUNTIME_BYTES=1` was used, so this reading does not claim the published runtime bytes ran.

**Tenant B (separate gate, red).** `run-ai1-tenant-b-scenarios.mjs` exited **1** with `26 ok / 2 failed`:
`getB=ok` rather than `row-level`, because `/ai1/knowledge/get` returns `{"code":0,"data":null}` for
tenant B while `/search` returns `1041002000`. A controlled probe confirmed `data:null` and that tenant 1
still reads the row. Every leak-relevant reading passed (search row-level, pages 0, header-check 403, SQL B
rows 0), so A5 is evidenced; the gate's `/get` expectation is what fails. Full readings:
`D:/Rain6fish/handoff/ai1-tenant-b-run-1204.md`.

**Cleanup.** Host process and stub stopped; `ai1kg-pg` / `ai1kg-redis` removed; `docker ps -a` back to the
8-row baseline. No product code changed; nothing pushed, merged or tagged.

## 绿路径（定时任务 `ai1-knowledge-green-1204`）

**绿。** 宿主在 `127.0.0.1:48195` 指向 `ai1kg`（PG `39895`、Redis `39896`），嵌入指向 `127.0.0.1:48193` 的
确定性 1024 维 stub。本门跑绿：

```
13 ok / 0 failed
READING kbCreated=1 bothDocsVectorized=1 hitAt0IsDocA=1
exit 0
```

第 0 条命中文档 A 且带本轮标记；`vectorize-all` 为 2/0；收尾删掉了知识库及其向量表。

**环境。** `docker ps -a` 跑前 8 个容器、无 `ai1kg-*`。灌库 exit 0、**212 张表**、主存储 id = 4。宿主 jar 拷自
主检出（`D:/Rain6fish/KeelBase-Vue-Pro/yudao-server/target/yudao-server.jar`，文件 mtime **2026-12-02
08:32:19 +08**、548,814,788 字节、Java 25 / Spring Boot 4.1.0）。租户 B 交接件称它建自 `fd0e450e33`，与
mtime 矛盾（该提交时间为 2026-12-02 23:30），故确切提交无法确认；能确定的是它**不是**本分支
（`9785d9ac18`）的构建。本次用了 `KEELBASE_SKIP_RUNTIME_BYTES=1`，故读数不主张「跑的是发布版字节」。

**租户 B（另一道门，红）。** `run-ai1-tenant-b-scenarios.mjs` exit **1**、`26 ok / 2 failed`：
`getB=ok` 而非 `row-level`，因 `/ai1/knowledge/get` 对 tenant-B 返回 `{"code":0,"data":null}`，而 `/search`
返回 `1041002000`。受控探针确认 `data:null`，且 tenant-1 仍读得到该行。所有与泄漏相关的读数均通过
（search 为 row-level、两处分页 0、头校验 403、SQL B 行 0），故 A5 有证据；失败的是门对 `/get` 的期望。完整
读数见 `D:/Rain6fish/handoff/ai1-tenant-b-run-1204.md`。

**收尾。** 宿主进程与 stub 已停；`ai1kg-pg` / `ai1kg-redis` 已删；`docker ps -a` 恢复 8 行基线。未改产品代码，
未推送、未合并、未打 tag。
