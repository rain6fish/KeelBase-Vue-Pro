# system_operate_log.success — additive fix landed (2026-12-31)

Plan: `handoff/oplog-success-col-20261231.md` (sections 5, 9). No DDL change, no default change,
no trigger, no backfill.

Changed files and lines:

1. `yudao-framework/.../logger/dto/OperateLogCreateReqDTO.java:57-64` — added nullable
   `private Boolean success;`. Null means "not stated"; the column default applies.
2. `yudao-module-system/.../logger/OperateLogDO.java:60-67` — same field. No `@TableField` override,
   so MyBatis-Plus' default `NOT_NULL` insert strategy omits it when null.
3. `yudao-server/.../keelbase/YudaoAiOperateLogInterceptor.java:137` — `log.setSuccess(!refused);`
   off the same `refused` boolean that feeds `extra.outcome`. Class javadoc (`:45-65`) and the
   `actionOf` comment (`:190-191`) rewritten to match: failure is now recorded in the column too.
4. `yudao-server/src/test/.../YudaoAiOperateLogInterceptorTest.java:283` — `assertFalse(row.getSuccess())`
   in `aBusinessRefusalAnsweredOverHttp200IsRecordedAsRefused`; `:147` — `assertTrue(row.getSuccess())`
   on the accepted chat path.
5. Twenty-two module test DDLs (`yudao-module-*/**/src/test/resources/sql/create_tables.sql`) — each
   `system_operate_log` block gained one column line after `action`:
   `` `success` bit(1) NOT NULL DEFAULT '1', `` (MySQL-mode files) or
   `"success" bool NOT NULL DEFAULT TRUE,` (PostgreSQL-mode files).
   This is not production DDL; it is required because `OperateLogDO` now selects/inserts `success`
   and those H2 fixtures did not define it. Without it, every `BaseDbUnitTest` in those modules that
   touches the operate log fails on an unknown column.

Proof (raw output):

* Red — `log.setSuccess(!refused)` commented out, assertions in place:
  `Tests run: 13, Failures: 0, Errors: 2` —
  `YudaoAiOperateLogInterceptorTest.aBusinessRefusalAnsweredOverHttp200IsRecordedAsRefused:283
  NullPointer Cannot invoke "java.lang.Boolean.booleanValue()" ... getSuccess() is null`, and the same
  at `chatWritesOneLinePerRequest:147`.
* Green — line restored: `Tests run: 13, Failures: 0, Errors: 0, Skipped: 0` for
  `YudaoAiOperateLogInterceptorTest`, plus `Tests run: 2, Failures: 0, Errors: 0` for
  `Ai1AgentAuditTest` and `BUILD SUCCESS`.

Fixture check: `Ai1AgentAuditTest` (ai1), `BpmCommentServiceImplAuditTest` + `BpmConfigAuditTest` (bpm),
`FmsAccountUserServiceImplAuditTest` + `FmsFinanceAuditLogTest` (fms) re-run against the patched DDLs.

Not done: the real-stack replay (plan item 10). `keelbase-yudao-pg` is stopped and the guard blocks
`docker start` during 05:00–19:00, so the newest row's `success=false` could not be read today.

Writers other than the interceptor still leave `success` null and therefore insert with the column
default `1` — `LogRecordServiceImpl` and `OperateLogServiceImpl` were not modified.

---

# system_operate_log.success —— 落地记录（2026-12-31）

README：按 `handoff/oplog-success-col-20261231.md` 第 5、9 节执行。不改 DDL、不改默认值、不加触发器、
不回填。

改动文件与行号：

1. `OperateLogCreateReqDTO.java:57-64`：加可空的 `private Boolean success;`。null 表示「没说」，落库取列默认值。
2. `OperateLogDO.java:60-67`：同一字段。不加 `@TableField` 覆盖，MyBatis-Plus 默认 `NOT_NULL` 插入策略在 null 时略过该列。
3. `YudaoAiOperateLogInterceptor.java:137`：`log.setSuccess(!refused);`，与 `extra.outcome` 同一个布尔。
   类 javadoc（`:45-65`）与 `actionOf` 的注释（`:190-191`）同步改写：失败现在也记进列里。
4. `YudaoAiOperateLogInterceptorTest.java:283`：证伪用例加 `assertFalse(row.getSuccess())`；
   `:147` 成功路径加 `assertTrue(row.getSuccess())`。
5. 二十二个模块测试建表脚本：每个 `system_operate_log` 块在 `action` 后加一行成功列
   （MySQL 风格 `` `success` bit(1) NOT NULL DEFAULT '1', ``，PostgreSQL 风格 `"success" bool NOT NULL DEFAULT TRUE,`）。
   这不是生产 DDL，而是 DO 现在会读写 `success`、而这些 H2 fixture 没定义该列 —— 不补，相关模块里
   碰到操作日志的 `BaseDbUnitTest` 全部因未知列而红。

证据（原始输出）：

* 红：摘掉 `setSuccess`、保留断言 ⇒ `Tests run: 13, Failures: 0, Errors: 2`，
  `aBusinessRefusalAnsweredOverHttp200IsRecordedAsRefused:283` 与 `chatWritesOneLinePerRequest:147`
  均 `NullPointer ... getSuccess() is null`。
* 绿：恢复该行 ⇒ `YudaoAiOperateLogInterceptorTest` 13/13 全绿，`Ai1AgentAuditTest` 2/2，
  `BUILD SUCCESS`。

fixture 抽验：ai1 的 `Ai1AgentAuditTest`、bpm 的 `BpmCommentServiceImplAuditTest` 与 `BpmConfigAuditTest`、
fms 的 `FmsAccountUserServiceImplAuditTest` 与 `FmsFinanceAuditLogTest`，在补列后复跑。

未做：真栈重放（方案第 10 条）。`keelbase-yudao-pg` 已停，守卫 05:00–19:00 禁 `docker start`，
今天读不到最新行的 `success=false`。

除拦截器外的写者（`LogRecordServiceImpl`、`OperateLogServiceImpl`）未改，仍留 null ⇒ 仍取默认 1。
