# Week-close reconciliation — 2026-11-23–11-29 weekly plan vs. actual readings / 周收口对账 —— 11-23–11-29 周计划与可核读数

**Source of truth.** `D:/Rain6fish/KeelBase-Private/notes/CTO每周例会/2026-11-21-下周开发计划.md`, at HEAD `dff22533b3acf1b73c52d56e945a11d7857f003f`. The plan file itself is clean; the two files `git status` reports as modified are `2026-11-28-下周开发计划.md` and `2026-11-28.md`, both another session's work and outside this task.

**Method.** Read-only. No file under `KeelBase-Private/**` was changed, committed, stashed, or pushed; no workflow was triggered; no repository variable was changed. Evidence order: live GitHub Actions run/job readings, repository `git log`/ancestry, then `handoff/` conclusion files. Live checks were run on 2026-11-29.

---

## English

### 1. One-screen verdict

- **Main rows N1–N10: 9 consistent, 1 inconsistent, 0 unverifiable.** The one inconsistency is **N3, completion date only** — its status "Done" is right, but the date "2026-11-21" contradicts its own cited 2026-11-22 console commit and the 2026-11-26 closeout that declared it done. No row is marked done that the readings do not support.
- **Sub-rows ↳N5, ↳N8, ↳N9** are dated notes under their main rows. All three agree with the records; ↳N8 has a line-number hygiene issue (the numbers have drifted; the task keys are stable).
- **Not rows in this plan:** the A/B/C lines, YD-43, W1.4, G5 and CT-4 do not appear in the 11-23–11-29 table. They live in the roadmap, the 11-28 next-week plan, and the decision records. No row-level reconciliation applies; current readings are given in §4 for context only.
- Live checks today: App-X runners and variables; N2 CI/Release runs; N9 runs and jobs; `check-claim-closure.mjs`; `check-audit-reader-execution-guard.mjs`; `git merge-base --is-ancestor` for every cited commit.

### 2. Row-by-row table

