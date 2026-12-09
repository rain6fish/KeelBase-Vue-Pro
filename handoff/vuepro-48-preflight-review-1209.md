# KeelBase-Vue-Pro — pre-push review of the six runtime commits (2026-12-09) / 推送前审阅：六笔运行时提交（2026-12-09）

**Verdict: GO after the two gate fixes, which are applied in the working tree (2026-12-09, per the
user's instruction). The six named diffs are sound and no runtime change was needed. At the opening tip
two local gates were red; both are now green.**

**结论：两处门禁已按用户指示修好（2026-12-09），可以整批推送。六笔指定改动本身站得住，未改运行时；
原 tip 的两处本地红灯现已转绿。**

---

# Part I · English

## 1. Baseline as measured

| Item | Reading |
| --- | --- |
| `git rev-parse HEAD` | `510a81b0317d530bbf9214724fc0148654050c09` |
| `git rev-list --count origin/main..HEAD` | **55** |
| `git rev-list --count gitee/main..HEAD` | **55** |
| Behind (`HEAD..origin/main`) | **0** |
| Working tree at review start | clean (`git status --short` empty); two script fixes were applied afterwards (§5) and remain uncommitted |

The brief's snapshot was `b02448e7ac` at 48 ahead. Seven more commits landed between the brief and this
review; they are listed in §3. The push set is therefore **55**, not 48. Nothing was pushed, no tag was
created, `main` was not moved, and no source file was changed. Evidence ceiling is E3.

## 2. The six named commits

| Commit | Subject | Merge | Verdict |
| --- | --- | --- | --- |
| `539d9a0be5` | `feat(mcp): stop publishing ungoverned tools while MCP is on` | `d19eec5727` | **Approve the code**; its test fixtures reddened `check-ungoverned-tool-beans` (fixed in §5) |
| `15912f0f4e` | `fix(system): default the role scope column to SELF` | `6e70640670` | **Approve**; residual upgrade coverage for non-primary dialects |
| `ba7c787566` | `fix(mcp): tighten the A-1/A-2 merge preconditions` | `b02448e7ac` | **Approve**; the tightening is real; the gate red grew from 2 to 4 (fixed in §5) |

### 2.1 `539d9a0be5` — Route A: an MCP-enabled host publishes no tool

- `AiAutoConfiguration.toolCallbacks` now carries
  `@ConditionalOnProperty(name="spring.ai.mcp.server.enabled", havingValue="false", matchIfMissing=false)`
  (`yudao-module-ai/.../AiAutoConfiguration.java:496`). An unset key means Spring AI's default-on, so the
  bean is absent exactly when the server is on; the deployment's own `enabled=false` keeps the eight
  `ps_*` callbacks (`application.yaml:185-189`).
- `YudaoMcpGovernanceDeclarationGuard` now refuses only when the context publishes a tool-bearing bean
  (`YudaoMcpGovernanceDeclarationGuard.java:102,127`). It counts the four shapes Spring AI aggregates:
  single `ToolCallback`, `List<ToolCallback>`, single `ToolCallbackProvider`, `List<ToolCallbackProvider>`.
- Tests cover every shape and every enabled/absent/disabled combination
  (`YudaoMcpGovernanceDeclarationGuardTest.java`), plus the tool surface itself
  (`YudaoMcpToolSurfaceTest.java`: zero tools when on, eight when off).
- Commit message is accurate. Runtime effect is a deliberate, documented reduction of the ungoverned
  surface.
- **Finding:** the four fixture `@Bean` methods at `YudaoMcpGovernanceDeclarationGuardTest.java:128-159`
  were scanned by `scripts/check-ungoverned-tool-beans.mjs` because its `ROOTS`
  (`scripts/check-ungoverned-tool-beans.mjs:99`) included `yudao-server/src` in full, tests included. The
  gate therefore reported four offenders. They are test fixtures, not shipped beans; the product code is
  clean (`--whole-build` passes). The gate was red nonetheless (fixed in §5).

### 2.2 `15912f0f4e` — `system_role.data_scope` defaults to SELF (5)

- Nine dialect install scripts change the default from `1` to `5` (dm, highgo, kingbase, mysql,
  oceanbase, opengauss, oracle, postgresql, sqlserver). `sql/db2` has no schema, so nine is the complete
  install set.
- Upgrade files exist for MySQL/OceanBase (`sql/mysql/upgrade/20261209-role-data-scope-default.sql`) and
  PostgreSQL (`sql/postgresql/upgrade/20261209-role-data-scope-default.sql`). The repository maintains
  upgrade directories only for these two families; the other dialects are install-only by existing
  convention. The MySQL file states that OceanBase uses the same statement.
- The change is a column default only. Verified in the tree:
  - all 65 seed `system_role` inserts across `sql/` write `data_scope` explicitly, so seeded roles are
    unaffected;
  - `RoleServiceImpl.createRole` sets `ALL` for `RoleTypeEnum.SYSTEM` and `SELF` otherwise
    (`RoleServiceImpl.java:75-76`);
  - tenant creation goes through that SYSTEM path (`TenantServiceImpl.java:131-136`);
  - no mapper XML inserts roles, and no other production path inserts a `RoleDO` without a scope.
- New regression test inserts a role with `dataScope=null` and reads `SELF` back
  (`RoleServiceImplTest.java:86-99`). MyBatis-Plus omits null fields, so the column default applies.
  Measured: 24/24 tests pass.
- Commit message is accurate; "MySQL/OceanBase and PostgreSQL" is slightly loose because there are two
  files (the MySQL one is shared with OceanBase), but the file itself says so.
- **Residual:** an existing Oracle/SQL Server/DM/Kingbase/HighGo/OpenGauss deployment gets the new
  default only by reinstall or by hand-applying the equivalent DDL noted in the upgrade file's comment.

### 2.3 `ba7c787566` — tightening the A-1/A-2 preconditions

- The guard now queries types with `allowEagerInit=false`
  (`YudaoMcpGovernanceDeclarationGuard.java:135`), so a late singleton-instantiation check cannot force a
  `FactoryBean` into production just to answer a type question. This is the correct semantic for a
  `SmartInitializingSingleton`.
- The static check adds `ToolCallbackProvider` to its declared-return-type set
  (`scripts/check-ungoverned-tool-beans.mjs:102`) and to `readsTypes`. The javadoc states the conservative
  client-provider count and the `ToolCallbackResolver` trade-off.
- This is a real tightening, not a cosmetic one. It also widens the four fixture hits: two were already
  `ToolCallback` fixtures; the provider shapes add two more. The commit's evidence does not mention that
  the gate it edits was red at the opening tip (fixed in §5). That is an evidence omission, not an
  inaccurate claim.
- No runtime behavior change beyond detection.

### 2.4 Merge commits

Each merge carries its feature branch unchanged for the files it owns. The apparent large diffs between a
merge result and its feature tip are branch-baseline differences: the feature branches were cut before
other merges, so the merge result contains main-side files the branch never had. No hidden merge edits
were found.

## 3. Commits in the same push set, outside the named six

Seven commits landed after the brief's base (`b02448e7ac..HEAD`):

| Commit | Subject | Note |
| --- | --- | --- |
| `751cf79d01` | `fix(mcp): require the super administrator role at the MCP gate` | Runtime. The gate now asks `PermissionCommonApi.hasAnyRoles(userId, SUPER_ADMIN)` under the request/fallback tenant; any failure is a refusal. Existing MCP clients signed in as non-super-admin console users now get 401, and a client that does not send the tenant header is checked under tenant 1. Evidence: `handoff/mcp-role-gate-2026-12-09.md` (35 tests, real-HTTP re-probe). |
| `ea8d96f740` | `feat(scripts): probe the five P3 boundaries on a real stack` | Read-only probe; auto-discovered by `run-all-scenarios.sh` as a new gate. The full 50-gate suite was not re-run here. |
| `84b74c7128` | `test(mcp): re-probe the role gate over real HTTP` | Test evidence for the role gate. |
| `69c31c45f8` | `docs(handoff): record the full post-merge regression` | Its own baseline is `22ebcdde` (39 ahead), not this tip. It is not evidence for the 55-commit tree. |
| `80df1cab60`, `c34263e1a9`, `510a81b031` | merges | Carry the three branches above. |

## 4. Gate readings at the opening tip (before the fixes)

All commands were run at `510a81b031` on Windows 11 / Git Bash, Node v24.22.2, JDK 25, working tree clean.

| # | Gate / command | Reading | Exit |
| --- | --- | --- | --- |
| 1 | `node scripts/check-path-refs.mjs` | 1239 references over 345 files, 3 declared elsewhere; every cited path resolves | 0 |
| 2 | `node scripts/check-sql-aliases.mjs` | OK; no camelCase alias on a Map-returning query in the deployed scope; 35 aliases outside that scope not checked | 0 |
| 3 | `node scripts/check-commit-order.mjs --base origin/main` | 0 violations, 0 warnings, 54 commits judged, 1 skipped (no body prose) | 0 |
| 4 | `node --test scripts/*.test.mjs` | **483 tests, 481 pass, 2 fail** | **1** |
| 5 | `node --check scripts/check-ungoverned-tool-beans.mjs` | syntax clean | 0 |
| 6 | `node --check scripts/run-p3-boundary-scenarios.mjs` | syntax clean | 0 |
| 7 | `node scripts/check-ungoverned-tool-beans.mjs` | **0 ok / 4 failed** (all test fixtures) | **1** |
| 8 | `node scripts/check-ungoverned-tool-beans.mjs --whole-build` | 1 tool bean over 7103 main-source files; the upstream sample is allowed; 1 ok / 0 failed | 0 |
| 9 | `node scripts/check-governance-registry.mjs` | 78 execution paths declared; 78 ok / 0 failed | 0 |
| 10 | `node scripts/check-governance-coverage.mjs --require-full` | 239 services, 51 seam, 5 tool-only, 0 gap, 183 exempt; ledger matches sources | 0 |
| 11 | `node scripts/check-seed-list.mjs` | 25 load, 2 separate, 10 skip; every SQL file classified and reconciled | 0 |
| 12 | `mvn -o -B -pl yudao-server,yudao-module-system -am -Dtest=YudaoMcpToolSurfaceTest,YudaoMcpGovernanceDeclarationGuardTest,RoleServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` | **BUILD SUCCESS** in 4:45; `RoleServiceImplTest` 24/24, `YudaoMcpGovernanceDeclarationGuardTest` 7/7, `YudaoMcpToolSurfaceTest` 2/2; yudao-server total 9/9 | 0 |

A first Java attempt on JDK 17 failed before any test ran (`class file version 69.0` vs `61.0`); the
project targets Java 25, and every reading above is from the rerun under `D:\Develop\jdk-25`.

## 5. The two red gates: root cause and the fix applied

1. **`node --test scripts/*.test.mjs` — 2 failures.**
   `scripts/gates.test.mjs` failed with
   `scripts/check-ci-jobs.mjs is a check script that is neither in GATES nor declared in NOT_GATES_ON_DISK`.
   The script was added by `83264cfd74` (merged at `5455ef64fc`), after the last full-regression baseline
   `22ebcdde` where this suite read 472/472 green. It is a read-only `gh` reading, not a gate.
   **Fix applied:** `scripts/check-ci-jobs.mjs` is declared in `NOT_GATES_ON_DISK` in `scripts/gates.mjs`
   with a reason — it enumerates one run's jobs through `gh` and needs a run id, so it judges that run,
   not this tree; CI already holds the run and does not call it.
2. **`node scripts/check-ungoverned-tool-beans.mjs` — 4 offenders.**
   All four were test fixtures at `YudaoMcpGovernanceDeclarationGuardTest.java:128-159`. The default scan
   walked all of `yudao-server/src`, tests included; `--whole-build` already reads main sources only and
   was green. **Fix applied:** the default scan now reads production sources only —
   `ROOTS = ['yudao-server/src/main', 'yudao-module-ai1-springai/src/main']` — and `excludedPaths` records
   `src/test`. Test beans do not ship, so the gate keeps its meaning; the header says so in both languages.

Both fixes touch tooling/tests only. Neither touches the six runtime diffs.

**Post-fix readings at the same HEAD (working tree, uncommitted):**

| Gate | Reading | Exit |
| --- | --- | --- |
| `node --test scripts/*.test.mjs` | **483 tests, 483 pass, 0 fail** | 0 |
| `node scripts/check-ungoverned-tool-beans.mjs` | no offender: 272 files over 2 roots; **1 ok / 0 failed** | 0 |
| `node scripts/check-ungoverned-tool-beans.mjs --whole-build` | 1 allowed upstream sample; **1 ok / 0 failed** | 0 |
| `check-path-refs`, `check-sql-aliases`, `check-commit-order --base origin/main`, `check-governance-registry`, `check-governance-coverage --require-full`, `check-seed-list` | all green | 0 each |

## 6. Residual risks

- The two red local gates above are fixed in the working tree; they must be committed with the branch, or
  the first CI run goes red. CI runs both (`script-tests` job runs the glob; `governance-boundary` job
  runs the boundary gate).
- None of the 55 commits has ever run CI. Local readings are the only evidence; ceiling E3.
- Behavior changes to state plainly: an MCP-enabled host publishes zero tools; a chat role naming any
  `ps_*` tool resolves none while MCP is on (documented in `AiAutoConfiguration`); the MCP gate now
  requires a super administrator and the tenant header (or tenant 1 fallback); raw-SQL role inserts now
  default to SELF.
- Existing deployments on Oracle/SQL Server/DM/Kingbase/HighGo/OpenGauss do not receive the new column
  default without reinstall or manual DDL.
- The full scenario suite (now 50 gates, including the new P3 probe) was not re-run in this session; it
  needs a live stack. The earlier full-regression record covers `22ebcdde`, not this tip.

## 7. Recommendation

**Push all 55 now that the two gate reds are fixed.** The fixes are tooling/test-only and are in the
working tree (uncommitted at the time of this note); commit them with the branch before pushing.

- The six runtime diffs are sound: no runtime defect, no data-loss risk and no security regression was
  found. The SQL change is default-only; Route A reduces the ungoverned surface; the guard tightening is
  semantically correct.
- The two reds that would have made the first CI run red are gone: `node --test` reads 483/483 and the
  boundary gate is green in both modes.
- Do not push the 55 commits without the two fixes: on their own they still carry the red gates.

This is a review recommendation, not a push authorization.

## 8. Boundaries

The review itself was read-only plus this one file. On the user's explicit instruction ("先修门禁"), two
tooling/test fixes were applied afterwards: `scripts/gates.mjs` (declare `check-ci-jobs.mjs` as a
reading) and `scripts/check-ungoverned-tool-beans.mjs` (scan `src/main` only). No runtime source was
changed, nothing was pushed, no tag was created, and `main` was not moved. Java tests were run only for
the three affected classes. Evidence ceiling E3.

---

# Part II · 中文

## 1. 实测基线

| 项 | 读数 |
| --- | --- |
| `git rev-parse HEAD` | `510a81b0317d530bbf9214724fc0148654050c09` |
| 领先 `origin/main` | **55 笔** |
| 领先 `gitee/main` | **55 笔** |
| 落后 | **0 笔** |
| 工作树 | 审阅开始时干净（`git status --short` 为空）；两处脚本修复在审阅后应用（§5），仍未提交 |

任务快照是 `b02448e7ac`、领先 48 笔。快照与本次审阅之间又落了 7 笔（见 §3），故实际待推集合是
**55 笔**，不是 48 笔。本次未推送、未建 tag、未移动 `main`、未改任何源码。证据上限 E3。

## 2. 六笔指定提交

| 提交 | 标题 | 合并 | 判定 |
| --- | --- | --- | --- |
| `539d9a0be5` | `feat(mcp): 开 MCP 时不再发布未受治理的工具` | `d19eec5727` | **代码通过**；其测试夹具曾把 `check-ungoverned-tool-beans` 打红（§5 已修） |
| `15912f0f4e` | `fix(system): 角色数据范围列默认改为仅本人` | `6e70640670` | **通过**；非主方言的升级件覆盖是残余项 |
| `ba7c787566` | `fix(mcp): 收紧 A-1/A-2 的合并前置` | `b02448e7ac` | **通过**；收紧是真的；门禁红灯由 2 处增到 4 处（§5 已修） |

### 2.1 `539d9a0be5` —— 路线 A：开 MCP 的宿主发布零个工具

- `AiAutoConfiguration.toolCallbacks` 现在带
  `@ConditionalOnProperty(name="spring.ai.mcp.server.enabled", havingValue="false", matchIfMissing=false)`
  （`yudao-module-ai/.../AiAutoConfiguration.java:496`）。键缺失等于 Spring AI 默认开启，故服务端开着时
  该 bean 不存在；本部署自己的 `enabled=false` 仍保留八个 `ps_*` 回调（`application.yaml:185-189`）。
- `YudaoMcpGovernanceDeclarationGuard` 只在上下文确实发布工具型 bean 时拒绝启动
  （`YudaoMcpGovernanceDeclarationGuard.java:102,127`）。它覆盖 Spring AI 聚合的四种形状：单个
  `ToolCallback`、`List<ToolCallback>`、单个 `ToolCallbackProvider`、`List<ToolCallbackProvider>`。
- 测试覆盖四种形状与「开启 / 键缺失 / 显式关闭」的全部组合
  （`YudaoMcpGovernanceDeclarationGuardTest.java`），并单独覆盖工具面
  （`YudaoMcpToolSurfaceTest.java`：开启时零工具，关闭时八个）。
- 提交信息准确。运行时效果是有意、且写明的：缩小未受治理的工具面。
- **发现：** `YudaoMcpGovernanceDeclarationGuardTest.java:128-159` 的四个夹具 `@Bean` 当时会被
  `scripts/check-ungoverned-tool-beans.mjs` 扫到，因为其 `ROOTS`
  （`scripts/check-ungoverned-tool-beans.mjs:99`）当时整份包含 `yudao-server/src`，测试目录也在内。门禁因此
  报四个违规。它们是测试夹具、不随包发布，生产代码干净（`--whole-build` 通过）；但门禁当时确实红了（§5 已修）。

### 2.2 `15912f0f4e` —— `system_role.data_scope` 默认 SELF（5）

- 九份方言安装脚本把默认由 `1` 改为 `5`（dm、highgo、kingbase、mysql、oceanbase、opengauss、
  oracle、postgresql、sqlserver）。`sql/db2` 没有建表脚本，故九份就是完整安装集。
- 升级件只给 MySQL/OceanBase（`sql/mysql/upgrade/20261209-role-data-scope-default.sql`）与 PostgreSQL
  （`sql/postgresql/upgrade/20261209-role-data-scope-default.sql`）。本仓只为这两族维护 upgrade 目录，
  其余方言按既有惯例只提供安装脚本；MySQL 升级件里写明 OceanBase 用同一条语句。
- 改动只动列默认。已在树上核实：
  - `sql/` 下 65 条 `system_role` 种子插入全部显式写 `data_scope`，种子角色不受影响；
  - `RoleServiceImpl.createRole` 对 `RoleTypeEnum.SYSTEM` 写 `ALL`，其余写 `SELF`
    （`RoleServiceImpl.java:75-76`）；
  - 租户创建走该 SYSTEM 路径（`TenantServiceImpl.java:131-136`）；
  - 没有 mapper XML 插入角色，也没有别的生产路径在未设 scope 的情况下插入 `RoleDO`。
- 新增回归测试：`dataScope=null` 插入后读回应为 `SELF`（`RoleServiceImplTest.java:86-99`）。
  MyBatis-Plus 省略空字段，列默认因此生效。实测 24/24 通过。
- 提交信息准确；「MySQL/OceanBase 与 PostgreSQL 各一份」略松，因为物理上是两份文件（MySQL 那份由
  OceanBase 共用），但文件自身已写明。
- **残余：** 既有的 Oracle / SQL Server / DM / Kingbase / HighGo / OpenGauss 部署，只有重装或照升级件
  注释手写等价 DDL，才会拿到新默认。

### 2.3 `ba7c787566` —— 收紧 A-1/A-2 前置

- 守卫查类型时改为 `allowEagerInit=false`
  （`YudaoMcpGovernanceDeclarationGuard.java:135`），于是在单例装配末尾不会为了让类型问题有答案而迫使
  `FactoryBean` 产出实例。对 `SmartInitializingSingleton` 而言这是正确语义。
- 静态检查把 `ToolCallbackProvider` 加进声明返回类型集合
  （`scripts/check-ungoverned-tool-beans.mjs:102`）与 `readsTypes`。javadoc 写明对客户端 provider 的保守
  计数口径，以及 `ToolCallbackResolver` 的连带取舍。
- 这是实打实的收紧，不是文字修饰。它同时把夹具命中由 2 处扩到 4 处：原有两处是 `ToolCallback` 夹具，
  provider 形状再加两处。该提交的证据没有提到「它改的这道门禁在开门 tip 上是红的」（§5 已修）——这是证据遗漏，不是
  虚假陈述。
- 除检测范围外，没有运行时行为变化。

### 2.4 合并提交

每笔合并对其所属文件都原样带入了特性分支。合并结果与特性 tip 之间的大额差异来自分支基线不同：特性
分支切出早于其它合并，合并结果因此含有分支从未有过的 main 侧文件。未发现隐藏的合并改动。

## 3. 同一推送集合中、但不在指定六笔内的提交

快照基线 `b02448e7ac..HEAD` 之间共有 7 笔：

| 提交 | 标题 | 说明 |
| --- | --- | --- |
| `751cf79d01` | `fix(mcp): MCP 闸改为要求超管角色` | 运行时。闸在请求租户（无则回落）下问 `PermissionCommonApi.hasAnyRoles(userId, SUPER_ADMIN)`，任何失败都判拒。既有 MCP 客户端若以非超管的控制台用户登录，现在会得到 401；不送租户头的客户端会按租户 1 检查。证据见 `handoff/mcp-role-gate-2026-12-09.md`（35 项测试、真实 HTTP 复测）。 |
| `ea8d96f740` | `feat(scripts): 真栈探针覆盖 P3 五类边界` | 只读探针；会被 `run-all-scenarios.sh` 自动发现为一道新门。本次未重跑整套 50 道场景门。 |
| `84b74c7128` | `test(mcp): 真实 HTTP 复测角色闸` | 角色闸的测试证据。 |
| `69c31c45f8` | `docs(handoff): 记录合并后完整回归` | 该文档自述基线是 `22ebcdde`（领先 39 笔），不是本 tip；不能当作 55 笔树的证据。 |
| `80df1cab60`、`c34263e1a9`、`510a81b031` | 合并 | 分别带入上述三支。 |

## 4. 开门 tip 的门禁读数（修复前）

全部命令在 `510a81b031` 上执行：Windows 11 / Git Bash，Node v24.22.2，JDK 25，工作树干净。

| # | 门禁 / 命令 | 读数 | 退出码 |
| --- | --- | --- | --- |
| 1 | `node scripts/check-path-refs.mjs` | 1239 条引用、345 个文件、3 条声明在他处；所有被引路径均可解析 | 0 |
| 2 | `node scripts/check-sql-aliases.mjs` | 通过；部署范围内无 Map 查询的 camelCase 别名；范围外 35 条未查 | 0 |
| 3 | `node scripts/check-commit-order.mjs --base origin/main` | 0 违规、0 警告、判 54 笔、跳 1 笔（无正文散文） | 0 |
| 4 | `node --test scripts/*.test.mjs` | **483 项，481 通过，2 失败** | **1** |
| 5 | `node --check scripts/check-ungoverned-tool-beans.mjs` | 语法通过 | 0 |
| 6 | `node --check scripts/run-p3-boundary-scenarios.mjs` | 语法通过 | 0 |
| 7 | `node scripts/check-ungoverned-tool-beans.mjs` | **0 通过 / 4 失败**（全为测试夹具） | **1** |
| 8 | `node scripts/check-ungoverned-tool-beans.mjs --whole-build` | 7103 个主源码文件中 1 个工具 bean；放行上游示例；1 通过 / 0 失败 | 0 |
| 9 | `node scripts/check-governance-registry.mjs` | 声明 78 条执行路径；78 通过 / 0 失败 | 0 |
| 10 | `node scripts/check-governance-coverage.mjs --require-full` | 239 个 service、seam 51、tool-only 5、gap 0、exempt 183；账本与源码一致 | 0 |
| 11 | `node scripts/check-seed-list.mjs` | 25 load、2 separate、10 skip；每份 SQL 已归类且对齐 | 0 |
| 12 | `mvn -o -B -pl yudao-server,yudao-module-system -am -Dtest=YudaoMcpToolSurfaceTest,YudaoMcpGovernanceDeclarationGuardTest,RoleServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` | **BUILD SUCCESS**，耗时 4:45；`RoleServiceImplTest` 24/24、`YudaoMcpGovernanceDeclarationGuardTest` 7/7、`YudaoMcpToolSurfaceTest` 2/2；yudao-server 合计 9/9 | 0 |

第一次 Java 尝试在 JDK 17 下未跑到任何测试就失败（`class file version 69.0` 对 `61.0`）；项目目标是 Java
25，以上读数全部来自 `D:\Develop\jdk-25` 下的重跑。

## 5. 两处红灯：根因与已应用的修法

1. **`node --test scripts/*.test.mjs` —— 2 项失败。**
   `scripts/gates.test.mjs` 报
   `scripts/check-ci-jobs.mjs is a check script that is neither in GATES nor declared in NOT_GATES_ON_DISK`。
   该脚本由 `83264cfd74` 引入（经 `5455ef64fc` 合并），晚于上一次全量回归基线 `22ebcdde`——那时这套测试
   读数是 472/472 全绿。它是一支只读的 `gh` 读数脚本，不是门禁。
   **已应用的修法：** 在 `scripts/gates.mjs` 的 `NOT_GATES_ON_DISK` 里登记
   `scripts/check-ci-jobs.mjs` 并写明理由——它经 `gh` 枚举某次运行的 job、需要 run id，判的是那次运行
   而不是这棵树；CI 自己就在那次运行里，不会调它。
2. **`node scripts/check-ungoverned-tool-beans.mjs` —— 4 处违规。**
   四处全部是 `YudaoMcpGovernanceDeclarationGuardTest.java:128-159` 的测试夹具。默认扫描原先整份遍历
   `yudao-server/src`，测试目录也在内；`--whole-build` 本就只读主源码，是绿的。
   **已应用的修法：** 默认扫描改为只读生产源码 ——
   `ROOTS = ['yudao-server/src/main', 'yudao-module-ai1-springai/src/main']` —— 并在 `excludedPaths` 里
   记上 `src/test`。测试 bean 不随包发布，门禁本义不变；文件头中英两段都已写明。

两处修法都只动工具/测试，不碰六笔运行时改动。

**修复后在同一 HEAD 上的读数（工作树，未提交）：**

| 门禁 | 读数 | 退出码 |
| --- | --- | --- |
| `node --test scripts/*.test.mjs` | **483 项，483 通过，0 失败** | 0 |
| `node scripts/check-ungoverned-tool-beans.mjs` | 无违规：2 个根、272 个文件；**1 通过 / 0 失败** | 0 |
| `node scripts/check-ungoverned-tool-beans.mjs --whole-build` | 放行 1 处上游示例；**1 通过 / 0 失败** | 0 |
| `check-path-refs`、`check-sql-aliases`、`check-commit-order --base origin/main`、`check-governance-registry`、`check-governance-coverage --require-full`、`check-seed-list` | 全绿 | 各自 0 |

## 6. 残余风险

- 上述两处本地红灯已在工作树中修好；必须连同分支一起提交，否则首轮 CI 仍会红。CI 两道都跑
  （`script-tests` job 跑那条 glob，`governance-boundary` job 跑边界门）。
- 55 笔从未跑过 CI。本地读数是唯一证据，上限 E3。
- 需要明说的行为变化：开 MCP 的宿主发布零个工具；开 MCP 时点名任何 `ps_*` 工具的聊天角色会解析不到
  （`AiAutoConfiguration` 已写明）；MCP 闸改为要求超管，并要求租户头（否则回落租户 1）；裸 SQL 建角色
  现在默认 SELF。
- Oracle / SQL Server / DM / Kingbase / HighGo / OpenGauss 的既有部署，不重装或手写 DDL 就拿不到新列默认。
- 整套场景门（现为 50 道，含新增 P3 探针）本次未重跑，需要活栈。此前那份全量回归记录的基线是
  `22ebcdde`，不是本 tip。

## 7. 建议

**两处门禁红灯既已修好，现在整批推 55 笔。** 两处修复只动工具/测试，且在当前工作树里（写作时未提交）；
推送前连同分支一起提交。

- 六笔运行时改动的本身站得住：没有发现运行时缺陷、数据丢失风险或安全回归。SQL 改动只动默认；路线 A
  缩小了未受治理面；守卫收紧在语义上是对的。
- 会让首轮 CI 变红的两处红灯已经消失：`node --test` 读数为 483/483，边界门两种模式均为绿。
- 不要不带这两处修复就推那 55 笔：只推提交本身，红灯仍在。

这是审阅建议，不等于推送授权。

## 8. 边界

审阅本身只读，外加这一份文件。按用户的明确指示（「先修门禁」），之后应用了两处工具/测试修复：
`scripts/gates.mjs`（把 `check-ci-jobs.mjs` 登记为读数）与 `scripts/check-ungoverned-tool-beans.mjs`
（只扫 `src/main`）。未改运行时源码、未推送、未建 tag、未移动 `main`。Java 只跑了受影响的三类测试。
证据上限 E3。
