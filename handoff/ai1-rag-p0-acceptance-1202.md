# AI1 RAG P0 acceptance plan / AI1 RAG P0 验收方案

**Status.** Plan only. It changes no code, no schema, no seed, no configuration. Prepared 2026-12-02 for the delivery mainline (Java `ai1` knowledge base). **Implementation timing is deferred to the weekend CTO meeting's ruling (the 2026-12-05 review); this is a proposal, not an approved scope.**
**Scope.** `yudao-module-ai1-springai` + `sql/keelbase-ai1.sql`: one live, repeatable proof that the delivery mainline's RAG works end to end, plus a gate that keeps it working.
**Out of scope.** Hybrid retrieval, rerank, retrieval evaluation, PDF/DOCX parsing, auto-vectorisation, a rewrite, or any change to the production seed.
**Sources read.** `Ai1RagTool`, `Ai1KnowledgeBaseServiceImpl`, `Ai1KnowledgeDocumentServiceImpl`, the knowledge controllers and VOs, `YudaoAi1Properties`, `Ai1LlmModelFactory`, `sql/keelbase-ai1.sql`, `sql/keelbase-assistant-agent.sql`, `scripts/run-ai1-crm-scenarios.mjs`, `scripts/run-all-scenarios.sh`, `scripts/gates.mjs`, `scripts/bootstrap-gates-datastore.sh`, commit `91ea382d99` (Milvus → pgvector) and `63bbba70a1` (governed retrieval).

---

# English

## 0. Disposition

Submitted 2026-12-02 as a proposal. **When to implement waits for the weekend CTO meeting's ruling (the 2026-12-05 review).** Nothing in this document is approved scope yet; do not start the gate, the stub or the seed changes until that ruling says so.

## 1. Why this plan

The delivery mainline already has the structure of a RAG knowledge base: pgvector storage, one table per knowledge base, tenant-scoped rows, HNSW cosine index, chunking, a vectorise endpoint, a search endpoint, and retrieval routed through `Ai1ToolGovernor`. What it does **not** have is a single end-to-end reading:

- Commit `91ea382d99` records the migration from Milvus to pgvector as **not verified end to end**: `ai1_model` had 0 rows, so "still hits after a restart" and "no cross-tenant leak" were never run.
- The seed (`sql/keelbase-assistant-agent.sql:63`) creates only a `type=0` chat model. No seed file in the repository creates a `type=1` embedding model.
- `Ai1KnowledgeBaseServiceImpl.createKnowledgeBase` validates the embedding model first, so without one a knowledge base cannot be created at all.
- The seeded console assistant has `knowledge_base_ids = NULL`, so the default assistant uses no knowledge base.
- `Ai1RagToolTest` covers `split`; `Ai1RagToolConcurrencyTest` mocks the store to check assembly. Neither is a live pgvector round-trip, and `run-all-scenarios.sh` contains no knowledge-base gate (only `run-ai1-crm-scenarios.mjs`).
- `searchKnowledgeBase` throws `KNOWLEDGE_BASE_SEARCH_FAIL` on failure; unlike the NestJS line, there is no full-text fallback.

So the honest status is **implemented but unverified**, not **broken** and not **proven**. P0 turns that into a reading.

## 2. Acceptance criteria

| # | Criterion | Falsifiable reading |
|---|---|---|
| **A1** | A knowledge base can be created with an embedding model | `POST /ai1/knowledge/create` returns a non-zero id; `ai1_knowledge_base.embedding_model_id` names the fixture model |
| **A2** | A document can be vectorised | `POST /ai1/knowledge/document/vectorize` returns a chunk count > 0; `ai1_knowledge_document.status = 1` (VECTORIZED) |
| **A3** | Retrieval returns the relevant document first | `GET /ai1/knowledge/search` returns the related fixture as hit 0, with its marker in `text`; the unrelated fixture is not hit 0 |
| **A4** | The vector store survives a restart | After stopping and starting the host, the same query returns the same hit 0 |
| **A5** | Another tenant cannot read the knowledge base | A tenant-B caller gets 404/empty for the tenant-A knowledge base and its search |
| **A6** | The gate cleans up after itself | The vector table `knowledge_base_<id>` is gone; fixture provider/model/KB/doc rows are gone; no audit rows are deleted |

