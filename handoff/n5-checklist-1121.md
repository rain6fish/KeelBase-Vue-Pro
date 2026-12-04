# N5 验收场次 · 核对清单与取数脚本（预置，2026-11-21）

> **用途**：2026-11-23 起那一周，一位**具名非开发者**在**已发布 pin** 上独立完成一次真实业务操作，
> 并用六问、两份 CSV、链哈希、第二入口证明这次操作可交付。本文件把「当场怎么取数、读到什么算过、
> 读不到算什么」写成逐项可勾的清单，并附一个可复跑的取数脚本。
>
> **边界**：本文件与脚本只改宿主仓；不新建契约字段、不动运行时；没有跑完整验收（那是另一个会话的事）。
>
> **配套件**：
> - 脚本：`scripts/n5-acceptance-reading.mjs`
> - 单测：`scripts/n5-acceptance-reading.test.mjs`（9 条；含脚本自检 38 条）
> - 分支：`claude/determined-noyce-bf9d11`（未合 main、未 push）

---

## 0. 先说结论

- **清单 24 项**：场次前 7 项、场次中 9 项、证据与结论 8 项。每项都写了取数位置、期望值与失败表现。
- **脚本能做 9 条判据**（`R1`–`R8`）：三行齐全、批准人具名且为第二人、六问逐格、`/audit/verify`、
  第二入口（对象/时间/谁）、六列 CSV、八列核对 CSV、内部名拒绝负向、证据文件哈希。
- **样本量**：脚本自检 **38/38**；单测 **9/9**；全量脚本测试见 §6。
- **批准路径已定：走 B**（2026-11-21 用户裁定）——宿主写 + 策略 `approval`，执行行的「本人确认」
  作为**已知口径**逐字写进场次记录，第五问以批准行为准。见 §1.3 与 §4 G2。
- **还需定的一件事**：**具名非开发者是谁、哪个时段**。11-26 仍无具名人 ⇒ 按纪要 §十一停止，
  主目标降为「演示可用、不可交付」。

---

## 1. 场次前（T-1 天）

### 1.1 pin 与构建字节

| 项 | 命令 | 期望 |
|---|---|---|
| P1 运行时 pin | `grep -n "keelbase4j-core" -A 1 yudao-server/pom.xml` | 三份 pom 同版本，且等于 `yudao-server/pom.xml` 的 `keelbase4j-core` 声明（**以 pom 为准**，不抄清单里的数；2026-12-04 读：`0.1.22`） |
| P2 发布字节 | `node scripts/check-runtime-pin-bytes.mjs`（**不要**设 `KEELBASE_SKIP_RUNTIME_BYTES`） | exit 0，三件 jar 的 sha1 = 发布库声明 |
| P3 宿主产物哈希 | 对最终运行的那个 `yudao-server/target/*.jar` 跑 `node scripts/n5-acceptance-reading.mjs --sha256 <jar>` | 64 位十六进制，记进场次记录 |

> 失败表现：P2 报 `MISMATCH` 或网络不可达（它把「判不了」也记红）；不要用本地 `mvn install` 的同版本 jar
> 顶替发布字节。P3 取不到文件 ⇒ 场次没有可复现的产物。

### 1.2 账号与具名

| 项 | 做法 | 期望 |
|---|---|---|
| P4 发起人 A | 一个**具名非开发者**的账号；`GET /admin-api/keelbase/caller-names?ids=<A id>` 答得出名字 | 名字不是默认昵称 `KeelBase`，不是裸 id |
| P5 批准人 B | 另一个**具名管理员**账号，且 B ≠ A；`caller-names` 同样答得出名字 | 两个 id 不同、两名都有 |
| P6 具名时段 | 场次记录里写死：日期、开始/结束时刻、A 与 B 的姓名+账号 | 与检查点 11-27 18:00 对得上 |

