# Vue-Pro 待推 14 笔的内容抽查 · 2026-12-27

**结论**：这 14 笔 = 五条并入候选的分支提交（9 笔）+ 其合并提交（5 笔），改动面全是测试 / 脚本 / 文档 / 治理登记表，**不含业务代码、配置文件、凭据、二进制**。扫描无命中。
**最重要的一条**：审计开始时它们已在 **11:23:45 被另一会话按用户指示推上 GitHub 与 Gitee**（`archive-tags` 会话记录：`ad71e60934` 三处一致，走 `KEELBASE_PUSH_OK=1` 放行）。所以本审计是**事后核对**，不是推前闸门；内容不需要回滚，但有 2 处口径差异要记一笔。

## 1. 读数

- 本地 `main` = `origin/main` = `gitee/main` = **`ad71e60934`**（本次 fetch 后三处相同；`ls-remote` 由 archive-tags 会话已核）。
- 14 笔区间：`bcc9f2dcf4..ad71e60934`（`bcc9f2dcf4` = BL-144，08:06 已单独推）。
- 推送时点：远端 ref reflog —— origin 11:23:45、gitee 11:23:58 `update by push`（本机 11:28 读）。
- 合并时点：本机 main reflog —— 09:50:33–09:50:40 五个 `merge made by 'ort'`。
- 汇总：15 文件 **+1278 / −213**。

## 2. 14 笔逐笔

| # | 提交 | 线 | 改动面 | 配置/凭据/大文件 |
|---|---|---|---|---|
| 1 | `822eeb66a0` merge(bl25) | bl25 合并 | — | 无 |
| 2 | `eecfca8054` test(host) 双租户双用户身份 | bl25 | 1 个 Java 测试 +152 | 无 |
| 3 | `5a30d472a1` merge(bl07) | bl07 合并 | 2 文件 +462/−20 | 无 |
| 4 | `0938bd8f7c` test(system) data_scope 日志行断言 | bl07 | Java 测试 +102/−32、`handoff/bl07-dept-probe-2026-12-14.md` +372 | 无（见 §5-①） |
| 5 | `47ae167eaa` test(system) 双向可证伪 | bl07 | 1 Java 测试 +33/−2 | 无 |
| 6 | `0e3f70cdff` docs(bl07) SELF 0 行记现状 | bl07 | 1 文档 +15/−14 | 无 |
| 7 | `895cb7229e` merge(bl23) | bl23 合并 | — | 无 |
| 8 | `7507608ed1` fix(build) 第二次构建等锁 | bl23 | `scripts/build-host-ui.sh` +24/−3 | 无 |
| 9 | `dd4bcf2384` fix(build) 锁超时按十进制读 | bl23 | 同文件 +5 | 无 |
| 10 | `b3298dcdaf` merge(awesome) | awesome 合并 | 7 文件 +107/−39 | 无 |
| 11 | `dc66cc6168` fix(host-up) 现场纯文本 + daemon 原话 | awesome | `host-up.sh`/`host-up.test.mjs`/`HOST-UP.md`/`HOST-UP.zh-CN.md` +53/−16 | 无 |
| 12 | `f8ea090e9b` fix(host-up) 分段计时 + 事件归因 | awesome | 5 文件 +55/−24 | 无 |
| 13 | `ad71e60934` merge(affectionate) | affectionate 合并 | 4 文件 +528/−151 | 无 |
| 14 | `89058119a3` feat(governance) 登记表逐字段校验 | affectionate | `check-ungoverned-tool-beans.mjs` +408/−151、测试 +97、`conformance/ai-execution-paths.tsv` +9（纯注释）、`handoff/registry-field-drift-2026-12-15.md` +165 | 无 |

按线：bl25 2 笔、bl07 4 笔、bl23 3 笔、awesome 3 笔、affectionate 2 笔（各含 1 个 merge）。

## 3. 已知缺口各在哪

| 线 | 在哪 | 状态 |
|---|---|---|
| 五条合并 bl25/bl07/bl23/awesome/affectionate | **在 14 笔内** | 11:23 已推两远端 |
| BL-144（早展开行重取记录名） | `bcc9f2dcf4`，**不在 14 笔** | 08:06 已推两远端 |
| 跨零点 Clock | `0224a24fa6` + merge `b9c40f7c47`，**不在 14 笔** | 12-26 21:23 已推 |
| im 自助 43 条 | `375c38f016`（43 条注解）+ `781e37d9da`（返工），**不在 14 笔** | 12-26 21:23 已推 |
| MES / IoT / GoView / WMS / MP / ERP 管理端审计 | 12-26 各笔（`c458190d95`、`354ecc7d30`、`8b7a04caab`、`517f447181`、`5e1b7e93b0`、`1d98e41881`），**不在 14 笔** | 12-26 11:44 / 21:23 已推 |

