# KeelBase-Vue-Pro 5 条并入候选 · 合并准备 · 2026-12-27

> 性质：**rebase + 复跑 + 反向证**，各条只在自己的分支上提交（rebase 即改写这几条未推分支）。
> **未合并、未推送、未打 tag、未起 Docker**；一次只跑一个模块的 Maven。
> 对象：`handoff/branch-eval-vuepro-20-20261226.md` §1 的 5 条。
> 基线：`main` = `781e37d9da`（读数期间 main 未再前移）。
> 载荷说明：本机另有会话在跑 `du -sh`、jest 与门禁，JS 用例耗时是常态的数倍（单个 `host-up` 用例 40–190 s），读数本身不受影响。

## 0. 结论

| 分支 | 旧 tip → 新 tip（rebase 后） | 冲突 | 复跑读数 | 反向证 | 结论 |
|---|---|---|---|---:|---|
| `claude/bl25-identity-1214` | `5195b8b826` → `eecfca8054` | 无 | `YudaoIdentityResolverTest` **4/4**，BUILD SUCCESS | 把租户钉成 `1L` → **1 fail + 2 error** | **可合** |
| `claude/bl07-system-dept-1215` | `821573061b` → `0e3f70cdff` | 1 处（测试文件，取分支合并后的并集） | `RoleDataScopeAuditTest` **6/6**，BUILD SUCCESS | 去掉「非内置」条件 → **2 fail** | **可合（只取测试）** |
| `claude/bl23-build-1214` | `d5f84492ff` → `dd4bcf2384` | 无 | 正/负/`08`/非数字四例见 §1.3（2 笔提交，脚本内联验证） | main 版对同一把锁 **即刻 exit 3**；改回 `$((LOCK_TIMEOUT))` → `value too great for base` 且不再有界等待 | **可合** |
| `claude/awesome-ellis-db9e9e` | `033124d9a7` → `f8ea090e9b` | 1 处（测试假 docker 的 events 段，手工并集） | `host-up.test.mjs` **13 过 / 1 跳 / 0 红**（跳的是需真 docker 的用例）；`bootstrap-datastore.test.mjs` **1/1** | 不再保留 daemon 原话 → daemon 用例**红**（「the daemon probe section is missing」） | **可合（附一条测试弱点，见 §3.2）** |
| `claude/affectionate-almeida-a24847` | `52c5ff2971` → `89058119a3` | 1 处（`stated.paths` 大块，取分支的 `GOVERNANCE_PATHS` 常量后补 main 的改动） | 自测 **20/20**；门禁本体 `0 unregistered / 0 stale / 0 drift / 0 posture`，`--whole-build` **2 ok / 0 failed** | 改一行 `kind` → **DRIFT 红**（rc=1），还原即绿 | **可合** |

汇总：**5 条全部可合**；**3 条有冲突**（bl07、awesome、affectionate，均已按语义并集解开），2 条无冲突（bl25、bl23）。
5 条之间**互不碰同一文件**，无叠放关系，可按风险从低到高任意顺序合。

## 1. 逐条

### 1.1 `claude/bl25-identity-1214`（双租户双用户身份测试）

- rebase：新文件，main 无同名文件，**无冲突**；内容与旧 tip 逐字节一致。
- 复跑：`mvn -o -pl yudao-server test -Dtest=YudaoIdentityResolverTest -Dsurefire.failIfNoSpecifiedTests=false`（JDK 25）→ 4/4，BUILD SUCCESS。
- 反向证：把 `TenantUtils.execute(YudaoCallerTenant.current(), …)` 改成 `…execute(1L, …)` → `aCallerOfAnotherTenantIsNotResolvedUnderTenantOne` 失败 + 2 个错误，随即还原。
- 合并注意：**无**。只是新增测试。

### 1.2 `claude/bl07-system-dept-1215`（data_scope 告警改日志断言 + 双向可证伪）

