# AI1 RAG P0 acceptance — first reading and gap list / AI1 RAG P0 验收：第一轮读数与缺口清单

**Status.** Executed 2026-12-03, 07:5x–08:1x local time, against `KeelBase-Vue-Pro` HEAD `fd0e450e33`. No product code, schema or seed was changed. Nothing was pushed or merged. This supersedes nothing: `handoff/ai1-rag-p0-acceptance-1202.md` remains the plan; this file is the run it asked for.

**Provenance.** The host jar at `yudao-server/target/yudao-server.jar` was built 2026-12-02 08:32; `git log --since="2026-12-02 08:32" -- '*.java' '*.xml'` is empty, so the jar matches the current Java sources. The run used `KEELBASE_SKIP_RUNTIME_BYTES=1` (the published-bytes check needs the network); this reading therefore does **not** claim the published runtime was the one run.

**Environment.** Dedicated gates datastore: `ai1p0-pg` (`pgvector/pgvector:pg17`, port 39891) and `ai1p0-redis` (39892), loaded by `scripts/bootstrap-gates-datastore.sh` with `PG_DB=ai1p0`. Host on port 48190 via `scripts/run-server.sh`. Embedding stub on 127.0.0.1:48191. All containers and processes were removed after the run. The stub lives outside the repository (`D:/Rain6fish/tmp/ai1-p0-1203/`) and is not product code.

**Why a stub.** This machine has no Ollama and no embedding provider key (only `SPRING_AI_DEEPSEEK_API_KEY` for chat). The stub returns a deterministic 1024-dimension vector built from CJK character bigrams and ASCII word hashes. It proves the host’s pgvector path end to end; it does **not** prove a real embedding provider’s compatibility, and no recall number measured with it is a production recall number.

---

# English

## 1. P0 acceptance list

### Assembly (four steps)

| # | Step | How | Expected reading | Actual 2026-12-03 |
|---|---|---|---|---|
| S1 | Embedding model exists | `POST /admin-api/ai1/provider/create` then `POST /admin-api/ai1/model/create` with `type=1` | non-zero model id, `ai1_model.type=1`, `status=0` | model id 1 created against the stub; no seeded `type=1` row exists |
| S2 | Knowledge base exists | `POST /admin-api/ai1/knowledge/create` with `embeddingProviderId`, `embeddingModelId`, `chunkSize`, `chunkOverlap`, `topK`, `status` | non-zero KB id; `ai1_knowledge_base.embedding_model_id` names the model | KB id 1, `embedding_model_id=1` |
| S3 | Documents can be stored | `POST /admin-api/ai1/knowledge/document/create` (content only) | non-zero document ids; `status=0` (UNPROCESSED) | doc ids 1 and 2 |
| S4 | Documents can be vectorised | `POST /admin-api/ai1/knowledge/document/vectorize?id=<id>` (or `/vectorize-all?knowledgeBaseId=<id>`) | chunk count > 0; `ai1_knowledge_document.status=1` (VECTORIZED); rows in `knowledge_base_<kbId>` | each returned 1; `status=1`, `chunk_count=1`; table has 2 rows |

### End-to-end (import → chunk → retrieve → answer)

| # | Criterion | Falsifiable reading | Actual 2026-12-03 |
|---|---|---|---|
| A1 | A KB can be created with an embedding model | non-zero id; `embedding_model_id` matches | **PASS** — KB 1 |
| A2 | A document can be vectorised | chunk count > 0; status 1 | **PASS** — 1 chunk per doc, status 1 |
| A3 | The relevant document ranks first | `GET /admin-api/ai1/knowledge/search?id=<kb>&query=年假怎么算&topK=3`: hit 0 is doc A and carries its marker | **PASS** — hit 0 = doc 1, `score=0.32224494218826294`, text begins `Aai1p0-…年假按工龄计算` |
| A4 | The vector store survives a restart | same query after stopping and starting the host returns the same hit 0 | **PASS** — same doc id and the same score after restart |
| A5 | Another tenant cannot read the KB | tenant-B caller gets 404/empty | **PARTIAL** — the same tenant-1 token with `tenant-id: 2` is refused at the framework: `403 您无权访问该租户的数据` for both `/get` and `/search`. A real tenant-B user/role was not built, so the tenant-scoped row lookup was not independently exercised. |
| A6 | The gate cleans up | vector table gone; fixture rows gone | **PASS** — `knowledge_base_1` absent; active rows: KB/model/provider/docs all 0 (soft-deleted rows remain, as the yudao `@TableLogic` convention expects) |

