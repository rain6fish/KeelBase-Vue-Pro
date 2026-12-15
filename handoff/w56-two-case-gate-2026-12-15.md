# W56 two-case gate — executed on current main, 0 failures / W56 两例真栈门禁——在 current main 上补跑，0 失败

Status: **executed, green.** The two-case gate ran on a stack rebuilt from `main` at
`ace70cc9550e4b44119dfa73d50c3d0996449602`: exit 0, **87 ok / 0 failed**. The W56 core readings were
taken on the same stack: the create row's fourth cell carries the recorded after-fields, and the
update row's object / change / result cells are self-consistent. Nothing was committed, pushed, or
edited in the product source.

## English

### 0. A correction to the task premise

The brief said the W56 two-case gate "was never really executed". That matches §3 and §5 of
`D:/Rain6fish/handoff/w56-audit-create-row-1214.md`, but **not the addendum at the bottom of that
same file**: an addendum dated 2026-12-14 20:02–20:12 records that the gate did run that evening on
a clean clone at `d91ab36325` (exit 0, 87 ok / 0 failed), with its evidence kept at
`D:/Rain6fish/handoff/w56-rs-gate-1214/` (including `01-two-cases-gate.log` and the three six-cell
readings). So the "never executed" line describes the 07:40 attempt (nightly guard), not the later
evening run.

This run therefore does not close a gap that was still open; it **re-establishes the same acceptance
on today's `main`**, which carries many merges after `d91ab36325`, and it removes the ambiguity left
by the contradictory record. If the accepting reader treats the addendum as authoritative, this
report is a fresh reproduction on a later baseline; if not, it is the closing run.

### 1. Baseline and environment

| Item | Value |
| --- | --- |
| Local `main` at start (and at end) | `ace70cc9550e4b44119dfa73d50c3d0996449602` |
| Checkout tested | clean isolated clone `D:/Rain6fish/tmp/w56-two-case-1215`, `dirty=0` |
| HEAD after jar build | same SHA (`head-after-build` matches; no `head-moved`) |
| Jar | built from that HEAD: `mvn -pl yudao-server -am -DskipTests package`, exit 0, **548,953,151 bytes** |
| JDK | 25 (`scripts/jdk25.sh`) |
| Node / Docker | v24.22.2 / 29.10.1 |
| Host | `http://127.0.0.1:48351`; `/app/capabilities` **200** after **67 s** (22 checks) |
| Datastore | `w56g-1215-pg` (`pgvector/pgvector:pg17`) on **39895**, DB `w56g_1215`; `w56g-1215-redis` (`redis:7-alpine`) on **39896** |
| Runtime bytes | `runtime-bytes=published` (the skip switch was not used) |
| Start / end (local) | 2026-12-15 07:59:20 +08:00 → 2026-12-15 08:07:09 +08:00 |

All names and ports are unique to this run; no other session's container, host or port was touched.
The guard did not fire: `bl37-w12-gates-2026-12-15.md` had already run a full stack at 07:34 today,
and this run's `docker run` was accepted without a bypass. State was kept outside the clone
(`D:/Rain6fish/tmp/w56-two-case-1215-state`) so the tested tree stayed `dirty=0`.

### 2. The two-case gate

Command (run from the clone):

```bash
HOST_URL=http://127.0.0.1:48351 PG_CONTAINER=w56g-1215-pg PG_DB=w56g_1215 \
  node scripts/run-audit-two-cases-scenarios.mjs
```

Result: **exit 0, 87 ok / 0 failed**; 87 `ok` lines, 0 `FAIL` lines. Log:
`handoff/w56-two-case-gate-2026-12-15/01-two-cases-gate.log` (evidence copy in
`D:/Rain6fish/handoff/w56-two-case-gate-2026-12-15/`).

