# W23 — 非开发者走查 v1（AI 模拟，**非真人**）— 2026-12-09

> **性质**：AI 模拟的非开发者走查读数，**不是真人验收**；证据上限 **E3**，不写 E4。
> **基线**：本地 `8676869d31`，含本人确认回归修复 `46c2875fc1`（经合并 `6dab8bc70e` 进入本 tip）。
> **边界**：未改业务代码、未推送、未合 main、未改私库与会话认领表；产品产出只有本文件与同目录证据。
> **停止条件**：全程未需要改业务代码、未关闭租户拦截器；无真人可用，故按停止条件只交「AI 模拟读数 + 真人走查清单」。

---

## 0. 一句话结论

**四条判据全部成立：12 格 **11/12**（阈值 10）；审计入口无 404/空白；`/audit/verify` valid；计时段 2 分 22 秒、求助 0 次。**
这是 **AI 模拟下的演示可用读数**，不是真人验收，不能记 E4。

| 判据 | 读数 | 判定 |
|---|---|---|
| 12 格六问至少答对 10 格 | **11/12**（对象 A 6/6；对象 B 5/6，第④格自认「没有记下字段值」） | 成立 |
| 点「审计」入口无 404/空白 | 审计链页加载 9 行；行动中心台账行展开有「六问」说明与宿主相关写；`/audit/logs?limit=1` 200；`document.body` 无 `404` | 成立（见 §4） |
| `/audit/verify` 返回 valid | `HTTP 200 · valid=true · checked=9 · tableRows=9 · brokenIndex=null` | 成立 |
| ≤20 分钟零求助并留干预台账 | 计时段 **07:27:47 → 07:30:09（+08:00）= 2 分 22 秒**；求助 0 次；台账见 §5 | 成立（AI 计时，非真人） |

**与两次前序走查的关系**：

| 基线 | 12 格 | 对象 B 第五问 | 说明 |
|---|---|---|---|
| `c12d08ae6e`（W22 前） | 11/12 | 本人确认（正确） | 首跑，`w23-walkthrough-1208.md` |
| `ba10588fff`（W22 后） | 10/12 | **第二人（错误，回归）** | 复跑，`w23-walkthrough-ba10588-1208.md` |
| **`8676869d31`（本跑，含 `46c2875fc1`）** | **11/12** | **本人确认（已修复）** | 本文件 |

本次专门复核的就是那条回归：`46c2875fc1` 让 `approverOf` 不再把操作者自己的 `tool_confirmation/approved` 行配成第二人；页面上对象 B 的第五问已读回「周敏 确认了这次写（本人确认；客户端未记）」。

---

## 1. 基线与运行环境

| 项 | 读数 |
|---|---|
| 工作目录 | `D:\Rain6fish\KeelBase-Vue-Pro\.claude\worktrees\w23-walkthrough-66710b` |
| 分支 / HEAD | `claude/w23-walkthrough-66710b` / `8676869d317a5df35d70b5e446fc11a399e9e592` |
| 远端关系 | `origin/main` = `0fdfc9093d`；本 HEAD **领先 10 笔、未推送**（含 W16/W17/W22/W24/W25 的本地合并与 `46c2875fc1`） |
| 宿主 jar | 本 worktree 重建：`mvn -pl yudao-server -am package`，**6 分 46 秒**，548,897,179 B，2026-12-09 07:21 |
| 界面产物 | 本 worktree 全量构建 `bash scripts/build-host-ui.sh`，exit 0；skin check PASS；含 overlay 的 `sixQuestions.mjs` 修复 |
| 数据存储 | 专用 gates 栈：`w23-pg`（127.0.0.1:**39881**）+ `w23-redis`（127.0.0.1:**39882**），库 `w23`，**212 表** |
| 宿主 / 界面 | `http://127.0.0.1:48291` / `http://localhost:18121`（`serve-host-ui.mjs` 代理 `/admin-api`、`/app`、`/ai`、`/audit`） |
| 读者账号 | `m7audit` / `admin123`（角色 `audit_reader`，只读） |
| 健康 | `/app/capabilities` 200（起服后 42 秒）/ `/actuator/health` 200 |
| 构建环境说明 | 界面检出为一次新克隆；`pnpm install` 约 1 分钟、vite build 约 3 分钟；无前序复跑的分片依赖问题 |

**端口错开**：39881/39882/48291/18121 均先探测为空；未复用本机 `keelbase-yudao-pg:54329` / `keelbase-yudao-cache:56389`（另有会话在用）。

---

## 2. 造数（发生在计时之前）

