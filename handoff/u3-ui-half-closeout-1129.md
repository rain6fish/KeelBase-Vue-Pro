# Operate-log detail UI half — verification and close-out, 2026-11-29 / 操作日志详情界面半 —— 核验与收口（2026-11-29）

**Nature.** Read-only verification of the detail dialog's UI half (D-2) and its zoned time (D-3) on `main`, with the test runs and CI runs this session actually took. It changes no code, no patch and no test; it starts no stack, rebuilds no UI, pushes nothing, merges nothing and contacts nobody. Besides this file it edits only two hand-off pages (`a-line-status-1129.md`, `weekclose-next-1130.md`) to bring their sentences in line with the facts below.

**性质。** 对 `main` 上详情弹窗界面半（D-2）与带偏移时间（D-3）的只读核验，附本会话实跑的测试与 CI 结论。不改代码、不改补丁、不改测试；不起栈、不重建 UI、不推送、不合并、不 contact。除本件外只改两份交接页（`a-line-status-1129.md`、`weekclose-next-1130.md`），把里面的说法对齐到下文事实。

---

**English**

## 1. What was verified

### 1.1 The patch on `main`

`keelbase-ui/host-patches/0009-operate-log-detail.patch` is tracked on `main` (blob `db4b5ed743`) and edits exactly one upstream file, `src/views/system/operatelog/OperateLogDetail.vue`:

- **Name cell.** `{{ detailData.userName }}` → `{{ whoText }}`, where `whoText` is a computed value: the host's own `userName` first, then the narrow directory (`resolveCallerNames` → `/admin-api/keelbase/caller-names`), then 「未记录」 when the row carries no caller, and 「姓名未记录」 when the directory cannot name the id. It never prints the bare id as a name.
- **Time cell.** `{{ formatDate(detailData.createTime) }}` → `{{ zonedTime(detailData.createTime) }}`, with `zonedTime` imported from `@/keelbase/sixQuestions.mjs` — the same formatter the list column (`0008`), the console second-entry panel and the audit chain use. `zonedTime` renders `YYYY-MM-DD HH:mm:ss UTC±HH:MM` and returns `—` for a null time.
- The patch adds no file, renames nothing, and keeps the surrounding keys (`操作人编号`, `业务编号`) untouched.

### 1.2 Build order

`scripts/build-host-ui.sh:370-377` walks `"$PATCHES"/*.patch` — a glob, so lexicographic order — and for each file runs `git apply --check` first, fails the build if it does not fit, then `git apply`. With the shipped filenames this applies `0008-operate-log-readings.patch` (list page) before `0009-operate-log-detail.patch` (detail dialog). The two patches touch different upstream files, so the order matters only for reading the log, not for correctness.

### 1.3 The two reading tests

- `scripts/operate-log-detail-readings.test.mjs` — 6 cases: one upstream target; directory import and `resolveCallerNames([data.userId])`; `whoText` preference order; `zonedTime` import/use with no `formatDate`; the blank upstream cells replaced without deleting the neighbouring keys; no structural change.
- `scripts/operate-log-readings.test.mjs` — 6 cases: one upstream target; `zonedTime` through `timeFormatter` with no `dateFormatter`; `whoText(row)` preference order; directory names filled after the page lands; the account line reads `账号 #{{ row.userId }}`; no structural change.

The header of the detail test also records the reachability fact this repository depends on: the dialog opens the **list row** (`openDetail(scope.row)` → `detailRef.open(data)`) and never calls `/system/operate-log/get`, so main's U-3 backend fix neither duplicates nor conflicts with patch `0009`.

## 2. Commands and outputs (this session, 2026-11-29)

```
node --test scripts/operate-log-detail-readings.test.mjs
  tests 6  pass 6  fail 0  cancelled 0  skipped 0  todo 0   → exit 0
```

```
node --test scripts/operate-log-readings.test.mjs
  tests 6  pass 6  fail 0  cancelled 0  skipped 0  todo 0   → exit 0
```

Git facts read in this checkout (`D:/Rain6fish/KeelBase-Vue-Pro`):

- `main` = `origin/main` = `d9c5bb3ddc`.
- `f25176b22f`, `4ae379c263` and `ddd5d7d309` are all ancestors of `origin/main`.
- `git log main..claude/pensive-hofstadter-73a508` is empty — the branch is fully contained in `main`.
- Branch tip `4ae379c263`; the remote-tracking refs `origin/claude/pensive-hofstadter-73a508` and `gitee/claude/pensive-hofstadter-73a508` are at the same commit.
- `git diff main -- keelbase-ui/host-patches/0009-operate-log-detail.patch` is empty — the working tree's patch is `main`'s.

