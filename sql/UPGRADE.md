# Database upgrade scripts / 数据库升级脚本

Section 1 is English; the Chinese equivalent starts at "中文说明".

---

## English

Install scripts under `sql/<dialect>/` are drop-and-recreate dumps: they are the path for a fresh database,
not for a database that is already running. Upgrade scripts live under `sql/<dialect>/upgrade/` and are
named after the change they carry.

| Upgrade file | Applies to |
|---|---|
| `sql/mysql/upgrade/20261209-role-data-scope-default.sql` | MySQL 8.x and OceanBase (MySQL mode) |
| `sql/postgresql/upgrade/20261209-role-data-scope-default.sql` | PostgreSQL, **and openGauss / Kingbase / HighGo** — all three are PostgreSQL-family engines and reuse this same file; they have no copy of their own |
| `sql/oracle/upgrade/20261209-role-data-scope-default.sql` | Oracle |
| `sql/sqlserver/upgrade/20261209-role-data-scope-default.sql` | SQL Server |
| `sql/dm/upgrade/20261209-role-data-scope-default.sql` | DM8 |
| `sql/oracle/upgrade/20261210-role-data-scope-existing-rows-{count,migrate,rollback}.sql` | Oracle |
| `sql/sqlserver/upgrade/20261210-role-data-scope-existing-rows-{count,migrate,rollback}.sql` | SQL Server |

`20261209-role-data-scope-default.sql` changes only the default of `system_role.data_scope`, from `1`
(ALL) to `5` (SELF), plus the five-value column description. Existing rows keep the value they already
store, a scope-less insert lands on `5`, and an explicit `1` or `5` is preserved. Re-running any of the
files is a no-op and must not error.

Execution evidence: PostgreSQL 17, MySQL 8.4 and OceanBase CE 4.4.2.1 were run end to end (install,
simulated old default `1`, upgrade, assertions, second apply). On 2026-12-14 the Oracle and SQL Server
files were additionally executed on Oracle Database 21c XE 21.0.0.0.0 and SQL Server 2022 (16.0.4335.5):
the default file applied twice with exit 0 on both, and the W13 trio below ran count / migrate / rollback
/ re-run with exit 0 (readings in `handoff/bl06-dialects-2026-12-14.md`). DM8 was reviewed statically only
— no local image or instance was available — so its file is shipped as reviewed, not as executed. The
DM8 build-and-run recipe is in `sql/dm/BUILD-IMAGE.md`; it is unrun for the same reason.

### Existing rows that still declare `data_scope = 1` (W13 residual)

`20261209-role-data-scope-default.sql` changes only the column default. Rows that already store `1` (ALL)
keep it; the application reports them at startup (`RoleDataScopeAudit`) and rewrites nothing. Moving them is
a deliberate, manual operation, split into three files so the affected set can be read before anything is
written:

| File | Purpose |
|---|---|
| `sql/mysql/upgrade/20261210-role-data-scope-existing-rows-count.sql` | Read-only list and counts |
| `sql/mysql/upgrade/20261210-role-data-scope-existing-rows-migrate.sql` | Snapshot the affected rows, then update them |
| `sql/mysql/upgrade/20261210-role-data-scope-existing-rows-rollback.sql` | Restore from that snapshot |
| `sql/oracle/upgrade/20261210-role-data-scope-existing-rows-{count,migrate,rollback}.sql` | The same three steps for Oracle: PL/SQL existence guard, `NOT EXISTS` snapshot, `MERGE` update |
| `sql/sqlserver/upgrade/20261210-role-data-scope-existing-rows-{count,migrate,rollback}.sql` | The same three steps for SQL Server: `OBJECT_ID` guard, `NOT EXISTS` snapshot, `UPDATE ... FROM` |

The PostgreSQL files carry the same three names under `sql/postgresql/upgrade/`; Oracle and SQL Server
carry them under `sql/oracle/upgrade/` and `sql/sqlserver/upgrade/`.

