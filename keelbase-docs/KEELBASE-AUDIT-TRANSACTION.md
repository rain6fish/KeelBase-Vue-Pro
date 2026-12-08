# Audit rows and the business write: transaction boundary and crash-window drill

> The complete Chinese block follows the horizontal rule below.
> This document is the W17 deliverable: one limitation sentence for evidence packs and outward-facing copy,
> plus an executable crash-window drill design. It does not change any write path.

## 1. The sentence evidence packs may quote

**Short form (for an evidence pack or an outward-facing note):**

> Audit rows are not written in the business transaction; a crash can leave a committed write with no
> terminal audit row, and the narrowest part of that window cannot be detected from the tables alone.

**Full form (when the reader needs the boundary, not only the warning):**

> The business write and the audit rows are committed in separate transactions. A process that dies after
> the business write commits and before the terminal audit row is appended leaves the write in place with
> no terminal audit row. When the side-effect row has also committed, the gap is detectable: the
> side-effect row carries an `execution_id`, and the chain holds only the `attempted` row for it. When the
> process dies before the side-effect row commits, no runtime-written row links that business write to the
> attempt; that narrower window is not detectable from the tables alone.

Both sentences describe the pinned host, `KeelBase4J v0.1.22`, which is the version this repository
depends on (`yudao-server/pom.xml:39,55`, `yudao-module-ai1-springai/pom.xml:44`,
`keelbase-codegen/pom.xml:41`). They do not describe the console's operation log or the bypass trail;
those are separate paths, stated in §6.

## 2. The write path as it is

The governed tool path is in the host artifact, not in this repository. The relevant source is
`KeelBase4J` tag `v0.1.22` (`8e6591f`):

| Step | Where | Commit boundary |
|---|---|---|
| 1. Take the pre-execution write claim | `GovernedExecutionEngine.run`, `claimForExecution` (`GovernedExecutionEngine.java:645`) | `write_claims` insert, its own transaction |
| 2. Append the intent row (`outcome=attempted`) | `GovernedExecutionEngine.java:658-659` → `AuditService.append` | `@Transactional` on `AuditService.append` (`AuditService.java:210-213`); takes the `audit_chain_head` row lock (`AuditService.java:243-247`), inserts, commits on return |
| 3. Run the tool; the host service performs the business write | `GovernedExecutionEngine.java:665` | The host service's own `@Transactional` boundary; commits before returning to the engine |
| 4. Record the side-effect row | `GovernedExecutionEngine.java:723-726` → `SideEffectService.record` | Deliberately **not** `@Transactional` (`SideEffectService.java:126-129`); `saveAndFlush` (`SideEffectService.java:230-234`) commits on return |
| 5. Settle the write claim | `GovernedExecutionEngine.java:729-731` | `write_claims` update, its own transaction |
| 6. Append the terminal row (`outcome=executed` / `failed`) | `GovernedExecutionEngine.java:732-736` → `AuditService.append` | Same independent `@Transactional` append as step 2 |
| 7. Return the outcome | `GovernedExecutionEngine.java:737-739` | — |

The engine states the boundary itself: *"no transaction surrounds the engine call, so the audit service's
own transaction commits on its own"* (`GovernedExecutionEngine.java:580-581`). There is no
`@Transactional` on `GovernedExecutionEngine.execute` or `run`.

The failure handling is not uniform, and the difference matters:

- A failure thrown by the tool itself is caught in `run` (`GovernedExecutionEngine.java:666-685`); the
  engine appends a `refused` row and rethrows. The business write may already have landed, because the
  tool can write and then fail.
- A failure thrown by the side-effect insert or by the terminal append is **not** caught in `run`. It
  reaches the caller after the business write committed. The comment at
  `GovernedExecutionEngine.java:561-564` calls the terminal row "best-effort", but the code does not
  catch it; the test design below treats this as a failure window, not as a silent drop.

## 3. The windows, named

```
business write commits
        │
        ├── W1: before the side-effect row commits  ── no join key is written
        │
        ├── W2: after the side-effect row, before the terminal audit row
        │        ── the side-effect row carries execution_id; the chain has only `attempted`
        │
        └── W3: after the terminal audit row, before the caller receives the answer
                 ── the audit is complete; the caller may retry, and the reuse branch serves it
```

- **W1 — business committed, effect missing.** The business write is durable. The intent row is durable
  (it was written before the tool ran). No effect row exists, so no runtime-written row carries the
  business key together with the execution id. The write can be found by content and time, not by a
  recorded join.
- **W2 — business and effect committed, terminal row missing.** The business write and the effect row are
  durable. The chain has the intent row and no terminal row under the same `execution_id`. This is the
  half the existing drill covers.
- **W3 — all rows committed, answer lost.** The audit is complete. A retry is served by the reuse branch
  (`GovernedExecutionEngine.java:640-644`, `868-873`): no second business row, no second effect.

