# PostgreSQL pool fix — pin the replica to Hikari — 2026-12-15

## What changed

- `scripts/run-server.sh`: added
  `--spring.datasource.dynamic.datasource.slave.type=com.zaxxer.hikari.HikariDataSource`
  beside the existing `master.type` flag, with a two-line EN/ZH comment saying why.
- `deploy/demo-ecs/docker-compose.yml` and `deploy/customer-env/docker-compose.yml`: the same
  `slave.type` flag (and comment) in the app service's command list.
- `keelbase-docs/KEELBASE-DEV.md` / `.zh-CN.md`: the pool-swap paragraph said "the one-line change is
  the `…master.type` parameter"; it now says master **and** the matching `…slave.type`, so the replica
  cannot fall back to Druid. Both language files were updated.
- `deploy/demo-ecs/README.md` / `.zh-CN.md`: the "not cosmetic" note now names the matching
  `slave.type` argument as well.
- New `scripts/run-server-pool.test.mjs`: captures `run-server.sh`'s real argv through a fake `java`
  and asserts both datasources carry the Hikari type; reads both compose files (non-comment lines) and
  asserts the same. CI's `scripts/*.test.mjs` glob picks it up automatically.

## Why this, and not the `dd8052848b` draft

`keelbase-docs/KEELBASE-DEV.md:220-249` records the incident: on PostgreSQL **Druid** answered
`PSQLException: this statement has already been closed` for about half of all logins; **Hikari** does
not reproduce it. The same section records two dead ends: Druid connection-pool properties cannot be
changed from outside the application (command line, external config, editing the yaml and rebuilding),
and the JDBC URL option `prepareThreshold=0` did not help. So the fix is the pool swap, not a property.

The swap landed on 2026-10-09 (`416e537905`) for `...master.type` only. `slave` is configured with the
same PostgreSQL URL but no type, so if anything ever routes to it, it falls back to Druid — the exact
failure the master swap fixed. This change closes that hole. `slave.lazy=true` means it is created on
first use; no `@DS("slave")` route exists today, so the change is preventive but correct.

The `dd8052848b` stash (2026-10-13) tried to tune Druid (`test-on-borrow`,
`pool-prepared-statements`, `validation-query`) in the shared dev/local profiles. That is inert under
the Hikari pools the launch paths use, the active URLs in those profiles are MySQL, and `SELECT 1`
without `FROM DUAL` is invalid on Oracle. It stays rejected; its patch and review are in
`handoff/dd8052848b-postgres-config.patch` and `handoff/dd8052848b-config-review-2026-12-15.md`.

## Verification

- `bash -n scripts/run-server.sh` — OK.
- `docker compose config` for both compose files (dummy `PG_PASSWORD` / `AUDIT_KEY` / `REDIS_PASSWORD`)
  — parses, and the rendered command carries both `master.type` and `slave.type`.
- `node --test scripts/run-server-pool.test.mjs scripts/run-server-address.test.mjs` — 5/5 pass.
- Full script suite (the CI glob minus the two UI-dependent tests): **533 tests, 523 pass, 0 fail,
  10 skipped** (44.5 s).
- Falsification: removing the `slave.type` line from a copy of the demo compose makes the new
  compose assertion red, as expected.
- **Not verified**: a full application start against PostgreSQL. No PG/Redis stack was started in this
  session, so the runtime pool choice is asserted from the launch command line, not read back from
  Druid's stat servlet. If a stack is available, the definitive check remains
  `GET /druid/datasource.json` (or startup logs) showing Hikari for both datasources.

## Status

Uncommitted, not pushed. Files changed: the three launch paths, the two KEELBASE-DEV docs, the
demo-ecs README pair, and the new test.

---

# PostgreSQL 连接池修复 —— 把从库也钉到 Hikari —— 2026-12-15

## 改了什么

- `scripts/run-server.sh`：在现有 `master.type` 旁新增
  `--spring.datasource.dynamic.datasource.slave.type=com.zaxxer.hikari.HikariDataSource`，
  并加两行英/中注释说明原因。
- `deploy/demo-ecs/docker-compose.yml` 与 `deploy/customer-env/docker-compose.yml`：在应用服务的
  命令列表里加同一条 `slave.type`（含注释）。
- `keelbase-docs/KEELBASE-DEV.md` / `.zh-CN.md`：换池那段原写「改动就是 `…master.type` 那一条」，
  现改为 master **与配套的 `…slave.type`**，免得从库落回 Druid；两个语言文件同步。
- `deploy/demo-ecs/README.md` / `.zh-CN.md`：「不是可有可无」那条现在也点名配套的 `slave.type`。
- 新增 `scripts/run-server-pool.test.mjs`：用假 `java` 捕获 `run-server.sh` 的真实 argv，断言两个
  数据源都带 Hikari 类型；再读两份 compose 的非注释行做同样断言。CI 的 `scripts/*.test.mjs` glob
  会自动跑到它。

## 为什么是这个修法，而不是 `dd8052848b` 草稿

`keelbase-docs/KEELBASE-DEV.md:220-249` 记录了事故：PostgreSQL 上 **Druid** 约有半数登录报
`PSQLException: this statement has already been closed`；**Hikari** 不复现。同一节还记了两条死路：
Druid 连接池属性无法从应用外部改变（命令行、外部配置、改 yaml 再重建都不行），JDBC URL 的
`prepareThreshold=0` 也试过、无效。所以修法是换池，不是调属性。

换池在 2026-10-09（`416e537905`）只落到了 `...master.type`。`slave` 配了同一个 PostgreSQL URL 却没有
类型，一旦有代码路由到它，就会落回 Druid —— 正是主库换池修掉的那个故障。本次补上这个缺口。
`slave.lazy=true` 表示首次使用时才创建；当前没有 `@DS("slave")` 路由，故这是预防性但正确的修复。

`dd8052848b` 那笔 stash（2026-10-13）是在共享 dev/local profile 里调 Druid
（`test-on-borrow`、`pool-prepared-statements`、`validation-query`）。在启动路径实际使用的 Hikari 池下
这些设置不生效；那两个 profile 的活动 URL 是 MySQL；且不带 `FROM DUAL` 的 `SELECT 1` 在 Oracle 上非法。
它维持不采用；补丁与审查见 `handoff/dd8052848b-postgres-config.patch` 和
`handoff/dd8052848b-config-review-2026-12-15.md`。

## 验证

- `bash -n scripts/run-server.sh` —— 通过。
- 两份 compose 的 `docker compose config`（带 dummy `PG_PASSWORD` / `AUDIT_KEY` / `REDIS_PASSWORD`）
  —— 解析通过，渲染出的命令同时带 `master.type` 与 `slave.type`。
- `node --test scripts/run-server-pool.test.mjs scripts/run-server-address.test.mjs` —— 5/5 通过。
- 完整脚本测试集（CI glob 去掉两条 UI 依赖用例）：**533 条，523 通过、0 失败、10 跳过**（44.5 秒）。
- 反证：从 demo compose 的副本里删掉 `slave.type` 行，新测试的 compose 断言会变红，符合预期。
- **未验证**：未启动完整的 PostgreSQL 应用栈。本会话没有起 PG/Redis，故运行时池类型是从启动命令行
  断言的，没有从 Druid stat servlet 读回。若有栈可用，最终确认仍是
  `GET /druid/datasource.json`（或启动日志）显示两个数据源都是 Hikari。

## 状态

未提交、未推送。改动文件：三条启动路径、两份 KEELBASE-DEV 文档、demo-ecs 的两份 README、以及新增测试。
