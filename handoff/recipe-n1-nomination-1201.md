# Recipe N1 fill-in and nomination sheet, 2026-12-01 / recipe N1 补件与具名提名单（2026-12-01）

> **Nature.** An append-only companion to `handoff/recipe-rerun-1130.md`. It does not revise that report, does not run the recipe, does not connect to any machine, and does not name anyone. Every value that comes from an earlier hand-off keeps that hand-off's time point; anything this session could not read is marked **not verified**. No ruling is made here: §2 listed options, and now also **records the owner's 2026-12-01 answer (option A)** — received, not made, here. §3 stays a blank form.
>
> **性质。** 本件是 `handoff/recipe-rerun-1130.md` 的追加件，不改报告原件；不跑 recipe、不连任何机器、不替任何人定名。凡取自既有交接件的读数，一律保留该件自己的时点；本会话读不到的标**未核**。本件不作裁定：§二 原先只列选项，现另**如实记录所有者 2026-12-01 的裁定（选项 A）**——裁定是收到的，不是本件下的；§三 仍是空白表。

---

## English

### 1. What N1 is, and what is missing

**The criterion, verbatim from its source.** `handoff/w13-recipe-1122.md` §R1 (`:153–164`) sets the test as two halves: the delivered copy must carry `<!-- recipe-commit: <40hex> -->` on its first line, and **the deliverer's report must copy that line back — a report without it leaves N1 open** (`:164`). So N1 is not "the copy has a marker". It is "a report proves that a reader read that marker off that copy".

**State on 2026-12-01.**

| Item | Reading | Source |
|---|---|---|
| N1 cell | **not exercised** — stays empty | `recipe-rerun-1130.md` §7.1 |
| Delivered copy | `/home/aemg/keelbase-delivery/recipe.md`, user `aemg` on host alias `kb`; **793 lines**, sha256 `35f076b7c50a60c38fc8700d95b2d6b9dd0e074417d4d7fd6a8c359368031ab5`, line 1 `<!-- recipe-commit: 1f409a260d63d2a5163e74bd1254dafd8b3ab855 -->`, mtime 2026-11-23 13:33:23 +08 | `recipe-delivery-1123.md` §2 — **not verified this session** (no SSH) |
| What the 11-30 run read | single source `D:/Rain6fish/KeelBase-Private/KeelBase-Vue-Pro/YD-28-FMS-复现recipe_2026-10-16.md`, **792 lines**, sha256 `c1d4d1144216aa4b46c2a9e64b591cbddd87e40a6512d5b00cdffa9980a9f00a` | `recipe-rerun-1130.md` §1 |
| Provenance of the commit id in that report | `1f409a26` was taken from `abc-b-track-1127.md` §B3's 11-27 reading, **not derived from the copy's first line** | `recipe-rerun-1130.md` §1, row "Recipe read" |

**The difference in one line.** The copy is the source plus one marker line, so its sha256 cannot be computed from the source's and does not appear in the 11-30 report; the commit id does appear, but its stated provenance is a hand-off, not the file. The report therefore quotes the *value* but never proves it was *read from the copy*. That is exactly the gap `w13` §R1 closes on.

**What filling N1 takes.**

| Question | Answer |
|---|---|
| Who | The reader whose run report is the evidence — a deliverer, per the criterion. A dispatcher-only readback **does not close** it; it re-establishes the copy (necessary, not sufficient). `w13` §R1 itself names the pair "dispatcher + delivery machine" for the readback and "the deliverer's report" for closure. |
| Where | First choice: **in place on `kb`**, so path, mtime and marker are the delivered ones with no transfer step. Alternative: any other machine, with the copy transferred and sha256 quoted on both ends. Whether a transferred copy still counts as "the delivered copy" is **not defined in any source read here** — listed, not decided. |
| Doing what | Open the copy (not the single source) at the start of the run: `head -n 1`, `wc -l`, `sha256sum`; follow it through the run; write those values into the report. Reading it does not need write access and must not modify it. |
| Producing what | The block below, at the head of the run report, plus the run's own readings if R2–R5 is walked in full. |

**Minimum N1 record — the shape a report must carry.**