Per-case readings (the gate's own `READING` lines):

| Case | Cells | Unanswered | Fourth cell (change) |
| --- | --- | --- | --- |
| ① a write the system refuses (`delete_project`, R5 → block) | **6/6** | none | `A risk policy stopped it, so no write happened and there is no changed field.` |
| ② a write a second person approves (`escalate_customer`, R4) | **6/6** | none | `After: Note E****` |
| ② decision row | **6/6** | none | `After: Note E****` |

No failing assertion exists in the log, so there is no failure text to quote and no attribution
table. The second-person cell still reads `李静 approved it — a second person, not the operator …
taken from approval record #N of the same operation`.

### 3. W56 core readings on the same stack

The gate itself inserts its customer by SQL and does not assert the create row's fourth cell, so the
W56 core readings come from a live probe (`verify.mjs`, the W22 probe, extended with one identical
repeat update; evidence copy in the evidence directory). The probe created a customer through the
AI tool, self-confirmed, updated it, and composed the six cells with the page's own
`sixQuestions.mjs` and message table.

| Row | Reading |
| --- | --- |
| Create executed, audit row #9 | **6/6** (zh and en). Fourth cell: `改后: 客户名称 新**** · 客户等级 — · 客户来源 —` (en: `After: Customer name 新**** · Level — · Source —`). Ledger `after_snapshot = {"id":1,"name":"新建客户 W22真栈客户 1797293079757","level":null,"source":null}`. **The fourth cell has a recorded value**; it no longer says this write recorded no field values. |
| Changed update executed, audit row #13 | **6/6**. ③ `客户 · #1 · 修**** · 还在`; ④ `改前: 客户名称 新**** · 客户等级 — · 客户来源 — · 已成交 ✗ · 已跟进 ✗; 改后: 客户名称 修**** · 客户等级 — · 客户来源 —`; ⑥ `已执行 · 真的执行了，写已经在系统里`. Ledger `before_snapshot` = the created row, `after_snapshot = {"id":1,"name":"修改客户 W22真栈改名 1797293079757","level":null,"source":null}`. **The three cells tell one story and are self-consistent.** |

So both W56 core criteria hold on this stack: the create row's fourth cell carries the written
fields, and the update row's object / change / result cells agree with the ledger.

### 4. Observation: an identical repeat update is absorbed by idempotency

Attempting a third, "no change" update by sending the exact same message again did **not** create a
second ledger row. The decision response returned `effectId: 5`, the same effect as the previous
call, and `side_effects` still had no row for that conversation (audit row #29 is `executed`). Two
attempts (13 s apart) behaved the same; only a call whose arguments differed produced a new effect.

The read face still answers 6/6 for row #29, but with a different shape: ③ `客户 · #1 · 修****` (no
`还在`), ④ `没有改动 —— 这次写入没有发生` (en: `nothing was changed — no write happened`), ⑥
`已执行 · 真的执行了，写已经在系统里`. That is "executed" beside "no write happened", which is a
tension in wording, but it is the engine's idempotent-repeat path, not a W56 create-row regression:
W56 changed only `create_crm_customer`, and this row is an `update_crm_customer` whose repeat the
host reused. **Not fixed here, not claimed as a W56 failure**; recorded so the next reader does not
mistake it for one. A clean no-change update row was not produced in this run.

### 5. Not verified / boundaries

1. One gate run only; no flakiness sample. A second run is not implied to be green.
2. No browser page read: the six cells were composed with the page's own module against live API and
   database rows (E3), not read from a rendered page.
3. The W56 unit tests were not re-run; W56's source has not changed since `d91ab36325` and this task
   is a gate rerun. The full `scripts/*.test.mjs` suite was not run either.
4. `/audit/verify` was not called in this run (the prior addendum recorded `valid=true checked=17`).
5. The probe left its `crm_customer` row inside the throwaway datastore; the datastore container was
   removed at teardown, so nothing survives.
6. Verification only: no product source edited, nothing committed or pushed, no claim table touched.

### 6. Cleanup

Host stopped through its pid file (pid 16399). `w56g-1215-pg` and `w56g-1215-redis` removed with
`down --datastore`; their two anonymous volumes (`144fe792…`, `6bd4aa03…`) removed. Verified: no
`w56g-1215-*` container remains; ports **48351 / 39895 / 39896** have no listener;
`/app/capabilities` returns 000. The clone `D:/Rain6fish/tmp/w56-two-case-1215` and the state dir
were removed; probe scripts and logs were copied into the evidence directory first.

### 7. Evidence

| File | Content |
| --- | --- |
| `00-baseline.txt` | origin tip, clone SHA, dirty count, node/docker versions |
| `00-host-up.log` | wrapper console: datastore, jar build, health, teardown |
| `readings.txt` / `up.log` / `server.log` | host-up's own readings and host log |
| `01-two-cases-gate.log` | the gate: 87 ok / 0 failed, every assertion and `READING` line |
| `02-probe.log` / `02-probe.json` | live create + changed update + repeat probe, raw steps and six cells |
| `03`–`05-unchanged-retry.log` | the three repeat attempts (dedup behavior) |
| `06-six-cells.log` / `06-six-cells.json` | page-module composition for rows #9, #13, #21, #25, #29 |
| `07-volumes.txt` | anonymous volume ids recorded before teardown |
| `verify.mjs` / `unchanged-update.mjs` / `compose-rows.mjs` | the probe scripts as run (out-of-repo scratch copies) |

Evidence directory: `D:/Rain6fish/handoff/w56-two-case-gate-2026-12-15/`.

---

## 中文

### 〇、对任务前提的一处更正

任务说明称 W56 的两例门「从未真正执行过」。这与
`D:/Rain6fish/handoff/w56-audit-create-row-1214.md` 的 §3、§5 一致，但**与同一文件末尾的补记
不一致**：那条补记（2026-12-14 20:02–20:12）记着当晚门禁确实跑过 —— 干净克隆 `d91ab36325`，
exit 0，87 ok / 0 failed，证据留在 `D:/Rain6fish/handoff/w56-rs-gate-1214/`（含
`01-two-cases-gate.log` 与三份六格读数）。故「未执行」一句描述的是 07:40 那次被夜间守卫拦下的
尝试，而不是晚间那次运行。

所以本次补跑不是闭合一条仍然敞开的缺口，而是**在今天的 `main` 上重新确立同一验收** —— 当前
`main` 已在 `d91ab36325` 之后并入大量提交 —— 并消除记录里互相矛盾留下的歧义。若验收人认补记为
准，本报告是更晚基线上的一次复现；若不认，它就是闭合那次运行。

### 一、基线与环境

| 项 | 值 |
| --- | --- |
| 开始时（也是结束时）本地 `main` | `ace70cc9550e4b44119dfa73d50c3d0996449602` |
| 被测检出 | 干净隔离克隆 `D:/Rain6fish/tmp/w56-two-case-1215`，`dirty=0` |
| jar 构建后的 HEAD | 同一 SHA（`head-after-build` 一致，无 `head-moved`） |
| jar | 由同一 HEAD 构建：`mvn -pl yudao-server -am -DskipTests package`，exit 0，**548,953,151 字节** |
| JDK | 25（`scripts/jdk25.sh`） |
| Node / Docker | v24.22.2 / 29.10.1 |
| 宿主 | `http://127.0.0.1:48351`；`/app/capabilities` **200**，用时 **67 秒**（22 次探测） |
| 数据存储 | `w56g-1215-pg`（`pgvector/pgvector:pg17`）于 **39895**，库 `w56g_1215`；`w56g-1215-redis`（`redis:7-alpine`）于 **39896** |
| 运行时字节 | `runtime-bytes=published`（未走跳过开关） |
| 开始 / 结束（本地） | 2026-12-15 07:59:20 +08:00 → 2026-12-15 08:07:09 +08:00 |

名字与端口均为本轮独有；未触碰其它会话的容器、宿主或端口。守卫未拦：今天 07:34
`bl37-w12-gates-2026-12-15.md` 已完整起过一次栈，本轮的 `docker run` 被正常接受，未尝试绕过。
状态目录放在克隆之外（`D:/Rain6fish/tmp/w56-two-case-1215-state`），被测树保持 `dirty=0`。

### 二、两例门禁

命令（在克隆内执行）：

```bash
HOST_URL=http://127.0.0.1:48351 PG_CONTAINER=w56g-1215-pg PG_DB=w56g_1215 \
  node scripts/run-audit-two-cases-scenarios.mjs
```

结果：**exit 0，87 ok / 0 failed**；87 条 `ok`、0 条 `FAIL`。日志：
`01-two-cases-gate.log`（证据副本在 `D:/Rain6fish/handoff/w56-two-case-gate-2026-12-15/`）。

逐例读数（门禁自己的 `READING` 行）：

| 例 | 格数 | 未答 | 第四格（改动） |
| --- | --- | --- | --- |
| ① 系统拒绝的写（`delete_project`，R5 → block） | **6/6** | 无 | `A risk policy stopped it, so no write happened and there is no changed field.` |
| ② 第二人批准的写（`escalate_customer`，R4） | **6/6** | 无 | `After: Note E****` |
| ② 裁决行 | **6/6** | 无 | `After: Note E****` |

日志里没有失败断言，故无需引用失败原文，也不存在归因表。第二人格仍读「李静 approved it — a
second person, not the operator … taken from approval record #N of the same operation」。

### 三、同一栈上的 W56 核心读数

门禁的客户行是 SQL 插入的，它并不断言新建行的第四格，故 W56 核心读数来自一支真栈探针
（`verify.mjs`，即 W22 的探针，外加一次同参重复更新；证据副本在证据目录）。探针经 AI 工具建出
一条客户、在对话内本人确认、再更新它，并用页面自己的 `sixQuestions.mjs` 与文案表组合六格。

| 行 | 读数 |
| --- | --- |
| 新建执行行，审计行 #9 | **6/6**（中英各一）。第四格：`改后: 客户名称 新**** · 客户等级 — · 客户来源 —`（英：`After: Customer name 新**** · Level — · Source —`）。台账 `after_snapshot = {"id":1,"name":"新建客户 W22真栈客户 1797293079757","level":null,"source":null}`。**第四格有记下的值**，不再说这次写本身没有记下字段值。 |
| 有变化更新执行行，审计行 #13 | **6/6**。③ `客户 · #1 · 修**** · 还在`；④ `改前: 客户名称 新**** · 客户等级 — · 客户来源 — · 已成交 ✗ · 已跟进 ✗; 改后: 客户名称 修**** · 客户等级 — · 客户来源 —`；⑥ `已执行 · 真的执行了，写已经在系统里`。台账 `before_snapshot` 为新建行，`after_snapshot = {"id":1,"name":"修改客户 W22真栈改名 1797293079757","level":null,"source":null}`。**三格讲同一件事，彼此自洽。** |

W56 的两条核心判据在本栈上均成立：新建行第四格带着写入字段，更新行的对象 / 改动 / 结果三格与
台账一致。

### 四、观察：同参重复更新被幂等吸收

尝试第三次「无改动」更新 —— 原样再发同一条消息 —— **没有生成第二条台账行**。裁决响应返回
`effectId: 5`，与上一次调用是同一个 effect；`side_effects` 里该会话仍无新行（审计行 #29 为
`executed`）。相隔 13 秒的两次尝试行为相同；只有参数不同的调用才产生新 effect。

对 #29，读面仍答 6/6，但形状不同：③ `客户 · #1 · 修****`（没有「还在」），④
`没有改动 —— 这次写入没有发生`（英：`nothing was changed — no write happened`），⑥
`已执行 · 真的执行了，写已经在系统里`。即「已执行」与「没有写入发生」并置，措辞上有张力，但这
是引擎的幂等重复路径，不是 W56 新建行的回退：W56 只改 `create_crm_customer`，而这一行是
`update_crm_customer` 的重复调用、被宿主复用了上一 effect。**本次未修，也不主张它是 W56 缺陷**；
记下来，免得后来的读者把它误判成回退。本轮没有造出严格意义上的「无改动更新行」。

### 五、未验证与边界

1. 门禁只跑一遍，不构成抖动样本；本次读数不代表第二次仍全绿。
2. 没有读实页：六格是用页面自己的模块对活着的 API 与数据库行组合出来的（E3），不是从渲染页
   读出来的。
3. 未重跑 W56 单测；W56 源码自 `d91ab36325` 未变，而本任务是门禁补跑。`scripts/*.test.mjs`
   全量套件也未跑。
4. 本次未调用 `/audit/verify`（此前补记的读数是 `valid=true checked=17`）。
5. 探针在一次性数据存储里留下了一条 `crm_customer` 行；收尾时数据存储容器已删，故无残留。
6. 只做验证：未改产品源码、未提交、未推送、未碰认领表。

### 六、收尾

宿主经其 pid 文件停止（pid 16399）。`w56g-1215-pg` 与 `w56g-1215-redis` 已由 `down --datastore`
删除；两个匿名卷（`144fe792…`、`6bd4aa03…`）已删。核验：无 `w56g-1215-*` 容器残留；端口
**48351 / 39895 / 39896** 无监听；`/app/capabilities` 返回 000。克隆
`D:/Rain6fish/tmp/w56-two-case-1215` 与状态目录已删；探针脚本与日志先复制进证据目录。

### 七、证据

| 文件 | 内容 |
| --- | --- |
| `00-baseline.txt` | origin tip、克隆 SHA、脏文件数、node/docker 版本 |
| `00-host-up.log` | 包装器控制台：数据存储、jar 构建、健康、收栈 |
| `readings.txt` / `up.log` / `server.log` | host-up 自己的读数与宿主日志 |
| `01-two-cases-gate.log` | 门禁：87 ok / 0 failed，逐条断言与 `READING` 行 |
| `02-probe.log` / `02-probe.json` | 真栈探针：新建、有变化更新、重复调用，原始步骤与六格 |
| `03`–`05-unchanged-retry.log` | 三次重复尝试（幂等行为） |
| `06-six-cells.log` / `06-six-cells.json` | 对 #9、#13、#21、#25、#29 行的页面模块组合结果 |
| `07-volumes.txt` | 收栈前记下的匿名卷 id |
| `verify.mjs` / `unchanged-update.mjs` / `compose-rows.mjs` | 实际运行的探针脚本（仓外临时件副本） |

证据目录：`D:/Rain6fish/handoff/w56-two-case-gate-2026-12-15/`。