### Shape readings taken during A2/A4

- Vector table: `knowledge_base_1`, column `embedding vector(1024)`, 2 rows.
- Index: `CREATE INDEX knowledge_base_1_index ON public.knowledge_base_1 USING hnsw (embedding vector_cosine_ops)`.
- The dimension came from the model response, not a hard-coded 1536.
- Search returned only the relevant document. With a query sharing no token with doc B, doc B’s cosine similarity is 0 and it is dropped by the default threshold; this is expected vector-search behaviour, not a defect.

### No-embedding-model reading (assembly gap, measured)

Creating a KB with a `type=0` chat model answers:

```
code=1041001006, msg=所选模型不是嵌入模型
```

So a deployment with only the seeded chat model cannot create a knowledge base at all. This is the exact failure the plan predicted.

## 2. Assembly gaps (seed / configuration)

1. **No embedding model is seeded.** `sql/keelbase-assistant-agent.sql:63` inserts only `type=0` (chat). No seed file in the repository inserts a `type=1` row; therefore a fresh database cannot create a knowledge base without manual assembly.
2. **No embedding configuration path in the run recipe.** `scripts/run-server.sh:63-75` passes only the chat key/base URL/model (`KEELBASE_MODEL_*`). There is no `AI1_EMBEDDING_*` equivalent and no setup script. The code already supports any OpenAI-compatible embedding endpoint: `yudao-module-ai1-springai/.../harness/llm/Ai1LlmModelFactory.java:88-99` builds `OpenAiEmbeddingModel` from the provider row’s base URL and key.
3. **Knowledge-base creation fails closed on a non-embedding model.** `Ai1KnowledgeBaseServiceImpl.java:62` calls `validateEmbeddingModel` (`:175-180`); the error is `MODEL_TYPE_NOT_EMBEDDING` (`Ai1ErrorCodeConstants.java:27`, code 1041001006). Measured above. The message is clear at the API, but the page has no empty-state guidance before the first attempt.
4. **The seeded console assistant is not bound to any knowledge base.** `sql/keelbase-assistant-agent.sql:79` inserts `knowledge_base_ids`, and `:94` supplies `NULL, NULL, NULL`. Binding is an operator step; nothing in the seed does it.
5. **No knowledge gate is wired.** `scripts/run-all-scenarios.sh:115-145` has no knowledge scenario; `scripts/gates.mjs:328-342` runs ai1 unit tests only. The real-stack suite therefore cannot notice a regression in this path.

## 3. Correctness gaps (code / interface)

