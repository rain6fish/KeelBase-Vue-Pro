# A-line acceptance-path defects (2026-11-28) — both fixed, one limit kept
# A 线验收路径缺陷（2026-11-28）—— 两条都动了手，一处限度保留

**Branch.** `claude/pensive-hofstadter-73a508` (worktree `D:/Rain6fish/KeelBase-Vue-Pro/.claude/worktrees/pensive-hofstadter-73a508`). Rebased onto `main` and merged on 2026-11-29; the body below describes the 11-28 session and its "not pushed, not merged" state at that time.
**Commits.** `a7abb3db2d` (defect 2 — the second entry names its account number); `6ad559f308` (defect 1 — the detail dialog names the operator); then the hand-off commits on top. Pre-rebase SHAs were `e0981cd2a8` and `c0426151ed`.

**分支。** `claude/pensive-hofstadter-73a508`（工作树 `D:/Rain6fish/KeelBase-Vue-Pro/.claude/worktrees/pensive-hofstadter-73a508`）。2026-11-29 已 rebase 到 `main` 并合入；下文描述 11-28 的那次会话，以及它当时的「未推送、未合入」状态。
**提交。** `a7abb3db2d`（缺陷 2 —— 第二入口写明账号编号）；`6ad559f308`（缺陷 1 —— 详情弹窗带上操作人名字）；其后为本交接件的提交。rebase 前为 `e0981cd2a8` 与 `c0426151ed`。

---

**English**

## 0. Scope

The 11-27 hand-off (`handoff/abc-a-path-fixes-1127.md`) fixed one N5 §K item and left two: the second entry's operator name is blank, and raw internal ids are visible on the pages a reader uses. This session was asked to fix each or record it as a known gap. Nothing was pushed or merged in that session; no contract field and no host business table was touched.

The two items are not the same size. The blank name has a clean, testable fix. The visible id is partly a presentation defect and partly a shape the **answer key requires** — so the second half is recorded as a stated limit, not silently changed.

## 1. Reproduction

### 1.1 The detail dialog's operator name (defect 1)

**Source reading.** `OperateLogDetail.vue` (upstream `9bd6a91`) renders the name cell as `{{ detailData.userName }}` and nothing else. The dialog is opened with the **list row**: `index.vue` does `openDetail(scope.row)` → `detailRef.value.open(data)`, and the API module (`src/api/system/operatelog/index.ts`) has **no** `getOperateLog` at all. When that row's `userName` is null the cell renders empty; the list beside it still shows a name because patch `0008` replaced its operator cell with `whoText`, which falls back to the narrow caller directory.

**Live evidence (not re-taken — no stack in this session).** Reader report §四 (`D:/Rain6fish/handoff/n5-session-record-transcript-1125.txt`): 「详情里『操作人名字』那格是空的，只能靠编号认人」; recording frame t=340 records the same (`D:/Rain6fish/handoff/n5-closeout-1126.md:42`); the closeout calls it a real product defect (`D:/Rain6fish/handoff/n5-closeout-1127.md:86`).

**One inconsistency, recorded rather than smoothed over.** The 11-24 `/page` probe for the same row returned `userName: "周敏"` (`D:/Rain6fish/handoff/n5-readiness-1124/evidence/operate-log-A.json`). With the current source and that response the cell should not be blank, so the blank cannot be reproduced offline. What *can* be stated is the code fact that decides it: **the cell has exactly one source, `userName`**, so a blank cell means that field was null at that moment. The fix removes that dependency instead of guessing at why it was null.

**Correction to the 11-27 diagnosis.** That hand-off's clue 1 — `/get` lacks `@TransMethodResult` while `/page` and `/export-excel` carry it — is factually true (`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/logger/OperateLogController.java:43-50` vs `:55`, `:64`), but it **cannot be the cause of this symptom**: the dialog never calls `/get`, and no caller does. Adding the annotation would fill a field this dialog does not read. It was not changed in this branch (see §4.2); U-3 later added it on `main`.

**Direct reading before the fix** — the upstream dialog loaded with the reader's row shape (`userId` present, `userName` null):