```
Delivered copy read (N1)
  Read at:      <host alias or machine>, <path>, <YYYY-MM-DD hh:mm:ss +08>
  head -n 1:    <!-- recipe-commit: 1f409a260d63d2a5163e74bd1254dafd8b3ab855 -->
  wc -l:        793
  sha256sum:    35f076b7c50a60c38fc8700d95b2d6b9dd0e074417d4d7fd6a8c359368031ab5
  body diff:    empty vs single source (tail -n +2 copy  vs  source)   [if run off-machine]
  transfer:     none (read in place)  |  scp on <date>, sha256 before/after
```

Expected values are the 11-23 readings above. A different sha256 is read as **"version not proven"** (`abc-b-track-1127.md` §B3 success table, row 5); it is not a new reading of the same copy.

**What N1 does not need.** No new render, no new delivery, no change to the copy: the supply half was satisfied on 2026-11-23. Only the read-and-quote half is missing — **unless** the copy has drifted since then, which this session did not check.

### 2. Rule and fact

**The standing rule, as written today.** `handoff/weekclose-next-1130.md:80` (Chinese `:216`): no recipe re-run until a named deliverer and a named project exist; basis Q7 (2026-11-28) and minutes §十一 #5. `handoff/b-line-status-1129.md:131` (Chinese `:355`) states the same and adds that no cell may be marked "re-run" while it holds. *Line drift:* the brief for this session cited `:76` / `:211`; in the file as read today the rule sits at `:80` / `:216`. Citations of `:76` in circulation are stale.

**The fact.** On 2026-11-30 the recipe was re-run on this machine from a clean clone at `cdae38ea` — gate **34 ok / 0 failed**, negative control **32 ok / 2 failed**, time-to-green **11 m 01 s**, 口径 A **493** (governance 161 + tools 332), 口径 B **908** (gate 415), code-only **295** — and, on the owner's instruction of that date, **N2, N3 and N4 were recorded as re-run**. There was no named real project, and the "deliverer" was an instructed AI session on the author's machine with a warm Maven cache: semi-independent / E3, not R6 and not E4 (`recipe-rerun-1130.md` §3, §7).

**The conflict, stated plainly.** The rule forbids a re-run until two named inputs exist, and forbids marking any cell "re-run" meanwhile. The re-run happened and three cells were marked. Both documents are in the repo; a later reader of `weekclose-next-1130.md` alone would see the cells marked against the rule that forbade it. How to book the 11-30 run — **the options as they stood, and the answer received on 2026-12-01, stated below them**:

| Option | What it says | What it would require | What it leaves open |
|---|---|---|---|
| **A. Owner-instructed exception** | The 11-30 run was a one-off dis-application of Q7, directed by the owner on the day; the rule stands unchanged. | One dated line naming the instruction and the scope (N2–N4 only, single source only), placed where the rule and the cell marking can both be seen — e.g. a note on the 11-30 report and a pointer from the B3 page. | The rule text still says "no cell may be marked"; without the pointer a later reader still hits the contradiction. |
| **B. Rule overtaken by fact** | The rule's premise — that a re-run cannot happen until a person and a project are named — no longer describes what actually happens; the condition should be amended at the next review. | A ruling at the next review that rewrites the condition (for example: permission given a stated purpose and slot; single-source exercises allowed and recorded separately from copy-based runs). | Until amended, the 11-30 marking has no basis in the written rule; the amendment is a ruling, not a bookkeeping choice. |
| **C. Outside the rule's scope** | The rule governs scheduling a deliverer session on the delivered copy; the 11-30 run read the single source, on the author's machine, with no deliverer in that sense — so it neither satisfied nor breached Q7. | A sentence saying so, plus a distinct name for what 11-30 was (an exercise, not a copy-based re-run). | In tension with the owner's instruction to record N2–N4 as "re-run"; those cells would have to be re-labelled. |

Under all three, **N1 stays empty and the document stays `v2-rc`** — the booking question does not touch either.

**Ruling received 2026-12-01: option A.** The owner booked the 2026-11-30 run as a one-off, owner-instructed exception to Q7. What that binds, and what it does not:

