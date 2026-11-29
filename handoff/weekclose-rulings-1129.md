# Week close-out audit — the 11-27 rulings (D1–D8) against the 11-29 artifacts / 周收口核对 —— 11-27 裁定（D1–D8）对 11-29 实物

> **Nature / 性质.** Read-only audit. It changes no plan, decision sheet, roadmap, claim table or private-repository file; it does not commit, push, trigger a workflow or set a variable. The only file written is this one, under `KeelBase-Vue-Pro/handoff/`. / 只读核对。不改计划件、决策单、roadmap、认领表或私库文件；不提交、不推送、不触发 workflow、不设变量。唯一写入的文件是本件，位于 `KeelBase-Vue-Pro/handoff/`。
>
> **Written / 成稿.** 2026-11-29 08:20–08:40 (+08).
>
> **Ruling source / 裁定来源.** `D:/Rain6fish/KeelBase-Vue-Pro/handoff/cto-1128-decisions-1126.md` — each page carries a "Ruling received (11-27)" block; D4 and D8 also carry "Update (11-28)". D1–D5 = A; D6 = B; D7 = A; D8 = C. / 每页都有「已收裁定（11-27）」段；D4、D8 另有「更新（11-28）」。D1–D5 选 A；D6 选 B；D7 选 A；D8 选 C。
>
> **Method / 方法.** Each item was read from the artifact it names (git log/show, working-tree content, `gh api`, `gh run list`) rather than from a summary. Where the same fact is written in two places, both are cited. / 每项都读它点名的实物（`git log`/`git show`、工作树内容、`gh api`、`gh run list`），不转述摘要。同一事实有两处写法时，两处都引。

---

## English

### 0. One-screen conclusion

**Seven of the eight rulings still match the artifacts; one (D5) has drifted.**

| Verdict | Items |
|---|---|
| Consistent | D1, D2, D3, D4, D6, D7, D8 |
| Deviation | **D5** — the deviation is recorded as a category, but the two follow-ups the ruling required are not done: the explicit cross-day carve-out sentence is absent from the minutes and the decision index, and the private roadmap still states the shipped v1.23.0 bump time as `13:33:06` while the bookkeeping file states `19:01:58`. |

Two items carry a note that does not change the verdict: **D2** (the App-X repository moved two guard-fix commits past the `d939527` the sheet records, but no VM window and no real compile happened) and **D7** (the CT-4 rule text is intact, but `conformance/vectors/README.md` was edited on 11-28 for the v1.24.0 pin bump, and the reader received one non-anchor code fix on 11-27). **D8** also carries a note: the advisory job is live and green on manual dispatch, but the daily schedule has not produced a run yet.

### 1. The eight items