## 4. What can be detected from the tables

For a write tool on a deployment with an effect ledger, the ledger row is the join key:

```sql
-- W2 detector: an effect the ledger says wrote, with no terminal chain row under its execution.
select e.id, e.execution_id, e.tool_name, e.result_id
from side_effects e
where e.execution_id is not null
  and not exists (
    select 1
    from ai_audit_logs a
    where a.execution_id = e.execution_id
      and a.outcome is distinct from 'attempted'
);
```

`outcome is distinct from 'attempted'` is deliberate: `executed`, `failed`, `refused` and `blocked` are
recorded endings, and a null outcome on an older row also counts as an ending. `claim_release` rows pass
no `execution_id` (`WriteClaimService.java:233-262`), so they cannot mask the gap. Effects written before
the `execution_id` column existed carry null and are excluded: they cannot be joined, and the detector
does not guess.

The detector answers W2 and cannot answer W1, because W1 has no effect row to start from. That is not an
implementation accident; it is the coverage declaration already written into the existing drill
(`TheWriteLandedButTheAuditDidNotTest.java:64-70, 87-91`): the larger half of the window is observable
after the fact, and the narrower half is not.

On a deployment whose runtime has no effect ledger (`AuditService.hasEffectLedger()` is false), the join
key does not exist at all; W2 is not detectable from these tables either. The detector covers executions
the ledger says wrote. A tool that writes and then returns a failure result leaves no effect row and a
terminal `failed` row; that is a separate evidence-integrity question — the row says failed while the
write landed — and is not covered by this crash-window design.

## 5. Crash-window drill design

### 5.1 Principles

1. **Deterministic, not statistical.** Every drill fixes the injection point; no drill depends on racing a
   real crash against a timer.
2. **A control case.** Each drill runs once with the injection armed and once disarmed. The disarmed run
   must show no gap, so removing the injection turns the gap off.
3. **Assert the database, then the read face.** The database readings are the evidence; the read face is
   what an auditor sees. A drill is not complete until both are stated.
4. **No production semantics change.** The in-process drills use test-only beans; the real-crash drills
   use database locks and `kill -9`. No write-path code is changed by the drill.

### 5.2 Drill A — W2, in-process failure injection (already exists)

- Location: `KeelBase4J`, `keelbase4j-runtime/src/test/java/cn/com/keelbase/runtime/TheWriteLandedButTheAuditDidNotTest.java`,
  present at `v0.1.22`.
- Injection: a `@Primary` `AuditService` subclass fails exactly one terminal append, after the tool ran,
  the effect row committed and the claim settled. The predicate is `outcome=executed` and
  `detail` ends with `-> ok` (`:292-313`).
- Assertions (`:123-186`):
  - exactly one business row, and it is the row this call wrote;
  - the effect row exists and carries a non-null `execution_id`;
  - exactly one chain row under that `execution_id`, `outcome=attempted`;
  - the W2 detector is true;
  - the write claim is `settled`, not stranded;
  - a retry is served by the reuse branch: no `409`, no second business row, no second effect.
- Control (`:194-208`): with the injection disarmed, the terminal row exists and the detector is false.
- Command:

