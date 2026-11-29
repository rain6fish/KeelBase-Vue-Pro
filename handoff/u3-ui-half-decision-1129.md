# U-3 UI half (D-2) and the zone-less time (D-3): fixable, with the file-level path / U-3 界面半（D-2）与无时区时间（D-3）：可修，附文件级路径

**Nature.** Read-only decision note for the 2026-11-29 A-line. It answers one question: can the operate-log *detail dialog*'s missing operator name (D-2 UI half) and zone-less time (D-3) be fixed in this repository, or must they be written down as a known gap? It changes no code, starts no stack, contacts nobody, commits nothing, and does not touch the A-line branch `claude/pensive-hofstadter-73a508`. This file is the only output.

**Conclusion.** **FIXABLE.** The detail component's *source* is not tracked here, but the repository's own build delta — `keelbase-ui/host-overlay/` plus `keelbase-ui/host-patches/*.patch` — is exactly the mechanism that edits it, and it already edits the sibling list page through `0008-operate-log-readings.patch`. The component is present in the fetched checkout at `target/yudao-ui-admin-vue3/src/views/system/operatelog/OperateLogDetail.vue` and was read for this note. One new patch hunk over that file (≈15 lines) closes both D-2's UI half and D-3. The known-gap route is still written out below as Option 2, with exact wording, in case disposition prefers it.