| ID | Ruling (11-27) | Physical state (11-29) | Reading source | Verdict |
|---|---|---|---|---|
| **D1** | Keep the status quo (A); no written ruling on the two "what changed to" cells; criterion 5 stays the scorer's to sign. | No signature anywhere in the visible records. The 11-28 project minutes record "D1-A (N5 criterion 5 status quo, pending the scorer's signature)". The 11-28 weekly plan records N5 as "evidence-level C not achieved; D6-B no second session; E3, no E4". The decision sheet's sign-off register is blank for all eight. The N5 session record says the signature section stays blank and must not be treated as signed. | `KeelBase-Private/notes/项目周例会/2026-11-28.md:151`; `notes/CTO每周例会/2026-11-28-下周开发计划.md:24,91`; `handoff/cto-1128-decisions-1126.md:350-359`; `KeelBase-Private/notes/审计读者/N5-场次记录-2026-11-25.md:202`; `handoff/n5-evidence-close-1126.md:20` | **Consistent** — criterion 5 remains unsigned. |
| **D2** | Keep the documentation-only file to 12-05 (A); no VM window; real compile stays at E0. | App-X `main` = `66c3977` (11-27 13:28), two commits past the sheet's `d939527` (`28a525d` 13:25, `66c3977` 13:28) — both harden the compile guard (fail closed when `cli.exe` cannot run). Last CI run `45990092731` (11-27T11:23Z, push) is green in 19 s — the mock/self-test path. No `workflow_dispatch` compile since 11-22; no VM window record; no real-compile log or artifact. | `git -C KeelBase-App-X log`; `gh run list` (App-X); `handoff/w14-*` and `handoff/appx-*` for VM history | **Consistent** — no VM window, no real compile. Note: the repo HEAD is no longer the `d939527` the sheet records. |
| **D3** | Criterion = one `compile` success, as the minutes wrote it (A); with the runner offline and `APPX_WINDOWS_RUNNER` unset, the criterion is unobservable and 12-05 would find it not met. | Runner `win11pro-appx` (id 21) is `offline`, `busy: false`. The repository variables list is empty (`total_count: 0`) — `APPX_WINDOWS_RUNNER` is unset. No `android-compile` job can be dispatched. | `gh api repos/rain6fish/KeelBase-App-X/actions/runners`; `.../actions/variables` | **Consistent** — the criterion is unobservable exactly as the ruling's consequence says. |
| **D4** | Status quo (A); the third attempt stays unclassified; a start-of-window landing guard was added on 11-28; the fourth window is unscheduled. | `D:/Rain6fish/handoff/w14-second-run-1123.sh` is 367 lines and carries `ready <N>` (`cmd_ready`, line 128); it refuses stack/build/host/gate and writes `VOID=… reason=ready-failed` when the five deliverables are missing, empty or unchanged in the round checkout (lines 167-172, 299, 326). `w14-recipe-1124.md` §0 lines 38-43 carry the dated exception making the round checkout the write anchor. The 11-28 minutes and the execution log both say W1.4 stays with no fourth window; no date or owner is set. | `w14-second-run-1123.sh`; `w14-recipe-1124.md:38-43`; `handoff/w14-fourth-guard-1128.md`; `KeelBase-Private/notes/CTO每周例会/2026-11-28.md` (Q7); `KeelBase4TS/KeelBase-execution-log.md` | **Consistent**. |
| **D5** | Record the 4J cross-day bump as a **deviation** (A), with an explicit carve-out sentence distinguishing it from the 11-24 VIOLATION. | The category is recorded ("second CT-4 deviation, cross-day type"), but **the carve-out sentence is not in any minutes or the decision index** — the only copies are the decision sheet's D5 proposed wording and the private memory file. Separately, **the private roadmap still conflicts with the bookkeeping**: `KeelBase4J/roadmap.md:464,466` says the real v1.23.0 reading moved to `13:33:06 exact` (the demo commit `2ea7f597`'s true time), while `handoff/v1230-bookkeeping-1125.md:31,40,67,69` says the shipped bump `8f9baa75` is `19:01:58`. No later commit corrected the roadmap line. | `KeelBase-Private/KeelBase4J/roadmap.md:464,466`; `KeelBase-Private/handoff/v1230-bookkeeping-1125.md`; `KeelBase-Private/.claude-shared/memory/ct4-4j-crossday-ruling.md`; `notes/项目周例会/2026-11-28.md:151` | **Deviation** — two gaps: no carve-out sentence in the record; the bump time is still stated two ways. |
| **D6** | Do not hold a second N5 session (B); the E3 boundary stands; reopen only when a delivery, public or contract use needs a zero-help or in-window reading. | The 11-28 minutes, the next-week plan and the execution log all say "no second N5 session"; N5 is "evidence-level C, not achieved"; no new session material exists. | `KeelBase-Private/notes/CTO每周例会/2026-11-28.md:245,259`; `notes/CTO每周例会/2026-11-28-下周开发计划.md:144`; `KeelBase4TS/KeelBase-execution-log.md` | **Consistent**. |
| **D7** | The "contract push" is the literal release-tag push (A); the rule is unchanged; no rule change, no code change. | The reader `KeelBase4J/scripts/check-push-order.mjs` still measures the order against the tag push; the "commit reaching contract main" anchor is still not implemented. One code fix landed on 11-27 (`16e3721`, +3/−2): pass the branch name to the report and accept 40–64-hex reflog SHAs — neither changes the anchor. `conformance/vectors/README.md` **was edited** on 11-28 (`ecbacef`, `a1b590a`), but only the pin statement (`v1.23.0` → `v1.24.0`) and the schema range (`v1…v5` → `v1…v8`); the CT-4 rule paragraphs (EN ~83-84, ZH ~106-107: "pins move only at three moments … contract tag cut … contract push → consumer bump → consumer push, same day") are **unchanged**. 4J `main` = `origin/main` at `d5cbe59`. | `git -C KeelBase4J show 16e3721`, `ecbacef`, `a1b590a`; `conformance/vectors/README.md:83-84,106-107`; `git status -sb` in 4J | **Consistent on the rule**; note the file was touched for the pin bump and the reader got one non-anchor fix. |
| **D8** | Two steps: an advisory, non-blocking job now; the blocking decision at 12-05; G5 is not counted complete on 11-29. | `.github/workflows/g5-artifact-contract.yml` is on `main` (added `96e95f44` 11-28 08:14; `679f7222` 11:44; `9d135100` 12:47; merge `5c38b1f1`). Triggers: `workflow_dispatch` plus `schedule` `43 21 * * *`. Runs: `46106908925` success, `46107933541` failure, `46108457725` failure, `46109231688` success (last three of 11-28). All four are `workflow_dispatch`; **no scheduled run exists yet** as of 11-29 08:30 (+08). G5 is not recorded as complete anywhere; the 11-28 minutes record only D8-C. | `KeelBase/.github/workflows/g5-artifact-contract.yml`; `gh run list --workflow=g5-artifact-contract.yml --json event,conclusion,createdAt`; `git cat-file -t 5c38b1f1`; `notes/项目周例会/2026-11-28.md:151` | **Consistent**; note the daily cron has produced no run yet, so the green readings are manual-dispatch only. |

