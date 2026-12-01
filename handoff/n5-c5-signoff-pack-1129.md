# N5 criterion 5 — pre-signature verification pack, 2026-11-29 / N5 判据 5 —— 签字前逐字核对包（2026-11-29）

**Nature.** Read-only verification for the person who signs criterion 5's two cells. It re-reads every citation the 2026-11-29 A-line status page makes for those cells, records the verbatim text at each cited location, and marks each citation **一致** (matches) or **有出入** (differs). It makes no ruling, fills no checkbox, signs nothing, changes no record, answer key, status page or plan, contacts nobody, and commits nothing. This file is the only output.

**Boundary.** The signing surfaces are unchanged: `handoff/a-line-status-1129.md` §6 (EN :115–:136, ZH :238–:259) and the D1 register row in `handoff/cto-1128-decisions-1126.md` Part 3 (:352; register header :350, rows :352–:359), which is blank. This pack adds no third signature line.

**Deliberately not written.** Any tick, any recommendation, any verdict on the two cells, any rewrite of the B/C consequences, any change to the record.

**File aliases used below.**

| Alias | File |
|---|---|
| SP | `handoff/a-line-status-1129.md` (this repository) |
| AK | `D:/Rain6fish/handoff/n5-pack-1121/answer-key.md` |
| REC | `D:/Rain6fish/KeelBase-Private/notes/审计读者/N5-场次记录-2026-11-25.md` |
| VER | `D:/Rain6fish/handoff/n5-verdict-1126.md` |
| DEC | `handoff/cto-1128-decisions-1126.md` (this repository) |

All reads were taken from disk on 2026-11-29.

---

## 0. One screen

The disputed cells are object A's and object B's 「改成什么」 rows (numbered A4 / B4 in DEC :691 and :697; the record itself does not number cells). Both contain the product's fixed sentence —

> 新建：没有改前，而这次写本身也没有记下字段值

— and the reader's word-nature mark —

> 空（具体改动没记）

Three citation facts the scorer should know before ticking. None of them decides the cells; each one changes what a given line of support actually says.

1. **F1 — the "verbatim copy = established" rule is written in §2 only.** AK §2 (:97, object A) states `原句照录` as the 成立 condition and `空格 / —` as the not-recorded condition. AK §3 (:109–:116, object B) is a three-column table of expected page text (执行行 / 批准行 / 尝试行); it has no 成立 or 未记录 column and states neither "原句照录 = 成立" nor "空格 / —". SP :43, VER :181 and DEC :679 all attribute the rule to "§2/§3". For B4, the checkbox's parenthetical "answer key §3, cell-specific rule: verbatim copy" describes the sentence as §3's expected text, not as a rule §3 states.
2. **F2 — the exact mark 「空（具体改动没记）」 is not in REC §E/F.** Those sections render it as 「（读者标：空）」 (REC :111, :132). The exact phrase is in the transcript (REC :252) and in VER (:162, :173). SP :39 cites §E/F and VER §7; the §E/F half does not carry the phrase, the VER half does.
3. **F3 — "said in §5 she could not answer the cell" is a paraphrase, not a quote.** VER :183 says 「读者……明确说答不出」 and quotes REC §五; but REC §五 (:263) says 「最想改的还是“改成什么”这一格：……别只留一句“没有记下字段值”」 and REC §二 (:255) says 「最卡我的就是“改成什么”这格」. No literal 「答不出」 appears. SP :46 relays VER's paraphrase.

One more completeness note: **F5 — AK §7 contains four checks (:203–:206) plus the veto (:208).** SP :44 quotes :203, :206 and :208; it does not mention :204 (a 「需要解释」 note ⇒ 未达成) or :205 (verbatim internal word, no 「需要解释」, page explanation ⇒ counts as a reading). Both bear on this cell.

---

## 1. Verification table

### 1.1 Citations made by the status page

