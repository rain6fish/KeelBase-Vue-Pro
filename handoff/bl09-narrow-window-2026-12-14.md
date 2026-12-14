# BL-09 — A narrow window with no join key: can a duplicate write be detected from the tables alone? (2026-12-14)

> Task: backlog BL-09. Verdict from a process-crash fixture on an isolated PostgreSQL 17.12.
> Host: `KeelBase4J` `main` at `732e3b3` (runtime module), test-only drill beans. Nothing was
> committed, pushed, or changed in the write path; the container was removed after the run.
> Evidence: `D:/Rain6fish/handoff/bl09-evidence-1214/` (`crash.txt`, `final.txt`, `decoy.txt`,
> `run.log`, `child-1.log`, `child-2.log`, `run.sh`).

## 1. Verdict

**No — the duplicate cannot be determined from the tables alone in this narrow window.**

The fixture reproduces W1 (the business write commits, the process dies before the effect row) and
the lease-expiry retry: one logical call, two committed business rows, one effect, one claim. The
tables can raise a **candidate** — two equal-content business rows, only one of which an effect
accounts for, plus a `claim_release` row — but they cannot **decide** that the second row is a
duplicate of the first. Four measured reasons:

1. **The join runs one way only.** `side_effects.result_id` points at business row 2; nothing on
   `follow_ups` points back to an execution, a claim, or an effect. The crashed write has no ledger
   row, so no pointer exists from it in either direction.
2. **The audit chain does not name the business row.** The crashed execution's `attempted` row
   carries only its execution id; the `claim_release` row carries no execution id at all; the
   `executed` row says `drill_slow_write -> ok`. No audit row stores a result id.
3. **The claim row loses the first hold's time.** The takeover rewrites `claimed_at`
   (05:06:39.161 → 05:08:00.714 in this run), so the final tables no longer record when the crashed
   attempt took the claim; only the `claim_release` detail names the claim id.
4. **Equal content is not a key.** The same table signature is produced by a legitimate row written
   outside the governed path: the decoy control adds one equal-content row with
   `owner_user_id=other-writer`, after which the candidate queries flag two "unaccounted" rows while
   no duplicate exists.

A timing bracket narrows the candidate in a quiet database (the first business row falls between the
crashed `attempted` row and the `claim_release` row), but that is an inference from timestamps, not a
recorded join, and a concurrent writer inside the bracket breaks it.

**What would make it decidable:** a business unique key, or a correlation row carrying the execution
id and written in the business transaction (W17 Level 2). That is a runtime or schema change, so the
stop condition applies: this task delivers the conclusion and the readings and changes no code.

## 2. Fixture and readings

The drill tool `drill_slow_write` commits one `follow_ups` row with `saveAndFlush`, then sleeps five
seconds inside `execute`; killing the JVM in that sleep lands exactly at W1. The call is then repeated
with the opposite argument insertion order after the claim is aged past the five-minute lease. The
stable idempotency key (`CanonicalJson.stable`) makes both spellings one key, so this is the W1 window,
not the old insertion-order defect.

### 2.1 Immediately after the kill (before any retry)

| Table | Reading |
|---|---|
| `follow_ups` | 1 row: id 1, customer 94100, note `bl09-narrow-window-1797224736`, owner `drill-d`, created `05:06:39.413854Z` |
| `write_claims` | 1 row: id 1, `claimed`, `effect_id` null, `claimed_at 05:06:39.161461Z`, key `08e43363…a44af` |
| `side_effects` | **0** |
| `ai_audit_logs` | 1 row: `tool_call · attempted`, execution `adf8c49d-1393-409b-b7b5-46bd18e272da` |
| `audit_terminal_outbox` | 0 |

### 2.2 After the lease-expiry replay

| Table | Reading |
|---|---|
| `follow_ups` | **2 rows**: id 1 (`05:06:39.413854Z`) and id 2 (`05:08:01.605858Z`) — same customer, note and owner |
| `write_claims` | 1 row: `settled`, `effect_id 1`, `claimed_at` rewritten to `05:08:00.714967Z`, `settled_at 05:08:06.773648Z`, key `08e43363…a44af` |
| `side_effects` | 1 row: id 1, execution `b8e479d6-4332-4ce8-9fbd-c063f51f9409`, `result_id 2`, same key |
| `ai_audit_logs` | 4 rows: attempted `adf8c49d…`; `claim_release` (no execution id); attempted `b8e479d6…`; executed `b8e479d6…` |
| `/drill/verify` | `valid=true, checked=4, tableRows=4` |

