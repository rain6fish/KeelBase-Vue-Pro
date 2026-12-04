# Recipe rerun, 2026-11-30 — YD-28 FMS delivery / recipe 复跑 · 2026-11-30

> **Nature.** One rerun of the YD-28 recipe on this machine, by an instructed AI session, from a fresh clone at the recipe's anchor `cdae38ea`. It is **semi-independent**: same machine, same user account and the author's warm Maven cache — **not** an independent (M8) reproduction and **not** E4. It is not a decision about `v2-final`; §7 says what it does and does not support. No code was pushed and nothing was merged into `main`; the recipe original was not edited, and the host repository's working checkout was not touched (the only new file there is this page).
>
> **性质。** 在本机、由被指派的 AI 会话、从 recipe 锚点 `cdae38ea` 的全新克隆做的一次复跑。它是**半独立**的：同一台机、同一用户、作者那份已热的 Maven 缓存 —— **不是**独立（M8）复现，**也不是** E4。它不是对 `v2-final` 的裁定；§7 写明它支撑什么、不支撑什么。未推送、未并入 `main`；未改 recipe 原件；未动宿主仓的工作检出（那边唯一的新文件是本页）。

> **Booking (2026-12-01).** This run is booked as a one-off, owner-instructed exception to Q7 (2026-11-28) / minutes §十一 #5 — the rule that no recipe re-run happens until a named deliverer and a named project exist. The exception covers **N2–N4 on the single source only**: it does not reach N1, does not count as a named-project re-run, and does not lift the rule for any later run. The rule stands unchanged.
>
> **记账（2026-12-01）。** 本轮按所有者指示记为 Q7（2026-11-28）/ 纪要 §十一 第 5 条的一次性例外 —— 该规则要求具名交付者与具名项目出现后才排复跑。例外范围**仅 N2–N4、仅单源**：不触及 N1，不算「有具名项目的复跑」，也不为之后任何一轮解除该规则。规则原样有效。

---

## English

### 1. What was run, and against what