1. **Changing the embedding model does not rebuild the vector table.** `Ai1KnowledgeBaseServiceImpl.java:81-84` only evicts the cached `PgVectorStore`. `Ai1RagTool.java:337-346` builds a new store with `initializeSchema(true)`, but pgvector’s schema initialiser does not alter an existing table’s vector dimension. Switching to a model with a different dimension would leave `knowledge_base_<id>` with the old dimension and the next insert would fail. Not run (needs a second model dimension); code-level risk, not a confirmed failure.
2. **A failed vector-table drop is only logged.** `Ai1RagTool.java:202-209` catches and warns. The success path was measured (`tableGone=0`); the failure path would leave an orphan `knowledge_base_<id>` table and nothing retries it.
3. **Search has no fallback.** `Ai1KnowledgeBaseServiceImpl.java:162-169` wraps any non-`ServiceException` as `KNOWLEDGE_BASE_SEARCH_FAIL` (`Ai1ErrorCodeConstants.java:36`). There is no full-text fallback, unlike the NestJS line; an embedding-provider outage makes the KB unreadable rather than degraded.
4. **Upload accepts only `.txt` and `.md`.** `Ai1KnowledgeDocumentServiceImpl.java:49`. PDF/DOCX are out of P0 scope but are the common enterprise corpus; the plan already excludes them.
5. **Vector write and document status are not atomic.** `Ai1KnowledgeDocumentServiceImpl.java:216-233` writes vectors first and then updates `status`/`chunk_count`; on a later failure the document is marked FAILED while vectors may already exist. Re-vectorising deletes by `documentId` first (`Ai1RagTool.java:136`), so the state is recoverable, but the status alone is not a reliable statement about the vector table.
6. **Cross-tenant isolation rests on the tenant-scoped row lookup, not on the table name.** `Ai1RagTool.java:52-57` and `Ai1KnowledgeBaseServiceImpl.java:157-159`: the table is `knowledge_base_<globally-unique-id>`, and the caller must resolve the KB under the current tenant before searching. The header-level refusal was measured; a real tenant-B user path was not.

## 4. recall@k — method and minimum corpus (NOT RUN)

**Why not run.** No real embedding endpoint exists on this machine; a hash-embedding stub’s recall is a property of the stub, not of `bge-m3` or any production model. Reporting a number from it would be a fabricated production reading.

**Method.**

1. Create one KB with the production embedding model (`chunkSize=300`, `chunkOverlap=50`, `topK=3`).
2. Create the 20 documents below through `/ai1/knowledge/document/create`, then `/ai1/knowledge/document/vectorize-all`.
3. For each query in the qrels table, call `/ai1/knowledge/search?id=<kb>&query=<q>&topK=3`.
4. Map each returned `documentId` back to its document key.
5. Report `recall@3 = |retrieved ∩ relevant| / |relevant|` averaged over queries, plus `hit@1` and MRR. Record model name, dimension, host SHA and date with the number.

**Minimum corpus (20 documents).**

| Key | Text (Chinese, one paragraph each) |
|---|---|
| D01 | 年假按工龄计算：满一年五天，满三年十天，满十年十五天。年假需提前在系统提交申请。 |
| D02 | 病假需提供二级以上医院证明，连续三天以上需部门负责人审批。 |
| D03 | 婚假为十个工作日，需提供结婚证复印件并在入职后一年内使用。 |
| D04 | 产假按国家和地方规定执行，生育津贴由社保发放，公司补足差额。 |
| D05 | 差旅住宿标准：一线城市每晚不超过六百元，其他城市不超过四百元。 |
| D06 | 报销必须提供增值税发票，发票抬头必须与公司名称一致。 |
| D07 | 差旅报销需在行程结束后三十天内提交，逾期不予受理。 |
| D08 | VPN 账号需在 IT 服务台提交申请，由直属主管和安全管理员双重审批。 |
| D09 | 企业邮箱首次登录需修改初始密码，并绑定手机号用于二次验证。 |
| D10 | 忘记密码可在登录页点击“忘记密码”，通过邮箱验证码重置。 |
| D11 | 会议室通过日历系统预订，超过两小时的会议需提前一天预订。 |
| D12 | 固定资产领用需填写领用单，离职时归还，损坏按折旧价赔偿。 |
| D13 | 采购金额超过五千元需部门负责人和财务负责人审批，超过五万元需总经理审批。 |
| D14 | 合同用印需在合同系统发起用印申请，附法务审核意见。 |
| D15 | 供应商准入需提交营业执照、开户许可证和近一年审计报告。 |
| D16 | 客户拜访需提前在 CRM 创建拜访记录，拜访后二十四小时内补全纪要。 |
| D17 | 销售折扣低于八折需销售总监审批，低于七折需总经理审批。 |
| D18 | 项目立项需提交立项申请，说明目标、预算、里程碑和负责人。 |
| D19 | 项目周报每周五下午五点前提交，延期任务需写明原因和新的完成时间。 |
| D20 | 里程碑验收需客户签字确认，验收材料归档到项目空间。 |