| Bound | Reading |
|---|---|
| The rule | Stays exactly as written (`weekclose-next-1130.md:80` / `:216`); nothing is amended. |
| The exception | One dated line naming the instruction and its scope — **N2–N4 only, single source only**. |
| N1 | Stays empty. The exception does not reach it; N1 was never exercised. |
| Document level | `v2-rc` stays. |
| Placement | Applied 2026-12-01 on the owner's word: the booking note sits at the head of `recipe-rerun-1130.md`, and the pointer inside `abc-b-track-1127.md` §B3 — English half in the English section, Chinese half in the Chinese section. Both blocks are kept below as the record of what was written. |

*Applied 2026-12-01 — English half of the booking note, now at the head of `recipe-rerun-1130.md` (its Chinese half is in §二):*

> **Booking (2026-12-01).** This run is booked as a one-off, owner-instructed exception to Q7 (2026-11-28) / minutes §十一 #5 — the rule that no recipe re-run happens until a named deliverer and a named project exist. The exception covers **N2–N4 on the single source only**: it does not reach N1, does not count as a named-project re-run, and does not lift the rule for any later run. The rule stands unchanged.

*Applied 2026-12-01 — English half of the pointer, now inside `abc-b-track-1127.md` §B3, after its facts table (its Chinese half is in §二):*

> **2026-12-01:** the 11-30 single-source run is booked as an owner-instructed exception covering **N2–N4 only** (`recipe-rerun-1130.md`, booking note; `recipe-n1-nomination-1201.md` §2). The standing rule is unchanged, and N1 stays empty.

A note on scope: the ruling answers how to book the run, and only that. It leaves open, unchanged, everything §1 and §3 describe — who reads the delivered copy, which project is named, and when.

### 3. Nomination sheet — blank, for a person to fill

**3.1 What the deliverer needs (conditions, from the sources).**

1. Tier: R2–R5 may be a second deliverer on the same machine, recorded as **semi-independent only** (`w13` §R2). R6 needs a person who has taken no part in this recipe and an independent machine/checkout; if that machine shares the author's Maven cache, the report must say so (`abc-b-track-1127.md` §B3 option C).
2. Access to the copy: read access to `kb` (user `aemg`), or a transfer channel whose sha256 can be quoted at both ends.
3. Toolchain: PG + Redis, JDK 25 (`scripts/jdk25.sh`), Maven, Node; Docker if the embedded stack is unavailable.
4. Two known traps to carry into the run: the embedded PostgreSQL may be blocked by Windows Application Control, and a Docker substitution must be recorded as a deviation (`recipe-rerun-1130.md` §5.2); `scripts/psql-helper.mjs` is absent at `cdae38ea` and must be copied from `main` with its sha256 recorded (§5.3).
5. Signs the run report, not the ruling (`abc-b-track-1127.md` §4, "who signs what").

**3.2 What has to be confirmed before a name is written.**

| # | To confirm | Answer | By / date |
|---|---|---|---|
| 1 | Which tier: R2–R5 (semi-independent) or R6 (E4 path) | | |
| 2 | Which machine; in place on `kb` or a transferred copy | | |
| 3 | Whether the person has taken part in any earlier round (author, review, delivery, 11-30 run) | | |
| 4 | Whether `~/.m2` on that machine already holds `0.1.8-SNAPSHOT` (warm vs cold) | | |
| 5 | Data stack: embedded PG, or Docker with the deviation written | | |
| 6 | Time window | | |
| 7 | Who reads and countersigns the report | | |

**3.3 Deliverer — blank form.**

| Field | Entry |
|---|---|
| Name / role | |
| Tier (R2–R5 / R6) | |
| Machine and location | |
| Prior involvement with this recipe (none / what) | |
| Reads the copy in place / transferred | |
| Maven cache state on that machine | |
| Window (start–end, +08) | |
| Report path (where the N1 block will be written) | |
| Signed / date | |

**3.4 What the project slot needs.** No document read here defines "named project"; the fields below are **proposed, not fixed by any rule** — mark this when the form is used.