```
before (upstream cell `{{ detailData.userName }}`): null      → the cell renders blank
```

### 1.2 The visible internal id (defect 2)

The id is visible on two different surfaces, and the reader's report separates them:

- **The host operation log (the second entry)**: the operator cell shows the name over a bare `#1`, and the same row carries 业务编号 `1` three columns over. Screenshot `D:/Rain6fish/handoff/n5-readiness-1124/evidence/13-operate-log.png`; reader §四 reads it as 「周敏 #1 … 业务编号 1」.
- **The console (audit chain / six answers)**: 「周敏（账号 #1）」 and the approver row 「李静 [批准人] #9901」. Reader §二 notes 「名字和 #1 这种编号、E**** 这种打码混在一起，勉强能分清是哪一行，但要靠自己拼」.

## 2. Fixed — the detail dialog names the operator (defect 1)

New patch `keelbase-ui/host-patches/0009-operate-log-detail.patch` (one upstream file, `src/views/system/operatelog/OperateLogDetail.vue`):

- the name cell renders a `whoText` computed instead of the raw field: the host's own `userName` first, then the row's `userId` through `resolveCallerNames` — the same narrow directory the list, the audit chain and the action centre already use;
- an id the directory cannot name reads 「姓名未记录」, and a row with no caller reads 「未记录」 — never a blank cell, never the number printed as a name;
- `open()` asks the directory for the opened row (`resolveCallerNames([data.userId])`); a failed lookup leaves the name unresolved and the dialog still opens;
- `操作人编号` and `业务编号` are **kept as they were** — the cross-entry comparison needs both.

**Reading after the fix** (same row, directory `{1: "周敏"}`):

```
named        "周敏"
unnamed id   "姓名未记录"
no caller    "未记录"
host name    "周敏(host)"
```

Both readings come from loading the real upstream/patched `<script setup>` with stubbed `ref` / `computed` / `resolveCallerNames`, not from a hand-copy of the logic.

## 3. Fixed — the second entry says its number is an account (defect 2, second-entry half)

Patch `0008-operate-log-readings.patch`, one line plus its comment: the operator cell's second line becomes 「账号 #1」 instead of 「#1」. The word is the six answers' own (`账号 #n`), so the account and the 业务编号 `1` beside it can no longer be read for each other. The id stays — the cross-entry comparison reads it, and the task's own rule is not to delete a key from where it is needed.

Why label rather than hide: the id is the only thing that makes 「same person」 checkable against the console's `账号 #1`; hiding it would remove the reader's means to verify the match, not just the confusion.

## 4. Not changed

### 4.1 The console's `#1` and `#9901` — a stated limit, not a fix

These are **required by the acceptance answer key** (`D:/Rain6fish/handoff/n5-pack-1121/answer-key.md`):

- Criterion 1, condition 3: 「页面批准行『谁』显示**名字**（`李静`）+「批准人」标签 + `#9901`」;
- §1.2 page shape and §3: the approval row is `李静 [批准人]` / `#9901`; the six answers' who cell is `<宿主名录名字>（账号 #1）`;
- §2: the object cell is `客户 · #N · 新**** · 还在` — "业务名 + 主键".

The page also carries its own explanation of the notation: 「『账号 #n』是宿主用户表里的编号，宿主名录答得出名字时就印名字」 (`keelbase-ui/host-patches/0002-governance-ui.patch:883`; visible above the table in `D:/Rain6fish/handoff/n5-verify-evidence/04-six-answers-A.png`). Removing or renaming these ids would overturn 判据 1's page check and 判据 5's who/object shapes — an acceptance decision, not a code cleanup. **Recorded as a known limit.** If the ids are to be hidden there too, the answer key has to be re-cut first; that is a proposal for the user, not a change made here.

**Decision (2026-11-28, user).** 「维持现状」 — the console keeps `#1` / `#9901` as they are. The answer key is not re-cut in this line, and no page is changed for this half.

### 4.2 `/get` and `@TransMethodResult`