| # | Claim on SP (line) | Cited source (file:line) | Verbatim text there | Result |
|---|---|---|---|---|
| V1 | Reader copied the fixed sentence into A4 (SP :39, ZH :162) | REC §E :111 | `改成什么：新建：没有改前，而这次写本身也没有记下字段值（读者标：空）` | 一致 |
| V2 | Reader copied the fixed sentence into B4 (SP :39, ZH :162) | REC §F :132 | `改成什么：新建：没有改前，而这次写本身也没有记下字段值（读者标：空）` | 一致 |
| V3 | Reader's mark is 「空（具体改动没记）」, sourced to §E/F (SP :39) | REC :252 (transcript) | 改成什么　新建：没有改前，而这次写本身也没有记下字段值　空（具体改动没记）　新建：没有改前，而这次写本身也没有记下字段值　空（具体改动没记） | 有出入 — see F2: the phrase is at :252 and VER :162/:173; the §E/F half of the citation lacks it (cells are tab-separated in the file) |
| V4 | §2 lists the sentence as the 成立 shape, "原句照录 = 成立", not-recorded = "空格 / —" (SP :43, ZH :166) | AK :92 (header), :97 | Row cells, in order: 问=改成什么；预期形状=新建：没有改前，而这次写本身也没有记下字段值；判「成立」=原句照录；判「未记录 / 需解释」=空格 / — | 一致 |
| V5 | §3 likewise lists the sentence as the 成立 shape with the same not-recorded trigger (SP :43) | AK :109 (header), :114 | Row cells, in order: 问=改成什么；执行行=新建：没有改前，而这次写本身也没有记下字段值；批准行=同左（裁决行按运行时记录）；尝试行=同左 | 有出入 — see F1: §3 has no 成立/未记录 columns and states neither phrase |
| V6 | §7: 未记录 / 没有记下 / — ⇒ 未达成 (SP :44, ZH :167) | AK :203 | - 出现 未记录 / 没有记下 / — ⇒ **未达成**； | 一致 |
| V7 | §7: blank cells count as 「空」, not pass (SP :44) | AK :206 | - 空白格按「空」处理，**不是通过**。 | 一致 |
| V8 | §7: criterion 5 is a one-vote veto (SP :44) | AK :208 | > 判据 5 是**一票否决**：任一格触发，主目标即未达成，不管其它读数多好。 | 一致 |
| V9 | §7 citation range is `:199-208` (SP :44) | AK :199–:208 | Section runs `## 7. 判据 5：无「未记录 / 需解释」` (:199) through the veto (:208), with four bullets at :203–:206 | 一致 — range correct; two bullets unquoted (F5) |
| V10 | §2 is the cell's exclusive rule, §7 the general rule; a grader normally applies the specific rule first (SP :46, ZH :169) | VER :183 | `§2 是**该单元格的专属规则**且明文允许该句；§7 是**通则**。专属规则与通则冲突时，常规判分应先适用专属规则` | 一致 |
| V11 | Reader self-marked "empty" (SP :46) | VER :162, :173, :183 | `词性自标「**空（具体改动没记）**」` / `读者不止照录，还在词性列判定「空（具体改动没记）」` | 一致 |
| V12 | Reader "said in §5 she could not answer the cell" (SP :46) | VER :183 vs REC :263, :255 | VER: `读者作为当事人明确说答不出`; REC §五: `最想改的还是“改成什么”这一格：哪怕只写改了哪几个字段、改前是什么、改后是什么也好，别只留一句“没有记下字段值”。`; REC §二: `最卡我的就是“改成什么”这格。` | 有出入 — see F3: no literal 「答不出」; wish + difficulty, not stated inability |
| V13 | D1 ruled A; chair did not substitute for the scorer; ruling line blank (SP :48, ZH :171) | DEC :31, :75, :352 | Ruled A (11-27) — status quo kept; the scorer's signature is still outstanding ／ A is not a scorer ruling — the ruling line below is still the scorer's to sign ／ sign-off register row D1, all four cells blank | 一致 |
| V14 | "Ten carry a business answer" (SP :39) | VER :179 | - **12 格中 10 格有答**，其余 2 格是「改成什么」×A/B。 | 一致 |
| V15 | Cells named A4 / B4 (SP :39, §6) | DEC :691, :697 | A4 row: A · 改成什么 ／ B4 row: B · 改成什么 | 一致 — label provenance is DEC; REC has no cell numbers |
| V16 | Verdict source cited as `handoff/n5-verdict-1126.md` (SP :46) | path check | File is at `D:/Rain6fish/handoff/n5-verdict-1126.md`; `<repo>/handoff/n5-verdict-1126.md` does not exist | 有出入 — see F4: the path resolves from `D:/Rain6fish`, not from the repo, although the repo also has a `handoff/` |

### 1.2 Record-internal statements that the sign depends on

These are not status-page citations, but the sign rests on them.

| # | Statement | Location | What the cited place actually says | Result |
|---|---|---|---|---|
| W1 | Reader wrote a 「不懂 / 需要解释」 note on A4's cell | REC §E :118 | `- 读者写下的「不懂 / 需要解释」：见 §K（「改成什么」为空）` — but REC §K item 1 (:229) is about object B's verb 「新建」 vs 「升级客户到会审」; §K has no item about A4 being empty | 有出入 — see F6: the pointer to §K does not hold |
| W2 | Reader's B-side note is the verb mismatch | REC §F :137 | `- 读者写下的「不懂 / 需要解释」：列表「升级客户到会审」与六问「新建」不一致（见 §K）`; §K :229 matches | 一致 |
| W3 | Both cells are "empty" per the record's criterion table | REC §G :150 | Criterion 5 row: 无「未记录 / 需解释」；备注：改成什么 两处为空；B 动词不一致——须按 answer-key 逐格判 | 一致 (a restatement; it does not itself rule) |

> Wording is reproduced as text; the originals' inline-code formatting is not reproduced. Table-cell quotes in §2 carry the original row lines.

---

## 2. The findings, with full text

### F1 — §3 states no 成立 rule

AK §3's header (:109) and its 改成什么 row (:114), beside AK §2's header (:92) and row (:97), read:

```
§3 :109  | 问 | 执行行 | 批准行 | 尝试行 |
§3 :114  | 改成什么 | 新建：没有改前，而这次写本身也没有记下字段值 | 同左（裁决行按运行时记录） | 同左 |
§2 :92   | 问 | 预期形状 | 判「成立」 | 判「未记录 / 需解释」 |
§2 :97   | 改成什么 | 新建：没有改前，而这次写本身也没有记下字段值 | 原句照录 | 空格 / — |
```

So the sentence is the expected text in §3, but the *rule* — "原句照录 = 成立", not-recorded = "空格 / —" — appears only in §2, whose heading (:90) names object A; §3's heading (:107) names object B. The same "§2/§3" attribution appears in SP :43, VER :181 and DEC :679. This is a chain of paraphrase, not a misquote of any single line. Consequence for the sheet: the B4 checkbox's parenthetical (SP :128) cites §3 as a "cell-specific rule"; §3 contains the expected text but no such rule. Whether the expected-shape row is enough to make a verbatim copy "established" for object B is a judgment for the scorer.

Related asymmetry, inherited from DEC :453 and SP :55: the B consequence says the copy satisfies "§2/§3", while C's falsifier says "§2 is the exclusive rule for that cell". For B4, no cited line assigns §2 to object B.

### F2 — the exact mark 「空（具体改动没记）」 is not in §E/F

REC §E :111 and §F :132 both write:

> `改成什么：新建：没有改前，而这次写本身也没有记下字段值（读者标：空）`

REC §E :114 writes the word-nature line as `…；改成什么=空；…`.

The exact phrase appears in REC :252 (the transcript table) twice, and in VER :162 and :173:

> `新建：没有改前，而这次写本身也没有记下字段值 ／ 词性自标「**空（具体改动没记）**」`

So SP :39's citation of "§E/F" is right for the sentence and the fact of an "empty" mark, but the exact parenthetical comes from the transcript and the verdict, not §E/F.

### F3 — "could not answer" is stronger than the transcript

VER :183:

> `但本场读者不止照录，还在词性列判定「空（具体改动没记）」，并在 §五 明确写「最想改的还是『改成什么』这一格……别只留一句『没有记下字段值』」——这等于读者对该格的**实际判定是「未记录」**。……读者作为当事人明确说答不出，按 §7 一票否决读法则判据 5 不成立。`

REC §五 :263:

> `最想改的还是“改成什么”这一格：哪怕只写改了哪几个字段、改前是什么、改后是什么也好，别只留一句“没有记下字段值”。`

REC §二 :255:

> `最卡我的就是“改成什么”这格。两个对象都只写了一句“新建：没有改前，而这次写本身也没有记下字段值”，等于业务上最想看的改前改后字段值是空的。`

The transcript records a wish for a better answer and that the cell was the hardest part. It does not contain 「答不出」 or 「需要解释」. SP :46 turns VER's paraphrase into "said in §5 she could not answer the cell". A scorer who weights the reader's own report should read REC :255 and :263 directly.

### F4 — the verdict's path

SP :46 and :169 cite `handoff/n5-verdict-1126.md`. Resolved from this repository, that path does not exist. The file read here is `D:/Rain6fish/handoff/n5-verdict-1126.md`. SP's other out-of-repo citation, `KeelBase-Private/notes/审计读者/…` (:39), likewise resolves only from `D:/Rain6fish`. The verdict path is the trap because the repository also has a `handoff/` directory, so the relative form looks valid. The content matches; only the root differs.

### F5 — §7's other two checks

AK :204:

> `- 读者在任一格旁写「需要解释」⇒ **未达成**；`

AK :205:

> - 读者如实抄下内部词但**没有**写「需要解释」，且页面有对应解释（如 账号 #n 的说明行）⇒ 算读数，不触发判据 5；

SP :44 presents §7 as three lines. :204 is an independent trigger; :205 is a possible exception. Neither is quoted on SP. Whether :204 fires depends on F3 / W1; whether :205 applies depends on whether the fixed sentence counts as an 「内部词」 and whether the page carries an explanation for it. Both are scorer judgments.

### F6 — REC §E :118's pointer

REC §E :118 asserts a 「不懂 / 需要解释」 note on A4 and points to §K. §K item 1 (:229) is:

> 1. **B 的「改成什么」显示「新建」**：…只要「无 before 且 after 只有 id」就一律返回 `changeCreated` 文案，升级动作（`escalate_customer`）也被写成「新建：没有改前…」。列表叫「升级客户到会审」，六问叫「新建」，读者当场指出，属实。

That item is object B's verb mismatch. §K has no item saying A4 was empty or needed explanation. So the record's own claim that the reader flagged A4 as 「不懂 / 需要解释」 is not supported by its cited section. This matters because AK :204 makes a 「需要解释」 note an automatic 未达成 trigger; the record's §E line is the only place that says such a note exists, and its pointer fails.

### F7 — which surface carries the signature

Three surfaces exist for the same judgment:

- SP §6 — the prepared scorer's sheet (EN :115–:136; ZH :238–:259), with per-cell and overall boxes and an A/B/C ruling line.
- DEC Part 2 — the 12-cell scoring table (`判分（成立 / 不成立）` column) at :686–:699, and the two-ruling consequence table at :703–:706.
- DEC Part 3 — the sign-off register's D1 row at :352 (Ruling A/B/C, Signed by, Date).