### 2.3 Detection queries

| Query | Result |
|---|---|
| D1 — W2 detector (effect whose execution has no ending) | **0 rows** |
| D2 — business rows no effect references by `result_id` | row **1** |
| D3 — equal-content groups | `(94100, bl09-narrow-window-1797224736, 2)` |
| D4 — business → effect → claim | row 1: nothing; row 2: effect 1, `b8e479d6…`, settled |
| D6 — reconciliation (business / executed / effects / claims) | **2 / 1 / 1 / 1** |
| Decoy — one non-governed equal-content row | D2 flags rows 1 and 3; D3 count 3; D6 **3 / 1 / 1 / 1** |

D1 is the existing W2 detector: it starts from the effect row and cannot see W1, because W1 has no
effect row to start from. D2 and D3 are the strongest table-only candidates, and the decoy shows they
are not determinations: a legitimate non-governed write with the same content produces the same
"more business rows than the ledger accounts for" signature, and the tables cannot say which
unaccounted row — if any — is the duplicate. The W1 duplicate is therefore visible only as a
*candidate*, never as a *finding*, from these tables alone.

## 3. Reproduce

```bash
# 1. isolated PostgreSQL (any free host port; 55491 was used here)
docker run -d --name w17bl09-pg -e POSTGRES_DB=keelbase -e POSTGRES_USER=keelbase \
  -e POSTGRES_PASSWORD=keelbase -p 127.0.0.1:55491:5432 postgres:17

# 2. host worktree plus the test-only drill beans (copied from the W52 worktree; no product file changed)
cd D:/Rain6fish/KeelBase4J
git worktree add .claude/worktrees/w17-bl09-1214 -b claude/w17-bl09-1214 main
mkdir -p .claude/worktrees/w17-bl09-1214/keelbase4j-runtime/src/test/java/cn/com/keelbase/drill
cp .claude/worktrees/w17-outbox-1212/keelbase4j-runtime/src/test/java/cn/com/keelbase/drill/DrillD{Application,Config,Controller}.java \
   .claude/worktrees/w17-bl09-1214/keelbase4j-runtime/src/test/java/cn/com/keelbase/drill/
cd .claude/worktrees/w17-bl09-1214
mvn -B -pl keelbase4j-runtime -am test-compile dependency:build-classpath \
  -Dmdep.outputFile=target/cp.txt -Dmdep.includeScope=test -DskipTests

# 3. child 1, inline mode; the W1 window is the tool's five-second sleep after saveAndFlush
java -cp "keelbase4j-runtime/target/test-classes;keelbase4j-runtime/target/classes;$(cat keelbase4j-runtime/target/cp.txt)" \
  cn.com.keelbase.drill.DrillDApplication --spring.profiles.active=test \
  --spring.datasource.url=jdbc:postgresql://127.0.0.1:55491/keelbase \
  --spring.datasource.username=keelbase --spring.datasource.password=keelbase \
  --spring.datasource.driver-class-name=org.postgresql.Driver \
  --keelbase.audit.terminal.mode=inline --server.port=0

# 4. in another shell: read the bound port from the child log ("Tomcat started on port N"),
#    issue one call, poll until the business row is visible, then kill the JVM by the PID Spring logs
curl -s -X POST "http://127.0.0.1:<port>/api/v1/drill/run?customerId=94100&note=bl09-repro&conversationId=bl09&order=reverse"
docker exec -i w17bl09-pg psql -U keelbase -d keelbase -At -c \
  "select count(*) from follow_ups where customer_id=94100"   # poll; on 1:
taskkill //F //T //PID <jvm-pid>

# 5. age the claim past the five-minute lease, restart the child, replay with the opposite order
docker exec -i w17bl09-pg psql -U keelbase -d keelbase -At -c \
  "update write_claims set claimed_at = CURRENT_TIMESTAMP - INTERVAL '6 minutes' where tool_name='drill_slow_write'"
curl -s -X POST "http://127.0.0.1:<port>/api/v1/drill/run?customerId=94100&note=bl09-repro&conversationId=bl09-retry&order=forward"

# 6. detection queries
# D1 W2 detector
psql -c "select e.id, e.execution_id from side_effects e where e.execution_id is not null and not exists
  (select 1 from ai_audit_logs a where a.execution_id=e.execution_id and a.outcome is distinct from 'attempted')"
# D2 business rows no effect references
psql -c "select f.id from follow_ups f where not exists
  (select 1 from side_effects e where e.result_type='follow_up' and e.result_id=f.id::text)"
# D3 equal-content groups
psql -c "select customer_id, note, count(*) from follow_ups group by customer_id, note having count(*) > 1"
# D4 the one-way join
psql -c "select f.id business_id, e.id effect_id, e.execution_id, c.status from follow_ups f
  left join side_effects e on e.result_type='follow_up' and e.result_id=f.id::text
  left join write_claims c on c.effect_id=e.id order by f.id"
```

