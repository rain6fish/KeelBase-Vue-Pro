# BL-05 — W13 count / migrate / rollback on OceanBase: feasibility run (2026-12-14)

Result: **SUPPORTED**. An OceanBase CE 4.4.2.1 container was started on an isolated port, the schema
was loaded, the W53 fixture shape was inserted, and the three MySQL upgrade files ran in order:
count `exit 0`, migrate `exit 0`, rollback `exit 0`. The snapshot table held exactly the two affected
rows, rollback restored both, and a re-run of migrate was a no-op against the existing snapshot. No
syntax change is needed; the MySQL files run as shipped. No source file or SQL file was modified, and
nothing was committed or pushed.

## 1. Inputs

- `sql/mysql/upgrade/20261210-role-data-scope-existing-rows-{count,migrate,rollback}.sql` — the files
  `sql/UPGRADE.md` assigns to both MySQL 8.x and OceanBase (MySQL mode).
- `sql/oceanbase/ruoyi-vue-pro.sql` — 48-table install dump (OceanBase copy of the MySQL dump).
- Fixture of 2026-12-14, identical in shape to W53's `fixtures-mysql.sql` (one SYSTEM role, three
  non-SYSTEM roles covering live / soft-deleted / already-SELF, plus one cross-tenant role).

## 2. Environment

| Item | Value |
|---|---|
| Host | Windows 11, Git Bash |
| Docker | 29.10.1, Docker VM 16 GB |
| Image | `docker.m.daocloud.io/oceanbase/oceanbase-ce:latest` @ `sha256:eaa2c3b3…9cec54` |
| Server | OceanBase CE **4.4.2.1** (r101000022026050611), `@@version = 5.7.25-OceanBase_CE-v4.4.2.1` |
| Container | `bl05-ob`, host port **42881** → 2881, `MODE=mini`, `OB_TENANT_NAME=test` |
| Client | container `obclient`, `root@test`, default charset utf8mb4 |
| Readiness | tenant accepted connections 200 s after `docker run` |
| Schema load | 48 tables, `exit 0`, 71 s, no stderr |

`sysbench`/AIOLimits warnings from `obd` during boot were non-fatal; the observer and the tenant both
reported healthy in `docker logs`. The host port 42881 was free before start; neighbouring sessions'
containers (`w56-pg` 39901, `w56-redis` 39902) were left untouched.

## 3. Fixture

Same ids and expected outcomes as W53, so the readings are directly comparable:

| id | tenant | code | type | deleted | data_scope | expected |
|---|---|---|---|---|---|---|
| 5101 | 1 | `w53_system_all` | 1 SYSTEM | 0 | 1 | untouched (built-in) |
| 5102 | 1 | `w53_custom_all_live` | 2 CUSTOM | 0 | 1 | migrated to 5 |
| 5103 | 1 | `w53_custom_all_deleted` | 2 CUSTOM | 1 | 1 | untouched (deleted) |
| 5104 | 1 | `w53_custom_self_live` | 2 CUSTOM | 0 | 5 | untouched (already SELF) |
| 5112 | 121 | `w53_custom_all_t121` | 2 CUSTOM | 0 | 1 | migrated to 5 (cross-tenant) |

Fixture insert: `exit 0`, 5 rows.

## 4. Readings

| Step | Command | Exit | Reading |
|---|---|---|---|
| Count | `obclient < …-count.sql` | 0 | 8 roles with `data_scope = 1`; `affected_non_system_live = 2`; breakdown SYSTEM/live 5, CUSTOM/live 2, CUSTOM/deleted 1 |
| Migrate | `obclient < …-migrate.sql` | 0 | read-back 5102 and 5112: before 1 → after 5 |
| Backup check | `select … from system_role_data_scope_bak_20261210` | 0 | 2 rows (5102, 5112), `data_scope = 1`, `backed_up_at = 2026-12-14 12:59:13` |
| Rollback | `obclient < …-rollback.sql` | 0 | `restored_scope = current_scope = 1` for 5102 and 5112; snapshot still holds 2 rows |
| Count (after rollback) | `obclient < …-count.sql` | 0 | `affected_non_system_live = 2` again |
| Migrate (re-run) | `obclient < …-migrate.sql` | 0 | read-back 1 → 5 again; snapshot stayed at 2 rows, `min(data_scope) = 1` |
| Rollback (second, to restore fixture state for §5) | `obclient < …-rollback.sql` | 0 | 5102 and 5112 back to 1; snapshot still 2 rows |