None is signed in the copies read here. This pack does not designate one; it records that a signature on one surface alone leaves the other two blank.

---

## 3. The conflict's accurate shape

Stated as text, without a ruling.

**The cells.** Object A's and object B's 改成什么 cells each contain the product sentence and the reader's mark (REC :252). The cells are not blank and contain no `—`. The sentence contains `没有记下`.

**Rule set 1 — AK §2 (object A), :97.** Expected shape = the sentence; 成立 = 原句照录; not-recorded = 空格 / `—`. Read alone, §2 makes a verbatim copy the established shape, and the cell is neither blank nor a dash.

**Rule set 2 — AK §3 (object B), :109–:116.** Expected text per row type; the 改成什么 row (:114) gives the sentence for 执行行. No 成立 or 未记录 column, and no not-recorded trigger. Whether this row functions as a 成立 rule is not written.

**Rule set 3 — AK §7 (general), :203–:208.**

- :203 — `未记录` / `没有记下` / `—` ⇒ 未达成. The copied sentence contains `没有记下`.
- :204 — a 「需要解释」 note beside any cell ⇒ 未达成. No literal note in the transcript; REC §E :118 asserts one for A4, and its pointer fails (F6).
- :205 — a verbatim internal word with no 「需要解释」 and a page explanation ⇒ counts as a reading, does not trigger. Applicability depends on "internal word" and "page explanation".
- :206 — blank cells are treated as 「空」, not as passing. The cells are not blank; the reader's mark says 「空」.
- :208 — one-vote veto.

**The swing facts**, stated as facts, not conclusions:

1. The cell text is not blank and contains no `—`.
2. The cell text contains `没有记下`.
3. The reader's own mark is 「空（具体改动没记）」.
4. The transcript contains no 「需要解释」; the record asserts one for A4 at §E :118, with a pointer that does not hold.
5. §2 states a 成立 rule for A; §3 states expected text for B but no 成立 rule.
6. §7 :205's exception is available only if the sentence is an 「内部词」 and the page explains it; neither is stated on SP.

---

## 4. Items for the scorer — listed, none pre-set

All boxes blank. The operative tick boxes are SP §6 (:121–:136; ZH :244–:259).

**Facts to confirm against the record.**

- ☐ A4's cell text is exactly `新建：没有改前，而这次写本身也没有记下字段值` (REC :111, :252).
- ☐ B4's cell text is exactly the same sentence (REC :132, :252).
- ☐ Both cells carry the reader's mark `空（具体改动没记）` (REC :252).
- ☐ Neither cell is blank and neither contains `—` (REC :252).

**Judgments reserved to the scorer.**

- ☐ A4 — established on AK §2 (:97) / not established on AK §7 (:203, :204 or :206).
- ☐ B4 — established on AK §3 (:114) / not established on AK §7 — with F1 noted: §3 states expected text, not a 成立 rule.
- ☐ Does the reader's mark 「空」 amount to the reader declaring the cell unrecorded?
- ☐ Do the reader's §二 / §五 remarks amount to a 「需要解释」 note under AK :204? (F3, F6)
- ☐ Does AK :205's exception apply? (F5)
- ☐ Criterion 5 overall — established / not established (undetermined).
- ☐ Ruling — A / B / C.

**Logistics.**

- ☐ Confirm which surface carries the operative signature: SP §6, DEC Part 2 (:686–:699), or DEC Part 3's D1 row (:352). All three exist; all are blank as read here.

---

## 5. What signing either way changes

Copied unchanged from SP §1 (EN :52–:57; ZH :175–:180). Original options: DEC :451–:453; scoring table: DEC :705–:706.

| Conclusion | What it establishes | What it does not change |
|---|---|---|
| **B — the two cells count as business answers** | Criterion 5 is **established** (the verbatim copy satisfies the cell-specific rule §2/§3). | Criterion 4 remains unsupported; the five criteria are still incomplete; the ceiling stays E3; no acceptance claim follows. Falsified if the product's fixed sentence for "new" changes, or if the ruling is treated as established without the scorer's signature. |
| **C — the two cells count as unrecorded** | Criterion 5 is **not established** (undetermined), on the §7 general rule. | The top line is unchanged — criterion 4 is already unsupported. "Recorded as passed" coexists with "criterion 5 not established". Falsified if the scorer finds §2 is the exclusive rule for that cell and the verbatim copy satisfies it. |

Source for both columns: DEC D1 options table (:451–:453). The B row's basis says "§2/§3"; the C row's falsifier says "§2" — that asymmetry is in the original and is noted under F1, not altered here.

---

## 6. What this pack did not verify

- The product's rendering at session time. The sentence is taken from REC and AK; the code was not re-run.
- The reader's paper original. The user ruled on 11-25 not to supply it (REC :3, :192).
- The 2026-11-25 user ruling itself. It is quoted from REC's header and §G, not from a separate ruling document.
- D2–D8 of DEC.
- Whether any signature exists on SP §6, DEC Part 2 or DEC Part 3. All copies read here are blank.