A1–A3 and A6 are the minimal gate. A4 and A5 are the two criteria the migration commit named and are required for the "usable" claim, but they cost extra fixture work; see §9 for the scope decision.

## 3. Fixture architecture

### 3.1 Deterministic embedding stub (new file)

`scripts/ai1-embedding-stub.mjs`, a single Node HTTP server:

- Listens on an ephemeral port (`server.listen(0)`) and prints the port on stdout; the gate starts it as a child process and reads the line.
- Serves `POST /v1/embeddings` with an OpenAI-compatible body `{ model, input }` and response `{ object: "list", data: [{ object: "embedding", index: 0, embedding: [...] }], model, usage: {...} }`.
- Builds the vector deterministically: character bigrams for CJK and word tokens for ASCII are hashed into a fixed 256-dimension vector, counts summed, then L2-normalised. No network, no clock, no randomness.
- Returns 256 dimensions. `PgVectorStore` creates the table from the embedding model's dimensions, so the fixture table is `vector(256)`; this also proves the line is not hard-coded to 1536.
- Serves `GET /health` for the gate's readiness loop; logs each request to a file so the gate can assert that search actually embedded the query.

### 3.2 Gate (new file)

`scripts/run-ai1-knowledge-scenarios.mjs`, following the shape of `run-ai1-crm-scenarios.mjs`:

- `HOST_URL`, `PG_CONTAINER`, `PG_DB`, `TENANT_ID`, `ADMIN_USER` + `resolveAdminPassword`, the same `psql` docker-exec helper, the same retry-once-on-500 rule.
- Starts the stub, waits for `/health`, and stops it on exit.
- Creates the provider and the embedding model through the host's own APIs (`/ai1/provider/create`, `/ai1/model/create` with `type: 1`), not by raw SQL — the model page is the deployment's source, and the gate should exercise it.
- Creates the knowledge base and two documents through `/ai1/knowledge/create` and `/ai1/knowledge/document/create` (content only; no file upload needed).
- Calls `/ai1/knowledge/document/vectorize` for each document, then `/ai1/knowledge/search`.
- Reads `knowledge_base_<id>` and `ai1_knowledge_document` through `psql` for the persistence and status assertions.
- Deletes the documents and the knowledge base through the API (the KB delete drops the vector table after commit), then deletes the model and provider; drops the table by SQL only if the API cleanup failed.
- Prints `N ok / 0 failed` and exits non-zero on any failure, like the other gates.

### 3.3 Fixture content

| Fixture | Content | Purpose |
|---|---|---|
| Document A | A unique marker plus `年假按工龄计算：满一年五天，满三年十天。` | relevant hit |
| Document B | A unique marker plus `差旅报销需要在三十天内提交发票。` | unrelated hit |
| Query | `年假怎么算` | shares bigrams with A, not with B |

The two documents are required: with one row, a search returns it regardless of similarity, so the gate would prove only that the query did not crash. With two, hit 0 distinguishes a working vector path from an arbitrary row.

## 4. Gate flow

