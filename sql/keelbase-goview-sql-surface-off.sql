-- SPDX-License-Identifier: Apache-2.0
--
-- Retire the arbitrary-SQL data endpoint's menu row.
--
-- `/report/go-view/data/get-by-sql` took a SQL string from the request body and handed it straight to
-- `JdbcTemplate.queryForRowSet`. The endpoint is gone from the code; its button (menu 345,
-- permission `report:go-view-data:get-by-sql`) is gone from the init scripts. This file retires it on
-- databases that were built before that. `/get-by-http` (menu 346) is unrelated and stays.
--
-- Status only, matched by id, and idempotent: a second run matches zero rows. No row is deleted, so any
-- role that was granted the permission keeps the string; it now answers nothing because the endpoint no
-- longer exists. `system_tenant_package.menu_ids` is left untouched for the same reason — a stale id
-- there resolves to a disabled menu and grants no page.
--
-- 下线任意 SQL 数据端点的菜单行。
--
-- `/report/go-view/data/get-by-sql` 把请求体里的 SQL 原样交给 `JdbcTemplate.queryForRowSet`。代码侧该端点
-- 已删除，初始脚本里它的按钮（menu 345，权限 `report:go-view-data:get-by-sql`）也已删除。本文件把此前
-- 已建好的库一并关掉。`/get-by-http`（menu 346）与之无关，保留。
--
-- 只改状态、按 id 匹配、幂等（第二次跑命中 0 行），不删任何行：曾授予该权限的角色保留字符串，但端点
-- 已不存在，它不再放开任何东西。`system_tenant_package.menu_ids` 同样不动——其中的陈旧 id 只会解析到
-- 一条停用的菜单，不授予任何页面。

UPDATE system_menu SET status = 1, updater = 'keelbase', update_time = now()
WHERE id = 345 AND deleted = 0 AND status <> 1;
