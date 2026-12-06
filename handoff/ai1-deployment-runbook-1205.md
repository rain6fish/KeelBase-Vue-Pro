# AI1 knowledge base — deployment and acceptance runbook / AI1 知识库部署与验收 runbook

**Status / 状态.** Written 2026-12-05 (+08) against `KeelBase-Vue-Pro` `main` `01c71498c6` — the
merge that made the tenant-B gate read `/get` against its own contract. The checkout used for line
numbers is `ab8a52ab` (two later commits add the S4 customer-environment compose; no AI1 file changed
between the two). This file is a **runbook**: it prescribes steps and readings. It records **no new
run**; every reading quoted below is either a code fact or is attributed to the hand-off that took it.
No code, schema, seed, branch, container or environment variable was changed; the file itself is
kept as a local commit under `KeelBase-Vue-Pro/handoff/` (not pushed).

**Revision 2026-12-05 18:45 (+08).** §2.2 and §5.3 were brought up to `d08f8a41` / `aa9a0752`: the
stub is committed (`f2328fc245`), the gate is an ordinary `real-stack-gates` gate, and `LOCAL_ONLY` is
empty. The line references in those two sections were re-read at `aa9a0752`. Every other section, and
every reading it quotes, is unchanged.

**Revision 2026-12-06 (+08).** §9 was added: the host-UI build and deployment step
(`scripts/build-host-ui.sh`, the 11 patches, the artefact path, serving, acceptance and
troubleshooting). The old §9 (cleanup) moved to §10 with its text unchanged; no other section or
reading changed.

**本文件是 runbook，不是验收记录。** 2026-12-05（+08）写于 `KeelBase-Vue-Pro` `main` `01c71498c6`
（使租户 B 门按 `/get` 自身契约判读的那次合并）。行号取自检出 `ab8a52ab`（其后两笔只并入 S4 客户环境
compose，AI1 文件未变）。本文只规定步骤与判据，**没有新跑任何一次**；引用的读数要么是代码事实，要么注明
出自哪份交接件。未改代码、schema、种子、分支、容器或环境变量；本文件本身已作为本地提交进
`KeelBase-Vue-Pro/handoff/`（未推送、未合并、未打 tag）。

**修订 2026-12-05 18:45（+08）。** §2.2 与 §5.3 已对齐 `d08f8a41` / `aa9a0752`：stub 已入库
（`f2328fc245`），该门是普通的 `real-stack-gates` 门，`LOCAL_ONLY` 已空。这两节的行号在 `aa9a0752`
上重取。其余各节与它们引用的读数均未改动。

**修订 2026-12-06（+08）。** 新增 §9：宿主 UI 的构建与部署步骤（`scripts/build-host-ui.sh`、11 份补丁、
产物路径、服务方式、验收与排查）。原 §9 收尾顺延为 §10，文字未改。其余各节与读数未动。

**Evidence sources / 证据来源.**

- `KeelBase-Vue-Pro/handoff/ai1-p0-acceptance-1203.md` — first P0 reading, A1–A6, gap list.
- `D:/Rain6fish/handoff/ai1-closeout-1205.md` — per-item status after the merges.
- `D:/Rain6fish/handoff/ai1-real-provider-acceptance-1205.md` — real-provider configuration,
  acceptance path C1–C4, wording boundary.
- Code paths cited inline below.

---

# English

## 0. What this runbook covers

It takes an implementer from an empty checkout to a knowledge base that can be created, vectorised,
searched, bound to the console assistant, and checked by two live gates. It also states what may and
may not be claimed after each kind of run.

Out of scope: UI rendering of the empty-state patch (verified in a browser separately,
`handoff/ai1-empty-state-verify-1205.md`), CI wiring of the knowledge gate, and any change to the
product code.

## 1. Prerequisites

### 1.1 Checkout and artefact

| Item | Requirement | How to read it |
|---|---|---|
| Repository | `D:/Rain6fish/KeelBase-Vue-Pro`, baseline `01c71498c6` or a descendant | `git rev-parse HEAD` |
| Host jar | `yudao-server/target/yudao-server.jar` exists | `ls -l yudao-server/target/yudao-server.jar`; the script hard-codes this path at `scripts/run-server.sh:84` |
| JDK | 25; `scripts/run-server.sh` launches through `scripts/jdk25.sh` (`:155-158`) | the script fails loudly if JDK 25 is absent |
| Node | 18+ (`fetch`, `AbortSignal.timeout`); gates and seed are plain `.mjs` | `node --version` |
| Docker | running engine; `bootstrap-gates-datastore.sh` starts the two containers | `docker info` |

If `KEELBASE_SKIP_RUNTIME_BYTES=1` is used, the run may **not** claim the published runtime bytes ran
(`scripts/run-server.sh:86-103`). Record that switch in the evidence.

### 1.2 Datastore (PostgreSQL + pgvector and Redis)

Use a **throwaway** datastore and host. The bootstrap script seeds the upstream schema, every `load`
line of `deploy/demo-ecs/seed-manifest.txt` (including `sql/keelbase-ai1.sql`,
`sql/keelbase-assistant-agent.sql` and `sql/keelbase-ai1-permissions.sql`;
`deploy/demo-ecs/seed-manifest.txt:50-68`), then `sql/keelbase-bpm.sql` and `sql/keelbase-fms.sql`
(`scripts/bootstrap-gates-datastore.sh:11-20`).

```bash
cd D:/Rain6fish/KeelBase-Vue-Pro

PG_CONTAINER=ai1rb-pg REDIS_CONTAINER=ai1rb-redis \
PG_PORT=39891 REDIS_PORT=39892 PG_DB=ai1rb HOST_PORT=48190 \
bash scripts/bootstrap-gates-datastore.sh
```

Defaults and overrides (`scripts/bootstrap-gates-datastore.sh:77-87`):

| Variable | Default | Meaning |
|---|---|---|
| `PG_CONTAINER` | `gates-pg` | PostgreSQL container name; the gates address it by name |
| `REDIS_CONTAINER` | `gates-redis` | Redis container name |
| `PG_PORT` | `39871` | host port for PostgreSQL |
| `REDIS_PORT` | `39872` | host port for Redis |
| `PG_DB` | `gates` | database name |
| `PG_USER` / `PG_PASSWORD` | `root` / `password` | **the gates hard-code these** (`scripts/run-ai1-knowledge-scenarios.mjs:82-83`) |
| `HOST_PORT` | `48171` | host port written into the file-storage origin |
| `PG_IMAGE` | `pgvector/pgvector:pg17` | image |

`--reset` drops the schema and reloads (destructive); `--force` removes and recreates containers that
carry another owner's name. Neither is needed on an empty machine.

The script prints the exact host line at the end (`:295-302`). **Pass all four of `PG_PORT`, `PG_DB`,
`REDIS_PORT`, `PORT` to the host**; `run-server.sh` defaults to `54329` / `56389`
(`scripts/run-server.sh:34-40`), which will not match the bootstrap defaults.

Port hygiene: pick a block no other session uses. The examples here use `39891/39892` for the
datastore and `48190` for the host; the stub uses `48193`. Avoid the ranges already claimed by other
stacks (for example `39895/39896`, `48193`, `48195` in earlier tenant-B runs).

### 1.3 Administrator credentials

The gates sign in as `admin`. `KEELBASE_ADMIN_PASS` wins outright; otherwise the gate reads the
bcrypt hash from `system_users` and maps it to one of the two seed states — `Admin@2026$KeelBase`
(fresh seed) or `admin123` (upstream default) (`scripts/admin-credential.mjs:32-72`). A hash in
neither state stops the gate; that is a real signal, not a reason to guess.

For `run-server.sh` assembly, `KEELBASE_ADMIN_PASS` is mandatory whenever embedding assembly or
assistant binding is requested (`scripts/run-server.sh:147-153`).

## 2. Embedding assembly

### 2.1 What the host needs

`run-server.sh` recognises exactly three required variables (`:126-142`):

| Variable | Required | Meaning |
|---|---|---|
| `AI1_EMBEDDING_BASE_URL` | yes | OpenAI **base** URL; a bare origin gains `/v1` (`scripts/seed-ai1-embedding-model.mjs:83-93`) |
| `AI1_EMBEDDING_API_KEY` | yes | sent as `Authorization: Bearer` |
| `AI1_EMBEDDING_MODEL` | yes | the provider's exact model identifier |
| `AI1_EMBEDDING_DIMENSIONS` | no | probe guard only; mismatch exits 3; **not stored** |
| `AI1_EMBEDDING_PROVIDER_NAME` | no | provider row name; default `Embedding · <model>` |
| `AI1_EMBEDDING_MODEL_NAME` | no | display name; default the model id |
| `AI1_ASSISTANT_KB_ID` | no | console-assistant binding; explicit, never auto-picked |

Rules that matter:

- **All three or none.** None of the three means the old byte-for-byte `exec`
  (`scripts/run-server.sh:180-186`). A partial set is a configuration error and exits **2 before the
  JVM starts** (`:138-142`).
- **Probe first, write second.** The seed probes `<normalized-base>/embeddings` and creates nothing
  when the endpoint fails (`scripts/seed-ai1-embedding-model.mjs:95-124`).
- **Idempotent.** Same provider name + same base URL is reused; the same `type=1` model under that
  provider is reused; nothing is deleted (`:26-27`, `:158-205`).
- **Output is evidence.** The seed prints JSON with `dimension`, `providerId`, `modelId`,
  `providerCreated`, `modelCreated` (`:207-218`). Copy all of them into the run record.

### 2.2 Stub route (deterministic, 1024 dimensions)

`main` carries a committed embedding stub, `scripts/embedding-stub.mjs` (added by `f2328fc245`), so the
knowledge gate is no longer `LOCAL_ONLY`. Use that copy directly:

```bash
node scripts/embedding-stub.mjs --port 48193
# prints: embedding stub listening on http://127.0.0.1:48193/v1 (dim=1024, deterministic)
```

It is one HTTP surface, `POST /v1/embeddings` (it also accepts `/embeddings`) plus `GET /health`, fixed
1024 dimensions, and its vector is determined only by the input text
(`scripts/embedding-stub.mjs:48`, `:92`, `:138-142`). It is **not** a model and must not be used to
claim provider compatibility or recall (see §8). The one-off copy under `D:/Rain6fish/.scratch/` is
superseded; do not cite it.

### 2.3 Start the host with assembly

```bash
cd D:/Rain6fish/KeelBase-Vue-Pro

PG_PORT=39891 PG_DB=ai1rb REDIS_PORT=39892 PORT=48190 \
AI1_EMBEDDING_BASE_URL=http://127.0.0.1:48193 \
AI1_EMBEDDING_API_KEY=stub-key \
AI1_EMBEDDING_MODEL=mock-embedding-1024 \
AI1_EMBEDDING_DIMENSIONS=1024 \
KEELBASE_ADMIN_PASS='<admin password>' \
KEELBASE_SKIP_RUNTIME_BYTES=1 \
bash scripts/run-server.sh
```