```
0. Preconditions
   - host answers GET /app/capabilities 200
   - select extversion from pg_extension where extname = 'vector'  -> non-empty
   - admin login
1. Stub
   - start scripts/ai1-embedding-stub.mjs on an ephemeral port
   - GET /health -> 200
   - POST /v1/embeddings {input:"probe"} -> 256 dimensions
2. Model chain (host APIs)
   - POST /ai1/provider/create {name, baseUrl:"http://127.0.0.1:<port>", apiKey:"gate-key", status:0}
   - POST /ai1/model/create {providerId, name, model:"mock-embedding-256", type:1, status:0}
3. Knowledge base
   - POST /ai1/knowledge/create {name, embeddingProviderId, embeddingModelId,
     chunkSize:200, chunkOverlap:20, topK:3, status:0}
4. Documents
   - POST /ai1/knowledge/document/create {knowledgeBaseId, name:"A", content:<A>}
   - POST /ai1/knowledge/document/create {knowledgeBaseId, name:"B", content:<B>}
5. Vectorise
   - POST /ai1/knowledge/document/vectorize?id=<A>
   - POST /ai1/knowledge/document/vectorize?id=<B>
   - select status, chunk_count from ai1_knowledge_document where id in (...)
   - select count(*) from knowledge_base_<id>
6. Search
   - GET /ai1/knowledge/search?id=<kb>&query=<URL-encoded 年假怎么算>&topK=3
   - assert data[0].documentId = A and data[0].text contains A's marker
   - assert data[0].score >= data[1].score (if scores are returned)
7. Restart (A4; see §5)
8. Cross-tenant (A5; see §5)
9. Cleanup (A6)
```

## 5. Restart and cross-tenant

### 5.1 Restart (A4)

The suite runs gates against a host it did not start, so a gate cannot restart it unnoticed. Two supported shapes:

- **One-off acceptance (required for the "usable" claim):** run the gate with `--phase=seed` (steps 0–6), stop and start the host with the same `run-server.sh` invocation, then run `--phase=verify` (step 6 again with the KB id written to a temp file). Quote both readings in the handoff.
- **CI (optional):** do not restart inside the workflow. CI runs the single-process gate (0–6, plus A5 if the tenant fixture is cheap). Restart is a local acceptance reading, not a CI criterion, unless a future runner owns the host lifecycle.

The gate writes `{kbId, docAId, docBId, marker}` to `target/ai1-knowledge-<pid>.json` so phase 2 can reuse it.

### 5.2 Cross-tenant (A5)

Preferred, live:

- Create tenant B and a tenant-B user through the host's own tenant/user APIs (admin token).
- Grant the user a role carrying `ai1:knowledge:query` and `ai1:knowledge:search`.
- Log in as tenant B; `GET /ai1/knowledge/get?id=<tenant-A KB>` must answer 404 (or a business "not exists"), and `GET /ai1/knowledge/search?id=<tenant-A KB>` must answer the same.
- Clean up tenant B, the user and the role; do not delete audit rows.

If the tenant fixture is judged too expensive for P0, the fallback is a SQL-level assertion plus a header-level negative:

- `select tenant_id from ai1_knowledge_base where id = <kb>` -> 1;
- send the same request with `tenant-id: 2` and the tenant-A token; record whether the host rejects it or returns empty.
This is weaker than a real tenant-B user; say so in the reading if the fallback is used.

## 6. Integration

| Where | Change |
|---|---|
| `scripts/run-all-scenarios.sh` | Add `run-ai1-knowledge-scenarios.mjs` to `ORDER`, after `run-ai1-crm-scenarios.mjs` and before the model-dependent gates. The discovery glob already finds it; `ORDER` fixes placement. |
| `scripts/gates.mjs` | Add `{ id: 'ai1-knowledge', job: 'real-stack-gates', prereq: 'stack', cmd: ['node', 'scripts/run-ai1-knowledge-scenarios.mjs'] }`. |
| `.github/workflows/real-stack.yml` | One gate step, after the database is seeded and the host is up. The stub is a child process, so no new service or secret is needed. |
| `.github/workflows/ci.yml` | Only if that workflow runs the same gate job; otherwise leave it to the Real-stack workflow, which C2/C3 count as a required workflow. |
| Gate step title | State the expected count, e.g. `Gate — ai1 knowledge (N ok expected)`, and update it when assertions change. |

