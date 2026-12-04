# N1 readback runbook, 2026-12-01 / N1 补件执行手册（2026-12-01）

> **Nature.** A step-by-step runbook for the one half of N1 that is still missing: a **named** deliverer opens the **delivered copy**, reads its `recipe-commit` marker off that file, and writes the values into their own report. It is a companion to `handoff/recipe-n1-nomination-1201.md`, not a replacement: who is named, at which tier, on which machine, in which window and who countersigns come from that sheet's §3.2 and §3.3 and are not decided here. This page runs nothing, connects to nothing, names no one and makes no ruling. Every command in it is read-only with respect to the copy.
>
> **性质。** 本件是 N1 尚缺那一半的分步手册：由**具名**交付者打开**下发副本**，从那份文件上读出 `recipe-commit` marker，再把各值写进他自己的报告。它是 `handoff/recipe-n1-nomination-1201.md` 的配套件，不是替代件：谁具名、哪一级、哪台机、哪个时段、谁副签，均取自该件 §3.2 与 §3.3，本件不另作决定。本件不运行任何东西、不连任何机器、不替人写名字、不作裁定。文中每条命令对副本都只读。

---

## English

### 1. What this runbook covers

**The criterion, in one sentence.** `handoff/w13-recipe-1122.md` §R1 (`:153–164`) requires two things: the delivered copy carries `<!-- recipe-commit: <40hex> -->` on its first line, and **the deliverer's report quotes that line back** — a report without it leaves N1 open (`:164`). N1 is therefore not "the copy has a marker"; it is "a report proves a reader read that marker off that copy".

**Covered here.** From "you have been named as the deliverer" to "the report block is filled": locate the copy, read it read-only, record the fields, and book the result correctly. Two shapes are handled:

1. **Readback at the head of a copy-based run** — the shape the criterion is written for.
2. **Readback only** — no run follows in that session; the copy is re-established and recorded, and the booking rules in §5 say what that does and does not close.

**Not covered here.** Appointing the deliverer, the project and the window (nomination sheet §3.2–§3.4; the standing rule Q7 in §5.6); transferring the copy to another machine (performed by whoever owns the delivery channel, outside this command list); running the recipe's R2–R5 steps (the recipe and `abc-b-track-1127.md` §B3); N2–N4 procedures.

### 2. Before you start

#### 2.1 Eligibility — who may sign as the reader

| Tier | What it takes | What the report must say | Source |
|---|---|---|---|
| **R2–R5** | May be a second deliverer, and may work on the same machine. Recorded as **semi-independent only** — never as M8/E4. | "semi-independent" and why (same machine / same account / shared cache, whichever applies) | `w13` §R2 (`:172`); `abc-b-track-1127.md` §B3 option C |
| **R6** | A person who took no part in this recipe (not author, reviewer, deliverer, and not the 11-30 run) and an independent machine/checkout. | State it is R6; if the machine shares the author's Maven cache, **say so** | `abc-b-track-1127.md` §B3 option C; `w13` §R6 (`:217`) |

Two constraints sit above the tier:

- **The reader must be the named person, and the report must be that person's own.** A dispatcher's readback re-establishes the copy — necessary, not sufficient — and does not close N1 (nomination §1, "Who").
- **The deliverer signs the run report, not the ruling** (`abc-b-track-1127.md` §4, "who signs what").

#### 2.2 Access and machine

| Item | Requirement | Status |
|---|---|---|
| Delivery machine | host alias `kb`, user `aemg`, key-based SSH. The 11-23 delivery proved this path; it has not been exercised since. | `recipe-delivery-1123.md` §2; `abc-b-track-1127.md` §B3 (not re-verified) |
| Read permission | read on `~/keelbase-delivery/recipe.md` and execute on its directory. **No write, no sudo, no re-delivery.** | — |
| Alternative | any other machine, with the copy transferred and sha256 quoted at both ends. Whether a transferred copy still counts as "the delivered copy" is **not defined in any source** (nomination §1, "Where") — record it, do not decide it. | nomination §1 |
| First choice | **in place on `kb`**: path, mtime and marker are the delivered ones with no transfer step. | nomination §1 |

The delivery machine's ability to run the recipe (PG + Redis, JDK, Node) is **not verified** (`abc-b-track-1127.md` §B3, "Environment and credentials"). A readback does not need any of it; a copy-based run does.

#### 2.3 Cache state

- **For the readback alone:** nothing. No Maven, no database, no JDK. The copy is one file read with coreutils.
- **If a run follows from the copy:** `~/.m2` must hold `keelbase4j-core` and `keelbase4j-springai` at `0.1.8-SNAPSHOT`; record warm vs cold, and whether the cache is shared with the author's (a shared warm cache makes the run semi-independent). Optional read-only check:

```bash
ssh -o BatchMode=yes <KB_ALIAS> 'find "$HOME/.m2/repository" -type d -name "0.1.8-SNAPSHOT" | head -5'
```