Sequence (`scripts/run-server.sh:203-256`): start JVM → wait for `/actuator/health` (default 300 s,
`AI1_STARTUP_TIMEOUT_SECONDS`) → run the seed through the host's own API → optionally run the binding
→ wait on the JVM.

Assembly exit codes:

| Code | Meaning | Where |
|---|---|---|
| `2` | missing one of the three variables, or missing `KEELBASE_ADMIN_PASS`; nothing started/created | `scripts/run-server.sh:138-153`; seed `:65-73`, `:140-144` |
| `3` | endpoint unreachable, non-2xx, no vector, or probe dimension ≠ expected; nothing created | seed `:105-123`, `:172-182` |
| `4` | probe succeeded but host unreachable/login failed | seed `:148-155` |
| `5` | provider/model create failed | seed `:188-205` |

### 2.4 Container deployments

A container deployment does not use `run-server.sh`. Run the two scripts directly against the
deployed host:

```bash
HOST_URL=https://<host> KEELBASE_ADMIN_PASS='<password>' TENANT_ID=1 \
AI1_EMBEDDING_BASE_URL=https://<provider>/v1 \
AI1_EMBEDDING_API_KEY='<key>' \
AI1_EMBEDDING_MODEL=<model> \
AI1_EMBEDDING_DIMENSIONS=<D> \
node scripts/seed-ai1-embedding-model.mjs

HOST_URL=https://<host> KEELBASE_ADMIN_PASS='<password>' TENANT_ID=1 \
AI1_ASSISTANT_KB_ID=<kbId> \
node scripts/bind-ai1-console-assistant-kb.mjs
```

### 2.5 Dimension is a reading, not a setting

`ai1_provider` and `ai1_model` have **no dimension column** (`sql/keelbase-ai1.sql:39-70`). A
knowledge base's vector table is created from the model's first response. If the provider is
unreachable exactly when the table is first created, Spring AI's `PgVectorStore` logs a warning and
falls back to **1536** (`ai1-real-provider-acceptance-1205.md` §4). Therefore:

- always set `AI1_EMBEDDING_DIMENSIONS` in the run sheet;
- always read the table DDL (SQL in §3.5), never infer the dimension from a 200 response.

## 3. Knowledge base path

### 3.1 Create a knowledge base

`POST /admin-api/ai1/knowledge/create` with:

```json
{
  "name": "kb-1",
  "description": "acceptance",
  "embeddingProviderId": 1,
  "embeddingModelId": 1,
  "chunkSize": 300,
  "chunkOverlap": 50,
  "topK": 3,
  "status": 0
}
```

Validation (`Ai1KnowledgeBaseSaveReqVO.java:27-50`): `chunkSize >= 100`, `chunkOverlap >= 0` and
`< chunkSize`, `topK >= 1`, status required. The service validates the model is an embedding model
(`Ai1KnowledgeBaseServiceImpl.java:59-68`, `:175-180`); a `type=0` chat model is rejected with
**`1041001006 所选模型不是嵌入模型`**.

### 3.2 Create documents

`POST /admin-api/ai1/knowledge/document/create` with
`{ "knowledgeBaseId": <id>, "name": "a.txt", "content": "..." }`
(`Ai1KnowledgeDocumentSaveReqVO` lines 18-28). The created row is `status=0` (UNPROCESSED).

The **upload** route accepts only `.txt` and `.md`
(`Ai1KnowledgeDocumentServiceImpl.java:49`); the API above stores content directly. PDF/DOCX are out
of P0 scope.

### 3.3 Vectorise

- one document: `POST /admin-api/ai1/knowledge/document/vectorize?id=<docId>`
- whole base: `POST /admin-api/ai1/knowledge/document/vectorize-all?knowledgeBaseId=<kbId>`

`vectorize-all` returns `{ successCount, failureCount }`; a single failure does not stop the loop
(`Ai1KnowledgeDocumentServiceImpl.java:179-211`). The success reading is `status=1`
(VECTORIZED) and `chunk_count > 0`. A failure writes `status=2` (FAILED) and throws
**`1041003005 向量化失败：…`** (`:216-234`; code at `Ai1ErrorCodeConstants.java:45`).

### 3.4 Search

`GET /admin-api/ai1/knowledge/search?id=<kbId>&query=<q>&topK=3`
(`Ai1KnowledgeBaseController.java:111-123`). Expected: `code=0`, a non-empty list, and hit 0 is the
relevant document. The call first resolves the knowledge base under the current tenant
(`Ai1KnowledgeBaseServiceImpl.java:156-170`); a non-business exception is wrapped as
**`1041002002 向量检索失败：…`** (`Ai1ErrorCodeConstants.java:36`).

### 3.5 Read the vector table

Table name = `knowledge_base_` + knowledge-base id, prefix configurable
(`YudaoAi1Properties.java:40`, `Ai1RagTool.java:384-390`). The store is built with HNSW and cosine
distance (`Ai1RagTool.java:321-354`). Read the actual shape:

```sql
-- dimension
SELECT format_type(atttypid, atttypmod)
FROM pg_attribute
WHERE attrelid = 'knowledge_base_<kbId>'::regclass AND attname = 'embedding';

-- index
SELECT indexdef FROM pg_indexes WHERE tablename = 'knowledge_base_<kbId>';

-- rows
SELECT count(*) FROM knowledge_base_<kbId>;
```

Expected: `vector(<D>)` where `<D>` equals the seed's printed dimension, an HNSW index on
`vector_cosine_ops`, and a row count equal to the total chunk count.

### 3.6 Restart persistence

Stop and restart the host with the same datastore; repeat the same search. Expected: the same hit 0
document id and a score unchanged to within 1e-6. The vector table is ordinary PostgreSQL storage and
survives the host restart (recorded 2026-12-03, `ai1-p0-acceptance-1203.md` §1 A4).

## 4. Bind the console assistant

The seeded assistant is `ai1_agent` id `9001`, and its `knowledge_base_ids` is deliberately `NULL`
(`sql/keelbase-assistant-agent.sql:63-94`). Binding is an explicit operator decision:

```bash
HOST_URL=http://127.0.0.1:48190 KEELBASE_ADMIN_PASS='<password>' TENANT_ID=1 \
AI1_ASSISTANT_KB_ID=<kbId> \
node scripts/bind-ai1-console-assistant-kb.mjs
```

Behaviour (`scripts/bind-ai1-console-assistant-kb.mjs`):

| Exit | Meaning |
|---|---|
| `0` | bound now, **or** already bound to exactly this KB (no-op); prints the read-back |
| `2` | `AI1_ASSISTANT_KB_ID` / `AI1_ASSISTANT_AGENT_ID` not a positive integer, or no admin password |
| `3` | the KB does not exist (or its name does not match `AI1_ASSISTANT_KB_NAME`) |
| `4` | host unreachable, login failed, or update failed |
| `5` | agent `9001` does not exist — load `sql/keelbase-assistant-agent.sql` first |
| `6` | the agent is already bound to a **different** set; clear it in the console first — this is a conflict, not an overwrite |
| `7` | read-back after update does not list the KB |

`run-server.sh` runs the same script after the seed when `AI1_ASSISTANT_KB_ID` is set
(`:245-254`), and exits with the binding's own code on failure.

## 5. Gates

### 5.1 Knowledge gate

`scripts/run-ai1-knowledge-scenarios.mjs` accepts either form of the embedding prerequisite
(`:61-74`):

- `AI1_EMBEDDING_MODEL_ID=<id>` pointing at an existing enabled `type=1` model; or
- all three of `AI1_EMBEDDING_BASE_URL` + `AI1_EMBEDDING_API_KEY` + `AI1_EMBEDDING_MODEL`, in which
  case the gate creates the provider/model through the host API and removes only what it created.

```bash
HOST_URL=http://127.0.0.1:48190 PG_CONTAINER=ai1rb-pg PG_DB=ai1rb \
AI1_EMBEDDING_BASE_URL=http://127.0.0.1:48193 \
AI1_EMBEDDING_API_KEY=stub-key \
AI1_EMBEDDING_MODEL=mock-embedding-1024 \
KEELBASE_ADMIN_PASS='<password>' \
node scripts/run-ai1-knowledge-scenarios.mjs
```

Exit contract (`:70-74`, `:244`):

| Exit | Meaning | Reading |
|---|---|---|
| `0` | green | `13 ok / 0 failed`, `READING kbCreated=1 bothDocsVectorized=1 hitAt0IsDocA=1` |
| `1` | assertion failed, or the host is not running | red — read the `FAIL` lines |
| `2` | cannot decide: no embedding configured, or the supplied model id is unreadable / not an enabled `type=1` model | prints `SKIP …`; **not a pass** |

The gate creates its own KB, two documents, vectorises both, searches, asserts hit 0 is document A
carrying this run's marker, then deletes its KB (and its vector table) and only the provider/model it
created (`:171-239`).

### 5.2 Tenant-B gate

`scripts/run-ai1-tenant-b-scenarios.mjs` uses the same two prerequisite forms (`:89-92`). It also
needs the AI1 permission rows: if the DB does not carry the four menu rows it exits **2**
(`:208-214`, after `sql/keelbase-ai1-permissions.sql`; the bootstrap loads it).

```bash
HOST_URL=http://127.0.0.1:48190 PG_CONTAINER=ai1rb-pg PG_DB=ai1rb \
AI1_EMBEDDING_MODEL_ID=<modelId> \
KEELBASE_ADMIN_PASS='<password>' \
node scripts/run-ai1-tenant-b-scenarios.mjs
```

What it does: builds a tenant-1 KB + document + vectorisation + search as the positive control; creates
a **real** tenant-B (package, tenant, `tenant_admin` role/user) through the system APIs; signs in as
tenant-B; calls tenant-1's KB id; and reads the row layout from PostgreSQL (`:258-407`).

Expected readings, all in one run:

| Reading | Expected |
|---|---|
| tenant-1 positive control | KB created, `vectorize-all 1/0`, search `code=0`, hit 0 is its document |
| tenant-B `/ai1/knowledge/get` | `code 0` + `data:null` → `row-level`; `code 0` **with** a row is `leak` |
| tenant-B `/ai1/knowledge/search` | `1041002000` → `row-level`; a hit list is a leak |
| tenant-B KB page | `total=0` |
| tenant-B document page for that KB | `total=0` |
| tenant-B token + tenant-1 header | `403 您无权访问该租户的数据` → `header-check` (contrast only, never the proof) |
| SQL | KB row belongs to tenant 1; the same id under tenant-B is 0 rows |
| final line | `0 failed` |

Exit: `0` green; `1` assertion failed / host not running / fixture could not be built; `2` cannot
decide (no embedding, or missing permission rows) (`:71-72`, `:440`).