The gate must not require `KEY_FILE`, a cloud key, or network access. That is the point of the stub: the delivery line's RAG is proven without a third-party account.

## 7. P0 assembly (separate from the gate)

The gate proves the machinery with a test model. Production still needs an embedding model. Two small items:

1. **Setup path.** A `scripts/seed-ai1-embedding-model.sh` (or a documented SQL with psql variables) that reads `AI1_EMBEDDING_BASE_URL`, `AI1_EMBEDDING_API_KEY`, `AI1_EMBEDDING_MODEL` and creates the provider/model rows through the APIs. It must fail closed when the variables are absent, not create a placeholder that fails at request time.
2. **Empty state.** When `ai1_model` has no `type=1` row, the knowledge page should say what is missing and link to the provider/model page, instead of failing at "create knowledge base" with a generic model error.

Recommended production embedding: an OpenAI-compatible endpoint. A local Ollama with `bge-m3` exposed at `/v1/embeddings` works because `ai1` creates each knowledge base's table from the model's own dimension (1024 for `bge-m3`); this line is not hard-coded to 1536. A cloud provider works the same way. Do not bake a key into the seed.

Optional: bind a demo knowledge base to the seeded console assistant only if the delivery wants RAG on by default. Otherwise leave `knowledge_base_ids` empty and let the operator bind it.

## 8. Effort, risks, closure

| Item | Estimate |
|---|---|
| Stub + gate A1–A3, A6 (single process) | 0.5–1 day |
| A4 restart phase (seed/verify + wrapper) | +0.5 day |
| A5 tenant-B fixture | +0.5 day |
| CI/registry wiring | +0.5 day |
| Production setup path + empty state | 0.5 day |

Risks:

- **Dimension inference.** The stub returns 256 dimensions; verify the created table is `vector(256)` after the first vectorise. If Spring AI's client asks for a different dimension, make the stub honor a `dimensions` field or return the inferred size; do not hard-code 1536. Name the fixture model something Spring AI does not know (e.g. `mock-embedding-256`): for a known name such as `text-embedding-3-small`, Spring AI's built-in dimension table returns 1536 without asking the stub, and the insert then fails.
- **Tenant fixture cost.** Creating tenant B, a user and a role is the largest single piece; decide in §9 whether it is P0 or P1.
- **Restart in CI.** Excluded; the restart reading is a one-off acceptance, not a workflow step.
- **Stub fidelity.** A deterministic stub proves the host's pgvector path, not a real provider's compatibility. Add one optional manual smoke against the chosen production embedding endpoint; do not put its key in CI.
- **Host locality.** The stub binds `127.0.0.1`, which works because `run-server.sh` starts the host on the same machine. A containerised host would need `host.docker.internal` or a shared network; state which one the gate assumes.
- **Cleanup.** The KB delete drops the vector table after commit; if the API cleanup fails, drop the table by SQL and say so. Never delete audit rows.

Closure (falsifiable):

- Fresh gates datastore, one live run: gate prints `N ok / 0 failed`.
- `run-all-scenarios.sh` includes the new gate and its reading.
- One restart reading: the same query returns the same hit 0 after a host restart.
- One cross-tenant reading: tenant B cannot see tenant A's knowledge base.
- The three readings are quoted with wall-clock time and the host SHA in a handoff note.

## 9. Decisions for the user

- **D1 — P0 scope.** Minimal gate (A1–A3, A6) or full P0 (add A4 restart, A5 cross-tenant). Recommendation: full P0, because A4 and A5 are exactly the criteria the migration commit left unverified.
- **D2 — production embedding.** Ollama `bge-m3` (local, 1024), an OpenAI-compatible cloud endpoint, or no default (empty state + setup script). Recommendation: local first for the delivery line; the per-KB table accepts its dimension.
- **D3 — demo binding.** Bind a demo KB to the console assistant, or leave it unbound. Recommendation: leave unbound until a real document set exists; a demo KB with placeholder text teaches the wrong thing.
- **D4 — CI placement.** Real-stack workflow only, or also `ci.yml`. Recommendation: Real-stack only, which C2/C3 already count.

