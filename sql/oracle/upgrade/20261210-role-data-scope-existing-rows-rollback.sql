-- 2026-12-10 — W13 residual: roll back the existing-row data_scope migration. Manual.
--
-- Step 3 of 3. Restores the value recorded by 20261210-role-data-scope-existing-rows-migrate.sql. Only
-- rows whose current value is still 5 are restored, so a value changed by hand after the migration is not
-- overwritten. Requires the snapshot table created by the migrate file. This is the Oracle variant: the
-- update is a MERGE.
--
-- 2026-12-10 —— W13 余项：回滚存量行的 data_scope 迁移。手工执行。
--
-- 三步中的第 3 步。恢复 20261210-role-data-scope-existing-rows-migrate.sql 记录的值。只恢复当前仍为 5 的行，
-- 迁移之后被人手工改过的值不会被覆盖。依赖迁移件建好的快照表。本件是 Oracle 版：更新用 MERGE。

MERGE INTO system_role r
USING system_role_data_scope_bak_20261210 b
ON (b.id = r.id)
WHEN MATCHED THEN
    UPDATE SET r.data_scope = b.data_scope, r.update_time = CURRENT_TIMESTAMP
    WHERE r.data_scope = 5;

COMMIT;

-- Read-back: every snapshot row still present, with its value before the migration and now.
--
-- 回读：快照中仍存在的每一行，以及迁移前与当前的取值。
SELECT b.id,
       b.tenant_id,
       b.code,
       b.data_scope AS restored_scope,
       r.data_scope AS current_scope
FROM system_role_data_scope_bak_20261210 b
JOIN system_role r ON r.id = b.id
ORDER BY b.tenant_id, b.id;

-- The snapshot is left in place for audit. Drop it explicitly once it is no longer needed:
--
-- 快照留作审计用途。确认不再需要后再显式删除：
-- DROP TABLE system_role_data_scope_bak_20261210;
