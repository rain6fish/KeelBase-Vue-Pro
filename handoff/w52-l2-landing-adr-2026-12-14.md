# ADR — W17 Level 2 landing: the transactional outbox inside the business transaction

> Status: **accepted and landed** in the host `KeelBase4J`, not in this repository. This document
> records the decision, the delivered shape, its impact surface and its rollback. It changes no code.
> Date: 2026-12-14. Scope: W52, the L2 landing item of W17.
>
> Related: `handoff/w44-l2l3-adr-1212.md` (the two-option comparison, already in `main`),
> `keelbase-docs/KEELBASE-AUDIT-TRANSACTION.md` (the W17 ladder and the drills).

## 1. Context

W17 declared that the business write and the audit rows commit in separate transactions. The
narrowest crash window (W1: the business write committed, no effect row) had no runtime-written join
key, so it could not be detected from the tables alone. The comparison ADR (`w44-l2l3-adr-1212.md`)
defined two ways to narrow it and recommended **Option B, staged**:

- **Level 2** makes every committed local write carry a durable row with its `execution_id`, so W1
  becomes joinable and visible to the reconciliation reading.
- **Level 3** makes the terminal audit row atomic with the write (a drainer appends it after
  recovery).

## 2. The two options

| Dimension | A — one transaction | B — transactional outbox |
|---|---|---|
| Consistency window | zero: business write, effect and terminal row commit together | Level 2: the effect and the outbox row commit with the write; the terminal row is appended after the commit (Level 3 closes it with a drainer) |
| Cost (design estimate) | 2–3 engineer-days, no schema | Level 2 landed with one additive table × three dialects; Level 3 adds a drainer, backoff and dead letter (5–8 engineer-days) |
| Business availability | the audit store becomes a hard dependency of every governed write | the business path commits even while the chain is unavailable |
| Chain-head lock | held inside every business transaction | held only by the short terminal append / drain transaction |
| Remote / MCP writes | cannot participate; a remote success can be rolled back locally | keeps the pre-outbox path for `writesWithinTransaction() == false`; the process-death window remains |
| Effect conflict | must be reworked (savepoint or pre-check) | same rework; the outbox does not remove it |
| Failure semantics | an audit failure rolls the business write back | a bookkeeping failure rolls the local write back; the audit store is not a hard dependency of the write path |
| Read face | unchanged | a short attempted-only window; the outbox row is the recovery record |
| Rollback | one flag, no data repair | one flag restores the pre-outbox boundaries; the additive table stays |

## 3. Decision

**Option B, staged: Level 2 is adopted and landed; Level 3 is not delivered.** The ruling was
accepted on 2026-12-10 and its three sub-decisions (local-only scope, fail closed only on the local
outbox insert, add the terminal `unknown` outcome) on 2026-12-11. The CTO weekly on 2026-12-13 kept
W17 at P0 and authorised the L2 landing (ADR plus the host write-path change); W52 carries it.

## 4. What landed

The host pins the outbox at contract `v1.28.0` (outcome vocabulary v4, schema v9). The delivered
shape, read from `KeelBase4J` `main` (`4cb1a0c`; the engine path is identical to `af4e7d8`):

```text
claim (own txn) → intent row (own txn)
  → business transaction {
        tool.execute                 (the host service joins, REQUIRED)
        sideEffects.record           (joins; a conflict rethrows under an active transaction)
        outbox.enqueue               (joins; the terminal payload, keyed by execution_id)
        claims.settle                (joins)
    } commit
  → terminal audit row appended inline (best effort, under the outbox row lock)
```

- **Engine.** `GovernedExecutionEngine.runInBusinessTransaction` wraps the tool, the effect, the
  outbox row and the claim settlement in one `TransactionTemplate`. The terminal append stays outside,
  so the global `audit_chain_head` lock is not held for the duration of a business transaction.
- **Outbox.** `audit_terminal_outbox`, one row per execution, `execution_id` unique. Status is a
  transport protocol: `pending` → `sending` (leased) → `dispatched`, or `dead`. The row carries the
  exact payload the terminal append uses, so a later drainer can append it without the caller.
