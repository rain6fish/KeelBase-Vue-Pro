# BL-17 — W21 N2 attribution: a cross-session cleanup removed the datastore containers (2026-12-14) / BL-17 —— W21 N2 归因：一次跨会话清理删除了数据存储容器（2026-12-14）

## Verdict

**Attributable.** N2 was not an unexplained Docker event, an engine restart, a `docker prune`, a
container crash, or a defect in `host-up.sh`. It was a **cross-session mistaken cleanup**: another
Claude session on the same machine judged the live W21 replay to be "interrupted", then ran
`docker rm -f w21r-pg w21r-redis`. The command's own success output, at
`2026-12-10T05:10:49.273Z`, names both containers and says `removed`. The two containers were the
replay's own datastore, created by it at `05:03:28Z` / `05:03:34Z`, and the removal landed inside
the replay's build window (`05:10:40Z` ready, `05:10:42Z` Maven start). At the commit under test
(`7045b976e0`) there was no pre-host ownership check, so the build ran to completion without a
database and the failure surfaced eight minutes later as `Connection refused` when the host started.

Date note: the row is filed under "W21 / 2026-12-09" because the replay re-ran a 2026-12-09 session,
but the N2 disappearance happened on **2026-12-10** at `13:10` local (`05:10Z`). That is why
searches keyed to 12-09 found no remover.

Confidence: **high for the remover and the mechanism**; the residual limits in the last section are
about client identity and sub-second ordering, not about whether the removal caused the failure.

## What N2 is, as recorded at the time

N2 is the reading "a datastore container this run created vanished while the jar was building".
It was first observed in run A2 of the second non-author replay (`w21-recheck-1209.md` §A2):

- `w21r-pg` / `w21r-redis` were created by the replay's failed first attempt at
  `2026-12-10T05:03:28.088811335Z` / `2026-12-10T05:03:34.542859318Z` (attempt A died on the cold-init
  race, N1).
- A2 reused them at `05:04:59Z`, finished the datastore load at **`05:10:40Z`**, and started the jar
  build at **`05:10:42Z`** (7 m 38 s, 548,921,785 B).
- Host start at `05:18:28Z` ended at `05:19:18Z` with
  `PSQLException: Connection to 127.0.0.1:39891 refused`; both containers were gone
  (`No such container`).
- No `destroy` / `kill` event for `w21r-*` survived in `docker events`; a duplicate replay session
  (`w21-recheck2`, containers `w21r2-*`) was suspected at the time.

The 2026-12-11 live recheck repeated the reading and explicitly left it unproven
(`w21-live-gates-1211.md` §N2): concurrent container churn on the shared machine was real, but no
retained event named the remover.

## The runs being compared, and a numbering correction

The weekly-plan cell reads "8m11s; isolated re-run PASS; N2 attribution unproven". Those are three
different runs, and the 8m11s figure belongs to the **default-port path**, not to the isolated
recheck:

| Run | When (local UTC+8) | Command / ports | Result |
|---|---|---|---|
| Default path | 2026-12-09 15:27:43 → 15:36:02 | `bash scripts/host-up.sh --gates`, 48191/39871/39872 | **PASS**, `8 m 11 s`, exit 0, four gates 27/48/22/37 |
| Replay A2 | 2026-12-10 13:04:59 → 13:19:18 | isolated 48193/39891/39892, `w21r-*` | **FAIL**, `15 m 04 s`, exit 1: containers removed mid-build |
| Live recheck | 2026-12-11 07:36:37 → 07:57:36 | isolated 48201/39901/39902, `w21lg-*` | **PASS**, `21 m 00 s`, exit 0, four gates 27/48/22/37 |

So the "difference" N2 points at is A2 versus the passing runs: same script, same documented path,
different outcome because a second session deleted A2's datastore. The 12-11 recheck passed because
none of its containers was removed — its own N2 section records `datastore-intact=ok` after an
8 m 56 s build.

## Timeline of the A2 incident (UTC; local = UTC+8)