> 失败表现：名录答不出名字 ⇒ 第五问只能写「姓名未记录（账号 #n）」，「具名」判据不成立。
> B 与 A 同一人 ⇒ 自批，`R1b` 直接红（脚本自检里有一条专门证明这件事）。

### 1.3 批准的路径（G2 已定：走 B）

**2026-11-21 用户裁定：走 B**（宿主写 + 策略 `approval`）。方案 A 不采用，理由写在表里。

宿主今天**没有任何 R4 工具**（所有写工具是 R1/R2/R3）。两条路各有缺口：

| 方案 | 怎么做 | 第五问（执行行） | 第二入口 | 结论 |
|---|---|---|---|---|
| A · R4 工具 | 用运行时示例工具 `escalate_customer`（声明 R4 → `human_approval`） | 真写「由第二人批准」并点名 | 对象是运行时内部 `follow_up`，**宿主没有操作日志映射** ⇒ `R4` 无法取数 | **不采用**：第二入口整条取不到数 |
| **B · 宿主写 + 策略 approval（已定）** | 对 `update_crm_customer` 写治理策略 `{mode:"approval"}`；A 发起、B 在行动中心批准 | 执行行仍写「本人确认」，因为 `authorization.riskStrategy` 取自**声明级别 R3**，不是生效闸；**批准行**写「批准了这次写（这一行本身就是这次裁决）」并点名 B | 对象是 `客户`，宿主操作日志齐全 | **采用**：第二入口完整；执行行第五格按下面的口径写进场次记录 |

**场次记录必须逐字写下的口径**（脚本遇到这一形会产出一句 `方案 B 的已知口径` 的告诫，可直接抄）：

> 本次使用方案 B：对 `<工具名>` 设治理策略 `mode=approval`。执行行第五格显示
> 「`A 的姓名` 确认了这次写（本人确认；客户端未记）」——这是运行时按工具的**声明级别 R3** 写下的，
> 不是自批。本次实际由第二人 **B**（`姓名`，账号 #`id`）在行动中心批准，见同一 `executionId` 的批准行
> 「`B 的姓名` 批准了这次写（这一行本身就是这次裁决；批准人见「谁」）」。**第五问的「谁确认」以批准行为准；
> 执行行的「本人确认」是已知措辞，不是本次操作的实际裁决人。**

> 若以后要求执行行第五格自动写「第二人批准」，需要改控制台的 `gateFromRow`/`confirmationLine`（宿主侧），
> 那是另一个补丁 —— 见 §7，不影响本次验收。

**验收前先用脚本预检**（不跑真操作也能确认闸位）：

```powershell
curl.exe -s -H "Authorization: Bearer <token>" -H "tenant-id: 1" http://127.0.0.1:48080/ai/tools
```

期望：所选工具的 `gateMode` 是 `approval`（方案 B 的门槛）。若还是 `confirm`，策略没写进去，先别开场。

### 1.4 录屏、截图与证据目录

```powershell
New-Item -ItemType Directory -Force D:\Rain6fish\handoff\n5-evidence-2026-11-2x
```

- 录屏从 A 登录前开始，到两份 CSV 落盘、第二入口对照完成为止。
- 截图至少五张：审计链检索结果、执行行六问、批准行六问、两份 CSV 的下载/打开、行动中心第二入口。
- **开发者全程不得提示 A**；观察者只记录，不教操作。求助次数记 0 或记实际次数。

---

## 2. 场次中（一条操作）

### 2.1 操作

1. A 在业务页发起一笔**真实业务写**（建议：修改一位客户的名称，走 CRM 客户页）。
2. 该写被闸扣下（方案 B 下是 `approval`），行动中心出现待批。
3. **B**（第二人）在行动中心批准；系统以 A 的身份执行。
4. 记下这次操作的 `executionId`：在行动中心/审计链展开行里，或从 `/audit/logs` 找同一时刻的三行。
   0.1.20 及之后的运行时，批准行、试过行、执行行**共用同一个 `executionId`**。