- **Toolchain for the run** (not for the read): JDK 25 via `scripts/jdk25.sh`, Maven, Node; PG + Redis, or Docker with the deviation written. Two known traps carry in: the embedded PostgreSQL may be blocked by Windows Application Control, and `scripts/psql-helper.mjs` is absent at `cdae38ea` and must be copied from `main` with its sha256 recorded (`recipe-rerun-1130.md` §5.2, §5.3).

#### 2.4 Checklist — the nomination sheet must already carry these

Do not start until every row has an entry in `recipe-n1-nomination-1201.md` §3.2. This runbook does not fill them.

| Prerequisite | What the entry says | Sheet row |
|---|---|---|
| Tier | R2–R5 (semi-independent) or R6 (E4 path) | §3.2 #1 |
| Machine | in place on `kb`, or transferred copy | §3.2 #2 |
| Prior involvement | none, or what (author / review / delivery / 11-30 run) | §3.2 #3 |
| Maven cache | warm or cold; shared with the author's or not | §3.2 #4 |
| Data stack | embedded PG, or Docker with the deviation — **only if a run follows** | §3.2 #5 |
| Window | start–end, +08 | §3.2 #6 |
| Report path and countersignature | where the block is written; who reads and countersigns | §3.2 #7 |
| Access | key-based SSH to `kb`, or a two-ended sha256 channel | §3.1 item 2 |

### 3. Steps

#### 3.1 Placeholders

| Placeholder | Meaning | Value on record |
|---|---|---|
| `<KB_ALIAS>` | SSH host alias of the delivery machine | `kb` |
| `<COPY_PATH>` | delivered copy on that machine | `$HOME/keelbase-delivery/recipe.md` = `/home/aemg/keelbase-delivery/recipe.md` |
| `<LOCAL_COPY>` | copy on the reader's machine, only if transferred | set by the transfer |
| `<SOURCE>` | the single source, only if at hand | `D:/Rain6fish/KeelBase-Private/KeelBase-Vue-Pro/YD-28-FMS-复现recipe_2026-10-16.md` |

#### 3.2 Read the copy in place (default path)

Run in order; stop at the first unexpected value (§3.4). Nothing below writes to the copy.

```bash
# S0 — reachability (read-only)
ssh -o BatchMode=yes <KB_ALIAS> 'true'
# expect: exit 0, no prompt

# S1 — locate the copy; it must be a regular file inside the delivery directory (read-only)
ssh -o BatchMode=yes <KB_ALIAS> 'ls -l -- "$HOME/keelbase-delivery/recipe.md"; readlink -f -- "$HOME/keelbase-delivery/recipe.md"'
# expect: a regular file at /home/aemg/keelbase-delivery/recipe.md; readlink resolves inside that directory

# S2 — machine, account and clock; take the read time from here (read-only)
ssh -o BatchMode=yes <KB_ALIAS> 'hostname; whoami; date "+%Y-%m-%d %H:%M:%S %z"'
# expect: the delivery machine's hostname; aemg; a time near now, +08

# S3 — the marker line, verbatim (read-only)
ssh -o BatchMode=yes <KB_ALIAS> 'head -n 1 -- "$HOME/keelbase-delivery/recipe.md"'
# expect: <!-- recipe-commit: 1f409a260d63d2a5163e74bd1254dafd8b3ab855 -->

# S4 — marker shape: 1 = exactly one matching line, 0 = shape does not match (read-only)
ssh -o BatchMode=yes <KB_ALIAS> 'head -n 1 -- "$HOME/keelbase-delivery/recipe.md" | grep -c -E "^<!-- recipe-commit: [0-9a-f]{40} -->$"'
# expect: 1

# S5 — line count (read-only)
ssh -o BatchMode=yes <KB_ALIAS> 'wc -l < "$HOME/keelbase-delivery/recipe.md"'
# expect: 793

# S6 — sha256 of the whole file (read-only)
ssh -o BatchMode=yes <KB_ALIAS> 'sha256sum -- "$HOME/keelbase-delivery/recipe.md"'
# expect: 35f076b7c50a60c38fc8700d95b2d6b9dd0e074417d4d7fd6a8c359368031ab5

# S7 — mtime and size (read-only)
ssh -o BatchMode=yes <KB_ALIAS> 'stat -c "%y %s" -- "$HOME/keelbase-delivery/recipe.md"'
# expect: 2026-11-23 13:33:23.000000000 +0800 93276

# S8 — optional strong check: hash of the body after the marker line is dropped (read-only)
ssh -o BatchMode=yes <KB_ALIAS> 'tail -n +2 -- "$HOME/keelbase-delivery/recipe.md" | sha256sum'
# expect: c1d4d1144216aa4b46c2a9e64b591cbddd87e40a6512d5b00cdffa9980a9f00a
```

