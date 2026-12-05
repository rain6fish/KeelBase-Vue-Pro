# AI1 tenant-B isolation test — A5 made falsifiable / AI1 tenant-B 隔离测试：把 A5 做成可证伪

**Status.** Script and its classification test are written and locally committed; the **green path was not run today**: the nightly guard refuses `docker exec` between 05:00 and 19:00, and no host is listening on 48080. A5 therefore remains **PARTIAL** until the runbook in §5 is executed. Nothing was pushed, merged or tagged; no product Java, contract or schema was changed.

**Provenance.** Branch `claude/ai1-tenant-b-1204`, cut from `origin/main` `3b7e324b17`. Files: `scripts/run-ai1-tenant-b-scenarios.mjs`, `scripts/run-ai1-tenant-b-scenarios.test.mjs`, this file.

---

# English

## 1. Where the row-level filter is

| Layer | Code | What it does |
|---|---|---|
| DB schema | `sql/keelbase-ai1.sql:140-181` | `ai1_knowledge_base` and `ai1_knowledge_document` both carry `tenant_id bigint not null default 0`. |
| Entity | `Ai1KnowledgeBaseDO.java:27`, `Ai1KnowledgeDocumentDO.java:23` | Extend `TenantBaseDO`, so the MyBatis-Plus tenant interceptor treats both as tenant-scoped. |
| Interceptor | `TenantDatabaseInterceptor.java:46-86` | `ignoreTable` is false for any entity assignable to `TenantBaseDO`; `getTenantId()` (`:41`) supplies `LongValue(TenantContextHolder.getRequiredTenantId())`, so every statement against these tables gets `tenant_id = <current>` appended. |
| Ignore list | `yudao-server/src/main/resources/application.yaml:323` | `ignore-tables` is empty; no AI1 table is opted out. There is no `@TenantIgnore` in `yudao-module-ai1-springai`. |
| Read path | `Ai1KnowledgeBaseServiceImpl.java:117-126` (`getKnowledgeBase`, `validateKnowledgeBaseExists`) | Both call `knowledgeBaseMapper.selectById(id)`, which is tenant-filtered. |
| Search path | `Ai1KnowledgeBaseServiceImpl.java:157-169` (`searchKnowledgeBase`) | Validates the KB through the same `validateKnowledgeBaseExists` **before** touching the vector store; a KB id that does not exist under the caller's tenant never reaches `Ai1RagTool.search`. |
| Vector storage | `Ai1RagTool` (`knowledge_base_<globally-unique id>` table) | The table name carries no tenant, so isolation rests exactly on that tenant-scoped row lookup — the point the 2026-12-03 acceptance could not exercise. |

**Conclusion.** The row-level filter is the MyBatis-Plus tenant interceptor on `ai1_knowledge_base` / `ai1_knowledge_document`, reached by `selectById` in the service layer. The vector search itself is not tenant-scoped; it is gated by the row lookup above it.

## 2. The two refusals, kept apart

| Refusal | Produced by | Reading |
|---|---|---|
| Header check | `TenantSecurityWebFilter.java:66-84`: the `tenant-id` header must equal the login user's tenant | HTTP body `code=403`, `msg=您无权访问该租户的数据`; the request never reaches a controller or MyBatis |
| Row-level isolation | `TenantDatabaseInterceptor` appends `tenant_id = <caller>`; `selectById` returns null | `code=1041002000`, `msg=知识库不存在` (`Ai1ErrorCodeConstants.java:34`); the controller ran and the query ran |

The classifier `classifyKnowledgeRead` in the test script separates `header-check` (403 **with** `无权访问该租户的数据`) from `row-level` (1041002000); a plain permission refusal also uses 403 but with `没有该操作权限`, and is classified `other`, never `row-level`.

## 3. What the test does

`scripts/run-ai1-tenant-b-scenarios.mjs`:

1. Preflight: host answers `/app/capabilities`; an embedding model is required, with the same contract as `run-ai1-knowledge-scenarios.mjs` (`AI1_EMBEDDING_BASE_URL` + `AI1_EMBEDDING_API_KEY` + `AI1_EMBEDDING_MODEL`, or `AI1_EMBEDDING_MODEL_ID`); the `ai1:knowledge*` permission rows must be seeded. Missing prerequisites exit **2** (cannot decide), never 0.
2. tenant-1 creates a KB, one document, vectorises it and searches it — the positive control.
3. tenant-B is created through the host's own system APIs: `POST /system/tenant-package/create` with the knowledge menu ids, then `POST /system/tenant/create`, which also creates the tenant's `tenant_admin` role and its user. Fixtures are named `ai1-tenant-b-fixture` and kept between runs, so the check is repeatable.
4. tenant B signs in with its own account and its own `tenant-id` header, then:
   - `GET /ai1/knowledge/get?id=<tenant-1 KB>` → must be `row-level` (1041002000), **not** `header-check`;
   - `GET /ai1/knowledge/search?id=<tenant-1 KB>&query=…` → must be `row-level`;
   - `GET /ai1/knowledge/page` → `total=0`;
   - `GET /ai1/knowledge/document/page?knowledgeBaseId=<tenant-1 KB>` → `total=0`;
   - the same token with a **tenant-1 header** → must be `header-check` (403), the contrast case.