Cleanup: the gate always deletes its KB, its vector table, and only the provider/model it created. The
**tenant-B fixture is kept by default** so the next run can reuse it; pass `AI1_TENANT_B_CLEANUP=1` to
delete the fixture (tenant, user, roles, package) in the same run (`:420-431`). If the fixture already
exists with a different password, tenant-B login fails; use `AI1_TENANT_B_CLEANUP=1` for one run, or
choose `AI1_TENANT_B_USER` / `AI1_TENANT_B_PASSWORD`.

### 5.3 Wiring and the suite

- `scripts/gates.mjs` registers `ai1-knowledge` as an ordinary `real-stack-gates` gate: `job:
  'real-stack-gates'`, `prereq: 'stack'`, `undecidedExitCode: 2`, `cmd: ['node',
  'scripts/run-ai1-knowledge-with-stub.mjs']` (`:444-449`). `LOCAL_ONLY` is empty (`:547`). The entry
  still detects the prerequisite from exactly the two forms above (`detectAi1Embedding`, `:1013-1032`),
  so a manual run with neither form exits 2 instead of asserting.
- The committed wrapper starts the stub in its own process, points `AI1_EMBEDDING_*` at the port it
  chose, runs the same scenario script, and always stops the stub; a caller that already supplies
  embedding configuration gets no stub started. CI's `real-stack-gates` job runs it in the step
  `Gate — AI1 knowledge (13 ok expected)` (`.github/workflows/ci.yml:1555`).
- `scripts/run-all-scenarios.sh` still lists the bare scenario script in its fixed order (after the AI1
  CRM gate, `:154`), with the tenant-B gate next (`:155`); the wrapper is not discovered there. The
  tenant-B gate is **not** in `gates.mjs` and **not** in CI — it runs only from this script. A gate's
  own exit 2 is recorded as **SKIP**, with the reason taken from its `SKIP ` line; a step that asserted
  nothing is never green (`:270-284`).

## 6. Verification checklist

| # | Check | Evidence to keep | Pass reading |
|---|---|---|---|
| 1 | Datastore is the throwaway one | container names, ports, `PG_DB` | both containers up; `PG_CONTAINER` matches |
| 2 | Host built and launched | `git rev-parse HEAD`, jar mtime, `KEELBASE_SKIP_RUNTIME_BYTES` value | `/actuator/health` answers; `/app/capabilities` 200 |
| 3 | Embedding row exists | seed JSON | one enabled `type=1` model under the expected provider |
| 4 | Dimension is real | `pg_attribute` output | `vector(<D>)` = seed `dimension` |
| 5 | KB creation | KB id, `embedding_model_id` | non-zero id; model matches |
| 6 | Document storage | document ids | rows exist, `status=0` before vectorising |
| 7 | Vectorisation | `vectorize-all` output, document rows | `N/0`; every document `status=1`, `chunk_count>0` |
| 8 | Retrieval | search JSON | `code=0`; hit 0 is the expected document with this run's marker |
| 9 | Restart | before/after search | same document id; score within 1e-6 |
| 10 | Assistant binding | binding script JSON | `knowledgeBaseIds` lists the KB; `changed` true/false as expected |
| 11 | Knowledge gate | console output | exit 0; `13 ok / 0 failed` |
| 12 | Tenant-B gate | console output + SQL notes | exit 0; `0 failed`; `getB=row-level searchB=row-level pageTotalB=0` |
| 13 | Cleanup | SQL + `pg_tables` | KB row gone; `knowledge_base_<id>` gone; only expected active rows remain |

A blank cell is a failure, never a zero.

## 7. Common errors and handling

| Symptom | Meaning | Where it comes from | Handling |
|---|---|---|---|
| `1041001006 所选模型不是嵌入模型` | the chosen model is `type=0`, not an embedding model | `Ai1KnowledgeBaseServiceImpl.java:175-180`; `Ai1ErrorCodeConstants.java:27` | create/select a `type=1`, `status=0` model under the provider; the console empty state and pre-submit check point to AI Assistant → Provider (`keelbase-ui/host-patches/0010-ai1-embedding-empty-state.patch:15-19`, `:84-91`) |
| `1041002000 知识库不存在` | the tenant-scoped row lookup found no KB: it does not exist, is deleted, or belongs to another tenant | `/search` → `validateKnowledgeBaseExists` (`Ai1KnowledgeBaseServiceImpl.java:121-128`, `:156-160`) | if this is tenant-B reading tenant-1, it is the **expected row-level refusal**; if tenant-1 sees it for its own KB, re-read the id and `deleted` flag |
| `/get` returns `code 0` + `data:null` | the same tenant-scoped `selectById` found no row; the controller does **not** throw on missing | `Ai1KnowledgeBaseController.java:86-93`; `Ai1KnowledgeBaseServiceImpl.java:116-119` | for a same-tenant id this means “does not exist”; for tenant-B it is the row-level result. `null` alone does **not** distinguish “absent” from “other tenant” — use `/search` (`1041002000`), the page totals and the SQL row check together |
| `/get` returns `code 0` **with** a row for tenant-B | cross-tenant leak | classifier `classifyKnowledgeGet`, `run-ai1-tenant-b-scenarios.mjs:117-131` | red; do not proceed; investigate the tenant interceptor / `@TenantIgnore` |
| `403 您无权访问该租户的数据` | the tenant **header check** refused before the controller; this is a different mechanism from row-level filtering | `run-ai1-tenant-b-scenarios.mjs:94-115` | it is the contrast, not the proof; a tenant-B caller using its own header must reach the row lookup, not this 403 |
| Gate exits `2` with `SKIP` | no embedding configured (or the model id is unreadable / not enabled `type=1`); the gate asserted nothing | `run-ai1-knowledge-scenarios.mjs:61-74`; `gates.mjs:1010-1037` | set `AI1_EMBEDDING_MODEL_ID` or all three variables, then rerun; never record SKIP as green |
| `run-server.sh` exits `2` before the JVM | only part of `AI1_EMBEDDING_*` was given, or `KEELBASE_ADMIN_PASS` is missing | `scripts/run-server.sh:138-153` | give all three or none; give the admin password when asking for assembly/binding |
| Seed exits `3` | endpoint unreachable, non-2xx, no `data[0].embedding`, or dimension mismatch | `scripts/seed-ai1-embedding-model.mjs:105-123`, `:172-182` | check the **base** URL (not `/embeddings`), the key, the route, and the expected dimension |
| Table is `vector(1536)` although the model is `<D> ≠ 1536` | the provider was unreachable when the table was first created; `PgVectorStore` fell back to 1536 | `ai1-real-provider-acceptance-1205.md` §4 | ensure health before the first vectorisation; drop the KB and rebuild after the provider is reachable |
| Vectorise fails with `1041003005`, document `status=2` | embedding call or PostgreSQL write failed (often a dimension mismatch after switching models) | `Ai1KnowledgeDocumentServiceImpl.java:216-234`; `Ai1ErrorCodeConstants.java:45` | read the table DDL; a dimension change requires a **new KB** — `updateKnowledgeBase` only evicts the store cache (`Ai1KnowledgeBaseServiceImpl.java:71-85`), it does not alter the table |
| Search fails with `1041002002` | any non-business exception around the vector search (provider down, dimension mismatch, pgvector error) | `Ai1KnowledgeBaseServiceImpl.java:156-170`; `Ai1ErrorCodeConstants.java:36` | fix the provider/table; there is no full-text fallback |
| Binding exits `6` | the assistant is already bound to a different KB | `scripts/bind-ai1-console-assistant-kb.mjs:126-131` | clear the binding in the console first; the script will not overwrite it |
| Binding exits `5` | agent `9001` is absent | `:96-100` | load `sql/keelbase-assistant-agent.sql` |
| Tenant-B gate exits `2` with `ai1-knowledge-menus=missing` | the four AI1 permission rows are absent | `run-ai1-tenant-b-scenarios.mjs:208-213` | run `sql/keelbase-ai1-permissions.sql` (the datastore bootstrap already does) |
| Tenant-B login fails on an existing fixture | the fixture was created with a different password | `:83-87`, `:330-340` | `AI1_TENANT_B_CLEANUP=1` for one run, or set `AI1_TENANT_B_USER` / `AI1_TENANT_B_PASSWORD` |
| `1041000006 配置(…)无法解析` | a `${ENV_VAR}` placeholder in a provider row cannot be resolved | `ai1-real-provider-acceptance-1205.md` §5.3 | export the variable the placeholder names, or store a literal key in a throwaway DB |

## 8. Stub vs real provider: boundary and non-claims

### 8.1 What the stub proves

The deterministic 1024-dimension stub proves the **host's** path: provider row → `OpenAiEmbeddingModel`
→ chunking → pgvector table → HNSW search → hit ordering. It proves **nothing** about any real
provider's compatibility, embedding quality, or production recall. No recall number measured with the
stub is a production recall number (`ai1-p0-acceptance-1203.md:9`).

A stub run may use this wording (T0):

> Assembly, vectorisation and retrieval were exercised against a deterministic stub of `<D>`
> dimensions. This proves the host's pgvector path, **not** any real embedding provider's
> compatibility. No real provider was called; no recall number here is a production recall number.
> Cross-tenant isolation was `<not run | header-level only>`. Evidence level E3 (one machine, one
> operator, external CI); not E4.

### 8.2 What a real-provider run needs

Use a throwaway datastore/host and a synthetic corpus only. The endpoint must satisfy
(`ai1-real-provider-acceptance-1205.md` §1.3):

- `POST <normalized-base>/embeddings`, `Content-Type: application/json`,
  `Authorization: Bearer <key>`;
- request body with `model` and `input`; no `dimensions` field is set by the host;
- 2xx with `data[0].embedding` a non-empty numeric array;
- the same model returns the same vector length on every call.

Record, together: provider class, model, dimension, date, host SHA, seed exit code and JSON,
`vectorize-all` counts, search hit 0, recall readings (if any), `vector(D)`, and the cleanup reading.
A number without the model and dimension is not a reading.

Costs are charged by the provider's own price sheet; the acceptance corpus is small (2 documents + 1
query for the mechanism gate; about 41 chunks + 38 queries for the recall harness), plus probes.
Data egress includes the chunk text, its `documentId` / `chunkIndex` metadata, the query text, and the
literal probes `probe` / `Test` / `Hello World`; it does **not** include the database, KB metadata,
tenant ids, user ids or chat history (`ai1-real-provider-acceptance-1205.md` §5.2). Store the key
outside the repository; the seed writes it **plaintext** into `ai1_provider.api_key`, which is
acceptable only for a throwaway database that is deleted.

### 8.3 Evidence level and forbidden wording

Same operator, same machine, even with every assertion green, is **E3** — one machine, one operator,
external CI. It is **not** E4 and not “user-verified” (§6.1). Do not write “accepted”, “delivery-ready”
or “production-ready”. Allowed wording is bounded: “on `<provider>`, model `<model>`, dimension `<D>`,
on `<date>`, the host's KB path ran end to end”; “recall@3 `<x>` on this synthetic corpus; not a
production estimate”; “row-level tenant isolation was measured with a real tenant-B user on this
stack”; “this run used `KEELBASE_SKIP_RUNTIME_BYTES=1`; it does not claim the published runtime bytes
ran” (§6.3).

