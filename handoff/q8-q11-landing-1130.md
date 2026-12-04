# Q8 / Q11 documentation landing — 2026-11-30

## English

**Status: already landed. No new merge commit was needed; this session created none.**

### Branches and commits

- Q8: `claude/q8-differential-design-1129` @ `3d7ba8c5098d4fcd14a275f6d34a2ebd934e5179`
  ("docs(protocol): design the TS/Java differential merge check").
- Q11: `claude/q11-java-v7-gap-1128` @ `6d3ee2fc82a54975cd26644166f704b01e7ddceb`
  ("docs(protocol): make the Q11 V1 check a runnable command"), on top of
  `6ebe845391b4b5255327a758289d6cb017edd26a`
  ("docs(protocol): decide the Java host is not an evidence-package producer").

### Merge commits already present on main

- Q11 merge: `24544f4c11f4b86c580baeefe094e1217d426225`
  parents `8431df269352fb4ddc376f4256f25baee15165b4` + `6d3ee2fc82a54975cd26644166f704b01e7ddceb`
  (author Rain, 2026-11-28 21:47 +0800).
- Q8 merge: `0c9598e8549ace362e8580f40322317efe9f8175`
  parents `2ff2e97051ae8bbeabcce7dca8f60864c8eb1f74` + `3d7ba8c5098d4fcd14a275f6d34a2ebd934e5179`
  (author Rain, 2026-11-29 10:22 +0800).

### Diff scope (each merge vs. its first parent — documentation only)

- Q8: 1 file, +588 — `docs/ts-java-differential-verification-design-2026-11-29.md`.
- Q11: 1 file, +250 — `docs/evidence-package-producer-boundary-2026-11-28.md`
  (244 insertions in `6ebe8453`, then +8/−2 in `6d3ee2fc`).

No code, contract (`contracts/`/submodule pin), CI workflow, script or config file
appears in either merge. Both documents start with the SPDX header.

### Verification readings (2026-11-30, worktree `nifty-cohen-8f55ac`)

- `git merge-base --is-ancestor`: both `3d7ba8c5` and `6d3ee2fc` are ancestors of `main`.
- `git log main..<branch>`: empty for both — no unlanded commits remain.
- Blob identity, main vs. branch tip: Q8 `dde14d08e319f71bd1dd9293997d6272bdebabe6`,
  Q11 `46e90e72fe76fcdde2320d8775b4b418ffbe49c4` — identical on both sides.
- `git diff --stat main <branch> -- <doc>`: empty for both documents.
- Files on `main`: Q8 40,374 bytes / 588 lines; Q11 18,083 bytes / 250 lines.
- Local `main`, `origin/main` and `remotes/github/main` all point at
  `371b5985eb546f02b82a5eea482599e651d6652e`.

### Conflicts

None.

### Why merged / not merged

The premise that the two branches were still unmerged was stale: both had already
been merged into `main` before this session started. Nothing was left to land, so
no empty merge commit was fabricated. No push was performed by this session.

### Other repository

`D:/Rain6fish/KeelBase-Private` contains no copies of either path; the documents
exist only in the `KeelBase` repository.

---

## 中文

**状态：已落地。不需要新的合并提交，本会话也没有创建任何提交。**

### 分支与提交

- Q8：`claude/q8-differential-design-1129` @ `3d7ba8c5098d4fcd14a275f6d34a2ebd934e5179`
  （「docs(protocol): design the TS/Java differential merge check」）。
- Q11：`claude/q11-java-v7-gap-1128` @ `6d3ee2fc82a54975cd26644166f704b01e7ddceb`
  （「docs(protocol): make the Q11 V1 check a runnable command」），其下为
  `6ebe845391b4b5255327a758289d6cb017edd26a`
  （「docs(protocol): decide the Java host is not an evidence-package producer」）。

### main 上已有的合并提交

- Q11 合并：`24544f4c11f4b86c580baeefe094e1217d426225`
  父提交 `8431df269352fb4ddc376f4256f25baee15165b4` + `6d3ee2fc82a54975cd26644166f704b01e7ddceb`
  （作者 Rain，2026-11-28 21:47 +0800）。
- Q8 合并：`0c9598e8549ace362e8580f40322317efe9f8175`
  父提交 `2ff2e97051ae8bbeabcce7dca8f60864c8eb1f74` + `3d7ba8c5098d4fcd14a275f6d34a2ebd934e5179`
  （作者 Rain，2026-11-29 10:22 +0800）。

### 变更范围（每个合并相对其第一父提交——仅文档）

- Q8：1 个文件，+588 行 —— `docs/ts-java-differential-verification-design-2026-11-29.md`。
- Q11：1 个文件，+250 行 —— `docs/evidence-package-producer-boundary-2026-11-28.md`
  （`6ebe8453` 新增 244 行，`6d3ee2fc` 再 +8/−2）。

两个合并都没有出现代码、契约（`contracts/` 或子模块 pin）、CI 工作流、脚本或配置文件。
两份文档均以 SPDX 头开始。

### 校验读数（2026-11-30，worktree `nifty-cohen-8f55ac`）

- `git merge-base --is-ancestor`：`3d7ba8c5` 与 `6d3ee2fc` 都是 `main` 的祖先。
- `git log main..<分支>`：两者皆为空 —— 没有未落地的提交。
- main 与分支末端的 blob 一致：Q8 `dde14d08e319f71bd1dd9293997d6272bdebabe6`，
  Q11 `46e90e72fe76fcdde2320d8775b4b418ffbe49c4` —— 两侧完全相同。
- `git diff --stat main <分支> -- <文档>`：两份文档均为空。
- `main` 上的文件：Q8 40,374 字节 / 588 行；Q11 18,083 字节 / 250 行。
- 本地 `main`、`origin/main`、`remotes/github/main` 三者都指向
  `371b5985eb546f02b82a5eea482599e651d6652e`。

### 冲突

无。

### 合并与否的原因

「两分支尚未并入 main」的前提已过时：在本次会话开始之前，两者就都已并入 `main`。
没有剩余需要落地的内容，因此没有伪造空合并提交。本会话也没有执行任何推送。

### 另一仓库

`D:/Rain6fish/KeelBase-Private` 中没有这两条路径的副本；两份文档只存在于 `KeelBase` 仓库。