The endpoint lacked `@TransMethodResult` when this session ran (`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/logger/OperateLogController.java:43-50`), and this branch left it alone because nothing calls `/get` — the dialog passes the row. **U-3 later added the annotation on `main`** (`1d734cedd4`, merge `6b24c5cf`) and verified on a real stack that `/get` returns `userName`. That does not supersede this branch's fix: the dialog still never calls `/get`, so the annotated field is one the dialog does not read; `0009` makes the dialog's name cell independent of that field.

### 4.3 The detail's time is still zone-less

`OperateLogDetail.vue` still formats `createTime` with the upstream `formatDate` (no `UTC±HH:MM`), the 11-27 hand-off §3.2 item. It was **not** in this session's two defects and is left untouched; the same dialog patch is the natural place to fold it in later. The machine comparison is unaffected (both sides go through `zonedTime` before comparing).

### 4.4 「related, not linked」

The 11-27 §3.1 reading stands; not touched.

## 5. Test and gate readings

| Check | Command | Reading |
|---|---|---|
| Defect 2, red first | `node --test scripts/operate-log-readings.test.mjs` | 5 pass, **1 fail** (the new account-label test) |
| Defect 2, green | same | **6/6 pass** |
| Defect 1, red first | `node --test scripts/operate-log-detail-readings.test.mjs` (patch absent) | **0 pass, 5 fail** |
| Defect 1, green | same (patch present) | **5/5 pass** |
| Both files together | `node --test scripts/operate-log-detail-readings.test.mjs scripts/operate-log-readings.test.mjs` | **11/11 pass** |
| Whole script suite | `node --test scripts/*.test.mjs` | **397/397 pass**, 44 files |
| Patch 0009 applies | `git -C target/yudao-ui-admin-vue3 apply --check <0009>` | clean (against upstream `9bd6a91`) |
| Patch 0008 still applies | same for `0008` | clean |
| Path references | `node scripts/check-path-refs.mjs` | every cited path resolves (1038 refs / 312 files) |
| Commit-message order | `node scripts/check-commit-order.mjs --range origin/main..HEAD` | 0 violations, 0 warnings, every commit this branch adds |

Not run here, and why:

- **`check-rendered-copy.mjs` / `check-rendered-components.test.mjs`** need a UI checkout with `vue-i18n`, `@vue/compiler-sfc` and a Vue runtime; this worktree has no `node_modules` and the main checkout's `target/` is missing those packages. CI runs both. What can be stated: the added template text carries no `**`/backtick and no `t()` key, and the patch applies cleanly to the pinned upstream commit.
- **A type check**: this repository ships no `tsc`/`vue-tsc` job for the UI overlay; the upstream `build:prod` does not type-check. The patched SFC was loaded as a real `<script setup>` (the readings in §2) but not compiled by a full Vite build.
- **No live stack**: neither reading in §1.1 is a fresh live reading; both are the N5 record's.

## 6. Boundaries

- Changed files: `keelbase-ui/host-patches/0008-operate-log-readings.patch`, `keelbase-ui/host-patches/0009-operate-log-detail.patch` (new), `scripts/operate-log-readings.test.mjs`, `scripts/operate-log-detail-readings.test.mjs` (new), `scripts/build-host-ui.sh` (the patch count, eight → nine), and this hand-off.
- No contract field, no host business table, no seed, no criterion, no answer key, no roadmap, no decision index touched.
- Nothing pushed; nothing merged; the 11-27 fix (`22e9c20d8`) untouched.
- The 11-24 `/page` probe used in §1.1 is `D:/Rain6fish/handoff/n5-readiness-1124/evidence/operate-log-A.json` (listed there as one of the raw JSON files).

## 7. Open items

| Item | State | Why |
|---|---|---|
| Detail's 「操作人名字」 blank | **Fixed** (`6ad559f308`) | The cell no longer depends on one field; it falls back to the same narrow directory as the list. |
| Second entry's bare `#1` | **Fixed** (`a7abb3db2d`) | Labelled 「账号 #1」; the id is kept. |
| Console's `#1` / `#9901` | **Known limit**, unchanged — **user ruled 2026-11-28: keep as is** | Criterion 1 condition 3 and the six-answer who/object shapes require them; hiding them would need the answer key re-cut first. |
| `/get` without `@TransMethodResult` | Added on `main` by U-3 (`1d734cedd4`) | This branch did not add it; the dialog still does not call `/get`, so `0009` remains the dialog-side fix. |
| The detail's zone-less time | Unchanged | Out of this session's two items (11-27 §3.2). |