```bash
mvn -pl keelbase4j-runtime -am test \
  -Dtest=TheWriteLandedButTheAuditDidNotTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

- Executed 2026-12-08 on a detached worktree at `v0.1.22` (`8e6591f`), H2 in-memory test profile:
  `Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 52.30 s`, `BUILD SUCCESS`,
  total `01:50 min`, exit code 0. Surefire report:
  `keelbase4j-runtime/target/surefire-reports/cn.com.keelbase.runtime.TheWriteLandedButTheAuditDidNotTest.txt`.
  The two tests are the armed W2 drill and its disarmed control.

### 5.3 Drill B — W1, in-process abrupt abort after the business commit

This drill covers the half the existing drill does not.

- New test in the same module, with a test-only tool:
  - `execute` calls `FollowUpRepository.saveAndFlush(...)` (the business write commits through the
    repository transaction) and then throws `AssertionError("drill: died after the business commit")`.
  - `Error` is chosen deliberately: `GovernedExecutionEngine.run` catches `RuntimeException`
    (`:666`), so the error bypasses the refusal row, the effect insert and the terminal append. The
    state left behind is exactly a process death at W1.
- Assertions:
  - exactly one business row exists;
  - no `side_effects` row exists for this call's idempotency key;
  - exactly one chain row under the execution id, `outcome=attempted`;
  - the W2 detector reports **no** gap (there is no effect row to join on) — this is the blind spot, and
    the test must assert it rather than hide it;
  - the write claim is still `claimed`; an immediate retry is refused as claimed;
  - after simulating lease expiry (`update write_claims set claimed_at = now() - interval '6 minutes'
    where ...`; the lease is five minutes, `ExecutionAxis.java:36`), a retry is allowed and **can write a
    second business row**, because the only dedupe record (the effect) is missing. Assert the second row
    and the `claim_release` row. This is the duplicate risk W1 carries.
- Control: the same tool without the `Error` leaves one business row, one effect, two chain rows
  (`attempted` + `executed`), and a settled claim.
- Executed 2026-12-08 on the same detached `v0.1.22` worktree, test file
  `keelbase4j-runtime/src/test/java/cn/com/keelbase/runtime/TheWriteLandedButTheEffectDidNotTest.java`
  (added for this drill): `Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 34.89 s`,
  `BUILD SUCCESS`, total `56.004 s`, exit code 0. The gap run reads one business row, no effect row,
  one chain row under the crashed execution (`attempted`), and the claim `claimed`; the immediate retry
  is refused with `409` and is itself audited as a `refused` row; after the lease is aged, the takeover
  writes `claim_release`, the retry writes a second business row and a terminal `executed` row. The
  conversation's chain is `attempted · refused · claim_release · attempted · executed` (five rows).

### 5.4 Drill C — W2, real process crash with a chain-head lock

- Stack: PostgreSQL plus the host runtime `0.1.22` in a test profile that registers a slow write tool
  (`drill_slow_write`): it performs its business write, then sleeps three seconds before returning.
- Steps:
  1. Record the baseline maximum `ai_audit_logs.id`.
  2. Start a psql session that waits for the new intent row:
     ```sql
     select 1 from ai_audit_logs
     where id > :baseline and detail like 'drill_slow_write attempted'
     limit 1;
     ```
     Poll every 100 ms.
  3. Trigger the tool. The intent row commits; the tool starts its three-second sleep.
  4. As soon as the intent row is visible, hold the chain lock in a second psql session:
     ```sql
     begin;
     select id from audit_chain_head where id = 1 for update;
     select pg_sleep(60);
     commit;
     ```
     The business write and the effect insert proceed; the terminal append blocks on the head lock.
  5. Poll `side_effects` until the effect row for this execution is visible, then `kill -9` the runtime
     process.
  6. End the lock session; read the tables.
- Expected readings:
  - business rows: 1;
  - `side_effects` rows for the execution: 1, with a non-null `execution_id`;
  - `write_claims`: `settled`;
  - `ai_audit_logs` under the execution: 1, `outcome=attempted`;
  - W2 detector: true;
  - `/audit/verify`: `valid=true`;
  - the read face shows the `attempted` row; the result cell is not a success (the row's own outcome is
    `attempted`); the object and change cells are resolved from the effect row where it names them.
- This is the same state Drill A creates, reached by a real process death rather than a thrown exception.
  Its value is the restart path: nothing in the process can repair the missing row, so the reading after
  restart equals the reading after the kill.
- Executed 2026-12-08 as a real child process against H2 TCP, with the chain-head row lock and
  `destroyForcibly`, then a restart and `/drill/verify`: `Tests run: 1, Failures: 0, Errors: 0,
  Skipped: 0, Time elapsed: 43.86 s`, `BUILD SUCCESS`, exit code 0. Readings: one business row, one
  effect row carrying the execution id, the claim `settled`, one chain row under the execution
  (`attempted`), the W2 detector reporting one gap, and `/drill/verify` `valid=true`. Test sources
  (added for this drill in the detached `v0.1.22` worktree):
  `cn/com/keelbase/drill/DrillCApplication.java`, `DrillCConfig.java`, `DrillController.java`,
  `DrillCRealCrashTest.java`.

### 5.5 Drill D — W1, real process crash with a side-effect table lock

- Steps:
  1. Before the call, hold an exclusive lock on the effect table in a psql session:
     ```sql
     begin;
     lock table side_effects in access exclusive mode;
     select pg_sleep(60);
     commit;
     ```
  2. Trigger the tool. The intent row commits; the business write commits; `SideEffectService.record`
     blocks on the table lock (it selects and then inserts into `side_effects`).
  3. Poll the business table until the row is visible, then `kill -9` the runtime process.
  4. End the lock session; read the tables.
- Expected readings:
  - business rows: 1;
  - `side_effects` rows for the call: 0;
  - `write_claims`: `claimed` (not settled);
  - `ai_audit_logs` under the execution: 1, `outcome=attempted`;
  - W2 detector: false — this is the unobservable window, stated as such;
  - after lease expiry and a retry: a second business row may be written (same duplicate risk as Drill B).
- This is the black-box form of Drill B. It needs no test-only code, only a database lock and a process
  kill.

### 5.6 Expected readings at a glance

| Drill | Injection | Business rows | Effect rows | Claim | Chain under execution | W2 detector | Read face |
|---|---|---|---|---|---|---|---|
| A (W2, in-process) | one terminal append fails | 1 | 1 | settled | 1 × `attempted` | true | attempted row, no result |
| A control | none | 1 | 1 | settled | `attempted` + `executed` | false | executed |
| B (W1, in-process) | tool throws `Error` after save | 1 | 0 | claimed | 1 × `attempted` | false (blind) | attempted row, no object/change |
| B control | none | 1 | 1 | settled | `attempted` + `executed` | false | executed |
| C (W2, kill -9) | chain-head lock, then kill | 1 | 1 | settled | 1 × `attempted` | true | attempted row, no result |
| D (W1, kill -9) | effect-table lock, then kill | 1 | 0 | claimed | 1 × `attempted` | false (blind) | attempted row, no object/change |

### 5.7 How far the window should be narrowed

The levels are cumulative. The current product is at Level 0. This document itself is Level 1.

- **Level 0 — current.** W2 is detectable; W1 is not. A retry after W2 reuses the effect; a retry after
  W1 can duplicate the business write once the lease expires.
- **Level 1 — declare and reconcile.** State the residual in evidence packs (the sentences in §1) and run
  the W2 detector as a reconciliation reading. No write-path change. This is the most this repository can
  do on its own; the write path is in the host.
- **Level 2 — make W1 joinable.** Put the effect row (or another correlation row carrying the business
  key and the execution id) in the same transaction as the business write. The engine can do this by
  wrapping `tool.execute` and `sideEffects.record` in one transaction, or each tool can write the
  correlation row inside its own transaction. Then every committed business write has a join key, and the
  Level 1 detector covers all crash points. The terminal audit row can still be missing, but its absence
  is now always visible. This requires a host write-path change and is outside W17's stopping condition.
- **Level 3 — make the terminal row atomic with the write.** Put the business write, the effect row and
  the terminal audit row in one transaction, or use a transactional outbox that commits with the business
  write and is drained into the chain by a recovery worker. Then no committed write lacks a terminal
  audit row after recovery. This is the only level at which the sentence "every committed write is
  audited" can be claimed without a residual.

Acceptance gate for a later Level 2 or Level 3 change — the same drills, with the expectation flipped:

- At every injection point (A, B, C, D), the post-crash state must read either
  `business_rows = 0` **or** `business_rows = 1 and terminal_audit_rows = 1`
  (Level 3), or, for Level 2, `business_rows = 1` and the execution is joinable and reported by the
  detector (`unterminated = 1`), never a silent orphan;
- `unterminated_executions = 0` after the recovery path runs (Level 3), or every unterminated execution
  is counted by the reconciliation reading and no retry duplicates a business row (Level 2);
- `/audit/verify` remains `valid=true`;
- the control cases in §5.6 are unchanged.

## 6. Adjacent write paths (do not conflate them with the chain)

| Path | Table | When it is written | Crash effect |
|---|---|---|---|
| Console operation log | `operation_audit_logs` | `OperationAuditInterceptor.afterCompletion`, after the handler answered; failure is caught and logged (`OperationAuditInterceptor.java:75-96`) | The business write committed and the row is absent; no intent row exists |
| Bypass trail | `keelbase_bypass_log` | Asynchronous bounded queue drained by a daemon thread (`YudaoBypassAuditJdbcSink.java:149-166, 170-182`); drops are counted by `keelbase.bypass.audit.dropped` | The business write committed and the queued row is lost; the drop counter records it only if the queue refused it, not if the process died with rows still queued |

If an evidence pack cites either of these, use the separate sentence:

> The console operation row and the bypass trail are written after the business handler returns (the
> bypass trail asynchronously); a crash can lose them entirely, and neither is part of the AI audit chain.

## 7. What is not verified here

- Drills A, B and C were executed on 2026-12-08 against the host `v0.1.22` source; their readings are
  in §5.2, §5.3 and §5.4. Drill D is a design for a host-side session.
- The five-minute lease and the retry-after-expiry duplicate risk are read from
  `ExecutionAxis.java:36` and `WriteClaimService.java:22-27, 154-161`; the drill must confirm them against
  a live stack before the duplicate risk is quoted as measured.
- The read-face behavior for an attempted-only execution is stated from `sixQuestions.mjs` composition
  (the result cell takes the row's own outcome; object and change need an effect, proposal or recorded
  key). Drill C is the place to pin the exact strings.

---

# 审计行与业务写：事务边界与崩溃窗口演练

> 英文块在前，本节为完整中文块。本文是 W17 交付件：一段可供证据包或对外说明引用的限制句，加一份
> 可执行的崩溃窗口演练设计。本文不改任何写路径。

## 1. 证据包可直接引用的限制句

**短句（用于证据包或对外说明）：**

> 审计行不在业务写的事务内提交；崩溃可能留下已提交的写而没有终局审计行，且该窗口最窄的一段无法只靠表检出。

**完整句（读者需要知道边界、而不只是警告时）：**

> 业务写与审计行在不同事务中提交。进程若在业务写提交之后、终局审计行追加之前死亡，这次写会留下，而终局
> 审计行缺席。若副作用行也已提交，这一缺口可检出：副作用行带着 `execution_id`，而该执行在链上只有
> `attempted` 行。若进程死在副作用行提交之前，没有任何由运行时写下的行能把这次业务写与那次尝试关联起来；
> 这个更窄的窗口无法只靠表检出。

两句话描述的都是本仓依赖的宿主 `KeelBase4J v0.1.22`（`yudao-server/pom.xml:39,55`、
`yudao-module-ai1-springai/pom.xml:44`、`keelbase-codegen/pom.xml:41`）。它们不描述控制台的操作日志与旁路
留痕；那两条是另外的路径，见 §6。

## 2. 写路径的实际形状

受治理的工具路径在宿主构件里，不在本仓。对应源码是 `KeelBase4J` 的 `v0.1.22` 标签（`8e6591f`）：

| 步骤 | 位置 | 提交边界 |
|---|---|---|
| 1. 取执行前的写声明 | `GovernedExecutionEngine.run` 的 `claimForExecution`（`GovernedExecutionEngine.java:645`） | `write_claims` 插入，自成一个事务 |
| 2. 追加 intent 行（`outcome=attempted`） | `GovernedExecutionEngine.java:658-659` → `AuditService.append` | `AuditService.append` 上的 `@Transactional`（`AuditService.java:210-213`）；取 `audit_chain_head` 行锁（`AuditService.java:243-247`），插入，方法返回即提交 |
| 3. 跑工具；宿主服务执行业务写 | `GovernedExecutionEngine.java:665` | 宿主服务自己的 `@Transactional` 边界；返回引擎之前已提交 |
| 4. 记副作用行 | `GovernedExecutionEngine.java:723-726` → `SideEffectService.record` | 刻意**不是** `@Transactional`（`SideEffectService.java:126-129`）；`saveAndFlush`（`SideEffectService.java:230-234`）返回即提交 |
| 5. 落定写声明 | `GovernedExecutionEngine.java:729-731` | `write_claims` 更新，自成一个事务 |
| 6. 追加终局行（`outcome=executed` / `failed`） | `GovernedExecutionEngine.java:732-736` → `AuditService.append` | 与步骤 2 相同的独立 `@Transactional` 追加 |
| 7. 交回结果 | `GovernedExecutionEngine.java:737-739` | — |

引擎自己写明了这条边界：引擎调用之外没有事务，审计服务自己的事务独立提交
（`GovernedExecutionEngine.java:580-581`）。`GovernedExecutionEngine.execute` 与 `run` 上都没有
`@Transactional`。

失败处理并不统一，这个差别要紧：

- 工具自己抛出的失败会被 `run` 捕获（`GovernedExecutionEngine.java:666-685`）；引擎追加一条 `refused`
  行再原样抛出。业务写可能已经落地，因为工具可以写了才失败。
- 副作用插入或终局追加抛出的失败**不会**被 `run` 捕获，会在业务写已提交之后到达调用方。
  `GovernedExecutionEngine.java:561-564` 的注释把终局行称作「尽力而为」，但代码没有捕获它；下面的
  演练把它当作一次失败窗口，而不是一次无声的丢弃。

## 3. 给窗口命名

```
业务写提交
        │
        ├── W1：副作用行提交之前  ── 不写下任何可连接键
        │
        ├── W2：副作用行之后、终局审计行之前
        │        ── 副作用行带着 execution_id；链上只有 `attempted`
        │
        └── W3：终局审计行之后、调用方收到答复之前
                 ── 审计已完整；调用方可能重试，复用分支会接住它