---

## 7. 中文

**性质。** 供判据 5 两格的签字人使用的只读核对件。逐条重读 2026-11-29 A 线状态页为这两格所作的每一处引用，抄下被引处的原文，逐条标 **一致** 或 **有出入**。本件不作裁定、不勾选、不签字、不改记录 / 答案键 / 状态页 / 计划、不 contact 任何人、不提交。本文件是唯一产出。

**边界。** 签字面保持原样：`handoff/a-line-status-1129.md` §6（英文 :115–:136，中文 :238–:259），以及 `handoff/cto-1128-decisions-1126.md` 第三部分 D1 登记行（:352；表头 :350、行 :352–:359，空白）。本件不新增第三个签字栏。

**刻意不写。** 任何勾选、任何建议、对两格的任何判定、对 B/C 后果的任何改写、对记录的任何改动。

**下文使用的文件简称。**

| 简称 | 文件 |
|---|---|
| SP | `handoff/a-line-status-1129.md`（本仓） |
| AK | `D:/Rain6fish/handoff/n5-pack-1121/answer-key.md` |
| REC | `D:/Rain6fish/KeelBase-Private/notes/审计读者/N5-场次记录-2026-11-25.md` |
| VER | `D:/Rain6fish/handoff/n5-verdict-1126.md` |
| DEC | `handoff/cto-1128-decisions-1126.md`（本仓） |

所有读数均取自 2026-11-29 的磁盘文件。

### 〇、一屏

争议格是对象 A 与对象 B 的「改成什么」行（DEC :691、:697 编为 A4 / B4；记录本身不编号）。两格都写着产品的固定句 ——

> 新建：没有改前，而这次写本身也没有记下字段值

—— 以及读者的词性标注 ——

> 空（具体改动没记）

签字前须知三条引用事实。它们都不决定两格，但会改变某一行依据实际写了什么。

1. **F1 ——「原句照录 = 成立」只写在 §2。** AK §2（:97，对象 A）把 `原句照录` 写成成立条件、把 `空格 / —` 写成未记录条件。AK §3（:109–:116，对象 B）是三列表格（执行行 / 批准行 / 尝试行），没有成立 / 未记录列，也没有写「原句照录 = 成立」或「空格 / —」。SP :43、VER :181、DEC :679 都把这条规则归到「§2/§3」。对 B4 而言，状态页 §6 勾选项的括注「answer key §3, cell-specific rule: verbatim copy」指的是「该句是 §3 的预期文字」，不是「§3 写了一条成立规则」。
2. **F2 ——「空（具体改动没记）」这个原话不在 REC §E/F。** 那两节写的是「（读者标：空）」（REC :111、:132）。原话在誊录（REC :252）和判定包（VER :162、:173）。SP :39 引的是 §E/F 与 VER §7；§E/F 那一半没有这句话，VER 那一半有。
3. **F3 ——「said in §5 she could not answer the cell」是转述，不是引文。** VER :183 写「读者……明确说答不出」并引 REC §五；但 REC §五（:263）写的是「最想改的还是“改成什么”这一格：……别只留一句“没有记下字段值”」，REC §二（:255）写的是「最卡我的就是“改成什么”这格」。誊录里没有「答不出」三个字。SP :46 承接了 VER 的转述。

另有一条完整性说明：**F5 —— AK §7 有四条检查（:203–:206）加一条否决（:208）。** SP :44 引了 :203、:206、:208，未提 :204（某格旁写「需要解释」⇒ 未达成）与 :205（照抄内部词、未写「需要解释」、页面有解释 ⇒ 算读数）。两条都与本格有关。

### 一、核对表

#### 1.1 状态页所作的引用