## 10. What this plan does not decide

It does not choose the production corpus, the embedding model vendor, the chunk size for real documents, or whether hybrid/rerank is worth building. Those follow the P0 reading and a small retrieval evaluation, not this plan.

---

# 中文

## 〇、状态

2026-12-02 作为提案提交。**何时落地，等周末 CTO 例会的裁决（2026-12-05 复核）。** 本文档目前不是已批准的范围；裁决之前，不要开始门禁、stub 或种子改动。

## 一、为什么出这份方案

交付主线上 `ai1` 知识库的**结构**已经齐了：pgvector 存储、一个知识库一张表、租户隔离、HNSW 余弦索引、分片、向量化端点、检索端点，检索还经过 `Ai1ToolGovernor`。它缺的是**一次端到端读数**：

- 提交 `91ea382d99` 把向量库从 Milvus 换到 pgvector 时，自己写明**端到端没跑**：当时 `ai1_model` 0 行，“重启后仍命中”“跨租户不串”两条判据从未跑过。
- 种子 `sql/keelbase-assistant-agent.sql:63` 只建了一个 `type=0` 的对话模型，仓内没有任何种子建出 `type=1` 的嵌入模型。
- `Ai1KnowledgeBaseServiceImpl.createKnowledgeBase` 第一步就校验嵌入模型，所以没有嵌入模型时**连知识库都建不了**。
- 种子里的控制台助手 `knowledge_base_ids = NULL`，默认助手不挂任何知识库。
- `Ai1RagToolTest` 只覆盖 `split`；`Ai1RagToolConcurrencyTest` 用 mock 检查装配。两者都不是活的 pgvector 往返，`run-all-scenarios.sh` 里也没有知识库门禁（只有 `run-ai1-crm-scenarios.mjs`）。
- `searchKnowledgeBase` 失败时直接抛 `KNOWLEDGE_BASE_SEARCH_FAIL`；与 NestJS 那条线不同，这里没有全文兜底。

所以诚实的读数是**已实现、未验证**，不是**坏了**，也不是**已证明可用**。P0 就是把它变成一条读数。

## 二、验收判据

| # | 判据 | 可证伪的读数 |
|---|---|---|
| **A1** | 能用嵌入模型建出知识库 | `POST /ai1/knowledge/create` 返回非零 id；`ai1_knowledge_base.embedding_model_id` 指向夹具模型 |
| **A2** | 文档能向量化 | `POST /ai1/knowledge/document/vectorize` 返回分片数 > 0；`ai1_knowledge_document.status = 1`（VECTORIZED） |
| **A3** | 检索把相关文档排在第一 | `GET /ai1/knowledge/search` 的第 0 条是相关夹具，`text` 带它的标记；不相关夹具不在第 0 条 |
| **A4** | 向量库重启后仍在 | 停宿主、再起，同一查询仍返回同一第 0 条 |
| **A5** | 另一个租户读不到这个知识库 | 租户 B 的调用方对租户 A 的知识库与其检索得到 404/空 |
| **A6** | 门禁跑完自己收干净 | 向量表 `knowledge_base_<id>` 已删；夹具 provider/model/KB/doc 行已删；不删审计行 |

A1–A3 与 A6 是最小门禁；A4 与 A5 是换 pgvector 那次提交点名未验的两条，是“可用”主张必须补的，但夹具成本更高，见第九节的范围决定。

## 三、夹具结构

### 3.1 确定性 embedding stub（新文件）

`scripts/ai1-embedding-stub.mjs`，单文件 Node HTTP 服务：

