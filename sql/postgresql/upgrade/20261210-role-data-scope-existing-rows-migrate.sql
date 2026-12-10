-- 2026-12-10 — W13 residual: move existing ALL roles (data_scope = 1) to SELF (5). Manual, not automatic.
-- 2026-12-10 —— W13 余项：把存量声明全部行（data_scope = 1）的角色改为仅本人（5）。手工执行，不自动运行。
--
-- Step 2 of 3. The column default was changed separately (20261209-role-data-scope-default.sql); this file
-- changes rows that already exist, which the default change deliberately leaves untouched. The same
-- statements apply to openGauss, Kingbase and HighGo.
-- 三步中的第 2 步。列默认值已由另一份文件修改（20261209-role-data-scope-default.sql）；本文件改的是既有行，
-- 列默认值的改动刻意不改写它们。同样的语句适用于 openGauss、Kingbase、HighGo。
--
-- Default condition: non-built-in roles (type <> 1) that are not deleted and still declare ALL. Built-in
-- roles (SYSTEM: the seeded administrator, tenant administrator, module administrators) are meant to range
-- over every row and are never touched. To migrate only specific roles, replace the WHERE in the INSERT
-- below with, for example:
--     WHERE r.id IN (163, 164) AND r.data_scope = 1
-- and keep the rest unchanged. The UPDATE reads the snapshot, so the condition is written only once.
-- 默认条件：非内置（type <> 1）、未删除、且仍声明全部行的角色。内置角色（SYSTEM：种子管理员、租户管理员、模块
-- 管理员）本就该覆盖全部行，永远不动。若只迁移指定角色，把下面 INSERT 的 WHERE 改成例如
--     WHERE r.id IN (163, 164) AND r.data_scope = 1
-- 其余不动即可。UPDATE 依据快照执行，故条件只写一处。
--
-- Rollback: 20261210-role-data-scope-existing-rows-rollback.sql. Re-running this file is a no-op for rows it
-- already migrated. The role cache may keep a stale data_scope until the application restarts.
-- 回滚：20261210-role-data-scope-existing-rows-rollback.sql。重复执行时，已迁移的行不会再变。角色缓存可能
-- 保留旧的 data_scope，直到应用重启。

-- The snapshot is what makes the rollback exact: it records the pre-migration value of every row this file
-- may change. Keep it until the change has been accepted.
-- 快照让回滚精确：它记录本文件可能改动的每一行的迁移前取值。在变更被接受之前请保留该表。
CREATE TABLE IF NOT EXISTS system_role_data_scope_bak_20261210 (
    id            int8         NOT NULL,
    tenant_id     int8         NOT NULL,
    code          varchar(100) NOT NULL,
    type          int2         NOT NULL,
    data_scope    int2         NOT NULL,
    backed_up_at  timestamp    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_system_role_data_scope_bak_20261210 PRIMARY KEY (id)
);

COMMENT ON TABLE system_role_data_scope_bak_20261210 IS 'W13 存量 data_scope 迁移备份（20261210）';
COMMENT ON COLUMN system_role_data_scope_bak_20261210.data_scope IS '迁移前的数据范围';

BEGIN;

-- ON CONFLICT DO NOTHING keeps a second run from failing or overwriting the original snapshot.
-- ON CONFLICT DO NOTHING 让第二次执行不报错，也不覆盖最初的快照。
INSERT INTO system_role_data_scope_bak_20261210 (id, tenant_id, code, type, data_scope)
SELECT r.id, r.tenant_id, r.code, r.type, r.data_scope
FROM system_role r
WHERE r.data_scope = 1
  AND r.type <> 1
  AND r.deleted = 0
ON CONFLICT (id) DO NOTHING;

UPDATE system_role r
SET data_scope = 5,
    update_time = CURRENT_TIMESTAMP
FROM system_role_data_scope_bak_20261210 b
WHERE b.id = r.id
  AND r.data_scope = 1;

COMMIT;

-- Read-back: every snapshot row with its value before and after this run.
-- 回读：快照中的每一行，以及本次执行前后的取值。
SELECT b.id,
       b.tenant_id,
       b.code,
       b.data_scope AS before_scope,
       r.data_scope AS after_scope
FROM system_role_data_scope_bak_20261210 b
JOIN system_role r ON r.id = b.id
ORDER BY b.tenant_id, b.id;