- **Schema.** One additive migration, `V19__audit_terminal_outbox.sql`, in `h2`, `mysql` and
  `postgresql`. No backfill, no change to existing tables.
- **Switch.** `keelbase.audit.terminal.mode=outbox|inline`, default `outbox`; any other value refuses
  to start. `inline` disables both the transaction and the enqueue.
- **Level 3 guards without a scheduler.** `AuditTerminalOutboxService` ships the drainer's pre-flight
  (`markAlreadyTerminalAsDispatched`), the lease (`claimForDispatch`), the atomic dispatch
  (`dispatchLeased`), the inline lock (`appendTerminalInline`), granularity-`off` suppression and
  retention. No scheduler is wired, so the terminal row is still appended inline and recovery is
  manual.

## 5. Impact surface

Host only; this repository is not touched by the write-path change.

| Area | Files / effect |
|---|---|
| Engine | `GovernedExecutionEngine` — the transaction wrapper, the outbox enqueue, the inline append under the row lock, the mode switch, the `unknown` classification |
| Effect ledger | `SideEffectService` — under an active transaction a `DataIntegrityViolationException` rethrows so the business write rolls back with the effect; the non-transactional re-read is kept for the pre-outbox path |
| New outbox | `AuditTerminalOutbox`, `AuditTerminalOutboxRepository`, `AuditTerminalOutboxService` |
| Schema | `V19__audit_terminal_outbox.sql` × `h2` / `mysql` / `postgresql` |
| Configuration | `keelbase.audit.terminal.mode=outbox` in the runtime's `application.properties`; `inline` restores the old boundaries |
| Tests | `TheOutboxRowCommitsWithTheBusinessWriteTest`, `TheOutboxCanBeTurnedOffTest`, `MigrationDialectsTest`, the stage-3 guard tests |
| Write tools | **unchanged**; a tool declaring `writesWithinTransaction() == false` (a remote write) keeps the pre-outbox path |
| Downstream embedders | the default changes to `outbox`; a host that wants the old boundaries sets `inline` |
| Not covered | audit granularity `off` writes no rows; a refused execution has no outbox row (D4) |

## 6. Rollback

- **Code-only, one switch.** Set `keelbase.audit.terminal.mode=inline` and restart. The transaction
  wrapper and the enqueue are both bypassed, restoring the pre-outbox boundaries exactly
  (`TheOutboxCanBeTurnedOffTest` exercises the difference, not only the flag).
- **No schema rollback and no data conversion.** `audit_terminal_outbox` is additive and can stay in
  place; a rolled-back deployment writes no new rows to it. Existing rows are transport rows, not
  audit records; retention bounds them.
- **Level 3 rollout ordering (for the later drainer).** Before a drainer runs, mark the rows written
  while the inline path was active as dispatched (`markAlreadyTerminalAsDispatched`), or start the
  sweeper from a watermark; otherwise each gets a second terminal row. Rolling Level 3 back means the
  reverse order: let the backlog drain to zero, flip the writer to `inline`, then stop the sweeper
  after a grace period.
- **Known cost of the rollback.** A deployment on `inline` returns to the W1 duplicate window for
  local writes. The switch is a boundary change, not a cosmetic flag.

## 7. Acceptance readings (2026-12-14)

The readings below were taken for W52 on the default outbox path; see
`handoff/w52-w17-l2-2026-12-14.md` for the run environment and the raw lines.

| Criterion | Reading |
|---|---|
| ADR states the two options, the impact surface and the rollback | this document, §2, §5 and §6 |
| R1 — attempted-only six cells carry the execution id | execution `9667ac83-f09a-4e99-a72c-18ced0c013fa` on the Level-2 default path and `102fc496-35c7-4d44-9fc4-06f18ab0d1a9` on the `inline` control; six cells 5/6 with `leaked=[]` in both; the execution id is recorded beside the cells |
| Two JVM — one logical call, one `write_claim` and one `side_effect` | final `business=1 effects=1`; one `settled` claim (`effect_id=1`, key `44634db8…`) and one effect with the same key, across the killed and the restarted JVM with opposite argument orders; a second consecutive run reproduced it (key `59f52bdd…`, 54.01 s); two distinct child JVM PIDs/ports in the fixture logs |

