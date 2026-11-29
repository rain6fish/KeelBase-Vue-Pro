# B line — residual status, 2026-11-29 / B 线剩余项状态页 · 2026-11-29

> **Nature.** Read-only status page. It records what the artifacts say; it rules nothing, changes no plan, decision sheet, roadmap, decision index, claim table or CI, runs no recipe, contacts nobody, commits nothing and pushes nothing. Where a fact is still open, the page says who has to act — it does not act.
>
> **Time point.** Readings taken 2026-11-29 10:10–10:35 (+08). Every SHA, run id, line number and count is a reading of that moment.
>
> **Sources.** `handoff/nextstage-abc-1126.md` §3; `handoff/cto-1128-decisions-1126.md` D5 / D7 / D8; `handoff/abc-b-track-1127.md`; `handoff/ct4-ruling-options-1127.md` §10; `handoff/4j-ct4-crossday-1126.md`; `handoff/g5-advisory-job-1128.md`; `handoff/weekclose-rulings-1129.md`; `handoff/weekclose-next-1130.md`; the three shared memory files `KeelBase-Private/.claude-shared/memory/{ct4-basis-ruling,ct4-4j-crossday-ruling,g5-advisory-first-ruling}.md`; live reads of `KeelBase4J` (git, `scripts/check-push-order.mjs`), `KeelBase` (workflow file, `gh run list`), `KeelBase-Private` (minutes, roadmap, decision index) and the Q5 evidence directory.
>
> **Reading discipline.** A fact is either (a) read from the artifact it names in this session, with the command or line cited, (b) taken from a hand-off file whose own time point is named, or (c) marked **not verified**. A hand-off reading is not promoted to a fresh reading.

---

## English

### 0. One-screen

| Item | State at 2026-11-29 | What still needs a person |
|---|---|---|
| **CT-4** | Basis ruled 2026-11-27 (the contract push is the release tag push; rule unchanged). Both findings recorded: 11-24 as VIOLATION on the order leg (86 s); 11-23 as VIOLATION, outside the three allowed moments. The 4J cross-day case is recorded as a **deviation**, and the carve-out sentence was written into the minutes on 11-29. **No ruling line or sign-off row is signed.** | 1 signature: D5 and D7 on the decision sheet (rule owner / CTO). |
| **G5** | Advisory job built, merged (`5c38b1f1`), and green in CI on manual dispatch (`46106908925`, `46109231688`). **No schedule-triggered run has appeared.** Only one release has readings (`0.1.21`); the D8 condition needs readings from at least two releases. Three pre-promotion defects are unfixed. G5 is not counted complete. | One decision before/at 12-05: schedule a `0.1.22` release window, or rule a one-release deviation; plus when to fix the three defects. |
| **Recipe rerun** | **Not run.** No rerun reading exists. Q5's reproducible delivery baseline does **not** cover it — different anchor, different cells. A standing rule forbids a rerun until a named deliverer and a named project exist. | Name a deliverer and a project, or record "not re-run; document stays `v2-rc`". |

