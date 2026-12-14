# BL-07 — `system_dept` real-stack probe + startup-alert log assertion (2026-12-14)

Result: the alert half is **done and green**; the probe half ran on a real stack but **falsifies the stated
expectation**. A SELF-role account reads **zero** departments, not one. The 1-row reading belongs to a
`DEPT_ONLY` (scope 3) account. The root cause is in the existing rule, not in the probe: for `system_dept`
under SELF the rule builds neither a department expression (`deptIds` is empty) nor a user expression
(`system_dept` has no configured user column), so it falls back to `null = null`. No business code was
changed; the only repository change is the alert test plus this file.

## 1. What was asked

Backlog BL-07, from `handoff/weekly-report-1213-final.md` §六 ("W13 残留"):

1. A real-stack probe of `system_dept`: an account holding only a SELF role calls the department list; the
   expected reading was "only the caller's own department, 1 row", with a second account in another
   department as a control proving the result is not always 1.
2. Change the startup-alert verification from "assert the method's return value" to "capture the log line
   and assert the alert was actually printed"; keep the return-value assertion as side evidence; take a
   before and an after reading.

Stop condition: no database environment ⇒ record "not run", never invent a reading.

## 2. Part 1 — real-stack department probe

### 2.1 Environment

| Item | Value |
|---|---|
| Host | Windows 11, Git Bash |
| Docker | 29.10.1 |
| PostgreSQL | `pgvector/pgvector:pg17` @ `sha256:7d0a4146…ccb8`, PostgreSQL 17.11, container `bl07-pg`, host port **46432** |
| Redis | `redis:7-alpine` @ `sha256:7f7d30b7…7fbe`, Redis 7.4.12, container `bl07-redis`, host port **46379** |
| Application | private copy of `yudao-server/target/yudao-server.jar`, 548,949,486 B, built 2026-12-14 13:04, `sha256:1e0241f7…2296`, Temurin 25.0.5.1 via `scripts/jdk25.sh`, port **48194**, profiles `local,keelbase` |
| Checkout | worktree HEAD `47f5eeb96e` |
| Schema | `scripts/bootstrap-gates-datastore.sh` with overridden container names and ports; 212 tables, exit 0 |

The schema was loaded from the repository's own bootstrap script; all four ports were confirmed free before
start, and the containers of neighbouring sessions (`w16b1-*`, `w56-*`, `bl36-*`) were not touched.

Tenant 1 holds 14 live departments. The stock seed gives every `data_scope = 1` role as `type = 1`
(SYSTEM), so probe fixtures were inserted on top:

| User id | username | dept | Role id | role code | scope | type |
|---|---|---|---|---|---|---|
| 6101 | `bl07self` | 101 深圳总公司 | 7101 | `bl07_self` | 5 SELF | 2 CUSTOM |
| 6102 | `bl07peer` | 102 长沙分公司 | 7102 | `bl07_peer_self` | 5 SELF | 2 CUSTOM |
| 6103 | `bl07dept` | 102 长沙分公司 | 7103 | `bl07_dept_only` | 3 DEPT_ONLY | 2 CUSTOM |
| — | — | — | 7104 | `bl07_custom_all` | 1 ALL | 2 CUSTOM |

Each role was granted menu 39 (`system:dept:query`) so the permission-gated `/system/dept/list` answers
200. Role 7104 was inserted on purpose with no user attached: it is the startup-alert target for §3.

### 2.2 Readings

Two complete runs of `probe.mjs` produced identical numbers; the values below are from both.

| Principal | Role scope | `GET /system/dept/list` | `GET /system/dept/list-all-simple` |
|---|---|---|---|
| `admin` | super_admin, ALL | HTTP 200, `code 0`, **14 rows** (every tenant-1 dept, ids 100–117) | HTTP 200, **12 rows** (two disabled depts filtered by `status`) |
| `bl07self` (dept 101) | `bl07_self`, SELF (5) | HTTP 200, `code 0`, **0 rows** | HTTP 200, **0 rows** |
| `bl07peer` (dept 102) | `bl07_peer_self`, SELF (5) | HTTP 200, `code 0`, **0 rows** | HTTP 200, **0 rows** |
| `bl07dept` (dept 102) | `bl07_dept_only`, DEPT_ONLY (3) | HTTP 200, `code 0`, **1 row**: id 102, 长沙分公司, parent 100 | HTTP 200, **1 row**: id 102, 长沙分公司 |