> **待批 token 在哪个列表里（2026-11-21 彩排实测）**：`mode=approval` 的行**不会**出现在
> `GET /ai/my/confirmations`——该端点按设计只列 `mode=immediate` 的确认；发起人 A 读
> `GET /ai/confirmations` 队列得 403（仅管理员/审计读者可读）。要用接口自动取 token，须用
> **B（管理员）的令牌**读 `/ai/confirmations`。页面侧不受影响：B 在行动中心看得到待批，
> A 的助手面只说「需要批准」。见 §4 G9。

### 2.2 审计链页取三行

页面：`/keelbase-governance/audit-chain` → 「按业务对象 + 区间检索」。
类型选 `客户`，业务主键填客户 id，区间覆盖操作时刻，点「检索」。

期望：状态行写「扫描到的范围里命中 3 行」，表格三行分别是 **已执行 / 试过 / 已批准**。

> 失败表现：只命中 1–2 行 ⇒ 三行不齐；命中 4 行以上 ⇒ 区间里混进了同一对象的其它操作，收窄区间重来。
> 状态行写「这次检索没有完成」⇒ 读面故障，不是「没有这类行」。

### 2.3 六问逐格

逐行展开，读六格：

| 格 | 期望（这次操作） | 失败表现 |
|---|---|---|
| ① 谁 | `A 的姓名（账号 #A）`；批准行是 `B 的姓名（账号 #B）` | 裸 id、`未记录 —— 这一行没有记下调用方`、默认昵称冒充姓名 |
| ② 何时 | `YYYY-MM-DD HH:mm:ss UTC±HH:MM`，带偏移 | 不带偏移、与第二入口不同串 |
| ③ 哪个业务对象 | `客户 · #<id> · <掩码名> · 还在` | 出现 `crm_customer` 这类内部名；`未记录 —— 这次调用没有写下任何记录` |
| ④ 改成什么 | `改前: 客户名称 <掩码> …; 改后: 客户名称 <掩码> → <掩码> — 宿主现在的记录，不是写入那一刻的快照; 运行时没有记下的值，这里不替它补` | 把「宿主现在」写成「改后」；空白或只有 `—` |
| ⑤ 谁确认 | 执行行（方案 B，已定）：`A 确认了这次写（本人确认；客户端未记）`——已知措辞，见 §1.3 口径；批准行：`B 批准了这次写（这一行本身就是这次裁决；批准人见「谁」）`——**第五问以这一行为准** | `由第二人批准 —— 这一行没有记下批准人是谁`、`—` |
| ⑥ 结果 | 执行行 `已执行 · 真的执行了，写已经在系统里`；试过行 `试过 · 只记「试过」…`；批准行 `已批准 · 有人批准了，接下来会执行` | 整格只有一个枚举词（如 `executed`）、空白 |

> 判据是「逐格有答」且**任何一格出现「未记录 / 需解释」即未达成**。方案 B 的执行行第五格属于
> 「需解释」，所以 §1.3 那段口径**必须逐字写进场次记录**；写进去了就不是「没有解释」，而是「已解释的
> 已知措辞」。第五问的人以批准行为准。

### 2.4 两份导出

在同一个检索结果上点：

1. **「导出 CSV」** → `audit-six-YYYYMMDD-HHMMSS.csv`（六列业务 CSV）
2. **「导出核对 CSV」** → `audit-check-YYYYMMDD-HHMMSS.csv`（编号 + 六问 + 判定依据，八列）

期望：

- 两份都以 **UTF-8 BOM** 开头（Excel 打开中文不乱码）；
- 行尾 **CRLF**；
- 六列文件表头恰好 `谁,何时（带时区）,哪个业务对象,改成什么（改前 → 改后）,谁确认,结果`；
- 八列文件表头前可有一行 `# 相关、非硬链接：…` 的说明（元数据，不是数据行），表头八列；
- 数据行数 = 检索命中行数（这次是 3）；
- 任何一格带内部名（`crm_customer`、`update_crm_customer`、UUID、`executionId` 等）时，**整份拒绝导出**，
  错误只说「哪一问」，不回显那串名字。