One-line count: **one person can sign D5, D7 (and D8's sign-off row if wanted); the recipe needs one dispatcher/owner to name a deliverer and a slot.** No item names a second signer.

---

### 1. CT-4 — two findings, one basis ruling, one cross-day deviation

#### 1.1 The two findings

| Case | Facts | Evidence |
|---|---|---|
| **2026-11-23 — development-time pin move** | The consumer moved its pin at 13:23:04 and 13:33:06 onto contract commits `1222354` / `fe08a20`; the contract's first push that day was at 19:15:37 (run `45163554143`). The bump precedes the contract push by **5 h 42 min**, and is outside CT-4's three allowed moments. | `handoff/ct4-ruling-options-1127.md:246`; pre-amend reflog lines `1392a671` (13:23:04) and `b6c99418` (13:33:06) in `handoff/abc-b-track-1127.md` §B1 facts |
| **2026-11-24 — `v1.23.0` tag bump** | The shipped bump `8f9baa75` is at 19:01:58; the contract tag `v1.23.0` was pushed at 19:03:24 (**86 s later**); the consumer pushed at 19:04:33. The same commit had reached contract **main** at 19:01:24, 34 s before the bump. | `handoff/ct4-ruling-options-1127.md:245`; `handoff/4j-ct4-crossday-1126.md` §1.1 and §1.5 |

The two are of different kinds: on 11-24 the **order** failed (bump before tag) and the same-day clause held; on the 4J cross-day case (§1.4) the **order** held and the same-day clause failed. The 11-23 case fails both.

#### 1.2 What the 2026-11-26 ruling fixed

`3b08706b` (2026-11-26 23:38:34) records the 11-24 finding **once as a violation** — nothing rewritten, nothing replayed; the ordering constraint (contract push → consumer bump → consumer push, same day) is unchanged. Quoted verbatim in `handoff/4j-ct4-crossday-1126.md` §1.5 (lines 120–124), from `KeelBase-Private/handoff/v1230-push-runbook-1124.md:173-175`. That ruling named only the 11-24 host-line instance; it did not name the 11-23 move or the 4J cross-day bump.

#### 1.3 The 2026-11-27 basis ruling and where it is recorded

The user ruled **A**: the "contract push" is the **release tag push**; the rule is unchanged; no code change. The ruling record is `handoff/ct4-ruling-options-1127.md` §10 — English at lines 241–253, Chinese at lines 257–269 — and states 11-24 as VIOLATION on the order leg, 11-23 as VIOLATION and outside the three allowed moments, and that the reader will keep printing VIOLATION as the intended reading.

The decision sheet carries the same ruling as a note (`handoff/cto-1128-decisions-1126.md:251`), but its **ruling line is blank** (`:253`), and the **sign-off register is blank** (`:348-359`). The shared memory file says the same: `KeelBase-Private/.claude-shared/memory/ct4-basis-ruling.md` ("规则不动 … 决策材料见 `handoff/ct4-ruling-options-1127.md` §10").

Reader state, read today: `KeelBase4J/scripts/check-push-order.mjs` still measures against the tag push (comment at `:12`), has no CI wiring (`grep -rn "push-order" .github` returns nothing; the repository has only `ci.yml` and `release.yml`), and its last change is `16e3721` (branch-name reporting and 40–64-hex reflog SHAs — not an anchor change). `KeelBase4J` `main` = `origin/main` at `060bd13`, clean.

#### 1.4 The 4J cross-day bump: deviation + carve-out

| Record | Where it is written now | Status |
|---|---|---|
| Deviation category (D5 = A) | `KeelBase-Private/notes/项目周例会/2026-11-28.md:151` — "`D5`-A（4J 跨日记偏差）" | Written |
| Cross-day carve-out sentence | `KeelBase-Private/notes/项目周例会/2026-11-28.md:152` — "D5 豁免句（2026-11-27 裁定，2026-11-29 补录）：同日条款约束的是契约推送之后的那次消费方 bump…" | Written 11-29, commit `fb947460` |
| Roadmap time correction | `KeelBase-Private/KeelBase4J/roadmap.md:464,466` — separates the demo commit `2ea7f597` at `13:33:06` from the shipped bump `8f9baa75` at `19:01:58` | Corrected 11-29, same commit `fb947460` |
| Ruling line on the decision sheet | `handoff/cto-1128-decisions-1126.md:201` — "Ruling: ☐ A ☐ B ☐ C \| Signed / date: ____" | **Blank — unsigned** |
| Sign-off register | `handoff/cto-1128-decisions-1126.md:348-359` — all eight rows blank | **Blank — unsigned** |

So the **wording** the 11-27 ruling required (a deviation plus an explicit carve-out) now exists in the minutes and the roadmap, but the **signature** does not: by the sheet's own rule, "the ruling line stays blank until a person signs it" (`:197`). The shared memory file still says "豁免句尚未签在裁定行上" (`ct4-4j-crossday-ruling.md`).

The 11-29 morning audit had flagged both gaps (`handoff/weekclose-rulings-1129.md` §0 and §2, items 1–2) and records that the correction was applied the same morning (`:47`). I re-read the two files today and confirmed the corrected text at the lines above.

#### 1.5 Two record-level gaps a signer should know about

1. **Decision index has no entry for any of the three B-line rulings.** The last numbered decision is `D69`, and the index itself says the next empty number is `D70` (`KeelBase-Private/KeelBase-Vue-Pro/决定索引.md:108`). The CT-4 basis, the G5 two-step and the 4J cross-day deviation live only in hand-off files, the minutes and the decision sheet.
2. **D68 and the CT-4 record frame the same 11-23 commits differently.** `决定索引.md:104` (D68) records the two 11-23 pin moves (`c060ecf5`→`1222354`, `2ea7f597`→`fe08a20`) as **authorized work** confirmed by the user on 11-23, with no mention of push order. The CT-4 record at `ct4-ruling-options-1127.md:246` calls the same move a **VIOLATION** outside the three allowed moments. The two answer different questions (authorization versus order/timing) and neither reconciles the other; a later reader will see both.

---

### 2. G5 — advisory job live, blocking condition not met

#### 2.1 Built, merged, on `main`

`KeelBase/.github/workflows/g5-artifact-contract.yml` (231 lines) was added by `96e95f44`, revised by `679f7222` and `9d135100`, and merged as `5c38b1f1` on the user's explicit instruction. `KeelBase` `main` is 0 ahead / 0 behind `origin/main`. It is a separate workflow — not a job in `ci.yml`, not triggered by push, pull request or release — with `workflow_dispatch` plus a daily schedule (`43 21 * * *` UTC = 05:43 +08). No secrets; Central and the peer repository are read anonymously.

#### 2.2 CI runs (read today with `gh run list`, all on `main`)

| Run | Event | Conclusion | Reading |
|---|---|---|---|
| `46106908925` | `workflow_dispatch` | **success** (13 s) | `0.1.21`, three coordinates 200, each observed `v1.23.0` = pin, sha256 matches |
| `46107933541` | `workflow_dispatch` | **failure** (13 s) | Negative control: `expect=v9.9.9` → all three MISMATCH, exit 1. The intended red |
| `46108457725` | `workflow_dispatch` | **failure** (6 m 15 s) | Upstream HTTP 429 from Central; fixed by `9d135100` (bounded requests, wait out the 429, always run the check) |
| `46109231688` | `workflow_dispatch` | **success** (42 s) | Three 200s, three matches, sha256 all matched |

**No `schedule`-event run exists.** The daily trigger is configured but has produced no run as of 10:16 +08 on 11-29. This matches the 11-29 morning audit (`handoff/weekclose-rulings-1129.md` D8 row) and the next-week plan (`handoff/weekclose-next-1130.md` §1 item 3, §5.2). Why the scheduler has not fired is **not determined** from here.

#### 2.3 The condition D8 attaches to 12-05

D8 option C requires the blocking decision at the 12-05 review "on at least two releases of readings", and the three defects fixed before any promotion to blocking. Today:

- **Releases with readings: one.** `v0.1.21` (latest tag; `git tag --sort=-v:refname` → `v0.1.21`, `v0.1.20`, …). `0.1.22` exists only as `0.1.22-SNAPSHOT` (`KeelBase4J/pom.xml:16`), with no release window scheduled.
- **Defects open: three.** Manifest-section parsing past the main section's blank line; a thrown error reported the same way as "undeclared"; unbounded zip inflation. All three are on the pre-promotion list (`handoff/cto-1128-decisions-1126.md` D8; `handoff/g5-advisory-job-1128.md` §5).
- **G5 status: not complete.** Every record says so — D8, the advisory-job report §8, the memory file `g5-advisory-first-ruling.md` ("不要把 G5 记成「已落地的闸」"), and the next-week plan's "do not count G5 as complete".

So on the artifact, the 12-05 blocking decision cannot meet its own stated condition unless a second release's readings exist or the user rules a different basis. This page records the gap; it does not choose between those paths.

---

### 3. Recipe rerun — not run, and Q5 does not cover it

#### 3.1 It has not been run

- The delivery record states it plainly: "本轮**未重复覆盖**；recipe 仍是 `v2-rc`（复跑未跑）" (`D:/Rain6fish/handoff/recipe-delivery-1123.md` header).
- N1–N4 are four empty cells: "四格全部「未跑」" (`handoff/abc-b-track-1127.md:429`); DR-3 / DR-9 "从未在任何一次运行中量过" (`:430`).
- No rerun record exists in the hand-offs read today. The only files that mention `v2-final` are decision material (`abc-b-track-1127.md:475,478`; `nextstage-abc-1126.md:36,155,180`), not a result.
- The delivered copy on the delivery machine was last read on 2026-11-23 (793 lines, sha256 `35f076b7…`, marker `1f409a26…`). Its current hash is **not verified** (no SSH this session).

#### 3.2 What Q5 is

Q5 is the **reproducible delivery baseline, core half** — one run of `scripts/delivery-baseline.sh` on clean checkouts of three repositories at recorded HEADs `KeelBase` `c7f329ab`, `KeelBase4J` `b8caa43`, `KeelBase-Vue-Pro` `be88b997` (`D:/Rain6fish/KeelBase/handoff/q5-delivery-baseline-1128.md:50-52`). The core-half summary reads **6 PASS / 0 FAIL / 0 unverified** at 2026-11-28T06:17Z (`D:/Rain6fish/KeelBase/handoff/q5-baseline-1128/evidence/SUMMARY.md`): clean checkout, CI at the pinned commits, `check:all` 36/36, e2e exit 0, release rehearsal image built, evidence directory complete. The audit-reader half reads **3 PASS / 0 FAIL** at 07:54Z (`evidence-audit/SUMMARY.md`), adding the twelve-cell audit reading. Counting distinct criteria across both, seven all pass. The ceiling is **E3, no E4** — non-human run.

#### 3.3 Does Q5 cover the recipe rerun? No

| | Q5 baseline | Recipe rerun (B-3) |
|---|---|---|
| Anchor | Three repos' GitHub `main` at the Q5 HEADs | `cdae38ea` (the recipe's own anchor) |
| Object | Workspace: CI, `check:all`, e2e, rehearsal, audit-reader | Delivery machine: 4J `v0.1.8` installed locally, PG + Redis stack, host gate |
| Cells | The minutes §十一 core half | N1–N4 (marker, indices, restart order, `runNN` dirs) + DR-3 / DR-9 readings |
| Evidence ceiling | E3, non-human | E3 for R2–R5; E4 only if the optional R6 (non-participant + independent machine) is run |