## 8. Residuals and not verified

- **No scheduler.** Level 3 is not delivered; after a crash between the commit and the inline append
  the outbox row is `pending` and the terminal row is missing until an operator drains it.
- **Remote process-death window.** A remote tool (`writesWithinTransaction() == false`) keeps the
  pre-outbox boundary; a process death during the call still leaves only `attempted`. Closing it needs
  the deferred `in_flight` pre-record.
- **D3** — `writesWithinTransaction()` defaults to true, so a downstream remote tool must override it.
- **D5** — claim release on the transactional failure path stays conditional.
- **Granularity `off`** suppresses both the intent and the enqueue; the guarantee does not hold there.
- **Not verified:** no production host end-to-end; the drill is H2 / throwaway PostgreSQL 17.12 with a
  real child JVM; the drainer and its lease were not run; no live multi-key unordered argument map was
  measured.

## 9. Sources

- `handoff/w44-l2l3-adr-1212.md` — the two-option comparison and the staged recommendation.
- `keelbase-docs/KEELBASE-AUDIT-TRANSACTION.md` — the W17 ladder (§5.7) and the drills.
- `D:/Rain6fish/handoff/w44-l2-fixes-1211.md` — the five review fixes (M1–M5) that shaped the landing.
- `D:/Rain6fish/handoff/w44-closeout-1212.md` — the final state: Level 2 delivered, Level 3 not.
- `D:/Rain6fish/handoff/w17-drill-outbox-1212.md` — the default-outbox drill and its readings.
- Host `KeelBase4J` `main` `4cb1a0c`: `GovernedExecutionEngine`, `AuditTerminalOutboxService`,
  `V19__audit_terminal_outbox.sql` (three dialects), `application.properties`.

---

# ADR —— W17 第 2 档落地：业务事务内的事务性 outbox

> 状态：**已接受并已在宿主 `KeelBase4J` 落地**，不在本仓。本文记录决定、已交付的形态、影响面与回滚方式。
> 它不改任何代码。日期：2026-12-14。范围：W52，W17 的第 2 档落地项。
>
> 关联：`handoff/w44-l2l3-adr-1212.md`（两方案对照，已入 `main`）、
> `keelbase-docs/KEELBASE-AUDIT-TRANSACTION.md`（W17 阶梯与演练）。

## 1. 背景

W17 声明了业务写与审计行在不同事务中提交。最窄的崩溃窗口（W1：业务写已提交、没有副作用行）没有
运行时写下的连接键，无法只靠表检出。对照 ADR（`w44-l2l3-adr-1212.md`）给出两条收窄路径，并推荐
**方案 B、分两段**：

- **第 2 档**让每一笔已提交的本地写都带一行持久的、含 `execution_id` 的记录，于是 W1 可连接、对核对
  读数可见。
- **第 3 档**让终局审计行与写原子（恢复后由排空端补写）。

## 2. 两个方案

| 维度 | A —— 同事务 | B —— 事务性 outbox |
|---|---|---|
| 一致性窗口 | 零：业务写、副作用与终局行一起提交 | 第 2 档：副作用与 outbox 行随写一起提交，终局行在提交后追加（第 3 档由排空端闭合） |
| 成本（设计估计） | 2–3 人日，无 schema | 第 2 档用一张加性表 × 三个方言落地；第 3 档再加排空端、退避与死信（5–8 人日） |
| 业务可用性 | 审计存储成为每一笔受治理写的硬依赖 | 链不可用时业务路径照常提交 |
| 链头锁 | 在每笔业务事务里持有 | 只在短的终局追加 / 排空事务里持有 |
| 远端 / MCP 写 | 无法参与；远端成功可能被本地回滚 | `writesWithinTransaction() == false` 保持 outbox 之前的路径；进程死亡窗口仍在 |
| 副作用冲突 | 必须重做（保存点或预检） | 同样要重做；outbox 不免掉它 |
| 失败语义 | 审计失败回滚业务写 | 记账失败回滚本地写；审计存储不是写路径的硬依赖 |
| 读面 | 不变 | 短暂的 attempted-only 窗口；outbox 行是恢复记录 |
| 回滚 | 一个开关，无需修数据 | 一个开关恢复 outbox 之前的边界；加性表留着 |

