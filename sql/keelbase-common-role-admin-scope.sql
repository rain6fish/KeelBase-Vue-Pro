-- SPDX-License-Identifier: Apache-2.0
--
-- Take the administration surface away from the ordinary role.
--
-- `OI-20270102-1`: the demo-seeded account `alex` carries the **普通角色 / common** role and nothing
-- else, yet it could open `/system/tenant/list`, see all tenants with live create/edit/delete buttons,
-- and held `system:user:*`, `system:role:delete|update`, `infra:codegen:*` and
-- `system:oauth2-client:delete` as well. The ordinary role should not reach any of that; the ruling of
-- 2027-01-02 is "fix it as a defect", not "the demo seed meant it".
--
-- What this file revokes, and nothing beyond it — every item below is named either in the issue
-- reading or in the ruling that followed it (the department / menu / role subtrees came from the
-- second half of that ruling, not from the reading).
--
--   * the **tenant** subtree (`/system/tenant`, its list and its packages) — removing the page binding
--     is what makes the menu disappear, which is the acceptance criterion;
--   * the **user** subtree (`/system/user`);
--   * the **department**, **menu** and **role** subtrees (pages and every button under them), added by
--     the second half of the same ruling;
--   * every `infra:codegen:*` row (the code generator and its actions);
--   * `system:oauth2-client:delete`;
--   * the **OAuth 2.0** pages (clients and tokens), the **log and monitor** pages (login log, operation
--     log, API access and error logs, Redis monitor) and the two **developer** entries (API docs and the
--     form builder) — batch 2 of the same class-by-class ruling. The audit reader is unaffected: it is a
--     separate account (`sql/keelbase-audit-reader-user.sql`), not this role.
--   * the **dictionary** and **job-post** maintenance pages, and the **notice** and **SMS** pages —
--     batch 3. These two are safe to take precisely because the reading paths ordinary callers use carry
--     **no** permission at all: `GET /system/dict-data/simple-list` and `GET /system/post/simple-list`
--     are annotated "no permission needed, the whole front end uses them", and "my notifications" is
--     `/system/notify-message/my-page`, not anything under `system:notice:*`. So dropdowns keep their
--     data and a normal caller keeps their inbox while the maintenance pages go.
--   * the three **monitor** pages (`druid`, `admin-server`, `skywalking`). Their menu rows carry no
--     permission string — they are visible to whoever the parent directory is granted — and each reads
--     its address from `/infra/config/get-value-by-key`, which until now had no gate either. The gate
--     was added in the same change (`ConfigController`), so the menu and the gate move as one thing
--     rather than leaving a page whose data call is refused.
--
-- What this file deliberately leaves alone — read off the three `path IN (...)` groups above, not off an
-- older list, because those groups are the only thing that cannot drift from what the SQL does. In the
-- back office that leaves: the **area** page, the **codegen demo** directory, the **message centre**
-- directory (empty for this role now — both of its children were revoked in batch 3), and the **monitor**
-- directory, whose three pages are now revoked too, so it is empty for this role as well. Business
-- modules are untouched.
--
-- 〔2027-01-02 更正，原文保留〕An earlier version of this paragraph listed configuration, jobs, the form
-- builder, swagger, the API logs, the file manager, data-source configuration and the monitors as "left
-- alone, not named in the ruling". That was true when this file revoked only the tenant and user pages;
-- batches 1–3 then revoked exactly those and the sentence never followed, so it came to say the
-- opposite of what the file does. Left here as a record of the drift rather than quietly deleted.
--
--   * the governance pages (action center, write ledger, conversation trace, boundary) and the AI
--     assistant — those were granted here on purpose and a normal caller is meant to keep them. If a
--     later change takes those away, that is a different defect.
--
-- The upstream seed (`sql/postgresql/ruoyi-vue-pro.sql`) is **not** edited: it carries 655 bindings for
-- this role and changing it would alter every future from-scratch deployment. This file runs after the
-- seed and after the grant files, so a fresh deployment ends in the same place an existing one does.
--
-- Idempotent: it only deletes, and deleting an absent row changes nothing. Re-running it after a
-- re-seed revokes the same rows again.
--
-- 把管理面从普通角色上收回来。
--
-- `OI-20270102-1`：演示种子里的 `alex` 只带**普通角色 / common**，却能打开 `/system/tenant/list`、看到
-- 全部租户且按钮可用，还持着 `system:user:*`、`system:role:delete|update`、`infra:codegen:*`、
-- `system:oauth2-client:delete`。普通角色不该够得着这些；2027-01-02 的裁定是「按缺陷修」，不是
-- 「演示种子有意配宽」。
--
-- 本文件收回的，就是下面这些，不多一项——每一项都在问题读数、或紧随其后的裁定里被点过名
-- （部门 / 菜单 / 角色三个子树来自那次裁定的后半段，不在最初的读数里）。
--
--   * **租户**子树（`/system/tenant`、它的列表与套餐）——去掉页面绑定才能让菜单消失，这正是验收判据；
--   * **用户**子树（`/system/user`）；
--   * **部门**、**菜单**、**角色**三个子树（各自的页面连同其下全部按钮），由同一裁定的后半段加进来；
--   * 全部 `infra:codegen:*`（代码生成器及其动作）；
--   * `system:oauth2-client:delete`；
--   * **OAuth 2.0** 两页（客户端与令牌）、**日志与监控**各页（登录日志、操作日志、API 访问与错误日志、
--     Redis 监控），以及两个**开发者**入口（接口文档与表单构建）——同一「按类分批收」裁定的批次 2。
--     审计读者不受影响：它走独立账号（`sql/keelbase-audit-reader-user.sql`），不是这个角色。
--   * **字典**与**岗位**的维护页，以及**通知公告**与**短信**各页——批次 3。这两类敢收，恰恰因为普通调用方
--     走的那条路**根本没有权限**：`GET /system/dict-data/simple-list` 与 `GET /system/post/simple-list` 的
--     注释原话就是「无需添加权限认证，因为前端全局都需要」，「我的通知」走的是
--     `/system/notify-message/my-page`，与 `system:notice:*` 无关。于是下拉照旧有数据、普通调用方照旧读得到
--     自己的收件箱，走掉的只是维护页。
--   * **监控三页**（`druid`、`admin-server`、`skywalking`）。它们的菜单行**没有权限串**——父目录给了谁，它们
--     就对谁可见；而三页都从 `/infra/config/get-value-by-key` 读地址，那条端点此前也没有闸。闸是随本次改动
--     一起补在 `ConfigController` 里的，于是菜单与闸一起动，而不是留下一页「点了数据被拒」。
--
-- 本文件**故意不动**的——**照着上面那三组 `path IN (...)` 反推**，不照旧清单，因为只有那三组不可能与 SQL
-- 背离。落到管理台上就是：**地区管理**页、**代码生成案例**目录、**消息中心**目录（对这个角色已空——它的两个
-- 子项在批次 3 被收走），以及**监控中心**目录——它下面三页现在也收了，对这个角色同样已空。业务模块一概未动。
--
-- 〔2027-01-02 更正，原文保留〕这段早先写的是「配置、定时任务、表单构建、Swagger、API 日志、文件管理、
-- 数据源配置与监控——裁定没有点名，故仍绑着」。本文件只收租户与用户两页时，那句话是对的；批次 1–3 恰恰把
-- 它们收了，而这句话没跟着改，于是它说的与文件做的正好相反。留在这里当作那次漂移的记录，没有静默删除。
--
--   * 治理各页（行动中心、写入台账、决策轨迹、边界）与 AI 助手——这些是本部署**有意**给普通角色的，
--     拿走它们才是另一个缺陷。
--
-- 上游种子（`sql/postgresql/ruoyi-vue-pro.sql`）**不改**：它给这个角色带 655 条绑定，改它会影响此后
-- 每一次全新部署。本文件在种子与各授予文件之后执行，于是全新部署与既有库落到同一处。
--
-- 幂等：只删除，删不存在的行什么也不改；重灌种子后再跑，收回的是同一批行。