`/system/dept/list` returns a plain list, not a page object, so "total" above is the length of `data`.

### 2.3 Why SELF yields zero

The application log carries the rule's own explanation and the SQL it produced:

```
WARN DeptDataPermissionRule:132 - [getExpression][LoginUser({"id":6101,...,"userType":2,...})
     Table(system_dept/null) DeptDataPermission({"all":false,"deptIds":[],"self":true}) 构建的条件为空]
DEBUG DeptMapper.selectList - ==>  Preparing: SELECT ... FROM system_dept
     WHERE deleted = 0 AND tenant_id = 1 AND null = null
```

For `system_dept`, `DataPermissionConfiguration` registers the department column as `id`. Under SELF the
permission DTO is `self=true` with an empty `deptIds`, and `system_dept` has no user column registered, so
`DeptDataPermissionRule` produces neither expression, logs "构建的条件为空", and returns `null = null`.
For DEPT_ONLY the same column yields `system_dept.id IN (102)`, hence the single row. The administrator
gets no data-permission predicate at all.

**Consequence:** the backlog's expected reading ("SELF account sees exactly its own department, 1 row") is
not what this line does. SELF accounts see **no** department at all — including their own — on both the
permission-gated list and the simple list that feeds selectors. Whether that is intended is a product
decision, not something this task may change (constraint: no business-semantics change).

## 3. Part 2 — the startup alert asserted through its log line

### 3.1 Before

At HEAD (`47f5eeb96e`) the test class had 5 tests, all green. The startup test
(`theStartupAuditLogsTheOffendingRoleAndTheMigrationScript`) already captured logback events — that part
has existed since `65d74c8034` (2026-12-10). The test that covers the alert method itself
(`theAlertCanGoRedForTheOffendingRole`) asserted only the boolean return values and captured nothing:

```
mvn -o -pl yudao-module-system -Dtest=RoleDataScopeAuditTest test
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS
```

So the backlog statement "告警由方法布尔返回断言，未捕获日志" is accurate for the alert method (and for the
update path, which only `verify`s a mock), but not for the startup test, which had already captured logs.
This correction is part of the reading, not a change of scope.

### 3.2 After

`RoleDataScopeAuditTest` now captures logback events through one helper and uses them as the primary
assertion:

- `theAlertLogsAWarningOnlyForTheOffendingRole` (renamed from `theAlertCanGoRedForTheOffendingRole`) keeps
  the four boolean assertions as side evidence, then asserts that exactly **2** WARN events were emitted —
  the two offending calls — each containing `[warnIfEveryRowNonSystem]`, `9/sales`, `data_scope=1(ALL)`
  and the migration-script name. The two non-offending calls emit nothing.
- `theStartupAuditLogsTheOffendingRoleAndTheMigrationScript` now asserts both real lines: the per-role WARN
  carrying the inserted role's `id/code`, and the `[auditOnStartup]` summary carrying `共 1 个非内置角色`;
  both must name the migration script.
- `theStartupAuditStaysSilentWhenOnlyBuiltInRolesDeclareEveryRow` (new) asserts no WARN is printed when the
  only `data_scope = 1` row is a built-in role, so the assertion is not satisfied by any log line.

Reproduction:

```
mvn -o -pl yudao-module-system -Dtest=RoleDataScopeAuditTest test
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS
```

Non-vacuity check: pointing the expected marker at a string the implementation never prints
(`[alert-that-never-prints]`) turns the same test red — `Tests run: 1, Failures: 1` at the log assertion;
the marker was restored afterwards.

### 3.3 Real-stack corroboration

The running application had role 7104 in the database before startup. On `ApplicationReadyEvent` it
printed, at WARN level:

```
[warnIfEveryRowNonSystem][角色(7104/bl07_custom_all) 不是内置角色，却声明 data_scope=1(ALL)；行收束对它关闭；存量迁移见 sql/<dialect>/upgrade/20261210-role-data-scope-existing-rows-migrate.sql]
[auditOnStartup][共 1 个非内置角色声明 data_scope=1(ALL)，行收束对它们关闭；手工迁移见 sql/<dialect>/upgrade/20261210-role-data-scope-existing-rows-migrate.sql]
```