### 2. Records that need correction (file + what to change — not changed here)

1. **`KeelBase-Private/KeelBase4J/roadmap.md:464,466`** — the line says the real v1.23.0 reading is `13:33:06 exact`. That is the true time of the demo commit `2ea7f597`; the bump that shipped is `8f9baa75` at `19:01:58` (as `handoff/v1230-bookkeeping-1125.md:31,40,67,69` already says). The line should name `19:01:58` as the shipped bump time, or state both commits and which one shipped. This is the same one-line correction the decision sheet's D5 update already proposed.
2. **`KeelBase-Private/notes/项目周例会/2026-11-28.md:151` (and/or the decision index)** — the D5 row records only "D5-A (4J cross-day deviation)". The ruling required an explicit carve-out sentence because the 11-26 same-day clause covers a cross-day bump literally. The proposed sentence is in `cto-1128-decisions-1126.md` D5 ("The same-day clause binds the consumer bump that follows a contract push…"). It should be written into the minutes or the index, with the decision-sheet pointer.
3. **`handoff/cto-1128-decisions-1126.md` D2 status line** — it records App-X HEAD as `d939527`. Actual HEAD is `66c3977` (11-27 13:28). The D2 "unverified" line also says GitHub's API is unreachable from this host; on 11-29 both `gh api` calls succeeded.
4. **`handoff/cto-1128-decisions-1126.md` D7** — its options name `conformance/vectors/README.md:83-84` and `:106-107` as the places a rule change would touch. Those paragraphs are unchanged, but the file itself was modified on 11-28 for the v1.24.0 pin bump. Any record that says "README 未被改" is now imprecise; the accurate statement is "the CT-4 rule paragraphs are unchanged; the file changed only in the pin statement and schema range".
5. **`handoff/cto-1128-decisions-1126.md` D8** — it describes the trigger as "workflow_dispatch plus a daily schedule". As of this audit the schedule has produced no run; the record should say the green readings are manual-dispatch only, and that the daily trigger is not yet observed.

> **Correction applied 2026-11-29.** On the user's instruction, items 1 and 2 were corrected in the private repository: `KeelBase4J/roadmap.md` now separates the demo commit `2ea7f597` at `13:33:06` from the shipped bump `8f9baa75` at `19:01:58`, and the 11-28 project minutes now carry the D5 carve-out sentence. The rest of this audit remains the 11-29 morning snapshot.

### 3. What could not be read, and why

- **D1 — a scorer's signature outside git.** Only git-visible records were read. No such record shows a signature; the N5 session record explicitly says the signature section stays blank and must not be signed by anyone else. A physical or out-of-repo signature cannot be observed from here.
- **D2 — the VM's current health.** No VM access from this host. The App-X repository and CI show no VM window and no real compile, but the VM's power or screen state was not inspected.
- **D3 — future runner recovery.** Not observable. Today's readings cover only the runner API (`offline`) and the variables API (empty).
- **D5 — whether the roadmap line is considered authoritative.** The repository shows the conflict; whether the user treats `13:33:06` as already corrected elsewhere cannot be read from the repo.
- **D7 — how strictly "the reader is unchanged" is meant.** The code fix does not change the anchor; whether such a fix counts as "changing the reader" is an interpretive question, not a reading.
- **D8 — why the daily cron has not run.** Only the absence of a scheduled run is observable. GitHub's scheduler can delay or skip a run; the cause is not determined here.
- **App-X real compile.** Still never run; there is no compile log or artifact to read.

