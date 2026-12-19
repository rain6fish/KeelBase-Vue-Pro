# Submit-history integrity audit — 2026-12-15

## Verdict

**No committed content was lost.** The concurrent amend/rewrite race corrupted messages, timestamps and
index snapshots, but it did not swallow committed content.

- 961 candidate SHAs were classified (918 `git fsck --no-reflogs --lost-found` dangling commits, plus
  reflog SHAs not reachable from any local branch). **0** candidates contain a blob that is absent from
  the object database.
- Every path referenced by any unreferenced commit or orphan tree is either present in HEAD with a
  newer version, or (the single exception, `scripts/run-gates-as-ci.sh`) present on another ref.
- The known collision items are all accounted for: their trees or patches are already in HEAD under a
  different SHA, or their unique files are byte-identical in HEAD.
- The one genuinely "unique" 12-15 blob is the pre-amend `handoff/capability-claim-2026-12-15.md`, which
  lacks the single ratification sentence that HEAD's version adds. It is a superseded draft, not lost work.
- **One older substantive draft is not in HEAD**: the dropped stash `dd8052848b` (2026-10-13, "WIP on
  main") carries PostgreSQL master-datasource fixes in `yudao-server/src/main/resources/application-dev.yaml`
  and `application-local.yaml`, lines 53/55/57 (`validation-query: SELECT 1`,
  `test-on-borrow: true`, `pool-prepared-statements: false`). HEAD still has the pre-fix values
  (`SELECT 1 FROM DUAL` / `false` / `true`). This is not lost — the blob is recoverable from the object
  store — but it has never been committed on any ref.

Audit was read-only: no commit, no push, no `git gc`/`git prune`, no reflog deletion, no history rewrite.

## Snapshot and HEAD movement during the audit

| moment (wall clock, +08:00) | HEAD | note |
|---|---|---|
| session start (reported gitStatus) | `f09115fcb0` | no-revoke commit, pre-amend |
| first audit command 18:14 | `f09115fcb0` | |
| classification baseline ~18:16 | `e9275ab9d0` | another session had committed/amended on main |
| final snapshot 18:37 | `2b23fd04e6` | one further handoff commit on top |
| post-write checks 18:42–18:43 | `bafc202bf3` → `052fd38be2` | further sessions amended/committed; baseline remains an ancestor (4 commits ahead) |

`e9275ab9d0` is an ancestor of every HEAD observed after the baseline (`2b23fd04e6`, `bafc202bf3`,
`052fd38be2`); the `e9275 → 2b23` difference is the addition of five isError handoff/evidence files, and
the later commits are docs/isError work. Classification against `e9275ab9d0` therefore still holds for
current HEAD. HEAD moved several times during this audit; that movement is itself the incident. Re-check
with `git merge-base --is-ancestor e9275ab9d0 HEAD`.
Between the first two snapshots the tree changed only in `handoff/capability-claim-2026-12-15.md`
(3 lines). This movement is itself the incident: the post-commit hook amends with a rewritten timestamp
while another session commits.

## Sources covered

- `git fsck --no-reflogs --lost-found`: **918 dangling commits, 153 dangling trees, 4 dangling blobs,
  7 dangling tags** (full output captured to file; an earlier `fsck | tee | head` run was discarded
  because SIGPIPE truncated it).
- `git reflog --all`: 868 distinct SHAs, of which **343 are not reachable from any local branch**.
- Union of both sources: **961 candidates** (300 appear in both; 43 are reflog-only).
- 353 refs (139 tags) were used as the "reachable" set; HEAD ancestry at baseline was 1,162 commits.

## Classification

| class | count | meaning |
|---|---|---|
| A1 | 1 | tree is byte-identical to HEAD's tree |
| A2 | 761 | tree is byte-identical to a HEAD-ancestor commit |
| A3 | 81 | tree is byte-identical to a commit on another ref (not HEAD) |
| B1 | 64 | patch-id is identical to a HEAD-ancestor commit (same change, new SHA) |
| B3 | 20 | no tree/patch match, but every candidate-side blob exists in HEAD ancestry (content was later overwritten) |
| B4 | 10 | unique-vs-HEAD blobs exist on other refs |
| B5 | 24 | unique-vs-HEAD blobs exist only as unreferenced objects (recoverable, not on any ref) |
| C | 0 | **blob absent from the object database — true loss** |

A2 includes 17 commits dated 2026-12-15; A3 includes 4 dated 2026-12-15 (all on feature/backup branches:
`4b1d86f7f1`, `821573061b`, `0869b3eddb`, `52c5ff2971`). A1 is `e50a490b03`, the pre-amend commit of
the current HEAD. B5's only 12-15 entries are the two capability-claim amend predecessors described above.

Mapping to the three requested buckets:

- **(a) tree/patch already in a reachable commit** — A1, A2, A3, B1 (907 of 961).
- **(b) unique content overwritten by a later commit** — B3 (20).
- **(c) unique content not found in HEAD** — C (0 unrecoverable losses). B4 and B5 (34) were the only
  candidates for this bucket: 33 are superseded drafts or other-ref content (every path has a newer HEAD
  version, or `scripts/run-gates-as-ci.sh` lives on another ref); the remaining one is
  `dd8052848b`'s two YAML files, a substantive uncommitted draft that is recoverable from the object
  store. Appendix B lists each path.

Command basis by class:

- A1/A2/A3: `git rev-parse <sha>^{tree}` compared with the tree map from
  `git log --all --format='%H %T'` and `git log HEAD --format='%H %T'`.
- B1: `git diff-tree -p <sha> | git patch-id --stable` compared with the same pipeline over HEAD.
- B3/B4/B5: `git diff --raw --no-abbrev -z --no-renames HEAD <sha>`; each candidate-side blob checked
  against `git rev-list --objects HEAD`, `git rev-list --objects --all`, and
  `git cat-file --batch-all-objects`.

## Known collision items

| item | class | evidence |
|---|---|---|
| `07a4da0fa3` | A2 | tree `d259d5d6` == HEAD's `5e4e854915`; currently on `backup/pre-iserror-split-2026-12-15`, not in HEAD ancestry |
| `433299887b` | A2 | same tree as `07a4da0fa3` / `5e4e854915` |
| `84b4122f67` | A2 | tree `c6650f1a` == HEAD's `de9c44abf3` |
| `68caf4e082` | A2 | tree `cd84f696` == HEAD's `4ed4be052d` |
| `2d5be4dfe1` | A2 | tree `9f7d0a58` == HEAD's `38bb5f245a` |
| `64fd8df759` | B3 | all blobs in HEAD; the three accidentally included files are byte-identical to HEAD via `a7c245196e` |
| `8902857d24` | A2 | tree `4a033afa` == HEAD's `63cf4479e2`; on the backup branch |
| `f09115fcb0` | A2 | tree == HEAD's `57416b13ca` (pre-amend version) |
| `4ef3f5a5f2` | A2 | tree == HEAD's `57416b13ca` |
| `a8bc93d973` | A2 | tree == HEAD's `de9c44abf3`; its message was mixed up by an amend (says post-merge, carries weekly-run content) |
| `10907a1a5b` / `6a4b7d6034` | B5 | capability-claim draft blob `766ae0b1`; HEAD version adds "The user ratified keeping it on 2026-12-15." |
| `5fa1328e` | — | **not an object in this repository** (likely a truncated or mistyped SHA) |
| `847…` | — | no candidate SHA with that prefix exists |

## Unique-content detail (B4 / B5)

- **B4 (10 commits).** The candidate-side blob is absent from HEAD's ancestry but present on another
  ref. All paths exist in HEAD with a newer version. One path is absent from HEAD:
  `scripts/run-gates-as-ci.sh`, created in an old commit and still present on a branch (`allref=True`).
- **B5 (24 commits).** The candidate-side blob exists only as an unreferenced object. 23 are Oct–Nov
  old versions (CI workflows, scenario scripts, docs, poms, run-server.sh) whose paths exist in HEAD
  with a newer version; the two 12-15 rows are the capability-claim pre-amend drafts. **One B5 row is
  substantive and not superseded**: `dd8052848b` (2026-10-13 stash) holds the two `application-*.yaml`
  master-datasource fixes listed in the verdict; HEAD's last change to those paths is 2026-10-08 and it
  still carries the pre-fix values. Recoverable from blobs `32400cb68dfc` and `9ab064909807`.
- Per-path evidence is in Appendix B. None of these rows has a path absent from HEAD.

## Orphan objects (not referenced by any commit)

- **153 orphan trees**, almost all full project root trees (~9,000 entries) from `write-tree`-style index
  snapshots. 131 contain blobs that exist in no ref: 291 distinct `(path, blob)` versions across 113
  paths. **0 of those 113 paths is absent from HEAD.** 273 of the 291 versions contain unresolved merge
  conflict markers (`<<<<<<<` / `=======` / `>>>>>>>`) — transient index states, not content. The other
  18 are older or intermediate versions of files present in HEAD (e.g. `ci.yml` "Ten jobs", old
  KEELBASE-DEV, old seed manifest, registry gate header draft). The 12 trees closest to HEAD are
  2026-12-15 index snapshots; the clean committed equivalents of their work are on branch
  `52c5ff2971` (registry field drift) or in HEAD.
- **4 dangling blobs**: older versions of `conformance/governance-coverage.tsv`,
  `handoff/n5-checklist-1121.md`, `handoff/secondentry-1121.md`, `scripts/build-host-ui.sh`. Each differs
  from HEAD only by superseded wording/counts; no file is missing.
- **7 dangling tags**: `archive/20261028/...` archive tags plus `upstream-pin-994605b`. Their targets are
  old branch commits; the tag messages state the content was carried by later rebuilds
  (`58fa0b9011`, `16e5f4b9fb`) or by the upstream pin. No unique content.
- `git stash list` is empty.

## Working tree

At the final snapshot another session had live changes in the shared checkout
(`deploy/*`, `YudaoMcpGovernedTools*`, and three untracked handoff files). They are unrelated to this
audit and were not touched.

## Conclusion

The race is real and ongoing (HEAD moved twice while this audit ran), and it has mixed commit messages,
timestamps, and staged index snapshots. But it has **not** dropped any committed content: 961 candidates,
zero missing blobs, and the only path absent from HEAD (`scripts/run-gates-as-ci.sh`) lives on another
ref. The one substantive uncommitted draft found (`dd8052848b`'s two YAML files) is recoverable from the
object store and predates the race; every other recoverable draft is a superseded version.

## Commands used (read-only)

```
git rev-parse HEAD ; git log -1 --format='%H %ad %s' --date=iso
git fsck --no-reflogs --lost-found            # full output, no pipe truncation
git reflog --all --format='%H %gd %gs'
git rev-list --branches ; git rev-list --all ; git rev-list --objects HEAD
git log --no-merges -p --format='commit %H' HEAD | git patch-id --stable
git diff --raw --no-abbrev -z --no-renames HEAD <sha>
git log --all --find-object=<blob> -- <path>
git diff --stat HEAD <tree>
```

No `git gc`, `git prune`, `git commit`, `git push`, `git reset` or reflog rewrite was run.

---

# 提交历史完整性体检 —— 2026-12-15

## 结论

**已提交的内容没有丢失。** 并发 amend/改写把提交信息、时间戳和索引快照搞乱了，但没有吞掉已提交的内容。

- 共分类 **961 个候选 SHA**（918 个 `git fsck --no-reflogs --lost-found` 报出的 dangling commit，
  加上 reflog 中出现但不可从任何本地分支到达的 SHA）。**0** 个候选含对象库中不存在的 blob。
- 任何未引用提交或孤儿树涉及的文件路径，要么在 HEAD 中存在且版本更新，要么（唯一例外
  `scripts/run-gates-as-ci.sh`）存在于另一个 ref 上。
- 已知撞车件全部有交代：树或补丁已以另一个 SHA 进入 HEAD，或独有文件在 HEAD 中字节一致。
- 12-15 唯一真正独有的 blob 是 amend 前的 `handoff/capability-claim-2026-12-15.md`，只比 HEAD 版少
  一句「用户已追认保留」。它是被后续版本取代的草稿，不是丢失的工作。
- **有一份更早的实质草稿不在 HEAD**：被丢弃的 stash `dd8052848b`（2026-10-13，「WIP on main」）里，
  `yudao-server/src/main/resources/application-dev.yaml` 与 `application-local.yaml` 第 53/55/57 行
  有 PostgreSQL 主数据源修复（`validation-query: SELECT 1`、`test-on-borrow: true`、
  `pool-prepared-statements: false`）。HEAD 仍是修复前的值（`SELECT 1 FROM DUAL` / `false` / `true`）。
  它没有丢——可从对象库恢复——但从未提交到任何 ref。

本次只读：未提交、未推送、未跑 `git gc`/`git prune`、未删 reflog、未改写历史。

## 现场与审计期间的 HEAD 移动

| 时刻（墙钟，+08:00） | HEAD | 说明 |
|---|---|---|
| 会话开始（gitStatus） | `f09115fcb0` | no-revoke 提交，amend 前 |
| 首次审计命令 18:14 | `f09115fcb0` | |
| 分类基线 ~18:16 | `e9275ab9d0` | 另一会话已在 main 上提交/amend |
| 最终快照 18:37 | `2b23fd04e6` | 又叠了一笔交接件提交 |
| 报告写完后 18:42–18:43 | `bafc202bf3` → `052fd38be2` | 其它会话继续 amend/提交；基线仍是祖先（领先 4 笔） |

`e9275ab9d0` 是基线之后观察到的每个 HEAD（`2b23fd04e6`、`bafc202bf3`、`052fd38be2`）的祖先；
`e9275 → 2b23` 新增 5 个 isError 交接/证据文件，后续提交是文档/isError 工作。故按 `e9275ab9d0`
做的分类对当前 HEAD 仍成立。体检期间 HEAD 移动了多次；这次移动本身就是事故。可用
`git merge-base --is-ancestor e9275ab9d0 HEAD` 复核。前两次快照之间树只差 `handoff/capability-claim-2026-12-15.md`（3 行）。
这次移动本身就是事故：post-commit 钩子改写时间戳后 amend，而另一会话同时在提交。

## 覆盖来源

- `git fsck --no-reflogs --lost-found`：**918 个 dangling commit、153 棵 dangling 树、4 个 dangling blob、
  7 个 dangling tag**（完整输出落盘；早前一次 `fsck | tee | head` 因 SIGPIPE 截断已作废重跑）。
- `git reflog --all`：868 个不同 SHA，其中 **343 个不可从任何本地分支到达**。
- 两类并集：**961 个候选**（300 个两边都有；43 个仅 reflog）。
- 可达集合使用 353 个 ref（含 139 个 tag）；基线时 HEAD 祖先链 1,162 笔。

## 分类

| 类 | 数量 | 含义 |
|---|---|---|
| A1 | 1 | 树与 HEAD 树逐字节相同 |
| A2 | 761 | 树与某个 HEAD 祖先提交逐字节相同 |
| A3 | 81 | 树与另一个 ref 上的提交逐字节相同（不在 HEAD） |
| B1 | 64 | patch-id 与某个 HEAD 祖先提交相同（同一改动，换了 SHA） |
| B3 | 20 | 无树/补丁匹配，但候选侧每个 blob 都在 HEAD 祖先链里（内容已被后续提交覆盖） |
| B4 | 10 | 相对 HEAD 独有的 blob 存在于其它 ref 上 |
| B5 | 24 | 相对 HEAD 独有的 blob 只以未引用对象存在（可恢复，但不在任何 ref） |
| C | 0 | **对象库中不存在的 blob —— 真丢失** |

A2 有 17 笔 2026-12-15 的提交；A3 有 4 笔 2026-12-15 的提交（均在特性/备份分支上：
`4b1d86f7f1`、`821573061b`、`0869b3eddb`、`52c5ff2971`）。A1 是 `e50a490b03`，即当前 HEAD 的
amend 前提交。B5 里唯一的 12-15 两项就是上面说的 capability-claim amend 前版本。

对应任务要求的三档：

- **a) 树/补丁已在某个可达提交里** —— A1、A2、A3、B1（961 笔中的 907 笔）。
- **b) 独有内容已被后续提交覆盖** —— B3（20 笔）。
- **c) 独有内容在 HEAD 里找不到** —— C（0 笔不可恢复的丢失）。B4 与 B5（34 笔）是这一档的唯一候选：
  33 笔是被取代的草稿或他 ref 内容（每个路径在 HEAD 都有更新版本，或 `scripts/run-gates-as-ci.sh`
  在另一 ref 上）；剩下 1 笔是 `dd8052848b` 的两份 YAML，属于实质未提交草稿，可从对象库恢复。
  附录 B 逐条列出这些路径。

按类的命令依据：

- A1/A2/A3：`git rev-parse <sha>^{tree}`，与 `git log --all --format='%H %T'`、
  `git log HEAD --format='%H %T'` 得到的树表比对。
- B1：`git diff-tree -p <sha> | git patch-id --stable`，与对 HEAD 跑同一管道的 patch-id 表比对。
- B3/B4/B5：`git diff --raw --no-abbrev -z --no-renames HEAD <sha>`；候选侧每个 blob 依次对照
  `git rev-list --objects HEAD`、`git rev-list --objects --all`、`git cat-file --batch-all-objects`。

## 已知撞车件

| 件 | 类 | 依据 |
|---|---|---|
| `07a4da0fa3` | A2 | 树 `d259d5d6` == HEAD 的 `5e4e854915`；当前在 `backup/pre-iserror-split-2026-12-15` 分支上，不在 HEAD 祖先链 |
| `433299887b` | A2 | 与 `07a4da0fa3` / `5e4e854915` 同树 |
| `84b4122f67` | A2 | 树 `c6650f1a` == HEAD 的 `de9c44abf3` |
| `68caf4e082` | A2 | 树 `cd84f696` == HEAD 的 `4ed4be052d` |
| `2d5be4dfe1` | A2 | 树 `9f7d0a58` == HEAD 的 `38bb5f245a` |
| `64fd8df759` | B3 | 全部 blob 都在 HEAD；误卷入的三个文件与 HEAD 经 `a7c245196e` 字节一致 |
| `8902857d24` | A2 | 树 `4a033afa` == HEAD 的 `63cf4479e2`；在备份分支上 |
| `f09115fcb0` | A2 | 树 == HEAD 的 `57416b13ca`（amend 前版本） |
| `4ef3f5a5f2` | A2 | 树 == HEAD 的 `57416b13ca` |
| `a8bc93d973` | A2 | 树 == HEAD 的 `de9c44abf3`；反映 amend 串了信息：信息说 post-merge，内容却是 weekly-run |
| `10907a1a5b` / `6a4b7d6034` | B5 | capability-claim 草稿 blob `766ae0b1`；HEAD 版多出「The user ratified keeping it on 2026-12-15.」 |
| `5fa1328e` | — | **本仓对象库中不存在**（疑似截断或写错的 SHA） |
| `847…` | — | 候选里没有任何以 847 开头的 SHA |

## 独有内容明细（B4 / B5）

- **B4（10 笔）**：候选侧 blob 不在 HEAD 祖先链，但存在于另一个 ref。所有路径在 HEAD 中都有更新版本。
  唯一不在 HEAD 的路径是 `scripts/run-gates-as-ci.sh`，由旧提交创建，仍在某个分支上（`allref=True`）。
- **B5（24 笔）**：候选侧 blob 只以未引用对象存在。23 笔是 10–11 月的旧版本（CI 工作流、场景脚本、文档、
  pom、run-server.sh），每个路径在 HEAD 中都有更新版本；两笔 12-15 的是 capability-claim amend 前草稿。
  **其中一笔是实质内容且未被取代**：`dd8052848b`（2026-10-13 stash）里两份 `application-*.yaml` 的主数据源
  修复（见结论）；HEAD 对这两个路径的最后修改是 2026-10-08，且仍是修复前的值。可从 blob
  `32400cb68dfc`、`9ab064909807` 恢复。
- 逐路径证据见附录 B。这些行没有任何一条的路径在 HEAD 中缺失。

## 孤儿对象（不被任何提交引用）

- **153 棵孤儿树**，几乎都是完整项目根树（约 9,000 项），来自 `write-tree` 式索引快照。131 棵含任何 ref
  都没有的 blob：113 个路径上的 291 个不同 `(path, blob)` 版本。**这 113 个路径没有一个在 HEAD 中缺失。**
  291 个版本里 273 个带未解冲突标记（`<<<<<<<` / `=======` / `>>>>>>>`），是瞬时索引状态，不是内容。
  其余 18 个是 HEAD 现有文件的旧版或中间版（如「Ten jobs」版 ci.yml、旧 KEELBASE-DEV、旧种子清单、
  登记表表头草稿）。最接近 HEAD 的 12 棵树是 2026-12-15 的索引快照；它们对应工作的干净提交版本在
  分支 `52c5ff2971`（登记表字段漂移）或 HEAD 上。
- **4 个 dangling blob**：`conformance/governance-coverage.tsv`、`handoff/n5-checklist-1121.md`、
  `handoff/secondentry-1121.md`、`scripts/build-host-ui.sh` 的旧版本。与 HEAD 的差异只是被取代的措辞/计数，
  没有文件缺失。
- **7 个 dangling tag**：`archive/20261028/...` 留档 tag 与 `upstream-pin-994605b`。目标是旧分支提交；
  tag 说明写明内容已由后续重建（`58fa0b9011`、`16e5f4b9fb`）或上游 pin 承载，无独有内容。
- `git stash list` 为空。

## 工作区

最终快照时另一会话正在共用检出上改动（`deploy/*`、`YudaoMcpGovernedTools*`，以及三个未跟踪交接件）。
与本次体检无关，未触碰。

## 结论

撞车是真的且在持续（本次体检期间 HEAD 移动了两次），它串了提交信息、时间戳和暂存索引快照；但
**没有丢掉任何已提交内容**：961 个候选，0 个缺失 blob，唯一不在 HEAD 的路径
（`scripts/run-gates-as-ci.sh`）存在于另一 ref。发现的一份实质未提交草稿（`dd8052848b` 的两份 YAML）
可从对象库恢复，且早于本次撞车；其余可恢复草稿都是被取代的版本。

## 使用的命令（只读）

```
git rev-parse HEAD ; git log -1 --format='%H %ad %s' --date=iso
git fsck --no-reflogs --lost-found            # 完整输出，不用管道截断
git reflog --all --format='%H %gd %gs'
git rev-list --branches ; git rev-list --all ; git rev-list --objects HEAD
git log --no-merges -p --format='commit %H' HEAD | git patch-id --stable
git diff --raw --no-abbrev -z --no-renames HEAD <sha>
git log --all --find-object=<blob> -- <path>
git diff --stat HEAD <tree>
```

未运行 `git gc`、`git prune`、`git commit`、`git push`、`git reset`，未改写 reflog。

---

# Appendix A — full candidate table (961 rows) / 全量候选表

Classification baseline: HEAD `e9275ab9d0` (2026-12-15 18:16 +08:00). HEAD kept moving after the
baseline; the latest observed HEAD, `052fd38be2`, is a descendant. Sorted newest first.

分类基线：HEAD `e9275ab9d0`（2026-12-15 18:16 +08:00）。基线之后 HEAD 仍在移动；最后观察到的
`052fd38be2` 是其后代。按时间倒序。