全部已上两远端，仓内无「待推但不在这 14 笔」的其它内容（`rev-list origin/main...main` = 0/0）。

## 4. 凭据 / 大文件 / 二进制扫描（区间 `bcc9f2dcf4..ad71e60934` 全 diff）

- 新增行命中 `password=` / `passwd=` / `secret=` / `token=` / `api[_-]?key` / `BEGIN … PRIVATE KEY` / 带口令的 jdbc 串 / `AKIA…`：**0 条**。
- 触及 `.env` / `.pem` / `.key` / `.p12` / `.jks` / `.crt` / `.pfx`：**0 个**。
- 二进制作或单文件改动 >2000 行：**0 个**（最大是 `check-ungoverned-tool-beans.mjs` +408/−151，纯文本）。
- 改动里没有 `.github/workflows`、构建配置、lockfile、密钥类文件。
- 两条新文档（`bl07-dept-probe`、`registry-field-drift`）单独 grep 口令牌式：**0 命中**；23.6 KB / 10.6 KB。
- 新增行里没有 `@Disabled` / `.skip(` / `xit(` / `TODO` / `FIXME`（不削弱门禁）；脚本改动无 `rm -rf` / `sudo` / 管道执行远端内容。
- 14 笔均无 `Co-Authored-By`；作者/提交者均为 `Rain <128766028+rain6fish@…>`；标题行均「英文 — 中文」。

## 5. 两处口径差异（都不是回滚项）

### ① bl07 合并把 373 行探针记录一并带上了 main

- **位置**：`handoff/bl07-dept-probe-2026-12-14.md:1`（新文件 +373，经 `0938bd8f7c` → merge `5a30d472a1` 进 main）。
- **与谁不一致**：`handoff/vpro-merge-prep-20261227.md` 给合并方的话第 ② 条写「bl07 **只取 `RoleDataScopeAuditTest`**，分支另带的 373 行探针记录不进 main」。实际合并是整分支两父合并（`822eeb66a0 ^ 0e3f70cdff`），文档随分支进 main。
- **风险**：低。文档不含凭据，机器路径写成 `D:/Rain6fish/tmp/bl07/`（第 218、398 行），与仓内既有 155 个 handoff 文件同种写法。
- **建议**：保留即可（它记录了 SELF 读 0 行的真栈结论，有留档价值）；若坚持「不进 main」，后续单独 `git rm` 一次即可，不必改写历史。

### ② 合并与推送没有对应认领行

- **位置**：`KeelBase-Private/notes/会话认领约定.md:2136`（5 条并入候选那行），结果格写「未推、未合 main（交接件未提交）」。实际 09:50 已合 main、11:23 已推两远端。
- **风险**：治理口径不一致，无内容风险。推送有用户指示（archive-tags note 记「按用户指示推 origin+gitee」），合并操作方没有留认领行。
- **建议**：补一行「Vue-Pro 14 笔并入并推送（用户指示）」的收口行，或在原行结果格后追一句实际读数；不改历史行文字。

## 6. 认领表 §3 核对

- 全表检索 `🔒` 在途：**0 行现行在途**（命中的都是「原文保留：🔒」的已注销行）。
- 与这 14 笔相关的行：`:2136`（5 条并入准备，已注销）、`:2140`（11 道栈门复跑，已注销）。没有其它会话在这 14 笔触及的文件上留未注销认领。
- 结论：**无别人会话的在途内容混入**。

## 7. 结论

- **可推 / 已推**：14 笔内容干净，可直接推；实际 11:23 已推两远端，**无需任何处理，无回滚项**。
- **需先处理**：0 处硬问题；2 处只记录（§5-① 文档范围差异、§5-② 认领行缺失），都不阻塞。
- **边界**：本审计只读 commit 对象与差异，未运行测试、未起栈；测试读数引用 `vpro-merge-prep-20261227.md` 与 `vpro-stack-gates-20261227.md`。本会话未改代码、未提交、未推送、未合并、未打 tag（本文件除外，未提交）。
