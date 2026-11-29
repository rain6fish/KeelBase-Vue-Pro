# Week Close 2026-11-29 · Ruling Sheet — the ten items in `weekclose-next-1130.md` §5 / 2026-11-29 周收口 · 裁决页 —— `weekclose-next-1130.md` §5 的十条

## English

> **Purpose.** Turn the ten items listed under "Needs the user's ruling" in `handoff/weekclose-next-1130.md` §5 into one signable page each, so that they can be ruled one by one instead of being read out of a long report. This sheet formats the questions; it rules nothing. Every "suggested default" is a suggestion, not a ruling; the source itself gave no recommendation, and this sheet's suggestions are labelled as this sheet's.
>
> **Prepared.** 2026-11-29 (+08), the day of the week close. Read-only.
>
> **Evidence cutoff.** The facts quoted are those recorded in `handoff/weekclose-next-1130.md` §5, whose own cutoff is 2026-11-29 08:31 (+08) / 00:31 UTC. This sheet re-read the source and checked that the files it cites exist; it did not take new live readings of App-X, G5 or KeelBase4J. Where a fact has moved since 08:31, this sheet has not caught it, and a signer should say so on the page.
>
> **Parity check.** The source's English block and Chinese block both carry ten items (§5.1–§5.10 / 5.1–5.10). No item is present in one block and missing from the other. The Chinese block is the reference for wording; no discrepancy was found to report.
>
> **Numbering.** R1–R10 are this sheet's. They map one-to-one to the source's §5.1–§5.10. D-numbers (D1–D8) are the decision sheet's in `handoff/cto-1128-decisions-1126.md`; they are cited only where the source cites them and are not interchangeable with R-numbers.
>
> **Evidence levels.** The source's §5 assigns no evidence level to these ten items. The level on each page is this sheet's classification of the evidence the source cites, using the project's scale: E0 = not run (real compile never run); E1 = dated live reading; E2 = mock; E3 = record / document level. No page claims E4. A level is a label on the evidence, not a ruling.
>
> **Boundary.** Read-only. This sheet does not change the week plan, the minutes, the roadmap, the decision index or the claim table; does not touch `D:/Rain6fish/KeelBase-Private/**`; does not commit or push; does not contact anyone; does not rule for any person. Every ruling line is blank.
>
> **Sources.** `handoff/weekclose-next-1130.md` §5 (the ten items, with their own citations); `D:/Rain6fish/handoff/appx-freeze-1123.md` §7.1 (the 11-23 maintenance ruling); `handoff/abc-c-appx-1205-1127.md` (the 12-05 review pack); `handoff/cto-1128-decisions-1126.md` (D1–D8 and the sign-off register); `2026-11-28.md`, `2026-11-21.md` §15 (via the source); `D:/Rain6fish/handoff/p0-4-reconcile-1122.md`.

### 1. One-screen conclusion

**Most urgent — must be settled in 11-30–12-04, before 12-05.**
- **R1 (host and time of the 12-05 review)** — it fixes the shape of 12-05. If a hosted review is wanted, a Saturday has to be reserved, and 12-05 is six days out.
- **R2 (G5's second reading)** — the only item whose option A requires an action *before* 12-05 (open a `0.1.22` release window) rather than on the day. Left to 12-05, it collapses to "deviate or defer".

**Next — settle on or by 12-05.**
- **R3 (App-X criterion reading)**, **R4 (VM state)**, **R5 (P0-4 acceptance)**, **R7 (N5 signer and date)**, **R8 (decision-sheet signatures)**. Each is an interpretation of, or a deviation from, an existing ruling, and each must be written before the 12-05 review or it returns unchanged after it.

**Can be parked — but each carries a loss or re-report risk.**
- **R6 (A-line branch)**, **R9 (P0-3)**, **R10 (detail time zone)**. None has a date; R6 risks loss on worktree cleanup, R9 drifts unowned, R10 is re-reported as new.

**Dependencies between items.**
- **R2 → R1**, **R3 → R1**: the G5 decision and the App-X criterion are applied in whatever session R1 names; if R1 moves the date (option C), their windows move with it.
- **R10 → R6**: R10's option C parks with the branch; if R6 is not merged, R10 is parked with it. *(Stated in the source.)*
- **R8 ⇄ R7**: D1's signature is the scorer's, so R8's "sign all eight" cannot deliver D1 without the scorer R7 names. *(Derived from D1's page; not stated in §5 — flagged "dependency undetermined" and listed below.)*
- **R3 → R4**: powering the VM off (R4-A) closes the only path by which a compile could appear before 12-05, which makes R3's A/B moot. *(Derived; not stated in §5 — flagged "dependency undetermined".)*
- **R9 → R3 / R4**: P0-3's "produce the document" option cannot pass its own acceptance without a real compile, which depends on the App-X node. *(Stated in the source as "until a real compile exists".)*

**Items to rule first, because others hang on them.** R1 (R2 and R3 depend on it) and R3 (R4 and R9 depend on it). R7 should be ruled before R8's option A.

**Common shape (from the source).** Six items lack an owner or a date (R1, R2, R4, R7, R8, R9); four are interpretations of, or deviations from, existing rulings (R3, R5, R6, R10). The first six enter the week plan once someone claims them; the last four need one written sentence each, or they return unchanged after 12-05.

---

### 2. Ruling pages

#### R1 · Who hosts the 12-05 review, and when

**Question (source, §5.1).** "Who hosts the 12-05 review, and when."

**Evidence level.** E3 — record. The maintenance ruling names only a date; the host exists in no record. No live reading applies.

**Facts and where recorded.** The App-X maintenance-track ruling names only the date ("review on 2026-12-05"), not a host, a session or a time (`D:/Rain6fish/handoff/appx-freeze-1123.md` §7.1). The recent CTO weeklies are unattended Saturday sessions opening at 04:03 (`2026-11-28.md` header and §一). 2026-12-05 is also a Saturday (checked against the calendar for this sheet). `handoff/abc-c-appx-1205-1127.md` is preparation material and says so.

**Why still open.** The date is fixed; the host is not. A session that only records readings needs no host; a session that rules on renew-or-freeze does.

**Options.**

| Option | What it does | Falsifiable consequence |
|---|---|---|
| **A. Fold into the Saturday 04:03 unattended weekly**, with §2 of the source as the agenda | Records readings; can write "not met and not observable" and apply the 11-23 freeze consequence with no extra ruling. Any change of direction still needs the user. | Falsified if the session tries to change direction (renew App-X) without the user — that is not a record-only act. If it only records and freezes, A was sufficient. |
| **B. Hold a separate hosted review on 12-05** | A ruling on renew-or-freeze can be made in the room. | Falsified if no host is named by 12-04 and the session reduces to a record-only run; a Saturday was reserved for nothing. |
| **C. Move it to another day** | The freeze decision slips with the date. | Falsified if 12-05 passes with no written sentence explaining the move; the 11-23 ruling's "12-05" cannot be left dangling. |

**Suggested default (suggestion, not a ruling; the source gave none).** A — fold into the unattended weekly. It records what is observable and executes the 11-23 consequence without requiring anyone to give up a Saturday; a change of direction is a separate, explicit decision.

