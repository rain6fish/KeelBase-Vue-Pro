# 2026-11-30–12-06 To-Do and the 12-05 Node / 2026-11-30–12-06 待办与 12-05 节点

> **Nature.** Read-only planning output for the 2026-11-29 week close. It does not change the week plan, the minutes, the roadmap, the decision index or the claim table, and it rules nothing. Every "owner" is a kind (person / AI session / scorer), never a name chosen here.
>
> **Boundary.** Read-only. No repository was modified except this file; nothing was committed or pushed; nobody was contacted; no scheduled task was created. `D:/Rain6fish/KeelBase-Private/**` was read only.
>
> **Evidence cutoff.** 2026-11-29 08:31 (+08) / 00:31 UTC. Live readings taken today: App-X runner and variable state (`gh api`), the latest App-X compile run (`45990092731`), the G5 workflow's run list, KeelBase `origin/main`, KeelBase4J tags and `pom.xml`.
>
> **Sources.** `notes/CTO每周例会/2026-11-28-下周开发计划.md` (the single source for this week's tasks); `2026-11-28.md` §五/§十一/§十二/§十六/§十七; `2026-11-21.md` §15 (P0-4); `handoff/cto-1128-decisions-1126.md` (D1–D8); `handoff/abc-c-appx-1205-1127.md` (the 12-05 review pack); `handoff/g5-advisory-job-1128.md`; `handoff/w14-fourth-guard-1128.md`; `handoff/q9-taglineage-1129.md`; `handoff/q10-conformance-pin-1129.md`; `handoff/q13-vuepro-429-1129.md`; `D:/Rain6fish/handoff/p0-4-reconcile-1122.md`.
>
> **Naming.** Q-numbers are the week plan's. D-numbers are the decision sheet's (D6 = the close-out list's D2, D7 = its D3, D8 = its D4). They are not interchangeable.
>
> **Amendment, 2026-11-30.** §1 items 2–3, §2's 04:05–04:30 "If unobservable" cell, §3's P3 and P4 rows, §4's App-X not-doing row and §5.1–§5.4 are updated to the 2026-11-30 state: two post-guard compiles succeeded on 2026-11-29, the user ruled on 11-30 that the 12-05 review counts run `46218245509` (`D:/Rain6fish/handoff/review-1205-agenda-1130.md` §2 S1), and the G5 schedule has fired twice. Every other section keeps its 2026-11-29 readings.
>
> **2026-11-30 补正。** §1 第 2、3 条、§2 04:05–04:30 行的「观察不到时怎么写」格、§3 的 P3 与 P4 行、§4 的 App-X 不做行与 §5.1–§5.4，已按 2026-11-30 的现场更新：2026-11-29 守卫之后两次编译成功，用户 11-30 已裁复核认 run `46218245509`（`D:/Rain6fish/handoff/review-1205-agenda-1130.md` §二 S1），且 G5 定时其后已触发两次。其余各节保留 2026-11-29 的读数。

---

## English

### 1. One-screen conclusion

1. **The week's task table is almost empty before the week starts.** Twelve of the thirteen Q items already have outcomes recorded in the repositories or the plan (Q1–Q7, Q9–Q13). Only **Q8** (TS/Java differential-verification design document) is still scheduled, due 12-06. The real load of 11-30–12-06 is therefore not the Q table; it is the three dated nodes below plus items the plan does not carry.
2. **App-X's D3-A evidence exists and is ruled to count.** Two compiles ran after the guard on 2026-11-29, both on head `1816cf90`: run `46218245509` (157 s) and run `46228697268` (125 s), each `android-compile: success` with the CLI's success-marker lines; neither uploaded artifacts. On 2026-11-30 the user ruled that the 12-05 review counts `46218245509` (「认这条 run」). The 12-05 record cites that run; it must not be written as "not met and not observable". Neither run proves a usable package.
3. **The G5 blocking decision cannot be taken on its own stated condition.** D8-C requires **at least two releases of readings** at 12-05. Only one release has readings (`0.1.21`, run `46106908925` and `46109231688`); the next release (`0.1.22`) exists only as `0.1.22-SNAPSHOT` and no release window is scheduled. Two further facts: the advisory job's **schedule has fired twice** — `46216807688` (2026-11-29) and `46344065705` (2026-11-30), both success, both reading `0.1.21` — and the three defects required before promotion were fixed on 11-29 (`0aa7660f`, merged to KeelBase's local main as `2ff2e970`, 13/13 targeted tests), so that leg of the precondition stands met. Only the second release's readings are still missing. The 12-05 outcome is therefore "condition not met — decision deferred", unless the user rules a different basis.
4. **Three results are done but not recorded where the week plan expects them.** Q1 (KeelBase `test` green, commit `6acd5a65`), Q2 (4J pin `v1.24.0`, `pom.xml` `0.1.22-SNAPSHOT`) and Q3 (README rows now `v0.1.21`/`v1.23.0` and `main`/`v1.24.0`) have no result block in `2026-11-28-下周开发计划.md`. Q6 and Q7 were recorded in the claims table only.
5. **Two dated 12-05 items are not in this week's plan at all.** P0-4's "AI execution entry inventory" was due 12-05 and its deliverable exists (`p0-4-reconcile-1122.md`, 26 server-side entries with governance status), but no row says who records the acceptance. The A-line branch `claude/pensive-hofstadter-73a508` has since been merged into `main` (`f25176b22f`, `ddd5d7d309`; tip `4ae379c263`), so only the dated row is owed.
6. **Nothing in this file was executed.** It is a schedule and a reading list, not a result.

### 2. 12-05 — the day, in order

Assumption stated, not decided: the CTO weekly is an unattended Saturday session that opened at 04:03 on 2026-11-28. 2026-12-05 is also a Saturday. If a human-hosted review is intended instead, the host is not named anywhere — see §5, item 1.

| Time (+08) | Who | Action | Criterion | If unobservable |
|---|---|---|---|---|
| 03:45–04:00 | AI session (preparer) | Take three dated readings: (a) App-X `actions/runners`, `actions/variables`, latest `compile` run's job conclusions; (b) G5 advisory runs — ids, conclusions, and **which release versions** each covers; (c) KeelBase4J latest `v*` tag | Three dated lines, each with the command used | Record what is missing as "not read", never as "not there" |
| 04:03 | Weekly opens | — | — | — |
| 04:05–04:30 | AI session (CTO), then the user for any ruling | **App-X review (N9 / P0-2).** One question: is the compile gate usable? | D3-A wording: one `compile` success — a dispatched `android-compile` job with `conclusion: success`, plus the run id, head SHA and the CLI's success-marker line from the log | If no new qualifying run appears on 12-05, cite the ruled 2026-11-29 run (`46218245509`, head `1816cf90…`, 157 s, marker lines) as the recorded evidence. Reserve the "not met and not observable" template for a regression in which no qualifying run exists at all; under that regression, state the attached consequence: App-X **freezes to documents** (2026-11-23 ruling), and renewing is a new decision |
| 04:30–04:50 | AI session (CTO), user rules | **G5 blocking decision (D8 step 2)** | Precondition per D8-C: readings from **at least two releases**, and the manifest-section, error-reporting and inflate-bound defects fixed (these three were fixed on 11-29, `0aa7660f`) | Record "condition not met — blocking decision deferred", name the missing leg (the second release; the defects leg is met), and keep G5 **not counted complete** |
| 04:50–05:00 | AI session (CTO) | **P0-4 acceptance record.** State whether the 11-22 inventory meets "every entry carries its governed / ungoverned status" | A dated row naming the inventory file and its baseline SHAs | Record "acceptance not signed" and leave the item open |
| 05:00 | AI session (CTO) | **N5 criterion 5.** If a signed line exists, transcribe it; if not, record "unsigned" | A person's signature on A / B / C in `cto-1128-decisions-1126.md` D1 | Never substitute for the scorer; do not read the chair's A as a signature |
| 05:43 | (automatic) | The day's scheduled G5 run fires | — | This reading belongs to the **next** review, not to the 12-05 decision, unless it is cited explicitly as post-decision |

**Red lines for the day.** Do not write "criterion met" on a mock (E2), on a 2026-11-22 run (all three predate the guard), on a `skipped` job, or on a green `compile` workflow whose `android-compile` job was skipped. Do not write "G5 landed / G5 complete". Do not set `APPX_WINDOWS_RUNNER`, start the VM as a runner host, or dispatch a compile without the user's explicit word; if that word comes, the order is runner online first, variable second, and the variable removed before the VM is shut down.

### 3. 11-30–12-04 — preparation list

| # | Item | Owner kind | Precondition | Falsifiable done marker |
|---|---|---|---|---|
| P1 | Record Q1 / Q2 / Q3 results in the week plan (commit ids, run ids) | AI session | none | The plan carries three result blocks naming `6acd5a65`, `542d318` and `4cf4a184` |
| P2 | Q8 differential-verification design document | AI session | Q2 done (it is) | A document reviewed against the three criteria in the minutes; no code, no contract field; **due 12-06** |
| P3 | App-X dated probe: runner, variable, latest run, job conclusions | AI session, read-only | `gh` auth works (it does today) | **Done 2026-11-29** — `D:/Rain6fish/handoff/appx-probe-1129.md` (three dated lines plus a §6 refresh on 2026-11-30 13:10); no further probe is owed |
| P4 | Record and close the App-X VM state: powered off 2026-11-27 13:22:46 (+08), started again only for the 2026-11-29 gate window; the latest reading (2026-11-30) is a guest hung before the desktop (clock stopped, byte-identical frames, no key response, Guest Additions timeout), so guest logs need a reset or power-off — a write that needs approval (`D:/Rain6fish/handoff/appx-1130-failure-attribution.md`) | Person (VM host owner / user picks the branch) | The user chooses: recover the host, or record the hung state as it stands | `VMState` reads off after recovery, **or** a dated note recording the hung state and why it stays as it is |
| P5 | Check that the G5 daily schedule actually fires; if not, dispatch manually and record | AI session | none | A schedule-triggered run id exists, or a dated note saying none appeared plus a manual dispatch reading |
| P6 | Fix the three G5 defects required before any promotion: manifest section must stop at its blank line; a thrown error must be distinguishable from "undeclared"; zip inflation must be bounded | AI session, ≈0.25 day | none | **Done 2026-11-29.** One test per defect that fails on the old behaviour and passes on the new — `0aa7660f`, local main `2ff2e970`; 13/13 targeted tests |
| P7 | Obtain a second release's G5 reading | Person decides the window; AI runs the release | A `0.1.22` release window (not scheduled — see §5 item 2) | Advisory readings cover **two distinct release versions** |
| P8 | **N5 criterion 5 signing.** Routed 2026-11-30; awaiting the scorer's signature. The sheet is `D:/Rain6fish/KeelBase-Vue-Pro/handoff/n5-c5-signoff-pack-2-1129.md` §2 (six citation corrections applied); the scorer ticks **object A**, **object B** and **overall**, then the ruling A / B / C | Person (scorer signs; no session ticks or signs) | none | A signed A / B / C line with a date, or a dated "not signed"; as of 2026-11-29 every box on the sheet reads blank |
| P9 | Sign the decision sheet (D1–D8 register is blank; D5, D6, D7 are explicitly "signature pending") | Person | none | Filled rows in the sign-off register, or a dated note that they stay unsigned |
| P10 | Record the P0-4 acceptance against the 11-22 inventory | AI session drafts; user confirms | none | A dated row referencing `p0-4-reconcile-1122.md` and its baseline SHAs |
| P11 | Record the A-line branch's disposition — `claude/pensive-hofstadter-73a508` (tip `4ae379c263`) is merged into `main` (`f25176b22f`, `ddd5d7d309`), pushed, and deleted on 2026-11-29 (record: `handoff/a-line-branch-record-1129.md`) | Person | none | A dated row recording the merge, the push and the deletion |

### 4. Not doing next week

Each line cites the ruling that closes it; none of these is to be reopened by a later session on its own initiative.

| Not doing | Basis |
|---|---|
| No second N5 acceptance session | D6 ruled B (11-27) |
| No App-X VM window and no App-X code changes | D2 ruled A (11-27); plan "must not do" |
| No W1.4 fourth window | Minutes §十一 #5 (11-28): no fourth window before a named person/project; Q7 landed it |
| No CT-4 rule change, no reader change | D7 ruled A (11-27): the literal tag push stays |
| No new contract version and no new contract field | Minutes §十一 "must not do"; Q11 boundary |
| No tenant-column migration | TEN-1 declared boundary (Q7) |
| No AI approver, no Code Mode implementation, no second audit ledger | Minutes §十一 "must not do" |
| No lowering of the JDK fix line and no weakening of assertions | CI-4 ruling |
| Do not merge the Q10 throwaway branch (`c65ba8d` / `d5cbe59`, local, zero-byte raise) | Q10 decision, 2026-11-29 |
| Do not implement the Q11 design note (branch `6d3ee2fc` pushed, unmerged) | Q11 ruling: boundary form, no implementation |
| No claim of human acceptance; "recorded as passed" never stands alone | Minutes §十一 #4; N5 boundary |
| Do not count G5 as complete | D8 ruling and the advisory-job report |
| No new window for YD-43 (closed with a reopen pointer); no recipe re-run until a named deliverer and a named project exist | Q7 (11-28); minutes §十一 #5 |
| No "criterion satisfied" wording for App-X on a mock, the pre-guard 2026-11-22 runs or a skipped job; the 2026-11-29 run ruled to count on 11-30 is evidence, not "an old run" | 12-05 pack §2; 11-30 ruling |

### 5. Needs the user's ruling

Each item gives the facts and where they are recorded, why it is still open (5.3 records why it is closed), the options with their consequences, and where the ruling should be written down. No option is a recommendation.

**5.1 Who hosts the 12-05 review, and when.**
- *Facts.* The App-X maintenance-track ruling names only the date ("review on 2026-12-05"), not a host, a session or a time (`D:/Rain6fish/handoff/appx-freeze-1123.md` §7.1). The recent CTO weeklies are unattended Saturday sessions opening at 04:03 (`2026-11-28.md` header and §一); 2026-12-05 is also a Saturday. `handoff/abc-c-appx-1205-1127.md` is preparation material and says so.
- *Why open.* The date is fixed; the host is not. A session that only records readings needs no host; a session that rules on renew-or-freeze does.
- *Options.* (A) Fold it into the Saturday 04:03 unattended weekly, with §2 of this file as the agenda — it can record the day's readings as they stand; the 11-23 consequence (freeze to documents) applies only if the criterion is not met, and any change of direction still needs the user. (B) Hold a separate hosted review on 12-05 — a ruling can be made in the room, but nobody has reserved a Saturday for it. (C) Move it to another day — the freeze decision slips with it, and the 11-23 ruling's "12-05" needs a sentence explaining the move.
- *Where recorded.* The 12-05 minutes' header: host, time, and whether the session only records.

**5.2 Where G5's second reading comes from.**
- *Facts.* D8-C requires readings from **at least two releases** at 12-05 (decision sheet D8). Only `0.1.21` has readings (runs `46106908925`, `46109231688`; three coordinates match). `0.1.22` exists only as `0.1.22-SNAPSHOT` (Q2, `542d318`) with no release window. Two further readings: the schedule has fired twice (`46216807688` on 11-29 and `46344065705` on 11-30, both success, both `0.1.21`); the three defects required before promotion (P6) were fixed on 11-29 (`0aa7660f`, local main `2ff2e970`; 13/13 targeted tests); the release-reading condition is unchanged.
- *Why open.* The condition is written into D8; the action that would meet it is in no one's plan. On 12-05 the only paths are deviating from D8 or deferring.
- *Options.* (A) Schedule a `0.1.22` release in 11-30–12-04 — the condition is met; on the v0.1.21 precedent a release runs `release-gate` and a four-layer review, so it is a full release inside a week that had none, and a red would land on 12-05. (B) Decide on one release's readings — a written deviation from D8 that must be named in the minutes; falsified if a later release ships with a wrong declared version and the blocking gate would have caught it. (C) Defer the blocking decision — the condition stands; falsified if 12-05 passes without a decision and nobody owns the second reading, returning G5 to the "recorded but unwired" state the 11-23 document warned about.
- *Fixed either way.* The three defects (P6) were a precondition for promotion regardless of how many readings exist — and they are fixed as of 2026-11-29 (`0aa7660f`, local main `2ff2e970`), so only the reading count is still open.
- *Where recorded.* The G5 entry in the 12-05 minutes, or the G5 row in the decision index.

**5.3 Which reading of the App-X criterion governs — closed on 2026-11-27 and 2026-11-30.**
- *Facts.* D3 ruled A — the minutes' "one `compile` success". The 11-23 draft added "within 14 days, after the guard fix, with the run id"; `handoff/abc-c-appx-1205-1127.md` §5 listed that stricter wording as awaiting the user; the 11-29 update (`c-appx-1205-1129.md`) and the D3-A ruling supersede it. The readings are not equivalent: literally, the three 2026-11-22 runs satisfy it, and one of them was a false green while all three predate the guard.
- *Status.* The criterion is now observable and met: D3-A counts run `46218245509`, ruled on 2026-11-30; the reading question is closed, not "to be ruled on the day".
- *For the day.* Re-read the three lines; if a new qualifying run appears, record a second reading under the same D3-A. Exclude the 2026-11-22 runs either way, and treat the 2026-11-29 run as evidence, not "an old run".
- *Where recorded.* The criterion line of the App-X entry in the 12-05 minutes.

**5.4 The App-X VM state and the hung guest.**
- *Facts.* The maintenance record says the build VM stays powered off. It had been `running` since 2026-11-26 07:39, stuck on the welcome screen, and was powered off on 2026-11-27 13:22:46 (+08) (`abc-c-appx-1205-1127.md` §8); it was started again only for the 2026-11-29 gate window. The latest reading (2026-11-30) found the guest hung before the desktop — clock stopped, a 75-second frame buffer byte-identical, no key response, Guest Additions timing out — so guest-side logs cannot be read without a reset or power-off, a write that needs approval (`D:/Rain6fish/handoff/appx-1130-failure-attribution.md`).
- *Why open.* The gate is closed and nothing dispatches, so this is a state question, not a functional one; but the host is hung, and any recovery (reset or power-off) is a write on the user's own machine that nobody else may take on.
- *Options.* (A) Recover it from the host (reset or power-off) — the guest returns to a clean state; risk of corrupting pending updates, and guest logs are lost unless captured first. (B) Record the hung state as it stands, with the reason, and leave recovery to the user — the record matches the device, and the item stays open as a known state. (C) Leave it to 12-05 — the item is then open during the review and dilutes the conclusion.
- *Where recorded.* A dated line in the App-X notes, or the unverified list of the 12-05 minutes.

**5.5 P0-4's 12-05 acceptance.**
- *Facts.* `2026-11-21.md` §15 accepted P0-4 with a next step — an "AI execution entry inventory" (entry, whether it reaches the Runtime, why, owner), 2 h cap, due 12-05, acceptance "every entry carries a governed / ungoverned status". The deliverable exists: `D:/Rain6fish/handoff/p0-4-reconcile-1122.md`, 26 server-side entries with statuses, baseline `a1367f88de` / `cb45c53`. On 11-22 the user narrowed "business-triggered" and left a standing prohibition: `ai1:knowledge-document:vectorize` must not be granted to a business role.
- *Why open.* The list was delivered on 11-22 and the acceptance date is 12-05; nothing says who checks whether it still stands. The week plan has no row for it — the plan declares it carries no task outside the 11-28 minutes.
- *Options.* (A) Accept the 11-22 list as the deliverable and record the acceptance — costs nothing; falsified if an AI entry landed between 11-22 and 12-05 and is missing from the list. (B) Produce a fresh list at the 12-05 baseline — 2 h, covers the interval, repeats the 11-22 reconciliation. (C) Do an incremental check — carry the 11-22 list forward against the 12-05 diff; between the two in cost; someone still has to confirm the list as accepted.
- *Fixed check either way.* Whether `ai1:knowledge-document:vectorize` has been granted to any business role since 11-22.
- *Where recorded.* The P0-4 row in the week plan or the roadmap, dated 12-05.

**5.6 A-line branch disposition.**
- *Facts.* `claude/pensive-hofstadter-73a508`, tip `4ae379c263` (rebased onto `d2d71dbde2`), carries the second entry's `#1` rewritten as `账号 #1` (the number kept), the detail dialog's operator name (host `userName` first, then a narrow directory) and its zoned time; the console `#1`/`#9901` stay as ruled on 11-28. It is merged into `main` by `f25176b22f` (name and account label) and `ddd5d7d309` (zoned time) and pushed to both remotes; the branch was then deleted on 2026-11-29 — the local branch, the worktree registration and the `origin` / `gitee` refs are all gone (re-checked 2026-11-30; record: `handoff/a-line-branch-record-1129.md`). Meanwhile U-3 fixed the operator name on main by another route — the missing `@TransMethodResult` on `OperateLogController#getOperateLog` (`1d734cedd4`).
- *Why open.* Superseded on 2026-11-29: the branch is merged, pushed and then deleted, so merge / push / keep is settled. What remains is the dated row this section asks for; one reading stays unverified — the directory fallback was never exercised on a live dialog (commit body `ddd5d7d309`).
- *Options.* **Status 2026-11-29:** (A) has happened through `f25176b22f` / `ddd5d7d309`; (B) was satisfied when the branch was pushed, and is moot now that it is deleted; (C) no longer applies — what is left is recording the dated row. Otherwise: (A) Merge — the second-entry wording enters main; the detail half overlaps U-3 and needs a rebase and a check that neither overwrites the other; the console IDs stay as ruled. (B) Push it as a record, do not merge — the work is kept, main is untouched by the overlapping fix. (C) Keep it local — status quo; risk that it is lost with worktree cleanup.
- *Falsifiable point.* Under every option the console `#1`/`#9901` must stay as they are — answer-key criterion 1 item 3 and the six-question shape depend on them; `账号 #1` appearing in the console would be overreach.
- *Where recorded.* A dated decision row in the 12-05 minutes or the roadmap.

**5.7 N5 criterion 5's signer and date.**
- *Facts.* D1 ruled A — status quo, no substitution for the scorer; only the scorer can sign, and the ruling line and register are blank. The dispute is the two cells A4/B4 "what changed to": the reader copied the product's fixed sentence for "new" and also self-marked "empty"; answer key §2/§3 (cell-specific) allows it, §7 (general) does not.
- *Why open.* The request was routed on 2026-11-30 (P8), but no scorer is named and no signing date is set. The state can continue indefinitely — "recorded as passed" beside "criterion 5 undetermined" — at the cost that "N5 passed" can never support an external or delivery claim.
- *Options.* (A) Name the scorer and set a date (say, before 12-05) — criterion 5 either stands or is explicitly not established, and the two-cell dispute closes. (B) Keep A indefinitely — zero cost; falsified by any citation of "N5 passed" without the four boundary sentences of verdict §11.2. (C) Stop pursuing criterion 5 — a new written decision, which D1-A does not imply.
- *Where recorded.* The D1 ruling line; under A, also the scorer's name in the N5 row of the week plan.

**5.8 The decision sheet's signatures.**
- *Facts.* All eight decisions were ruled on 11-27 (D1–D5 A, D6 B, D7 A, D8 C), but every ruling line and the whole sign-off register are blank; D5, D6 and D7 say "signature pending" in so many words.
- *Why open.* The sheet sits in a "decided, unsigned" state. Unsigned, a later session can treat any ruling as a suggestion and reopen it; signed, a change needs an explicit re-ruling.
- *Options.* (A) Sign all eight this week — they become binding records; it costs one signing sentence each for D5's carve-out (already drafted), D6 and D7. (B) Keep the status quo — zero cost; falsified if a ruling is cited as load-bearing while someone argues it never took effect. (C) Sign only the three that already have consequences (D6 no second session, D7 reader unchanged, D8 advisory job live) — narrows the signature surface but leaves a "which are signed" burden.
- *Where recorded.* The sign-off register in `handoff/cto-1128-decisions-1126.md` Part 3.

**5.9 P0-3 is unblocked but unscheduled.**
- *Facts.* `2026-11-21.md` §15 partially adopted P0-3 ("align the App-X acceptance documents"): "not this week; until D2/D3 unfreeze", acceptance "every conclusion maps to a device, version, time and record". D2 and D3 were both ruled A on 11-27, so the unfreeze condition is met. The week plan has no row; its "no App-X code" rule does not cover documents, but nobody claimed the task either.
- *Why open.* The condition was met and the task was never picked up, nor explicitly left parked.
- *Options.* (A) Schedule it in 11-30–12-04 — a document can be produced, but its acceptance needs device/version/time records and the real compile is still E0, so it would rest on E2 mock and likely fail its own acceptance. (B) Leave it parked until a real compile exists — consistent with "real compile not run"; the App-X documentation line stays idle. (C) Write it as a boundary — one line closes it, and admits the App-X documentation line produces nothing this cycle.
- *Where recorded.* A new row in the week plan, or a boundary sentence in the App-X section of the roadmap.

**5.10 The detail dialog's time without a zone.**
- *Facts.* 11-27 §3.2 — the host detail dialog shows `2026-11-22 09:50:47` without a UTC offset; the list column, the console's second-entry panel and the audit-chain cell all carry one. Machine comparison is unaffected (the N5 script applies `zonedTime` on both sides); this is a human-read defect only. The A-line report called the same patch its natural landing point.
- *Why open (strictly, unowned rather than undecided).* It has been recorded twice (11-27 §3.2 and this file's check) and never scheduled or assigned.
- *Options.* (A) Schedule a small fix — the detail time matches the other surfaces; small cost, touches Vue-Pro's formatting path. (B) Record it as known and accepted — zero cost; the note must say "human-read inconsistency, machine readings unaffected" so it is not re-reported as new. (C) Fold it into the next A-line work — tied to item 6; if the branch is not merged, this is parked with it.
- *Ruling (2026-11-29).* The user asked for (B) known-and-accepted, but the fix had already landed: `4ae379c263` (11:37) was merged as `ddd5d7d309` (13:05) and verified on a real stack, and patch `0009` now renders the dialog's time through `zonedTime`. The known-gap registration is overtaken by the code state; whether the fix stays or is withdrawn is the user's call (see the D-3 note in `handoff/a-line-status-1129.md` §3).
- *Where recorded.* A delivery-line row in the week plan, or a known-issue row in the Vue-Pro roadmap.

**Common shape.** Six items (1, 2, 4, 7, 8, 9) lack an owner or a date; four (3, 5, 6, 10) are interpretations of, or deviations from, existing rulings. The first six enter the week plan once someone claims them; the last four need one written sentence each, or they return unchanged after 12-05.

---

## 中文

### 一、一屏结论

1. **这一周的任务表在开周前就基本清空。** 十三个 Q 项里已有十二项在仓里或计划里留下结果（Q1–Q7、Q9–Q13）。只剩 **Q8**（TS/Java 差分验证设计文档）仍按计划排在 12-06。所以 11-30–12-06 的真实负载不在 Q 表，而在下面三个带日期的节点，以及计划没有带到的那几项。
2. **App-X 的 D3-A 证据已存在，且已裁认可。** 2026-11-29 守卫之后跑成两次编译，head 均为 `1816cf90`：run `46218245509`（157 秒）与 run `46228697268`（125 秒），均 `android-compile: success` 且带 CLI 的成功标记行；两次都没有上传产物。2026-11-30 用户已裁：12-05 复核认 `46218245509`（「认这条 run」）。12-05 记录引用这条 run，**不得写成「未达成且不可观察」**；两条 run 也都不证明安装包可用。
3. **G5 的阻塞决定，按它自己的条件做不了。** D8 的 C 要求 12-05 时凭**至少两次发布的读数**作决定。现在只有一次发布有读数（`0.1.21`，run `46106908925` 与 `46109231688`）；下一次发布（`0.1.22`）只存在于 `0.1.22-SNAPSHOT`，没有排发布窗口。另两件事实：告警作业的**定时已触发两次** —— `46216807688`（2026-11-29）与 `46344065705`（2026-11-30），均 success、均读 `0.1.21`；升阻塞前必修的三条缺陷已于 11-29 修好（`0aa7660f`，并入 KeelBase 本地 main `2ff2e970`，定向测试 13/13），这一条前置因此满足。缺的只剩第二次发布的读数。所以 12-05 的结论只能是「条件未满足 —— 决定推迟」，除非用户另裁一个基准。
4. **有三项已经做完，却没记在周计划要记的地方。** Q1（KeelBase `test` 转绿，提交 `6acd5a65`）、Q2（4J pin `v1.24.0`、`pom.xml` 为 `0.1.22-SNAPSHOT`）、Q3（README 两行现为 `v0.1.21`/`v1.23.0` 与 `main`/`v1.24.0`）在 `2026-11-28-下周开发计划.md` 里都没有结果块。Q6、Q7 只记在认领表里。
5. **有两项挂着 12-05 的日期，却完全不在本周计划里。** P0-4「AI 执行入口清单」截止 12-05，产物已经有了（`p0-4-reconcile-1122.md`，26 条服务端入口带治理状态），但没有任何一行说由谁记录验收。A 线分支 `claude/pensive-hofstadter-73a508` 其后已并入 `main`（`f25176b22f`、`ddd5d7d309`；tip `4ae379c263`），只剩带日期的一行记录。
6. **本件一件事都没执行。** 它是排期与读数清单，不是结果。

### 二、12-05 当天，按时间顺序

这里写明一个假设，不算决定：CTO 周会是每周六的无人值守会话，2026-11-28 那次在 04:03 开场；2026-12-05 也是周六。如果本意是由人主持一场复核，那主持人一个字都没具名 —— 见第五节第 1 条。

| 时间（+08） | 谁 | 做什么 | 判据 | 观察不到时怎么写 |
|---|---|---|---|---|
| 03:45–04:00 | AI 会话（准备者） | 取三份带日期的读数：(a) App-X 的 `actions/runners`、`actions/variables`、最新 `compile` run 的各作业结论；(b) G5 告警 run 的 id、结论，以及**各覆盖哪个发布版本**；(c) KeelBase4J 最新 `v*` tag | 三行带日期的读数，每行附命令 | 读不到就记「未读取」，不得记成「不存在」 |
| 04:03 | 周会开场 | — | — | — |
| 04:05–04:30 | AI 会话（CTO），裁定归用户 | **App-X 复核（N9 / P0-2）。** 只问一件事：编译门是否可用 | D3 的 A 口径：一次 `compile` success —— 一个被派发且 `conclusion: success` 的 `android-compile` 作业，加 run id、head SHA，以及日志里 CLI 的成功标记行 | 12-05 若无新的合格 run，就引用已裁的 2026-11-29 run（`46218245509`，head `1816cf90…`，157 秒，带成功标记行）作为记录证据。「未达成且不可观察」模板只在连一条合格 run 都没有的回退情形下使用；那时再写明挂着的后果：App-X **冻结到文档**（2026-11-23 裁定），改判续期是一个新决定 |
| 04:30–04:50 | AI 会话（CTO），用户裁定 | **G5 阻塞决定（D8 第二步）** | D8 的 C 写的前置：**至少两次发布**的读数，且清单段、错误报告、解压上限三条缺陷已修（三条已于 11-29 修好，`0aa7660f`） | 记「条件未满足 —— 阻塞决定推迟」，点名缺的是哪一条（只剩第二次发布；缺陷这条已满足），并保持 G5 **不计完成** |
| 04:50–05:00 | AI 会话（CTO） | **P0-4 验收记录。** 写明 11-22 清单是否满足「每个入口有明确受治理/未治理状态」 | 一行带日期的记录，点名清单文件与它的基线 SHA | 记「验收未签」，该项留开 |
| 05:00 | AI 会话（CTO） | **N5 判据 5。** 有签字行就照录；没有就记「未签」 | 有人在 `cto-1128-decisions-1126.md` 的 D1 上对 A / B / C 签字 | 不得代判分人签；不得把主持人的 A 读成签字 |
| 05:43 | （自动） | 当天的定时 G5 run 触发 | — | 这条读数属于**下一次**复核，除非明确标成「决定之后」引用 |

**当天的红线。** 不得凭 mock（E2）、凭 2026-11-22 那三次 run（都早于守卫）、凭一个 `skipped` 的作业、或凭一次 `android-compile` 被跳过的绿色 `compile` 工作流，写「判据满足」。不得写「G5 已落地 / G5 完成」。未经用户明确点头，不得设 `APPX_WINDOWS_RUNNER`、不得把 VM 当 runner 宿主常开、不得派发编译；若用户点了头，顺序是先 runner 上线、再设变量，关机前先把变量撤掉。

### 三、11-30–12-04 准备清单

| # | 事项 | 负责人种类 | 前置条件 | 可证伪的完成标志 |
|---|---|---|---|---|
| P1 | 把 Q1 / Q2 / Q3 的结果登记进周计划（提交号、run 号） | AI 会话 | 无 | 计划里出现三个结果块，分别点名 `6acd5a65`、`542d318`、`4cf4a184` |
| P2 | Q8 差分验证设计文档 | AI 会话 | Q2 已完成（已达成） | 按纪要三条判据评审通过；无代码、无契约字段；**截止 12-06** |
| P3 | App-X 带日期的探针：runner、变量、最新 run、各作业结论 | AI 会话，只读 | `gh` 鉴权可用（今天可用） | **〔2026-11-29 已完成〕** `D:/Rain6fish/handoff/appx-probe-1129.md`（三行带日期读数，另有 2026-11-30 13:10 的 §6 复核）；不再欠一次探针 |
| P4 | 记录并收口 App-X 的 VM 状态：2026-11-27 13:22:46（+08）已关机，此后只为 2026-11-29 的开门窗口启动过；最新读数（2026-11-30）是客户机进桌面之前已卡死（时钟停走、帧缓冲逐字节相同、按键无反应、Guest Additions 超时），故客户机日志须复位或断电才能读 —— 那是写操作、须批准（`D:/Rain6fish/handoff/appx-1130-failure-attribution.md`） | 人（VM 宿主属主 / 用户选分支） | 用户选：恢复宿主，或按现状记下卡死状态 | 恢复后 `VMState` 读为关机，**或** 一行带日期的记录写明卡死状态及保持现状的理由 |
| P5 | 核实 G5 的每日定时是否真的在跑；没跑就手工 dispatch 并记录 | AI 会话 | 无 | 存在一次 schedule 触发的 run id，或一行带日期的「未出现」加一次手工 dispatch 读数 |
| P6 | 修 G5 升阻塞前必修的三条缺陷：清单段须在主段空行处停；抛错须与「未声明」可区分；zip 解压须有上限 | AI 会话，约 0.25 日 | 无 | 每条缺陷各有一个测试：旧行为下红、新行为下绿。**〔2026-11-29 已完成〕** `0aa7660f`，并入 main `2ff2e970`，13/13 |
| P7 | 取得第二次发布的 G5 读数 | 人定窗口；AI 执行发布 | 一个 `0.1.22` 发布窗口（未排 —— 见第五节第 2 条） | 告警读数覆盖**两个不同的发布版本** |
| P8 | **N5 判据 5 签字。** 2026-11-30 已路由，等判分人签。签字页为 `D:/Rain6fish/KeelBase-Vue-Pro/handoff/n5-c5-signoff-pack-2-1129.md` §二（已套用六处引用更正）；判分人须勾 **对象 A**、**对象 B**、**总体**，再勾裁定 A / B / C | 人（判分人签；任何会话不得勾选或代签） | 无 | 签字行带日期，或一行带日期的「未签」；截至 2026-11-29，签字页上每个框都是空白 |
| P9 | 签决策单（D1–D8 登记全空；D5、D6、D7 明写「签字待办」） | 人 | 无 | 签字登记行填好，或一行带日期的「本周期不签」 |
| P10 | 就 11-22 清单记录 P0-4 验收 | AI 会话起草；用户确认 | 无 | 一行带日期的记录，引用 `p0-4-reconcile-1122.md` 及其基线 SHA |
| P11 | 记录 A 线分支的处置 —— `claude/pensive-hofstadter-73a508`（tip `4ae379c263`）已并入 `main`（`f25176b22f`、`ddd5d7d309`）、已推送，且分支已于 2026-11-29 删除（记录见 `handoff/a-line-branch-record-1129.md`） | 人 | 无 | 一行带日期的记录，记下并入、推送与删除 |

### 四、下周不做清单

每条都点名关掉它的那份裁定；后续会话不得自行重开。

| 不做 | 依据 |
|---|---|
| 不办 N5 第二场验收 | D6 裁 B（11-27） |
| 不开 App-X VM 窗口，不改 App-X 代码 | D2 裁 A（11-27）；计划「必须不做」 |
| 不排 W1.4 第四窗 | 纪要 §十一 第 5 条（11-28）：有具名的人/项目前不排第四窗；Q7 已落地 |
| 不改 CT-4 规则，不改读数器 | D7 裁 A（11-27）：维持字面 tag 推送 |
| 不开契约新版本，不加新契约字段 | 纪要 §十一「必须不做」；Q11 边界 |
| 不做租户列迁移 | TEN-1 声明边界（Q7） |
| 不引入 AI 审批主体，不落 Code Mode 实现，不建第二套审计账本 | 纪要 §十一「必须不做」 |
| 不降低 JDK 修复线，不放宽断言 | CI-4 裁定 |
| 不合 Q10 的一次性分支（`c65ba8d` / `d5cbe59`，本地，零字节抬动） | Q10 裁定（2026-11-29） |
| 不把 Q11 设计注记落成实现（分支 `6d3ee2fc` 已推、未合） | Q11 裁定：边界形态，不落实现 |
| 不声称真人验收；记录层「记为通过」不得单独出现 | 纪要 §十一 第 4 条；N5 边界 |
| 不把 G5 计为完成 | D8 裁定与告警作业报告 |
| YD-43 不开新窗（已关闭、留重开指针）；无具名交付者、无具名项目前不排 recipe 复跑 | Q7（11-28）；纪要 §十一 第 5 条 |
| 不得对 App-X 写「判据满足」—— 无论凭 mock、守卫前的 2026-11-22 三次 run 还是被跳过的作业；2026-11-30 已裁认可的 11-29 run 是证据，不是「旧 run」 | 12-05 准备件 §2；11-30 裁定 |

### 五、需用户裁定

每条给四样东西：事实与出处、为什么仍开着（5.3 记的是为什么已收口）、选项及各自后果、裁定后写到哪里。所有选项都不构成建议。

**5.1 · 12-05 复核由谁主持、几点开始。**
- *事实。* 维护档裁定只写了日期「2026-12-05 复核」，没写主持人、场次与时点（`D:/Rain6fish/handoff/appx-freeze-1123.md` §7.1）。近期 CTO 周会是每周六 04:03 的无人值守会话（`2026-11-28.md` 抬头与 §一）；2026-12-05 也是周六。`handoff/abc-c-appx-1205-1127.md` 是准备材料，自己写明不是裁定。
- *为什么仍开着。* 日期是硬的，主持人不是。只记录读数的场次不需要主持人；要当场裁「续期还是冻结」的场次需要。
- *选项。* (A) 并入周六 04:03 的无人值守周会，本件第二节的时序当议程 —— 能如实记录当天的读数；11-23 已写明的后果（冻结到文档）只在判据未达成时适用，任何改向仍要用户。(B) 12-05 另开一场有人主持的复核 —— 可以当场拍板，但 12-05 是周六，没人为此留过时间。(C) 挪到别的日子 —— 冻结决定随之顺延，11-23 裁定的「12-05」需要一句说明。
- *落点。* 12-05 纪要抬头：主持人、时点、是否只做记录。

**5.2 · G5 的第二份读数从哪来。**
- *事实。* D8 的 C 要求 12-05 时凭**至少两次发布**的读数作决定（决策单 D8 页）。现有只有 `0.1.21` 有读数（run `46106908925`、`46109231688`，三坐标全 match）。`0.1.22` 只以 `0.1.22-SNAPSHOT` 存在（Q2，`542d318`），没有发布窗口。另有两条读数：定时已触发两次（`46216807688` 11-29、`46344065705` 11-30，均 success、均读 `0.1.21`）；升阻塞前必修的三条缺陷（P6）已于 2026-11-29 修好并并入本地 main（`0aa7660f` → `2ff2e970`，13/13 定向测试）。
- *为什么仍开着。* 条件写在 D8 里，凑条件的动作不在任何人的计划里。12-05 一到，只剩偏离 D8 或推迟两条路。
- *选项。* (A) 在 11-30–12-04 排一次 `0.1.22` 发布 —— 条件凑齐；按 v0.1.21 的前例，一次发布要过 `release-gate` 与四层评审，等于在本周塞进一次完整发布，失败会把红带进 12-05。(B) 12-05 凭一次发布的读数作决定 —— 写明这是对 D8 的偏离；可证伪：若日后发出「构件自述契约版本错误」的版本，而这正是阻塞档本应拦住的。(C) 把阻塞决定推后 —— 条件原样保留；可证伪：若 12-05 过去仍无决定、无人补第二条读数，G5 就回到 11-23 文档警告过的「登记了但没接线」。
- *两路共同。* 三条缺陷（P6）是升阻塞的前置，与读数条数无关 —— 已于 2026-11-29 满足（`0aa7660f` → `2ff2e970`）。
- *落点。* 12-05 纪要的 G5 条目，或决定索引里的 G5 行。

**5.3 · 12-05 的 App-X 判据读法 —— 2026-11-27 与 2026-11-30 已收口。**
- *事实。* D3 裁 A：照纪要原文「一次 `compile` success」。11-23 的草案另加「14 天内、守卫修复之后、留 run id」，`handoff/abc-c-appx-1205-1127.md` §5 曾写这条更严措辞待用户点头；11-29 的更新件（`c-appx-1205-1129.md`）与 D3-A 的裁定已取代之。两种读法不等价：按字面，2026-11-22 那三次 run 就满足，其中一次是假绿，三次都早于守卫。
- *现状。* 判据现已可观察且已达成：按 D3-A 计 run `46218245509`，11-30 已裁；读法问题已关闭，不是「当日待裁」。
- *当天要做的。* 重读三行；若出现新的合格 run，按同一 D3-A 记第二条读数。两种情况都显式剔除 2026-11-22 的三次 run，并把 2026-11-29 那条 run 当证据，不是「旧 run」。
- *落点。* 12-05 纪要 App-X 条目的判据行。

**5.4 · App-X 的 VM 状态与卡死客户机怎么收口。**
- *事实。* 维护档写「构建 VM 保持关机」。它自 2026-11-26 07:39 起 `running`、卡在欢迎屏，已于 2026-11-27 13:22:46（+08）关机（`abc-c-appx-1205-1127.md` §8）；此后只为 2026-11-29 的开门窗口启动过。最新读数（2026-11-30）是客户机进桌面之前已卡死 —— 时钟停走、75 秒帧缓冲逐字节相同、按键无反应、Guest Additions 超时 —— 故客户机日志须经复位或断电重启才能读，而这是写操作、须另行批准（`D:/Rain6fish/handoff/appx-1130-failure-attribution.md`）。
- *为什么仍开着。* 闸关着、没有东西派发，所以这是状态问题而非功能问题；但宿主已卡死，任何恢复动作（复位或断电）都是对用户自己机器的写操作，别人不能代做。
- *选项。* (A) 从宿主恢复（复位或断电）—— 客户机回到干净状态；风险是待装更新损坏，且不先取日志就丢证据。(B) 按现状记下卡死状态与原因，恢复留给用户 —— 记录与实物一致，该项以「已知状态」留开。(C) 留到 12-05 —— 复核时这条仍开着，会稀释结论。
- *落点。* App-X 仓笔记的一行（带日期），或 12-05 纪要的未核项。

**5.5 · P0-4 的 12-05 验收。**
- *事实。* `2026-11-21.md` §15：P0-4 部分采纳，下一步 = 「AI 执行入口清单」（入口、是否经 Runtime、为何、归属），2 h 上限，截止 12-05，验收 = 每个入口有明确受治理/未治理状态。产物已有：`D:/Rain6fish/handoff/p0-4-reconcile-1122.md`，26 条服务端入口带状态，基线 `a1367f88de` / `cb45c53`。11-22 用户把「业务触发」裁成窄口径，并留禁令：`ai1:knowledge-document:vectorize` 不得授予业务角色。
- *为什么仍开着。* 清单 11-22 交，验收日期 12-05，中间没人说这份清单还算不算数。本周计划没有这一行（计划自己声明不含 11-28 纪要之外的任务）。
- *选项。* (A) 认可 11-22 清单为交付物、只记录验收 —— 零成本；可证伪：若 11-22 到 12-05 之间有新 AI 入口落进代码而清单没有。(B) 在 12-05 基线上重出一份 —— 2 h，覆盖区间，但重复 11-22 的对账。(C) 只做增量核对 —— 拿 11-22 清单对 12-05 的 diff 补行，成本居中；仍须有人确认「已验收」。
- *两路共同的固定检查。* 11-22 以来 `ai1:knowledge-document:vectorize` 有没有被授予任何业务角色。
- *落点。* 周计划或 roadmap 里 P0-4 一行，带 12-05 的验收日期。

**5.6 · A 线分支的去留。**
- *事实。* `claude/pensive-hofstadter-73a508`，tip `4ae379c263`（已 rebase 到 `d2d71dbde2`），带第二入口 `#1` 改写成 `账号 #1`（编号保留）、详情弹窗操作人名字（先宿主 `userName`、再走窄名录）与带偏移时间；控制台 `#1`/`#9901` 按 11-28 裁定维持现状。它已由 `f25176b22f`（名字与账号文案）和 `ddd5d7d309`（时区）并入 `main` 并推送至两个远端；分支随后于 2026-11-29 删除 —— 本地分支、worktree 登记与 `origin` / `gitee` 上的引用均已不存在（2026-11-30 复核；记录见 `handoff/a-line-branch-record-1129.md`）。同期 U-3 已用另一条路在 main 修好操作者名 —— `OperateLogController#getOperateLog` 补 `@TransMethodResult`（`1d734cedd4`）。
- *为什么仍开着。* 2026-11-29 已被事实取代：分支已并入、已推送并随后删除，合 / 推 / 留已定；剩下的是本节要求的带日期记录；另有一项读数仍未核实 —— 名录回落从未在真弹窗上跑到（`ddd5d7d309` 提交正文）。
- *选项。* **现状（2026-11-29）：** (A) 已由 `f25176b22f` / `ddd5d7d309` 发生；(B) 在推送时已满足，分支删除后已属空谈；(C) 不再适用 —— 剩下的只是补一条带日期的记录。以下保留备查：(A) 合入 —— 第二入口文案进 main；详情那半边与 U-3 重叠，须先 rebase 并确认互不覆盖；控制台编号仍按裁定不动。(B) 推送留档、不合 —— 工作留痕，主线不受重叠修复影响。(C) 保留本地 —— 延续现状；风险是随工作树清丢失。
- *可证伪点。* 无论选哪个，控制台 `#1`/`#9901` 必须原样 —— 答案键判据 1 第 3 项与六问形状依赖它们；控制台出现 `账号 #1` 即越界。
- *落点。* 12-05 纪要或 roadmap 的一行带日期决定。

**5.7 · N5 判据 5 的判分人与时点。**
- *事实。* D1 裁 A：维持现状，不代判分人裁；只有判分人能签，裁定行与登记至今空白。争议是 A4/B4 两格「改成什么」：读者照录产品对「新建」的固定句，同时自标「空」；答案键 §2/§3 格专属规则判成立，§7 通则判不成立。
- *为什么仍开着。* 请求已于 2026-11-30 路由（见 P8），但判分人仍未具名、签字时点未定。现状可以无限期持续 —— 「记录层记为通过」与「判据 5 未定」并存 —— 代价是「N5 通过」撑不起任何对外或交付声明。
- *选项。* (A) 指名判分人并定期限（例如 12-05 前）—— 判据 5 要么成立、要么明确不成立，两格争议收口。(B) 无限期维持 A —— 零成本；可证伪：任何一次「N5 通过」的引用不带判定包 §11.2 四句边界。(C) 不再追判据 5 —— 需要一个新的书面决定，D1-A 推不出来。
- *落点。* 决策单 D1 裁定行；选 A 另在周计划 N5 行写明判分人。

**5.8 · 决策单的签字。**
- *事实。* 八项都已在 11-27 裁定（D1–D5 A、D6 B、D7 A、D8 C），但每页裁定行与整张签字登记表全空；D5、D6、D7 明写「签字待办」。
- *为什么仍开着。* 单子处于「已决定、未签」状态。不签，后来的会话可以把任一条当建议重开；签了，改动须走明写的重新裁定。
- *选项。* (A) 本周全部签掉 —— 八项成为有约束力的记录；代价是为 D5 的豁免（措辞 11-27 已拟）、D6、D7 各写一句签字措辞。(B) 维持现状 —— 零成本；可证伪：某条被引用为依据而同时有人主张它没生效。(C) 只签已有实际后果的三项（D6 不办第二场、D7 读数器不动、D8 告警作业已上线）—— 收窄签字面，留下「哪些签了」的口径负担。
- *落点。* `handoff/cto-1128-decisions-1126.md` 第三部分签字登记表。

**5.9 · P0-3 已解冻但没排期。**
- *事实。* `2026-11-21.md` §15：P0-3「对齐 App-X 验收文档」部分采纳，「本周不动；待 D2/D3 解冻」，验收 = 每个结论对应设备、版本、时间与记录。D2、D3 已于 11-27 都裁 A，解冻条件已满足。本周计划没有这一行；计划「不改 App-X 代码」不覆盖文档，但也没人认领。
- *为什么仍开着。* 条件解除了、任务没被捡起，也没人明说继续挂着。
- *选项。* (A) 排进 11-30–12-04 —— 能出文档，但验收要设备/版本/时间记录，而真实编译仍是 E0，文档只能建在 E2 mock 上，大概率「写得出、验不过」。(B) 挂到有真实编译之后 —— 与「真实编译未跑」一致；App-X 文档线继续空转。(C) 写成边界 —— 一行收口，但等于承认 App-X 文档线本周期不产出。
- *落点。* 周计划新增一行，或 roadmap 里 App-X 段的边界句。

**5.10 · 详情弹窗的时间不带时区。**
- *事实。* 11-27 §3.2：宿主详情弹窗读到 `2026-11-22 09:50:47`，无 `UTC±HH:MM`；列表列、控制台第二入口面板、审计链那一格都带偏移。机器比对不受影响（N5 脚本两侧都过 `zonedTime`），纯属人读缺陷。A 线报告说同一个补丁是它自然的落点。
- *为什么仍开着（严格说是没负责人）。* 记了两次（11-27 §3.2 与本件检查），始终没排期、没归属。
- *选项。* (A) 排一个小修 —— 详情时间与其它面一致；成本小，但要动 Vue-Pro 的格式化路径。(B) 记成已知并接受 —— 零成本；须写明「人读不一致、机器读数不受影响」，免得日后当新缺陷重报。(C) 并入下一次 A 线工作 —— 与第 6 条绑定；分支不合就跟着搁置。
- *裁定（2026-11-29）。* 用户要求 (B) 记为已知并接受，但修复已经先落了：`4ae379c263`（11:37）以 `ddd5d7d309`（13:05）并入，真栈验过，补丁 `0009` 现让弹窗时间走 `zonedTime`。已知缺口的登记被代码状态盖过；修复保留还是撤回，由用户定（见 `handoff/a-line-status-1129.md` §3 的 D-3 注）。
- *落点。* 周计划交付线一行，或 Vue-Pro roadmap 的已知问题行。

**共同形态。** 十条里六条（1、2、4、7、8、9）缺的是「谁做、哪天做」；四条（3、5、6、10）是对既有裁定的解释或偏离。前六条一旦有人认领就能进周计划；后四条各需要一句书面措辞，否则 12-05 之后会原样回来。
