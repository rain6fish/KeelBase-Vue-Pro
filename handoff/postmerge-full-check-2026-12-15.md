# Post-merge full gate check — 2026-12-15

**Status:** every gate that can run on this machine is green on the merged tree. 29 of 40 gates ran
(29 green, 0 red); 11 stack gates did not run because no host was up, and they are recorded as
**not run**, not as passed. Full suite exit **0**, wall clock **365.5 s**. The KeelBase `check:all`
comparator reads **37/37**, exit 0. No source file was changed, committed or pushed.

## 1. SHA and time on site

| When (+0800) | What | Value |
|---|---|---|
| 07:45:58 | First read at session start | `HEAD = b9c3530addb4fdb7dc8ecf5e05923800401d9cee` |
| 07:47:00 | Another session advanced the shared checkout | `HEAD = ace70cc9550e4b44119dfa73d50c3d0996449602` |
| 07:49:52 | Gate suite started | `ace70cc955` |
| 07:55:58 | Gate suite ended (exit 0) | `ace70cc955`, unchanged |
| 08:03:35 | Post-run check | `ace70cc955`, unchanged; tracked tree clean |

The first SHA was superseded **three minutes before** the run started. The advance was four merges
`b9c3530a..ace70cc955`: `491358b031` (OA leave before-snapshot), `5846f57ca5` (message read
before-snapshot), `ee7302c11e` (BPM withdrawal before-snapshot), `ace70cc955` (demo01 rename
before-snapshot) — 10 files, +333/−16. Wall clock comes from `.git/logs/HEAD` mtime and reflog, not
from commit dates (the local hook rewrites those). **All Vue-Pro readings below belong to
`ace70cc955`.** The reference is stable for the whole run and the explicit re-runs; the only tree
noise was untracked hand-off files written by sibling sessions.

## 2. Repository attribution and commands

The brief names `npm run check:all`. This repository has **no `package.json`**; `check:all` is
KeelBase's runner (`node scripts/check-all.mjs`, 37 gates), and the W50 `37/37` baseline is that
runner at KeelBase `5999cf8d`. In KeelBase-Vue-Pro the equivalent full runner is
`node scripts/gates.mjs` (40 entries). Both were run: the Vue-Pro runner as the merged-tree check,
the KeelBase runner as the W50 comparand.

```bash
# Vue-Pro full gate suite (the merged tree)
node scripts/gates.mjs

# The gate named in the brief, explicitly
node scripts/check-ungoverned-tool-beans.mjs --whole-build

# Registry-related checks introduced/changed by PR #11
node scripts/check-ungoverned-tool-beans.mjs
node scripts/check-governance-registry.mjs
node scripts/check-governance-coverage.mjs --require-full
node --test scripts/boundary-page.test.mjs
node --test scripts/governance-registry.test.mjs
node --test scripts/check-ungoverned-tool-beans.test.mjs
node --test scripts/*.test.mjs

# W50 comparand (KeelBase)
cd D:/Rain6fish/KeelBase && npm run check:all
```

Prerequisites at run time: Node v24.22.2; JDK 25 at
`C:\Users\6fish\.keelbase\jdk25\jdk-25` with Maven 3.9.16; UI checkout at
`target/yudao-ui-admin-vue3` with `vue`, `@vue/compiler-sfc`, `@vue/compiler-dom` and
`@babel/parser` resolvable; host jar at `yudao-server/target/yudao-server.jar`. Missing: a running
stack (`HOST_URL` unset) and an embedding model (only relevant to the bare knowledge script).

## 3. Per-gate readings — Vue-Pro (`ace70cc955`)

29 gates ran, all exit 0; 0 red; total 365.5 s.