> 页面无法直接构造内部名；这条负向由脚本与单测证明（`R7`）。

### 2.5 `/audit/verify`

页面：审计链页底部「链校验」区。也可直接 `GET /audit/verify`。

期望：`valid=true`、`brokenIndex=null`，并显示走过的节点数 `checked`。
失败表现：`valid=false` 且指出断在第几行；或端点 404/403（取不到，不是通过）。

### 2.6 第二入口

页面：`/keelbase-governance/action-center` → 找到这次写的台账行 → 展开 → 「宿主为这个对象记下的写」。

期望三处对上：

- **对象**：`对象：客户 · #<id>`，与六问第三格同一个类型词与主键；
- **时间**：`YYYY-MM-DD HH:mm:ss UTC±HH:MM`，与六问第二格**同一秒**；
- **谁**：姓名 + `#<id>`，与执行行的调用方同一个人。

> 这是**相关、不是硬链接**：两条轨之间没有共享编号；页面自己的提示与核对 CSV 的表头说明都这么写。
> 失败表现：宿主行没有记操作人（只显示破折号/空）、时间差一秒、对象是别的 id。

### 2.7 跑取数脚本

在仓库根目录：

```powershell
node scripts/n5-acceptance-reading.mjs --execution <executionId> --host http://127.0.0.1:48080 --token <bearer> --tenant 1 --csv D:\Rain6fish\handoff\n5-evidence-2026-11-2x\audit-six-<stamp>.csv --check-csv D:\Rain6fish\handoff\n5-evidence-2026-11-2x\audit-check-<stamp>.csv --sha256 D:\Rain6fish\handoff\n5-evidence-2026-11-2x --out D:\Rain6fish\handoff\n5-evidence-2026-11-2x\reading
```

期望：九行判据全部 `PASS`（`R5`/`R6`/`R8` 给了参数才有），`EXIT 0`。

> **`EXIT 2` 是「无法取数」，不是通过，也不是失败。** 宿主不可达、端点 404、快照缺一段、对象在扫描窗口
> 里找不到，都走这条。看到 2 就把原因抄进场次记录，不要判「验收失败」——但也**不能判通过**。

### 2.8 归档

把以下文件放进同一个证据目录，并用脚本的 `--sha256` 生成清单：

- 录屏文件、五张截图；
- 两份 CSV；
- 脚本的 stdout（或 `--out` 目录里的 `n5-reading-<stamp>.json`）；
- 场次记录（见 §3 表末）。

---

## 3. 判据表（逐项可勾）

> 勾选规则：`[x]` 只在**取到读数且满足期望**时打；取不到写「取不到（原因）」，不写 `[x]`。

### 场次前

- [ ] **P1** 运行时 pin = 三份 pom 同版本，且等于 `yudao-server/pom.xml` 的 `keelbase4j-core` 声明（以 pom 为准；2026-12-04 读 `0.1.22`）。
- [ ] **P2** `check-runtime-pin-bytes.mjs` exit 0（未跳过字节校验）。
- [ ] **P3** 宿主运行产物的 sha256 已记录。
- [ ] **P4** 发起人 A 具名、非开发者、名录答得出名字。
- [ ] **P5** 批准人 B 具名、管理员、B ≠ A。
- [ ] **P6** 场次日期/时段/账号已写进记录。
- [ ] **P7** 录屏已开始；零求助约定已说明；证据目录已建。

### 场次中

