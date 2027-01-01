# Q-18 待确认卡 · 真栈读数（2026-12-30 20:30–21:20）

> 性质：只读真栈 + 两张临时卡（已回滚）。**未改代码、未推、未并**。面板全程未点「批准 / 拒绝」。

## 结论（一句话）

四项界面判据中 **3 项真栈 pass**（读失败可重试、只列本人、过期变样），第 4 项「连点只结算一次」
按执行单**不点按钮**，只记代码判据，真栈部分 **not-covered**。

## 一、时钟与进程

| 项 | 值 |
|---|---|
| 开工 | 20:30（排程）；48082 于 **20:52:4x 释放**（D-1 宿主 PID 50056 退出） |
| 宿主启动 | 约 20:52:5x 起，**20:54:32** `/app/capabilities` 200，`providerConfigured=true` |
| 宿主 PID | **21620**（java.exe），21:19 停止 |
| 面板启动 | 约 20:56，`http://127.0.0.1:18099`，PID **40844**，21:19 停止 |
| 面板启动头 | `serving …/dist-prod` · `proxied … → http://127.0.0.1:48081` · `backend reachable` |
| 浏览器 | 无内嵌预览（attach 模式不可用），改用 `ms-playwright/chromium-1260/chrome-win64/chrome.exe` 无头 + CDP 直驱；结束用 `Browser.close` 关闭 |

## 二、jar 来源（重要）

| 项 | 值 |
|---|---|
| 使用 | `D:/Rain6fish/_run/vp-d1-wt/yudao-server/target/yudao-server.jar` |
| 大小 / mtime | 549,134,683 B / **2026-12-30 19:13:34** |
| 工作树提交 | `32e8e079c7` |
| 内嵌类核对 | `unzip -l` 命中 `YudaoAiOperateLogInterceptor.class`（13,674 B）与 `YudaoConfirmationTenantGuard.class`（5,069 B） |
| 主检出 jar | `KeelBase-Vue-Pro/yudao-server/target/yudao-server.jar` = **618,507 B 薄包**（19:09 被 D-1 失败构建覆盖），**未使用** |
| 字节核对 | 以 `KEELBASE_SKIP_RUNTIME_BYTES=1` 启动 ⇒ **本次读数不证明跑的是 Central 发布版运行时** |

起栈命令（原文）：

```bash
cd /d/Rain6fish/_run/vp-d1-wt && ( set -a; . /d/Rain6fish/.secrets/spring-ai.env; set +a; \
  KEELBASE_MODEL_API_KEY="$SPRING_AI_DEEPSEEK_API_KEY" \
  KEELBASE_MODEL_NAME="$SPRING_AI_DEEPSEEK_CHAT_OPTIONS_MODEL" \
  KEELBASE_SKIP_RUNTIME_BYTES=1 PORT=48081 REDIS_PORT=56390 bash scripts/run-server.sh )
```

## 三、补卡与回滚（SQL/命令原文）

补卡前基线（只读）：`rows=6 ids=1,2,7,8,13,14`。

```bash
# 主卡
PGPASSWORD=password node scripts/seed-pending-confirmation.mjs --apply --token q18-20261230 --username admin
# → inserted id: 15, operator_id: 1, created_at 2026-12-30 20:55:15 +08

# 过期判据用的短窗卡
PGPASSWORD=password node scripts/seed-pending-confirmation.mjs --apply --token q18-clock-20261230 --username admin --expires-in=120
# → inserted id: 16, created_at 2026-12-29 21:14:24 +08（回拨），expires 2026-12-30 21:14:24 +08

# 回滚（两张都删）
PGPASSWORD=password node scripts/seed-pending-confirmation.mjs --rollback-token=q18-clock-20261230 --apply
# → deleted 1
PGPASSWORD=password node scripts/seed-pending-confirmation.mjs --rollback-token=q18-20261230 --apply
# → deleted 1
```

回滚后核对：`AFTER rows=6 ids=1,2,7,8,13,14` —— 与补卡前**行数与 id 集合完全一致**。
`id=7` 本次未动（白天已变 `approved`，与本单无关）；`id=8/13/14` 未动。

