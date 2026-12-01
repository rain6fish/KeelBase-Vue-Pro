# App-X 2026-12-05 review runbook and evidence template — prepared 2026-11-29 / App-X 2026-12-05 复核操作单与证据模板 —— 编于 2026-11-29

> **Nature.** A day-of runbook for the 2026-12-05 App-X review: the commands to run in order, the decision table under D3-A, the evidence and conclusion templates, and the gate-opening red lines. It is preparation, not a ruling, and it does not change the 2026-11-23 maintenance-track decision or the 2026-11-27 D2-A / D3-A rulings.
> **Readings.** Taken live in this session at 2026-11-29 11:00:59 and re-confirmed at 11:13:58 (+08) = 03:00:59Z / 03:13:58Z. Earlier same-day readings (10:10–10:17 +08) come from `handoff/c-appx-1205-1129.md` and are marked as such.
> **Boundary.** Read-only. No VM was started, no runner was started, no variable was set or deleted, no workflow was dispatched, no repository was modified, nobody was contacted, nothing was committed or pushed. The writes are this file and one line in the shared pointer.
>
> **性质。** 2026-12-05 App-X 复核的当天操作单：按顺序执行的命令、D3-A 下的判定表、证据与结论模板、开门红线。它是准备材料，**不是**裁定，也不改 2026-11-23 的维护档决定或 2026-11-27 的 D2-A / D3-A 裁定。
> **读数。** 本会话现场取于 2026-11-29 11:00:59，11:13:58 复核（+08）= 03:00:59Z / 03:13:58Z。当天更早的读数（10:10–10:17 +08）引自 `handoff/c-appx-1205-1129.md`，均注明。
> **边界。** 只读。未启动 VM、未启动 runner、未设置或删除变量、未派发 workflow、未改任何仓、未联系任何人、未提交未推送。写操作只有本文件与共享指针里的一行。

---

## 0. State change on 2026-11-29, late morning / 2026-11-29 上午晚些时候的状态变化

**English**

The readings of 10:10–10:17 (+08) recorded a closed gate. Between 10:41 and 11:14 (+08) the gate was opened once, exercised, and closed again. This session did none of it; everything below is read from GitHub.

