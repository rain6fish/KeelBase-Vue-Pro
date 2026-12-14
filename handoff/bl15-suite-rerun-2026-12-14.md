# BL-15 — suite rerun at the current tip / 当前尖端复跑两套测试（2026-12-14）

Status: PASS — both suites green, 0 failures, 0 errors.
状态：PASS —— 两套件全绿，0 失败、0 错误。

---

## English

### Verdict

Both BL-15 suites pass at the pinned tree: the Java governance package runs **762 tests / 0 failures /
0 errors / 3 skipped**, and the ai1 module runs **214 / 0 / 0 / 3**. Both Maven invocations exited 0
with `BUILD SUCCESS`. No Docker container was needed for either suite; nothing was blocked.

### Pinned reading

- Repository: `D:/Rain6fish/KeelBase-Vue-Pro` (host checkout).
- Tree content: `760e2ee12c39bc81637e08c6190143ffc782ca9b`.
- Commits carrying that tree: `1b83ce4dcfd73ceff115db5c176e16850533e424` (the commit the rerun worktree
  was detached at, `2026-12-14 13:11:16 +0800`) and `47f5eeb96eea24472678aadc187d27f0341bf213` (the
  later commit on local `main`, `2026-12-14 23:40:16 +0800`). `git diff 1b83ce4d 47f5eeb9` is empty and
  both resolve to the same tree, so the reading applies to the current tip's content either way.
- Rerun worktree: `D:/Rain6fish/tmp/bl15-rerun-1b83ce4d` (detached, clean), pinned at
  `2026-12-14T05:13:43Z`; post-run check at `2026-12-14T05:26:03Z` still `1b83ce4d`, clean. The worktree
  was removed after the run.
- JDK: **Temurin 25.0.5.1+2** (`openjdk version "25.0.5.1" 2026-11-17 LTS`), runtime
  `C:\Users\6fish\.keelbase\jdk25\jdk-25`, resolved per command by `scripts/jdk25.sh`. The machine
  default (**Temurin 17.0.20.1**) was left unchanged. Maven: Apache Maven 3.9.16.
- OS: Windows 11 (MINGW64_NT-10.0-26300); Docker 29.10.1 present but unused.

### Three repositories (local HEAD and remote main)

Remote tips read at `2026-12-14T04:55:33Z` and re-read at `2026-12-14T05:26:22Z` — identical both times.

| Repo | Local HEAD @ 05:26Z | Remote `main` (gitee / github) | Note |
| --- | --- | --- | --- |
| KeelBase | `7a83f9a9825bd0f43e2742d191063ec0c16d00cc` | `5999cf8d363a7983bc46ff619744c2414605bb29` / same | local ahead; unchanged remote |
| KeelBase4J | `732e3b36310b86c24cc9cd5bb36331645fa2945f` | `01cbc6b44cc85bba1b22c44ed00a3652590af152` / same | local ahead; unchanged remote |
| KeelBase-Vue-Pro | `47f5eeb96eea24472678aadc187d27f0341bf213` | `0fce8c64baf0a0f16fa44c3f401c17fc455c3eb0` / same | local ahead by the commits listed above |

Local tips moved while this session ran (several sessions share the machine): KeelBase `1dcd34c0` →
`7a83f9a9`; Vue-Pro `d877f30d` → `1b83ce4d` → `47f5eeb9`. Remote tips did not move. Both suites live in
KeelBase-Vue-Pro, so only its tree was pinned for the rerun.

### Readings

| Suite | Selector | Module | Tests | Failures | Errors | Skipped | Exit | Wall | Log |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| Java governance | `cn.iocoder.yudao.server.keelbase.*Test` | `yudao-server` (with `-am`) | **762** | **0** | **0** | **3** | **0** | 10 m 05 s | `java-governance-tests.log` |
| ai1 | `cn.iocoder.yudao.module.ai1.**.*Test` | `yudao-module-ai1-springai` (with `-am`) | **214** | **0** | **0** | **3** | **0** | 1 m 25 s | `java-ai1-tests.log` |