and the audit's mapper query on the wire was the unchanged
`SELECT … FROM system_role WHERE deleted = 0 AND (data_scope = ? AND type <> ?)` with parameters
`1, 1`, returning 1 row. The unit-level log assertion and the real startup log agree.

## 4. Mapper path unchanged

- `git diff --stat` for this work: one file — the test class. No main code, no SQL.
- `RoleDataScopeAudit.findEveryRowNonSystemRoles()` and its `LambdaQueryWrapperX` were not edited; the
  application log above shows the same predicate at runtime.
- Those main files were last touched by `82a27e655f` (2026-10-08), and the running jar (built 2026-12-14)
  contains them unchanged.

## 5. Acceptance

| Criterion | Status | Evidence |
|---|---|---|
| Probe reading recorded: accounts, roles, totals, row contents | MET | §2.2, two identical runs |
| SELF-only account sees exactly its own department (1 row) | **NOT MET** | §2.2: both SELF accounts read 0; §2.3 root cause |
| Cross-department control proves the result is not constantly 1 | MET | 14 / 0 / 0 / 1 across admin / two SELF accounts / DEPT_ONLY; the DEPT_ONLY account reads 1 in dept 102 |
| Log-capture test reproducible and consistent with the implementation | MET | §3.2 six green, red-check recorded, §3.3 real startup lines |
| Before and after readings taken | MET | §3.1 (5 green, no log assertion on the alert method) vs §3.2 (6 green, log asserted) |
| `RoleDataScopeAudit` mapper query path unchanged | MET | §4; diff limited to the test file |

The "no database environment" stop condition was not reached. The second row is recorded as **current
behavior**, not as an open defect: the 2026-12-14 ruling in §7 keeps the zero-row SELF reading and corrects
only the acceptance wording.

## 6. Deviations and limits

1. The expected "SELF ⇒ 1 row" is contradicted by the measurement. The probe was rerun and the SQL was
   read from the application log to rule out a fixture mistake; the permission DTO in the log is exactly
   `{"all":false,"deptIds":[],"self":true}`, and the predicate is `null = null`.
2. The 1-row reading that the backlog expected is what `DEPT_ONLY` (scope 3) produces. It is recorded as a
   control, not as a substitute for the SELF reading.
3. The first application boot used the default heap and reached readiness, but a duplicate boot had been
   started under memory pressure; the duplicate was stopped, and the probe ran on the second boot with a
   bounded heap (`-Xmx2560m`). Both boots printed the same startup alert. Startup took ~243 s on this
   host because of AspectJ weaving, not because of anything under test.
4. The running jar is the main checkout's build from 2026-12-14 13:04, not a fresh build of this worktree;
   the files under test (`RoleDataScopeAudit`, `DeptDataPermissionRule`, `DataPermissionConfiguration`)
   have not changed since 2026-10-08, so the readings apply to HEAD's logic.
5. Tests were run offline (`mvn -o`) under Temurin 25.0.5.1 via `scripts/jdk25.sh`; the machine default
   JDK 17 was not changed.
6. Fixtures, raw logs, probe script and outputs live outside the repository under `D:/Rain6fish/tmp/bl07/`.
   Containers were removed and ports 46432 / 46379 / 48194 were confirmed free afterwards.
7. No push, no merge to `main`; the test change and this file are committed on the session branch only.

## 7. Ruling on the SELF reading (2026-12-14)

**Ruled: record as current behavior, not as a defect.** The zero-row reading for a SELF-role account on
`system_dept` stands as the behavior of this line; no data-permission change is made under BL-07. What
remains is a wording correction, not a code change: the observable 1-row case is `DEPT_ONLY`, so the
backlog acceptance text should say that instead of `SELF`. Department selectors that may be shown to SELF
users should be understood to receive an empty list.

---

# BL-07 —— `system_dept` 真栈探针 + 启动告警日志断言（2026-12-14）

