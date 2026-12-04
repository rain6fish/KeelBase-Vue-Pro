# Sign-off pack — D5 / D7 / D8 (this page signs nothing) / 签字前材料 —— D5 / D7 / D8（本页不签任何字）

**Nature.** Materials for a signer. This page makes no ruling, signs nothing, changes no decision sheet or decision file, contacts nobody, commits nothing and pushes nothing. Every ruling line it quotes is still blank in the source. A note that a ruling was "received" records a decision; only a person's signature on the ruling line makes it binding — that is the decision sheet's own rule (`handoff/cto-1128-decisions-1126.md:13`, `:24`).

**Prepared.** 2026-12-01 (+08). Each page states its evidence cutoff. Where a live check on 12-01 differs from the 11-30 source pages, the difference is marked and dated; the pack records both readings and does not choose for the signer.

**Scope.** Three rulings from the 2026-11-28 CTO weekly decision sheet:
- **D5** — the 4J cross-day bump: deviation record or violation. Ruled A.
- **D7** — CT-4: which push is the order measured against. Ruled A.
- **D8** — G5 artifact-contract check: wire now or record the deferral. Ruled C.

D1–D4 and D6 are outside this pack. D1 is the one ruling in the sheet that names a signer other than the chair (the scorer, `:77`); it is not part of this pack and nothing here should be read as covering it.

---

## 0. How to use this pack

Each page below carries, in order:

1. the exact line to sign, quoted verbatim, with file and line number (English page and Chinese page);
2. the "Ruling received (11-27)" block the signature ratifies, also quoted;
3. what signing asserts — one paragraph;
4. what signing does not assert;
5. what follows after the signature;
6. the ledger gaps that bear on that page.

The four gaps common to all three are collected in §4. §3 states who can sign.

---

## 1. D5 — the 4J cross-day bump

### 1.1 The line to sign

> **Ruling line.** Ruling: ☐ A ☐ B ☐ C | Signed / date: ____________________