The full driver (same phases, with the W1 guard that aborts unless `side_effects=0`) is
`D:/Rain6fish/handoff/bl09-evidence-1214/run.sh`.

## 4. Scope and stop condition

- Evidence ceiling: **E3** — a real process death (`taskkill /T`, no shutdown hook) on a throwaway
  PostgreSQL 17.12, not a production host and not an acceptance.
- Measured path: local write in `keelbase.audit.terminal.mode=inline`. The same W1 window also exists
  for a remote write (`writesWithinTransaction() == false`) in every mode; that path was not measured
  here. The Level-2 outbox path closes W1 for local writes; W52 measured it (`business=1 effects=1`),
  and it is not re-measured.
- The decoy is a table-state control (a direct insert with identical content and another owner), not a
  runtime path; it exists to show that the candidate signature is not unique to a duplicate.
- Stop condition **hit**: making the duplicate decidable requires a business unique key or a
  correlation row in the business transaction. That is a runtime/schema change, so no code was changed;
  this hand-off is the deliverable.
- Not verified: behaviour under a concurrent writer inside the timing bracket; a production-sized
  business table; any host version other than `732e3b3`; the read-face strings (already covered by W52).

---

# BL-09 —— 无连接键的窄窗：只靠表能否检出重复写？（2026-12-14）

> 任务：backlog BL-09。结论来自隔离 PostgreSQL 17.12 上的真实进程崩溃夹具。
> 宿主：`KeelBase4J` `main` 的 `732e3b3`（runtime 模块），仅测试侧演练 bean。未提交、未推送、未改写路径；
> 容器跑完已删。证据：`D:/Rain6fish/handoff/bl09-evidence-1214/`（`crash.txt`、`final.txt`、`decoy.txt`、
> `run.log`、`child-1.log`、`child-2.log`、`run.sh`）。

## 1. 结论

**不能 —— 在这个窄窗里，只靠表无法定案判断出重复写。**

夹具复现了 W1（业务写已提交、进程在副作用行之前死亡）与越过租约后的重放：一次逻辑调用、两行业务数据、
一条副作用、一份写声明。表能给出**候选** —— 两行内容相同的业务数据、其中只有一行被副作用认领、外加一行
`claim_release` —— 但不能**判定**第二行就是第一行的重复。四条实测理由：

1. **连接只有一个方向。** `side_effects.result_id` 指向第 2 行业务数据；`follow_ups` 上没有任何列指回
   执行、写声明或副作用。崩溃的那次写没有账本行，所以无论正反方向都没有指针从它出发。
2. **审计链不点业务行。** 崩溃执行的 `attempted` 行只带执行 id；`claim_release` 行完全不带执行 id；
   `executed` 行只写 `drill_slow_write -> ok`。没有任何审计行存结果 id。
3. **写声明丢了第一次占位的时间。** 接管把 `claimed_at` 重写（本次 05:06:39.161 → 05:08:00.714），
   终态表不再记录崩溃那次何时取走占位；只有 `claim_release` 的 detail 点名了声明 id。
4. **内容相同不是键。** 同一个表征象也能由受治理路径之外的一条合法数据造出：对照件插入一行同内容、
   `owner_user_id=other-writer` 的数据后，候选查询报出两条「无人认领」的行，而并不存在重复写。

时间括号能在安静的库里把候选缩到一行（第一行业务数据落在崩溃 `attempted` 行与 `claim_release` 行之间），
但那是按时间戳推断，不是记下来的连接；括号内若有并发写者，它就不成立。

