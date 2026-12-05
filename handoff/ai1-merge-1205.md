# AI1 local merge into main — 2026-12-05 / AI1 本地分支合入 main —— 2026-12-05

**Status.** Executed 2026-12-05 in the worktree `.claude/worktrees/delivery-merge-main-1204`, checked out
on `main` at `8d124f238c` (identical to `origin/main`). Seven local branches were merged with
`git merge --no-ff` in the order below; every step ended in `git diff --check` clean. Nothing was pushed,
tagged, deleted, stashed or reset. The main checkout `D:/Rain6fish/KeelBase-Vue-Pro` (on
`ai1-embedding-setup-1203`, with untracked and modified files) was not touched. The merge series ends at
`1021191140`; this record is committed on top as `fcc825715b`. Neither commit is pushed: the push is
deliberately left to the owner's scheduled task.

---

# English

## 1. Branches merged and merge commits

| # | Branch | Branch tip | Merge commit | Content |
|---|---|---|---|---|
| 1 | `ai1-embedding-main-1204` | `0e4920c53a` | `88eda9c344` | `scripts/seed-ai1-embedding-model.mjs` (+197) |
| 2 | `claude/ai1-assembly-1204` | `2a6b2e987c` | `17a2b11a8c` | 13 files: env-driven embedding assembly, idempotent console-assistant binding, 13 new tests, docs |
| 3 | `ai1-empty-state-1204` | `60be3970ab` | `9b29cf632a` | host patch 0010, source-level test, handoff |
| 4 | `claude/ai1-knowledge-gate-1204` | `cfd92c3e6f` | `545615842f` | knowledge scenario gate, tenant-B suite, `ORDER` line, tests |
| 5 | `claude/ai1-tenant-b-1204` | `f8616bbf32` | `fb4c2325c4` | handoff only (its two scripts arrived identically in step 4) |
| 6 | `claude/gates-knowledge-1204` | `36380b4e57` | `2624a1ca67` | `scripts/gates.mjs` + `gates.test.mjs` wiring, its handoff |
| 7 | `claude/vuepro-inflight-1204` | `f3cc45e0fb` | `1021191140` | 12 handoff records, files only |

`ai1-embedding-setup-1203` was **not** merged: its unique content is the same seed script, and the
empty-state handoff records `git patch-id --stable` equality with content already on the remote.

## 2. Conflicts and how they were resolved

One conflict, in step 2:

- `scripts/seed-ai1-embedding-model.mjs` — **add/add**. Step 1 introduced the 197-line script; the
  assembly branch carries the same script plus the optional `AI1_EMBEDDING_DIMENSIONS` check. `diff`
  between the two sides shows **only additions** on the assembly side (the comment block, the
  `EXPECTED_DIMENSIONS` guard that stops before login and before any write, and the
  `expectedDimensions` reading). Resolution: take the assembly side verbatim
  (`git checkout --theirs`), which keeps the dimension check as the brief required. `node --check`
  passed before committing the merge.

No other conflict occurred. Steps 4–6 overlapped on files but the overlapping content was already
identical or the merged version was a strict superset (see §3), so `ort` merged them cleanly.

## 3. Duplicate and overlapping content

- **Tenant-B scripts (`run-ai1-tenant-b-scenarios.mjs`, `.test.mjs`).** Blobs on
  `claude/ai1-tenant-b-1204` and on `claude/ai1-knowledge-gate-1204` are identical
  (`d9a7cca26a` / `0f1117a3ff`); the step-4 branch had already brought them in. A `git merge-tree`
  preview confirmed step 5 adds exactly one file, `handoff/ai1-tenant-b-1204.md`. The branch was merged
  for that unique record; no script content was duplicated.
- **`claude/gates-knowledge-1204`.** Its commit `7e24a65a7b` (the knowledge scenario gate) is the same
  commit already merged in step 4; its own commit `36380b4e57` adds the `gates.mjs` entry and tests.
  The merge brought only `scripts/gates.mjs`, `scripts/gates.test.mjs` and
  `handoff/gates-knowledge-1204.md` (verified with `git merge-tree` before merging). The branch's older
  `run-all-scenarios.sh` (without the tenant-B line) and older `handoff/ai1-knowledge-gate-1204.md`
  (without the 64-line tenant-B readings) were correctly superseded by the step-4 versions; a diff
  against the branch shows the merged versions are strict supersets (+1 line and +64 lines).
- **Handoff records.** Step 7's 12 files land as records only; no product code.

## 4. Test readings

All commands were run in the merge worktree on 2026-12-05.