Q5 reduces the risk that "a clean checkout can build and run" — but it measures none of the recipe's four cells or DR-3 / DR-9, and it does not run at `cdae38ea` with 4J `v0.1.8`. The recipe's own material says exactly this: "复跑成功证明 recipe 能复现交付基线，不证明当前版本线可用" (`handoff/abc-b-track-1127.md:432`). **Verdict: not covered; a separate run is still owed if `v2-final` is ever to be claimed.**

#### 3.4 It is not to be run now

A standing rule in the next-week plan: "No recipe re-run until a named deliverer and a named project exist" — basis Q7 (11-28) and minutes §十一 #5 (`handoff/weekclose-next-1130.md:76`; Chinese `:211`). So the correct state is not "overdue" but "blocked on a named person and project". Until those exist, the document stays `v2-rc` and no cell may be marked "re-run".

#### 3.5 What remains

Either (a) a named deliverer and a named project, running R2–R5 on the delivered copy and producing a report that carries the marker and sha256, or (b) the paste-ready "not re-run" record already drafted at `handoff/abc-b-track-1127.md:482-488`, published in the close-out. Both are a person's call; the AI side (render and delivery) is done.

---

### 4. Conclusion — closeable versus person-gated

**Can be closed as readings/records now (no further work needed for the fact to be true):**