- rebase：`RoleDataScopeAuditTest` 冲突 1 处。起因是分支内两笔提交顺序（`4b1d86f7` 先、合并侧 `371569cd4e` 后）在 rebase 线性化后互覆；**取该分支合并提交 `821573061b` 的文件内容**（= 两笔的语义并集：日志行断言 + 内置/收窄角色两条反向夹具 + 「只有内置角色时静默」用例），继续 rebase 后与旧 tip 逐字节一致。
- 复跑：`mvn -o -pl yudao-module-system test -Dtest=RoleDataScopeAuditTest` → 6/6，BUILD SUCCESS。
- 反向证：把 `isEveryRowNonSystem` 里的 `&& !SYSTEM` 条件去掉 → **2 fail**（内置角色被报、启动告警计数不对），随即还原。
- 合并注意：**只取测试文件**（`yudao-module-system/.../RoleDataScopeAuditTest.java`）；分支另带 `handoff/bl07-dept-probe-2026-12-14.md`（373 行探针记录），按评估件 §1.5 不进 main，留分支即可。

### 1.3 `claude/bl23-build-1214`（构建锁改等锁 + `10#` 防八进制）

- rebase：`scripts/build-host-ui.sh` 自 12-14 起 main 未动，**无冲突**；与旧 tip 逐字节一致。
- 该条没有单测文件，用临时小检出（`tmp/bl23-ui-test*`，自带一个提交、备齐 removals/overlay 目标路径）把锁段真跑出来：
  - 正：锁被占 25 s，脚本打印 `waiting up to 60s…`，随后 `lock acquired after 12s`；
  - 负：`KEELBASE_BUILD_LOCK_TIMEOUT=4` 且锁始终在 → 恰好 4 s 后 `exit 3`，并点名锁路径；
  - `08`：按十进制读成 8 s（有界），`exit 3`；
  - 非数字 `abc` → `exit 2` 并给出双语提示。
- 反向证：
  - 用 main 版脚本（同一把锁）→ **立刻 `exit 3`**，主分支确无等待；
  - 把 `10#$LOCK_TIMEOUT` 改回 `$((LOCK_TIMEOUT))`、传 `08` → bash 打印 `value too great for base`，有界等待被破坏（不再出现 `waiting up to`）。
- 合并注意：脚本内联验证所用的临时检出已随跑完丢弃；合并后若想复验，照上面的四例即可。

### 1.4 `claude/awesome-ellis-db9e9e`（现场诊断：daemon 原话 / 剥 NUL / 事件归因）

- rebase：`host-up.sh`、三个脚本与文档都自动并入 main 的新结构（main 自 12-12 起加了整树终止 `taskkill /T`、`winpid_of` 等，**保留**）。唯一冲突在 `scripts/host-up.test.mjs` 的假 docker `events` 段：
  - HEAD（main）：子进程写日志 + 心跳 + `FAKE_REAL_DOCKER` + `FAKE_EVENTS_IGNORE_TERM`；
  - 分支：单进程直写 + `events-stopped` 标记 + NUL 填充 + `exec_create` 事件。
  - **并集**：保留 main 的启动脚本/子进程/心跳结构，同时把分支的 NUL 填充、`exec_create` 行、`events-stopped` 标记并入（trap 先写标记，`FAKE_EVENTS_IGNORE_TERM=1` 时仍不退出以走强制终止）。第二笔提交的同一段冲突按「保留已并集」处理。
- 复跑：`node --test scripts/host-up.test.mjs` → **13 过 / 1 跳 / 0 红**（跳的是 `HOST_UP_REAL_DOCKER=1` 的真 docker 用例，与基线一致）；`node --test scripts/bootstrap-datastore.test.mjs` → 1/1。
- 反向证：把 `verify_datastore_owned` 里保留 `docker info` 错误的几行退回 main 版（只 `>/dev/null`）→ daemon 掉线用例**红**，现场缺 `--- docker info (daemon probe failed) ---`，随即还原。
- 合并注意：见 §3.2（归因那一格的测试证伪力偏弱）。