| SHA | date (+08:00) | class | evidence | subject |
|---|---|---|---|---|
| f09115fcb0ff | 2026-12-16 02:32 | A2 | tree == HEAD-ancestor 57416b13ca99 | fix(ai): make the update tool's no-revoke declaration honest — 让「改」的不可撤销声明如实 |
| 6a4b7d60349c | 2026-12-15 23:49 | B5 | unique blobs only as unreferenced objects (1 path) | docs(handoff): record the capability reading and the shared-checkout commit — 补记能力读数与共用检出上的提交归属 |
| 042cc68c93b8 | 2026-12-15 23:49 | A2 | tree == HEAD-ancestor 63cf4479e217 | fix(app): derive the AI capability declaration from the wiring — 能力声明随接线推导 |
| d424cadea242 | 2026-12-15 23:48 | A2 | tree == HEAD-ancestor a7c245196eac | fix(governance): stop reading an idempotent repeat as "no write happened" — 幂等重复不再读作「没有写入发生」 |
| a8bc93d97328 | 2026-12-15 21:11 | A2 | tree == HEAD-ancestor de9c44abf353 | docs(handoff): record the post-merge full gate check — 记下合并后全量门禁核验 |
| 83c20dc674c5 | 2026-12-15 21:11 | A2 | tree == HEAD-ancestor de9c44abf353 | docs(handoff): land the weekly-run, demo2 bootstrap and W12 gate records — 并入每周首跑、demo2 首装与 W12 门禁读数 |
| 467d2beff193 | 2026-12-15 21:10 | A2 | tree == HEAD-ancestor 7c549b2fc612 | docs(handoff): record the post-merge full gate check — 记下合并后全量门禁核验 |
| e50a490b03c7 | 2026-12-15 18:14 | A1 | tree == HEAD tree | docs(handoff): record the capability reading and the shared-checkout commit — 补记能力读数与共用检出上的提交归属 |
| 4ef3f5a5f275 | 2026-12-15 18:12 | A2 | tree == HEAD-ancestor 57416b13ca99 | fix(ai): make the update tool's no-revoke declaration honest — 让「改」的不可撤销声明如实 |
| 10907a1a5bf4 | 2026-12-15 13:27 | B5 | unique blobs only as unreferenced objects (1 path) | docs(handoff): record the capability reading and the shared-checkout commit — 补记能力读数与共用检出上的提交归属 |
| 433299887b2d | 2026-12-15 13:26 | A2 | tree == HEAD-ancestor 5e4e85491592 | docs(governance): define the posture rule in the registry header — 在登记表表头写明 posture 判据 |
| 68caf4e0821e | 2026-12-15 13:16 | A2 | tree == HEAD-ancestor 4ed4be052d5c | fix(governance): record the three ai1 conduits as partially-governed — 把三条 ai1 通道行记为 partially-governed |
| 6a9f983de012 | 2026-12-15 12:27 | A3 | tree == 821573061b1c (other ref) | merge(bl07): bring the 12-14 dept probe and log-line alert tests into the closeout branch — 把 12-14 部门探针与告警日志测 |
| 4113c444792c | 2026-12-15 12:23 | A3 | tree == 4b1d86f7f17b (other ref) | test(system): make the startup data-scope alert's log assertion falsifiable both ways — 让启动数据范围告警的日志断言可双向证伪 |
| cf42082246b3 | 2026-12-15 12:09 | A3 | tree == 52c5ff2971b4 (other ref) | feat(governance): assert every registry column, not just the id set — 登记表逐字段校验，不再只比 id 集合 |
| e0ac400b8ecd | 2026-12-15 12:06 | A2 | tree == HEAD-ancestor 7b9d0e6e0b65 | docs(handoff): correct the W12 gate and W61 reproduction records — 更正 W12 门禁与 W61 复现交接件 |
| 2d5be4dfe153 | 2026-12-15 08:56 | A2 | tree == HEAD-ancestor 38bb5f245a0a | feat(governance): scan the ai1 chat spine in the execution-path registry — 把 ai1 聊天主干纳入执行路径登记表 |
| 688278c5594f | 2026-12-15 08:55 | A2 | tree == HEAD-ancestor 0046ea4b4405 | docs(handoff): land the checkpoint, registry review, W56 gate and W61 reproduction records — 并入检查点、登记表复核、W56 门 |
| 84b4122f67b0 | 2026-12-15 08:50 | A2 | tree == HEAD-ancestor de9c44abf353 | docs(handoff): land the weekly-run, demo2 bootstrap and W12 gate records — 并入每周首跑、demo2 首装与 W12 门禁读数 |
| b3342f73b279 | 2026-12-15 07:51 | A3 | tree == 0869b3eddb93 (other ref) | docs(mcp): scope the MCP-write wording to the external path — MCP 写的措辞限定在外部件路径 |
| 9dbba59cbca0 | 2026-12-15 07:46 | A2 | tree == HEAD-ancestor ace70cc9550e | merge(governance): land the demo01 rename before snapshot — 并入联系人改名改前快照 |
| 75d291dea2c0 | 2026-12-15 07:46 | A2 | tree == HEAD-ancestor ee7302c11edc | merge(bpm): land the process-instance withdrawal before snapshot — 并入撤回改前快照 |
| 1e5be156e7d2 | 2026-12-15 07:46 | A2 | tree == HEAD-ancestor 5846f57ca54b | merge(notify): land the message read before snapshot — 并入消息标已读改前快照 |
| b9c3530addb4 | 2026-12-15 07:44 | A2 | tree == HEAD-ancestor 491358b031aa | merge(governance): land the OA leave before snapshot — 并入请假审批改前快照 |
| c9576d2638d9 | 2026-12-14 20:49 | A2 | tree == HEAD-ancestor 53b5c0551744 | fix(ai): fail closed on a lost ps_* name and make the MCP tool-bean boundary hard — ps_* 名丢失时失败关闭，并把 MCP 工具 be |
| a6885c2e9a88 | 2026-12-14 20:18 | A2 | tree == HEAD-ancestor 838c59d576aa | feat(sql): package the Oracle and SQL Server W13 trios — 落成 Oracle 与 SQL Server 的 W13 三件 |
| c31d3ac40612 | 2026-12-14 19:34 | A3 | tree == c31d3ac40612 (other ref) | feat(governance): make the AI execution path registry the full set — 让 AI 执行路径登记表成为全量集合 |
| 9eab9e919c20 | 2026-12-14 19:34 | A2 | tree == HEAD-ancestor 34434f38a013 | feat(governance): make the AI execution path registry the full set — 让 AI 执行路径登记表成为全量集合 |
| ae07f4593428 | 2026-12-14 18:56 | A2 | tree == HEAD-ancestor b5724f0f277c | merge(governance): keep the gate keeper test off the real whole-build scan — 并入「看门测试不跑真全量」的修正 |
| 698f4a0b8c22 | 2026-12-14 18:55 | A2 | tree == HEAD-ancestor de7192a804c5 | docs(backlog): land eight handoff records from the read-out batch — 并入本批八份交接件 |
| 5ac14bee7086 | 2026-12-14 13:34 | A2 | tree == HEAD-ancestor ad0621692e84 | test(governance): keep the gate keeper test off the real whole-build scan — 门禁看门测试不再跑真构建全量 whole-build |
| 778ebf93bca5 | 2026-12-14 13:32 | A3 | tree == d5f84492ffd0 (other ref) | fix(build): read the lock timeout as base 10 — 锁超时按十进制读 |
| e483dbd7a96e | 2026-12-14 13:26 | A3 | tree == 823a779ccd50 (other ref) | fix(build): a second host-UI build waits for the lock instead of failing — 第二次宿主 UI 构建改为等锁，不再直接失败 |
| 1b83ce4dcfd7 | 2026-12-14 13:11 | A2 | tree == HEAD-ancestor 47f5eeb96eea | feat(mcp): publish only governed tools over MCP — 路线 B 只发布经治理的工具 |
| 43b4219b6a58 | 2026-12-14 13:01 | A2 | tree == HEAD-ancestor cd2965b1c8cd | docs(w55): remove the old-name W55 closeout copy — 移除 W55 旧名副本 |
| 82780f654f94 | 2026-12-14 12:41 | A2 | tree == HEAD-ancestor d877f30d0327 | merge(governance): land the assignability-based tool-provider scan — 并入按可赋值性识别工具 provider 的门禁 |
| 64a3fbbb511e | 2026-12-14 12:26 | A3 | tree == d01ccbde7249 (other ref) | fix(scripts): catch a ToolCallbackProvider registered as a component class — 补上组件类实现 ToolCallbackProvider 的门禁盲 |
| 055500a7eedf | 2026-12-14 12:23 | A2 | tree == HEAD-ancestor d877f30d0327 | fix(governance): read tool-provider beans by assignability, not literal name — 工具 provider bean 按可赋值性读取 |
| 9bf4168318af | 2026-12-14 08:17 | A2 | tree == HEAD-ancestor acb4db586c13 | docs(w55,w64): land the W33/W34 closeout and the demo rerun record — 并入 W33/W34 收口件与演示复跑记录 |
| a6635e958706 | 2026-12-14 08:16 | A2 | tree == HEAD-ancestor 73621f312305 | merge(docs): land the W17 Level 2 ADR and its readiness readings — 并入 W17 第 2 档 ADR 与就绪读数 |
| ac2dedda369e | 2026-12-14 08:12 | A2 | tree == HEAD-ancestor b2628f21d29d | docs(w52): land the W17 Level 2 ADR and the R1/two-JVM readings — 落地 W17 第 2 档 ADR 与 R1、两 JVM 读数 |
| 3f040653139b | 2026-12-14 08:12 | A2 | tree == HEAD-ancestor 8c2ef7d190d3 | docs(mcp): record the ruling to keep the hard tool-bean boundary — 记录「保留硬边界」裁定 |
| 3514ae7ff328 | 2026-12-14 08:11 | B3 | all candidate-side blobs in HEAD ancestry | feat(mcp): refuse a lost sample tool on the governed chat path — 治理路径上被占走的示例名改为拒绝 |
| bbd575fe5403 | 2026-12-14 07:41 | A2 | tree == HEAD-ancestor d91ab36325d3 | feat(audit): record the created row's fields on create audit rows — 新建审计行记下写入字段值 |
| b9ff1ded207f | 2026-12-14 07:23 | A2 | tree == HEAD-ancestor bce6c2c5b8a3 | fix(oa): bind numeric flag for int2 deleted columns — 为 int2 的 deleted 列绑定数值参数 |
| 2853ce8c5ee1 | 2026-12-13 17:47 | A3 | tree == 2853ce8c5ee1 (other ref) | fix(ai): 测试供应商连通性时优先使用已启用的对话模型，修正 SiliconFlow 标识 |
| f9935c50e054 | 2026-12-13 17:46 | A3 | tree == f9935c50e054 (other ref) | fix(ai): 测试供应商连通性时优先使用已启用的对话模型，修正 SiliconFlow 标识 |
| f7fb283fa3bf | 2026-12-13 17:45 | A3 | tree == f7fb283fa3bf (other ref) | fix(ai): 测试供应商连通性时优先使用已启用的对话模型，修正 SiliconFlow 标识 |
| 61faf3e320fd | 2026-12-11 18:59 | A2 | tree == HEAD-ancestor 4cf6e44ca8cb | feat(host-up): capture datastore events during the build — 构建期采集数据存储事件 |
| bab85ec870fb | 2026-12-11 13:34 | A2 | tree == HEAD-ancestor 2df1f95de368 | merge(gates): isolate the host-up test env and keep confirmations — 并入门禁两处调用修正 |
| 016df46cc89a | 2026-12-11 13:29 | A2 | tree == HEAD-ancestor 2df1f95de368 | test(gates): pin the conformance env and the host-up isolation — 钉住 conformance env 与 host-up 隔离 |
| fe16966d22e3 | 2026-12-11 13:19 | A2 | tree == HEAD-ancestor bc27a852bb00 | fix(gates): isolate the host-up test env and keep confirmations — 门禁两处调用修正 |
| c8e97c27722a | 2026-12-11 12:16 | A2 | tree == HEAD-ancestor 8c37a1df3664 | fix(host-up): leave a loss scene when a datastore container vanishes — 数据存储容器消失时留下现场 |
| 51d00d7222e7 | 2026-12-11 12:05 | A2 | tree == HEAD-ancestor e1f3d7c73fd3 | merge(main): alignment drill — merge main into the PR #9 branch snapshot / 对齐演练：把 main 合入 PR #9 分支快照 |
| 43089c4ac5dc | 2026-12-11 08:54 | A2 | tree == HEAD-ancestor e1f3d7c73fd3 | merge(scripts): make real-task probes opt-in and exit 2 on setup failure — 并入真任务探针显式开关与设置失败退出 2 |
| af6536463e6f | 2026-12-11 08:52 | A2 | tree == HEAD-ancestor bcdf9b4bec3e | fix(scripts): make real-task probes opt-in and exit 2 on setup failure — 真任务探针改为显式开关，设置失败退出 2 |
| ce9a1b134728 | 2026-12-11 08:40 | A2 | tree == HEAD-ancestor 0fd134a31ed0 | merge(main): bring the reject-reason change up to main — 驳回理由修复对齐最新 main |
| e7e44bc2205f | 2026-12-11 08:39 | A2 | tree == HEAD-ancestor 93d74530e5b1 | feat(gates): run the mobile boundary probe matrix as a stack gate — 把移动端边界探针接入真栈门禁 |
| a2bfdcb75901 | 2026-12-11 08:36 | A2 | tree == HEAD-ancestor 8f0450ebde22 | merge(apilog): take the access-log regression test — 并入访问日志回归测试 |
| 36a93f78b552 | 2026-12-11 08:32 | A2 | tree == HEAD-ancestor 40bd49644265 | merge(bpm): adopt the head-and-tail reject-reason trim — 采用驳回理由首尾截断 |
| 6b81b1fa17ef | 2026-12-11 08:11 | A2 | tree == HEAD-ancestor 792f8fa2325e | fix(apilog): record these name-lookup 400s in the access log — 补名端点的 400 记入访问日志 |
| ca4279b09ed3 | 2026-12-11 08:07 | A2 | tree == HEAD-ancestor 9651497ee0ec | test(p3): assert HTTP 409 on the message-read idempotency conflict — 消息已读幂等冲突断言 HTTP 409 |
| 17bfd0b593f9 | 2026-12-11 07:59 | A2 | tree == HEAD-ancestor 8408aa1253e5 | feat(scripts): make the mobile boundary probes re-runnable — 把移动端边界探针固化为可重跑脚本 |
| fe1949000f8f | 2026-12-11 07:57 | A2 | tree == HEAD-ancestor d84c5cbe98ed | merge(keelbase): keep the name-lookup result in the access log — 并入补名端点访问日志修正 |
| 6624863210ee | 2026-12-11 07:38 | A2 | tree == HEAD-ancestor 88b1844baee8 | fix(keelbase): keep the name-lookup result in the access log — 补名端点保留访问日志里的结果 |
| 51f8fcbb2570 | 2026-12-11 02:47 | A2 | tree == HEAD-ancestor c617cf52870f | fix(bpm): keep the reject notification inside the SMS log column — 驳回通知限制在短信日志列宽内 |
| e9bfc5184004 | 2026-12-11 02:41 | A2 | tree == HEAD-ancestor 44b63ab74c35 | merge(test): align the H2 unit-test stack with precision and dialect — 并入 H2 单测栈的精度与方言对齐 |
| e8e1126ce473 | 2026-12-10 19:50 | A2 | tree == HEAD-ancestor d05da28217a9 | test(bpm): cover both sms log columns and a long process name — 补齐两列列宽与长流程名用例 |
| 305029466757 | 2026-12-10 18:49 | A2 | tree == HEAD-ancestor 67b129b8954f | fix(host-up): keep ownership across a Docker restart — Docker 重启后仍认自己的容器 |
| 35af9800de14 | 2026-12-10 18:44 | A3 | tree == 66aa300b9b64 (other ref) | docs(handoff): add the create-row and second-person update readings — 补新建行与第二人更新行读数 |
| 6a2f81c0a576 | 2026-12-10 18:44 | A2 | tree == HEAD-ancestor 8ad8511c3a59 | fix(bpm): trim the reject reason to the sms log columns — 驳回理由按短信日志列宽裁剪 |
| c2321230963e | 2026-12-10 18:38 | A3 | tree == fe78d8a72c0c (other ref) | fix(bpm): keep the reject notification inside the SMS log column — 驳回通知限制在短信日志列宽内 |
| 8edc550d4e4a | 2026-12-10 18:36 | A2 | tree == HEAD-ancestor 43eed5902588 | fix(review): close the review findings — 收口复核发现 |
| e797a061265c | 2026-12-10 18:35 | A2 | tree == HEAD-ancestor bcc67a90dc63 | feat(scripts): add a read-only worktree and branch cleanup dry run — 新增只读的 worktree 与分支清理干跑 |
| 410ab157feca | 2026-12-10 18:32 | A2 | tree == HEAD-ancestor 87ca81c5a7ef | merge(keelbase): bound the bypass-log and endpoint inputs — 并入旁路审计与端点入参边界修复 |
| 91acc8564307 | 2026-12-10 18:23 | A2 | tree == HEAD-ancestor dcd950cda584 | merge(ai): route chat tool calls through the governance engine — 并入受治理的聊天工具路径 |
| e1d721088a4f | 2026-12-10 18:22 | A2 | tree == HEAD-ancestor a63af3aaeef6 | merge(sql): add the manual migration for existing data_scope=1 roles — 并入存量 data_scope=1 角色手工迁移件 |
| ff8b9201d26d | 2026-12-10 13:53 | A3 | tree == aa865c6102a1 (other ref) | docs(handoff): record the W23 six-question rerun on the after-value fix — 记录含改后值修复的 W23 六问复跑 |
| b70a710abafc | 2026-12-10 13:53 | A2 | tree == HEAD-ancestor fc0d548cd144 | fix(host-up): own only what this run started — 只认本轮起的容器与提交 |
| b8fbc52eba87 | 2026-12-10 13:50 | A2 | tree == HEAD-ancestor ea0d1bb88f0b | fix(keelbase): refuse malformed name-lookup input — 补名端点拒收畸形入参 |
| 81242fc26c11 | 2026-12-10 13:33 | A2 | tree == HEAD-ancestor 65d74c803476 | feat(sql): add a manual migration for existing data_scope=1 roles — 新增存量 data_scope=1 角色手工迁移件 |
| 5ae43cd1f90c | 2026-12-10 13:13 | A2 | tree == HEAD-ancestor 5c35f0821535 | fix(keelbase): clamp the bypass-log page before the int cast — bypass-log 页码在转 int 前先夹取 |
| 2011a583cb03 | 2026-12-10 13:07 | A2 | tree == HEAD-ancestor 6cb8620774f9 | ci(workflows): move every host-side fixed port out of the ephemeral range — 所有宿主侧固定端口移出临时端口区间 |
| a87b756dad05 | 2026-12-10 13:00 | A2 | tree == HEAD-ancestor 5d5620719532 | fix(mobile): cap the mobile list page number — 给移动端列表页码加上界 |
| 80fbb804bb54 | 2026-12-10 12:56 | A2 | tree == HEAD-ancestor 5592f77ecf82 | feat(ai): route chat tool calls through the governance engine — 聊天工具调用改经受治理引擎 |
| 2a8f67440af8 | 2026-12-10 12:54 | A2 | tree == HEAD-ancestor 3a52ea28537f | fix(host-up): isolate hosts and datastores on a shared machine — 共享机器上隔离宿主与数据存储 |
| 75f08d64daa0 | 2026-12-10 12:48 | A2 | tree == HEAD-ancestor ba0668c72ba0 | chore(mobile): drop an unused import from the response filter — 删除响应过滤器里未使用的 import |
| 15178064cdf1 | 2026-12-10 12:47 | A2 | tree == HEAD-ancestor 7ef6318a5348 | chore(mobile): drop an unused import from the web config — 删除 Web 配置里未使用的 import |
| 3d826249909e | 2026-12-10 12:46 | A2 | tree == HEAD-ancestor bb689b561359 | fix(mobile): register the response filter outside the body ceiling — 把响应过滤器挂在正文上限之外 |
| f03ed0172c74 | 2026-12-10 12:43 | A2 | tree == HEAD-ancestor 6a5170003033 | test(pay,oa): align the H2 unit-test stack with precision and dialect — 让 H2 单测栈与精度及方言对齐 |
| 3a526167222a | 2026-12-10 12:42 | A2 | tree == HEAD-ancestor 5bdfe247a10b | fix(mobile): bound the approval action and message-read inputs — 收紧审批动作与消息已读的入参边界 |
| 802a8c5c668b | 2026-12-10 12:38 | A2 | tree == HEAD-ancestor 7e1c3bb55f33 | ci(workflow): move fixed host ports out of the ephemeral range — 固定宿主端口移出临时端口区间 |
| ab089e017503 | 2026-12-09 23:08 | A2 | tree == HEAD-ancestor 4fce2d6d03a4 | fix(mcp): check the body ceiling before buffering and accept JSON-RPC responses — MCP 闸先判正文上限再缓冲，并放行 JSON-RPC  |
| 2d64ae43a3bc | 2026-12-09 21:04 | B3 | all candidate-side blobs in HEAD ancestry | merge(ai): keep the sample chat tools while MCP is on — 并入「开 MCP 时保留示例聊天工具」 |
| 38b6be139934 | 2026-12-09 21:04 | A2 | tree == HEAD-ancestor 3de8a06a2974 | merge(server): land the Flyway baseline preflight — 并入 Flyway 基线预检 |
| f36c7ab4cebd | 2026-12-09 21:02 | A2 | tree == HEAD-ancestor a735d316f1c1 | test(mcp): run the host MCP gate end to end over real HTTP — 用真实 HTTP 跑通宿主 MCP 闸端到端 |
| 5023dd3b834d | 2026-12-09 21:02 | A2 | tree == HEAD-ancestor a735d316f1c1 | test(mcp): run the host MCP gate end to end over real HTTP — 用真实 HTTP 跑通宿主 MCP 闸端到端 |
| 1f694c2524c0 | 2026-12-09 21:02 | A2 | tree == HEAD-ancestor 43483a09a787 | fix(scripts): reorder the second interleaved comment — 重排第二处逐行配对的双语注释 |
| 1b2251d1799c | 2026-12-09 21:02 | A2 | tree == HEAD-ancestor 43483a09a787 | fix(scripts): reorder the second interleaved comment — 重排第二处逐行配对的双语注释 |
| d6b2a11d0360 | 2026-12-09 21:01 | A2 | tree == HEAD-ancestor b3bf8d6e8386 | merge(security): fold the MCP declaration guard into main — 并入 MCP 声明守卫 |
| 231d1ffbce54 | 2026-12-09 21:01 | A2 | tree == HEAD-ancestor b3bf8d6e8386 | merge(security): fold the MCP declaration guard into main — 并入 MCP 声明守卫 |
| a1e8413a07a4 | 2026-12-09 20:59 | A2 | tree == HEAD-ancestor 6f1a1598f377 | fix(security): refuse an MCP-enabled start that under-declares the host AI path — 拒绝「开 MCP 却少报宿主 AI 路径」的启动 |
| 84dff869fef0 | 2026-12-09 20:59 | A2 | tree == HEAD-ancestor 6f1a1598f377 | fix(security): refuse an MCP-enabled start that under-declares the host AI path — 拒绝「开 MCP 却少报宿主 AI 路径」的启动 |
| fa5467cccedd | 2026-12-09 20:57 | A2 | tree == HEAD-ancestor 8f9fa08b84d9 | docs(handoff): record the since-window checker reading — 补充窗口模式读数 |
| d9ee9753edcc | 2026-12-09 20:57 | A2 | tree == HEAD-ancestor 8f9fa08b84d9 | docs(handoff): record the since-window checker reading — 补充窗口模式读数 |
| b8f214c1c517 | 2026-12-09 20:57 | A2 | tree == HEAD-ancestor fce39fa1f8e1 | docs(handoff): add a second independent re-run round — 追加第二轮独立复跑 |
| b1be55021330 | 2026-12-09 20:57 | A2 | tree == HEAD-ancestor fce39fa1f8e1 | docs(handoff): add a second independent re-run round — 追加第二轮独立复跑 |
| 7c8139e4c90b | 2026-12-09 20:57 | A2 | tree == HEAD-ancestor fb6985ae231b | fix(scripts): reorder the interleaved bilingual comment — 重排一处逐行配对的双语注释 |
| 4b6c8e0c00cc | 2026-12-09 20:57 | A2 | tree == HEAD-ancestor fb6985ae231b | fix(scripts): reorder the interleaved bilingual comment — 重排一处逐行配对的双语注释 |
| c5e4f1906983 | 2026-12-09 20:55 | A2 | tree == HEAD-ancestor 808fe6c1a8f9 | fix(sql): add the Oracle, SQL Server and DM8 upgrade files — 补齐 Oracle、SQL Server、DM8 升级件 |
| c39cd13bf011 | 2026-12-09 20:55 | B1 | patch-id == HEAD commit 8d69078142f4 | fix(sql): add the Oracle, SQL Server and DM8 upgrade files — 补齐 Oracle、SQL Server、DM8 升级件 |
| 7fc269783fcf | 2026-12-09 20:55 | A2 | tree == HEAD-ancestor 8d69078142f4 | fix(sql): add the Oracle, SQL Server and DM8 upgrade files — 补齐 Oracle、SQL Server、DM8 升级件 |
| 79002dfa747e | 2026-12-09 20:55 | B1 | patch-id == HEAD commit 8d69078142f4 | fix(sql): add the Oracle, SQL Server and DM8 upgrade files — 补齐 Oracle、SQL Server、DM8 升级件 |
| 4083ceaf9596 | 2026-12-09 20:55 | B1 | patch-id == HEAD commit 8d69078142f4 | fix(sql): add the Oracle, SQL Server and DM8 upgrade files — 补齐 Oracle、SQL Server、DM8 升级件 |
| 258056556ad8 | 2026-12-09 20:55 | A2 | tree == HEAD-ancestor 8d69078142f4 | fix(sql): add the Oracle, SQL Server and DM8 upgrade files — 补齐 Oracle、SQL Server、DM8 升级件 |
| d83c0cc76be2 | 2026-12-09 20:29 | A2 | tree == HEAD-ancestor fda9711e85bd | merge(walkthrough): land the W23 non-developer walkthrough — 并入 W23 非开发者走查 |
| 549e99bca349 | 2026-12-09 20:29 | A2 | tree == HEAD-ancestor fda9711e85bd | merge(walkthrough): land the W23 non-developer walkthrough — 并入 W23 非开发者走查 |
| fd69f8dbbadc | 2026-12-09 20:29 | A2 | tree == HEAD-ancestor 4b1e22087462 | feat(scripts): one command from a clean checkout to the Java host — 一条命令从干净检出起 Java 宿主 |
| 1e7c6aad90bd | 2026-12-09 20:29 | A2 | tree == HEAD-ancestor 4b1e22087462 | feat(scripts): one command from a clean checkout to the Java host — 一条命令从干净检出起 Java 宿主 |
| badf6537ca07 | 2026-12-09 20:29 | A2 | tree == HEAD-ancestor e7b23c653953 | merge(conformance): record W20 pre-merge re-verification — 并入 W20 合并前复验记录 |
| 87f968dbd82d | 2026-12-09 20:29 | A2 | tree == HEAD-ancestor e7b23c653953 | merge(conformance): record W20 pre-merge re-verification — 并入 W20 合并前复验记录 |
| 8ec07f1e783c | 2026-12-09 20:28 | A2 | tree == HEAD-ancestor b9b26fe6e622 | merge(security): close the MCP gate's JSON-RPC body and envelope gaps — 补齐 MCP 闸的 JSON-RPC 正文与信封缺口 |
| 054705cf4a48 | 2026-12-09 20:28 | A2 | tree == HEAD-ancestor b9b26fe6e622 | merge(security): close the MCP gate's JSON-RPC body and envelope gaps — 补齐 MCP 闸的 JSON-RPC 正文与信封缺口 |
| fd724e837cf5 | 2026-12-09 20:28 | A2 | tree == HEAD-ancestor ae177b692fac | docs(w23): keep the walkthrough's raw readings in tracked files — 走查原始读数改为可跟踪文件 |
| c16119e71739 | 2026-12-09 20:28 | A2 | tree == HEAD-ancestor ae177b692fac | docs(w23): keep the walkthrough's raw readings in tracked files — 走查原始读数改为可跟踪文件 |
| f4d6f52e25ed | 2026-12-09 20:26 | A2 | tree == HEAD-ancestor d60be02bb423 | docs(w23): record the AI-simulated non-developer walkthrough — 记录 AI 模拟的非开发者走查 |
| b7201b754f53 | 2026-12-09 20:26 | A2 | tree == HEAD-ancestor d60be02bb423 | docs(w23): record the AI-simulated non-developer walkthrough — 记录 AI 模拟的非开发者走查 |
| e90907af8f46 | 2026-12-09 20:24 | A2 | tree == HEAD-ancestor b1914703e2b6 | docs(handoff): record W20 pre-merge re-verification on current main — 记录 W20 在当前 main 上的合并前复验 |
| 8e5c715f8d17 | 2026-12-09 20:24 | A2 | tree == HEAD-ancestor b1914703e2b6 | docs(handoff): record W20 pre-merge re-verification on current main — 记录 W20 在当前 main 上的合并前复验 |
| d863a8e4800e | 2026-12-09 20:24 | A2 | tree == HEAD-ancestor 27b5ec1a9e02 | merge(readme): name the v1.25 action the host does not use — 并入宿主未用 v1.25 动作的点名 |
| bcb49b09823d | 2026-12-09 20:24 | A2 | tree == HEAD-ancestor 27b5ec1a9e02 | merge(readme): name the v1.25 action the host does not use — 并入宿主未用 v1.25 动作的点名 |
| af073f3d7efb | 2026-12-09 20:24 | A2 | tree == HEAD-ancestor c51c1f3cb4a1 | merge(conformance): land the W20 negative business-state scenarios — 并入 W20 业务状态负向三场景 |
| a94b6fb23c98 | 2026-12-09 20:24 | A2 | tree == HEAD-ancestor c51c1f3cb4a1 | merge(conformance): land the W20 negative business-state scenarios — 并入 W20 业务状态负向三场景 |
| 4cbb10e71787 | 2026-12-09 20:21 | A2 | tree == HEAD-ancestor ffa57a07f24c | fix(security): close the MCP gate's JSON-RPC body and envelope gaps — 补齐 MCP 闸的 JSON-RPC 正文与信封缺口 |
| 0a10315c61c6 | 2026-12-09 20:21 | A2 | tree == HEAD-ancestor ffa57a07f24c | fix(security): close the MCP gate's JSON-RPC body and envelope gaps — 补齐 MCP 闸的 JSON-RPC 正文与信封缺口 |
| e92fac992fb8 | 2026-12-09 20:16 | A2 | tree == HEAD-ancestor e669fd190ab8 | test(conformance): add W20 negative business-state scenarios — 新增 W20 负向业务状态三场景 |
| 9004f4e81760 | 2026-12-09 20:16 | A2 | tree == HEAD-ancestor e669fd190ab8 | test(conformance): add W20 negative business-state scenarios — 新增 W20 负向业务状态三场景 |
| f882a446bf2c | 2026-12-09 20:16 | A2 | tree == HEAD-ancestor c51c1f3cb4a1 | docs(handoff): re-take W20 readings on a rebuilt stack — 重建栈后重取 W20 读数 |
| 75c1ec7bdc1b | 2026-12-09 20:16 | A2 | tree == HEAD-ancestor c51c1f3cb4a1 | docs(handoff): re-take W20 readings on a rebuilt stack — 重建栈后重取 W20 读数 |
| 1e751d20ce72 | 2026-12-09 20:14 | A2 | tree == HEAD-ancestor 8676869d317a | Merge remote-tracking branch 'origin/main' |
| 0e8987eff11b | 2026-12-09 20:14 | A2 | tree == HEAD-ancestor 8676869d317a | Merge remote-tracking branch 'origin/main' |
| 3038781685b0 | 2026-12-09 18:59 | A3 | tree == a7be91558d27 (other ref) | docs(handoff): attach the two W37 run logs — 补交 W37 两份运行日志 |
| 13928ce2796d | 2026-12-09 18:56 | A3 | tree == df6987d6a3f3 (other ref) | docs(handoff): rerun "one employee's day" at the current tip — 在当前 tip 复跑「一个员工的一天」 |
| f1a1165a0642 | 2026-12-09 18:56 | A2 | tree == HEAD-ancestor 7e827196d207 | fix(scripts): put the gate manifest and boundary scan back to green — 让门禁清单与边界扫描恢复全绿 |
| d4c0e5966616 | 2026-12-09 18:43 | A3 | tree == c7b6b3097686 (other ref) | docs(w17): record the PostgreSQL drill D readings — 记录演练 D 的 PostgreSQL 读数 |
| 5e04b544d85f | 2026-12-09 18:33 | A3 | tree == f8701af6194a (other ref) | Merge commit '7f7fd49f29' into claude/w22-realstack-1209-av |
| 95b6a16952ae | 2026-12-09 14:01 | A2 | tree == HEAD-ancestor 510a81b0317d | merge(test): land the full regression record — 并入完整回归记录 |
| 4d0a7ac4d7e8 | 2026-12-09 14:01 | A2 | tree == HEAD-ancestor c34263e1a915 | merge(conformance): land the P3 boundary probes — 并入 P3 五类边界探针 |
| f89b3cbd5948 | 2026-12-09 14:00 | A2 | tree == HEAD-ancestor 80df1cab6054 | merge(mcp): require the super-administrator role at the MCP gate — MCP 闸收紧为超管角色 |
| 4ea3da147efe | 2026-12-09 13:59 | A2 | tree == HEAD-ancestor 69c31c45f898 | docs(handoff): record the full post-merge regression — 记录合并后完整回归 |
| e7b4fdc97ae2 | 2026-12-09 13:57 | A2 | tree == HEAD-ancestor 84b74c71283b | test(mcp): re-probe the role gate over real HTTP — 真实 HTTP 复测角色闸 |
| c9b2debe5ec4 | 2026-12-09 13:48 | A2 | tree == HEAD-ancestor b02448e7accf | merge(mcp): tighten route A's guard and boundary check before it is relied on — 并入路线 A 的守卫与边界检查收紧 |
| 1c769fbb9536 | 2026-12-09 13:40 | A2 | tree == HEAD-ancestor ba7c787566d8 | fix(mcp): tighten the A-1/A-2 merge preconditions — 收紧 A-1/A-2 的合并前置 |
| 8498cb135723 | 2026-12-09 13:37 | A2 | tree == HEAD-ancestor 6e706406700e | merge(system): default the role data-scope column to SELF — 并入角色数据范围列默认收口 |
| 27399a814f7e | 2026-12-09 13:35 | A2 | tree == HEAD-ancestor ea8d96f74046 | feat(scripts): probe the five P3 boundaries on a real stack — 真栈探针覆盖 P3 五类边界 |
| f69ffb3b831d | 2026-12-09 13:31 | A2 | tree == HEAD-ancestor d19eec5727b2 | merge(mcp): land route A, so an MCP-enabled host publishes no ungoverned tools — 并入路线 A：开启 MCP 的宿主不再发布未受治理的工具 |
| 39a2aab6f510 | 2026-12-09 13:30 | A2 | tree == HEAD-ancestor 15912f0f4e30 | fix(system): default the role scope column to SELF — 角色数据范围列默认改为仅本人 |
| e11467838ec5 | 2026-12-09 13:28 | A2 | tree == HEAD-ancestor d19eec5727b2 | feat(mcp): stop publishing ungoverned tools while MCP is on — 开 MCP 时不再发布未受治理的工具 |
| 56ceff95618b | 2026-12-09 13:24 | A2 | tree == HEAD-ancestor 751cf79d015f | fix(mcp): require the super administrator role at the MCP gate — MCP 闸改为要求超管角色 |
| 086a82414cea | 2026-12-09 13:18 | A3 | tree == 4c6b81979014 (other ref) | docs(dev): record the Flyway baseline rule for legacy databases — 登记旧库的 Flyway 基线规则 |
| 7924d8fff04d | 2026-12-09 12:58 | A2 | tree == HEAD-ancestor 5455ef64fc73 | merge(scripts): land the CI job enumeration checker — 并入 CI 全 job 枚举核对脚本 |
| 48dc966ffa46 | 2026-12-09 12:51 | A2 | tree == HEAD-ancestor 7f7fd49f2933 | fix(crm): record the written after-values on update audit rows — 更新类审计行记下改后字段值 |
| 4982b445e96f | 2026-12-09 12:47 | A2 | tree == HEAD-ancestor 83264cfd7446 | feat(scripts): enumerate every CI job of a run — 枚举一次运行的全部 CI job |
| 614c633709be | 2026-12-09 12:47 | A2 | tree == HEAD-ancestor 22ebcdde3a32 | merge(mcp): land the streamable gate probe — 并入 streamable 闸探针读数 |
| 2061f420e8ba | 2026-12-09 12:18 | A2 | tree == HEAD-ancestor 75cf923d37ea | test(mcp): probe the streamable gate with an ordinary console user — 用普通控制台用户探 streamable 闸 |
| 5b66c3b96f23 | 2026-12-09 12:18 | A2 | tree == HEAD-ancestor 0a5d1289ee5a | docs(handoff): record the 35-commit main post-merge regression — 记录 35 笔 main 合并后回归 |
| 0fd5f86bdf67 | 2026-12-09 12:14 | A3 | tree == f8ce12354555 (other ref) | fix(mcp): check the body ceiling before buffering and accept JSON-RPC responses — MCP 闸先判正文上限再缓冲，并放行 JSON-RPC  |
| 372670c4a65b | 2026-12-09 12:00 | A2 | tree == HEAD-ancestor 08ebc0eff28e | merge(scripts): land the one-command Java host bring-up — 并入 Java 宿主一键起栈 |
| df0e83d5456d | 2026-12-09 08:35 | A2 | tree == HEAD-ancestor 2e591c55f5a5 | merge(scripts): fold in the second bilingual comment reorder — 补入第二处双语注释重排 |
| 64a93bbc0e39 | 2026-12-09 08:35 | A2 | tree == HEAD-ancestor f2fbf84bb7d5 | merge(mcp): land the real-HTTP MCP gate verification — 并入 MCP 闸真实 HTTP 验证 |
| cba05d36a626 | 2026-12-09 08:34 | A2 | tree == HEAD-ancestor a735d316f1c1 | test(mcp): run the host MCP gate end to end over real HTTP — 用真实 HTTP 跑通宿主 MCP 闸端到端 |
| 5cc42566dd2d | 2026-12-09 08:34 | A2 | tree == HEAD-ancestor 030b4d44bbc7 | merge(conformance): fold in the second W20 re-run round — 补入 W20 第二轮复跑读数 |
| fa45886cc753 | 2026-12-09 08:34 | A2 | tree == HEAD-ancestor 43483a09a787 | fix(scripts): reorder the second interleaved comment — 重排第二处逐行配对的双语注释 |
| 9990f43ed1ed | 2026-12-09 08:34 | A2 | tree == HEAD-ancestor e0c6b6733ce1 | merge(scripts): reorder the interleaved bilingual comment — 重排逐行配对的双语注释 |
| 852f0a06f0e8 | 2026-12-09 08:33 | A2 | tree == HEAD-ancestor b3bf8d6e8386 | merge(security): fold the MCP declaration guard into main — 并入 MCP 声明守卫 |
| e84e1752909e | 2026-12-09 08:29 | A2 | tree == HEAD-ancestor 6f1a1598f377 | fix(security): refuse an MCP-enabled start that under-declares the host AI path — 拒绝「开 MCP 却少报宿主 AI 路径」的启动 |
| d300fbdf81ee | 2026-12-09 08:26 | A2 | tree == HEAD-ancestor 8f9fa08b84d9 | docs(handoff): record the since-window checker reading — 补充窗口模式读数 |
| 3319be696771 | 2026-12-09 08:26 | A2 | tree == HEAD-ancestor fb6985ae231b | fix(scripts): reorder the interleaved bilingual comment — 重排一处逐行配对的双语注释 |
| 66b2a5e4057e | 2026-12-09 08:25 | A2 | tree == HEAD-ancestor fce39fa1f8e1 | docs(handoff): add a second independent re-run round — 追加第二轮独立复跑 |
| afbb01362ad7 | 2026-12-09 07:37 | A2 | tree == HEAD-ancestor fda9711e85bd | merge(walkthrough): land the W23 non-developer walkthrough — 并入 W23 非开发者走查 |
| 5583b92cc1e0 | 2026-12-09 07:37 | A2 | tree == HEAD-ancestor e7b23c653953 | merge(conformance): record W20 pre-merge re-verification — 并入 W20 合并前复验记录 |
| 2531a894a66b | 2026-12-09 07:36 | A2 | tree == HEAD-ancestor 4b1e22087462 | feat(scripts): one command from a clean checkout to the Java host — 一条命令从干净检出起 Java 宿主 |
| 5c216e23254d | 2026-12-09 07:35 | A2 | tree == HEAD-ancestor b9b26fe6e622 | merge(security): close the MCP gate's JSON-RPC body and envelope gaps — 补齐 MCP 闸的 JSON-RPC 正文与信封缺口 |
| 98eebc7400fd | 2026-12-09 07:34 | A2 | tree == HEAD-ancestor ae177b692fac | docs(w23): keep the walkthrough's raw readings in tracked files — 走查原始读数改为可跟踪文件 |
| 993cb0660486 | 2026-12-09 07:32 | A2 | tree == HEAD-ancestor d60be02bb423 | docs(w23): record the AI-simulated non-developer walkthrough — 记录 AI 模拟的非开发者走查 |
| d5ce0d809cfd | 2026-12-09 07:28 | A2 | tree == HEAD-ancestor b1914703e2b6 | docs(handoff): record W20 pre-merge re-verification on current main — 记录 W20 在当前 main 上的合并前复验 |
| d98f62a10584 | 2026-12-09 07:28 | A2 | tree == HEAD-ancestor 27b5ec1a9e02 | merge(readme): name the v1.25 action the host does not use — 并入宿主未用 v1.25 动作的点名 |
| 0b42357138cd | 2026-12-09 07:27 | A2 | tree == HEAD-ancestor c51c1f3cb4a1 | merge(conformance): land the W20 negative business-state scenarios — 并入 W20 业务状态负向三场景 |
| 6dd222ce83d4 | 2026-12-09 07:22 | A2 | tree == HEAD-ancestor ffa57a07f24c | fix(security): close the MCP gate's JSON-RPC body and envelope gaps — 补齐 MCP 闸的 JSON-RPC 正文与信封缺口 |
| 11bbcf468c1d | 2026-12-09 07:11 | A2 | tree == HEAD-ancestor 8676869d317a | Merge remote-tracking branch 'origin/main' |
| d16269871e80 | 2026-12-08 20:32 | A2 | tree == HEAD-ancestor 593e5bf41ce3 | feat(conformance): register the two inert Quartz AI jobs in a checked annex — 惰性 Quartz AI job 纳入可校验登记 |
| 9a346e9cb997 | 2026-12-08 20:19 | A2 | tree == HEAD-ancestor 9175ba4189f6 | merge(audit): fold the audit transaction boundary and crash drills into main — 并入审计事务边界与崩溃演练 |
| 5115f4ad7a16 | 2026-12-08 20:19 | A2 | tree == HEAD-ancestor 9175ba4189f6 | merge(audit): fold the audit transaction boundary and crash drills into main — 并入审计事务边界与崩溃演练 |
| e5a1fa1433f5 | 2026-12-08 20:19 | A2 | tree == HEAD-ancestor c8c70d11eb6e | merge(security): fold the MCP administrator auth gate into main — 并入宿主 MCP 认证闸 |
| 1d77f8f7fbec | 2026-12-08 20:19 | A2 | tree == HEAD-ancestor c8c70d11eb6e | merge(security): fold the MCP administrator auth gate into main — 并入宿主 MCP 认证闸 |
| 597bbd19d566 | 2026-12-08 20:16 | A2 | tree == HEAD-ancestor c51c1f3cb4a1 | docs(handoff): re-take W20 readings on a rebuilt stack — 重建栈后重取 W20 读数 |
| 883fa57ac76f | 2026-12-08 20:12 | A2 | tree == HEAD-ancestor 6f5820547f52 | docs(audit): add and pass Drill C, the real W2 process kill — 补上并跑通演练 C（W2 真实进程硬杀） |
| 503f6427aff9 | 2026-12-08 20:12 | A2 | tree == HEAD-ancestor 6f5820547f52 | docs(audit): add and pass Drill C, the real W2 process kill — 补上并跑通演练 C（W2 真实进程硬杀） |
| 6c48727460c2 | 2026-12-08 20:10 | A2 | tree == HEAD-ancestor e669fd190ab8 | test(conformance): add W20 negative business-state scenarios — 新增 W20 负向业务状态三场景 |
| 9e3372286f85 | 2026-12-08 20:06 | A2 | tree == HEAD-ancestor 6dab8bc70ec8 | merge(governance): land the self-confirmation regression fix — 并入本人确认回归修复 |
| 30c2453953d3 | 2026-12-08 20:06 | A2 | tree == HEAD-ancestor 6dab8bc70ec8 | merge(governance): land the self-confirmation regression fix — 并入本人确认回归修复 |
| c26766a9d91c | 2026-12-08 20:05 | A2 | tree == HEAD-ancestor 90bcbe344ef5 | docs(audit): add and pass Drill B, the W1 abort drill — 补上并跑通演练 B（W1 中止演练） |
| 51942adb92c1 | 2026-12-08 20:05 | A2 | tree == HEAD-ancestor 90bcbe344ef5 | docs(audit): add and pass Drill B, the W1 abort drill — 补上并跑通演练 B（W1 中止演练） |
| e67ab49e8d38 | 2026-12-08 20:05 | A2 | tree == HEAD-ancestor 6dab8bc70ec8 | fix(governance): stop pairing the operator's own confirmation as an approver — 本人确认不再被读成第二人 |
| b134f2ec8d18 | 2026-12-08 20:05 | A2 | tree == HEAD-ancestor 6dab8bc70ec8 | fix(governance): stop pairing the operator's own confirmation as an approver — 本人确认不再被读成第二人 |
| 3b30125237af | 2026-12-08 20:00 | A2 | tree == HEAD-ancestor 3952e49de927 | fix(security): gate the host MCP endpoints behind an administrator token — 宿主 MCP 端点加管理员令牌闸 |
| 17c99c267176 | 2026-12-08 20:00 | A2 | tree == HEAD-ancestor 3952e49de927 | fix(security): gate the host MCP endpoints behind an administrator token — 宿主 MCP 端点加管理员令牌闸 |
| 7def169bc5bd | 2026-12-08 19:57 | A2 | tree == HEAD-ancestor bec51272d8ce | docs(audit): record Drill A's passing surefire reading — 记录演练 A 的 surefire 通过读数 |
| 54aea1ef5096 | 2026-12-08 19:57 | A2 | tree == HEAD-ancestor bec51272d8ce | docs(audit): record Drill A's passing surefire reading — 记录演练 A 的 surefire 通过读数 |
| d987ffb0edc5 | 2026-12-08 19:49 | A2 | tree == HEAD-ancestor 77c486f61101 | docs(audit): declare the audit/business transaction boundary and design the crash drills — 声明审计与业务写的事务边界并设计崩溃演 |
| c911f06ec62c | 2026-12-08 19:49 | A2 | tree == HEAD-ancestor 77c486f61101 | docs(audit): declare the audit/business transaction boundary and design the crash drills — 声明审计与业务写的事务边界并设计崩溃演 |
| 94237f05eb78 | 2026-12-08 19:44 | A2 | tree == HEAD-ancestor 0d84d5954c5d | docs(readme): name the v1.25 action the host does not use — 点名宿主未使用的 v1.25 动作 |
| 32a2e5e114d0 | 2026-12-08 19:44 | A2 | tree == HEAD-ancestor 0d84d5954c5d | docs(readme): name the v1.25 action the host does not use — 点名宿主未使用的 v1.25 动作 |
| df67e2a7db52 | 2026-12-08 08:45 | A2 | tree == HEAD-ancestor 35ffc6eedd3d | merge(system): land the data-scope default fix — 并入新角色默认数据范围收口 |
| d2213950bab7 | 2026-12-08 08:44 | A2 | tree == HEAD-ancestor cd2f2fd06946 | merge(readme): fold the host pin declaration into main — 并入宿主 pin 与能力声明 |
| 8a1e55c9f196 | 2026-12-08 07:43 | A2 | tree == HEAD-ancestor ba10588fff7b | fix(governance): name the second approver and its source row on the audit chain — 审计链第五问点名第二人并写明来源行 |
| e271f53f59a3 | 2026-12-08 07:41 | A2 | tree == HEAD-ancestor 593e5bf41ce3 | feat(conformance): register the two inert Quartz AI jobs in a checked annex — 惰性 Quartz AI job 纳入可校验登记 |
| 6d05539a73f2 | 2026-12-08 07:41 | A2 | tree == HEAD-ancestor 593e5bf41ce3 | feat(conformance): register the two inert Quartz AI jobs in a checked annex — 惰性 Quartz AI job 纳入可校验登记 |
| 9eab9d3f18a9 | 2026-12-08 07:40 | A2 | tree == HEAD-ancestor 6e22652fd484 | docs(readme): state the host pin and its contract capability — 写明宿主 pin 与契约能力 |
| bb499d480893 | 2026-12-08 07:19 | A2 | tree == HEAD-ancestor c12d08ae6e76 | test(real-stack): read the admin nickname and the ledger row the decision names — 按部署数据读管理员昵称、按台账行读裁决结果 |
| 56de43f682b2 | 2026-12-08 07:19 | A2 | tree == HEAD-ancestor b5bb4d11db73 | fix(system): default new business roles to their own rows — 新业务角色默认只看本人 |
| 6f7d473e5ada | 2026-12-08 00:07 | A2 | tree == HEAD-ancestor 0fdfc9093d7e | feat(mobile): enable the org feature flag by default — 通讯录功能开关默认开启 |
| 3f2af9150588 | 2026-12-08 00:07 | B1 | patch-id == HEAD commit 391cdd432f63 | feat(mobile): enable the org feature flag by default — 通讯录功能开关默认开启 |
| 24fc097d8c5a | 2026-12-08 00:07 | A2 | tree == HEAD-ancestor 0fdfc9093d7e | feat(mobile): enable the org feature flag by default — 通讯录功能开关默认开启 |
| 01dd881b7adf | 2026-12-08 00:07 | A2 | tree == HEAD-ancestor 0fdfc9093d7e | feat(mobile): enable the org feature flag by default — 通讯录功能开关默认开启 |
| eba649db44a6 | 2026-12-07 13:58 | B1 | patch-id == HEAD commit 391cdd432f63 | feat(mobile): enable the org feature flag by default — 通讯录功能开关默认开启 |
| 21add651b9b2 | 2026-12-07 13:58 | A2 | tree == HEAD-ancestor 1e840cd0a384 | merge(mobile): land the BFF real-stack verification — 并入移动 BFF 真栈验证 |
| cdb63b221dc8 | 2026-12-07 13:57 | A2 | tree == HEAD-ancestor 89889331aa32 | fix(mobile): enable the org feature now that the directory exists — 通讯录已落地，默认开启 org 开关 |
| 06ff073a8a7a | 2026-12-07 13:31 | A2 | tree == HEAD-ancestor 82e1c58a73ef | test(mobile): verify the BFF end to end on the real stack — 真栈验证移动 BFF 端到端 |
| f74cae9f2f22 | 2026-12-07 13:26 | A2 | tree == HEAD-ancestor 930d18f13cbe | merge(acceptance): land the one-employee-day acceptance baseline — 并入「一个员工的一天」验收基线 |
| 6abe9a1f2970 | 2026-12-07 13:24 | A2 | tree == HEAD-ancestor 9440d393bbae | test(acceptance): compare the BFF message face too — 一并比对 BFF 消息面 |
| 7e70f5b15739 | 2026-12-07 13:24 | A2 | tree == HEAD-ancestor 70b11ed7d7ba | merge(mobile): land the read-only org directory — 并入只读通讯录 |
| a22625698629 | 2026-12-07 13:23 | A2 | tree == HEAD-ancestor 70b11ed7d7ba | feat(mobile): add the read-only org directory — 移动 BFF 增加只读通讯录 |
| b798beb92f02 | 2026-12-07 13:23 | A2 | tree == HEAD-ancestor d76377550154 | test(acceptance): stop calling the BFF endpoints unimplemented — 不再声称 BFF 端点未实现 |
| 4d4398057369 | 2026-12-07 13:22 | A2 | tree == HEAD-ancestor f6e2fdf7b0fa | test(acceptance): align the BFF parity block with the mobile v1 contract — 按移动 BFF 契约对齐一致性块 |
| 907a8d8a40d9 | 2026-12-07 13:21 | A2 | tree == HEAD-ancestor ba1baefb66d5 | fix(infra): let the database file client answer presigned reads — 数据库文件客户端可答预签名读取 |
| a24808c8eefa | 2026-12-07 13:19 | A2 | tree == HEAD-ancestor df37846f7196 | feat(mobile): add in-app message list and read — 移动 BFF 增加站内信列表与已读 |
| afbfba17185e | 2026-12-07 13:16 | A2 | tree == HEAD-ancestor 039a86f48d32 | feat(mobile): add approval detail and actions — 移动 BFF 增加审批详情与动作 |
| 2ec2741dea20 | 2026-12-07 13:16 | A2 | tree == HEAD-ancestor afeca7860d7f | test(acceptance): add the one-employee-day admin-api scenario run — 新增「一个员工的一天」admin-api 验收脚本 |
| e9336394369b | 2026-12-07 13:08 | A2 | tree == HEAD-ancestor 50aaea56177a | feat(mobile): add the thin mobile BFF v1 — 新增薄移动 BFF v1 |
| cfcaf6bc6621 | 2026-12-07 08:53 | A2 | tree == HEAD-ancestor d3f50f1297d6 | merge(ai1): land the leak-injection proxy and the tenant-1 fingerprint — 并入泄漏注入代理与 tenant-1 场景指纹 |
| c03dd47ffcf7 | 2026-12-07 08:39 | A2 | tree == HEAD-ancestor 8d02596d95a9 | test(ai1): add a leak-injection proxy in front of the real host — 在真实宿主前加泄漏注入代理 |
| 7fe316065f25 | 2026-12-07 07:45 | A2 | tree == HEAD-ancestor aeafaefed646 | fix(gates): read the caller's confirmations from the product surface — 门禁改从产品面读调用方确认 |
| 3eb8630716f3 | 2026-12-07 07:40 | A2 | tree == HEAD-ancestor b408749ef0f6 | test(ai1): fingerprint the tenant-1 scene across tenant B's reads — 越界读前后给 tenant-1 场景留指纹 |
| f87be94fc430 | 2026-12-07 07:38 | A2 | tree == HEAD-ancestor 6e3fc6ebae04 | fix(comments): state the unserved audit route's real status — 校正未提供审计路由的注释说法 |
| 6ab15956d629 | 2026-12-07 07:24 | A2 | tree == HEAD-ancestor 84246e5253eb | fix(ui): retire the unserved effect-audit read and revoke in the assistant — 下架未提供的效果审计读面并在助手内撤销 |
| ea4b1a2829eb | 2026-12-07 07:19 | A3 | tree == 5932b88f1d73 (other ref) | fix(audit): remove the action center's dead audit read and wire the assistant revoke — 下架行动中心的死审计读门并接通助手撤销 |
| be39680e0f3f | 2026-12-07 07:10 | A2 | tree == HEAD-ancestor 88057c306c35 | fix(codegen): emit the generated tool's header English-first — 生成器头部注释改为英文块在前 |
| f6e583bdf98e | 2026-12-07 07:08 | A2 | tree == HEAD-ancestor cf5ab5a87594 | fix(codegen): emit the generated tool's route comment English-first — 生成器路由注释改为英文在前 |
| dece6204b7a3 | 2026-12-04 20:54 | B1 | patch-id == HEAD commit da438abe2c8f | docs(governance): cite the boundary sentence's role+date approval where the sentence is used — 边界句在用到它的地方引用「角色 |
| cef3349e00c4 | 2026-12-04 20:54 | A2 | tree == HEAD-ancestor da438abe2c8f | docs(governance): cite the boundary sentence's role+date approval where the sentence is used — 边界句在用到它的地方引用「角色 |
| e4ec4c9bd811 | 2026-12-04 20:50 | B1 | patch-id == HEAD commit 1f347ba27e20 | docs(n5): read the runtime pin from the pom instead of hard-coding it — N5 清单改为从 pom 读运行时 pin |
| 709d05dde429 | 2026-12-04 20:50 | A2 | tree == HEAD-ancestor 1f347ba27e20 | docs(n5): read the runtime pin from the pom instead of hard-coding it — N5 清单改为从 pom 读运行时 pin |
| 4ed90f3829fb | 2026-12-04 13:24 | A2 | tree == HEAD-ancestor 8d124f238c02 | merge(deploy): activate the keelbase profile in the demo stack — 并入：demo 栈启用 keelbase profile |
| f6de0f51b0d6 | 2026-12-04 13:23 | A2 | tree == HEAD-ancestor ceb1cc6efa40 | fix(deploy): activate the keelbase profile in the demo stack — demo 栈启用 keelbase profile |
| e239d6d173e0 | 2026-12-04 13:23 | A2 | tree == HEAD-ancestor f8616bbf32b5 | docs(handoff): the tenant-B gate is mounted in the knowledge suite — tenant-B 门已挂进 knowledge 套件 |
| bc6b9a0e8d0a | 2026-12-04 13:22 | A2 | tree == HEAD-ancestor 9785d9ac18a1 | test(ai1): mount the tenant-B gate in the knowledge suite — 把 tenant-B 门挂进 knowledge 套件 |
| 01eba1fc9c76 | 2026-12-04 13:17 | A2 | tree == HEAD-ancestor 2a6b2e987ce8 | feat(ai1): assemble the embedding model from the environment and bind the console assistant — 嵌入按环境变量装配，助手绑定幂等 |
| 210494d68abf | 2026-12-04 13:15 | A2 | tree == HEAD-ancestor d14a0217c1b7 | test(ai1): a real tenant-B caller proves the row-level filter — 用真实 tenant-B 调用方验证行级过滤 |
| 19578bf4335b | 2026-12-04 13:15 | A2 | tree == HEAD-ancestor 36380b4e57e2 | feat(gates): wire the AI1 knowledge gate as an explicit skip — 接入 AI1 知识库门，显式跳过 |
| 76fde83cbccc | 2026-12-04 13:13 | A2 | tree == HEAD-ancestor 597d5e99d115 | fix(deploy): activate the keelbase profile in the customer stack — 客户栈启用 keelbase profile |
| b37460986ccd | 2026-12-04 13:05 | A2 | tree == HEAD-ancestor 7e24a65a7b4a | test(ai1): add the knowledge-path scenario gate with an explicit skip — 新增 AI1 知识库路径场景门，缺嵌入模型时显式跳过 |
| edc526057445 | 2026-12-04 12:54 | A3 | tree == d0c7d2ae187b (other ref) | docs(host): record the dev-up P2 verification and the after-19:00 rerun — 记录 dev-up P2 复核与 19:00 后复跑 |
| b751c49819e8 | 2026-12-04 12:51 | A2 | tree == HEAD-ancestor f3cc45e0fb21 | docs(handoff): re-verify the landed Vue-Pro handoff files and record cleanup advice — 复核 Vue-Pro 在途交接件的落盘并记录清理 |
| a51b5dd23092 | 2026-12-04 12:51 | A2 | tree == HEAD-ancestor b0c27b741cb9 | fix(host): close the four dev-up P2s — 收掉 dev-up 的四项 P2 |
| 8b0dfbf2cbd6 | 2026-12-04 12:10 | A2 | tree == HEAD-ancestor a61b01ca9d18 | chore(deploy): force LF in the customer-environment directory — 客户环境目录强制 LF |
| dbf57867bcf3 | 2026-12-04 12:10 | A2 | tree == HEAD-ancestor 9817ab04813a | feat(deploy): add a self-contained customer-environment compose v0 — 新增客户环境自足 compose v0 |
| 107fc4e77f1c | 2026-12-04 12:05 | A2 | tree == HEAD-ancestor 604bb3620035 | docs(handoff): record the Vue-Pro in-flight files and the ai1 branch relations — 记录 Vue-Pro 在途文件与 ai1 分支关系 |
| c3d5b070124d | 2026-12-04 12:04 | A2 | tree == HEAD-ancestor bd8ab07709dc | chore(handoff): land the pending handoff records from the main checkout — 落盘主检出里的在途交接件 |
| 90fbc511b88a | 2026-12-04 12:03 | A2 | tree == HEAD-ancestor 8430ac8f0573 | merge(host): the local stack wrapper — 并入：宿主本地一键起栈包装 |
| 74ea6f01cbec | 2026-12-04 12:01 | A2 | tree == HEAD-ancestor 07c1d66ac122 | feat(host): add a one-command local stack wrapper — 新增宿主本地一键起栈包装 |
| efc6fa53cd40 | 2026-12-04 08:21 | B1 | patch-id == HEAD commit da438abe2c8f | docs(governance): cite the boundary sentence's role+date approval where the sentence is used — 边界句在用到它的地方引用「角色 |
| 988428397a3f | 2026-12-04 08:19 | A2 | tree == HEAD-ancestor 60be3970abff | docs(handoff): record the landed cherry-pick SHAs — 记录落盘后的新提交号 |
| 2a46b85e2931 | 2026-12-04 08:17 | A2 | tree == HEAD-ancestor bdef4b8d43fe | docs(handoff): record the AI1 empty-state slice and the pending work — 记录 AI1 空态切片与在途工作 |
| a176ba6c07ec | 2026-12-04 08:15 | A2 | tree == HEAD-ancestor ab362393eec2 | feat(host-ui): guide knowledge-base creation when no embedding model exists — 无嵌入模型时引导知识库创建 |
| 92a347dbede6 | 2026-12-04 08:14 | B1 | patch-id == HEAD commit 1f347ba27e20 | docs(n5): read the runtime pin from the pom instead of hard-coding it — N5 清单改为从 pom 读运行时 pin |
| bde955bde542 | 2026-12-03 23:44 | A2 | tree == HEAD-ancestor 0e4920c53a9d | docs(handoff): align App-X and G5 readings with 2026-12-03 facts — 按 2026-12-03 事实对齐 App-X 与 G5 读数 |
| 08d21d320040 | 2026-12-03 23:44 | A2 | tree == HEAD-ancestor 3b7e324b17df | docs(handoff): align App-X and G5 readings with 2026-12-03 facts — 按 2026-12-03 事实对齐 App-X 与 G5 读数 |
| 10267bc6810e | 2026-12-03 21:06 | A2 | tree == HEAD-ancestor 0e4920c53a9d | fix(ai1): make the embedding setup cloud-explicit — 嵌入装配改为云端显式配置 |
| 2e76998ba3f9 | 2026-12-03 21:01 | A2 | tree == HEAD-ancestor f3a6971780f7 | feat(ai1): seed the embedding provider/model with a probe-first setup — 新增嵌入 Provider/模型装配脚本：先探测再落库 |
| 6d075cc487e8 | 2026-12-03 13:19 | A3 | tree == 9d6ee6d9f638 (other ref) | docs(g5): append the 8th and 9th scheduled runs and draft the D2 row — 补入第八、九条定时运行并起草 D2 行 |
| 8fd1f06c16e1 | 2026-12-03 13:18 | A2 | tree == HEAD-ancestor 0e4920c53a9d | docs(handoff): align App-X and G5 readings with 2026-12-03 facts — 按 2026-12-03 事实对齐 App-X 与 G5 读数 |
| d58474fb8e3e | 2026-12-03 12:23 | A3 | tree == f95789617da6 (other ref) | feat(ai1): add a recall@k harness with a 40-document Chinese corpus — 新增 recall@k 测量工具与 40 篇中文语料 |
| fac40a5b07e8 | 2026-12-03 08:41 | A3 | tree == 4900683ed3dd (other ref) | fix(ai1): make the embedding setup cloud-explicit — 嵌入装配改为云端显式配置 |
| 2e43055adcad | 2026-12-03 08:33 | A3 | tree == 95c1b368d3dc (other ref) | feat(ai1): seed the embedding provider/model with a probe-first setup — 新增嵌入 Provider/模型装配脚本：先探测再落库 |
| 9fb3439c92a9 | 2026-12-02 12:54 | A2 | tree == HEAD-ancestor fd0e450e33a8 | merge(baseline): the wrapper defaults to all five steps — 并入基线：包装默认五步 |
| 92d0a44b535e | 2026-12-02 12:54 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: 18a4533baa test(governance): prove the shared time formatter is called, not just imported — 断言改为证 |
| f6011e52d7be | 2026-12-02 12:39 | A2 | tree == HEAD-ancestor eb584c2f5305 | chore(handoff): the Q5 wrapper defaults to all five steps — Q5 包装默认五步全跑 |
| d11ffd55282e | 2026-12-02 12:30 | A2 | tree == HEAD-ancestor 18a4533baa6a | test(governance): prove the shared time formatter is called, not just imported — 断言改为证明共享时间格式器被调用，而不只是被 import |
| c2773ae92a74 | 2026-12-02 09:10 | A2 | tree == HEAD-ancestor 9302042358a9 | merge(env): the gates datastore repoints to the in-repo DB store — 并入：门禁库主存储改指仓内数据库存储 |
| 62192375b6a1 | 2026-12-02 09:10 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: 35c13c07ff test(governance): pin the shared time formatter by binding, not by member list — 共用时间格 |
| 9687c9154cb6 | 2026-12-02 08:56 | A3 | tree == b3d688254836 (other ref) | fix(action-center): degrade the six-question block when the runtime serves no audit face — 运行时无审计面时六问区块降级为空态 |
| 8684ac03b8f2 | 2026-12-02 08:39 | A2 | tree == HEAD-ancestor 9302042358a9 | fix(gates): repoint the gates master storage to the in-repo DB store — 门禁主存储改指仓内数据库存储 |
| 8905f397e10e | 2026-12-01 13:45 | A2 | tree == HEAD-ancestor c01614c21e0d | docs(handoff): apply the A-class triage fixes to the 12-05 materials — 按分诊表落实 12-05 材料的 A 类更正 |
| 0a737b005a45 | 2026-12-01 12:11 | A2 | tree == HEAD-ancestor 41c2c637daf4 | docs(appx): apply the 11-30 re-runs to the 12-05 App-X pack — 按 11-30 重跑更新 12-05 App-X 准备件 |
| 8dfd2ed48311 | 2026-12-01 08:50 | A2 | tree == HEAD-ancestor 23db11da6834 | docs(positioning): describe the host as an adapter to the Business-safe AI Runtime — 宿主改述为 Business-safe AI Ru |
| 7f13854a0c0a | 2026-12-01 08:30 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: 3a57339538 merge(pin): land the runtime-pin note in the keelbase profile — 并入运行时 pin 注释修正 |
| 0fb88b63b059 | 2026-12-01 08:30 | A2 | tree == HEAD-ancestor 9c50fd6e2f98 | merge(env): land the infra-file Qiniu environment defect record — 并入文件门禁七牛环境缺陷登记 |
| f8171af1d907 | 2026-12-01 08:25 | A2 | tree == HEAD-ancestor 8bf938e40573 | docs(defect): register the infra-file gate's Qiniu dependency as an environment defect — 登记文件门禁对七牛示例账号的依赖为环境缺陷 |
| de83304dac03 | 2026-12-01 08:21 | A2 | tree == HEAD-ancestor 3a5733953843 | merge(pin): land the runtime-pin note in the keelbase profile — 并入运行时 pin 注释修正 |
| 23914a41ccc0 | 2026-12-01 08:21 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: 8756367cc0 chore(deps): pin the KeelBase runtime to 0.1.22 — 宿主运行时 pin 抬到 0.1.22 |
| 144f41cc866a | 2026-12-01 07:55 | A2 | tree == HEAD-ancestor 3a5733953843 | chore(deps): raise the keelbase4j runtime pins to 0.1.22 — 宿主运行时 pin 抬到 0.1.22 |
| 1e1f54d53b6c | 2026-12-01 07:44 | A2 | tree == HEAD-ancestor 8756367cc031 | chore(deps): pin the KeelBase runtime to 0.1.22 — 宿主运行时 pin 抬到 0.1.22 |
| 5b00afc0bfb5 | 2026-11-30 23:42 | A2 | tree == HEAD-ancestor 7316c3f7ea2b | merge(q5): record the delivery-line half of the baseline — 并入 Q5：记录交付线半基线与一条命令 |
| 0a8d6171ed6b | 2026-11-30 23:42 | A2 | tree == HEAD-ancestor 7316c3f7ea2b | merge(q5): record the delivery-line half of the baseline — 并入 Q5：记录交付线半基线与一条命令 |
| 217c8d1caf1d | 2026-11-30 21:45 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: db2de327dd docs(handoff): clear the remaining stale App-X lines — 清掉 App-X 复核件里剩余的过时行 |
| c6fd3c349484 | 2026-11-30 14:07 | B5 | unique blobs only as unreferenced objects (1 path) | WIP on main: 7316c3f7ea merge(q5): record the delivery-line half of the baseline — 并入 Q5：记录交付线半基线与一条命令 |
| a3a3970b6b10 | 2026-11-30 14:07 | A2 | tree == HEAD-ancestor 8e86567eab52 | merge(d4): merge the U-1 follow-up basis into main — 并入 D4：U-1 后续的授权依据 |
| 654ab0facba9 | 2026-11-30 14:03 | A2 | tree == HEAD-ancestor 8e86567eab52 | docs(d4): file the U-1 follow-up reading and the registered host gap — 归档 U-1 后续读数并登记宿主缺口 |
| c501787d602b | 2026-11-30 14:02 | A2 | tree == HEAD-ancestor 2d5fbaefa08d | fix(audit): the confirmation cell carries the authorization basis — 确认格附上授权依据 |
| 57f62d117259 | 2026-11-30 13:58 | A2 | tree == HEAD-ancestor 63ed88d46c8c | docs(baseline): the gates containers were removed after the runs — 门禁容器已在跑完后删除 |
| e42d8457353a | 2026-11-30 13:56 | A2 | tree == HEAD-ancestor 2c4b7ee3c88e | docs(baseline): correct the manifest gate count to 38 — 更正门禁清单总数为 38 |
| 4ac1a2ba8328 | 2026-11-30 13:54 | A2 | tree == HEAD-ancestor 0f8fdb043d49 | docs(baseline): record the completed gate coverage — 记录补全后的门禁读数 |
| 62a60485b527 | 2026-11-30 13:14 | A2 | tree == HEAD-ancestor 7316c3f7ea2b | merge(q5): record the delivery-line half of the baseline — 并入 Q5：记录交付线半基线与一条命令 |
| 526f7f233819 | 2026-11-30 13:14 | B5 | unique blobs only as unreferenced objects (1 path) | WIP on main: 1d03b4a088 docs(a-line): verify the branch's deletion and route the sign-off — 核验分支删除并路由签字 |
| a388d6d11668 | 2026-11-30 12:39 | A2 | tree == HEAD-ancestor 7316c3f7ea2b | docs(baseline): list the run metadata and the gates log in the evidence row — 证据行补上运行元数据与门禁日志 |
| e050cccd5a6c | 2026-11-30 12:38 | A2 | tree == HEAD-ancestor 4a4f50de1c83 | feat(baseline): record the Q5 delivery-line half on one clean HEAD — 在干净 HEAD 上记录 Q5 交付线半 |
| 87a54ea5bbf0 | 2026-11-30 08:23 | A2 | tree == HEAD-ancestor 1d03b4a08893 | docs(a-line): verify the branch's deletion and route the sign-off — 核验分支删除并路由签字 |
| 54591f837e8f | 2026-11-30 08:21 | B5 | unique blobs only as unreferenced objects (1 path) | WIP on main: a694cd0c3d docs(a-line): record the branch's deletion in both status files — 在两份状态记录中补记分支已删除 |
| 7ce2cdfda685 | 2026-11-30 08:21 | A2 | tree == HEAD-ancestor 3a47cfb35482 | merge(u1): the fourth answer cell carries a recorded field — 并入 U-1：第 4 格带出记下的字段 |
| 8060e2d7f5f4 | 2026-11-30 07:56 | A2 | tree == HEAD-ancestor a694cd0c3de4 | docs(a-line): record the branch's deletion in both status files — 在两份状态记录中补记分支已删除 |
| cc6aea1f75de | 2026-11-29 13:05 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: f25176b22f Merge A-line: the second entry's account label and the detail dialog's operator name — |
| d68043342840 | 2026-11-29 11:24 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: d2d71dbde2 docs(handoff): file the B-line status page and the Q9/Q10 readings — 归档 B 线状态页与 Q9/Q10 |
| ca8a2bc8ec5d | 2026-11-28 11:35 | B1 | patch-id == HEAD commit bb69742b268a | docs(handoff): record the user's ruling to keep the console ids — 记下控制台编号维持现状的裁定 |
| be789ed53fb0 | 2026-11-28 11:35 | A2 | tree == HEAD-ancestor bb69742b268a | docs(handoff): record the user's ruling to keep the console ids — 记下控制台编号维持现状的裁定 |
| 451a5dae4815 | 2026-11-28 11:35 | A2 | tree == HEAD-ancestor bb69742b268a | docs(handoff): record the user's ruling to keep the console ids — 记下控制台编号维持现状的裁定 |
| 135c03d842f0 | 2026-11-28 11:35 | A2 | tree == HEAD-ancestor bb69742b268a | docs(handoff): record the user's ruling to keep the console ids — 记下控制台编号维持现状的裁定 |
| 8137e7d0180b | 2026-11-28 08:31 | A2 | tree == HEAD-ancestor 68e9dd1c88c8 | docs(handoff): list the hand-off commits in the header — 表头点明交接件自身的提交 |
| 18be4c1f98dc | 2026-11-28 08:31 | A2 | tree == HEAD-ancestor 68e9dd1c88c8 | docs(handoff): list the hand-off commits in the header — 表头点明交接件自身的提交 |
| 8e05be718a85 | 2026-11-28 08:31 | A2 | tree == HEAD-ancestor 3914d3c39978 | docs(handoff): add the path and commit-order readings — 补两条门禁读数 |
| 4c1e3d72b7e2 | 2026-11-28 08:31 | A2 | tree == HEAD-ancestor 3914d3c39978 | docs(handoff): add the path and commit-order readings — 补两条门禁读数 |
| f02c659bd553 | 2026-11-28 08:30 | A2 | tree == HEAD-ancestor a106218f886a | docs(handoff): record the two A-line defects and their fixes — 记下 A 线两条缺陷与修法 |
| 160e6ea7a45b | 2026-11-28 08:30 | A2 | tree == HEAD-ancestor a106218f886a | docs(handoff): record the two A-line defects and their fixes — 记下 A 线两条缺陷与修法 |
| f76f8968d64f | 2026-11-28 08:27 | A2 | tree == HEAD-ancestor 6ad559f3087f | fix(operate-log): name the operator in the detail dialog — 详情弹窗把操作人名字带上 |
| 1524766e8bc5 | 2026-11-28 08:27 | A2 | tree == HEAD-ancestor 6ad559f3087f | fix(operate-log): name the operator in the detail dialog — 详情弹窗把操作人名字带上 |
| ffc50fd686e3 | 2026-11-28 08:27 | A2 | tree == HEAD-ancestor a7abb3db2d8b | fix(operate-log): name the second entry's account as an account — 第二入口的编号写明是账号 |
| bbf82d2b64a4 | 2026-11-28 08:27 | A2 | tree == HEAD-ancestor a7abb3db2d8b | fix(operate-log): name the second entry's account as an account — 第二入口的编号写明是账号 |
| 8a75f4026fbb | 2026-11-27 13:34 | A2 | tree == HEAD-ancestor c0ce95ab195b | docs(handoff): record the D1–D5 rulings in the 11-28 sheet — 在 11-28 决策单里记下 D1–D5 的裁定 |
| 095465952617 | 2026-11-27 13:30 | A2 | tree == HEAD-ancestor 3237dee0e581 | docs(handoff): correct the VM-shutdown readings in the App-X pack — 订正 App-X 复核材料里的 VM 断电读数 |
| ec13530c484f | 2026-11-27 13:29 | A2 | tree == HEAD-ancestor 32107e85170d | docs(handoff): record the D6 and D8 rulings in the 11-28 sheet — 在 11-28 决策单里记下 D6 与 D8 的裁定 |
| cd727fd33164 | 2026-11-27 13:28 | A2 | tree == HEAD-ancestor d5a7575e4a90 | docs(handoff): add the App-X compile-guard review and its fix — 新增 App-X 编译门复核与修复记录 |
| 662ab5f910c9 | 2026-11-27 13:26 | A2 | tree == HEAD-ancestor d95ed38e989e | docs(handoff): record the VM shutdown in the App-X review pack — 在 App-X 复核材料里记下 VM 已关机 |
| 0c6a14a7459d | 2026-11-27 13:23 | A2 | tree == HEAD-ancestor 6467a570c2b3 | docs(handoff): add the B-track decision pages and the App-X review pack — 新增 B 线决策三页与 App-X 复核准备材料 |
| a433298b23b5 | 2026-11-27 13:22 | A2 | tree == HEAD-ancestor 1a7c3a108b4b | docs(handoff): merge the three 11-29 decisions into the 11-28 sheet — 把 11-29 的三项决定并入 11-28 决策单 |
| 12af34d8948e | 2026-11-27 13:21 | A2 | tree == HEAD-ancestor 0166179b2f6c | docs(handoff): add the executed G5 comparison readings and the wire-or-defer options — 新增 G5 实跑对照读数与接线/后置选项 |
| d0a1fb195bec | 2026-11-27 13:14 | A2 | tree == HEAD-ancestor 8978ccb13b85 | merge(handoff): land the A-line note on the deferred detail-dialog fix — 并入 A 线关于详情弹窗修复暂缓的说明 |
| bd7c8e42fce4 | 2026-11-27 13:12 | A2 | tree == HEAD-ancestor 017eb70d3f13 | docs(handoff): record the decision to leave the detail-dialog fix for a built stack — 记下详情弹窗修复留待有栈再做的决定 |
| 447562e682f3 | 2026-11-27 13:12 | A2 | tree == HEAD-ancestor 78a3e4daa8e2 | merge(audit): land the A-line acceptance-path fix — 并入 A 线验收路径修复 |
| 3a2db561c580 | 2026-11-27 12:32 | A2 | tree == HEAD-ancestor a5cb178460ea | docs(handoff): record the A-line path fix and the two open defects — 记录 A 线路径修复与两条未修缺陷 |
| 18e0e2ffb52e | 2026-11-27 12:27 | A2 | tree == HEAD-ancestor 58015a0fc766 | docs(audit): keep the N5 regression note's English block free of Chinese quotations — N5 回归注释的英文块不再夹中文引文 |
| 6cba4d2c20af | 2026-11-27 12:27 | A2 | tree == HEAD-ancestor 22e9c20d88a7 | fix(audit): name the action a no-before write performed — 六问「改成什么」按工具声明写动作 |
| 99fdbcf4dc90 | 2026-11-27 12:23 | A2 | tree == HEAD-ancestor d4dedfd8bc99 | docs(handoff): add the G5 decision material, the W1.4 fix and the App-X guard review — 新增 G5 决策料、W1.4 修复建议与 Ap |
| 701ec3fd9fa1 | 2026-11-27 08:43 | A2 | tree == HEAD-ancestor f73ad6a5446c | docs(handoff): correct the commit-status lines in the B2 and B3 packages — 更正 B2/B3 两包的提交状态自述 |
| f90381f95d7a | 2026-11-27 08:43 | A2 | tree == HEAD-ancestor 7d47771a319d | docs(handoff): record the YD-43 ruling in the kickoff plan — 在启动方案里记下 YD-43 裁定 |
| ca8645b9af71 | 2026-11-27 08:31 | A2 | tree == HEAD-ancestor 8c792e6e041f | docs(handoff): fold in the W1.4 outcome and the 11-28 update — 并入 W1.4 窗口结果与 11-28 会前增补 |
| b233edb777b5 | 2026-11-27 08:30 | A2 | tree == HEAD-ancestor 8bf803964661 | docs(handoff): add the v0.1.21 post-release check — 新增 v0.1.21 发布后核对表 |
| 3593785c2884 | 2026-11-26 13:45 | A2 | tree == HEAD-ancestor bd466ea57177 | docs(handoff): add the 11-28 decision sheet, the v1.23.0 runbook and the CT-4 cross-day note — 新增 11-28 决策单、v1 |
| fad182f7e30f | 2026-11-26 13:24 | A2 | tree == HEAD-ancestor 417ea1ed4790 | docs(handoff): ship the minimal record-form templates — 交付最小版记录形态模板 |
| 1bb17da8f196 | 2026-11-26 13:14 | A2 | tree == HEAD-ancestor 2b8f1fb3e0eb | docs(handoff): record the closure checks and the next three tracks — 记录收口复核与下一批三项材料 |
| e18beac62a5b | 2026-11-23 21:04 | B4 | unique blobs on other refs (1 path) | chore(comments): put English before Chinese across the window since 2026-11-20 — 把 2026-11-20 以来窗口内的双语注释改为英文在前 |
| 855a807e2f48 | 2026-11-23 21:04 | B4 | unique blobs on other refs (1 path) | Merge branch 'claude/bilingual-window-1123-main' into land-bilingual-1123 |
| 3c2e65c7714f | 2026-11-23 21:04 | B4 | unique blobs on other refs (1 path) | chore(comments): put English before Chinese across the window since 2026-11-20 — 把 2026-11-20 以来窗口内的双语注释改为英文在前 |
| 182e484fe766 | 2026-11-23 08:45 | A2 | tree == HEAD-ancestor e508decd5d68 | test(gates): declare the runtime-side object-key checks as not this host's — 把运行时侧的 object-key 检查声明为非本宿主门禁 |
| e1be3ec6c221 | 2026-11-23 08:40 | A2 | tree == HEAD-ancestor 970847a1e1e3 | merge(comments): land the residual bilingual-order fixes — 并入残留双语注释顺序修复 |
| d34268a28d69 | 2026-11-23 08:40 | A2 | tree == HEAD-ancestor 970847a1e1e3 | fix(comments): put English before Chinese in the residual window blocks — 把窗口内残留的双语注释改为英文在前 |
| c6672786324e | 2026-11-23 08:37 | B4 | unique blobs on other refs (1 path) | Merge branch 'claude/bilingual-window-1123-main' into land-bilingual-1123 |
| e84867b70c1c | 2026-11-23 08:31 | A2 | tree == HEAD-ancestor 59719cf14997 | merge(comments): land the window bilingual-order fixes — 并入窗口双语注释顺序修复 |
| 0194ad8f0a32 | 2026-11-23 08:30 | A2 | tree == HEAD-ancestor 6c0845dd4352 | ci(object-key): compare this host's spelling with the runtime it pins — 对象键拼写对着宿主 pin 的运行时比对 |
| d0f5121b236c | 2026-11-23 08:04 | A3 | tree == f7b2462f47a9 (other ref) | chore(comments): put English before Chinese in the window touched since 2026-11-20 — 把 2026-11-20 以来改到的双语注释改为英 |
| 9a3b18772f4f | 2026-11-23 08:01 | A2 | tree == HEAD-ancestor baa31c54a1df | chore(comments): put English before Chinese in the window touched since 2026-11-20 — 把 2026-11-20 以来改到的双语注释改为英 |
| 5ad2e8b481cd | 2026-11-23 07:50 | A2 | tree == HEAD-ancestor 6f4292afe372 | merge(audit): take the console and ledger fixes — 并入控制台注记与台账配对修正 |
| 7808147331ca | 2026-11-23 07:49 | B5 | unique blobs only as unreferenced objects (1 path) | WIP on main: 9d23302863 merge(n5): take the acceptance script's object lookup fix — 并入验收取数脚本的对象读取修正 |
| 764ce6fd51be | 2026-11-23 07:48 | B5 | unique blobs only as unreferenced objects (1 path) | WIP on main: 18c62ffb97 fix(test): follow the second entry's new cells in the older assertions — 两条旧断言跟上第二入口的新 |
| a78a78a4f5ca | 2026-11-23 07:48 | A2 | tree == HEAD-ancestor 9d23302863d1 | merge(n5): take the acceptance script's object lookup fix — 并入验收取数脚本的对象读取修正 |
| e92b0d943797 | 2026-11-21 12:49 | B1 | patch-id == HEAD commit ef1d47d6a5be | fix(audit): declare the scan bound in both exports and split the empty state — 在导出件声明扫描上限，并让空态分开说 |
| a60d644e4068 | 2026-11-21 12:49 | A2 | tree == HEAD-ancestor 960dfb51eb1f | fix(audit): declare the scan bound in both exports and split the empty state — 在导出件声明扫描上限，并让空态分开说 |
| b80bfafcaced | 2026-11-21 12:31 | A2 | tree == HEAD-ancestor f762e14503ee | fix(audit): refuse undeclared read-face query parameters — 读面拒绝未声明的查询参数 |
| 21e67b8a5ec1 | 2026-11-21 12:31 | A2 | tree == HEAD-ancestor f762e14503ee | fix(audit): refuse undeclared read-face query parameters — 读面拒绝未声明的查询参数 |
| 721c8a8398f3 | 2026-11-21 12:19 | A2 | tree == HEAD-ancestor c39a5782f7ff | Merge branch 'claude/n7-offline-gate-1121' into claude/practical-diffie-43dfc6 |
| 2441cdc45cb2 | 2026-11-21 12:19 | A2 | tree == HEAD-ancestor c39a5782f7ff | Merge N7 offline-gate semantics into the precheck branch — 并入 N7 门禁离线语义到预检分支 |
| 010027a32cfe | 2026-11-21 12:19 | A2 | tree == HEAD-ancestor c39a5782f7ff | Merge N7 offline-gate semantics into the precheck branch — 并入 N7 门禁离线语义到预检分支 |
| 3f5bb8816093 | 2026-11-21 10:36 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: 3ba21bb45b Merge the E-1 host-side connect-test word — 并入 E-1 宿主侧连通测试动作词 |
| 65d03a42527d | 2026-11-21 10:30 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: 2c41a5356f Merge the N6 second-entry alignment — 并入 N6 第二入口口径统一 |
| 99c86f3f5f0a | 2026-11-21 10:27 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: 93d16bffc6 Merge the push coverage of the commit-order gate — 并入顺序门禁对直推的覆盖 |
| b32fe5d8cd69 | 2026-11-21 10:27 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: e1b96e226e Merge the commit-order gate wiring — 并入提交信息顺序门禁的接线 |
| 957dd457b271 | 2026-11-21 10:26 | A2 | tree == HEAD-ancestor 853635f85d6b | Merge main into the N6 branch — 把 main 并入 N6 分支 |
| a7d9519475b2 | 2026-11-20 23:46 | A2 | tree == HEAD-ancestor 19b12bd2f046 | docs(audit-search): state the read face as it stands — 审计检索文档按读面现状改写 |
| 109d99b42d8c | 2026-11-20 23:46 | A2 | tree == HEAD-ancestor 19b12bd2f046 | docs(audit-search): state the read face as it stands — 审计检索文档按读面现状改写 |
| cd697015baef | 2026-11-20 22:17 | A3 | tree == cd697015baef (other ref) | merge: 对齐 IoT 发布提交 |
| b0dc88bc55d2 | 2026-11-20 22:17 | A3 | tree == b0dc88bc55d2 (other ref) | merge: 对齐 IoT 发布提交 |
| 39b44e350cfc | 2026-11-20 22:15 | A3 | tree == 39b44e350cfc (other ref) | feat(iot): 支持网关上行消息离线暂存与恢复补传 |
| 7b74c0f08843 | 2026-11-20 13:54 | A2 | tree == HEAD-ancestor 57091b39dacd | Merge the console's typed-object-key reader — 并入控制台的带类型对象键读取 |
| d5ff32e6e423 | 2026-11-20 13:43 | A2 | tree == HEAD-ancestor 57091b39dacd | fix(audit): read the typed object key exactly as the runtime does — 按运行时的判据读带类型对象键 |
| 7dc72248821a | 2026-11-20 13:28 | A2 | tree == HEAD-ancestor 8d5e0393fff7 | docs(demo-ecs): write down the host-first startup order — 写明先起宿主栈的启动顺序 |
| 9ba575653e99 | 2026-11-20 13:27 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: 19b12bd2f0 merge(docs): land the audit-search read-face correction — 并入审计检索读面现状更正 |
| 564fefc8e5fd | 2026-11-20 13:27 | A2 | tree == HEAD-ancestor 64b912566de7 | Merge the failed-search copy on the audit chain page — 并入审计链页检索失败的文案修正 |
| 54e2037644f6 | 2026-11-20 13:26 | A2 | tree == HEAD-ancestor 91fd21dcbc14 | fix(audit): a failed search says it did not finish, not that it matched nothing — 检索失败时说「没有完成」，不说「没有命中」 |
| ed4c42610b87 | 2026-11-20 13:23 | A2 | tree == HEAD-ancestor 19b12bd2f046 | merge(docs): land the audit-search read-face correction — 并入审计检索读面现状更正 |
| 2f388a30b227 | 2026-11-20 13:21 | A2 | tree == HEAD-ancestor 19b12bd2f046 | docs(audit-search): state the read face as it stands — 审计检索文档按读面现状改写 |
| 7306cc3a7dd5 | 2026-11-20 12:57 | A2 | tree == HEAD-ancestor 7afa5a05fd67 | Merge the kind word sent for a sentence-only object kind — 并入「只由句子点名的种类改发种类词」 |
| ccd0229934e3 | 2026-11-20 12:57 | A2 | tree == HEAD-ancestor f64100fd45ae | feat(audit): send the kind word for a kind only the row's sentence names — 只由行末句子点名的种类改发种类词 |
| 72f66690437e | 2026-11-20 08:39 | A2 | tree == HEAD-ancestor bfdb12e099ca | Merge the typed object key on an MCP connect test — 并入 MCP 连通测试审计行的对象键 |
| b1c878b4fcb8 | 2026-11-20 08:39 | A2 | tree == HEAD-ancestor 90f88d470416 | feat(audit): record a typed object key on an MCP connect test, and fall back to it when the ledger has none —  |
| 0fbacd59df3b | 2026-11-20 08:38 | A3 | tree == 09d73f986817 (other ref) | fix(ai1-mcp): carry the root cause into the connect test's error category — 连通测试失败行的错误类别透传根因 |
| c06b67855240 | 2026-11-20 08:26 | A2 | tree == HEAD-ancestor 77f8d4ec2ba7 | merge(audit-export): catch camelCase internal names in the six-answer export — 六问导出补上 camelCase 内部名拦截 |
| c9cb7c76cc36 | 2026-11-20 07:41 | A2 | tree == HEAD-ancestor fcc3ad65f3e0 | Merge the root-cause category in the MCP connect-test audit row — 并入 MCP 连通测试审计行的根因类别 |
| 15b096d6f2f3 | 2026-11-20 07:41 | A2 | tree == HEAD-ancestor dff5da416ca4 | fix(ai1): name the root cause in a failed MCP connect test — MCP 连通测试失败时把根因类名带进审计行 |
| 9173c6997eb4 | 2026-11-20 07:41 | A2 | tree == HEAD-ancestor c1546b3a1cb2 | Merge the failed-insert drop count — 并入写库失败丢行计数 |
| d348f82bb44c | 2026-11-20 07:40 | A2 | tree == HEAD-ancestor c1546b3a1cb2 | fix(bypass-audit): count a failed insert as a dropped row — 写库失败的留痕行也计入丢弃数 |
| 951361ff8682 | 2026-11-20 07:20 | A2 | tree == HEAD-ancestor 0eafc3122b5b | Merge branch 'claude/export-camel-1117' into claude/dazzling-khayyam-7add6e |
| f38c75294be9 | 2026-11-19 18:03 | A2 | tree == HEAD-ancestor 7d67233be3ce | Merge the CRLF fix for the popup close test — 并入浮层关闭测试的 CRLF 修复 |
| 87ed9a364b23 | 2026-11-19 18:03 | A2 | tree == HEAD-ancestor 7d67233be3ce | fix(test): normalize the patch's line endings before matching — 匹配前先归一化补丁换行 |
| 1b2a81a255d0 | 2026-11-19 18:02 | A2 | tree == HEAD-ancestor 172ca4386be7 | Merge the collapsed-menu popup fix from D-5 — 并入第六位读者复验遗留的折叠菜单浮层修复 |
| 27705265c6a3 | 2026-11-19 18:02 | A2 | tree == HEAD-ancestor 172ca4386be7 | fix(ui): close a collapsed menu's submenu popper — 折叠菜单的子菜单浮层补齐关闭路径 |
| b74ac1636a8d | 2026-11-19 18:00 | A3 | tree == 244ea2e364fd (other ref) | fix(ui): close the collapsed menu's popper on Escape, outside click and route change — 折叠菜单浮层补上三条关闭路径 |
| d664ab7451d2 | 2026-11-19 17:53 | A2 | tree == HEAD-ancestor 1b2018949b60 | docs(license): retain the vendored stylesheets' MIT notices — 保留 vendor 样式表的 MIT 许可通知 |
| 7df32cae83fc | 2026-11-19 12:17 | A2 | tree == HEAD-ancestor f6bfde899055 | feat(ui): guard the host UI skin at build time — 在构建期给宿主皮肤加负向控制 |
| 348b17cd26e6 | 2026-11-19 10:17 | A3 | tree == 348b17cd26e6 (other ref) | merge: 同步 master-jdk17 到 boot8 并保留版本适配 |
| 03979a61ba54 | 2026-11-19 10:13 | A3 | tree == 03979a61ba54 (other ref) | merge: 同步 master-jdk17 到 boot25 并保留版本适配 |
| dfd36073b586 | 2026-11-19 09:03 | A2 | tree == HEAD-ancestor 6b87035bea4f | fix(ui): shrink the submenu chevron, and leave the fold control alone — 缩小子菜单箭头，撤销折叠控件的改动 |
| 8a1dd275fc97 | 2026-11-19 09:01 | A2 | tree == HEAD-ancestor c4fb1c8d25a2 | fix(ui): take the fold control down to the stock icon size — 折叠控件箭头再缩小到 12px |
| c46b2268ff79 | 2026-11-19 08:30 | A2 | tree == HEAD-ancestor 5e0b502f3435 | docs(keelbase-ui): document both skins and fix the patch count — 文档补齐两套皮肤并修正补丁份数 |
| 40999fda6b49 | 2026-11-19 08:30 | A3 | tree == 40999fda6b49 (other ref) | Merge branch 'master-jdk17' of https://gitee.com/zhijiantianya/ruoyi-vue-pro into master-jdk17 |
| 7842f65c76bf | 2026-11-19 08:29 | A2 | tree == HEAD-ancestor b543a602f7d3 | docs(ui): close the Harbor rename's documentation drift — 收口 Harbor 更名的文档漂移 |
| 72865053c616 | 2026-11-19 08:29 | A2 | tree == HEAD-ancestor b543a602f7d3 | merge(ui): land the skin fixes, the tab icon and the boot mark — 并入皮肤修复、页签图标与启动标记 |
| d69ed6cfe60d | 2026-11-19 08:29 | B5 | unique blobs only as unreferenced objects (2 path) | On main: harbor-docs-wip-1119-before-merge |
| bf67448cdac2 | 2026-11-19 08:29 | A2 | tree == HEAD-ancestor b543a602f7d3 | tmp merge check |
| 828f9f267b86 | 2026-11-19 07:45 | A2 | tree == HEAD-ancestor d5e832ef0d90 | fix(ui): calm the fold control beside the sidebar — 侧栏折叠控件的箭头缩小 |
| ac9afcd36f85 | 2026-11-19 07:39 | A2 | tree == HEAD-ancestor 6068976b51d5 | merge(readme): land the public-core / private-delivery notice — 公共底座 / 私有交付说明落到 main |
| 3eb1cb9e5cf4 | 2026-11-19 07:37 | A2 | tree == HEAD-ancestor 684abb24dac6 | Merge branch 'main' into claude/gifted-mcclintock-3029d2 |
| 54dfcf5a673d | 2026-11-19 00:23 | B1 | patch-id == HEAD commit 2693b640fb89 | docs(readme): state the public-core / private-delivery line — README 写明公共底座与私有交付的界线 |
| 81868c9512f2 | 2026-11-18 21:01 | A2 | tree == HEAD-ancestor 9a7bde2a9f14 | fix(action-center): a failed approver read no longer reads as "nothing decided" — 读取失败不再同时画成空态 |
| 3ee4b0d91e73 | 2026-11-18 21:01 | A2 | tree == HEAD-ancestor 185f02df3700 | fix(action-center): a failed approver read no longer reads as "nothing decided" — 读取失败不再同时画成空态 |
| 4dfb2a51bccd | 2026-11-18 18:19 | A2 | tree == HEAD-ancestor fe9c93fb711b | merge(ui): land the Harbor rename and the tags-strip scrollbar fix — 并入 Harbor 更名与标签栏滚动条修复 |
| 8059ecac466f | 2026-11-18 18:18 | A2 | tree == HEAD-ancestor 6ebaedeaf5f7 | refactor(ui): rename the skin to Harbor — 皮肤更名为 Harbor |
| 2f597933a568 | 2026-11-18 14:26 | B1 | patch-id == HEAD commit 2693b640fb89 | docs(readme): state the public-core / private-delivery line — README 写明公共底座与私有交付的界线 |
| 03de61bb47da | 2026-11-18 14:26 | A2 | tree == HEAD-ancestor 6068976b51d5 | docs(readme): state the public-core / private-delivery line — README 写明公共底座与私有交付的界线 |
| ef96de69cab0 | 2026-11-18 13:11 | A2 | tree == HEAD-ancestor e81c65df037e | fix(ui): the boot shield turns over and comes back, and takes its time — 盾牌翻过去再翻回来，慢一点 |
| 82ea864bf454 | 2026-11-18 13:10 | A2 | tree == HEAD-ancestor 9cfc29f71d85 | fix(ui): hide the tags strip's scrollbar and keep its arrows — 标签栏隐藏滚动条、保留两侧箭头 |
| 471571409f1f | 2026-11-18 13:09 | A2 | tree == HEAD-ancestor d76ce599b4cd | feat(ui): the boot mark turns over, stands alone and stands larger — 启动标记放大、去掉字、盾牌翻转 |
| e875898f4c2b | 2026-11-18 13:02 | A2 | tree == HEAD-ancestor 0d0b704bb56f | fix(ui): size the boot mark to the screen it sits on — 启动标记按整屏尺度放大 |
| d7557d953947 | 2026-11-18 13:00 | A2 | tree == HEAD-ancestor 54df3041dc8e | feat(ui): give the boot screen KeelBase's own animated mark — 启动 loading 换成 KeelBase 自有标记 |
| 134b97602446 | 2026-11-18 12:55 | A3 | tree == ae45d9dc18aa (other ref) | docs(ui): say five host patches, not four — 宿主补丁份数改为五份 |
| c9c1dccacda5 | 2026-11-18 12:53 | A3 | tree == ed8a976ec1bb (other ref) | docs(changelog): record Materio as the default look — 更新日志记上 Materio 成为默认外观 |
| 3b1bc565dd59 | 2026-11-18 12:51 | A3 | tree == 4fd55ac119af (other ref) | docs(ui): stop calling the product skin the default — 改正「产品皮肤仍是默认」的说法 |
| 7413787095fb | 2026-11-18 12:49 | A2 | tree == HEAD-ancestor 90900eaa84f9 | fix(ui): the tab icon is KeelBase's shield, not the host vendor's wedges — 页签图标改用 KeelBase 盾形标记 |
| 223345a297c5 | 2026-11-18 12:47 | A2 | tree == HEAD-ancestor 450794d8d195 | merge(audit): land the reader-clarity work on the fixes already on main — 在已含同批修复的 main 上并入读者清晰度工作 |
| d1af5479aacb | 2026-11-18 12:43 | A2 | tree == HEAD-ancestor aa26311cc4fe | merge(audit): land the audience-clarity fixes — 并入受众清晰度修复 |
| c448c8419d69 | 2026-11-18 12:31 | A2 | tree == HEAD-ancestor da32656c33c6 | fix(ui): finish the Materio skin's five rough edges — 修掉 Materio 皮肤的五处观感问题 |
| c3df121737ef | 2026-11-18 12:10 | A2 | tree == HEAD-ancestor 8b392823c6de | fix(ui): tell the two follow-up kinds apart and say why the counts differ — 区分两个跟进记录选项并说明行数口径 |
| 389703420121 | 2026-11-18 12:06 | A2 | tree == HEAD-ancestor aa26311cc4fe | fix(ui): disambiguate the two follow-up kinds and explain key-only search — 区分两种跟进记录并说明只给主键的含义 |
| 129bcdcfdb7f | 2026-11-18 09:20 | A2 | tree == HEAD-ancestor b9d12bb64a09 | feat(ui): make Materio the default skin and flatten the shell — Materio 设为默认皮肤并抹平外壳 |
| cffcbb0b5ae5 | 2026-11-18 08:51 | A2 | tree == HEAD-ancestor b80ef0f92773 | merge(ui): land the Materio skin as a build-time option — Materio 皮肤作为构建期选项并入 |
| 691b0bce715f | 2026-11-18 08:50 | A2 | tree == HEAD-ancestor 68d83d7a8e87 | fix(ui): keep operation bars clear of the table below — 操作栏与下方表格留出间距 |
| 87f2a00736e8 | 2026-11-18 08:42 | A2 | tree == HEAD-ancestor 33d58f53e8f4 | fix(ui): restore readable text on dictionary tags — 字典标签文字恢复可读 |
| d0a7629b303a | 2026-11-18 08:33 | A2 | tree == HEAD-ancestor 475f52208a03 | fix(ui): keep small and large button sizes at their own geometry — 小/大号按钮保留自身尺寸 |
| e04f7d744719 | 2026-11-18 08:33 | A2 | tree == HEAD-ancestor 185f02df3700 | docs(six-questions): align the new comments with the code and put English first — 注释与实现对齐，英文在前 |
| a4812bc8638f | 2026-11-18 08:32 | A2 | tree == HEAD-ancestor 185f02df3700 | fix(action-center): a failed approver read no longer reads as "nothing decided" — 读取失败不再同时画成空态 |
| d7eec4cba2c1 | 2026-11-18 07:45 | A2 | tree == HEAD-ancestor ec7df56af3ab | fix(ui): align the controls in inline filter forms — 行内筛选表单控件对齐 |
| b17b7354e03d | 2026-11-18 07:45 | A2 | tree == HEAD-ancestor 5bd3af753bb2 | merge(action-center): land the recent-decisions card — 并入「最近裁决」卡修复 |
| 2b3cab441ff3 | 2026-11-18 07:44 | A2 | tree == HEAD-ancestor 5bd3af753bb2 | merge(action-center): land the recent-decisions card on a main that carries the six-question fix — 「最近裁决」卡并入已含 |
| ceabc46b18f6 | 2026-11-18 07:44 | A2 | tree == HEAD-ancestor c155d13c257d | fix(ui): keep control labels on one line — 控件标签保持单行 |
| 4969adf7cf37 | 2026-11-18 07:43 | A2 | tree == HEAD-ancestor c4f70715f2a9 | fix(ui): bring card and dialog radii to the product's 12px — 卡片与弹窗圆角改为主仓 12px |
| ec892d4075e5 | 2026-11-18 07:41 | A2 | tree == HEAD-ancestor 16802252c699 | feat(ui): adopt the main repository's control geometry — 控件几何改为主仓样式 |
| 8183efdedeea | 2026-11-17 18:53 | A2 | tree == HEAD-ancestor 1bc462a59968 | fix(ui): make the Materio menu readable and match the KeelBase depth cues — 修 Materio 菜单可读性与层级标记 |
| 2e652cf317e6 | 2026-11-17 18:39 | A2 | tree == HEAD-ancestor d91743718595 | feat(ui): add a build-time Materio skin beside the product one — 构建期可选 Materio 皮肤 |
| 4bde6b3281c9 | 2026-11-17 13:04 | A2 | tree == HEAD-ancestor cc297f750ba8 | fix(audit-export): catch camelCase internal names in the six-answer export — 六问导出补上 camelCase 内部名拦截 |
| a05dc6991bfc | 2026-11-17 12:58 | A2 | tree == HEAD-ancestor 6baeaf9e5ed4 | fix(six-questions): catch camelCase internal names and close the check vocabulary — 判据补驼峰词形，检查名收成闭集 |
| da3a9c46a02e | 2026-11-17 12:16 | A2 | tree == HEAD-ancestor 9b2a0401dda9 | fix(action-center): show the rows a second approver decided — 「最近裁决」列出第二批准人裁决过的行 |
| 314bd7c0a5e4 | 2026-11-17 12:03 | A2 | tree == HEAD-ancestor 55f7f334d84d | docs(family): sync the family block with the 1.4.2 text — 家族段同步 1.4.2 文本 |
| bd13257df7f5 | 2026-11-17 08:29 | A2 | tree == HEAD-ancestor 9d9fbb1d7b29 | docs(pins): follow the 0.1.19 pin in the remaining notes — 文档与注释里的旧 pin 跟到 0.1.19 |
| 12d4d98fbd0f | 2026-11-16 08:29 | A2 | tree == HEAD-ancestor 607b3096f200 | docs(family): follow the ecosystem block's Taro removal — 跟随家族段移除 Taro |
| 5ce80964a4ec | 2026-11-14 11:57 | A2 | tree == HEAD-ancestor ee15ce5fb873 | merge(bypass-gate): wait out the async trail in the bypass gate — 旁路门等留痕稳定、按本轮行读并入宿主本地 main |
| 4db71a7d9a5a | 2026-11-13 21:02 | A3 | tree == 4db71a7d9a5a (other ref) | ✨ 完善 AI 语音、OCR 与内容创作，补齐视频 API |
| 20a3891905e0 | 2026-11-13 13:11 | A2 | tree == HEAD-ancestor dd61a5db2b56 | chore(runtime): pin the host to keelbase4j 0.1.18 — 宿主 pin 抬到 keelbase4j 0.1.18 |
| 6fce7aa605cd | 2026-11-13 13:02 | A2 | tree == HEAD-ancestor 6133e7dffb8b | merge(audit): land the range-end and object filters on the console's read face — 区间终点与业务对象筛选并入宿主本地 main |
| f83f0df95b5f | 2026-11-13 12:17 | A2 | tree == HEAD-ancestor 6133e7dffb8b | docs(audit): record the read-face filters as landed, not proposed — 把读面筛选记成已落地、不再是提案 |
| 8c47298feed8 | 2026-11-13 12:16 | A2 | tree == HEAD-ancestor e37c1bb073e6 | feat(audit): send the range end and the object to the runtime's read face — 对象与区间终点发给运行时的读面 |
| 1c6ba6241ad9 | 2026-11-12 23:07 | A2 | tree == HEAD-ancestor 150c1a4b908f | fix(audit): 检索收窄表格、裁决行第五问点名、新增核对 CSV — the search narrows the table, a decision row names its decider, and a v |
| c17e8ea9b621 | 2026-11-12 19:05 | A2 | tree == HEAD-ancestor 189bf8d9f3d4 | merge(ui): PR #4 的 D-9/D-10 并入已含 D-1/D-6/D-8 的 main — the ninth and tenth reader findings join a main that alr |
| b2dcdcadee66 | 2026-11-12 19:05 | A2 | tree == HEAD-ancestor 189bf8d9f3d4 | merge(ui): PR #4 的 D-9/D-10 并入已含 D-1/D-6/D-8 的 main — the ninth and tenth reader findings join a main that alr |
| 9c73f7be64a6 | 2026-11-12 18:59 | A2 | tree == HEAD-ancestor 4f4cba558ad5 | docs(ci): correct the bypass gate's expected count to 38 — 旁路门期望计数改为 38 |
| 57bad32ea23c | 2026-11-12 13:24 | A2 | tree == HEAD-ancestor 95b0bff03a41 | merge(audit): 第六位读者三缺陷修复并入 — the sixth reader's three findings are fixed |
| 48ed33cee506 | 2026-11-12 12:13 | A2 | tree == HEAD-ancestor 150c1a4b908f | fix(audit): 检索收窄表格、裁决行第五问点名、新增核对 CSV — the search narrows the table, a decision row names its decider, and a v |
| 258b90b0cbf3 | 2026-11-12 08:20 | A2 | tree == HEAD-ancestor 56d066300af5 | merge(governance): the audit reader reads the host operate log by business id — 审计读者可按业务编号读宿主操作日志 |
| ac6e679e2fee | 2026-11-12 02:55 | A2 | tree == HEAD-ancestor 03a92840b883 | fix(ui): 第六位读者复验两项 — confirmation copy and masking scope |
| 658fbfac6cf9 | 2026-11-12 02:55 | A2 | tree == HEAD-ancestor 03a92840b883 | fix(ui): 第六位读者复验两项 — confirmation copy and masking scope |
| b98f7927cf80 | 2026-11-11 21:06 | B1 | patch-id == HEAD commit f94955f2c90f | fix(scripts): run-server.sh 读取 SERVER_ADDRESS 并把绑定地址传给宿主 — run-server.sh takes its bind address from SERVER_AD |
| a09bebdc4b2f | 2026-11-11 21:06 | B5 | unique blobs only as unreferenced objects (1 path) | fix(scripts): run-server.sh 读取 SERVER_ADDRESS 并把绑定地址传给宿主 — run-server.sh takes its bind address from SERVER_AD |
| 9c0bdb3f82ca | 2026-11-11 21:06 | A2 | tree == HEAD-ancestor f94955f2c90f | fix(scripts): run-server.sh 读取 SERVER_ADDRESS 并把绑定地址传给宿主 — run-server.sh takes its bind address from SERVER_AD |
| 0d646cc96844 | 2026-11-11 21:06 | B1 | patch-id == HEAD commit f94955f2c90f | fix(scripts): run-server.sh 读取 SERVER_ADDRESS 并把绑定地址传给宿主 — run-server.sh takes its bind address from SERVER_AD |
| e134afffd227 | 2026-11-11 18:52 | A2 | tree == HEAD-ancestor 03a92840b883 | fix(ui): 第六位读者复验两项 — confirmation copy and masking scope |
| cb3cdd959ac5 | 2026-11-11 18:51 | A3 | tree == b77315d6823f (other ref) | fix(ui): 第六位读者复验三缺陷 — confirmation copy, masking scope, collapsed-menu popup |
| 90e7c0e772de | 2026-11-11 18:31 | A2 | tree == HEAD-ancestor f8e9e648eb13 | merge(scripts): run-server.sh 读 SERVER_ADDRESS — run-server.sh takes its bind address from SERVER_ADDRESS |
| 1edc345ab273 | 2026-11-11 17:12 | A2 | tree == HEAD-ancestor 63ebd1a48d9d | docs(readme): point the article entry at Zhihu — 文章入口改为知乎 |
| 67723665cab5 | 2026-11-11 08:47 | A2 | tree == HEAD-ancestor a8aacec4aeec | test(scripts): 绑定断言不依赖已构建的 jar — the bind assertion no longer needs a built jar |
| eb7e63e83bf0 | 2026-11-11 08:44 | A2 | tree == HEAD-ancestor ddb86d46aac6 | merge(gates): UI 检出按渲染闸的解析方式判断 — detectUi reads the pnpm layout |
| 8f970db60f45 | 2026-11-11 08:41 | B5 | unique blobs only as unreferenced objects (1 path) | fix(scripts): run-server.sh 读取 SERVER_ADDRESS 并把绑定地址传给宿主 — run-server.sh takes its bind address from SERVER_AD |
| 5471ecfebb2a | 2026-11-11 08:32 | A2 | tree == HEAD-ancestor ddb86d46aac6 | fix(gates): 铺好界面后渲染门不再被假 SKIP — detectUi reads the pnpm layout |
| 80783624de29 | 2026-11-11 08:29 | A3 | tree == 556a6cea4b9e (other ref) | fix(gates): detect the UI checkout the way the render gates resolve it — 按渲染闸的解析方式判 UI 检出 |
| b82e0848cae3 | 2026-11-10 20:37 | A3 | tree == 64560167d5bc (other ref) | merge(gates): 本地门禁集补上 JDK 构建号下限 —— the local gate set enforces CI's JDK build floor |
| 2b0818c1892e | 2026-11-10 20:37 | A3 | tree == 64560167d5bc (other ref) | Merge branch 'claude/great-tu-3f7f75' into claude/pensive-benz-3d43e1 |
| a9957f147535 | 2026-11-10 19:29 | A2 | tree == HEAD-ancestor 61ccedfff112 | merge(governance): 旁路留痕只读面并入 main — the bypass trail's read face lands on main |
| 0cc217e4f4ad | 2026-11-10 19:29 | A2 | tree == HEAD-ancestor 61ccedfff112 | merge(governance): 旁路留痕只读面并入 main — the bypass trail's read face lands on main |
| 33bd68356c5f | 2026-11-10 18:55 | A2 | tree == HEAD-ancestor 4353dcb5825d | merge(governance): 旁路留痕只读面并入 main — the bypass trail's read face lands on main |
| eb8f868bb4ba | 2026-11-10 13:16 | A2 | tree == HEAD-ancestor 072868cf16f9 | fix(governance): 审计读者可按业务编号读宿主操作日志 —— the audit reader reads the host operate log by business id |
| cbfcbaf51846 | 2026-11-10 07:50 | A3 | tree == 64560167d5bc (other ref) | Merge branch 'claude/great-tu-3f7f75' into claude/pensive-benz-3d43e1 |
| fd3148f2288e | 2026-11-09 13:54 | A2 | tree == HEAD-ancestor 1de6a84dab00 | fix(ui): 宿主补丁的两个 hunk 计数各补 1 行 —— the host patch's two hunk counts gain the line they lost |
| 5b246d908264 | 2026-11-09 13:15 | A2 | tree == HEAD-ancestor d8cdae123f2f | fix(ui): 宿主补丁的两个 hunk 计数各补 1 —— the host patch's two hunk counts gain the line they lost |
| 19b45afa06e8 | 2026-11-09 12:31 | A2 | tree == HEAD-ancestor a720d6fb0ca7 | fix(governance): 第二人批准的发起人配对只认 `awaiting a second person` —— the join no longer takes an immediate-tier hold |
| de2eb111212b | 2026-11-09 12:11 | A2 | tree == HEAD-ancestor b2a92464bca7 | fix(audit): the merged vocabulary names the pms iteration tool — 合入后的词表补上 pms 迭代工具 |
| 8ae117fd2480 | 2026-11-09 12:02 | A2 | tree == HEAD-ancestor 0fd4380f3cd1 | merge(u2): the verified second-approver line lands — 合入已验证的第二批准人线 |
| 0a2635dba57d | 2026-11-09 09:03 | A2 | tree == HEAD-ancestor cc1de2de5a33 | fix(audit): 审计链页给宿主供出的每个工具配上业务词，G-2 的「做了什么」答得出 —— every served tool gets a business word, so the blocked write |
| b392781440c4 | 2026-11-09 08:17 | A2 | tree == HEAD-ancestor 93793d7dac67 | fix(audit): 审计页同一行的第三问只答一次，管理员也读得出批准人 —— one row answers ③ once, and the administrator reads the approver's na |
| f9014f036245 | 2026-11-09 08:13 | A3 | tree == 8b3f589351a2 (other ref) | feat(governance): 行动中心加第二人批准卡，发起人由审计配对 —— a second-approver card, its initiator paired off the audit chain |
| 80a430a78f5c | 2026-11-09 07:41 | A3 | tree == 745332e6f5d2 (other ref) | merge(u1): 审计按业务对象 + 区间检索并入 —— audit search by object + range joins |
| e4524959e393 | 2026-11-08 09:25 | B5 | unique blobs only as unreferenced objects (5 path) | ci(real-stack): 失败自解释 + 本地同形一键 — a red run explains itself, and one local command mirrors CI |
| b4c7799c26fa | 2026-11-08 09:25 | B4 | unique blobs on other refs (5 path) | ci(real-stack): 失败自解释 + 本地同形一键 — a red run explains itself, and one local command mirrors CI |
| 3d4eeb25b6df | 2026-11-08 08:54 | A2 | tree == HEAD-ancestor 1d7b7baf4ff0 | merge(m3): pms 迭代接成治理接缝并入 — the pms iteration joins the governance seam |
| 4406bc6aba3f | 2026-11-07 00:32 | B1 | patch-id == HEAD commit 5ab4e4882d76 | chore(gates): pms 工作项动态门显式列入固定顺序 — pin the pms work-item activity gate in the fixed order |
| 1189632874a1 | 2026-11-07 00:32 | A2 | tree == HEAD-ancestor 5ab4e4882d76 | chore(gates): pms 工作项动态门显式列入固定顺序 — pin the pms work-item activity gate in the fixed order |
| 55540acdda83 | 2026-11-06 21:40 | B1 | patch-id == HEAD commit 558e1a9f8112 | chore(deps): keelbase4j 抬到 0.1.17 —— 审计两档的 ③ 现在有运行时支撑 — bump keelbase4j to 0.1.17 |
| 3e13d8ea901a | 2026-11-06 18:55 | A3 | tree == 3e13d8ea901a (other ref) | fix(system): 修复超管切换租户后的菜单查询范围 |
| ae40c49907a8 | 2026-11-06 18:54 | A3 | tree == ae40c49907a8 (other ref) | fix(system): 修复超管切换租户后的菜单查询范围 |
| 11d92d5b17e5 | 2026-11-06 14:41 | B1 | patch-id == HEAD commit 5ab4e4882d76 | chore(gates): pms 工作项动态门显式列入固定顺序 — pin the pms work-item activity gate in the fixed order |
| 79f67da49fa5 | 2026-11-06 14:40 | A2 | tree == HEAD-ancestor ea4d5e5b91a8 | merge(m3): pms 工作项工时接成治理接缝并入 main — the pms work-item work log joins the seam |
| 9d16d09ea17c | 2026-11-06 12:53 | A2 | tree == HEAD-ancestor c6c89ae522f2 | feat(pms): 工作项工时由 exempt 接成 seam——读不到与不存在同一答案 — work-item work logs join the seam, absent and not-yours alike |
| 65ea07efeefd | 2026-11-06 12:16 | A2 | tree == HEAD-ancestor ea02a5f31d19 | merge(pms): 工作项动态接成治理接缝 — pms work-item activity joins the seam |
| 5dec0a9d570d | 2026-11-06 12:14 | A2 | tree == HEAD-ancestor c0ffefc66fdd | merge(gates): 真栈门的等待与 Maven 默认值改为可移植 — portable waits and Maven defaults for real-stack gates |
| f7cf0f858cb7 | 2026-11-06 12:10 | A2 | tree == HEAD-ancestor 63e5ef535339 | merge(realstack): 旁路门第二宿主补数据存储 env — bypass gate's second host gets datastore env |
| 5ba7834ee6b2 | 2026-11-06 12:02 | A2 | tree == HEAD-ancestor 8fd2216bff6c | merge(gates): crm-contact 真栈门不再复用长连接 — the crm-contact gate stops reusing a keep-alive connection |
| b9dfd23e679d | 2026-11-06 09:40 | B1 | patch-id == HEAD commit 558e1a9f8112 | chore(deps): keelbase4j 抬到 0.1.17 —— 审计两档的 ③ 现在有运行时支撑 — bump keelbase4j to 0.1.17 |
| aecc4911bda7 | 2026-11-06 08:25 | A2 | tree == HEAD-ancestor ae5b42da4466 | fix(gates): 联系人门每个请求走新连接 —— one connection per request in the contact gate |
| 470f38b5f509 | 2026-11-06 08:24 | B1 | patch-id == HEAD commit 832d40187229 | feat(audit): 审计两档从 5/6 补到 6/6 —— 被拦下的调用记下对象、第二人批准读得出批准人、`follow_up` 有业务名 |
| 99e09a086562 | 2026-11-06 07:36 | A2 | tree == HEAD-ancestor a1b0c1d657fa | merge(governance): YD-46 的属主租户补偿并入 main —— the effect-owner tenant compensation joins main |
| f928651a26d8 | 2026-11-05 14:10 | A2 | tree == HEAD-ancestor 43496ef90159 | feat(pms): 工作项动态接成治理接缝——按工作项标识符读、沿项目成员事后判属主 — pms's work-item activity feed joins the seam |
| 582ecbe72bd0 | 2026-11-05 14:07 | A2 | tree == HEAD-ancestor b324d3c7d580 | fix(gates): 真栈门的等待与 Maven 默认值改为可移植 — portable waits and Maven defaults for real-stack gates |
| 0c5a286e7ced | 2026-11-05 13:51 | A2 | tree == HEAD-ancestor fd2690c0bb28 | fix(ci): 旁路审计门第二宿主补齐数据存储 env — the bypass-audit gate's second host gets the datastore env |
| 3719429480e5 | 2026-11-05 13:46 | A3 | tree == 8aa537df6798 (other ref) | fix(gates): built 前置要看本地库里的 reactor 真 jar — the built prerequisite must see the reactor's real jars |
| 138ff7cc7a9a | 2026-11-05 13:44 | A2 | tree == HEAD-ancestor a1b0c1d657fa | docs(governance): state the owner-tenant read's staleness — 说明属主租户读的时效性 |
| d5b18697bb78 | 2026-11-05 13:39 | A2 | tree == HEAD-ancestor bdfc91dfd194 | fix(governance): compensate under the effect owner's tenant — 按 effect 属主的租户补偿 |
| 11b1533e9a8c | 2026-11-05 13:21 | A2 | tree == HEAD-ancestor 00edc351110b | merge(gates): 本地全门一键入口并入 main — one local entry for every gate |
| 73fb114f8b0c | 2026-11-05 13:18 | A2 | tree == HEAD-ancestor 2d122cd366d0 | merge(deploy): 部署陈述与 jar 对齐 —— fms 在 jar 但不展示、hrm/report 不在 jar — deployment statements match the jar |
| d6809a6156a3 | 2026-11-05 12:29 | A2 | tree == HEAD-ancestor 6272b83817a7 | feat(gates): 本地全门入口 +「本地跑的集合 == CI 跑的集合」自检 — a local all-gates entry and a set-equality keeper |
| 926b45cb2686 | 2026-11-05 09:00 | A2 | tree == HEAD-ancestor add4cd1a39c1 | merge(m7): record-names 只答调用方自己的账本行 — names only rows the caller owns |
| 36c56f4ed2d5 | 2026-11-05 08:53 | A2 | tree == HEAD-ancestor 5310e2a93441 | fix(ledger): record-names 按调用方自己的账本行作答 — names only rows the caller owns |
| d3ea78d8950a | 2026-11-04 21:04 | A2 | tree == HEAD-ancestor 4770f6c3bcb9 | fix(gates): 两处新真栈门的读数改由断言算出 — the two new real-stack gates compute their readings from the assertions |
| 8d12244e394a | 2026-11-04 21:04 | B1 | patch-id == HEAD commit 4770f6c3bcb9 | fix(gates): 两处新真栈门的读数改由断言算出 — the two new real-stack gates compute their readings from the assertions |
| 0980a533d50f | 2026-11-04 12:47 | A2 | tree == HEAD-ancestor 4ad99d58bfc8 | merge(gates): 触发词唯一性静态门禁并入 main — the trigger-uniqueness gate onto main |
| 0838e140fc3b | 2026-11-04 12:46 | A2 | tree == HEAD-ancestor 4b3c539030a1 | docs(deploy): fms 的 jar/种子陈述对齐——在 jar 里但不展示、表不灌 — the fms deployment statements now agree |
| a758e764d1bf | 2026-11-04 12:38 | A2 | tree == HEAD-ancestor 4b1c3a81c410 | fix(gates): 一条路由都没读到时报读脚本出错，而不是绿 — an empty reading is the reader's error, not a pass |
| 8caa90c0adc0 | 2026-11-04 12:37 | A2 | tree == HEAD-ancestor 84ea5f20e169 | feat(gates): 触发词唯一性静态门禁——两个工具面不得对同一句话都作答 — a static gate for trigger uniqueness across tool faces |
| fcd827482d1d | 2026-11-04 12:28 | A2 | tree == HEAD-ancestor 23b0aff7624d | merge(yd45): 追溯页显示 R4 第二批准人并入演练分支 — YD-45's second approver onto the rehearsal branch |
| 69526329f80c | 2026-11-04 12:24 | A2 | tree == HEAD-ancestor 33845f945995 | merge(m7-c3): 台账目标列按行问宿主并入演练分支 — M7's ledger target column onto the rehearsal branch |
| 8898a8236bbd | 2026-11-04 12:20 | A2 | tree == HEAD-ancestor b2ed10495c79 | merge(alias-gate): camelCase 别名门并入演练分支 — the camelCase alias gate onto the rehearsal branch |
| 35645f5a85e7 | 2026-11-04 12:02 | A2 | tree == HEAD-ancestor d03dfa076ddb | merge(m3): crm 跟进记录从 tool-only 接成 seam 并入 main — the crm follow-up record joins the seam |
| 330231c4a1f1 | 2026-11-04 12:01 | A2 | tree == HEAD-ancestor d5b562953af9 | merge(gates): 生成器边界的看门测试并入 main — the boundary keeper test onto main |
| d96aa496915c | 2026-11-04 08:59 | A2 | tree == HEAD-ancestor 5f49f0040993 | fix(ci): 旁路门作业名上的期望条数改成实际的 26 — the bypass gate's CI step names its real count |
| 9ab648d70c4b | 2026-11-04 08:53 | A2 | tree == HEAD-ancestor e2710a78e4f0 | fix(ledger): 目标列改为按行问宿主 — the target column asks the host for a record name |
| 0e2c963b2786 | 2026-11-04 08:52 | A2 | tree == HEAD-ancestor 8715efff5490 | feat(crm): 跟进记录接成治理接缝——按记录编号读、沿 biz_type+biz_id 判属主 — M3's follow-up record joins the seam |
| dd3a6aeede70 | 2026-11-04 08:38 | B1 | patch-id == HEAD commit 4770f6c3bcb9 | fix(gates): 两处新真栈门的读数改由断言算出 — the two new real-stack gates compute their readings from the assertions |
| dbaffbc0a0e5 | 2026-11-04 08:38 | A2 | tree == HEAD-ancestor b7d8417a5bb0 | feat(trace): show the R4 second approver on the trace and audit pages — 追溯页与审计链页显示 R4 第二批准人 |
| ac5dc1d93822 | 2026-11-04 08:27 | A2 | tree == HEAD-ancestor 2585b66614bc | fix(oa): 邮箱未读统计的别名全大写，在 PG 上取不到 — upper-case aliases in the OA mail unread count, unreadable on PostgreSQL |
| d09312f23d67 | 2026-11-04 08:27 | A2 | tree == HEAD-ancestor fc133a6c9449 | merge(ai1-skill): SKILL's default policy is declared, not changed — SKILL 默认开关的声明并入 main |
| f3f61f99b445 | 2026-11-04 08:06 | A2 | tree == HEAD-ancestor 27e99e772726 | docs(ai1-skill): declare what is off in a fresh deployment — 声明新部署下 SKILL 工具的默认开关 |
| 2be55e76fd01 | 2026-11-04 07:53 | A2 | tree == HEAD-ancestor 1f19f94683c1 | ci(sql-aliases): 把 PG 上的 camelCase 列别名做成门禁 — a gate for camelCase column aliases on PostgreSQL |
| a06042b18f5e | 2026-11-04 07:46 | A2 | tree == HEAD-ancestor 6067a5336025 | test(gates): 生成器边界有了看门测试 — the generator boundary gets a keeper test |
| 2f870db60995 | 2026-11-04 07:28 | A2 | tree == HEAD-ancestor 9db469de5ca4 | fix(gates): the member DDL is declared hand-written — 会员建表脚本补进边界声明 |
| fdafe3ed50d1 | 2026-11-04 07:20 | A2 | tree == HEAD-ancestor 36dc8850caba | merge(fix): the last two camelCase aliases become snake_case — 另两处 camelCase 别名改为下划线 |
| 1e50f7029d78 | 2026-11-04 07:19 | A2 | tree == HEAD-ancestor 9bf367fc04b3 | merge(ci): the real-stack gates job onto main — 真栈场景门作业并入 main |
| 1f0cb759f778 | 2026-11-03 23:36 | B5 | unique blobs only as unreferenced objects (1 path) | merge(member): 会员用户与积分记录并入粗闸读 — the member user and point records join through the coarse gate |
| dadab45a22ce | 2026-11-03 23:22 | B1 | patch-id == HEAD commit bfa3ae2ae722 | fix(gates): 旁路门补回「开关关闭 ⇒ 零行」场景 — the bypass gate again guards the switch-off property |
| 99e6f69d1988 | 2026-11-03 23:04 | A2 | tree == HEAD-ancestor a2aa83062c50 | merge(m3): pay 的支付单/退款/转账并入治理接缝 — the pay order, refund and transfer faces join the seam |
| 7ad44fea285a | 2026-11-03 23:04 | A2 | tree == HEAD-ancestor a2aa83062c50 | merge(m3): pay 的支付单/退款/转账并入治理接缝 — the pay order, refund and transfer faces join the seam |
| a26c0afa77f0 | 2026-11-03 20:58 | B1 | patch-id == HEAD commit e29c13ce77f1 | feat(pay): M3 第三件——钱包流水接上「按流水号读 + 沿 wallet_id 判属主」，剩余七个对象逐个定姿态 — M3's third item: the wallet transaction joins |
| 140a85569768 | 2026-11-03 20:45 | A2 | tree == HEAD-ancestor a2aa83062c50 | Merge branch 'main' into tmp/m3-pay-close-rehearsal |
| 79903623c6bf | 2026-11-03 18:34 | A2 | tree == HEAD-ancestor 82a7d8564a93 | feat(member): M3 第二模块第三件——签到记录与等级记录接入粗闸读 — M3's second module, third item: sign-in and level records join the  |
| ac1bf0784ed0 | 2026-11-03 14:23 | A2 | tree == HEAD-ancestor b240652a0170 | feat(deploy): OA 的控制台随读面一并打开——上游本就带菜单与权限码 — the OA console opens with the read face; upstream already ships it |
| a32637117614 | 2026-11-03 14:16 | A2 | tree == HEAD-ancestor 9ed5b7234992 | fix(oa): 列表路由的触发词避开 BPM 样例，真栈门抓到的撞车 — the list route's phrases step aside from the BPM sample, a collision the |
| dbc536ff4c88 | 2026-11-03 14:05 | A2 | tree == HEAD-ancestor 8deef77292a7 | fix(deploy): oa 的表随模块进引导——从 skip 挪到 load — the oa tables join the bootstrap, skip moves to load |
| 54ee2e50d751 | 2026-11-03 14:04 | A2 | tree == HEAD-ancestor ef9d54bf7928 | feat(oa): 打开 OA 读面——14 个申请单据的按 id 读接入第三形态 — open the OA read face: fourteen application documents join the rea |
| f5d19ff808d2 | 2026-11-03 13:35 | A2 | tree == HEAD-ancestor 291f97d027fd | merge(member): 会员用户与积分记录并入粗闸读 — the member user and point records join through the coarse gate |
| a5e9d17b16d7 | 2026-11-03 13:33 | A2 | tree == HEAD-ancestor 503076c0a0d7 | merge(pay): 支付单探针的读数改由断言算出 — the payment-order gate's readings are computed from its assertions |
| 2bccedec96d3 | 2026-11-03 13:32 | A2 | tree == HEAD-ancestor b927f79b7469 | merge(ci): 基线三红的收口与按需触发并入 — the baseline trio's close-out and the on-demand trigger join |
| 4a4ad8afe299 | 2026-11-03 13:15 | A2 | tree == HEAD-ancestor ba6043d33b07 | test(gates): add projection, member-id and cross-tenant assertions to the pay/member scenario gates — 给 pay/me |
| b7a6f610dd07 | 2026-11-03 13:03 | B5 | unique blobs only as unreferenced objects (1 path) | merge(member): 会员用户与积分记录并入粗闸读 — the member user and point records join through the coarse gate |
| 06dbb81f4389 | 2026-11-03 13:02 | A3 | tree == d7f09fbe2f1b (other ref) | feat(pay): 钱包充值单接成治理接缝——补只读单行口并按标识符读、沿 wallet_id 判属主 — M3's wallet recharge joins the seam with a read-only si |
| 251610be1b6f | 2026-11-03 13:01 | A2 | tree == HEAD-ancestor e0e4f7018ff7 | merge(m3): member 的积分记录与 pay 三件合到同一棵树 — bring member's point records and pay's three faces onto one tree |
| 1aab22f1780b | 2026-11-03 12:59 | B5 | unique blobs only as unreferenced objects (1 path) | merge(pay): 支付单探针的读数改由断言算出 — the payment-order gate's readings are now computed from its assertions |
| 6b44a50d73bf | 2026-11-03 12:59 | B5 | unique blobs only as unreferenced objects (1 path) | merge(ci): 五道真栈门成为第十道 CI 作业并入 — the five real-stack gates join as the tenth CI job |
| 3dabc9d3b3e1 | 2026-11-03 12:58 | A2 | tree == HEAD-ancestor e2d9c0f6518a | merge(ci): 真栈门接入 GitHub Actions — every scenario gate runs against a built stack |
| 750c4dd75e25 | 2026-11-03 12:58 | A2 | tree == HEAD-ancestor 8045abe74a79 | merge(gates): 一键脚本两轮读数比对 — the all-gates run gains --repeat |
| a0659804009d | 2026-11-03 12:58 | A2 | tree == HEAD-ancestor 30ea71f2ec87 | merge(scripts): 门禁数据存储一键准备 — one command for the gates' datastore |
| ebe83052bd31 | 2026-11-03 12:55 | B3 | all candidate-side blobs in HEAD ancestry | merge(ci): 基线三红的收口与按需触发并入 — the baseline trio's close-out and the on-demand trigger join |
| a5a8caa1fa8f | 2026-11-03 12:55 | A2 | tree == HEAD-ancestor 6605985567bb | feat(gates): 一键脚本加 --repeat N，两轮读数逐字节比对 — run-all-scenarios gains --repeat N with a byte-for-byte comparison |
| 9a3e6e81defc | 2026-11-03 12:48 | A2 | tree == HEAD-ancestor 3fabeb21ec4a | ci(real-stack): 28 道真栈场景门接入 GitHub Actions — every scenario gate runs against a built stack |
| cb56a8bbba39 | 2026-11-03 12:40 | A3 | tree == b8a4b9c74dda (other ref) | fix(gates): 旁路门补回「开关关闭 ⇒ 零行」场景 — the bypass gate again guards the switch-off property |
| 1bf38afaeaef | 2026-11-03 12:31 | A2 | tree == HEAD-ancestor 4ec8a0173fee | feat(scripts): 一键准备全部门禁的数据存储 — one command for the gates' datastore |
| fc936f3c19a5 | 2026-11-03 12:07 | A2 | tree == HEAD-ancestor a2aa83062c50 | merge(m3): pay 的支付单/退款/转账并入治理接缝 — the pay order, refund and transfer faces join the seam |
| 206831d83881 | 2026-11-03 08:57 | A2 | tree == HEAD-ancestor 4a96b5ca77d3 | feat(member): M3 第二模块第二件——积分记录接入粗闸读，按会员收口 — M3's second module, second item: point records join the coarse gat |
| 561f7efcf66f | 2026-11-03 08:48 | A2 | tree == HEAD-ancestor e5640d84e1b4 | feat(member): M3 第二模块首件——会员用户走粗闸读，C 端登录面与令牌混同一并关掉 — M3's second module: the member user joins through the coar |
| 37e1a9545678 | 2026-11-03 08:27 | A3 | tree == 0312ccd229e6 (other ref) | feat(pay): M3 第三件——钱包流水接上「按流水号读 + 沿 wallet_id 判属主」，剩余七个对象逐个定姿态 — M3's third item: the wallet transaction joins |
| acdd1ea711b9 | 2026-11-03 08:10 | A2 | tree == HEAD-ancestor a062569cabdf | test(pay): 支付单探针的读数改由断言算出，并写明红对照做法 — the payment-order gate computes its readings and documents the red contro |
| 317cf7c0da80 | 2026-11-03 08:09 | A2 | tree == HEAD-ancestor 82bdc70c95a3 | chore(ci): 本文件可在特性分支上点名跑一次 — the workflow can be run on a feature branch on demand |
| 47a1e407b2d8 | 2026-11-03 08:05 | A2 | tree == HEAD-ancestor a2aa83062c50 | Merge branch 'main' into tmp/m3-pay-close-rehearsal |
| e73c95659d05 | 2026-11-03 08:01 | A3 | tree == 82ea5ef16b4e (other ref) | Merge branch 'claude/practical-benz-fedb88' into rehearse/merge-1103 |
| 688c18d4960a | 2026-11-03 07:55 | A3 | tree == dbefa5b6299b (other ref) | Merge branch 'plan/gates-ci-1102' into rehearse/merge-1103 |
| baecb6e622d9 | 2026-11-03 07:47 | A2 | tree == HEAD-ancestor a2aa83062c50 | Merge branch 'plan/m3-pay-second-1102' into rehearse/merge-1103 |
| 73d6c73cae4d | 2026-11-03 07:46 | A3 | tree == e2fb03da27e3 (other ref) | Merge branch 'plan/m3-pay-1102' into rehearse/merge-1103 |
| ed6e09a963d7 | 2026-11-03 02:45 | A2 | tree == HEAD-ancestor 4e436e3636a9 | fix(gates): the remaining real-stack gates read the text result id — 其余真栈门也按文本读结果 id |
| a100cf84e76c | 2026-11-03 02:45 | A2 | tree == HEAD-ancestor 4e436e3636a9 | fix(gates): every gate reads the text result id — 每个门禁都按文本读结果 id |
| fff80d245f38 | 2026-11-03 02:44 | B5 | unique blobs only as unreferenced objects (4 path) | fix(gates): every gate reads the text result id — 每个门禁都按文本读结果 id |
| 39d54c2d9819 | 2026-11-03 02:44 | A2 | tree == HEAD-ancestor 4e436e3636a9 | fix(gates): every gate reads the text result id — 每个门禁都按文本读结果 id |
| 87c82900b0e2 | 2026-11-02 23:54 | B5 | unique blobs only as unreferenced objects (3 path) | fix(conformance): the two pre-push blockers are closed — 推送前的两个阻断项收口 |
| 33153e29f168 | 2026-11-02 23:54 | B5 | unique blobs only as unreferenced objects (3 path) | fix(conformance): the two pre-push blockers are closed — 推送前的两个阻断项收口 |
| 25664264e5e2 | 2026-11-02 23:54 | B5 | unique blobs only as unreferenced objects (3 path) | fix(conformance): the two pre-push blockers are closed — 推送前的两个阻断项收口 |
| 564f2b044ec3 | 2026-11-02 23:23 | A2 | tree == HEAD-ancestor f981dbac27b4 | merge(m2): main onto the M2 line — 把发布线并入 M2 线（反向演练） |
| f135b2488fc7 | 2026-11-02 20:59 | A2 | tree == HEAD-ancestor b9a1edab189c | merge(bpm): the write face, and the governance batch it carries — 写面修复及其所属的治理批次一并并入 |
| 4ba098fc3110 | 2026-11-02 20:34 | A2 | tree == HEAD-ancestor 2024335abe2f | merge(m2): 并入 FMS 期初/结账方案接缝与四豁免 — bring in the FMS initial-balance and closing-scheme seams |
| 3c5891660e7f | 2026-11-02 18:59 | A2 | tree == HEAD-ancestor 40410ab4ab11 | docs(governance): 把「按标识符读 + 事后判属主」写进模块接入口径 — add read-by-identifier-with-owner-check to the module-onboarding  |
| 87de511379f2 | 2026-11-02 18:44 | A2 | tree == HEAD-ancestor 058b9291409e | feat(pay): M3 第二件补——退款单与转账单按同一形态接入，pay 三类无属主位对象接完 — M3's second item, continued: refunds and transfers join th |
| fc76d083f2b6 | 2026-11-02 18:37 | A3 | tree == c253239d6108 (other ref) | fix(conformance): 文本 id 比较收尾 — the remaining text-id comparisons in the scenario scripts |
| 5733f002389d | 2026-11-02 18:33 | A2 | tree == HEAD-ancestor 0ca4bca82dd1 | chore(scripts): mark the preparation script executable — 准备脚本加可执行位 |
| 0f1448b3aecd | 2026-11-02 18:33 | B5 | unique blobs only as unreferenced objects (4 path) | fix(gates): every gate reads the text result id — 每个门禁都按文本读结果 id |
| db4e25498f4d | 2026-11-02 18:32 | A2 | tree == HEAD-ancestor af59a9e6e061 | feat(scripts): an offline Maven baseline can be prepared and checked — 离线 Maven 基线可准备、可核对 |
| e4763f5e4d7a | 2026-11-02 18:30 | A3 | tree == 3a1909fbb43c (other ref) | fix(gates): 收尾 SQL 按文本比 result_id、字典表按整数比 deleted — gate cleanup compares result_id as text and dict.deleted a |
| 2b02b2b37b65 | 2026-11-02 18:28 | A2 | tree == HEAD-ancestor 8228cb90bdd8 | feat(pay): M3 第二件——支付单按标识符读 + 事后判属主，分页在工具路径上拒绝 — M3's second item: the payment order read by identifier with i |
| 870e03dbffdf | 2026-11-02 18:28 | A2 | tree == HEAD-ancestor 17e3dfdcca1f | fix(conformance): the last three scenario scripts compare result_id as text — 其余三个场景脚本改按文本比较 result_id |
| 934f7467b5dc | 2026-11-02 18:19 | A3 | tree == 7aed6328e699 (other ref) | fix(conformance): 文本 id 与产品触发词撞车 — text ids and the product trigger collision |
| f287c6b1e324 | 2026-11-02 14:18 | A2 | tree == HEAD-ancestor 7310af132ef9 | feat(gates): 一键跑完全部真栈场景门并汇总 — one command for every real-stack gate, with a summary |
| 76b9fc2b6cc3 | 2026-11-02 13:58 | A2 | tree == HEAD-ancestor a2570a7c2011 | ci(gates): the coverage ledger is held at zero gaps — 覆盖门改按「完全接入」跑 |
| ad69c5cab5bc | 2026-11-02 13:48 | A2 | tree == HEAD-ancestor d0acc5022c17 | merge(m7): the audit-chain note names the coverage statement, not its position — 审计链说明改指覆盖声明，不再指方位 |
| f26349ce0c29 | 2026-11-02 13:41 | A2 | tree == HEAD-ancestor 319a9fbb5799 | merge(main): 修复分支追上 main — bring the fix branch up to main |
| c7a593778d45 | 2026-11-02 13:38 | A2 | tree == HEAD-ancestor 878c40f32b11 | fix(bpm): 撤回工具的撤销档改为 none — the cancel tool stops claiming it is revocable |
| 546c7e951ba1 | 2026-11-02 13:36 | B5 | unique blobs only as unreferenced objects (3 path) | fix(conformance): the two pre-push blockers are closed — 推送前的两个阻断项收口 |
| f94a2214bc18 | 2026-11-02 13:34 | A2 | tree == HEAD-ancestor 26bbe1884d53 | fix(generated): 生成模块的触发词改用「生成」独占标记 — the generated routes claim phrases no hand-written route owns |
| ede67c686eef | 2026-11-02 13:24 | A2 | tree == HEAD-ancestor b33798913a7b | merge(plan): 修复分支追上当前集成线 — bring the fix branch up to the current integration line |
| 27f9cb6ca0ba | 2026-11-02 13:24 | B3 | all candidate-side blobs in HEAD ancestry | WIP on fix/products-trigger: ffab065f75 merge(gate): 并入生成模块门禁脚本修复 — bring in the generated-module gate fixes |
| 9b43a03ac934 | 2026-11-02 13:10 | A2 | tree == HEAD-ancestor ffab065f75b1 | merge(gate): 并入生成模块门禁脚本修复 — bring in the generated-module gate fixes |
| e423e052ecdf | 2026-11-02 13:00 | A2 | tree == HEAD-ancestor cfdf967106e4 | feat(pay): M3 首件——钱包接入治理接缝，属主是 user_id + user_type 一对 — M3's first item: the wallet joins the seam, owned by t |
| 9391b2933abc | 2026-11-02 12:54 | A2 | tree == HEAD-ancestor 39f61c1b5c8e | ci(gates): 五道真栈场景门成为 CI 作业 — the five real-stack gates become a CI job |
| fa537870dc78 | 2026-11-02 12:49 | A3 | tree == d2fece9e402f (other ref) | docs(onboarding): sync the zh-CN mirror — 接入清单中文镜像对齐到当前事实 |
| 7e38b25d5701 | 2026-11-02 12:41 | A2 | tree == HEAD-ancestor f981dbac27b4 | merge(m2): main onto the M2 line — 把发布线并入 M2 线（反向演练） |
| a39b4d99484d | 2026-11-02 12:30 | A2 | tree == HEAD-ancestor ffab065f75b1 | fix(gate): products 生成模块门用独有触发词、收尾按文本比较 — the generated-module gate uses its own trigger and a text join |
| fb8d038059ed | 2026-11-02 12:29 | A3 | tree == 4a8bd3b572ac (other ref) | fix(scripts): the contact gate's repo default is portable — 联系人门禁的仓库默认值改为可移植 |
| a58a96203791 | 2026-11-02 12:26 | A2 | tree == HEAD-ancestor f981dbac27b4 | merge(m2): the M2 seams and real-stack gates onto main — M2 的治理接缝与真栈门并入 main |
| b31ba829adcf | 2026-11-02 12:24 | A3 | tree == e2f3a7581ebb (other ref) | docs(onboarding): M2 close-out — 接入清单更新到全量事实（137 service · seam 25 · gap 0） |
| 8c7d9408c7df | 2026-11-02 08:44 | A2 | tree == HEAD-ancestor 4006870a6707 | merge(m2): 并入公告/文件真栈门与结果类型词表 — bring in the notice/file gates and the result-type vocabulary |
| b5c8dd42f9eb | 2026-11-02 08:44 | A2 | tree == HEAD-ancestor 5639691d3dbd | merge(m2): 并入 FMS 读接缝真栈门 — bring in the FMS read-seam gates |
| b526646deb4b | 2026-11-02 08:44 | A2 | tree == HEAD-ancestor afcb8955ca01 | merge(m2): 并入 BPM 真栈场景门 — bring in the BPM real-stack gates |
| f5b7f164f580 | 2026-11-02 08:39 | A2 | tree == HEAD-ancestor a2189df37a90 | feat(gates): notice and file real-stack gates, and the console result-type vocabulary — 公告与文件真栈门 + 控制台结果类型词表补全 |
| bc3f46737c20 | 2026-11-02 08:33 | A2 | tree == HEAD-ancestor 0a6713026c14 | test(fms): real-stack gates for the four M2 read seams — 四个 M2 读接缝补真栈场景门 |
| eab1e38ba96d | 2026-11-02 08:29 | A2 | tree == HEAD-ancestor b9a1edab189c | merge(bpm): the write face, and the governance batch it carries — 写面修复及其所属的治理批次一并并入 |
| bb6604909ee9 | 2026-11-02 08:27 | A2 | tree == HEAD-ancestor afcb8955ca01 | feat(bpm): real-stack scenario gates for the three BPM seams — BPM 三条接缝补真栈场景门 |
| 36c9fa0f6a29 | 2026-11-02 08:24 | A2 | tree == HEAD-ancestor b9a1edab189c | chore(deps): every module pins runtime 0.1.16, not a half-bump — 各模块统一钉到运行时 0.1.16，不再是半抬 |
| ad7eea41fcf0 | 2026-11-02 08:14 | A2 | tree == HEAD-ancestor 16bc43a88eec | fix(rehearse): the audit-chain page keeps the shared line's shape — 审计链页保持共享线的样子 |
| b03b07d5aba7 | 2026-11-02 08:10 | A2 | tree == HEAD-ancestor 9abce85fcd7b | fix(m7): 审计链说明只说「覆盖声明」，不再指「上面」 — the audit chain note names the coverage statement |
| 83f87a1a230d | 2026-11-02 07:59 | A2 | tree == HEAD-ancestor 9c31e8b64157 | merge(bpm): the write-face branch onto current main — 写面分支并入当前 main（演练） |
| 17e3ca583c5e | 2026-11-02 07:45 | A2 | tree == HEAD-ancestor 2024335abe2f | merge(m2): 并入 FMS 期初/结账方案接缝与四豁免 — bring in the FMS initial-balance and closing-scheme seams |
| 756e86240722 | 2026-11-02 07:43 | A2 | tree == HEAD-ancestor 7517a49671f6 | merge(m2): 并入 FMS 读数面接缝 — bring in the FMS reporting seam |
| 7be873aa8757 | 2026-11-02 07:43 | A2 | tree == HEAD-ancestor f5504ac33688 | merge(m2): 并入 BPM 抄送接缝与评论/消息豁免 — bring in the BPM copy seam and the two exemptions |
| 23a5945a117b | 2026-11-01 10:30 | A2 | tree == HEAD-ancestor 7517a49671f6 | scratch sim 2: +fms reporting |
| 497b6f63ed80 | 2026-11-01 10:25 | B3 | all candidate-side blobs in HEAD ancestry | scratch sim: plan + fms-reporting |
| d81e830e84d3 | 2026-10-30 21:15 | B1 | patch-id == HEAD commit f1874da36870 | chore(deps): the host pins the released runtime 0.1.15 — 宿主 pin 抬到已发布的运行时 0.1.15 |
| 4b4e86142e18 | 2026-10-30 21:06 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: f3de655c7d docs(readme): link the article series from the generated family block — 家族段增加系列长文入口 |
| ea8ede3b4c3d | 2026-10-30 18:31 | A2 | tree == HEAD-ancestor b35a37e18e64 | test(governance): 合同场景门（真栈读数） — the contract scenario gate, measured on a real stack |
| ec0512a570ee | 2026-10-30 18:23 | A2 | tree == HEAD-ancestor bd7664372cfc | feat(governance): 回款接入治理（切面 + 工具面 + 台账） — receivables come under governance (seam, tool face, ledger) |
| 25177b816594 | 2026-10-30 13:58 | A2 | tree == HEAD-ancestor 39e9528e13d2 | feat(governance): 合同接入治理（切面 + 工具面 + 台账） — contracts come under governance (seam, tool face, ledger) |
| 8b3e026a6952 | 2026-10-30 13:52 | A2 | tree == HEAD-ancestor 7596347093af | merge(m0): 并入现行 main（17 笔） — bring in current main |
| fd6a97c69243 | 2026-10-30 13:49 | A2 | tree == HEAD-ancestor 04deaa558363 | fix(governance): 账本对象名统一 oauth2-*，边界页读到的不再是 o-auth2-* — ledger object names read oauth2-*, not o-auth2-* |
| a59a45c89513 | 2026-10-30 13:46 | A2 | tree == HEAD-ancestor 36344bd7afa8 | feat(governance): 边界页画治理覆盖账本，coverage 门接进 CI — the boundary page draws the coverage ledger, and the gate runs  |
| 609e34010eb4 | 2026-10-30 13:41 | A2 | tree == HEAD-ancestor c3cdb7963ae1 | ci(script-tests): 让每个 scripts 测试都真的跑起来 — every script test runs in CI |
| e98e9f98e259 | 2026-10-30 13:38 | A2 | tree == HEAD-ancestor e2bdac1551f6 | feat(governance): 新增覆盖账本、coverage 门与切点存在性测试 — a coverage ledger, a coverage gate, and a pointcut-target test |
| b97dd6f5b4dc | 2026-10-30 12:24 | A2 | tree == HEAD-ancestor a9013fff0d52 | merge(yd42): 合入记录名窄读面 — bring in the record-names read face |
| d696fff4b35d | 2026-10-30 12:07 | A2 | tree == HEAD-ancestor 6fdde7d43da9 | merge(i18n): 补审计链表头对象词条与键覆盖门禁 — the Object heading and a key-coverage gate |
| d9c9f27a32bb | 2026-10-30 09:20 | A2 | tree == HEAD-ancestor 3e570db704d0 | feat(yd42): 审计第三问补上记录名 — the third question now names the record |
| 5462dc1ef34a | 2026-10-30 08:45 | A2 | tree == HEAD-ancestor 6fdde7d43da9 | fix(i18n): 补上审计链页的对象列表头词条，并加一道能红的键覆盖门禁 — the Object column heading, and a key-coverage gate that can go red |
| b6c8ecff1eb7 | 2026-10-29 23:52 | B1 | patch-id == HEAD commit bf0c2a9e111e | test(rendered-copy): 挂载闸门补一条回归测试 — a keeper for the mount gate |
| be1bb034da1b | 2026-10-29 19:54 | B1 | patch-id == HEAD commit 13fcdbf3e96a | fix(gate): 补偿器随模块走后，台账探针那道闸也要跟上 — the probe gate follows compensators into modules |
| 87b2b74fc11c | 2026-10-29 13:50 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: 92683603cb merge(yd42): 并入被拒操作的对象修复 — the refused call's object comes in |
| 6c9eefd47e29 | 2026-10-29 13:50 | A2 | tree == HEAD-ancestor b5b429bb9b4b | merge(yd44): 并入补偿器随模块走 — bring in YD-44: a compensator travels with its module |
| 6c2c2408632a | 2026-10-29 13:47 | A2 | tree == HEAD-ancestor 6261a2112913 | fix(governance): 补偿器随模块走，新模块不再碰平台文件 — a compensator travels with its module (YD-44) |
| d449b8758456 | 2026-10-29 13:38 | A3 | tree == ea2dc8dae3c6 (other ref) | fix(m7): 工具卡按会话读，不再跨会话混列 — the tool card reads per conversation, not the caller's whole ledger |
| 7856e3a4dbb8 | 2026-10-29 13:31 | B1 | patch-id == HEAD commit bf0c2a9e111e | test(rendered-copy): 挂载闸门补一条回归测试 — a keeper for the mount gate |
| 5df98a1ca619 | 2026-10-29 13:08 | A2 | tree == HEAD-ancestor 92683603cb40 | merge(yd42): 并入被拒操作的对象修复 — the refused call's object comes in |
| d49527044db2 | 2026-10-29 12:56 | A2 | tree == HEAD-ancestor ebef4e3ccb5a | fix(governance): 被拒操作读得出业务对象 — a refused call names the record it was about |
| a5e48496e095 | 2026-10-29 12:43 | A3 | tree == c805213dc27c (other ref) | feat(audit): 被拒的那次写也答得出「哪个业务对象」 — a declined write answers which business object |
| 63c75be173f0 | 2026-10-29 12:20 | A2 | tree == HEAD-ancestor 638e38fedc6f | merge(yd42): 并入第五问改读这一行 — the fifth answer is brought in |
| f3884aa07078 | 2026-10-28 23:42 | B4 | unique blobs on other refs (2 path) | merge(m7): 并入现行 main 的渲染门禁加严 — bring in main's stricter rendered-copy gate |
| 417347f5711a | 2026-10-28 19:20 | A2 | tree == HEAD-ancestor 55bef09e674a | On plan/yd42-audit-reader: yd42-fix-wip |
| 211afec1e233 | 2026-10-28 18:38 | A2 | tree == HEAD-ancestor 55beaeb56b50 | fix(m7-ui): 台账两列给读者语言的词、缺口等级本地化、边界页改成路径 × 关卡矩阵 — the ledger names its codes, and the boundary page becomes a m |
| 68abd8c28c24 | 2026-10-28 13:48 | A2 | tree == HEAD-ancestor c4c966a74df0 | feat(ui): 审计详情按业务词答得出六问 — the audit detail answers six questions in business words |
| 5f4245f105f3 | 2026-10-28 13:14 | B4 | unique blobs on other refs (2 path) | merge(m7): 并入现行 main 的渲染门禁加严 — bring in main's stricter rendered-copy gate |
| 06c9decbd13b | 2026-10-28 12:11 | A3 | tree == b73f76db5743 (other ref) | fix(pins): 三处 4J 运行时坐标由 0.1.14-SNAPSHOT 收到 0.1.14 — pin the three runtime coordinates at 0.1.14 instead of a S |
| a9a7b7206074 | 2026-10-28 08:50 | A2 | tree == HEAD-ancestor 7183586bf6c4 | fix(gates): 渲染级门禁看得见算出来的记号 — the rendered-copy gate sees computed markers |
| 36d7ea8728c4 | 2026-10-28 08:34 | A3 | tree == 58fa0b90111f (other ref) | merge(m7): 并入 F-18 被扣原因与步骤 — bring in F-18: the blocked row's reason and step |
| dec8d22f1170 | 2026-10-28 08:34 | A3 | tree == a7d8abd133c8 (other ref) | merge(m7): 并入 F-1/F-2（确认卡显示入参 · 决策轨迹列） — bring in F-1/F-2: the confirmation card shows its arguments, and the  |
| a3ffcae8b5df | 2026-10-28 08:32 | A3 | tree == 9bfd91f4973d (other ref) | merge(m7): 并入 F-12 首页 403 收口（读者首页不再弹「没有该操作权限」） — bring in F-12's home page permission fix |
| db67af26c741 | 2026-10-28 08:31 | A3 | tree == 2de3f35e5c70 (other ref) | merge(m7): 并入 F-14 台账联名（审计链「谁」列显示名称） — bring in F-14 caller names for the ledger's who column |
| 4f65d67c21a8 | 2026-10-28 02:43 | B1 | patch-id == HEAD commit b88c48183fe7 | test(rendered-copy): 把模板真挂载一遍再查记号 — mount every template before checking the markers |
| 5a054aaa55fa | 2026-10-27 18:49 | A2 | tree == HEAD-ancestor 1ac64f852fd3 | feat(ledger): 台账「谁」那一列由服务端联名 —— the ledger names its callers on the server |
| d397e67535de | 2026-10-27 18:34 | A2 | tree == HEAD-ancestor e96def8df5cb | fix(home): 读者进首页不再被「没有权限」弹窗吓一跳 —— readers no longer meet a permission toast on the home page |
| 63a683833c8f | 2026-10-27 18:31 | A3 | tree == 37128719f191 (other ref) | test(rendered-copy): 把模板真挂载一遍再查记号 — mount every template before checking the markers |
| 5feda7901f21 | 2026-10-27 18:29 | A2 | tree == HEAD-ancestor 23641674cbb3 | fix(console): 工具自述不再带反引号，并钉住它 — the tool's own description drops its backticks, and a test pins that |
| 8bd48c97f246 | 2026-10-27 18:29 | A2 | tree == HEAD-ancestor c5d152de5b4a | fix(ui): 决策轨迹的覆盖声明说明「看不见 = 没有授予」 — say in the trace page's coverage statement that a missing page is a missing |
| b4fee0d3c0fb | 2026-10-27 18:20 | A2 | tree == HEAD-ancestor 440f6f22a224 | merge: 并入门禁定位修补与渲染级门禁的 CI 接线 — bring the gate's file:line fix and the CI wiring together |
| 333c5f0b62c8 | 2026-10-27 13:25 | A2 | tree == HEAD-ancestor f2673051c220 | ci(rendered-copy): 把渲染级文案门禁接进 CI — wire the rendered-copy gate into CI |
| e3578096db2b | 2026-10-27 13:22 | A2 | tree == HEAD-ancestor e39b4ee9a6e2 | feat(m7): 确认卡显示将写入的业务事实、决策轨迹可命名 — the confirmation card shows what will be written, and a conversation can be  |
| 2a1ec549fd6a | 2026-10-27 13:09 | A2 | tree == HEAD-ancestor a937b7376dfb | fix(gates): 渲染文案门禁点名文件与行号 — name the file and line for template copy |
| 1453a5f252e2 | 2026-10-27 13:09 | A2 | tree == HEAD-ancestor 69a1f9190baf | test(ai1): 钉住 SKILL 装配点的治理姿态 — pin the SKILL assembly point's governance posture |
| a82a18d554f2 | 2026-10-27 08:36 | A3 | tree == b2c15bdff3dc (other ref) | fix(m7-ui): 工具页两列给读者语言的词、缺口说明给中文、覆盖结论先说参照系 — F-4 / F-5 / F-7 in one pass |
| de91976202c2 | 2026-10-27 00:07 | B5 | unique blobs only as unreferenced objects (1 path) | chore(deps): 运行时钉在正式版 0.1.12 — pin the runtime at the 0.1.12 release |
| 27167d3c9201 | 2026-10-26 20:38 | A2 | tree == HEAD-ancestor 9dab84a99681 | fix(ui): 三处会误导 M7 读者的文案 — three copy defects that mislead the M7 reader |
| 1b2f8889770b | 2026-10-26 20:38 | A2 | tree == HEAD-ancestor 9dab84a99681 | fix(ui): 三处会误导 M7 读者的文案 — three copy defects that mislead the M7 reader |
| 468b38428478 | 2026-10-26 18:47 | A2 | tree == HEAD-ancestor 9108c408092c | fix(config): 硅基流动的默认模型从 Pro 换成 Flash — the SiliconFlow default model moves from Pro to Flash |
| 2d4cc309b8be | 2026-10-26 13:58 | B5 | unique blobs only as unreferenced objects (1 path) | chore(deps): 运行时钉在正式版 0.1.12 — pin the runtime at the 0.1.12 release |
| bd7d695cd61f | 2026-10-26 13:56 | A2 | tree == HEAD-ancestor e672259c9ffb | feat(seed): seed the main repo's demo accounts — 种下与主仓一致的演示账号 |
| e0599231b609 | 2026-10-26 13:55 | A2 | tree == HEAD-ancestor 9a4b6fc30e7d | feat(host): accept the main repo's demo credentials and show them at sign-in — 宿主接受主仓演示口令，并在登录页显示 |
| a6d751619314 | 2026-10-26 13:50 | A2 | tree == HEAD-ancestor 3d38cc60db27 | fix(governance): explain the columns on the page, not in a tooltip — 说明写到页面上，不放悬浮提示 |
| 3e16419e4cbf | 2026-10-26 13:46 | A2 | tree == HEAD-ancestor b1646d6c8ca4 | fix(governance): the boundary table names its checks as checks — 边界表把那列如实叫作检查 |
| b694e72a8d09 | 2026-10-26 13:45 | A2 | tree == HEAD-ancestor 63bbba70a11e | feat(ai1): 四路 AI 工具全部接入治理引擎 — every ai1 tool source goes through the engine |
| ab478a7add42 | 2026-10-26 13:14 | A2 | tree == HEAD-ancestor aaa76d20f1b4 | fix(governance): name the ledger's revoke classes and give "unknown" a referent — 台账档位译成人话，覆盖声明的「未知」补参照系 |
| 1b5943cdbc19 | 2026-10-26 13:11 | A3 | tree == a126975592ef (other ref) | fix(m7-ui): 矩阵表头缩到 12px，英文关卡名不再从单词中间断开 — matrix header at 12px keeps English control names whole |
| 6f92b8fe2310 | 2026-10-26 13:02 | A2 | tree == HEAD-ancestor ef0252178693 | fix(seed): ai1 按钮权限只种行、不加授予 — seed the ai1 button rows without role grants |
| 1bca949a5d82 | 2026-10-26 13:02 | A3 | tree == 5d5a97e8389f (other ref) | fix(m7-ui): 治理边界页先给正向结论、缺口条目化、出处折进开发者信息 — boundary page leads with what is held |
| 517dacdff4db | 2026-10-26 12:58 | A2 | tree == HEAD-ancestor e24f3f025e6c | merge(m7): the boundary page answers "what is held" before it tabulates — 治理边界页先给结论，再展开路径表 |
| 1fe7faab165e | 2026-10-26 12:58 | A2 | tree == HEAD-ancestor 9fcb3c58775e | fix(seed): 补上 ai1 管理台的按钮权限 — seed the ai1 console's button permissions |
| 00242beccfa3 | 2026-10-26 12:57 | A2 | tree == HEAD-ancestor 5e1c60201453 | refactor(governance): formalise the wording of the boundary summary — 边界摘要改用正式语体 |
| 743f3b3d962e | 2026-10-26 12:57 | A2 | tree == HEAD-ancestor 5c00b08f909b | merge(i18n): 治理页不再把 Markdown 当字面字符打印 — bring the i18n Markdown fix onto main |
| 778a8683c385 | 2026-10-26 12:06 | A2 | tree == HEAD-ancestor 678ea50454b6 | fix(governance): the boundary page states what is held before it tabulates it — 治理边界页先给结论，再展开路径表 |
| fb67b4184396 | 2026-10-26 10:42 | A2 | tree == HEAD-ancestor d20b5116b1cf | test(gate): 这个基线上的主体是单数 `Customer`，断言跟着改 — this base names the subject singular, so the assertion follows |
| adf22f0c631a | 2026-10-26 10:39 | A2 | tree == HEAD-ancestor 5e2a5edd140a | chore(release): 在选项 1 的宿主基线上加运行时半 —— 抬 pin 到 0.1.12 并断言 explanation — add the runtime half on the option-1 hos |
| 0946551eb640 | 2026-10-26 09:19 | A3 | tree == 964e33486ba4 (other ref) | chore(release): 抬 pin 到 0.1.12，并给行拒绝加真栈断言 — bump the pin to 0.1.12 and assert the refusal's full shape |
| 675e13339226 | 2026-10-26 09:18 | A3 | tree == f3dd62a3caff (other ref) | fix(governance): 租户包装里拆出两种拒绝，被拒的写不再占住认领 — unwrap both refusal types so a refused write releases its claim |
| 7b1875e05ad9 | 2026-10-26 09:14 | A2 | tree == HEAD-ancestor 21a89bbeb3d5 | fix(governance): a row-scope refusal reaches the caller in the runtime's envelope — 行范围拒绝改以运行时信封到达调用方 |
| 3b9358848d16 | 2026-10-26 08:56 | A3 | tree == 23e3307d0453 (other ref) | fix(authz): 行拒绝改抛运行时的拒绝，调用方拿得到 errorCode 与 subject/action — the row gate raises the runtime's refusal so the c |
| 7403e0f0b635 | 2026-10-26 08:41 | A3 | tree == 78fa3ac9b72d (other ref) | test(ci): the resolved runtime must be the published bytes — 解析到的运行时必须是发布的那份字节 |
| 82a4e3fc79e2 | 2026-10-26 08:29 | A2 | tree == HEAD-ancestor 3dffafc2cb59 | merge(gates): pin the nine-page identity matrix — 钉住九页身份矩阵 |
| 5177b1176ded | 2026-10-26 08:29 | A2 | tree == HEAD-ancestor c762e628f35d | merge(m7): three copy defects that mislead the reader — 三处误导读者的文案 |
| ccd3527ac31d | 2026-10-26 08:29 | A2 | tree == HEAD-ancestor 80bb3a7f97fd | merge(m7): the six pre-flight checks in one command — 六项预检一条命令 |
| 8fc0cfa1fb66 | 2026-10-26 08:27 | A2 | tree == HEAD-ancestor b2cb6192dd31 | test(gates): pin the nine-page identity matrix in the seed SQL — 用种子 SQL 钉住九页身份矩阵 |
| 04b81ec64701 | 2026-10-26 08:06 | A2 | tree == HEAD-ancestor 80bb3a7f97fd | feat(m7): 一条命令跑完开跑前的六项预检 —— one command runs all six M7 pre-flights |
| ecdb33ad2e3d | 2026-10-26 07:53 | A2 | tree == HEAD-ancestor 9dab84a99681 | fix(ui): 三处会误导 M7 读者的文案 — three copy defects that mislead the M7 reader |
| ad4a6f6c1a43 | 2026-10-25 10:26 | B4 | unique blobs on other refs (3 path) | WIP on main: f8ea1aceee docs(host): the 2026-10-25 note points at the sentence it meant — 2026-10-25 那条指回它真正指的 |
| bc32de9bffda | 2026-10-25 10:24 | B4 | unique blobs on other refs (3 path) | WIP on main: 6c7c7bffc1 merge(docs): doc-drift 并入 main — land the host-doc drift fix on main |
| f56f5c63c16e | 2026-10-25 10:23 | B4 | unique blobs on other refs (3 path) | WIP on main: 5fce4347d3 merge(gate): 边界门禁并入「全构建唯一工具 bean」复核 — bring the whole-build boundary check onto main |
| 438336eeb648 | 2026-10-25 10:09 | A2 | tree == HEAD-ancestor 66536a1eeeff | Reapply "fix(trace): 工具执行线程带上投递任务的 trace — carry the submitting task's trace onto the tool thread" |
| 5c603f7089b7 | 2026-10-24 13:07 | B1 | patch-id == HEAD commit 5f415f1b523f | fix(trace): 自家 provider 与治理测试的 mock 撞车时按名字取 — qualify the host's own tracer provider |
| 7960ec07e1e4 | 2026-10-24 12:40 | A3 | tree == 3bb29a05094d (other ref) | fix(ai1): 首页三个统计接口在 PostgreSQL 上不再 500 —— stop the home stats from failing on PostgreSQL |
| 322d61bafd97 | 2026-10-24 12:40 | A3 | tree == 3bb29a05094d (other ref) | fix(ai1): 首页三个统计接口在 PostgreSQL 上不再 500 —— stop the home stats from failing on PostgreSQL |
| 836dadb80acd | 2026-10-24 10:40 | A2 | tree == HEAD-ancestor 78c6115567e2 | ci: 治理测试有了自己的 job — the governance test package gets its own job |
| d8eb26d523ce | 2026-10-24 10:33 | B3 | all candidate-side blobs in HEAD ancestry | WIP on main: bcd95df459 test(gates): 读侧收窄由页内容证明，不只数调用次数 — assert read narrowing by page content, not call coun |
| 28df77664a3d | 2026-10-23 23:02 | B1 | patch-id == HEAD commit d5150b010f80 | fix(codegen): 补登记 M7 走查读者 SQL 为手写 — declare the M7 walkthrough reader SQL hand-written |
| ea1bd78a3b9c | 2026-10-23 13:32 | A2 | tree == HEAD-ancestor 441e1be43722 | feat(trace): 为受治理执行记录宿主 trace id — pair each governed execution with the host trace id |
| 8352cff4553c | 2026-10-23 13:30 | A2 | tree == HEAD-ancestor 95aaffd7d770 | test(governance): 演示面与两个横切小类 — the showcase surface and two cross-cutting helpers |
| b6328d1fb2e4 | 2026-10-23 13:20 | A3 | tree == 3fde98feeed3 (other ref) | test(fms-gate): 场景 2 改断读侧收窄的页内容 — assert the read narrowing by page content |
| 556699844cdc | 2026-10-23 12:05 | B1 | patch-id == HEAD commit d5150b010f80 | fix(codegen): 补登记 M7 走查读者 SQL 为手写 — declare the M7 walkthrough reader SQL hand-written |
| 5e90318646fb | 2026-10-23 08:50 | A2 | tree == HEAD-ancestor a1cb825cc2be | test(governance): 模型侧的工具就是运行时的工具 — the model's tools are the runtime's tools |
| b01591fd8ca1 | 2026-10-23 08:48 | A2 | tree == HEAD-ancestor e66dcdaa2e88 | test(governance): 控制台目录与导航工具 — the console catalogue and its navigation tool |
| ab00b251c8ad | 2026-10-23 08:47 | A2 | tree == HEAD-ancestor cf02998d88a6 | test(governance): 请假工具面与 CRM 列表的身份入参 — the leave face and the CRM list's identity argument |
| 5b4cb930b4f3 | 2026-10-23 08:47 | A2 | tree == HEAD-ancestor acfc740b5006 | fix(ui): the host keeps its look without owning its colours — 视觉层不再霸占配色，宿主的换色开关重新可用 |
| d516e667d47c | 2026-10-23 08:46 | A2 | tree == HEAD-ancestor 28b7236469f5 | test(governance): 宿主自带 AI 路径上的 MCP 闸 — the MCP gate on the host's own AI path |
| d149e963579e | 2026-10-23 08:41 | A2 | tree == HEAD-ancestor d6b516fd7f9c | test(governance): 创建工具面的权限与 demo01 的两处异形 — the create face's permission and demo01's two exceptions |
| 55d85d90f54b | 2026-10-23 08:37 | A2 | tree == HEAD-ancestor a8ce9946390d | test(governance): OA 请假四条门与站内信三件事 — the four leave doors and the three message acts |
| 1736e47f96d4 | 2026-10-23 08:34 | A2 | tree == HEAD-ancestor f127476533e7 | test(governance): CRM 写侧的次序与 FMS 切面的两处不同 — the write order and the FMS aspect's two differences |
| b2b1e935a790 | 2026-10-23 08:31 | A2 | tree == HEAD-ancestor 5d143844d546 | test(governance): 跟进闭环、两条共用规则与 CRM 切面 — the follow-up loop, two shared rules, and the CRM aspect |
| 700bf3724dfb | 2026-10-23 08:20 | A2 | tree == HEAD-ancestor f44daee5449f | test(governance): 行范围与 FMS 工具面的出口 — the row range and the FMS tool face |
| 0d2096f1b5ba | 2026-10-22 23:46 | B1 | patch-id == HEAD commit 399ee928d72f | fix(deps): codegen 的协议 pin 跟到 0.1.10，与宿主运行时同档 — the codegen protocol pin follows the host runtime to 0.1.10 |
| b4268cec3354 | 2026-10-22 20:34 | A2 | tree == HEAD-ancestor 1f221815f10f | test(precision): pin fixture timestamps to microseconds — 夹具时间统一截到微秒 |
| 7fa43dc298e3 | 2026-10-22 20:34 | A2 | tree == HEAD-ancestor 1f221815f10f | test(precision): pin fixture timestamps to microseconds — 夹具时间统一截到微秒 |
| 6589079c75ea | 2026-10-22 20:34 | B1 | patch-id == HEAD commit 1f221815f10f | test(precision): pin fixture timestamps to microseconds — 夹具时间统一截到微秒 |
| 36d15e1d41a7 | 2026-10-22 20:26 | A2 | tree == HEAD-ancestor 3e4b563b6950 | fix(test): 取回报表模板升级脚本，修复该测试加载缺失文件 — restore the report template upgrade script the test loads |
| e5770b465b01 | 2026-10-22 18:23 | A2 | tree == HEAD-ancestor 22e61366f7ed | build(coverage): 接入 JaCoCo，量出行与分支覆盖率 — add JaCoCo for line and branch coverage |
| a1d9ddf479db | 2026-10-22 13:22 | B1 | patch-id == HEAD commit 399ee928d72f | fix(deps): codegen 的协议 pin 跟到 0.1.10，与宿主运行时同档 — the codegen protocol pin follows the host runtime to 0.1.10 |
| 7a40bcbeefb9 | 2026-10-22 12:04 | A2 | tree == HEAD-ancestor ab4c97a946ef | docs: bpm 的 skip 理由改为 2026-10-19 裁定，不再写「待裁」 — bpm's skip reason states the 2026-10-19 ruling |
| 22e80d7872ae | 2026-10-22 08:46 | A2 | tree == HEAD-ancestor 527cabb54e62 | merge: 并入 AW-3 乙 宿主覆盖卡 — merge the AW-3 host coverage card |
| d547559d3832 | 2026-10-22 08:20 | A2 | tree == HEAD-ancestor 215d87bec6bf | merge: 并入 A/B 两条测试修复 — merge the CRLF and fms template fixes |
| 2d9e25e2cf30 | 2026-10-22 07:46 | B1 | patch-id == HEAD commit 1f221815f10f | test(precision): pin fixture timestamps to microseconds — 夹具时间统一截到微秒 |
| 81d42443f3b3 | 2026-10-22 07:41 | A2 | tree == HEAD-ancestor 1d265af94e64 | feat(console): 审计链页顶部给出覆盖声明卡，宿主声明自己的部署事实 — the audit chain page carries the registry's own statement |
| 4d657b99fe07 | 2026-10-22 07:32 | A2 | tree == HEAD-ancestor 3e4b563b6950 | fix(test): 取回报表模板升级脚本，修复该测试加载缺失文件 — restore the report template upgrade script the test loads |
| db526ba200f6 | 2026-10-22 07:28 | A2 | tree == HEAD-ancestor 3e4b563b6950 | fix(fms): 取回报表模板升级脚本，修复测试加载缺失文件 — restore the report template upgrade script the test loads |
| 1b25b142c68a | 2026-10-22 07:28 | A2 | tree == HEAD-ancestor 083a81362273 | test(infra): tree-search 断言归一化行尾，消除 Windows 检出导致的假红 — normalize line endings in the tree-search assertion |
| 983a30866ad3 | 2026-10-22 00:01 | B1 | patch-id == HEAD commit 307afa6e05b0 | fix(console): the ledger answers from the real target, and the audit reader gets no write control — 台账按真实目标作答， |
| f38974589ed1 | 2026-10-21 23:57 | A2 | tree == HEAD-ancestor b785afb03303 | feat(seed): a non-admin walkthrough reader holding the CRM write codes — 走查读者补 CRM 写码，不动 common |
| 3a09e8966d81 | 2026-10-21 23:40 | B1 | patch-id == HEAD commit ed25aadab275 | fix(console): 轨迹步读出内容，不再只显示破折号 — trace steps say what happened |
| 5624698115ab | 2026-10-21 23:37 | B1 | patch-id == HEAD commit 6a2c4fdd479a | fix(host): /app/capabilities 只宣告本部署真跑的业务模块 — advertise only the modules this deployment runs |
| ed3c13a57500 | 2026-10-21 23:36 | B1 | patch-id == HEAD commit dd8afb74be02 | fix(seed): teach psql-helper psql variables and meta-commands — psql-helper 支持 psql 变量与元命令 |
| ab7ba3727d13 | 2026-10-21 23:34 | B1 | patch-id == HEAD commit 5e160814619c | fix(crm): align the AI write tools with REST's permission codes — AI 写工具对齐 REST 的权限码 |
| cee39f3f500b | 2026-10-21 23:32 | B1 | patch-id == HEAD commit 7e9c008ca22b | fix(console): 操作审计行的 userId 收回 number\|null — keep OperationAuditRow.userId typed as the contract says |
| f9641932b435 | 2026-10-21 23:09 | B1 | patch-id == HEAD commit b902f20e2aa1 | fix(ai1): assistant turns reach the decision trace — 助手回合进入决策轨迹 |
| c6d4d4a1abb8 | 2026-10-21 23:09 | B1 | patch-id == HEAD commit b902f20e2aa1 | fix(ai1): assistant turns reach the decision trace — 助手回合进入决策轨迹 |
| fb9f88af999a | 2026-10-21 21:05 | B1 | patch-id == HEAD commit d759ce414e36 | docs(scripts): the sentence the header says was deleted is finally gone — 头部说删掉的那句，真的删掉了 |
| 31545af016bb | 2026-10-21 21:00 | B1 | patch-id == HEAD commit d7cffc12ca97 | fix(yudao-demo01): close the three follow-ups the third module exposed — 收口第三模块暴露的三条通用缺口 |
| 875752312f4c | 2026-10-21 13:49 | A2 | tree == HEAD-ancestor 307afa6e05b0 | fix(console): the ledger answers from the real target, and the audit reader gets no write control — 台账按真实目标作答， |
| eb4f3a977fa4 | 2026-10-21 13:47 | B1 | patch-id == HEAD commit 307afa6e05b0 | fix(console): the ledger answers from the real target, and the audit reader gets no write control — 台账按真实目标作答， |
| 654ee9b0d44a | 2026-10-21 13:43 | A3 | tree == f4d85a0a51fb (other ref) | chore(deps): pin the embedded runtime to 0.1.11-SNAPSHOT — 嵌入运行时钉到 0.1.11-SNAPSHOT |
| b2a65c2b2b9b | 2026-10-21 13:41 | A2 | tree == HEAD-ancestor b785afb03303 | feat(seed): a non-admin walkthrough reader holding the CRM write codes — 走查读者补 CRM 写码，不动 common |
| 28effe5f643a | 2026-10-21 13:11 | B1 | patch-id == HEAD commit ed25aadab275 | fix(console): 轨迹步读出内容，不再只显示破折号 — trace steps say what happened |
| e7fa7f5b0cda | 2026-10-21 13:05 | B1 | patch-id == HEAD commit 6a2c4fdd479a | fix(host): /app/capabilities 只宣告本部署真跑的业务模块 — advertise only the modules this deployment runs |
| 82a0206d7d59 | 2026-10-21 13:03 | B1 | patch-id == HEAD commit dd8afb74be02 | fix(seed): teach psql-helper psql variables and meta-commands — psql-helper 支持 psql 变量与元命令 |
| 87ed718ad916 | 2026-10-21 13:02 | A2 | tree == HEAD-ancestor b902f20e2aa1 | fix(ai1): assistant turns reach the decision trace — 助手回合进入决策轨迹 |
| 5d38b524b3b3 | 2026-10-21 13:00 | B1 | patch-id == HEAD commit 5e160814619c | fix(crm): align the AI write tools with REST's permission codes — AI 写工具对齐 REST 的权限码 |
| d6a853263981 | 2026-10-21 12:56 | B1 | patch-id == HEAD commit 7e9c008ca22b | fix(console): 操作审计行的 userId 收回 number\|null — keep OperationAuditRow.userId typed as the contract says |
| 7b93de7322f4 | 2026-10-21 12:56 | A2 | tree == HEAD-ancestor 28e517e9aa59 | fix(governance-ui): complete the trace-step vocabulary — 补齐决策轨迹的步类型词表 |
| acd2b997117f | 2026-10-21 12:55 | B1 | patch-id == HEAD commit 31e03021b9bb | fix(console): 操作审计的 Who 列回落到 username — fall back to username in the operations audit Who column |
| 36e98b577959 | 2026-10-21 12:17 | B1 | patch-id == HEAD commit b902f20e2aa1 | fix(ai1): assistant turns reach the decision trace — 助手回合进入决策轨迹 |
| 3bf2937594e3 | 2026-10-21 12:07 | B1 | patch-id == HEAD commit e53a588ad5f4 | fix(console): restore the boundary page's "not held by it" block — 边界页重新画出「它扣不住的」独立区块 |
| 6dee62451bce | 2026-10-21 08:39 | B1 | patch-id == HEAD commit d759ce414e36 | docs(scripts): the sentence the header says was deleted is finally gone — 头部说删掉的那句，真的删掉了 |
| 3c84812acfbc | 2026-10-21 08:31 | B1 | patch-id == HEAD commit d7cffc12ca97 | fix(yudao-demo01): close the three follow-ups the third module exposed — 收口第三模块暴露的三条通用缺口 |
| 96a266b87a25 | 2026-10-21 08:23 | A2 | tree == HEAD-ancestor 81bd0e0c9f99 | fix(yudao-scripts): positional rows and an absolute pg fallback for the psql helper — psql 助手按列序号取值并加 pg 绝对回退 |
| fbfa55fef886 | 2026-10-20 23:04 | A2 | tree == HEAD-ancestor 3dbe9a28945c | feat(yudao-scripts): psql-shaped Node helper and PSQL_HELPER_SCRIPT fallback — 无 psql 客户端时的 Node pg 助手与门禁回退 |
| beea9eab93b9 | 2026-10-20 21:01 | B1 | patch-id == HEAD commit 7ce2dcdc13c6 | fix(ai): switch off the deprecated AI module's HTTP surface — 关停已弃用 AI 模块的 HTTP 应用面 |
| fb087db4a64f | 2026-10-20 20:50 | A2 | tree == HEAD-ancestor 3374c3be4de0 | feat(seed): the audit reader is granted the governance boundary page — 审计读者获授治理边界页 |
| 7c1ffed283f2 | 2026-10-20 13:50 | A2 | tree == HEAD-ancestor 41c227209fe3 | feat(console): the adversarial page states what it cannot reach — 对抗证明页写明它到不了的路径 |
| 00312d26e5dc | 2026-10-20 13:22 | A2 | tree == HEAD-ancestor b49150c08f22 | feat(console): every AI path carries its governance posture — 每条 AI 路径都带上治理姿态 |
| 0e4c1760ec77 | 2026-10-20 12:54 | A2 | tree == HEAD-ancestor eb2493abb652 | feat(scripts): 门禁加 --whole-build 复核「全构建唯一工具 bean 是上游示例」 — gate re-checks the boundary fact across the whole bu |
| 7b3214cc2f4c | 2026-10-20 12:52 | A2 | tree == HEAD-ancestor 3dbe9a28945c | feat(yudao-scripts): psql-shaped Node helper and PSQL_HELPER_SCRIPT fallback — 无 psql 客户端时的 Node pg 助手与门禁回退 |
| a2535d94d8a0 | 2026-10-20 12:08 | A2 | tree == HEAD-ancestor 3dbe9a28945c | feat(yudao-scripts): psql-shaped Node helper and PSQL_HELPER_SCRIPT fallback — 无 psql 客户端时的 Node pg 助手与门禁回退 |
| 29faec41f8cc | 2026-10-20 08:32 | B1 | patch-id == HEAD commit 7ce2dcdc13c6 | fix(ai): switch off the deprecated AI module's HTTP surface — 关停已弃用 AI 模块的 HTTP 应用面 |
| e702f7fe2525 | 2026-10-20 08:13 | A2 | tree == HEAD-ancestor 3374c3be4de0 | feat(seed): the audit reader is granted the governance boundary page — 审计读者获授治理边界页 |
| 48863cb0a6bd | 2026-10-19 20:24 | B1 | patch-id == HEAD commit 9a42e36aa8a6 | fix(ai): the audit reader cannot reach the host's AI execution shapes — 审计读者到不了宿主 AI 的执行形状 |
| 0cdf34a8727d | 2026-10-19 20:16 | A2 | tree == HEAD-ancestor 360c8a5609c5 | fix(gates): psql helper runs without Docker — 没有 Docker 也能跑 psql 助手 |
| 0637d5c5a746 | 2026-10-19 12:15 | A2 | tree == HEAD-ancestor 3d8b2f79ee71 | fix(ai): the audit reader cannot reach the runtime's execution entries — 审计读者到不了运行时的执行入口 |
| 26d16b5424aa | 2026-10-19 08:33 | A2 | tree == HEAD-ancestor a0dae307dc55 | fix(toolchain): JDK 25 arrives on a clean machine — JDK 25 在一台干净机器上拉得齐 |
| cfa798fdd5c0 | 2026-10-19 07:29 | A2 | tree == HEAD-ancestor 839044a3b876 | feat(host): a read-only audit reader for the governance faces — 宿主分出只读审计读者 |
| 75a6f6175c69 | 2026-10-18 08:13 | A2 | tree == HEAD-ancestor 4fd06c6d42bf | fix(deploy): the seed manifest classifies every SQL file — 种子清单给每份 SQL 归类 |
| 2da1291a1bf9 | 2026-10-17 13:40 | A2 | tree == HEAD-ancestor 55f195a506dd | feat(ci): the conformance suite and the four governance rates run in CI — 符合性套件与四个治理率进 CI |
| e98241da3b7b | 2026-10-17 07:59 | A2 | tree == HEAD-ancestor b5542e6295c2 | fix(governance): a refused governed write no longer leaves a claim with no effect — 被拒的受治理写不再留下一笔没有效应的认领 |
| e88395e3d266 | 2026-10-17 07:50 | B1 | patch-id == HEAD commit cf224a46eedb | fix(deploy): the seed list carries every page it serves — 种子清单补齐它服务的每一页 |
| 8c7956f36b0d | 2026-10-16 18:32 | A2 | tree == HEAD-ancestor 9317c4cf875d | fix(governance): the tool-face catalogue is a list, not beans — the bean names collided with their own compone |
| c4d95c9d434b | 2026-10-16 18:25 | A2 | tree == HEAD-ancestor 2e227d0f9b9d | feat(codegen): the write's confirmation is derived from its risk level — 写的确认由风险级派生 |
| 07bb5304be4b | 2026-10-16 18:19 | A2 | tree == HEAD-ancestor 7f0db6573edf | feat(gate): the SKILL tool path is counted, and said to be ungoverned — SKILL 工具路被数到了，也被说明它不受治理 |
| 5dede696cc0c | 2026-10-16 14:31 | A2 | tree == HEAD-ancestor 1acce757ddac | docs(gate): why the scope ends where it does — 射程为何到此，写进它自己的射程声明 |
| 9c7705e30e35 | 2026-10-16 14:29 | A2 | tree == HEAD-ancestor 347630075b96 | chore(boundary): two more hand-written menu files the check did not know about — 边界检查不认识的两份手写菜单文件 |
| 81ff04d78512 | 2026-10-16 13:18 | A2 | tree == HEAD-ancestor 9e7ed35a0dd1 | refactor(codegen): split the single-file SpecCodegen into responsibility-scoped classes — 生成器单文件按职责拆成几块 |
| 14e35aeea770 | 2026-10-16 13:08 | A2 | tree == HEAD-ancestor 4e22bd354077 | feat(governance): the registry counts every kind of AI path, not only modules — 登记处数的不再只是模块，而是每一种 AI 路径 |
| f48131229977 | 2026-10-16 13:03 | A2 | tree == HEAD-ancestor 98d2483a4f28 | fix(gates): the same refused-call claim is collected by the other three gates — 同一条「被拒的认领」，另外三道门禁也收回来了 |
| 992dc0d373e8 | 2026-10-16 13:01 | A2 | tree == HEAD-ancestor 618b1987bb33 | fix(gate): the refused call's claim is collected too — 被拒的那一笔，它的认领也收回来 |
| 58fd651b511a | 2026-10-16 12:56 | A2 | tree == HEAD-ancestor 1b2fad7c8cf4 | feat(host): a declared write over the MCP path is refused, because nothing here could confirm it — MCP 路上明确声明是 |
| a33fc94ce5e1 | 2026-10-16 12:50 | A2 | tree == HEAD-ancestor 86e423a69f66 | feat(fms): the fifth module under governance, and the first that is not CRM — 第五个模块进治理，且是第一个非 CRM 的 |
| 43854f1357c4 | 2026-10-16 12:45 | A2 | tree == HEAD-ancestor cdae38ea3850 | docs(gate): MCP 门禁头部补上「本次唯一标记收束」那句 —— YD-23 判据②收成 4/4 |
| 6306a1a741aa | 2026-10-16 12:01 | A2 | tree == HEAD-ancestor 23e32af96734 | feat(console): the governance boundary gets a page, and the gate is what feeds it — 治理边界有了一页，喂它的是那道门禁 |
| 19c957f59ad2 | 2026-10-16 08:37 | A2 | tree == HEAD-ancestor dc384b3cb394 | docs(onboarding): the flagship loop is pointed at as the example to copy — 旗舰闭环被指为可照抄的范例 |
| 8fe41461b4c2 | 2026-10-16 08:37 | A2 | tree == HEAD-ancestor 45a89795d140 | feat(crm): the flagship loop — who is worth following up, and recording it — 旗舰闭环：谁值得跟进，以及把它记下来 |
| d128c43604cc | 2026-10-16 08:34 | A2 | tree == HEAD-ancestor d491633c6d27 | feat(gate): the boundary this check reads becomes data, for the console that has to show it — 门禁读的那条边界变成数据，供不得 |
| 388beb9641a0 | 2026-10-16 08:28 | A2 | tree == HEAD-ancestor 6e8b6528e8c8 | fix(host-ui): a leftover .git no longer reads as a checkout — 残留的 .git 不再被读成一个检出 |
| cde7c247def6 | 2026-10-15 18:44 | A2 | tree == HEAD-ancestor a716e5d7ae5e | feat(ai1): the MCP face's rows can say which turn they came from — MCP 那条路的审计行说得清自己属于哪一轮 |
| 7a5fb807a8dd | 2026-10-15 18:26 | A2 | tree == HEAD-ancestor e50a2b2d3ace | fix(conformance): the two columns that quoted the database now drive their gates — 那两栏「引用数据库」的改成「驱动门禁」 |
| 8b65023ff6f8 | 2026-10-15 15:03 | A2 | tree == HEAD-ancestor 1f1ff946ca21 | fix(ui): the collapsed sidebar's hovered label is readable again — 收起态侧边栏里悬停的标签又能看清了 |
| 005014c77d27 | 2026-10-15 14:55 | A2 | tree == HEAD-ancestor c2f3383b19fb | feat(ui): every page of the assistant console explains itself — 助手管理台每一页都带上说明 |
| 728c11c480d4 | 2026-10-15 14:39 | A2 | tree == HEAD-ancestor 0aa847201cde | feat(ui): the assistant console gets its menu rows, and the two stale config pages are switched off — 助手管理台挂出来 |
| 9b8ff6582f39 | 2026-10-15 14:09 | A2 | tree == HEAD-ancestor e6b33fca6db9 | fix(host-ui): 时间一律按本地时区显示 —— 同一个面板不再读出两个钟面 |
| 07f8e84c3baa | 2026-10-15 14:05 | A2 | tree == HEAD-ancestor 20a714c8d159 | fix(host-ui): 行动中心那张子表里「何时」是空的 —— 宿主回的 `createTime` 是毫秒数，而那一格当它是字符串 |
| 75ba7229ba82 | 2026-10-15 14:02 | A2 | tree == HEAD-ancestor 818b5fac6eb8 | fix(gates): what a gate deletes is what it invented — 门禁收掉的是它发明出来的东西 |
| 20c25868a3bd | 2026-10-15 13:57 | A2 | tree == HEAD-ancestor 553b2717fb42 | feat(crm): the update tool hands back the row as it was — 更新工具交回那一行原先的样子 |
| b589cdc1a02d | 2026-10-15 13:53 | A2 | tree == HEAD-ancestor b90c420a6bd6 | fix(gates): the three that leave rows behind through the chat path, too — 另外三道走对话造行的门禁，也自己收回去了 |
| 61984befd057 | 2026-10-15 13:51 | A2 | tree == HEAD-ancestor cb637d86bc79 | docs(run-server): 那句「给了 key，规则版就让位给模型版」在本宿主上不成立 —— 改准 |
| 9ac3dbaf7da4 | 2026-10-15 13:49 | A2 | tree == HEAD-ancestor 5e768a9a354d | feat(host): 路由之后由谁答 —— 模型接在规则后面，/ai/chat 也能走模型了 |
| 8e11646a6dff | 2026-10-15 13:43 | A2 | tree == HEAD-ancestor c54792171ac0 | fix(gates): the gates that leave rows behind now put them back — 留下残行的那几道门禁，现在自己收回去 |
| 5fa476f97eeb | 2026-10-15 13:37 | A2 | tree == HEAD-ancestor 6cebf2cf7a8e | feat(assistant): the model's bold reads as bold — 模型写的粗体标记现在读作粗体 |
| 0fb0eb22c938 | 2026-10-15 13:32 | A2 | tree == HEAD-ancestor e08a48090dca | test(gate): 门禁多记一条 —— 宿主操作日志里的「谁」不能是空的 |
| ee9e43bcd5f6 | 2026-10-15 13:31 | A2 | tree == HEAD-ancestor ef194c6d055e | feat(data): sample business data, and the declaration the boundary check needs — 样例业务数据，以及边界检查要的那条声明 |
| caa53329f239 | 2026-10-15 13:31 | A2 | tree == HEAD-ancestor 8687595f0112 | feat(assistant): the drawer becomes a conversation — 助手抽屉改成一块对话 |
| 5229100cfef0 | 2026-10-15 13:28 | A2 | tree == HEAD-ancestor 89e2a7202117 | fix(host-ui): 操作日志说得出「谁」—— AI 写的那些行挂上调用方，策略中心每条策略配中文说明 |
| 7756769dd210 | 2026-10-15 08:47 | A2 | tree == HEAD-ancestor be5eaedb36ad | chore(boundary): the four hand-written files the check did not know about — 边界检查不认识的四个手写文件 |
| f1272b6868ef | 2026-10-15 08:25 | A2 | tree == HEAD-ancestor a6ebb8256987 | fix(host-ui): the checkout wipe actually deletes, and says so when it cannot — 检出清理真的会删了，删不掉时也会说出来 |
| 898183c439ab | 2026-10-14 21:24 | A2 | tree == HEAD-ancestor 4bdd6bd00010 | fix(ui): the assistant entry and the sidebar's AI group move to ri:robot-2-line — AI 助手与侧边栏 AI 分组改用 ri:robot-2 |
| f33eabc688dd | 2026-10-14 18:43 | A2 | tree == HEAD-ancestor b1f0644cea73 | feat(server): the host stops resolving ai1's model through the built-in AI module — 宿主不再经自带 AI 模块解析 ai1 的模型 |
| 1edce3ceb999 | 2026-10-14 18:43 | A2 | tree == HEAD-ancestor 0a0e1f6728a6 | fix(ai1): the concurrency test follows the store to pgvector — 并发测试跟着换成 pgvector 的 store |
| 5eb223f6dc72 | 2026-10-14 18:38 | A2 | tree == HEAD-ancestor 91ea382d99b7 | feat(ai1): the knowledge base's vector store moves from Milvus to pgvector — 知识库向量库从 Milvus 换 pgvector |
| f1d13f2c6dd1 | 2026-10-14 18:30 | A2 | tree == HEAD-ancestor 9be35d4dc8d4 | feat(ui): switch the built-in AI's application surface off — 关停芋道自带 AI 的应用面 |
| 81bd2484feaa | 2026-10-14 13:56 | A2 | tree == HEAD-ancestor 0002010e68a8 | docs(conventions): the rule moves to the user-level file, so this repository carries no file of its own — 约定搬到 |
| 6e049a298fe0 | 2026-10-14 13:54 | A2 | tree == HEAD-ancestor 8754507b368b | docs(conventions): this repository puts the Chinese block first, and now it says so — 本仓把中文块放前，并把它写下来 |
| 0532df395499 | 2026-10-14 13:41 | A2 | tree == HEAD-ancestor 0002010e68a8 | feat(monitor): the database-monitor rename lands in both halves, and the patch stops claiming a Druid pool — 数 |
| 6796efd1c28b | 2026-10-14 13:09 | A2 | tree == HEAD-ancestor 54bbdaef9e84 | fix(host): the "mark everything read" tool says when it was asked, so it runs more than once — 「全部标记已读」说得出自己是何 |
| 6d1cb2063152 | 2026-10-14 12:06 | A2 | tree == HEAD-ancestor d5295b5d1db1 | fix(gates): a gate retries the host's transient 500 once, and says so — 门禁对宿主那个瞬时 500 重试一次，并说出来 |
| dacccd1900cc | 2026-10-14 09:15 | A2 | tree == HEAD-ancestor 8f0632b67123 | feat(ai1): the agent's model comes from the host's model page, and its tools from the governed face — 助手的模型改由宿 |
| ec59ea16f241 | 2026-10-14 08:15 | A2 | tree == HEAD-ancestor deadb88a95a3 | fix(host-ui): the icon-set check compares content, so Windows stops calling a current set stale — 图标集校验比内容：Win |
| dd8052848b20 | 2026-10-13 21:55 | B5 | unique blobs only as unreferenced objects (4 path) | WIP on main: df9d721b5e fix(build): one writer at a time, so a race stops reading as a stale patch — 一次一个写者，让竞 |
| eccd4af586aa | 2026-10-13 21:35 | B1 | patch-id == HEAD commit 206b17ebf20f | fix(host-ui): the checkout is cleared before it is cloned, and git's own reason is what gets reported — 克隆前先清目 |
| e5b0e07a684c | 2026-10-13 21:35 | A2 | tree == HEAD-ancestor 206b17ebf20f | fix(host-ui): the checkout is cleared before it is cloned, and git's own reason is what gets reported — 克隆前先清目 |
| 0727b059f1b3 | 2026-10-13 18:51 | A2 | tree == HEAD-ancestor bd43f1e1edf1 | feat(host): the policy centre, the console's one writing page — 策略中心：控制台里唯一会写的一页 |
| faacc44da417 | 2026-10-13 18:36 | A2 | tree == HEAD-ancestor 6315f0daba4f | feat(readme): the README opens with the generated KeelBase family map — README 开头接入生成的 KeelBase 家族图 |
| ce3a900ab288 | 2026-10-13 18:13 | A2 | tree == HEAD-ancestor 46c74f7d808f | feat(host): the operations audit page, and the menu rows the boundary did not know about — 操作审计页，以及边界不认识的那几条菜单 |
| 9888b73943c8 | 2026-10-13 18:12 | A2 | tree == HEAD-ancestor 9c2ebf0d80d4 | fix(deps): the host pins the runtime's development coordinate, not the release it outgrew — 宿主改钉运行时的开发坐标，不再钉它已 |
| 5b438089877e | 2026-10-13 13:32 | A2 | tree == HEAD-ancestor e4a46f06caaf | feat(host): the governance console reads as an audit narrative — 治理控制台按审计叙事改：谁 / 何时 / 做了什么 / 结果 |
| 4f52d99eb73a | 2026-10-13 13:04 | A2 | tree == HEAD-ancestor 04bd7a3643e1 | feat(host): the conversation trace page, and a guard against a lie the proxy can tell — 决策轨迹页，以及一道防代理说谎的守卫 |
| 08fd95828f91 | 2026-10-13 12:06 | A2 | tree == HEAD-ancestor 4ebf5cd646af | feat(host): the tool inventory page, on the face the platform line just served — 工具清单页，建在平台线刚落的那条面上 |
| 69a195fd6ae2 | 2026-10-13 08:38 | A2 | tree == HEAD-ancestor e12635d6c5a0 | docs(host): the names are a convenience, not a vocabulary, and there was nothing to align to — 这些名字是方便、不是词汇；而对 |
| e8a13427de8e | 2026-10-13 08:34 | A2 | tree == HEAD-ancestor d5f7bde85266 | feat(host): the showcase is this deployment's own, and it says what it cannot show — 这个展示是本部署自己的，并且说出了它展示不了什么 |
| 3c89f072bf19 | 2026-10-13 08:32 | A2 | tree == HEAD-ancestor 7dc5384332ef | test(yudao): the navigation gate returns to the admin stream, and the route it was avoiding is fixed — 导航门禁回到管 |
| 8a6e10a579be | 2026-10-13 08:24 | A2 | tree == HEAD-ancestor 41e9456d80e9 | fix(yudao): an admin JSON body is readable twice again, off-prod — 非生产下，管理端的 JSON 请求体又能被读两次了 |
| 652bad07aa2e | 2026-10-12 18:41 | A2 | tree == HEAD-ancestor 15149f99a4a5 | feat(host): the first slice — three governance pages, written in the host's own idiom — 第一档：三页治理页面，按宿主自己的写法写 |
| a56b5ca2dd87 | 2026-10-12 13:48 | A2 | tree == HEAD-ancestor bd9d7d055a0d | test(host): the two advices no gate had run are now run, and both are observable — 两条没有门禁跑过的通知现在跑了，而且都可观测 |
| 848c02f67464 | 2026-10-12 13:34 | A2 | tree == HEAD-ancestor 13c85cdaa726 | feat(host): the third module costs the same as the second — 第三个模块的价钱与第二个一样 |
| a58eaa4f9c3d | 2026-10-12 13:24 | A2 | tree == HEAD-ancestor aecd27ba2d6c | feat(host): what is governed becomes a set you can count — 被治理的东西变成一个数得出来的集合 |
| 7ff6e44a9962 | 2026-10-12 13:22 | A2 | tree == HEAD-ancestor b707ca7ddbc5 | feat(ui): the presets become twenty SVGs — 预置头像改成二十个 SVG |
| acd1f2969387 | 2026-10-12 12:22 | A2 | tree == HEAD-ancestor 9e42afb77c99 | feat(host): a second module upstream wrote is brought under the same advices — 第二个上游写的模块被同一批通知管住 |
| 576d9828be44 | 2026-10-12 12:09 | A2 | tree == HEAD-ancestor d796e65eaf22 | feat(ui): the picker offers twenty avatars, taken from an export — 候选头像增到二十个，取自一份导出 |
| 75aabb7211f1 | 2026-10-12 12:07 | A2 | tree == HEAD-ancestor c621e9565b7f | feat(conformance): two hosts' records are read against one shared list — 两份宿主的记录对着同一张共享清单读 |
| a7b851904108 | 2026-10-12 12:07 | A2 | tree == HEAD-ancestor bfc04940c866 | ci(host): the governance gates stop depending on anyone running them — 治理门禁不再依赖「谁记得跑」 |
| cb3b40efc67a | 2026-10-12 08:39 | A2 | tree == HEAD-ancestor 5c55033850e4 | docs(host): the boundary's third row now also covers a tree that would not otherwise work — 边界第三行现在也覆盖「否则跑不起来」 |
| cfd0b49c96c8 | 2026-10-12 08:37 | A2 | tree == HEAD-ancestor f56ad457b3b4 | docs(host): the upstream register gains a fourth entry, and the patrol takes a new reading — 上游登记表多了一条，巡检取了新读数 |
| 08bfe4fbb7c0 | 2026-10-12 08:31 | A2 | tree == HEAD-ancestor 71711d712853 | test(host): a governed write lands in the caller's tenant, and the record carries a column for it — 受治理的写落在调用方 |
| e8e0132c24fc | 2026-10-12 07:49 | A2 | tree == HEAD-ancestor 0c173cf54948 | feat(host): the host registers a compensator per result type — 宿主按结果类型注册补偿器 |
| 7a22fa776335 | 2026-10-11 17:01 | A2 | tree == HEAD-ancestor 084156e964df | fix(swagger): the api-docs endpoint now returns JSON instead of throwing ClassCastException — api-docs 端点现在返回  |
| 437408f7c696 | 2026-10-10 23:53 | B1 | patch-id == HEAD commit 82904cb715a1 | feat(host): the adapter uses the shapes the platform now owns, instead of its own two copies — 适配器改用平台现在拥有的形状， |
| 19ad6f527168 | 2026-10-10 23:53 | A2 | tree == HEAD-ancestor 82904cb715a1 | feat(host): the adapter uses the shapes the platform now owns, instead of its own two copies — 适配器改用平台现在拥有的形状， |
| 32652dd3688f | 2026-10-10 18:56 | A2 | tree == HEAD-ancestor fbed43a7d7a3 | fix(route): the runtime's /ai paths no longer shadow the AI module's own pages — 运行时的 /ai 路径不再挡住 AI 模块自己的页面 |
| 101331cde024 | 2026-10-10 18:48 | A2 | tree == HEAD-ancestor cad03f78e2a5 | feat(modules): seven more modules are on, with their tables — 再启用七个模块，并补上它们的表 |
| 415331e1d8f1 | 2026-10-10 18:31 | A2 | tree == HEAD-ancestor e99c3a95012e | fix(ui): the home page stops pretending to know the weather — 首页不再假装知道天气 |
| 87e67589aa37 | 2026-10-10 18:30 | A2 | tree == HEAD-ancestor dcc6809431ac | feat(ui): the third menu level steps in a little — 三级菜单略微内缩 |
| cc4518700002 | 2026-10-10 18:28 | A2 | tree == HEAD-ancestor 197e6cfd45b2 | fix(ui): the vendor's documentation link leaves the user menu — UI 补丁：厂商文档站的入口离开用户菜单 |
| 5f28f9b6b645 | 2026-10-10 14:05 | A2 | tree == HEAD-ancestor 3d734662448a | fix(ui): the local preview proxies the API, so the artefact's same-origin calls reach the backend — 本地预览代理接口，产 |
| daf4e6435656 | 2026-10-10 13:59 | A2 | tree == HEAD-ancestor dd22eaf0c471 | fix(gates): the scenario gates read the outcome where it now lives — 门禁改从结果现在所在的面读 |
| de30325f21f0 | 2026-10-10 13:49 | A2 | tree == HEAD-ancestor 7c79c4369a48 | feat(ui): every level of the sidebar sits in the first level's columns — 侧边栏每一层都落在一级那两列上 |
| 653ed4fdf540 | 2026-10-10 13:38 | A2 | tree == HEAD-ancestor dcb3c3340e29 | feat(ui): the sidebar fits three levels, and says depth with a marker instead of an icon — 侧边栏放得下三层；层级用标记说，不用图 |
| 122108766d8d | 2026-10-10 13:37 | A2 | tree == HEAD-ancestor 3e02e7bcdb74 | fix(demo): the CRM module's pages load — its other 18 tables exist and its flags are booleans — CRM 各页可打开：补齐其余 |
| c3f99443aa83 | 2026-10-10 13:36 | A2 | tree == HEAD-ancestor 3431ea43a0f3 | feat(ui): the top bar leads to the assistant, and IM leaves the menu — 顶栏通向助手；IM 退出菜单 |
| d713f56a7d0f | 2026-10-10 13:33 | B1 | patch-id == HEAD commit 82904cb715a1 | feat(host): the adapter uses the shapes the platform now owns, instead of its own two copies — 适配器改用平台现在拥有的形状， |
| 487af5fe5185 | 2026-10-10 13:27 | A2 | tree == HEAD-ancestor ab113f0ed7ed | feat(ui): the arrow that says "this has children" sits beside the label — 表示「有下级」的箭头挪到标签旁边 |
| df61c5554728 | 2026-10-10 13:26 | A2 | tree == HEAD-ancestor d922d59cb80c | fix(demo): the demo's own data stops pointing at the vendor's file server — 演示自己的数据不再指向厂商的文件服务器 |
| 04e8391bd743 | 2026-10-10 13:21 | A2 | tree == HEAD-ancestor 0660e2621677 | fix(ui): the built page talks to the host that served it, not to the builder — 构建产物对着服务它的主机说话，而不是构建它的机器 |
| 1af7d1a8aa08 | 2026-10-10 13:17 | A2 | tree == HEAD-ancestor ec3adaf9aa6e | ci(host): the path check also runs on every push, so it stops depending on anyone running it — 路径检查也接到 CI，不再依赖 |
| ed868e26b1b8 | 2026-10-10 13:13 | A2 | tree == HEAD-ancestor 2c9ff8396d26 | docs(host): the path check runs on every commit now, and how to get past it — 引用路径检查已接进每次提交 |
| 7fa39587d171 | 2026-10-10 13:05 | A2 | tree == HEAD-ancestor 098a7f7819ed | feat(scripts): a check that the paths this repository cites actually resolve — 引用的路径必须解析得开的检查 |
| cec40a889817 | 2026-10-10 13:04 | A2 | tree == HEAD-ancestor 85a8b817069f | feat(deploy): the model loop is on, and the runtime's surface is reachable — 模型回路开启，运行时的面可直达 |
| 3f6187dcc426 | 2026-10-10 13:00 | A2 | tree == HEAD-ancestor e560965f1a4c | fix(codegen): the generated aspect cites a guide this repository does not hold — 生成物引的那份指南不在本仓 |
| 017103a801b9 | 2026-10-10 12:59 | A2 | tree == HEAD-ancestor d96f03cf5f98 | fix(codegen): the boundary list catches up with two hand-written SQL files — 边界清单补上两个手写 SQL |
| 22c8e43bd5a6 | 2026-10-10 12:59 | A2 | tree == HEAD-ancestor f3824a3d0e0b | docs(host): a module's onboarding checklist, and which half of the seam never repeats — 模块接入清单：接缝的哪一半不必重复 |
| 91ed1821b0aa | 2026-10-10 12:55 | A2 | tree == HEAD-ancestor 89f3d83f27e4 | feat(deploy): the demo2 instance is deployable from the repository — demo2 实例可从仓库部署 |
| 2344e6c13ccb | 2026-10-10 08:47 | A2 | tree == HEAD-ancestor 0973b2de49d8 | feat(host): KeelBase's own path gets a real model, and the write it reaches is held — KeelBase 自己那条路径接上了真模型，而它 |
| 33faf36af0b5 | 2026-10-10 08:34 | A2 | tree == HEAD-ancestor f17cc6afc76e | fix(ui): the open item's label was painted under the band — 激活项的文字被色带压住了 |
| 30c57e850da0 | 2026-10-10 08:34 | A2 | tree == HEAD-ancestor 247b1c5cf5f6 | fix(host): the gates hold when run side by side, and the shared state they took from the machine is gone — 门禁并 |
| 289a8a7f32f5 | 2026-10-10 08:24 | A2 | tree == HEAD-ancestor 3f3751b66c9a | fix(host): the operation log keeps its row when nobody is logged in — 没有登录用户时，操作日志的那一行留得住 |
| 31326aec3c65 | 2026-10-10 07:42 | A2 | tree == HEAD-ancestor 58753cddf3e3 | feat(host): the application gets a conformance record, and the four rates come over with it — 应用有了符合性记录，四率随之接过 |
| 8a72eca01bd5 | 2026-10-10 07:34 | A2 | tree == HEAD-ancestor 458f545e849f | feat(host): the interface's access log is turned on, and it is a parameter that turns it on — 接口访问日志打开了，而打开它的是 |
| 9537e3ba632e | 2026-10-09 18:52 | A2 | tree == HEAD-ancestor 3bae49007136 | feat(ui): the host becomes the product, and the layer stops being read-only — 宿主变成产品；这一层不再是只读的 |
| 2e86c17736f8 | 2026-10-09 18:43 | A2 | tree == HEAD-ancestor f9d22285d87e | fix(ai1): the caller travels with the task, so the governed path can run — 调用方随任务一起走，被治理的那条路才跑得起来 |
| a02307682c53 | 2026-10-09 18:27 | A2 | tree == HEAD-ancestor f54d3650d61d | test(ai1): a probe MCP server, so the governed path can be called for real — 一个探针 MCP 服务，好让被治理的那条路真被调用 |
| f9c658926d45 | 2026-10-09 13:58 | A2 | tree == HEAD-ancestor 847383a7e8ad | fix(ui): the line between the sidebar and the content is gone — 侧边栏与正文之间那条线去掉了 |
| 7f6a6996a359 | 2026-10-09 13:52 | A2 | tree == HEAD-ancestor 1baf81ba5b4f | feat(ui): the login page loses the vendor's link block, and the sidebar finds the product's rhythm — 登录页去掉厂商链接 |
| 88486962661e | 2026-10-09 13:51 | A2 | tree == HEAD-ancestor d183c598ab44 | feat(ai1): the module gets a schema, and stops answering 500 — ai1 补上 schema，端点不再答 500 |
| ac4af2c63555 | 2026-10-09 13:47 | A2 | tree == HEAD-ancestor 5907b3cfb484 | feat(ai1): the host's own tool path gets identity, audit and refusal — 宿主自己的工具路径，先有身份、审计与拒绝 |
| 058720f61858 | 2026-10-09 13:46 | A2 | tree == HEAD-ancestor c090484f58bf | feat(ui): the doc-alert banner is off, through the build flag and not through CSS — 文档提示条关掉了，改的是构建开关而不是 CSS |
| 96c2adc9b2b8 | 2026-10-09 13:40 | A2 | tree == HEAD-ancestor fd3ea4eaf56c | fix(ui): the menu is ours too, and a relative href was losing the whole layer — 菜单也取我方了；顺带修掉一处让整层消失的相对路径 |
| 1ad35446b442 | 2026-10-09 13:38 | A2 | tree == HEAD-ancestor 15880acd14c3 | feat(codegen): the boundary is a check now, not a claim — 边界现在是道检查，不是一句话 |
| cc768013ae39 | 2026-10-09 13:34 | A2 | tree == HEAD-ancestor 9d8bbf7286c8 | feat(ui): the host renders with our visual layer, injected into the artefact — 宿主用我们的视觉层渲染，注入在产物里 |
| edba19cb1292 | 2026-10-09 13:32 | A2 | tree == HEAD-ancestor d44403bbc78d | refactor(codegen): the generator is Java, because what it emits is Java — 生成器改成 Java，因为它产出的就是 Java |
| b84075f736d8 | 2026-10-09 13:21 | A2 | tree == HEAD-ancestor 48e6f36702ce | feat(crm): KeelBase governs an existing upstream module, and a gate holds it — 治理上游既有模块，并有门禁把它按住 |
| 5da422b05e12 | 2026-10-09 09:08 | A2 | tree == HEAD-ancestor 416e53790577 | fix(data): the pool swapped, and the gate that was red is green — 池换了，红着的门禁转绿 |
| e0079f578315 | 2026-10-09 08:46 | A2 | tree == HEAD-ancestor 3352bdd71834 | feat(gen): the API half drives the host's generator, and the gate it was meant to feed is red on a stack defec |
| 572c552565e4 | 2026-10-09 08:36 | A2 | tree == HEAD-ancestor dd46664ef172 | feat(gen): the spec-to-module adapter, verified by reproducing what was made by hand — Spec 到模块的适配器，用「能否复现手工产物 |
| 5407e78ec283 | 2026-10-08 13:57 | A2 | tree == HEAD-ancestor 868f3a3770ec | docs(readme): the front page follows the project's shape, and upstream's body is not reproduced — 首页改成项目一贯的形状， |
| aab451235397 | 2026-10-08 13:49 | A2 | tree == HEAD-ancestor 19ce536988a7 | feat(datastore): the line runs on PostgreSQL, and the first run found what upstream never carried — 本线跑在 Postg |
| 7f1e42edba89 | 2026-10-08 13:42 | A2 | tree == HEAD-ancestor 1cf1dc7a089d | feat(datastore): the line's own PostgreSQL-with-pgvector stack, prepared but not yet run — 本线自己的 PG+pgvector 栈 |
| 99502eb35659 | 2026-10-08 13:40 | A2 | tree == HEAD-ancestor 3ee7467ca7a7 | chore(dev): the helper is executable, not merely runnable through bash — 该脚本是可执行的，不只是靠 bash 跑 |
| 5eb65d756d9b | 2026-10-08 13:40 | A2 | tree == HEAD-ancestor 01bd0460cc84 | chore(dev): the second JDK becomes reproducible instead of a manual download — 第二个 JDK 从手工下载变成可复现 |
| 7fca585542d8 | 2026-10-08 13:31 | A2 | tree == HEAD-ancestor 903c2b723b1f | docs(host): the three questions this repository declined to answer have since been answered — 本仓声明「不答」的三问，事后已被 |
| 883e2f045713 | 2026-10-08 13:29 | A2 | tree == HEAD-ancestor 68100c44beda | docs: the line says what it is, and what it is not — 这条线说清自己是什么，也说清不是什么 |
| 2bf0318d1640 | 2026-10-08 13:25 | A2 | tree == HEAD-ancestor 82a27e655f4c | chore: the KeelBase runtime's second host line starts here, and its derivation is written down — KeelBase 运行时的 |