```

- **W1 —— 业务已提交、副作用缺席。** 业务写已持久。intent 行也已持久（它在工具跑之前写下）。没有副作用
  行，故没有任何由运行时写下的行把业务键与执行 id 放在一起。这次写只能按内容与时间找到，没有一条已记录的
  连接。
- **W2 —— 业务与副作用都已提交、终局行缺席。** 业务写与副作用行都已持久。链上有 intent 行，而同一个
  `execution_id` 下没有终局行。这正是既有演练覆盖的那一半。
- **W3 —— 所有行都已提交、答复丢失。** 审计已完整。重试会被复用分支接住
  （`GovernedExecutionEngine.java:640-644`、`868-873`）：没有第二行业务数据，也没有第二条副作用。

## 4. 表里能检出什么

在有副作用台账的部署上，对写工具而言，台账行就是连接键：

```sql
-- W2 检测器：账本说它写过、而链上该执行没有终局行的那条副作用。
select e.id, e.execution_id, e.tool_name, e.result_id
from side_effects e
where e.execution_id is not null
  and not exists (
    select 1
    from ai_audit_logs a
    where a.execution_id = e.execution_id
      and a.outcome is distinct from 'attempted'
);
```

`outcome is distinct from 'attempted'` 是刻意的：`executed`、`failed`、`refused`、`blocked` 都是被记下的
结尾，而旧行上的 null 结局也算一种结尾。`claim_release` 行不带 `execution_id`
（`WriteClaimService.java:233-262`），故它不会掩盖缺口。`execution_id` 列出现之前写下的副作用行该列为
null，故被排除在外：它们无法连接，检测器不猜。

这个检测器答得出 W2，答不出 W1，因为 W1 没有副作用行可作为起点。这不是实现上的疏忽；它正是既有演练已经
写下的覆盖声明（`TheWriteLandedButTheAuditDidNotTest.java:64-70, 87-91`）：窗口较大的那一半事后可观测，
较窄的那一半不可观测。

在没有台账的部署上（`AuditService.hasEffectLedger()` 为 false），连接键根本不存在；W2 也无法只靠这些表
检出。检测器只覆盖账本说它写过的执行。工具写了之后又返回失败结果的情况不写副作用行、只留一条终局
`failed` 行；那是另一个证据完整性问题 —— 行说失败而写已落地 —— 不在本崩溃窗口设计内。

## 5. 崩溃窗口演练设计

### 5.1 原则

1. **确定性，而非概率。** 每场演练固定注入点；不靠真实崩溃去和计时器赛跑。
2. **必须有对照。** 每场演练跑一遍开注入、跑一遍关注入。关注入的那一遍必须没有缺口 —— 拿掉注入，缺口就消失。
3. **先断言库，再断言读面。** 库里的读数是证据；读面是审计人员看到的东西。两样都写清，演练才算完整。
4. **不改生产语义。** 进程内演练用测试专用 bean；真实崩溃演练用数据库锁与 `kill -9`。演练本身不改任何写
   路径代码。

### 5.2 演练 A —— W2，进程内失败注入（已存在）

- 位置：`KeelBase4J` 的
  `keelbase4j-runtime/src/test/java/cn/com/keelbase/runtime/TheWriteLandedButTheAuditDidNotTest.java`，
  `v0.1.22` 已带。
- 注入：一个 `@Primary` 的 `AuditService` 子类让恰好一次终局追加失败，时机在工具跑完、副作用行已提交、写
  声明已落定之后。判定条件是 `outcome=executed` 且 `detail` 以 `-> ok` 结尾（`:292-313`）。
- 断言（`:123-186`）：
  - 恰好一行业务数据，且就是这次调用写的那一行；
  - 副作用行存在，且带非空 `execution_id`；
  - 该 `execution_id` 下恰好一条链行，`outcome=attempted`；
  - W2 检测器为真；
  - 写声明是 `settled`，没有卡住；
  - 重试走复用分支：没有 `409`，没有第二行业务数据，没有第二条副作用。
- 对照（`:194-208`）：关掉注入后，终局行存在，检测器为假。
- 命令：

```bash
mvn -pl keelbase4j-runtime -am test \
  -Dtest=TheWriteLandedButTheAuditDidNotTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

