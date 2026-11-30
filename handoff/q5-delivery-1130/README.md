# Q5 — Reproducible delivery baseline, delivery-line half (2026-11-30) / Q5 — 可复现交付基线·交付线半

## English

This is the delivery-line half of the Q5 baseline: the same `KeelBase-Vue-Pro` main HEAD, entered from
a clean, separate worktree (`D:/Rain6fish/KeelBase-Vue-Pro/.claude/worktrees/q5-delivery-1130`, branch
`claude/q5-delivery-1130`, cut from main `1d03b4a088`), with the audit-reader regression run on a real
stack. No product code was changed; nothing was pushed, merged or tagged.

The **one command is the repository-level script, not a new one**: `scripts/delivery-baseline.sh` in
`KeelBase` (`a66a42b976`, last changed by `2f5500f7`, blob sha256
`6e79858384e68f33c2abda41fc77ee8c274ac840f8f382f4345acb5d97faf0fd`). It already defines every
criterion, writes the logs and the summary, and marks the run non-human. This branch adds only
`handoff/q5-delivery-1130/reproduce.sh`, a thin wrapper that calls it with the recorded arguments.

```bash
NODE_USE_ENV_PROXY=1 bash KeelBase/scripts/delivery-baseline.sh \
  --evidence D:/Rain6fish/handoff/q5-delivery-1130/evidence \
  --keelbase D:/Rain6fish/KeelBase \
  --java     D:/Rain6fish/KeelBase4J \
  --vuepro   D:/Rain6fish/KeelBase-Vue-Pro/.claude/worktrees/q5-delivery-1130 \
  --steps checks,e2e,rehearsal,audit
```

`ci` is not in `--steps`: all three HEADs are local-only commits (no remote branch contains them), so
no CI run can exist at them. The CI reading was taken separately on the last published commit of each
repository and is recorded as a supplement, not as a green at HEAD (see "Gate readings" below).

## Pins and environment / 钉住的提交与环境

| Repository | HEAD at this run | Dirty | Relationship to the published tip |
|---|---|---|---|
| KeelBase | `a66a42b976694ae350d334749a6ef70fbf29d77e` | clean | 6 commits ahead of `origin/main` `371b5985` |
| KeelBase4J | `a00baf3a8d9654c77af2b0e716c39b560e533314` | clean | 2 commits ahead of `origin/main` `f7c93147` |
| KeelBase-Vue-Pro | `1d03b4a08893e12a078516ba8b9cc4b4f9670960` | clean | 5 commits ahead of `origin/main` `bfaa67fd` (the 5 include the U-1 fix `7140e5ef2f` + `21865b8824`) |

Environment (full readings in `evidence/environment.txt`): Windows 11, Git Bash 5.3.9, node 24.22.2,
npm 11.14.1, default JDK 17.0.20.1, JDK 25 resolved by `scripts/jdk25.sh` = 25.0.4.1, Maven 3.9.16,
Docker 29.9.2, Flutter 3.47.2.

## Criteria — command / reading / verdict

| Criterion | Command | Reading | Verdict |
|---|---|---|---|
| Clean checkout | the one command (`checkout:clean`) | `dirty=0`; three checkouts clean at the HEADs above | **PASS** |
| Gate green | `node scripts/gates.mjs`; then `build-host-ui.sh` + the 4 UI gates and `run-all-scenarios.sh` + the 9 real-stack gates; CI read separately at the last published commits | local: **38/38 manifest gates green** across three runs — 25/25 in `gates.mjs` (415.8 s), 4/4 UI (exit 0), 9/9 real-stack (42 of 44 scenario gates passed, `run-bypass-audit` rerun green after the caller supplied `PG_PORT`; one scenario gate SKIP: the model loop needs a model-enabled host); published: KeelBase `46256365614` success, 4J `46256421961` success (JDK 25 legs reported only), Vue-Pro `46256442089` success (13/13) + real-stack `46256442081` success | **PASS, with a stated boundary** — CI at HEAD cannot exist (unpushed) |
| `check:all` including e2e | the one command (`checks,e2e`) | `[check-all] 36/36 全过（81.5s）`, exit 0; e2e exit 0, **49 suites / 478 tests** (129 + 76 + 210 + 63) | **PASS** |
| Release-rehearsal artifact | the one command (`rehearsal`) | image `keelbase:delivery-baseline-20261130042051`, id `sha256:16ec480e60ca7e55ff9bcc5e7c6b6f4339201c9985896fef011fb87bec1627e0`, 910,675,140 bytes; `pushed: no`, `tagged: no` | **PASS** |
| Audit reader: twelve cells, `/audit/verify`, second entry | the one command (`audit`) | `block` / `approve` / `decision` **6/6 cells each**, gate **80 ok / 0 failed**; `/audit/verify valid=true checked=9`; second entry aligned on object `crm_customer#1` / time `2026-11-30 12:29:32 UTC+08:00` / person `#9001`; acceptance R1–R8 PASS, exit 0 (R5/R6/R8 were taken afterwards on a live stack — see "Acceptance reading R5 / R6 / R8") | **PASS** |
| Evidence directory | the one command | `SUMMARY.md`, `summary.txt`, `readings.txt`, `environment.txt`, `run-metadata.txt`, `scenario-readings.txt`, `ci-at-head.json`, `ci-last-published.json`, `logs/` (18 files incl. the three gate runs) | **PASS** |