**Why S8's expected value.** The copy is the single source plus one marker line, and the 11-23 render check found the body diff against the source empty (`recipe-delivery-1123.md` §1). So `tail -n +2` of the copy must hash to the source's own sha256. It is a derived expectation, useful when the source is not on that machine; S6 already proves the copy as a whole.

#### 3.3 If the copy is on another machine (transferred)

The transfer itself is a write and is **outside this command list**; it is performed by whoever owns the delivery channel, per the nomination sheet's row 2. The reader runs only the read-only checks, before and after:

```bash
# T1 — the same hash on both ends (read-only)
sha256sum -- <LOCAL_COPY>
ssh -o BatchMode=yes <KB_ALIAS> 'sha256sum -- "$HOME/keelbase-delivery/recipe.md"'
# expect: both 35f076b7c50a60c38fc8700d95b2d6b9dd0e074417d4d7fd6a8c359368031ab5

# T2 — body equals the single source, if the source is at hand (read-only)
diff <(tail -n +2 -- <LOCAL_COPY>) "<SOURCE>"
# expect: no output, exit 0
```

Then run S2–S8 against `<LOCAL_COPY>` instead of `<COPY_PATH>`, and record in the block that the copy was transferred, with both-end sha256. The block's `Transfer` field is not optional in this path.

#### 3.4 Stop conditions

| Observation | Action |
|---|---|
| S0 fails (no key, timeout, host unknown) | No reading. Do not ask for write access or a re-delivery; record "no access" and return to the nomination sheet's row 2 |
| 792 lines, no marker, sha256 `c1d4d114…` | **You are reading the single source, not the copy.** Correct the path; nothing here closes N1 |
| 710 lines, sha256 `b997a8cd…` | **You are reading the backup** (`recipe.md.bak-20261123`); wrong file |
| `readlink -f` resolves outside `/home/aemg/keelbase-delivery/` | Stop; record the resolved path; a moved or linked copy is a change to the delivered state |
| Marker absent, or S4 returns 0 | Stop. The copy does not carry a valid marker; N1 cannot close on it |
| Lines ≠ 793, or sha256 ≠ `35f076b7…` | Stop. **Version not proven** (§5.3); record the observed values, do not correct anything |
| mtime ≠ 2026-11-23 13:33:23 +08, sha256 matches | Content is the same; record the mtime difference and have it explained before the reading is used |
| S6 matches, S8 does not | Stop; record both hashes; the marker line or the body was altered |

### 4. What to record

#### 4.1 Expected values

| Field | Expected | Source |
|---|---|---|
| Path | `/home/aemg/keelbase-delivery/recipe.md` (alias `kb`, user `aemg`) | `recipe-delivery-1123.md` §2 |
| First line | `<!-- recipe-commit: 1f409a260d63d2a5163e74bd1254dafd8b3ab855 -->` | same |
| Lines | 793 | same |
| sha256 | `35f076b7c50a60c38fc8700d95b2d6b9dd0e074417d4d7fd6a8c359368031ab5` | same |
| mtime | 2026-11-23 13:33:23 +08 | same |
| Size | 93,276 B | `abc-b-track-1127.md` §B3 (render size; equal bytes ⇒ equal size) |
| Body hash (S8) | `c1d4d1144216aa4b46c2a9e64b591cbddd87e40a6512d5b00cdffa9980a9f00a` | derived (see §3.2) |
| Old copy (never read as the copy) | `recipe.md.bak-20261123`, 710 lines, `b997a8cd…`, no marker | `recipe-delivery-1123.md` §2 |

#### 4.2 Report block — English

Paste the command output; do not retype the marker or the hash. The time comes from S2's `date` on the machine read.

```
N1 — delivered-copy readback
  Copy path:        <host alias> : <path>
  Machine:          <hostname>, <location>
  Reader:           <name / role>
  Read at:          <YYYY-MM-DD hh:mm:ss +08>        (clock on <hostname>)
  head -n 1:        <!-- recipe-commit: <40hex> -->   [verbatim, copied from output]
  wc -l:            <n>                               [expected 793]
  sha256sum:        <64hex>                           [expected 35f076b7…]
  mtime / size:     <YYYY-MM-DD hh:mm:ss +08> / <bytes>
  Body check:       tail -n +2 | sha256sum = <64hex>  [expected c1d4d114…; or "not run"]
  Transfer:         none (read in place) | <date>, sha256 before <…> / after <…>
  Run followed:     R2–R5 from this copy, <date> | none (readback only)
  Tier:             R2–R5 (semi-independent) | R6 (independent)
  N1 booking:       closed — re-run <date> | read but not covered — <reason> | version not proven
```

### 5. How the result is booked

#### 5.1 N1 as "re-run" — all five must hold