| Time (UTC) | Event | Evidence |
|---|---|---|
| 05:03:08 | Replay attempt A header; datastore bootstrap starts | `readings.txt` header |
| 05:03:28.088 / 05:03:34.543 | `w21r-pg` / `w21r-redis` created by the replay | `readings.txt` `datastore-created:` |
| 05:03:57 | Attempt A fails on N1 (`database system is shutting down`) | `up.log` |
| 05:04:59 | A2 starts, reuses both containers | `up.log` `pre-existing container(s)` |
| 05:08:52 | A separate session's `docker ps` shows both containers **Up** on 39891/39892 | coordinator transcript `:3303–3304` |
| 05:09:18 / 05:10:26 | It reasons the replay is idle: no state dir, no Maven, no listener | same transcript `:3321`, `:3352` |
| 05:10:27.100 | It writes: the replay "was interrupted"; it will clear the "leftover" containers | same transcript `:3353` |
| 05:10:27.530 | It issues `docker rm -f w21r-pg w21r-redis && echo removed …` | same transcript `:3354` |
| 05:10:40 | Replay logs `datastore ready (w21r-pg:39891/w21r)` | `up.log` |
| 05:10:42 | Replay starts the Maven build | `up.log` |
| 05:10:49.273 | `rm` returns `w21r-pg` / `w21r-redis` / `removed` | same transcript `:3355` |
| 05:18:20 | Jar built (548,921,785 B) | `up.log` |
| 05:18:28 → 05:19:18 | Host starts, then exits: `Connection to 127.0.0.1:39891 refused` | `up.log`; `runA2-container-vanished.log` |
| 05:20:01 / 05:23:53 / 05:24:43 | Replay's event queries find no `w21r-*` lifecycle event | replay transcript `:439`, `:479`, `:490` |

The `rm` window (`05:10:27–05:10:49`) overlaps the replay's ready line (`05:10:40`) and build start
(`05:10:42`). Which of those came first to the sub-second cannot be recovered; attribution does not
depend on it, because either way the containers were gone before the host started.

## Mechanism chain

1. **One Docker daemon, one name space.** Several sessions share the machine's daemon. A container
   created by one session is visible to, and removable by, any other client. Container names are a
   configuration value (`GATES_PG_CONTAINER`), not an ownership token.
2. **At the moment it was inspected, the live run looked idle.** At `05:08:52Z` the other session saw
   `w21r-pg`/`w21r-redis` up, but it then checked the wrong state directory (`target/host-up` while
   the run used `target/host-up-isolated`), found no Maven process because the build had not started,
   and found no listener because the host starts only after the build. Its own notes at `05:09:18Z`
   and `05:10:26Z` record those three absences.
3. **It removed the containers on purpose, believing they were leftovers.** The command and its
   success output are in its transcript: `docker rm -f w21r-pg w21r-redis` →
   `w21r-pg\nw21r-redis\nremoved`. `docker rm -f` prints a name only when it actually removed that
   container, and `&& echo removed` runs only on exit 0, so both containers existed and both were
   removed by this command.
4. **The removal sat in the build window, and the code of the day had no guard.** The datastore was
   ready at `05:10:40Z` and the build started at `05:10:42Z`; the removal completed at `05:10:49Z`.
   At `7045b976e0` there was no `verify_datastore_owned` (added by `da97d59372` on 12-11), and the
   build does not touch the database, so nothing failed until the host tried to connect eight minutes
   later.
5. **The empty event log is retention, not absence of a remover.** The replay's query over
   `05:03–05:20Z` returned only other containers' `exec_die` lines; a lifecycle query filtered to
   `w21r-(pg|redis)` returned nothing. The 12-11 recheck measured a 256-line replay of the daemon's
   ring, and the 12-12 live-deletion run showed the ring can also replay events that predate the
   capture. Under this machine's `exec` churn, the deletion had been evicted before it was queried.
6. **The failure mode matches what the later guard was built for.** The 12-12 deliberate deletion
   during a build produced `kill`/`die`/`destroy` and stopped the run with
   `datastore-gone:w21n2ld-redis` before the host started — the same class of event, now detected
   because the guard exists.

## Evidence positions (all re-read on 2026-12-14)