结论：告警这一半**已完成且为绿**；探针这一半在真栈上跑通，但**推翻了任务写明的预期**——只持 SELF 角色的账号
读到的是 **0 个部门**，不是 1 个。1 行的读数属于 `DEPT_ONLY`（范围 3）账号。根因在既有规则里，不在探针里：
`system_dept` 在 SELF 下既拼不出部门条件（`deptIds` 为空），也拼不出用户条件（该表没有配置用户列），
于是落到 `null = null`。未改任何业务代码；仓内唯一的改动是告警测试本文件与这份交接件。

## 1. 任务要求

backlog BL-07，出处 `handoff/weekly-report-1213-final.md` §六「W13 残留」：

1. `system_dept` 真栈探针：只持 SELF 角色的账号调用部门列表，预期「只返回本人所属部门 1 行」，再用另一个
   部门的账号对照，证明不是恒定 1 行。
2. 把启动告警的验证从「断言方法返回值」改成「捕获日志行、断言告警真的输出」；保留返回值断言作旁证；
   取改前、改后两份读数。

停止条件：无库环境 ⇒ 记「未跑」，不得伪造读数。

## 2. 第一部分——真栈部门探针

### 2.1 环境

| 项目 | 取值 |
|---|---|
| 宿主 | Windows 11，Git Bash |
| Docker | 29.10.1 |
| PostgreSQL | `pgvector/pgvector:pg17` @ `sha256:7d0a4146…ccb8`，PostgreSQL 17.11，容器 `bl07-pg`，宿主端口 **46432** |
| Redis | `redis:7-alpine` @ `sha256:7f7d30b7…7fbe`，Redis 7.4.12，容器 `bl07-redis`，宿主端口 **46379** |
| 应用 | `yudao-server/target/yudao-server.jar` 的私有副本，548,949,486 字节，构建于 2026-12-14 13:04，`sha256:1e0241f7…2296`，经 `scripts/jdk25.sh` 用 Temurin 25.0.5.1，端口 **48194**，profile `local,keelbase` |
| 检出 | 工作树 HEAD `47f5eeb96e` |
| schema | `scripts/bootstrap-gates-datastore.sh`（覆盖容器名与端口）灌入，212 张表，exit 0 |

schema 用仓内自带的引导脚本灌入；起栈前四个端口均确认为空闲，邻座会话的容器（`w16b1-*`、`w56-*`、`bl36-*`）
未动。

租户 1 有 14 个未删除部门。仓内种子把所有 `data_scope = 1` 角色都落成 `type = 1`（SYSTEM），故在其上插入
探针夹具：

| 用户 id | 用户名 | 部门 | 角色 id | 角色 code | 范围 | 类型 |
|---|---|---|---|---|---|---|
| 6101 | `bl07self` | 101 深圳总公司 | 7101 | `bl07_self` | 5 SELF | 2 CUSTOM |
| 6102 | `bl07peer` | 102 长沙分公司 | 7102 | `bl07_peer_self` | 5 SELF | 2 CUSTOM |
| 6103 | `bl07dept` | 102 长沙分公司 | 7103 | `bl07_dept_only` | 3 DEPT_ONLY | 2 CUSTOM |
| — | — | — | 7104 | `bl07_custom_all` | 1 ALL | 2 CUSTOM |

每个角色都补授菜单 39（`system:dept:query`），使带权限的 `/system/dept/list` 返回 200。角色 7104 故意不绑定
用户：它是 §3 启动告警的目标。

### 2.2 读数

`probe.mjs` 完整跑了两轮，数字完全一致；下表为两轮共同读数。

| 主体 | 角色范围 | `GET /system/dept/list` | `GET /system/dept/list-all-simple` |
|---|---|---|---|
| `admin` | super_admin，ALL | HTTP 200、`code 0`、**14 行**（租户 1 全部部门，id 100–117） | HTTP 200、**12 行**（两个停用部门被 `status` 滤掉） |
| `bl07self`（部门 101） | `bl07_self`，SELF（5） | HTTP 200、`code 0`、**0 行** | HTTP 200、**0 行** |
| `bl07peer`（部门 102） | `bl07_peer_self`，SELF（5） | HTTP 200、`code 0`、**0 行** | HTTP 200、**0 行** |
| `bl07dept`（部门 102） | `bl07_dept_only`，DEPT_ONLY（3） | HTTP 200、`code 0`、**1 行**：id 102、长沙分公司、parent 100 | HTTP 200、**1 行**：id 102、长沙分公司 |