- 已于 2026-12-08 在 `v0.1.22`（`8e6591f`）的分离 worktree 上执行，测试档用 H2 内存库：
  `Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 52.30 s`，`BUILD SUCCESS`，
  总计 `01:50 min`，退出码 0。surefire 报告：
  `keelbase4j-runtime/target/surefire-reports/cn.com.keelbase.runtime.TheWriteLandedButTheAuditDidNotTest.txt`。
  两个用例分别是开注入的 W2 演练与关注入的对照。

### 5.3 演练 B —— W1，进程内在业务提交后瞬间中止

这场演练覆盖既有演练覆盖不到的那一半。

- 在同一模块新增测试，配一个测试专用工具：
  - `execute` 调 `FollowUpRepository.saveAndFlush(...)`（业务写经仓库事务提交），然后抛
    `AssertionError("drill: died after the business commit")`。
  - 刻意选 `Error`：`GovernedExecutionEngine.run` 只捕 `RuntimeException`（`:666`），故这个错误会绕过
    拒绝行、副作用插入与终局追加。留下的状态正好是 W1 处的一次进程死亡。
- 断言：
  - 恰好一行业务数据；
  - 这次调用幂等键下没有任何 `side_effects` 行；
  - 执行 id 下恰好一条链行，`outcome=attempted`；
  - W2 检测器报告**没有**缺口（根本没有副作用行可连接）——这是盲区，测试必须断言它，而不是把它藏起来；
  - 写声明仍是 `claimed`；立刻重试会以「已被领取」被拒；
  - 模拟租约过期后（`update write_claims set claimed_at = now() - interval '6 minutes' where ...`；租约是
    五分钟，`ExecutionAxis.java:36`），重试被允许，且**可能写下第二行业务数据**，因为唯一的去重记录
    （副作用）缺席。断言第二行与那条 `claim_release` 行。这就是 W1 带来的重复风险。