## 3. 决定

**方案 B、分两段：第 2 档已采纳并落地；第 3 档未交付。** 方向于 2026-12-10 接受，三项子决定
（只保本地、只对本地 outbox 插入失败关闭、新增终局 `unknown` 结局）于 2026-12-11 采纳。
2026-12-13 的 CTO 周会把 W17 保持在 P0，并授权第 2 档落地（ADR 加宿主写路径改动）；W52 承接。

## 4. 已落地的形态

宿主把 outbox 钉在契约 `v1.28.0`（结局词表 v4、schema v9）。从 `KeelBase4J` `main`（`4cb1a0c`；
引擎路径与 `af4e7d8` 相同）读出的形态：

```text
占位（独立事务）→ intent 行（独立事务）
  → 业务事务 {
        tool.execute                 （宿主服务加入，REQUIRED）
        sideEffects.record           （加入；事务活跃时冲突重新抛出）
        outbox.enqueue               （加入；终局载荷，以 execution_id 为键）
        claims.settle                （加入）
    } 提交
  → 终局审计行内联追加（尽力而为，在 outbox 行锁下）
```

- **引擎。** `GovernedExecutionEngine.runInBusinessTransaction` 用 `TransactionTemplate` 把工具、
  副作用、outbox 行与写声明落定包进一个事务。终局追加留在事务外，故全局 `audit_chain_head` 锁不会在
  整笔业务事务期间被持有。
- **Outbox。** `audit_terminal_outbox`，一次执行一行，`execution_id` 唯一。状态是传输协议：
  `pending` → `sending`（带租约）→ `dispatched`，或 `dead`。该行带着终局追加本来会用的那份载荷，故后续
  排空端不必问调用方就能补写。
- **Schema。** 一个加性迁移 `V19__audit_terminal_outbox.sql`，分别落在 `h2`、`mysql` 与
  `postgresql`。不回填，不改既有表。
- **开关。** `keelbase.audit.terminal.mode=outbox|inline`，默认 `outbox`；其它取值拒绝启动。
  `inline` 同时关掉事务与入队。
- **有第 3 档守卫、无调度器。** `AuditTerminalOutboxService` 带上了排空端的前置检查
  （`markAlreadyTerminalAsDispatched`）、租约（`claimForDispatch`）、原子派发（`dispatchLeased`）、
  内联锁（`appendTerminalInline`）、粒度 `off` 抑制与保留期。没有接调度器，故终局行仍内联追加、
  恢复仍是手动的。

## 5. 影响面

只在宿主；本仓未被写路径改动触及。

| 范围 | 文件 / 效果 |
|---|---|
| 引擎 | `GovernedExecutionEngine` —— 事务包装、outbox 入队、行锁下的内联追加、模式开关、`unknown` 归类 |
| 副作用台账 | `SideEffectService` —— 事务活跃时 `DataIntegrityViolationException` 重新抛出，业务写随副作用回滚；非事务路径保留重读 |
| 新 outbox | `AuditTerminalOutbox`、`AuditTerminalOutboxRepository`、`AuditTerminalOutboxService` |
| Schema | `V19__audit_terminal_outbox.sql` × `h2` / `mysql` / `postgresql` |
| 配置 | 运行时 `application.properties` 的 `keelbase.audit.terminal.mode=outbox`；`inline` 恢复旧边界 |
| 测试 | `TheOutboxRowCommitsWithTheBusinessWriteTest`、`TheOutboxCanBeTurnedOffTest`、`MigrationDialectsTest`、第 3 档守卫测试 |
| 写工具 | **不变**；声明 `writesWithinTransaction() == false` 的工具（远端写）保持 outbox 之前的路径 |
| 下游嵌入方 | 默认改成 `outbox`；想要旧边界的宿主设 `inline` |
| 未覆盖 | 审计粒度 `off` 不写行；被拒执行没有 outbox 行（D4） |