1. `bash scripts/bootstrap-gates-datastore.sh`（`PG_CONTAINER=w23-pg PG_PORT=39881 REDIS_CONTAINER=w23-redis REDIS_PORT=39882 PG_DB=w23 HOST_PORT=48291`）→ 212 表，含 `m7audit`、`auditapprover`。
2. `run-audit-two-cases-scenarios.mjs`（`HOST_URL=http://127.0.0.1:48291 PG_CONTAINER=w23-pg PG_DB=w23`）→ **87 ok / 0 failed**；留下①`delete_project` 阻断行、②`escalate_customer` 的待决/已批准/试过/已执行行。
3. 对象 B：`POST /ai/chat`「新建客户 W23走查客户」→ 待确认 → `POST /ai/confirmations/{token}` 批准 → `executed`，`side_effects id=2`，客户 `id=1`。

本栈审计行（9 条）：

| id | action | outcome | tool | user | executionId |
|---|---|---|---|---|---|
| 1 | tool_call | **blocked** | `delete_project` | 1 | — |
| 2 | tool_call | pending | `escalate_customer` | 1 | — |
| 3 | tool_confirmation | approved | `escalate_customer` | 9901 | 7230312a… |
| 4 | tool_call | attempted | `escalate_customer` | 1 | 7230312a… |
| 5 | tool_call | executed | `escalate_customer` | 1 | 7230312a… |
| 6 | tool_call | pending | `create_crm_customer` | 1 | — |
| 7 | tool_confirmation | **approved** | `create_crm_customer` | **1** | 486f9a7a… |
| 8 | tool_call | attempted | `create_crm_customer` | 1 | 486f9a7a… |
| 9 | tool_call | **executed** | `create_crm_customer` | **1** | 486f9a7a… |

对象 B 的 #7 与 #9 是**同一用户、同一 executionId** 的带内确认 —— 正是 `ba10588` 上被误读成「第二人」的形状。

---

## 3. 12 格逐格判定

任务纸：对象 A = 审计链最后一行 `07:26:23`「删除项目」**阻断**（审计行 #1）；对象 B = 第一行 `07:26:48`「新建客户」**已执行**（审计行 #9）。读者只读 `m7audit`，不看源码。

### 对象 A · 阻断行（`delete_project`，R5）

| 六问 | 页面原文 | 判定 |
|---|---|---|
| 谁 | 周敏（账号 #1） | 有答 |
| 何时（带时区） | 2026-12-09 07:26:23 UTC+08:00 | 有答 |
| 哪个业务对象 | 项目 · #1 | 有答 |
| 改成什么（改前 → 改后） | 被风险策略拦下，这次写入没有发生，因而不存在改动字段。 | 有答（如实解释为何无改动） |
| 谁确认 | 不会有人确认 —— 这个工具停在拦截档 · 依据：风险级 R5 · 策略 拦截档 · 策略版本 8499adb0271c | 有答（含「为什么拒绝」） |
| 结果 | 阻断 · 被风险策略挡下，根本没到裁决 | 有答 |

**A：6/6。**

### 对象 B · 新建客户执行行（`create_crm_customer`，R3，本人确认）

| 六问 | 页面原文 | 判定 |
|---|---|---|
| 谁 | 周敏（账号 #1） | 有答 |
| 何时（带时区） | 2026-12-09 07:26:48 UTC+08:00 | 有答 |
| 哪个业务对象 | 客户 · #1 · 新**** · 还在 | 有答 |
| 改成什么（改前 → 改后） | 新建客户 · 没有改前，而这次写本身也没有记下字段值 | **未答**（没有给出建出来的字段值；按 N5 口径「出现『没有记下』⇒ 未达成」） |
| 谁确认 | **周敏 确认了这次写（本人确认；客户端未记）** | 有答（回归已修复） |
| 结果 | 已执行 · 真的执行了，写已经在系统里 | 有答 |

**B：5/6。合计 11/12，达到「至少答对 10 格」。**

### 与审计读者的六个问题对照

| 读者的问题 | 页面上的落点 | 本跑覆盖 |
|---|---|---|
| 谁发起 | 「谁」 | A、B 均可答 |
| 何时 | 「何时（带时区）」 | 均带 `UTC+08:00` |
| 对哪个业务对象做了什么 | 「哪个业务对象」+「改成什么」 | 对象可答；B 的改后值缺失 |
| 为什么允许或拒绝 | 「谁确认」格的「依据：风险级 / 策略 / 策略版本」；阻断行整句 | A 可答；B 为本人确认档，依据行按设计不追加 |
| 业务状态发生了什么、证据覆盖到哪、撤销或恢复是否已验证 | 「结果」+ 页首覆盖声明 | 状态可答；覆盖声明写明「不覆盖上游解析器路」；**撤销/恢复本次未验证**（不在 W23 四项判据内，属 W20） |
| 谁确认 | 「谁确认」 | A：无人确认（拦截档）；B：本人确认 |