- 对照：同一个工具不抛 `Error`，留下一行业务数据、一条副作用、两条链行（`attempted` + `executed`），写
  声明为 `settled`。
- 已于 2026-12-08 在同一个 `v0.1.22` 分离 worktree 上执行，测试文件
  `keelbase4j-runtime/src/test/java/cn/com/keelbase/runtime/TheWriteLandedButTheEffectDidNotTest.java`
  （为本演练新增）：`Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 34.89 s`，
  `BUILD SUCCESS`，总计 `56.004 s`，退出码 0。缺口那一跑读到：一行业务数据、没有副作用行、崩溃执行下
  只有一条链行（`attempted`）、写声明为 `claimed`；立刻重试以 `409` 被拒，且这次拒绝本身被记成一条
  `refused` 行；租约做过期处理之后，接管写下 `claim_release`，重试写下第二行业务数据与一条终局
  `executed` 行。该会话的链是 `attempted · refused · claim_release · attempted · executed`（五行）。

### 5.4 演练 C —— W2，真实进程崩溃加链头锁

- 栈：PostgreSQL，加一个注册了慢写工具（`drill_slow_write`）的宿主 `0.1.22` 测试档；该工具执行业务写后
  睡三秒再返回。
- 步骤：
  1. 记下 `ai_audit_logs.id` 的基线最大值。
  2. 起一个 psql 会话，等新的 intent 行出现：
     ```sql
     select 1 from ai_audit_logs
     where id > :baseline and detail like 'drill_slow_write attempted'
     limit 1;
     ```
     每 100 毫秒轮询一次。
  3. 触发工具。intent 行提交；工具开始三秒睡眠。
  4. 一看到 intent 行，就在第二个 psql 会话里持住链锁：
     ```sql
     begin;
     select id from audit_chain_head where id = 1 for update;
     select pg_sleep(60);
     commit;
     ```
     业务写与副作用插入照常进行；终局追加会卡在链头锁上。
  5. 轮询 `side_effects`，等这次执行的副作用行出现，然后 `kill -9` 宿主进程。
  6. 结束持锁会话；读表。