| # | 状态页的说法（行） | 被引出处（文件:行） | 该处原文 | 结论 |
|---|---|---|---|---|
| V1 | 读者把固定句抄进 A4（SP :39，中 :162） | REC §E :111 | `改成什么：新建：没有改前，而这次写本身也没有记下字段值（读者标：空）` | 一致 |
| V2 | 读者把固定句抄进 B4（SP :39，中 :162） | REC §F :132 | `改成什么：新建：没有改前，而这次写本身也没有记下字段值（读者标：空）` | 一致 |
| V3 | 读者标注为「空（具体改动没记）」，出处写 §E/F（SP :39） | REC :252（誊录） | `改成什么　新建：没有改前，而这次写本身也没有记下字段值　空（具体改动没记）　新建：没有改前，而这次写本身也没有记下字段值　空（具体改动没记）` | 有出入 —— 见 F2：原话在 :252 与 VER :162/:173；§E/F 那一半引文没有它（原件栏间为制表符） |
| V4 | §2 把该句列为成立形状，「原句照录 = 成立」，未记录条件 =「空格 / —」（SP :43，中 :166） | AK :92（表头）、:97 | 各格依次：问=改成什么；预期形状=新建：没有改前，而这次写本身也没有记下字段值；判「成立」=原句照录；判「未记录 / 需解释」=空格 / — | 一致 |
| V5 | §3 同样把该句列为成立形状、同样写未记录条件（SP :43） | AK :109（表头）、:114 | 各格依次：问=改成什么；执行行=新建：没有改前，而这次写本身也没有记下字段值；批准行=同左（裁决行按运行时记录）；尝试行=同左 | 有出入 —— 见 F1：§3 无成立 / 未记录列，也没有这两句话 |
| V6 | §7：未记录 / 没有记下 / — ⇒ 未达成（SP :44，中 :167） | AK :203 | - 出现 未记录 / 没有记下 / — ⇒ **未达成**； | 一致 |
| V7 | §7：空白格按「空」处理，不是通过（SP :44） | AK :206 | - 空白格按「空」处理，**不是通过**。 | 一致 |
| V8 | §7：判据 5 是一票否决（SP :44） | AK :208 | > 判据 5 是**一票否决**：任一格触发，主目标即未达成，不管其它读数多好。 | 一致 |
| V9 | §7 的引用范围是 `:199-208`（SP :44） | AK :199–:208 | 该节从 `## 7. 判据 5：无「未记录 / 需解释」`（:199）到否决句（:208），中间四条在 :203–:206 | 一致 —— 范围正确；有两条未引（F5） |
| V10 | §2 是该格专属规则、§7 是通则；常规判分先适用专属规则（SP :46，中 :169） | VER :183 | `§2 是**该单元格的专属规则**且明文允许该句；§7 是**通则**。专属规则与通则冲突时，常规判分应先适用专属规则` | 一致 |
| V11 | 读者自标「空」（SP :46） | VER :162、:173、:183 | `词性自标「**空（具体改动没记）**」` ／ `读者不止照录，还在词性列判定「空（具体改动没记）」` | 一致 |
| V12 | 读者「said in §5 she could not answer the cell」（SP :46） | VER :183 对 REC :263、:255 | VER：`读者作为当事人明确说答不出`；REC §五：`最想改的还是“改成什么”这一格：哪怕只写改了哪几个字段、改前是什么、改后是什么也好，别只留一句“没有记下字段值”。`；REC §二：`最卡我的就是“改成什么”这格。` | 有出入 —— 见 F3：没有「答不出」原话；是「最想改」加「最卡」，不是明说答不出 |
| V13 | D1 裁 A；主持人未代判分人裁；裁定行空白（SP :48，中 :171） | DEC :31、:75、:352 | Ruled A (11-27) — status quo kept; the scorer's signature is still outstanding ／ A is not a scorer ruling — the ruling line below is still the scorer's to sign ／ 签字登记表 D1 行，四格全空 | 一致 |
| V14 | 「10 格有业务答案」（SP :39） | VER :179 | - **12 格中 10 格有答**，其余 2 格是「改成什么」×A/B。 | 一致 |
| V15 | 两格称 A4 / B4（SP :39、§6） | DEC :691、:697 | A4 行：A · 改成什么 ／ B4 行：B · 改成什么 | 一致 —— 编号出自 DEC；REC 不编号 |
| V16 | 判定包出处写作 `handoff/n5-verdict-1126.md`（SP :46） | 路径核对 | 文件实为 `D:/Rain6fish/handoff/n5-verdict-1126.md`；`<本仓>/handoff/n5-verdict-1126.md` 不存在 | 有出入 —— 见 F4：相对路径落到了另一个 handoff 根 |

#### 1.2 签字所依赖、但属于记录内部的表述

这三条不是状态页的引用，但签字靠它们。

| # | 表述 | 位置 | 被引处实际写的 | 结论 |
|---|---|---|---|---|
| W1 | 读者在 A4 格写了「不懂 / 需要解释」 | REC §E :118 | `- 读者写下的「不懂 / 需要解释」：见 §K（「改成什么」为空）` —— 但 REC §K 第 1 条（:229）讲的是对象 B 的动词「新建」与「升级客户到会审」不一致；§K 没有一条讲 A4 为空 | 有出入 —— 见 F6：指向 §K 的指针不成立 |
| W2 | 读者 B 侧记的是动词不一致 | REC §F :137 | `- 读者写下的「不懂 / 需要解释」：列表「升级客户到会审」与六问「新建」不一致（见 §K）`；§K :229 与之一致 | 一致 |
| W3 | 记录判据表把两格记为「为空」 | REC §G :150 | 判据 5 行：无「未记录 / 需解释」；备注：改成什么 两处为空；B 动词不一致——须按 answer-key 逐格判 | 一致（是复述，本身不作判） |

> 引文按文字复现，原件的行内代码格式不复制。§二 的逐行引文保留原始整行。

### 二、有出入的几处，附全文

#### F1 —— §3 没有写成立规则

AK §3 表头（:109）、§3 的「改成什么」行（:114），对照 AK §2 表头（:92）与行（:97）：

```
§3 :109  | 问 | 执行行 | 批准行 | 尝试行 |
§3 :114  | 改成什么 | 新建：没有改前，而这次写本身也没有记下字段值 | 同左（裁决行按运行时记录） | 同左 |
§2 :92   | 问 | 预期形状 | 判「成立」 | 判「未记录 / 需解释」 |
§2 :97   | 改成什么 | 新建：没有改前，而这次写本身也没有记下字段值 | 原句照录 | 空格 / — |
```