| Field | Entry |
|---|---|
| Project name (real, in use) | |
| Business owner | |
| Environment (machine, database/tenant) | |
| Window (start–end) | |
| Who owns the data and credentials | |
| What the delivery is measured against (the FMS voucher slice, or another object) | |
| Acceptance contact | |
| Signed / date | |

### 4. The other path — the "not re-run" draft

`handoff/abc-b-track-1127.md:482–488` holds a paste-ready record saying the recipe is **NOT RE-RUN as of <date>**, with N1–N4 all empty and DR-3/DR-9 never measured. **It does not hold today, as written.** Item by item:

| Draft line | Holds today? | Why |
|---|---|---|
| "No N1–N4 cell carries a re-run reading" | **No** | N2, N3 and N4 carry 2026-11-30 readings (`recipe-rerun-1130.md` §7.1) |
| "DR-3/DR-9 have never been measured" | **Partly no** | DR-3 ① `404` (body `code:404`) and ② `200`, `valid=true`, `checked=13` were measured on 11-30; ③ was unreachable; DR-9's wording was **not** recorded |
| "No cell may be marked 're-run'" | **No** | Three cells are marked, on the owner's 11-30 instruction |
| "The document stays at `v2-rc`" | **Yes** | Unchanged |
| "Next attempt: unscheduled — no deliverer named" | **Yes** | Still true |

The deeper problem is not the individual rows: a flat "NOT RE-RUN" is now **false**, because it was re-run — once, semi-independently, on the single source. Publishing the draft unchanged would be a misstatement in the opposite direction from over-claiming. What can still be published with no deliverer, no machine and no window is a **partial-rerun record**, i.e. the same zero-input path, rewritten:

```
**Recipe v2: re-run once on the single source; NOT re-run on the delivered copy, as of <date>.**
Single source 792 lines, sha256 `c1d4d114…`, commit `1f409a26…`; delivered copy 793 lines,
sha256 `35f076b7…`, marker `1f409a26…`, delivered 2026-11-23 13:33:23 (not re-verified since).
2026-11-30: gate 34 ok / 0 failed, negative control 32/2, 11 m 01 s, 口径 A 493 / code-only 295;
semi-independent (same machine, same account, warm Maven cache) — E3, not E4. N2–N4 exercised;
**N1 empty — no report quotes the delivered copy's marker line**; DR-3 ① 404, ② 200 (checked=13),
③ unreachable; DR-9 wording not recorded; N5 sheet "unverified". Document stays `v2-rc`;
no cell may be read as `v2-final`. Next attempt: <window / owner>, or "unscheduled — no deliverer named".
```

This record closes nothing; it only stops the state from being described wrongly. It is also the only option that costs nobody's time. As of 2026-12-01 the draft itself carries a superseded mark above its code block in `abc-b-track-1127.md` §B3; its text was left untouched.

### 5. Sources, and what was not verified

Sources read this session: `recipe-rerun-1130.md`; `abc-b-track-1127.md` §B3 (English `:182–257`, Chinese `:418–492`), and `:429–430`; `weekclose-next-1130.md:80` / `:216`; `D:/Rain6fish/handoff/recipe-delivery-1123.md`; `D:/Rain6fish/handoff/w1-recipe-backfill-1122.md:23–26`, `:132`; `D:/Rain6fish/handoff/w1-retro-recipe-v2-1123.md:85–89`; `D:/Rain6fish/handoff/w13-recipe-1122.md` §R1 (`:153–164`), §R5 (`:199–216`), §R6 (`:217`); `b-line-status-1129.md:131–135`, `:355–359`. One input is not a file: the owner's answer of 2026-12-01 (option A), which is the only ruling this page records.

**Not verified:** the delivered copy's current hash, line count and first line (no SSH — the 11-23 delivery record is cited, not reproduced); whether the copy has been touched since 2026-11-23 13:33:23; the delivery machine's reachability; whether any DR-9 wording was added to an acceptance sheet after 11-30; whether the 11-30 artifacts under `D:/Rain6fish/.recipe-rerun-1130/` still exist.

**Boundaries.** Read-only. No recipe run, no SSH, no delivery machine, no Docker, no code change, no commit, no push, no contact, no name written for anyone. Sole output: this file.

---

## 中文

### 一、N1 是什么、缺什么

