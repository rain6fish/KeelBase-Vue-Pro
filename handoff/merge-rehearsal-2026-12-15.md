# Merge rehearsal — field-by-field registry branch / 登记表逐字段比对分支合并预演

## Part 1 — English

### Scope and stop conditions

- No merge, no push, no change to the primary checkout's worktree. The trial ran in a temporary
  worktree (`git worktree add --detach … main`) and that worktree was removed at the end
  (`git worktree remove --force`, `git worktree prune`, temp files deleted).
- The stop condition — "the rehearsal needs a change to main" — was not triggered: the conflict
  is resolvable entirely inside the merge result.

### Site record

- Branch `claude/affectionate-almeida-a24847` = `52c5ff2971`, a **single commit** on merge-base
  `38bb5f245a`.
- main at the start of the rehearsal: `f09115fcb0`. main **moved while the rehearsal ran** — other
  sessions commit and amend on the shared checkout (`git reflog show main` showed
  `f09115fcb0` → `57416b13ca` → `e50a490b03` → `e9275ab9d0`, the last one an amend). The rehearsal
  was re-run against `e9275ab9d0`, the tip at trial time; every reading below is from that tip.
  An earlier `merge-tree` against `f09115fcb0` produced the same single conflict, so the result is
  stable across the moving tip.
- main's cumulative diff since the merge-base overlaps the branch in exactly two files:
  `conformance/ai-execution-paths.tsv` (three posture cells → `partially-governed`, plus a header
  rule) and `scripts/check-ungoverned-tool-beans.mjs` (four `sources` lines).

Commands and output, as run:

```
$ git merge-tree --write-tree --name-only main claude/affectionate-almeida-a24847
88d9e855b6efa9fbbbb6f7638821e21d2f5595c7
scripts/check-ungoverned-tool-beans.mjs

Auto-merging conformance/ai-execution-paths.tsv
Auto-merging scripts/check-ungoverned-tool-beans.mjs
CONFLICT (content): Merge conflict in scripts/check-ungoverned-tool-beans.mjs
exit 1
```

```
$ git worktree add --detach <temp> main
$ cd <temp> && git merge --no-commit --no-ff claude/affectionate-almeida-a24847
Auto-merging conformance/ai-execution-paths.tsv
Auto-merging scripts/check-ungoverned-tool-beans.mjs
CONFLICT (content): Merge conflict in scripts/check-ungoverned-tool-beans.mjs
MERGE_EXIT=1
$ git status --short
M  conformance/ai-execution-paths.tsv
A  handoff/registry-field-drift-2026-12-15.md
UU scripts/check-ungoverned-tool-beans.mjs
M  scripts/check-ungoverned-tool-beans.test.mjs
```

### Conflict list

| File | Conflict | Location |
| --- | --- | --- |
| `scripts/check-ungoverned-tool-beans.mjs` | one hunk | merged worktree lines 920–1063 (`<<<<<<< HEAD` 920, `=======` 1061, `>>>>>>>` 1063) |
| `conformance/ai-execution-paths.tsv` | none (auto-merged) | both sides edit the header only — see below |

The single hunk:

- **main side** (merged lines 921–1060): the whole `paths: [ … ]` literal inside `boundary.stated`
  — `paths: [` at `main:scripts/check-ungoverned-tool-beans.mjs:731`, closing `]` at `main:…:818`.
  Main's only edits since the merge-base sit inside it: four `sources` additions at
  `main:…:770-771` (`ai1-mcp`) and `main:…:788-789` (`ai1-skill`), citing
  `Ai1LlmChatTool.java:73` and `Ai1SessionStreamTool.java:822`.
- **branch side** (merged line 1062): one line — `paths: GOVERNANCE_PATHS,`.
- Why git cannot auto-merge: the branch **moved** that literal and its comment block to module level
  as `const GOVERNANCE_PATHS = [` (`branch:…:480`, closing `]` at `branch:…:563`) and left one
  reference behind at `branch:…:920`; main edited inside the moved-away region. git reads it as a
  delete plus an add, not a move.

`conformance/ai-execution-paths.tsv` auto-merges cleanly. The two edits are both additive and do
not overlap: main's posture rule (merged English lines 15–21, Chinese 43–48) and the branch's
"all four columns are asserted" paragraph (merged English 24–27, Chinese 50–52). Keep both.

### File-by-file verdict