1. G5 step one: advisory job built, merged and green on manual dispatch (§2.1–§2.2).
2. The 11-29 bookkeeping corrections: the 4J cross-day carve-out sentence and the roadmap time separation (§1.4).
3. The CT-4 basis ruling **as a decision** (tag push, rule unchanged) — and the reader left tag-only, consistent with it (§1.3).

**Requires a signature (one person, rule owner / CTO):**

- **D5** (4J cross-day deviation + carve-out) — ruling line blank at `handoff/cto-1128-decisions-1126.md:201`.
- **D7** (CT-4 basis) — ruling line blank at `:253`.
- **D8** sign-off row, if the G5 direction is to be made binding rather than "decided" — register blank at `:348-359`.
- These three can be signed by the same person; none names a second signer. Until signed, the sheet is "decided, unsigned", and a later session can treat any ruling as a suggestion (`handoff/weekclose-next-1130.md` §5.8).

**Requires a decision (CTO / user):**

- **G5's 12-05 basis.** Either schedule a `0.1.22` release in 11-30–12-04 so the two-release condition is met, or rule a one-release deviation explicitly. The three pre-promotion defects must be fixed either way (§2.3).
- **Whether to enter the three rulings into the decision index** as `D70` onward; today they are only in hand-off files and minutes (§1.5).

**Requires a name and a slot (dispatcher / user):**

- **Recipe rerun.** Name a deliverer and a project, or publish the "not re-run" record; keep `v2-rc` meanwhile (§3.4–§3.5).

**Not B-line work, listed only to avoid re-litigating:** N5 criterion 5's signature (D1, the scorer's), the App-X compile gate (D2/D3, 12-05), W1.4's fourth window (unscheduled, D4). They bear on the same close-out but are not part of CT-4 / G5 / recipe.

---

### 5. Not verified, and the boundaries of this page

- **The delivery machine's current recipe hash** — no SSH this session; the 11-23 reading is cited, not re-read.
- **Any signature outside git** — only git-visible records and files were read; a paper or out-of-repo signature cannot be observed here. D1's scorer signature in particular is outside this page's scope.
- **Why the G5 daily schedule has not fired** — only the absence of a scheduled run is observable; GitHub's scheduler can delay or skip, and the cause is not determined.
- **Central's live bytes** — not re-downloaded; the match readings are the CI logs of runs `46106908925` and `46109231688`.
- **The 4J push-order reader was not re-run** — this page reads its code and prior readings only, per the read-only boundary.
- **`KeelBase4J`'s CI status at `060bd13`** — not re-read for this page; the Q5 baseline's CI reading belongs to `b8caa43`, an earlier HEAD.