## 四、直连读数（`GET /ai/my/confirmations?status=pending`，token 已脱敏）

```json
{
  "token": "q18-…1230",
  "toolName": "create_crm_customer",
  "summary": null,
  "arguments": { "name": "Q18 seed customer", "level": "A", "source": "q18-seed" },
  "mode": "immediate",
  "riskLevel": "R2",
  "status": "pending",
  "impact": null,
  "revokeClass": "local_compensate",
  "run": null,
  "createdAt": "2026-12-30T12:55:15.509332Z",
  "decidedAt": null,
  "expiresAt": "2026-12-31T12:55:15.509332Z",
  "executionState": null,
  "executedAt": null,
  "executionError": null
}
```

- HTTP 200、`data` **恰好 1 项**；`expiresAt − createdAt = 24h` 整。
- **与准备件 §4.3 的差异**：`impact` 为 `null`（准备件写的是「正整数」）。面板据此**不渲染**
  「涉及 N 个动作」一行（`AssistantPanel.vue:184` 的 `v-if="c.impact?.actions"`）；12-29 同类造卡的
  卡片原文也没有这一行，故属造卡形状的既有读数，不是本次故障。

## 五、面板读数（截图见 §九）

抽屉原文（造卡后）：

```
待确认  R2  新建客户
这次写入要用的入参
名称 Q18 seed customer   级别 A   来源 q18-seed
拒绝  批准
```

- 面板代理日志累计 **9 次** `→ GET /ai/my/confirmations?status=pending`，全部经 18099 → 48081。
- 截图 `D:/Rain6fish/handoff/q18-evidence-2026-12-30/q18-20261230-card.png`：卡在抽屉尾部，两个按钮可点，未点击。

## 六、四项界面判据

### 判据 1 · 读失败可重试 —— **pass（故障为页面内注入，重试走真接口）**

做法：在页面里只为 `/ai/my/confirmations` 打桩（XHR 直接派发 `error`），再打开抽屉：

```
刚才没能读到确认卡，故不显示卡片 —— 下面的列表可能少了写入。
刷新
```

**不显示旧卡**（`AssistantPanel.vue:605-620` 的形状）。撤销打桩后点「刷新」→ 错误块消失、
同一张 `q18-20261230` 卡回到尾部。截图：`D:/Rain6fish/handoff/q18-evidence-2026-12-30/q18-20261230-readfail.png`、`D:/Rain6fish/handoff/q18-evidence-2026-12-30/q18-20261230-recovered.png`。

> 边界：**没有**制造真实 502（停宿主会让整页失效），故障是页面级模拟；「刷新」后的恢复路径是真接口。

### 判据 2 · 只列本人 —— **pass**

- 直连恰 1 项，`token` 以 `q18` 开头；同库 `id=13`（`operator_id=111`，租户 121）为 `pending`，
  **不在**答复里；`id=8/14` 亦不出现。
- 面板只画同一张卡。

### 判据 3 · 过期变样 —— **pass（无需交互）**

- 造 `q18-clock-20261230`（120s 窗，21:14:24 到期），刷新页面后开抽屉：**两张**可裁决卡。
- 到期后**不碰页面**，下一个 15s 拍（`AssistantPanel.vue:813-818`）自动变为：

```
待确认  R2  新建客户
…
已超时 —— 这笔请求不能再裁决了
```

`拒绝`/`批准` 均 `disabled=true`；另一张 24h 卡**不受影响**（仍可点）。截图：`D:/Rain6fish/handoff/q18-evidence-2026-12-30/q18-20261230-two-cards.png`、
`D:/Rain6fish/handoff/q18-evidence-2026-12-30/q18-20261230-expired.png`。

### 判据 4 · 连点只结算一次 —— **真栈 not-covered（按执行单不点按钮）+ 代码判据**