**Dependencies.** R2 and R3 are applied in the session R1 names; under C, their windows and "before 12-05" deadlines move with the date.

**Where recorded.** The 12-05 minutes' header: host, time, and whether the session only records.

**If not ruled.** 12-05 has no stated host or shape; a session that must rule has no authority to, and the 11-23 freeze consequence may or may not be executed depending on who shows up.

---

#### R2 · Where G5's second reading comes from

**Question (source, §5.2).** "Where G5's second reading comes from."

**Evidence level.** E1 for the G5 run-list readings (2026-11-29 08:31); the two-release condition is E3 (written in D8).

**Facts and where recorded.** D8-C requires readings from **at least two releases** at 12-05 (decision sheet D8). Only `0.1.21` has readings (runs `46106908925`, `46109231688`; three coordinates match). `0.1.22` exists only as `0.1.22-SNAPSHOT` (Q2, `542d318`) with no release window. Two live readings from 11-29: the first scheduled run (`43 21 * * *`) has not appeared; the three defects required before promotion were fixed on 11-29 (`0aa7660f`, local main `2ff2e970`, 13/13 targeted tests). The reading-count condition is unchanged; the defects leg is met.

**Why still open.** The condition is written into D8; the action that would meet it is in no one's plan. On 12-05 the only paths are deviating from D8 or deferring.

**Options.**

| Option | What it does | Falsifiable consequence |
|---|---|---|
| **A. Schedule a `0.1.22` release in 11-30–12-04** | The condition is met; two releases have readings at 12-05. | Falsified if the release reds and the red lands on 12-05, or if the window is never opened. On the v0.1.21 precedent a release runs `release-gate` and a four-layer review — a full release inside a week that had none. |
| **B. Decide on one release's readings** | A written deviation from D8, named in the minutes. | Falsified if a later release ships with a wrong declared version that the blocking gate would have caught; if that never happens, the deviation cost was zero and B was harmless. |
| **C. Defer the blocking decision** | The condition stands; G5 stays not counted complete. | Falsified if 12-05 passes with no decision and nobody owns the second reading — G5 returns to the "recorded but unwired" state the 11-23 document warned about. |

**Suggested default (suggestion, not a ruling; the source gave none).** C — defer. A is a full release in a week that had none, and a red would land on 12-05; B is a written D8 deviation. C keeps both D8 and G5's status intact and names the missing leg.

**Dependencies.** R1 (the decision is taken at the session R1 names). Not a ruling dependency but a precondition for A: plan item P7 (a `0.1.22` release window), which is itself open.

**Where recorded.** The G5 entry in the 12-05 minutes, or the G5 row in the decision index.

**If not ruled.** D8's condition stands unmet and unowned; the 12-05 G5 slot has no basis; G5 stays not complete and the second reading has no owner.

---

#### R3 · Which reading of the App-X criterion governs

**Question (source, §5.3).** "Which reading of the App-X criterion governs."

**Evidence level.** E3 for the ruling text (D3-A); E0 for observation — nothing has run, the runner is offline.

**Facts and where recorded.** D3 ruled A — the minutes' "one `compile` success". The 11-23 draft added "within 14 days, after the guard fix, with the run id"; `handoff/abc-c-appx-1205-1127.md` §5 still lists that stricter wording as awaiting the user. The readings are not equivalent: literally, the three 2026-11-22 runs satisfy the criterion, one of them was a false green, and all three predate the guard.

**Why still open.** D3 settled whether to change the criterion, not which wording applies. Today both readings are unobservable, so the question is hidden; the moment a compile runs in 11-30–12-04, one of them must be applied.

**Options.**

| Option | What it does | Falsifiable consequence |
|---|---|---|
| **A. Literal** — any `compile` success counts, including pre-guard runs | This is the false-green channel; renews the E0 item as-is. | Falsified the moment a pre-guard run (e.g. one of the 11-22 three) is cited as satisfying the criterion. Observable in the minutes' criterion line. |
| **B. The draft's strict reading** — only a dispatch after the guard fix `d939527` counts, with a run id, inside 14 days | Today there is none, so 12-05 records "not met and not observable". | Falsified if a qualifying post-guard run with a real success marker exists and is not counted. Under B this is a qualification of D3-A, not a change of criterion. |
| **C. Choose only when a compile actually appears** | No reading is fixed now. | Falsified if a compile appears before 12-05 and the reviewing session cannot pick a reading — the review stalls. If no compile appears, A and B converge on "not observable" and C costs nothing. |

**Suggested default (suggestion, not a ruling; the source gave none).** B — the strict reading, written as a qualification of D3-A. It closes the false-green channel without changing D3's criterion; today it changes no outcome because nothing is observable.

**Dependencies.** R1 (the "14 days / before 12-05" window moves with the review date). R4 (powering the VM off closes the only path to a compile, making A/B moot). R9 depends on this outcome. Both R4 and R9 are flagged as "dependency undetermined" for ordering — the source does not order them; R3 should be ruled before either takes effect.

**Where recorded.** The criterion line of the App-X entry in the 12-05 minutes; under B, say it is a qualification of D3-A, not a change of criterion.

**If not ruled.** The first compile will be judged by whoever is in the room, and a false-green reading stays available; the App-X entry has no agreed criterion to record against.

---

#### R4 · The App-X VM state deviation

**Question (source, §5.4).** "The App-X VM state deviation."

**Evidence level.** E1 as of 11-27 (the screenshot reading); unverified since.

**Facts and where recorded.** The maintenance record says the build VM stays powered off. The last reading on 11-27 had it `running` since 2026-11-26 07:39, stuck on the Windows welcome screen, with a screenshot byte-identical to the two 11-26 captures (`handoff/abc-c-appx-1205-1127.md` §0, §5). The ACPI shutdown had been declined because of the update-corruption risk recorded on 11-26.

**Why still open.** Not a functional violation (the gate is still closed, nothing dispatches), but the state does not match the record. Both closures touch the user's own host, and nobody else may take on the update-corruption risk.

**Options.**

| Option | What it does | Falsifiable consequence |
|---|---|---|
| **A. Power it off** | The state matches the record. | Falsified if updates corrupt on the next boot — the risk the 11-26 note recorded. Observable: `VMState` reads off. |
| **B. Record it as intentionally left running, with the reason** | The record matches the device. | Falsified if the dated note is absent and the record still reads "powered off". Still consumes resources and still differs from the original wording, which the App-X note must say. |
| **C. Leave it to 12-05** | The item stays open during the review. | Falsified if it closes before 12-05 without a dated note. It dilutes the review's conclusion while open. |

**Suggested default (suggestion, not a ruling; the source gave none).** B — record it as intentionally left running with the reason. It matches the record to the device at zero risk; A carries the update-corruption risk that the 11-26 note already declined once.

**Dependencies.** R3 (A closes the only path to a compile before 12-05). Flagged "dependency undetermined" for ordering — the source does not order them.

**Where recorded.** A dated line in the App-X notes, or the unverified list of the 12-05 minutes.

**If not ruled.** The deviation persists and the record stays wrong; at 12-05 it dilutes the conclusion and remains in the unverified list.

---

#### R5 · P0-4's 12-05 acceptance