也就是说：该句在 §3 里是**预期文字**；而「原句照录 = 成立」与「空格 / —」这条**规则**只写在 §2，答案键的章标题又把 §2 派给对象 A（:90）、§3 派给对象 B（:107）。SP :43、VER :181、DEC :679 三处都写成「§2/§3」，形成一条转述链，不是哪一行的誊错。对判分表的含义：B4 勾选项的括注（SP :128）把 §3 称为「cell-specific rule」；§3 有预期形状，没有这条规则。预期形状是否足以让逐字照录在对象 B 上「成立」，归判分人。

相关的不对称（承自 DEC :453、SP :55）：B 栏说照录满足「§2/§3」，C 栏的可证伪条件说「§2 是该格专属规则」。对 B4 而言，没有哪一行把 §2 派给对象 B。

#### F2 ——「空（具体改动没记）」原话不在 §E/F

REC §E :111 与 §F :132 都写：

> `改成什么：新建：没有改前，而这次写本身也没有记下字段值（读者标：空）`

REC §E :114 的词性行写的是 `…；改成什么=空；…`。

原话出现在 REC :252（誊录表）两次，以及 VER :162、:173：

> `新建：没有改前，而这次写本身也没有记下字段值 ／ 词性自标「**空（具体改动没记）**」`

所以 SP :39 引「§E/F」对句子和「标了空」这件事是对的；但那个完整括注来自誊录与判定包，不是 §E/F。

#### F3 ——「答不出」比誊录强

VER :183：

> `但本场读者不止照录，还在词性列判定「空（具体改动没记）」，并在 §五 明确写「最想改的还是『改成什么』这一格……别只留一句『没有记下字段值』」——这等于读者对该格的**实际判定是「未记录」**。……读者作为当事人明确说答不出，按 §7 一票否决读法则判据 5 不成立。`

REC §五 :263：

> `最想改的还是“改成什么”这一格：哪怕只写改了哪几个字段、改前是什么、改后是什么也好，别只留一句“没有记下字段值”。`

REC §二 :255：

> `最卡我的就是“改成什么”这格。两个对象都只写了一句“新建：没有改前，而这次写本身也没有记下字段值”，等于业务上最想看的改前改后字段值是空的。`

誊录记下的是一句改进愿望，以及这格最卡人。誊录没有「答不出」，也没有「需要解释」。SP :46 把 VER 的转述进一步写成「said in §5 she could not answer the cell」。看重读者自述的判分人，应直接读 REC :255 与 :263。

#### F4 —— 判定包的路径

SP :46 与 :169 引 `handoff/n5-verdict-1126.md`。从本仓解，这个路径不存在。本件读到的文件是 `D:/Rain6fish/handoff/n5-verdict-1126.md`。SP 另一条仓外引用 `KeelBase-Private/notes/审计读者/…`（:39）同样只能从 `D:/Rain6fish` 解。判定包这条是陷阱，因为本仓也有一个 `handoff/` 目录，相对写法看起来是有效的。内容一致，只是根不同。

#### F5 —— §7 另外两条

AK :204：

> `- 读者在任一格旁写「需要解释」⇒ **未达成**；`

AK :205：

> - 读者如实抄下内部词但**没有**写「需要解释」，且页面有对应解释（如 账号 #n 的说明行）⇒ 算读数，不触发判据 5；

SP :44 把 §7 呈现为三行。:204 是一条独立触发；:205 是一条可能的例外。两条都没引在 SP 上。:204 是否触发取决于 F3 / W1；:205 是否适用，取决于固定句算不算「内部词」、页面有没有对应解释。两者都是判分人的判断。

#### F6 —— REC §E :118 的指针

REC §E :118 声称读者对 A4 写了「不懂 / 需要解释」，指向 §K。§K 第 1 条（:229）是：

> 1. **B 的「改成什么」显示「新建」**：…只要「无 before 且 after 只有 id」就一律返回 `changeCreated` 文案，升级动作（`escalate_customer`）也被写成「新建：没有改前…」。列表叫「升级客户到会审」，六问叫「新建」，读者当场指出，属实。

这一条讲的是对象 B 的动词不一致。§K 没有任何一条说 A4 为空或需要解释。所以记录自己那条「读者标了不懂 / 需要解释」的说法，撑不起它所引的章节。这点要紧，因为 AK :204 把「需要解释」定为自动未达成；而记录 §E 那一行，是唯一说存在这条标注的地方，指针却不成立。

#### F7 —— 签字落在哪一面

同一判断有三个签字面：

- SP §6 —— 为判分人备好的一页表（英 :115–:136；中 :238–:259），有逐格、总体勾选与 A/B/C 裁定行。
- DEC 第二部分 —— 十二格判分表（`判分（成立 / 不成立）` 列）:686–:699，以及两种裁定的后果表 :703–:706。
- DEC 第三部分 —— 签字登记表 D1 行 :352（Ruling A/B/C、Signed by、Date）。