Untouched rows stayed untouched in every pass: 5101 (SYSTEM) and 5103 (soft-deleted) remained at 1,
and 5104 (already SELF) remained at 5. `deleted` is `bit(1)` on OceanBase as on MySQL; `deleted = 0`
and `CAST(deleted AS UNSIGNED) = 0` both evaluated correctly. The table client renders the raw bit
value as a non-printable character, which is a display fact, not a result difference — the grouped
count distinguishes deleted and live rows correctly (1 vs 2).

## 5. Startup alert: does it cover OceanBase?

**Code reading, not configuration reading.** The startup alert is `RoleDataScopeAudit`
(`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/RoleDataScopeAudit.java`):

- `auditOnStartup` runs on `ApplicationReadyEvent` and calls `findEveryRowNonSystemRoles` through
  `RoleMapper` (`RoleDataScopeAudit.java:104-119`). It reads whatever datasource the application is
  wired to; there is no dialect switch, whitelist or per-dialect branch anywhere in the class.
- The predicate is `data_scope = 1 AND type <> 1` (`RoleDataScopeAudit.java:90-94`), with tenant
  scoping deliberately ignored and no `deleted` filter.
- The warning text points the operator at `sql/<dialect>/upgrade/20261210-…-migrate.sql`
  (`RoleDataScopeAudit.java:55-56`, `70-73`).

Executed against the OceanBase fixture, the same predicate returns the expected offenders:

| State | Audit query result (id, type, data_scope) | Exit |
|---|---|---|
| Fixture state (before migrate) | 5102, 5103, 5112 | 0 |
| After migrate | 5103 only (soft-deleted custom role; the query intentionally does not filter `deleted`) | 0 |

The query shape the audit issues is accepted by OceanBase unchanged, so the alert covers this
dialect. One caveat found while reading: the literal `<dialect>` in the alert resolves to
`sql/oceanbase/upgrade/…` on this engine, and **that directory does not exist** — `sql/oceanbase/`
holds only the two install dumps, while `sql/UPGRADE.md` states OceanBase uses the MySQL files. The
alert fires and names the condition, but an operator following its path on OceanBase would find no
file there. This is a wording/pointer gap, not a missing alert, and it is outside BL-05's
"do not change scripts" scope; it is recorded here for a follow-up decision.

## 6. Dialect compatibility

Every statement in the three files executed as shipped:

- `CREATE TABLE IF NOT EXISTS … ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = …` — accepted.
- `START TRANSACTION` / `COMMIT` — accepted.
- `INSERT … SELECT … ON DUPLICATE KEY UPDATE` — accepted; second run kept the original snapshot.
- `UPDATE system_role r JOIN … SET …` — accepted.
- `CURRENT_TIMESTAMP`, `datetime`, `tinyint`, `varchar`, `bigint` — accepted.
- `deleted = 0` against `bit(1)` — accepted.

No error, no warning, no statement that needed a rewrite. There is therefore no failure point to
report.

## 7. What was not run

- The full application was not booted against OceanBase. The brief's acceptance for a supported
  dialect is the three files' exit codes plus sampled rows and backup readings, all of which were
  taken at the SQL level. The app-level probe exists for PostgreSQL in W53 and was not repeated here.
- The 20261209 default-value file was not re-tested; BL-05 asked about the count / migrate / rollback
  trio only.

## 8. Cleanup

`docker rm -f bl05-ob` removed the container and its writable layer. After teardown: no container and
no volume whose name starts with `bl05`; host port 42881 free. Raw outputs and the fixture are kept
outside the repository in the group notes folder under `bl05/`.

## 9. Acceptance

| Criterion | Status | Evidence |
|---|---|---|
| Count / migrate / rollback exit 0 on OceanBase | MET | §4, all six invocations exit 0 |
| Sampled rows read back after migrate | MET | §4: 5102 and 5112 read 1 → 5 |
| Backup table holds the affected rows | MET | §4: 2 rows, `data_scope = 1`, timestamped |
| Rollback restores and snapshot survives | MET | §4: restored to 1, 2 rows retained |
| Startup alert covers the dialect | MET | §5: mapper-based audit, no dialect branch; predicate returns 3 → 1 offenders with exit 0; pointer caveat recorded |
| No source or SQL change, no commit | MET | `git status` shows only pre-existing work from other sessions; this file is the only addition from this run |

The stop condition "no image ⇒ not run" was not reached: a local image was present and the engine ran.

---

# BL-05 —— W13 的 count / migrate / rollback 在 OceanBase 上的可行性（2026-12-14）