- 预期读数：
  - 业务行：1；
  - 该执行的 `side_effects` 行：1，`execution_id` 非空；
  - `write_claims`：`settled`；
  - 该执行的 `ai_audit_logs`：1 条，`outcome=attempted`；
  - W2 检测器：真；
  - `/audit/verify`：`valid=true`；
  - 读面显示 `attempted` 行；结果格不是成功（这一行自己的 outcome 就是 `attempted`）；对象格与改动格按
    副作用行能点名的部分作答。
- 这与演练 A 造出的状态相同，只是由真实进程死亡达成。它的价值在重启路径：进程内没有任何东西能补回那条
  缺席的行，故重启后的读数等于杀进程后的读数。
- 已于 2026-12-08 用真实子进程执行：H2 TCP、链头行锁、`destroyForcibly`，随后重启并调 `/drill/verify`。
  读数：`Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 43.86 s`，`BUILD SUCCESS`，
  退出码 0。业务行 1、副作用行 1 且带执行 id、写声明 `settled`、该执行下链行 1 条（`attempted`）、
  W2 检测器报出 1 个缺口、`/drill/verify` 为 `valid=true`。测试源码（为本演练新增在 `v0.1.22`
  分离 worktree 上）：`cn/com/keelbase/drill/DrillCApplication.java`、`DrillCConfig.java`、
  `DrillController.java`、`DrillCRealCrashTest.java`。

### 5.5 演练 D —— W1，真实进程崩溃加副作用表锁

- 步骤：
  1. 调用之前，在 psql 会话里持住副作用表的排他锁：
     ```sql
     begin;
     lock table side_effects in access exclusive mode;
     select pg_sleep(60);
     commit;
     ```
  2. 触发工具。intent 行提交；业务写提交；`SideEffectService.record` 卡在表锁上（它会先查再插
     `side_effects`）。
  3. 轮询业务表，看到那一行后 `kill -9` 宿主进程。
  4. 结束持锁会话；读表。
- 预期读数：
  - 业务行：1；
  - 这次调用的 `side_effects` 行：0；
  - `write_claims`：`claimed`（未落定）；
  - 该执行的 `ai_audit_logs`：1 条，`outcome=attempted`；
  - W2 检测器：假 —— 这就是不可观测窗口，如实写明；
  - 租约过期后重试：可能写下第二行业务数据（与演练 B 相同的重复风险）。
- 这是演练 B 的黑盒形态。它不需要任何测试专用代码，只需要一把数据库锁与一次杀进程。

### 5.6 读数一览