**判据原文。** `handoff/w13-recipe-1122.md` §R1（`:153–164`）把判据分成两半：下发副本首行须有 `<!-- recipe-commit: <40hex> -->`；**交付者的报告须把该行抄回 —— 报告缺这一行即 N1 未闭合**（`:164`）。所以 N1 不是「副本上有 marker」，而是「有一份报告证明某个读者从那份副本上读到了这个 marker」。

**2026-12-01 的现状。**

| 项 | 读数 | 出处 |
|---|---|---|
| N1 格 | **未经过** —— 保持空 | `recipe-rerun-1130.md` §七之一 |
| 下发副本 | `/home/aemg/keelbase-delivery/recipe.md`，主机别名 `kb`、用户 `aemg`；**793 行**、sha256 `35f076b7c50a60c38fc8700d95b2d6b9dd0e074417d4d7fd6a8c359368031ab5`、首行 `<!-- recipe-commit: 1f409a260d63d2a5163e74bd1254dafd8b3ab855 -->`、mtime 2026-11-23 13:33:23 +08 | `recipe-delivery-1123.md` §二 —— 本会话**未核**（未 SSH） |
| 11-30 那轮读的是 | 单源 `D:/Rain6fish/KeelBase-Private/KeelBase-Vue-Pro/YD-28-FMS-复现recipe_2026-10-16.md`，**792 行**、sha256 `c1d4d1144216aa4b46c2a9e64b591cbddd87e40a6512d5b00cdffa9980a9f00a` | `recipe-rerun-1130.md` §一 |
| 该报告里 `1f409a26` 的来源 | 取自 `abc-b-track-1127.md` §B3 的 11-27 读数，**不是从副本首行读到的** | `recipe-rerun-1130.md` §一「读的 recipe」行 |

**一句话的差别。** 副本 = 单源 + 一行 marker；它的 sha256 不能由单源的算出来，也没出现在 11-30 报告里。提交号出现了，但报告自陈出处是交接件、不是那份文件。于是报告抄了**值**，却没证明这个值**是从副本上读到的**——这正是 `w13` §R1 要闭合的那一格。

**补 N1 要做什么。**

| 问题 | 答案 |
|---|---|
| 谁 | 其运行报告即证据的读者 —— 按判据是交付者。只由派活方回读**不闭合**；回读重建的是副本状态（必要，不充分）。`w13` §R1 自己把「派活方 + 交付机」配给回读，把「交付者的报告」配给闭合。 |
| 在哪 | 首选**在 `kb` 就地读**：路径、mtime、marker 都是下发时的原样，不经传输。另一路是任何其它机器，副本传过去，两端都抄 sha256。**传送后的副本是否仍算「下发副本」，本会话读到的任何材料都没有定义** —— 列为待定，不裁。 |
| 做什么 | 开跑前打开的是**副本**（不是单源）：`head -n 1`、`wc -l`、`sha256sum`；按它走完；把三值写进报告。读只需读权限，且不得改动该文件。 |
| 产出什么 | 运行报告抬头的下面这段；若完整走 R2–R5，另加本轮各项读数。 |

**N1 的最小记录 —— 报告必须带的形状。**

```
下发副本回读（N1）
  读取于：  <主机别名或机器>、<路径>、<YYYY-MM-DD hh:mm:ss +08>
  首行：    <!-- recipe-commit: 1f409a260d63d2a5163e74bd1254dafd8b3ab855 -->
  行数：    793
  sha256：  35f076b7c50a60c38fc8700d95b2d6b9dd0e074417d4d7fd6a8c359368031ab5
  正文 diff：对单源为空（tail -n +2 副本  vs  单源）        〔异地运行时必填〕
  传输：    无（就地读） ｜ <日期> scp，前后各记 sha256
```

期望值即上面 11-23 的读数。sha256 不同按**「版本未证」**判（`abc-b-track-1127.md` §B3 成功判读第 5 行）；它不是同一份副本的新读数。

**N1 不需要什么。** 不需要重新渲染、重新下发、改动副本：供料那一半在 2026-11-23 已成立。缺的只有「读到并抄回」那一半 —— **除非**副本此后被动过，这一点本会话未查。

