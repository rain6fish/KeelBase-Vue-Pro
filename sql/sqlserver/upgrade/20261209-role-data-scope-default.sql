-- 2026-12-09 — SQL Server upgrade: new business roles default to their own rows (data_scope = 5), not every row (1).
-- 2026-12-09 —— SQL Server 升级件：新业务角色默认只看本人（data_scope = 5），不再是全部行（1）。
--
-- Column default only: existing rows keep the value they already store, so no administrator's effective
-- scope changes. This closes the gap the W13 role-service change left open for every insert that bypasses
-- RoleServiceImpl.createRole. SELF is 5 in DataScopeEnum. The install script's inline default is
-- system-named, so any existing default constraint on the column is dropped by name before the stable
-- constraint is added; re-running drops and re-adds it and the description is updated in place, so the file
-- is safe to re-run.
--
-- 只改列默认：既有行保留已存的取值，任何管理员的有效范围都不变。这补上 W13 改角色服务后仍存在的缺口——
-- 任何绕过 RoleServiceImpl.createRole 的插入。枚举里 SELF 为 5。安装脚本的内联默认约束由系统命名，故先按
-- 实际名字删除该列上的既有默认约束，再加固定名约束；重跑会删掉再建，描述则原地更新，可安全重跑。

DECLARE @drop_default nvarchar(max) = N'';

SELECT @drop_default = @drop_default
       + N'ALTER TABLE dbo.system_role DROP CONSTRAINT ' + QUOTENAME(dc.name) + N';'
FROM sys.default_constraints AS dc
INNER JOIN sys.columns AS c
        ON c.object_id = dc.parent_object_id
       AND c.column_id = dc.parent_column_id
WHERE dc.parent_object_id = OBJECT_ID(N'dbo.system_role')
  AND c.name = N'data_scope';

IF @drop_default <> N''
BEGIN
    EXEC sp_executesql @drop_default;
END;
GO

ALTER TABLE dbo.system_role
    ADD CONSTRAINT DF_system_role_data_scope DEFAULT 5 FOR data_scope;
GO

IF EXISTS (
    SELECT 1
    FROM sys.extended_properties AS ep
    WHERE ep.class = 1
      AND ep.major_id = OBJECT_ID(N'dbo.system_role')
      AND ep.minor_id = COLUMNPROPERTY(OBJECT_ID(N'dbo.system_role'), N'data_scope', 'ColumnId')
      AND ep.name = N'MS_Description'
)
BEGIN
    EXEC sp_updateextendedproperty
        N'MS_Description', N'数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限 5：仅本人数据权限）',
        N'SCHEMA', N'dbo',
        N'TABLE', N'system_role',
        N'COLUMN', N'data_scope';
END
ELSE
BEGIN
    EXEC sp_addextendedproperty
        N'MS_Description', N'数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限 5：仅本人数据权限）',
        N'SCHEMA', N'dbo',
        N'TABLE', N'system_role',
        N'COLUMN', N'data_scope';
END;
GO