*Read-only. Nothing was ruled, scheduled, committed or pushed. The only file written is this one. / 只读。未裁定、未排期、未提交、未推送；唯一写入的文件是本件。*

---

## 中文

### 零、一屏

| 项 | 2026-11-29 的状态 | 仍需人做的事 |
|---|---|---|
| **CT-4** | 基准已于 2026-11-27 裁定（契约推送 = 发布 tag 推送；规则不动）。两条发现均已记：11-24 按顺序腿记 VIOLATION（86 秒）；11-23 记 VIOLATION，且不在三个允许时刻内。4J 跨日一案按**偏差**登记，豁免句已于 11-29 写进纪要。**裁定行与签字登记仍空。** | 1 个签字：决策单上的 D5 与 D7（规则所有者 / CTO）。 |
| **G5** | 告警作业已建、已合入（`5c38b1f1`）、手动触发在 CI 跑绿（`46106908925`、`46109231688`）。**尚未出现定时触发的运行。** 只有一次发布有读数（`0.1.21`）；D8 的条件要求至少两次发布的读数。升阻塞前必修的三条缺陷未修。G5 不计完成。 | 12-05 前或当日一个决定：排一次 `0.1.22` 发布窗口，或裁定按一次发布作决定；另定三条缺陷何时修。 |
| **recipe 复跑** | **未跑。** 没有任何复跑读数。Q5 的可复现交付基线**不覆盖**它 —— 锚点不同、格子不同。现行规则：在出现具名交付者与具名项目之前不排复跑。 | 指定交付者与项目，或发布「未复跑」记录，保持 `v2-rc`。 |

一句话计人：**同一人可签 D5、D7（以及若要的话 D8 的签字行）；recipe 需派活方一人定人、定时段。** 未发现需要第二个签字人的项。

---

### 一、CT-4 —— 两条发现、一个基准裁定、一条跨日偏差

#### 1.1 两条发现

| 案件 | 事实 | 出处 |
|---|---|---|
| **2026-11-23 开发期挪 pin** | 消费方在 13:23:04 与 13:33:06 把 pin 挪到契约提交 `1222354` / `fe08a20`；契约当天首次推送在 19:15:37（run `45163554143`）。bump 早于契约推送 **5 小时 42 分**，且不在 CT-4 三个允许时刻内。 | `handoff/ct4-ruling-options-1127.md:246`；amend 前 reflog 行 `1392a671`（13:23:04）与 `b6c99418`（13:33:06），见 `handoff/abc-b-track-1127.md` §B1 事实表 |
| **2026-11-24 `v1.23.0` tag bump** | 实际发布的 bump `8f9baa75` 在 19:01:58；契约 tag `v1.23.0` 于 19:03:24 推送（**晚 86 秒**）；消费方 19:04:33 推送。同一提交已在 19:01:24 到达契约 **main**，比 bump 早 34 秒。 | `handoff/ct4-ruling-options-1127.md:245`；`handoff/4j-ct4-crossday-1126.md` §1.1 与 §1.5 |

两者性质不同：11-24 是**顺序**不成立（bump 早于 tag），同日成立；4J 跨日案（§1.4）是**顺序**成立、同日不成立。11-23 两条都不成立。

#### 1.2 2026-11-26 裁定定了什么

`3b08706b`（2026-11-26 23:38:34）把 11-24 那条**记一次违规** —— 不改写、不重放；顺序约束（契约推 → 消费方 bump → 消费方推，同日）不变。逐字引文见 `handoff/4j-ct4-crossday-1126.md` §1.5（第 120–124 行），原始出处 `KeelBase-Private/handoff/v1230-push-runbook-1124.md:173-175`。该裁定只点名 11-24 宿主线那一案，没有点名 11-23 的挪动，也没有点名 4J 跨日 bump。

#### 1.3 2026-11-27 基准裁定与记法位置

用户裁定**选 A**：「契约推送」= **发布 tag 推送**；规则不动；不改代码。裁定记录在 `handoff/ct4-ruling-options-1127.md` §10 —— 英文第 241–253 行、中文第 257–269 行 —— 写明 11-24 按顺序腿记 VIOLATION、11-23 记 VIOLATION 且不在三个允许时刻内，并写明读数器复跑仍判 VIOLATION 是本裁定下的预期读数。