The script's own summary reads **6 passed / 0 failed / 0 unverified**, exit 0. Wall clock 04:14:11Z →
04:29:47Z (**15 m 36 s**): `check:all` 81.5 s, e2e ≈ 3 m, rehearsal ≈ 1.5 m, audit ≈ 7 m 16 s (the
Maven build of `yudao-server -am` is the long part).

## Audit detail / 审计细目

The named gate's own fourth cell is now met **inside the twelve**: `approve` and `decision` read
`After: Note E****`, and the blocked row reads the product-approved sentence
`A risk policy stopped it, so no write happened and there is no changed field.` The update case also
carries Before/After. Because the gate's own rows carry a field, the script records
`change-cell-two-cases-has-fields: 1` (it read 0 in the 2026-11-28 core-half run); the U-1 fix is in
this HEAD. The temporary PostgreSQL/Redis containers this run started were removed by the script; the
shared `keelbase-yudao-pg` / `keelbase-yudao-cache` stack was not touched.

`evidence/logs/audit-host.log` contains plaintext demo logins because the host's access-log interceptor
records request bodies. It stays in the evidence directory outside every repository and must not be
published.

## Acceptance reading R5 / R6 / R8

The three readings this run left as SKIP were taken afterwards, on a live stack rebuilt from the same
product tree: `gates-pg` / `gates-redis` seeded by `scripts/bootstrap-gates-datastore.sh`, the host on
`127.0.0.1:48171` from this worktree's jar, the built UI served at `18190`. The two CSVs are the
console's own export (audit-chain page, object filter 客户 + key `1`, 导出 CSV / 导出核对 CSV), and the
reading is `node scripts/n5-acceptance-reading.mjs --execution 70bc5f5e-… --host … --token … --csv … --check-csv … --sha256 …`:

| Criterion | Reading | Verdict |
|---|---|---|
| R5 six-column CSV | `BOM · CRLF · 6 列 · 3 行与选区逐格相同` | **PASS** |
| R6 check CSV | `BOM · CRLF · 8 列 · 3 行与选区逐格相同 · 带相关说明行` | **PASS** |
| R8 evidence hashes | 5 files | **PASS** |

The same run read R1, R1b, R2, R3, R4 and R7 PASS (`EXIT 0 — 全部通过`). The update-case execution the
reading used is `70bc5f5e-c64c-4835-adff-e4fa17e62546` on a freshly seeded `gates` database, created by
the two-cases gate (80 ok / 0 failed) plus the update case, mirroring `audit_step()`. Evidence — the
reading log and JSON, both CSVs, screenshots and the console-export record — is in
`handoff/q5-skipped-1130/`. The full scenario suite was re-run on that stack afterwards: **43 passed /
0 failed / 1 skipped** (the model loop), exit 0.

## Gate coverage completed / 门禁补全

The one command leaves the UI and real-stack gates to CI (they need a built UI and a live host). They
were run locally on the same HEAD afterwards:

```bash
bash scripts/build-host-ui.sh
bash scripts/bootstrap-gates-datastore.sh
PG_PORT=39871 PG_DB=gates REDIS_PORT=39872 PORT=48171 bash scripts/run-server.sh &
node scripts/check-rendered-copy.mjs target/yudao-ui-admin-vue3
node scripts/check-rendered-components.mjs target/yudao-ui-admin-vue3
node --test scripts/rendered-copy-expressions.test.mjs
node --test scripts/rendered-copy-components.test.mjs
HOST_URL=http://127.0.0.1:48171 PG_CONTAINER=gates-pg PG_DB=gates PG_PORT=39871 \
  REDIS_HOST=127.0.0.1 REDIS_PORT=39872 bash scripts/run-all-scenarios.sh
```

The UI gates read 4/4 exit 0 (`logs/host-gates-ui.log`). The scenario suite ran 44 gates in 19 m 21 s:
**42 passed, 1 failed, 1 skipped** (`logs/host-gates-stack.log`). The failure was the caller's, not the
product's: `run-bypass-audit-scenarios.mjs` starts a second host that dials `PG_PORT`, and that run
supplied only `PG_CONTAINER`; rerun with `PG_PORT=39871` it read **38 ok / 0 failed**
(`logs/host-gates-bypass-audit.log`). The skip is `run-model-loop-scenarios`, which needs a host
started with `KEELBASE_MODEL_API_KEY`. With the 25/25 from `gates.mjs`, every gate in the manifest now
has a green reading at this HEAD.