Default target: roles that are not built-in (`type <> 1`), not deleted, and still store `1`. Built-in
(`SYSTEM`) roles are meant to range over every row and are never touched. To migrate specific roles, replace
the `WHERE` in the migrate file's `INSERT` with an `id IN (...)` condition; the `UPDATE` reads the snapshot,
so the condition is written only once.

Before updating, the migrate file records every row it may change in
`system_role_data_scope_bak_20261210`; the rollback file restores only rows that still hold `5`, so a later
manual change is not overwritten. Keep the snapshot until the change is accepted.

None of these files runs automatically. Flyway is enabled, but its default location
(`classpath:db/migration`) contains no migrations and nothing under `sql/` is on that path, so application
startup never executes them. After a manual run, restart the application (or evict the role cache) so a
cached `data_scope` is not served.

OceanBase uses the MySQL files. openGauss, Kingbase and HighGo use the PostgreSQL files. Oracle and SQL
Server have their own three files, executed on Oracle Database 21c XE and SQL Server 2022 on 2026-12-14.
DM8 has no packaged row-migration file; use the same three steps with its own syntax. The column is
`smallint` on DM8 and `deleted` is `bit`. List with the count query, snapshot with
`CREATE TABLE ... AS SELECT`, update with `UPDATE system_role SET data_scope = 5 WHERE data_scope = 1 AND
type <> 1 AND deleted = 0`, and roll back by joining the snapshot. DM8 is **not supported and not
verified**: no count / migrate / rollback file ships for it, no instance or image was available, and
nothing above was executed on DM8. A build-and-run recipe (installer package plus `dm.key`) is in
`sql/dm/BUILD-IMAGE.md`; it has not been run either. Treat DM8 as a manual authoring-and-testing task
until a run with recorded readings is published.

## 中文说明

`sql/<方言>/` 下的安装脚本是「先 DROP 再 CREATE」的整库 dump：它们服务于全新数据库，不是已运行数据库
的升级路径。升级脚本放在 `sql/<方言>/upgrade/`，按所载改动命名。

| 升级件 | 适用方言 |
|---|---|
| `sql/mysql/upgrade/20261209-role-data-scope-default.sql` | MySQL 8.x 与 OceanBase（MySQL 模式） |
| `sql/postgresql/upgrade/20261209-role-data-scope-default.sql` | PostgreSQL，**以及 openGauss / Kingbase / HighGo** —— 三者都是 PostgreSQL 系引擎，复用这同一份文件，不再各自保留副本 |
| `sql/oracle/upgrade/20261209-role-data-scope-default.sql` | Oracle |
| `sql/sqlserver/upgrade/20261209-role-data-scope-default.sql` | SQL Server |
| `sql/dm/upgrade/20261209-role-data-scope-default.sql` | DM8 |
| `sql/oracle/upgrade/20261210-role-data-scope-existing-rows-{count,migrate,rollback}.sql` | Oracle 版同样三步：PL/SQL 判存在、`NOT EXISTS` 快照、`MERGE` 更新 |
| `sql/sqlserver/upgrade/20261210-role-data-scope-existing-rows-{count,migrate,rollback}.sql` | SQL Server 版同样三步：`OBJECT_ID` 判存在、`NOT EXISTS` 快照、`UPDATE ... FROM` 更新 |

`20261209-role-data-scope-default.sql` 只改 `system_role.data_scope` 的默认值（由 `1` 全部改为 `5`
仅本人）与五值列说明。既有行保留已存取值，不写 scope 的插入落到 `5`，显式 `1` 或 `5` 保留。任何一份
重复执行都应是空操作，不得报错。