决策单以注记形式记了同一裁定（`handoff/cto-1128-decisions-1126.md:251`），但**裁定行是空的**（`:253`），**签字登记表也是空的**（`:348-359`）。共享记忆文件同样如此记：`KeelBase-Private/.claude-shared/memory/ct4-basis-ruling.md`（「规则不动 …… 决策材料见 `handoff/ct4-ruling-options-1127.md` §10」）。

读数器现状（今天读）：`KeelBase4J/scripts/check-push-order.mjs` 仍按 tag 推送量顺序（注释在 `:12`），无 CI 接线（`grep -rn "push-order" .github` 无命中；仓内只有 `ci.yml` 与 `release.yml`），最后一次改动是 `16e3721`（按分支名报数、接受 40–64 位十六进制 reflog —— 不改锚点）。`KeelBase4J` 的 `main` = `origin/main` = `060bd13`，工作树干净。

#### 1.4 4J 跨日 bump：偏差与豁免

| 记录 | 现在写在哪 | 状态 |
|---|---|---|
| 偏差类别（D5 选 A） | `KeelBase-Private/notes/项目周例会/2026-11-28.md:151` ——「`D5`-A（4J 跨日记偏差）」 | 已写 |
| 跨日豁免句 | `KeelBase-Private/notes/项目周例会/2026-11-28.md:152` ——「D5 豁免句（2026-11-27 裁定，2026-11-29 补录）：同日条款约束的是契约推送之后的那次消费方 bump……」 | 11-29 补录，提交 `fb947460` |
| roadmap 时刻订正 | `KeelBase-Private/KeelBase4J/roadmap.md:464,466` —— 把演示提交 `2ea7f597` 的 `13:33:06` 与实际发布 bump `8f9baa75` 的 `19:01:58` 分开写明 | 11-29 订正，同一提交 `fb947460` |
| 决策单裁定行 | `handoff/cto-1128-decisions-1126.md:201` ——「Ruling: ☐ A ☐ B ☐ C ｜ Signed / date: ____」 | **空白 —— 未签** |
| 签字登记表 | `handoff/cto-1128-decisions-1126.md:348-359` —— 八行全空 | **空白 —— 未签** |

也就是说，11-27 裁定要求的**措辞**（偏差加一条明写豁免）现在已在纪要与 roadmap 里，但**签字**没有：按决策单自己的规则，「裁定行在有人签字之前保持空白」（`:197`）。共享记忆文件仍写着「豁免句尚未签在裁定行上」（`ct4-4j-crossday-ruling.md`）。

11-29 上午的核对曾指出这两处缺口（`handoff/weekclose-rulings-1129.md` §0 与 §2 第 1–2 项），并记录当日上午已订正（`:47`）。我今天重读了两份文件，确认订正文字就在上述行。

#### 1.5 签字人应知道的两处账目缺口

1. **决定索引里没有任何一条 B 线裁定的条目。** 最后一个编号是 `D69`，索引自己写明下一个空号是 `D70`（`KeelBase-Private/KeelBase-Vue-Pro/决定索引.md:108`）。CT-4 基准、G5 两步走、4J 跨日偏差只存在于交接件、纪要与决策单里。
2. **D68 与 CT-4 记录对同一批 11-23 提交的表述不同。** `决定索引.md:104`（D68）把 11-23 的两次 pin 前移（`c060ecf5`→`1222354`、`2ea7f597`→`fe08a20`）记为**用户 11-23 确认的授权工作**，未提推送顺序。CT-4 记录（`ct4-ruling-options-1127.md:246`）把同一次挪动记为**VIOLATION**，且不在三个允许时刻内。两条回答的是不同问题（授权 vs 顺序/时间），彼此没有对照；后来的读者会同时看到两种说法。

---

### 二、G5 —— 告警作业已上线，阻塞条件未满足

#### 2.1 已建、已合入、在 `main` 上

`KeelBase/.github/workflows/g5-artifact-contract.yml`（231 行）由 `96e95f44` 新增，经 `679f7222`、`9d135100` 修订，按用户明确同意合并为 `5c38b1f1`。`KeelBase` 的 `main` 领先/落后 `origin/main` 均为 0。它是独立工作流 —— 不是 `ci.yml` 里的作业，也不由 push、PR 或发布触发 —— 触发方式是 `workflow_dispatch` 加每日定时（`43 21 * * *` UTC，即 05:43 +08）。无 secret；Central 与兄弟仓均匿名读取。

#### 2.2 CI 运行（今天用 `gh run list` 读，全在 `main` 上）