`/system/dept/list` 返回的是普通列表、不是分页对象，故上表「行数」取 `data` 的长度。

### 2.3 SELF 为何是 0 行

应用日志里既有规则自己的说明，也有它生成的 SQL：

```
WARN DeptDataPermissionRule:132 - [getExpression][LoginUser({"id":6101,...,"userType":2,...})
     Table(system_dept/null) DeptDataPermission({"all":false,"deptIds":[],"self":true}) 构建的条件为空]
DEBUG DeptMapper.selectList - ==>  Preparing: SELECT ... FROM system_dept
     WHERE deleted = 0 AND tenant_id = 1 AND null = null
```

`DataPermissionConfiguration` 为 `system_dept` 注册的部门列是 `id`。SELF 下权限 DTO 为 `self=true`、`deptIds`
为空，而 `system_dept` 没有注册用户列，于是 `DeptDataPermissionRule` 两条表达式都拼不出来，打出「构建的条件
为空」，返回 `null = null`。DEPT_ONLY 用同一列得到 `system_dept.id IN (102)`，故为 1 行；管理员则完全没有
数据权限条件。

**后果：**backlog 写的「SELF 账号只看到本人部门 1 行」并不是本线的行为。SELF 账号在带权限的列表与给下拉框用的
精简列表上都**看不到任何部门**——包括本人部门。这是否符合产品意图是一次产品决定，本任务不得改（约束：不改
业务语义）。

## 3. 第二部分——启动告警改由日志行断言

### 3.1 改前

HEAD（`47f5eeb96e`）上该测试类共 5 例全绿。启动测试
（`theStartupAuditLogsTheOffendingRoleAndTheMigrationScript`）**已经**捕获 logback 事件——这部分自
`65d74c8034`（2026-12-10）就在。直接覆盖告警方法的测试（`theAlertCanGoRedForTheOffendingRole`）只断言布尔
返回值，未捕获任何日志：

```
mvn -o -pl yudao-module-system -Dtest=RoleDataScopeAuditTest test
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS
```

故 backlog 所说「告警由方法布尔返回断言，未捕获日志」对**告警方法**（以及只 `verify` mock 的更新路径）成立，
对**启动测试**不成立——后者早已捕获日志。这条更正本身也是读数的一部分，不是扩大了范围。

### 3.2 改后

`RoleDataScopeAuditTest` 现在通过一个辅助方法捕获 logback 事件，并以日志事件为主断言：

- `theAlertLogsAWarningOnlyForTheOffendingRole`（由 `theAlertCanGoRedForTheOffendingRole` 更名）保留四条
  布尔断言作旁证，再断言恰好打出 **2** 条 WARN——即两次越界调用——每条都含
  `[warnIfEveryRowNonSystem]`、`9/sales`、`data_scope=1(ALL)` 与迁移件名；两次不越界的调用一条都不打。
- `theStartupAuditLogsTheOffendingRoleAndTheMigrationScript` 现在同时断言两条真实日志：带所插入角色
  `id/code` 的逐角色 WARN，以及含「共 1 个非内置角色」的 `[auditOnStartup]` 汇总行；两条都必须点名迁移件。
- `theStartupAuditStaysSilentWhenOnlyBuiltInRolesDeclareEveryRow`（新增）断言：当唯一的 `data_scope = 1`
  行是内置角色时，一条 WARN 也不打，避免断言被任意日志行满足。

复现：

```
mvn -o -pl yudao-module-system -Dtest=RoleDataScopeAuditTest test
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS
```

非空洞性验证：把期望标记临时改成实现永远不会打的字符串（`[alert-that-never-prints]`），同一测试转为红——
`Tests run: 1, Failures: 1`，失败点就在日志断言；随后已还原标记。

### 3.3 真栈旁证

运行中的应用在启动前库里已有角色 7104。`ApplicationReadyEvent` 时它以 WARN 级别打出：

```
[warnIfEveryRowNonSystem][角色(7104/bl07_custom_all) 不是内置角色，却声明 data_scope=1(ALL)；行收束对它关闭；存量迁移见 sql/<dialect>/upgrade/20261210-role-data-scope-existing-rows-migrate.sql]
[auditOnStartup][共 1 个非内置角色声明 data_scope=1(ALL)，行收束对它们关闭；手工迁移见 sql/<dialect>/upgrade/20261210-role-data-scope-existing-rows-migrate.sql]
```