---

# Appendix B — B4 / B5 per-path evidence / B4、B5 逐路径依据

Unreferenced versions are recoverable from the object database; every path below exists in HEAD
(except the one noted), with a newer version.

未引用的版本都可从对象数据库恢复；下列路径除特别注明外均存在于 HEAD，且 HEAD 版本更新。

### e18beac62a5b  2026-11-23

chore(comments): put English before Chinese across the window since 2026-11-20 — 把 2026-11-20 以来窗口内的双语注释改为英文在前

- `scripts/check-effect-target-existence.mjs` — `M`, blob 2d1c537ca5be; in-repo=True; in-any-ref=True

### 855a807e2f48  2026-11-23

Merge branch 'claude/bilingual-window-1123-main' into land-bilingual-1123

- `scripts/check-effect-target-existence.mjs` — `M`, blob 2d1c537ca5be; in-repo=True; in-any-ref=True

### 3c2e65c7714f  2026-11-23

chore(comments): put English before Chinese across the window since 2026-11-20 — 把 2026-11-20 以来窗口内的双语注释改为英文在前

- `scripts/check-effect-target-existence.mjs` — `M`, blob 2d1c537ca5be; in-repo=True; in-any-ref=True

### c6672786324e  2026-11-23

Merge branch 'claude/bilingual-window-1123-main' into land-bilingual-1123