结论：**支持**。在隔离端口起了 OceanBase CE 4.4.2.1 容器，灌入 schema 与 W53 同形夹具，按顺序
执行 MySQL 三件：count `exit 0`、migrate `exit 0`、rollback `exit 0`。备份表恰好装着两条受影响行，
回滚把两行复原，重跑 migrate 对既有快照是空操作。不需要改任何语法，MySQL 三件原样可跑。未修改源码或
SQL，未提交、未推送。

## 1. 输入

- `sql/mysql/upgrade/20261210-role-data-scope-existing-rows-{count,migrate,rollback}.sql` ——
  `sql/UPGRADE.md` 指派给 MySQL 8.x 与 OceanBase（MySQL 模式）的文件。
- `sql/oceanbase/ruoyi-vue-pro.sql` —— 48 张表的安装 dump（MySQL dump 的 OceanBase 副本）。
- 2026-12-14 的夹具，形状与 W53 的 `fixtures-mysql.sql` 完全一致（1 个 SYSTEM 角色、3 个非 SYSTEM
  角色分别覆盖未删 / 软删 / 已是 SELF，另有 1 个跨租户角色）。

## 2. 环境

| 项目 | 取值 |
|---|---|
| 宿主 | Windows 11，Git Bash |
| Docker | 29.10.1，Docker VM 16 GB |
| 镜像 | `docker.m.daocloud.io/oceanbase/oceanbase-ce:latest` @ `sha256:eaa2c3b3…9cec54` |
| 服务端 | OceanBase CE **4.4.2.1**（r101000022026050611），`@@version = 5.7.25-OceanBase_CE-v4.4.2.1` |
| 容器 | `bl05-ob`，宿主端口 **42881** → 2881，`MODE=mini`，`OB_TENANT_NAME=test` |
| 客户端 | 容器内 `obclient`，`root@test`，默认字符集 utf8mb4 |
| 就绪 | `docker run` 后 200 秒租户开始接受连接 |
| schema 灌入 | 48 张表，`exit 0`，71 秒，无 stderr |

启动期间 `obd` 报的 AIO / 句柄类告警不致命；`docker logs` 里 observer 与租户均报健康。起栈前宿主端口
42881 为空闲；邻座会话的容器（`w56-pg` 39901、`w56-redis` 39902）未动。

## 3. 夹具

id 与预期结果与 W53 相同，读数可直接对比：

| id | 租户 | code | 类型 | deleted | data_scope | 预期 |
|---|---|---|---|---|---|---|
| 5101 | 1 | `w53_system_all` | 1 SYSTEM | 0 | 1 | 不动（内置） |
| 5102 | 1 | `w53_custom_all_live` | 2 CUSTOM | 0 | 1 | 改为 5 |
| 5103 | 1 | `w53_custom_all_deleted` | 2 CUSTOM | 1 | 1 | 不动（已删除） |
| 5104 | 1 | `w53_custom_self_live` | 2 CUSTOM | 0 | 5 | 不动（已是 SELF） |
| 5112 | 121 | `w53_custom_all_t121` | 2 CUSTOM | 0 | 1 | 改为 5（跨租户） |

夹具插入：`exit 0`，5 行。

## 4. 读数

| 步骤 | 命令 | Exit | 读数 |
|---|---|---|---|
| count | `obclient < …-count.sql` | 0 | `data_scope = 1` 共 8 行；`affected_non_system_live = 2`；分组 SYSTEM/未删 5、CUSTOM/未删 2、CUSTOM/已删 1 |
| migrate | `obclient < …-migrate.sql` | 0 | 回读 5102、5112：迁移前 1 → 迁移后 5 |
| 备份核对 | `select … from system_role_data_scope_bak_20261210` | 0 | 2 行（5102、5112），`data_scope = 1`，`backed_up_at = 2026-12-14 12:59:13` |
| rollback | `obclient < …-rollback.sql` | 0 | 5102、5112 的 `restored_scope = current_scope = 1`；备份表仍有 2 行 |
| 回滚后 count | `obclient < …-count.sql` | 0 | `affected_non_system_live` 回到 2 |
| 重跑 migrate | `obclient < …-migrate.sql` | 0 | 回读再次 1 → 5；快照仍为 2 行、`min(data_scope) = 1` |
| 第二次 rollback（为 §5 恢复夹具态） | `obclient < …-rollback.sql` | 0 | 5102、5112 回到 1；快照仍为 2 行 |