### 二、规则与事实

**现行规则原文。** `handoff/weekclose-next-1130.md:80`（中文 `:216`）：无具名交付者、无具名项目前不排 recipe 复跑；依据 Q7（2026-11-28）与纪要 §十一 第 5 条。`handoff/b-line-status-1129.md:131`（中文 `:355`）复述同一条，并补一句：在规则成立期间，任何格不得标「已复跑」。*行号漂移：* 本会话的 brief 引 `:76` / `:211`；文件今天读到的是 `:80` / `:216`，外面流传的 `:76` 已过时。

**事实。** 2026-11-30 在本机从 `cdae38ea` 的干净克隆复跑了一次 —— 门禁 **34 ok / 0 failed**、负对照 **32 ok / 2 failed**、time-to-green **11 分 01 秒**、口径 A **493**（切面 161 + 工具面 332）、口径 B **908**（门禁 415）、仅代码 **295** —— 并按所有者当日指示，**N2、N3、N4 记为「复跑」**。当时没有具名真实项目；「交付者」是本机一个被指派的 AI 会话，Maven 缓存已热：半独立 / E3，不是 R6，不是 E4（`recipe-rerun-1130.md` §三、§七）。

**冲突，直白说。** 规则禁止在两个具名输入出现前排复跑，并禁止在此期间把任何格标「已复跑」；复跑发生了，三格被标了。两份文件都在仓里；一个只读 `weekclose-next-1130.md` 的后来者，会看到被标「已复跑」的格，正对着禁止它的那条规则。11-30 这一次怎么记账 —— **下列为当时摆出的选项；2026-12-01 收到的答复记在表后**：

| 选项 | 主张 | 落地需要什么 | 留下什么没关 |
|---|---|---|---|
| **A. 按所有者指示的例外** | 11-30 是所有者当日直接指示的一次性不适用，规则原样有效。 | 一行带日期的说明：点名指示、限定范围（仅 N2–N4、仅单源），放在规则与格标能同时看到的地方 —— 例如 11-30 报告加一条注，B3 页加一个指针。 | 规则原文仍写「任何格不得标」；没有那个指针，后来者照样撞上矛盾。 |
| **B. 规则被事实追过** | 规则的前提 —— 不具名人与项目就复跑不了 —— 已不描述实际情况；条件应在下次复盘时改写。 | 下次复盘上的一条裁定，重写条件（例如：有明确目的与时段即可；单源复跑允许，但与基于副本的复跑分开记）。 | 改之前，11-30 的格标在成文规则里没有依据；改写本身是裁定，不是记账选择。 |
| **C. 不在规则的适用范围** | 规则管的是在**下发副本**上排交付者场次；11-30 读的是单源、在作者机器上、没有那个意义上的交付者 —— 既不满足 Q7，也不违反 Q7。 | 一句话说明，并给 11-30 一个不同的名字（一次「演练」，不是基于副本的复跑）。 | 与所有者「把 N2–N4 记为复跑」的指示相抵；那几格得改名。 |

三种之下，**N1 都保持空、文档都保持 `v2-rc`** —— 记账问题碰不到这两样。

**已收到裁定，2026-12-01：选项 A。** 所有者把 11-30 那次记为对 Q7 的一次性、按所有者指示的例外。它绑住什么、不绑住什么：

| 绑住的 | 读数 |
|---|---|
| 规则 | 原样不动（`weekclose-next-1130.md:80` / `:216`），不改写。 |
| 例外 | 一行带日期的说明，点名指示与范围 —— **仅 N2–N4、仅单源**。 |
| N1 | 保持空。例外不触及 N1；N1 从未经过。 |
| 文档层级 | 保持 `v2-rc`。 |
| 落位 | 2026-12-01 按所有者指示已贴：记账注进了 `recipe-rerun-1130.md` 抬头，指针进了 `abc-b-track-1127.md` §B3 —— 英文半段在英文段、中文半段在中文段。两段原文留在下面，作为写入了什么的记录。 |

*已于 2026-12-01 贴入 —— 记账注的中文半段，现在 `recipe-rerun-1130.md` 抬头（其英文半段见 §2）：*