## 6. 回滚

- **纯代码、单个开关。** 设 `keelbase.audit.terminal.mode=inline` 并重启。事务包装与入队都被绕过，
  精确恢复 outbox 之前的边界（`TheOutboxCanBeTurnedOffTest` 验证的是边界差异，不只是一个标记）。
- **无需回滚 schema，也无需转换数据。** `audit_terminal_outbox` 是加性的，留着即可；回滚后的部署不再向它
  写新行。既有行是传输行、不是审计记录；保留期给它们封顶。
- **第 3 档上线顺序（给后来的排空端）。** 排空端运行之前，先把内联路径生效期间写下的行标成已派发
  （`markAlreadyTerminalAsDispatched`），或让清扫从某个水位线开始；否则每条都会补出第二条终局行。
  回滚第 3 档是相反顺序：先让 backlog 排空到零，把写端切回 `inline`，宽限期后再停清扫。
- **回滚的已知代价。** 处在 `inline` 的部署，本地写回到 W1 重复窗口。这个开关改变的是边界，不是装饰性
  标记。

## 7. 验收读数（2026-12-14）

下面的读数是为 W52 在默认 outbox 路径上取得的；运行环境与原始行见
`handoff/w52-w17-l2-2026-12-14.md`。

| 判据 | 读数 |
|---|---|
| ADR 写清两方案、影响面、回滚方式 | 本文 §2、§5、§6 |
| R1 —— attempted-only 六格文案带 execution id | 第 2 档默认路径的执行 `9667ac83-f09a-4e99-a72c-18ced0c013fa`，以及 `inline` 对照的执行 `102fc496-35c7-4d44-9fc4-06f18ab0d1a9`；两次六格均 5/6、`leaked=[]`；执行 id 与六格记在一起 |
| 两 JVM —— 同一次逻辑调用仅 1 条 `write_claim` 与 1 条 `side_effect` | 终态 `business=1 effects=1`；一份 `settled` 写声明（`effect_id=1`，键 `44634db8…`）与一条同键副作用，跨被杀与重启的两个 JVM、相反参数序；紧接着的第二跑复现（键 `59f52bdd…`，54.01 秒）；夹具日志里两个子 JVM 的 PID/端口各不相同 |

## 8. 残余与未验证

- **无调度器。** 第 3 档未交付；提交与内联追加之间崩溃后，outbox 行为 `pending`、终局行缺失，直到运维
  排空。
- **远端进程死亡窗口。** 远端工具（`writesWithinTransaction() == false`）保持 outbox 之前的边界；调用
  期间进程死亡仍只剩 `attempted`。闭合它需要后置的 `in_flight` 前置记录。
- **D3** —— `writesWithinTransaction()` 默认 true，下游远端工具必须自行覆盖。
- **D5** —— 事务失败路径的占位释放仍有条件。
- **粒度 `off`** 同时抑制意图与入队；该配置下保证不成立。
- **未验证：** 无生产宿主端到端；演练是 H2 / 一次性 PostgreSQL 17.12 加真实子 JVM；排空端及其租约未跑；
  未在真宿主上测量多键无序参数映射。

## 9. 来源

- `handoff/w44-l2l3-adr-1212.md` —— 两方案对照与分段推荐。
- `keelbase-docs/KEELBASE-AUDIT-TRANSACTION.md` —— W17 阶梯（§5.7）与演练。
- `D:/Rain6fish/handoff/w44-l2-fixes-1211.md` —— 塑造落地形态的五项复核修复（M1–M5）。
- `D:/Rain6fish/handoff/w44-closeout-1212.md` —— 终态：第 2 档已交付，第 3 档未交付。
- `D:/Rain6fish/handoff/w17-drill-outbox-1212.md` —— 默认 outbox 演练及其读数。
- 宿主 `KeelBase4J` `main` `4cb1a0c`：`GovernedExecutionEngine`、`AuditTerminalOutboxService`、
  `V19__audit_terminal_outbox.sql`（三个方言）、`application.properties`。