- [ ] **O1** A 独立完成一笔真实业务写；B 批准；写已执行。
- [ ] **O2** 同一 `executionId` 下三行齐全：已执行 / 试过 / 已批准。
- [ ] **O3** 批准人具名且是第二人（`R1b` PASS）。
- [ ] **O4** 六问①谁：姓名（账号 #n），不是裸 id。
- [ ] **O5** 六问②何时：带 `UTC±HH:MM` 偏移。
- [ ] **O6** 六问③哪个业务对象：业务名 + 主键 + 掩码名 + 状态，无内部名。
- [ ] **O7** 六问④改成什么：改前与改后（或如实说「宿主现在」），无空白。
- [ ] **O8** 六问⑤谁确认：批准行点名 B；执行行按 §4 G2 的口径写清。
- [ ] **O9** 六问⑥结果：结局词 + 一句含义，不是裸枚举。
- [ ] **O10** 六列 CSV：6 列 / BOM / CRLF / 行数 = 3 / 逐格与屏幕同源。
- [ ] **O11** 八列核对 CSV：8 列 /（可选）说明行 / BOM / CRLF / 行数 = 3。
- [ ] **O12** 内部名被拒（负向，脚本 `R7` 与单测证明）。
- [ ] **O13** `/audit/verify` `valid=true`、`brokenIndex=null`。
- [ ] **O14** 三行各自在 verify 链上，`prevHash` 首尾相接。
- [ ] **O15** 第二入口对象 = 六问第三格。
- [ ] **O16** 第二入口时间 = 六问第二格（同一秒）。
- [ ] **O17** 第二入口谁 = 执行行调用方。
- [ ] **O18** 零求助（记录为 0；若 >0，写明「未达成」）。
- [ ] **O19** 录屏 + 五张截图已归档。
- [ ] **O20** 证据文件 sha256 清单已生成。
- [ ] **O21** 取数脚本 `EXIT 0`（或 `EXIT 1` 且逐条写明哪条红；`EXIT 2` 不得当通过）。
- [ ] **O22** 场次记录含：pin、宿主 jar 哈希、A/B 姓名与账号、executionId、对象、时段、求助次数、脚本文本。
- [ ] **O23** 检查点 11-26：若仍无具名人，按停止条件记录「主目标降级」，不静默延期。
- [ ] **O24** 结论：六问逐格有答，且没有任何一格是「未记录 / 需解释」。

### 场次记录模板

```
日期/时段：
运行时 pin：<以 yudao-server/pom.xml 的 keelbase4j-core 声明为准；2026-12-04 读 0.1.22>
宿主产物：<jar>  sha256=<64 hex>
发起人 A：<姓名>（账号 #<id>）
批准人 B：<姓名>（账号 #<id>）
批准路径：B（宿主写 + 策略 approval；2026-11-21 已定）
业务对象：<类型词> · #<id>
executionId：<uuid>
审计行：已执行 #<id> / 试过 #<id> / 已批准 #<id>
/audit/verify：valid=true，checked=<n>
第二入口：对象 / 时间 / 谁 三项是否对上
求助次数：0
取数脚本：EXIT <0|1|2>；红/取不到的判据：<...>

第五问口径（必须逐字保留，方案 B）：
本次使用方案 B：对 <工具名> 设治理策略 mode=approval。执行行第五格显示
「<A 的姓名> 确认了这次写（本人确认；客户端未记）」——这是运行时按工具的声明级别 R3 写下的，
不是自批。本次实际由第二人 <B 的姓名>（账号 #<B 的 id>）在行动中心批准，见同一 executionId 的批准行
「<B 的姓名> 批准了这次写（这一行本身就是这次裁决；批准人见「谁」）」。第五问的「谁确认」以批准行为准；
执行行的「本人确认」是已知措辞，不是本次操作的实际裁决人。

备注：
```

---

## 4. 已知缺口与口径（N5 前必须知道）

### G1 批准行的 `executionId`

- **0.1.20 及之后**：批准行、试过行、执行行共用同一 `executionId`（`GovernedExecutionEngine#performApproval`）。
- **更早的运行时**：批准行不带。脚本先按 `executionId` 直选；选不到已批准行时，按控制台同一条证据链
  （同工具、五秒内、恰好一行 `tool_confirmation/approved`）补上，并在报告里写明「按工具 + 五秒配上 #n」。