**Queries and qrels (10 queries).**

| Query | Relevant |
|---|---|
| 年假有多少天 | D01 |
| 病假需要什么证明 | D02 |
| 出差住宿标准是多少 | D05 |
| 报销发票有什么要求 | D06, D07 |
| 怎么申请 VPN | D08 |
| 忘记密码怎么办 | D10 |
| 会议室怎么预订 | D11 |
| 采购需要谁审批 | D13 |
| 项目延期怎么上报 | D19 |
| 销售折扣谁能批准 | D17 |

## 5. Reproduction

```bash
# datastore (dedicated names/ports; removed after the run)
PG_CONTAINER=ai1p0-pg REDIS_CONTAINER=ai1p0-redis \
PG_PORT=39891 REDIS_PORT=39892 PG_DB=ai1p0 HOST_PORT=48190 \
bash scripts/bootstrap-gates-datastore.sh

# host
PG_PORT=39891 PG_DB=ai1p0 REDIS_PORT=39892 PORT=48190 \
KEELBASE_SKIP_RUNTIME_BYTES=1 bash scripts/run-server.sh &

# embedding stub (outside the repository)
node D:/Rain6fish/tmp/ai1-p0-1203/embed-stub.mjs &

# acceptance driver: PHASE=seed | verify | cleanup
cd D:/Rain6fish/tmp/ai1-p0-1203
PHASE=seed node accept.mjs
# stop and restart the host, then:
PHASE=verify node accept.mjs
PHASE=cleanup node accept.mjs

# cleanup
docker rm -f ai1p0-pg ai1p0-redis
```

## 6. Decision and follow-up (2026-12-03, revised)

The delivery line’s embedding model is a **cloud OpenAI-compatible endpoint**, not a local Ollama. The minimal assembly path lives on local branch `ai1-embedding-setup-1203`: `scripts/seed-ai1-embedding-model.mjs`, commits `95c1b368d3` (first cut) and `4900683ed3` (cloud-explicit). There are no defaults: `AI1_EMBEDDING_BASE_URL`, `AI1_EMBEDDING_API_KEY` and `AI1_EMBEDDING_MODEL` are all required, and a missing variable stops the script before the probe and before any row is written. The script probes `<base>/v1/embeddings` first and creates nothing when the endpoint does not answer; on success it reuses or creates the provider and `type=1` model through the host’s own APIs and prints the vector dimension. It is deliberately **not** added to `seed-manifest.txt`.

Verified on this machine: missing variables exit 2; an unavailable endpoint exits 3; an unreachable host after a successful probe exits 4 — all three create nothing. Against the deterministic stub, the first run created provider/model 1/1, the second reused both, and the resulting model created a knowledge base. Both commits are local and not pushed.

## 7. Real cloud embedding reading (2026-12-03)

Assembly and retrieval were run once against a cloud OpenAI-compatible endpoint (Alibaba Cloud Bailian workspace; the exact workspace address and key stay outside the repository). Model: `qwen3.7-text-embedding`, 1024 dimensions; the workspace also exposes `qwen3.7-text-embedding-flash` at 1024.

- `scripts/seed-ai1-embedding-model.mjs` probed the endpoint, created provider 1 / model 1 (`type=1`, `status=0`), and reported dimension 1024.
- Knowledge base: `chunkSize=300`, `chunkOverlap=50`, `topK=3`.
- Corpus: the 20 documents in §4, one chunk each; `vectorize-all` returned `successCount=20, failureCount=0`; every document was `status=1` with `chunkCount=1`.
- Retrieval: 10 queries at `topK=3`.

| Metric | Reading |
|---|---|
| recall@3 | **1.000** — all 10 queries retrieved every relevant document |
| hit@1 | **1.000** — the relevant document ranked first in all 10 |
| MRR | **1.000** |

Top-1 scores ranged 0.741–0.853; the third hit ranged 0.319–0.607. Per-query detail is in the run output, not committed.

