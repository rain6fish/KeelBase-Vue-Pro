# A-line remaining-items status, 2026-11-29 — and the scorer's one-page sheet for N5 criterion 5 / A 线剩余项状态页（2026-11-29）—— 附 N5 判据 5 判分人一页表

**Nature.** Read-only status page for the 2026-11-29 close-out's A-line (acceptance first). It states what is settled, what is still open, and who must act. It makes no ruling, changes no criterion or record, starts no session, contacts nobody, and commits nothing.

**Boundary.** Nothing in the week plan, the decision index, the claim table, the N5 record or any evidence file was changed. This file is the only output. Every fact below names its source; readings taken from a repository in this session name the commit or file and line; facts taken from a hand-off file keep that file's own time point.

**Deliberately not written.** "Acceptance passed" without the boundary; "E4"; "evidence complete"; "zero help"; "independent human approval".

**性质。** 2026-11-29 收口周会 A 线（验收优先）的只读状态页。写明已经结了什么、还开着什么、必须由谁做。不作裁定、不改判据与记录、不跑场次、不 contact 任何人、不提交。

**边界。** 未改周计划、决定索引、认领表、N5 记录与任何证据文件。本文件是唯一产出。下文每条事实都注明出处；本会话从仓库取的读数写明提交或文件:行；取自交接件的保留该件自己的时点。

**刻意不写。** 不带边界的「验收通过」；「E4」；「证据齐全」；「零求助」；「独立真人批准」。

---

**English**

## 0. One-screen status

Record layer: the 2026-11-25 session is **recorded as passed by the user's 2026-11-25 ruling**; the evidence ceiling is **E3**, no E4. Evidence layer: criteria 1/2/3 have checkable readings each with a qualification, **criterion 4 is unsupported**, and **criterion 5's two cells are unsigned**. The acceptance-path defects the session exposed are now mostly closed in code; what remains is either a person's signature or a disposition decision.

| # | Item | State at 2026-11-29 | Where |
|---|---|---|---|
| 1 | Criterion 5, the two "what changed to" cells | **Unsigned.** 11-27 ruling D1 = A: the chair kept the status quo and did not substitute for the scorer. The ruling line is blank. | `handoff/cto-1128-decisions-1126.md` D1; this file §1, §6 |
| 2 | Criterion 4 (zero help / screenshots / signed record) | **Unsupported; E3 ceiling; no E4.** The second session was ruled **not to be held** (D6 = B, 11-27). Items ruled "not to be filled" stay on file as such. | `handoff/n5-verdict-1126.md` §6; `handoff/cto-1128-decisions-1126.md` D6 |
| 3 | Defect D-1: six-question change cell named every no-before write "a new record" | **Fixed and merged.** The cell now names the action the tool declares. | `22e9c20d88`, merged `78a3e4daa8`; `keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs:135-140` |
| 4 | Defect D-2: operate-log detail shows no operator name (U-3) | **Fixed and merged.** Backend `@TransMethodResult` on `/get` (`1d734cedd4`); the UI half now names the operator in the detail dialog (`whoText`: host `userName` first, then the narrow directory), patch `0009`, merged `f25176b22f`; the zoned-time half of the same patch merged in `4ae379c263` (merge `ddd5d7d309`). The real-stack reading is the one in the commit bodies — this verification session did not re-run it. | `1d734cedd4` merged `6b24c5cf`; `6ad559f308` merged `f25176b22f`; `4ae379c263` merged `ddd5d7d309`; `keelbase-ui/host-patches/0009-operate-log-detail.patch` |
| 5 | Defect D-3: detail dialog's time has no zone | **Fixed and merged 2026-11-29** (`4ae379c263`, merge `ddd5d7d309`); the dialog now renders through `zonedTime`. A request to register it as a known gap arrived after the merge — see the D-3 note in §3. | `handoff/a-detail-ui-half-1129.md`; `handoff/weekclose-next-1130.md` §5.10 |
| 6 | Defect D-4: second entry is "related, not linked" | **By design; stated limit**, not a defect to close in this line. | `handoff/abc-a-path-fixes-1127.md` §3.1 |
| 7 | Console internal ids `#1` / `#9901` | **Kept as ruled on 11-28**; the second entry's rewrite (`账号 #`, now on merged `main`) keeps the number and leaves the console ids as they are. | `handoff/weekclose-next-1130.md` §5.6; this file §3 |
| 8 | Outward wording (Q6) | **Landed on `main`, unpushed.** The boundary sentence is now on three outward pairs: top-level READMEs, the docs-site host page and the demo2 deployment README (`2bb22995e7`, 6 files). The two Q6 docs pages do not exist on `main` and were not created. The week-plan Q6 row still has no result block. | `q6-outward-main` session; commit `2bb22995e7` |
| 9 | Q12 twelve-cell regression | **Ran green** on a real stack: 12/12 cells, `/audit/verify` valid, second entry consistent on object / time / who. | `2026-11-28-下周开发计划.md` Q12 result; `q12-audit-reader-1128.md` |