---

**中文**

## 0. 范围

11-27 的交接件（`handoff/abc-a-path-fixes-1127.md`）修掉了 N5 §K 的一条，留下两条：第二入口的操作人名字为空；读者用的页面上能看到裸内部编号。本会话负责逐条修掉或记为已知缺口。那次会话未推送、未合入；未动契约字段、未动宿主业务表。

两条不是一个量级。名字为空有一条干净、可测试的修法。可见编号一半是展示缺陷，一半是**答案键要求**的形状 —— 故后半如实记为限度，不偷偷改掉。

## 1. 复现

### 1.1 详情弹窗的操作人名字（缺陷 1）

**读源码。** `OperateLogDetail.vue`（上游 `9bd6a91`）的名字格只渲染 `{{ detailData.userName }}`。弹窗拿到的是**列表那一行**：`index.vue` 是 `openDetail(scope.row)` → `detailRef.value.open(data)`，而 API 模块（`src/api/system/operatelog/index.ts`）里**根本没有** `getOperateLog`。那一行的 `userName` 为空时，这一格就渲染成空；旁边的列表仍有名字，因为补丁 `0008` 把它的操作人格换成了 `whoText`，会回落到窄名录。

**现场证据（本会话未重取 —— 没有栈）。** 读者报告 §四（`D:/Rain6fish/handoff/n5-session-record-transcript-1125.txt`）：「详情里『操作人名字』那格是空的，只能靠编号认人」；录屏 t=340 帧同（`D:/Rain6fish/handoff/n5-closeout-1126.md:42`）；收口判定称其为真实产品缺陷（`D:/Rain6fish/handoff/n5-closeout-1127.md:86`）。

**一处不一致，如实记下而不是抹平。** 11-24 对同一行的 `/page` 探针返回了 `userName: "周敏"`（`D:/Rain6fish/handoff/n5-readiness-1124/evidence/operate-log-A.json`）。按当前源码与那份响应，这一格不该是空的，故**离线复现不出来**。能确定的是决定它的那条代码事实：**这一格只有一个来源 `userName`**，空格即说明那一刻该字段为空。修法去掉这个依赖，而不是去猜它当时为什么为空。

**对 11-27 诊断的更正。** 那份交接件的线索 1 —— `/get` 没有 `@TransMethodResult`，而 `/page` 与 `/export-excel` 有 —— 属实（`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/logger/OperateLogController.java:43-50` 对 `:55`、`:64`），但**不可能是这个症状的原因**：弹窗从不调 `/get`，今天也没有任何调用方。补这个注解填的是这个弹窗根本不读的字段。本分支不改（见 §4.2）；U-3 后来在 `main` 上补上了它。

**修前直读** —— 用读者的行形状（`userId` 在、`userName` 为空）加载上游弹窗：

```
before (upstream cell `{{ detailData.userName }}`): null      → 该格渲染为空
```

### 1.2 可见的内部编号（缺陷 2）

编号出现在两处，读者的报告也把两处分开说：

- **宿主操作日志（第二入口）**：操作人格是名字在上、裸 `#1` 在下，而同一行隔三列还有「业务编号 `1`」。截图 `D:/Rain6fish/handoff/n5-readiness-1124/evidence/13-operate-log.png`；读者 §四读作「周敏 #1 … 业务编号 1」。
- **控制台（审计链 / 六问）**：「周敏（账号 #1）」与批准行「李静 [批准人] #9901」。读者 §二写「名字和 #1 这种编号、E**** 这种打码混在一起，勉强能分清是哪一行，但要靠自己拼」。

## 2. 已修 —— 详情弹窗带上操作人名字（缺陷 1）