## 3. CI

| Commit | Run ids | Result |
|---|---|---|
| `f25176b22f` (push) | CI `46220292043` (13 jobs) + Real-stack scenario gates `46220292106` (1 job) | 14/14 checks success |
| `4ae379c263`, `ddd5d7d309` | **No check run is attached to either SHA.** The push that first carried them has head `d9c5bb3ddc`: CI `46228037903` (13 jobs) + Real-stack `46228037888` (1 job), created 2026-11-29T05:11:18Z, completed 05:16:14Z | 14/14 checks success |

Read through `gh -R rain6fish/KeelBase-Vue-Pro` (check-runs and runs APIs). GitHub's `main` tip is `d9c5bb3ddc`, the same as local.

## 4. What was not re-run, and what stays unverified

- **The real-stack reading was not re-taken.** It is the one recorded in the commit bodies: `4ae379c263` says all nine patches apply, the host UI builds green and a real stack shows the name and the zoned time; `ddd5d7d309` says the dialog shows 「2026-11-22 09:50:47 UTC+08:00」 and the two reading scripts passed 6/6 each. This session started no stack and rebuilt no UI.
- **The directory fallback was never exercised on a live dialog.** The only operate-log row carries `userId=1`, and `/page` already names it, so the dialog takes its first branch (`row.userName`). The fallback branch and the 「姓名未记录」 branch are covered by the unit tests only.
- **The runtime-bytes check was skipped** in that reading (`KEELBASE_SKIP_RUNTIME_BYTES=1`), so it says nothing about the published runtime bytes.
- **No build was run here.** The build-order reading above is from the script's source, not from a fresh build log in this session.

## 5. Left for a person

1. **A dated disposition row for the A-line branch.** The branch itself is merged and its remote refs are at the same tip; the four checks live in `handoff/a-line-branch-disposition-1129.md`. Recording the row is the person's act.
2. **The D-3 known-gap request.** The user asked on 2026-11-29 to register D-3 as a known gap; the fix had already been merged. Withdrawing or keeping it is a separate ruling; this session makes none.
3. **A live-dialog reading of the fallback branch** would need a row with a null `userName`, which does not exist in the current database; nobody has created one.

## 6. Boundary

Read-only. No code, patch or test changed; no stack started; no build, commit, push, merge or contact. Only this file and the two status pages named above were written. The A-line branch was inspected with `git` (rev-parse, merge-base, worktree list) and not checked out, diffed for changes or modified.

---

**中文**

## 一、核验了什么

### 1.1 `main` 上的补丁

`keelbase-ui/host-patches/0009-operate-log-detail.patch` 已在 `main` 上被跟踪（blob `db4b5ed743`），只改一个上游文件 `src/views/system/operatelog/OperateLogDetail.vue`：

- **名字格。** `{{ detailData.userName }}` → `{{ whoText }}`；`whoText` 是 computed：先宿主自己的 `userName`，再走窄名录（`resolveCallerNames` → `/admin-api/keelbase/caller-names`），行里没有操作人时写「未记录」，名录配不出名字时写「姓名未记录」。从不把裸编号当名字印。
- **时间格。** `{{ formatDate(detailData.createTime) }}` → `{{ zonedTime(detailData.createTime) }}`，`zonedTime` 从 `@/keelbase/sixQuestions.mjs` 导入 —— 与列表列（`0008`）、控制台第二入口面板、审计链同一个格式化器。`zonedTime` 渲染 `YYYY-MM-DD HH:mm:ss UTC±HH:MM`，空时间返回 `—`。
- 补丁不新增文件、不改名，周围键（`操作人编号`、`业务编号`）原样保留。

### 1.2 构建顺序

`scripts/build-host-ui.sh:370-377` 遍历 `"$PATCHES"/*.patch` —— 通配展开，故按文件名字典序 —— 每份先 `git apply --check`，贴不上即让构建失败，再 `git apply`。按现有文件名，先应用 `0008-operate-log-readings.patch`（列表页），后应用 `0009-operate-log-detail.patch`（详情弹窗）。两份补丁改的是不同上游文件，故顺序只影响日志读法，不影响正确性。

### 1.3 两份读数测试