| Gate | Exit | Time |
|---|---|---|
| path-refs | 0 | 0.2 s |
| sql-aliases | 0 | 1.4 s |
| ungoverned-tool-beans | 0 | 1.2 s |
| ungoverned-tool-beans-whole-build | 0 | 1.9 s |
| governance-registry | 0 | 0.1 s |
| governance-coverage | 0 | 0.4 s |
| exempt-claims | 0 | 4.8 s |
| console-pages | 0 | 0.1 s |
| trigger-uniqueness | 0 | 0.2 s |
| seed-list | 0 | 0.1 s |
| admin-credential | 0 | 0.1 s |
| identity-matrix | 0 | 0.1 s |
| audit-reader-execution-guard | 0 | 0.1 s |
| audit-reader-write-controls | 0 | 0.2 s |
| effect-target-existence | 0 | 0.1 s |
| family-block | 0 | 0.1 s |
| ui-skin | 0 | 0.6 s |
| script-tests | 0 | 29.3 s |
| commit-order | 0 | 0.2 s |
| rendered-copy | 0 | 4.4 s |
| rendered-components | 0 | 1.5 s |
| rendered-copy-expressions | 0 | 9.9 s |
| rendered-copy-components | 0 | 6.4 s |
| generator-check | 0 | 20.4 s |
| generator-boundary | 0 | 8.9 s |
| governance-tests | 0 | 166.5 s |
| host-java-tests | 0 | 56.6 s |
| ai1-tests | 0 | 48.1 s |
| runtime-pin-bytes | 0 | 1.6 s |

The runner's own summary line:

```
[gates] 29 道已跑 · 29 绿 · 0 红 · 11 未跑/未核验（365.5s）
[gates] PASS — 跑得了的全绿；未跑与未核验的已逐条说明。
```

`script-tests` (the whole `scripts/*.test.mjs` set): **531 tests, 521 pass, 10 skipped, 0 fail**,
exit 0, 27.2 s. `runtime-pin-bytes` exited 0, so the network read of the published `.sha1` succeeded
at run time.

## 4. Registry-related readings (PR #11 surface)

| Check | Reading | Exit | Time |
|---|---|---|---|
| `check-ungoverned-tool-beans` (default) | `153 declared / 153 scanned (32 module / 47 tool / 69 tool-bean / 5 published-tool) — 0 unregistered, 0 stale, 0 allowlisted`; `no bean in our own sources hands tools to Spring AI (278 file(s) over 2 root(s))`; `1 ok / 0 failed` | 0 | 3.1 s |
| `check-ungoverned-tool-beans --whole-build` | same `153/153` reading; `whole build: 2 tool @Bean(s) over 7115 main-source file(s)`; both `ALLOWED` (the upstream sample and the governed publisher); `2 ok / 0 failed` | 0 | 6.3 s cold (1.9 s in suite) |
| `check-governance-registry` | `79 AI execution path(s) declared — 32 module, 47 tool, 0 workflow, 0 scheduled-task (151 file(s))`; `79 ok / 0 failed` | 0 | 0.3 s |
| `check-governance-coverage --require-full` | `239 services · seam 51 · tool-only 5 · gap 0 · exempt 183`; `the ledger matches the sources (gaps allowed)` | 0 | 0.5 s |
| `boundary-page.test.mjs` | 19 tests, 19 pass, 0 fail | 0 | 0.3 s |
| `governance-registry.test.mjs` | 6 tests, 6 pass, 0 fail | 0 | 0.7 s |
| `check-ungoverned-tool-beans.test.mjs` | 13 tests, 13 pass, 0 fail | 0 | 1.4 s |

The registry file itself: `conformance/ai-execution-paths.tsv` has **184 lines = 30 comment/header
lines + 154 tab-separated lines (1 column header + 153 entries)**. Its entry count is **153**
(32 module / 47 tool / 69 tool-bean / 5 published-tool). The brief's "184 rows" is a line count, not
an entry count.

## 5. W50 baseline comparison and gate attribution

| Instrument | W50 (2026-12-14) | This run (2026-12-15) | Comparable? |
|---|---|---|---|
| KeelBase `check:all` | `37/37`, exit 0, 72.5 s, at `5999cf8d` | `37/37`, exit 0, 236.0 s, at `6149e924` | Count and exit: yes. Seconds: no — this machine was shared with sibling sessions and the caches were cold. |
| Vue-Pro `scripts/gates.mjs` | 40 entries at `0fce8c64` (not run as part of W50) | 40 entries, 29 run/29 green/11 unrun | Entry list: identical. |