- `scripts/check-effect-target-existence.mjs` — `M`, blob 2d1c537ca5be; in-repo=True; in-any-ref=True

### b4c7799c26fa  2026-11-08

ci(real-stack): 失败自解释 + 本地同形一键 — a red run explains itself, and one local command mirrors CI

- `.github/workflows/real-stack.yml` — `M`, blob a84603eae593; in-repo=True; in-any-ref=True
- `keelbase-docs/KEELBASE-DEV.md` — `M`, blob 6cf881d96ae5; in-repo=True; in-any-ref=True
- `keelbase-docs/KEELBASE-DEV.zh-CN.md` — `M`, blob e51e8d862d5e; in-repo=True; in-any-ref=True
- `scripts/run-all-scenarios.sh` — `M`, blob aa2000c33762; in-repo=True; in-any-ref=True
- `scripts/run-gates-as-ci.sh` — `A`, blob 89231243278e; in-repo=True; in-any-ref=True

### f3884aa07078  2026-10-28

merge(m7): 并入现行 main 的渲染门禁加严 — bring in main's stricter rendered-copy gate

- `keelbase-ui/host-overlay/src/keelbase/governanceApi.ts` — `M`, blob 52c1160c7567; in-repo=True; in-any-ref=True
- `keelbase-ui/host-patches/0002-governance-ui.patch` — `M`, blob e227c68f809a; in-repo=True; in-any-ref=True