Governance run window: `05:13:46Z`–`05:24:02Z`; ai1 run window: `05:24:19Z`–`05:25:55Z`.
Per-class counts are in `governance-classes.csv` (97 classes) and `ai1-classes.csv` (24 classes).

### Why the governance suite reads 762, not 749

The 2026-12-11 baseline (`8c37a1df`) read 749/0/3. The 13 extra tests all come from test files added or
extended after that SHA; the module selection is unchanged. Per-class delta:

| Test class | 12-11 | 12-14 | Delta |
| --- | ---: | ---: | ---: |
| `CrmCustomerToolsTest` | 7 | 8 | +1 |
| `YudaoChatToolGovernorTest` | 8 | 10 | +2 |
| `YudaoMcpAuthGateTest` | 32 | 34 | +2 |
| `YudaoMcpGovernanceDeclarationGuardTest` | 8 | 10 | +2 |
| `YudaoMcpGovernedToolsTest` | — | 6 | +6 |
| **Total** | **749** | **762** | **+13** |

The ai1 module is still exactly 214; its test sources did not change in that range.

### Skipped tests (all by design, none failing)

- Governance, 3 skips — `FlywayBaselineGuardPostgresTest`, which needs a real PostgreSQL via
  `KEELBASE_PREFLIGHT_PG_URL` (not supplied): `classifiesRealPostgresSchemas`,
  `theStrategyLetsAFreshSchemaMigrate`, `theStrategyRefusesALegacySchemaAndAppliesTheRestAfterTheBaselineRowMoves`.
- ai1, 3 skips — two `@Disabled` integration classes that need a live Redis:
  `Ai1RedisBlockingReadIntegrationTest#testIdleBlockingReads` (1) and
  `Ai1SessionTaskRecoveryIntegrationTest#testReclaim_activeWorkerIsNotRegenerated`,
  `#testReclaim_stoppedWorkerKeepsPartialResult` (2).

### Exact commands (run from the pinned worktree, Git Bash)

```bash
bash scripts/jdk25.sh mvn -B -ntp -pl yudao-server -am verify '-Dtest=cn.iocoder.yudao.server.keelbase.*Test' -Dsurefire.failIfNoSpecifiedTests=false
bash scripts/jdk25.sh mvn -B -ntp -pl yudao-module-ai1-springai -am verify '-Dtest=cn.iocoder.yudao.module.ai1.**.*Test' -Dsurefire.failIfNoSpecifiedTests=false
```

Deviation from the in-repo gate list, stated plainly: `scripts/gates.mjs` runs these two suites with
`mvn … test` (and the ai1 gate without `-am`, after a separate `install`). BL-15's acceptance criterion
names `mvn verify`, so this rerun used `verify` with the same `-Dtest` selectors; the project declares no
failsafe integration tests, so `verify` adds only packaging on top of the same surefire run. `-am` was
added to the ai1 command (plus `-Dsurefire.failIfNoSpecifiedTests=false`) so both suites compile from the
pinned source instead of resolving sibling modules from a shared `~/.m2` that other sessions also write.

### Reproducibility and evidence

Evidence directory: `D:/Rain6fish/handoff/bl15-suite-rerun-2026-12-14-evidence/`

- `pinned-environment.txt`, `pinned-post-run.txt` — SHA, date, cleanliness, JDK/Maven.
- `java-governance-tests.log`, `java-ai1-tests.log` — full Maven output.
- `governance-run.txt`, `ai1-run.txt` — start/end UTC and exit code.
- `governance-classes.csv`, `ai1-classes.csv` — per-class `class,tests,failures,errors,skipped`.

One caveat, recorded for honesty: the first attempt ran in the primary checkout starting at
`d877f30d`, and another session advanced that checkout to `1b83ce4d` while the build was running. Its
logs are archived under `attempt1-unpinned/` and are **not** the cited reading; that attempt happened to
produce the same counts (762/0/0/3 and 214/0/0/3), but the tree was not pinned. The reading above is the
clean rerun in the detached worktree.