**Question (source, §5.5).** "P0-4's 12-05 acceptance."

**Evidence level.** E3 — a delivered document with baseline SHAs; checkable.

**Facts and where recorded.** `2026-11-21.md` §15 accepted P0-4 with a next step — an "AI execution entry inventory" (entry, whether it reaches the Runtime, why, owner), 2 h cap, due 12-05, acceptance "every entry carries a governed / ungoverned status". The deliverable exists: `D:/Rain6fish/handoff/p0-4-reconcile-1122.md`, 26 server-side entries with statuses, baseline `a1367f88de` / `cb45c53`. On 11-22 the user narrowed "business-triggered" and left a standing prohibition: `ai1:knowledge-document:vectorize` must not be granted to a business role. The week plan has no row for it.

**Why still open.** The list was delivered on 11-22 and the acceptance date is 12-05; nothing says whether it still stands or who checks.

**Options.**

| Option | What it does | Falsifiable consequence |
|---|---|---|
| **A. Accept the 11-22 list as the deliverable and record the acceptance** | Costs nothing. | Falsified if an AI entry landed between 11-22 and 12-05 and is missing from the list. |
| **B. Produce a fresh list at the 12-05 baseline** | 2 h; covers the interval; repeats the 11-22 reconciliation. | Falsified if the fresh list differs from the 11-22 one only by entries A's check would also have caught — B spent 2 h for nothing — or if it misses an entry the 11-22 list had. |
| **C. Do an incremental check** — carry the 11-22 list forward against the 12-05 diff | Between A and B in cost; someone still has to confirm the list as accepted. | Falsified if the 12-05 diff shows entries not in the 11-22 list; if the diff is empty, C reduces to A. |

**Status quo, and why it is not a separate option.** Pure do-nothing (record no acceptance) is not listed as an option because it is exactly the "if not ruled" outcome below: the item lapses open at 12-05 under the "acceptance not signed" line.

**Fixed check either way.** Whether `ai1:knowledge-document:vectorize` has been granted to any business role since 11-22.

**Suggested default (suggestion, not a ruling; the source gave none).** C — the incremental check. It covers the interval at moderate cost and still produces a list that a person confirms, without repeating the full 11-22 reconciliation.

**Dependencies.** None among the ten; the fixed check is independent and runs under every option.

**Where recorded.** The P0-4 row in the week plan or the roadmap, dated 12-05.

**If not ruled.** 12-05 records "acceptance not signed", the item stays open, and "P0-4 delivered" cannot be claimed; the fixed check may go unrun.

---

#### R6 · A-line branch disposition

**Question (source, §5.6).** "A-line branch disposition."

**Evidence level.** A repository fact — the branch, tip `ca8a2bc8ec`, three commits plus a hand-off; verifiable by anyone with the repository.

**Facts and where recorded.** `claude/pensive-hofstadter-73a508`, tip `ca8a2bc8ec`, three commits plus a hand-off: the second entry's `#1` rewritten as `账号 #1` (the number kept), and the detail dialog's operator name changed to prefer the host `userName` and then a narrow directory; the console `#1`/`#9901` stay as ruled on 11-28. Meanwhile U-3 fixed the operator name on main by another route — the missing `@TransMethodResult` on `OperateLogController#getOperateLog` (`1d734cedd4`).

**Why still open.** The branch is unpushed and unmerged; one of its two symptoms is already fixed differently on main, the other is unique to the branch; no ruling covers merge, push or discard.

**Options.**

| Option | What it does | Falsifiable consequence |
|---|---|---|
| **A. Merge** | The second-entry wording enters main; the detail half overlaps U-3 and needs a rebase and a check that neither overwrites the other. | Falsified if the merge overwrites U-3's fix or reintroduces `账号 #1` into the console. |
| **B. Push it as a record, do not merge** | The work is kept; main is untouched by the overlapping fix. | Falsified if the branch is lost locally before the push. |
| **C. Keep it local** | Status quo. | Falsified if worktree cleanup deletes it and the work is lost. |

**Falsifiable point under every option.** The console `#1`/`#9901` must stay as they are — answer-key criterion 1 item 3 and the six-question shape depend on them; `账号 #1` appearing in the console would be overreach.

**Suggested default (suggestion, not a ruling; the source gave none).** B — push it as a record, do not merge. It keeps the work and keeps the overlapping detail half off main, while satisfying the console-wording boundary.

**Dependencies.** R10 (its option C parks with this branch). Stated in the source.

**Where recorded.** A dated decision row in the 12-05 minutes or the roadmap.

**If not ruled.** The branch stays local and at risk of loss on cleanup; the console-wording boundary still holds, and the detail-time defect (R10) re-surfaces with the branch.

---

#### R7 · N5 criterion 5's signer and date

**Question (source, §5.7).** "N5 criterion 5's signer and date."

**Evidence level.** E3 — the ruling record and the answer-key text.

**Facts and where recorded.** D1 ruled A — status quo, no substitution for the scorer; only the scorer can sign, and the ruling line and register are blank. The dispute is the two cells A4/B4 "what changed to": the reader copied the product's fixed sentence for "new" and also self-marked "empty"; answer key §2/§3 (cell-specific) allows it, §7 (general) does not.

**Why still open.** No scorer is named and no date is set. The state can continue indefinitely — "recorded as passed" beside "criterion 5 undetermined" — at the cost that "N5 passed" can never support an external or delivery claim.

**Options.**

| Option | What it does | Falsifiable consequence |
|---|---|---|
| **A. Name the scorer and set a date (say, before 12-05)** | Criterion 5 either stands or is explicitly not established; the two-cell dispute closes. | Falsified if no signer is named by 12-04, or if a "signed" line appears without a scorer's name and date. |
| **B. Keep A indefinitely** | Zero cost. | Falsified by any citation of "N5 passed" without the four boundary sentences of verdict §11.2. |
| **C. Stop pursuing criterion 5** | A new written decision, which D1-A does not imply. | Falsified if it is treated as closed without that new decision. |

**Suggested default (suggestion, not a ruling; the source gave none).** A — name a scorer and a date before 12-05. It is the only option that closes the two-cell dispute, and it costs one naming line.

**Dependencies.** R8 — D1's signature is the scorer's, so R8's "sign all eight" cannot deliver D1 without the scorer R7 names. **Dependency undetermined:** this is derived from D1's page, not stated in §5. R7 should be ruled before R8's option A.

**Where recorded.** The D1 ruling line; under A, also the scorer's name in the N5 row of the week plan.

**If not ruled.** "Recorded as passed" and "criterion 5 undetermined" coexist indefinitely; N5 cannot support any external or delivery claim.

---

#### R8 · The decision sheet's signatures

**Question (source, §5.8).** "The decision sheet's signatures."

**Evidence level.** E3 — the ruling record; the register is blank.

**Facts and where recorded.** All eight decisions were ruled on 11-27 (D1–D5 A, D6 B, D7 A, D8 C), but every ruling line and the whole sign-off register are blank; D5, D6 and D7 say "signature pending" in so many words (`handoff/cto-1128-decisions-1126.md`).

**Why still open.** The sheet sits in a "decided, unsigned" state. Unsigned, a later session can treat any ruling as a suggestion and reopen it; signed, a change needs an explicit re-ruling.