- 影响：按 `executionId` 选三行在 0.1.20 及之后是精确的；在旧版上要读那行说明，不能假装精确。

### G2 策略 `approval` 与第五问（**已裁定走 B**）

**2026-11-21 用户裁定：走 B**（宿主写 + 策略 `approval`）。执行行的「本人确认」作为已知口径逐字写进
场次记录（模板见 §3）；**第五问的「谁确认」以同一 `executionId` 的批准行为准**。下列技术事实不变：

- 运行时把 `authorization.riskStrategy` 取**工具声明的风险级**（`RiskLevel.strategy(tool.riskLevel())`），
  不是**生效的闸**。策略把 R3 工具改成 `approval` 后，`decision` 是「需第二人批准」，
  但线上仍写 `riskStrategy:"confirmation"`、`requiresConfirmation:true`。
- 控制台 `gateFromRow` 据此判 `confirm`，执行行第五问写「本人确认」；**实际是 B 批的**。
  批准行自己会写「这一行本身就是这次裁决」并点名 B。
- 只有声明为 **R4** 的工具才写 `human_approval`，第五问才会自动写「由第二人批准」。
  宿主今天**没有 R4 工具**；运行时示例 `escalate_customer` 是 R4，但对象 `follow_up` 没有宿主操作日志，
  所以方案 A 不采用。
- 脚本遇到这一形时产出一句 `方案 B 的已知口径` 的告诫（不改退出码）；场次记录直接抄那句话或 §1.3 的段落。

### G3 第二入口的宿主模块映射

- 本仓只有 `crm_customer → CRM 客户`（`governanceApi.ts` 的 `BUSINESS_LOG_TYPE`）。
- 其它对象（`follow_up`、`bpm_oa_leave`、`crm_contract`…）的第二入口**取不到数**，脚本报 `无法取数`，
  不报「对不上」。要覆盖更多对象，得在宿主侧补映射（另一个改动）。

### G4 时区

- 宿主操作日志的 `createTime` 是**本机钟面、不带偏移**；控制台与脚本都把它按本机时区渲染成
  `YYYY-MM-DD HH:mm:ss UTC±HH:MM`。
- 脚本与宿主不在同一时区时，第二入口的时间会误判（控制台也一样）。场次里让脚本与宿主跑在同一台机器。

### G5 审计读面最多 1000 行

- `/audit/logs` 的 `offset` 上限 1000，脚本最多扫 5×200。操作后**尽快**取数，不要隔天再找。

### G6 内部名拒绝无法在页面上构造

- 页面只渲染业务词，读者没法输入内部名去试。负向由 `R7`（脚本）与单测证明：
  注入 `crm_customer#1` 后，六列与八列都抛 `CsvLeak`，错误不回显那串名字。

### G7 默认昵称与掩码

- 演示库 `system_users.nickname` 默认是 `KeelBase`，所以「谁」可能显示 `KeelBase（账号 #1）`。
  这是**数据**不是代码；改它属于改宿主种子数据（N6 遗留，未动）。
- 记录名只留首字符（`修****`），这是控制台红线；场次记录不要再把原名抄回来。

### G8 五秒内同工具多笔

- 六问与批准人的配对规则是「同工具、五秒内、**恰好一条**」。同一工具五秒内两笔写/两次裁决时，
  第三问、第五问会如实说「未记录」而不是猜。验收操作一次一笔，避免连点。

### G9 待批行在哪个列表里（2026-11-21 彩排实测）

- **批准行不在 `/ai/my/confirmations`。** `ConfirmationStore.mine` 按设计只返回
  `mode=immediate` 的行（那是「等我本人确认」的列表）；`mode=approval` 的行等的是**别人**，
  由 `GET /ai/confirmations` 队列给出（分页，字段含 `token`、`arguments`、`status`）。
