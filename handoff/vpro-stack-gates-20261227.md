# Vue-Pro 11 道 SKIP 栈门 · 起栈复跑读数（2026-12-27）

> 派工：父会话第十三波（本波**唯一**允许起 Docker 的会话）。仓 `D:/Rain6fish/KeelBase-Vue-Pro`，main `ad71e60934`（工作区无 tracked 改动；仅本文件与 `handoff/vpro-merge-prep-20261227.md` 为未跟踪件）。
> 结论：**11 道栈门全部真跑、全部绿（exit 0），0 红、0 SKIP、0 判不了**；连同既有 30 道，`node scripts/gates.mjs` 一次跑完 **41/41 绿**。栈已释放（证据见 §5）。
> 运行人：vpro-stack-gates 子会话（父 `local_33c8bc6a`）；不推送、不合并、不改代码。

## 1. 前置与栈

| 项 | 读数 |
|---|---|
| 认领表 | `KeelBase-Private/notes/会话认领约定.md` §3 表尾已追加本行（仅追加、不提交）；无其它在途 Docker 行 |
| 容器冲突检查 | 起栈前 `docker ps` 仅见他人 `sunrise-crm-*`（server/admin/redis/db，Up 20h）；**未触碰** |
| 起栈方式 | 仓内 `scripts/host-up.sh`（串 `bootstrap-gates-datastore.sh` + `jdk25.sh` + `run-server.sh`），未手搓 compose |
| 数据存储 | 独有容器 `vpg-1227`（pgvector/pgvector:pg17，127.0.0.1:39971）· `vredis-1227`（redis:7-alpine，127.0.0.1:39972）；库 `gates1227`；容器带 `keelbase.gates-datastore=1` 标签 |
| 宿主 | `http://127.0.0.1:48271`，`/actuator/health` 200 UP（86 s，14 次探针）；`ACCESS_LOG` 关 |
| JDK | JDK 25（`C:\Users\6fish\.keelbase\jdk25\jdk-25`），Maven 3.9.16 |
| jar | 按当前 main 重建（`--rebuild`，37.4 s，549,115,011 B，12-27 10:40） |
| 运行时字节 | `check-runtime-pin-bytes` = **published**（未走跳过开关） |
| 种子 | `bootstrap-gates-datastore.sh`：上游 schema + `seed-manifest.txt` 全部 load 行 + `keelbase-bpm.sql` + `keelbase-fms.sql`；表数校验通过 |

## 2. 11 道栈门逐门读数

环境：`HOST_URL=http://127.0.0.1:48271 PG_CONTAINER=vpg-1227 PG_DB=gates1227 PG_USER=root PG_PASSWORD=password PG_HOST=127.0.0.1 PG_PORT=39971 REDIS_CONTAINER=vredis-1227 REDIS_HOST=127.0.0.1 REDIS_PORT=39972 BYPASS_AUDIT_OFF_PORT=48273 CONFORMANCE_NO_MODEL_KEY=1 KEEP_CONFIRMATIONS=1`。
下表「逐门」列为单独重跑（日志在证据目录 `gates/<门名>.log`），时长取该次挂钟；runner 整轮读数见 §3。