**What is left for a person.** One item: the scorer's signature on criterion 5 (§1, §6). The A-line branch's disposition now carries its dated record (`handoff/a-line-branch-record-1129.md`, §3 D-2b): merged into `main` as `f25176b22f` and `ddd5d7d309`, pushed, and the branch deleted on 2026-11-29. The detail dialog's UI half (D-2) and its zoned time (D-3) are fixed and merged (§3). Everything else is either settled in code or closed by a 11-27 ruling.

## 1. Criterion 5 — the two cells are still unsigned

**What was read.** The reader's record has 12 cells (six questions × objects A and B). Ten carry a business answer. The two "what changed to" cells (A4 / B4) have the reader's verbatim copy of the product's fixed sentence — 「新建：没有改前，而这次写本身也没有记下字段值」 — and the reader's own word-nature mark **「空（具体改动没记）」**. Source: `KeelBase-Private/notes/审计读者/N5-场次记录-2026-11-25.md` §E/F; `handoff/n5-verdict-1126.md` §7.

**The conflict in the answer key.** Two rules bear on the same cell and point opposite ways:

- **§2 / §3 (cell-specific).** The row for 「改成什么」 lists this exact sentence as the **成立** shape — "原句照录 = 成立" — and writes the not-recorded trigger as "空格 / `—`". Source: `D:/Rain6fish/handoff/n5-pack-1121/answer-key.md:97` (object A) and `:114` (object B).
- **§7 (general, one-vote veto).** "出现 `未记录` / `没有记下` / `—` ⇒ 未达成"; "空白格按「空」处理，**不是通过**"; "判据 5 是一票否决". Source: same file `:199-208`.

Because the product's own sentence contains 「没有记下」, the §7 literal reading trips even when the reader copies it verbatim — which is why a cell-by-cell ruling is the only way to close it. The verdict package states the same: §2 is the cell's exclusive rule, §7 is the general rule; a grader normally applies the specific rule first, but this reader also self-marked "empty" and said in §5 she could not answer the cell. Source: `handoff/n5-verdict-1126.md` §7.3.

**What 11-27 did.** Decision D1 was ruled **A**: keep the status quo until the scorer signs; the chair explicitly did not substitute for the scorer. The record layer keeps "recorded as passed" beside the evidence layer's "criterion 5 undetermined". **A is not a scorer ruling.** Source: `handoff/cto-1128-decisions-1126.md` D1, "Ruling received (11-27)" and the blank ruling line.

**The two conclusions and their consequences.** These are the sheet's own two options B and C; neither is a recommendation here.

| Conclusion | What it establishes | What it does not change |
|---|---|---|
| **B — the two cells count as business answers** | Criterion 5 is **established** (the verbatim copy satisfies the cell-specific rule §2/§3). | Criterion 4 remains unsupported; the five criteria are still incomplete; the ceiling stays E3; no acceptance claim follows. Falsified if the product's fixed sentence for "new" changes, or if the ruling is treated as established without the scorer's signature. |
| **C — the two cells count as unrecorded** | Criterion 5 is **not established** (undetermined), on the §7 general rule. | The top line is unchanged — criterion 4 is already unsupported. "Recorded as passed" coexists with "criterion 5 not established". Falsified if the scorer finds §2 is the exclusive rule for that cell and the verbatim copy satisfies it. |

Source for both consequence columns: `handoff/cto-1128-decisions-1126.md` D1 options table.

**Not ruled.** If the scorer does not sign, the packet's question stands: "recorded as passed" and "criterion 5 undetermined" coexist long-term; "N5 passed" stays at the ruling layer and cannot support any external or delivery claim.

## 2. Criterion 4 — no evidence, E3 ceiling, second session closed

The criterion asks for zero help, a recording, screenshots and file hashes. What exists and what does not:

- **Zero-help log:** absent. The record's question log is "待补"; the transcript never mentions a question. Only the host's per-question log plus a signed declaration could carry it, and the user ruled on 11-25 not to fill it.
- **Screenshots:** absent from the session directory. The 16 PNGs in `n5-gate-preflight-1125-1230/` are a 12:32–12:33 pre-flight run, not reader screenshots.
- **Signed record:** absent. The record's §J signature blocks are blank and say they must not be signed by anyone else.
- **Session start/end:** absent. The machine brackets the recorded activity at about 13:40:41–13:46:34, and the recording is 5:49, video-only.
- **Hashes:** present (`SHA256SUMS`, 7 files, `sha256sum -c` all OK).

Source: `handoff/n5-evidence-close-1126.md` §1–§3; `handoff/n5-verdict-1126.md` §6.

