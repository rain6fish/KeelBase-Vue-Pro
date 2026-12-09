# Main post-merge regression — 2026-12-09

Status: **mergeable** for the surface exercised here; no integration regression observed. Nothing was
pushed and `main` was not changed. This run changed no product code.

## English

### Baseline

| Item | Value |
| --- | --- |
| Worktree | `D:\Rain6fish\KeelBase-Vue-Pro\.claude\worktrees\main-regression-83fd7e` |
| Branch | `claude/main-regression-83fd7e` (the worktree name the environment created; the brief's `main-regression` is this branch) |
| `git rev-parse HEAD` | `08ebc0eff28e8586f36581610ead33208de8b1fe` |
| `git rev-parse origin/main` | `0fdfc9093d7ec986db353b7b74a38792cccae5cc` |
| `git rev-list --left-right --count main...origin/main` | `35	0` — **35 ahead / 0 behind**, not 33 |
| Working tree at start | clean (`dirty=0`) |

The brief said 33 commits; the recount on this tip is **35**. The extra two are the later
`host-up.sh` / comment-reorder merges on top of the W20/W23/MCP merges.

### Scope of the 35 commits (non-handoff files)

`README.md`, `README.zh-CN.md`, `keelbase-docs/HOST-UP.md`, `keelbase-docs/HOST-UP.zh-CN.md`,
`keelbase-docs/KEELBASE-AUDIT-TRANSACTION.md`, `keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs`,
`scripts/host-up.sh`, `scripts/run-negative-business-state-scenarios.mjs`,
`scripts/run-one-employee-day-scenarios.mjs`, `scripts/yd42-six-questions.test.mjs`,
`yudao-module-ai/.../SecurityConfiguration.java`, and seven `yudao-server` files under
`cn/iocoder/yudao/server/keelbase/` (MCP auth gate, its web config, the MCP governance declaration
guard, and their tests). The rest is `handoff/`.

### Environment

- Windows 11, Git Bash; Node **v24.22.2**; Docker **29.10.1**; JDK **Temurin 25**
  (`JAVA_HOME=D:\Develop\jdk-25` via `scripts/jdk25.sh`).
- Dedicated stack with shifted ports: host `48361`, PostgreSQL `mr-pg:39961`, Redis `mr-redis:39962`,
  database `mainreg` (ports chosen free; other sessions' stacks were not touched).
- Jar rebuilt from the current checkout by `host-up.sh --rebuild`: `mvn -pl yudao-server -am package`
  with tests skipped, `jar-build=0`, jar **548,899,863 bytes**.
- Runtime pin byte check: **published** (`runtime-bytes=published`, not skipped).
- Raw readings: `target/host-up/readings.txt`.

### Commands, readings and exit codes

| # | Gate / command | Reading | Exit |
| --- | --- | --- | --- |
| 1 | `node --test scripts/*.test.mjs` | `tests 472 / pass 472 / fail 0 / skipped 0`, 89.7 s | 0 |
| 2 | Pure-Node static gates (12) | all green (list below) | 0 each |
| 3 | `bash scripts/host-up.sh --rebuild --gates` | health 200 after 114 s; four gates green | 0 |
| 3a | `run-generated-module-scenarios.mjs` | 27 ok / 0 failed | 0 |
| 3b | `run-crm-customer-scenarios.mjs` | 48 ok / 0 failed | 0 |
| 3c | `run-bpm-oa-leave-scenarios.mjs` | 22 ok / 0 failed | 0 |
| 3d | `run-fms-voucher-scenarios.mjs` | 37 ok / 0 failed | 0 |
| 4 | `run-one-employee-day-scenarios.mjs` | pass 89 / fail 0 / skip 8 | 0 |
| 5 | `run-negative-business-state-scenarios.mjs` (W20) | pass 45 / fail 0 / unmet 0 | 0 |
| 6 | `run-mobile-bff-scenarios.mjs` | 82 passed / 0 failed | 0 |
| 7 | `run-audit-two-cases-scenarios.mjs` | 87 ok / 0 failed | 0 |
| 8 | `mvn -pl yudao-server -am test -Dtest='cn.iocoder.yudao.server.keelbase.*Test'` | Tests run **696**, Failures **0**, Errors **0**, Skipped **0**, BUILD SUCCESS | 0 |

Static gates (all exit 0): `check-path-refs`, `check-sql-aliases`, `check-ungoverned-tool-beans`,
`check-governance-registry`, `check-governance-coverage --require-full`, `check-exempt-claims`,
`check-console-pages`, `check-identity-matrix`, `check-family-block`, `check-admin-credential`,
`check-trigger-uniqueness`, `check-seed-list`.

The 8 skips in the one-employee gate are declared client-side/BFF/P0-N items (`SKIP`, `UNRUN`,
`DECLARED-BY-DESIGN`); none is a failed assertion. Its closing line
`note 收尾走了退出路径（本进程在此之前已经出错）` is printed by the script's `process.on('exit')`
handler on every exit, including a clean one; the summary is `pass=89 fail=0`.

### Failures

**None.** No assertion failed and no gate was blocked by an environment problem. There is therefore
no "code failure vs. environment undecided" split to report for this run.

### Not run

- The full `scripts/run-all-scenarios.sh` (32 discovered gates). This run used the W12 four-gate
  recipe plus four merged-area supplemental gates instead.
- `run-mcp-governance-scenarios.mjs`: needs a host started with a real model key; `host-up.sh` starts
  the host without one, so it was not attempted.
- `check-rendered-copy` / `check-rendered-components`: no UI checkout at
  `target/yudao-ui-admin-vue3` (or `KEELBASE_YUDAO_UI`).
- The bare ai1-knowledge gates: no embedding provider/model configured.
- Any CI run on these commits: they were never pushed, and no `gh` run was made.
- The remaining scenario gates outside the targeted set (CRM read/write surface beyond
  `crm-customer`, FMS read seams, BPM task/process/copy, tenant, revoke, bypass audit, assistant
  drawer, PMS, model loop, ai1 CRM/tenant-b).

### Cleanup

Host stopped; `mr-pg` / `mr-redis` removed; the two anonymous volumes they created were removed.
Ports `48361`, `39961`, `39962` are free; no `mr-*` container remains. Other sessions' containers and
volumes were left untouched.

### Conclusion

**Mergeable** on the exercised surface: script tests, static gates, the four W12 real-stack gates,
four merged-area supplemental gates and the 696-test Java governance package are all green. The
unrun items above bound the claim; in particular the full 32-gate suite, UI-render gates and the real
model path were not exercised here.

### Logs

- `target/host-up/readings.txt` — baseline, jar build, health, four-gate summaries.
- `target/host-up/jar.log`, `datastore.log`, `server.log`, `run-*-scenarios.log`.
- `target/host-up/supplemental/` — node tests, static gates, one-employee, W20, mobile BFF, audit
  two-cases and the Java governance test log.

## 中文

### 基线

| 项 | 值 |
| --- | --- |
| worktree | `D:\Rain6fish\KeelBase-Vue-Pro\.claude\worktrees\main-regression-83fd7e` |
| 分支 | `claude/main-regression-83fd7e`（环境创建的实际分支名，即任务所说 `main-regression`） |
| `git rev-parse HEAD` | `08ebc0eff28e8586f36581610ead33208de8b1fe` |
| `git rev-parse origin/main` | `0fdfc9093d7ec986db353b7b74a38792cccae5cc` |
| `git rev-list --left-right --count main...origin/main` | `35	0` —— **领先 35 笔、落后 0 笔**，不是 33 |
| 起始工作区 | 干净（`dirty=0`） |

任务说明写的是 33 笔；在当前 tip 上重数是 **35 笔**。多出的两笔是最新的 `host-up.sh` 与注释重排
合并，落在 W20/W23/MCP 那几笔之上。

### 35 笔提交的改动范围（不含 handoff）

`README.md`、`README.zh-CN.md`、`keelbase-docs/HOST-UP.md`、`keelbase-docs/HOST-UP.zh-CN.md`、
`keelbase-docs/KEELBASE-AUDIT-TRANSACTION.md`、`keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs`、
`scripts/host-up.sh`、`scripts/run-negative-business-state-scenarios.mjs`、
`scripts/run-one-employee-day-scenarios.mjs`、`scripts/yd42-six-questions.test.mjs`、
`yudao-module-ai/.../SecurityConfiguration.java`，以及 `yudao-server` 下
`cn/iocoder/yudao/server/keelbase/` 的七个文件（MCP 认证闸、其 Web 配置、MCP 治理声明守卫及其测试）。
其余全在 `handoff/`。

### 环境

- Windows 11、Git Bash；Node **v24.22.2**；Docker **29.10.1**；JDK **Temurin 25**
  （经 `scripts/jdk25.sh`，`JAVA_HOME=D:\Develop\jdk-25`）。
- 独立栈、端口错开：宿主 `48361`，PostgreSQL `mr-pg:39961`，Redis `mr-redis:39962`，库 `mainreg`
  （端口均为空闲段；未触碰其它会话的栈）。
- `host-up.sh --rebuild` 自当前检出重建 jar：`mvn -pl yudao-server -am package`（跳过测试），
  `jar-build=0`，jar **548,899,863 字节**。
- 运行时字节核对：**published**（`runtime-bytes=published`，未走跳过开关）。
- 原始读数：`target/host-up/readings.txt`。

### 命令、读数与退出码

| # | 门 / 命令 | 读数 | 退出码 |
| --- | --- | --- | --- |
| 1 | `node --test scripts/*.test.mjs` | `tests 472 / pass 472 / fail 0 / skipped 0`，89.7 秒 | 0 |
| 2 | 纯 Node 静态门（12 道） | 全绿（名单见下） | 各 0 |
| 3 | `bash scripts/host-up.sh --rebuild --gates` | 114 秒后健康 200；四门全绿 | 0 |
| 3a | `run-generated-module-scenarios.mjs` | 27 ok / 0 failed | 0 |
| 3b | `run-crm-customer-scenarios.mjs` | 48 ok / 0 failed | 0 |
| 3c | `run-bpm-oa-leave-scenarios.mjs` | 22 ok / 0 failed | 0 |
| 3d | `run-fms-voucher-scenarios.mjs` | 37 ok / 0 failed | 0 |
| 4 | `run-one-employee-day-scenarios.mjs` | pass 89 / fail 0 / skip 8 | 0 |
| 5 | `run-negative-business-state-scenarios.mjs`（W20） | pass 45 / fail 0 / unmet 0 | 0 |
| 6 | `run-mobile-bff-scenarios.mjs` | 82 passed / 0 failed | 0 |
| 7 | `run-audit-two-cases-scenarios.mjs` | 87 ok / 0 failed | 0 |
| 8 | `mvn -pl yudao-server -am test -Dtest='cn.iocoder.yudao.server.keelbase.*Test'` | Tests run **696**、Failures **0**、Errors **0**、Skipped **0**，BUILD SUCCESS | 0 |

静态门（均 exit 0）：`check-path-refs`、`check-sql-aliases`、`check-ungoverned-tool-beans`、
`check-governance-registry`、`check-governance-coverage --require-full`、`check-exempt-claims`、
`check-console-pages`、`check-identity-matrix`、`check-family-block`、`check-admin-credential`、
`check-trigger-uniqueness`、`check-seed-list`。

one-employee 的 8 个 skip 都是声明过的客户端 / BFF / P0-N 项（`SKIP`、`UNRUN`、
`DECLARED-BY-DESIGN`），没有一条是断言失败。它末尾那句
`note 收尾走了退出路径（本进程在此之前已经出错）` 是脚本 `process.on('exit')` 在任何退出（含正常
退出）都会打印的提示；汇总读数是 `pass=89 fail=0`。

### 失败项

**无。** 没有断言失败，也没有门因环境问题被卡住；因此本轮不存在「代码失败 / 环境未决」需要区分。

### 未跑项

- 完整 `scripts/run-all-scenarios.sh`（发现 32 道门）：本轮改用 W12 四门配方 + 四道合并面补充门。
- `run-mcp-governance-scenarios.mjs`：要一个带真模型 key 起的宿主；`host-up.sh` 起栈时不传 key，
  故未尝试。
- `check-rendered-copy` / `check-rendered-components`：`target/yudao-ui-admin-vue3`（或
  `KEELBASE_YUDAO_UI`）没有界面检出。
- ai1-knowledge 裸门：没有配置嵌入 provider/model。
- 这批提交的 CI：未推送，也未用 `gh` 触发运行。
- 目标集合之外的其余场景门（`crm-customer` 之外的 CRM 面、FMS 读接缝、BPM task/process/copy、
  tenant、revoke、旁路审计、助手抽屉、PMS、模型回路、ai1 CRM/tenant-b）。

### 收尾

宿主已停；`mr-pg` / `mr-redis` 已删，其创建的两个匿名卷已删。端口 `48361`、`39961`、`39962`
均空闲，无 `mr-*` 容器残留；其它会话的容器与卷未动。

### 结论

就已跑范围而言**可合并**：脚本层测试、静态门、W12 四道真栈门、四道合并面补充门与 696 条 Java
治理测试全绿。上述未跑项限定了这一结论的边界，尤其是完整 32 门套件、界面渲染门与真模型路径
本轮未覆盖。

### 日志

- `target/host-up/readings.txt` —— 基线、jar 构建、健康、四门汇总。
- `target/host-up/jar.log`、`datastore.log`、`server.log`、`run-*-scenarios.log`。
- `target/host-up/supplemental/` —— 脚本测试、静态门、one-employee、W20、mobile BFF、
  audit two-cases 与 Java 治理测试日志。