### 1.5 `claude/affectionate-almeida-a24847`（登记表 `kind`/`carrier` 漂移与 `posture` 枚举）

- rebase：`scripts/check-ungoverned-tool-beans.mjs` 冲突 1 处 —— main 内联着 `stated.paths: [ … ]` 大数组，分支把它提成 `GOVERNANCE_PATHS` 常量以便做 `posture` 校验。
  - 取分支的 `paths: GOVERNANCE_PATHS`；再把 main 在这块上的漂移**补回常量**（`ai1-mcp` / `ai1-skill` 各补 `Ai1LlmChatTool.java:73`、`Ai1SessionStreamTool.java:822` 两条 `sources`，以及中英两段注释的新措辞）。
  - `conformance/ai-execution-paths.tsv`（main +19/−5、分支 +9）与测试文件均自动并入。
- 复跑：`node --test scripts/check-ungoverned-tool-beans.test.mjs` → **20/20**；门禁本体：`157 declared / 157 scanned — 0 unregistered, 0 stale, 0 drift, 0 posture`、`1 ok / 0 failed`；`--whole-build` → `2 ok / 0 failed`。
- 反向证：把一行 `module:BpmOALeaveGovernance` 的 `kind` 改成 `tool` → `DRIFT … kind: registry=tool scanned=module`、`0 ok / 1 failed`（rc=1），还原即绿。
- 合并注意：脚本改动面大（对比旧 tip 主要是 main 的 +13 行被并进来），合并后建议顺手跑一次 `node scripts/check-ungoverned-tool-beans.mjs --whole-build`。

## 2. 合并顺序建议

5 条**互不重叠**（分别是：构建脚本 / 身份测试 / host-up 三件 / 登记表门禁 / data_scope 测试），无叠放关系。建议按「面小 → 面大」：

1. `bl25-identity-1214`（纯新增测试）
2. `bl07-system-dept-1215`（纯测试改写；**只取测试文件**）
3. `bl23-build-1214`（单脚本 29 行）
4. `awesome-ellis-db9e9e`（脚本 + 测试 + 文档）
5. `affectionate-almeida-a24847`（脚本 + 数据 + 测试）

合并由父会话执行；本单不推送、不合 main。

## 3. 遗留与注意事项

1. **本机 m2 缺件已补一次**：`-pl yudao-server` 离线编译起初报 `YudaoChatToolGovernor.governOrRefuse` 「不覆盖超类型方法」，根因是 m2 里的 `cn.iocoder.boot:yudao-module-ai:0.1.1` 还是 12-14 的旧包（没有 `ChatToolGovernor.governOrRefuse`）。已用当前 main 源码 `mvn -o -pl yudao-module-ai -DskipTests install` 重装（20 s，离线），之后 bl25 复跑通过。其它会话若再遇同一编译错误，先查这个包的时间戳。
2. **awesome 的「事件归因」那格，测试证伪力偏弱**：现场文件在「聚焦摘录」之后还有一段 `tail 200`，`exec_create` 行无论摘录是否归对都会出现在尾部，故 `assert.match(scene, /container exec_create: …/)` 在把归因改回 `$4 == c` 时**仍然绿**（已实测）。代码修复本身没问题（实测摘录确实按 `$(NF-1)` 归到），但建议后续把该断言限定在 `--- captured events naming … ---` 小节内（截止到下一个 `--- ` 标题）。本单未改，避免超出「并集」范围。
3. `bl07` 分支带一份 373 行探针记录（`handoff/bl07-dept-probe-2026-12-14.md`），按评估件不进 main；若用 `git merge` 而非按文件取，需要合并后删掉该文件。
4. 认领表已追加一行（`KeelBase-Private/notes/会话认领约定.md` 末尾，**仅追加、未提交**）。
5. 5 个 worktree 均干净（`git status --porcelain` 为空），目录在 `D:/Rain6fish/tmp/vpro-merge-*`；临时小检出 `D:/Rain6fish/tmp/bl23-ui-test*` 可随时删。