| 演练 | 注入 | 业务行 | 副作用行 | 写声明 | 该执行下的链 | W2 检测器 | 读面 |
|---|---|---|---|---|---|---|---|
| A（W2，进程内） | 一次终局追加失败 | 1 | 1 | settled | 1 × `attempted` | 真 | attempted 行，无结果 |
| A 对照 | 无 | 1 | 1 | settled | `attempted` + `executed` | 假 | executed |
| B（W1，进程内） | 工具存完抛 `Error` | 1 | 0 | claimed | 1 × `attempted` | 假（盲区） | attempted 行，无对象/改动 |
| B 对照 | 无 | 1 | 1 | settled | `attempted` + `executed` | 假 | executed |
| C（W2，kill -9） | 链头锁，然后杀进程 | 1 | 1 | settled | 1 × `attempted` | 真 | attempted 行，无结果 |
| D（W1，kill -9） | 副作用表锁，然后杀进程 | 1 | 0 | claimed | 1 × `attempted` | 假（盲区） | attempted 行，无对象/改动 |

### 5.7 窗口应收窄到何种程度

各档是累积的。当前产品处在第 0 档。本文自身是第 1 档。

- **第 0 档 —— 现状。** W2 可检出；W1 不可检出。W2 之后的重试会复用副作用；W1 之后的重试在租约过期后
  可能重复业务写。
- **第 1 档 —— 声明并核对。** 在证据包里写明残余（§1 的句子），并把 W2 检测器作为一条核对读数来跑。不改
  写路径。这是本仓单独能做到的上限；写路径在宿主里。
- **第 2 档 —— 让 W1 可连接。** 把副作用行（或另一条同时带业务键与执行 id 的关联行）放进业务写的同一个
  事务。引擎可以把 `tool.execute` 与 `sideEffects.record` 包进一个事务，也可以要求每个工具在自己的事务里
  写下关联行。此后每一笔已提交的业务写都有连接键，第 1 档的检测器就能覆盖所有崩溃点。终局审计行仍可能
  缺席，但它的缺席从此总是可见的。这需要改宿主写路径，超出 W17 的停止条件。
- **第 3 档 —— 让终局行与写原子。** 把业务写、副作用行与终局审计行放进同一个事务，或用事务性 outbox：
  outbox 行与业务写同事务提交，再由恢复端补写进链。此后恢复完成后，没有一笔已提交的写缺少终局审计行。
  只有到了这一档，「每一笔已提交的写都被审计」这句话才可以不带残余地说出口。

后续第 2 或第 3 档改动的验收闸 —— 同样的演练，期望翻向：

- 在每个注入点（A、B、C、D），崩溃后的读数必须是 `business_rows = 0` **或**
  `business_rows = 1 and terminal_audit_rows = 1`（第 3 档）；对第 2 档则是 `business_rows = 1` 且该执行
  可连接、被检测器报出（`unterminated = 1`），绝不是无声的孤儿；
- 恢复路径跑完后 `unterminated_executions = 0`（第 3 档）；或每一笔未终结执行都被核对读数计入，且重试不
  重复任何业务行（第 2 档）；
- `/audit/verify` 仍为 `valid=true`；
- §5.6 的对照用例保持不变。

## 6. 相邻的写路径（不要与审计链混为一谈）

| 路径 | 表 | 何时写下 | 崩溃后果 |
|---|---|---|---|
| 控制台操作日志 | `operation_audit_logs` | `OperationAuditInterceptor.afterCompletion`，处理器答完之后；失败被捕获并记日志（`OperationAuditInterceptor.java:75-96`） | 业务写已提交而该行缺席；没有 intent 行 |
| 旁路留痕 | `keelbase_bypass_log` | 异步有界队列，由守护线程回收（`YudaoBypassAuditJdbcSink.java:149-166, 170-182`）；丢弃由 `keelbase.bypass.audit.dropped` 计数 | 业务写已提交而队列里的行丢失；队列拒绝时会记入丢弃计数，但进程带着未写行死亡时不会 |

若证据包引用其中任一条，用这句单独声明：

> 控制台操作行与旁路留痕都在业务处理器返回之后写下（旁路留痕是异步的）；崩溃可能把它们整条丢掉，且两者都与
> AI 审计链无关。

## 7. 本次未验证的事项

- 演练 A、B、C 已于 2026-12-08 对宿主 `v0.1.22` 源码执行，读数见 §5.2、§5.3 与 §5.4。演练 D 仍是
  留给宿主侧会话的设计。
- 五分钟租约与「过期后重试可能重复写」这两点读自 `ExecutionAxis.java:36` 与
  `WriteClaimService.java:22-27, 154-161`；在把它们当作实测值引用之前，演练必须在真栈上确认。
- 只有 attempted 行的执行在读面上如何显示，是按 `sixQuestions.mjs` 的组合逻辑陈述的（结果格取行自己的
  outcome；对象格与改动格需要副作用、提议或行末键）。演练 C 是把确切文案钉下来的地方。