| Item | Reading |
|---|---|
| Recipe read | single source `D:/Rain6fish/KeelBase-Private/KeelBase-Vue-Pro/YD-28-FMS-复现recipe_2026-10-16.md` — **792 lines**, sha256 `c1d4d1144216aa4b46c2a9e64b591cbddd87e40a6512d5b00cdffa9980a9f00a`; content commit `1f409a26` (the commit is the 11-27 reading in `handoff/abc-b-track-1127.md` §B3, not re-derived here) |
| Delivered-copy marker | **not used** — this rerun read the single source, not `~/keelbase-delivery/recipe.md`. The rendered copy's `recipe-commit` marker (793 lines, sha256 `35f076b7…`) was therefore **not** exercised |
| Host repository | fresh clone `D:/Rain6fish/.recipe-rerun-1130/KeelBase-Vue-Pro-delivery`, `git clone --no-hardlinks` from the local checkout, `git checkout cdae38ea` → `cdae38ea3850298e9829e574fddaebf2a7d40a63`, clean tree, clone took **13.1 s** |
| 4J | clone of `v0.1.8` (`712195d5…`) → `versions:set 0.1.8-SNAPSHOT` → `install` protocol, then core+springai. **31 s** total (08:13:25–08:13:56). `~/.m2` **already held** `0.1.8-SNAPSHOT`, so this is a re-install from source, not a cold install |
| JDK / Maven / Node | JDK 25 via `scripts/jdk25.sh`; Maven 3.9.16; Node v24.22.2 |
| Data stack | **Docker** `postgres:17` + `redis:7-alpine`, `127.0.0.1:55493` / `127.0.0.1:56493`, database `ruoyi-vue-pro-recipe`; both SQL files loaded (79 tables; `system_users` 21 rows) |
| psql client | none on PATH → `PSQL_HELPER_SCRIPT=scripts/psql-helper.mjs` (absent at `cdae38ea`; copied from the host repo's `main`, blob `d0cc2234`, sha256 `a2396441…`) |
| Host | `PORT=48133`, FMS enabled, **no model key** (`providerConfigured=false`) |

**Deviation from §3.1, stated.** The recipe's embedded PostgreSQL (`D:/Rain6fish/.yd39-infra`) **no longer starts on this machine**: `initdb` exits 1 because Windows Application Control blocks `dict_snowball.dll` ("An Application Control policy has blocked this file"). Docker was running and had `postgres:17`/`redis:7-alpine` locally, so the stack was started in Docker instead. This is a deviation in *how the data stack was provided*, not in the deliverable.

### 2. Steps, with timestamps

| Step | Start → end | Result |
|---|---|---|
| Clone host repo at `cdae38ea` | 07:54:06 → 07:54:19 | clean, HEAD `cdae38ea` |
| Read recipe and reference sources; write the delivery | 07:54 → **T0 08:10:58** | 5 changes written (pom, 2 Java, compensator, gate) + psql helper |
| Install 4J `v0.1.8` as `0.1.8-SNAPSHOT` | 08:13:25 → 08:13:56 | BUILD SUCCESS, warm `~/.m2` |
| Start PG/Redis containers | 08:16:31 → 08:16:35 | both ready (`pg_isready`, `PONG`) |
| Load schema | 08:16:53 → 08:16:55 | 79 tables; FMS seed empty |
| Build host (JDK 25) | 08:17:24 → 08:18:53 | BUILD SUCCESS, **1 m 29 s**, fat jar 501,727,462 B (not thin) |
| Start host | 08:19:18 → Tomcat 08:20:10 → `/app/capabilities` 08:20:18 | up on `:48133` |
| **Gate, first run** | 08:21:28 → **T1 08:21:59** | **34 ok / 0 failed, exit 0** |
| Negative control (narrowing removed) | build 08:26:29–08:27:07; gate → 08:29:06 | **32 ok / 2 failed**, exactly the two page-content assertions |
| Restore + rebuild + rerun | build 08:29:50–08:30:19; host 08:30:49–08:31:42; gate → 08:31:52 | **34 ok / 0 failed, exit 0** |

### 3. Readings

| Reading | Value |
|---|---|
| **Time-to-green (T0 → T1)** | **11 m 01 s** (08:10:58 → 08:21:59). Preparation before T0 is excluded; whole session wall clock 07:54:06 → 08:21:59 = **27 m 53 s** |
| Build / host boot / gate | 1 m 29 s / 52 s to Tomcat (60 s to capabilities) / 25–31 s |
| **Line count, 口径 A** (two hand-written Java files) | **493** = governance **161** + tools **332** |
| 口径 B (A + gate) | **908** (gate **415** lines) |
| Code only (comments and blanks removed, two Java files) | **295** |
| Gate output | `34 ok / 0 failed`, exit 0; five legs all present (read narrowed; out-of-scope write refused after approval; held-then-executed; audit chain valid with the refusal on record; revoke reaches the module) |
| Negative control | `32 ok / 2 failed`; the two reds are exactly “the second caller's page must not contain the admin's row” and “the second caller's page total = 1” — the narrowing assertion is falsifiable |
| `check-governance-registry.mjs` | `5 ok / 0 failed` — bpm, crm, **fms**, products, system; fms declares the name its pointcuts point at |
| `check-ungoverned-tool-beans.mjs` | `1 ok / 0 failed` — no bean in our sources hands tools to Spring AI |
| DR-3 ① host evidence-root | `GET /ai/governance/evidence-root/fms_voucher/1` → **HTTP 404**, body `code:404` |
| DR-3 ② `/audit/verify` | **HTTP 200**, `data.valid=true`, `checked=13` |
| DR-3 ③ TS console | **unreachable** — no TS governance console is deployed on this machine |
| Cleanup after the run | `fms_account_set/user/voucher = 0/0/0`; `side_effects=0`; `write_claims=0`; `confirmation_requests=0`; audit rows **13 kept** (hash chain); `conversation_messages=24` |

**Comparability, 口径 A.** Same commands, same machine as the recorded runs; **different prose density** — nothing normalises comment length. Recorded values: 446 (§5, 2026-10-25), 458 (first run), 392 (§8), 422 (§9), 411 (§11), 500 (§12 run18). **This run: 493**, inside that historical range but above the 2026-10-29 target **≤ 422** (by 71) and its **code-only ≤ 240** (295, by 55). The target is a separate axis from “did the recipe reproduce”; do not read the gate's green as meeting the budget.

### 4. Differences from the prior reruns

1. **Data stack**: prior runs used the embedded PostgreSQL under `.yd39-infra`; this run used Docker because that path is now blocked by Application Control.
2. **4J install**: warm `~/.m2` (31 s). A clean machine owes the download and a cold build; treat the preparation time here as a floor, not a cold-start number.
3. **Gate scope**: this gate is the five legs the recipe's pass rule names (**34 ok**), not the consolidated Run 20 gate (**93 ok**). The ok count is a same-version comparison only, per the recipe.
4. **N1 not exercised**: the delivered machine's copy and its `recipe-commit` marker were not read; this run went from the single source.

### 5. Where the recipe was not written enough (encountered this run)

1. **§0.1 is cited five times but does not exist** in the 792-line file. There is no T0/T1 definition for time-to-green. This run used “first delivery file written → gate exit 0 / `0 failed`”, with preparation excluded — the reading the annotations imply, not a definition the recipe gives.
2. **§3.1's recommended data stack is dead on this machine** (Application Control blocks `dict_snowball.dll`; `initdb` exit 1). The recipe says “不要为此去装 Docker” and offers no alternative. Docker was used; the report carries the deviation.
3. **`scripts/psql-helper.mjs` is absent at `cdae38ea`**, and the instruction to copy it from `main` sits in a note (R8-H1) far from §3.1's command block, where a reader following commands will hit the failure first.
4. **The brief for this session placed the FMS gate and the two static checks in the 4J repository**; they are in `KeelBase-Vue-Pro`. This is a brief/repository mix-up, not a recipe defect — recorded so the next brief is right.
5. **N1 (marker) has no path here**: the recipe's rendered-copy readback cannot be exercised on this machine, and nothing in §4.2 says how to record a rerun that read the single source instead.

### 6. N5 coverage statement — partial, and why

Measured facts: `runtime=java`, `host=yudao`, `hostOwnsBusinessWrite=true`, `auditGranularity=all` (`governance_policy` 0 rows → `GovernancePolicyStore.DEFAULT_GRANULARITY = "all"`), `sharedCacheAcrossDeployments=false`, `hostOwnAiPath=true` (dependency `yudao-module-ai`, `/ai/*` controllers), `nonDiscreteActionSurfacesExposed=true`, `packageHasExternalAnchor=false` (0 hits in all three jars and their migrations), `packageHasOpenDispute=false` (0 jar hits), `packageHasChatRow=true`, `packageHasStalledRevoke=false` (observed `revoked`).

**Unverified:** `packageHasEffectWithoutSnapshot` (the gate's cleanup deleted `side_effects` before the fact was read). **The coverage-gaps source copy is not on this machine** (`coverage-gaps.ts/.json` lives in the delivery directory), so by the recipe's own rule the verdict is **“未核” (unverified)** — not written as `partial`. The two named predicates suggest `unknown` (because `hostOwnAiPath=true`), but that is a suggestion, not a derived verdict.

### 7. Does this rerun support `v2-final`?

**No, not on its own.** What it supports is narrower, and true:

- The recipe's **five-leg pass rule** was met: gate `exit 0`, `0 failed`, all five legs present, and a negative control that goes red on exactly the narrowing assertions. N2 (argument slots: the VO is argument 0, the identity stays argument 1), N3 (restart order: process gone and port `000` before each restart) and N4 (a fresh dated run directory) were actually traversed.
- So `N2–N4` are **recorded as re-run** (2026-11-30, 34/0, negative 32/2) on the owner's instruction of 2026-11-30, and the recipe is demonstrably reproducible **on this machine by an instructed reader**.

What it does **not** support:

- **N1 (marker/sha256 of the delivered copy)** — not exercised; the delivered copy was not read.
- **E4 / R6** — this was an AI run on the author's machine, same account, warm Maven cache. `v2-final` under the B3 rule needs a non-participant **human** on an **independent machine**, reporting the marker and sha256.
- **A complete N5 sheet and DR-3③** — the coverage source and the TS console are not on this machine.
- **The standing “named project” condition** — this rerun had a dispatcher and a slot, but no named real project. That rule (Q7 / minutes §十一 #5) is not satisfied by an instructed rerun.

**Disposition.** Keep the document `v2-rc`. Record this run as an E3, semi-independent reading; do not write `v2-final` from it. The shortest honest path to `v2-final` remains R6: a non-participant human, an independent machine, the delivered copy's marker/ sha256, and the N5/DR-3 readings on that machine.

### 7.1 N1–N4, as recorded

| Cell | Record |
|---|---|
| **N1** (delivered-copy `recipe-commit` marker / sha256) | **not exercised** — this run read the single source (792 lines, `c1d4d114…`), not the delivered copy; the cell stays unmarked |
| **N2** (argument slots) | **re-run 2026-11-30** — the page VO is argument 0 and the identity argument stays at 1; gate 34/0, negative control 32/2 on the two narrowing assertions |
| **N3** (restart order) | **re-run 2026-11-30** — each of the two restarts waited for the host process to end and the port to answer `000` |
| **N4** (`runNN` directory) | **re-run 2026-11-30** — fresh dated directory `D:/Rain6fish/.recipe-rerun-1130` |

### 8. Artifacts

| Artifact | Where |
|---|---|
| Delivery commit (local only, **not pushed**) | clone `D:/Rain6fish/.recipe-rerun-1130/KeelBase-Vue-Pro-delivery`, branch `recipe-rerun-1130`, commit **`38cf9077`** (parent `cdae38ea`) |
| Files in that commit | `yudao-server/pom.xml` (FMS dependency), `FmsVoucherGovernance.java` (sha256 `2b7ee113…`), `FmsVoucherTools.java` (sha256 `9ad501a2…`), `YudaoLocalCompensators.java` (+60 lines), `scripts/run-fms-voucher-scenarios.mjs` (sha256 `1ecd5003…`), `scripts/psql-helper.mjs` (copied) |
| Logs | `D:/Rain6fish/.recipe-rerun-1130/.pglog/{build,build-nc,build-final,host,host-nc,host-final,gate-1,gate-nc,gate-final,dr3}.log` |
| State after teardown | host stopped (port `000`); both containers removed; no container left running |

---

## 中文

### 一、跑了什么、对着什么跑

| 项 | 读数 |
|---|---|
| 读的 recipe | 单源 `D:/Rain6fish/KeelBase-Private/KeelBase-Vue-Pro/YD-28-FMS-复现recipe_2026-10-16.md` —— **792 行**、sha256 `c1d4d1144216aa4b46c2a9e64b591cbddd87e40a6512d5b00cdffa9980a9f00a`；内容提交 `1f409a26`（该提交取自 `handoff/abc-b-track-1127.md` §B3 的 11-27 读数，本会话未重新推导） |
| 下发副本 marker | **未用** —— 本轮读的是单源，不是 `~/keelbase-delivery/recipe.md`。故渲染件的 `recipe-commit` marker（793 行、sha256 `35f076b7…`）**没有被经过** |
| 宿主仓 | 全新克隆 `D:/Rain6fish/.recipe-rerun-1130/KeelBase-Vue-Pro-delivery`，从本机检出 `git clone --no-hardlinks`，`git checkout cdae38ea` → `cdae38ea3850298e9829e574fddaebf2a7d40a63`，干净树；克隆 **13.1 秒** |
| 4J | 克隆 `v0.1.8`（`712195d5…`）→ `versions:set 0.1.8-SNAPSHOT` → 先装 protocol、再装 core+springai。共 **31 秒**（08:13:25–08:13:56）。`~/.m2` **已有** `0.1.8-SNAPSHOT`，故这是从源码重装、不是冷装 |
| JDK / Maven / Node | `scripts/jdk25.sh` 取 JDK 25；Maven 3.9.16；Node v24.22.2 |
| 数据栈 | **Docker** `postgres:17` + `redis:7-alpine`，`127.0.0.1:55493` / `127.0.0.1:56493`，库 `ruoyi-vue-pro-recipe`；两份 SQL 均灌入（79 张表；`system_users` 21 行） |
| psql 客户端 | PATH 里没有 → `PSQL_HELPER_SCRIPT=scripts/psql-helper.mjs`（`cdae38ea` 上没有；复制自主仓 `main`，blob `d0cc2234`、sha256 `a2396441…`） |
| 宿主 | `PORT=48133`，FMS 已启用，**无模型 key**（`providerConfigured=false`） |

**与 §3.1 的偏离，写明。** recipe 推荐的 embedded PostgreSQL（`D:/Rain6fish/.yd39-infra`）**在本机已起不来**：`initdb` 退出 1，原因是 Windows Application Control 拦住了 `dict_snowball.dll`（“An Application Control policy has blocked this file”）。本机 Docker 在跑、且本地已有 `postgres:17` / `redis:7-alpine`，故数据栈改用 Docker。这是**数据栈提供方式**的偏离，不是交付物的偏离。

### 二、步骤与时刻

| 步骤 | 起 → 止 | 结果 |
|---|---|---|
| 在 `cdae38ea` 克隆宿主仓 | 07:54:06 → 07:54:19 | 干净，HEAD `cdae38ea` |
| 读 recipe 与参照源码、写交付 | 07:54 → **T0 08:10:58** | 写齐五处改动（pom、两 Java、补偿器、门禁）+ psql 助手 |
| 装 4J `v0.1.8` 为 `0.1.8-SNAPSHOT` | 08:13:25 → 08:13:56 | BUILD SUCCESS，`~/.m2` 已热 |
| 起 PG/Redis 容器 | 08:16:31 → 08:16:35 | 均就绪（`pg_isready`、`PONG`） |
| 灌 schema | 08:16:53 → 08:16:55 | 79 张表；FMS 种子为空 |
| 构建宿主（JDK 25） | 08:17:24 → 08:18:53 | BUILD SUCCESS，**1 分 29 秒**，fat jar 501,727,462 B（不是薄 jar） |
| 起宿主 | 08:19:18 → Tomcat 08:20:10 → `/app/capabilities` 08:20:18 | `:48133` 可用 |
| **门禁首跑** | 08:21:28 → **T1 08:21:59** | **34 ok / 0 failed，exit 0** |
| 负对照（摘掉收窄） | 构建 08:26:29–08:27:07；门禁 → 08:29:06 | **32 ok / 2 failed**，红的正是两条页内容断言 |
| 还原 + 重建 + 重跑 | 构建 08:29:50–08:30:19；宿主 08:30:49–08:31:42；门禁 → 08:31:52 | **34 ok / 0 failed，exit 0** |

### 三、读数

| 读数 | 值 |
|---|---|
| **time-to-green（T0 → T1）** | **11 分 01 秒**（08:10:58 → 08:21:59）。T0 之前的准备不计入；整段会话墙钟 07:54:06 → 08:21:59 = **27 分 53 秒** |
| 构建 / 宿主启动 / 门禁 | 1 分 29 秒 / 到 Tomcat 52 秒（到 capabilities 60 秒）/ 25–31 秒 |
| **口径 A**（两处手写 Java） | **493** = 切面 **161** + 工具面 **332** |
| 口径 B（A + 门禁） | **908**（门禁 **415** 行） |
| 仅代码（去注释与空行，两 Java） | **295** |
| 门禁输出 | `34 ok / 0 failed`、exit 0；五条腿齐全（读收窄；越权写批准后仍被拒；扣下再执行；审计链有效且拒绝在案；撤销回到模块） |
| 负对照 | `32 ok / 2 failed`；两条红恰好是「乙的页不得含甲那一行」与「乙的页 total = 1」——收窄断言**可证伪** |
| `check-governance-registry.mjs` | `5 ok / 0 failed` —— bpm、crm、**fms**、products、system；fms 报的名字与它 pointcut 所指一致 |
| `check-ungoverned-tool-beans.mjs` | `1 ok / 0 failed` —— 我们的源码里没有 bean 把工具交给 Spring AI |
| DR-3 ① 宿主证据根 | `GET /ai/governance/evidence-root/fms_voucher/1` → **HTTP 404**，body `code:404` |
| DR-3 ② `/audit/verify` | **HTTP 200**，`data.valid=true`，`checked=13` |
| DR-3 ③ TS 治理台 | **不可达** —— 本机没有部署 TS 治理台 |
| 跑后收尾 | `fms_account_set/user/voucher = 0/0/0`；`side_effects=0`；`write_claims=0`；`confirmation_requests=0`；审计 **13 行刻意保留**（哈希链）；`conversation_messages=24` |

**口径 A 的可比性。** 与既往记录同一套命令、同一台机；**文字密度无归一化**。历史值：446（§5，2026-10-25）、458（首次）、392（§8）、422（§9）、411（§11）、500（§12 run18）。**本轮 493**，落在历史区间内，但高于 2026-10-29 的目标 **≤ 422**（超 71）与**仅代码 ≤ 240**（295，超 55）。该目标是**另一条轴**，不能把门禁转绿读成预算达标。

### 四、与上次复跑的差异

1. **数据栈**：既往用 `.yd39-infra` 的 embedded PostgreSQL；本轮因该路径被 Application Control 拦住而改用 Docker。
2. **4J 安装**：`~/.m2` 已热（31 秒）。干净机器还要欠下载与冷构建；本轮的准备耗时只当下限看，不是冷启动读数。
3. **门禁范围**：本门禁是 recipe 通过判据点名的五条腿（**34 ok**），不是 Run 20 的整合门禁（**93 ok**）。ok 数只作同版本对照，这是 recipe 自己定的。
4. **N1 未经过**：没读下发机副本与其 `recipe-commit` marker；本轮从单源出发。

### 五、recipe 哪里没写够（本轮遇到的）

1. **§0.1 被引用五次，但 792 行里没有这一节**。time-to-green 没有 T0/T1 定义。本轮用「写下第一份交付文件 → 门禁 exit 0 / `0 failed`」、准备不计入——这是注解暗示的读法，不是 recipe 给出的定义。
2. **§3.1 推荐的数据栈在本机已死**（Application Control 拦 `dict_snowball.dll`；`initdb` 退出 1）。recipe 写着「不要为此去装 Docker」、也没给替代。本轮用了 Docker，报告带上偏离。
3. **`scripts/psql-helper.mjs` 在 `cdae38ea` 上不存在**，而「从 `main` 复制」的指令藏在注（R8-H1）里、离 §3.1 的命令块很远；照命令走的读者会先撞失败。
4. **本会话的 brief 把 FMS 门禁与两道静态检查放在 4J 仓**；它们在 `KeelBase-Vue-Pro`。这是 brief/仓的混淆，不是 recipe 缺陷——记下来，好让下一份 brief 写对。
5. **N1（marker）在本机没有路径**：recipe 的渲染件回读无法在这台机上做，而 §4.2 也没说「从单源复跑」该怎么记。

### 六、N5 覆盖声明 —— 部分，及原因

已测事实：`runtime=java`、`host=yudao`、`hostOwnsBusinessWrite=true`、`auditGranularity=all`（`governance_policy` 0 行 → `GovernancePolicyStore.DEFAULT_GRANULARITY = "all"`）、`sharedCacheAcrossDeployments=false`、`hostOwnAiPath=true`（依赖 `yudao-module-ai`、有 `/ai/*` 控制器）、`nonDiscreteActionSurfacesExposed=true`、`packageHasExternalAnchor=false`（三个 jar 及其迁移 0 命中）、`packageHasOpenDispute=false`（jar 0 命中）、`packageHasChatRow=true`、`packageHasStalledRevoke=false`（实测 `revoked`）。

**未核**：`packageHasEffectWithoutSnapshot`（门禁收尾在读这个事实之前删掉了 `side_effects`）。**本机没有 coverage-gaps 源副本**（`coverage-gaps.ts/.json` 在交付目录），故按 recipe 自己的规则，结论写 **「未核」**，不写 `partial`。两条具名谓词指向 `unknown`（因为 `hostOwnAiPath=true`），但那只是指向，不是算出的裁定。

### 七、这次复跑支撑 `v2-final` 吗？

**不，单靠它不够。** 它支撑的东西更窄、且为真：

- recipe 的**五条腿通过判据**达成了：门禁 `exit 0`、`0 failed`、五条腿齐全，且负对照恰好在收窄断言上变红。N2（实参槽位：VO 在下标 0、身份实参留在下标 1）、N3（重启顺序：每次重启前进程消失且端口 `000`）、N4（全新的带日期运行目录）都**被实际经过**。
- 故按所有者 2026-11-30 的指示，`N2–N4` **已记为「复跑（2026-11-30，34/0，负对照 32/2）」**；recipe 在**本机由被指派的读者**复现交付，这一点已被证明。

它**不**支撑：

- **N1（下发副本的 marker/sha256）** —— 未经过；没读下发副本。
- **E4 / R6** —— 这是 AI 在作者机器上跑，同一账号、Maven 缓存已热。按 B3 页的规则，`v2-final` 要**未参与过的真人**在**独立机器**上跑、并回报 marker 与 sha256。
- **完整的 N5 表与 DR-3③** —— 本机没有 coverage 源副本、也没有 TS 治理台。
- **现行「具名项目」条件** —— 本轮有派活方、有时段，但没有具名真实项目。那条规则（Q7 / 纪要 §十一 第 5 条）**不会**因一次被指派的复跑而满足。

**处置。** 文档保持 `v2-rc`；本轮记为 E3、半独立读数；不要据此写 `v2-final`。到 `v2-final` 最短的诚实路径仍是 R6：未参与过的真人 + 独立机器 + 下发副本的 marker/sha256 + 那台机上的 N5 / DR-3 读数。

### 七之一、N1–N4 的记法

| 格 | 记录 |
|---|---|
| **N1**（下发副本的 `recipe-commit` marker / sha256） | **未经过** —— 本轮读的是单源（792 行、`c1d4d114…`），不是下发副本；该格**保持空** |
| **N2**（实参槽位） | **已复跑 2026-11-30** —— 分页 VO 在下标 0、身份实参留在下标 1；门禁 34/0，负对照在两条收窄断言上 32/2 |
| **N3**（重启顺序） | **已复跑 2026-11-30** —— 两次重启都等到宿主进程结束、端口答 `000` |
| **N4**（`runNN` 目录） | **已复跑 2026-11-30** —— 全新的带日期目录 `D:/Rain6fish/.recipe-rerun-1130` |

### 八、产物

| 产物 | 位置 |
|---|---|
| 交付提交（仅本地，**未推送**） | 克隆 `D:/Rain6fish/.recipe-rerun-1130/KeelBase-Vue-Pro-delivery`，分支 `recipe-rerun-1130`，提交 **`38cf9077`**（父 `cdae38ea`） |
| 该提交里的文件 | `yudao-server/pom.xml`（FMS 依赖）、`FmsVoucherGovernance.java`（sha256 `2b7ee113…`）、`FmsVoucherTools.java`（sha256 `9ad501a2…`）、`YudaoLocalCompensators.java`（+60 行）、`scripts/run-fms-voucher-scenarios.mjs`（sha256 `1ecd5003…`）、`scripts/psql-helper.mjs`（复制件） |
| 日志 | `D:/Rain6fish/.recipe-rerun-1130/.pglog/{build,build-nc,build-final,host,host-nc,host-final,gate-1,gate-nc,gate-final,dr3}.log` |
| 收尾状态 | 宿主已停（端口 `000`）；两个容器已删除；无容器在跑 |

*Read by an instructed session on this machine; not a decision. Nothing pushed, nothing merged, the recipe original untouched. / 本机被指派会话的读数，不是裁定；未推送、未合并、未改 recipe 原件。*
