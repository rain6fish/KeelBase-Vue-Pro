# DM8: build a local image and run the W13 row steps / DM8：本地镜像构建与 W13 存量行三步

Status: **not supported, not verified** for the W13 existing-row migration. This recipe has never been run
here — no DM8 installation package and no `dm.key` were available on 2026-12-16 (see
`handoff/bl75-dm8-recipe-1216.md`). The shipped column-default file
(`sql/dm/upgrade/20261209-role-data-scope-default.sql`) is statically reviewed only. Do not quote this file
as execution evidence.

状态：W13 存量行迁移在 DM8 上**不支持、未验证**。本 recipe 在本机**从未跑过**——2026-12-16 没有 DM8
安装包，也没有 `dm.key`（见 `handoff/bl75-dm8-recipe-1216.md`）。随仓的列默认件
（`sql/dm/upgrade/20261209-role-data-scope-default.sql`）只做过静态复核。不要把本文件当成实跑证据。

---

## English

### 1. Media you need

DM8 is not distributed as a public container image. The vendor ships an installation package plus a
license file, and both must come from a licensed account:

- the DM8 installer package for x86_64 Linux (name and release vary, e.g. `dm8_*_x86_rh6_64_*.zip` /
  `.tar`; check the actual file name of the release you were given);
- `dm.key`, the license file tied to that release and to your installation;
- optionally, a vendor `Dockerfile` inside the package. If one is present, prefer it over the manual
  path in §2 and only add the license step.

Extract the package into an empty directory and read its own README/install notes before running anything:

```bash
mkdir -p /tmp/dm8-pkg && cd /tmp/dm8-pkg
unzip -l dm8_*.zip     # or: tar -tf dm8_*.tar
```

### 2. Build the image (manual path)

The following is the shape of a build; adapt the installer flags to the release you have. It is not a
copy-paste-verified script.

1. Start from a glibc-based x86_64 image the release supports (its install notes name the supported
   distributions; `ubuntu:22.04` or a matching `openEuler`/`centos` generation are the usual choices).
2. Run the silent installer with a response file: `DMInstall.bin -q <response.xml>`. Fill in install
   path, language, timezone and components; the release's own silent-install notes describe the exact
   schema.
3. Put the license where the server reads it: replace `$DM_HOME/bin/dm.key` with your licensed `dm.key`.
   A server started without it runs under the vendor's trial terms, which is not what a test image
   should rest on.
4. Initialize an instance (default port 5236; adjust `PAGE_SIZE`/`CHARSET` only if your target DB was
   created differently):

   ```bash
   $DM_HOME/bin/dminit PATH=/dm/data DB_NAME=DAMENG INSTANCE_NAME=DMSERVER \
     PORT_NUM=5236 PAGE_SIZE=16 EXTENT_SIZE=16 CASE_SENSITIVE=1 CHARSET=1 LENGTH_IN_CHAR=1
   ```

5. Start the server in the foreground (`$DM_HOME/bin/dmserver /dm/data/DAMENG/dm.ini`) or as the image
   entrypoint, and wait for it to report the instance open.
6. Load the schema dump from this repo with DIsql:

   ```bash
   $DM_HOME/bin/disql SYSDBA/SYSDBA@127.0.0.1:5236
   SQL> start /sql/ruoyi-vue-pro-dm8.sql
   ```

   The dump already creates `system_role` with `data_scope smallint DEFAULT 5` and
   `deleted bit DEFAULT '0'`, and inserts its rows under `SET IDENTITY_INSERT`.

### 3. Run count / migrate / rollback

No DM8 count / migrate / rollback files are shipped (see `sql/UPGRADE.md`). The operator writes the
three files against their own instance, following the shape in `sql/UPGRADE.md`: read-only count, a
snapshot taken before any update, the update, and a rollback that restores only rows still at `5`.
DM8 notes for that shape:

- `data_scope` is `smallint`, `deleted` is `bit`; compare `deleted = 0`, never `deleted = '0'`;
- snapshot with `CREATE TABLE system_role_data_scope_bak_20261210 AS SELECT ... FROM system_role
  WHERE ...` — the name is under DM8's 128-byte identifier limit;
- update with `UPDATE system_role SET data_scope = 5 WHERE data_scope = 1 AND type <> 1 AND deleted = 0`;
- roll back with `UPDATE system_role SET data_scope = 1 WHERE data_scope = 5 AND id IN (SELECT id FROM
  system_role_data_scope_bak_20261210)`.

Run each file separately so its output is captured, e.g. in DIsql:

```bash
$DM_HOME/bin/disql SYSDBA/SYSDBA@127.0.0.1:5236
SQL> start /path/20261210-role-data-scope-existing-rows-count.sql
SQL> start /path/20261210-role-data-scope-existing-rows-migrate.sql
SQL> start /path/20261210-role-data-scope-existing-rows-rollback.sql
```