-- The pages and their buttons, found by the path the page hangs on rather than by hard-coded ids: the
-- ids in a given database depend on which seed laid them, and a re-seed can move them.
-- 页面连同按钮，按页面挂的 path 定位而不是写死 id：同一份 SQL 在不同库上 id 可能不同，重灌种子还会挪。
--
-- Two groups, one per top-level branch: the system-administration pages under `/system`, and the
-- infrastructure pages under `/infra` that this deployment hands to nobody outside the administrator —
-- configuration, data-source configuration, the file manager and scheduled jobs. Each was ruled on
-- separately; the file is the single place they are all expressed so a re-seed revokes them again.
-- 两组，各挂一个顶层分支：`/system` 下的系统管理页，以及 `/infra` 下本部署不打算交给管理员的那些页
-- ——配置、数据源配置、文件管理、定时任务。每一组各有自己的裁定；本文件是它们唯一的落点，重灌种子后仍会收回。
WITH RECURSIVE roots AS (
    SELECT id FROM system_menu
    WHERE deleted = 0
      AND ((parent_id = 1 AND path IN ('tenant', 'user', 'dept', 'menu', 'role', 'oauth2', 'log', 'dict', 'post'))
        OR (parent_id = 2 AND path IN ('config', 'data-source-config', 'file', 'job', 'log', 'build', 'swagger'))
        OR (parent_id = 773 AND path IN ('redis', 'druid', 'admin-server', 'skywalking'))
        OR (parent_id = 772 AND path IN ('notice', 'sms')))
), subtree AS (
    SELECT id FROM roots
    UNION ALL
    SELECT child.id FROM system_menu child JOIN subtree parent ON child.parent_id = parent.id
    WHERE child.deleted = 0
)
DELETE FROM system_role_menu rm
USING subtree
WHERE rm.role_id = 2
  AND rm.menu_id = subtree.id
  AND rm.deleted = 0;

