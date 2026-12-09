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

`20261209-role-data-scope-default.sql` changes only the default of `system_role.data_scope`, from `1`
(ALL) to `5` (SELF), plus the five-value column description. Existing rows keep the value they already
store, a scope-less insert lands on `5`, and an explicit `1` or `5` is preserved. Re-running any of the
files is a no-op and must not error.

Execution evidence: PostgreSQL 17, MySQL 8.4 and OceanBase CE 4.4.2.1 were run end to end (install,
simulated old default `1`, upgrade, assertions, second apply). Oracle, SQL Server and DM8 were reviewed
statically only — no local image or instance was available — so their files are shipped as reviewed, not
as executed.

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

`20261209-role-data-scope-default.sql` 只改 `system_role.data_scope` 的默认值（由 `1` 全部改为 `5`
仅本人）与五值列说明。既有行保留已存取值，不写 scope 的插入落到 `5`，显式 `1` 或 `5` 保留。任何一份
重复执行都应是空操作，不得报错。

执行证据：PostgreSQL 17、MySQL 8.4、OceanBase CE 4.4.2.1 已端到端实跑（安装、模拟旧默认 `1`、升级、
断言、二次执行）。Oracle、SQL Server、DM8 因本机没有镜像或实例，只做了静态复核——随仓发布的是复核过的
文件，不是实跑过的文件。