---

## 中文

### 0. 一屏结论

**八项裁定中七项仍与实物一致；一项（D5）已漂移。**

| 判定 | 项目 |
|---|---|
| 一致 | D1、D2、D3、D4、D6、D7、D8 |
| 偏差 | **D5** —— 偏差类别已记，但裁定要求的两件后续都没做：明写的跨日豁免句没有落进纪要或决定索引；私库 roadmap 仍把实际发布的 v1.23.0 bump 时刻写成 `13:33:06`，而记账件写的是 `19:01:58`。 |

两项带附注但不改变判定：**D2**（App-X 仓在决策单记录的 `d939527` 之后又多了两笔守卫修复提交，但没有开 VM 窗口、没有真实编译）与 **D7**（CT-4 规则文字原样未动，但 `conformance/vectors/README.md` 在 11-28 因 v1.24.0 pin 抬升被改过，读数器在 11-27 也有一次不改锚点的修复）。**D8** 另有一条附注：告警作业已上线、手动触发跑绿，但每日定时尚未产生过运行。

### 1. 八项逐项

| 编号 | 裁定（11-27） | 实物（11-29） | 读数来源 | 判定 |
|---|---|---|---|---|
| **D1** | 维持现状（A）；两格「改成什么」不作书面裁定；判据 5 仍归判分人签。 | 可见记录中没有任何签字。11-28 项目周会纪要记「D1-A（N5 判据 5 维持现状，待判分人签字）」；11-28 周计划把 N5 记为「证据层 C 未达成；D6-B 不再开第二场；E3，无 E4」；决策单签字登记八行全空；N5 场次记录明写签名节保持空白、不得视为已签。 | `KeelBase-Private/notes/项目周例会/2026-11-28.md:151`；`notes/CTO每周例会/2026-11-28-下周开发计划.md:24,91`；`handoff/cto-1128-decisions-1126.md:350-359`；`KeelBase-Private/notes/审计读者/N5-场次记录-2026-11-25.md:202`；`handoff/n5-evidence-close-1126.md:20` | **一致** —— 判据 5 仍未签。 |
| **D2** | 维持文档档至 12-05（A）；不开 VM 窗口；真实编译停在 E0。 | App-X `main` = `66c3977`（11-27 13:28），比决策单记录的 `d939527` 多两笔（`28a525d` 13:25、`66c3977` 13:28）—— 都是编译门加固（`cli.exe` 无法执行时判红）。最近一次 CI `45990092731`（11-27T11:23Z，推送触发）19 秒绿 —— 走的是 mock/自测路径。11-22 之后没有 `workflow_dispatch` 编译；没有 VM 窗口记录；没有真实编译日志或产物。 | `git -C KeelBase-App-X log`；App-X 的 `gh run list`；VM 历史见各 `handoff/w14-*`、`handoff/appx-*` | **一致** —— 没开 VM 窗口、没跑真实编译。附注：仓 HEAD 已不是决策单记录的 `d939527`。 |
| **D3** | 判据照纪要原文：一次 `compile` success（A）；runner 离线、`APPX_WINDOWS_RUNNER` 未设，判据不可观察，12-05 会判未达成。 | runner `win11pro-appx`（id 21）状态 `offline`、`busy: false`。仓库变量列表为空（`total_count: 0`）—— `APPX_WINDOWS_RUNNER` 未设。`android-compile` 作业无法派发。 | `gh api repos/rain6fish/KeelBase-App-X/actions/runners`；`.../actions/variables` | **一致** —— 判据正好按裁定所写的后果处于不可观察状态。 |
| **D4** | 维持现状（A）；第三种形态不归类；11-28 已加开跑前落地校验；第四次窗口未排。 | `D:/Rain6fish/handoff/w14-second-run-1123.sh` 共 367 行，含 `ready <N>`（`cmd_ready`，第 128 行）；五处交付物在轮检出中缺失、为空或未改动时，拒绝起栈/构建/宿主/门禁，并写 `VOID=… reason=ready-failed`（第 167-172、299、326 行）。`w14-recipe-1124.md` §0 第 38-43 行有带日期的例外，把轮检出定为写入锚点。11-28 纪要与执行日志都写 W1.4 维持、不开第四窗；没有时点或责任人。 | `w14-second-run-1123.sh`；`w14-recipe-1124.md:38-43`；`handoff/w14-fourth-guard-1128.md`；`KeelBase-Private/notes/CTO每周例会/2026-11-28.md`（Q7）；`KeelBase4TS/KeelBase-execution-log.md` | **一致**。 |
| **D5** | 4J 跨日 bump 按**偏差**登记（A），并写一条与 11-24 VIOLATION 区别的明写豁免。 | 类别已记（「第二条 CT-4 偏差，属跨日型」），但**豁免句没有进任何纪要或决定索引** —— 只有决策单 D5 的拟稿与私库记忆文件里有。另外，**私库 roadmap 与记账件仍冲突**：`KeelBase4J/roadmap.md:464,466` 说 v1.23.0 真实读数变为 `13:33:06 exact`（那是演示提交 `2ea7f597` 的真实时刻），而 `handoff/v1230-bookkeeping-1125.md:31,40,67,69` 说实际发布的 bump `8f9baa75` 是 `19:01:58`。其后没有提交订正过 roadmap 那一句。 | `KeelBase-Private/KeelBase4J/roadmap.md:464,466`；`KeelBase-Private/handoff/v1230-bookkeeping-1125.md`；`KeelBase-Private/.claude-shared/memory/ct4-4j-crossday-ruling.md`；`notes/项目周例会/2026-11-28.md:151` | **偏差** —— 两处缺口：记录里没有豁免句；同一 bump 时刻仍有两种写法。 |
| **D6** | 不办第二场 N5（B）；E3 边界保留；只有交付、公开或合同用途需要「零求助」或「窗口内读数」时才重开。 | 11-28 纪要、下周计划、执行日志都写「不开 N5 第二场」；N5 记为「证据层 C 未达成」；没有新的场次材料。 | `KeelBase-Private/notes/CTO每周例会/2026-11-28.md:245,259`；`notes/CTO每周例会/2026-11-28-下周开发计划.md:144`；`KeelBase4TS/KeelBase-execution-log.md` | **一致**。 |
| **D7** | 「契约推送」= 字面发布 tag 推送（A）；规则不动；不改规则、不改代码。 | 读数器 `KeelBase4J/scripts/check-push-order.mjs` 仍按 tag 推送量顺序；「提交到达契约 main」的锚点仍未实现。11-27 有一笔代码修复 `16e3721`（+3/−2）：把分支名传给报告、reflog 解析接受 40–64 位十六进制 SHA —— 两者都不改锚点。`conformance/vectors/README.md` **确被改过**（11-28，`ecbacef`、`a1b590a`），但只改了 pin 陈述（`v1.23.0` → `v1.24.0`）与 schema 范围（`v1…v5` → `v1…v8`）；CT-4 规则段（英文约 83-84 行、中文约 106-107 行：「pin 只在三个时刻移动……契约推送 → 消费方 bump → 消费方推送，同日完成」）**未动**。4J `main` = `origin/main`，`d5cbe59`。 | `git -C KeelBase4J show 16e3721`、`ecbacef`、`a1b590a`；`conformance/vectors/README.md:83-84,106-107`；4J 的 `git status -sb` | **规则上一致**；附注：文件因 pin 抬升被改，读数器有一笔不改锚点的修复。 |
| **D8** | 分两步：先上非阻塞告警作业；12-05 再定阻塞档；G5 在 11-29 不计完成。 | `.github/workflows/g5-artifact-contract.yml` 在 `main` 上（`96e95f44` 11-28 08:14 新增；`679f7222` 11:44；`9d135100` 12:47；合并 `5c38b1f1`）。触发：`workflow_dispatch` 加 `schedule` `43 21 * * *`。运行：`46106908925` success、`46107933541` failure、`46108457725` failure、`46109231688` success（后三次均在 11-28）。四次全是 `workflow_dispatch`；截至 11-29 08:30（+08）**尚未出现定时运行**。没有任何地方把 G5 记为完成；11-28 纪要只记 D8-C。 | `KeelBase/.github/workflows/g5-artifact-contract.yml`；`gh run list --workflow=g5-artifact-contract.yml --json event,conclusion,createdAt`；`git cat-file -t 5c38b1f1`；`notes/项目周例会/2026-11-28.md:151` | **一致**；附注：每日定时尚未跑过，现有绿证均来自手动派发。 |