5. tenant 1 still reads the same KB (`/get` code 0, `/search` code 0, hit 0 is the document).
6. SQL layout reading: the KB row's `tenant_id` is 1; the same id under tenant B counts 0.
7. Cleanup: KB deleted (drops the vector table); provider/model removed if this run created them. The tenant-B fixture is kept by default; `AI1_TENANT_B_CLEANUP=1` removes the tenant, its user/role rows and the package.

`scripts/run-ai1-tenant-b-scenarios.test.mjs` holds six fixtures for the classifier (ok / header-check / permission-403-is-not-header / row-level / search-failure-is-other / unreadable).

## 4. What was actually run today

| Check | Reading |
|---|---|
| `node --check` on both files | pass |
| `node --test scripts/run-ai1-tenant-b-scenarios.test.mjs` | 6 tests, 6 pass, 0 fail |
| Host `/app/capabilities` | `000` — no host listening on 48080 |
| `docker ps` | only `keelbase-yudao-pg` and `keelbase-yudao-cache` (both up); unchanged |
| `docker exec … psql` | refused by the nightly guard: “工作日 05:00–19:00 禁止推送、部署、迁移或删除” |

**Not run:** every assertion that needs a live host and database. No real reading exists yet for tenant-B `get`/`search`/`page`, the header-check contrast, or the SQL row counts. A5 is still PARTIAL.

## 5. Runbook (20:45 knowledge task, or the user)

The 20:45 task starts its own stack (PG 39895, Redis 39896, embedding stub 48193, host 48195, DB `ai1kg`). **Since 2026-12-04 13:5x the gate is mounted in the suite**: branch `claude/ai1-knowledge-gate-1204`, commit `9785d9ac18`, adds both scripts and lists the gate in `ORDER` right after `run-ai1-knowledge-scenarios.mjs`; `scripts/run-all-scenarios.sh` therefore runs it automatically (verified by `--list`: gate 32). The commands below remain the direct/fallback run.

```bash
git -C D:/Rain6fish/KeelBase-Vue-Pro show claude/ai1-tenant-b-1204:scripts/run-ai1-tenant-b-scenarios.mjs > scripts/run-ai1-tenant-b-scenarios.mjs
git -C D:/Rain6fish/KeelBase-Vue-Pro show claude/ai1-tenant-b-1204:scripts/run-ai1-tenant-b-scenarios.test.mjs > scripts/run-ai1-tenant-b-scenarios.test.mjs
node --test scripts/run-ai1-tenant-b-scenarios.test.mjs

HOST_URL=http://127.0.0.1:48195 PG_CONTAINER=ai1kg-pg PG_DB=ai1kg TENANT_ID=1 \
AI1_EMBEDDING_BASE_URL=http://127.0.0.1:48193 AI1_EMBEDDING_API_KEY=stub-key AI1_EMBEDDING_MODEL=mock-embedding-1024 \
node scripts/run-ai1-tenant-b-scenarios.mjs
```

Expected green readings: `getB=row-level searchB=row-level headerCheck=header-check pageTotalB=0 docPageTotalB=0 kbTenantRowsA=1 kbTenantRowsB=0`, ending `0 failed`. If the run reports `header-check` for `getB`/`searchB`, the tenant header is wrong; if it reports `other` with `没有该操作权限`, the tenant-B role did not receive the knowledge menus. Exit 2 means the embedding model or the permission rows are missing — not a pass.

`run-server.sh` needs `yudao-server/target/yudao-server.jar`; if the worktree has none, copy the existing main-checkout jar (`D:/Rain6fish/KeelBase-Vue-Pro/yudao-server/target/yudao-server.jar`, built 2026-12-02) and record that its provenance is that jar, not a build of `3b7e324b17`.

## 6. Unverified

- The green path itself (no host, `docker exec` blocked).
- Whether the tenant-package + tenant creation APIs behave as read here on `3b7e324b17` (read statically; not executed).
- Whether the tenant-B role's grants are refreshed in the permission cache on a fresh tenant (code says the role is new, so no stale cache; not measured).
- Whether a second run reuses the fixture correctly (login path not exercised).