| Check | Command | Reading |
|---|---|---|
| CI-equivalent script suite (Linux CI's job) | `node --test $(ls scripts/*.test.mjs \| grep -Ev "^(scripts/rendered-copy-expressions.test.mjs\|scripts/rendered-copy-components.test.mjs)$")` | **430 tests · 429 pass · 1 fail · 0 skipped · 0 todo** (23.5 s) |
| Seed script tests | `node --test scripts/seed-ai1-embedding-model.test.mjs` | 5 / 5 pass |
| Binding tests | `node --test scripts/bind-ai1-console-assistant-kb.test.mjs` | 8 / 8 pass |
| Empty-state test | `node --test scripts/ai1-knowledge-empty-state.test.mjs` | 5 / 6 pass, **1 fail (environment, see below)** |
| Tenant-B classifier tests | `node --test scripts/run-ai1-tenant-b-scenarios.test.mjs` | 6 / 6 pass |
| Scenario-order tests | `node --test scripts/run-all-scenarios.test.mjs` | 2 / 2 pass |
| Gates tests | `node --test scripts/gates.test.mjs` | 26 / 26 pass |
| Syntax, changed `.mjs` (11 files) | `node --check` | all OK |
| Syntax, changed `.sh` (2 files) | `bash -n` | both OK |
| Seed-manifest gate | `node scripts/check-seed-list.mjs` | 25 load · 2 separate · 10 skip; every SQL file classified; exit 0 |
| Path-reference gate | `node scripts/check-path-refs.mjs` | 1103 references over 322 files, 3 declared elsewhere; exit 0 |
| Commit-message-order gate | `node scripts/check-commit-order.mjs --base 8d124f238c` | 0 violations, 0 warnings over 16 commits (7 without body prose); exit 0 |
| Gate manifest | `node scripts/gates.mjs --list` | 39 gates; `ai1-knowledge` present at line 39 |

### The one failure is a checkout line-ending artifact, not a merge defect

`scripts/ai1-knowledge-empty-state.test.mjs:48` asserts the patch headers are exactly
`--- a/...` / `+++ b/...`. On this machine the global setting `core.autocrlf=true` checks the `.patch`
file out with CRLF, so `readFileSync` sees a trailing `\r` on those lines and the assertion fails. The
committed blob has no CR (`git show HEAD:...patch | grep -c $'\r'` → 0), the blob is byte-identical to
the branch tip's (`0548e55056`), and the same assertion over the blob content returns the expected
LF-only headers. CI runs on Ubuntu, where the checkout is LF, so this test passes there. No repository
file was changed to work around it; it is recorded here as an environment reading.

## 5. Not run, and why

- **The two UI-dependent tests** (`rendered-copy-expressions.test.mjs`, `rendered-copy-components.test.mjs`)
  — CI excludes them from this job by design; they need a laid-down UI checkout with `node_modules` and
  run in the `rendered-copy` job.
- **Real-stack scenario gates and e2e** — the knowledge gate's green path, the tenant-B suite against a
  live host, and the five real-stack gates need a running stack; the knowledge gate additionally needs
  an embedding endpoint. `scripts/gates.mjs` marks `ai1-knowledge` as `LOCAL_ONLY` for that reason.
- **`run-server.sh` orchestration against a real JVM** and the **host UI build/visual check** — no jar in
  this worktree and no browser build was taken.
- **Patch 0010 applying on the patched checkout** — requires `target/yudao-ui-admin-vue3`; the branch's
  own handoff records a clean `git apply --check` there on 2026-12-04.
- **A full `node scripts/gates.mjs` run** — it would pull in the Maven and UI gates; the suite above
  covers the JavaScript gates that can run without a stack.

## 6. Still manual

1. **Push.** Local `main` is at `fcc825715b` (the merge series ends at `1021191140`); nothing is pushed.
   The owner's scheduled task at 19:05 does it.
2. **Real-stack verification.** Set `AI1_EMBEDDING_*` (and a host) and run
   `node scripts/run-ai1-knowledge-scenarios.mjs` and `node scripts/run-ai1-tenant-b-scenarios.mjs`
   against the stack to obtain the green-path readings the unit tests cannot give.
3. **Host UI.** Rebuild with `scripts/build-host-ui.sh` so patch 0010 is applied, then check the
   empty-state guidance in a browser.
4. **Windows local runs** of `ai1-knowledge-empty-state.test.mjs` stay red under `core.autocrlf=true`.
   If a local green is wanted, run with `core.autocrlf=false` or add a `.gitattributes` rule for
   `.patch` files; neither was done here.

---

# 中文

**状态。** 2026-12-05 执行于工作树 `.claude/worktrees/delivery-merge-main-1204`，检出 `main` 起点
`8d124f238c`（与 `origin/main` 相同）。按下列顺序用 `git merge --no-ff` 合入七个本地分支；每一步之后
`git diff --check` 均干净。未推送、未打 tag、未删分支或工作树、未 stash、未 reset。主检出
`D:/Rain6fish/KeelBase-Vue-Pro`（在 `ai1-embedding-setup-1203` 上，带未跟踪与修改文件）未动。合并序列止于
`1021191140`，本记录在其上提交为 `fcc825715b`；两者均未推送，推送按约定留给用户的定时任务。

## 一、合并了哪些分支与合并提交

| # | 分支 | 分支尖端 | 合并提交 | 内容 |
|---|---|---|---|---|
| 1 | `ai1-embedding-main-1204` | `0e4920c53a` | `88eda9c344` | `scripts/seed-ai1-embedding-model.mjs`（+197 行） |
| 2 | `claude/ai1-assembly-1204` | `2a6b2e987c` | `17a2b11a8c` | 13 个文件：按环境变量装配嵌入、助手绑定幂等、13 条新测试、文档 |
| 3 | `ai1-empty-state-1204` | `60be3970ab` | `9b29cf632a` | 宿主补丁 0010、源码级测试、交接件 |
| 4 | `claude/ai1-knowledge-gate-1204` | `cfd92c3e6f` | `545615842f` | 知识库场景门、tenant-B 套件、`ORDER` 一行、测试 |
| 5 | `claude/ai1-tenant-b-1204` | `f8616bbf32` | `fb4c2325c4` | 仅交接件（两条脚本已由第 4 步原样带入） |
| 6 | `claude/gates-knowledge-1204` | `36380b4e57` | `2624a1ca67` | `scripts/gates.mjs` + `gates.test.mjs` 接线、其交接件 |
| 7 | `claude/vuepro-inflight-1204` | `f3cc45e0fb` | `1021191140` | 12 份交接记录，纯文件 |

**未合** `ai1-embedding-setup-1203`：其独有内容就是同一个 seed 脚本；空态交接件记录了它与远端已有内容的
`git patch-id --stable` 等价。

## 二、冲突与解决

仅第 2 步一处冲突：

- `scripts/seed-ai1-embedding-model.mjs` —— **add/add**。第 1 步引入 197 行脚本；装配分支带同一脚本，
  外加可选的 `AI1_EMBEDDING_DIMENSIONS` 校验。两侧 `diff` 显示装配侧**只有新增**（注释块、登录前且写库前
  就停下的 `EXPECTED_DIMENSIONS` 守卫、`expectedDimensions` 读数）。解决：原样取装配侧
  （`git checkout --theirs`），保留简报要求的维度校验三行。提交合并前 `node --check` 通过。

其余无冲突。第 4–6 步在文件上有重叠，但重叠内容要么已完全相同，要么合并后版本是严格超集（见第三节），
`ort` 干净合入。

## 三、重复与重叠内容

- **tenant-B 脚本（`run-ai1-tenant-b-scenarios.mjs`、`.test.mjs`）。** `claude/ai1-tenant-b-1204` 与
  `claude/ai1-knowledge-gate-1204` 上的 blob 完全相同（`d9a7cca26a` / `0f1117a3ff`），第 4 步已带入。
  `git merge-tree` 预演确认第 5 步只新增一个文件 `handoff/ai1-tenant-b-1204.md`。该分支为这份独有记录而合，
  脚本内容没有重复。
- **`claude/gates-knowledge-1204`。** 其提交 `7e24a65a7b`（知识库场景门）就是第 4 步已合入的同一提交；
  它自己的 `36380b4e57` 新增 `gates.mjs` 条目与测试。合并只带入 `scripts/gates.mjs`、
  `scripts/gates.test.mjs`、`handoff/gates-knowledge-1204.md`（合并前用 `git merge-tree` 核实）。该分支较旧的
  `run-all-scenarios.sh`（缺 tenant-B 一行）与较旧的 `handoff/ai1-knowledge-gate-1204.md`（缺 64 行 tenant-B
  读数）被第 4 步版本正确取代；对分支做 diff 显示合并后版本是严格超集（+1 行、+64 行）。
- **交接记录。** 第 7 步 12 个文件仅作记录落盘，无产品代码。

## 四、测试读数

以下命令均在合并工作树、2026-12-05 跑出。

| 检查 | 命令 | 读数 |
|---|---|---|
| CI 等价脚本套件（Linux CI 的 job） | `node --test $(ls scripts/*.test.mjs \| grep -Ev "^(scripts/rendered-copy-expressions.test.mjs\|scripts/rendered-copy-components.test.mjs)$")` | **430 例 · 429 过 · 1 败 · 0 跳过 · 0 待办**（23.5 秒） |
| seed 脚本测试 | `node --test scripts/seed-ai1-embedding-model.test.mjs` | 5 / 5 过 |
| 绑定测试 | `node --test scripts/bind-ai1-console-assistant-kb.test.mjs` | 8 / 8 过 |
| 空态测试 | `node --test scripts/ai1-knowledge-empty-state.test.mjs` | 5 / 6 过，**1 败（环境，见下）** |
| tenant-B 分类器测试 | `node --test scripts/run-ai1-tenant-b-scenarios.test.mjs` | 6 / 6 过 |
| 场景顺序测试 | `node --test scripts/run-all-scenarios.test.mjs` | 2 / 2 过 |
| 门禁测试 | `node --test scripts/gates.test.mjs` | 26 / 26 过 |
| 改动的 `.mjs` 语法（11 个） | `node --check` | 全过 |
| 改动的 `.sh` 语法（2 个） | `bash -n` | 全过 |
| 种子清单门 | `node scripts/check-seed-list.mjs` | 25 装载 · 2 分离 · 10 跳过；每份 SQL 已归类；退 0 |
| 路径引用门 | `node scripts/check-path-refs.mjs` | 1103 处引用、322 个文件、3 处声明在他处；退 0 |
| 提交信息顺序门 | `node scripts/check-commit-order.mjs --base 8d124f238c` | 16 个提交 0 违规 0 警告（7 个无正文）；退 0 |
| 门禁清单 | `node scripts/gates.mjs --list` | 39 道；`ai1-knowledge` 在第 39 行 |

### 唯一的失败是检出（工作树）的行尾，不是合并缺陷

`scripts/ai1-knowledge-empty-state.test.mjs:48` 断言补丁头恰为 `--- a/...` / `+++ b/...`。本机全局
`core.autocrlf=true` 把 `.patch` 检出成 CRLF，`readFileSync` 读到行尾多一个 `\r`，断言因此失败。提交的
blob 不含 CR（`git show HEAD:...patch | grep -c $'\r'` → 0），与分支尖端 blob 逐字节相同
（`0548e55056`），对 blob 内容跑同一条断言得到预期的纯 LF 头。CI 在 Ubuntu 上检出为 LF，该测试在 CI 通过。
未改任何仓内文件来绕过；此处按环境读数记录。

## 五、没跑的部分及原因

- **两个依赖界面的测试**（`rendered-copy-expressions.test.mjs`、`rendered-copy-components.test.mjs`）——
  CI 按设计从本 job 排除；它们要一份铺好且带 `node_modules` 的界面检出，在 `rendered-copy` job 跑。
- **真栈场景门与 e2e** —— 知识门绿路径、tenant-B 套件对活宿主、五道真栈门都要起栈；知识门另需嵌入端点。
  `scripts/gates.mjs` 因此把 `ai1-knowledge` 标为 `LOCAL_ONLY`。
- **`run-server.sh` 对真 JVM 的编排**与**宿主界面构建/视觉检查** —— 本工作树没有 jar，也未做浏览器构建。
- **补丁 0010 在打过补丁的检出上应用** —— 需要 `target/yudao-ui-admin-vue3`；该分支自己的交接件记录
  2026-12-04 在那里 `git apply --check` 干净。
- **全量 `node scripts/gates.mjs`** —— 会带上 Maven 与界面门禁；上面的套件覆盖了不需要起栈的 JavaScript 门。

## 六、仍需人工

1. **推送。** 本地 `main` 在 `fcc825715b`（合并序列止于 `1021191140`），尚未推送；用户 19:05 的定时任务负责推。
2. **真栈验证。** 配置 `AI1_EMBEDDING_*`（与一个宿主），对栈跑
   `node scripts/run-ai1-knowledge-scenarios.mjs` 与 `node scripts/run-ai1-tenant-b-scenarios.mjs`，取得
   单测给不出的绿路径读数。
3. **宿主界面。** 用 `scripts/build-host-ui.sh` 重建以应用补丁 0010，再在浏览器里检查空态引导。
4. **Windows 本机运行**在 `core.autocrlf=true` 下 `ai1-knowledge-empty-state.test.mjs` 仍会红。若要本机
   绿，可用 `core.autocrlf=false` 运行，或为 `.patch` 加一条 `.gitattributes` 规则；本次两者都未做。