**Caveat.** This corpus is deliberately small and easy: 20 short documents with distinct vocabulary and mostly one relevant document per query. A 1.000 reading shows the cloud embedding path works end to end; it is **not** a production recall estimate. A real document set with paraphrase-heavy and multi-topic queries is still needed before deciding on hybrid retrieval or rerank.

**Cleanup and secrets.** The knowledge base and its vector table were deleted (table rows 0), the datastore containers were removed, and no audit rows were deleted. The API key exists only in `D:/Rain6fish/.secrets/bailian.env` outside the repository; the product’s own model page wrote it into the throwaway `ai1_provider` row, and that database was removed with the containers. No key or workspace address appears in this document or the repository.

---

# 中文

## 一、P0 验收清单

### 装配四步

| # | 步骤 | 做法 | 预期读数 | 2026-12-03 实际 |
|---|---|---|---|---|
| S1 | 嵌入模型存在 | `POST /admin-api/ai1/provider/create`，再 `POST /admin-api/ai1/model/create`，`type=1` | 非零模型 id；`ai1_model.type=1`、`status=0` | 对 stub 建出模型 id 1；仓内没有任何种子建 `type=1` 行 |
| S2 | 知识库存在 | `POST /admin-api/ai1/knowledge/create`，带 `embeddingProviderId`、`embeddingModelId`、`chunkSize`、`chunkOverlap`、`topK`、`status` | 非零知识库 id；`ai1_knowledge_base.embedding_model_id` 指向该模型 | 知识库 id 1，`embedding_model_id=1` |
| S3 | 文档能入库 | `POST /admin-api/ai1/knowledge/document/create`（只传内容） | 非零文档 id；`status=0`（未处理） | 文档 id 1、2 |
| S4 | 文档能向量化 | `POST /admin-api/ai1/knowledge/document/vectorize?id=<id>`（或 `/vectorize-all?knowledgeBaseId=<id>`） | 分片数 > 0；`ai1_knowledge_document.status=1`（已向量化）；`knowledge_base_<kbId>` 有行 | 各返回 1；`status=1`、`chunk_count=1`；表内 2 行 |

### 端到端（导入 → 分片 → 检索 → 回答）

| # | 判据 | 可证伪读数 | 2026-12-03 实际 |
|---|---|---|---|
| A1 | 能用嵌入模型建知识库 | 非零 id；`embedding_model_id` 对得上 | **通过** —— 知识库 1 |
| A2 | 文档能向量化 | 分片数 > 0；状态 1 | **通过** —— 每篇 1 片、状态 1 |
| A3 | 相关文档排第一 | `GET /admin-api/ai1/knowledge/search?id=<kb>&query=年假怎么算&topK=3`：第 0 条是文档 A 且带标记 | **通过** —— 第 0 条文档 1，`score=0.32224494218826294`，文本以 `Aai1p0-…年假按工龄计算` 开头 |
| A4 | 向量库重启后仍在 | 停宿主再起，同一查询仍返回同一第 0 条 | **通过** —— 重启后文档 id 与分数都相同 |
| A5 | 另一个租户读不到 | 租户 B 调用方得到 404/空 | **部分** —— 用租户 1 的 token 加 `tenant-id: 2`，`/get` 与 `/search` 都在框架层被拒：`403 您无权访问该租户的数据`。没有建真实的租户 B 用户与角色，故「按租户收窄的行查询」没有被独立跑到。 |
| A6 | 收尾干净 | 向量表已删；夹具行已删 | **通过** —— `knowledge_base_1` 不存在；活跃行：知识库/模型/Provider/文档均为 0（软删行保留，符合 yudao `@TableLogic` 的约定） |

### A2/A4 期间取的形状读数

- 向量表 `knowledge_base_1`，列为 `embedding vector(1024)`，2 行。
- 索引：`CREATE INDEX knowledge_base_1_index ON public.knowledge_base_1 USING hnsw (embedding vector_cosine_ops)`。
- 维度来自模型应答，不是写死的 1536。
- 检索只返回相关文档。与文档 B 完全无共同词的查询，其余弦相似度为 0，被默认阈值丢掉；这是向量检索的正常行为，不是缺陷。