### 5f4245f105f3  2026-10-28

merge(m7): 并入现行 main 的渲染门禁加严 — bring in main's stricter rendered-copy gate

- `keelbase-ui/host-overlay/src/keelbase/governanceApi.ts` — `M`, blob 52c1160c7567; in-repo=True; in-any-ref=True
- `keelbase-ui/host-patches/0002-governance-ui.patch` — `M`, blob e227c68f809a; in-repo=True; in-any-ref=True

### ad4a6f6c1a43  2026-10-25

WIP on main: f8ea1aceee docs(host): the 2026-10-25 note points at the sentence it meant — 2026-10-25 那条指回它真正指的那句

- `scripts/run-fms-voucher-scenarios.mjs` — `M`, blob 5ad8b470fd80; in-repo=True; in-any-ref=True
- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/FmsVoucherGovernance.java` — `M`, blob 9427df4dcf8a; in-repo=True; in-any-ref=True
- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/FmsVoucherTools.java` — `M`, blob a5edf3c49e7c; in-repo=True; in-any-ref=True

### bc32de9bffda  2026-10-25

WIP on main: 6c7c7bffc1 merge(docs): doc-drift 并入 main — land the host-doc drift fix on main

- `scripts/run-fms-voucher-scenarios.mjs` — `M`, blob 5ad8b470fd80; in-repo=True; in-any-ref=True
- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/FmsVoucherGovernance.java` — `M`, blob 9427df4dcf8a; in-repo=True; in-any-ref=True
- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/FmsVoucherTools.java` — `M`, blob a5edf3c49e7c; in-repo=True; in-any-ref=True