- **发起人读不到队列。** A 调 `/ai/confirmations` 得 403（队列只给管理员/审计读者）；
  这是按设计的收窄，不是故障。A 在自己的助手面只会读到「需要批准」的答复。
- **对验收的影响**：页面流程不受影响——B 在行动中心看到待批并批准即可，不需要 A 持有 token。
  只有想**用接口复现**时才要注意：取 token 的那一步要用 B 的管理员令牌；用 A 的令牌会得到
  空列表（my）或 403（队列），不要读成「没有待批」。
- 彩排读数：A 的 `/ai/my/confirmations` → `[]`；B 的 `/ai/confirmations?page=1&limit=10` →
  1 条 `mode=approval`、`status=pending`、`operator` 为 A。

---

## 5. 取数脚本用法

脚本：`scripts/n5-acceptance-reading.mjs`。它 **import 控制台自己的纯模块**（`sixQuestions.mjs` /
`auditQuery.mjs`），不另写一套六问逻辑；词表是 `0002-governance-ui.patch` 的中文词条镜像，单测逐字对账。

### 5.1 在线（推荐，场次当天）

```powershell
node scripts/n5-acceptance-reading.mjs --execution <executionId> --host http://127.0.0.1:48080 --token <bearer> --tenant 1
```

- `--token` 取浏览器登录后的 `access_token`；也可用环境变量 `KEELBASE_TOKEN`。
- 读的端点：`/audit/verify`、`/audit/logs`、`/ai/tool-effects`、`/ai/confirmations`、`/ai/tools`、
  `/admin-api/keelbase/caller-names`、`/admin-api/keelbase/record-names`、
  `/admin-api/system/operate-log/page`。
- 任何一段取不到 ⇒ 该段 `无法取数`，总退出码 `2`。

### 5.2 离线（先抓一份快照，再反复跑）

```powershell
node scripts/n5-acceptance-reading.mjs --execution <id> --snapshot D:\Rain6fish\handoff\n5-evidence-2026-11-2x\snapshot.json
```

快照形状（缺哪段就报哪段 `无法取数`，不编）：

```json
{
  "capturedAt": "2026-11-21T10:25:00+08:00",
  "verify": { "valid": true, "checked": 612, "brokenIndex": null, "chain": [ { "id": 31, "hash": "…", "prevHash": "…" } ] },
  "rows": [ { "id": 31, "action": "tool_call", "outcome": "executed", "tool": "update_crm_customer", "userId": "1", "executionId": "…", "createdAt": "2026-11-21T02:24:50.123Z", "authorization": "…" } ],
  "effects": [ { "id": 4, "toolName": "update_crm_customer", "resultType": "crm_customer", "resultId": 1, "createdAt": "…", "beforeSnapshot": "…", "afterSnapshot": "…", "targetExists": true, "targetSoftDeleted": false, "executionId": "…" } ],
  "confirmations": [],
  "inventory": [ { "name": "update_crm_customer", "riskLevel": "R3", "requiresConfirmation": true } ],
  "callerNames": { "1": "KeelBase", "2": "张三" },
  "recordNames": { "crm_customer#1": "修****" },
  "businessLog": { "crm_customer#1": [ { "id": 9, "bizId": 1, "userId": 1, "createTime": "2026-11-21 10:24:50" } ] }
}
```

### 5.3 与控制台导出对账

```powershell
node scripts/n5-acceptance-reading.mjs --execution <id> --host http://127.0.0.1:48080 --token <bearer> --csv <六列.csv> --check-csv <八列.csv>
```

核对：BOM、CRLF、列头、列数、数据行数、逐格（多重集比较，不按行序）、内部名。

### 5.4 证据哈希

```powershell
node scripts/n5-acceptance-reading.mjs --sha256 D:\Rain6fish\handoff\n5-evidence-2026-11-2x
```