### 「没有嵌入模型时」的读数（装配缺口，已实测）

用 `type=0` 的对话模型建知识库，返回：

```
code=1041001006, msg=所选模型不是嵌入模型
```

也就是说，只灌了种子的部署连知识库都建不出来——正是 1202 方案预判的那一步。

## 二、装配缺口（种子 / 配置）

1. **没有嵌入模型种子。** `sql/keelbase-assistant-agent.sql:63` 只插 `type=0`（对话）。仓内没有任何种子插 `type=1` 行；因此新库不做手工装配就建不了知识库。
2. **起栈配方没有嵌入配置路径。** `scripts/run-server.sh:63-75` 只传对话 key / base URL / 模型（`KEELBASE_MODEL_*`），没有 `AI1_EMBEDDING_*` 等价物，也没有配置脚本。代码本身已支持任意 OpenAI 兼容嵌入端点：`yudao-module-ai1-springai/.../harness/llm/Ai1LlmModelFactory.java:88-99` 按 Provider 行的 base URL 与 key 构建 `OpenAiEmbeddingModel`。
3. **非嵌入模型会在建库时失败关闭。** `Ai1KnowledgeBaseServiceImpl.java:62` 调 `validateEmbeddingModel`（`:175-180`），错误码 `MODEL_TYPE_NOT_EMBEDDING`（`Ai1ErrorCodeConstants.java:27`，1041001006），上面已实测。API 的提示是清楚的，但页面在第一次尝试前没有空状态引导。
4. **种下的控制台助手没有绑任何知识库。** `sql/keelbase-assistant-agent.sql:79` 插 `knowledge_base_ids`，`:94` 给的是 `NULL, NULL, NULL`。绑定是操作员动作，种子里没有。
5. **没有知识库门禁。** `scripts/run-all-scenarios.sh:115-145` 没有知识库场景；`scripts/gates.mjs:328-342` 只跑 ai1 单测。真栈套件因此发现不了这条路径的回归。

## 三、正确性缺口（代码 / 接口）

1. **换嵌入模型不会重建向量表。** `Ai1KnowledgeBaseServiceImpl.java:81-84` 只失效 `PgVectorStore` 缓存。`Ai1RagTool.java:337-346` 用 `initializeSchema(true)` 建新 store，但 pgvector 的 schema 初始化不会改已有表的向量维度。换成不同维度的模型后，`knowledge_base_<id>` 仍是旧维度，下一次写入就会失败。**未跑**（需要第二种维度）；属代码层风险，不是已确认的故障。
2. **向量表删除失败只记日志。** `Ai1RagTool.java:202-209` 捕获后告警。成功路径已实测（`tableGone=0`）；失败路径会留下孤儿 `knowledge_base_<id>` 表，且没有重试。
3. **检索没有兜底。** `Ai1KnowledgeBaseServiceImpl.java:162-169` 把非 `ServiceException` 一律包成 `KNOWLEDGE_BASE_SEARCH_FAIL`（`Ai1ErrorCodeConstants.java:36`）。与 NestJS 那条线不同，这里没有全文兜底；嵌入服务一挂，知识库就从「降级」变成「读不了」。
4. **上传只收 `.txt` / `.md`。** `Ai1KnowledgeDocumentServiceImpl.java:49`。PDF/DOCX 不在 P0 范围，但那是企业最常见的语料；1202 方案本就排除。
5. **向量写入与文档状态不是原子。** `Ai1KnowledgeDocumentServiceImpl.java:216-233` 先写向量再回写 `status` / `chunk_count`；之后失败会把文档标成 FAILED，而向量可能已经存在。重新向量化会先按 `documentId` 删旧向量（`Ai1RagTool.java:136`），所以状态可恢复，但单看状态不能可靠判断向量表里有什么。
6. **跨租户隔离靠「按租户先查行」，不靠表名。** `Ai1RagTool.java:52-57` 与 `Ai1KnowledgeBaseServiceImpl.java:157-159`：表名是 `knowledge_base_<全局唯一 id>`，调用方必须先按当前租户查出知识库再检索。头部级拒绝已实测；真实租户 B 用户的路径没有跑。