---

## 4. 审计入口与 `/audit/verify`

### 4.1 点「审计」无 404 / 空白

| 入口 | 读数 | 判定 |
|---|---|---|
| 治理 → 审计链（`/keelbase-governance/audit-chain`） | 页面加载 **9 行**，页首「链完整」；`document.body.innerText` 不含 `404` | 无 404、无空白 |
| 行动中心台账行展开（`/keelbase-governance/action-center`） | 「六问」区原文：**「本部署的运行时尚未提供效果级审计证据读面，故这几问先留空，而不是发一次注定失败的调用去取。」**；同屏给出宿主相关写：`2026-12-09 07:26:48 · 创建客户 · 周敏（账号 #1） · 创建了客户新建客户 W23走查客户` | 无 404、无空白；但这是**说明**，不是效果级证据 |
| `GET /audit/logs?limit=1`（读者令牌） | **200**，返回审计行 #9（`executed`） | 成立 |
| `GET /audit/answers?limit=1` | **404**（`请求的路径不存在`） | 见 §7 未达成项：该路径不是本控制台调用的路由 |

### 4.2 `/audit/verify`

```
HTTP 200
data.valid = true
data.checked = 9
data.tableRows = 9
data.brokenIndex = null
```

原始响应：`w23-walkthrough-2026-12-09-evidence/02-audit-verify.json`。

---

## 5. 干预台账（读者计时段）

**计时段：2026-12-09 07:27:47 → 07:30:09（+08:00），共 2 分 22 秒；向人求助 0 次。**

| 时刻（约） | 动作 | 卡点 / 干预 |
|---|---|---|
| 07:27:47 | 清空 `localStorage`，回登录页（冷启动） | 无 |
| 07:27:5x | 填 `m7audit` / `admin123`，点「登录」 | 无（账号口令由任务纸提供） |
| 07:28:0x | 到达首页，侧栏只有「首页 / 系统管理 / 治理」 | 无 |
| 07:28:1x–07:28:4x | 治理 → 审计链 | 点父级「治理」时子菜单未展开；直接点已渲染的「审计链」子项即进入。真人通常用悬停展开，记为可读性卡点，**未求助** |
| 07:28:4x | 审计链页加载 9 行 | 行本身点击不展开，须点行首无文字箭头；A、B 各一次，**未求助** |
| 07:29:0x–07:29:2x | 展开 A、B，读 12 格 | B 第④格需判断：「没有记下字段值」字面有内容但无字段值，按 N5 判未答 |
| 07:29:3x–07:29:5x | 行动中心；展开台账行 | 「六问」区是工程语说明（「效果级审计证据读面」「注定失败的调用」）；台账表还显示结果类型 `crm_customer`。记为可读性卡点，**未求助** |
| 07:30:0x | 会话内取 `/audit/verify`、`/audit/logs?limit=1` | 无 |
| 07:30:09 | 结束计时 | — |

**AI 计时声明**：2 分 22 秒是 AI 在**已知页面结构**（前两次走查与页面侦察）后的操作耗时，**不是真人首次使用的耗时**；计时段前已完成造数。因此「≤20 分钟零求助」只能作为**流程可走通**的模拟读数，不能替代真人场。

**可读性卡点汇总（不构成求助，供真人场参考）**：

1. 父菜单点击不展开，须点子项或悬停 —— 首次使用者可能先卡一下。
2. 展开控件是最左列一个无文字箭头，整行点击无效。
3. 对象 B 第④格「没有记下字段值」——读者能读出「这里没有」，但读不出「为什么不记」。
4. 行动中心「六问」区全是工程术语，且台账表透出 `crm_customer` 类型名。

---

## 6. 机器读数

| 项 | 读数 |
|---|---|
| 两案门 | **87 ok / 0 failed**（`run-audit-two-cases-scenarios.mjs`） |
| 六问单元套件 | **45 pass / 0 fail**（`node --test scripts/yd42-six-questions.test.mjs`） |
| 宿主健康 | `/app/capabilities` 200；`/actuator/health` 200 |
| 审计链 | `valid=true · checked=9 · tableRows=9 · brokenIndex=null` |

---

## 7. 未达成项与边界