**New gate entries since W50: zero, and this is checked, not assumed.**

- KeelBase: `package.json`, `scripts/gate-coverage.mjs` and `scripts/check-all.mjs` are unchanged
  across `5999cf8d..6149e924`; the covered-gate set is derived from those files, so the count stays
  37. `5999cf8d` is an ancestor of the current `6149e924`.
- Vue-Pro: `scripts/gates.mjs` is unchanged across `0fce8c64..ace70cc955` (empty `git diff --stat`),
  so the 40-entry list is the same one W50 pinned. PR #11 added **no new list entry**.

What PR #11 did change is the **criterion inside the existing `ungoverned-tool-beans` entry**, and
the attribution is:

| File | Commit(s) in `0fce8c64..ace70cc955` |
|---|---|
| `conformance/ai-execution-paths.tsv` (new) | `34434f38a0` — `feat(governance): make the AI execution path registry the full set` (PR #11, merged at `83534abd76`) |
| `scripts/check-ungoverned-tool-beans.mjs` | `34434f38a0` (registry set equality), `9a50dd15c8` (tool-provider beans by assignability), `47f5eeb96e` (route B publisher), `f4222a0672` (external MCP write hold) |
| `scripts/check-ungoverned-tool-beans.test.mjs` | `34434f38a0`, `9a50dd15c8`, `47f5eeb96e`, `ad0621692e` and its merge `b5724f0f27` (keeper test kept off the real whole-build scan) |

The gate now asserts `scanned == registry ∪ allowlist` in both directions; a path in the two
production roots with no row is `UNREGISTERED`, a row with no path is `STALE`, and a missing registry
is `REGISTRY-MISSING`.

## 6. Failures, unrun gates and limits

- **Red gates: none.**
- **Unrun (11, all `stack`):** `conformance`, `conversation-titles`, `system-notice`, `infra-file`,
  `bpm-process-instance`, `bpm-task`, `bpm-process-copy`, `fms-read-seams`, `bypass-audit`,
  `mobile-boundaries`, `ai1-knowledge`. Reason on every line: `HOST_URL is not set`. The runner's fix
  is to start the hand-off stack (`deploy/demo-ecs/`, then `KEELBASE_JDK25=… bash
  scripts/run-server.sh`) and export `HOST_URL`, `PG_*`, `REDIS_*`. Under the brief's stop condition
  these are recorded as **not run**, not as passes.
- The `conformance` stack gate (`scripts/ci/run-governance-gate.mjs`) is among the unrun, so this
  local pass does **not** cover the stack-side governance run. The PR #11 hand-off records 15/15 CI
  checks at `83534abd76`; that is CI evidence, not re-read in this session.
- `ai1-knowledge` needs both a stack and an embedding provider; the committed stub wrapper exists,
  but the host is the missing piece here.
- The KeelBase comparator ran on a **dirty working tree**: four tracked files modified
  (`CLAUDE.md`, `docs/cross-platform-matrix.md`, `nginx.conf`, `nginx.https.conf`) and four untracked
  files, all from other sessions. `37/37` is the reading of that tree as found, not of a clean
  `6149e924` checkout. The Vue-Pro tracked tree was clean before and after.
- Maven gates wrote build artifacts under `target/`; no source, schema or seed file changed. Nothing
  was committed or pushed.
- Timings are wall-clock on a shared machine; compare counts and exit codes across runs, not seconds.

Evidence logs (outside the repository):
`C:\Users\6fish\AppData\Local\Temp\postmerge-2026-12-15\gates.log`,
`keelbase-check-all.log`, `script-tests.log`, `gates-start.txt`.

## 7. Verdict

The merged tree is green on every gate that can run locally: 29/29 exit 0 with readings, zero red,
and the registry surface introduced by PR #11 reads exactly as declared (153 declared / 153 scanned,
0 unregistered, 0 stale). The 11 stack gates are the one declared gap, caused by the absent host, and
are recorded as not run under the brief's stop condition. The W50 `check:all` count is unchanged at
37/37; no new gate entry came with the merge.

---

# 合并后全量门禁核验 —— 2026-12-15