## 四、recall@k —— 测法与最小语料（**未跑**）

**为什么没跑。** 本机没有真实嵌入端点；用哈希 stub 测出来的 recall 是 stub 的属性，不是 `bge-m3` 或任何生产模型的属性。拿它当生产读数就是伪造。

**测法。**

1. 用生产嵌入模型建一个知识库（`chunkSize=300`、`chunkOverlap=50`、`topK=3`）。
2. 经 `/ai1/knowledge/document/create` 建下列 20 篇文档，再调 `/ai1/knowledge/document/vectorize-all`。
3. 对 qrels 表里的每条查询调 `/ai1/knowledge/search?id=<kb>&query=<q>&topK=3`。
4. 把返回的 `documentId` 映射回文档键。
5. 报 `recall@3 = |命中 ∩ 相关| / |相关|` 的查询平均值，外加 `hit@1` 与 MRR。数字旁边记下模型名、维度、宿主 SHA 与日期。

**最小语料（20 篇）。**

| 键 | 文本（中文，每篇一段） |
|---|---|
| D01 | 年假按工龄计算：满一年五天，满三年十天，满十年十五天。年假需提前在系统提交申请。 |
| D02 | 病假需提供二级以上医院证明，连续三天以上需部门负责人审批。 |
| D03 | 婚假为十个工作日，需提供结婚证复印件并在入职后一年内使用。 |
| D04 | 产假按国家和地方规定执行，生育津贴由社保发放，公司补足差额。 |
| D05 | 差旅住宿标准：一线城市每晚不超过六百元，其他城市不超过四百元。 |
| D06 | 报销必须提供增值税发票，发票抬头必须与公司名称一致。 |
| D07 | 差旅报销需在行程结束后三十天内提交，逾期不予受理。 |
| D08 | VPN 账号需在 IT 服务台提交申请，由直属主管和安全管理员双重审批。 |
| D09 | 企业邮箱首次登录需修改初始密码，并绑定手机号用于二次验证。 |
| D10 | 忘记密码可在登录页点击“忘记密码”，通过邮箱验证码重置。 |
| D11 | 会议室通过日历系统预订，超过两小时的会议需提前一天预订。 |
| D12 | 固定资产领用需填写领用单，离职时归还，损坏按折旧价赔偿。 |
| D13 | 采购金额超过五千元需部门负责人和财务负责人审批，超过五万元需总经理审批。 |
| D14 | 合同用印需在合同系统发起用印申请，附法务审核意见。 |
| D15 | 供应商准入需提交营业执照、开户许可证和近一年审计报告。 |
| D16 | 客户拜访需提前在 CRM 创建拜访记录，拜访后二十四小时内补全纪要。 |
| D17 | 销售折扣低于八折需销售总监审批，低于七折需总经理审批。 |
| D18 | 项目立项需提交立项申请，说明目标、预算、里程碑和负责人。 |
| D19 | 项目周报每周五下午五点前提交，延期任务需写明原因和新的完成时间。 |
| D20 | 里程碑验收需客户签字确认，验收材料归档到项目空间。 |

**查询与 qrels（10 条）。**

| 查询 | 相关文档 |
|---|---|
| 年假有多少天 | D01 |
| 病假需要什么证明 | D02 |
| 出差住宿标准是多少 | D05 |
| 报销发票有什么要求 | D06, D07 |
| 怎么申请 VPN | D08 |
| 忘记密码怎么办 | D10 |
| 会议室怎么预订 | D11 |
| 采购需要谁审批 | D13 |
| 项目延期怎么上报 | D19 |
| 销售折扣谁能批准 | D17 |

## 五、复现命令

