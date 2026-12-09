-- 2026-12-09 — DM8 upgrade: new business roles default to their own rows (data_scope = 5), not every row (1).
-- 2026-12-09 —— DM8 升级件：新业务角色默认只看本人（data_scope = 5），不再是全部行（1）。
--
-- Column default only: existing rows keep the value they already store, so no administrator's effective
-- scope changes. This closes the gap the W13 role-service change left open for every insert that bypasses
-- RoleServiceImpl.createRole. SELF is 5 in DataScopeEnum. The type and NOT NULL constraint are left as
-- they are; re-applying the same default and comment changes nothing, so the file is safe to re-run.
--
-- 只改列默认：既有行保留已存的取值，任何管理员的有效范围都不变。这补上 W13 改角色服务后仍存在的缺口——
-- 任何绕过 RoleServiceImpl.createRole 的插入。枚举里 SELF 为 5。列类型与 NOT NULL 约束保持原样；重复设置
-- 同一默认值与注释不产生任何变化，可安全重跑。

ALTER TABLE system_role MODIFY data_scope smallint DEFAULT 5;

COMMENT ON COLUMN system_role.data_scope IS '数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限 5：仅本人数据权限）';