The prior cloud reading (`qwen3.7-text-embedding`, 1024 dimensions, recall@3 = hit@1 = MRR = 1.000 on
20 synthetic documents, 2026-12-03) is **one** E3 data point; cite it as T3 and do not turn it into a
production claim (`ai1-p0-acceptance-1203.md` §7).

## 9. Host UI build and deploy

The console is not in this repository. Upstream keeps `yudao-ui/yudao-ui-admin-vue3` as a placeholder,
and `scripts/build-host-ui.sh` fetches the pinned tree, builds it with upstream's own toolchain, lays
this repository's overlay and patches on the checkout, and injects the KeelBase skin into the built
page. This section is that step. It changes no script; every path below is read off the script
(`scripts/build-host-ui.sh:76-115`).

### 9.1 Prerequisites

| Item | Requirement | How to read it |
|---|---|---|
| Node | 18+ (`fetch`, `AbortSignal.timeout`) | `node --version` |
| pnpm | 9.15.9, fetched through corepack; no global install needed | corepack is used when present (`:415`); otherwise a `pnpm` on `PATH`, then `npm` |
| Upstream pin | commit `9bd6a91286573af70874ebd9c23d73177dd8001d`, not a branch | `KEELBASE_YUDAO_UI_REF` default (`:81`) |
| Network | upstream mirror and npm registry, first build only | `https://gitee.com/yudaocode/yudao-ui-admin-vue3.git`, `https://registry.npmmirror.com` |
| Checkout | `target/yudao-ui-admin-vue3` (gitignored, disposable) | `git -C target/yudao-ui-admin-vue3 rev-parse --short HEAD` ⇒ `9bd6a91` |
| Artefact | `target/yudao-ui-admin-vue3/dist-prod/` | `ls target/yudao-ui-admin-vue3/dist-prod/index.html` |

The pin is a **commit** because the patches are written against that one tree. Raising it is a
deliberate edit made together with the patches — all of them have to be rebased; the pin is never
raised on its own (`:61-75`).

### 9.2 Patches, overlay, removals

The script resets the checkout to the pin before laying the delta, so a rebuild is idempotent. Then,
in this order (`:254-395`):

1. **Removals** — `keelbase-ui/host-removals.txt` lists paths the product does not ship
   (`src/views/im`, `src/api/im`); each is deleted, and a path upstream no longer has fails the build.
2. **Overlay** — the 74 files under `keelbase-ui/host-overlay/` are copied onto the checkout; they add
   files, never replace upstream's.
3. **Patches** — `keelbase-ui/host-patches/*.patch`, **11 files** (`0001`–`0011`), applied in filename
   order. Before each, the script runs `git apply --check`; a patch that no longer applies stops the
   build with exit 1 — it is never skipped.
4. **Vendor-host sweep** — `scripts/sweep-vendor-hosts.mjs` blanks links to other products' hosts, and
   §2c of the build asserts none reached the artefact.

To check the patches without building (measured 2026-12-06 on the pinned tree):

```bash
git -C target/yudao-ui-admin-vue3 checkout -- .
for p in "$PWD"/keelbase-ui/host-patches/*.patch; do
  git -C target/yudao-ui-admin-vue3 apply --check "$p" \
    && git -C target/yudao-ui-admin-vue3 apply "$p" || exit 1
done
```

Reading: **11/11 applied clean** on `9bd6a91`; `git apply --check` failed on none. The build itself
repeats this exact sequence.

### 9.3 Build

```bash
bash scripts/build-host-ui.sh
# ⇒ target/yudao-ui-admin-vue3/dist-prod/
```

| Option | Effect |
|---|---|
| (none) | fetch if missing, install, lay the delta, build, inject; default skin `harbor` |
| `--skip-build` | inject the visual layer into an **existing** dist; does **not** install, build, or lay patches/overlay; refuses a dist built with the other skin |
| `KEELBASE_UI_SKIN=product` | build the earlier product skin instead of `harbor` |
| `KEELBASE_YUDAO_UI=<dir>` | use an existing checkout instead of `target/yudao-ui-admin-vue3` |

Other build-time settings, all passed as environment variables (`:54-70`, `:433-476`):
`KEELBASE_YUDAO_UI_TITLE` (page title, default `KeelBase`), `KEELBASE_YUDAO_UI_TENANT` (login form's
pre-filled tenant, default `KeelBase`), `KEELBASE_YUDAO_UI_BASE_URL` (API origin; **leave empty** for
same-origin), `KEELBASE_YUDAO_UI_DOCALERT` (upstream doc banner, default off),
`KEELBASE_YUDAO_UI_BAIDU_CODE` (default empty: no analytics request), `KEELBASE_AUDIT_SCAN_ROWS`
(audit row cap, default 1000).