-- The remaining items are page-less buttons or a single action, so the permission string is the stable
-- key. The role page's buttons are covered by the subtree above, so they are not repeated here.
-- 其余是按钮或单个动作，没有自己的页面，故以权限串为稳定键。角色页的按钮已由上面的子树覆盖，不在此重复。
DELETE FROM system_role_menu rm
USING system_menu m
WHERE rm.role_id = 2
  AND rm.menu_id = m.id
  AND rm.deleted = 0
  AND m.deleted = 0
  AND (
        m.permission LIKE 'infra:codegen:%'
     OR m.permission = 'system:oauth2-client:delete'
  );

-- Business administration, module by module (`OI-20270102-1`, class-by-class ruling; the classification
-- of all 186 business strings lives in `handoff/d09-biz-classify-20270102.md`). These are revoked **by
-- exact permission string**, not by prefix, because the same module also carries self-service and
-- operator permissions that an ordinary caller keeps — `bpm:task:query` is literally the "my todo" page,
-- one string serving both a self-service page and a menu whose page does not exist in this build.
-- A prefix match would take the todo list away with the modelling tools.
--
-- Batch A: `bpm` modelling and configuration, 34 strings. The self-service ones — `bpm:task:query`,
-- `bpm:task:update`, `bpm:process-instance:create`, `bpm:process-instance:cancel`,
-- `bpm:process-instance:query`, `bpm:process-instance-cc:query`, `bpm:oa-leave:create|query` — are
-- deliberately absent from this list and must stay granted.
--
-- 业务管理面，按模块一批一批收（`OI-20270102-1`，按类裁定的延续；186 个业务串的逐条判定见
-- `handoff/d09-biz-classify-20270102.md`）。这些是**按权限串精确收回**、不是按前缀，因为同一个模块里还挂着
-- 普通调用方要用的自助与经办权限——`bpm:task:query` 就是「我的待办」那一页，一个串同时服务一个自助页和一个
-- 在本构建里页面不存在的菜单。按前缀收会把待办列表连同建模工具一起拿走。
--
-- 批次 A：`bpm` 的建模与配置，34 条。自助那几条——`bpm:task:query`、`bpm:task:update`、
-- `bpm:process-instance:create`、`bpm:process-instance:cancel`、`bpm:process-instance:query`、
-- `bpm:process-instance-cc:query`、`bpm:oa-leave:create|query`——**故意不在此列**，必须保持授权。
DELETE FROM system_role_menu rm
USING system_menu m
WHERE rm.role_id = 2
  AND rm.menu_id = m.id
  AND rm.deleted = 0
  AND m.deleted = 0
  AND m.permission IN (
        'bpm:category:create', 'bpm:category:delete', 'bpm:category:query', 'bpm:category:update',
        'bpm:form:create', 'bpm:form:delete', 'bpm:form:export', 'bpm:form:query', 'bpm:form:update',
        'bpm:model:clean', 'bpm:model:create', 'bpm:model:delete', 'bpm:model:deploy',
        'bpm:model:query', 'bpm:model:update',
        'bpm:process-definition:query',
        'bpm:process-expression:create', 'bpm:process-expression:delete',
        'bpm:process-expression:query', 'bpm:process-expression:update',
        'bpm:process-instance:cancel-by-admin', 'bpm:process-instance:manager-query',
        'bpm:process-listener:create', 'bpm:process-listener:delete',
        'bpm:process-listener:query', 'bpm:process-listener:update',
        'bpm:task-assign-rule:create', 'bpm:task-assign-rule:query', 'bpm:task-assign-rule:update',
        'bpm:task:manager-query',
        'bpm:user-group:create', 'bpm:user-group:delete', 'bpm:user-group:query', 'bpm:user-group:update',
        -- batch B: promotion — the banner editor.
        -- 批次 B：promotion——Banner 编辑。
        'promotion:banner:create', 'promotion:banner:delete', 'promotion:banner:update',
        -- batch C: fms — the finance indicator configuration page.
        -- 批次 C：fms——财务指标配置页。
        'fms:config:finance-indicator:create', 'fms:config:finance-indicator:delete',
        'fms:config:finance-indicator:query', 'fms:config:finance-indicator:update',
        -- batch D: wms — the warehouse master page.
        -- 批次 D：wms——仓库主数据页。
        'wms:warehouse:create', 'wms:warehouse:delete', 'wms:warehouse:query', 'wms:warehouse:update',
        -- batch E: pay — application, merchant and channel parsing.
        -- 批次 E：pay——应用、商户与渠道解析。
        'pay:app:create', 'pay:app:delete', 'pay:app:query', 'pay:app:update', 'pay:channel:parsing',
        'pay:merchant:create', 'pay:merchant:delete', 'pay:merchant:export', 'pay:merchant:query',
        'pay:merchant:update',
        -- batch F: product — the four catalogue maintenance pages (brand, category, property, spu).
        -- 批次 F：product——四个商品目录维护页（品牌、分类、属性、SPU）。
        'product:brand:create', 'product:brand:delete', 'product:brand:query', 'product:brand:update',
        'product:category:create', 'product:category:delete', 'product:category:query', 'product:category:update',
        'product:property:create', 'product:property:delete', 'product:property:query', 'product:property:update',
        'product:spu:create', 'product:spu:delete', 'product:spu:query', 'product:spu:update',
        -- batch G: hrm — the configuration surfaces only (attendance groups and holidays, employee
        -- settings, insurance schemes, assessment and result templates, recruitment channels/posts/
        -- settings, salary change templates/settings/groups/options/tax rules).
        --
        -- **No `hrm:portal:*` and no `hrm:attendance:clock:*` here**: the portal strings are the
        -- employee self-service pages (my file, my social insurance, my performance, leave requests),
        -- and the clock strings belong to the administrator's attendance-record page but were classed
        -- as operator work, not management. Taking either would be the "one string too far" this list
        -- exists to avoid.
        --
        -- 批次 G：hrm——**仅配置面**（考勤组与节假日、员工设置、社保方案、考核与结果模板、招聘渠道/职位/设置、
        -- 调薪模板与设置、薪资组、薪资项、计税规则）。
        --
        -- **这里没有 `hrm:portal:*`，也没有 `hrm:attendance:clock:*`**：portal 那几个是员工自助页（我的档案、
        -- 我的社保、我的绩效、请假申请），clock 那几个挂在管理端打卡记录页、但被判为经办而非管理。收任何一个
        -- 都属于这份清单专门要避免的「多收一个串」。
        'hrm:attendance:group:create', 'hrm:attendance:group:delete', 'hrm:attendance:group:query',
        'hrm:attendance:group:update',
        'hrm:attendance:holiday:create', 'hrm:attendance:holiday:delete', 'hrm:attendance:holiday:query',
        'hrm:attendance:holiday:update',
        'hrm:employee:config:query', 'hrm:employee:config:update',
        'hrm:insurance:scheme:create', 'hrm:insurance:scheme:delete', 'hrm:insurance:scheme:query',
        'hrm:insurance:scheme:update',
        'hrm:performance:assessment-template:create', 'hrm:performance:assessment-template:delete',
        'hrm:performance:assessment-template:query', 'hrm:performance:assessment-template:update',
        'hrm:performance:result-template:create', 'hrm:performance:result-template:delete',
        'hrm:performance:result-template:query', 'hrm:performance:result-template:update',
        'hrm:recruit:channel:create', 'hrm:recruit:channel:delete', 'hrm:recruit:channel:query',
        'hrm:recruit:channel:update', 'hrm:recruit:config:query', 'hrm:recruit:config:update',
        'hrm:recruit:post:create', 'hrm:recruit:post:query', 'hrm:recruit:post:update',
        'hrm:salary:change-template:create', 'hrm:salary:change-template:delete',
        'hrm:salary:change-template:query', 'hrm:salary:change-template:update',
        'hrm:salary:config:query', 'hrm:salary:config:update',
        'hrm:salary:group:create', 'hrm:salary:group:delete', 'hrm:salary:group:query',
        'hrm:salary:group:update',
        'hrm:salary:option:create', 'hrm:salary:option:delete', 'hrm:salary:option:query',
        'hrm:salary:option:update',
        'hrm:salary:tax-rule:create', 'hrm:salary:tax-rule:delete', 'hrm:salary:tax-rule:query',
        'hrm:salary:tax-rule:update',
        -- batch H: the hrm strings a stricter reading puts on the management side — employee records,
        -- home dashboards, insurance, performance plans/archives and the salary month records.
        --
        -- Two notes the reader will want. `hrm:employee:query|update` are attached to **two** pages, not
        -- one: 员工档案 and 组织管理, so revoking them takes the organisation page with the employee
        -- profile. Neither is a self-service page — the portal's own reads are `hrm:portal:*`, which stay.
        -- And what stays out of this batch is the operator half: `hrm:attendance:clock|leave|statistics`
        -- and `hrm:recruit:candidate|interview`. Batch G already took the *configuration* halves
        -- (`hrm:attendance:group|holiday`, `hrm:recruit:channel|post|config`); those are a different
        -- family from the operator ones and the two were never the same strings.
        --
        -- 批次 H：更严口径下算管理面的那些 hrm 串——员工档案、首页看板、社保、绩效计划与档案、薪资月度记录。
        --
        -- 两点读者会想知道的：`hrm:employee:query|update` 挂在**两页**上而不只一页——员工档案与组织管理，
        -- 故收它们会把组织管理页一起收掉。两者都不是自助页——自助侧读的是 `hrm:portal:*`，那些保留。
        -- 本批**不动**的是经办那一半：`hrm:attendance:clock|leave|statistics` 与
        -- `hrm:recruit:candidate|interview`。批次 G 收的是它们的**配置**半边
        -- （`hrm:attendance:group|holiday`、`hrm:recruit:channel|post|config`）——那是另一个子族，
        -- 两组从来就不是同一批串。
        'hrm:employee:create', 'hrm:employee:delete', 'hrm:employee:export', 'hrm:employee:import',
        'hrm:employee:query', 'hrm:employee:update',
        'hrm:home:hr-query', 'hrm:home:team-query',
        'hrm:insurance:employee-info:query', 'hrm:insurance:employee-info:update',
        'hrm:insurance:month-record:create', 'hrm:insurance:month-record:delete',
        'hrm:insurance:month-record:query', 'hrm:insurance:month-record:update',
        'hrm:performance:archive:delete', 'hrm:performance:archive:query',
        'hrm:performance:plan:create', 'hrm:performance:plan:delete', 'hrm:performance:plan:query',
        'hrm:performance:plan:update',
        'hrm:salary:change-record:delete',
        'hrm:salary:employee-info:import', 'hrm:salary:employee-info:query', 'hrm:salary:employee-info:update',
        'hrm:salary:month-record:compute', 'hrm:salary:month-record:create',
        'hrm:salary:month-record:delete', 'hrm:salary:month-record:query', 'hrm:salary:month-record:update',
        'hrm:salary:slip:create', 'hrm:salary:slip:delete', 'hrm:salary:slip:query', 'hrm:salary:slip:update'
  );