1. The reader is the person named in the nomination sheet §3.3, at the tier recorded there.
2. The copy was opened at the start of that reader's run, and **the run's readings come from that copy** — not from the single source in the same session.
3. The marker line appears verbatim in the report, with 793 lines and sha256 `35f076b7…`.
4. Path, read time (+08), reader and machine are recorded.
5. The report states the tier; for R6 with a shared Maven cache, it says so.

The cell may then read: `N1 — re-run <date> (<tier>): marker quoted from <path> on <machine>; 793 lines; sha256 <…>`.

#### 5.2 "Read but not covered"

The block is filled correctly, but any one of these holds:

- the reader is not the named deliverer (a dispatcher's readback, or an unnamed reader);
- no run followed from the copy in that session (marker-only read);
- a run followed but read another source;
- the copy is a transferred copy whose status as "the delivered copy" is undefined;
- the tier is not recorded.

Record the block, write `readback only — not a re-run cell`, state the reason, and **leave the N1 cell empty**. This is worth doing: it re-establishes the copy and gives the next reader a dated anchor. It closes nothing.

#### 5.3 "Version not proven"

sha256, marker or line count differs from the 11-23 values. Per `abc-b-track-1127.md` §B3's success table (row 5), this is **not a new reading of the same copy**. Record the observed values, stop, and escalate to whoever is named in the sheet's row 7. Do not overwrite the copy, do not re-deliver, and never "correct" the expected value.

#### 5.4 Coexistence with N2–N4

The 11-30 cells keep their entries: `re-run 2026-11-30`, single source, owner-instructed exception covering **N2–N4 only** (`recipe-rerun-1130.md`, booking note). Then:

- An N1 reading does not change them and does not extend the exception.
- If the N1 session also walks R2–R5 from the copy, record those readings as a **second, dated, copy-based entry alongside** the 11-30 entry — never replacing it, never inferred from it.
- A composite of "N1 from the copy + N2–N4 from 11-30" is **not** a copy-based full run; write it out as a composite and say so.
- The 11-30 values (792 lines, `c1d4d114…`, commit id taken from §B3) must never appear in an N1 block.

#### 5.5 Document level

N1 alone does not make `v2-final` — not even at R2–R5. `v2-final` needs R6 (a non-participant human on an independent machine reporting the marker and sha256) plus the N5/DR-3 readings on that machine (`recipe-rerun-1130.md` §7). Keep `v2-rc` until then.

#### 5.6 Standing rule

A readback that runs nothing is not a recipe re-run, and neither satisfies nor lifts Q7 (`weekclose-next-1130.md:80` / `:216`). A copy-based run is a re-run: it waits for a named deliverer and a named project, per the nomination sheet and the standing rule. This runbook does not schedule it.

### 6. Common mistakes

1. **Treating the single source as the copy.** 792 lines, `c1d4d114…`, no marker. Reading it proves nothing about N1.
2. **Recording sha256 without the marker.** The criterion requires the marker line itself; a report without it leaves N1 open, however complete the hash.
3. **Using 11-30's readings for N1.** That run read the single source; its commit id `1f409a26` came from a hand-off, not from the copy's first line.
4. **Reading the backup** `recipe.md.bak-20261123` (710 lines, no marker).
5. **Writing to the copy** — opening it in an editor and saving, `touch`, `sed -i`, re-`scp`. Reading updates atime at most; mtime must stay 2026-11-23 13:33:23.
6. **A dispatcher's readback presented as the deliverer's report.** Does not close N1.
7. **Marking "re-run" from a read-only read with no run.** That is "read but not covered" (§5.2).
8. **Truncating the hash** (write all 64 hex characters) or retyping the marker from memory instead of pasting command output.
9. **"Correcting" a differing sha256** by editing the expected value. A difference is "version not proven" (§5.3).
10. **Escaping or respacing the marker** when quoting it. Byte-for-byte, including `<!--`, the two spaces around the value, and `-->`.

A note on scope: `ssh` may add the host key to your local `known_hosts` on first contact. That touches your client, not the delivery machine and not the copy; it is not a write to the copy.

### 7. Sources

`handoff/recipe-n1-nomination-1201.md` (§1 criterion and state, §3.2 checklist); `handoff/recipe-rerun-1130.md` (§1 what 11-30 read, §5.2–§5.3 traps, §7 and §7.1 booking); `handoff/abc-b-track-1127.md` §B3 (facts, environment, success/failure table, option C) and §4 (who signs what), plus its 2026-12-01 pointer; `D:/Rain6fish/handoff/w13-recipe-1122.md` §R1 (`:153–164`), §R2 (`:172`), §R6 (`:217`); `D:/Rain6fish/handoff/recipe-delivery-1123.md` §1–§2 and §5 (read-back commands); `handoff/weekclose-next-1130.md:80` / `:216` (standing rule). Not verified here: the copy's current values and the delivery machine's reachability (no SSH this session).

---

## 中文

### 一、本手册管什么

**判据一句话。** `handoff/w13-recipe-1122.md` §R1（`:153–164`）要求两件事：下发副本首行带 `<!-- recipe-commit: <40hex> -->`；**交付者的报告把该行抄回** —— 报告缺这一行即 N1 未闭合（`:164`）。所以 N1 不是「副本上有 marker」，而是「有一份报告证明某个读者从那份副本上读到了这个 marker」。

**本件覆盖。** 从「你已被具名为交付者」到「报告块填好」：找到副本、只读读取、记下各字段、按口径记账。两种形态：

1. **基于副本运行的抬头回读** —— 判据本来针对的形态。
2. **只回读** —— 该场次不跟运行；副本被重新确认并记录，关掉了什么、没关掉什么，见 §五。

**本件不覆盖。** 定交付者、定项目、定时间窗（提名单 §3.2–§3.4；现行规则 Q7 见 §5.6）；把副本传到另一台机（由持有下发通道的人做，不在本命令清单里）；跑 recipe 的 R2–R5 各步（见 recipe 与 `abc-b-track-1127.md` §B3）；N2–N4 的操作。

### 二、开始之前

#### 2.1 资格 —— 谁可以签「读取人」

| 级别 | 需要什么 | 报告须写明 | 出处 |
|---|---|---|---|
| **R2–R5** | 可以是第二交付者，也可以在同一台机上做。只记**半独立** —— 不得记成 M8/E4。 | 「半独立」及原因（同机 / 同账号 / 共用缓存，按实际写） | `w13` §R2（`:172`）；`abc-b-track-1127.md` §B3 方案 C |
| **R6** | 未参与过本 recipe 的人（不是作者、评审、交付者，也不是 11-30 那次）＋ 独立机器/检出。 | 写明是 R6；若机器共用作者的 Maven 缓存，**写明** | `abc-b-track-1127.md` §B3 方案 C；`w13` §R6（`:217`） |

级别之上还有两条：

- **读取人必须是具名的那个人，报告必须是此人自己的。** 派活方回读只能重建副本状态 —— 必要，不充分 —— 不闭合 N1（提名单 §一「谁」）。
- **交付者签的是运行报告，不是裁定**（`abc-b-track-1127.md` §4「谁签什么」）。

#### 2.2 访问与机器

| 项 | 要求 | 现状 |
|---|---|---|
| 交付机 | 主机别名 `kb`、用户 `aemg`、密钥 SSH。11-23 下发证明过这条通路；此后未再走过。 | `recipe-delivery-1123.md` §2；`abc-b-track-1127.md` §B3（未再核） |
| 读权限 | 对 `~/keelbase-delivery/recipe.md` 有读权限、对其目录有执行权限。**不写、不 sudo、不重新下发。** | — |
| 备选 | 任何其它机器，副本传过去，两端都抄 sha256。传送后的副本是否仍算「下发副本」，本会话读到的**任何材料都没有定义**（提名单 §一「在哪」）—— 记录它，不替它下结论。 | 提名单 §一 |
| 首选 | **在 `kb` 就地读**：路径、mtime、marker 都是下发时的原样，不经传输。 | 提名单 §一 |

交付机能否跑 recipe（PG + Redis、JDK、Node）**未核**（`abc-b-track-1127.md` §B3「环境与凭据」）。只回读不需要这些；基于副本的运行需要。

#### 2.3 缓存状态

- **只做回读：** 什么都不需要。不用 Maven、不用数据库、不用 JDK，一个文件用 coreutils 读即可。
- **若接着从副本跑：** `~/.m2` 须有 `keelbase4j-core` 与 `keelbase4j-springai` 的 `0.1.8-SNAPSHOT`；记下热还是冷、是否与作者共用（共用热缓存即半独立）。可选只读检查：

```bash
ssh -o BatchMode=yes <KB_ALIAS> 'find "$HOME/.m2/repository" -type d -name "0.1.8-SNAPSHOT" | head -5'
```

- **运行用的工具**（回读不需要）：`scripts/jdk25.sh` 取 JDK 25、Maven、Node；PG + Redis，或改用 Docker 并写偏离。两个已知陷阱要带进本轮：嵌入式 PostgreSQL 可能被 Windows Application Control 拦住；`scripts/psql-helper.mjs` 在 `cdae38ea` 上不存在，须从 `main` 复制并记 sha256（`recipe-rerun-1130.md` §5.2、§5.3）。

#### 2.4 清单 —— 提名单上这些必须先有答复

每一行都在 `recipe-n1-nomination-1201.md` §3.2 有答复之后才开工。本手册不填这些格子。

| 前置项 | 答复写什么 | 提名单行号 |
|---|---|---|
| 级别 | R2–R5（半独立）还是 R6（E4 路径） | §3.2 #1 |
| 机器 | 在 `kb` 就地读，还是副本传过去 | §3.2 #2 |
| 既往参与 | 无，或具体是什么（作者 / 评审 / 下发 / 11-30 那次） | §3.2 #3 |
| Maven 缓存 | 热还是冷；是否与作者共用 | §3.2 #4 |
| 数据栈 | 嵌入式 PG，还是 Docker 并写偏离 —— **只在接着运行时需要** | §3.2 #5 |
| 时间窗 | 起–止，+08 | §3.2 #6 |
| 报告路径与副签 | 块写到哪里；谁读、谁副签 | §3.2 #7 |
| 访问 | `kb` 的密钥 SSH，或两端能抄 sha256 的通道 | §3.1 第 2 条 |

### 三、步骤

#### 3.1 占位符

| 占位符 | 含义 | 在案值 |
|---|---|---|
| `<KB_ALIAS>` | 交付机的 SSH 主机别名 | `kb` |
| `<COPY_PATH>` | 该机上的下发副本 | `$HOME/keelbase-delivery/recipe.md` = `/home/aemg/keelbase-delivery/recipe.md` |
| `<LOCAL_COPY>` | 读取人机器上的副本，仅传送路径使用 | 由传输确定 |
| `<SOURCE>` | 单源，仅在手边时使用 | `D:/Rain6fish/KeelBase-Private/KeelBase-Vue-Pro/YD-28-FMS-复现recipe_2026-10-16.md` |

#### 3.2 在 `kb` 就地读（默认路径）

按顺序执行；第一个不符预期的值出现即停（§3.4）。以下命令都不写副本。

```bash
# S0 —— 可达性（只读）
ssh -o BatchMode=yes <KB_ALIAS> 'true'
# 预期：退出码 0，无交互提示

# S1 —— 定位副本；须是下发目录内的普通文件（只读）
ssh -o BatchMode=yes <KB_ALIAS> 'ls -l -- "$HOME/keelbase-delivery/recipe.md"; readlink -f -- "$HOME/keelbase-delivery/recipe.md"'
# 预期：/home/aemg/keelbase-delivery/recipe.md 是普通文件；readlink 解析结果仍在该目录内

# S2 —— 机器、账号、时钟；读取时刻取自这里（只读）
ssh -o BatchMode=yes <KB_ALIAS> 'hostname; whoami; date "+%Y-%m-%d %H:%M:%S %z"'
# 预期：交付机主机名；aemg；接近当下的时间，+08

# S3 —— marker 行，逐字（只读）
ssh -o BatchMode=yes <KB_ALIAS> 'head -n 1 -- "$HOME/keelbase-delivery/recipe.md"'
# 预期：<!-- recipe-commit: 1f409a260d63d2a5163e74bd1254dafd8b3ab855 -->

# S4 —— marker 形状：1 = 恰有一行相符，0 = 形状不符（只读）
ssh -o BatchMode=yes <KB_ALIAS> 'head -n 1 -- "$HOME/keelbase-delivery/recipe.md" | grep -c -E "^<!-- recipe-commit: [0-9a-f]{40} -->$"'
# 预期：1

# S5 —— 行数（只读）
ssh -o BatchMode=yes <KB_ALIAS> 'wc -l < "$HOME/keelbase-delivery/recipe.md"'
# 预期：793

# S6 —— 整文件 sha256（只读）
ssh -o BatchMode=yes <KB_ALIAS> 'sha256sum -- "$HOME/keelbase-delivery/recipe.md"'
# 预期：35f076b7c50a60c38fc8700d95b2d6b9dd0e074417d4d7fd6a8c359368031ab5

# S7 —— mtime 与大小（只读）
ssh -o BatchMode=yes <KB_ALIAS> 'stat -c "%y %s" -- "$HOME/keelbase-delivery/recipe.md"'
# 预期：2026-11-23 13:33:23.000000000 +0800 93276

# S8 —— 可选的强校验：去掉 marker 行后正文的哈希（只读）
ssh -o BatchMode=yes <KB_ALIAS> 'tail -n +2 -- "$HOME/keelbase-delivery/recipe.md" | sha256sum'
# 预期：c1d4d1144216aa4b46c2a9e64b591cbddd87e40a6512d5b00cdffa9980a9f00a
```

**S8 预期值的由来。** 副本 = 单源 + 一行 marker，且 11-23 渲染校验时正文与单源逐字相同（`recipe-delivery-1123.md` §1）。故 `tail -n +2` 之后的哈希应等于单源自身的 sha256。这是推出值，便于单源不在那台机时交叉核对；S6 已经证明整份副本。

#### 3.3 副本在另一台机（传送路径）

传输本身是写操作，**不在本命令清单里**；由持有下发通道的人按提名单第 2 行执行。读取人只跑只读校验，传输前后各一次：

```bash
# T1 —— 两端同一哈希（只读）
sha256sum -- <LOCAL_COPY>
ssh -o BatchMode=yes <KB_ALIAS> 'sha256sum -- "$HOME/keelbase-delivery/recipe.md"'
# 预期：两端均为 35f076b7c50a60c38fc8700d95b2d6b9dd0e074417d4d7fd6a8c359368031ab5

# T2 —— 正文等于单源，若单源在手边（只读）
diff <(tail -n +2 -- <LOCAL_COPY>) "<SOURCE>"
# 预期：无输出，退出码 0
```

随后对 `<LOCAL_COPY>` 跑 S2–S8（路径替换为本地副本），并在块里写明是传送副本、两端 sha256。这条路径上块里的 `Transfer` 字段不是可选项。

#### 3.4 停止条件

| 观察 | 动作 |
|---|---|
| S0 失败（无密钥、超时、主机未知） | 无读数。不要索取写权限或重新下发；记「无访问」并回到提名单第 2 行 |
| 792 行、无 marker、sha256 `c1d4d114…` | **你读的是单源，不是副本。** 改正路径；这里关不掉 N1 |
| 710 行、sha256 `b997a8cd…` | **你读的是备份**（`recipe.md.bak-20261123`）；文件不对 |
| `readlink -f` 解析到 `/home/aemg/keelbase-delivery/` 之外 | 停；记下解析后的路径；被移动或链接的副本属于下发状态变更 |
| marker 缺失，或 S4 返回 0 | 停。副本不带有效 marker，N1 不能靠它闭合 |
| 行数 ≠ 793，或 sha256 ≠ `35f076b7…` | 停。**版本未证**（§5.3）；记下观测值，不修正任何东西 |
| mtime ≠ 2026-11-23 13:33:23 +08，但 sha256 相符 | 内容相同；记下 mtime 差异，使用该读数前须有解释 |
| S6 相符、S8 不符 | 停；两个哈希都记；marker 行或正文被改过 |

### 四、要记什么

#### 4.1 期望值

| 字段 | 期望 | 出处 |
|---|---|---|
| 路径 | `/home/aemg/keelbase-delivery/recipe.md`（别名 `kb`、用户 `aemg`） | `recipe-delivery-1123.md` §2 |
| 首行 | `<!-- recipe-commit: 1f409a260d63d2a5163e74bd1254dafd8b3ab855 -->` | 同上 |
| 行数 | 793 | 同上 |
| sha256 | `35f076b7c50a60c38fc8700d95b2d6b9dd0e074417d4d7fd6a8c359368031ab5` | 同上 |
| mtime | 2026-11-23 13:33:23 +08 | 同上 |
| 大小 | 93,276 B | `abc-b-track-1127.md` §B3（渲染件大小；字节相同 ⇒ 大小相同） |
| 正文哈希（S8） | `c1d4d1144216aa4b46c2a9e64b591cbddd87e40a6512d5b00cdffa9980a9f00a` | 推出值（见 §3.2） |
| 旧件（不得当副本读） | `recipe.md.bak-20261123`，710 行、`b997a8cd…`、无 marker | `recipe-delivery-1123.md` §2 |

#### 4.2 报告块 —— 中文

命令输出直接粘贴；marker 与哈希不要手打。读取时刻取 S2 在读取那台机上 `date` 的输出。

```
N1 —— 下发副本回读
  副本路径：   <主机别名> : <路径>
  机器：       <主机名>、<位置>
  读取人：     <姓名 / 职务>
  读取于：     <YYYY-MM-DD hh:mm:ss +08>        （取自 <主机名> 的时钟）
  首行：       <!-- recipe-commit: <40hex> -->   〔逐字，粘贴自命令输出〕
  行数：       <n>                               〔期望 793〕
  sha256：     <64hex>                           〔期望 35f076b7…〕
  mtime / 大小：<YYYY-MM-DD hh:mm:ss +08> / <字节>
  正文校验：   tail -n +2 | sha256sum = <64hex>  〔期望 c1d4d114…；未跑填「未跑」〕
  传输：       无（就地读） ｜ <日期>，前 <…> / 后 <…> 各一次 sha256
  随后运行：   在本副本上走 R2–R5，<日期> ｜ 无（仅回读）
  级别：       R2–R5（半独立） ｜ R6（独立）
  N1 记账：    闭合 —— 已复跑 <日期> ｜ 读过但未覆盖 —— <原因> ｜ 版本未证
```

### 五、结果怎么记

#### 5.1 记成「已复跑」—— 五条须同时成立

1. 读取人是提名单 §3.3 具名的那个人，级别也按该表记。
2. 副本是在此人的运行开始时打开的，且**本轮读数取自这份副本** —— 不是同一场次里又从单源读。
3. 报告逐字出现 marker 行，行数 793、sha256 `35f076b7…`。
4. 路径、读取时刻（+08）、读取人、机器都记下。
5. 报告写明级别；R6 若共用 Maven 缓存，须写明。

此时该格可写：`N1 —— 已复跑 <日期>（<级别>）：marker 抄自 <路径>，机器 <机器>；793 行；sha256 <…>`。

#### 5.2 只能算「读过但未覆盖」

块填得对，但出现下列任一：

- 读取人不是具名交付者（派活方回读，或读取人未具名）；
- 该场次没有随后基于副本的运行（只读 marker）；
- 有运行，但读的是另一份来源；
- 副本是传送副本，「是否仍算下发副本」尚无定义；
- 级别没有记录。

这时照记该块，写 `仅回读 —— 不作为复跑格`，写明原因，**N1 格保持空**。这仍值得做：它重建副本状态，并给下一个读者一个带日期的锚点。但它什么都没关。

#### 5.3 记成「版本未证」

sha256、marker 或行数与 11-23 读数不符。按 `abc-b-track-1127.md` §B3 成功判读表第 5 行，这**不是同一份副本的新读数**。记下观测值，停，报到提名单第 7 行具名的人。不要覆盖副本、不要重新下发，更不要把期望值「改对」。

#### 5.4 与 N2–N4 记法并存

11-30 那几格保留原记录：`已复跑 2026-11-30`、单源、按所有者指示的例外**仅覆盖 N2–N4**（`recipe-rerun-1130.md` 记账注）。在此之上：

- N1 的读数不改变它们，也不扩展那个例外的范围。
- 若 N1 场次也在副本上走了 R2–R5，那几项读数记为**与 11-30 条目并列的第二条、带日期、基于副本**的记录 —— 不替换、不从 11-30 推。
- 「N1 取自副本 + N2–N4 取自 11-30」的拼合**不是**一次基于副本的完整复跑；照实写成拼合，并注明。
- 11-30 的值（792 行、`c1d4d114…`、取自 §B3 的提交号）绝不得出现在 N1 块里。

#### 5.5 文档层级

单靠 N1 不能标 `v2-final` —— 即便在 R2–R5 级别也不行。`v2-final` 要 R6（未参与过的真人在独立机器上回报 marker 与 sha256），外加那台机上的 N5/DR-3 读数（`recipe-rerun-1130.md` §7）。在此之前保持 `v2-rc`。

#### 5.6 现行规则

不跑任何东西的回读不是 recipe 复跑，既不满足也不解除 Q7（`weekclose-next-1130.md:80` / `:216`）。基于副本的运行是复跑：按提名单与现行规则，等具名交付者与具名项目。本手册不排这件事。

### 六、常见错法

1. **把单源当副本。** 792 行、`c1d4d114…`、无 marker。读它对 N1 什么都没有证明。
2. **只记 sha256、不记 marker。** 判据要的是 marker 行本身；哈希再全，报告缺这一行，N1 仍开着。
3. **拿 11-30 的读数当 N1。** 那轮读的是单源；它的提交号 `1f409a26` 来自交接件，不是副本首行。
4. **读备份** `recipe.md.bak-20261123`（710 行、无 marker）。
5. **写副本** —— 用编辑器打开再保存、`touch`、`sed -i`、重新 `scp`。读取最多更新 atime；mtime 必须停在 2026-11-23 13:33:23。
6. **把派活方的回读当成交付者的报告。** 不闭合 N1。
7. **只读一遍就标「已复跑」、后面没有运行。** 那属于「读过但未覆盖」（§5.2）。
8. **把哈希截断**（写满 64 位十六进制），或凭记忆手打 marker 而不粘贴命令输出。
9. **遇到不同的 sha256 就去「改对」期望值。** 不一致是「版本未证」（§5.3）。
10. **引用 marker 时转义或改空格。** 逐字节照抄，包括 `<!--`、值两侧的两个空格和 `-->`。

关于范围：`ssh` 首次连接时可能把主机键写进你本地的 `known_hosts`。那动的是你的客户端，不是交付机、更不是副本；不算对副本的写。

### 七、出处

`handoff/recipe-n1-nomination-1201.md`（§一 判据与现状、§3.2 清单）；`handoff/recipe-rerun-1130.md`（§一 11-30 读的是什么、§5.2–§5.3 陷阱、§七 与 §七之一 的记账）；`handoff/abc-b-track-1127.md` §B3（事实、环境、成功/失败判读表、方案 C）与 §4（谁签什么），及其 2026-12-01 指针；`D:/Rain6fish/handoff/w13-recipe-1122.md` §R1（`:153–164`）、§R2（`:172`）、§R6（`:217`）；`D:/Rain6fish/handoff/recipe-delivery-1123.md` §一–§二 与 §五（回读命令）；`handoff/weekclose-next-1130.md:80` / `:216`（现行规则）。本件未核：副本当前值、交付机是否可达（本会话未 SSH）。

---

*Companion to the 2026-12-01 nomination sheet; read-only throughout, names no one, rules on nothing. / 2026-12-01 提名单的配套件；全程只读，不具名、不作裁定。*