**Ceiling.** E3, no E4 — the second approver is seed account `#9901`「李静」, not a traceable person; a re-run cannot lift that ceiling. **Second session:** ruled **not to be held** on 11-27 (D6 = B); the E3 boundary is kept for internal use and reopens only if a delivery, public or contract claim actually needs zero-help or in-window readings. Sources: `handoff/cto-1128-decisions-1126.md` D6; memory `n5-second-session-ruling`.

## 3. Acceptance-path defects, item by item

| ID | Defect (from N5 §K / the 11-27 report) | State at 2026-11-29 | Evidence |
|---|---|---|---|
| **D-1** | Six-question 「改成什么」 wrote `escalate_customer` as 「新建」, contradicting the list's 「升级客户到会审」 | **Fixed, merged.** The no-before branch now prefixes the tool's own declared reader name; object B reads 「升级客户到会审 · 没有改前，而这次写本身也没有记下字段值」. A genuine create reads 「新建客户 · …」; an unnamed tool gets no invented action. | `22e9c20d88`, merge `78a3e4daa8` (both ancestors of `main` @ `b9e8742aab`); `keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs:129-141`; regression test `scripts/yd42-six-questions.test.mjs`; readings 46/46 and 156/156 in `handoff/abc-a-path-fixes-1127.md` §1.4 |
| **D-2** | Operate-log **detail** shows no operator name (`userName=null`; list shows 「周敏」) | **Backend fixed, verified on a real stack.** `getOperateLog` got `@TransMethodResult`, mirroring `/page` and `/export-excel`; `/get` now returns `{"userId":9001,"userName":"走查读者","subType":"更新客户"}` and `/page` is unchanged. **UI half fixed and merged:** the detail dialog now renders `whoText` (host `userName` first, then the narrow directory), patch `0009`, merged `f25176b22f`. The dialog reads the list row and never calls `/get`, so the UI change is independent of the backend fix. The zoned-time half of the same patch merged in `4ae379c263` (merge `ddd5d7d309`); the real-stack reading is the one recorded in the commit bodies, and this verification session did not re-run it — it re-ran the two reading tests, 6/6 each. CI: the push carrying both halves (`d9c5bb3ddc`) passed all 14 checks (`46228037903`, `46228037888`). | `1d734cedd4` merge `6b24c5cf`; `6ad559f308` merge `f25176b22f`; `4ae379c263` merge `ddd5d7d309`; `keelbase-ui/host-patches/0009-operate-log-detail.patch`; `scripts/operate-log-detail-readings.test.mjs`, `scripts/operate-log-readings.test.mjs` |
| **D-2b** | A-line branch carrying the UI-side fix (operator name prefers host `userName`, then a narrow directory; second-entry `#1` → `账号 #1`) | **Merged into `main`, pushed, and the branch deleted (2026-11-29).** The merge landed at `f25176b22f` (2026-11-29 11:24), and `ddd5d7d309` merged the zoned-time commit on top (13:05). The branch's two changes — the detail dialog's operator name and the second entry's `账号 #{{ row.userId }}` label — are now on `main`; the console `#1` / `#9901` are untouched. The branch `claude/pensive-hofstadter-73a508` (tip `4ae379c263`) was deleted on 2026-11-29 — the local branch, the worktree registration and both remotes' `refs/heads` are gone (`git branch --list` and `git worktree list` print nothing, `git ls-remote` on `origin` and `gitee` returns nothing; re-checked 2026-11-30) — and both remotes' `main` is `d9c5bb3ddc`, equal to local `main`. The dated record is `handoff/a-line-branch-record-1129.md`, which also logs the deletion. | `handoff/a-line-branch-record-1129.md`; `handoff/a-line-branch-disposition-1129.md`; merges `f25176b22f`, `ddd5d7d309`; branch `claude/pensive-hofstadter-73a508` deleted (was `4ae379c263`), no ref left on `origin` or `gitee` |
| **D-3** | Detail dialog's time renders without a UTC offset (`2026-11-22 09:50:47`) | **Fixed and merged 2026-11-29.** `4ae379c263` extends patch `0009` so the dialog renders its time through `zonedTime`, like the list column, the console's second-entry panel and the audit chain; merged as `ddd5d7d309`, verified on a real stack ("2026-11-22 09:50:47 UTC+08:00"), reading tests 6/6. **Note:** the user asked on 2026-11-29 to register D-3 as a known gap, but the fix had already been merged at 13:05, before that request was recorded; the code state is fixed, and withdrawing it would be a separate ruling. | `handoff/a-detail-ui-half-1129.md`; `handoff/weekclose-next-1130.md` §5.10 |
| **D-4** | Second entry is 「相关、非硬链接」 — correlation by object id + time, no shared operation id | **By design; stated limit.** Every `traceId` in that table is empty; the page prints the limit itself. A hard link would need a host service / `@LogRecord` change and possibly a contract field — outside A-2's stop condition. Keep as a stated limit, not a defect to close here. | `handoff/abc-a-path-fixes-1127.md` §3.1; `answer-key.md` §5.2 point 3 |
| **D-5** | Console shows internal ids `#1` / `#9901` | **Kept as ruled on 11-28.** The six-question shape and criterion 1 item 3 depend on them; the A-line branch's `账号 #` rewrite is second-entry only and is now on merged `main`. | `handoff/weekclose-next-1130.md` §5.6; `handoff/abc-a-path-fixes-1127.md` §1 |