> **记账（2026-12-01）。** 本轮按所有者指示记为 Q7（2026-11-28）/ 纪要 §十一 第 5 条的一次性例外 —— 该规则要求具名交付者与具名项目出现后才排复跑。例外范围**仅 N2–N4、仅单源**：不触及 N1，不算「有具名项目的复跑」，也不为之后任何一轮解除该规则。规则原样有效。

*已于 2026-12-01 贴入 —— 指针的中文半段，现在 `abc-b-track-1127.md` §B3 事实表之后（其英文半段见 §2）：*

> **2026-12-01：** 11-30 的单源复跑按所有者指示记为**仅覆盖 N2–N4** 的例外（`recipe-rerun-1130.md` 记账注；`recipe-n1-nomination-1201.md` §二）。现行规则不变；N1 仍空。

关于适用范围：这条裁定只回答「这次怎么记账」，也只回答这个。§一 与 §三 写的其余各事 —— 谁去读下发副本、哪个项目具名、什么时候 —— 一律照旧，未被触及。

### 三、提名单 —— 空白，由人来填

**3.1 交付者需要具备什么（条件取自材料）。**

1. 级别：R2–R5 可以是第二交付者在同一台机上做，只记**半独立**（`w13` §R2）。R6 要一个没参与过本 recipe 的人 + 独立机器/检出；若那台机共用作者的 Maven 缓存，报告须写明（`abc-b-track-1127.md` §B3 方案 C）。
2. 副本通路：能读 `kb`（用户 `aemg`），或有一条两端都能抄 sha256 的传输通道。
3. 工具：PG + Redis、JDK 25（`scripts/jdk25.sh`）、Maven、Node；嵌入式栈不可用时用 Docker。
4. 带进本轮的两个已知陷阱：嵌入式 PostgreSQL 可能被 Windows Application Control 拦住，改用 Docker 须写成偏离（`recipe-rerun-1130.md` §5.2）；`scripts/psql-helper.mjs` 在 `cdae38ea` 上不存在，须从 `main` 复制并记 sha256（§5.3）。
5. 签的是运行报告，不是裁定（`abc-b-track-1127.md` §4「谁签什么」）。

**3.2 写名字之前要先确认的事。**

| # | 要确认 | 答复 | 由谁 / 哪天 |
|---|---|---|---|
| 1 | 哪一级：R2–R5（半独立）还是 R6（E4 路径） | | |
| 2 | 哪台机器；在 `kb` 就地读，还是副本传过去 | | |
| 3 | 此人是否参与过往轮（作者、评审、下发、11-30 那次） | | |
| 4 | 该机 `~/.m2` 是否已有 `0.1.8-SNAPSHOT`（热还是冷） | | |
| 5 | 数据栈：嵌入式 PG，还是 Docker 并写偏离 | | |
| 6 | 时间窗 | | |
| 7 | 谁读报告、谁副签 | | |

**3.3 交付者 —— 空白表。**

| 字段 | 填写 |
|---|---|
| 姓名 / 职务 | |
| 级别（R2–R5 / R6） | |
| 机器与位置 | |
| 与本 recipe 的既往参与（无 / 具体） | |
| 副本：就地读 / 传输后读 | |
| 该机 Maven 缓存状态 | |
| 时间窗（起–止，+08） | |
| 报告路径（N1 段写到哪里） | |
| 签字 / 日期 | |

**3.4 项目槽位需要什么。** 本会话读到的材料里**没有任何一份定义「具名项目」**；下表是**提议字段，不是任何规则定下的** —— 用表时请照此注明。

| 字段 | 填写 |
|---|---|
| 项目名（真实的、在用的） | |
| 业务负责人 | |
| 环境（机器、库/租户） | |
| 时间窗（起–止） | |
| 数据与凭据归谁 | |
| 以什么为对象判定交付（FMS 凭证那一段，还是别的） | |
| 验收联系人 | |
| 签字 / 日期 | |

### 四、另一条路 —— 「未复跑」草稿

`handoff/abc-b-track-1127.md:482–488` 是一段可直接粘贴的记录，写着 recipe **截至 <日期> 未复跑**，N1–N4 全空，DR-3/DR-9 从未量过。**今天照原样已不成立。** 逐条对：