Check after each step: count before/after, snapshot row count, that built-in (`type = 1`) roles and
soft-deleted rows never move, and that a second `migrate` inserts zero snapshot rows. A run only counts as
evidence when all three steps exit cleanly and the readings are recorded — then update this file and
`sql/UPGRADE.md` with the release, date and readings. Until that happens, the declaration stays
"not supported, not verified".

## 中文

### 1. 需要哪些介质

DM8 不提供公开容器镜像。厂商分发的是安装包加授权文件，两者都须来自有授权的账号：

- x86_64 Linux 的 DM8 安装包（名称与版本随发布而变，例如 `dm8_*_x86_rh6_64_*.zip` / `.tar`；以你实际
  拿到的发布件文件名为准）；
- `dm.key`，与该发布件及本次安装绑定的授权文件；
- 包里可能还带厂商的 `Dockerfile`。若有，优先走它，只补授权那一步，不必照 §2 手搓。

解包到空目录，先读包内自带的 README / 安装说明再动手：

```bash
mkdir -p /tmp/dm8-pkg && cd /tmp/dm8-pkg
unzip -l dm8_*.zip     # 或：tar -tf dm8_*.tar
```

### 2. 构建镜像（手工路径）

下面给出的是构建形状，安装器参数按你手上的发布件调整；这不是逐字验证过的脚本。

1. 选该发布件支持的 glibc x86_64 基础镜像（其安装说明会列支持的系统；常见是 `ubuntu:22.04` 或同代的
   `openEuler` / `centos`）。
2. 用应答文件跑静默安装：`DMInstall.bin -q <response.xml>`。填好安装路径、语言、时区和组件；应答文件的
   确切结构见该发布件的静默安装说明。
3. 把授权放到服务读取的位置：用你有授权的 `dm.key` 覆盖 `$DM_HOME/bin/dm.key`。不带它启动会落到厂商的
   试用条款上，测试镜像不该靠这个。
4. 初始化实例（默认端口 5236；仅当目标库建得不一样时才调整 `PAGE_SIZE` / `CHARSET`）：

   ```bash
   $DM_HOME/bin/dminit PATH=/dm/data DB_NAME=DAMENG INSTANCE_NAME=DMSERVER \
     PORT_NUM=5236 PAGE_SIZE=16 EXTENT_SIZE=16 CASE_SENSITIVE=1 CHARSET=1 LENGTH_IN_CHAR=1
   ```

5. 前台启动（`$DM_HOME/bin/dmserver /dm/data/DAMENG/dm.ini`）或把它做成镜像入口，等到实例显示已打开。
6. 用 DIsql 灌本仓的建库 dump：

   ```bash
   $DM_HOME/bin/disql SYSDBA/SYSDBA@127.0.0.1:5236
   SQL> start /sql/ruoyi-vue-pro-dm8.sql
   ```

   该 dump 已按 `data_scope smallint DEFAULT 5`、`deleted bit DEFAULT '0'` 建 `system_role`，并在
   `SET IDENTITY_INSERT` 下插入自带行。

### 3. 跑 count / migrate / rollback

本仓**不提供** DM8 的 count / migrate / rollback 三件（见 `sql/UPGRADE.md`）。操作者按 `sql/UPGRADE.md`
里的形状，在自己的实例上写这三份：只读计数、写入前快照、更新、只恢复仍为 `5` 的回滚。DM8 侧要点：

- `data_scope` 是 `smallint`，`deleted` 是 `bit`；比较写 `deleted = 0`，不要写 `deleted = '0'`；
- 快照用 `CREATE TABLE system_role_data_scope_bak_20261210 AS SELECT ... FROM system_role WHERE ...`——
  表名在 DM8 的 128 字节标识符上限之内；
- 更新用 `UPDATE system_role SET data_scope = 5 WHERE data_scope = 1 AND type <> 1 AND deleted = 0`；
- 回滚用 `UPDATE system_role SET data_scope = 1 WHERE data_scope = 5 AND id IN (SELECT id FROM
  system_role_data_scope_bak_20261210)`。

逐份执行并留存输出，例如在 DIsql 里：

```bash
$DM_HOME/bin/disql SYSDBA/SYSDBA@127.0.0.1:5236
SQL> start /path/20261210-role-data-scope-existing-rows-count.sql
SQL> start /path/20261210-role-data-scope-existing-rows-migrate.sql
SQL> start /path/20261210-role-data-scope-existing-rows-rollback.sql
```

每步之后核对：前后计数、快照行数、内置（`type = 1`）角色与软删行始终不动、二次 `migrate` 快照插入为零。
三件全部干净退出且读数留档，才算证据——那时再把发布版本、日期与读数补进本文件与 `sql/UPGRADE.md`。
在那之前，声明维持「不支持、未验证」。