---

# 中文

## 一、行级过滤点在哪

| 层 | 代码 | 做了什么 |
|---|---|---|
| 表结构 | `sql/keelbase-ai1.sql:140-181` | `ai1_knowledge_base` 与 `ai1_knowledge_document` 都带 `tenant_id bigint not null default 0`。 |
| 实体 | `Ai1KnowledgeBaseDO.java:27`、`Ai1KnowledgeDocumentDO.java:23` | 继承 `TenantBaseDO`，故 MyBatis-Plus 租户拦截器把两者都视为按租户收窄。 |
| 拦截器 | `TenantDatabaseInterceptor.java:46-86` | 凡实体可赋给 `TenantBaseDO`，`ignoreTable` 即为假；`getTenantId()`（`:41`）取 `TenantContextHolder` 的当前租户，于是这两张表上的每条语句都会追加 `tenant_id = <当前>`。 |
| 忽略表 | `yudao-server/src/main/resources/application.yaml:323` | `ignore-tables` 为空；`yudao-module-ai1-springai` 内没有 `@TenantIgnore`。 |
| 读路径 | `Ai1KnowledgeBaseServiceImpl.java:117-126`（`getKnowledgeBase`、`validateKnowledgeBaseExists`） | 都走 `knowledgeBaseMapper.selectById(id)`，受租户过滤。 |
| 检索路径 | `Ai1KnowledgeBaseServiceImpl.java:157-169`（`searchKnowledgeBase`） | 访问向量库**之前**用同一个 `validateKnowledgeBaseExists` 校验知识库；当前租户下不存在的 id 走不到 `Ai1RagTool.search`。 |
| 向量存储 | `Ai1RagTool`（表名 `knowledge_base_<全局唯一 id>`） | 表名不带租户，故隔离完全落在那次按租户的行查询上 —— 正是 2026-12-03 验收没能跑到的那一环。 |

**结论。** 行级过滤点就是 `ai1_knowledge_base` / `ai1_knowledge_document` 上的 MyBatis-Plus 租户拦截器，由服务层的 `selectById` 触发。向量检索本身不按租户收窄，它由上面那次行查询守着。

## 二、两种拒绝分开

| 拒绝 | 来源 | 读数 |
|---|---|---|
| 头校验 | `TenantSecurityWebFilter.java:66-84`：`tenant-id` 头必须等于登录用户的租户 | 响应体 `code=403`、`msg=您无权访问该租户的数据`；请求根本到不了控制器，也到不了 MyBatis |
| 行级隔离 | `TenantDatabaseInterceptor` 追加 `tenant_id = <调用方>`；`selectById` 返回 null | `code=1041002000`、`msg=知识库不存在`（`Ai1ErrorCodeConstants.java:34`）；控制器跑了、查询也跑了 |

脚本里的 `classifyKnowledgeRead` 把 `header-check`（403 **且**话是 `无权访问该租户的数据`）与 `row-level`（1041002000）分开；单纯的无权限拒绝也用 403，但话是 `没有该操作权限`，归为 `other`，绝不归成 `row-level`。

## 三、测试做了什么

`scripts/run-ai1-tenant-b-scenarios.mjs`：

1. 前置：宿主 `/app/capabilities` 应答；必须有嵌入模型，契约与 `run-ai1-knowledge-scenarios.mjs` 相同（`AI1_EMBEDDING_BASE_URL` + `AI1_EMBEDDING_API_KEY` + `AI1_EMBEDDING_MODEL`，或 `AI1_EMBEDDING_MODEL_ID`）；`ai1:knowledge*` 权限行必须已种上。缺前置退出 **2**（判不了），绝不判 0。
2. tenant-1 建库、入库一篇文档、向量化、检索 —— 正对照。
3. tenant-B 走宿主自己的 system 接口建出来：先 `POST /system/tenant-package/create`（带知识库菜单 id），再 `POST /system/tenant/create`，后者连带建出该租户的 `tenant_admin` 角色与用户。夹具名为 `ai1-tenant-b-fixture`，跨轮保留，检查因此可重复。
4. tenant-B 用自己的账号、自己的 `tenant-id` 头登录后：
   - `GET /ai1/knowledge/get?id=<tenant-1 的库>` → 须为 `row-level`（1041002000），**不得**是 `header-check`；
   - `GET /ai1/knowledge/search?id=<tenant-1 的库>&query=…` → 须为 `row-level`；
   - `GET /ai1/knowledge/page` → `total=0`；
   - `GET /ai1/knowledge/document/page?knowledgeBaseId=<tenant-1 的库>` → `total=0`；
   - 同一个 token 配 **tenant-1 的头** → 须为 `header-check`（403），这是对照项。