| What | Where |
|---|---|
| Removal command (tool_use `call_00_vai849nq5vmdra4mqqdg060i`) | `C:\Users\6fish\.claude\projects\D--Rain6fish-KeelBase-Vue-Pro\7428d3d1-c754-4a1a-be3e-770da76060c1.jsonl:3354` (05:10:27.530Z) |
| Removal result `w21r-pg / w21r-redis / removed`, same tool_use id | same file `:3355` (05:10:49.273Z) |
| "Was interrupted / clear the leftovers" wording | same file `:3353`, `:3360`, `:3383` |
| Wrong state dir / no Maven reasoning | same file `:3321`, `:3352` |
| Containers alive on 39891/39892 before removal | same file `:3303–3304` (05:08:52Z) |
| Replay timeline: ready, build, host failure | `D:/Rain6fish/tmp/w21-recheck-1209/target/host-up-isolated/up.log`; `readings.txt`; `D:/Rain6fish/handoff/w21-recheck-1209-evidence/runA2-container-vanished.log` |
| Containers created by the replay (ids/timestamps) | `.../host-up-isolated/readings.txt` (`datastore-created:w21r-pg=2026-12-10T05:03:28.088811335Z`) |
| Replay's empty event queries | replay transcript `1bba8450-dd07-4595-99c0-3acaab52cccd.jsonl:439`, `:479`, `:490` |
| Prior "unproven" statements | `w21-recheck-1209.md` §A2; `w21-live-gates-1211.md` §N2; `w21-third-fix-1210.md` §N2 |
| Teardown scope at the incident commit | `git show 7045b976e0:scripts/host-up.sh`, `down_datastore()`: only `$GATES_PG_CONTAINER` / `$GATES_REDIS_CONTAINER`, no label sweep |
| Ring-retention readings | `w21-n2-live-1211.md` (256-line replay); `w21-n2-live-delete-1212.md` (deletion captured and detected) |

The scan of all 243 project transcripts (`~/.claude/projects/D--Rain6fish-KeelBase-Vue-Pro/*.jsonl`)
found the removal string in three files only: the remover's transcript, the replay's own speculative
thinking ("If the duplicate used `docker rm -f w21r-pg`? No."), and this session's transcript. No
second removal command exists.

## Alternatives ruled out