执行证据：PostgreSQL 17、MySQL 8.4、OceanBase CE 4.4.2.1 已端到端实跑（安装、模拟旧默认 `1`、升级、
断言、二次执行）。2026-12-14 又在 Oracle Database 21c XE 21.0.0.0.0 与 SQL Server 2022（16.0.4335.5）
上实跑了 Oracle 与 SQL Server 的文件：默认值件两边各连跑两次均 exit 0，下面的 W13 三件也按
count / migrate / rollback / 重跑 跑到 exit 0（读数见 `handoff/bl06-dialects-2026-12-14.md`）。DM8 因本机
没有镜像或实例，只做了静态复核——随仓发布的是复核过的文件，不是实跑过的文件。DM8 的建镜像与跑法
recipe 在 `sql/dm/BUILD-IMAGE.md`，同理未实跑。

### 仍声明 `data_scope = 1` 的存量行（W13 余项）

`20261209-role-data-scope-default.sql` 只改列默认值。已经存着 `1`（全部行）的行保留原值；应用启动时只由
`RoleDataScopeAudit` 报告，不改写任何行。迁移它们是一次刻意的手工操作，拆成三份文件，好让操作者在写入之前
先看清受影响集合：

| 文件 | 用途 |
|---|---|
| `sql/mysql/upgrade/20261210-role-data-scope-existing-rows-count.sql` | 只读列表与计数 |
| `sql/mysql/upgrade/20261210-role-data-scope-existing-rows-migrate.sql` | 先快照受影响行，再更新 |
| `sql/mysql/upgrade/20261210-role-data-scope-existing-rows-rollback.sql` | 依据该快照恢复 |
| `sql/oracle/upgrade/20261210-role-data-scope-existing-rows-{count,migrate,rollback}.sql` | Oracle 版同样三步：PL/SQL 判存在、`NOT EXISTS` 快照、`MERGE` 更新 |
| `sql/sqlserver/upgrade/20261210-role-data-scope-existing-rows-{count,migrate,rollback}.sql` | SQL Server 版同样三步：`OBJECT_ID` 判存在、`NOT EXISTS` 快照、`UPDATE ... FROM` 更新 |

PostgreSQL 的三份文件同名，位于 `sql/postgresql/upgrade/`；Oracle 与 SQL Server 的同名文件分别在
`sql/oracle/upgrade/` 与 `sql/sqlserver/upgrade/`。

默认目标：非内置（`type <> 1`）、未删除、且仍存着 `1` 的角色。内置（`SYSTEM`）角色本就该覆盖全部行，永远不
动。若只迁移指定角色，把迁移件 `INSERT` 的 `WHERE` 换成 `id IN (...)` 条件；`UPDATE` 依据快照执行，条件只写
一处。

更新之前，迁移件把可能改动的每一行记进 `system_role_data_scope_bak_20261210`；回滚件只恢复当前仍为 `5` 的
行，故迁移之后的手工改动不会被覆盖。在变更被接受之前请保留快照。

这些文件都不会自动执行。Flyway 虽已启用，但其默认位置（`classpath:db/migration`）没有任何迁移文件，`sql/`
下也不在该路径上，应用启动不会执行它们。手工执行后请重启应用（或清除角色缓存），以免继续提供缓存里的旧
`data_scope`。

OceanBase 用 MySQL 的三份文件。openGauss、Kingbase、HighGo 用 PostgreSQL 的三份文件。Oracle 与 SQL Server
有自己的三份文件，已于 2026-12-14 在 Oracle Database 21c XE 与 SQL Server 2022 上实跑。DM8 没有随仓的
存量行迁移件，用自身语法走同样三步；列类型为 `smallint`，`deleted` 为 `bit`。用计数查询列出，用
`CREATE TABLE ... AS SELECT` 做快照，用
`UPDATE system_role SET data_scope = 5 WHERE data_scope = 1 AND type <> 1 AND deleted = 0` 迁移，回滚时与快照
关联。DM8 **不支持、也未验证**：不为它随仓提供 count / migrate / rollback 三件，本机没有实例或镜像，
上面三步在 DM8 上一步都没跑过。建镜像与跑三件的 recipe（安装包加 `dm.key`）见
`sql/dm/BUILD-IMAGE.md`，同样未实跑。在有实跑并按读数留档之前，DM8 一律按「手工编写、手工测试」处理。