目录递归、按名字排序，输出 `sha256  字节数  相对路径`。

### 5.5 退出码

| 码 | 含义 | 怎么读 |
|---|---|---|
| `0` | 取到数，全部判据通过 | 可以写「本次验收达成」 |
| `1` | 取到数，至少一条判据不通过 | 按行看是哪一条；不准写成「通过」 |
| `2` | **有一段取不到** | 不是失败，也不是通过；抄下原因，补数或改口径 |
| `64` | 用法错误 | 看 `--help` |

### 5.6 判据代号

| 代号 | 判据 |
|---|---|
| `R1` | 同一 executionId 下三行齐全（已执行/试过/已批准） |
| `R1b` | 批准人具名且是第二人 |
| `R2` | 三行六问逐格有答、无内部名 |
| `R3` | `/audit/verify` valid=true，且选中行都在链上、prev 相接 |
| `R4` | 第二入口对象/时间/谁三项对上 |
| `R5` | 六列 CSV 与屏幕同源（BOM/CRLF/列/行数/逐格） |
| `R6` | 八列核对 CSV（同上，另加说明行） |
| `R7` | 内部名拒绝（负向） |
| `R8` | 证据文件哈希（给了 `--sha256` 才有） |

> 方案 B 下，执行行第五格的「本人确认」**不会**让 `R2` 变红（它是 `answered=true`）；报告会在「告诫」
> 一节产出一句 `方案 B 的已知口径`，写明批准行点名了谁。场次记录照 §3 模板抄。

---

## 6. 今天的读数（2026-11-21）

- **脚本自检**：`node scripts/n5-acceptance-reading.mjs --self-test` → **38/38 通过**。
  覆盖：第二人批准全绿、自批判红、断链判红、缺 verify / 缺台账 / 无来源 / 未知 execution 各 exit 2、
  按对象选三行、旧运行时批准行按工具+五秒配、**方案 B 的已知口径告诫**、CSV 导出与回灌、内部名拒绝、
  sha256、用法错误、valid 但无链节点也判「无法取数」。
- **单测**：`node --test scripts/n5-acceptance-reading.test.mjs` → **9/9 通过**。
  含：zh-CN 词表与补丁逐字对账、两张镜像表与控制台源码对账、自检全绿、缺段/无来源 exit 2、六问逐字、
  **方案 B 的告诫不改退出码**。
- **全量脚本测试**：`node --test scripts/*.test.mjs` → **332 tests / 332 pass / 0 fail**（约 88 s；
  含本次新增的 9 条）。
- **取不到就不通过**：对不可达宿主跑同一命令 → `EXIT 2`，报告逐段写「连不上 <端点>：…」，
  `R1` 记 `无法取数`，没有一条写成 `PASS`。
- **未跑**：真栈浏览器完整验收、需要 JDK/UI/stack 的门禁。这些按任务边界留给验收场次本身。

---

## 7. 还缺什么 / 下一步

1. **具名非开发者与时段**（用户定）。11-26 仍无 ⇒ 按停止条件记录降级。
2. ~~批准路径裁定~~ **已定：走 B**（2026-11-21）。场次记录照 §3 模板逐字写下第五问口径。
   若以后要求执行行自动写「第二人批准」，需要另一个宿主侧补丁（改 `gateFromRow` / `confirmationLine`，
   不碰契约与运行时）—— 不影响本次验收。
3. **一次真栈彩排**：用契约测试或一次性栈把方案 B 跑一遍，确认 `R1`–`R8` 全绿；
   本会话未跑（边界：不跑需要真栈的完整验收）。
4. **第二入口映射扩展**（若要覆盖 `crm_customer` 以外的对象）：宿主侧补 `BUSINESS_LOG_TYPE`，
   另一个改动，本会话未做。
5. **场次当天的网络/端口**：脚本默认 `http://127.0.0.1:48080`，实际端口按部署改；`--token` 从浏览器取。