| 草稿里的那句 | 今天成立吗 | 为什么 |
|---|---|---|
| 「N1–N4 四格均无复跑读数」 | **不成立** | N2、N3、N4 有 2026-11-30 的读数（`recipe-rerun-1130.md` §七之一） |
| 「DR-3/DR-9 从未量过」 | **部分不成立** | DR-3 ① `404`（body `code:404`）、② `200`、`valid=true`、`checked=13` 已于 11-30 量过；③ 不可达；DR-9 的措辞**未记** |
| 「任何格不得标『已复跑』」 | **不成立** | 三格已标，依据所有者 11-30 的指示 |
| 「文档保持 `v2-rc`」 | **成立** | 未变 |
| 「下一次尝试：未排期 —— 无具名交付者」 | **成立** | 仍如此 |

真正的问题不在个别行：一句平铺的「未复跑」现在**是假话** —— 它跑过一次，半独立，读的是单源。原样发布，等于往反方向说错话，和过度宣称一样糟。不需要交付者、不需要机器、不需要时间窗、仍然可以发布的，是一份**部分复跑记录**（同一条零投入路径），改写如下：

```
**recipe v2：截至 <日期>，在单源上复跑过一次；在下发副本上未复跑。**
单源 792 行、sha256 `c1d4d114…`、提交 `1f409a26…`；下发副本 793 行、sha256 `35f076b7…`、
marker `1f409a26…`、2026-11-23 13:33:23 下发（此后未复核）。
2026-11-30：门禁 34 ok / 0 failed，负对照 32/2，11 分 01 秒，口径 A 493 / 仅代码 295；
半独立（同机、同账号、Maven 缓存已热）—— E3，不是 E4。N2–N4 已行经；
**N1 空 —— 没有报告抄回下发副本的 marker 行**；DR-3 ① 404、② 200（checked=13）、③ 不可达；
DR-9 措辞未记；N5 表「未核」。文档保持 `v2-rc`；任何格不得读成 `v2-final`。
下一次尝试：<窗口 / 责任人>，或「未排期 —— 无具名交付者」。
```

这份记录什么也关不掉；它只让状态不再被说错。它也是唯一不占用任何人时间的方案。2026-12-01 起，草稿本身在 `abc-b-track-1127.md` §B3 的代码块上方已加过时标记；草稿正文未动。

### 五、出处，与本会话未核

本会话读的：`recipe-rerun-1130.md`；`abc-b-track-1127.md` §B3（英文 `:182–257`、中文 `:418–492`）与 `:429–430`；`weekclose-next-1130.md:80` / `:216`；`D:/Rain6fish/handoff/recipe-delivery-1123.md`；`D:/Rain6fish/handoff/w1-recipe-backfill-1122.md:23–26`、`:132`；`D:/Rain6fish/handoff/w1-retro-recipe-v2-1123.md:85–89`；`D:/Rain6fish/handoff/w13-recipe-1122.md` §R1（`:153–164`）、§R5（`:199–216`）、§R6（`:217`）；`b-line-status-1129.md:131–135`、`:355–359`。另有一项输入不是文件：所有者 2026-12-01 的答复（选项 A），它是本页唯一记录的裁定。

**未核**：下发副本当前的行数、sha256、首行（未 SSH —— 11-23 的下发记录是引用，不是复现）；副本自 2026-11-23 13:33:23 后是否被动过；交付机是否可达；11-30 之后是否有任何验收单补了 DR-9 措辞；`D:/Rain6fish/.recipe-rerun-1130/` 下的 11-30 产物是否还在。

**边界。** 只读。不跑 recipe、不 SSH、不碰交付机、不碰 Docker、不改代码、不提交、不推送、不 contact、不替任何人写名字。唯一产出是本文件。

---

*Companion to the 2026-11-30 rerun report; it makes no ruling, names no one and runs nothing — it records one ruling given on 2026-12-01 (option A). / 2026-11-30 复跑报告的追加件；本件不作裁定、不具名、不运行 —— 只记录 2026-12-01 已给出的一条裁定（选项 A）。*