- **Engine restart / Docker Desktop reset.** A restart leaves container objects behind (possibly
  stopped), not `No such container`. The 12-10 System log around the incident shows a modern-standby
  enter at `12:55:50` and exit at `12:58:12` local (before the replay's first run at `13:03`) plus an
  IsolatedUserMode start/stop at `12:58:19`; it shows no Docker or VM service stop/start, a Service
  Control Manager 7045 record installs the Docker Desktop Service at `18:26` local, and the nearest
  Hyper-V VmSwitch records are `19:48–20:32` local — all hours later.
- **`docker prune`.** Prune removes stopped containers; both were `Up` at `05:08:52Z`, and a direct
  `rm -f` record exists.
- **Container crash / OOM.** That leaves an exited container object; `docker ps -a` later showed none.
- **`host-up.sh` / `bootstrap-gates-datastore.sh` teardown.** At `7045b976e0` both remove only the
  exact names configured for that run; neither sweeps by label or wildcard. A session using other
  names cannot remove `w21r-*` through them.
- **The duplicate replay session `w21-recheck2`.** It uses `w21r2-*`, and it was started after the
  removal (the remover announced and started it at `05:11:18Z`). The replay's 05:23Z suspicion
  pointed at the wrong session.
- **The replay's own teardown.** Its `readings.txt` has no `down=` line, and its `up.log` shows the
  build and host start still ahead at the removal time.

## Reproduction procedure (mechanism-level, not run again here)

To reproduce the causal chain without relying on the 12-10 transcripts:

1. On a machine where no other session is working, choose a fully isolated stack: unique
   `HOST_PORT`, `GATES_PG_PORT`, `GATES_REDIS_PORT`, `GATES_PG_CONTAINER`, `GATES_REDIS_CONTAINER`,
   `GATES_DB`, and a unique `HOST_UP_STATE`.
2. Start `bash scripts/host-up.sh --rebuild` (no cache, so the build window is minutes long).
3. Wait for `datastore ready`, then for the `jar: mvn …` line.
4. From a second shell, run `docker rm -f <pg-container> <redis-container>`.
5. On current code, the run must stop before the host starts, record
   `datastore-gone:<container>` in `readings.txt`, and write `$STATE/datastore-loss.txt`. On code at
   `7045b976e0` (the incident commit), the build finishes and the host exits with
   `Connection refused`, which is the A2 symptom.

Do not run step 4 on a shared daemon while other sessions have live stacks: it reproduces the exact
hazard for them. This session did not run the procedure because the direct records above already
close the chain, and the 12-12 run already exercised the removal-to-detection half on fixed code.

## Residual limits

- Docker does not record which client sent a DELETE. The remover's identity comes from its own
  transcript (the command plus a success output naming both containers), not from the daemon. The
  containers' creation timestamps match the replay's own record, so this is direct causal evidence,
  not a clock coincidence.
- The sub-second ordering of the `rm` against the replay's "datastore ready" line cannot be pinned.
  The command window is `05:10:27–05:10:49Z` and overlaps ready `05:10:40Z` and build start
  `05:10:42Z`. Either ordering produces the same outcome.
- The event-buffer retention is established as a mechanism and measured on 12-11/12-12; the exact
  number of events retained at `05:20Z` on 12-10 is not recoverable.
- The 12-09 default run's `8 m 11 s` is not a reading of the isolated replay; the isolated recheck on
  12-11 took `21 m 00 s`. The weekly-plan cell compresses three runs into one line.

## BL-17 closing note

BL-17's acceptance criterion — a phenomenon-to-mechanism chain, or a written statement that the
evidence cannot attribute it and what is missing — is met by the chain above. BL-17 can be closed as
**attributed**. No source file, commit, branch or push was touched by this session; the deliverable is
this handoff file. The claim row in `KeelBase-Private/notes/backlog.md` already records the BL-17
claim by an AI sub-session on 2026-12-14.

---

## 结论

**可归因。** N2 不是无法解释的 Docker 事件、不是引擎重启、不是 `docker prune`、不是容器崩溃，也不是
`host-up.sh` 的缺陷，而是**跨会话误清理**：同机另一个 Claude 会话把正在运行的 W21 复读判定为「已中断」，
执行了 `docker rm -f w21r-pg w21r-redis`。这条命令自己的成功回执在
`2026-12-10T05:10:49.273Z` 点名两个容器并输出 `removed`。两个容器正是复读自己创建的数据存储
（`05:03:28Z` / `05:03:34Z`），删除落在复读的构建窗口内（`05:10:40Z` 灌库完成、`05:10:42Z` Maven 开工）。
事发提交（`7045b976e0`）还没有起宿主前的容器归属复核，于是构建在没有数据库的情况下跑完，八分钟后起宿主时
才以 `Connection refused` 暴露。

日期说明：本项挂在「W21 / 2026-12-09」名下，是因为这轮复读重跑的是 2026-12-09 的会话；N2 消失本身发生在
**2026-12-10** 本地 `13:10`（`05:10Z`）。这也是此前按 12-09 检索找不到删除者的原因。

置信度：**删除者与机制为高置信**；末节的残留限制只涉及客户端身份与亚秒级先后，不涉及「删除是否导致失败」。

## N2 当时记录的现象

N2 是「本轮创建的数据存储容器在 jar 构建期间消失」这一读数，首次出现在第二轮非作者复读的 A2 轮
（`w21-recheck-1209.md` §A2）：

- `w21r-pg` / `w21r-redis` 由复读第一次尝试于 `2026-12-10T05:03:28.088811335Z` /
  `2026-12-10T05:03:34.542859318Z` 创建（A 轮因冷启动竞态 N1 失败）。
- A2 于 `05:04:59Z` 复用它们，**`05:10:40Z`** 灌库完成，**`05:10:42Z`** 开始构建 jar
  （7 分 38 秒，548,921,785 字节）。
- `05:18:28Z` 起宿主，`05:19:18Z` 以
  `PSQLException: Connection to 127.0.0.1:39891 refused` 退出；两个容器均不存在
  （`No such container`）。
- `docker events` 中没有留存 `w21r-*` 的 `destroy` / `kill`；当时怀疑的是并行的重复复读会话
  （`w21-recheck2`，容器 `w21r2-*`）。

2026-12-11 的活宿主复验重现了该读数，并明确记为未证实（`w21-live-gates-1211.md` §N2）：共享机器上的
并发容器起落是真实的，但没有留存事件能指认删除者。

## 被比较的几轮运行，以及一处编号更正

周计划那一格写的是「8m11s；隔离栈复跑 PASS；N2 归因未证」。这是三轮不同的运行，且 8m11s 属于**默认端口
路径**，不是隔离栈复验：

| 运行 | 时间（本地 UTC+8） | 命令 / 端口 | 结果 |
|---|---|---|---|
| 默认路径 | 2026-12-09 15:27:43 → 15:36:02 | `bash scripts/host-up.sh --gates`，48191/39871/39872 | **PASS**，`8 分 11 秒`，exit 0，四门 27/48/22/37 |
| 复读 A2 | 2026-12-10 13:04:59 → 13:19:18 | 隔离 48193/39891/39892，`w21r-*` | **FAIL**，`15 分 04 秒`，exit 1：构建期容器被删 |
| 活宿主复验 | 2026-12-11 07:36:37 → 07:57:36 | 隔离 48201/39901/39902，`w21lg-*` | **PASS**，`21 分 00 秒`，exit 0，四门 27/48/22/37 |

故 N2 所指的「差异」是 A2 与通过轮之间的差异：同一个脚本、同一条文档路径，结果不同，是因为另一个会话删掉了
A2 的数据存储。12-11 那轮通过，是因为没有容器被删——它自己的 N2 节在 8 分 56 秒构建之后记录
`datastore-intact=ok`。

## A2 事件时间线（UTC；本地 = UTC+8）

| 时间（UTC） | 事件 | 证据 |
|---|---|---|
| 05:03:08 | 复读 A 轮头部；灌库开始 | `readings.txt` 头部 |
| 05:03:28.088 / 05:03:34.543 | 复读创建 `w21r-pg` / `w21r-redis` | `readings.txt` `datastore-created:` |
| 05:03:57 | A 轮因 N1 失败（`database system is shutting down`） | `up.log` |
| 05:04:59 | A2 开始，复用两个容器 | `up.log` `pre-existing container(s)` |
| 05:08:52 | 另一个会话的 `docker ps` 看到两个容器在 39891/39892 上 **Up** | 协调会话转录 `:3303–3304` |
| 05:09:18 / 05:10:26 | 它推断复读处于空闲：无状态目录、无 Maven、无监听 | 同转录 `:3321`、`:3352` |
| 05:10:27.100 | 它写下：复读「被中断」，先清掉「遗留」容器 | 同转录 `:3353` |
| 05:10:27.530 | 它发出 `docker rm -f w21r-pg w21r-redis && echo removed …` | 同转录 `:3354` |
| 05:10:40 | 复读记 `datastore ready (w21r-pg:39891/w21r)` | `up.log` |
| 05:10:42 | 复读开始 Maven 构建 | `up.log` |
| 05:10:49.273 | `rm` 返回 `w21r-pg` / `w21r-redis` / `removed` | 同转录 `:3355` |
| 05:18:20 | jar 构建完成（548,921,785 字节） | `up.log` |
| 05:18:28 → 05:19:18 | 起宿主后退出：`Connection to 127.0.0.1:39891 refused` | `up.log`；`runA2-container-vanished.log` |
| 05:20:01 / 05:23:53 / 05:24:43 | 复读的事件查询找不到 `w21r-*` 生命周期事件 | 复读转录 `:439`、`:479`、`:490` |

`rm` 的窗口（`05:10:27–05:10:49`）与复读的灌库完成（`05:10:40`）、构建开工（`05:10:42`）重叠。三者亚秒级的
先后已无法还原；归因不依赖它，因为无论哪种先后，容器都在宿主启动前已经没了。

## 机制链

1. **同一个 Docker 守护进程、同一套名字空间。** 多会话共用本机 daemon。一个会话创建的容器，对任何其它客户端
   都可见、可删。容器名是一个配置值（`GATES_PG_CONTAINER`），不是归属凭证。
2. **被检查的那一刻，活着的复读看起来像空闲。** `05:08:52Z` 另一个会话看到 `w21r-pg`/`w21r-redis` 在跑，
   但它随后查错了状态目录（查 `target/host-up`，本轮用 `target/host-up-isolated`），没找到 Maven 进程
   （构建尚未开始），也没找到监听（宿主在构建之后才起）。它 `05:09:18Z`、`05:10:26Z` 的笔记把这三项缺席
   都写了下来。
3. **它有意删除了容器，认为是遗留物。** 命令与成功回执都在它的转录里：`docker rm -f w21r-pg w21r-redis`
   → `w21r-pg\nw21r-redis\nremoved`。`docker rm -f` 只有真的删掉容器才会打印其名字，`&& echo removed`
   也只在 exit 0 时执行——故两个容器确实存在，且都被这条命令删除。
4. **删除落在构建窗口，而当时的代码没有这道保护。** 灌库 `05:10:40Z` 完成，构建 `05:10:42Z` 开工，删除
   `05:10:49Z` 完成。`7045b976e0` 上还没有 `verify_datastore_owned`（12-11 由 `da97d59372` 加入），
   而构建本身不碰数据库，故直到八分钟后宿主连接时才暴露。
5. **事件为空是「保留窗口」的结果，不是「没有删除者」。** 复读在 `05:03–05:20Z` 的查询只返回别容器的
   `exec_die`；按 `w21r-(pg|redis)` 过滤的生命周期查询为空。12-11 复验实测事件回放为 256 行，12-12 的
   现场删除也证明环形缓冲会回放早于采集启动的事件。在本机 `exec` churn 下，这次删除在被查询之前已被挤出。
6. **失败模式与后来加入的保护所针对的完全一致。** 12-12 在构建期故意删除容器，采到了
   `kill`/`die`/`destroy`，脚本在起宿主前以 `datastore-gone:w21n2ld-redis` 停下——同一类事件，因为有了
   复核才被检出。

## 证据位置（均于 2026-12-14 重读）

| 内容 | 位置 |
|---|---|
| 删除命令（tool_use `call_00_vai849nq5vmdra4mqqdg060i`） | `C:\Users\6fish\.claude\projects\D--Rain6fish-KeelBase-Vue-Pro\7428d3d1-c754-4a1a-be3e-770da76060c1.jsonl:3354`（05:10:27.530Z） |
| 删除回执 `w21r-pg / w21r-redis / removed`，tool_use id 相同 | 同文件 `:3355`（05:10:49.273Z） |
| 「被中断 / 清掉遗留」措辞 | 同文件 `:3353`、`:3360`、`:3383` |
| 查错状态目录 / 无 Maven 的推理 | 同文件 `:3321`、`:3352` |
| 删除前容器在 39891/39892 上存活 | 同文件 `:3303–3304`（05:08:52Z） |
| 复读时间线：灌库、构建、宿主失败 | `D:/Rain6fish/tmp/w21-recheck-1209/target/host-up-isolated/up.log`；`readings.txt`；`D:/Rain6fish/handoff/w21-recheck-1209-evidence/runA2-container-vanished.log` |
| 复读创建的容器（id / 时间戳） | `.../host-up-isolated/readings.txt`（`datastore-created:w21r-pg=2026-12-10T05:03:28.088811335Z`） |
| 复读的空事件查询 | 复读转录 `1bba8450-dd07-4595-99c0-3acaab52cccd.jsonl:439`、`:479`、`:490` |
| 此前「未证实」的表述 | `w21-recheck-1209.md` §A2；`w21-live-gates-1211.md` §N2；`w21-third-fix-1210.md` §N2 |
| 事发提交的收尾范围 | `git show 7045b976e0:scripts/host-up.sh` 的 `down_datastore()`：只删 `$GATES_PG_CONTAINER` / `$GATES_REDIS_CONTAINER`，不按标签扫 |
| 环形缓冲读数 | `w21-n2-live-1211.md`（256 行回放）；`w21-n2-live-delete-1212.md`（删除被采集并检出） |

对全部 243 份项目转录（`~/.claude/projects/D--Rain6fish-KeelBase-Vue-Pro/*.jsonl`）的扫描只在三份文件里
命中该删除串：删除者的转录、复读自己的推测（"If the duplicate used `docker rm -f w21r-pg`? No."）以及
本会话的转录。不存在第二条删除命令。

## 排除的替代解释

- **引擎重启 / Docker Desktop 重置。** 重启会留下容器对象（可能停着），不会是 `No such container`。
  12-10 事发前后的 System 日志只有本地 `12:55:50` 进入、`12:58:12` 退出新型待机（早于复读首轮
  `13:03`），以及 `12:58:19` 的 IsolatedUserMode 启停；没有 Docker 或 VM 服务的停止/启动；
  Service Control Manager 7045 记录显示 Docker Desktop Service 于本地 `18:26` 安装，最近的
  Hyper-V VmSwitch 记录在本地 `19:48–20:32`，均晚数小时。
- **`docker prune`。** prune 只删已停止的容器；这两个在 `05:08:52Z` 仍是 `Up`，且存在直接的 `rm -f` 记录。
- **容器崩溃 / OOM。** 那会留下已退出的容器对象；事后 `docker ps -a` 里没有。
- **`host-up.sh` / `bootstrap-gates-datastore.sh` 收尾。** 在 `7045b976e0` 上两者都只删本轮配置的具名
  容器，不按标签或通配扫。用别的名字的会话无法通过它们删掉 `w21r-*`。
- **重复复读会话 `w21-recheck2`。** 它用 `w21r2-*`，且在删除之后才启动（删除者于 `05:11:18Z` 宣布并
  拉起它）。复读在 05:23Z 的怀疑指错了对象。
- **复读自己的收尾。** 它的 `readings.txt` 没有 `down=` 行，`up.log` 在删除时刻仍处于构建与宿主启动之前。

## 复现步骤（机制层，本次未再跑）

要独立复现这条因果链（不依赖 12-10 的转录）：

1. 在无其它会话干活的机器上，选一套完全隔离的栈：唯一的 `HOST_PORT`、`GATES_PG_PORT`、
   `GATES_REDIS_PORT`、`GATES_PG_CONTAINER`、`GATES_REDIS_CONTAINER`、`GATES_DB`，以及唯一的
   `HOST_UP_STATE`。
2. 跑 `bash scripts/host-up.sh --rebuild`（无缓存，让构建窗口足够长）。
3. 等到 `datastore ready`，再等到 `jar: mvn …` 行。
4. 在另一个 shell 执行 `docker rm -f <pg 容器> <redis 容器>`。
5. 在当前代码上，运行必须在起宿主前停下，`readings.txt` 记 `datastore-gone:<容器>`，并写出
   `$STATE/datastore-loss.txt`。在 `7045b976e0`（事发提交）上，构建会跑完，宿主以
   `Connection refused` 退出——即 A2 症状。

不要在共享 daemon 上、在别的会话有活栈时执行第 4 步：那会把同一个风险复刻给它们。本会话没有再跑该流程，
因为上面的直接记录已经闭合了链条，且 12-12 那次已就「删除 → 检出」这半段在修复后的代码上做过实测。

## 残留限制

- Docker 不记录 DELETE 是哪个客户端发的。删除者身份来自它自己的转录（命令加上点名两个容器的成功输出），
  不是来自 daemon。容器的创建时间与复读自己的记录完全对上，故这是直接因果证据，不是时钟巧合。
- `rm` 与复读「灌库完成」那一行的亚秒先后无法钉死。命令窗口是 `05:10:27–05:10:49Z`，与灌库 `05:10:40Z`、
  构建开工 `05:10:42Z` 重叠。两种先后产生同样的结果。
- 事件缓冲保留已作为机制成立，并在 12-11 / 12-12 量过；12-10 `05:20Z` 当时究竟保留多少条，不可还原。
- 12-09 默认路径的 `8 分 11 秒` 不是隔离复读的读数；12-11 隔离复验用了 `21 分 00 秒`。周计划那一格把三轮
  运行压缩成了一行。

## BL-17 收口说明

BL-17 的验收判据——「给出「现象 → 机制」链条，或写明现有证据无法归因及缺什么证据」——已由上述链条满足。
BL-17 可按**已归因**关闭。本会话未改任何源码、未提交、未切分支、未推送；产出即本交接件。
`KeelBase-Private/notes/backlog.md` 的取用记录已记有 2026-12-14 由 AI 子会话认领 BL-17。