### f56f5c63c16e  2026-10-25

WIP on main: 5fce4347d3 merge(gate): 边界门禁并入「全构建唯一工具 bean」复核 — bring the whole-build boundary check onto main

- `scripts/run-fms-voucher-scenarios.mjs` — `M`, blob 5ad8b470fd80; in-repo=True; in-any-ref=True
- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/FmsVoucherGovernance.java` — `M`, blob 9427df4dcf8a; in-repo=True; in-any-ref=True
- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/FmsVoucherTools.java` — `M`, blob a5edf3c49e7c; in-repo=True; in-any-ref=True

### 6a4b7d60349c  2026-12-15

docs(handoff): record the capability reading and the shared-checkout commit — 补记能力读数与共用检出上的提交归属

- `handoff/capability-claim-2026-12-15.md` — `M`, blob 766ae0b100ea; in-repo=True; in-any-ref=False

### 10907a1a5bf4  2026-12-15

docs(handoff): record the capability reading and the shared-checkout commit — 补记能力读数与共用检出上的提交归属

- `handoff/capability-claim-2026-12-15.md` — `M`, blob 766ae0b100ea; in-repo=True; in-any-ref=False

### c6fd3c349484  2026-11-30

WIP on main: 7316c3f7ea merge(q5): record the delivery-line half of the baseline — 并入 Q5：记录交付线半基线与一条命令