- 监听临时端口（`server.listen(0)`），把端口打到 stdout；门禁以子进程启动并读这一行。
- 提供 `POST /v1/embeddings`，请求体 `{ model, input }`，响应 `{ object: "list", data: [{ object: "embedding", index: 0, embedding: [...] }], model, usage: {...} }`。
- 向量确定性生成：中文按字符二元组、英文按词切分，哈希进固定 256 维，累加计数后做 L2 归一。无网络、无时钟、无随机。
- 返回 256 维。`PgVectorStore` 按嵌入模型的维度建表，故夹具表是 `vector(256)`；这也顺带证明这条线没有写死 1536。
- 提供 `GET /health` 供门禁等就绪；把每次请求记到文件，供门禁断言检索确实嵌入了查询。

### 3.2 门禁（新文件）

`scripts/run-ai1-knowledge-scenarios.mjs`，形状照 `run-ai1-crm-scenarios.mjs`：

- `HOST_URL`、`PG_CONTAINER`、`PG_DB`、`TENANT_ID`、`ADMIN_USER` + `resolveAdminPassword`，同一套 `psql` docker-exec 助手，同一条“500 只重试一次”的规矩。
- 启动 stub、等 `/health`，退出时关掉。
- 经宿主自己的 API 建 provider 与嵌入模型（`/ai1/provider/create`、`/ai1/model/create`，`type: 1`），不直接写 SQL——模型页才是部署的模型来源，门禁应该走它。
- 经 `/ai1/knowledge/create` 与 `/ai1/knowledge/document/create` 建知识库与两篇文档（只传内容，不需要文件上传）。
- 对每篇文档调 `/ai1/knowledge/document/vectorize`，再调 `/ai1/knowledge/search`。
- 用 `psql` 读 `knowledge_base_<id>` 与 `ai1_knowledge_document`，断言持久化与状态。
- 经 API 删文档、删知识库（知识库删除会在提交后 drop 向量表），再删模型与 provider；只有 API 收尾失败时才用 SQL 兜底删表。
- 打印 `N ok / 0 failed`，任一失败 exit 非零，与其它门禁一致。

### 3.3 夹具内容

| 夹具 | 内容 | 用途 |
|---|---|---|
| 文档 A | 唯一标记 + `年假按工龄计算：满一年五天，满三年十天。` | 相关命中 |
| 文档 B | 唯一标记 + `差旅报销需要在三十天内提交发票。` | 不相关对照 |
| 查询 | `年假怎么算` | 与 A 共享二元组，与 B 不共享 |

两篇文档是必需的：只有一行时，检索无论相似度都会返回它，门禁只能证明“查询没崩”；有两行，第 0 条才能区分“向量路径在工作”与“随便返回了一行”。

## 四、门禁流程

```
0. 前置
   - 宿主 GET /app/capabilities 200
   - select extversion from pg_extension where extname = 'vector'  -> 非空
   - admin 登录
1. Stub
   - 起 scripts/ai1-embedding-stub.mjs，临时端口
   - GET /health -> 200
   - POST /v1/embeddings {input:"probe"} -> 256 维
2. 模型链路（经宿主 API）
   - POST /ai1/provider/create {name, baseUrl:"http://127.0.0.1:<port>", apiKey:"gate-key", status:0}
   - POST /ai1/model/create {providerId, name, model:"mock-embedding-256", type:1, status:0}
3. 知识库
   - POST /ai1/knowledge/create {name, embeddingProviderId, embeddingModelId,
     chunkSize:200, chunkOverlap:20, topK:3, status:0}
4. 文档
   - POST /ai1/knowledge/document/create {knowledgeBaseId, name:"A", content:<A>}
   - POST /ai1/knowledge/document/create {knowledgeBaseId, name:"B", content:<B>}
5. 向量化
   - POST /ai1/knowledge/document/vectorize?id=<A>
   - POST /ai1/knowledge/document/vectorize?id=<B>
   - select status, chunk_count from ai1_knowledge_document where id in (...)
   - select count(*) from knowledge_base_<id>
6. 检索
   - GET /ai1/knowledge/search?id=<kb>&query=<URL 编码的 年假怎么算>&topK=3
   - 断言 data[0].documentId = A 且 data[0].text 含 A 的标记
   - 断言 data[0].score >= data[1].score（若返回分数）
7. 重启（A4，见第五节）
8. 跨租户（A5，见第五节）
9. 收尾（A6）
```