| # | 门 | 命令 | exit | 耗时 | 该门汇总读数 | 失败输出 |
|---|---|---|---|---|---|---|
| 1 | conformance | `node scripts/ci/run-governance-gate.mjs` | 0 | 18 s | `12 pass, 0 failed, 2 skipped`；四率：task-success 4/4=1.000 · tool-success 6/7=0.857 · confirmation 20/22=0.909 · refusal 0/7=0.000；2 个 pinned SKIP = `Tool path (MCP)` / `Confirmation`（无模型 key，CI 同形） | 无 |
| 2 | conversation-titles | `node scripts/check-conversation-titles.mjs --full` | 0 | 1 s | 15 行 `PASS`（list / trace.fields / tooLong400 / unknown404 / clear / restored 等），0 失败 | 无 |
| 3 | system-notice | `node scripts/run-system-notice-scenarios.mjs` | 0 | 6 s | `37 ok / 0 failed` | 无 |
| 4 | infra-file | `node scripts/run-infra-file-scenarios.mjs` | 0 | 5 s | `39 ok / 0 failed` | 无 |
| 5 | bpm-process-instance | `node scripts/run-bpm-process-instance-scenarios.mjs` | 0 | 33 s | `50 ok / 0 failed`（CI 注释写 47 为参考值；脚本只断言 0 failed，不断言计数，多出 3 条为本次现场数据驱动） | 无 |
| 6 | bpm-task | `node scripts/run-bpm-task-scenarios.mjs` | 0 | 31 s | `43 ok / 0 failed` | 无 |
| 7 | bpm-process-copy | `node scripts/run-bpm-process-copy-scenarios.mjs` | 0 | 31 s | `36 ok / 0 failed` | 无 |
| 8 | fms-read-seams | `node scripts/run-fms-read-seams-scenarios.mjs` | 0 | 41 s | `87 ok / 0 failed` | 无 |
| 9 | bypass-audit | `node scripts/run-bypass-audit-scenarios.mjs` | 0 | 79 s | `38 ok / 0 failed`；第二宿主（开关关）起于 48273、共用本门数据存储，日志 `bypass/off-host.log` | 无 |
| 10 | mobile-boundaries | `node scripts/run-mobile-boundary-scenarios.mjs` | 0 | 3 s | `SUMMARY pass=46 fail=0 skip=0 total=46 (require-all)` | 无 |
| 11 | ai1-knowledge | `node scripts/run-ai1-knowledge-with-stub.mjs` | 0 | 1 s | `13 ok / 0 failed`；`READING kbCreated=1 bothDocsVectorized=1 hitAt0IsDocA=1`；嵌入为入库确定性 stub（127.0.0.1:58126） | 无 |

计数逐门核过：short 时长是真实的（mobile 46 条全为 HTTP 探针、knowledge 走本地 stub），**不是内部静默跳过**——前者 wrapper 传 `--require-all`（SKIP 即红），后者 exit 2 才是「判不了」，本次 exit 0 且 `13 ok`。

## 3. 整轮 runner

`node scripts/gates.mjs`（同一栈、同一套环境变量）：

```
[gates] 41 道已跑 · 41 绿 · 0 红 · 0 未跑/未核验（611.8s）
[gates] PASS — 全部门禁都跑了且全绿
```

即：此前 30 道本地门继续全绿，11 道原本因 `HOST_URL is not set` 显式 SKIP 的门这次**全部真跑**；无一道仍 SKIP。

## 4. 红门归因

**无红门。** 11 道 exit 全部 0，汇总行无 `failed`；无需归因。两处非红但需写明的口径：

- `conformance` 的 2 个 SKIP 是**门自己钉死的模型路径两栏**（`CONFORMANCE_NO_MODEL_KEY=1`，与 CI 完全同形），不是本次少跑。
- `bpm-process-instance` 本次 50 ok，与 CI 注释的 47 参考值差 3：该门只断言 `0 failed`，计数随现场数据变化。

## 5. 停栈证据（栈已释放）

收尾用仓内脚本：`HOST_PORT=48271 … bash scripts/host-up.sh down --datastore`。

```
11:07:23 stopping host pid 3103
11:07:28 removing container vpg-1227
11:07:31 removing container vredis-1227
```

| 证据 | 读数 |
|---|---|
| `docker ps -a` 中 `vpg-1227` / `vredis-1227` | 无（两容器已删） |
| `docker ps` 全表 | 只剩他人 `sunrise-crm-*` 四容器（Up 20h，未触碰） |
| 端口 48271 / 48272 / 48273 / 39971 / 39972 | 无 LISTENING（`netstat -ano` 过滤为空） |
| 宿主健康 | `http://127.0.0.1:48271/actuator/health` → curl `000`（连不上） |
| UI 服务 | 本会话所起的 `serve-host-ui.mjs:48272` 已停（TaskStop），复核 48272 无监听 |
| 残留进程 | host-up 的 pid 文件宿主已停；未杀任何非本会话进程 |