- `handoff/c-appx-1205-1129.md` — `M`, blob a0ecce8310fc; in-repo=True; in-any-ref=False

### 526f7f233819  2026-11-30

WIP on main: 1d03b4a088 docs(a-line): verify the branch's deletion and route the sign-off — 核验分支删除并路由签字

- `handoff/c-appx-1205-1129.md` — `M`, blob a0ecce8310fc; in-repo=True; in-any-ref=False

### 54591f837e8f  2026-11-30

WIP on main: a694cd0c3d docs(a-line): record the branch's deletion in both status files — 在两份状态记录中补记分支已删除

- `handoff/c-appx-1205-1129.md` — `M`, blob 50af0c1b2f65; in-repo=True; in-any-ref=False

### 7808147331ca  2026-11-23

WIP on main: 9d23302863 merge(n5): take the acceptance script's object lookup fix — 并入验收取数脚本的对象读取修正

- `.github/workflows/ci.yml` — `M`, blob 653c9837f2e0; in-repo=True; in-any-ref=False

### 764ce6fd51be  2026-11-23

WIP on main: 18c62ffb97 fix(test): follow the second entry's new cells in the older assertions — 两条旧断言跟上第二入口的新格子

- `.github/workflows/ci.yml` — `M`, blob a27cdf9c3dcf; in-repo=True; in-any-ref=False