Constraints honoured: no source edits, no commits, no pushes; the primary checkout was left as found
(only other sessions' untracked hand-off files); the temporary worktree was removed after the run.

---

## 中文

### 结论

BL-15 两套件在钉住的树上全部通过：Java 治理包 **762 例 / 0 失败 / 0 错误 / 3 跳过**，ai1 模块
**214 / 0 / 0 / 3**。两次 Maven 调用均 exit 0、`BUILD SUCCESS`。两套件都不需要 Docker 容器，无阻塞项。

### 钉住的读数

- 仓库：`D:/Rain6fish/KeelBase-Vue-Pro`（宿主检出）。
- 树内容：`760e2ee12c39bc81637e08c6190143ffc782ca9b`。
- 承载该树的提交：`1b83ce4dcfd73ceff115db5c176e16850533e424`（复跑工作树 detach 的提交，
  `2026-12-14 13:11:16 +0800`）与 `47f5eeb96eea24472678aadc187d27f0341bf213`（此后本地 `main` 上的提交，
  `2026-12-14 23:40:16 +0800`）。`git diff 1b83ce4d 47f5eeb9` 为空、两者树哈希相同，故本读数对当前尖端内容成立。
- 复跑工作树：`D:/Rain6fish/tmp/bl15-rerun-1b83ce4d`（detached、干净），于 `2026-12-14T05:13:43Z` 钉住；
  `2026-12-14T05:26:03Z` 复核仍为 `1b83ce4d`、干净。跑完已移除该工作树。
- JDK：**Temurin 25.0.5.1+2**（`openjdk version "25.0.5.1" 2026-11-17 LTS`），runtime
  `C:\Users\6fish\.keelbase\jdk25\jdk-25`，由 `scripts/jdk25.sh` 按命令解析。机器默认
  （**Temurin 17.0.20.1**）未改动。Maven：Apache Maven 3.9.16。
- 系统：Windows 11（MINGW64_NT-10.0-26300）；Docker 29.10.1 存在但未使用。

### 三仓（本地 HEAD 与远端 main）

远端尖端于 `2026-12-14T04:55:33Z` 首读、`2026-12-14T05:26:22Z` 复读，两次一致。

| 仓 | 本地 HEAD @ 05:26Z | 远端 `main`（gitee / github） | 备注 |
| --- | --- | --- | --- |
| KeelBase | `7a83f9a9825bd0f43e2742d191063ec0c16d00cc` | `5999cf8d363a7983bc46ff619744c2414605bb29` / 相同 | 本地领先；远端未动 |
| KeelBase4J | `732e3b36310b86c24cc9cd5bb36331645fa2945f` | `01cbc6b44cc85bba1b22c44ed00a3652590af152` / 相同 | 本地领先；远端未动 |
| KeelBase-Vue-Pro | `47f5eeb96eea24472678aadc187d27f0341bf213` | `0fce8c64baf0a0f16fa44c3f401c17fc455c3eb0` / 相同 | 本地领先上述提交 |

本会话运行期间本地尖端在动（多个会话共用本机）：KeelBase `1dcd34c0` → `7a83f9a9`；Vue-Pro
`d877f30d` → `1b83ce4d` → `47f5eeb9`。远端尖端未动。两套件都在 KeelBase-Vue-Pro，故只钉该仓的树。

### 读数

| 套件 | 选择器 | 模块 | 例数 | 失败 | 错误 | 跳过 | 退出码 | 墙钟 | 日志 |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| Java 治理 | `cn.iocoder.yudao.server.keelbase.*Test` | `yudao-server`（带 `-am`） | **762** | **0** | **0** | **3** | **0** | 10 分 05 秒 | `java-governance-tests.log` |
| ai1 | `cn.iocoder.yudao.module.ai1.**.*Test` | `yudao-module-ai1-springai`（带 `-am`） | **214** | **0** | **0** | **3** | **0** | 1 分 25 秒 | `java-ai1-tests.log` |

治理包运行窗：`05:13:46Z`–`05:24:02Z`；ai1 运行窗：`05:24:19Z`–`05:25:55Z`。逐类例数见
`governance-classes.csv`（97 个类）与 `ai1-classes.csv`（24 个类）。

### 治理包为什么是 762 而不是 749

2026-12-11 基线（`8c37a1df`）读数为 749/0/3。多出的 13 例全部来自该 SHA 之后新增或扩写的测试文件，
模块选择范围未变。逐类增量：

| 测试类 | 12-11 | 12-14 | 增量 |
| --- | ---: | ---: | ---: |
| `CrmCustomerToolsTest` | 7 | 8 | +1 |
| `YudaoChatToolGovernorTest` | 8 | 10 | +2 |
| `YudaoMcpAuthGateTest` | 32 | 34 | +2 |
| `YudaoMcpGovernanceDeclarationGuardTest` | 8 | 10 | +2 |
| `YudaoMcpGovernedToolsTest` | — | 6 | +6 |
| **合计** | **749** | **762** | **+13** |

ai1 模块仍是 214；该区间内其测试源码未变。

### 跳过项（均为设计内，不是失败）

- 治理包 3 条 —— `FlywayBaselineGuardPostgresTest`，需经 `KEELBASE_PREFLIGHT_PG_URL` 连真实 PostgreSQL
  （本轮未提供）：`classifiesRealPostgresSchemas`、`theStrategyLetsAFreshSchemaMigrate`、
  `theStrategyRefusesALegacySchemaAndAppliesTheRestAfterTheBaselineRowMoves`。
- ai1 3 条 —— 两个 `@Disabled` 的集成类，需活的 Redis：`Ai1RedisBlockingReadIntegrationTest#testIdleBlockingReads`
  （1 条），以及 `Ai1SessionTaskRecoveryIntegrationTest#testReclaim_activeWorkerIsNotRegenerated`、
  `#testReclaim_stoppedWorkerKeepsPartialResult`（2 条）。

### 原样命令（在钉住的工作树内、Git Bash 下执行）

```bash
bash scripts/jdk25.sh mvn -B -ntp -pl yudao-server -am verify '-Dtest=cn.iocoder.yudao.server.keelbase.*Test' -Dsurefire.failIfNoSpecifiedTests=false
bash scripts/jdk25.sh mvn -B -ntp -pl yudao-module-ai1-springai -am verify '-Dtest=cn.iocoder.yudao.module.ai1.**.*Test' -Dsurefire.failIfNoSpecifiedTests=false
```

与仓内门禁清单的差异，如实写明：`scripts/gates.mjs` 跑这两套用的是 `mvn … test`（且 ai1 门不带 `-am`，
另有一次 `install` 前置）。BL-15 的验收判据写的是 `mvn verify`，故本次改用 `verify`、`-Dtest` 选择器保持不变；
本项目没有声明 failsafe 集成测试，`verify` 只是在同一 surefire 运行之上多了打包。ai1 命令加了 `-am`
（连同 `-Dsurefire.failIfNoSpecifiedTests=false`），让两套都从钉住的源码编译，而不是从其它会话也在写的
共享 `~/.m2` 里解析兄弟模块。

### 可复现性与证据

证据目录：`D:/Rain6fish/handoff/bl15-suite-rerun-2026-12-14-evidence/`

- `pinned-environment.txt`、`pinned-post-run.txt` —— SHA、时刻、洁净度、JDK/Maven。
- `java-governance-tests.log`、`java-ai1-tests.log` —— 完整 Maven 输出。
- `governance-run.txt`、`ai1-run.txt` —— 起止 UTC 与退出码。
- `governance-classes.csv`、`ai1-classes.csv` —— 逐类 `class,tests,failures,errors,skipped`。

一条如实记录的保留项：第一次尝试在主检出上从 `d877f30d` 起跑，构建期间另一会话把该检出推进到
`1b83ce4d`。其日志归档在 `attempt1-unpinned/`，**不是**本文引用的读数；那次读数碰巧同为 762/0/0/3 与
214/0/0/3，但树没有钉住。上面引用的是 detached 工作树里的干净复跑。

已遵守约束：未改源码、未提交、未推送；主检出保持原样（只有其它会话的未跟踪交接件）；临时工作树跑完已移除。