5. tenant-1 仍读得到同一份库（`/get` code 0、`/search` code 0，第 0 条是那篇文档）。
6. SQL 布局读数：库行的 `tenant_id` 是 1；同一个 id 在 tenant-B 下计数 0。
7. 收尾：删库（连带删向量表）；本轮建的 provider/model 拆掉。tenant-B 夹具默认保留；给 `AI1_TENANT_B_CLEANUP=1` 则连租户、它的用户/角色行与套餐一起拆。

`scripts/run-ai1-tenant-b-scenarios.test.mjs` 为分类函数备了六例（ok / header-check / 403 无权限不算头校验 / row-level / 检索失败归 other / 读不懂）。

## 四、今天实际跑了什么

| 检查 | 读数 |
|---|---|
| 两个文件的 `node --check` | 过 |
| `node --test scripts/run-ai1-tenant-b-scenarios.test.mjs` | 6 例，6 过，0 失败 |
| 宿主 `/app/capabilities` | `000` —— 48080 上没有宿主 |
| `docker ps` | 只有 `keelbase-yudao-pg` 与 `keelbase-yudao-cache`（均 up），前后不变 |
| `docker exec … psql` | 被夜间守卫拒绝：「工作日 05:00–19:00 禁止推送、部署、迁移或删除」 |

**没跑的：** 一切需要活宿主与数据库的断言。tenant-B 的 `get`/`search`/`page`、头校验对照、SQL 行计数，都还没有真读数。A5 仍是**部分**。

## 五、执行规程（20:45 knowledge 任务或用户）

20:45 的任务会起自己的栈（PG 39895、Redis 39896、嵌入 stub 48193、宿主 48195、库 `ai1kg`）。**2026-12-04 13:5x 起这道门已挂进套件**：分支 `claude/ai1-knowledge-gate-1204` 提交 `9785d9ac18`，新增两个脚本并把门登记在 `ORDER` 里、紧跟 `run-ai1-knowledge-scenarios.mjs`，故 `scripts/run-all-scenarios.sh` 会自动跑到它（`--list` 已核：第 32 道）。下面的命令仍作直接运行/兜底：

```bash
git -C D:/Rain6fish/KeelBase-Vue-Pro show claude/ai1-tenant-b-1204:scripts/run-ai1-tenant-b-scenarios.mjs > scripts/run-ai1-tenant-b-scenarios.mjs
git -C D:/Rain6fish/KeelBase-Vue-Pro show claude/ai1-tenant-b-1204:scripts/run-ai1-tenant-b-scenarios.test.mjs > scripts/run-ai1-tenant-b-scenarios.test.mjs
node --test scripts/run-ai1-tenant-b-scenarios.test.mjs

HOST_URL=http://127.0.0.1:48195 PG_CONTAINER=ai1kg-pg PG_DB=ai1kg TENANT_ID=1 \
AI1_EMBEDDING_BASE_URL=http://127.0.0.1:48193 AI1_EMBEDDING_API_KEY=stub-key AI1_EMBEDDING_MODEL=mock-embedding-1024 \
node scripts/run-ai1-tenant-b-scenarios.mjs
```

期望的绿读数：`getB=row-level searchB=row-level headerCheck=header-check pageTotalB=0 docPageTotalB=0 kbTenantRowsA=1 kbTenantRowsB=0`，末行 `0 failed`。若 `getB`/`searchB` 报 `header-check`，是租户头拿错了；若报 `other` 且话是 `没有该操作权限`，是 tenant-B 的角色没拿到知识库菜单。退出 2 表示缺嵌入模型或缺权限行 —— **不是通过**。

`run-server.sh` 要 `yudao-server/target/yudao-server.jar`；worktree 里没有就拷主检出那份已有的（`D:/Rain6fish/KeelBase-Vue-Pro/yudao-server/target/yudao-server.jar`，2026-12-02 构建），并如实记录：那是那份 jar 的出处，不是 `3b7e324b17` 的构建。

## 六、未验证

- 绿路径本身（无宿主、`docker exec` 被拦）。
- 租户套餐与租户创建接口在 `3b7e324b17` 上的实际行为（只做了静态阅读，没执行）。
- 新租户的角色授予在权限缓存里的刷新（代码上角色是新行，没有陈旧缓存；未实测）。
- 第二轮能否正确复用夹具（登录那条路没跑）。