**Options.**

| Option | What it does | Falsifiable consequence |
|---|---|---|
| **A. Sign all eight this week** | They become binding records; one signing sentence each for D5's carve-out (already drafted), D6 and D7. | Falsified if any row stays blank, or if D1's row is signed by anyone other than the scorer (D1 is the scorer's — see R7). |
| **B. Keep the status quo** | Zero cost. | Falsified if a ruling is cited as load-bearing while someone argues it never took effect. |
| **C. Sign only the three that already have consequences** (D6 no second session, D7 reader unchanged, D8 advisory job live) | Narrows the signature surface; leaves a "which are signed" burden. | Falsified if a signed one is later reopened as unsigned, or if the burden itself causes a citation error. |

**Suggested default (suggestion, not a ruling; the source gave none).** C — sign the three with consequences. It narrows the surface and leaves D1 to the scorer via R7, without pretending to sign a scorer's line.

**Dependencies.** R7 (the D1 leg). Derived from D1's page; flagged "dependency undetermined" in §5.

**Where recorded.** The sign-off register in `handoff/cto-1128-decisions-1126.md` Part 3.

**If not ruled.** The sheet stays "decided, unsigned"; any ruling can be reopened by a later session as if it were a suggestion.

---

#### R9 · P0-3 is unblocked but unscheduled

**Question (source, §5.9).** "P0-3 is unblocked but unscheduled."

**Evidence level.** E3 for the adoption and the D2/D3 rulings; E0 for the deliverable — no document has been produced.

**Facts and where recorded.** `2026-11-21.md` §15 partially adopted P0-3 ("align the App-X acceptance documents"): "not this week; until D2/D3 unfreeze", acceptance "every conclusion maps to a device, version, time and record". D2 and D3 were both ruled A on 11-27, so the unfreeze condition is met. The week plan has no row; its "no App-X code" rule does not cover documents, but nobody claimed the task either.

**Why still open.** The condition was met and the task was never picked up, nor explicitly left parked.

**Options.**

| Option | What it does | Falsifiable consequence |
|---|---|---|
| **A. Schedule it in 11-30–12-04** | A document can be produced, but its acceptance needs device/version/time records and the real compile is still E0, so it rests on E2 mock. | Falsified if it "passes acceptance" without a real compile — it would rest on E2 mock and likely fail its own acceptance, so a pass would be a false one. |
| **B. Leave it parked until a real compile exists** | Consistent with "real compile not run"; the App-X documentation line stays idle. | Falsified if a real compile appears and the document is still not produced. |
| **C. Write it as a boundary** | One line closes it, and admits the App-X documentation line produces nothing this cycle. | Falsified if the boundary line is absent and the item re-surfaces after 12-05 as if new. |

**Suggested default (suggestion, not a ruling; the source gave none).** C — write it as a boundary. A would rest on E2 mock and likely fail its own acceptance; C is honest and costs one line.

**Dependencies.** R3 / R4 — a real compile is the gate for A and B. **Dependency undetermined:** the source does not order them; if A or B is chosen, R3 should be ruled first.

**Where recorded.** A new row in the week plan, or a boundary sentence in the App-X section of the roadmap.

**If not ruled.** The item drifts unowned and re-surfaces after 12-05 unchanged.

---

#### R10 · The detail dialog's time without a zone

**Question (source, §5.10).** "The detail dialog's time without a zone."

**Evidence level.** E1 — a UI reading on 11-27 §3.2; human-read only, machine comparison unaffected.

**Facts and where recorded.** 11-27 §3.2 — the host detail dialog shows `2026-11-22 09:50:47` without a UTC offset; the list column, the console's second-entry panel and the audit-chain cell all carry one. Machine comparison is unaffected (the N5 script applies `zonedTime` on both sides); this is a human-read defect only. The A-line report called the same patch its natural landing point.

**Why still open (strictly, unowned rather than undecided).** It has been recorded twice (11-27 §3.2 and the source's check) and never scheduled or assigned.

**Options.**

| Option | What it does | Falsifiable consequence |
|---|---|---|
| **A. Schedule a small fix** | The detail time matches the other surfaces; small cost, touches Vue-Pro's formatting path. | Falsified if the fix regresses another surface's formatting. |
| **B. Record it as known and accepted** | Zero cost; the note must say "human-read inconsistency, machine readings unaffected". | Falsified if it is re-reported as new. |
| **C. Fold it into the next A-line work** | Tied to R6; if the branch is not merged, this is parked with it. | Falsified if R6 is not merged and this stays parked indefinitely without a dated note. |

**Suggested default (suggestion, not a ruling; the source gave none).** B — record it as known and accepted with the stated wording. It is zero cost and prevents a re-report; A is small but touches Vue-Pro's formatting path.

**Dependencies.** R6 (option C only). Stated in the source.

**Where recorded.** A delivery-line row in the week plan, or a known-issue row in the Vue-Pro roadmap.

**If not ruled.** It is re-reported as new, or fixed accidentally, or lost with the branch; without a note, the "machine readings unaffected" qualifier is not on record.

---

## 3. Sign-off register

Blank. No row is signed; this sheet rules nothing. A ruling exists only where a person signs a row below and the corresponding ruling line on the page.

| ID | Ruling (A / B / C) | Signed by | Date |
|---|---|---|---|
| R1 | | | |
| R2 | | | |
| R3 | | | |
| R4 | | | |
| R5 | | | |
| R6 | | | |
| R7 | | | |
| R8 | | | |
| R9 | | | |
| R10 | | | |

**Signing notes (not rulings).**
- R7 and D1 in the decision sheet are the **scorer's** to sign, not the chair's; R8's option A cannot deliver D1's row.
- R1 and R3 should be signed before R2, R4 and R9, because those hang on them (see §1).
- The source's §5 gave no recommendation for any item; every "suggested default" above is this sheet's, marked "suggestion, not a ruling".

## 4. What this sheet does not do

- It does not change the week plan, the minutes, the roadmap, the decision index or the claim table. The place each ruling is written down is named per page; this sheet does not write there.
- It does not touch `D:/Rain6fish/KeelBase-Private/**`; does not commit or push; does not open a branch; does not contact anyone.
- It does not rule for the user, the chair or the scorer. Every ruling line and every register row stays blank.
- It does not re-read App-X, G5 or KeelBase4J live; it transcribes the facts in `weekclose-next-1130.md` §5 (cutoff 2026-11-29 08:31 +08) and checks that the files it cites exist.
- It does not assert an acceptance conclusion. The forbidden phrases remain forbidden: "criterion satisfied" for App-X on a mock, an old run or a skipped job; "G5 landed / G5 complete"; acceptance passed without qualification.

---

## 中文

> **用途。** 把 `handoff/weekclose-next-1130.md` §5「需用户裁定」的十条，收敛为「一页一条」的可签字页，让它们能逐条签，而不是夹在长报告里读。本件只做格式与并列，不做裁定。所有「建议默认值」都是建议，不是裁定；源件本身没给建议，本件的建议标明是本件拟的。
>
> **成稿。** 2026-11-29（+08），周收口当日。只读。
>
> **证据截止。** 所引事实取自 `handoff/weekclose-next-1130.md` §5，其自身截止为 2026-11-29 08:31（+08）/ 00:31 UTC。本件重读了源件、核对了它引用的文件确实存在；没有重新对 App-X、G5、KeelBase4J 取实时读数。凡 08:31 之后有变动的事实，本件没有捕捉到，签字人应在页上注明。
>
> **条目数核对。** 源件的英文块与中文块各有十条（§5.1–§5.10 / 5.1–5.10），没有一条只出现在一种语言块里。以中文块为准措辞；未发现需要报告的差异。
>
> **编号。** R1–R10 是本件的编号，与源件 §5.1–§5.10 一一对应。D 编号（D1–D8）是 `handoff/cto-1128-decisions-1126.md` 决策单的；只在源件引用处引用，与 R 编号不可互换。
>
> **证据等级。** 源件 §5 没有为这十条标证据等级。每页的等级是本件对所引证据的分类，沿用项目口径：E0 = 未跑（真实编译未跑）；E1 = 带日期的现场读数；E2 = mock；E3 = 记录 / 文档级。没有一页声称 E4。等级是证据的标签，不是裁定。
>
> **边界。** 只读。不改周计划、纪要、roadmap、决定索引、认领表；不碰 `D:/Rain6fish/KeelBase-Private/**`；不 commit、不 push；不联系任何人；不替任何人裁。所有裁定行留空。
>
> **单源。** `handoff/weekclose-next-1130.md` §5（十条及其自身引用）；`D:/Rain6fish/handoff/appx-freeze-1123.md` §7.1（11-23 维护档裁定）；`handoff/abc-c-appx-1205-1127.md`（12-05 准备件）；`handoff/cto-1128-decisions-1126.md`（D1–D8 与签字登记）；`2026-11-28.md`、`2026-11-21.md` §15（经源件）；`D:/Rain6fish/handoff/p0-4-reconcile-1122.md`。

### 一、一屏结论

**最急 —— 必须在 11-30–12-04、12-05 之前定下来。**
- **R1（12-05 复核的主持人与时点）** —— 它决定 12-05 当天的形态。若要开有人主持的场次，得先占一个周六，而 12-05 只剩六天。
- **R2（G5 的第二份读数）** —— 十条里唯一一条，选 A 就要在 12-05 **之前**动手（开 `0.1.22` 发布窗口），而不是当天才议。拖到 12-05，只剩「偏离」或「推迟」两条路。

**其次 —— 在 12-05 当天或之前定下来。**
- **R3（App-X 判据读法）**、**R4（VM 状态）**、**R5（P0-4 验收）**、**R7（N5 判分人与时点）**、**R8（决策单签字）**。每条都是对既有裁定的解释或偏离，须在 12-05 复核前写成一句，否则复核后原样回来。

**可以搁置 —— 但各带丢失或重报风险。**
- **R6（A 线分支）**、**R9（P0-3）**、**R10（详情时间不带时区）**。都没日期；R6 有随工作树清理丢失的风险，R9 会空转成无主，R10 会被当成新缺陷重报。

**条目之间的依赖。**
- **R2 → R1**、**R3 → R1**：G5 决定与 App-X 判据都在 R1 指定的场次里做；若 R1 选 C 挪日期，它们的窗口随之顺延。
- **R10 → R6**：R10 的 C 与分支绑定，分支不合就跟着搁置。*（源件明写。）*
- **R8 ⇄ R7**：D1 的签字归判分人，所以 R8 的「八项全签」没有 R7 指名的判分人就签不出 D1。*（从决策单 D1 推出；§5 未明写 —— 标「依赖未定」，列在下面。）*
- **R3 → R4**：R4-A 关掉 VM，就等于断掉 12-05 前唯一可能出现编译的路径，R3 的 A/B 随之失去意义。*（推出；§5 未明写 —— 标「依赖未定」。）*
- **R9 → R3 / R4**：P0-3 的「出文档」一途，没有真实编译就过不了它自己的验收，而真实编译取决于 App-X 节点。*（源件写「直到有真实编译」。）*

**须先裁的条目（别的条挂在它们身上）。** R1（R2、R3 依赖它）、R3（R4、R9 依赖它）。R7 宜先于 R8 的 A 方案裁定。

**共同形态（源件原话）。** 六条缺的是「谁做、哪天做」（R1、R2、R4、R7、R8、R9）；四条是对既有裁定的解释或偏离（R3、R5、R6、R10）。前六条一旦有人认领就能进周计划；后四条各需要一句书面措辞，否则 12-05 之后会原样回来。

---

### 二、裁决页

#### R1 · 12-05 复核由谁主持、几点开始

**问题原文（源件 §5.1）。** 「12-05 复核由谁主持、几点开始。」

**证据等级。** E3 —— 记录级。维护档裁定只写了日期，主持人在任何记录里都不存在。无实时读数可用。

**事实与出处。** 维护档裁定只写了日期「2026-12-05 复核」，没写主持人、场次与时点（`D:/Rain6fish/handoff/appx-freeze-1123.md` §7.1）。近期 CTO 周会是每周六 04:03 的无人值守会话（`2026-11-28.md` 抬头与 §一）。2026-12-05 也是周六（本件对过日历）。`handoff/abc-c-appx-1205-1127.md` 是准备材料，自己写明不是裁定。

**为什么仍开着。** 日期是硬的，主持人不是。只记录读数的场次不需要主持人；要当场裁「续期还是冻结」的场次需要。

**方案与可证伪后果。**

| 方案 | 做什么 | 可证伪后果 |
|---|---|---|
| **A. 并入周六 04:03 的无人值守周会**，以源件第二节为议程 | 记录读数；能如实写「未达成且不可观察」，并按 11-23 已写明的后果执行冻结，无需额外裁定。任何改向仍要用户。 | 若该场次试图在没有用户的情况下改向（给 App-X 续期），即证伪 —— 那不是只做记录的动作。若它只记录并冻结，A 已够用。 |
| **B. 12-05 另开一场有人主持的复核** | 可在当场就对「续期还是冻结」拍板。 | 若到 12-04 仍无人具名主持、场次退化为只做记录，即证伪；一个周六为此白占。 |
| **C. 挪到别的日子** | 冻结决定随之顺延。 | 若 12-05 过去而没有一句书面说明交代这次挪动，即证伪；11-23 裁定的「12-05」不能悬空。 |

**建议默认值（建议，非裁定；源件未给建议）。** A —— 并入无人值守周会。它记录可观察的东西、执行 11-23 的后果，不必让谁让出一个周六；改向是另一次明写的决定。

**依赖。** R2、R3 在 R1 指定的场次里做；选 C 时，它们的窗口与「12-05 前」期限随日期顺延。

**落点。** 12-05 纪要抬头：主持人、时点、是否只做记录。

**若不裁的后果。** 12-05 没有写明的主持人与形态；需要裁定的场次没有权限裁，11-23 的冻结后果执行与否全看当天谁到场。

---

#### R2 · G5 的第二份读数从哪来

**问题原文（源件 §5.2）。** 「G5 的第二份读数从哪来。」

**证据等级。** G5 run 清单是 E1（2026-11-29 08:31 读数）；两次发布的条件是 E3（写在 D8 里）。

**事实与出处。** D8-C 要求 12-05 时凭**至少两次发布**的读数作决定（决策单 D8）。现有只有 `0.1.21` 有读数（run `46106908925`、`46109231688`，三坐标全 match）。`0.1.22` 只以 `0.1.22-SNAPSHOT` 存在（Q2，`542d318`），没有发布窗口。11-29 的两条实读：定时 `43 21 * * *` 第一次运行没出现；升阻塞前必修的三条缺陷已于 2026-11-29 修好并并入本地 main（`0aa7660f` → `2ff2e970`，13/13 定向测试）。读数条数这条未变；缺陷这条已满足。

**为什么仍开着。** 条件写在 D8 里，凑条件的动作不在任何人的计划里。12-05 一到，只剩偏离 D8 或推迟两条路。

**方案与可证伪后果。**

| 方案 | 做什么 | 可证伪后果 |
|---|---|---|
| **A. 在 11-30–12-04 排一次 `0.1.22` 发布** | 条件凑齐；12-05 时两次发布都有读数。 | 若发布变红、红带到 12-05，或窗口始终没开，即证伪。按 v0.1.21 前例，一次发布要过 `release-gate` 与四层评审 —— 等于在本周塞进一次完整发布。 |
| **B. 12-05 凭一次发布的读数作决定** | 写明这是对 D8 的偏离，记进纪要。 | 可证伪：若日后发出「构件自述契约版本错误」的版本，而这正是阻塞档本应拦住的；若始终没发生，偏离的代价为零、B 无害。 |
| **C. 把阻塞决定推后** | 条件原样保留；G5 仍不计完成。 | 可证伪：若 12-05 过去仍无决定、无人补第二条读数 —— G5 回到 11-23 文档警告过的「登记了但没接线」。 |

**建议默认值（建议，非裁定；源件未给建议）。** C —— 推后。A 是在本无发布的周里塞一次完整发布，失败会把红带进 12-05；B 是明写的 D8 偏离。C 保住 D8 与 G5 现状，并点名缺的是哪一条。

**依赖。** R1（决定在 R1 指定的场次里做）。不是裁定依赖、但 A 的前置是计划 P7（一个 `0.1.22` 发布窗口），P7 本身也开着。

**落点。** 12-05 纪要的 G5 条目，或决定索引里的 G5 行。

**若不裁的后果。** D8 的条件原样留着、仍无人认领；12-05 的 G5 时段没有依据；G5 仍不计完成，第二份读数没人负责。

---

#### R3 · 12-05 的 App-X 判据读法

**问题原文（源件 §5.3）。** 「12-05 的 App-X 判据读法。」

**证据等级。** 裁定文本是 E3（D3-A）；观察是 E0 —— 什么都没跑，runner 离线。

**事实与出处。** D3 裁 A：照纪要原文「一次 `compile` success」。11-23 的草案另加「14 天内、守卫修复之后、留 run id」，`handoff/abc-c-appx-1205-1127.md` §5 明写这条更严措辞仍待用户点头。两种读法不等价：按字面，2026-11-22 那三次 run 就满足，其中一次是假绿，三次都早于守卫。

**为什么仍开着。** D3 解决的是「要不要改判据」，没解决「用哪版措辞」。今天两种都不可观察，问题被掩盖；11-30–12-04 一旦真的跑成一次编译，必须立刻选一种。

**方案与可证伪后果。**

| 方案 | 做什么 | 可证伪后果 |
|---|---|---|
| **A. 字面读法** —— 任何 `compile` success 都算，含守卫前的旧 run | 这是假绿通道，把 E0 问题原样续期。 | 一旦某次守卫前的旧 run（如 11-22 那三次之一）被引为满足判据，即证伪。可在纪要判据行观察。 |
| **B. 草案的严格读法** —— 只有守卫修复 `d939527` 之后的派发算数，带 run id、在 14 天内 | 今天没有，12-05 记「未达成且不可观察」。 | 若存在一次符合条件的守卫后 run（带真实成功标记）却没被计入，即证伪。选 B 须写明这是对 D3-A 的限定，不是改判据。 |
| **C. 真出现一次编译时再选** | 现在不固定读法。 | 若 12-05 前出现编译而复核现场选不出读法、复核卡住，即证伪。若始终没有编译，A 与 B 都落到「不可观察」，C 零成本。 |

**建议默认值（建议，非裁定；源件未给建议）。** B —— 严格读法，写成对 D3-A 的限定。它关掉假绿通道，又不改 D3 的判据；今天因为不可观察，它不改任何结果。

**依赖。** R1（「14 天内 / 12-05 前」窗口随复核日期移动）。R4（关掉 VM 就断掉唯一可能出编译的路径，A/B 随之失去意义）。R9 依赖本条结果。R4、R9 的次序均标「依赖未定」—— 源件未排；本条宜先裁，二者才谈得上生效。

**落点。** 12-05 纪要 App-X 条目的判据行；选 B 须写明这是对 D3-A 的限定，不是改判据。

**若不裁的后果。** 第一份编译由当天在座的人按各自理解判定，假绿读法一直可选项；App-X 条目没有可记录的判据。

---

#### R4 · App-X 的 VM 状态偏差怎么收口

**问题原文（源件 §5.4）。** 「App-X 的 VM 状态偏差怎么收口。」

**证据等级。** E1，截至 11-27（截图读数）；此后未核。

**事实与出处。** 维护档写「构建 VM 保持关机」。11-27 的最后读数是 VM 自 2026-11-26 07:39 起 `running`、卡在 Windows 欢迎屏，截图与 11-26 两张逐字节相同（`handoff/abc-c-appx-1205-1127.md` §0、§5）。当时 ACPI 关机被拒，因 11-26 记下更新损坏风险。

**为什么仍开着。** 这不是功能违规（闸仍关着、没有东西派发），但与记录不符。两条收口路径都动用户自己的宿主，别人不能替用户承担更新损坏风险。

**方案与可证伪后果。**

| 方案 | 做什么 | 可证伪后果 |
|---|---|---|
| **A. 强制关机** | 状态与记录一致。 | 若下次开机时待装更新损坏 —— 即 11-26 记下的风险 —— 即证伪。可观察：`VMState` 读为关机。 |
| **B. 记成「有意保留运行」并写明理由** | 记录与实物一致。 | 若那行带日期的注记不存在、记录仍写「保持关机」，即证伪。资源仍被占用，且与原文仍差一句，App-X 笔记须注明。 |
| **C. 留到 12-05** | 复核时这条仍开着。 | 若它在 12-05 前关掉却没有带日期的注记，即证伪。开着期间会稀释复核结论。 |

**建议默认值（建议，非裁定；源件未给建议）。** B —— 记成有意保留运行并写明理由。零风险地让记录对上实物；A 带的是 11-26 已经拒绝过一次的更新损坏风险。

**依赖。** R3（A 关掉 12-05 前唯一的编译路径）。次序标「依赖未定」—— 源件未排。

**落点。** App-X 仓笔记的一行（带日期），或 12-05 纪要的未核项。

**若不裁的后果。** 偏差延续、记录继续错；12-05 时它稀释结论、留在未核清单里。

---

#### R5 · P0-4 的 12-05 验收

**问题原文（源件 §5.5）。** 「P0-4 的 12-05 验收。」

**证据等级。** E3 —— 已交付的文档，带基线 SHA，可核。

**事实与出处。** `2026-11-21.md` §15：P0-4 部分采纳，下一步 = 「AI 执行入口清单」（入口、是否经 Runtime、为何、归属），2 h 上限，截止 12-05，验收 = 每个入口有明确受治理/未治理状态。产物已有：`D:/Rain6fish/handoff/p0-4-reconcile-1122.md`，26 条服务端入口带状态，基线 `a1367f88de` / `cb45c53`。11-22 用户把「业务触发」裁成窄口径，并留禁令：`ai1:knowledge-document:vectorize` 不得授予业务角色。本周计划没有这一行。

**为什么仍开着。** 清单 11-22 交，验收日期 12-05，中间没人说这份清单还算不算数、由谁来核。

**方案与可证伪后果。**

| 方案 | 做什么 | 可证伪后果 |
|---|---|---|
| **A. 认可 11-22 清单为交付物、只记录验收** | 零成本。 | 若 11-22 到 12-05 之间有新的 AI 入口落进代码而清单没有，即证伪。 |
| **B. 在 12-05 基线上重出一份** | 2 h，覆盖区间，但重复 11-22 的对账。 | 若新清单与 11-22 清单的差别，只是 A 的检查也能抓到的那些条目 —— 则 B 白花 2 h；或若新清单漏掉 11-22 有的一条，即证伪。 |
| **C. 只做增量核对** —— 拿 11-22 清单对 12-05 的 diff 补行 | 成本居中；仍须有人确认「已验收」。 | 若 12-05 的 diff 显示 11-22 清单没有的条目，即证伪；若 diff 为空，C 退化成 A。 |

**维持现状，为何不单列。** 纯粹不作为（不记录验收）不单列为选项，因为它就是下面「若不裁」的结果：12-05 记「验收未签」、该项留开。

**两路共同的固定检查。** 11-22 以来 `ai1:knowledge-document:vectorize` 有没有被授予任何业务角色。

**建议默认值（建议，非裁定；源件未给建议）。** C —— 增量核对。它成本居中地覆盖区间，产出仍由人确认，又不重复整场 11-22 对账。

**依赖。** 与其余九条不耦合；固定检查独立，任何方案下都跑。

**落点。** 周计划或 roadmap 里 P0-4 一行，带 12-05 的验收日期。

**若不裁的后果。** 12-05 记「验收未签」，该项留开，「P0-4 已交付」无从声明；固定检查可能没人跑。

---

#### R6 · A 线分支的去留

**问题原文（源件 §5.6）。** 「A 线分支的去留。」

**证据等级。** 属仓内事实 —— 分支、tip `ca8a2bc8ec`、三笔提交加交接件，任何有仓的人都可核。

**事实与出处。** `claude/pensive-hofstadter-73a508`，tip `ca8a2bc8ec`，三笔提交加交接件：第二入口 `#1` 改写成 `账号 #1`（编号保留）、详情弹窗操作人名字改为先用宿主 `userName` 再走窄名录；控制台 `#1`/`#9901` 按 11-28 裁定维持现状。同期 U-3 已用另一条路在 main 修好操作者名 —— `OperateLogController#getOperateLog` 补 `@TransMethodResult`（`1d734cedd4`）。

**为什么仍开着。** 分支未推送、未合入；两个症状里一个已在 main 另有解法，另一个是分支独有；合、推、弃都没有裁定。

**方案与可证伪后果。**

| 方案 | 做什么 | 可证伪后果 |
|---|---|---|
| **A. 合入** | 第二入口文案进 main；详情那半边与 U-3 重叠，须先 rebase 并确认互不覆盖。 | 若合并覆盖掉 U-3 的修复、或把 `账号 #1` 重新带进控制台，即证伪。 |
| **B. 推送留档、不合** | 工作留痕，主线不受重叠修复影响。 | 若推送前分支在本地丢失，即证伪。 |
| **C. 保留本地** | 延续现状。 | 若工作树清把分支删掉、工作丢失，即证伪。 |

**可证伪点（任何方案下）。** 控制台 `#1`/`#9901` 必须原样 —— 答案键判据 1 第 3 项与六问形状依赖它们；控制台出现 `账号 #1` 即越界。

**建议默认值（建议，非裁定；源件未给建议）。** B —— 推送留档、不合。既留住工作，又让重叠的那半边不碰 main，同时守住控制台措辞边界。

**依赖。** R10（其 C 与本分支绑定）。源件明写。

**落点。** 12-05 纪要或 roadmap 的一行带日期决定。

**若不裁的后果。** 分支留在本地、有随清理丢失的风险；控制台措辞边界仍成立，详情时间缺陷（R10）随分支一起重浮。

---

#### R7 · N5 判据 5 的判分人与时点

**问题原文（源件 §5.7）。** 「N5 判据 5 的判分人与时点。」

**证据等级。** E3 —— 裁定记录与答案键文本。

**事实与出处。** D1 裁 A：维持现状，不代判分人裁；只有判分人能签，裁定行与登记至今空白。争议是 A4/B4 两格「改成什么」：读者照录产品对「新建」的固定句，同时自标「空」；答案键 §2/§3 格专属规则判成立，§7 通则判不成立。

**为什么仍开着。** 判分人没具名、没期限。现状可以无限期持续 —— 「记录层记为通过」与「判据 5 未定」并存 —— 代价是「N5 通过」撑不起任何对外或交付声明。

**方案与可证伪后果。**

| 方案 | 做什么 | 可证伪后果 |
|---|---|---|
| **A. 指名判分人并定期限（例如 12-05 前）** | 判据 5 要么成立、要么明确不成立，两格争议收口。 | 若到 12-04 仍无人具名，或出现一行「已签」却没有判分人姓名与日期，即证伪。 |
| **B. 无限期维持 A** | 零成本。 | 任何一次「N5 通过」的引用不带判定包 §11.2 四句边界，即证伪。 |
| **C. 不再追判据 5** | 需要一个新的书面决定，D1-A 推不出来。 | 若未作那个新决定就被当作已关闭，即证伪。 |

**建议默认值（建议，非裁定；源件未给建议）。** A —— 指名判分人并定在 12-05 前。它是唯一能收口两格争议的一条，成本是一行具名。

**依赖。** R8 —— D1 的签字归判分人，所以 R8 的「八项全签」没有 R7 指名的判分人就签不出 D1。**依赖未定：** 此点从决策单 D1 推出、§5 未明写。R7 宜先于 R8 的 A 方案裁定。

**落点。** 决策单 D1 裁定行；选 A 另在周计划 N5 行写明判分人。

**若不裁的后果。** 「记录层记为通过」与「判据 5 未定」无限期并存；N5 撑不起任何对外或交付声明。

---

#### R8 · 决策单的签字

**问题原文（源件 §5.8）。** 「决策单的签字。」

**证据等级。** E3 —— 裁定记录；登记表空白。

**事实与出处。** 八项都已在 11-27 裁定（D1–D5 A、D6 B、D7 A、D8 C），但每页裁定行与整张签字登记表全空；D5、D6、D7 明写「签字待办」（`handoff/cto-1128-decisions-1126.md`）。

**为什么仍开着。** 单子处于「已决定、未签」状态。不签，后来的会话可以把任一条当建议重开；签了，改动须走明写的重新裁定。

**方案与可证伪后果。**

| 方案 | 做什么 | 可证伪后果 |
|---|---|---|
| **A. 本周全部签掉** | 八项成为有约束力的记录；为 D5 的豁免（措辞 11-27 已拟）、D6、D7 各写一句签字措辞。 | 若任何一行留空，或 D1 那行由判分人以外的人签（D1 归判分人 —— 见 R7），即证伪。 |
| **B. 维持现状** | 零成本。 | 若某条被引用为依据、同时有人主张它没生效，即证伪。 |
| **C. 只签已有实际后果的三项**（D6 不办第二场、D7 读数器不动、D8 告警作业已上线） | 收窄签字面，留下「哪些签了」的口径负担。 | 若已签的一条日后被当作未签重开，或这层负担本身导致一次引用出错，即证伪。 |

**建议默认值（建议，非裁定；源件未给建议）。** C —— 只签已有后果的三项。它收窄签字面，把 D1 留给 R7 的判分人，不去代签判分人的那一行。

**依赖。** R7（D1 这一格）。从决策单 D1 推出；§5 标「依赖未定」。

**落点。** `handoff/cto-1128-decisions-1126.md` 第三部分签字登记表。

**若不裁的后果。** 单子停在「已决定、未签」；任何一条都能被后来的会话当作建议重开。

---

#### R9 · P0-3 已解冻但没排期

**问题原文（源件 §5.9）。** 「P0-3 已解冻但没排期。」

**证据等级。** 采纳记录与 D2/D3 裁定是 E3；交付物是 E0 —— 尚未出文档。

**事实与出处。** `2026-11-21.md` §15：P0-3「对齐 App-X 验收文档」部分采纳，「本周不动；待 D2/D3 解冻」，验收 = 每个结论对应设备、版本、时间与记录。D2、D3 已于 11-27 都裁 A，解冻条件已满足。本周计划没有这一行；计划「不改 App-X 代码」不覆盖文档，但也没人认领。

**为什么仍开着。** 条件解除了、任务没被捡起，也没人明说继续挂着。

**方案与可证伪后果。**

| 方案 | 做什么 | 可证伪后果 |
|---|---|---|
| **A. 排进 11-30–12-04** | 能出文档，但验收要设备/版本/时间记录，而真实编译仍是 E0，文档只能建在 E2 mock 上。 | 若它在没有真实编译的情况下「通过验收」，即证伪 —— 那只能建在 E2 mock 上、大概率过不了自己的验收，所以通过即是假通过。 |
| **B. 挂到有真实编译之后** | 与「真实编译未跑」一致；App-X 文档线继续空转。 | 若真实编译出现了、文档仍未出，即证伪。 |
| **C. 写成边界** | 一行收口，等于承认 App-X 文档线本周期不产出。 | 若那句边界句缺失、该项 12-05 后当新事项重浮，即证伪。 |

**建议默认值（建议，非裁定；源件未给建议）。** C —— 写成边界。A 会建在 E2 mock 上、大概率过不了自己的验收；C 诚实，成本一行。

**依赖。** R3 / R4 —— 真实编译是 A、B 的门。**依赖未定：** 源件未排；若选 A 或 B，R3 宜先裁。

**落点。** 周计划新增一行，或 roadmap 里 App-X 段的边界句。

**若不裁的后果。** 该项空转、无主，12-05 后原样当新事项回来。

---

#### R10 · 详情弹窗的时间不带时区

**问题原文（源件 §5.10）。** 「详情弹窗的时间不带时区。」

**证据等级。** E1 —— 11-27 §3.2 的界面读数；纯人读，机器比对不受影响。

**事实与出处。** 11-27 §3.2：宿主详情弹窗读到 `2026-11-22 09:50:47`，无 `UTC±HH:MM`；列表列、控制台第二入口面板、审计链那一格都带偏移。机器比对不受影响（N5 脚本两侧都过 `zonedTime`），纯属人读缺陷。A 线报告说同一个补丁是它自然的落点。

**为什么仍开着（严格说是没负责人）。** 记了两次（11-27 §3.2 与源件的检查），始终没排期、没归属。

**方案与可证伪后果。**

| 方案 | 做什么 | 可证伪后果 |
|---|---|---|
| **A. 排一个小修** | 详情时间与其它面一致；成本小，但要动 Vue-Pro 的格式化路径。 | 若修复把另一个面的格式化改坏，即证伪。 |
| **B. 记成已知并接受** | 零成本；须写明「人读不一致、机器读数不受影响」。 | 若日后它被当成新缺陷重报，即证伪。 |
| **C. 并入下一次 A 线工作** | 与 R6 绑定；分支不合就跟着搁置。 | 若 R6 未合、此项无限期搁置且没有带日期的注记，即证伪。 |

**建议默认值（建议，非裁定；源件未给建议）。** B —— 记成已知并接受，附上那行措辞。零成本、防重报；A 虽小但要动 Vue-Pro 的格式化路径。

**依赖。** R6（仅 C 方案）。源件明写。

**落点。** 周计划交付线一行，或 Vue-Pro roadmap 的已知问题行。

**若不裁的后果。** 被当新缺陷重报，或被顺手改掉，或随分支丢失；没有注记，「机器读数不受影响」这层限定就不在案。

---

## 三、签字登记表

空白。没有任何一行被签；本件不做裁定。只有人在下表的某一行、以及对应页的裁定行上签字，才算一次裁定。

| 编号 | 裁定（A / B / C） | 签字人 | 日期 |
|---|---|---|---|
| R1 | | | |
| R2 | | | |
| R3 | | | |
| R4 | | | |
| R5 | | | |
| R6 | | | |
| R7 | | | |
| R8 | | | |
| R9 | | | |
| R10 | | | |

**签字说明（不是裁定）。**
- R7 与决策单的 D1 归**判分人**签，不由主持人代签；R8 的 A 方案签不出 D1 那一行。
- R1、R3 应排在 R2、R4、R9 之前签，因为后三者挂在它们身上（见第一节）。
- 源件 §5 对任何一条都没给建议；上面的「建议默认值」都是本件拟的，标「建议，非裁定」。

## 四、本件不做什么

- 不改周计划、纪要、roadmap、决定索引、认领表。每条裁定写到哪里，已在各页的「落点」写明；本件不往那里写。
- 不碰 `D:/Rain6fish/KeelBase-Private/**`；不 commit、不 push；不开分支；不联系任何人。
- 不替用户、主持人或判分人裁。每页的裁定行与登记表的每一行都留空。
- 不重新对 App-X、G5、KeelBase4J 取实时读数；只转写 `weekclose-next-1130.md` §5 的事实（截止 2026-11-29 08:31 +08），并核对它引用的文件确实存在。
- 不作验收结论。禁用措辞照旧禁用：对 App-X 凭 mock、旧 run 或被跳过的作业写「判据满足」；「G5 已落地 / G5 完成」；不加限定的「验收通过」。