**什么能让它可判定：** 一个业务唯一键，或在业务事务里写下一条带执行 id 的关联行（W17 第 2 档）。那属于运行时
或 schema 改动，故触发停止条件：本任务只交结论与读数，不改任何代码。

## 2. 夹具与读数

演练工具 `drill_slow_write` 用 `saveAndFlush` 提交一行 `follow_ups`，随后在 `execute` 里睡眠五秒；在这段
睡眠里杀掉 JVM，正好落在 W1。之后把写声明的租约做旧到五分钟之外，再用相反的参数插入序重放同一调用。稳定
幂等键（`CanonicalJson.stable`）让两种拼写落到同一把键，故这是 W1 窗口，不是旧的插入序缺陷。

### 2.1 杀进程之后、任何重试之前

| 表 | 读数 |
|---|---|
| `follow_ups` | 1 行：id 1，客户 94100，note `bl09-narrow-window-1797224736`，owner `drill-d`，创建 `05:06:39.413854Z` |
| `write_claims` | 1 行：id 1，`claimed`，`effect_id` 空，`claimed_at 05:06:39.161461Z`，键 `08e43363…a44af` |
| `side_effects` | **0** |
| `ai_audit_logs` | 1 行：`tool_call · attempted`，执行 `adf8c49d-1393-409b-b7b5-46bd18e272da` |
| `audit_terminal_outbox` | 0 |

### 2.2 越过租约重放之后

| 表 | 读数 |
|---|---|
| `follow_ups` | **2 行**：id 1（`05:06:39.413854Z`）与 id 2（`05:08:01.605858Z`）—— 客户、note、owner 全同 |
| `write_claims` | 1 行：`settled`，`effect_id 1`，`claimed_at` 被重写为 `05:08:00.714967Z`，`settled_at 05:08:06.773648Z`，键 `08e43363…a44af` |
| `side_effects` | 1 行：id 1，执行 `b8e479d6-4332-4ce8-9fbd-c063f51f9409`，`result_id 2`，同键 |
| `ai_audit_logs` | 4 行：`adf8c49d…` attempted；`claim_release`（无执行 id）；`b8e479d6…` attempted；`b8e479d6…` executed |
| `/drill/verify` | `valid=true, checked=4, tableRows=4` |

### 2.3 检测查询

| 查询 | 结果 |
|---|---|
| D1 —— W2 检测器（副作用所属执行没有结局） | **0 行** |
| D2 —— 无副作用按 `result_id` 认领的业务行 | 第 **1** 行 |
| D3 —— 同内容分组 | `(94100, bl09-narrow-window-1797224736, 2)` |
| D4 —— 业务 → 副作用 → 写声明 | 第 1 行：全空；第 2 行：副作用 1、`b8e479d6…`、settled |
| D6 —— 对账计数（业务 / executed / 副作用 / 声明） | **2 / 1 / 1 / 1** |
| 对照件 —— 一行受治理路径之外的同内容数据 | D2 报第 1、3 行；D3 计数 3；D6 **3 / 1 / 1 / 1** |

D1 就是既有的 W2 检测器：它从副作用行出发，看不见 W1 —— W1 根本没有副作用行可出发。D2 与 D3 是仅凭表能
做到的最强候选，而对照件证明它们都不是判定：一条合法的、受治理路径之外的同内容写，会造出同样的「业务行
多于账本认领数」的表征象，而表说不出哪一条无人认领的行（如果有）才是重复。故 W1 的重复写在这些表上只能
作为**候选**出现，永远不能作为**定案**。

## 3. 可复现命令