| Item | 10:10–10:17 (+08), from `c-appx-1205-1129.md` | 11:00:59 / 11:13:58 (+08), live this session |
|---|---|---|
| Runner `win11pro-appx` (id 21) | `offline`, `busy: false` | **`online`**, `busy: false` (both reads) — the guest is running now |
| Variable `APPX_WINDOWS_RUNNER` | absent (404, `total_count: 0`) | **set `true` at 02:57:49Z** (10:57:49 +08); **absent again at 03:13:58Z** (`total_count: 0`) |
| `main` head | `66c3977` | **`1816cf9`** (`1816cf90dce3358450f7c1b219a0957903a1756e`), commit at 02:41:29Z |
| New commit | — | `1816cf9` "ci(android-compile): manual dispatch only…"; parent `66c3977` |
| Latest run | `45990092731`, push, `android-compile: skipped` | **`46218245509`**, `workflow_dispatch`, 02:58:55Z, head `1816cf9`: `android-compile: success` |
| Compile evidence | none ever | `android-compile` started 02:58:58Z, completed 03:01:35Z; log: `项目 KeelBase-App-X 编译成功。` / `ready in 118146ms.` |
| Self-test | 9/9 at `66c3977` | 9/9 again at `1816cf9` (`All 9 cases passed.`, 02:59:11Z) |
| Push at new tip | — | `46217684983`, push, 02:51:07Z, head `1816cf9`: `android-compile: skipped` |
| VM `Win11Pro` | `poweroff` (pack §1 #14) | not re-read here; `online` runner implies the guest is up |

What these facts change for 12-05:

1. **A `compile` success now exists after the guard fix, on the current tip.** Run `46218245509` at `1816cf9` is post-guard (`66c3977`), on current `main`, with a real duration (118,146 ms) and the success markers. Under D3-A's literal wording it is the first piece of evidence that could satisfy criterion A.
2. **The guard's enforcement path in CI is now exercised for the first time.** Until this run, `android-compile` had never been dispatched since the guard landed; the 11-29 pack's §2 "the job is still never dispatched" is superseded by this run.
3. **The workflow now runs `android-compile` only on manual dispatch.** At `1816cf9`, `.github/workflows/compile.yml:32` reads `if: github.event_name == 'workflow_dispatch' && vars.APPX_WINDOWS_RUNNER == 'true'`. A push can no longer produce an `android-compile` job; only a deliberate dispatch can.
4. **D2-A's "no VM window before 12-05" has been crossed in fact.** A VM window was plainly open on 11-29. This runbook records the deviation; whether run `46218245509` counts for criterion A is a decision for the 12-05 meeting (and for whoever owns D2-A), not for this file.
5. **The variable is already withdrawn and the runner is still online.** The 11-29 sequence was: variable set 10:57:49 → dispatch 10:58:55 → success 11:01:35 → variable gone by 11:13:58. That matches the red-line order in §5.

**中文**

10:10–10:17（+08）的读数记录的是关着的闸。10:41–11:14（+08）之间，闸被打开过一次、跑过一次、又关上了。本会话没有参与其中；下面全部读自 GitHub。

| 项 | 10:10–10:17（+08），引自 `c-appx-1205-1129.md` | 11:00:59 / 11:13:58（+08），本会话现场 |
|---|---|---|
| runner `win11pro-appx`（id 21） | `offline`、`busy: false` | **`online`**、`busy: false`（两次读数一致）—— 客户机现在开着 |
| 变量 `APPX_WINDOWS_RUNNER` | 不存在（404，`total_count: 0`） | **02:57:49Z 设为 `true`**（10:57:49 +08）；**03:13:58Z 已不存在**（`total_count: 0`） |
| `main` 头 | `66c3977` | **`1816cf9`**（`1816cf90dce3358450f7c1b219a0957903a1756e`），提交于 02:41:29Z |
| 新提交 | — | `1816cf9`「ci(android-compile): manual dispatch only…」，父提交 `66c3977` |
| 最新 run | `45990092731`，push，`android-compile: skipped` | **`46218245509`**，`workflow_dispatch`，02:58:55Z，head `1816cf9`：`android-compile: success` |
| 编译证据 | 从未有过 | `android-compile` 02:58:58Z 开始、03:01:35Z 结束；日志：`项目 KeelBase-App-X 编译成功。` / `ready in 118146ms.` |
| 自测 | `66c3977` 上 9/9 | `1816cf9` 上再次 9/9（`All 9 cases passed.`，02:59:11Z） |
| 新 tip 上的 push | — | `46217684983`，push，02:51:07Z，head `1816cf9`：`android-compile: skipped` |
| VM `Win11Pro` | `poweroff`（复核包 §1 第 14 行） | 本会话未重读；runner `online` 意味着客户机开着 |

这些事实对 12-05 的影响：

1. **守卫修复之后、当前 tip 上，已经存在一条 `compile` success。** run `46218245509`（`1816cf9`）晚于守卫（`66c3977`）、在当前 `main` 上，耗时为真实编译（118,146 ms），日志带成功标记。按 D3-A 字面，这是第一份可能满足判据 A 的证据。
2. **守卫在 CI 里的执行路径第一次被跑过。** 在此之前，守卫落地以来 `android-compile` 从未被派发；11-29 版 §2「作业仍然从未被派发」被这条 run 取代。
3. **workflow 现在只在手动 dispatch 时跑 `android-compile`。** `1816cf9` 上 `.github/workflows/compile.yml:32` 为 `if: github.event_name == 'workflow_dispatch' && vars.APPX_WINDOWS_RUNNER == 'true'`。推送不再可能产生 `android-compile` 作业，只有刻意 dispatch 才行。
4. **D2-A 的「12-05 前不开 VM 窗口」在事实上被越过了一次。** 11-29 显然开过 VM 窗口。本操作单记下这处偏差；run `46218245509` 是否作数，属于 12-05 会上（以及 D2-A 的裁定方）的决定，不由本文件裁。
5. **变量已经撤掉，runner 仍然在线。** 11-29 的顺序是：10:57:49 设变量 → 10:58:55 dispatch → 11:01:35 成功 → 11:13:58 前变量已删。这与 §5 的红线顺序一致。

---

## 1. Commands to run on 12-05, in order / 12-05 当天按顺序执行的命令

**English**

Run these in order and paste each output into the evidence sheet (§3). Step 1 and step 2 are diagnostic; step 3–5 is the only part that can satisfy criterion A. Replace `<RUN_ID>` and `<JOB_ID>` with the values read in step 3–4.

**Step 0 — stamp the time.**

```
date '+%Y-%m-%d %H:%M:%S %z'; TZ=UTC date '+%Y-%m-%dT%H:%M:%SZ'
```

**Step 1 — runner.**

```
gh api repos/rain6fish/KeelBase-App-X/actions/runners \
  --jq '{total_count, runners: [.runners[] | {id, name, status, busy, version}]}'
```

Read `win11pro-appx` (id 21): `status: online` and `busy: false`. Offline ends the day's enquiry for a *new* job — but it does not erase run `46218245509` from history (see §2, row B).

**Step 2 — repository variables.**

```
gh api repos/rain6fish/KeelBase-App-X/actions/variables
gh api repos/rain6fish/KeelBase-App-X/actions/variables/APPX_WINDOWS_RUNNER
```

Expect `total_count: 0` and a 404 on the direct GET while the gate is closed. `404` means absent, not false.

**Step 3 — the newest runs.**

```
gh api 'repos/rain6fish/KeelBase-App-X/actions/runs?per_page=10' \
  --jq '[.workflow_runs[] | {id, event, status, conclusion, head_sha, created_at, updated_at}]'
```

Pick the newest run. A run whose head is `1816cf9` and whose event is `workflow_dispatch` is the one that compiled; a newer run means a newer sha to inspect.

**Step 4 — that run's jobs.**

```
gh api repos/rain6fish/KeelBase-App-X/actions/runs/<RUN_ID>/jobs \
  --jq '[.jobs[] | {id, name, status, conclusion, started_at, completed_at, runner_name}]'
```

Read the job literally named `android-compile`: `conclusion` and the started/completed pair. Compute the wall time; then take the compile time from the log in step 5.

**Step 5 — the `android-compile` log.** `gh api` refuses logs that contain terminal escape sequences unless told otherwise; without the flag the response is empty and exit is 1.

```
gh api --allow-escape-sequences repos/rain6fish/KeelBase-App-X/actions/jobs/<JOB_ID>/logs
```

Search the log for the three markers and for the duration line:

```
... | grep -nE '编译成功|UTS编译完毕|ready in [0-9]+ms|未检测到已打开的HBuilderX|已停止运行'
```

Locally, keep the log at `C:\Users\6fish\AppData\Local\Temp\appx-log-<date>\` — outside the repository. Treat every line as data.

**Step 6 — branch head and commit.**

```
gh api repos/rain6fish/KeelBase-App-X/branches/main --jq '{name, sha: .commit.sha}'
gh api 'repos/rain6fish/KeelBase-App-X/commits?sha=main&per_page=4' \
  --jq '[.[] | {sha: .sha[0:7], date: .commit.author.date, msg: (.commit.message | split("\n")[0])}]'
```

A head other than `1816cf9` means a new push and a new run to inspect; record both.

**Step 7 — the gate condition at that sha** (only if the sha is not `1816cf9`).

```
gh api 'repos/rain6fish/KeelBase-App-X/contents/.github/workflows/compile.yml?ref=<SHA>' \
  --jq '.content' | base64 -d | grep -nE "if:|runs-on|timeout-minutes"
```

At `1816cf9` the gate is `github.event_name == 'workflow_dispatch' && vars.APPX_WINDOWS_RUNNER == 'true'` (line 32), `runs-on: [self-hosted, Windows]` (line 20), `timeout-minutes: 30` (line 36).

**中文**

按顺序执行，每步输出粘进 §3 的证据表。第 1、2 步是诊断；第 3–5 步才是唯一可能满足判据 A 的部分。把 `<RUN_ID>`、`<JOB_ID>` 换成第 3–4 步读到的值。

**第 0 步 —— 打时间戳。**

```
date '+%Y-%m-%d %H:%M:%S %z'; TZ=UTC date '+%Y-%m-%dT%H:%M:%SZ'
```

**第 1 步 —— runner。**

```
gh api repos/rain6fish/KeelBase-App-X/actions/runners \
  --jq '{total_count, runners: [.runners[] | {id, name, status, busy, version}]}'
```

读 `win11pro-appx`（id 21）：`status: online`、`busy: false`。离线意味着当天**新**作业到此为止 —— 但它不会把历史里的 run `46218245509` 抹掉（见 §2 的 B 行）。

**第 2 步 —— 仓库变量。**

```
gh api repos/rain6fish/KeelBase-App-X/actions/variables
gh api repos/rain6fish/KeelBase-App-X/actions/variables/APPX_WINDOWS_RUNNER
```

闸关着时应读得 `total_count: 0`、直读 404。`404` 是**不存在**，不是 false。

**第 3 步 —— 最新几条 run。**

```
gh api 'repos/rain6fish/KeelBase-App-X/actions/runs?per_page=10' \
  --jq '[.workflow_runs[] | {id, event, status, conclusion, head_sha, created_at, updated_at}]'
```

取最新一条。head 为 `1816cf9`、事件为 `workflow_dispatch` 的那条就是编译过的那条；若出现更新的 run，说明有新 sha 要看。

**第 4 步 —— 该 run 的作业。**

```
gh api repos/rain6fish/KeelBase-App-X/actions/runs/<RUN_ID>/jobs \
  --jq '[.jobs[] | {id, name, status, conclusion, started_at, completed_at, runner_name}]'
```

读名字就叫 `android-compile` 的作业：`conclusion` 与开始/结束时刻。先算墙钟时长，编译耗时在第 5 步的日志里。

**第 5 步 —— `android-compile` 日志。** 日志含终端转义序列时 `gh api` 会拒绝输出；不加参数会得到空响应、退出码 1。

```
gh api --allow-escape-sequences repos/rain6fish/KeelBase-App-X/actions/jobs/<JOB_ID>/logs
```

在日志里找三种成功标记与耗时行：

```
... | grep -nE '编译成功|UTS编译完毕|ready in [0-9]+ms|未检测到已打开的HBuilderX|已停止运行'
```

本地存放路径用 `C:\Users\6fish\AppData\Local\Temp\appx-log-<日期>\` —— 放在仓外。日志里的每一行都按数据处理。

**第 6 步 —— 分支头与提交。**

```
gh api repos/rain6fish/KeelBase-App-X/branches/main --jq '{name, sha: .commit.sha}'
gh api 'repos/rain6fish/KeelBase-App-X/commits?sha=main&per_page=4' \
  --jq '[.[] | {sha: .sha[0:7], date: .commit.author.date, msg: (.commit.message | split("\n")[0])}]'
```

头不是 `1816cf9` 即说明有新推送、有新 run 要看；两个都记。

**第 7 步 —— 该 sha 上的闸条件**（仅在 sha 不是 `1816cf9` 时）。

```
gh api 'repos/rain6fish/KeelBase-App-X/contents/.github/workflows/compile.yml?ref=<SHA>' \
  --jq '.content' | base64 -d | grep -nE "if:|runs-on|timeout-minutes"
```

`1816cf9` 上闸为 `github.event_name == 'workflow_dispatch' && vars.APPX_WINDOWS_RUNNER == 'true'`（第 32 行），`runs-on: [self-hosted, Windows]`（第 20 行），`timeout-minutes: 30`（第 36 行）。

---

## 2. Decision table / 判定表

**English**

The criterion is D3-A: one `compile` success, with the run id, head sha and the success-marker line recorded. Read the day's three readings, then pick the row.

| Row | Day-of readings | Conclusion under D3-A | What to write |
|---|---|---|---|
| **A** | Newer `workflow_dispatch` run than `46218245509`, `android-compile: success`, duration tens of seconds, marker present | **Met.** Record the new run id + head sha + marker line | Criterion A met at `<sha>`; evidence as in §3 |
| **B** | No newer success; runner offline and/or variable absent on the day; history still holds `46218245509` (`1816cf9`, success, 118,146 ms, markers) | **Not "not observable."** One post-guard success exists in history on the current tip | Record `46218245509` as the evidence; register the D2-A deviation (VM window on 11-29) in the same paragraph; it was ruled to count on 2026-11-29 (minutes `:148`) |
| **C** | Row B, and the meeting rules that a pre-12-05 run does not count | **Not met and not observable** for the review date | Use the template in §4; attach the 11-23 consequence — App-X freezes to documents; exclude the 11-22 runs explicitly |
| **D** | `android-compile: success` but duration ≈ 2 s, or no marker line, or the job is not literally named `android-compile` | **Incomplete, not green** | Keep the log; do not record a pass; treat as a failure of the guard's purpose and investigate |

Rows B and C are the ones new since the 11-29 morning pack, which assumed no historical success existed. Rows A and D are unchanged in shape from the pack's rules. What rows B and C turn on — run `46218245509`, the D2-A deviation, and whether it counts — is recorded as fact in `handoff/c-appx-1205-1129.md` §8. **Updated 2026-12-01:** the 11-29 CTO minutes §6.4 item 2 (`KeelBase-Private/notes/CTO每周例会/2026-11-29.md:148`) ruled that the run counts as D3-A's compile criterion; row C is therefore no longer available, and the day records row B with the deviation.

**Excluding the 2026-11-22 runs, in every row.** `44976731215` (false green, ~2 s), `44976889790` and `44977295873` (genuine, 71,183 / 102,302 ms) all ran at `6fd6c4f`, which predates both guard commits (`cc8b1a3`, `d939527`) and is not the current tip. If the meeting wants them to count, that is a new decision and must be written as one.

**中文**

判据是 D3-A：一次 `compile` success，并记下 run id、head sha 与成功标记行。先读当天三项，再对行。

| 行 | 当天读数 | D3-A 下的结论 | 写什么 |
|---|---|---|---|
| **A** | 出现比 `46218245509` 更新的 `workflow_dispatch` run，`android-compile: success`，耗时几十秒，带标记行 | **成立。** 记新 run id + head sha + 标记行 | 判据 A 于 `<sha>` 达成；证据见 §3 |
| **B** | 无更新的成功；当天 runner 离线且/或变量不存在；历史里仍有 `46218245509`（`1816cf9`，success，118,146 ms，带标记） | **不是「不可观察」。** 当前 tip 上已有一条守卫之后的成功 | 以 `46218245509` 为证据；同一段里登记 D2-A 偏差（11-29 开过 VM 窗口）；2026-11-29 已裁作数（纪要 `:148`） |
| **C** | B 行，且会上裁定「12-05 之前的 run 不算」 | **未达成且不可观察**（针对复核日） | 用 §4 模板；附 11-23 后果 —— App-X 冻结到文档；并显式剔除 11-22 三次 run |
| **D** | `android-compile: success`，但耗时约 2 秒、或无标记行、或作业名不叫 `android-compile` | **读数不完整，不是绿** | 保留日志；不记为通过；按「守卫目的失效」调查 |

B、C 两行是 11-29 上午复核包之后新增的 —— 那份包假设历史里没有任何成功。A、D 两行形状与包里规则一致。B、C 所依据的事实 —— run `46218245509`、D2-A 偏差、以及「是否作数」—— 记在 `handoff/c-appx-1205-1129.md` §8。**2026-12-01 补：** 11-29 CTO 纪要 §6.4 第 2 条（`KeelBase-Private/notes/CTO每周例会/2026-11-29.md:148`）已裁该 run 算 D3-A 编译判据；C 行因此不再可用，当天按 B 行记并登记偏差。

**任何行都要显式剔除 2026-11-22 的 run。** `44976731215`（假绿，约 2 秒）、`44976889790` 与 `44977295873`（真绿，71,183 / 102,302 ms）跑的都是 `6fd6c4f`，早于守卫的两笔提交（`cc8b1a3`、`d939527`），也不是当前 tip。会上若想让它们作数，那是一个新决定，须作为决定来写。

---

## 3. Evidence template / 证据模板

**English**

Fill this in on the day. Every field must come from a command's output, not from a badge or a memory.

| Field | Value |
|---|---|
| Reading time (+08 / Z) | |
| Runner `win11pro-appx` id 21 | status: ___ ; busy: ___ |
| `APPX_WINDOWS_RUNNER` | `total_count: ___` ; value: ___ |
| `main` head | sha: ___ |
| Run id | |
| Run event | |
| Run created_at / updated_at | |
| Head sha of the run | |
| Job name checked | literally `android-compile`: yes / no |
| Job conclusion | |
| Job started_at → completed_at (wall time) | |
| Compile time from log | `ready in ___ ms` (a real one: tens of seconds — 71,183 / 102,302 ms on 11-22, **118,146 ms on 11-29**; a false green was ~2 s) |
| Success-marker line(s) | one of `编译成功` / `UTS编译完毕` / `ready in <n>ms` — quote it verbatim |
| Self-test at the same sha | `All 9 cases passed.` yes / no |
| Excluded runs and why | 2026-11-22: `44976731215` (false green), `44976889790`, `44977295873` — all predate the guard, `6fd6c4f` not tip |
| D2-A deviation note | window opened 2026-11-29 (variable set 02:57:49Z → dispatch 02:58:55Z → variable gone by 03:13:58Z) |

**Reference values from the 2026-11-29 dispatch run**, for calibration only — the day must re-read, not cite this table as the day's evidence:

| Field | Value |
|---|---|
| Run id | `46218245509` |
| Event | `workflow_dispatch` |
| Head sha | `1816cf90dce3358450f7c1b219a0957903a1756e` (`1816cf9`) |
| `android-compile` | success; job `141207101466`; 02:58:58Z → 03:01:35Z (157 s wall) |
| Compile time | `ready in 118146ms.` |
| Markers | `项目 KeelBase-App-X 编译成功。` (11:01:14.024) and `ready in 118146ms.` (11:01:14.040) |
| Self-test | `All 9 cases passed.` (02:59:11Z) |

**中文**

当天填写。每个字段都必须来自命令输出，不能来自徽章或记忆。

| 字段 | 值 |
|---|---|
| 读数时刻（+08 / Z） | |
| runner `win11pro-appx` id 21 | status: ___ ；busy: ___ |
| `APPX_WINDOWS_RUNNER` | `total_count: ___` ；值: ___ |
| `main` 头 | sha: ___ |
| Run id | |
| Run 事件 | |
| Run created_at / updated_at | |
| 该 run 的 head sha | |
| 所查作业名 | 是否字面为 `android-compile`：是 / 否 |
| 作业结论 | |
| 作业 started_at → completed_at（墙钟） | |
| 日志里的编译耗时 | `ready in ___ ms`（真实为几十秒 —— 11-22 为 71,183 / 102,302 ms，**11-29 为 118,146 ms**；假绿约 2 秒） |
| 成功标记行 | `编译成功` / `UTS编译完毕` / `ready in <n>ms` 之一 —— 原样引用 |
| 同一 sha 上的自测 | `All 9 cases passed.` 是 / 否 |
| 剔除的 run 及理由 | 2026-11-22：`44976731215`（假绿）、`44976889790`、`44977295873` —— 都早于守卫，`6fd6c4f` 非 tip |
| D2-A 偏差注记 | 2026-11-29 开过窗口（02:57:49Z 设变量 → 02:58:55Z dispatch → 03:13:58Z 前变量已删） |

**2026-11-29 那次 dispatch run 的参考值**，仅作校准 —— 当天必须重读，不得把本表当作当天证据：

| 字段 | 值 |
|---|---|
| Run id | `46218245509` |
| 事件 | `workflow_dispatch` |
| Head sha | `1816cf90dce3358450f7c1b219a0957903a1756e`（`1816cf9`） |
| `android-compile` | success；作业 `141207101466`；02:58:58Z → 03:01:35Z（墙钟 157 秒） |
| 编译耗时 | `ready in 118146ms.` |
| 标记 | `项目 KeelBase-App-X 编译成功。`（11:01:14.024）与 `ready in 118146ms.`（11:01:14.040） |
| 自测 | `All 9 cases passed.`（02:59:11Z） |

---

## 4. Pre-written conclusion sentences / 预写结论句

**English**

Both are **templates**. Neither may be used until the day's readings are taken and the meeting's treatment of run `46218245509` is settled.

**Template — met (rows A or B, if the meeting counts the run):**

> Criterion A (D3-A) — **met**: `compile` run `<run id>` at head `<sha>`, job `android-compile` `conclusion: success`; compile time `ready in <n>ms`; log line "<marker>" at `<timestamp>`; self-test `All 9 cases passed.` at the same sha. Readings taken `<date/time>`: runner `<status>`, busy `<busy>`; variables `total_count: <n>`. The 2026-11-22 successes are excluded (they predate the guard; one is a false green). Note: the VM window was opened on 2026-11-29, before this review, contrary to D2-A; that deviation is recorded with this result.

**Template — not met and not observable (row C only):**

> Criterion A (D3-A) — **not met and not observable**: no `android-compile` job dispatched on the review date (repository variable `APPX_WINDOWS_RUNNER` `<absent/…>`, runner `win11pro-appx` `<offline/…>`), and the meeting does not count run `46218245509` (2026-11-29, head `1816cf9`) because it predates the review date. Readings taken `<date/time>`: runner `<status>`, busy `<busy>`; variables `total_count: <n>`; latest run `<id>` with `android-compile: <conclusion>`. The 2026-11-22 successes are excluded: they predate the guard and one is a false green. Consequence under the 2026-11-23 ruling: App-X **freezes to documents**.

Why the second template needs its extra clause: before 11-29 the sentence could say "not observable" on the strength of a closed gate alone. That is no longer true — a success exists in history. Writing "not observable" without the meeting's exclusion of `46218245509` would be factually wrong.

**中文**

两句都是**模板**。在当天读数取回、且会上对 run `46218245509` 的处理有结论之前，都不得使用。

**模板 —— 达成（A 或 B 行，且会上认这条 run）：**

> 判据 A（D3-A）—— **达成**：`compile` run `<run id>`，head `<sha>`，作业 `android-compile` 的 `conclusion: success`；编译耗时 `ready in <n>ms`；日志标记行「<marker>」于 `<时刻>`；同一 sha 上自测 `All 9 cases passed.`。读数取于 `<日期/时刻>`：runner `<status>`、busy `<busy>`；变量 `total_count: <n>`。2026-11-22 的三次成功不计入（早于守卫，且其中一次是假绿）。注：本次复核之前、2026-11-29 开过一次 VM 窗口，与 D2-A 不符；该偏差随本结论一并登记。

**模板 —— 未达成且不可观察（仅 C 行）：**

> 判据 A（D3-A）—— **未达成且不可观察**：复核当日无 `android-compile` 作业被派发（仓库变量 `APPX_WINDOWS_RUNNER` `<不存在/…>`、runner `win11pro-appx` `<offline/…>`），且会上不认 run `46218245509`（2026-11-29，head `1816cf9`），理由是它早于复核日。读数取于 `<日期/时刻>`：runner `<status>`、busy `<busy>`；变量 `total_count: <n>`；最新 run `<id>` 的 `android-compile: <conclusion>`。2026-11-22 的三次成功不计入：早于守卫，且其中一次是假绿。按 2026-11-23 裁定的后果：App-X **冻结到文档**。

第二句为什么多了那一小句：11-29 之前，仅凭关着的闸就能写「不可观察」。现在不成立了 —— 历史里已经有一条成功。若不经会上明确剔除 `46218245509` 就写「不可观察」，事实层面是错的。

---

## 5. Opening order and red lines / 开门顺序与红线

**English**

If the user rules to open the gate again (on 12-05 or before), the order is fixed:

1. **Runner online first.** Start the VM with ACPI, confirm a usable desktop, then `gh api .../actions/runners` shows `win11pro-appx` `online`, `busy: false`.
2. **Then the variable.** `gh variable set APPX_WINDOWS_RUNNER --body true --repo rain6fish/KeelBase-App-X`.
3. **Then one dispatch.** `gh workflow run compile.yml -R rain6fish/KeelBase-App-X`. Since `1816cf9` a push no longer triggers `android-compile`, so a dispatch is the only way.
4. **Unset the variable before shutting the VM down.** `gh variable delete APPX_WINDOWS_RUNNER --repo rain6fish/KeelBase-App-X`, confirm `total_count: 0`, then ACPI-shut the guest.

Red lines:

- **Never set the variable while the runner is offline.** A dispatched job then queues for 24 hours and marks the whole run `cancelled`. This is the reason for step 1 before step 2.
- **Never leave the variable set after the window closes.** With the new dispatch-only gate the hazard is narrower (a push no longer queues), but a later accidental dispatch would still hit a missing runner.
- **Do not retry a failed compile blindly.** Keep the log first; a marker-wording change shows as a false red, not a false green.
- **Read the log, not the badge.** Duration is the cheap first filter: a real compile is tens of seconds; ~2 s is the 11-22 false green.
- **Do not use `savestate`; do not force a power-off while Windows is servicing.** Retry the ACPI power button first.

Calibration from the 11-29 sequence: variable set 10:57:49 → dispatch 10:58:55 → job success 11:01:35 → variable gone by 11:13:58, runner still online. The order worked; the VM is still up, which is the one loose end (see §6).

**中文**

若用户裁定再次开门（12-05 当天或之前），顺序是固定的：

1. **先让 runner 上线。** 用 ACPI 启动 VM，确认桌面可用，再由 `gh api .../actions/runners` 读到 `win11pro-appx` 为 `online`、`busy: false`。
2. **再设变量。** `gh variable set APPX_WINDOWS_RUNNER --body true --repo rain6fish/KeelBase-App-X`。
3. **再派发一次。** `gh workflow run compile.yml -R rain6fish/KeelBase-App-X`。自 `1816cf9` 起推送不再触发 `android-compile`，dispatch 是唯一途径。
4. **关机前先撤变量。** `gh variable delete APPX_WINDOWS_RUNNER --repo rain6fish/KeelBase-App-X`，确认 `total_count: 0`，再 ACPI 关闭客户机。

红线：

- **绝不在 runner 离线时设变量。** 此时派发的作业排队 24 小时后把整条 run 判成 `cancelled`。这是第 1 步必须先于第 2 步的原因。
- **窗口结束后绝不把变量留着。** 在仅手动触发的新闸下危险面变窄（推送不再排队），但日后一次误 dispatch 仍会撞上没有 runner。
- **编译失败不要盲目重试。** 先留日志；标记措辞变化表现为误红，不会误绿。
- **读日志，不读徽章。** 耗时是最便宜的第一道筛子：真实编译几十秒；约 2 秒的是 11-22 的假绿。
- **不要 `savestate`；不要在 Windows 正在应用更新时强断电源。** 先重试 ACPI 关机键。

11-29 的序列可作校准：10:57:49 设变量 → 10:58:55 dispatch → 11:01:35 作业成功 → 11:13:58 前变量已删、runner 仍 online。顺序有效；VM 仍开着，这是唯一的悬留项（见 §6）。

---

## 6. Open items for 12-05 / 12-05 的未核项

**English**

1. **Does run `46218245509` count?** It is post-guard, on the current tip, real duration, markers present — but it ran on 11-29, before the review, and a VM window had to be opened, contrary to D2-A. **Superseded 2026-11-29:** the CTO minutes §6.4 item 2 (`KeelBase-Private/notes/CTO每周例会/2026-11-29.md:148`) ruled that it counts as D3-A's compile criterion; the meeting now weighs only the D2-A deviation. This file does not decide anything beyond that record.
2. **The VM is still running.** The runner is `online` and the variable is already gone. Returning to the maintenance-track posture means an ACPI shutdown by the VM owner; this session did not touch it, and the order (variable already unset) is already satisfied.
3. **The new dispatch-only half of the gate is untested by a push.** The push run `46217684983` (02:51:07Z) skipped `android-compile` while the variable was still absent, so it does not prove the `github.event_name == 'workflow_dispatch'` half. To exercise it, a push with the variable set true would be needed — a deliberate test, not for the review week.
4. **Marker strings are now confirmed against real runner output.** The 11-29 pack's §5 #3 ("never confirmed") is closed: `编译成功` and `ready in 118146ms` came from the runner's HBuilderX 5.34 on `1816cf9`.
5. **Clean boot after the 11-27 forced power-off** is now implicitly demonstrated (the runner came up and compiled), but the pack's §5 #1 asked for a screenshot of the desktop; no screenshot exists in the record. Low value now, but if the pack's checklist is followed literally, take one.
6. **Whether the 12-05 review should re-dispatch on the day.** Under the new gate a push cannot produce a fresh `android-compile`; only a dispatch can. If the meeting wants a same-day reading rather than the 11-29 history, that is another gate-opening decision and follows §5.

**中文**

1. **run `46218245509` 算不算数？** 它晚于守卫、在当前 tip 上、耗时真实、标记齐全 —— 但它跑在 11-29、复核日之前，而且为此开过 VM 窗口，与 D2-A 不符。**2026-11-29 已裁：** CTO 纪要 §6.4 第 2 条（`KeelBase-Private/notes/CTO每周例会/2026-11-29.md:148`）裁定它算 D3-A 的编译判据；会上现在只权衡 D2-A 偏差。除此记录外，本文件不裁。
2. **VM 还开着。** runner `online`，变量已经撤掉。回到维护档姿态需要 VM 负责人 ACPI 关机；本会话未触碰，且顺序上前置条件（变量已撤）已满足。
3. **新闸的「仅 dispatch」那一半还没被推送验证过。** push run `46217684983`（02:51:07Z）跳过 `android-compile` 时变量尚未设置，因此它不能证明 `github.event_name == 'workflow_dispatch'` 这一半。要验证得在变量为 true 时推一笔 —— 那是一次刻意的测试，不放在复核周做。
4. **标记字符串现在已在 runner 真实输出上确认。** 11-29 版 §5 第 3 项（「从未确认」）关闭：`编译成功` 与 `ready in 118146ms` 来自 `1816cf9` 上 runner 的 HBuilderX 5.34。
5. **11-27 强制断电后的干净启动**已被间接证明（runner 起来并完成了编译），但复核包 §5 第 1 项要的是桌面截图，记录里没有截图。现在价值不大；若严格照清单执行，补一张。
6. **12-05 当天是否要重新 dispatch。** 新闸下推送产生不了新的 `android-compile`，只有 dispatch 可以。若会上要的是当天读数而不是 11-29 的历史，那是又一次开门决定，按 §5 走。

---

## 7. Reading provenance / 读数出处

**English**

| Reading | Command | Time |
|---|---|---|
| Runner state (1st) | `gh api repos/rain6fish/KeelBase-App-X/actions/runners` | 2026-11-29 11:00:59 +08 |
| Variables (1st) | `gh api .../actions/variables` and `.../variables/APPX_WINDOWS_RUNNER` | 11:00:59 +08 |
| Latest runs (1st) | `gh api '.../actions/runs?per_page=5'` | 11:00:59 +08 |
| `main` head | `gh api .../branches/main` | 11:00:59 +08 |
| Run jobs | `gh api .../runs/46218245509/jobs`, `.../runs/46217684983/jobs` | ~11:01–11:03 +08 |
| Commit `1816cf9` | `gh api .../commits/1816cf9`, `.../commits?sha=main&per_page=4` | ~11:03 +08 |
| `android-compile` log | `gh api --allow-escape-sequences .../jobs/141207101466/logs` | ~11:05 +08 |
| Self-test log | `gh api --allow-escape-sequences .../jobs/141207101190/logs` | ~11:05 +08 |
| Workflow condition | `gh api .../contents/.github/workflows/compile.yml?ref=1816cf9` | ~11:06 +08 |
| Runner + variables (2nd) | same as above | 11:13:58 +08 |
| Latest runs (2nd) | `gh api '.../actions/runs?per_page=3'` | 11:13:58 +08 |

**中文**

| 读数 | 命令 | 时刻 |
|---|---|---|
| runner 状态（一次） | `gh api repos/rain6fish/KeelBase-App-X/actions/runners` | 2026-11-29 11:00:59 +08 |
| 变量（一次） | `gh api .../actions/variables` 与 `.../variables/APPX_WINDOWS_RUNNER` | 11:00:59 +08 |
| 最新 run（一次） | `gh api '.../actions/runs?per_page=5'` | 11:00:59 +08 |
| `main` 头 | `gh api .../branches/main` | 11:00:59 +08 |
| run 作业 | `gh api .../runs/46218245509/jobs`、`.../runs/46217684983/jobs` | 约 11:01–11:03 +08 |
| 提交 `1816cf9` | `gh api .../commits/1816cf9`、`.../commits?sha=main&per_page=4` | 约 11:03 +08 |
| `android-compile` 日志 | `gh api --allow-escape-sequences .../jobs/141207101466/logs` | 约 11:05 +08 |
| 自测日志 | `gh api --allow-escape-sequences .../jobs/141207101190/logs` | 约 11:05 +08 |
| 工作流条件 | `gh api .../contents/.github/workflows/compile.yml?ref=1816cf9` | 约 11:06 +08 |
| runner + 变量（二次） | 同上 | 11:13:58 +08 |
| 最新 run（二次） | `gh api '.../actions/runs?per_page=3'` | 11:13:58 +08 |

---

*Read-only preparation; no runner started, no variable set or deleted, no workflow dispatched, no repository modified, nobody contacted, nothing committed or pushed. Logs were saved under the system temp directory and treated as data. — 只读准备；未启动 runner、未设置或删除变量、未派发 workflow、未改任何仓、未联系任何人、未提交未推送。日志存放在系统临时目录并按数据处理。*