**Update, still 2026-11-29 — Option 1 has landed.** While this note was being finalised, the fix was committed and merged by other sessions: `6ad559f308` (the detail dialog's operator name) and `4ae379c263` (its UTC offset), merged by `f25176b22f` and `ddd5d7d309`. On `main`, `keelbase-ui/host-patches/0009-operate-log-detail.patch` (tracked) now carries both — `whoText` for the name and `zonedTime` for the time — pinned by `scripts/operate-log-detail-readings.test.mjs`. Re-read in this session: `0009` and `0008` both apply cleanly to the pinned upstream `9bd6a91` in a fresh repo at `core.autocrlf` true **and** false, and the two test files pass **12/12**. **Do not author a second `0009`** — the file exists and is the landing point. Option 2 below is kept only as the wording that would have applied had the fix not landed; the "Recommendation" to fix is now executed, not pending.

**性质.** 2026-11-29 A 线的只读决策件。只回答一件事：操作日志**详情弹窗**缺操作人名（D-2 界面半）与时间不带时区（D-3），在本仓能不能修，还是只能写成已知缺口？本件不改代码、不起栈、不 contact、不提交、不碰 A 线分支 `claude/pensive-hofstadter-73a508`。本文件是唯一产出。

**结论.** **可修。** 详情组件的**源码**不在本仓，但本仓自己的构建增量——`keelbase-ui/host-overlay/` 加 `keelbase-ui/host-patches/*.patch`——正是改它的机关，而且已经通过 `0008-operate-log-readings.patch` 改过同目录的列表页。组件就在拉取下来的检出里：`target/yudao-ui-admin-vue3/src/views/system/operatelog/OperateLogDetail.vue`，本件已读。在这份文件上新加一段补丁（约 15 行）即可同时收掉 D-2 界面半与 D-3。下面仍写出「已知缺口」这条（选项 2）及其确切措辞，以备处置时改选。

**补记（仍 2026-11-29）—— 选项 1 已落地。** 本件定稿期间，修复已被其他会话提交并合入：`6ad559f308`（详情弹窗操作人名）、`4ae379c263`（其 UTC 偏移），合并提交 `f25176b22f` 与 `ddd5d7d309`。`main` 上 `keelbase-ui/host-patches/0009-operate-log-detail.patch`（已跟踪）现同时带着名字（`whoText`）与时区（`zonedTime`），由 `scripts/operate-log-detail-readings.test.mjs` 钉住。本会话复测：`0009` 与 `0008` 在新建仓、`core.autocrlf` 真/假两种下都干净应用到钉住的上游 `9bd6a91`，两份测试文件 **12/12** 通过。**不要再造第二份 `0009`**——文件已在、就是落点。下文选项 2 仅作为「若修复未落地」时可用的措辞保留；「建议修」已执行，不再待办。

---

**English**

## 0. What is actually open

| ID | Observation | Where it lives |
|---|---|---|
| D-2 UI half | The detail dialog's 「操作人名字」 row prints the raw `userName`; when the row carries none it is blank. The list shows 「周敏」 only because a patch gives the list a directory fallback. | `OperateLogDetail.vue:13-15`; list fallback in `0008-operate-log-readings.patch` |
| D-3 | The detail dialog's 「操作时间」 row prints `2026-11-22 09:50:47` with no UTC offset; the list column, the console second-entry panel and the audit-chain cell all carry `UTC±HH:MM`. | `OperateLogDetail.vue:37-39`, `formatDate` default `'YYYY-MM-DD HH:mm:ss'` |

The backend fix `1d734cedd4` (merged `6b24c5cf`) added `@TransMethodResult` to `OperateLogController#getOperateLog`, so `/get` now returns a `userName` on a real stack. **That fix does not reach this dialog.** The dialog never calls `/get`: its `open(data)` (`OperateLogDetail.vue:57-66`) just assigns the row the *list* handed in (`index.vue:114` `@click="openDetail(scope.row)"` → `index.vue:188-190` `openDetail(data) → detailRef.value.open(data)`), and the UI's API module defines no `/get` client at all — only `/page` and `/export-excel` (`src/api/system/operatelog/index.ts:24-30`). So the dialog renders whatever the list row carried — and the list row's `userName` was the null field the reader saw; the list itself looked right only through the patch's directory fallback. The UI half therefore stands on its own regardless of the backend fix.

## 1. Where the admin UI comes from — the evidence

The admin UI is **not** a tracked tree here; it is fetched at build time. From `scripts/build-host-ui.sh`:

- Checkout location and source (`scripts/build-host-ui.sh:79-83`):

    UI_DIR="${KEELBASE_YUDAO_UI:-$REPO_ROOT/target/yudao-ui-admin-vue3}"
    UI_REPO="${KEELBASE_YUDAO_UI_REPO:-https://gitee.com/yudaocode/yudao-ui-admin-vue3.git}"
    UI_REF="${KEELBASE_YUDAO_UI_REF:-9bd6a91286573af70874ebd9c23d73177dd8001d}"

  i.e. Gitee mirror `yudaocode/yudao-ui-admin-vue3`, pinned to commit `9bd6a91…`, cloned into `target/yudao-ui-admin-vue3` (already `.gitignore`d upstream, so nothing tracked changes). The pin is a **commit**, not a branch, because the delta patches are written against that one tree (`:61-75`).

- The delta the build lays over the reset checkout (`scripts/build-host-ui.sh:254-395`, §1b):
  - `keelbase-ui/host-overlay/` — files *added* to the checkout (`:348-367`; e.g. `src/keelbase/sixQuestions.mjs`, `src/keelbase/callerNames.ts`).
  - `keelbase-ui/host-patches/*.patch` — patches *applied* to the checkout (`:369-380`), each checked with `git apply --check` first and failing loudly if it no longer fits.
  - `keelbase-ui/host-removals.txt`, `keelbase-ui/host-vendor-hosts.txt` — paths removed / vendor hosts blanked.

- Eight patches ship (`keelbase-ui/host-patches/0001…0008`). **`0008-operate-log-readings.patch` is the operate-log one**, and its scope is exactly one upstream file — the list page:

    --- a/src/views/system/operatelog/index.vue
    +++ b/src/views/system/operatelog/index.vue
    … `whoText(row)` (userName → directory → 「姓名未记录」/「未记录」)
    … `:formatter="timeFormatter"` where `timeFormatter = zonedTime(value)`
    … `resolveCallerNames(...)` filled after each page load

  It imports `zonedTime` from `@/keelbase/sixQuestions.mjs` and `resolveCallerNames` from `@/keelbase/callerNames` — which proves the overlay modules are on the alias path inside the fetched checkout, so the same imports work from any component there.

- The detail component is a **separate upstream file**, imported by the list (`index.vue:138`, `import OperateLogDetail from './OperateLogDetail.vue'`) and **not** touched by `0008` (the patch's only `diff --git` target is `index.vue`). It exists and was read this session at:

    D:/Rain6fish/KeelBase-Vue-Pro/target/yudao-ui-admin-vue3/src/views/system/operatelog/OperateLogDetail.vue

  Its relevant lines: `:13-15` `{{ detailData.userName }}`; `:37-39` `{{ formatDate(detailData.createTime) }}`; `:47` `import { formatDate } from '@/utils/formatTime'`; `:57-66` the synchronous `open`. `formatDate` defaults to `'YYYY-MM-DD HH:mm:ss'` (`src/utils/formatTime.ts:65-72`) — the exact zone-less shape D-3 observed.

**Reachability, stated plainly.** "The component is not in this repository" is true only about *source ownership*. The mechanism that reaches it — `host-patches/` applied to the fetched tree — *is* in this repository, is what `0008` already uses on the sibling file, and fails loudly if it ever stops fitting. The earlier hand-off (`abc-a-path-fixes-1127.md` §2.3, §3.2) marked the component's internals **未核 / not verified** because at that time there was no checkout to read; the checkout now exists and this note reads it.

## 2. Option 1 — fix it (file-level path)

One new patch over `OperateLogDetail.vue`, folded into `0008` (the A-line report already named the detail-dialog patch its natural landing point) or shipped as a sibling `0009-detail-readings.patch`. Either way it touches only that one file and applies cleanly against the pinned commit, because no existing patch touches it.

**File:** `target/yudao-ui-admin-vue3/src/views/system/operatelog/OperateLogDetail.vue` (in the patch, the path is `src/views/system/operatelog/OperateLogDetail.vue`).

**Minimal diff sketch** (illustrative; the patch is authored against the pinned tree, not typed here):

```diff
 <script lang="ts" setup>
-import { formatDate } from '@/utils/formatTime'
+import { zonedTime } from '@/keelbase/sixQuestions.mjs'
+import { resolveCallerNames } from '@/keelbase/callerNames'
 import * as OperateLogApi from '@/api/system/operatelog'
@@
 const dialogVisible = ref(false)
 const detailLoading = ref(false)
 const detailData = ref({} as OperateLogApi.OperateLogVO)
+const callerName = ref('')
+
+/** The host's joined name first; a row that kept only an id is named through the directory;
+ *  with neither it says so rather than printing the number as a name. Mirrors the list's whoText. */
+/** 宿主联出的名字优先；只记了编号的行由名录译名；两样都没有时明说，不拿编号当名字印。与列表 whoText 同形。 */
+const whoText = () => {
+  if (detailData.value.userName) return detailData.value.userName
+  if (!detailData.value.userId) return '未记录'
+  return callerName.value || '姓名未记录'
+}
@@
 const open = async (data: OperateLogApi.OperateLogVO) => {
   dialogVisible.value = true
   detailLoading.value = true
   try {
     detailData.value = data
+    callerName.value = ''
+    if (!data.userName && data.userId) {
+      const named = await resolveCallerNames([data.userId])
+      const hit = named[String(data.userId)]
+      callerName.value = hit && hit !== String(data.userId) ? hit : ''
+    }
   } finally {
     detailLoading.value = false
   }
 }
```

```diff
       <el-descriptions-item label="操作人名字">
-        {{ detailData.userName }}
+        {{ whoText() }}
       </el-descriptions-item>
@@
       <el-descriptions-item label="操作时间">
-        {{ formatDate(detailData.createTime) }}
+        {{ zonedTime(detailData.createTime) }}
       </el-descriptions-item>
```

**Name source.** Host `userName` first, then the narrow directory `resolveCallerNames` → `GET /admin-api/keelbase/caller-names` (`keelbase-ui/host-overlay/src/keelbase/callerNames.ts:41-73`), which `YudaoCallerDirectory` bounds to people the caller could already meet in a ledger and which grants no new permission. This is the same rule `0008` uses on the list and the console second-entry panel uses (`callerNames.ts:3-21`). Robustness: if `/page`/`/get` already fill `userName`, `whoText` uses it; if not, the directory covers it — correct either way.

**Time.** `zonedTime` (`keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs:46-56`) renders `YYYY-MM-DD HH:mm:ss UTC±HH:MM` in the **viewer's** local zone — the same function the list column, the console panel and the audit-chain cell call, so the detail matches those surfaces for the same viewer. `2026-11-22 09:50:47` +08 becomes `2026-11-22 09:50:47 UTC+08:00`.

**What can be verified without starting a stack (this session's boundary):**
1. `git -C target/yudao-ui-admin-vue3 apply --check <patch>` against the pinned tree — proves the patch fits, the same check the build runs at `scripts/build-host-ui.sh:372-376`.
2. A full `bash scripts/build-host-ui.sh` would print `applied 0008…` (or `0009…`) and exit 0 — i.e. the delta still applies. (Not run here: read-only, no build.)
3. Unit-level: calling `zonedTime('2026-11-22T01:50:47Z')` yields the offset-bearing shape; the list already shows exactly this, so parity is by construction.

**What needs a person:** the visual confirmation — serve the artefact (`node scripts/serve-host-ui.mjs`) against a backend, open 系统管理 → 操作日志 → 详情, and confirm the who row shows the name/「姓名未记录」 and the time carries `UTC±HH:MM`. That needs a running stack, which this read-only note did not start.

## 3. Option 2 — write it down as a known gap

If disposition prefers not to touch the UI now, the exact wording below is written to sit **beside, not replace**, the N5 boundary sentence 「演示可用、不可交付，E3，无 E4」 / "Demo-ready, not deliverable, E3, no E4." It does not weaken that boundary and it does not claim a fix.

**English wording (known-gap row / note):**

> **Known gap — operate-log detail dialog (D-2 UI half, D-3), human-read only.** The host's native operate-log detail dialog prints the row's raw `userName` (blank when the row carries none) and formats its time without a UTC offset. It is not patched. Acceptance readers should read 「谁」 and 「时间」 from the console's second-entry panel, whose cells already match the six questions and carry `UTC±HH:MM`. This changes no machine reading and no boundary: demo-ready, not deliverable, E3, no E4.

**Chinese wording:**

> **已知缺口 —— 操作日志详情弹窗（D-2 界面半、D-3），只影响人读。** 宿主原生的操作日志详情弹窗直接印该行的 `userName`（该行不带名字时为空），时间不带 UTC 偏移，且未打补丁。验收读者的「谁」与「时间」两格请改看控制台第二入口面板——那里的格已与六问同形、并带 `UTC±HH:MM`。这不改变任何机器读数，也不改变边界：演示可用、不可交付，E3，无 E4。

**Placement.** The N5 record's §K defect note (or the acceptance record's known-gap row) carries the sentence; the week-plan delivery-line row or the Vue-Pro roadmap's known-issue row points at it (`weekclose-next-1130.md` §5.10 落点). It must not remove or reword the boundary sentence; it stands as an addendum to D-2/D-3 in `a-line-status-1129.md` §3.

## 4. Costs and risks

| | Option 1 — fix | Option 2 — known gap |
|---|---|---|
| Cost | One patch hunk (≈15 lines) over one fetched file; a build + a person's visual check; no backend change, no contract field | Zero code; one dated sentence in two places |
| Risk | Low: touches only the dialog, mirrors `0008`; the build's `apply --check` catches drift. The one coordination point is the A-line branch (below). Falsified if the patch stops applying when the pin is raised, or if `resolveCallerNames` is unavailable to the detail — both fail loudly at build | Leaves a human-read inconsistency on one of the two acceptance entry points; acceptance readers must know to use the console panel instead. Falsified if a reader reports the blank name / zone-less time as a new defect, or if the week plan already lists the dialog as an acceptance surface |
| Boundary | No change to N5's 「演示可用、不可交付，E3，无 E4」 | No change either; the wording above is an addendum |

**Coordination with the A-line branch (D-2b).** `claude/pensive-hofstadter-73a508` (tip `ca8a2bc8ec`) carries a *detail-dialog operator-name* change plus a second-entry `账号 #1` rewrite; it is unpushed, unmerged, and worked by another session — this note does not touch it. If Option 1 is chosen, do it as the in-repo patch on `main`; if P11 later merges the branch, prefer the branch's detail change over a duplicate patch (they edit the same lines) and keep the console `#1`/`#9901` exactly as ruled on 11-28. The two must not both land as separate edits to `OperateLogDetail.vue`.

## 5. Recommendation

**Take Option 1 (fix).** It is a small, self-contained patch that mirrors work already shipped (`0008`), needs no backend or contract change, removes a human-read inconsistency on an acceptance surface rather than documenting around it, and is verifiable up to "applies cleanly + formatted strings match the other surfaces" without starting a stack. Reserve Option 2 only if this cycle deliberately declines to touch the UI — in that case the wording in §3 is ready to paste, and the boundary sentence is unaffected either way.

## 6. Boundary of this session

Read-only: no code changed, no branch created or touched, nothing committed or pushed, nobody contacted, no stack started. The only file written is this one. The A-line branch `claude/pensive-hofstadter-73a508` was not checked out, diffed or modified; its content is taken from `weekclose-next-1130.md` §5.6.

---

**中文**

## 〇、到底开着什么

| ID | 观察 | 落点 |
|---|---|---|
| D-2 界面半 | 详情弹窗「操作人名字」直接印 `userName`；该行不带名字时就是空。列表能显示「周敏」，只因补丁给列表加了名录回落。 | `OperateLogDetail.vue:13-15`；列表回落见 `0008-operate-log-readings.patch` |
| D-3 | 详情弹窗「操作时间」印 `2026-11-22 09:50:47`，无 UTC 偏移；列表列、控制台第二入口面板、审计链那一格都带 `UTC±HH:MM`。 | `OperateLogDetail.vue:37-39`，`formatDate` 默认 `'YYYY-MM-DD HH:mm:ss'` |

后端修复 `1d734cedd4`（并入 `6b24c5cf`）给 `OperateLogController#getOperateLog` 补了 `@TransMethodResult`，真栈上 `/get` 现在会返回 `userName`。**但这条修复到不了这个弹窗。** 弹窗从不调 `/get`：它的 `open(data)`（`OperateLogDetail.vue:57-66`）只是把**列表**递进来的那一行赋给 `detailData`（`index.vue:114` `@click="openDetail(scope.row)"` → `index.vue:188-190` `openDetail(data) → detailRef.value.open(data)`），而 UI 的 API 模块根本没有 `/get` 客户端——只有 `/page` 与 `/export-excel`（`src/api/system/operatelog/index.ts:24-30`）。于是弹窗渲染的就是列表行带的东西；而列表行的 `userName` 正是读者看到的那处 null，列表本身看着正常，只因补丁的名录回落。故界面半独立于后端修复成立。

## 一、管理端 UI 从哪来 —— 证据

管理端 UI **不是**本仓跟踪的树，而是构建时拉取。出自 `scripts/build-host-ui.sh`：

- 检出位置与来源（`scripts/build-host-ui.sh:79-83`）：

    UI_DIR="${KEELBASE_YUDAO_UI:-$REPO_ROOT/target/yudao-ui-admin-vue3}"
    UI_REPO="${KEELBASE_YUDAO_UI_REPO:-https://gitee.com/yudaocode/yudao-ui-admin-vue3.git}"
    UI_REF="${KEELBASE_YUDAO_UI_REF:-9bd6a91286573af70874ebd9c23d73177dd8001d}"

  即 Gitee 镜像 `yudaocode/yudao-ui-admin-vue3`，钉在提交 `9bd6a91…`，克隆进 `target/yudao-ui-admin-vue3`（上游 `.gitignore` 已忽略，故不改任何受跟踪文件）。钉的是**提交**不是分支，因为增量补丁是针对那一棵树写的（`:61-75`）。

- 构建铺在复位后检出上的增量（`scripts/build-host-ui.sh:254-395`，§1b）：
  - `keelbase-ui/host-overlay/` —— **新增**文件到检出（`:348-367`；如 `src/keelbase/sixQuestions.mjs`、`src/keelbase/callerNames.ts`）。
  - `keelbase-ui/host-patches/*.patch` —— **打**到检出上的补丁（`:369-380`），每份先 `git apply --check`，贴不上就响亮失败。
  - `keelbase-ui/host-removals.txt`、`keelbase-ui/host-vendor-hosts.txt` —— 删除路径 / 清空厂商主机。

- 共八份补丁（`keelbase-ui/host-patches/0001…0008`）。**`0008-operate-log-readings.patch` 就是操作日志那份**，作用范围恰好一个上游文件——列表页：

    --- a/src/views/system/operatelog/index.vue
    +++ b/src/views/system/operatelog/index.vue
    … `whoText(row)`（userName → 名录 → 「姓名未记录」/「未记录」）
    … `:formatter="timeFormatter"`，其中 `timeFormatter = zonedTime(value)`
    … 每页加载后填 `resolveCallerNames(...)`

  它从 `@/keelbase/sixQuestions.mjs` 导入 `zonedTime`、从 `@/keelbase/callerNames` 导入 `resolveCallerNames`——这证明覆盖模块在检出里处于别名路径上，故同目录组件用同样的导入也能成立。

- 详情组件是**另一个上游文件**，由列表引入（`index.vue:138`，`import OperateLogDetail from './OperateLogDetail.vue'`），**未**被 `0008` 触碰（该补丁唯一的 `diff --git` 目标就是 `index.vue`）。它存在、本会话已读，在：

    D:/Rain6fish/KeelBase-Vue-Pro/target/yudao-ui-admin-vue3/src/views/system/operatelog/OperateLogDetail.vue

  相关行：`:13-15` `{{ detailData.userName }}`；`:37-39` `{{ formatDate(detailData.createTime) }}`；`:47` `import { formatDate } from '@/utils/formatTime'`；`:57-66` 同步的 `open`。`formatDate` 默认 `'YYYY-MM-DD HH:mm:ss'`（`src/utils/formatTime.ts:65-72`）——正是 D-3 观察到的无时区形状。

**可达性，直说。**「组件不在本仓」只说对了**源码归属**。能改到它的机关——`host-patches/` 打在拉取的树上——**就在本仓**，正是 `0008` 已在隔壁文件上用的机关，且一旦贴不上会响亮失败。早先的交接件（`abc-a-path-fixes-1127.md` §2.3、§3.2）把组件内部标 **未核**，是因为当时没有检出可读；现在检出在，本件已读。

## 二、选项 1 —— 修（文件级路径）

在 `OperateLogDetail.vue` 上新加一段补丁，折进 `0008`（A 线报告本就把详情弹窗补丁点名为它自然的落点），或另出同级 `0009-detail-readings.patch`。两种都只碰这一个文件，且因现有补丁都不碰它，对钉住的提交能干净应用。

**文件：** `target/yudao-ui-admin-vue3/src/views/system/operatelog/OperateLogDetail.vue`（补丁里的路径写 `src/views/system/operatelog/OperateLogDetail.vue`）。

**最小 diff 草图**（示意；补丁针对钉住的树写，不在此处直接落地）：

```diff
 <script lang="ts" setup>
-import { formatDate } from '@/utils/formatTime'
+import { zonedTime } from '@/keelbase/sixQuestions.mjs'
+import { resolveCallerNames } from '@/keelbase/callerNames'
 import * as OperateLogApi from '@/api/system/operatelog'
@@
 const dialogVisible = ref(false)
 const detailLoading = ref(false)
 const detailData = ref({} as OperateLogApi.OperateLogVO)
+const callerName = ref('')
+
+/** 宿主联出的名字优先；只记了编号的行由名录译名；两样都没有时明说，不拿编号当名字印。与列表 whoText 同形。 */
+const whoText = () => {
+  if (detailData.value.userName) return detailData.value.userName
+  if (!detailData.value.userId) return '未记录'
+  return callerName.value || '姓名未记录'
+}
@@
 const open = async (data: OperateLogApi.OperateLogVO) => {
   dialogVisible.value = true
   detailLoading.value = true
   try {
     detailData.value = data
+    callerName.value = ''
+    if (!data.userName && data.userId) {
+      const named = await resolveCallerNames([data.userId])
+      const hit = named[String(data.userId)]
+      callerName.value = hit && hit !== String(data.userId) ? hit : ''
+    }
   } finally {
     detailLoading.value = false
   }
 }
```

```diff
       <el-descriptions-item label="操作人名字">
-        {{ detailData.userName }}
+        {{ whoText() }}
       </el-descriptions-item>
@@
       <el-descriptions-item label="操作时间">
-        {{ formatDate(detailData.createTime) }}
+        {{ zonedTime(detailData.createTime) }}
       </el-descriptions-item>
```

**名字来源。** 先取宿主 `userName`，再走窄名录 `resolveCallerNames` → `GET /admin-api/keelbase/caller-names`（`keelbase-ui/host-overlay/src/keelbase/callerNames.ts:41-73`），由 `YudaoCallerDirectory` 裁到「这个调用方本来就能在台账里遇到的人」，不新增授予。这与 `0008` 在列表上、控制台第二入口面板所用的规则同一条（`callerNames.ts:3-21`）。稳健性：`/page`/`/get` 若已填 `userName`，`whoText` 直接用；若没填，名录兜住——两种都对。

**时间。** `zonedTime`（`keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs:46-56`）按**读者**本地时区渲染 `YYYY-MM-DD HH:mm:ss UTC±HH:MM`——与列表列、控制台面板、审计链那一格调的是同一个函数，故同一读者看到的详情与那几处一致。`2026-11-22 09:50:47` +08 变为 `2026-11-22 09:50:47 UTC+08:00`。

**不起栈能验到哪一步（本会话边界）：**
1. `git -C target/yudao-ui-admin-vue3 apply --check <patch>` 对钉住的树——证明补丁贴得上，与构建在 `scripts/build-host-ui.sh:372-376` 跑的是同一道检查。
2. 一次完整 `bash scripts/build-host-ui.sh` 会打印 `applied 0008…`（或 `0009…`）并 exit 0——即增量仍能应用。（本件不跑：只读、不构建。）
3. 单元级：调 `zonedTime('2026-11-22T01:50:47Z')` 得带偏移的形状；列表已显示同一形状，故一致是按构造成立。

**需要人做：** 视觉确认——`node scripts/serve-host-ui.mjs` 起产物对后端，打开 系统管理 → 操作日志 → 详情，确认「谁」行显示名字/「姓名未记录」、时间带 `UTC±HH:MM`。那要一个起着的栈，本只读件没有起栈。

## 三、选项 2 —— 写成已知缺口

若处置上决定暂不动 UI，下面措辞刻意与 N5 边界句「演示可用、不可交付，E3，无 E4」**并存、不取代**。它不削弱那条边界，也不声称已修。

**英文措辞（已知缺口行 / 注）：**

> **Known gap — operate-log detail dialog (D-2 UI half, D-3), human-read only.** The host's native operate-log detail dialog prints the row's raw `userName` (blank when the row carries none) and formats its time without a UTC offset. It is not patched. Acceptance readers should read 「谁」 and 「时间」 from the console's second-entry panel, whose cells already match the six questions and carry `UTC±HH:MM`. This changes no machine reading and no boundary: demo-ready, not deliverable, E3, no E4.

**中文措辞：**

> **已知缺口 —— 操作日志详情弹窗（D-2 界面半、D-3），只影响人读。** 宿主原生的操作日志详情弹窗直接印该行的 `userName`（该行不带名字时为空），时间不带 UTC 偏移，且未打补丁。验收读者的「谁」与「时间」两格请改看控制台第二入口面板——那里的格已与六问同形、并带 `UTC±HH:MM`。这不改变任何机器读数，也不改变边界：演示可用、不可交付，E3，无 E4。

**落点。** N5 记录 §K 的缺陷注（或验收记录的已知缺口行）承载这句；周计划交付线一行或 Vue-Pro roadmap 的已知问题行指向它（`weekclose-next-1130.md` §5.10 落点）。它不得删改边界句，作为 `a-line-status-1129.md` §3 里 D-2/D-3 的补注并列。

## 四、成本与风险

| | 选项 1 —— 修 | 选项 2 —— 已知缺口 |
|---|---|---|
| 成本 | 一个补丁段（约 15 行）打在一个拉取文件上；一次构建 + 一次人工目验；不动后端、不动契约字段 | 零代码；两处各一句带日期的话 |
| 风险 | 低：只碰详情弹窗、与 `0008` 同形；构建的 `apply --check` 会抓漂移。唯一协调点是 A 线分支（见下）。可证伪：抬钉时补丁贴不上，或详情拿不到 `resolveCallerNames`——两者在构建期都响亮失败 | 在两个验收入口之一留一处人读不一致；验收读者须知道改看控制台面板。可证伪：读者把缺名/无时区当新缺陷重报，或周计划已把详情列为验收面 |
| 边界 | 不改 N5「演示可用、不可交付，E3，无 E4」 | 同样不改；上面那句是补注 |

**与 A 线分支（D-2b）的协调。** `claude/pensive-hofstadter-73a508`（tip `ca8a2bc8ec`）带着**详情弹窗操作人名**改动加第二入口 `账号 #1` 改写；未推送、未合入，且另有会话在盘——本件不碰它。若选选项 1，就作为本仓补丁落在 `main`；若 P11 日后合入该分支，详情改动优先用分支那份、不要重复打补丁（两者改同一批行），并让控制台 `#1`/`#9901` 严格按 11-28 裁定原样。两者不得各自落成对 `OperateLogDetail.vue` 的两笔独立修改。

## 五、建议

**取选项 1（修）。** 它是一处小、自洽的补丁，照搬已经发出的做法（`0008`），不动后端、不动契约，把验收面上的一处人读不一致消掉而不是绕着它写文档，且不起栈就能验到「贴得上 + 格式串与其它面一致」。只有当本周期刻意不动 UI 时才退回选项 2——那种情况下 §3 的措辞可直接粘贴，边界句两种选择下都原样不动。

## 六、本会话边界

只读：未改代码、未建或碰分支、未提交未推送、未 contact、未起栈。唯一写入的文件是本件。A 线分支 `claude/pensive-hofstadter-73a508` 未被检出、未 diff、未修改；其内容取自 `weekclose-next-1130.md` §5.6。

---

*Read-only output of the 2026-11-29 U-3 UI-half decision session. — 2026-11-29 U-3 界面半决策会话的只读产出。*