审计的 mapper 查询在链路上仍是未改动的
`SELECT … FROM system_role WHERE deleted = 0 AND (data_scope = ? AND type <> ?)`，参数 `1, 1`，返回 1 行。
单测的日志断言与真栈启动日志一致。

## 4. Mapper 路径未改动

- 本次工作的 `git diff --stat` 只有一个文件——测试类。没有主代码、没有 SQL。
- `RoleDataScopeAudit.findEveryRowNonSystemRoles()` 及其 `LambdaQueryWrapperX` 未编辑；上面的应用日志显示
  运行时仍是同一谓词。
- 这些主文件最后改动于 `82a27e655f`（2026-10-08），运行中的 jar（2026-12-14 构建）内含的仍是原样文件。

## 5. 验收

| 判据 | 状态 | 证据 |
|---|---|---|
| 探针读数在：账号、角色、total、行内容 | 满足 | §2.2，两轮一致 |
| 只持 SELF 的账号恰好只看到本人部门 1 行 | **不满足** | §2.2：两个 SELF 账号都是 0 行；§2.3 根因 |
| 跨部门账号对照，证明不是恒定 1 行 | 满足 | admin / 两个 SELF / DEPT_ONLY 依次为 14 / 0 / 0 / 1；DEPT_ONLY 在部门 102 读到 1 行 |
| 日志捕获测试可复现且与实现一致 | 满足 | §3.2 六例全绿、红测已记录，§3.3 真栈日志 |
| 取到改前、改后两份读数 | 满足 | §3.1（5 绿、告警方法无日志断言）对 §3.2（6 绿、日志已断言） |
| `RoleDataScopeAudit` 的 mapper 查询路径未改动 | 满足 | §4；diff 仅限测试文件 |

「无库环境」停止条件未触发。第二行按**现状**记录，不作为待修缺陷：§7 的 2026-12-14 裁定保留 SELF 的 0 行读数，
只更正验收措辞。

## 6. 偏差与边界

1. 预期「SELF ⇒ 1 行」被实测推翻。探针已复跑，并从应用日志读出 SQL，排除了夹具写错：日志里的权限 DTO 正是
   `{"all":false,"deptIds":[],"self":true}`，谓词是 `null = null`。
2. backlog 期待的 1 行读数，实际是 `DEPT_ONLY`（范围 3）产生的；它作为对照记录，不替代 SELF 的读数。
3. 第一次应用启动用了默认堆并到达就绪，但当时内存紧张下又起了第二个实例；已停掉重复实例，探针跑在第二个
   受限堆（`-Xmx2560m`）实例上。两次启动打出的启动告警相同。本机启动耗时约 243 秒，源于 AspectJ 织入，
   不是被测对象的问题。
4. 运行中的 jar 是主检出 2026-12-14 13:04 的构建，不是本工作树的新构建；被测文件
   （`RoleDataScopeAudit`、`DeptDataPermissionRule`、`DataPermissionConfiguration`）自 2026-10-08 起未变，
   故读数适用于 HEAD 的逻辑。
5. 测试经 `scripts/jdk25.sh` 用 Temurin 25.0.5.1 离线（`mvn -o`）运行；机器默认的 JDK 17 未改。
6. 夹具、原始日志、探针脚本与输出放在仓外 `D:/Rain6fish/tmp/bl07/`。容器已删除，端口
   46432 / 46379 / 48194 事后确认为空闲。
7. 未推送、未合并 `main`；测试改动与本文件只提交在会话分支上。

## 7. 关于 SELF 读数的裁定（2026-12-14）

**裁定：记为现状，不按缺陷处理。**SELF 角色账号在 `system_dept` 上的 0 行读数即为本线的行为；BL-07 下不做
数据权限改动。剩下的是措辞更正、不是代码改动：可观察到的 1 行案例是 `DEPT_ONLY`，backlog 的验收文字应改用它
而不是 `SELF`。可能展示给 SELF 用户的部门下拉框，应按「收到空列表」来理解。