**Twelve-cell regression (Q12, 2026-11-28).** A one-off real stack ran `block` / `approve` / `decision` at 6/6 cells each, `/audit/verify` valid (checked=9), the second entry consistent on object / time / who, and an export round-trip (R5/R6/R8 PASS, R7 rejects internal names, exit 0). The update case carries before/after fields. The two gate modes' fourth cell still has no fields — a declared product boundary, unchanged by D-1. Sources: `2026-11-28-下周开发计划.md` Q12 result; `q12-audit-reader-1128.md`.

## 4. Outward wording (Q6) against the record layer

**Wording.** Identical. The record layer and the Q6 patch both use exactly「演示可用、不可交付，E3，无 E4」. Record layer: `N5-场次记录-2026-11-25.md` header note and §G supplementary note; `2026-11-28-下周开发计划.md` N5 row ("E3, no E4"); the decision sheet's D1. The Q6 session applied the same sentence to four outward surfaces and found no other outward claim to patch.

**Landing.** Now on `main`, unpushed. The original Q6 commits (`89a87c19` / `c7077f73`) never existed in this checkout, so the `q6-outward-main` session re-created the same sentence on today's `main` and committed it as `2bb22995e7` (parent `f55ace9585`, 6 files, 30 lines, not pushed): the two top-level READMEs, `keelbase-docs/KEELBASE-HOST.md` + `.zh-CN.md`, and `deploy/demo-ecs/README.md` + `.zh-CN.md`. The English sentence was then aligned to the decision sheet's comma form (“Demo-ready, not deliverable, E3, no E4.”) in all six files (`05a2ef8434`). No other outward face on `main` carries a delivery claim; `docs/manual/demo-live.md` / `docs/enterprise-readiness.md` do not exist on `main` and were not created. Q3's README changes are not in `main` and do not overlap. The week plan's Q6 row (due 12-03) still has no result block — that text is still the plan owner's to write.

Source: Q6 note `C:/Users/6fish/AppData/Local/Claude-3p/side-session-notes/local_5fb56645-6322-45cc-af01-01afa7424f8e/q6-n5-boundary-1128.md`; commit `2bb22995e7`; `q6-outward-main` session report.

## 5. Conclusion — what is settled and what a person must do

**Settled (no further A-line action).**

1. D-1 fixed and merged (`22e9c20d88`), with the regression test and the 156/156 reading.
2. U-3's backend fixed and verified on a real stack (`1d734cedd4`, merge `6b24c5cf`); the detail dialog's UI half (D-2) and its zoned time (D-3) fixed and merged as patch `0009` (`6ad559f308` name, `4ae379c263` zone; merges `f25176b22f`, `ddd5d7d309`).
3. Q12's twelve-cell regression, `/audit/verify` valid and the second-entry three-way match on a real stack.
4. Second session ruled not to be held; E3 boundary kept, no E4.
5. The boundary's four sentences written into the week-plan N5 row and the claim table (`677acec5`, `30c1af96`, per the decision sheet's D1 update).
6. Q6's outward wording landed on `main` as `2bb22995e7` (unpushed): three outward pairs; the two absent docs pages were deliberately not created.

**Must be done by a person.**

1. **The scorer signs criterion 5's two cells** (§1; ruling line in §6). This is the only act that can close criterion 5; no session may substitute for it.

The A-line branch's disposition is now recorded — `handoff/a-line-branch-record-1129.md` (§3, D-2b): merged into `main` as `f25176b22f` and `ddd5d7d309`, pushed, and the branch deleted on 2026-11-29 — no `claude/pensive-hofstadter-73a508` ref remains locally, in a worktree, or on `origin` / `gitee`.

**Adjacent, not A-line.** Signing the decision sheet's D1–D8 register is a user act recorded separately (`handoff/weekclose-next-1130.md` §5.8); it does not change this page's counts.

## 6. Scorer's one-page sheet (blank checkboxes only)

This section carries no mark, no recommendation and no default. Only the scorer signs.

**Scorer:** ____________________  **Date:** ____________