**结论：** 合并树在本机跑得动的门上全绿。40 道门中 29 道已跑（29 绿、0 红）；11 道 stack 门因无宿主未跑，
记为**未跑**而非通过。全量 exit **0**，墙钟 **365.5 秒**。KeelBase `check:all` 对照读数 **37/37**、exit 0。
未改任何源码、未提交、未推送。

## 一、现场 SHA 与时刻

| 时刻（+0800） | 事项 | 值 |
|---|---|---|
| 07:45:58 | 会话开始首次读取 | `HEAD = b9c3530addb4fdb7dc8ecf5e05923800401d9cee` |
| 07:47:00 | 另一会话推进共享检出 | `HEAD = ace70cc9550e4b44119dfa73d50c3d0996449602` |
| 07:49:52 | 门禁套件起跑 | `ace70cc955` |
| 07:55:58 | 套件结束（exit 0） | `ace70cc955`，未再移动 |
| 08:03:35 | 跑后复核 | `ace70cc955`，未再移动；工作树干净 |

首次读到的 SHA 在起跑前 **3 分钟** 已被取代。推进内容是 `b9c3530a..ace70cc955` 的四笔合并：
`491358b031`（请假审批改前快照）、`5846f57ca5`（消息标已读改前快照）、`ee7302c11e`（撤回改前快照）、
`ace70cc955`（联系人改名改前快照）—— 10 个文件、+333/−16。墙钟取自 `.git/logs/HEAD` 的 mtime 与 reflog，
不用提交日期（本机钩子会改写提交时间）。**以下读数全部属于 `ace70cc955`**；该参考点在整轮运行与显式复跑期间
稳定，唯一的树噪声是兄弟会话新写的未跟踪交接件。

## 二、仓库归属与命令

简报写的是 `npm run check:all`。**本仓没有 `package.json`**；`check:all` 是 KeelBase 的入口
（`node scripts/check-all.mjs`，37 道门），W50 的 `37/37` 基线就是该入口在 KeelBase `5999cf8d` 的读数。
KeelBase-Vue-Pro 的等价全量入口是 `node scripts/gates.mjs`（40 条）。两者都跑了：本仓入口作为合并树核验，
KeelBase 入口作为 W50 对照。

```bash
# 本仓全量门禁（合并树）
node scripts/gates.mjs

# 简报点名的门，显式跑
node scripts/check-ungoverned-tool-beans.mjs --whole-build

# PR #11 引入 / 改动的登记表相关检查
node scripts/check-ungoverned-tool-beans.mjs
node scripts/check-governance-registry.mjs
node scripts/check-governance-coverage.mjs --require-full
node --test scripts/boundary-page.test.mjs
node --test scripts/governance-registry.test.mjs
node --test scripts/check-ungoverned-tool-beans.test.mjs
node --test scripts/*.test.mjs

# W50 对照（KeelBase）
cd D:/Rain6fish/KeelBase && npm run check:all
```

运行时的前置：Node v24.22.2；JDK 25 在 `C:\Users\6fish\.keelbase\jdk25\jdk-25`，Maven 3.9.16；
UI 检出在 `target/yudao-ui-admin-vue3`，`vue`、`@vue/compiler-sfc`、`@vue/compiler-dom`、
`@babel/parser` 均可解析；宿主 jar 在 `yudao-server/target/yudao-server.jar`。缺失：运行中的栈
（`HOST_URL` 未设）与嵌入模型（只影响裸知识脚本）。

## 三、逐门读数 —— 本仓（`ace70cc955`）

29 道已跑，全部 exit 0；0 红；总计 365.5 秒。