## 五、重启与跨租户

### 5.1 重启（A4）

套件里的门禁跑在“别人起好的宿主”上，门禁不能悄悄重启它。两种受支持的形态：

- **一次性验收（“可用”主张必需）：** 门禁用 `--phase=seed` 跑 0–6 步，用同一个 `run-server.sh` 停掉再起宿主，再用 `--phase=verify` 重跑第 6 步（知识库 id 从临时文件读）。两次读数都写进交接件。
- **CI（可选）：** 工作流内不重启。CI 跑单进程门禁（0–6，A5 若夹具便宜就带上）。重启是本地验收读数，不是 CI 判据，除非将来有 runner 自己管宿主生命周期。

门禁把 `{kbId, docAId, docBId, marker}` 写到 `target/ai1-knowledge-<pid>.json`，供第二阶段复用。

### 5.2 跨租户（A5）

首选，活测：

- 经宿主自己的租户/用户 API 建租户 B 与租户 B 用户（admin token）。
- 给该用户一个带 `ai1:knowledge:query` 与 `ai1:knowledge:search` 的角色。
- 以租户 B 登录；`GET /ai1/knowledge/get?id=<租户 A 的知识库>` 必须答 404（或业务“不存在”），`GET /ai1/knowledge/search?id=<同一个>` 同样。
- 收尾删租户 B、用户、角色；不删审计行。

若租户夹具被判为 P0 太贵，退一步用 SQL 断言加头部负测：

- `select tenant_id from ai1_knowledge_base where id = <kb>` -> 1；
- 同一个请求带 `tenant-id: 2`、用租户 A 的 token；记录宿主是拒绝还是返回空。
这比真租户 B 用户弱；若采用，读数里要写明。

## 六、接入

| 位置 | 改动 |
|---|---|
| `scripts/run-all-scenarios.sh` | 把 `run-ai1-knowledge-scenarios.mjs` 加进 `ORDER`，放在 `run-ai1-crm-scenarios.mjs` 之后、依赖模型的门之前。发现用的 glob 已经能发现它，`ORDER` 只定位置。 |
| `scripts/gates.mjs` | 加 `{ id: 'ai1-knowledge', job: 'real-stack-gates', prereq: 'stack', cmd: ['node', 'scripts/run-ai1-knowledge-scenarios.mjs'] }`。 |
| `.github/workflows/real-stack.yml` | 一个门禁步骤，放在灌库之后、宿主起来之后。stub 是子进程，不需要新服务或新密钥。 |
| `.github/workflows/ci.yml` | 只有当它也跑同一组门禁时才加；否则交给 Real-stack 工作流——C2/C3 已把它算作必需工作流。 |
| 门禁步骤标题 | 写预期条数，如 `Gate — ai1 knowledge (N ok expected)`，断言变化时同步改。 |

门禁不得依赖 `KEY_FILE`、云端密钥或网络。stub 的意义就是：不用第三方账号也能证明这条线的 RAG。

## 七、P0 装配（与门禁分开）

门禁用测试模型证明机器能转；生产仍需要嵌入模型。两件小事：

1. **配置路径。** 一个 `scripts/seed-ai1-embedding-model.sh`（或带 psql 变量的文档化 SQL），读 `AI1_EMBEDDING_BASE_URL`、`AI1_EMBEDDING_API_KEY`、`AI1_EMBEDDING_MODEL`，经 API 建 provider/model。变量缺失时**失败关闭**，不要建一个请求时才失败的占位行。
2. **空状态。** 当 `ai1_model` 没有 `type=1` 行时，知识库页面应说明缺什么、链到 provider/model 页，而不是在“建知识库”时抛一个泛泛的模型错误。