| Row (EN / ZH) | ID | Plan says | Actual reading | Verdict | Evidence |
|---|---|---|---|---|---|
| 35 / 80 | **N1** | Done 2026-11-22 | Done 2026-11-22 | **Consistent** | `D66` registered at `KeelBase-Vue-Pro/决定索引.md:100`; runtime `72101f5` is an ancestor of 4J `main` (merge `24b4df4`); closure `fedd2544` is an ancestor of Private `main`; host `Ai1McpServiceImpl.java:53` writes `analyze`; tracked `mcp_connect_test` count in `KeelBase-Vue-Pro` is 0; red/green in `handoff/n1-e1-failclosed-1121.md` §4 |
| 36 / 81 | **N2** | Done 2026-11-21 | Done 2026-11-21 | **Consistent** | `v0.1.20` tag object `a4c92d8` peels to `1860769`; CI run `44855363925` success, head `1860769`; Release run `44855698140` success, same head; host pin `02a31263bb` in `KeelBase-Vue-Pro`, ancestor of `main`; four Central coordinates 200 with sha1 match in `handoff/n2-release-runbook-1121.md:39-47` |
| 37 / 82 | **N3** | Done 2026-11-21 | Runtime 2026-11-21; console 2026-11-22; close-out review 2026-11-26 | **Inconsistent (date only)** | `563c868` / merge `75dda3b` in 4J, ancestor of `main`; console `0303e10dc4` / merge `9419ac8aba` in `KeelBase-Vue-Pro`, dated **2026-11-22**, ancestor of `main`; `handoff/n3-object-cap-1121.md:90` (277/0), `handoff/n3-cap-1122.md`, `KeelBase-Vue-Pro/handoff/n3-close-1126.md` (5/5, "N3 can be marked done"). The row's own evidence cites the 11-22 console commit, so "Done 2026-11-21" is not the whole task's completion date |
| 38 / 83 | **N4** | Done 2026-11-22 | Done 2026-11-22, by the user's main-branch ruling | **Consistent (with a residual-risk note)** | `b53d457` / merge `ede60f8` in 4J; export note `c57a7bb78b` / merge `93e171f589` in `KeelBase-Vue-Pro`; `handoff/n4-close-1122.md` records the user's 2026-11-22 main-branch ruling and the residual risk that `b53d457` landed after the `v0.1.20` tag, so the released 0.1.20 generator does not contain it |
| 39 / 84 | **N5** | Recorded as passed (user's 2026-11-25 ruling), evidence ceiling E3, no E4, criterion 4 unsupported, criterion 5 needs a per-cell ruling | Same; criterion 5 still unsigned | **Consistent** | Row's bracketed notes carry the E3 boundary and the "no external claim of acceptance passed or E4" line; `handoff/n5-closeout-1127.md` records verdict C (not achieved on evidence); decision sheet `cto-1128-decisions-1126.md:413` has D1 = A with "grader's signature still pending", `:459` has the signature line blank; 11-28 minutes line 91 reads "criterion 5's two cells are empty"; no `☑` anywhere in the decision sheet or closeout |
| 40 / 85 | **↳N5** | 2026-11-23 material close-out; 2026-11-27 verdict C | Same | **Consistent (dated note)** | `handoff/n5-advance-1123.md`; `handoff/n5-closeout-1127.md` |
| 41 / 86 | **N6** | Done 2026-11-21 | Done 2026-11-21 | **Consistent** | `bc92619f64` / merge `9179a2b24f` and merge `2c41a5356f` in `KeelBase-Vue-Pro`, ancestors of `main`; `handoff/n6-close-1122.md:215` (141/141); 2026-11-26 re-run 90/90 + 59/59 = 149/149 recorded in `320630cf` and `KeelBase-Vue-Pro/handoff/nextstage-abc-1126.md:116` |
| 42 / 87 | **N7** | Done 2026-11-21 | Done 2026-11-21 | **Consistent** | `0024ca569d` / merge `c39a5782f7` in `KeelBase-Vue-Pro`, ancestors of `main`; `handoff/n7-offline-gate-1121.md:64` (23/23); 2026-11-26 re-run 23/23 in `320630cf` |
| 43 / 88 | **N8** | Done 2026-11-23; 2026-11-25 re-check exit 0 | Done 2026-11-23; checker exit 0 today | **Consistent** | Live `node scripts/check-claim-closure.mjs` (in `KeelBase-Private`) → "no candidates", exit 0; `handoff/n8-claim-close-1123.md`; `handoff/weekplan-drift-1125.md` re-read the two in-flight task keys (`rel020-check-1121`, `merge-precheck-host-1121`) and found both closed on 2026-11-23 via `stale-claims-1123` |
| 44 / 89 | **↳N8** | 2026-11-23 close-out; "only 1397/1403 still open" | Historically true at 12:11 on 11-23; those two task keys were closed later that day | **Consistent as a snapshot (line numbers stale)** | `handoff/n8-claim-close-1123.md` §3 lists 1397/1399/1403 by the line numbers of that moment; physical lines have since drifted (`weekplan-drift-1125.md`). The main N8 row already uses task keys and records the later closure |
| 45 / 90 | **N9** | Superseded 2026-11-23 by the user's maintenance-track ruling; runner offline; `APPX_WINDOWS_RUNNER` unset | Runner id 21 offline; variables 0; gate disabled by condition | **Consistent** | Live `gh api repos/rain6fish/KeelBase-App-X/actions/runners` → `win11pro-appx` id 21, `status: offline`, `busy: false`; `.../actions/variables` → `total_count: 0`; `compile.yml:27` still `if: vars.APPX_WINDOWS_RUNNER == 'true'`; run `45164198567` (2026-11-23, head `cc8b1a3`) → `android-compile: skipped`, `release-gate: success`; latest run `45990092731` (2026-11-27) → `android-compile: skipped` too |
| 46 / 91 | **↳N9** | 2026-11-23 reading: registered, offline; three compiles, first a false green; variable unset | Same | **Consistent (dated note)** | `handoff/appx-runner-1122.md`; live reading above; `handoff/n9-close-1126.md` adds run `45164198567` as the direct gate-off evidence |
| 47 / 92 | **N10** | Landed 2026-11-22; checker PASS 8 | Landed 2026-11-22; checker PASS 8 today | **Consistent** | `05dcd8c0fe` in `KeelBase-Vue-Pro`, ancestor of `main`; live `node scripts/check-audit-reader-execution-guard.mjs` → `PASS: audit-reader execution guard · 8 execution entries · 3 write prefixes`, exit 0 |

### 3. Rows that need a change

No status needs to be reversed, and no row is marked done that the readings do not support. Three text-level changes are recommended; the plan owner decides.

1. **N3 (EN 37 / ZH 82) — completion date.**
   - Current: "**Done 2026-11-21** — F4 …", while the same row cites the console commit `0303e10dc4` / merge `9419ac8aba`, both dated **2026-11-22**, and the 11-26 closeout is what declared it done.
   - Suggested: "**Done 2026-11-22** (runtime 2026-11-21; console 2026-11-22; 2026-11-26 close-out review passed)" — or "**Done 2026-11-26**" if the close-out review is the completion point. If "11-21" is meant to cover only the runtime half, say so explicitly.
2. **N4 (EN 38 / ZH 83) — residual risk not in the row.**
   - The status "Done 2026-11-22" is correct under the user's main-branch ruling, but the row does not state that `b53d457` landed after the `v0.1.20` tag and is therefore not in the released 0.1.20 generator.
   - Suggested addition: "the released `v0.1.20` generator does not contain this fix; the Done status rests on the user's main-branch ruling (`handoff/n4-close-1122.md` §5)".
3. **↳N8 (EN 44 / ZH 89) — line numbers instead of task keys.**
   - Current: "only 1397/1403 still open". Those were physical line numbers on 11-23 and have drifted.
   - Suggested: "only `rel020-check-1121` / `merge-precheck-host-1121` were still open at the 11-23 audit; both were closed later that day (`stale-claims-1123`)" — which also aligns the sub-row with the main N8 row.
4. **Optional: N9 (EN 45 / ZH 90) — add the 11-29 re-check.**
   - The row's reading is dated 2026-11-26. A one-line "re-checked 2026-11-29: id 21 still offline, 0 variables, `android-compile` skipped" would close the week with a same-day reading. Not required; the 11-26 reading and today's live check agree.

### 4. Unverifiable items, and what was not re-run

- **Unverifiable: none.** Every row resolved to a live run, an ancestor-checked commit, or a conclusion file.
- **Not re-run, quoted from reports** (a 4J rebuild was out of scope):
  - N3 runtime 277/0 — `handoff/n3-object-cap-1121.md:90`.
  - N4 demo 121 ok / 0 fail — `handoff/n4-close-1122.md:41`.
  - N2 four Central coordinates 200 with sha1 match — `handoff/n2-release-runbook-1121.md:43-47`; these are release-time readings, not re-fetched today.
  - N6's 2026-11-26 149/149 re-run is recorded in `320630cf` and `nextstage-abc-1126.md`, not in a dedicated N6 report.
- **Table-external items (not reconciled as rows; current readings for context):**
  - **G5**: advisory job live — `5c38b1f1` is an ancestor of `KeelBase` `main`; runs `46106908925` and `46109231688` both success, job name "G5 artifact contract (advisory)". Per the 11-27 decision (C, two-step), G5 is not counted complete on 11-29.
  - **W1.4**: fourth-window landing guard is in `handoff/w14-fourth-guard-1128.md`; no fourth window is scheduled.
  - **YD-43**: recorded as not achieved on 2026-11-27, with a reopen pointer, in the roadmap.
  - **CT-4**: 11-23 early pin is a violation; 11-24 host line is a VIOLATION; the 4J bump is a cross-day deviation; all three are in the decision records.

---

## 中文

### 1. 一屏结论

- **主行 N1–N10：9 行一致、1 行不一致、0 行无法核。** 唯一不一致是 **N3，仅完成日期** —— 状态「完成」是对的，但「2026-11-21」与该行自己引用的 2026-11-22 控制台提交、以及 2026-11-26 才判「可以标完成」的收口件对不上。没有哪一行被标成完成而读数撑不住。
- **子行 ↳N5、↳N8、↳N9** 是各自主行下的带日期注。三条都与记录一致；↳N8 有一处行号口径问题（行号已漂移，任务键稳定）。
- **不在本表内的项：** A/B/C 线、YD-43、W1.4、G5、CT-4 都没有出现在 11-23–11-29 这张表里，它们记在 roadmap、11-28 的下周计划与决定记录中；没有行级对账可做，§4 只给当前读数作背景。
- 今日现场核查：App-X runner 与变量；N2 的 CI/Release run；N9 的 run 与 job；`check-claim-closure.mjs`；`check-audit-reader-execution-guard.mjs`；对每个被引提交跑 `git merge-base --is-ancestor`。

### 2. 逐行对照表

| 行（英 / 中） | 编号 | 计划写的状态 | 实际读数 | 判定 | 证据 |
|---|---|---|---|---|---|
| 35 / 80 | **N1** | 完成 2026-11-22 | 完成 2026-11-22 | **一致** | `D66` 登记在 `KeelBase-Vue-Pro/决定索引.md:100`；运行时 `72101f5` 是 4J `main` 的祖先（合并 `24b4df4`）；收口提交 `fedd2544` 是私库 `main` 的祖先；宿主 `Ai1McpServiceImpl.java:53` 写 `analyze`；`KeelBase-Vue-Pro` 中 `mcp_connect_test` 计数为 0；红绿读数见 `handoff/n1-e1-failclosed-1121.md` §4 |
| 36 / 81 | **N2** | 完成 2026-11-21 | 完成 2026-11-21 | **一致** | `v0.1.20` tag 对象 `a4c92d8` peel 到 `1860769`；CI run `44855363925` success、head `1860769`；Release run `44855698140` success、同一 head；宿主 pin `02a31263bb` 在 `KeelBase-Vue-Pro`、是 `main` 祖先；Central 四坐标 200 且 sha1 相符，见 `handoff/n2-release-runbook-1121.md:39-47` |
| 37 / 82 | **N3** | 完成 2026-11-21 | 运行时 2026-11-21；控制台 2026-11-22；收口复核 2026-11-26 | **不一致（仅日期）** | `563c868` / 合并 `75dda3b` 在 4J、是 `main` 祖先；控制台 `0303e10dc4` / 合并 `9419ac8aba` 在 `KeelBase-Vue-Pro`、日期 **2026-11-22**、是 `main` 祖先；`handoff/n3-object-cap-1121.md:90`（277/0）、`handoff/n3-cap-1122.md`、`KeelBase-Vue-Pro/handoff/n3-close-1126.md`（5/5，且写明「N3 可以标完成」）。该行自己引了 11-22 的控制台提交，故「完成 2026-11-21」不是整项任务的完成日 |
| 38 / 83 | **N4** | 完成 2026-11-22 | 完成 2026-11-22（用户按主分支口径裁定） | **一致（附残余风险注）** | `b53d457` / 合并 `ede60f8` 在 4J；导出注记 `c57a7bb78b` / 合并 `93e171f589` 在 `KeelBase-Vue-Pro`；`handoff/n4-close-1122.md` 记下用户 2026-11-22 的主分支口径裁定，并写明残余风险：`b53d457` 落在 `v0.1.20` tag 之后，已发布的 0.1.20 生成器不含该修复 |
| 39 / 84 | **N5** | 按用户 2026-11-25 裁定「记为通过」，证据上限 E3、无 E4、判据 4 无证、判据 5 待逐格裁定 | 同左；判据 5 仍无签字 | **一致** | 行内各条注带 E3 边界与「不得对外称验收通过或 E4」；`handoff/n5-closeout-1127.md` 记 C（证据层未达成）；决策单 `cto-1128-decisions-1126.md:413` 为 D1 = A、「判分人签字仍待办」，`:459` 签字行空白；11-28 纪要第 91 行「判据 5 两格为空」；决策单与收官件中无任何 `☑` |
| 40 / 85 | **↳N5** | 2026-11-23 材料收口；2026-11-27 判定 C | 同左 | **一致（带日期注）** | `handoff/n5-advance-1123.md`；`handoff/n5-closeout-1127.md` |
| 41 / 86 | **N6** | 完成 2026-11-21 | 完成 2026-11-21 | **一致** | `bc92619f64` / 合并 `9179a2b24f` 与合并 `2c41a5356f` 在 `KeelBase-Vue-Pro`、均为 `main` 祖先；`handoff/n6-close-1122.md:215`（141/141）；2026-11-26 复跑 90/90 + 59/59 = 149/149，记在 `320630cf` 与 `KeelBase-Vue-Pro/handoff/nextstage-abc-1126.md:116` |
| 42 / 87 | **N7** | 完成 2026-11-21 | 完成 2026-11-21 | **一致** | `0024ca569d` / 合并 `c39a5782f7` 在 `KeelBase-Vue-Pro`、均为 `main` 祖先；`handoff/n7-offline-gate-1121.md:64`（23/23）；2026-11-26 复跑 23/23 见 `320630cf` |
| 43 / 88 | **N8** | 完成 2026-11-23；2026-11-25 复跑 exit 0 | 完成 2026-11-23；今日检查器 exit 0 | **一致** | 现场运行 `node scripts/check-claim-closure.mjs`（在 `KeelBase-Private`）→「no candidates」、exit 0；`handoff/n8-claim-close-1123.md`；`handoff/weekplan-drift-1125.md` 按任务键复读在跑的两行（`rel020-check-1121`、`merge-precheck-host-1121`），两者均于 2026-11-23 经 `stale-claims-1123` 收口 |
| 44 / 89 | **↳N8** | 2026-11-23 收口；「仅 1397/1403 仍在跑」 | 11-23 12:11 时属实；两个任务键当日稍晚收口 | **一致（快照）；行号已漂移** | `handoff/n8-claim-close-1123.md` §3 按当时行号列 1397/1399/1403；物理行其后已漂移（`weekplan-drift-1125.md`）。主 N8 行已改用任务键并记下后来的收口 |
| 45 / 90 | **N9** | 2026-11-23 被用户维护档裁定取代；runner 离线；`APPX_WINDOWS_RUNNER` 未设 | runner id 21 离线；变量 0；闸由条件关着 | **一致** | 现场 `gh api repos/rain6fish/KeelBase-App-X/actions/runners` → `win11pro-appx` id 21、`status: offline`、`busy: false`；`.../actions/variables` → `total_count: 0`；`compile.yml:27` 仍为 `if: vars.APPX_WINDOWS_RUNNER == 'true'`；run `45164198567`（2026-11-23，head `cc8b1a3`）→ `android-compile: skipped`、`release-gate: success`；最近 run `45990092731`（2026-11-27）→ `android-compile: skipped` |
| 46 / 91 | **↳N9** | 2026-11-23 读数：已注册、离线；三次编译，首次假绿；变量未设 | 同左 | **一致（带日期注）** | `handoff/appx-runner-1122.md`；上条现场读数；`handoff/n9-close-1126.md` 补记 run `45164198567` 为闸关闭的直接实证 |
| 47 / 92 | **N10** | 2026-11-22 已落地；检查器 PASS 8 | 2026-11-22 已落地；今日检查器 PASS 8 | **一致** | `05dcd8c0fe` 在 `KeelBase-Vue-Pro`、是 `main` 祖先；现场 `node scripts/check-audit-reader-execution-guard.mjs` → `PASS: audit-reader execution guard · 8 execution entries · 3 write prefixes`、exit 0 |

### 3. 需改动清单（供计划属主执行）

没有任何状态需要反转，也没有「读数撑不住的完成」。建议改三处文字；改不改由计划属主定。

1. **N3（英 37 / 中 82）—— 完成日期。**
   - 现状：「**完成 2026-11-21** —— F4 …」，但同一行引用的控制台提交 `0303e10dc4` / 合并 `9419ac8aba` 均为 **2026-11-22**，且 11-26 的收口件才判「可以标完成」。
   - 建议改为：「**完成 2026-11-22**（运行时 2026-11-21；控制台 2026-11-22；2026-11-26 收口复核通过）」；若以收口复核为完成点，则改为「**完成 2026-11-26**」。若「11-21」只指运行时那一半，请在行内写明。
2. **N4（英 38 / 中 83）—— 残余风险未进行内。**
   - 在用户主分支口径下「完成 2026-11-22」是对的，但行内没写：`b53d457` 落在 `v0.1.20` tag 之后，已发布的 0.1.20 生成器不含该修复。
   - 建议补一句：「已发布的 `v0.1.20` 生成器不含该修复；完成判定依据用户主分支口径（`handoff/n4-close-1122.md` §5）」。
3. **↳N8（英 44 / 中 89）—— 行号改任务键。**
   - 现状：「仅 1397/1403 仍在跑」。这是 11-23 时的物理行号，现已漂移。
   - 建议改为：「11-23 审计时仍开的是 `rel020-check-1121` / `merge-precheck-host-1121`；两行当日稍晚收口（`stale-claims-1123`）」——同时与主 N8 行的写法对齐。
4. **可选：N9（英 45 / 中 90）—— 补一条 11-29 现场复读。**
   - 行内读数日期是 2026-11-26。可加一句「2026-11-29 复查：id 21 仍离线、变量 0、`android-compile` skipped」，以便本周有当日读数收口。非必需；11-26 读数与今日现场读数一致。

### 4. 无法核项与原因

- **无法核：无。** 每一行都落到了现场 run、经过祖先链核对的提交、或结论件上。
- **未重跑、引自报告**（重建 4J 不在范围内）：
  - N3 运行时 277/0 —— `handoff/n3-object-cap-1121.md:90`。
  - N4 演示 121 ok / 0 fail —— `handoff/n4-close-1122.md:41`。
  - N2 Central 四坐标 200 且 sha1 相符 —— `handoff/n2-release-runbook-1121.md:43-47`；这是发布时读数，今日未重新拉取。
  - N6 的 2026-11-26 复跑 149/149 记在 `320630cf` 与 `nextstage-abc-1126.md`，没有单独的 N6 报告。
- **表外项（不作行对账，只给当前读数作背景）：**
  - **G5**：告警作业已上线 —— `5c38b1f1` 是 `KeelBase` `main` 祖先；run `46106908925` 与 `46109231688` 均 success，job 名「G5 artifact contract (advisory)」。按 11-27 的决定（C，拆两步），11-29 不计 G5 完成。
  - **W1.4**：第四次窗口的落地校验已落地，见 `handoff/w14-fourth-guard-1128.md`；未排第四次窗口。
  - **YD-43**：2026-11-27 记为未达成并留重开指针，写入 roadmap。
  - **CT-4**：11-23 早挪 pin 记违规；11-24 宿主线记 VIOLATION；4J bump 记跨日偏差；三案均在决定记录中。