-- The `cms` subtree. This module **does not exist in this repository** (`ls yudao-module-*` has no
-- `yudao-module-cms`), so its 211 menu rows are dead weight laid by the upstream seed. The menus
-- themselves are already switched off — `deploy/demo-ecs/module-scope.sql` disables every branch whose
-- top-level path is not on its keep list, and `/cms` is not — so nothing here touches `status`: doing it
-- again would duplicate a mechanism that already runs and is already idempotent.
--
-- What is **not** covered by that mechanism is the grant: switching a menu off does not remove the
-- ordinary role's bindings to it. 188 bindings (29 pages + 159 buttons) stayed behind, which is why the
-- role kept "159 abilities" that lead nowhere. They are revoked here, and the two predicates are both
-- needed: the buttons carry a `cms:*` permission string, the pages carry only a `cms/**` component.
--
-- `cms` 子树。这个模块**在本仓不存在**（`ls yudao-module-*` 里没有 `yudao-module-cms`），那 211 行菜单
-- 是上游种子落下的死重量。菜单本身**早已被关掉**——`deploy/demo-ecs/module-scope.sql` 会把「顶级路径不在
-- 保留清单里」的整支递归停用，`/cms` 不在其中——所以这里不碰 `status`：再关一次，只是在重复一个已经在跑、
-- 而且本身幂等的机制。
--
-- 那套机制**没有**覆盖的是授予：停用菜单不会拿走普通角色指向它的绑定。188 条绑定（29 个页面 + 159 个按钮）
-- 就这么留着，于是这个角色名义上还有「159 项能力」，实则哪儿也去不了。它们在这里被收回，两个谓词缺一不可：
-- 按钮带的是 `cms:*` 权限串，页面只带一个 `cms/**` 的组件。
DELETE FROM system_role_menu rm
USING system_menu m
WHERE rm.role_id = 2
  AND rm.menu_id = m.id
  AND rm.deleted = 0
  AND m.deleted = 0
  AND (m.permission LIKE 'cms:%' OR m.component LIKE 'cms%');