The build is serialised by a lock directory inside the checkout (`.keelbase-build.lock`); a second
run while one is active exits 3. It writes into the artefact: `keelbase-theme.css` and
`keelbase-host.css` (linked **last** in `index.html`, so they override the app's own stylesheets),
`keelbase-avatar.svg`, `keelbase-favicon.svg` (upstream `favicon.ico` is removed), and
`keelbase-governance-boundary.json` — the console's governance page renders nothing without the last
file, and the build fails if it is missing.

Reading (this worktree, 2026-12-06): **exit 0**; all **11/11** patches applied; Vite `built in
52.91s`, the whole script `real 1m50.393s` from a freshly cloned pinned checkout (install included).
The artefact carries both stylesheets, the avatar and favicon, and `keelbase-governance-boundary.json`
(30,949 bytes), and no `localhost:48080` survives in it. Served locally through
`serve-host-ui.mjs`, the page and `keelbase-theme.css` answer 200, while an unbacked `/admin-api`
call answers **502**, not a silent `index.html`. A prior reading on 2026-12-05 recorded 11/11 patches
and exit 0 (`ai1-module-i18n-1205.md`).

### 9.4 Serve and access

A built page asks its API at the **same origin** (`VITE_BASE_URL` is emptied at build time), so a plain
static server is not enough locally: every `/admin-api` call would be answered by the SPA fallback,
`index.html` with HTTP 200, which the app reads as an empty success. Two supported ways:

**Local check.** `scripts/serve-host-ui.mjs` serves the dist at the root and proxies the API paths to
the host, mirroring `deploy/demo-ecs/admin-nginx.conf`:

```bash
node scripts/serve-host-ui.mjs \
  --dir target/yudao-ui-admin-vue3/dist-prod \
  --port 18099 --backend http://127.0.0.1:48080
# page: http://127.0.0.1:18099/
```

Proxied prefixes: `/admin-api/`, `/app-api/`, `/druid/`, `/app/`, `/audit/`, and the AI runtime paths
under `/ai/` (`/ai/task`, `/ai/chat/stream`, `/ai/conversations`, …; `/ai/chat` only for `POST`). The
script probes the backend once at start and prints whether it is reachable; a proxy failure is reported
as a failure, never as `index.html`.

**Deployed host.** Copy the artefact next to the deployment files and let the compose stack serve it:

```bash
# on the host, in /opt/keelbase-yudao (demo2):
cp -r dist-prod/* ui/
docker compose up -d admin
```

`deploy/demo-ecs/docker-compose.yml`'s `admin` service is `nginx:alpine`, mounting `./ui` at
`/usr/share/nginx/html` and `deploy/demo-ecs/admin-nginx.conf` as its server block. That block serves
the SPA at `/`, proxies `/admin-api/` and `/app-api/` to `yudao-server:48080`, and forwards `/app/`,
`/ai/` and `/audit/` to the server root; it also sets `no-store` on `index.html` and immutable caching
on `/assets/`, because each build renames its assets. The outer host nginx proxies the whole site to
`yudao-admin`.

An existing static host works too, provided it reproduces those two rules: SPA fallback to
`index.html`, and the API prefixes proxied to the host. Without the second, the page renders and every
call fails.

### 9.5 Acceptance

| Check | Pass reading |
|---|---|
| Page loads | title `<title>KeelBase</title>`; the tab icon is KeelBase's favicon |
| Sign-in | the seeded admin (`Admin@2026$KeelBase` fresh seed, `admin123` upstream default; §1.3) reaches the console |
| AI1 knowledge page | AI Assistant → Knowledge base (`/ai1/knowledge`) lists the KB created in §3.1 |
| Empty state (patch 0010) | with no `type=1` model, creating a KB shows the alert naming AI Assistant → Provider, and submission is refused with the same guidance |
| Language toggle (patch 0011) | the top bar's language switch renders the knowledge pages and page notes in English and back in 中文 |
| No silent API failure | a wrong backend is reported (502 / proxy error), not a blank page or an empty 200 |

The knowledge page needs the four AI1 permission rows; the datastore bootstrap loads
`sql/keelbase-ai1-permissions.sql` (the tenant-B gate also detects their absence, §5.2).

### 9.6 Troubleshooting

| Symptom | Meaning | Handling |
|---|---|---|
| `patch does not apply cleanly: 000X-…` | upstream moved past the pin, or `KEELBASE_YUDAO_UI_REF` is wrong | rebase the patch; do not skip it or raise the pin alone |
| exit 3, `another build is laying our delta on … (lock: …)` | a second build on the same checkout | wait; if the first crashed, remove `.keelbase-build.lock` |
| `no checkout at …` / `cloning the admin UI failed` | no local checkout and the mirror is unreachable | retry, or point `KEELBASE_YUDAO_UI` at a checkout |
| `ERR_PNPM_TARBALL_URL_MISMATCH` / `ERR_PNPM_IGNORED_BUILDS` | pnpm is not the pinned major (9) | let corepack run `pnpm@9.15.9`; do not use a global pnpm 12 |
| `no sass found` | dependencies were not installed (e.g. `--skip-build` on a bare checkout) | run without `--skip-build` |
| `refusing to reuse … it was not built with the 'harbor' skin` | the existing dist predates the Harbor rename or was built with `product` | full rebuild (`bash scripts/build-host-ui.sh`) |
| `no built page at …/dist-prod/index.html` | the app build did not finish, or `--skip-build` ran too early | read the build output above; rerun without `--skip-build` |
| page loads but sign-in/API calls fail, or the page is blank | the server has no `/admin-api` proxy, so the SPA fallback answers with `index.html` | serve through `serve-host-ui.mjs` or `admin-nginx.conf` |
| build says the page still points its API at a build machine | `VITE_BASE_URL` leaked into the artefact | leave `KEELBASE_YUDAO_UI_BASE_URL` empty, or set it to the real API origin, and rebuild |
| `the offline icon set is stale` | upstream added an icon reference after the vendored set was generated | `node scripts/gen-offline-icons.mjs` |
| English page renders blank where an `@` appears | vue-i18n treats `@` as a linked-message marker | escape it as `{'@'}` in the message; patch 0011 already does for the strings it carries |

## 10. Cleanup

```bash
docker rm -f ai1rb-pg ai1rb-redis
```

Before removing the datastore, take the cleanup reading: KB row gone, `knowledge_base_<id>` gone,
provider/model active rows as expected (soft-deleted rows remain by `@TableLogic`; that is normal,
`ai1-closeout-1205.md` §2 A6). If the KB is bound to agent `9001`, deleting it is refused until the
binding is cleared (`Ai1KnowledgeBaseServiceImpl.java:98-101`).

---

# 中文

## 〇、本文覆盖什么

它把实施者从一个空检出带到「知识库可建、可向量化、可检索、可绑控制台助手、可由两道活栈门核验」，并写明
每次跑完之后**可以**与**不可以**主张什么。

不在范围内：空态补丁的浏览器渲染（另见 `handoff/ai1-empty-state-verify-1205.md`）、知识库门禁的 CI 接线、
以及任何产品代码改动。

## 一、前置

### 1.1 检出与产物

| 项 | 要求 | 怎么读 |
|---|---|---|
| 仓库 | `D:/Rain6fish/KeelBase-Vue-Pro`，基线 `01c71498c6` 或其子提交 | `git rev-parse HEAD` |
| 宿主 jar | `yudao-server/target/yudao-server.jar` 存在 | `ls -l yudao-server/target/yudao-server.jar`；脚本写死此路径 `scripts/run-server.sh:84` |
| JDK | 25；`scripts/run-server.sh` 经 `scripts/jdk25.sh` 启动（`:155-158`） | 缺 JDK 25 会显式失败 |
| Node | 18+（`fetch`、`AbortSignal.timeout`）；门禁与 seed 都是普通 `.mjs` | `node --version` |
| Docker | 引擎在跑；`bootstrap-gates-datastore.sh` 要起两个容器 | `docker info` |

若用了 `KEELBASE_SKIP_RUNTIME_BYTES=1`，本次运行**不得**主张跑的是发布版运行时字节
（`scripts/run-server.sh:86-103`）。把这个开关记进证据。

### 1.2 数据存储（PostgreSQL + pgvector 与 Redis）

用**一次性**数据存储与宿主。引导脚本会先灌上游 schema，再按 `deploy/demo-ecs/seed-manifest.txt`
的**全部 `load` 行**（含 `sql/keelbase-ai1.sql`、`sql/keelbase-assistant-agent.sql`、
`sql/keelbase-ai1-permissions.sql`；`deploy/demo-ecs/seed-manifest.txt:50-68`），最后补
`sql/keelbase-bpm.sql` 与 `sql/keelbase-fms.sql`（`scripts/bootstrap-gates-datastore.sh:11-20`）。

```bash
cd D:/Rain6fish/KeelBase-Vue-Pro

PG_CONTAINER=ai1rb-pg REDIS_CONTAINER=ai1rb-redis \
PG_PORT=39891 REDIS_PORT=39892 PG_DB=ai1rb HOST_PORT=48190 \
bash scripts/bootstrap-gates-datastore.sh
```

默认值与可覆盖项（`scripts/bootstrap-gates-datastore.sh:77-87`）：

| 变量 | 默认 | 含义 |
|---|---|---|
| `PG_CONTAINER` | `gates-pg` | PostgreSQL 容器名；门禁按名字找它 |
| `REDIS_CONTAINER` | `gates-redis` | Redis 容器名 |
| `PG_PORT` | `39871` | PostgreSQL 宿主端口 |
| `REDIS_PORT` | `39872` | Redis 宿主端口 |
| `PG_DB` | `gates` | 数据库名 |
| `PG_USER` / `PG_PASSWORD` | `root` / `password` | **门禁写死这两个**（`scripts/run-ai1-knowledge-scenarios.mjs:82-83`） |
| `HOST_PORT` | `48171` | 写进文件存储 origin 的宿主端口 |
| `PG_IMAGE` | `pgvector/pgvector:pg17` | 镜像 |

`--reset` 会删 schema 重灌（破坏性）；`--force` 会删掉同名但**不是本脚本建的**容器。空机器两样都不需要。

脚本末尾会打印可直接复制的起宿主行（`:295-302`）。**`PG_PORT`、`PG_DB`、`REDIS_PORT`、`PORT`
四项都要传给宿主**；`run-server.sh` 自己的默认值是 `54329` / `56389`（`scripts/run-server.sh:34-40`），
与引导脚本对不上。

端口卫生：挑一段别的会话没占的。本文示例用 `39891/39892` 作数据存储、`48190` 作宿主、`48193` 作 stub。
避开其它栈已占的段（例如早前租户 B 运行的 `39895/39896`、`48193`、`48195`）。

### 1.3 管理员凭据

门禁以 `admin` 登录。`KEELBASE_ADMIN_PASS` 优先；否则门禁从 `system_users` 读 bcrypt 哈希，映射到种子的
两种合法状态 —— `Admin@2026$KeelBase`（从零新灌）或 `admin123`（上游默认）
（`scripts/admin-credential.mjs:32-72`）。两种都不是的哈希会让门禁停下；那是真信号，不是猜口令的理由。

对 `run-server.sh` 的装配，只要请求嵌入装配或助手绑定，`KEELBASE_ADMIN_PASS` 就是必填
（`scripts/run-server.sh:147-153`）。

## 二、嵌入装配

### 2.1 宿主需要什么

`run-server.sh` 只认三个必填变量（`:126-142`）：

| 变量 | 必填 | 含义 |
|---|---|---|
| `AI1_EMBEDDING_BASE_URL` | 是 | OpenAI 的**基址**；裸 origin 会补 `/v1`（`scripts/seed-ai1-embedding-model.mjs:83-93`） |
| `AI1_EMBEDDING_API_KEY` | 是 | 以 `Authorization: Bearer` 发出 |
| `AI1_EMBEDDING_MODEL` | 是 | provider 的准确模型标识 |
| `AI1_EMBEDDING_DIMENSIONS` | 否 | 只作探测守卫；不一致 exit 3；**不落库** |
| `AI1_EMBEDDING_PROVIDER_NAME` | 否 | Provider 行名；默认 `Embedding · <model>` |
| `AI1_EMBEDDING_MODEL_NAME` | 否 | 展示名；默认模型标识 |
| `AI1_ASSISTANT_KB_ID` | 否 | 控制台助手绑定；显式，绝不自动挑 |

要点：

- **三个全给或全不给。** 全不给就走原来的 `exec`，逐字节不变（`scripts/run-server.sh:180-186`）。
  只给一部分是配错，**在 JVM 起来之前 exit 2**（`:138-142`）。
- **先探测、后写库。** seed 先打 `<归一化基址>/embeddings`，端点失败就什么都不建
  （`scripts/seed-ai1-embedding-model.mjs:95-124`）。
- **幂等。** 同名同地址的 Provider 复用；该 Provider 下同名 `type=1` 模型复用；不删除任何东西
  （`:26-27`、`:158-205`）。
- **输出就是证据。** seed 打印含 `dimension`、`providerId`、`modelId`、`providerCreated`、
  `modelCreated` 的 JSON（`:207-218`），全部抄进运行记录。

### 2.2 stub 路线（确定性、1024 维）

`main` 已带入库的嵌入 stub `scripts/embedding-stub.mjs`（随 `f2328fc245` 并入），知识库门因此不再
是 `LOCAL_ONLY`。直接用主检出里这一份：

```bash
node scripts/embedding-stub.mjs --port 48193
# 打印：embedding stub listening on http://127.0.0.1:48193/v1 (dim=1024, deterministic)
```

它是一条纯 HTTP 接口 `POST /v1/embeddings`（也收 `/embeddings`）加 `GET /health`，固定 1024 维，
向量只由输入文本决定（`scripts/embedding-stub.mjs:48`、`:92`、`:138-142`）。它**不是**模型，不得
拿来主张 provider 兼容性或召回（见第八节）。`D:/Rain6fish/.scratch/` 下那份一次性副本已被取代，
不要再引用。

### 2.3 带装配起宿主

```bash
cd D:/Rain6fish/KeelBase-Vue-Pro

PG_PORT=39891 PG_DB=ai1rb REDIS_PORT=39892 PORT=48190 \
AI1_EMBEDDING_BASE_URL=http://127.0.0.1:48193 \
AI1_EMBEDDING_API_KEY=stub-key \
AI1_EMBEDDING_MODEL=mock-embedding-1024 \
AI1_EMBEDDING_DIMENSIONS=1024 \
KEELBASE_ADMIN_PASS='<管理员口令>' \
KEELBASE_SKIP_RUNTIME_BYTES=1 \
bash scripts/run-server.sh
```

次序（`scripts/run-server.sh:203-256`）：起 JVM → 等 `/actuator/health`（默认 300 秒，
`AI1_STARTUP_TIMEOUT_SECONDS`）→ 经宿主自己的 API 跑 seed → 可选跑绑定 → 等 JVM 结束。

装配退出码：

| 码 | 含义 | 出处 |
|---|---|---|
| `2` | 三个变量缺一，或缺 `KEELBASE_ADMIN_PASS`；未起、未建 | `scripts/run-server.sh:138-153`；seed `:65-73`、`:140-144` |
| `3` | 端点不可达、非 2xx、无向量，或探测维度 ≠ 预期；未建 | seed `:105-123`、`:172-182` |
| `4` | 探测通过但宿主不可达/登录失败 | seed `:148-155` |
| `5` | 建 Provider/模型失败 | seed `:188-205` |

### 2.4 容器部署

容器部署不走 `run-server.sh`，直接对着已起宿主跑两条脚本：

```bash
HOST_URL=https://<host> KEELBASE_ADMIN_PASS='<口令>' TENANT_ID=1 \
AI1_EMBEDDING_BASE_URL=https://<provider>/v1 \
AI1_EMBEDDING_API_KEY='<key>' \
AI1_EMBEDDING_MODEL=<model> \
AI1_EMBEDDING_DIMENSIONS=<D> \
node scripts/seed-ai1-embedding-model.mjs

HOST_URL=https://<host> KEELBASE_ADMIN_PASS='<口令>' TENANT_ID=1 \
AI1_ASSISTANT_KB_ID=<kbId> \
node scripts/bind-ai1-console-assistant-kb.mjs
```

### 2.5 维度是读数，不是配置

`ai1_provider` 与 `ai1_model` **没有维度列**（`sql/keelbase-ai1.sql:39-70`）。知识库的向量表由模型的
第一次应答决定。若第一次建表那一刻 provider 不可达，Spring AI 的 `PgVectorStore` 只记告警、**回退到
1536**（`ai1-real-provider-acceptance-1205.md` 第四节）。因此：

- 运行单里始终写 `AI1_EMBEDDING_DIMENSIONS`；
- 始终读表 DDL（第三节第 5 小节的 SQL），不要从 200 应答反推维度。

## 三、知识库路径

### 3.1 建知识库

`POST /admin-api/ai1/knowledge/create`：

```json
{
  "name": "kb-1",
  "description": "acceptance",
  "embeddingProviderId": 1,
  "embeddingModelId": 1,
  "chunkSize": 300,
  "chunkOverlap": 50,
  "topK": 3,
  "status": 0
}
```

校验（`Ai1KnowledgeBaseSaveReqVO.java:27-50`）：`chunkSize >= 100`、`chunkOverlap >= 0` 且小于
`chunkSize`、`topK >= 1`、状态必填。服务层校验模型是嵌入模型
（`Ai1KnowledgeBaseServiceImpl.java:59-68`、`:175-180`）；`type=0` 的对话模型会被拒并返回
**`1041001006 所选模型不是嵌入模型`**。

### 3.2 建文档

`POST /admin-api/ai1/knowledge/document/create`，体为
`{ "knowledgeBaseId": <id>, "name": "a.txt", "content": "..." }`
（`Ai1KnowledgeDocumentSaveReqVO` 第 18-28 行）。新建行是 `status=0`（未处理）。

**上传**接口只收 `.txt` / `.md`（`Ai1KnowledgeDocumentServiceImpl.java:49`）；上面这个 API 直接存内容。
PDF/DOCX 不在 P0 范围。

### 3.3 向量化

- 单篇：`POST /admin-api/ai1/knowledge/document/vectorize?id=<docId>`
- 整库：`POST /admin-api/ai1/knowledge/document/vectorize-all?knowledgeBaseId=<kbId>`

`vectorize-all` 返回 `{ successCount, failureCount }`；单篇失败不中断循环
（`Ai1KnowledgeDocumentServiceImpl.java:179-211`）。成功读数是 `status=1`（已向量化）且
`chunk_count > 0`。失败会把文档写成 `status=2`（FAILED）并抛
**`1041003005 向量化失败：…`**（`:216-234`；错误码 `Ai1ErrorCodeConstants.java:45`）。

### 3.4 检索

`GET /admin-api/ai1/knowledge/search?id=<kbId>&query=<q>&topK=3`
（`Ai1KnowledgeBaseController.java:111-123`）。预期：`code=0`、列表非空、第 0 条是相关文档。调用先按
当前租户解析知识库（`Ai1KnowledgeBaseServiceImpl.java:156-170`）；非业务异常一律包成
**`1041002002 向量检索失败：…`**（`Ai1ErrorCodeConstants.java:36`）。

### 3.5 读向量表

表名 = `knowledge_base_` + 知识库编号，前缀可配（`YudaoAi1Properties.java:40`、
`Ai1RagTool.java:384-390`）。向量存储用 HNSW + 余弦距离（`Ai1RagTool.java:321-354`）。读实际形状：

```sql
-- 维度
SELECT format_type(atttypid, atttypmod)
FROM pg_attribute
WHERE attrelid = 'knowledge_base_<kbId>'::regclass AND attname = 'embedding';

-- 索引
SELECT indexdef FROM pg_indexes WHERE tablename = 'knowledge_base_<kbId>';

-- 行数
SELECT count(*) FROM knowledge_base_<kbId>;
```

预期：`vector(<D>)`，`<D>` 与 seed 打印的维度一致；`vector_cosine_ops` 上的 HNSW 索引；行数等于总分片数。

### 3.6 重启后仍在

用同一套数据存储停、起宿主，重复同一条检索。预期：第 0 条文档 id 相同，分数差在 1e-6 内。向量表就是普通
PostgreSQL 存储，随宿主重启保留（2026-12-03 已记，`ai1-p0-acceptance-1203.md` 第一节 A4）。

## 四、绑定控制台助手

种下的助手是 `ai1_agent` id `9001`，其 `knowledge_base_ids` 刻意是 `NULL`
（`sql/keelbase-assistant-agent.sql:63-94`）。绑定是显式的操作员决定：

```bash
HOST_URL=http://127.0.0.1:48190 KEELBASE_ADMIN_PASS='<口令>' TENANT_ID=1 \
AI1_ASSISTANT_KB_ID=<kbId> \
node scripts/bind-ai1-console-assistant-kb.mjs
```

行为（`scripts/bind-ai1-console-assistant-kb.mjs`）：

| 退出码 | 含义 |
|---|---|
| `0` | 本次绑定成功，**或**本来就绑的正是这个库（no-op）；打印回读 |
| `2` | `AI1_ASSISTANT_KB_ID` / `AI1_ASSISTANT_AGENT_ID` 不是正整数，或缺管理员口令 |
| `3` | 知识库不存在（或名字与 `AI1_ASSISTANT_KB_NAME` 不一致） |
| `4` | 宿主不可达、登录失败，或更新失败 |
| `5` | 助手 `9001` 不存在 —— 先灌 `sql/keelbase-assistant-agent.sql` |
| `6` | 助手已绑**另一组**；先在控制台清掉 —— 这是冲突，不覆盖 |
| `7` | 更新后回读没有列出该知识库 |

`run-server.sh` 在给了 `AI1_ASSISTANT_KB_ID` 时于 seed 之后跑同一脚本（`:245-254`），失败时以其退出码退出。

## 五、门禁

### 5.1 知识库门

`scripts/run-ai1-knowledge-scenarios.mjs` 接受两种嵌入前置（`:61-74`）：

- `AI1_EMBEDDING_MODEL_ID=<id>` 指向一行已存在且开启的 `type=1` 模型；或
- `AI1_EMBEDDING_BASE_URL` + `AI1_EMBEDDING_API_KEY` + `AI1_EMBEDDING_MODEL` 三者齐备，此时门经宿主 API
  自建 Provider/模型，并且只拆自己建的那些。

```bash
HOST_URL=http://127.0.0.1:48190 PG_CONTAINER=ai1rb-pg PG_DB=ai1rb \
AI1_EMBEDDING_BASE_URL=http://127.0.0.1:48193 \
AI1_EMBEDDING_API_KEY=stub-key \
AI1_EMBEDDING_MODEL=mock-embedding-1024 \
KEELBASE_ADMIN_PASS='<口令>' \
node scripts/run-ai1-knowledge-scenarios.mjs
```

退出契约（`:70-74`、`:244`）：

| 退出 | 含义 | 读数 |
|---|---|---|
| `0` | 绿 | `13 ok / 0 failed`、`READING kbCreated=1 bothDocsVectorized=1 hitAt0IsDocA=1` |
| `1` | 断言失败，或宿主没在跑 | 红 —— 读 `FAIL` 行 |
| `2` | 判不了：没配嵌入，或给的模型 id 读不出来/不是开启中的 `type=1` | 打印 `SKIP …`；**不是通过** |

门会自建知识库、两篇文档、全部向量化、检索、断言第 0 条是带本轮标记的文档 A，然后删掉自己的知识库
（连带向量表），并只拆本轮自建的 Provider/模型（`:171-239`）。

### 5.2 租户 B 门

`scripts/run-ai1-tenant-b-scenarios.mjs` 使用同样两种前置（`:89-92`）。它还需要 AI1 权限行：库里没有那四行
菜单时直接 exit **2**（`:208-214`；`sql/keelbase-ai1-permissions.sql`，引导脚本已灌）。

```bash
HOST_URL=http://127.0.0.1:48190 PG_CONTAINER=ai1rb-pg PG_DB=ai1rb \
AI1_EMBEDDING_MODEL_ID=<modelId> \
KEELBASE_ADMIN_PASS='<口令>' \
node scripts/run-ai1-tenant-b-scenarios.mjs
```

它做什么：先建 tenant-1 知识库、文档、向量化与检索作正对照；再经 system API 建出**真实的** tenant-B
（套餐、租户、`tenant_admin` 角色/用户）；以 tenant-B 登录去读 tenant-1 的知识库 id；并从 PostgreSQL 读行布局
（`:258-407`）。

一次运行里要看到的读数：

| 读数 | 预期 |
|---|---|
| tenant-1 正对照 | 知识库建成、`vectorize-all 1/0`、检索 `code=0`、第 0 条是自己的文档 |
| tenant-B `/ai1/knowledge/get` | `code 0` + `data:null` → `row-level`；`code 0` **带行** 即 `leak` |
| tenant-B `/ai1/knowledge/search` | `1041002000` → `row-level`；返回命中列表即泄漏 |
| tenant-B 知识库分页 | `total=0` |
| tenant-B 对该库的文档分页 | `total=0` |
| tenant-B token + tenant-1 头 | `403 您无权访问该租户的数据` → `header-check`（只作对照，绝不作证明） |
| SQL | 知识库行属于租户 1；同 id 在 tenant-B 下 0 行 |
| 末行 | `0 failed` |

退出：`0` 绿；`1` 断言失败 / 宿主没在跑 / 夹具建不起来；`2` 判不了（没配嵌入，或权限行缺失）
（`:71-72`、`:440`）。

收尾：门始终删掉自己的知识库、向量表，并只拆本轮自建的 Provider/模型。**tenant-B 夹具默认保留**，便于下次
复用；要给 `AI1_TENANT_B_CLEANUP=1` 才会在同一次里拆掉夹具（租户、用户、角色、套餐）（`:420-431`）。若夹具
早已存在且口令不同，tenant-B 登录会失败；用一次 `AI1_TENANT_B_CLEANUP=1`，或改
`AI1_TENANT_B_USER` / `AI1_TENANT_B_PASSWORD`。

### 5.3 接线与套件

- `scripts/gates.mjs` 把 `ai1-knowledge` 登记为一道普通的 `real-stack-gates` 门：`job:
  'real-stack-gates'`、`prereq: 'stack'`、`undecidedExitCode: 2`、`cmd: ['node',
  'scripts/run-ai1-knowledge-with-stub.mjs']`（`:444-449`）。`LOCAL_ONLY` 已空（`:547`）。条目仍按
  上面两种形式探测前置（`detectAi1Embedding`，`:1013-1032`），故手动跑时两种都不给仍 exit 2，而不是
  假装断言过。
- 入库的包装脚本在自身进程里起 stub、把 `AI1_EMBEDDING_*` 指到它分配的端口、跑同一个场景脚本，并在
  结束时一定关掉 stub；调用方若已给嵌入配置，则不另起 stub。CI 的 `real-stack-gates` 作业在步骤
  `Gate — AI1 knowledge (13 ok expected)` 里跑它（`.github/workflows/ci.yml:1555`）。
- `scripts/run-all-scenarios.sh` 的固定顺序里仍是裸场景脚本（排在 AI1 CRM 门之后，`:154`），紧接着
  是租户 B 门（`:155`）—— 包装脚本不会被它发现。租户 B 门**不在** `gates.mjs`、**也不在** CI，只从
  这个脚本跑。门自报 exit 2 时记为 **SKIP**，原因取它自己那行 `SKIP `；没断言任何东西的一步绝不算绿
  （`:270-284`）。

## 六、验证清单

| # | 检查 | 留什么证据 | 通过读数 |
|---|---|---|---|
| 1 | 数据存储是一次性的 | 容器名、端口、`PG_DB` | 两容器在跑；`PG_CONTAINER` 对得上 |
| 2 | 宿主构建与启动 | `git rev-parse HEAD`、jar mtime、`KEELBASE_SKIP_RUNTIME_BYTES` 取值 | `/actuator/health` 应答；`/app/capabilities` 200 |
| 3 | 嵌入行存在 | seed JSON | 预期 Provider 下恰有一行启用的 `type=1` 模型 |
| 4 | 维度是真的 | `pg_attribute` 输出 | `vector(<D>)` = seed 的 `dimension` |
| 5 | 建库 | 知识库 id、`embedding_model_id` | 非零 id；模型对得上 |
| 6 | 文档入库 | 文档 id | 行在，向量化前 `status=0` |
| 7 | 向量化 | `vectorize-all` 输出、文档行 | `N/0`；每篇 `status=1`、`chunk_count>0` |
| 8 | 检索 | 检索 JSON | `code=0`；第 0 条是预期文档且带本轮标记 |
| 9 | 重启 | 重启前后检索 | 同一文档 id；分数差 1e-6 内 |
| 10 | 助手绑定 | 绑定脚本 JSON | `knowledgeBaseIds` 含该库；`changed` 符合预期 |
| 11 | 知识库门 | 控制台输出 | exit 0；`13 ok / 0 failed` |
| 12 | 租户 B 门 | 控制台输出 + SQL 注记 | exit 0；`0 failed`；`getB=row-level searchB=row-level pageTotalB=0` |
| 13 | 收尾 | SQL + `pg_tables` | 知识库行已删；`knowledge_base_<id>` 已删；只剩预期的活跃行 |

空格即失败，不能当 0。

## 七、常见错误与处置

| 症状 | 含义 | 出处 | 处置 |
|---|---|---|---|
| `1041001006 所选模型不是嵌入模型` | 选的模型是 `type=0`，不是嵌入模型 | `Ai1KnowledgeBaseServiceImpl.java:175-180`；`Ai1ErrorCodeConstants.java:27` | 在该 Provider 下建/选 `type=1`、`status=0` 的模型；控制台空态与提交前校验会指向「AI 助手 → 供应商」（`keelbase-ui/host-patches/0010-ai1-embedding-empty-state.patch:15-19`、`:84-91`） |
| `1041002000 知识库不存在` | 按租户收窄的行查询没查到：不存在、已删，或属于别的租户 | `/search` → `validateKnowledgeBaseExists`（`Ai1KnowledgeBaseServiceImpl.java:121-128`、`:156-160`） | 若这是 tenant-B 读 tenant-1，就是**预期的行级拒绝**；若 tenant-1 读自己的库也报它，重核 id 与 `deleted` |
| `/get` 返回 `code 0` + `data:null` | 同一条按租户收窄的 `selectById` 没查到行；控制器**不抛**缺失 | `Ai1KnowledgeBaseController.java:86-93`；`Ai1KnowledgeBaseServiceImpl.java:116-119` | 同租户 id 下意为「不存在」；tenant-B 下即行级结果。`null` 本身**不能**区分「不存在」与「他租户」—— 要连同 `/search`（`1041002000`）、分页 total 与 SQL 行检查一起读 |
| tenant-B `/get` 返回 `code 0` **带行** | 跨租户泄漏 | 分类器 `classifyKnowledgeGet`，`run-ai1-tenant-b-scenarios.mjs:117-131` | 红；停止；查租户拦截器 / `@TenantIgnore` |
| `403 您无权访问该租户的数据` | 租户**头校验**在控制器之前拒绝；与行级过滤是两种机制 | `run-ai1-tenant-b-scenarios.mjs:94-115` | 它是对照，不是证明；tenant-B 用自己的头调用必须走到行查询，而不是这个 403 |
| 门 exit `2` 且打印 `SKIP` | 没配嵌入（或模型 id 读不出来/不是启用的 `type=1`）；门什么都没断言 | `run-ai1-knowledge-scenarios.mjs:61-74`；`gates.mjs:1010-1037` | 设 `AI1_EMBEDDING_MODEL_ID` 或三个变量后重跑；绝不把 SKIP 记成绿 |
| `run-server.sh` 在 JVM 之前 exit `2` | `AI1_EMBEDDING_*` 只给了一部分，或缺 `KEELBASE_ADMIN_PASS` | `scripts/run-server.sh:138-153` | 三个全给或全不给；要装配/绑定就给管理员口令 |
| seed exit `3` | 端点不可达、非 2xx、没有 `data[0].embedding`，或维度不符 | `scripts/seed-ai1-embedding-model.mjs:105-123`、`:172-182` | 核对**基址**（不是 `/embeddings`）、密钥、路由与预期维度 |
| 模型维度是 `<D> ≠ 1536`，表却是 `vector(1536)` | 第一次建表时 provider 不可达，`PgVectorStore` 回退到 1536 | `ai1-real-provider-acceptance-1205.md` 第四节 | 第一次向量化前先确认健康；provider 恢复后删库重建 |
| 向量化失败 `1041003005`、文档 `status=2` | 嵌入调用或 PostgreSQL 写入失败（常见于换模型后维度不一致） | `Ai1KnowledgeDocumentServiceImpl.java:216-234`；`Ai1ErrorCodeConstants.java:45` | 读表 DDL；换维度要**新建知识库** —— `updateKnowledgeBase` 只失效缓存（`Ai1KnowledgeBaseServiceImpl.java:71-85`），不改已有表 |
| 检索失败 `1041002002` | 向量检索外层的非业务异常（provider 挂、维度不符、pgvector 错误） | `Ai1KnowledgeBaseServiceImpl.java:156-170`；`Ai1ErrorCodeConstants.java:36` | 修 provider/表；没有全文兜底 |
| 绑定 exit `6` | 助手已绑别的库 | `scripts/bind-ai1-console-assistant-kb.mjs:126-131` | 先在控制台清掉；脚本不覆盖 |
| 绑定 exit `5` | 助手 `9001` 不在 | `:96-100` | 先灌 `sql/keelbase-assistant-agent.sql` |
| 租户 B 门 exit `2`，`ai1-knowledge-menus=missing` | AI1 权限四行缺失 | `run-ai1-tenant-b-scenarios.mjs:208-213` | 跑 `sql/keelbase-ai1-permissions.sql`（数据存储引导已灌） |
| 既有租户 B 夹具登录失败 | 夹具是用别的口令建的 | `:83-87`、`:330-340` | 用一次 `AI1_TENANT_B_CLEANUP=1`，或设 `AI1_TENANT_B_USER` / `AI1_TENANT_B_PASSWORD` |
| `1041000006 配置(…)无法解析` | Provider 行里的 `${ENV_VAR}` 占位符解析不到 | `ai1-real-provider-acceptance-1205.md` §5.3 | 导出占位符指名的变量，或在一次性库里存字面密钥 |

## 八、stub 与真 provider：边界与不可声称项

### 8.1 stub 证明什么

确定性 1024 维 stub 证明的是**宿主**那条路：Provider 行 → `OpenAiEmbeddingModel` → 分片 → pgvector 表 →
HNSW 检索 → 命中排序。它**不**证明任何真实 provider 的兼容性、嵌入质量或生产召回。用 stub 测出的召回数字
都不是生产召回数字（`ai1-p0-acceptance-1203.md:9`）。

stub 运行可用这段措辞（T0）：

> 装配、向量化与检索是对一个 `<D>` 维确定性 stub 跑的。这证明的是宿主的 pgvector 路径，**不是**任何真实
> 嵌入 provider 的兼容性。没有调用真实 provider；这里的召回数字都不是生产召回数字。跨租户隔离
> `<未跑 | 只到头校验层>`。证据等级 E3（一台机器、一个操作者、外部 CI）；不是 E4。

### 8.2 真 provider 运行需要什么

只用一次性数据存储/宿主与合成语料。端点须满足（`ai1-real-provider-acceptance-1205.md` §1.3）：

- `POST <归一化基址>/embeddings`，`Content-Type: application/json`，`Authorization: Bearer <key>`；
- 请求体含 `model` 与 `input`；宿主不设 `dimensions`；
- 2xx 应答的 `data[0].embedding` 是非空数字数组；
- 同一模型每次返回的向量长度一致。

同一行里一起记：provider 类别、模型、维度、日期、宿主 SHA、seed 退出码与 JSON、`vectorize-all` 计数、
检索第 0 条、召回读数（如有）、`vector(D)`、收尾读数。没有模型与维度的数字，不算读数。

成本按 provider 自己的价目表计；验收语料很小（机制门 2 篇文档 + 1 条查询；召回 harness 约 41 个分片 + 38 条
查询），再加探测。出境内容包括分片文本、其 `documentId` / `chunkIndex` 元数据、查询文本，以及字面探测
`probe` / `Test` / `Hello World`；**不**包括数据库、知识库元数据、租户 id、用户 id 或聊天历史
（`ai1-real-provider-acceptance-1205.md` §5.2）。密钥放仓外；seed 会把它**明文**写进
`ai1_provider.api_key`，只有跑完就删的一次性库可以接受。

### 8.3 证据等级与禁用措辞

同一操作者、同一台机器，即使断言全绿，也是 **E3** —— 一台机器、一个操作者、外部 CI。**不是** E4，也不是
「用户验证」（§6.1）。不得写「已验收」「可交付」「生产可用」。允许的措辞有边界：「在 `<provider>`、模型
`<model>`、维度 `<D>`、`<日期>`，宿主的知识库路径端到端跑通」；「本合成语料上 recall@3 `<x>`；不是生产
估计」；「在本栈上用真实 tenant-B 用户测到行级租户隔离」；「本次用了 `KEELBASE_SKIP_RUNTIME_BYTES=1`；
不主张跑的是发布版字节」（§6.3）。

此前那次云端读数（`qwen3.7-text-embedding`、1024 维、20 篇合成文档上 recall@3 = hit@1 = MRR = 1.000，
2026-12-03）只是**一条** E3 数据点；按 T3 引用，不得变成生产主张（`ai1-p0-acceptance-1203.md` §7）。

## 九、宿主 UI 构建与部署

控制台**不在本仓**。上游把 `yudao-ui/yudao-ui-admin-vue3` 留成占位目录；`scripts/build-host-ui.sh`
拉取钉住的那棵树、用上游自己的工具链构建、把本仓的覆盖层与补丁铺到检出上，再把 KeelBase 皮肤注入
产物。本节就是这一步；它不改任何脚本，下面每条路径都读自脚本（`scripts/build-host-ui.sh:76-115`）。

### 9.1 前置

| 项 | 要求 | 怎么读 |
|---|---|---|
| Node | 18+（`fetch`、`AbortSignal.timeout`） | `node --version` |
| pnpm | 9.15.9，经 corepack 取用；不必全局安装 | corepack 在就用（`:415`）；否则用 `PATH` 上的 `pnpm`，再不行退 `npm` |
| 上游钉 | 提交 `9bd6a91286573af70874ebd9c23d73177dd8001d`，不是分支 | `KEELBASE_YUDAO_UI_REF` 默认值（`:81`） |
| 网络 | 仅首次构建需要：上游镜像与 npm 源 | `https://gitee.com/yudaocode/yudao-ui-admin-vue3.git`、`https://registry.npmmirror.com` |
| 检出 | `target/yudao-ui-admin-vue3`（被 gitignore，一次性） | `git -C target/yudao-ui-admin-vue3 rev-parse --short HEAD` ⇒ `9bd6a91` |
| 产物 | `target/yudao-ui-admin-vue3/dist-prod/` | `ls target/yudao-ui-admin-vue3/dist-prod/index.html` |

钉的是**提交**，因为补丁是对着那一棵树写的。抬钉是**与补丁一起**做的刻意编辑——全部补丁都要重基；
这一行从不单独改（`:61-75`）。

### 9.2 补丁、覆盖层、删除清单

脚本先把检出复位到钉住的上游，再铺增量，故重复构建是幂等的。顺序如下（`:254-395`）：

1. **删除清单** —— `keelbase-ui/host-removals.txt` 列出产品不发的路径（`src/views/im`、`src/api/im`）；
   逐条删除，上游已没这条路径就**失败**。
2. **覆盖层** —— `keelbase-ui/host-overlay/` 下 74 个文件复制进检出；它们只**新增**文件，从不替换上游的。
3. **补丁** —— `keelbase-ui/host-patches/*.patch`，共 **11 份**（`0001`–`0011`），按文件名顺序应用。
   每份先 `git apply --check`；贴不上的补丁让构建以 exit 1 停下——**绝不跳过**。
4. **厂商主机清扫** —— `scripts/sweep-vendor-hosts.mjs` 清空指向别家产品主机的链接，构建的 §2c 再断言
   一条都没进产物。

不构建、只验补丁（2026-12-06 在钉住的树上实测）：

```bash
git -C target/yudao-ui-admin-vue3 checkout -- .
for p in "$PWD"/keelbase-ui/host-patches/*.patch; do
  git -C target/yudao-ui-admin-vue3 apply --check "$p" \
    && git -C target/yudao-ui-admin-vue3 apply "$p" || exit 1
done
```

读数：11/11 在 `9bd6a91` 上干净应用，`git apply --check` 无一失败。构建本身重复的正是这条序列。

### 9.3 构建

```bash
bash scripts/build-host-ui.sh
# ⇒ target/yudao-ui-admin-vue3/dist-prod/
```

| 选项 | 作用 |
|---|---|
| （无） | 缺检出就拉取，装依赖、铺增量、构建、注入；默认皮肤 `harbor` |
| `--skip-build` | 只对**已有产物**注入视觉层；**不**装依赖、不构建、不铺补丁与覆盖层；产物不是本皮肤构建的就拒绝复用 |
| `KEELBASE_UI_SKIN=product` | 构建更早的产品皮肤，而非 `harbor` |
| `KEELBASE_YUDAO_UI=<目录>` | 用已有检出，不拉 `target/yudao-ui-admin-vue3` |

其余构建期设置都以环境变量传入（`:54-70`、`:433-476`）：`KEELBASE_YUDAO_UI_TITLE`（页面标题，默认
`KeelBase`）、`KEELBASE_YUDAO_UI_TENANT`（登录表单预填租户，默认 `KeelBase`）、
`KEELBASE_YUDAO_UI_BASE_URL`（接口源；**留空**即同源）、`KEELBASE_YUDAO_UI_DOCALERT`（上游文档提示条，
默认关）、`KEELBASE_YUDAO_UI_BAIDU_CODE`（默认空：不发统计请求）、`KEELBASE_AUDIT_SCAN_ROWS`（审计
行数上限，默认 1000）。

构建用检出里的锁目录（`.keelbase-build.lock`）串行化；同时有第二个构建就以 exit 3 停下。它写进产物的有：
`keelbase-theme.css` 与 `keelbase-host.css`（在 `index.html` 里**最后**链入，以覆盖应用自己的样式表）、
`keelbase-avatar.svg`、`keelbase-favicon.svg`（上游 `favicon.ico` 被删掉），以及
`keelbase-governance-boundary.json`——没有最后这份，控制台的治理页什么都不画，产物缺它构建会失败。

读数（本 worktree，2026-12-06）：**exit 0**；**11/11** 补丁全部应用；Vite 一步 `built in 52.91s`，
整个脚本 `real 1m50.393s`（从新克隆的钉住检出起算，含装依赖）。产物带两份样式表、头像与 favicon、以及
`keelbase-governance-boundary.json`（30,949 字节），产物里没有 `localhost:48080`。用
`serve-host-ui.mjs` 本地起服务，页面与 `keelbase-theme.css` 均 200，而未接后端的 `/admin-api` 调用
返回 **502**，不是静默的 `index.html`。此前 2026-12-05 的读数是 11/11 补丁、exit 0
（`ai1-module-i18n-1205.md`）。

### 9.4 服务与访问

构建产物**故意**把接口打成**同源**（构建时清空 `VITE_BASE_URL`），故本地光有静态服务不够：每个
`/admin-api` 请求都会被 SPA 兜底接走，返回 `index.html`、状态码 200，应用把它读成一次空成功。两种
受支持的做法：

**本地核验。** `scripts/serve-host-ui.mjs` 在根路径服务产物，并把接口路径代理到宿主，规则照
`deploy/demo-ecs/admin-nginx.conf`：

```bash
node scripts/serve-host-ui.mjs \
  --dir target/yudao-ui-admin-vue3/dist-prod \
  --port 18099 --backend http://127.0.0.1:48080
# 页面：http://127.0.0.1:18099/
```

代理的前缀：`/admin-api/`、`/app-api/`、`/druid/`、`/app/`、`/audit/`，以及 `/ai/` 下运行时自己的路径
（`/ai/task`、`/ai/chat/stream`、`/ai/conversations` 等；`/ai/chat` 只在 `POST` 时）。脚本启动时会探一次
后端是否可达；代理失败报成失败，绝不用 `index.html` 作答。

**部署到机器。** 把产物放到位，让 compose 里的 admin 容器来服务：

```bash
# 在机器上，/opt/keelbase-yudao（demo2）：
cp -r dist-prod/* ui/
docker compose up -d admin
```

`deploy/demo-ecs/docker-compose.yml` 的 `admin` 服务是 `nginx:alpine`，把 `./ui` 挂到
`/usr/share/nginx/html`、把 `deploy/demo-ecs/admin-nginx.conf` 作为站点块。那个块在 `/` 服务 SPA，把
`/admin-api/`、`/app-api/` 转到 `yudao-server:48080`，再把 `/app/`、`/ai/`、`/audit/` 转到宿主根路径；
它还给 `index.html` 设 `no-store`、给 `/assets/` 设长缓存，因为每次构建都会给资源改名。外层宿主 nginx
把整个站点转到 `yudao-admin`。

原有静态托管也行，只要复现那两条规则：SPA 回落到 `index.html`，接口前缀代理到宿主。没有第二条，页面
照常渲染、每次调用却都失败。

### 9.5 验收

| 检查 | 通过读数 |
|---|---|
| 页面加载 | 标题 `<title>KeelBase</title>`；页签图标是 KeelBase 的 favicon |
| 登录 | 种下的管理员（新种子 `Admin@2026$KeelBase`，上游默认 `admin123`；§1.3）进得了控制台 |
| AI1 知识库页 | 「AI 助手 → 知识库」（`/ai1/knowledge`）列出 §3.1 建的知识库 |
| 空态（补丁 0010） | 没有 `type=1` 模型时新建知识库，表单给出指向「AI 助手 → 供应商」的提示，提交被拒并给同一指引 |
| 语言切换（补丁 0011） | 顶栏语言开关把知识库各页与页级说明切成英文，再切回中文 |
| 接口失败不静默 | 后端错时得到 502/代理错误，而不是空白页或空的 200 |

知识库页需要 AI1 的四条权限行；数据存储引导会灌 `sql/keelbase-ai1-permissions.sql`（租户 B 门也会
检出它们缺失，§5.2）。

### 9.6 失败排查

| 症状 | 含义 | 处置 |
|---|---|---|
| `patch does not apply cleanly: 000X-…` | 上游已越过钉，或 `KEELBASE_YUDAO_UI_REF` 不对 | 重基补丁；不跳过、也不单独抬钉 |
| exit 3，`another build is laying our delta on … (lock: …)` | 同一检出上有第二个构建 | 等它结束；若它崩了，删掉 `.keelbase-build.lock` |
| `no checkout at …` / `cloning the admin UI failed` | 没有本地检出且镜像不可达 | 重试，或用 `KEELBASE_YUDAO_UI` 指一个已有检出 |
| `ERR_PNPM_TARBALL_URL_MISMATCH` / `ERR_PNPM_IGNORED_BUILDS` | pnpm 不是钉住的大版本（9） | 让 corepack 跑 `pnpm@9.15.9`；别用全局 pnpm 12 |
| `no sass found` | 依赖没装（例如对空检出用 `--skip-build`） | 去掉 `--skip-build` 跑 |
| `refusing to reuse … it was not built with the 'harbor' skin` | 已有产物早于 Harbor 更名，或是 `product` 皮肤 | 完整重建（`bash scripts/build-host-ui.sh`） |
| `no built page at …/dist-prod/index.html` | 应用构建没跑完，或 `--skip-build` 用得太早 | 看上面的构建输出；去掉 `--skip-build` 重跑 |
| 页面能开，但登录/接口调用失败，或页面空白 | 服务端没有 `/admin-api` 代理，SPA 兜底用 `index.html` 作答 | 走 `serve-host-ui.mjs` 或 `admin-nginx.conf` |
| 构建说页面仍把接口指向构建机 | `VITE_BASE_URL` 漏进了产物 | 让 `KEELBASE_YUDAO_UI_BASE_URL` 留空，或设为真实接口源，再重建 |
| `the offline icon set is stale` | 上游在图标集生成之后新增了图标引用 | `node scripts/gen-offline-icons.mjs` |
| 英文页出现 `@` 处渲染成空白 | vue-i18n 把 `@` 当链接消息标记 | 在词条里转义为 `{'@'}`；补丁 0011 已对其携带的串这样处理 |

## 十、收尾

```bash
docker rm -f ai1rb-pg ai1rb-redis
```

删数据存储之前先取收尾读数：知识库行已删、`knowledge_base_<id>` 已删、Provider/模型活跃行符合预期
（软删行按 `@TableLogic` 保留，属正常，`ai1-closeout-1205.md` 第二节 A6）。若知识库仍绑在助手 `9001` 上，
删除会被拒，须先清绑定（`Ai1KnowledgeBaseServiceImpl.java:98-101`）。

---

*未改代码、未起容器、未发外部调用；本文件已本地提交到 `KeelBase-Vue-Pro/handoff/`（未推送）；
另在 `KeelBase-Private/notes/会话认领约定.md` 表尾追加一行（未提交）。*