### 2. 需要订正的记录（文件 + 该改成什么 —— 本件不改）

1. **`KeelBase-Private/KeelBase4J/roadmap.md:464,466`** —— 该句称 v1.23.0 真实读数为 `13:33:06 exact`。那是演示提交 `2ea7f597` 的真实时刻；实际发布的 bump 是 `8f9baa75`，`19:01:58`（`handoff/v1230-bookkeeping-1125.md:31,40,67,69` 已是这么写的）。该句应把发布的 bump 时刻写成 `19:01:58`，或把两笔提交分开、写明哪一笔是发布用的。这正是决策单 D5 更新里已经提过的那句订正。
2. **`KeelBase-Private/notes/项目周例会/2026-11-28.md:151`（和/或决定索引）** —— D5 一行只记「D5-A（4J 跨日记偏差）」。裁定要求一条明写的豁免句，因为 11-26 的同日条款按字面覆盖跨日 bump。拟句在 `cto-1128-decisions-1126.md` D5（「同日条款约束的是契约推送之后的那次消费方 bump……」）。应写进纪要或索引，并带决策单指针。
3. **`handoff/cto-1128-decisions-1126.md` D2 状态行** —— 记 App-X HEAD 为 `d939527`；实际 HEAD 是 `66c3977`（11-27 13:28）。D2「未核」段还说本机连不上 GitHub API；11-29 两次 `gh api` 都成功了。
4. **`handoff/cto-1128-decisions-1126.md` D7** —— 其选项把 `conformance/vectors/README.md:83-84` 与 `:106-107` 说成规则改动会碰的地方。那两段确实未动，但文件本身在 11-28 因 v1.24.0 pin 抬升被改过。任何「README 未被改」的说法现在都不准确；准确说法是「CT-4 规则段未改；文件只改了 pin 陈述与 schema 范围」。
5. **`handoff/cto-1128-decisions-1126.md` D8** —— 它把触发写成「`workflow_dispatch` 加每日定时」。截至本次核对，定时没有产生过运行；记录应写明现有绿证均来自手动派发，每日触发尚未观察到。