- `scripts/operate-log-detail-readings.test.mjs` —— 6 例：只改一个上游目标；导入名录并 `resolveCallerNames([data.userId])`；`whoText` 的取值次序；`zonedTime` 导入/使用且不剩 `formatDate`；替换上游空格子且不删邻键；无结构改动。
- `scripts/operate-log-readings.test.mjs` —— 6 例：只改一个上游目标；`timeFormatter` 走 `zonedTime` 且不剩 `dateFormatter`；`whoText(row)` 取值次序；每页落数据后填名录；账号行读作 `账号 #{{ row.userId }}`；无结构改动。

详情测试的头注还记下本仓依赖的可达性事实：弹窗打开的是**列表那一行**（`openDetail(scope.row)` → `detailRef.open(data)`），从不调 `/system/operate-log/get`，故 main 上 U-3 的后端修复与补丁 `0009` 既不重复也不冲突。

## 二、命令与输出（本会话，2026-11-29）

```
node --test scripts/operate-log-detail-readings.test.mjs
  tests 6  pass 6  fail 0  cancelled 0  skipped 0  todo 0   → exit 0
```

```
node --test scripts/operate-log-readings.test.mjs
  tests 6  pass 6  fail 0  cancelled 0  skipped 0  todo 0   → exit 0
```

本检出（`D:/Rain6fish/KeelBase-Vue-Pro`）读到的 git 事实：

- `main` = `origin/main` = `d9c5bb3ddc`。
- `f25176b22f`、`4ae379c263`、`ddd5d7d309` 均为 `origin/main` 的祖先。
- `git log main..claude/pensive-hofstadter-73a508` 为空 —— 分支已完全包含在 `main` 里。
- 分支 tip `4ae379c263`；远端跟踪分支 `origin/claude/pensive-hofstadter-73a508` 与 `gitee/claude/pensive-hofstadter-73a508` 停在同一提交。
- `git diff main -- keelbase-ui/host-patches/0009-operate-log-detail.patch` 为空 —— 工作树的补丁就是 `main` 的。

## 三、CI

| 提交 | run id | 结论 |
|---|---|---|
| `f25176b22f`（push） | CI `46220292043`（13 作业）+ Real-stack scenario gates `46220292106`（1 作业） | 14/14 检查全绿 |
| `4ae379c263`、`ddd5d7d309` | **两个 SHA 上都没有挂检查记录。** 首次承载它们的推送 head 是 `d9c5bb3ddc`：CI `46228037903`（13 作业）+ Real-stack `46228037888`（1 作业），创建于 2026-11-29T05:11:18Z，05:16:14Z 完成 | 14/14 检查全绿 |

经 `gh -R rain6fish/KeelBase-Vue-Pro` 读取（check-runs 与 runs 接口）。GitHub 的 `main` tip 是 `d9c5bb3ddc`，与本地一致。

## 四、未复跑与仍未核实

- **真栈读数未复取。** 它来自提交正文：`4ae379c263` 记九份补丁均可应用、宿主界面构建通过、真栈上弹窗显示名字与带偏移时间；`ddd5d7d309` 记弹窗显示「2026-11-22 09:50:47 UTC+08:00」、两份读数脚本各 6/6。本会话未起栈、未重建 UI。
- **名录回落从未在真弹窗上跑到。** 库里唯一那行 `userId=1`，`/page` 已给出名字，故弹窗走第一条分支（`row.userName`）。回落分支与「姓名未记录」分支只有单元测试覆盖。
- **运行时字节核对被跳过**（`KEELBASE_SKIP_RUNTIME_BYTES=1`），故那次读数不说明发布版字节。
- **本会话没有跑构建。** 上面的构建顺序读自脚本源码，不是本会话的新构建日志。

## 五、待人处理

1. **给 A 线分支留一条带日期的处置记录。** 分支本身已并入、远端同 tip；四项检查在 `handoff/a-line-branch-disposition-1129.md`。记录是人的动作。
2. **D-3 的已知缺口请求。** 用户 2026-11-29 要求把 D-3 登记为已知缺口；修复已先并入。撤回或保留属另一条裁定；本会话不作裁定。
3. **回落分支的真弹窗读数**需要一个 `userName` 为空的行，当前库里没有；也没人造行。

## 六、边界

只读。未改代码、补丁或测试；未起栈；未构建、未提交、未推送、未合并、未 contact。只写了本件与上文点名的两份状态页。A 线分支只用 `git` 观察（rev-parse、merge-base、worktree list），未检出、未作改动、未修改。

---

*Read-only verification output of the 2026-11-29 U-3 UI-half close-out session. — 2026-11-29 U-3 界面半收口会话的只读核验产出。*