**Criterion 5 — object A, cell A4 「改成什么」** (reader's verbatim copy + self-marked 「空（具体改动没记）」):

- ☐ Established (answer key §2, cell-specific rule: verbatim copy)
- ☐ Not established (answer key §7, general rule: `没有记下` / reader-marked empty)

**Criterion 5 — object B, cell B4 「改成什么」** (same copy and self-mark):

- ☐ Established (answer key §3, cell-specific rule: verbatim copy)
- ☐ Not established (answer key §7, general rule: `没有记下` / reader-marked empty)

**Criterion 5 — overall:**

- ☐ Established
- ☐ Not established (undetermined)

**Ruling:** ☐ A ☐ B ☐ C  **Signed / date:** ____________________

---

**中文**

## 〇、一屏状态

记录层：2026-11-25 场次**按用户 2026-11-25 裁定记为通过**；证据上限 **E3**，无 E4。证据层：判据 1/2/3 各有可核读数且各带限定，**判据 4 无证**，**判据 5 的两格未签**。场次暴露的验收路径缺陷大多已在代码里收口；剩下的要么是人的签字，要么是一个处置决定。

| # | 项 | 2026-11-29 状态 | 出处 |
|---|---|---|---|
| 1 | 判据 5 的两个「改成什么」格 | **未签。** 11-27 裁 D1 = A：主持人维持现状、不代判分人裁；裁定行空白。 | `handoff/cto-1128-decisions-1126.md` D1；本件 §1、§6 |
| 2 | 判据 4（零求助 / 截图 / 签名件） | **无证；上限 E3；无 E4。** 第二场已裁**不办**（D6 = B，11-27）。已裁不补的各项留档即可。 | `handoff/n5-verdict-1126.md` §6；`handoff/cto-1128-decisions-1126.md` D6 |
| 3 | 缺陷 D-1：六问「改成什么」把所有无改前的写都叫「新建」 | **已修、已并入。** 该格现在说工具自己声明的动作。 | `22e9c20d88`，并入 `78a3e4daa8`；`keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs:135-140` |
| 4 | 缺陷 D-2：操作日志详情不显示操作人名（U-3） | **已修、已并入。** 后端 `/get` 补 `@TransMethodResult`（`1d734cedd4`）；界面半由详情弹窗用 `whoText`（先宿主 `userName`、再窄名录）补名，补丁 `0009`，名字半并入 `f25176b22f`，同一补丁的时区半并入 `4ae379c263`（并入 `ddd5d7d309`）。真栈读数为提交正文所记，本核验会话未复跑。 | `1d734cedd4` 并入 `6b24c5cf`；`6ad559f308` 并入 `f25176b22f`；`4ae379c263` 并入 `ddd5d7d309`；`keelbase-ui/host-patches/0009-operate-log-detail.patch` |
| 5 | 缺陷 D-3：详情弹窗时间不带时区 | **2026-11-29 已修并合入**（`4ae379c263`，merge `ddd5d7d309`）；弹窗改走 `zonedTime`。登记为已知缺口的请求在合并之后才到 —— 见 §3 的 D-3 注。 | `handoff/a-detail-ui-half-1129.md`；`handoff/weekclose-next-1130.md` §5.10 |
| 6 | 缺陷 D-4：第二入口只「相关」不硬链接 | **设计如此；已写成明示限度**，不在本线当缺陷收口。 | `handoff/abc-a-path-fixes-1127.md` §3.1 |
| 7 | 控制台内部编号 `#1` / `#9901` | **按 11-28 裁定原样保留**；第二入口的改写（`账号 #`，已并入 `main`）保留编号，控制台编号不变。 | `handoff/weekclose-next-1130.md` §5.6；本件 §3 |
| 8 | 对外口径（Q6） | **已落 `main`、未推送。** 边界句现于三对外面：顶层两份 README、文档站 host 页、demo2 部署 README（`2bb22995e7`，6 文件）。Q6 改过的 docs 两页在 `main` 上不存在，未凭空创建。周计划 Q6 行仍无结果块。 | `q6-outward-main` 会话；提交 `2bb22995e7` |
| 9 | Q12 十二格回归 | **真栈跑绿**：十二格、`/audit/verify` valid、第二入口在对象 / 时间 / 谁三处对上。 | `2026-11-28-下周开发计划.md` Q12 结果；`q12-audit-reader-1128.md` |

**待人做的**一项：判分人签判据 5（§1、§6）。A 线分支的去留已有带日期的记录（`handoff/a-line-branch-record-1129.md`，§3 D-2b）：以 `f25176b22f`、`ddd5d7d309` 并入 `main`、已推送，且分支已于 2026-11-29 删除。详情弹窗界面半（D-2）与带偏移时间（D-3）均已修、已并入（§3）。其余要么已在代码里收口，要么已由 11-27 裁定关掉。

## 一、判据 5 —— 两格仍未签

**读到什么。** 读者记录共 12 格（六问 × 对象 A、B）。其中 10 格有业务答案。两个「改成什么」格（A4 / B4）是读者逐字照录产品的固定句 ——「新建：没有改前，而这次写本身也没有记下字段值」—— 并自标词性**「空（具体改动没记）」**。出处：`KeelBase-Private/notes/审计读者/N5-场次记录-2026-11-25.md` §E/F；`handoff/n5-verdict-1126.md` §7。

**答案键里的冲突。** 两条规则压在同一格上，指向相反：

- **§2 / §3（格专属）。** 「改成什么」那一行把这一整句列为**成立**形状 ——「原句照录 = 成立」—— 未记录条件写的是「空格 / `—`」。出处：`D:/Rain6fish/handoff/n5-pack-1121/answer-key.md:97`（对象 A）与 `:114`（对象 B）。
- **§7（通则，一票否决）。** 「出现 `未记录` / `没有记下` / `—` ⇒ 未达成」；「空白格按「空」处理，**不是通过**」；「判据 5 是一票否决」。出处：同件 `:199-208`。

产品的原句本身就含「没有记下」，所以按 §7 字面读，读者即使逐字照录也触发 —— 这就是必须逐格裁才能收口的原因。判定包也写明：§2 是该格专属规则、§7 是通则；常规判分先适用专属规则，但本场读者同时自标「空」、并在 §五 说答不出这一格。出处：`handoff/n5-verdict-1126.md` §7.3。

**11-27 做了什么。** 决策 D1 裁 **A**：维持现状直到判分人签字；主持人明确不代判分人裁。记录层继续「记为通过」，与证据层的「判据 5 未定」并列。**A 不是判分人的裁定。** 出处：`handoff/cto-1128-decisions-1126.md` D1「Ruling received (11-27)」与空白裁定行。

**两种结论与后果。** 即决策单 D1 的 B、C 两选项；本件不作推荐。

| 结论 | 确立什么 | 不改变什么 |
|---|---|---|
| **B —— 两格算业务答案** | 判据 5 **成立**（逐字照录满足格专属规则 §2/§3）。 | 判据 4 仍无证；五条仍不全；上限仍 E3；不产生任何验收声明。可证伪：产品对「新建」的固定句一旦改动；或不带判分人签字就当成成立。 |
| **C —— 两格算未记录** | 判据 5 **不成立**（未定），按 §7 通则。 | 顶线不变 —— 判据 4 已使五条不全。「记为通过」与「判据 5 未成立」并存。可证伪：若判分人认定 §2 是该格专属规则、逐字照录即满足。 |

两栏后果均出自：`handoff/cto-1128-decisions-1126.md` D1 选项表。

**未裁时。** 判分人不签，决策单的问题原样成立：「记为通过」与「判据 5 未定」长期并存；「N5 通过」停在裁定层，撑不起任何对外或交付声明。

## 二、判据 4 —— 无证、E3 上限、第二场已关

这一条要零求助、录屏、截图与文件哈希。有什么、缺什么：

- **零求助记录：** 无。记录里的提问日志「待补」；誊录从未提到提问。零求助只能由主持人逐次记录加读者签声明承担，而用户 11-25 已裁定不补。
- **截图：** 场次目录无。`n5-gate-preflight-1125-1230/` 里 16 张 png 是 12:32–12:33 的场前门跑件，不是读者截图。
- **签名件：** 无。记录 §J 三处签名栏空白，并写明不得由他人代签。
- **起止时刻：** 无。机器把被录下的活动锁在约 13:40:41–13:46:34，录屏 5:49、只有视频轨。
- **哈希：** 有（`SHA256SUMS` 7 行，`sha256sum -c` 全 OK）。

出处：`handoff/n5-evidence-close-1126.md` §1–§3；`handoff/n5-verdict-1126.md` §6。

**上限。** E3、无 E4 —— 第二批准人是种子账号 `#9901`「李静」，不是可追溯的真人；补跑抬不高这个天花板。**第二场：** 2026-11-27 裁定**不办**（D6 = B）；E3 边界只用于对内，只有当交付、公开或合同用途确实需要零求助或窗口内读数时才重开。出处：`handoff/cto-1128-decisions-1126.md` D6；记忆 `n5-second-session-ruling`。

## 三、验收路径缺陷逐条

| ID | 缺陷（来自 N5 §K / 11-27 报告） | 2026-11-29 状态 | 证据 |
|---|---|---|---|
| **D-1** | 六问「改成什么」把 `escalate_customer` 写成「新建」，与列表「升级客户到会审」矛盾 | **已修、已并入。** 无改前那一支现在用工具自己声明的读者语言名字作前缀；对象 B 读作「升级客户到会审 · 没有改前，而这次写本身也没有记下字段值」。真正的新建读「新建客户 · …」；未登记工具不编动作。 | `22e9c20d88`，并入 `78a3e4daa8`（两者均为 `main` @ `b9e8742aab` 的祖先）；`keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs:129-141`；回归测试 `scripts/yd42-six-questions.test.mjs`；46/46 与 156/156 读数见 `handoff/abc-a-path-fixes-1127.md` §1.4 |
| **D-2** | 操作日志**详情**不显示操作人名（`userName=null`；列表显示「周敏」） | **后端已修、真栈实测。** `getOperateLog` 补上 `@TransMethodResult`，与 `/page`、`/export-excel` 同形；`/get` 现返回 `{"userId":9001,"userName":"走查读者","subType":"更新客户"}`，`/page` 不变。**界面半已修、已并入：** 详情弹窗现渲染 `whoText`（先宿主 `userName`、再窄名录），补丁 `0009`，并入 `f25176b22f`。弹窗读的是列表那一行、从不调 `/get`，故界面改动独立于后端修复。同一补丁的时区半并入 `4ae379c263`（并入 `ddd5d7d309`）；真栈读数为提交正文所记，本核验会话未复跑 —— 本会话只复跑了两份读数测试，各 6/6。CI：承载两半的推送（`d9c5bb3ddc`）14 项检查全绿（`46228037903`、`46228037888`）。 | `1d734cedd4` 并入 `6b24c5cf`；`6ad559f308` 并入 `f25176b22f`；`4ae379c263` 并入 `ddd5d7d309`；`keelbase-ui/host-patches/0009-operate-log-detail.patch`；`scripts/operate-log-detail-readings.test.mjs`、`scripts/operate-log-readings.test.mjs` |
| **D-2b** | 承载界面侧修复的 A 线分支（操作人名先取宿主 `userName`、再走窄名录；第二入口 `#1` → `账号 #1`） | **已并入 `main`、已推送，且分支已删除（2026-11-29）。** 并入于 `f25176b22f`（2026-11-29 11:24）；`ddd5d7d309` 在其上并入了时区那一笔（13:05）。分支的两处改动——详情弹窗操作人名、第二入口 `账号 #{{ row.userId }}` 文案——现都在 `main`；控制台 `#1` / `#9901` 未动。分支 `claude/pensive-hofstadter-73a508`（tip `4ae379c263`）已于 2026-11-29 删除 —— 本地分支、worktree 登记与两个远端的 `refs/heads` 均不存在（`git branch --list` 与 `git worktree list` 无输出，`origin`、`gitee` 上的 `git ls-remote` 亦为空；2026-11-30 复核），两个远端的 `main` 仍为 `d9c5bb3ddc`，与本地 `main` 一致。带日期的记录见 `handoff/a-line-branch-record-1129.md`，删除亦记在该件。 | `handoff/a-line-branch-record-1129.md`；`handoff/a-line-branch-disposition-1129.md`；合并 `f25176b22f`、`ddd5d7d309`；分支 `claude/pensive-hofstadter-73a508` 已删除（原为 `4ae379c263`），`origin` 与 `gitee` 已无该引用 |
| **D-3** | 详情弹窗时间不带 UTC 偏移（`2026-11-22 09:50:47`） | **2026-11-29 已修并合入。** `4ae379c263` 扩展补丁 `0009`，弹窗时间改走 `zonedTime`，与列表列、控制台第二入口面板、审计链一致；以 `ddd5d7d309` 并入，真栈验过（「2026-11-22 09:50:47 UTC+08:00」），读数测试 6/6。**注：** 用户 2026-11-29 要求登记为已知缺口，但修复已于 13:05 先并入，早于该要求的记录；代码状态是已修，撤回修复属另一条裁定。 | `handoff/a-detail-ui-half-1129.md`；`handoff/weekclose-next-1130.md` §5.10 |
| **D-4** | 第二入口「相关、非硬链接」—— 按对象 id + 时间相关，无共享操作 id | **设计如此；已写成明示限度。** 该表 `traceId` 全空；页面自己印出这条限度。做硬链接要改宿主 service / `@LogRecord`，可能牵动契约字段 —— 超出 A-2 停止条件。按明示限度保留，不在本线收口。 | `handoff/abc-a-path-fixes-1127.md` §3.1；`answer-key.md` §5.2 第 3 点 |
| **D-5** | 控制台显示内部编号 `#1` / `#9901` | **按 11-28 裁定原样保留。** 六问形状与判据 1 第 3 项依赖它们；A 线分支的 `账号 #` 改写只针对第二入口、且已并入 `main`。 | `handoff/weekclose-next-1130.md` §5.6；`handoff/abc-a-path-fixes-1127.md` §1 |

**十二格回归（Q12，2026-11-28）。** 一次性真栈：`block` / `approve` / `decision` 各 6/6 格、`/audit/verify` valid（checked=9）、第二入口在对象 / 时间 / 谁三处对上，并补上导出一组读数（R5/R6/R8 PASS、R7 拒绝内部名、exit 0）。更新档带改前/改后。两条门自身档的第 4 格仍无字段 —— 属已声明的产品边界，D-1 未改变这一点。出处：`2026-11-28-下周开发计划.md` Q12 结果；`q12-audit-reader-1128.md`。

## 四、对外口径（Q6）与记录层是否一致

**措辞。** 完全一致。记录层与 Q6 补丁都用同一句「演示可用、不可交付，E3，无 E4」。记录层：`N5-场次记录-2026-11-25.md` 抬头注与 §G 补记；`2026-11-28-下周开发计划.md` N5 行（「E3, no E4」）；决策单 D1。Q6 会话把这同一句写进四个对外面，并核对过其余对外面不含 N5 主张。

**落地面。** 现已落在 `main` 上、未推送。原 Q6 提交（`89a87c19` / `c7077f73`）在本检出里从未存在，故 `q6-outward-main` 会话在今天的 `main` 上重做同一句并提交为 `2bb22995e7`（父 `f55ace9585`，6 文件、30 行、未推送）：顶层两份 README、`keelbase-docs/KEELBASE-HOST.md` 与 `.zh-CN.md`、`deploy/demo-ecs/README.md` 与 `.zh-CN.md`。英文句随后在六份文件里对齐决策单的逗号写法（“Demo-ready, not deliverable, E3, no E4.”，`05a2ef8434`）。本仓其余对外面没有交付主张；`docs/manual/demo-live.md` 与 `docs/enterprise-readiness.md` 在 `main` 上不存在，未凭空创建。Q3 的 README 改动不在 `main`、与本次不重叠。周计划 Q6 行（12-03 截止）仍无结果块 —— 那段文字仍归计划属主写。

出处：Q6 速记 `C:/Users/6fish/AppData/Local/Claude-3p/side-session-notes/local_5fb56645-6322-45cc-af01-01afa7424f8e/q6-n5-boundary-1128.md`；`git log -- README.md`；`ls docs/`。

## 五、结论 —— 已结与待人

**已结（A 线无需再动）。**

1. D-1 已修并并入（`22e9c20d88`），带回归测试与 156/156 读数。
2. U-3 后端已修、真栈实测（`1d734cedd4`，并入 `6b24c5cf`）；详情弹窗界面半（D-2）与带偏移时间（D-3）已修、已并入，同在一个补丁 `0009`（`6ad559f308` 名字、`4ae379c263` 时区；合并 `f25176b22f`、`ddd5d7d309`）。
3. Q12 十二格回归、`/audit/verify` valid、第二入口三处对上，均在真栈。
4. 第二场已裁不办；E3 边界保留，无 E4。
5. 边界四句已写进周计划 N5 行与认领表（`677acec5`、`30c1af96`，据决策单 D1 的 11-27 更新）。
6. Q6 对外措辞已落 `main`（`2bb22995e7`，未推送）：三对外面；两个不存在的 docs 页刻意未创建。

**必须由人做。**

1. **判分人签判据 5 的两格**（§1；裁定行见 §6）。这是唯一能收口判据 5 的动作；任何会话不得代签。

A 线分支的去留已记录在案 —— `handoff/a-line-branch-record-1129.md`（§3，D-2b）：以 `f25176b22f`、`ddd5d7d309` 并入 `main`、已推送，且分支已于 2026-11-29 删除 —— 本地、worktree 与 `origin` / `gitee` 上都不再有 `claude/pensive-hofstadter-73a508` 引用。

**相邻、不属于 A 线。** 决策单 D1–D8 的签字登记是用户动作，另行记录（`handoff/weekclose-next-1130.md` §5.8）；不改变本页的计数。

## 六、判分人一页表（只有空勾选框）

本节不带任何标记、建议或默认。只有判分人签字。

**判分人：** ____________________  **日期：** ____________

**判据 5 —— 对象 A，A4 格「改成什么」**（读者逐字照录 + 自标「空（具体改动没记）」）：

- ☐ 成立（答案键 §2，格专属规则：逐字照录）
- ☐ 不成立（答案键 §7，通则：`没有记下` / 读者自标空）

**判据 5 —— 对象 B，B4 格「改成什么」**（同一句照录、同样自标）：

- ☐ 成立（答案键 §3，格专属规则：逐字照录）
- ☐ 不成立（答案键 §7，通则：`没有记下` / 读者自标空）

**判据 5 —— 总体：**

- ☐ 成立
- ☐ 不成立（未定）

**裁定：** ☐ A ☐ B ☐ C  **签字 / 日期：** ____________________

---

*Read-only output of the 2026-11-29 A-line status session. No ruling is made here; the scorer's section is blank. — 2026-11-29 A 线状态会话的只读产出。本件不作裁定；判分人一节留白。*