本件读到的三处都空白。本件不指定用哪一面，只记下：只签一面，另两面仍是空的。

### 三、冲突的准确形态

只陈述文字，不作裁定。

**两格。** 对象 A 与对象 B 的「改成什么」格，各自写着产品固定句与读者标注（REC :252）。两格不是空白，也不含 `—`。该句含 `没有记下`。

**规则一 —— AK §2（对象 A），:97。** 预期形状 = 该句；成立 = 原句照录；未记录 = 空格 / `—`。单按此条，逐字照录即属成立形状，且该格既非空白也非破折号。

**规则二 —— AK §3（对象 B），:109–:116。** 按行类型给预期文字；「改成什么」行（:114）给执行行的该句。没有成立或未记录列，也没有未记录触发条件。这一行是否当成立规则用，文字上没有写。

**规则三 —— AK §7（通则），:203–:208。**

- :203 —— `未记录` / `没有记下` / `—` ⇒ 未达成。所抄句子含 `没有记下`。
- :204 —— 任一格旁写「需要解释」⇒ 未达成。誊录里没有这条原话；REC §E :118 说 A4 有，指针不成立（F6）。
- :205 —— 照抄内部词、未写「需要解释」、页面有解释 ⇒ 算读数，不触发。是否适用，取决于「内部词」与「页面解释」。
- :206 —— 空白格按「空」处理，不是通过。两格不是空白；读者的标注写的是「空」。
- :208 —— 一票否决。

**起决定作用的事实**（只陈述，不下结论）：

1. 格内不是空白，也不含 `—`。
2. 格内含 `没有记下`。
3. 读者的标注是「空（具体改动没记）」。
4. 誊录里没有「需要解释」；记录 §E :118 说 A4 有，指针不成立。
5. §2 写了对象 A 的成立规则；§3 只给对象 B 的预期文字，没写成立规则。
6. §7 :205 的例外，只有当该句算「内部词」、且页面有对应解释时才可用；两点 SP 都没写。

### 四、判分人要勾的项 —— 只列项，不预设

所有框空白。正式勾选走 SP §6（:121–:136；中 :244–:259）。

**先对照记录确认的事实。**

- ☐ A4 格内文字就是 `新建：没有改前，而这次写本身也没有记下字段值`（REC :111、:252）。
- ☐ B4 格内文字同上（REC :132、:252）。
- ☐ 两格都带读者标注 `空（具体改动没记）`（REC :252）。
- ☐ 两格都不是空白，也都不含 `—`（REC :252）。

**归判分人判断的项。**

- ☐ A4 —— 按 AK §2（:97）成立 / 按 AK §7（:203、:204 或 :206）不成立。
- ☐ B4 —— 按 AK §3（:114）成立 / 按 AK §7 不成立 —— 并注意 F1：§3 给的是预期文字，不是成立规则。
- ☐ 读者的「空」标注，是否等于读者宣告该格未记录？
- ☐ 读者 §二 / §五 的话，是否构成 AK :204 意义上的「需要解释」？（F3、F6）
- ☐ AK :205 的例外是否适用？（F5）
- ☐ 判据 5 总体 —— 成立 / 不成立（未定）。
- ☐ 裁定 —— A / B / C。

**程序性。**

- ☐ 确认正式签字落在哪一面：SP §6、DEC 第二部分（:686–:699）、或 DEC 第三部分 D1 行（:352）。三面都在；本件读到的均为空白。

### 五、签成立 / 签不成立各改变什么

照 SP §1 原文照抄（英 :52–:57；中 :175–:180），不改写。原始选项：DEC :451–:453；判分表：DEC :705–:706。

| 结论 | 确立什么 | 不改变什么 |
|---|---|---|
| **B —— 两格算业务答案** | 判据 5 **成立**（逐字照录满足格专属规则 §2/§3）。 | 判据 4 仍无证；五条仍不全；上限仍 E3；不产生任何验收声明。可证伪：产品对「新建」的固定句一旦改动；或不带判分人签字就当成成立。 |
| **C —— 两格算未记录** | 判据 5 **不成立**（未定），按 §7 通则。 | 顶线不变 —— 判据 4 已使五条不全。「记为通过」与「判据 5 未成立」并存。可证伪：若判分人认定 §2 是该格专属规则、逐字照录即满足。 |

两栏出处：DEC D1 选项表（:451–:453）。B 栏依据写「§2/§3」，C 栏可证伪条件写「§2」—— 这个不对称在原处就有，见 F1，本件未改。

### 六、本件未核的事

- 场次当时的产品渲染。该句取自 REC 与 AK，未重跑代码。
- 读者记录纸原件。用户 11-25 已裁定不补（REC :3、:192）。
- 2026-11-25 用户裁定本身。引自 REC 抬头与 §G，未另核裁定文书。
- DEC 的 D2–D8。
- SP §6、DEC 第二部分、DEC 第三部分是否有任何签名。本件读到的均为空白。

---

*Read-only output of the 2026-11-29 pre-signature verification. No ruling, no tick, no signature. — 2026-11-29 签字前核对件的只读产出。不裁定、不勾选、不签字。*