### d69ed6cfe60d  2026-11-19

On main: harbor-docs-wip-1119-before-merge

- `keelbase-ui/skins/harbor/host-yudao-harbor.scss` — `M`, blob 5cc73cb02178; in-repo=True; in-any-ref=False
- `scripts/build-host-ui.sh` — `M`, blob 26abdabfa756; in-repo=True; in-any-ref=False

### a09bebdc4b2f  2026-11-11

fix(scripts): run-server.sh 读取 SERVER_ADDRESS 并把绑定地址传给宿主 — run-server.sh takes its bind address from SERVER_ADDRESS

- `scripts/run-server.sh` — `M`, blob 2a8f084e68a8; in-repo=True; in-any-ref=False

### 8f970db60f45  2026-11-11

fix(scripts): run-server.sh 读取 SERVER_ADDRESS 并把绑定地址传给宿主 — run-server.sh takes its bind address from SERVER_ADDRESS

- `scripts/run-server.sh` — `M`, blob 2a8f084e68a8; in-repo=True; in-any-ref=False

### e4524959e393  2026-11-08

ci(real-stack): 失败自解释 + 本地同形一键 — a red run explains itself, and one local command mirrors CI

- `.github/workflows/real-stack.yml` — `M`, blob d362a4409ce8; in-repo=True; in-any-ref=False
- `keelbase-docs/KEELBASE-DEV.md` — `M`, blob ad13a00e6bde; in-repo=True; in-any-ref=False
- `keelbase-docs/KEELBASE-DEV.zh-CN.md` — `M`, blob cadee1207267; in-repo=True; in-any-ref=False
- `scripts/run-all-scenarios.sh` — `M`, blob 1f3ecbd023cb; in-repo=True; in-any-ref=False
- `scripts/run-gates-as-ci.sh` — `A`, blob 89231243278e; in-repo=True; in-any-ref=True

### 1f0cb759f778  2026-11-03

merge(member): 会员用户与积分记录并入粗闸读 — the member user and point records join through the coarse gate

- `.github/workflows/ci.yml` — `M`, blob 5861f89b98a9; in-repo=True; in-any-ref=False

### b7a6f610dd07  2026-11-03

merge(member): 会员用户与积分记录并入粗闸读 — the member user and point records join through the coarse gate

- `.github/workflows/ci.yml` — `M`, blob 5861f89b98a9; in-repo=True; in-any-ref=False

### 1aab22f1780b  2026-11-03

merge(pay): 支付单探针的读数改由断言算出 — the payment-order gate's readings are now computed from its assertions

- `.github/workflows/ci.yml` — `M`, blob 5861f89b98a9; in-repo=True; in-any-ref=False

### 6b44a50d73bf  2026-11-03

merge(ci): 五道真栈门成为第十道 CI 作业并入 — the five real-stack gates join as the tenth CI job

- `.github/workflows/ci.yml` — `M`, blob 5861f89b98a9; in-repo=True; in-any-ref=False

### fff80d245f38  2026-11-03

fix(gates): every gate reads the text result id — 每个门禁都按文本读结果 id

- `scripts/run-crm-customer-scenarios.mjs` — `M`, blob 012286b144ab; in-repo=True; in-any-ref=False
- `scripts/run-crm-product-scenarios.mjs` — `M`, blob 5527bbb5880d; in-repo=True; in-any-ref=False
- `scripts/run-revoke-scenario.mjs` — `M`, blob 0487b196aeb1; in-repo=True; in-any-ref=False
- `scripts/run-tenant-scenarios.mjs` — `M`, blob 32a18c962171; in-repo=True; in-any-ref=False

### 87c82900b0e2  2026-11-02

fix(conformance): the two pre-push blockers are closed — 推送前的两个阻断项收口

- `scripts/run-crm-product-scenarios.mjs` — `M`, blob 323febb898cf; in-repo=True; in-any-ref=False
- `scripts/run-generated-module-scenarios.mjs` — `M`, blob 6a8652b30663; in-repo=True; in-any-ref=False
- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/CrmProductTools.java` — `M`, blob b3dab26d0c46; in-repo=True; in-any-ref=False

### 33153e29f168  2026-11-02

fix(conformance): the two pre-push blockers are closed — 推送前的两个阻断项收口

- `scripts/run-crm-product-scenarios.mjs` — `M`, blob 323febb898cf; in-repo=True; in-any-ref=False
- `scripts/run-generated-module-scenarios.mjs` — `M`, blob 6a8652b30663; in-repo=True; in-any-ref=False
- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/CrmProductTools.java` — `M`, blob b3dab26d0c46; in-repo=True; in-any-ref=False

### 25664264e5e2  2026-11-02

fix(conformance): the two pre-push blockers are closed — 推送前的两个阻断项收口

- `scripts/run-crm-product-scenarios.mjs` — `M`, blob 323febb898cf; in-repo=True; in-any-ref=False
- `scripts/run-generated-module-scenarios.mjs` — `M`, blob 6a8652b30663; in-repo=True; in-any-ref=False
- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/CrmProductTools.java` — `M`, blob b3dab26d0c46; in-repo=True; in-any-ref=False

### 0f1448b3aecd  2026-11-02

fix(gates): every gate reads the text result id — 每个门禁都按文本读结果 id

- `scripts/run-crm-customer-scenarios.mjs` — `M`, blob 012286b144ab; in-repo=True; in-any-ref=False
- `scripts/run-crm-product-scenarios.mjs` — `M`, blob 5527bbb5880d; in-repo=True; in-any-ref=False
- `scripts/run-revoke-scenario.mjs` — `M`, blob 0487b196aeb1; in-repo=True; in-any-ref=False
- `scripts/run-tenant-scenarios.mjs` — `M`, blob 32a18c962171; in-repo=True; in-any-ref=False

### 546c7e951ba1  2026-11-02

fix(conformance): the two pre-push blockers are closed — 推送前的两个阻断项收口

- `scripts/run-crm-product-scenarios.mjs` — `M`, blob 323febb898cf; in-repo=True; in-any-ref=False
- `scripts/run-generated-module-scenarios.mjs` — `M`, blob 6a8652b30663; in-repo=True; in-any-ref=False
- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/CrmProductTools.java` — `M`, blob b3dab26d0c46; in-repo=True; in-any-ref=False

### de91976202c2  2026-10-27

chore(deps): 运行时钉在正式版 0.1.12 — pin the runtime at the 0.1.12 release

- `keelbase-codegen/pom.xml` — `M`, blob f9a4ae4fd970; in-repo=True; in-any-ref=False

### 2d4cc309b8be  2026-10-26

chore(deps): 运行时钉在正式版 0.1.12 — pin the runtime at the 0.1.12 release

- `keelbase-codegen/pom.xml` — `M`, blob f9a4ae4fd970; in-repo=True; in-any-ref=False

### dd8052848b20  2026-10-13

WIP on main: df9d721b5e fix(build): one writer at a time, so a race stops reading as a stale patch — 一次一个写者，让竞态不再被读成「补丁过期」

- `pom.xml` — `M`, blob 5fd0c74ff817; in-repo=True; in-any-ref=False
- `scripts/run-server.sh` — `M`, blob 0032aab13966; in-repo=True; in-any-ref=False
- `yudao-server/src/main/resources/application-dev.yaml` — `M`, blob 32400cb68dfc; in-repo=True; in-any-ref=False
- `yudao-server/src/main/resources/application-local.yaml` — `M`, blob 9ab064909807; in-repo=True; in-any-ref=False