| Run | 事件 | 结论 | 读数 |
|---|---|---|---|
| `46106908925` | `workflow_dispatch` | **success**（13 秒） | `0.1.21`，三坐标 200，各自观测 `v1.23.0` = pin，sha256 一致 |
| `46107933541` | `workflow_dispatch` | **failure**（13 秒） | 负向对照：`expect=v9.9.9` → 三个全 MISMATCH、exit 1。属预期的红 |
| `46108457725` | `workflow_dispatch` | **failure**（6 分 15 秒） | Central 回 HTTP 429；由 `9d135100` 修正（有界请求、等 429 退潮、核对步照跑） |
| `46109231688` | `workflow_dispatch` | **success**（42 秒） | 三个 200、三个一致、三次 sha256 全部对上 |

**不存在 `schedule` 事件的运行。** 每日定时已配置，但截至 11-29 10:16 +08 一次都没有跑。这与 11-29 上午核对（`handoff/weekclose-rulings-1129.md` D8 行）和下周计划（`handoff/weekclose-next-1130.md` §1 第 3 条、§5.2）一致。调度器为什么没触发，从本机**无法判定**。

#### 2.3 D8 给 12-05 挂的条件

D8 的方案 C 要求 12-05 复核凭「至少两次发布的读数」作阻塞决定，并在任何升阻塞动作之前修好三条缺陷。今天：

- **有读数的发布：一次。** `v0.1.21`（最新 tag；`git tag --sort=-v:refname` → `v0.1.21`、`v0.1.20` ……）。`0.1.22` 只以 `0.1.22-SNAPSHOT` 存在（`KeelBase4J/pom.xml:16`），没有排发布窗口。
- **缺陷：三条未修。** 清单解析越过主段空行；抛错与「未声明」报成同一结果；zip 解压无上限。三条都在升阻塞前的必修清单上（`handoff/cto-1128-decisions-1126.md` D8；`handoff/g5-advisory-job-1128.md` §5）。
- **G5 状态：不计完成。** 所有记录都这么写 —— D8、告警作业报告 §8、记忆文件 `g5-advisory-first-ruling.md`（「不要把 G5 记成『已落地的闸』」），以及下周计划的「不把 G5 计为完成」。

所以按实物，12-05 的阻塞决定在出现第二次发布的读数之前、或用户另裁一个基准之前，凑不齐它自己写明的条件。本页只记这个缺口，不在两条路之间作选择。

---

### 三、recipe 复跑 —— 未跑，且 Q5 不覆盖它

#### 3.1 确实没跑

- 下发记录写得很直白：「本轮**未重复覆盖**；recipe 仍是 `v2-rc`（复跑未跑）」（`D:/Rain6fish/handoff/recipe-delivery-1123.md` 抬头）。
- N1–N4 四格全空：「四格全部『未跑』」（`handoff/abc-b-track-1127.md:429`）；DR-3 / DR-9「从未在任何一次运行中量过」（`:430`）。
- 今天读到的交接件里没有复跑记录。提到 `v2-final` 的文件都只是决策材料（`abc-b-track-1127.md:475,478`；`nextstage-abc-1126.md:36,155,180`），不是结果。
- 交付机上的副本最后一次读数是 2026-11-23（793 行、sha256 `35f076b7…`、marker `1f409a26…`）。它当前的哈希**未核**（本会话未 SSH）。

#### 3.2 Q5 是什么

Q5 是**可复现交付基线·核心半** —— 在三个仓的干净检出上跑一次 `scripts/delivery-baseline.sh`，钉住的 HEAD 是 `KeelBase` `c7f329ab`、`KeelBase4J` `b8caa43`、`KeelBase-Vue-Pro` `be88b997`（`D:/Rain6fish/KeelBase/handoff/q5-delivery-baseline-1128.md:50-52`）。核心半在 2026-11-28T06:17Z 读作 **6 PASS / 0 FAIL / 0 未核验**（`D:/Rain6fish/KeelBase/handoff/q5-baseline-1128/evidence/SUMMARY.md`）：干净检出、各 pin 提交上的 CI、`check:all` 36/36、e2e exit 0、发布彩排出镜像、证据目录齐全。审计读者半在 07:54Z 读作 **3 PASS / 0 FAIL**（`evidence-audit/SUMMARY.md`），补上十二格审计读数。两半去重后共七条判据全过。上限是 **E3、无 E4** —— 非真人运行。

#### 3.3 Q5 覆盖 recipe 复跑吗？不覆盖

| | Q5 基线 | recipe 复跑（B-3） |
|---|---|---|
| 锚点 | 三仓 GitHub `main` 在 Q5 的 HEAD | `cdae38ea`（recipe 自己的锚点） |
| 对象 | 工作区：CI、`check:all`、e2e、彩排、审计读者 | 交付机：本机装 4J `v0.1.8`、PG + Redis 栈、宿主门禁 |
| 格子 | 纪要 §十一 的核心半 | N1–N4（marker、下标、重启顺序、`runNN` 目录）+ DR-3 / DR-9 读数 |
| 证据上限 | E3，非真人 | R2–R5 为 E3；只有可选的 R6（未参与者 + 独立机器）才到 E4 |