新补丁 `keelbase-ui/host-patches/0009-operate-log-detail.patch`（只改一个上游文件 `src/views/system/operatelog/OperateLogDetail.vue`）：

- 名字格改渲染 `whoText` 计算属性，不再读裸字段：先取宿主自己的 `userName`，再按行的 `userId` 走 `resolveCallerNames` —— 与列表、审计链、AI 行动中心同一条窄名录；
- 名录也配不出名字时写「姓名未记录」，连调用方都没有的行写「未记录」—— 不留空格，也不把编号当名字；
- `open()` 会为打开的这一行问名录（`resolveCallerNames([data.userId])`）；查询失败只让名字配不出来，弹窗照常打开；
- `操作人编号` 与 `业务编号` **原样保留** —— 跨入口比对两样都要。

**修后读数**（同一行，名录 `{1: "周敏"}`）：

```
named        "周敏"
unnamed id   "姓名未记录"
no caller    "未记录"
host name    "周敏(host)"
```

两条读数都是加载真实的「上游 / 改后」`<script setup>`（`ref` / `computed` / `resolveCallerNames` 用桩）跑出来的，不是照逻辑手抄一份。

## 3. 已修 —— 第二入口写明那个编号是账号（缺陷 2 · 第二入口那一半）

补丁 `0008-operate-log-readings.patch`，一行加它的注释：操作人格第二行由「#1」改成「账号 #1」。词用的是六问自己的「账号 #n」，故账号与旁边的「业务编号 `1`」不会再互读。编号保留 —— 跨入口比对要读它，任务自己也写着不要把需要它的主键删掉。

为什么是标注而不是隐藏：编号是「同一个人」能被对照上控制台 `账号 #1` 的唯一依据；藏掉它，抹掉的不只是混淆，还有读者核对的手段。

## 4. 未改

### 4.1 控制台的 `#1` 与 `#9901` —— 记明限度，不是修复

这两处是**验收答案键要求**的（`D:/Rain6fish/handoff/n5-pack-1121/answer-key.md`）：

- 判据 1 第 3 项：「页面批准行『谁』显示**名字**（`李静`）+「批准人」标签 + `#9901`」；
- §1.2 页面形状与 §3：批准行是 `李静 [批准人]` / `#9901`；六问「谁」是 `<宿主名录名字>（账号 #1）`；
- §2：对象格是 `客户 · #N · 新**** · 还在` —— 「业务名 + 主键」。

页面自身也解释了这套写法：「『账号 #n』是宿主用户表里的编号，宿主名录答得出名字时就印名字」（`keelbase-ui/host-patches/0002-governance-ui.patch:883`；在 `D:/Rain6fish/handoff/n5-verify-evidence/04-six-answers-A.png` 表头之上可见）。在这里删掉或改名这些编号，会直接推翻判据 1 的页面检查与判据 5 的「谁 / 对象」形状 —— 那是验收决定，不是代码清理。**记为已知限度。** 若连这里也要隐藏，须先重切答案键；那是给用户的提案，不是本会话能改的事。

**决定（2026-11-28，用户）。**「维持现状」—— 控制台的 `#1` / `#9901` 原样保留。本线不重切答案键，这一半也不改任何页面。

### 4.2 `/get` 与 `@TransMethodResult`

本会话运行时该端点还没有 `@TransMethodResult`（`yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/controller/admin/logger/OperateLogController.java:43-50`），本分支没补，因为没有调用方 —— 弹窗传的是列表那一行。**U-3 后来在 `main` 上补上了该注解**（`1d734cedd4`，merge `6b24c5cf`），并在真栈验过 `/get` 返回 `userName`。这不取代本分支的修法：弹窗仍从不调 `/get`，那个注解填的还是弹窗不读的字段；`0009` 让弹窗的名字格不再依赖该字段。

### 4.3 详情的时间仍不带时区

`OperateLogDetail.vue` 的 `createTime` 仍走上游 `formatDate`（无 `UTC±HH:MM`），即 11-27 交接件 §3.2 那条。它**不在**本会话的两条里，未动；将来要补，同一个详情弹窗补丁是自然的位置。机器比对不受影响（两侧比较前都过 `zonedTime`）。

