# Sign-off blocks — D5 / D7 / D8 (this page signs nothing) / 落笔稿 —— D5 / D7 / D8（本页不签任何字）

**Nature.** The sign-off pack (`handoff/signoff-pack-1201.md`) says what is being signed. This page says what the line looks like *after* it is signed: which box is checked, what goes in the Signed / date cell, and what goes in each cell of the sign-off register. It also re-checks every `file:line` citation the pack makes. This page does not sign, does not edit the decision sheet or any decision file, and does not record a decision. A `<signer>` placeholder filled in on a draft is not a signature.

**Prepared.** 2026-12-01 (+08). The citation check was run against the working tree on that date.

**Sources for the line format** (quoted, not paraphrased): ruling line `handoff/cto-1128-decisions-1126.md:201` (D5), `:253` (D7), `:281` (D8), Chinese `:583`, `:635`, `:663`; register header `:350` / `:732`; the sheet's own rule that a ruling exists only where a person signs (`:13`, `:24`).

---

## 0. How to use a block

- **Two replacements only:** `<signer>` and `<YYYY-MM-DD>`. Nothing else in the block changes.
- **Check exactly one box.** The sheet's convention elsewhere marks a choice with `☑`; the decision sheet currently contains no `☑` anywhere, which is how an unsigned sheet is recognised (`handoff/weekclose-recon-1129.md:26`).
- **Do not touch the "Ruling received (11-27)" block.** The signature ratifies it; it does not amend it.
- **Sign both halves, or record which half carries the signature.** The sheet has an English ruling line and a Chinese ruling line per decision, and two register tables. A signature on one half leaves the other visually blank, which a later reader may read as unsigned. The minimum binding act is one ruling line plus the register row on the same half.
- **`<signer>` is the signature name.** The decision index records this user's rulings as `用户（…）` (e.g. `KeelBase-Private/KeelBase-Vue-Pro/决定索引.md:104`). If the sheet follows that convention, paste `用户（规则所有者 / CTO）`; if the signer signs by name, paste that name. The cell takes one name — the sheet has one "Signed by" column for all eight rows (`:350`), and no decision here names a second signer (`signoff-pack-1201.md` §4).
- **`<YYYY-MM-DD>` is the day of signing**, in the form the sheet already uses (`2026-11-27`).

---

## 1. D5 — 4J cross-day deviation

### 1.1 Where it is written

| Item | English page | Chinese page |
|---|---|---|
| Ruling line to complete | `handoff/cto-1128-decisions-1126.md:201` | `:583` |
| Register row | `:356` | `:738` |

Register columns, English `:350`: `ID | Ruling (A / B / C) | Signed by | Date`. Chinese `:732`: `编号 | 裁定（A / B / C） | 签字人 | 日期`.

### 1.2 What to write — block to paste over the English ruling line

```
**Ruling line.** Ruling: ☑ A ☐ B ☐ C | Signed / date: <signer>, <YYYY-MM-DD>
Carve-out attached to A: The same-day clause binds the consumer bump that follows a contract push. Where the bump crosses the day boundary and the direction is correct (contract push → bump → consumer push), the day and the order are recorded as separate facts, and the case is logged as a deviation, not a violation.
```

The second line is required, not optional: the D5 page says choosing A "needs an explicit carve-out … written on the ruling line" (`:193`, Chinese `:575`). The sentence is quoted verbatim from the "Ruling received (11-27)" block at `:197`; it is not new wording, and it is already in the minutes (`KeelBase-Private/notes/项目周例会/2026-11-28.md:152`, commit `fb947460`). Appending it directly under the ruling line keeps it coupled to the signature; if the signer wants one physical line, put the same sentence inline after the date cell. The Chinese page's block is in the 中文 section, §一.2.

### 1.3 Register row — English table, line `:356`

```
| D5 | A | <signer> | <YYYY-MM-DD> |
```

### 1.4 What signing this line does and does not do