```bash
# 1. 隔离 PostgreSQL（宿主端口任选空闲；本次用 55491）
docker run -d --name w17bl09-pg -e POSTGRES_DB=keelbase -e POSTGRES_USER=keelbase \
  -e POSTGRES_PASSWORD=keelbase -p 127.0.0.1:55491:5432 postgres:17

# 2. 宿主 worktree 加仅测试侧的演练 bean（自 W52 worktree 复制；未改任何产品文件）
cd D:/Rain6fish/KeelBase4J
git worktree add .claude/worktrees/w17-bl09-1214 -b claude/w17-bl09-1214 main
mkdir -p .claude/worktrees/w17-bl09-1214/keelbase4j-runtime/src/test/java/cn/com/keelbase/drill
cp .claude/worktrees/w17-outbox-1212/keelbase4j-runtime/src/test/java/cn/com/keelbase/drill/DrillD{Application,Config,Controller}.java \
   .claude/worktrees/w17-bl09-1214/keelbase4j-runtime/src/test/java/cn/com/keelbase/drill/
cd .claude/worktrees/w17-bl09-1214
mvn -B -pl keelbase4j-runtime -am test-compile dependency:build-classpath \
  -Dmdep.outputFile=target/cp.txt -Dmdep.includeScope=test -DskipTests

# 3. 子进程 1，inline 模式；W1 窗口就是工具在 saveAndFlush 之后的五秒睡眠
java -cp "keelbase4j-runtime/target/test-classes;keelbase4j-runtime/target/classes;$(cat keelbase4j-runtime/target/cp.txt)" \
  cn.com.keelbase.drill.DrillDApplication --spring.profiles.active=test \
  --spring.datasource.url=jdbc:postgresql://127.0.0.1:55491/keelbase \
  --spring.datasource.username=keelbase --spring.datasource.password=keelbase \
  --spring.datasource.driver-class-name=org.postgresql.Driver \
  --keelbase.audit.terminal.mode=inline --server.port=0

# 4. 另开一个 shell：从子进程日志读回绑定端口（"Tomcat started on port N"），
#    发一次调用，轮询到业务行出现，然后按 Spring 日志里的 PID 杀 JVM
curl -s -X POST "http://127.0.0.1:<port>/api/v1/drill/run?customerId=94100&note=bl09-repro&conversationId=bl09&order=reverse"
docker exec -i w17bl09-pg psql -U keelbase -d keelbase -At -c \
  "select count(*) from follow_ups where customer_id=94100"   # 轮询；到 1 后：
taskkill //F //T //PID <jvm-pid>

# 5. 把写声明做旧到五分钟租约之外，重启子进程，用相反参数序重放
docker exec -i w17bl09-pg psql -U keelbase -d keelbase -At -c \
  "update write_claims set claimed_at = CURRENT_TIMESTAMP - INTERVAL '6 minutes' where tool_name='drill_slow_write'"
curl -s -X POST "http://127.0.0.1:<port>/api/v1/drill/run?customerId=94100&note=bl09-repro&conversationId=bl09-retry&order=forward"

# 6. 检测查询
# D1 W2 检测器
psql -c "select e.id, e.execution_id from side_effects e where e.execution_id is not null and not exists
  (select 1 from ai_audit_logs a where a.execution_id=e.execution_id and a.outcome is distinct from 'attempted')"
# D2 无副作用认领的业务行
psql -c "select f.id from follow_ups f where not exists
  (select 1 from side_effects e where e.result_type='follow_up' and e.result_id=f.id::text)"
# D3 同内容分组
psql -c "select customer_id, note, count(*) from follow_ups group by customer_id, note having count(*) > 1"
# D4 单向连接
psql -c "select f.id business_id, e.id effect_id, e.execution_id, c.status from follow_ups f
  left join side_effects e on e.result_type='follow_up' and e.result_id=f.id::text
  left join write_claims c on c.effect_id=e.id order by f.id"
```

完整驱动（同样的阶段，外加「`side_effects` 不为 0 即中止」的 W1 守卫）见
`D:/Rain6fish/handoff/bl09-evidence-1214/run.sh`。

## 4. 范围与停止条件

- 证据上限：**E3** —— 一次性 PostgreSQL 17.12 上的真实进程死亡（`taskkill /T`，不跑关闭钩子），
  不是生产宿主，也不是验收。
- 实测路径：`keelbase.audit.terminal.mode=inline` 的本地写。同一个 W1 窗口在任何模式下也存在于远端写
  （`writesWithinTransaction() == false`）；该路径本次未测。第 2 档 outbox 路径对本地写关闭了 W1；
  W52 已测（`business=1 effects=1`），本次不重测。
- 对照件是表状态控件（直接插入一行同内容、另一 owner 的数据），不是运行时路径；它的作用是证明候选表征象
  并非重复写独有。
- 停止条件**已触发**：要让重复写可判定，需要业务唯一键或业务事务内的关联行。那是运行时/schema 改动，故未改
  任何代码；本交接件即产出。
- 未验证：时间括号内并发写者的行为；生产规模业务表；`732e3b3` 以外的宿主版本；读面文案（W52 已覆盖）。