```bash
# 数据存储（专用名字/端口；跑完已删）
PG_CONTAINER=ai1p0-pg REDIS_CONTAINER=ai1p0-redis \
PG_PORT=39891 REDIS_PORT=39892 PG_DB=ai1p0 HOST_PORT=48190 \
bash scripts/bootstrap-gates-datastore.sh

# 宿主
PG_PORT=39891 PG_DB=ai1p0 REDIS_PORT=39892 PORT=48190 \
KEELBASE_SKIP_RUNTIME_BYTES=1 bash scripts/run-server.sh &

# embedding stub（在仓外）
node D:/Rain6fish/tmp/ai1-p0-1203/embed-stub.mjs &

# 验收驱动：PHASE=seed | verify | cleanup
cd D:/Rain6fish/tmp/ai1-p0-1203
PHASE=seed node accept.mjs
# 停宿主再起，然后：
PHASE=verify node accept.mjs
PHASE=cleanup node accept.mjs

# 收尾
docker rm -f ai1p0-pg ai1p0-redis
```

## 六、决定与后续（2026-12-03，修订）

交付线的嵌入模型改为 **OpenAI 兼容的云端端点**，不用本地 Ollama。最小装配路径在本地分支 `ai1-embedding-setup-1203`：`scripts/seed-ai1-embedding-model.mjs`，提交 `95c1b368d3`（初版）与 `4900683ed3`（云端显式）。**没有默认值**：`AI1_EMBEDDING_BASE_URL`、`AI1_EMBEDDING_API_KEY`、`AI1_EMBEDDING_MODEL` 三者都必须给出；缺一个就在探测前、写库前停下。脚本先探测 `<base>/v1/embeddings`，端点不答就什么都不建；通过后经宿主自己的 API 复用或创建 Provider 与 `type=1` 模型，并打印向量维度。它**刻意不**加入 `seed-manifest.txt`。

本机已验证：缺变量退出 2；端点不可用退出 3；探测通过后宿主不可达退出 4——三条都不建任何行。对同一确定性 stub，第一次运行建出 Provider/模型 1/1，第二次两者复用，且该模型成功建出知识库。两次提交都只在本地，未推送。

## 七、真实云端嵌入读数（2026-12-03）

装配与检索对一套云端 OpenAI 兼容端点各跑了一次（阿里云百炼工作区；具体工作区地址与密钥留在仓外）。模型：`qwen3.7-text-embedding`，1024 维；该工作区另有 `qwen3.7-text-embedding-flash`，同为 1024 维。

- `scripts/seed-ai1-embedding-model.mjs` 探测端点后建出 Provider 1 / 模型 1（`type=1`、`status=0`），报告维度 1024。
- 知识库：`chunkSize=300`、`chunkOverlap=50`、`topK=3`。
- 语料：第 4 节的 20 篇文档，每篇 1 片；`vectorize-all` 返回 `successCount=20, failureCount=0`；每篇 `status=1`、`chunkCount=1`。
- 检索：10 条查询，`topK=3`。

| 指标 | 读数 |
|---|---|
| recall@3 | **1.000** —— 10 条查询都取回了全部相关文档 |
| hit@1 | **1.000** —— 10 条里相关文档都排第一 |
| MRR | **1.000** |

首位分数在 0.741–0.853 之间；第三位在 0.319–0.607 之间。逐查询明细在运行输出里，未提交。

**口径提醒。** 这套语料刻意小而简单：20 篇短文档、用词彼此区分，多数查询只有一个相关文档。1.000 说明云端嵌入这条路端到端能跑通，**不是**生产 recall 估计。要判断是否值得上 hybrid / rerank，仍需要真实文档集与改写型、多主题查询。

**收尾与密钥。** 知识库及其向量表已删（表内行数 0），数据存储容器已移除，未删除任何审计行。API 密钥只存在于仓外的 `D:/Rain6fish/.secrets/bailian.env`；产品自己的模型页把它写进了那套一次性 `ai1_provider` 行，而那个库已随容器删除。本文档与仓库里没有密钥或工作区地址。