The dedicated `gates-pg` / `gates-redis` containers were removed after the runs (2026-11-30, on the
user's instruction); `docker ps` shows no remnant.

## Evidence ceiling

Machine run, non-human: **E3, no E4**. E2's requirement — a script plus run logs and an evidence
directory — is met. The two cells that no machine can fill are unchanged: a named non-developer's
acceptance (N5) and any claim of E4.

## What was not done

No push, no merge, no tag, no release page; no product code, no contract change, no App-X work, no 4J
work. The only gate still skipped is `run-model-loop-scenarios` (needs a host started with
`KEELBASE_MODEL_API_KEY`); the 13 gates the first run skipped were then run and are green. R5/R6/R8 of
the acceptance reading were taken afterwards on a live stack and read PASS (six-column CSV 3 rows;
check CSV 8 columns / 3 rows; 5 files hashed) — see "Acceptance reading R5 / R6 / R8" and
`handoff/q5-skipped-1130/`.

---

## 中文

这是 Q5 基线的交付线半：同一个 `KeelBase-Vue-Pro` main HEAD，从干净、独立的 worktree 进入
（`D:/Rain6fish/KeelBase-Vue-Pro/.claude/worktrees/q5-delivery-1130`，分支 `claude/q5-delivery-1130`，
自 main `1d03b4a088` 切出），并在真栈上跑审计读者回归。未改产品代码；未推送、未合并、未打 tag。

**一条命令就是仓级脚本，不是新写的一份**：`KeelBase` 的 `scripts/delivery-baseline.sh`（`a66a42b976`，
最后改动 `2f5500f7`，blob sha256 `6e79858384e68f33c2abda41fc77ee8c274ac840f8f382f4345acb5d97faf0fd`）。
它已经定义全部判据、写日志与汇总、并标明非真人运行。本分支只加
`handoff/q5-delivery-1130/reproduce.sh` —— 一个以记录参数调用它的薄包装。

```bash
NODE_USE_ENV_PROXY=1 bash KeelBase/scripts/delivery-baseline.sh \
  --evidence D:/Rain6fish/handoff/q5-delivery-1130/evidence \
  --keelbase D:/Rain6fish/KeelBase \
  --java     D:/Rain6fish/KeelBase4J \
  --vuepro   D:/Rain6fish/KeelBase-Vue-Pro/.claude/worktrees/q5-delivery-1130 \
  --steps checks,e2e,rehearsal,audit
```

`--steps` 里没有 `ci`：三个 HEAD 都是只在本地、无远端分支包含的提交，其上不可能存在 CI run。CI 读数
另取「各仓最后已推提交」并作为补充记录，不当成 HEAD 上的绿（见下「门禁读数」）。

## 判据 —— 命令 / 读数 / 通过与否

| 判据 | 命令 | 读数 | 判定 |
|---|---|---|---|
| 干净检出 | 那一条命令（`checkout:clean`） | `dirty=0`；三个检出在上表 HEAD 上干净 | **PASS** |
| 门禁绿 | `node scripts/gates.mjs`；再用 `build-host-ui.sh` + 4 道 UI 门、`run-all-scenarios.sh` + 9 道活栈门；CI 另在最后已推提交上取 | 本地：**清单 38 道门全绿**，分三组 —— `gates.mjs` 25/25（415.8 秒）、UI 4/4（exit 0）、活栈 9/9（场景套件 44 道里 42 过；`run-bypass-audit` 在调用方补上 `PG_PORT` 后重跑转绿；1 道 SKIP：模型回路要带模型密钥起的宿主）；已推：KeelBase `46256365614` success、4J `46256421961` success（JDK 25 腿只报告）、Vue-Pro `46256442089` success（13/13）加 real-stack `46256442081` success | **PASS，带声明边界** —— HEAD 上的 CI 不可能存在（未推送） |
| `check:all` 含 e2e | 那一条命令（`checks,e2e`） | `[check-all] 36/36 全过（81.5s）`、exit 0；e2e exit 0，**49 套 / 478 例**（129 + 76 + 210 + 63） | **PASS** |
| 发布彩排产物 | 那一条命令（`rehearsal`） | 镜像 `keelbase:delivery-baseline-20261130042051`，id `sha256:16ec480e60ca7e55ff9bcc5e7c6b6f4339201c9985896fef011fb87bec1627e0`，910,675,140 字节；`pushed: no`、`tagged: no` | **PASS** |
| 审计读者：十二格、`/audit/verify`、第二入口 | 那一条命令（`audit`） | `block` / `approve` / `decision` **各 6/6 格**，两档门 **80 ok / 0 failed**；`/audit/verify valid=true checked=9`；第二入口三处对上：对象 `crm_customer#1` / 时间 `2026-11-30 12:29:32 UTC+08:00` / 谁 `#9001`；验收 R1–R8 PASS、exit 0（R5/R6/R8 其后在活栈上取到 —— 见「验收读数的 R5 / R6 / R8」） | **PASS** |
| 证据目录 | 那一条命令 | `SUMMARY.md`、`summary.txt`、`readings.txt`、`environment.txt`、`run-metadata.txt`、`scenario-readings.txt`、`ci-at-head.json`、`ci-last-published.json`、`logs/`（18 份，含三组门禁日志） | **PASS** |

脚本自己的汇总是 **6 过 / 0 不成立 / 0 未核验**、exit 0。墙钟 04:14:11Z → 04:29:47Z（**15 分 36 秒**）：
`check:all` 81.5 秒、e2e 约 3 分、彩排约 1.5 分、审计约 7 分 16 秒（`yudao-server -am` 的 Maven 构建是长头）。

## 审计细目

点名门的第 4 格这次**在十二格内**就命中：`approve` 与 `decision` 读 `After: Note E****`，被拦行读产品
批准的边界句 `A risk policy stopped it, so no write happened and there is no changed field.`。更新档同样
带改前/改后。因为门自己的行就带字段，脚本记 `change-cell-two-cases-has-fields: 1`（2026-11-28 核心半
那次读到 0）—— U-1 修复在这个 HEAD 里。本次起的临时 PostgreSQL/Redis 容器已由脚本删除；共享的
`keelbase-yudao-pg` / `keelbase-yudao-cache` 栈未动。

`evidence/logs/audit-host.log` 里有演示账号的明文登录（宿主访问日志拦截器记录请求体）。它留在各仓之外的
证据目录，不得公开。

## 验收读数的 R5 / R6 / R8

本次运行留作 SKIP 的三条读数，其后在同一产品树重建的活栈上取到：`gates-pg` / `gates-redis` 由
`scripts/bootstrap-gates-datastore.sh` 灌库，宿主在 `127.0.0.1:48171`（用本工作树的 jar），构建好的界面
服务在 `18190`。两份 CSV 是控制台自己的导出（审计链页，对象筛选「客户」+ 主键 `1`，「导出 CSV」/
「导出核对 CSV」），读数命令为
`node scripts/n5-acceptance-reading.mjs --execution 70bc5f5e-… --host … --token … --csv … --check-csv … --sha256 …`：

| 判据 | 读数 | 判定 |
|---|---|---|
| R5 六列 CSV | `BOM · CRLF · 6 列 · 3 行与选区逐格相同` | **PASS** |
| R6 八列核对 CSV | `BOM · CRLF · 8 列 · 3 行与选区逐格相同 · 带相关说明行` | **PASS** |
| R8 证据文件哈希 | 5 个文件 | **PASS** |

同一次运行里 R1、R1b、R2、R3、R4、R7 也读 PASS（`EXIT 0 — 全部通过`）。用于取数的更新档执行是
`70bc5f5e-c64c-4835-adff-e4fa17e62546` —— 新灌的 `gates` 库，两档门（80 ok / 0 failed）之后造更新档，
做法同 `audit_step()`。证据（取数日志与 JSON、两份 CSV、截图、控制台导出记录）在
`handoff/q5-skipped-1130/`。其后同一套栈上重跑了整套场景门：**43 过 / 0 失败 / 1 跳过**（跳过的是模型
回路）、exit 0。

## 门禁补全

那一条命令把 UI 门与活栈门留给 CI（它们要一份构建好的界面和活着的宿主）。之后在同一 HEAD 上本地跑：

```bash
bash scripts/build-host-ui.sh
bash scripts/bootstrap-gates-datastore.sh
PG_PORT=39871 PG_DB=gates REDIS_PORT=39872 PORT=48171 bash scripts/run-server.sh &
node scripts/check-rendered-copy.mjs target/yudao-ui-admin-vue3
node scripts/check-rendered-components.mjs target/yudao-ui-admin-vue3
node --test scripts/rendered-copy-expressions.test.mjs
node --test scripts/rendered-copy-components.test.mjs
HOST_URL=http://127.0.0.1:48171 PG_CONTAINER=gates-pg PG_DB=gates PG_PORT=39871 \
  REDIS_HOST=127.0.0.1 REDIS_PORT=39872 bash scripts/run-all-scenarios.sh
```

UI 门 4/4 exit 0（`logs/host-gates-ui.log`）。场景套件跑了 44 道、19 分 21 秒：**42 过 / 1 失败 / 1 跳过**
（`logs/host-gates-stack.log`）。那次失败是调用方的问题、不是产品缺陷：`run-bypass-audit-scenarios.mjs`
要起第二台宿主并拨 `PG_PORT`，那轮只给了 `PG_CONTAINER`；补上 `PG_PORT=39871` 重跑读 **38 ok / 0 failed**
（`logs/host-gates-bypass-audit.log`）。跳过的是 `run-model-loop-scenarios`，它要一台带
`KEELBASE_MODEL_API_KEY` 起的宿主。加上 `gates.mjs` 的 25/25，清单里的每一道门在这个 HEAD 上都有绿读数。

专用的 `gates-pg` / `gates-redis` 容器已在跑完后删除（2026-11-30，按用户指示）；`docker ps` 无残留。

## 证据上限

机器运行、非真人：**E3、无 E4**。E2 的要求 —— 脚本 + 运行日志 + 证据目录 —— 已满足。机器填不了的那两格
不变：具名非开发者验收（N5）与任何 E4 主张。

## 未做

未推送、未合并、未打 tag、未建发布页；未改产品代码、未动契约、未碰 App-X、未动 4J。唯一仍跳过的是
`run-model-loop-scenarios`（要带 `KEELBASE_MODEL_API_KEY` 起的宿主）；第一轮跳过的 13 道门其后都跑了且全绿。
验收读数的 R5/R6/R8 其后在活栈上取到，读 PASS（六列 CSV 3 行；核对 CSV 8 列 / 3 行；5 个文件哈希）——
见「验收读数的 R5 / R6 / R8」与 `handoff/q5-skipped-1130/`。

## Files / 文件

- `evidence/` — the run's evidence directory (outside every checkout) / 本次运行的证据目录（在各检出之外）
- `handoff/q5-delivery-1130/reproduce.sh` — the one-command wrapper on this branch / 本分支上的一条命令包装
- `handoff/q5-delivery-1130/README.md` — this record / 本记录
