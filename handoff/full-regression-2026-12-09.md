# Full post-merge regression — 2026-12-09

Status: **no product-code regression attributable to this tree on the exercised surface.** The full
scenario suite, the two UI render gates and the real model path were run. No source file was changed;
nothing was pushed and `main` was not touched.

## English

### Baseline

| Item | Value |
| --- | --- |
| Worktree | `D:\Rain6fish\KeelBase-Vue-Pro\.claude\worktrees\full-regression-29ecfe` |
| Branch | `claude/full-regression-29ecfe` (the worktree name the environment created; the brief's `full-regression` is this branch) |
| `git rev-parse HEAD` | `22ebcdde3a32702f61eb7cd7450875535f0a2bbc` |
| `git rev-parse origin/main` | `0fdfc9093d7ec986db353b7b74a38792cccae5cc` |
| `git rev-list --left-right --count HEAD...origin/main` | `39	0` — **39 ahead / 0 behind** |
| Working tree at start | clean (`dirty=0`) |

The previous post-merge record (`handoff/main-regression-2026-12-09.md`) sat at `08ebc0eff2`; the four
commits since then are merges of that record, the MCP streamable-gate probe and their handoffs. The only
tree difference between `08ebc0eff2..HEAD` is `handoff/` (two files, +470 lines), so the earlier static,
scenario and Java readings still describe the same product tree; everything below was re-run anyway.

### Environment

- Windows 11, Git Bash; Node **v24.22.2**; Docker **29.10.1**; JDK **Temurin 25**
  (`JAVA_HOME=D:\Develop\jdk-25` via `scripts/jdk25.sh`).
- Dedicated stack on shifted ports: host `48371`, PostgreSQL `fr-pg:39971`, Redis `fr-redis:39972`,
  database `fullreg`. Other sessions' stacks were not touched.
- Jar rebuilt from this checkout by `host-up.sh --rebuild`: `jar-build=0`, jar **548,899,863 bytes**.
- Runtime pin byte check: **published** (`runtime-bytes=published`).
- Model key: `D:\Rain6fish\.secrets\spring-ai.env` exists (DeepSeek provider). It was sourced into the
  key-enabled host only; its value is never printed here.

### Commands, readings and exit codes

| # | Gate / command | Reading | Exit |
| --- | --- | --- | --- |
| 1 | `node --test scripts/*.test.mjs` | `tests 472 / pass 472 / fail 0 / skipped 0`, 139.0 s | 0 |
| 2 | 12 pure-Node static gates | all green (list below) | 0 each |
| 3 | `bash scripts/run-all-scenarios.sh` on the deterministic host | **43 passed / 3 failed / 3 skipped** (49 gates, 10 m 25 s) | 1 |
| 3a | the same three failures, in their required host mode | all green: bpm-task 43/0 (standalone rerun), ai1-crm 9/0 and assistant-drawer 28/0 (model host) | 0 each |
| 3b | the three skips, with their prerequisites supplied | model-loop 12/0 (model host), ai1-knowledge 13/0 and ai1-tenant-b 31/0 (committed embedding stub) | 0 each |
| 4 | `bash scripts/build-host-ui.sh` | vite build `✓ built in 4m 23s` (9042 modules); skin check `SKIN CHECK PASS (skin: harbor)` | 0 |
| 4a | `node scripts/check-rendered-copy.mjs <ui>` | 2922 locale messages / 2 locale files; 73 `.vue` templates / 1727 expressions; **0 rendered line carries `**` or a backtick** | 0 |
| 4b | `node scripts/check-rendered-components.mjs <ui>` | 142 mounted template renderings (73 files × 2 locales); 20 render no text under stubs; **0 mounted render carries a marker** | 0 |
| 5 | `mvn -pl yudao-server -am test -Dtest='cn.iocoder.yudao.server.keelbase.*Test' -Dsurefire.failIfNoSpecifiedTests=false` | Tests run **696**, Failures **0**, Errors **0**, Skipped **0**, BUILD SUCCESS | 0 |
| 6 | key-enabled host (`KEELBASE_MODEL_API_KEY` from the secret file) | full suite on this host: 29 passed / 18 failed / 2 skipped | 1 |
| 6a | the real-model gates on that host | `run-model-loop-scenarios` 12 ok / 0 failed; `run-mcp-governance-scenarios` 14 ok / 0 failed; `run-ai1-crm-scenarios` 9 ok / 0 failed; `run-assistant-drawer-scenarios` 28 ok / 0 failed | 0 each |

Static gates (all exit 0): `check-path-refs`, `check-sql-aliases`, `check-ungoverned-tool-beans`,
`check-governance-registry`, `check-governance-coverage --require-full`, `check-exempt-claims`,
`check-console-pages`, `check-identity-matrix`, `check-family-block`, `check-admin-credential`,
`check-trigger-uniqueness`, `check-seed-list`.

**Gate count.** The brief and the previous record say "32 discovered gates"; `run-all-scenarios.sh`
discovers **49** at this tip (`--list` prints 49). This run executed all 49. The wrapper's gate count grew
because it discovers new `run-*-scenarios.mjs` files alphabetically; nothing was excluded here.

### Failure attribution

No failure is a product-code defect. Three classes were observed:

1. **Host-mode split (environment / configuration).** The suite drives one host at a time, but its gates
   fall into two host modes. On the model-enabled host, 18 gates fail because they assert the
   deterministic planner and verbatim reply text (`provider 是确定性规划器 — expected [deterministic], got
   [spring-ai]`, plus copy-diff assertions). The same 18 pass on the deterministic host. Conversely
   `run-ai1-crm` (6/3) and `run-assistant-drawer` (20/7) fail on the deterministic host and pass on the
   model host (9/0, 28/0). Neither of these two gates self-skips when the model path is off; that is a
   gate-contract gap worth fixing, not a product defect.
2. **One transient client failure.** `run-bpm-task-scenarios` failed at scenario 3 with
   `TypeError: fetch failed / ECONNRESET` on the first POST after a long in-gate projection-test pause
   (~60 s). The host log shows the preceding requests completing normally and no server-side exception;
   the same gate run standalone immediately afterwards is **43 ok / 0 failed, exit 0**. This is a
   keep-alive socket race in the gate's HTTP client, not a host or product failure. The sibling
   `run-bpm-process-copy-scenarios` failed the same way on the model host and passed here.
3. **Missing prerequisites, recorded as skips (never green).** `run-model-loop-scenarios` needs a host
   started with `KEELBASE_MODEL_API_KEY` (it was supplied separately); `run-ai1-knowledge-scenarios` and
   `run-ai1-tenant-b-scenarios` need an embedding model. Both ai1 gates were then run with the
   repository's committed deterministic embedding stub and are green (13/0, 31/0).

Also note: `console-navigation` failed on the model host (an extra `/fms` path and a fourth audit row —
the model chose a navigation the deterministic planner would not) and passed 10/0 on the deterministic
host.

### Real model path

The key file exists, so the path was run rather than recorded as "no credentials":

- `run-model-loop-scenarios`: 12 ok / 0 failed — `/ai/chat` answered `provider: spring-ai`, a task on
  `/ai/task` took more than one step, and the writing step came back held for a person with its token;
  the token was declined and the row never landed.
- `run-mcp-governance-scenarios`: 14 ok / 0 failed — two-step governed tool run with audit trail.
- `run-ai1-crm-scenarios`: 9 ok / 0 failed; `run-assistant-drawer-scenarios`: 28 ok / 0 failed.

### Not run

- `check:navigation-parity`: no such script, package script or reference exists in this repository or in
  the admin-UI checkout's `package.json` (searched for `navigation-parity` across the tree). Not
  applicable here rather than skipped.
- Any CI run on this tip: the commits were never pushed, so no `gh` run exists.
- No other gate was skipped silently; the suite's own skip reporting is reproduced above.

### Cleanup

Host stopped; `fr-pg` and `fr-redis` removed. The datastore containers are started without `-v`, so this
stack created **no volumes**. Ports `48371`, `39971`, `39972`, `48193` (embedding stub) and `48098`
(bypass gate's second host) are free; no `fr-*` container and no `java` process remains. Other sessions'
containers and volumes were left untouched.

### Conclusion

**No product-code regression attributable to this tree on the exercised surface.** All 49 scenario gates
have a green reading under the host mode each requires; the single-suite reading on the deterministic
host is 43/3/3 with every miss explained above. Java governance 696/696, the two UI render gates, the
skin check and the real model path (including the MCP governance gate) are green. The unrun items are
bounded to the absence of a `check:navigation-parity` target in this repository and to CI, which was not
triggered.

### Logs

- `target/full-regression/run-all-det.log`, `scenarios-det/` — deterministic-host full suite.
- `target/full-regression/run-all.log`, `scenarios/` — model-host full suite.
- `target/full-regression/rerun-bpm-task.log`, `rerun-ai1-knowledge.log`, `rerun-ai1-tenant-b.log`,
  `embedding-stub.log` — the follow-up readings.
- `target/full-regression/node-tests.log`, `static-gates.log`, `java-governance-tests.log`.
- `target/full-regression/ui-build.log`, `render-copy.out`, `render-components.out` — UI build and render
  gates.
- `target/host-up/readings.txt`, `server.log`, `datastore.log`.

## 中文

### 基线

| 项 | 值 |
| --- | --- |
| worktree | `D:\Rain6fish\KeelBase-Vue-Pro\.claude\worktrees\full-regression-29ecfe` |
| 分支 | `claude/full-regression-29ecfe`（环境创建的实际分支名，即任务所说 `full-regression`） |
| `git rev-parse HEAD` | `22ebcdde3a32702f61eb7cd7450875535f0a2bbc` |
| `git rev-parse origin/main` | `0fdfc9093d7ec986db353b7b74a38792cccae5cc` |
| `git rev-list --left-right --count HEAD...origin/main` | `39	0` —— **领先 39 笔、落后 0 笔** |
| 起始工作区 | 干净（`dirty=0`） |

上一份合并后记录（`handoff/main-regression-2026-12-09.md`）停在 `08ebc0eff2`；此后四笔提交是那份
记录的合并、MCP streamable 闸探针及其 handoff。`08ebc0eff2..HEAD` 的树差异只有 `handoff/`（两个文件、
+470 行），故先前的静态门、场景门与 Java 读数描述的是同一棵产品树；即便如此，下面仍全部重跑。

### 环境

- Windows 11、Git Bash；Node **v24.22.2**；Docker **29.10.1**；JDK **Temurin 25**
  （经 `scripts/jdk25.sh`，`JAVA_HOME=D:\Develop\jdk-25`）。
- 独立栈、端口错开：宿主 `48371`，PostgreSQL `fr-pg:39971`，Redis `fr-redis:39972`，库 `fullreg`。
  未触碰其它会话的栈。
- `host-up.sh --rebuild` 自当前检出重建 jar：`jar-build=0`，jar **548,899,863 字节**。
- 运行时字节核对：**published**（`runtime-bytes=published`）。
- 模型 key：`D:\Rain6fish\.secrets\spring-ai.env` 存在（DeepSeek provider）。仅在带 key 宿主里 source
  进环境；其值不在此打印。

### 命令、读数与退出码

| # | 门 / 命令 | 读数 | 退出码 |
| --- | --- | --- | --- |
| 1 | `node --test scripts/*.test.mjs` | `tests 472 / pass 472 / fail 0 / skipped 0`，139.0 秒 | 0 |
| 2 | 12 道纯 Node 静态门 | 全绿（名单见下） | 各 0 |
| 3 | 无 key 宿主上 `bash scripts/run-all-scenarios.sh` | **43 通过 / 3 失败 / 3 跳过**（49 道，10 分 25 秒） | 1 |
| 3a | 上述三处失败，按各自要求的宿主模式复跑 | 全绿：bpm-task 43/0（单独复跑）、ai1-crm 9/0 与 assistant-drawer 28/0（模型宿主） | 各 0 |
| 3b | 上述三处跳过，补齐各自前置后复跑 | model-loop 12/0（模型宿主）、ai1-knowledge 13/0 与 ai1-tenant-b 31/0（入库确定性嵌入 stub） | 各 0 |
| 4 | `bash scripts/build-host-ui.sh` | vite `✓ built in 4m 23s`（9042 模块）；皮肤检查 `SKIN CHECK PASS (skin: harbor)` | 0 |
| 4a | `node scripts/check-rendered-copy.mjs <ui>` | 2922 条词条 / 2 个 locale 文件；73 个 `.vue` 模板 / 1727 条表达式；**0 行渲染出 `**` 或反引号** | 0 |
| 4b | `node scripts/check-rendered-components.mjs <ui>` | 142 次模板挂载（73 文件 × 2 locale）；20 条在桩下无文本；**0 次挂载渲染出记号** | 0 |
| 5 | `mvn -pl yudao-server -am test -Dtest='cn.iocoder.yudao.server.keelbase.*Test' -Dsurefire.failIfNoSpecifiedTests=false` | Tests run **696**、Failures **0**、Errors **0**、Skipped **0**，BUILD SUCCESS | 0 |
| 6 | 带 key 宿主（`KEELBASE_MODEL_API_KEY` 取自密钥文件） | 该宿主上全套：29 通过 / 18 失败 / 2 跳过 | 1 |
| 6a | 该宿主上的真模型门 | `run-model-loop-scenarios` 12 ok / 0 failed；`run-mcp-governance-scenarios` 14 ok / 0 failed；`run-ai1-crm-scenarios` 9 ok / 0 failed；`run-assistant-drawer-scenarios` 28 ok / 0 failed | 各 0 |

静态门（均 exit 0）：`check-path-refs`、`check-sql-aliases`、`check-ungoverned-tool-beans`、
`check-governance-registry`、`check-governance-coverage --require-full`、`check-exempt-claims`、
`check-console-pages`、`check-identity-matrix`、`check-family-block`、`check-admin-credential`、
`check-trigger-uniqueness`、`check-seed-list`。

**门数。** 任务与上一份记录写的是「发现 32 道门」；当前尖端上 `run-all-scenarios.sh` 发现 **49 道**
（`--list` 打出 49）。本轮把这 49 道全部执行。门数变多是因为脚本会把新增的 `run-*-scenarios.mjs`
按字母序接在后面，本轮没有排除任何一道。

### 失败归因

没有一处是产品代码缺陷。观察到三类：

1. **宿主模式分裂（环境 / 配置）。** 套件一次只驱动一个宿主，而门禁分属两种宿主模式。带模型宿主上
   有 18 道门失败，因为它们断言确定性规划器与逐字回复（`provider 是确定性规划器 — expected
   [deterministic], got [spring-ai]`，以及文案差异断言）；同一批门在无 key 宿主上全绿。反向地，
   `run-ai1-crm`（6/3）与 `run-assistant-drawer`（20/7）在无 key 宿主上失败、在模型宿主上通过
   （9/0、28/0）。这两道门在模型回路关闭时**不自报跳过**，而是直接红——这是门禁契约的缺口，值得
   后续修，不是产品缺陷。
2. **一次瞬时客户端失败。** `run-bpm-task-scenarios` 在场景 3 的首个 POST 上 `TypeError: fetch
   failed / ECONNRESET`；此前门内投影测试停顿约 60 秒。宿主日志显示前序请求正常完成、服务端无异常；
   紧接着单独复跑同一道门是 **43 ok / 0 failed、exit 0**。这是门禁 HTTP 客户端的 keep-alive
   套接字竞态，不是宿主或产品失败。姊妹门 `run-bpm-process-copy-scenarios` 在模型宿主上也这样红过一次，
   本轮无 key 宿主上则通过。
3. **前置缺失，记为跳过（绝不算绿）。** `run-model-loop-scenarios` 要按 `KEELBASE_MODEL_API_KEY`
   起的宿主（已单独供给）；`run-ai1-knowledge-scenarios` 与 `run-ai1-tenant-b-scenarios` 要嵌入模型。
   两道 ai1 门随后用仓内入库的确定性嵌入 stub 跑通（13/0、31/0）。

另注：`console-navigation` 在模型宿主上失败（多透出一个 `/fms` 路径、审计行 4 条而非 3 条——模型选择了
确定性规划器不会选的导航），在无 key 宿主上 10/0 通过。

### 真模型路径

密钥文件存在，故本轮**实际跑了**，没有记「环境无凭据，未跑」：

- `run-model-loop-scenarios`：12 ok / 0 failed——`/ai/chat` 答 `provider: spring-ai`，`/ai/task` 上的
  任务走了不止一步，要写的那一步被扣下等人、带回 token；token 被拒，那一行始终没落。
- `run-mcp-governance-scenarios`：14 ok / 0 failed——受治理的两步工具运行，审计轨完整。
- `run-ai1-crm-scenarios`：9 ok / 0 failed；`run-assistant-drawer-scenarios`：28 ok / 0 failed。

### 未跑项

- `check:navigation-parity`：本仓与后台 UI 检出的 `package.json` 里都没有这个脚本或引用（全树搜过
  `navigation-parity`）。属不适用，不是跳过。
- 本尖端的 CI：提交从未推送，故没有 `gh` 运行。
- 没有其它门被静默跳过；套件自己的跳过汇报已原样列在上表。

### 收尾

宿主已停；`fr-pg` 与 `fr-redis` 已删。数据存储容器启动时没有 `-v`，故本栈**未创建任何卷**。端口
`48371`、`39971`、`39972`、`48193`（嵌入 stub）、`48098`（旁路门的第二宿主）均空闲；无 `fr-*`
容器、无 `java` 进程残留。其它会话的容器与卷未动。

### 结论

就已跑范围而言，**这棵树没有可归因的产品代码回归**。49 道场景门在各自要求的宿主模式下都有绿色读数；
无 key 宿主上一次跑完是 43/3/3，每一处缺口都在上面解释了。Java 治理 696/696、两道界面渲染门、皮肤
检查与真模型路径（含 MCP 治理门）全绿。未跑项只剩本仓没有 `check:navigation-parity` 目标，以及未触发的 CI。

### 日志

- `target/full-regression/run-all-det.log`、`scenarios-det/` —— 无 key 宿主全套。
- `target/full-regression/run-all.log`、`scenarios/` —— 模型宿主全套。
- `target/full-regression/rerun-bpm-task.log`、`rerun-ai1-knowledge.log`、`rerun-ai1-tenant-b.log`、
  `embedding-stub.log` —— 补充读数。
- `target/full-regression/node-tests.log`、`static-gates.log`、`java-governance-tests.log`。
- `target/full-regression/ui-build.log`、`render-copy.out`、`render-components.out` —— UI 构建与渲染门。
- `target/host-up/readings.txt`、`server.log`、`datastore.log`。