每一轮里不该动的行都没动：5101（SYSTEM）与 5103（软删）保持 1，5104（已是 SELF）保持 5。
`deleted` 在 OceanBase 上同为 `bit(1)`；`deleted = 0` 与 `CAST(deleted AS UNSIGNED) = 0` 都判对了。
表格客户端把 bit 原值渲染成不可见字符，这是显示层事实，不是结果差异——分组计数正确区分了已删与未删
（1 与 2）。

## 5. 启动告警：是否覆盖该方言

**读代码，不是只看配置。** 启动告警是 `RoleDataScopeAudit`
（`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/permission/RoleDataScopeAudit.java`）：

- `auditOnStartup` 挂 `ApplicationReadyEvent`，经 `RoleMapper` 调 `findEveryRowNonSystemRoles`
  （`RoleDataScopeAudit.java:104-119`）。它读的就是应用接入的那个数据源；类里没有方言分支、白名单或
  按方言分叉的代码。
- 谓词是 `data_scope = 1 AND type <> 1`（`RoleDataScopeAudit.java:90-94`），刻意忽略租户，且不过滤
  `deleted`。
- 告警文案把操作者指向 `sql/<dialect>/upgrade/20261210-…-migrate.sql`
  （`RoleDataScopeAudit.java:55-56`、`70-73`）。

在 OceanBase 夹具上执行同一谓词，返回的正是预期越界集合：

| 状态 | 审计查询结果（id、type、data_scope） | Exit |
|---|---|---|
| 夹具态（migrate 之前） | 5102、5103、5112 | 0 |
| migrate 之后 | 仅 5103（软删的自定义角色；查询刻意不过滤 `deleted`） | 0 |

审计所用的查询形状在 OceanBase 上原样可执行，故告警覆盖该方言。读代码时发现一处文案缺口：告警里的
`<dialect>` 在本引擎上会展开为 `sql/oceanbase/upgrade/…`，而**该目录并不存在**——`sql/oceanbase/`
下只有两份安装 dump，`sql/UPGRADE.md` 则写明 OceanBase 用 MySQL 的三份文件。告警本身会触发、会点名
条件，但操作者沿它给的路径在 OceanBase 上找不到文件。这是文案/指路问题，不是告警缺失；它超出 BL-05
「不改脚本」的范围，记在这里供后续决定。

## 6. 方言兼容性

三份文件里的每条语句都按原样执行成功：

- `CREATE TABLE IF NOT EXISTS … ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = …` —— 接受。
- `START TRANSACTION` / `COMMIT` —— 接受。
- `INSERT … SELECT … ON DUPLICATE KEY UPDATE` —— 接受；二次执行保留最初快照。
- `UPDATE system_role r JOIN … SET …` —— 接受。
- `CURRENT_TIMESTAMP`、`datetime`、`tinyint`、`varchar`、`bigint` —— 接受。
- 对 `bit(1)` 的 `deleted = 0` —— 接受。

无报错、无告警、无需改写的语句。因此没有失败点可报。

## 7. 未跑的部分

- 没有把完整应用起在 OceanBase 上。支持方言的验收判据是三件的 exit code、抽查行与备份读数，这些都在
  SQL 层取到了；应用级探针在 W53 里只对 PostgreSQL 做过，这里没有重复。
- 没有重测 20261209 的默认值文件；BL-05 只问 count / migrate / rollback 三件。

## 8. 收尾

`docker rm -f bl05-ob` 删除容器及其可写层。删除后：名称以 `bl05` 开头的容器与卷均为空；宿主端口
42881 已释放。原始输出与夹具存放在仓外的本组笔记目录 `bl05/` 下。

## 9. 验收

| 判据 | 状态 | 证据 |
|---|---|---|
| OceanBase 上三件均 exit 0 | 满足 | §4，六次调用全 0 |
| 迁移后抽查行有读数 | 满足 | §4：5102、5112 回读 1 → 5 |
| 备份表装着受影响行 | 满足 | §4：2 行，`data_scope = 1`，带时间戳 |
| 回滚能复原且快照保留 | 满足 | §4：恢复为 1，2 行保留 |
| 启动告警覆盖该方言 | 满足 | §5：mapper 审计无方言分支；谓词返回 3 → 1 个越界角色、exit 0；指路缺口已记 |
| 未改源码 / SQL，未提交 | 满足 | `git status` 只有其它会话的既有改动；本次仅新增本文件 |

停止条件「无镜像 ⇒ 未跑」未触发：本机有镜像，引擎实际跑了。