— English §D5, `handoff/cto-1128-decisions-1126.md:201` (the Chinese page's line is at `:583`).

The sign-off register row for D5 is blank at `:356`.

### 1.2 What the signature ratifies (verbatim)

> **Ruling received (11-27).** The user ruled **A**: the 4J cross-day bump is recorded as a **deviation**, with the distinction from the 11-24 VIOLATION in the same line. Because the 2026-11-26 ruling's same-day clause read literally covers a cross-day bump, A needs an explicit carve-out. Proposed wording for the ruling line — replaceable, and not a signature: *"The same-day clause binds the consumer bump that follows a contract push. Where the bump crosses the day boundary and the direction is correct (contract push → bump → consumer push), the day and the order are recorded as separate facts, and the case is logged as a deviation, not a violation."* **This note records the decision; the ruling line stays blank until a person signs it.**

— `handoff/cto-1128-decisions-1126.md:197`.

The carve-out text itself is no longer only a proposal: it was written into the minutes on 11-29 (`KeelBase-Private/notes/项目周例会/2026-11-28.md:152`, commit `fb947460`), and the roadmap's v1.23.0 time line was corrected in the same commit (`KeelBase4J/roadmap.md:464,466`). The signature does not invent the wording; it ratifies text that already exists and makes the carve-out operative.

### 1.3 What signing asserts

That the 4J cross-day bump is recorded as a **deviation**, not a violation; that the distinction from the 11-24 VIOLATION is stated in the same record; that the carve-out sentence above is the reading attached to the ruling, because the 2026-11-26 same-day clause read literally does cover a cross-day bump; and that, apart from that reading, the same-day clause stands unchanged and 11-24 is untouched.

### 1.4 What signing does not assert

- **Not that the cross-day bump complied with the same-day clause.** A deviation is a recorded departure, not compliance. The signature classifies it; it does not make it conforming.
- **Not a standing permission for future cross-day bumps.** The carve-out fixes the classification of the stated shape — day boundary crossed, direction correct. A cross-day case with the wrong direction or order is outside it and still reads as a violation.
- **Not a rewrite of 11-24.** The 11-24 host-line instance stays a VIOLATION on the order leg (86 s; `cto-1128-decisions-1126.md:197`, `:239`).
- **Not a reconciliation of D68.** D68 records the 11-23 pin moves as authorized work (`KeelBase-Private/KeelBase-Vue-Pro/决定索引.md:104`); that is the authorization question. Order and timing are D7's question. The two records coexist (see §5.2).
- **Not a signature by way of the index.** The three rulings were registered as D70–D72 on 2026-12-01 (`决定索引.md`); an index entry records the content, not a signature (see §5.1).

### 1.5 What follows

The deviation line becomes the record future cross-day cases cite. An audit that treats the same shape as a violation without explanation falsifies A (`cto-1128-decisions-1126.md:189`). The record now sits under a released version — v0.1.21 shipped on top of it, and v0.1.22 followed on 11-30 — rather than only in a plan, so the gap is visible to anyone reading the release history.

---

## 2. D7 — the CT-4 basis

### 2.1 The line to sign

> **Ruling line.** Ruling: ☐ A ☐ B ☐ C | Signed / date: ____________________

— English §D7, `handoff/cto-1128-decisions-1126.md:253` (Chinese page at `:635`). Register row blank at `:358`.

### 2.2 What the signature ratifies (verbatim)

> **Ruling received (11-27).** The user ruled **A**: the contract push is the release tag push, the rule is unchanged. 11-24 recorded as a violation on the order leg (86 s, consistent with `3b08706b`); 11-23 recorded as a violation, outside the three allowed moments; no rule change, no code change; B and C not adopted. Recorded in `handoff/ct4-ruling-options-1127.md` §10. **This note records that the decision was made; it does not sign this sheet** — the ruling line and the sign-off register stay blank until a person signs them here.

— `handoff/cto-1128-decisions-1126.md:251`.

The §10 record says the same in fuller form (`handoff/ct4-ruling-options-1127.md:241-253`) and closes with the line that matters for the signer: it "does not replace the CTO's meeting signature" (`:273`). The ruling line at `:253` is that signature.

### 2.3 What signing asserts

That "the contract push" is the **release tag push**; that 11-24 (`8f9baa75`) is a VIOLATION on the order leg — the bump at 19:01:58 precedes the `v1.23.0` tag push at 19:03:24 by 86 s, same day held, consistent with `3b08706b`; that 11-23 is a VIOLATION and outside CT-4's three allowed moments; that the reader stays tag-only and the rule text is unchanged; that options B and C are not adopted, with no retroactive rewrite and no prospective amendment; and that the checker's continued VIOLATION readings on both findings are the intended reading, not a defect to fix.

### 2.4 What signing does not assert

- **Not that the repository files are byte-identical since 11-27.** A non-anchor code fix landed on 11-27 (`16e3721`: branch name passed to the report, 40–64-hex reflog SHAs accepted), and `conformance/vectors/README.md` was edited on 11-28 for the v1.24.0 pin bump and the schema range. What is unchanged is the anchor, the reader's tag-only logic, and the CT-4 rule paragraphs (EN ~`:83-84`, ZH ~`:106-107`). Any record that says "README untouched" is imprecise; the accurate statement is "the CT-4 rule paragraphs are unchanged; the file changed only in the pin statement and schema range" (`handoff/weekclose-rulings-1129.md` §2 item 4).
- **Not that the 11-23 move was unauthorized.** D68 records the user confirming the two pin moves as authorized work. D7 answers the order/timing question, not the authorization question; signing it neither overturns nor restates D68.
- **Not that a replay-then-tag release will pass.** Under this basis it will keep reading VIOLATION; that is the point of the reading.
- **Not permanence.** Changing the basis later (B or C) requires its own explicit ruling and an explicit disposition of `3b08706b`.

### 2.5 What follows

Every audit re-reports both findings, by design. The recurring question — "why is 11-24 a violation when the commit had already reached contract main 34 s earlier?" — now has a written answer: the anchor is the tag push. The same argument will return on the next replay-then-tag release, and the answer will be this ruling rather than a re-litigation.

---

## 3. D8 — G5, the two-step direction

### 3.1 The line to sign

> **Ruling line.** Ruling: ☐ A ☐ B ☐ C | Signed / date: ____________________

— English §D8, `handoff/cto-1128-decisions-1126.md:281` (Chinese page at `:663`). Register row blank at `:359`.

### 3.2 What the signature ratifies (verbatim)

> **Ruling received (11-27).** The user ruled **C**: two steps — an advisory, non-blocking job first; the blocking decision at 12-05 on at least two releases of readings; the manifest-section, error-reporting and inflate-bound defects fixed before any promotion to blocking. The ruling fixes the direction only: **this sheet wires nothing**, the job is separate work, and G5 is not counted complete on 11-29. If the CI change approval is refused, B with the runbook line is the fallback. **This note records that the decision was made; it does not sign this sheet.**

— `handoff/cto-1128-decisions-1126.md:277`. The 11-28 update is at `:279`: the job is built (`KeelBase/.github/workflows/g5-artifact-contract.yml`, merged `5c38b1f1`), runs green, and **G5 is still not counted complete**.

### 3.3 What signing asserts

That the **direction** is fixed: an advisory, non-blocking job first; the blocking decision at the 12-05 review on at least two releases of readings; the three named defects fixed before any promotion; G5 not counted complete on 11-29; B as the fallback if the CI change approval is refused.

### 3.4 What signing does not assert

- **Not that G5 is complete**, and not that the advisory job is a gate. Verified live on 2026-12-01: KeelBase `main` is **not protected** (`gh api repos/rain6fish/KeelBase/branches/main/protection` → 404 "Branch not protected"); the workflow is separate from `ci.yml`, nothing lists it under `needs:`, and it is not a required status check. A red reddens exactly one run page. The job's own report says the same: "it prevents nothing, gates nothing" (`handoff/g5-advisory-job-1128.md` §8).
- **Not that the blocking question is decided now.** That is a separate ruling line on `handoff/g5-1205-decision-1130.md:175` (Chinese `:359`), due at the 12-05 review.
- **Not that the two-release condition is met by the signature**, nor that it is waived. It is a precondition on the 12-05 decision, not on this signature. Signing C while the condition is unmet does not convert the 12-05 outcome into a promotion.
- **Not that the schedule is dependable.** The first scheduled run fired 4 h 56 min late (`g5-1205-decision-1130.md` §2.2). A review that needs a fresh reading on the day should dispatch, not wait.

### 3.5 What follows

C becomes a binding record, so a later session cannot treat the two-step direction as a suggestion; changing it needs an explicit re-ruling. The 12-05 review must record an explicit G5 outcome — "condition met, decide" or "condition not met, defer" — because silence is not an outcome (`g5-1205-decision-1130.md` §5, last paragraph). If the condition is unmet, the faithful path is that page's option 3, not an ad-hoc promotion.

### 3.6 The condition, as of 12-01 — a live correction

**Defect leg: met.** All three pre-promotion defects were fixed in `0aa7660f`, merged as `2ff2e970`, with 13/13 tests on `main` (`g5-1205-decision-1130.md` §2.4).

**Reading-count leg: the 11-30 sources said unmet; a live check on 12-01 shows it appears met.** The 11-30 pages record one release with readings — `v0.1.21` only, five or six readings, no `v0.1.22` (`g5-1205-decision-1130.md` §2.3; `handoff/weekclose-next-1130.md` §一 item 3). On 12-01 the live state is:

- `v0.1.22` is pushed: tag object `4c5e5d18` → commit `8e6591fb`, created 2026-11-30 21:50 (+08) (`git ls-remote --tags`, local tag date).
- All three coordinates return **200** on Maven Central (`keelbase4j-protocol`, `keelbase4j-core`, `keelbase4j-springai`, version 0.1.22).
- G5 run **`46441836162`** (2026-11-30T14:41Z, `workflow_dispatch`, head `3b60c1948b`) read **0.1.22 — pin v1.24.0**, three coordinates 200, **match** on all three, each sha256 equal to Central's published `.sha256`.

So two releases now carry at least one green reading each. **Before relying on "condition not met", re-read the 12-05 sheet: its §2.3 now carries a dated 12-01 update block.** Whether one dispatch reading of 0.1.22 is enough for the signer — D8 says "at least two releases of readings", which this literally satisfies — is the signer's call. Nothing on this page counts the condition met; it records the reading.

---

## 4. Who signs

**All three can be signed by the same person: the rule owner / CTO.** None of the three names a second signer; the sheet's own boundary says it "does not rule for any person" (`cto-1128-decisions-1126.md:13`), and the sign-off register has one "Signed by" column for all eight rows (`:348-359`).

The only ruling in the sheet that actually names someone else is **D1**, whose line reads "signed by the scorer, not the chair" (`:77`, `:459`). It is not in this pack. Nothing here authorises the CTO to sign D1 or any other person's page.

What a signature buys, in the week-close-out audit's words (`handoff/weekclose-next-1130.md` §5.8): unsigned, a later session can treat any ruling as a suggestion and reopen it; signed, a change needs an explicit re-ruling. That applies to all three.

---

## 5. Known ledger gaps a signer should know

### 5.1 The decision index had no B-line entry; D70–D72 were registered on 2026-12-01

As of the 11-29 B-line status, the last numbered decision was `D69` and the next free number was D70 (`handoff/b-line-status-1129.md` §1.5 item 1). **That gap is now closed:** D70 (4J cross-day deviation), D71 (CT-4 basis) and D72 (G5 two-step) were entered on 2026-12-01 in `KeelBase-Private/KeelBase-Vue-Pro/决定索引.md`, and the number-source note now points at D73. Each entry records the ruling, the readings, and the fact that the decision sheet's ruling line is still blank — **an index entry is not a signature**. Signing the sheet still does not enter anything by itself.

### 5.2 D68 and the CT-4 record frame the same 11-23 commits differently

- `决定索引.md:104` (D68) records the two 11-23 pin moves (`c060ecf5`→`1222354`, `2ea7f597`→`fe08a20`) as **authorized work** confirmed by the user on 11-23; it does not mention push order.
- `handoff/ct4-ruling-options-1127.md:246` calls the same development-time pin move a **VIOLATION**, 5 h 42 min before the contract's first push, and outside the three allowed moments.

The two answer different questions — authorization versus order and timing — and neither reconciles the other. A later reader will see both. Signing D5 or D7 does not fix this; D7 signs the order/timing reading, D68 keeps the authorization finding.

### 5.3 D8's "at least two releases of readings" — the 11-30 reading and the 12-01 reading

As of the 11-30 pages: **unmet** — one release (`0.1.21`), five or six readings, no second release (`g5-1205-decision-1130.md` §2.3; `weekclose-next-1130.md` §一 item 3). As of the live check on 12-01: **appears met** — `v0.1.22` published and read green on all three coordinates in run `46441836162` (details and links in §3.6). This pack records both and decides neither. The 12-05 decision sheet now carries a dated 12-01 update under its §2.3 and points at `handoff/g5-1205-addendum-1201.md`; read that block before relying on either state.

### 5.4 The G5 advisory tier is not a gate

Verified 2026-12-01: no branch protection on KeelBase `main` (404), no required check, no `needs:` anywhere pointing at the job. The job produces readings; it stops nothing. Signing D8 does not change this, and no wording in the pack should be read as "G5 is now enforced".

---

## 6. Sources

- `handoff/cto-1128-decisions-1126.md` — D5 (`:171-203`, Chinese `:553-585`), D7 (`:233-255`, Chinese `:615-637`), D8 (`:259-283`, Chinese `:641-665`), sign-off register (`:348-359`, Chinese `:730-741`), boundary (`:13`, `:24`).
- `handoff/ct4-ruling-options-1127.md` §10 — `:241-253` (English), `:257-269` (Chinese), `:273` (does not replace the CTO's meeting signature).
- `handoff/g5-advisory-job-1128.md` — job build, triggers, non-blocking rationale (§1, §5, §8).
- `handoff/g5-1205-decision-1130.md` — the 12-05 blocking decision page: readings table (§2.1), schedule lateness (§2.2), two-release condition (§2.3, with its 12-01 update), defect fixes (§2.4), promotion surfaces and branch protection (§4), ruling line (`:175` / `:359`). Its 12-01 update and `handoff/g5-1205-addendum-1201.md` carry the v0.1.22 reading.
- `handoff/weekclose-rulings-1129.md` — 11-29 audit: D5 drift and its 11-29 correction, D7 note on README/reader, D8 note on the schedule.
- `handoff/weekclose-next-1130.md` §5.8 — the sign/not-sign consequence.
- `handoff/b-line-status-1129.md` §1.4–§1.5, §4 — B-line state, the two record-level gaps, who signs.
- `KeelBase-Private/KeelBase-Vue-Pro/决定索引.md:104` (D68), `:108-112` (D70–D72, registered 2026-12-01), `:114` (next free number D73).
- `KeelBase-Private/notes/项目周例会/2026-11-28.md:151-152` — D5 row and the carve-out sentence (written 11-29, `fb947460`).
- `KeelBase-Private/KeelBase4J/roadmap.md:464,466` — v1.23.0 bump time separation (same commit).
- Shared memory: `ct4-basis-ruling.md`, `ct4-4j-crossday-ruling.md`, `g5-advisory-first-ruling.md`.
- Live checks, 2026-12-01: KeelBase4J `git ls-remote --tags` / tag date; Maven Central HEAD for 0.1.22 ×3; `gh run list` / `gh run view 46441836162` for the G5 workflow; `gh api .../branches/main/protection` (404).

---

# 中文

**性质。** 供签字人使用的材料。本页不下任何裁定、不签任何字、不改决策单或任何决策文件、不联系任何人、不提交、不推送。本页引用的每一条裁定行在原件中仍然是空白。记「已收裁定」只说明决定已作出；只有有人在裁定行上签字，裁定才生效——这是决策单自己的规矩（`handoff/cto-1128-decisions-1126.md:13`、`:24`）。

**成稿。** 2026-12-01（+08）。每一页写明证据截止点。凡 12-01 的实查与 11-30 的来源页不一致，均标注日期；本件两种读数都记，不替签字人做选择。

**范围。** 取自 2026-11-28 CTO 周会决策单的三条裁定：
- **D5** —— 4J 跨日 bump：偏差登记还是违规。已裁 A。
- **D7** —— CT-4：顺序对着哪一次推送量。已裁 A。
- **D8** —— G5 产物契约核对：现在接线还是正式记录后置。已裁 C。

D1–D4 与 D6 不在本件范围内。全单中真正指名了别人签的只有 D1（判分人，`:459`）；它不在本件内，本件任何一句话都不覆盖它。

---

## 〇、怎么用

下面每一页依次给出：

1. 要签的那一行原文、文件与行号（英文页与中文页各一处）；
2. 签字所要追认的「已收裁定（11-27）」段，同样照录；
3. 签下去等于断言什么；
4. 不等于断言什么；
5. 签了之后的后果；
6. 与本页相关的账目缺口。

三条共有的四处缺口集中列在第五节；第四节写谁可以签。

---

## 一、D5 —— 4J 跨日 bump

### 1.1 要签的那一行

> **裁定行。** 裁定：☐A ☐B ☐C ｜ 签字/日期：____________________

—— 中文 §D5，`handoff/cto-1128-decisions-1126.md:583`（英文页的同一行在 `:201`）。签字登记表中 D5 一行在 `:738`，空白。

### 1.2 签字追认的原文

> **已收裁定（11-27）。** 用户裁定**选 A**：4J 跨日 bump 按**偏差**登记，并在同一行写明与 11-24 VIOLATION 的区别。由于 11-26 裁定的同日条款按字面覆盖跨日 bump，选 A 需要一条明写的豁免。裁定行上拟用的措辞如下（可替换，不是签字）：*「同日条款约束的是契约推送之后的那次消费方 bump。当 bump 跨过日界而方向正确（契约推 → bump → 消费方推）时，日期与顺序分别如实记录，该案按偏差登记，不按违规。」* **本段只记决定已作出；裁定行在有人签字之前保持空白。**

—— `handoff/cto-1128-decisions-1126.md:579`。

豁免句本身已不只是一份拟稿：11-29 已写进纪要（`KeelBase-Private/notes/项目周例会/2026-11-28.md:152`，提交 `fb947460`），roadmap 的 v1.23.0 时刻行也在同一提交里订正（`KeelBase4J/roadmap.md:464,466`）。所以签字不是新造措辞，而是追认已有文字、并使豁免生效。

### 1.3 签下去等于断言什么

等于断言：4J 跨日 bump 按**偏差**登记，不按违规；与 11-24 VIOLATION 的区别写在同一记录里；上述豁免句就是附在本裁定上的读法——因为 2026-11-26 裁定的同日条款按字面确实覆盖跨日 bump；除此读法之外，同日条款原样不动，11-24 不受影响。

### 1.4 不等于断言什么

- **不等于说这次跨日 bump 符合了同日条款。** 偏差是**已登记的一次偏离**，不是合规。签字给它分类，不代表它达标。
- **不等于给今后的跨日 bump 开了常设许可。** 豁免只固定一种形状的分类——跨过日界、方向正确。方向或顺序不对的跨日案不在其内，仍按违规读。
- **不等于改写 11-24。** 11-24 宿主线那一案仍是顺序腿上的 VIOLATION（86 秒；`cto-1128-decisions-1126.md:197`、`:239`）。
- **不等于与 D68 对账。** D68 记的是 11-23 两次挪 pin 属授权工作（`KeelBase-Private/KeelBase-Vue-Pro/决定索引.md:104`），回答的是授权问题；顺序与时刻是 D7 的问题。两条记录并存（见 §五.2）。
- **不等于凭索引条目就算签了字。** 三条已于 2026-12-01 登记为 D70–D72（`决定索引.md`）；索引记的是内容，不是签名（见 §五.1）。

### 1.5 签了之后的后果

偏差这一行会成为今后同类跨日案引用的记录。日后审计若把同一形态按违规处理而不解释，即证伪 A（`cto-1128-decisions-1126.md:189`）。这条记录现在压在已发布版本之下——v0.1.21 已在它之上发布，11-30 又有 v0.1.22——所以缺口不再只存在于计划里，读发布史的人都能看到。

---

## 二、D7 —— CT-4 基准

### 2.1 要签的那一行

> **裁定行。** 裁定：☐A ☐B ☐C ｜ 签字/日期：____________________

—— 中文 §D7，`handoff/cto-1128-decisions-1126.md:635`（英文页在 `:253`）。签字登记表 D7 一行在 `:740`，空白。

### 2.2 签字追认的原文

> **已收裁定（11-27）。** 用户裁定**选 A**：契约推送指发布 tag 推送，规则不动。11-24 按顺序腿记违规（86 秒，与 `3b08706b` 一致）；11-23 记违规，并写明不在三个允许时刻内；不改规则、不改代码；不采纳 B、C。记录见 `handoff/ct4-ruling-options-1127.md` §10。**本段只记「决定已作出」，不等于在本单上签字** —— 裁定行与签字登记在有人于本单签字之前保持空白。

—— `handoff/cto-1128-decisions-1126.md:633`。

§10 的记录写得更全（`handoff/ct4-ruling-options-1127.md:257-269`），末尾一句对签字人最要紧：它「不代替 CTO 的会议签字」（`:273`）。`:635` 的那一行就是这次会议签字。

### 2.3 签下去等于断言什么

等于断言：「契约推送」是**发布 tag 推送**；11-24（`8f9baa75`）按顺序腿记 VIOLATION——bump 19:01:58 早于 `v1.23.0` tag 推送 19:03:24 共 86 秒，同日成立，与 `3b08706b` 一致；11-23 记 VIOLATION，且不在 CT-4 三个允许时刻内；读数器维持只取 tag，规则原文不动；不采纳 B、C，不追溯改写、不前瞻修订；读数器复跑两条仍判 VIOLATION，这是预期读数，不是待修缺陷。

### 2.4 不等于断言什么

- **不等于说相关文件自 11-27 起逐字未动。** 11-27 有一笔不改锚点的代码修复（`16e3721`：把分支名传给报告、重读日志接受 40–64 位十六进制 SHA）；`conformance/vectors/README.md` 也在 11-28 因 v1.24.0 抬 pin 与该 schema 范围被改过。**没动的是锚点、读数器只取 tag 的逻辑，以及 CT-4 规则段**（英文约 `:83-84`、中文约 `:106-107`）。任何「README 未被改」的说法都不精确；准确说法是「CT-4 规则段未改；文件只改了 pin 陈述与 schema 范围」（`handoff/weekclose-rulings-1129.md` §2 第 4 条）。
- **不等于说 11-23 那次挪动未经授权。** D68 记的是用户确认两次挪 pin 属授权工作。D7 回答顺序与时刻，不回答授权；签字既不推翻 D68，也不改写它。
- **不等于说 replay-then-tag 发布今后能过。** 在本基准下它仍会读到 VIOLATION，这正是这条读法的意义。
- **不等于永久。** 日后改基准（B 或 C）需要另一次明写的裁定，并明确处置 `3b08706b`。

### 2.5 签了之后的后果

每次审计都会把两条发现重新报出来，这是设计如此。「提交 34 秒前已到契约 main，为什么 11-24 还算违规」这个问题现在有书面答案：锚点是 tag 推送。下一次 replay-then-tag 发布时同一场争论还会来，但答案就是这条裁定，而不是重新吵一遍。

---

## 三、D8 —— G5 两步走

### 3.1 要签的那一行

> **裁定行。** 裁定：☐A ☐B ☐C ｜ 签字/日期：____________________

—— 中文 §D8，`handoff/cto-1128-decisions-1126.md:663`（英文页在 `:281`）。签字登记表 D8 一行在 `:741`，空白。

### 3.2 签字追认的原文

> **已收裁定（11-27）。** 用户裁定**选 C**：拆两步 —— 先落告警（非阻塞）作业；阻塞与否 12-05 凭至少两次发布的读数决定；升为阻塞档之前先修清单段落、错误报告与解压上限三条缺陷。裁定只定方向：**本单不接任何线**，作业是另一件活，11-29 不计 G5 完成。若 CI 改动批准被拒，退回 B 并加上 runbook 那一条。**本段只记「决定已作出」，不等于在本单上签字。**

—— `handoff/cto-1128-decisions-1126.md:659`。11-28 的更新在 `:661`：作业已建成（`KeelBase/.github/workflows/g5-artifact-contract.yml`，合并 `5c38b1f1`），CI 跑绿，**G5 仍不计完成**。

### 3.3 签下去等于断言什么

等于断言**方向**已定：先上告警、非阻塞作业；阻塞决定在 12-05 复核时凭至少两次发布的读数作出；升格前先修三条点名缺陷；11-29 不计 G5 完成；若 CI 改动批准被拒，退回 B 并加上 runbook 那一条。

### 3.4 不等于断言什么

- **不等于 G5 已完成**，也不等于告警作业是闸。2026-12-01 实查：KeelBase `main` **没有分支保护**（`gh api repos/rain6fish/KeelBase/branches/main/protection` → 404「Branch not protected」）；该工作流独立于 `ci.yml`，全仓没有 `needs:` 指向它，也不是必需状态检查。一次红只让一个 run 页面变红。作业自己的报告也是这句话：它「不阻止任何事、不拦任何东西」（`handoff/g5-advisory-job-1128.md` §8）。
- **不等于现在就把阻塞问题定了。** 阻塞决定另有裁定行，在 `handoff/g5-1205-decision-1130.md:359`（英文 `:175`），12-05 复核时用。
- **不等于签字本身满足或豁免了「两次发布」条件。** 那是 12-05 决定的前置条件，不是这次签字的前置。条件未满足时签 C，不会把 12-05 的结果变成升格。
- **不等于定时可靠。** 第一条定时运行迟了 4 小时 56 分（`g5-1205-decision-1130.md` §2.2）。复核当天要新读数，应 dispatch，不要等。

### 3.5 签了之后的后果

C 成为有约束力的记录，后来的会话不能把它当建议重开；要改须明写重新裁定。12-05 复核必须明确记下 G5 的结果——「条件满足，作决定」或「条件未满足，推迟」——沉默不算结果（`g5-1205-decision-1130.md` §5 末段）。若条件未满足，忠实路径是该页的方案三，而不是临时升格。

### 3.6 条件在 12-01 的实况 —— 一处实查更正

**缺陷这一条：已满足。** 三条升格前必修缺陷已于 `0aa7660f` 修好，并入 `2ff2e970`，`main` 上定向测试 13/13（`g5-1205-decision-1130.md` §2.4）。

**读数条数这一条：11-30 的来源页说未满足；12-01 实查看上去已满足。** 11-30 的两份材料记的是只有一次发布有读数——只有 `v0.1.21`，五到六条读数，没有 `v0.1.22`（`g5-1205-decision-1130.md` §2.3；`handoff/weekclose-next-1130.md` §一第 3 条）。12-01 的实况是：

- `v0.1.22` 已推送：tag 对象 `4c5e5d18` → 提交 `8e6591fb`，创建于 2026-11-30 21:50（+08）（`git ls-remote --tags`、本地 tag 日期）。
- Maven Central 上三个坐标均 **200**（`keelbase4j-protocol`、`keelbase4j-core`、`keelbase4j-springai`，版本 0.1.22）。
- G5 运行 **`46441836162`**（2026-11-30T14:41Z，`workflow_dispatch`，head `3b60c1948b`）读的是 **0.1.22 —— pin v1.24.0**：三坐标 200，三个全部**一致**，三个 sha256 均与 Central 公布的 `.sha256` 相同。

所以现在两次发布各有至少一条绿读数。**在依赖「条件未满足」之前，请重读 12-05 那一页：它的 §2.3 下已有 12-01 的带日期更新。** 0.1.22 的一条 dispatch 读数是否够签字人使用——D8 的原话是「至少两次发布的读数」，按字面已满足——由签字人判断。本页不把条件记成「已满足」，只如实记读数。

---

## 四、谁可以签

**三条可以由同一个人签：规则所有者 / CTO。** 三条都没有指名第二位签字人；决策单自己的边界写着它「不替任何人下裁定」（`cto-1128-decisions-1126.md:13`），签字登记表八行共用一列「签字人」（`:730-741`）。

全单中真正指名别人签的只有 **D1**，那一行写的是「由判分人签，不由主持人代签」（`:459`）。它不在本件内。本件任何内容都不授权 CTO 代签 D1 或任何他人的页面。

签字换来什么，周收口核对写得很直接（`handoff/weekclose-next-1130.md` §5.8）：不签，后来的会话可以把任一条当建议重开；签了，改动须走明写的重新裁定。三条都适用。

---

## 五、签字前须知：账目缺口

### 5.1 决定索引原先没有 B 线条目；D70–D72 已于 2026-12-01 补录

按 11-29 的 B 线状态，最后一个编号是 `D69`，下一空号是 D70（`handoff/b-line-status-1129.md` §1.5 第 1 条）。**该缺口已补：** D70（4J 跨日偏差）、D71（CT-4 基准）、D72（G5 两步走）已于 2026-12-01 写入 `KeelBase-Private/KeelBase-Vue-Pro/决定索引.md`，号源注已推进到 D73。每条都记了裁定、读数，以及决策单裁定行仍空白这一事实 —— **索引条目不是签名**。签决策单本身仍不会自动写进索引。

### 5.2 D68 与 CT-4 记录对同一批 11-23 提交的表述不同

- `决定索引.md:104`（D68）把 11-23 两次挪 pin（`c060ecf5`→`1222354`、`2ea7f597`→`fe08a20`）记为**用户 11-23 确认的授权工作**，未提推送顺序。
- `handoff/ct4-ruling-options-1127.md:246` 把同一次开发期挪动记为 **VIOLATION**，早于契约首次推送 5 小时 42 分，且不在三个允许时刻内。

两条回答的是不同问题——授权 vs 顺序与时刻——彼此没有对账。后来的读者会同时看到两种说法。签 D5 或 D7 都修不好这一点：D7 签的是顺序与时刻的读法，D68 的授权结论照旧。

### 5.3 D8 的「至少两次发布的读数」—— 11-30 的读数与 12-01 的读数

按 11-30 的材料：**未满足**——一次发布（`0.1.21`），五到六条读数，没有第二次发布（`g5-1205-decision-1130.md` §2.3；`weekclose-next-1130.md` §一第 3 条）。按 12-01 实查：**看上去已满足**——`v0.1.22` 已发布，三个坐标在运行 `46441836162` 里全部读绿（细节与链接见 §三.6）。本件两种读数都记，不做取舍。12-05 那一页的 §2.3 下已有 12-01 的带日期更新，并指向 `handoff/g5-1205-addendum-1201.md`；依赖任一状态前先读更新。

### 5.4 G5 告警档「还不是闸」

2026-12-01 实查：KeelBase `main` 无分支保护（404），无必需检查，全仓没有 `needs:` 指向该作业。作业产读数，不拦任何事。签 D8 不改变这一点，本件任何措辞都不应被读成「G5 已强制」。

---

## 六、出处

- `handoff/cto-1128-decisions-1126.md` —— D5（`:171-203`，中文 `:553-585`）、D7（`:233-255`，中文 `:615-637`）、D8（`:259-283`，中文 `:641-665`）、签字登记（`:348-359`，中文 `:730-741`）、边界（`:13`、`:24`）。
- `handoff/ct4-ruling-options-1127.md` §10 —— `:241-253`（英文）、`:257-269`（中文）、`:273`（不代替 CTO 的会议签字）。
- `handoff/g5-advisory-job-1128.md` —— 作业建立、触发、非阻塞理由（§1、§5、§8）。
- `handoff/g5-1205-decision-1130.md` —— 12-05 阻塞决定页：读数表（§2.1）、定时迟到（§2.2）、两次发布条件（§2.3，含 12-01 更新）、缺陷修复（§2.4）、升格面与分支保护（§4）、裁定行（`:175` / `:359`）。其 12-01 更新与 `handoff/g5-1205-addendum-1201.md` 载有 v0.1.22 的读数。
- `handoff/weekclose-rulings-1129.md` —— 11-29 核对：D5 漂移及其 11-29 订正、D7 关于 README/读数器的附注、D8 关于定时的附注。
- `handoff/weekclose-next-1130.md` §5.8 —— 签与不签的后果。
- `handoff/b-line-status-1129.md` §1.4–§1.5、§4 —— B 线现状、两处记录级缺口、谁签。
- `KeelBase-Private/KeelBase-Vue-Pro/决定索引.md:104`（D68）、`:108-112`（D70–D72，2026-12-01 补录）、`:114`（下一空号 D73）。
- `KeelBase-Private/notes/项目周例会/2026-11-28.md:151-152` —— D5 一行与豁免句（11-29 补录，`fb947460`）。
- `KeelBase-Private/KeelBase4J/roadmap.md:464,466` —— v1.23.0 bump 时刻的分离写法（同一提交）。
- 共享记忆：`ct4-basis-ruling.md`、`ct4-4j-crossday-ruling.md`、`g5-advisory-first-ruling.md`。
- 2026-12-01 实查：KeelBase4J `git ls-remote --tags` / tag 日期；Maven Central 0.1.22 三个 HEAD；G5 工作流的 `gh run list` / `gh run view 46441836162`；`gh api .../branches/main/protection`（404）。