It classifies the cross-day bump as a **deviation**, not a violation, with the distinction from the 11-24 VIOLATION in the same record. It does **not** make the bump compliant with the same-day clause, does not license future cross-day bumps (wrong direction or wrong order stays outside the carve-out), does not rewrite 11-24, and does not reconcile D68 (authorisation is D68's question; `决定索引.md:104`).

### 1.5 Citations in the pack's D5 section

| Reference | What the pack says it is | Verdict |
|---|---|---|
| `cto:201` | English ruling line | Holds — `**Ruling line.** Ruling: ☐ A ☐ B ☐ C \| Signed / date: ____` |
| `cto:583` | Chinese ruling line | Holds — `**裁定行。** 裁定：☐A ☐B ☐C ｜ 签字/日期：____` |
| `cto:356` | D5 register row, blank | Holds — `\| D5 \| \| \| \|` |
| `cto:197` | English "Ruling received (11-27)" block | Holds — begins "The user ruled **A**" |
| `min:152` | carve-out sentence in the minutes | Holds — "D5 豁免句（2026-11-27 裁定，2026-11-29 补录）：…" |
| `road:464,466` | roadmap v1.23.0 time separation | Content holds at both lines (`13:33:06` demo commit vs `19:01:58` shipped bump). **Path imprecise:** the pack writes the bare `KeelBase4J/roadmap.md`, which does not exist in this checkout; the file is `KeelBase-Private/KeelBase4J/roadmap.md` |
| `cto:197`, `cto:239` | 11-24 stays a VIOLATION on the order leg (86 s) | Holds — `:239` is D7's update block and states the 86 s tag gap |
| `cto:189` | option A's falsifiable consequence | Holds — the "falsified if a later audit treats the same shape as a violation" row |

---

## 2. D7 — CT-4 basis

### 2.1 Where it is written

| Item | English page | Chinese page |
|---|---|---|
| Ruling line to complete | `handoff/cto-1128-decisions-1126.md:253` | `:635` |
| Register row | `:358` | `:740` |

### 2.2 What to write — block to paste over the English ruling line

```
**Ruling line.** Ruling: ☑ A ☐ B ☐ C | Signed / date: <signer>, <YYYY-MM-DD>
```

No additional wording is required. The substantive record is `handoff/ct4-ruling-options-1127.md` §10 (`:241-253` English, `:257-269` Chinese), which the "Ruling received" block at `:251` already points to. A signer who wants the substance on the line may append `— CT-4 basis: the contract push is the release tag push (record: ct4-ruling-options-1127.md §10)`; the sheet does not require it.

**Caution on the letter.** On this line, A means *the literal tag push*. It does not mean the same thing as A on D5. The sheet says so itself (`:241`: "These are basis options; they are not the same as D5's A/B/C"). The Chinese page's block is in the 中文 section, §二.2.

### 2.3 Register row — English table, line `:358`

```
| D7 | A | <signer> | <YYYY-MM-DD> |
```

### 2.4 What signing this line does and does not do

It fixes "the contract push" as the **release tag push**; 11-24 stays a VIOLATION on the order leg (86 s), 11-23 stays a VIOLATION outside the three allowed moments; the reader stays tag-only; B and C are not adopted. It does not assert that repository files are byte-identical since 11-27, does not say the 11-23 move was unauthorised, and is not permanent (a later change needs its own ruling and an explicit disposition of `3b08706b`).

### 2.5 Citations in the pack's D7 section

| Reference | What the pack says it is | Verdict |
|---|---|---|
| `cto:253` | English ruling line | Holds |
| `cto:635` | Chinese ruling line | Holds |
| `cto:358` | D7 register row, blank | Holds — `\| D7 \| \| \| \|` |
| `cto:251` | English "Ruling received (11-27)" block | Holds — "The user ruled **A**" |
| `ct4:241-253` | §10 English record | Holds — heading `### 10. Ruling received (2026-11-27)` through the paste-ready line |
| `ct4:273` | "does not replace the CTO's meeting signature" | Holds — closing italic line |
| `readme:83-84` | CT-4 rule paragraph, English | Holds — "**Pins move only at three moments** (CT-4) … same day." |
| `readme:106-107` | CT-4 rule paragraph, Chinese | Holds — "**pin 只在三个时刻移动**（CT-4）…同日完成。" |

---

## 3. D8 — G5, the two-step direction

### 3.1 Where it is written

| Item | English page | Chinese page |
|---|---|---|
| Ruling line to complete | `handoff/cto-1128-decisions-1126.md:281` | `:663` |
| Register row | `:359` | `:741` |

### 3.2 What to write — block to paste over the English ruling line

```
**Ruling line.** Ruling: ☐ A ☐ B ☑ C | Signed / date: <signer>, <YYYY-MM-DD>
```

The order of boxes on this line is A, B, C, same as the others; only C is checked. Optional gloss, if the signer wants the direction on the line: `— two steps: advisory now, blocking decision at the 12-05 review on at least two releases of readings; fix the three defects before any promotion.` The Chinese page's block is in the 中文 section, §三.2.

**Do not confuse this line with the 12-05 line.** The blocking decision has its own ruling line with options numbered 1 / 2 / 3 at `handoff/g5-1205-decision-1130.md:175` (Chinese `:359`). Those boxes are not these boxes and are not checked here.

### 3.3 Register row — English table, line `:359`

```
| D8 | C | <signer> | <YYYY-MM-DD> |
```

### 3.4 Does D8 need a signature at all?

Yes, if C is to bind. The nearest reading that it is optional is `handoff/b-line-status-1129.md:249`: "同一人可签 D5、D7（以及若要的话 D8 的签字行）" — D8's line is needed "若要 G5 的方向成为有约束力的记录而非「已决定」" (`:375`). That is the same test the sheet applies to all three: only a person's signature makes a ruling binding (`cto:13`, `:24`), and D8's own "If not ruled" line says G5 then "stays unwired and unrecorded on the sheet that is being signed" (`:283`). So the choice is not "sign or not"; it is "bind C now, or leave it as a decision a later session may reopen".

### 3.5 What signing this line does and does not do

It fixes the **direction**: advisory job first; the blocking decision at 12-05 on at least two releases of readings; the three defects fixed before any promotion; B as the fallback if CI approval is refused. It does not assert that G5 is complete, that the advisory job is a gate (KeelBase `main` has no branch protection; the job gates nothing), or that the two-release condition is met or waived. That condition is a precondition on the 12-05 decision, not on this signature.

### 3.6 Citations in the pack's D8 section

| Reference | What the pack says it is | Verdict |
|---|---|---|
| `cto:281` | English ruling line | Holds |
| `cto:663` | Chinese ruling line | Holds |
| `cto:359` | D8 register row, blank | Holds — `\| D8 \| \| \| \|` |
| `cto:277` | English "Ruling received (11-27)" block | Holds — "The user ruled **C**" |
| `cto:279` | "Update (11-28)" block | Holds — job built, merged `5c38b1f1`, green, G5 still not complete |
| `g5:175` | 12-05 English ruling line (options 1/2/3) | Holds — `Ruling: ☐ Option 1 … ☐ Option 3` |
| `g5:359` | 12-05 Chinese ruling line | Holds — `裁定：☐ 方案一 … ☐ 方案三` |

---

## 4. Shared citations in the pack (sections 0, 4, 5, 6)

Short forms used in this page: `cto` = `handoff/cto-1128-decisions-1126.md`; `ct4` = `handoff/ct4-ruling-options-1127.md`; `g5` = `handoff/g5-1205-decision-1130.md`; `idx` = `KeelBase-Private/KeelBase-Vue-Pro/决定索引.md`; `min` = `KeelBase-Private/notes/项目周例会/2026-11-28.md`; `road` = `KeelBase-Private/KeelBase4J/roadmap.md`; `readme` = `KeelBase4J/conformance/vectors/README.md`.

| Reference | What the pack says it is | Verdict |
|---|---|---|
| `cto:13` | the sheet's boundary ("does not rule for any person") | Holds |
| `cto:24` | "Do not read a suggested default as a ruling" | Holds |
| `cto:77` | D1's line, "signed by the scorer, not the chair" | Holds |
| `cto:459` | Chinese D1 line, "由判分人签，不由主持人代签" | Holds |
| `cto:348-359` | English sign-off register (header + eight rows) | Holds — `:350` header, `:352-359` eight rows |
| `cto:730-741` | Chinese sign-off register | Holds — `:732` header, `:734-741` eight rows |
| `cto:738`, `:740`, `:741` | the D5 / D7 / D8 Chinese register rows | Hold, all blank |
| `cto:171-203` / `cto:553-585` | D5 page, English / Chinese | Holds exactly |
| `cto:233-255` / `cto:615-637` | D7 page, English / Chinese | Holds exactly |
| `cto:259-283` / `cto:641-665` | D8 page, English / Chinese | Holds exactly |
| `cto:579` / `:633` / `:659` / `:661` | Chinese "Ruling received" and "Update (11-28)" blocks | Hold |
| `ct4:257-269` | §10 Chinese record | Holds |
| `ct4:246` | 11-23 recorded as VIOLATION, 5 h 42 min early | Holds |
| `idx:104` | D68, the 11-23 pin moves as authorised work | Holds |
| `idx:108-112` | D70–D72, registered 2026-12-01 | Holds — D70 `:108`, D71 `:110`, D72 `:112` |
| `idx:114` | number-source note pointing at D73 | Holds |
| `min:151-152` | D5 row and the carve-out sentence | Holds — `:151` carries `D5`-A, `:152` the sentence |
| `road:464,466` | roadmap v1.23.0 time separation | Holds (see the path note in §1.5) |

**Result: 48 distinct citation targets across the pack (counting the pack's bare `:NNN` shorthands against their file); none has drifted.** Every line number still lands on the sentence the pack attributes to it. The only defect found is a path form, not a line: the pack writes `KeelBase4J/roadmap.md` twice (§1.2 and §6's English list) where the file is under `KeelBase-Private/`. It does not affect the ruling text; correct the path if the pack is ever reissued.

Section-level references (no line number) were spot-checked and exist: `g5` §2.1–§2.5, §4, §5, §6; `handoff/weekclose-rulings-1129.md` §2 item 4; `handoff/weekclose-next-1130.md` §5.8 (`:132`); `handoff/b-line-status-1129.md` §1.5 (`#### 1.5`, `:290`), §4 (`:139` / `:363`); `handoff/g5-advisory-job-1128.md` §8 (`:104` / `:227`).

### 4.1 Two cross-checks a signer may notice

- **The v0.1.22 time is not in conflict.** The pack says the tag was "created 2026-11-30 21:50 (+08)"; `handoff/g5-1205-addendum-1201.md` says 21:21:27 +08. Both are right: 21:21:27 is the *commit* time (`8e6591f`), 21:50:41 is the *annotated tag object's* creation time (`4c5e5d18`). The pack's number is labelled "local tag date" and matches the tag object.
- **D8's condition is not decided by this page.** The pack records the 11-30 reading (unmet) and the 12-01 reading (appears met) without choosing. Signing D8 does not choose either; the 12-05 review does.

---

## 5. Summary

| Ruling | Line to sign | Can be signed now? | Material change needed before signing | Citation drift |
|---|---|---|---|---|
| **D5** | `cto:201` / `:583`; register `:356` / `:738` | Yes — check A and **write the carve-out sentence on the line** | None to the sheet. The signer supplies the carve-out; it already exists in the minutes (`min:152`). Pre-printing it would be an edit to the decision sheet, which this page does not make | None; one bare-path reference to the roadmap |
| **D7** | `cto:253` / `:635`; register `:358` / `:740` | Yes — check A, no extra wording | None | None |
| **D8** | `cto:281` / `:663`; register `:359` / `:741` | Yes — check C | None. Signature binds a direction already executed; it decides neither completeness nor the blocking question | None |

**All three can be signed by the same person — the rule owner / CTO.** None names a second signer. D1 is the only line in the sheet that does (`cto:77`, `:459`), and it is outside this page.

**Not signed here:** this page contains no signature and no checked box in the decision sheet. The decision sheet at `:201` / `:253` / `:281` and `:583` / `:635` / `:663`, and the registers at `:356` / `:358` / `:359` and `:738` / `:740` / `:741`, are all still blank.

---

## 6. Limits

- Read-only: this page did not change the decision sheet, any decision file, code or workflow; it did not commit, push or contact anyone. The only file written is this one.
- The citation check covered the sign-off pack's references only, not the whole repository.
- Whether the two-release condition for D8 is met is the signer's call at 12-05; this page records no answer.

---

# 中文

**性质。** 签字包（`handoff/signoff-pack-1201.md`）说明「要签什么」；本页说明「签完之后那一行长什么样」——勾哪个选项、签字/日期格里写什么、签字登记表每一格填什么。本页另把签字包里的每一处 `文件:行号` 引用复核一遍。本页不签字、不改决策单或任何决策文件、不记录任何裁定。在草稿上填了 `<签字人>` 占位符，不等于签字。

**成稿。** 2026-12-01（+08）。引用复核按当日工作树进行。

**行格式的出处**（照录，不是转述）：裁定行 `handoff/cto-1128-decisions-1126.md:201`（D5）、`:253`（D7）、`:281`（D8），中文 `:583`、`:635`、`:663`；登记表表头 `:350` / `:732`；「只有有人签字，裁定才生效」这一条见 `:13`、`:24`。

---

## 〇、怎么用一块落笔稿

- **只替换两处：** `<签字人>` 与 `<YYYY-MM-DD>`。其余一个字不改。
- **只勾一个选项。** 本单的惯例是用 `☑` 表示选中；决策单目前全篇没有任何 `☑`，这正是「未签」的识别特征（`handoff/weekclose-recon-1129.md:26`）。
- **不要动「已收裁定（11-27）」那一段。** 签字是追认它，不是改它。
- **两半都签，或写明签的是哪一半。** 本单每条裁定有英文裁定行与中文裁定行，登记表也有两张。只签一半，另一半会显得空白，后来的读者可能当它未签。最低限度的生效动作 = 同一半上的裁定行 + 登记行。
- **`<签字人>` 写署名。** 决定索引把本用户的裁定记为「用户（…）」（例：`KeelBase-Private/KeelBase-Vue-Pro/决定索引.md:104`）。若沿用该口径，粘 `用户（规则所有者 / CTO）`；若签字人署本名，就写本名。一格只写一个名字——全单八行共用一列「签字人」（`:350`），本页三条都没有第二位签字人（见签字包 §四）。
- **`<YYYY-MM-DD>` 写签字当天**，用本单已有的写法（如 `2026-11-27`）。

---

## 一、D5 —— 4J 跨日偏差

### 一.1 写在哪

| 项 | 英文页 | 中文页 |
|---|---|---|
| 要填的裁定行 | `handoff/cto-1128-decisions-1126.md:201` | `:583` |
| 登记行 | `:356` | `:738` |

登记表列名（英文 `:350`）：`ID | Ruling (A / B / C) | Signed by | Date`；中文 `:732`：`编号 | 裁定（A / B / C） | 签字人 | 日期`。

### 一.2 中文页的落笔稿——整段覆盖 `:583` 那一行

```
**裁定行。** 裁定：☑A ☐B ☐C ｜ 签字/日期：<签字人>，<YYYY-MM-DD>
A 的豁免（写在同一裁定行上）：同日条款约束的是契约推送之后的那次消费方 bump。当 bump 跨过日界而方向正确（契约推 → bump → 消费方推）时，日期与顺序分别如实记录，该案按偏差登记，不按违规。
```

第二行是**必需**的，不是可选项：D5 页写明选 A「需要一条明写的豁免，写在裁定行上」（`:575`，英文 `:193`）。这句照录自 `:579` 的「已收裁定」段，不是新造措辞；11-29 已写进纪要（`KeelBase-Private/notes/项目周例会/2026-11-28.md:152`，提交 `fb947460`）。把它紧接在裁定行下面，豁免就随签字一起在场；若签字人希望只占一行，把同一句接在日期格之后即可。英文页的落笔稿见英文部分 §1.2。

### 一.3 登记行——中文表 `:738`

```
| D5 | A | <签字人> | <YYYY-MM-DD> |
```

### 一.4 签这一行等于什么、不等于什么

等于把跨日 bump 定为**偏差**而非违规，并在同一记录里写明与 11-24 VIOLATION 的区别。**不等于**说这次 bump 符合了同日条款；不等于给今后跨日 bump 开常设许可（方向或顺序不对仍在豁免之外）；不等于改写 11-24；也不等于与 D68 对账（授权是 D68 的问题，见 `决定索引.md:104`）。

### 一.5 签字包 D5 部分的引用复核

| 引用 | 签字包称它是什么 | 结论 |
|---|---|---|
| `cto:201` | 英文裁定行 | 成立——`**Ruling line.** Ruling: ☐ A ☐ B ☐ C \| Signed / date: ____` |
| `cto:583` | 中文裁定行 | 成立——`**裁定行。** 裁定：☐A ☐B ☐C ｜ 签字/日期：____` |
| `cto:356` | D5 登记行，空白 | 成立——`\| D5 \| \| \| \|` |
| `cto:197` | 英文「已收裁定（11-27）」段 | 成立——开头即 "The user ruled **A**" |
| `min:152` | 纪要中的豁免句 | 成立——「D5 豁免句（2026-11-27 裁定，2026-11-29 补录）：…」 |
| `road:464,466` | roadmap 的 v1.23.0 时刻分离 | 内容成立（演示提交 `13:33:06` 与发布 bump `19:01:58` 均在这两行）。**路径不精确：** 签字包写的是裸路径 `KeelBase4J/roadmap.md`，本检出中不存在；文件在 `KeelBase-Private/KeelBase4J/roadmap.md` |
| `cto:197`、`cto:239` | 11-24 仍按顺序腿记 VIOLATION（86 秒） | 成立——`:239` 是 D7 的更新块，写明 tag 晚 86 秒 |
| `cto:189` | 方案 A 的可证伪后果 | 成立——「日后审计把同一形态按违规处理而不解释，即证伪」那一行 |

---

## 二、D7 —— CT-4 基准

### 二.1 写在哪

| 项 | 英文页 | 中文页 |
|---|---|---|
| 要填的裁定行 | `handoff/cto-1128-decisions-1126.md:253` | `:635` |
| 登记行 | `:358` | `:740` |

### 二.2 中文页的落笔稿——整段覆盖 `:635` 那一行

```
**裁定行。** 裁定：☑A ☐B ☐C ｜ 签字/日期：<签字人>，<YYYY-MM-DD>
```

不需要额外措辞。实质记录在 `handoff/ct4-ruling-options-1127.md` §10（中文 `:257-269`），「已收裁定」段（`:633`）已指向它。要在行上带实质的，可在日期后接 `—— CT-4 基准：契约推送指发布 tag 推送（记录：ct4-ruling-options-1127.md §10）`；本单不要求。

**字母要看清。** 这一行的 A 指「字面 tag 推送」，与 D5 的 A 不是一回事。决策单自己写了这一点（`:241`：「本组是**基准**选项，与 D5 的 A/B/C（偏差 / 违规 / 不登记）不是同一组」）。英文页的落笔稿见英文部分 §2.2。

### 二.3 登记行——中文表 `:740`

```
| D7 | A | <签字人> | <YYYY-MM-DD> |
```

### 二.4 签这一行等于什么、不等于什么

等于把「契约推送」定为**发布 tag 推送**；11-24 仍按顺序腿记 VIOLATION（86 秒），11-23 仍记 VIOLATION 且不在三个允许时刻内；读数器维持只取 tag；不采纳 B、C。不等于说相关文件自 11-27 起逐字未动；不等于说 11-23 那次挪动未经授权；也不是永久——日后改基准需另一次明写的裁定，并明确处置 `3b08706b`。

### 二.5 签字包 D7 部分的引用复核

| 引用 | 签字包称它是什么 | 结论 |
|---|---|---|
| `cto:253` | 英文裁定行 | 成立 |
| `cto:635` | 中文裁定行 | 成立 |
| `cto:358` | D7 登记行，空白 | 成立——`\| D7 \| \| \| \|` |
| `cto:251` | 英文「已收裁定（11-27）」段 | 成立——"The user ruled **A**" |
| `ct4:241-253` | §10 英文记录 | 成立——从 `### 10. Ruling received (2026-11-27)` 到可粘贴行 |
| `ct4:273` | 「不代替 CTO 的会议签字」 | 成立——结尾斜体句 |
| `readme:83-84` | CT-4 规则段，英文 | 成立——「**Pins move only at three moments** (CT-4) … same day.」 |
| `readme:106-107` | CT-4 规则段，中文 | 成立——「**pin 只在三个时刻移动**（CT-4）…同日完成。」 |

---

## 三、D8 —— G5 两步走

### 三.1 写在哪

| 项 | 英文页 | 中文页 |
|---|---|---|
| 要填的裁定行 | `handoff/cto-1128-decisions-1126.md:281` | `:663` |
| 登记行 | `:359` | `:741` |

### 三.2 中文页的落笔稿——整段覆盖 `:663` 那一行

```
**裁定行。** 裁定：☐A ☐B ☑C ｜ 签字/日期：<签字人>，<YYYY-MM-DD>
```

选项顺序与其它各行一致，只勾 C。要带一句实质的可接：`—— 拆两步：先告警，阻塞与否 12-05 凭至少两次发布的读数决定；升格前先修三条缺陷。` 英文页的落笔稿见英文部分 §3.2。

**别和 12-05 那行混了。** 阻塞决定另有裁定行，选项编号为方案一/二/三，在 `handoff/g5-1205-decision-1130.md:359`（英文 `:175`）。那些框不是这些框，不要在这里勾。

### 三.3 登记行——中文表 `:741`

```
| D8 | C | <签字人> | <YYYY-MM-DD> |
```

### 三.4 D8 到底需不需要签？

要，如果 C 要成为有约束力的记录。最接近「可以不签」的读法在 `handoff/b-line-status-1129.md:249`：「同一人可签 D5、D7（以及若要的话 D8 的签字行）」；其 §四（`:375`）写明这一签用于「G5 的方向成为有约束力的记录而非『已决定』」。这与本单对三条的统一规矩相同：只有有人签字，裁定才生效（`cto:13`、`:24`）；D8 自己的「若不裁」也写着 G5 会「在正被签的这张单子上仍未接线、也未登记」（`:283`）。所以真正的问题不是「签不签」，而是「现在把 C 绑住，还是留成一条后来会话可以重开的决定」。

### 三.5 签这一行等于什么、不等于什么

等于把**方向**定死：先落告警作业；阻塞决定在 12-05 凭至少两次发布的读数作出；升格前先修三条缺陷；CI 改动批准被拒则退回 B。不等于说 G5 已完成，不等于说告警作业是闸（KeelBase `main` 无分支保护，作业不拦任何东西），也不等于说两次发布的条件已满足或已豁免——那是 12-05 决定的前置条件，不是这次签字的前置。

### 三.6 签字包 D8 部分的引用复核

| 引用 | 签字包称它是什么 | 结论 |
|---|---|---|
| `cto:281` | 英文裁定行 | 成立 |
| `cto:663` | 中文裁定行 | 成立 |
| `cto:359` | D8 登记行，空白 | 成立——`\| D8 \| \| \| \|` |
| `cto:277` | 英文「已收裁定（11-27）」段 | 成立——"The user ruled **C**" |
| `cto:279` | 「更新（11-28）」段 | 成立——作业已建、合并 `5c38b1f1`、跑绿、G5 仍不计完成 |
| `g5:175` | 12-05 英文裁定行（方案 1/2/3） | 成立——`Ruling: ☐ Option 1 … ☐ Option 3` |
| `g5:359` | 12-05 中文裁定行 | 成立——`裁定：☐ 方案一 … ☐ 方案三` |

---

## 四、签字包共用部分的引用复核（第〇、四、五、六节）

本页简称：`cto` = `handoff/cto-1128-decisions-1126.md`；`ct4` = `handoff/ct4-ruling-options-1127.md`；`g5` = `handoff/g5-1205-decision-1130.md`；`idx` = `KeelBase-Private/KeelBase-Vue-Pro/决定索引.md`；`min` = `KeelBase-Private/notes/项目周例会/2026-11-28.md`；`road` = `KeelBase-Private/KeelBase4J/roadmap.md`；`readme` = `KeelBase4J/conformance/vectors/README.md`。

| 引用 | 签字包称它是什么 | 结论 |
|---|---|---|
| `cto:13` | 决策单边界（「不替任何人下裁定」） | 成立 |
| `cto:24` | 「不要把建议默认值读成裁定」 | 成立 |
| `cto:77` | D1 那一行，「由判分人签，不由主持人代签」 | 成立 |
| `cto:459` | 中文 D1 那一行 | 成立 |
| `cto:348-359` | 英文签字登记表（表头 + 八行） | 成立——`:350` 表头，`:352-359` 八行 |
| `cto:730-741` | 中文签字登记表 | 成立——`:732` 表头，`:734-741` 八行 |
| `cto:738`、`:740`、`:741` | D5 / D7 / D8 的中文登记行 | 成立，均空白 |
| `cto:171-203` / `cto:553-585` | D5 页，英文 / 中文 | 逐行成立 |
| `cto:233-255` / `cto:615-637` | D7 页，英文 / 中文 | 逐行成立 |
| `cto:259-283` / `cto:641-665` | D8 页，英文 / 中文 | 逐行成立 |
| `cto:579` / `:633` / `:659` / `:661` | 中文「已收裁定」与「更新（11-28）」段 | 成立 |
| `ct4:257-269` | §10 中文记录 | 成立 |
| `ct4:246` | 11-23 记 VIOLATION，早 5 小时 42 分 | 成立 |
| `idx:104` | D68，11-23 两次挪 pin 属授权工作 | 成立 |
| `idx:108-112` | D70–D72，2026-12-01 补录 | 成立——D70 `:108`、D71 `:110`、D72 `:112` |
| `idx:114` | 号源注，指向 D73 | 成立 |
| `min:151-152` | D5 一行与豁免句 | 成立——`:151` 载 `D5`-A，`:152` 载豁免句 |
| `road:464,466` | roadmap 的 v1.23.0 时刻分离 | 成立（路径问题见一.5） |

**结论：签字包内 48 个不同的引用目标（把包内的 `:NNN` 简写归回同一文件后计），没有一处漂移。** 每个行号仍落在签字包所指的那句话上。唯一发现的问题不是行号而是路径写法：签字包两处（§1.2 与英文出处列表）写成 `KeelBase4J/roadmap.md`，而文件在 `KeelBase-Private/` 下。它不影响裁定文本；如日后重发签字包，把路径改正即可。

不带行号的小节引用已抽查且存在：`g5` §2.1–§2.5、§4、§5、§6；`handoff/weekclose-rulings-1129.md` §2 第 4 条；`handoff/weekclose-next-1130.md` §5.8（`:132`）；`handoff/b-line-status-1129.md` §1.5（`#### 1.5`，`:290`）、§4（`:139` / `:363`）；`handoff/g5-advisory-job-1128.md` §8（`:104` / `:227`）。

### 四.1 签字人可能注意到的两处交叉

- **v0.1.22 的时间并不矛盾。** 签字包写「创建于 2026-11-30 21:50（+08）」，`handoff/g5-1205-addendum-1201.md` 写 21:21:27 +08。两个都对：21:21:27 是**提交**时间（`8e6591f`），21:50:41 是**附注 tag 对象**的创建时间（`4c5e5d18`）。签字包的数标了「本地 tag 日期」，与 tag 对象相符。
- **D8 的条件不由本页决定。** 签字包同时记了 11-30 的读数（未满足）与 12-01 的读数（看上去已满足），不做取舍。签 D8 也不替它取舍；那是 12-05 复核的事。

---

## 五、汇总

| 裁定 | 签哪一行 | 现在能否直接落笔 | 落笔前是否需改材料 | 引用是否漂移 |
|---|---|---|---|---|
| **D5** | `cto:201` / `:583`；登记 `:356` / `:738` | 能——勾 A，并**把豁免句写在裁定行上** | 无需改单。豁免句由签字人落笔，文字已存在于纪要（`min:152`）。若要在单上预印，那是对决策单的编辑，本页不做 | 无；一处 roadmap 裸路径 |
| **D7** | `cto:253` / `:635`；登记 `:358` / `:740` | 能——勾 A，无需额外措辞 | 无需 | 无 |
| **D8** | `cto:281` / `:663`；登记 `:359` / `:741` | 能——勾 C | 无需。签字绑住的是已执行的方向；既不决定完成，也不决定阻塞问题 | 无 |

**三条可由同一个人签：规则所有者 / CTO。** 三条都没有第二位签字人。全单唯一指名别人签的是 D1（`cto:77`、`:459`），不在本页范围内。

**本页未签：** 本页不含任何签名，也没有在决策单上勾任何框。决策单 `:201` / `:253` / `:281` 与 `:583` / `:635` / `:663`，以及登记表 `:356` / `:358` / `:359` 与 `:738` / `:740` / `:741`，全部仍是空白。

---

## 六、边界

- 只读：本页未改决策单、任何决策文件、代码或工作流；未提交、未推送、未联系任何人。唯一写入的文件是本页。
- 引用复核只覆盖签字包中的引用，未做全仓扫描。
- D8 的两次发布条件是否满足，由签字人在 12-05 判断；本页不记答案。