生产嵌入建议：OpenAI 兼容端点。本地 Ollama 把 `bge-m3` 暴露在 `/v1/embeddings` 也可行，因为 `ai1` 按模型自己的维度建每个知识库的表（`bge-m3` 是 1024 维）；这条线没有写死 1536。云端 provider 同理。不要把密钥写进种子。

可选：只有当交付要默认开 RAG 时，才给种下的控制台助手绑一个示例知识库；否则让 `knowledge_base_ids` 保持空，由操作员绑。

## 八、工期、风险、收口

| 项 | 估算 |
|---|---|
| stub + 门禁 A1–A3、A6（单进程） | 0.5–1 天 |
| A4 重启阶段（seed/verify + 包装） | +0.5 天 |
| A5 租户 B 夹具 | +0.5 天 |
| CI/注册表接入 | +0.5 天 |
| 生产配置路径 + 空状态 | 0.5 天 |

风险：

- **维度推断。** stub 返回 256 维；首次向量化后要核建出来的表是 `vector(256)`。若 Spring AI 客户端要求别的维度，让 stub 识别 `dimensions` 字段或按推断值返回，不要写死 1536。夹具模型名要用 Spring AI 不认识的名字（如 `mock-embedding-256`）：用 `text-embedding-3-small` 这类已知名字时，Spring AI 内置的维度表会直接给 1536、不问 stub，插入就会失败。
- **租户夹具成本。** 建租户 B、用户、角色是最大的一块；在第九节决定它算 P0 还是 P1。
- **CI 里重启。** 不放进工作流；重启读数是一次性验收，不是 CI 步骤。
- **stub 保真度。** 确定性 stub 证明的是宿主的 pgvector 路径，不是真实 provider 的兼容性。另做一次对选定生产嵌入端点的手工冒烟；密钥不进 CI。
- **宿主位置。** stub 绑 `127.0.0.1`，前提是 `run-server.sh` 把宿主起在同一台机器上。容器化宿主需要 `host.docker.internal` 或共享网络；门禁要写明按哪种假设跑。
- **收尾。** 知识库删除会在提交后 drop 向量表；若 API 收尾失败，用 SQL 删表并写明。绝不删审计行。

收口（可证伪）：

- 新灌的门禁库上，一次真栈运行：门禁打印 `N ok / 0 failed`。
- `run-all-scenarios.sh` 含这道门及其读数。
- 一次重启读数：宿主重启后，同一查询仍返回同一第 0 条。
- 一次跨租户读数：租户 B 看不到租户 A 的知识库。
- 三条读数连同墙钟时间与宿主 SHA 写进交接件。

## 九、留给用户的决定

- **D1 —— P0 范围。** 最小门禁（A1–A3、A6），还是完整 P0（加 A4 重启、A5 跨租户）。建议完整 P0，因为 A4/A5 正是换 pgvector 那次提交留下的未验项。
- **D2 —— 生产嵌入。** 本地 Ollama `bge-m3`（1024 维）、OpenAI 兼容云端，还是不设默认（空状态 + 配置脚本）。建议交付线先本地；按库建表能接它的维度。
- **D3 —— 示例绑定。** 给控制台助手绑示例知识库，还是保持不绑。建议先不绑，等有真实文档集；拿占位文本做示例会教错东西。
- **D4 —— CI 位置。** 只进 Real-stack 工作流，还是也进 `ci.yml`。建议只进 Real-stack，C2/C3 已经把它算作必需工作流。

## 十、本方案不决定什么

不决定生产语料、嵌入模型厂商、真实文档的分片大小，也不决定 hybrid/rerank 值不值得做。这些要等 P0 的读数和一次小规模检索评测，而不是现在拍。