| 门 | Exit | 耗时 |
|---|---|---|
| path-refs | 0 | 0.2 s |
| sql-aliases | 0 | 1.4 s |
| ungoverned-tool-beans | 0 | 1.2 s |
| ungoverned-tool-beans-whole-build | 0 | 1.9 s |
| governance-registry | 0 | 0.1 s |
| governance-coverage | 0 | 0.4 s |
| exempt-claims | 0 | 4.8 s |
| console-pages | 0 | 0.1 s |
| trigger-uniqueness | 0 | 0.2 s |
| seed-list | 0 | 0.1 s |
| admin-credential | 0 | 0.1 s |
| identity-matrix | 0 | 0.1 s |
| audit-reader-execution-guard | 0 | 0.1 s |
| audit-reader-write-controls | 0 | 0.2 s |
| effect-target-existence | 0 | 0.1 s |
| family-block | 0 | 0.1 s |
| ui-skin | 0 | 0.6 s |
| script-tests | 0 | 29.3 s |
| commit-order | 0 | 0.2 s |
| rendered-copy | 0 | 4.4 s |
| rendered-components | 0 | 1.5 s |
| rendered-copy-expressions | 0 | 9.9 s |
| rendered-copy-components | 0 | 6.4 s |
| generator-check | 0 | 20.4 s |
| generator-boundary | 0 | 8.9 s |
| governance-tests | 0 | 166.5 s |
| host-java-tests | 0 | 56.6 s |
| ai1-tests | 0 | 48.1 s |
| runtime-pin-bytes | 0 | 1.6 s |

运行器自身的汇总行：

```
[gates] 29 道已跑 · 29 绿 · 0 红 · 11 未跑/未核验（365.5s）
[gates] PASS — 跑得了的全绿；未跑与未核验的已逐条说明。
```

`script-tests`（整套 `scripts/*.test.mjs`）：**531 例、521 过、10 跳过、0 失败**，exit 0，27.2 秒。
`runtime-pin-bytes` exit 0，说明运行时读取发布库 `.sha1` 的网络通路可用。

## 四、登记表相关读数（PR #11 面）

| 检查 | 读数 | Exit | 耗时 |
|---|---|---|---|
| `check-ungoverned-tool-beans`（默认） | `153 declared / 153 scanned（32 module / 47 tool / 69 tool-bean / 5 published-tool）—— 0 unregistered, 0 stale, 0 allowlisted`；`no bean in our own sources hands tools to Spring AI（278 file(s) over 2 root(s)）`；`1 ok / 0 failed` | 0 | 3.1 s |
| `check-ungoverned-tool-beans --whole-build` | 同为 `153/153`；`whole build: 2 tool @Bean(s) over 7115 main-source file(s)`；两条均 `ALLOWED`（上游样例与受治理发布者）；`2 ok / 0 failed` | 0 | 冷跑 6.3 s（套件内 1.9 s） |
| `check-governance-registry` | `79 AI execution path(s) declared —— 32 module, 47 tool, 0 workflow, 0 scheduled-task（151 file(s)）`；`79 ok / 0 failed` | 0 | 0.3 s |
| `check-governance-coverage --require-full` | `239 services · seam 51 · tool-only 5 · gap 0 · exempt 183`；`the ledger matches the sources (gaps allowed)` | 0 | 0.5 s |
| `boundary-page.test.mjs` | 19 例、19 过、0 失败 | 0 | 0.3 s |
| `governance-registry.test.mjs` | 6 例、6 过、0 失败 | 0 | 0.7 s |
| `check-ungoverned-tool-beans.test.mjs` | 13 例、13 过、0 失败 | 0 | 1.4 s |

登记表文件本身：`conformance/ai-execution-paths.tsv` 共 **184 行 = 30 行注释/表头说明 + 154 行制表符行
（1 行列头 + 153 条登记）**。条目数是 **153**（32 module / 47 tool / 69 tool-bean / 5 published-tool）。
简报里的「184 行」是行数，不是条目数。

## 五、W50 基线对比与新增门归因

| 仪器 | W50（2026-12-14） | 本轮（2026-12-15） | 可比性 |
|---|---|---|---|
| KeelBase `check:all` | `37/37`、exit 0、72.5 s、在 `5999cf8d` | `37/37`、exit 0、236.0 s、在 `6149e924` | 门数与退出码可比；秒数不可比 —— 本机与兄弟会话共用、缓存是冷的。 |
| 本仓 `scripts/gates.mjs` | `0fce8c64` 上 40 条（W50 未跑该入口） | 40 条，29 跑 / 29 绿 / 11 未跑 | 条目清单一致。 |

**自 W50 起新增的门条目：零，且这是核对过的，不是假设。**

