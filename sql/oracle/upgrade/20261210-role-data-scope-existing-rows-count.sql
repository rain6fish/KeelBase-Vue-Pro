-- 2026-12-10 — W13 residual: count roles that still declare data_scope = 1 (ALL). Read-only.
--
-- Step 1 of 3. Run this and read the result before running the migrate file. Nothing here changes data,
-- and nothing in sql/*/upgrade runs automatically: Flyway has no migrations under its default classpath
-- location, so these files are executed by hand only. This is the Oracle variant. Its three queries are
-- plain SQL and needed no dialect translation, so the file has the same shape as the PostgreSQL and
-- MySQL ones. Companions: 20261210-role-data-scope-existing-rows-migrate.sql and -rollback.sql.
--
-- 2026-12-10 —— W13 余项：统计仍声明 data_scope = 1（全部行）的角色。只读。
--
-- 三步中的第 1 步。先跑这一份并阅读结果，再跑迁移件。本文件不改任何数据；sql/*/upgrade 下的文件也不会
-- 自动执行——Flyway 的默认 classpath 位置没有迁移文件，这些文件只能手工执行。本件是 Oracle 版：三条查询
-- 都是标准 SQL，无需方言改写，故与 PostgreSQL、MySQL 版同形。配套文件为
-- 20261210-role-data-scope-existing-rows-migrate.sql 与 -rollback.sql。

-- 1. Every role that still declares ALL (data_scope = 1), with what an operator needs to decide.
--
-- 1. 所有仍声明全部行（data_scope = 1）的角色，附操作者判断所需字段。
SELECT r.id,
       r.tenant_id,
       r.code,
       r.name,
       r.type,
       CASE r.type WHEN 1 THEN 'SYSTEM' WHEN 2 THEN 'CUSTOM' ELSE 'UNKNOWN' END AS type_name,
       r.status,
       r.deleted
FROM system_role r
WHERE r.data_scope = 1
ORDER BY r.tenant_id, r.id;

-- 2. How many rows the migrate file would change with its default condition: not built-in (type <> 1)
--    and not deleted.
--
-- 2. 迁移件按默认条件会改多少行：非内置（type <> 1）且未删除。
SELECT COUNT(*) AS affected_non_system_live
FROM system_role r
WHERE r.data_scope = 1
  AND r.type <> 1
  AND r.deleted = 0;

-- 3. Breakdown by type and deletion state, so built-in roles that will be left alone are visible too.
--
-- 3. 按类型与删除状态分组，让不会被改动的内置角色同样可见。
SELECT r.type,
       CASE r.type WHEN 1 THEN 'SYSTEM' WHEN 2 THEN 'CUSTOM' ELSE 'UNKNOWN' END AS type_name,
       r.deleted,
       COUNT(*) AS role_count
FROM system_role r
WHERE r.data_scope = 1
GROUP BY r.type, r.deleted
ORDER BY r.type, r.deleted;