- **未点**批准/拒绝（批准会真执行 `create_crm_customer`），故真栈无读数。
- 代码判据：
  - `AssistantPanel.vue:769-770`：`if (deciding.has(token)) return` —— 同一 token 在飞时第二次点击直接返回；
  - 同文件 `:203-213`：按钮 `:loading` 与 `:disabled="deciding.has(c.token) || expiredCard(c)"`；
  - `governanceApi.ts`（`decide` / approveAs 注释）：已裁决行由**运行时**答 **409**，页面不重判；
  - `YudaoConfirmationToolPresenceGuard.java:23-31`：引擎先 `claim` 把行移出 `pending`，之后不再可裁决 ——
    结算只可能发生一次。
- 单测：本次**未跑** Maven 用例；`YudaoAi1McpWriteConfirmationTest` 的 `claim()` 桩即上述语义。

## 七、环境事件（影响读数，必须记）

1. **Docker Desktop 被外部停止两次**：约 21:05（宿主日志 21:07:37 出现 `Connection refused 127.0.0.1:56390`）
   与 21:16。两次都导致 54329/56390 同时消失、宿主登录挂起；本会话按准备件配方两次重启 Docker Desktop
   并 `docker start keelbase-yudao-pg keelbase-yudao-cache-b` 恢复。
2. **Redis 重启后旧令牌失效**：面板首次登录态的 token 被判 401，已在页面内重新登录（21:1x）。
3. **首次开抽屉异常（未复现）**：约 20:58 首次打开抽屉时显示「0 个会话」、**既无卡也无错误块**；
   重建 Docker 与重登后（21:10）卡片正常出现。该状态与四项判据无关，但值得留一笔。
4. 无头浏览器 + CDP 是本次唯一可行路径（应用内预览 attach 模式在本机不可用）。

## 八、收尾是否干净

| 项 | 状态 |
|---|---|
| 48081 / 18099 / 56390 | **无监听**（终检无输出） |
| 宿主 PID 21620 | 已停（TaskStop 该后台任务） |
| 面板 PID 40844 | 已停 |
| 无头 Chromium | 已 `Browser.close` |
| `keelbase-yudao-cache-b` | **未运行**（第二次 Docker 起回后未再启动；本次第一次 `docker start` 已被 Docker 停机抹掉） |
| `keelbase-yudao-pg` | **仍在运行（healthy）** —— 本会话启动；执行单要求「停前先问」，无人在场，故**保留**并在此声明 |
| Docker Desktop | **运行中**（本会话 21:08 / 21:16 两次拉起；此前被外部停过） |
| `sunrise-crm-*` | 未触碰（随 Docker 自动起回） |
| 数据 | `confirmation_requests` 回到 6 行（id 1/2/7/8/13/14），两张临时卡已删 |
| 代码 / 仓库 | 未改产品代码；只新增本文件（§九 截图原随手落在仓内 `handoff/`，2027-01-01 移到仓外证据目录，不进仓）；`KeelBase-Private/.claude/launch.json` 为本次预览尝试所建，已删 |

## 九、证据文件

- 直连：`D:/Rain6fish/_run/q18-direct-20261230.txt`、`q18-direct-after-20261230.txt`
- 宿主日志：`D:/Rain6fish/_run/q18-host-48081-20261230.log`
- 面板日志（含 9 次读卡转发）：`D:/Rain6fish/_run/q18-panel-18099-20261230.log`
- 截图（仓外 `D:/Rain6fish/handoff/q18-evidence-2026-12-30/`，不进仓）：
  - `q18-20261230-card.png` —— 卡在抽屉（造卡后）
  - `q18-20261230-readfail.png` —— 读失败错误块 + 刷新，无旧卡
  - `q18-20261230-recovered.png` —— 点刷新后恢复
  - `q18-20261230-two-cards.png` —— 24h 卡 + 120s 卡同屏
  - `q18-20261230-expired.png` —— 短窗卡变「已超时」、按钮禁用
- 驱动脚本（临时）：`D:/Rain6fish/_run/cdp.mjs`、`q18-read.mjs`、`q18-fail-xhr.js`

*写完时刻：2026-12-30 21:2x（本地）。*