1. `scripts/check-ungoverned-tool-beans.mjs` — same region edited on both sides, **manual merge**.
   - `runRegistryCheck` has **not diverged**. Main's cumulative diff touches nothing but the boundary
     literal; the branch's rewrite — `POSTURES` at `branch:…:586`, `partialBacking` at `:604`,
     `runRegistryCheck` at `:617` — applies unchanged. The background worry ("the two sides may have
     forked `runRegistryCheck`") is disproved: main never touched that function.
   - Recommended merged shape: **branch skeleton + main's four lines carried into the hoisted array.**
     Keep the branch's `paths: GOVERNANCE_PATHS,`; append the two source coordinates to the `sources`
     arrays of the `ai1-mcp` and `ai1-skill` entries in `GOVERNANCE_PATHS`.
   - This is semantic, not cosmetic. The branch's new posture rule accepts `partially-governed` only
     when a `partially-governed` boundary path cites the row's class. main's TSV now marks
     `Ai1LlmChatTool` and `Ai1SessionStreamTool` as `partially-governed`; their backing lives in
     exactly those four lines. Dropping them (a mechanical `--theirs`) turns the merged gate red:
     ```
     POSTURE-BAD   tool:Ai1LlmChatTool  partially-governed but Ai1LlmChatTool is cited by no
                   partially-governed boundary path and is not named in YudaoMcpGovernanceDeclarationGuard.java
     POSTURE-BAD   tool:Ai1SessionStreamTool  …
     AI execution paths: 157 declared / 157 scanned (…) — 0 unregistered, 0 stale, 0 drift,
                        2 posture, 0 allowlisted
     0 ok / 1 failed        (exit 1)
     ```
   - Verified resolution: after `git checkout --theirs` plus the four lines,
     `git diff claude/affectionate-almeida-a24847 -- scripts/check-ungoverned-tool-beans.mjs` is
     **exactly four added lines** — nothing else differs from the branch.
2. `conformance/ai-execution-paths.tsv` — header only on both sides; auto-merge keeps both. The
   branch changes no row, so main's three posture cells survive.
3. `scripts/check-ungoverned-tool-beans.test.mjs` — pure addition (+97 lines: the five new cases),
   auto-merged.
4. `handoff/registry-field-drift-2026-12-15.md` — pure addition, auto-merged.

Resolved result against main: 4 files, +525 / −148.

### Executable merge recipe

Not executed for real (stop condition). In the primary checkout:

```
git merge --no-ff claude/affectionate-almeida-a24847
git checkout --theirs -- scripts/check-ungoverned-tool-beans.mjs
```

`--theirs` is safe here because main's only edits to this file lie inside the conflicted region.
Then insert, after each of the two `…/Ai1ExternalToolAdapter.java:76',` entries inside
`GOVERNANCE_PATHS`:

```
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/llm/Ai1LlmChatTool.java:73',
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/session/Ai1SessionStreamTool.java:822',
```

Then `git add` the file and commit. Do **not** resolve with `--ours` (drops the whole new check) or
`--theirs` alone (drops main's citations, gate red).

### Verification commands and expected readings

All run on the resolved trial merge at `e9275ab9d0`:

| Command | Expected reading | Exit |
| --- | --- | --- |
| `node scripts/check-ungoverned-tool-beans.mjs` | `157 declared / 157 scanned (32 module / 51 tool / 69 tool-bean / 5 published-tool) — 0 unregistered, 0 stale, 0 drift, 0 posture, 0 allowlisted` + `1 ok / 0 failed` | 0 |
| `node scripts/check-ungoverned-tool-beans.mjs --whole-build` | `whole build: 2 tool @Bean(s) over 7115 main-source file(s)` + 2 × `ALLOWED` + `2 ok / 0 failed` | 0 |
| `node --test scripts/check-ungoverned-tool-beans.test.mjs` | `tests 20 / pass 20 / fail 0` (includes the branch's 4 reverse + 1 forward case) | 0 |
| `node --test --test-name-pattern "field drift" scripts/check-ungoverned-tool-beans.test.mjs` | `tests 2 / pass 2` (wrong `kind`; wrong `carrier`) | 0 |
| `node --test --test-name-pattern "posture\|partially-governed" scripts/check-ungoverned-tool-beans.test.mjs` | `tests 3 / pass 3` (enum; unbacked partial; backed partial green) | 0 |
| `node scripts/check-governance-registry.mjs` | `79 ok / 0 failed` | 0 |
| `node --test scripts/boundary-page.test.mjs` | `pass 19 / fail 0` | 0 |
| `node --test scripts/boundary-keeper.test.mjs` | `pass 6 / fail 0` | 0 |

Copy-paste block for the same commands:

```bash
node scripts/check-ungoverned-tool-beans.mjs
node scripts/check-ungoverned-tool-beans.mjs --whole-build
node --test scripts/check-ungoverned-tool-beans.test.mjs
node --test --test-name-pattern "field drift" scripts/check-ungoverned-tool-beans.test.mjs
node --test --test-name-pattern "posture|partially-governed" scripts/check-ungoverned-tool-beans.test.mjs
node scripts/check-governance-registry.mjs
node --test scripts/boundary-page.test.mjs
node --test scripts/boundary-keeper.test.mjs
```

Boundary emission: `--emit` from the resolved tree is byte-identical to `--emit` from main's script
against the same sources (`cmp` clean).

Negative control (the failure this plan prevents): removing main's four lines from the resolved file
reproduces the two `POSTURE-BAD` lines above and exit 1.

CI mapping (`.github/workflows/ci.yml`): line 349 runs the default scan, line 357 `--whole-build`,
line 262 runs every `scripts/*.test.mjs`, line 366 `boundary-page.test.mjs`.

### Squash judgment

**Acceptable to squash.** The branch is one commit, so squashing (or rebasing onto main, then
fast-forwarding) loses no segmentation; it produces the same tree as a merge and needs the same
conflict resolution. Two conditions:

- the squash must include the four main-side source lines — otherwise the tree is red with
  `2 posture`;
- the commit message should say the resolution carried main's citations, because the resulting diff
  is no longer `52c5ff2971` alone.

If the reviewed branch SHA should stay visible in history, `--no-ff` matches the repo's existing
`merge(…)` commits; both are fine. Wholesale `--ours` / `--theirs` is not.

### Not verified

- Full CI (Java build/tests, UI build) was not run; only the Node gates and their keeper tests. The
  Java-side changes main took (MCP error recording, capability declaration, CRM tools) do not touch
  these files.
- main may have moved again after `e9275ab9d0`; re-run the `merge-tree` line above before merging.

## Part 2 — 中文

### 范围与停止条件

- 不合并、不推送、不改主检出的工作树。预演在临时 worktree（`git worktree add --detach … main`）里做，
  结束即删（`git worktree remove --force`、`git worktree prune`，临时文件一并清理）。
- 「预演需要改动 main」这一停止条件未触发：冲突可以在合并结果内部解干净。

### 现场记录

- 分支 `claude/affectionate-almeida-a24847` = `52c5ff2971`，基于合并基点 `38bb5f245a` 的**单个提交**。
- 预演开始时 main 为 `f09115fcb0`。预演过程中 main **被改写了**——其它会话在共用检出上提交并 amend
  （`git reflog show main` 依次为 `f09115fcb0` → `57416b13ca` → `e50a490b03` → `e9275ab9d0`，最后一步是
  amend）。预演随即将基线换成试合并当时的 `e9275ab9d0`，下面所有读数都出自该基线。对 `f09115fcb0`
  跑的同一条 `merge-tree` 得到同一个冲突，结论在移动的 tip 上稳定。
- main 自合并基点以来的累计改动，与分支重叠的只有两个文件：`conformance/ai-execution-paths.tsv`
  （三个 posture 单元改为 `partially-governed`，外加表头一段判据）与
  `scripts/check-ungoverned-tool-beans.mjs`（四处 `sources`）。

实际执行的命令与输出：

```
$ git merge-tree --write-tree --name-only main claude/affectionate-almeida-a24847
88d9e855b6efa9fbbbb6f7638821e21d2f5595c7
scripts/check-ungoverned-tool-beans.mjs

Auto-merging conformance/ai-execution-paths.tsv
Auto-merging scripts/check-ungoverned-tool-beans.mjs
CONFLICT (content): Merge conflict in scripts/check-ungoverned-tool-beans.mjs
exit 1
```

```
$ git worktree add --detach <temp> main
$ cd <temp> && git merge --no-commit --no-ff claude/affectionate-almeida-a24847
Auto-merging conformance/ai-execution-paths.tsv
Auto-merging scripts/check-ungoverned-tool-beans.mjs
CONFLICT (content): Merge conflict in scripts/check-ungoverned-tool-beans.mjs
MERGE_EXIT=1
$ git status --short
M  conformance/ai-execution-paths.tsv
A  handoff/registry-field-drift-2026-12-15.md
UU scripts/check-ungoverned-tool-beans.mjs
M  scripts/check-ungoverned-tool-beans.test.mjs
```

### 冲突清单

| 文件 | 冲突 | 位置 |
| --- | --- | --- |
| `scripts/check-ungoverned-tool-beans.mjs` | 一处冲突块 | 合并工作树第 920–1063 行（`<<<<<<< HEAD` 920，`=======` 1061，`>>>>>>>` 1063） |
| `conformance/ai-execution-paths.tsv` | 无（自动合并） | 两边都只改表头，互不重叠，见下 |

这一处冲突块：

- **main 侧**（合并文件 921–1060 行）：`boundary.stated` 内整个 `paths: [ … ]` 字面量 ——
  `paths: [` 位于 `main:scripts/check-ungoverned-tool-beans.mjs:731`，收尾 `]` 在 `main:…:818`。
  main 自合并基点以来的改动全部落在这段里：`main:…:770-771`（`ai1-mcp`）与 `main:…:788-789`
  （`ai1-skill`）各加两行 `sources`，引用 `Ai1LlmChatTool.java:73` 与 `Ai1SessionStreamTool.java:822`。
- **分支侧**（合并文件 1062 行）：一行 —— `paths: GOVERNANCE_PATHS,`。
- git 自动合并不了的原因：分支把这段字面量与它的注释块**整体搬**到模块级，成为
  `const GOVERNANCE_PATHS = [`（`branch:…:480`，收尾 `]` 在 `branch:…:563`），原位置只留一个引用
  （`branch:…:920`）；main 改的恰好是被搬走的那段。git 看到的是「删一段、加一段」，不是移动。

`conformance/ai-execution-paths.tsv` 自动合并干净。两边改动都是表头新增且不重叠：main 的 posture 判据
（合并后英文 15–21 行、中文 43–48 行）与分支的「四列都断言」段（合并后英文 24–27 行、中文 50–52 行），
两段都保留。

### 逐文件判断

1. `scripts/check-ungoverned-tool-beans.mjs` —— 两边改到同一段，**必须人工合并**。
   - `runRegistryCheck` **没有分叉**。main 的累计改动只碰边界字面量；分支的重写 —— `POSTURES`
     （`branch:…:586`）、`partialBacking`（`:604`）、`runRegistryCheck`（`:617`）—— 原样成立。
     背景里「两边对 `runRegistryCheck` 的实现可能已经分叉」的担心被证伪：main 从未碰过该函数。
   - 建议的合并后形态：**以分支为骨架，把 main 那四行搬进上提后的数组。** 保留分支的
     `paths: GOVERNANCE_PATHS,`；在 `GOVERNANCE_PATHS` 的 `ai1-mcp` 与 `ai1-skill` 两个条目的 `sources`
     里各补两行出处。
   - 这是语义问题，不是排版问题。分支新增的 posture 规则只认「同姿态边界路径引用了该行的类」为
     `partially-governed`；main 的登记表已把 `Ai1LlmChatTool`、`Ai1SessionStreamTool` 记为
     `partially-governed`，它们唯一的支撑就是这四行。丢掉它们（例如机械 `--theirs`）会让合并后的门禁变红：
     ```
     POSTURE-BAD   tool:Ai1LlmChatTool  partially-governed but Ai1LlmChatTool is cited by no
                   partially-governed boundary path and is not named in YudaoMcpGovernanceDeclarationGuard.java
     POSTURE-BAD   tool:Ai1SessionStreamTool  …
     AI execution paths: 157 declared / 157 scanned (…) — 0 unregistered, 0 stale, 0 drift,
                        2 posture, 0 allowlisted
     0 ok / 1 failed        （退出码 1）
     ```
   - 已验证的解：`git checkout --theirs` 再补四行后，
     `git diff claude/affectionate-almeida-a24847 -- scripts/check-ungoverned-tool-beans.mjs`
     **恰好是四行新增**，与分支再无其它差异。
2. `conformance/ai-execution-paths.tsv` —— 两边都只改表头；自动合并两段都留。分支不改任何行，main
   那三个 posture 单元原样保留。
3. `scripts/check-ungoverned-tool-beans.test.mjs` —— 纯新增（+97 行，五个新用例），自动合并。
4. `handoff/registry-field-drift-2026-12-15.md` —— 纯新增，自动合并。

解完后的结果相对 main：4 个文件，+525 / −148。

### 可直接执行的合并步骤

未实际执行（停止条件）。在主检出里：

```
git merge --no-ff claude/affectionate-almeida-a24847
git checkout --theirs -- scripts/check-ungoverned-tool-beans.mjs
```

这里 `--theirs` 安全，因为 main 对该文件的所有改动都落在冲突区内。然后在 `GOVERNANCE_PATHS` 中
两处 `…/Ai1ExternalToolAdapter.java:76',` 之后各插入：

```
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/llm/Ai1LlmChatTool.java:73',
          'yudao-module-ai1-springai/src/main/java/cn/iocoder/yudao/module/ai1/harness/session/Ai1SessionStreamTool.java:822',
```

随后 `git add` 该文件并提交。**不要**用 `--ours`（丢掉整条新检查）或只做 `--theirs`（丢掉 main 的出处，
门禁变红）收尾。

### 验证命令与预期读数

均在解开后的试合并树（基线 `e9275ab9d0`）上跑过：

| 命令 | 预期读数 | 退出码 |
| --- | --- | --- |
| `node scripts/check-ungoverned-tool-beans.mjs` | `157 declared / 157 scanned (32 module / 51 tool / 69 tool-bean / 5 published-tool) — 0 unregistered, 0 stale, 0 drift, 0 posture, 0 allowlisted` + `1 ok / 0 failed` | 0 |
| `node scripts/check-ungoverned-tool-beans.mjs --whole-build` | `whole build: 2 tool @Bean(s) over 7115 main-source file(s)` + 两行 `ALLOWED` + `2 ok / 0 failed` | 0 |
| `node --test scripts/check-ungoverned-tool-beans.test.mjs` | `tests 20 / pass 20 / fail 0`（含分支新增的 4 条反证 + 1 条正证） | 0 |
| `node --test --test-name-pattern "field drift" scripts/check-ungoverned-tool-beans.test.mjs` | `tests 2 / pass 2`（`kind` 写错；`carrier` 写错） | 0 |
| `node --test --test-name-pattern "posture\|partially-governed" scripts/check-ungoverned-tool-beans.test.mjs` | `tests 3 / pass 3`（枚举越界；无出处的 partial；有出处的 partial 转绿） | 0 |
| `node scripts/check-governance-registry.mjs` | `79 ok / 0 failed` | 0 |
| `node --test scripts/boundary-page.test.mjs` | `pass 19 / fail 0` | 0 |
| `node --test scripts/boundary-keeper.test.mjs` | `pass 6 / fail 0` | 0 |

可直接复制的命令清单见英文一节的代码块（命令不译）。

边界对象：解开后的树 `--emit` 出来的 JSON 与 main 的脚本对同一份源码 `--emit` 的结果逐字节相同
（`cmp` 无差异）。

反证（本方案要防的失败）：从解开后的文件里删掉 main 那四行，即可复现上面两行 `POSTURE-BAD` 与退出码 1。

CI 对应（`.github/workflows/ci.yml`）：第 349 行跑默认扫描，第 357 行 `--whole-build`，第 262 行用 glob
跑全部 `scripts/*.test.mjs`，第 366 行跑 `boundary-page.test.mjs`。

### 是否 squash

**可以 squash。** 分支只有一个提交，squash（或 rebase 到 main 后快进）不丢任何分段历史，产出的树与合并
完全一样，冲突解也是同一份。两个前提：

- squash 必须带上 main 那四行出处 —— 否则合并后的树会以 `2 posture` 变红；
- 提交信息要写明「解冲突时带入了 main 的出处」，因为结果 diff 已不再等于 `52c5ff2971` 本身。

如果希望保留被复核过的分支 SHA，`--no-ff` 与本仓已有的 `merge(…)` 提交风格一致；两者都可以。
唯独不能只做 `--ours` / `--theirs` 之一。

### 未覆盖

- 未跑全量 CI（Java 构建/测试、UI 构建），只跑了 Node 门禁及其看门测试。main 带进来的 Java 侧改动
  （MCP 错误记录、能力声明、CRM 工具）不碰这些文件。
- `e9275ab9d0` 之后 main 可能又动了；合并前先重跑上面那条 `merge-tree`。