## 6. BL-144 真栈复读

派工追加项（父会话 2026-12-27 同日指示）。做法：栈起来后按当前 main 重建后台 UI（`scripts/build-host-ui.sh`，含 BL-144 修复），`scripts/serve-host-ui.mjs --port 48272 --backend http://127.0.0.1:48271` 服页；用真实业务写产生一条**带数字记录引用**的审计行，再用 DOM 级点击**在台账/确认两窗到达之前**展开它。探针：`handoff/vpro-stack-gates-20261227-evidence/probe-bl144-realstack.mjs`，读数 JSON 同目录 `bl144-realstack.json`，截图 `bl144-realstack.png`。

**造行方式（真实、非造数）**：admin 经 `/ai/chat`「新建客户 …」→ `create_crm_customer` 走确认 → 批准执行，得 `crm_customer` #15（`record-names` 答 `新****`）。审计行是该次真实调用的 `executed` 行。

| 读数项 | 值 | 判据 | 达成 |
|---|---|---|---|
| 行元素出现 → 展开 | **25 ms**（tExpandMs） | ≤100 ms | ✅ |
| 展开时刻的第三问 | `未记录 —— 这次调用没有写下任何记录`（t=47 ms，pendingAtFirst=true） | 早于两窗 | ✅（两窗请求在 +328/+359/+400 ms 才发） |
| 记录名出现 | **t=403 ms**，文本 `客户 · #15 · 新**** · 还在` | ≤10 s | ✅ |
| `record-names` 请求次数 | **1 次**（+430 ms，`refs=crm_customer:15`） | ≥1 且只 1 次 | ✅ |
| 名字出现后是否重取 | +200 ms 窗口内 0 次；观察到 +12.07 s 仍为 1 次 | 不再重取 | ✅ |
| 其它格（谁/何时/改成什么/谁确认/结果） | 定稿读数齐全：`周敏 #1` / `2026-12-27 11:06:40 UTC+08:00` / `新建客户 · 改后: 客户名称 新****…` / `周敏 确认了这次写（本人确认；客户端未记）` / `已执行 · 真的执行了，写已经在系统里` | 与 BL-144 对照一致 | ✅ |

网络时间线（相对行元素出现时刻，ms）：`/audit/logs` 等 −139；`caller-names` −65；**展开 +25**；`/ai/tool-effects` +328 / +359；`/ai/confirmations` +400；`record-names` +430。

边界：UI 未走前端构建用例，本次是**真栈页面挂载 + 真实网络计数**；一次性库里的 `crm_customer #15` 与 `system_notice #7` 随栈销毁，未进任何受跟踪文件。

## 7. 证据文件

目录 `D:/Rain6fish/handoff/vpro-stack-gates-20261227-evidence/`：

- `gates-run.log` — 整轮 `gates.mjs` 输出与汇总
- `gates/<门名>.log` — 11 道逐门全量输出；`gates/per-gate-rc.tsv` — 逐门 exit/耗时
- `bypass/off-host.log` — bypass 门第二宿主日志
- `probe-bl144-realstack.mjs` / `bl144-realstack.json` / `bl144-realstack.png` — BL-144 探针、读数、截图
- `ui-build.log` / `ui-serve.log` — UI 重建与服务日志
- `run-11-gates.sh` — 逐门重跑脚本

## 8. 边界

- 不推送、不合并、未打 tag；仓库工作区无 tracked 改动（`git status` 仅未跟踪的交接件）。
- 一次性栈；他人 `sunrise-crm-*` 未触碰；一次只跑了一个栈。
- 本波唯一允许起 Docker 的会话即本会话，栈已释放。