1. **不是真人**：无真人读者、无主持人、无录屏、无签名件、无起止墙钟签字；2 分 22 秒不能当真人时长。**无 E4。**
2. **对象 B 第④格仍未答**：宿主的新建/更新工具只交回 `id`，运行时没记字段值；这是已登记的宿主集成缺口（U-1 的另一半），不是本跑的偶发。
3. **`/audit/answers` 404**：本控制台不调用该路径（审计入口走 `/audit/logs` 与页面）；若验收口径要求该端点可用，则这一条不成立。
4. **行动中心只给说明，不给效果级证据**：`GET /ai/my/tool-effects/{id}/audit` 在本部署没有映射，W11 的处置是下架死调用并写明；「点审计无 404/空白」成立，但「审计入口应给出效果级证据」不成立。
5. **撤销 / 恢复未验证**：不在 W23 四项判据内（属 W20），本跑未做。
6. **只在本地一次性栈上读**：未测 demo2 / 客户环境；未测第二入口 CSV 导出与跨端一致性。
7. **基线未推送**：本地 `8676869d31` 领先 `origin/main` 10 笔（含 `46c2875fc1`）；任何「已在远端 main 上」的表述都不适用于本读数。
8. **未存截图/录屏**：页面文字与网络响应以 DOM 读数与 JSON 落盘；视觉外观未做像素级核对。

---

## 8. E3 声明

本文件所有读数来自本地真栈的**页面文字、页面发起的网络响应、产品接口返回与数据库审计行**，属于 **E3**：系统内可复现的证据，非真人证词。**不含 E4**。任何对外表述必须连同以下边界：

> AI 模拟、非真人；基线本地 `8676869d31`（未推送，含 `46c2875fc1`）；12 格 11/12；对象 B 第④格仍未答；
> 审计入口无 404/空白但行动中心只给说明；`/audit/verify` valid（9/9）；无真人时长与签名。

---

## 9. 证据清单

同目录 `w23-walkthrough-2026-12-09-evidence/`：

| 文件 | 内容 |
|---|---|
| `00-environment.txt` | HEAD、分支、端口、数据存储、jar/UI 产物、健康读数 |
| `01-six-questions.json` | 12 格逐格原文与有答/未答 |
| `02-audit-verify.json` | `/audit/verify` 原始响应（valid=true, checked=9） |
| `03-audit-logs-limit1.json` | `/audit/logs?limit=1` 原始响应（审计行 #9） |
| `04-two-cases-gate.txt` | 两案门完整读数（87/0） |
| `05-object-b-approval.txt` | 对象 B 的 chat / 确认 / 审计行（#6–#9）与同行同 executionId 证据 |
| `06-six-questions-unit.txt` | 六问单元套件（45/0） |

**栈的处置**见 §10；证据已落盘，审计行随库删除。

---

## 10. 收尾与残留核对

- 停止宿主 JVM（pid **4644**，端口 48291）与界面预览服务（Browser preview `5e35458a…` 已停）。
- `docker rm -f w23-pg w23-redis`（本栈专用容器，已删）。
- 核对：39881 / 39882 / 48291 / 18121 **均无监听**；`docker ps -a` 中无 `w23-pg` / `w23-redis`；`docker volume ls` 无 w23 具名卷（本栈未建卷）。
- 本 worktree 只新增 `handoff/w23-walkthrough-2026-12-09.md` 与本证据目录；`.claude/launch.json` 为临时预览配置，收尾时删除。

---

# English

## W23 — non-developer walkthrough v1 (AI-simulated, not a real person) — 2026-12-09

**Result.** All four criteria hold on local tip `8676869d31` (10 commits ahead of `origin/main`, unpushed; includes the self-confirmation fix `46c2875fc1`): the twelve six-question cells score **11/12** (threshold 10); the audit entry neither 404s nor blanks (`/audit/logs?limit=1` 200, the audit-chain page renders 9 rows, the action-centre expansion carries an explanation); `/audit/verify` is `200 · valid=true · checked=9 · tableRows=9 · brokenIndex=null`; the timed segment is **2 m 22 s** with **zero help**. This is an **AI simulation, not a real-person acceptance**, evidence level **E3**, **no E4**.

**The regression this rerun targets is fixed.** On `ba10588` the operator's own in-band confirmation (#7, same user, same `executionId`) was read as "a second person"; on this tip object B's fifth cell reads "周敏 确认了这次写（本人确认；客户端未记）". Object B's fourth cell still answers "no field value was recorded" (the host's create/update tools return only an id), so B is 5/6; object A (a risk-blocked `delete_project`) is 6/6.

**Environment.** Dedicated gates datastore `w23-pg:39881` / `w23-redis:39882`, database `w23`, 212 tables; host on 48291 built from this worktree (6 m 46 s), UI built from this worktree on 18121; reader `m7audit` (`audit_reader`); the two-case gate scored 87/0 and the six-question unit suite 45/0. Ports were probed free first and the other sessions' 54329/56389 stack was not reused.

**Boundaries.** AI-simulated timing after prior page reconnaissance, not a first-time human's; no recording, screenshots or signature; `/audit/answers` answers 404 and is not a route the console calls; the action centre gives an explanation rather than effect-level evidence (W11's disposition); revoke/recovery was not exercised (W20); local one-off stack only; the baseline is unpushed.