### 4.4 「相关、非硬链接」

11-27 §3.1 的口径不变，未动。

## 5. 测试与门禁读数

| 检查 | 命令 | 读数 |
|---|---|---|
| 缺陷 2 先红 | `node --test scripts/operate-log-readings.test.mjs` | 5 过、**1 红**（新增的账号标注用例） |
| 缺陷 2 转绿 | 同上 | **6/6 通过** |
| 缺陷 1 先红 | `node --test scripts/operate-log-detail-readings.test.mjs`（补丁缺席） | **0 过、5 红** |
| 缺陷 1 转绿 | 同上（补丁在位） | **5/5 通过** |
| 两文件一起 | `node --test scripts/operate-log-detail-readings.test.mjs scripts/operate-log-readings.test.mjs` | **11/11 通过** |
| 全脚本套件 | `node --test scripts/*.test.mjs` | **397/397 通过**，44 个文件 |
| 补丁 0009 可应用 | `git -C target/yudao-ui-admin-vue3 apply --check <0009>` | 干净（对上游 `9bd6a91`） |
| 补丁 0008 仍可应用 | 同上，`0008` | 干净 |
| 路径引用 | `node scripts/check-path-refs.mjs` | 引用的路径全部可解析（1038 条 / 312 个文件） |
| 提交信息顺序 | `node scripts/check-commit-order.mjs --range origin/main..HEAD` | 0 违规、0 警告、判本线全部提交 |

本机未跑、以及为什么：

- **`check-rendered-copy.mjs` / `check-rendered-components.test.mjs`** 需要带 `vue-i18n`、`@vue/compiler-sfc` 与 Vue 运行时的 UI 检出；本工作树没有 `node_modules`，主检出的 `target/` 也缺这些包。CI 会跑这两道。能说的是：新增模板文字不带 `**` / 反引号、也不引入 `t()` 键，补丁对钉住的上游提交干净应用。
- **类型检查**：本仓对界面覆盖层没有 `tsc` / `vue-tsc` 作业；上游 `build:prod` 不做类型检查。改后的 SFC 被当成真实的 `<script setup>` 加载过（§2 的读数），但没有走完整 Vite 构建。
- **没有活栈**：§1.1 的两条读数都不是新取的现场读数，均出自 N5 记录。

## 6. 边界

- 改动文件：`keelbase-ui/host-patches/0008-operate-log-readings.patch`、`keelbase-ui/host-patches/0009-operate-log-detail.patch`（新增）、`scripts/operate-log-readings.test.mjs`、`scripts/operate-log-detail-readings.test.mjs`（新增）、`scripts/build-host-ui.sh`（补丁计数由八改九）、本交接件。
- 未动契约字段、宿主业务表、种子、判据、答案键、roadmap、决定索引。
- 那次会话未推送、未合入；11-27 的修复（`22e9c20d8`）一字未动。
- §1.1 用到的 11-24 `/page` 探针是 `D:/Rain6fish/handoff/n5-readiness-1124/evidence/operate-log-A.json`（那份目录里列出的原始 JSON 之一）。

## 7. 未处理项与理由

| 项 | 状态 | 理由 |
|---|---|---|
| 详情「操作人名字」为空 | **已修**（`6ad559f308`） | 去掉对 `userName` 的单点依赖，走与列表同一条窄名录。 |
| 第二入口的裸 `#1` | **已修**（`a7abb3db2d`） | 写明「账号 #1」，编号保留。 |
| 控制台 `#1` / `#9901` | **已知限度**，未改 —— **2026-11-28 用户裁定：维持现状** | 答案键判据 1 第 3 项与六问的「谁 / 对象」形状要求它们；要隐藏须先重切答案键。 |
| `/get` 缺 `@TransMethodResult` | U-3 已在 `main` 补上（`1d734cedd4`） | 本分支未补；弹窗仍不调 `/get`，故 `0009` 仍是弹窗侧的唯一修法。 |
| 详情的无时区时间 | 未改 | 不在本会话两条之内（11-27 §3.2）。 |