- KeelBase：`package.json`、`scripts/gate-coverage.mjs`、`scripts/check-all.mjs` 在
  `5999cf8d..6149e924` 上无改动；覆盖集合由这几份文件推出，故门数仍是 37。`5999cf8d` 是当前
  `6149e924` 的祖先。
- 本仓：`scripts/gates.mjs` 在 `0fce8c64..ace70cc955` 上无改动（`git diff --stat` 为空），
  40 条清单与 W50 钉住的是同一份。PR #11 **没有新增清单条目**。

PR #11 改的是既有 `ungoverned-tool-beans` 条目**内部的判据**，归因如下：

| 文件 | `0fce8c64..ace70cc955` 内的提交 |
|---|---|
| `conformance/ai-execution-paths.tsv`（新增） | `34434f38a0` —— `feat(governance): make the AI execution path registry the full set`（PR #11，合并于 `83534abd76`） |
| `scripts/check-ungoverned-tool-beans.mjs` | `34434f38a0`（登记表集合相等）、`9a50dd15c8`（按可赋值性识别 tool-provider bean）、`47f5eeb96e`（路线 B 发布者）、`f4222a0672`（外部 MCP 写扣下等人） |
| `scripts/check-ungoverned-tool-beans.test.mjs` | `34434f38a0`、`9a50dd15c8`、`47f5eeb96e`、`ad0621692e` 及其合并 `b5724f0f27`（看门测试不跑真构建全量） |

该门现在两个方向断言 `扫描集合 == 登记表 ∪ 白名单`：两个生产根里有、登记表无行 ⇒ `UNREGISTERED`；
登记表有行、源码无路径 ⇒ `STALE`；登记表缺失 ⇒ `REGISTRY-MISSING`。

## 六、失败、未跑与限度

- **红门：无。**
- **未跑（11 道，全为 `stack`）：** `conformance`、`conversation-titles`、`system-notice`、
  `infra-file`、`bpm-process-instance`、`bpm-task`、`bpm-process-copy`、`fms-read-seams`、
  `bypass-audit`、`mobile-boundaries`、`ai1-knowledge`。每一行的原因都是 `HOST_URL is not set`。
  运行器给的补法是起交接栈（`deploy/demo-ecs/`，再 `KEELBASE_JDK25=… bash scripts/run-server.sh`），
  并导出 `HOST_URL`、`PG_*`、`REDIS_*`。按简报的停止条件，这些记为**未跑**，不是通过。
- `conformance` stack 门（`scripts/ci/run-governance-gate.mjs`）在未跑之列，故本轮本地核验**不覆盖**
  栈侧治理运行。PR #11 交接件记录 `83534abd76` 上 CI 15/15 通过；那是 CI 证据，本会话未重读。
- `ai1-knowledge` 同时需要栈与嵌入提供方；仓里已有确定性 stub 包装脚本，缺的是宿主。
- KeelBase 对照跑在**脏工作树**上：4 个已跟踪文件被改（`CLAUDE.md`、`docs/cross-platform-matrix.md`、
  `nginx.conf`、`nginx.https.conf`）加 4 个未跟踪文件，均属其它会话。`37/37` 是「现场这棵树」的读数，
  不是干净 `6149e924` 检出的读数。本仓的已跟踪树在跑前跑后都干净。
- Maven 门在 `target/` 下写了构建产物；未改源码、schema 或种子。未提交、未推送。
- 耗时是共享机器上的墙钟；跨轮比较请看门数与退出码，不要比秒数。

证据日志（仓外）：
`C:\Users\6fish\AppData\Local\Temp\postmerge-2026-12-15\gates.log`、
`keelbase-check-all.log`、`script-tests.log`、`gates-start.txt`。

## 七、判定

合并树在本机能跑的门上全绿：29/29 exit 0 且有读数、0 红；PR #11 引入的登记表面读数与声明完全一致
（153 declared / 153 scanned，0 unregistered，0 stale）。唯一的声明缺口是 11 道 stack 门，原因是宿主缺失，
按简报的停止条件记为未跑。W50 的 `check:all` 门数维持 37/37；合并未带来新的门条目。