> **2026-11-29 已订正。** 应指示，第 1、2 项已在私库改正：`KeelBase4J/roadmap.md` 已把演示提交 `2ea7f597` 的 `13:33:06` 与实际发布 bump `8f9baa75` 的 `19:01:58` 分开写明；11-28 项目周会纪要已补入 D5 豁免句。本件的其余部分仍是 11-29 上午的核对快照。

### 3. 读不到的项与原因

- **D1 —— git 之外的判分人签字。** 只读了 git 可见的记录。没有记录显示有签字；N5 场次记录明写签名节保持空白、不得由他人代签。纸面或仓外的签字，本机读不到。
- **D2 —— VM 当前健康状态。** 本机没有 VM 访问。App-X 仓与 CI 显示没有开 VM 窗口、没有真实编译，但 VM 的电源或屏幕状态未核。
- **D3 —— runner 未来是否恢复。** 不可观察。今天的读数只覆盖 runner API（`offline`）与变量 API（空）。
- **D5 —— roadmap 那一句是否被当作权威。** 仓里能看到冲突；用户是否已在别处把 `13:33:06` 当成已订正，从仓里读不出来。
- **D7 ——「读数器不动」严格到什么程度。** 那笔修复不改锚点；这类修复算不算「动了读数器」，是解释问题，不是读数问题。
- **D8 —— 每日定时为什么没跑。** 只能观察到没有定时运行。GitHub 的调度器可能延迟或跳过；原因本件未定。
- **App-X 真实编译。** 仍然从未跑过；没有编译日志或产物可读。

---

*Sources (all read-only): `D:/Rain6fish/KeelBase-Vue-Pro/handoff/cto-1128-decisions-1126.md`; `KeelBase-Private/notes/项目周例会/2026-11-28.md`; `KeelBase-Private/notes/CTO每周例会/2026-11-28.md`; `KeelBase-Private/notes/CTO每周例会/2026-11-28-下周开发计划.md`; `KeelBase-Private/notes/审计读者/N5-场次记录-2026-11-25.md`; `KeelBase-Private/KeelBase4J/roadmap.md`; `KeelBase-Private/handoff/v1230-bookkeeping-1125.md`; `KeelBase4J` git log/show and `conformance/vectors/README.md`; `KeelBase-App-X` git log plus `gh api` runners/variables and `gh run list`; `KeelBase` `.github/workflows/g5-artifact-contract.yml` and `gh run list`; `D:/Rain6fish/handoff/w14-second-run-1123.sh`, `w14-recipe-1124.md`, `w14-fourth-guard-1128.md`. / 以上均为只读。*