Q5 降低了「干净检出能构建、能跑」这一风险 —— 但它没有量 recipe 的四格或 DR-3 / DR-9，也没有在 `cdae38ea` 上用 4J `v0.1.8` 跑。recipe 自己的材料正是这么说的：「复跑成功证明 recipe 能复现交付基线，不证明当前版本线可用」（`handoff/abc-b-track-1127.md:432`）。**结论：未被覆盖；若日后要宣称 `v2-final`，仍欠一次单独复跑。**

#### 3.4 现在不跑

下周计划有一条现行规则：「无具名交付者、无具名项目前不排 recipe 复跑」—— 依据 Q7（11-28）与纪要 §十一 第 5 条（`handoff/weekclose-next-1130.md:76`；中文 `:211`）。所以正确状态不是「逾期」，而是「阻塞在具名的人与项目上」。在这些出现之前，文档保持 `v2-rc`，任何格不得标「已复跑」。

#### 3.5 还差什么

要么 (a) 指定具名交付者与具名项目，在已下发的副本上跑 R2–R5，产出一份带回 marker 与 sha256 的报告；要么 (b) 发布已经拟好的「未复跑」记录（`handoff/abc-b-track-1127.md:482-488`）。两条都由人定；AI 侧（渲染与下发）已完成。

---

### 四、结论 —— 可结的与必须由人拍的

**现在就能作为读数/记录结掉的（事实已成立，不需再做工作）：**

1. G5 第一步：告警作业已建、已合入、手动派发跑绿（§2.1–§2.2）。
2. 11-29 的记账订正：4J 跨日豁免句与 roadmap 时刻分离（§1.4）。
3. CT-4 基准**作为一项决定**（tag 推送、规则不动）—— 且读数器维持只取 tag，与之一致（§1.3）。

**需要签字（一人：规则所有者 / CTO）：**

- **D5**（4J 跨日偏差 + 豁免）—— 裁定行空于 `handoff/cto-1128-decisions-1126.md:201`。
- **D7**（CT-4 基准）—— 裁定行空于 `:253`。
- **D8** 的签字行（若要 G5 的方向成为有约束力的记录而非「已决定」）—— 登记表空于 `:348-359`。
- 这三项可由同一人签；没有任何一项点名第二签字人。未签之前，决策单处于「已决定、未签」状态，后来的会话可以把任一条当建议重开（`handoff/weekclose-next-1130.md` §5.8）。

**需要作决定（CTO / 用户）：**

- **G5 的 12-05 基准。** 要么在 11-30–12-04 排一次 `0.1.22` 发布以满足两次发布条件，要么明确裁定按一次发布作决定（这是对 D8 的偏离，须写明）。无论哪条，三条缺陷都要修（§2.3）。
- **是否把三条裁定登记进决定索引**（`D70` 起）；今天它们只在交接件与纪要里（§1.5）。

**需要定人与时段（派活方 / 用户）：**

- **recipe 复跑。** 指定交付者与项目，或发布「未复跑」记录；期间保持 `v2-rc`（§3.4–§3.5）。

**不属于 B 线、列出只为避免重开：** N5 判据 5 的签字（D1，归判分人）、App-X 编译门（D2/D3，12-05）、W1.4 第四窗（未排，D4）。它们与同一次收口有关，但不是 CT-4 / G5 / recipe 的一部分。

---

### 五、未核项与本页边界

- **交付机当前的 recipe 哈希** —— 本会话未 SSH；引用的是 11-23 的读数，没有重读。
- **任何 git 之外的签字** —— 只读了 git 可见的记录与文件；纸面或仓外的签字本机看不到。尤其 D1 的判分人签字不在本页范围内。
- **G5 每日定时为何没跑** —— 只能观察到没有定时运行；GitHub 的调度器可能延迟或跳过，原因本页未定。
- **Central 的实时字节** —— 未重新下载；match 读数来自 run `46106908925` 与 `46109231688` 的 CI 日志。
- **4J 推送顺序读数器未复跑** —— 本页只读其代码与既有读数，遵循只读边界。
- **`KeelBase4J` 在 `060bd13` 的 CI 状态** —— 本页未重读；Q5 基线里的 CI 读数属于 `b8caa43`，是更早的 HEAD。

*只读。未裁定、未排期、未提交、未推送；唯一写入的文件是本件。*
