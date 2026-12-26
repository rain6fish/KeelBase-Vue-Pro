# Vue-Pro 全量脚本测试复跑（2026-12-26）

- 仓库：`D:/Rain6fish/KeelBase-Vue-Pro`，工作区干净（跑前 `git status --porcelain` 0 行）
- 起点 tip：`1d98e41881`；跑测期间另一会话落了 `97555b4c76`（只含 IM 管理端审计的 Java 源码与测试，`scripts/` 零差异），终点 tip `97555b4c76`
- 方式：`node --test` 逐文件**串行**单跑（避免脚本测试并发串扰，见 12-25 `push-all-repos` 那次的教训）
- 未改代码、未起 Docker、未推送、未提交；跑后工作区仍干净

## 1. 结论

**67 个 `scripts/*.test.mjs` 全跑完：580 例，570 通过，0 失败，10 跳过（按设计），0 个文件非零退出。**
上午四次合并（BL-125 预检、BL-95 面板、D141 MCP 发布、MES 审计）没有互相踩：脚本面全绿，无一例失败需要归因。

与 12-15 基线对照：`531 例 / 521 过 / 10 跳过 / 0 红` → 现在 `580 / 570 / 10 / 0`；跳过数相同，增量全是新用例。

## 2. 「起栈」分类：一条都没有被跳过

按「文件头 + 关键字」逐个判，本仓 67 个测试**没有一个起真栈或真 Docker**。三类需要甄别的：

| 类别 | 文件 | 实际行为 | 处理 |
|---|---|---|---|
| 本机临时 HTTP 假宿主 | `ai1-tenant-b-leak-proxy`、`bind-ai1-console-assistant-kb`、`check-runtime-pin-bytes`、`host-up`、`run-ai1-tenant-b-scenarios`、`seed-ai1-embedding-model` | `http.createServer` 绑 `127.0.0.1:0`（系统分配端口），只答被测脚本用到的那几条路由 | 照跑；不占固定端口、不碰 BL-112 的栈 |
| 假 Docker / 假二进制 | `host-up`（`PATH` 前置假 docker）、`bootstrap-datastore`（假 docker）、`run-server-pool`（假 `java`）、`run-all-scenarios`（一次性 fixture `scripts/`） | 用 shim 捕获调用参数，不执行真 docker/java | 照跑；`docker ps` 无需执行，也没有新容器 |
| 需要已铺好的 UI 检出 | `rendered-copy-components`、`rendered-copy-expressions` | 读 `target/yudao-ui-admin-vue3` 的 Vue 工具链；无检出时**按设计红** | 本机检出在（`node_modules` 98 项），两条均绿 |

补充：BL-95 那份交接件把 `host-up` / `run-server-pool` 当「起栈用例」停了全套复跑 —— 按代码看这两条都不触 Docker（假 docker / 假 `java`），本次已跑绿（17 例）。仅凭关键字判「起栈」会漏跑。

## 3. 今日改动相关的单跑读数

| 文件 | 用例 | 读数 | 耗时 |
|---|---|---|---|
| `m7-preflight-coverage.test.mjs`（BL-125） | 8 | 8 过 / 0 红 | 94 ms |
| `assistant-panel.test.mjs`（BL-95 + `d3198b991f`） | 6 | 6 过 / 0 红 | 142 ms |
| `mcp-publication.test.mjs`（D141，`92348016c6`） | 6 | 6 过 / 0 红 | 543 ms |
| `second-entry-consistency.test.mjs`（D142，`3ebff9948e`） | 10 | 10 过 / 0 红 | 141 ms |
| `yd42-six-questions.test.mjs`（D142 同上） | 49 | 49 过 / 0 红 | 120 ms |
| `check-five-layers` 相关 | — | 本仓无同名脚本；私库 `KeelBase-Private/scripts/check-five-layers.mjs` 静态核对 **PASS=14 / FAIL=0 / SKIP=0**（exit 0，行为不在此脚本内） | — |

## 4. 跳过的 10 例（全部在 `host-up.test.mjs`）

`﹣` 十条全是「真 docker events 捕获」用例（容器消失 / 事件捕获起停 / TERM 路径 / 就绪行 / 暂停与守护进程故障），需 `HOST_UP_REAL_DOCKER` 才跑；默认按设计 SKIP。其余 4 例（`--help` 输入名、bootstrap-only 名被拒）已跑过并绿。跳过口径与 12-15 基线一致（当时也是 10 跳过）。

## 5. 失败归因

无。0 红，故「本次合并且引入 / 既有红 / 环境（缺子模块或二进制）」三类均无对应项。反向可证：排除了「跳过起栈文件」这一干扰项后，无一条是靠跳过换来的绿。

## 6. 未覆盖

- 真栈 / 浏览器验收不在本任务内（归 BL-112）；本报告不含任何 HTTP 真栈读数。
- 未跑 `scripts/gates.mjs`（40 条门禁）、Java 单测与 e2e；本报告只覆盖 `scripts/*.test.mjs`。
- 跑测期间 tip 前移了一笔 IM 审计提交（只动 Java），若之后 `scripts/` 有变动需重跑。

## 附录：逐文件读数（tests / pass / fail / skip / duration_ms）

| 文件 | 用例 | 过 | 红 | 跳过 | ms |
|---|---|---|---|---|---|
| `action-center-page.test.mjs` | 16 | 16 | 0 | 0 | 215 |
| `ai1-knowledge-empty-state.test.mjs` | 6 | 6 | 0 | 0 | 222 |
| `ai1-module-i18n.test.mjs` | 3 | 3 | 0 | 0 | 134 |
| `ai1-tenant-b-leak-proxy.test.mjs` | 5 | 5 | 0 | 0 | 231 |
| `approver-decisions.test.mjs` | 11 | 11 | 0 | 0 | 187 |
| `assistant-panel.test.mjs` | 6 | 6 | 0 | 0 | 142 |
| `audit-chain-page.test.mjs` | 27 | 27 | 0 | 0 | 128 |
| `audit-query.test.mjs` | 37 | 37 | 0 | 0 | 160 |
| `bind-ai1-console-assistant-kb.test.mjs` | 8 | 8 | 0 | 0 | 3493 |
| `bootstrap-datastore.test.mjs` | 1 | 1 | 0 | 0 | 14272 |
| `boundary-keeper.test.mjs` | 6 | 6 | 0 | 0 | 238 |
| `boundary-page.test.mjs` | 19 | 19 | 0 | 0 | 165 |
| `business-log-mapping.test.mjs` | 5 | 5 | 0 | 0 | 10109 |
| `caller-names.test.mjs` | 4 | 4 | 0 | 0 | 117 |
| `capabilities-profile.test.mjs` | 5 | 5 | 0 | 0 | 174 |
| `check-ci-jobs.test.mjs` | 11 | 11 | 0 | 0 | 1608 |
| `check-commit-order.test.mjs` | 12 | 12 | 0 | 0 | 9494 |
| `check-exempt-claims.test.mjs` | 9 | 9 | 0 | 0 | 46297 |
| `check-runtime-pin-bytes.test.mjs` | 1 | 1 | 0 | 0 | 2734 |
| `check-sql-aliases.test.mjs` | 9 | 9 | 0 | 0 | 1019 |
| `check-ui-skin.test.mjs` | 3 | 3 | 0 | 0 | 48641 |
| `check-ungoverned-tool-beans.test.mjs` | 15 | 15 | 0 | 0 | 1896 |
| `console-role.test.mjs` | 4 | 4 | 0 | 0 | 105 |
| `conversation-titles-check.test.mjs` | 1 | 1 | 0 | 0 | 287 |
| `conversation-trace-page.test.mjs` | 5 | 5 | 0 | 0 | 107 |
| `effect-callers.test.mjs` | 11 | 11 | 0 | 0 | 125 |
| `embedding-stub.test.mjs` | 5 | 5 | 0 | 0 | 171 |
| `gates-ui-detection.test.mjs` | 4 | 4 | 0 | 0 | 174 |
| `gates.test.mjs` | 28 | 28 | 0 | 0 | 169 |
| `governance-registry.test.mjs` | 6 | 6 | 0 | 0 | 591 |
| `home-page.test.mjs` | 3 | 3 | 0 | 0 | 131 |
| `host-up.test.mjs` | 14 | 4 | 0 | 10 | 6622 |
| `i18n-key-coverage.test.mjs` | 4 | 4 | 0 | 0 | 297 |
| `i18n-no-hardcoded-cjk.test.mjs` | 2 | 2 | 0 | 0 | 101 |
| `i18n-no-markdown.test.mjs` | 2 | 2 | 0 | 0 | 118 |
| `m7-no-model-key-copy.test.mjs` | 3 | 3 | 0 | 0 | 99 |
| `m7-preflight-coverage.test.mjs` | 8 | 8 | 0 | 0 | 94 |
| `mcp-publication.test.mjs` | 6 | 6 | 0 | 0 | 543 |
| `menu-popup-close.test.mjs` | 6 | 6 | 0 | 0 | 99 |
| `n5-acceptance-reading.test.mjs` | 12 | 12 | 0 | 0 | 350 |
| `n6-entry-alignment.test.mjs` | 6 | 6 | 0 | 0 | 107 |
| `operate-log-detail-readings.test.mjs` | 6 | 6 | 0 | 0 | 100 |
| `operate-log-readings.test.mjs` | 6 | 6 | 0 | 0 | 130 |
| `operation-audit-who.test.mjs` | 3 | 3 | 0 | 0 | 99 |
| `p0-4-quartz-jobs.test.mjs` | 5 | 5 | 0 | 0 | 383 |
| `pending-initiator-join.test.mjs` | 9 | 9 | 0 | 0 | 118 |
| `psql-helper.test.mjs` | 21 | 21 | 0 | 0 | 109 |
| `read-face-names.test.mjs` | 10 | 10 | 0 | 0 | 156 |
| `read-face-probe.test.mjs` | 6 | 6 | 0 | 0 | 104 |
| `record-names.test.mjs` | 7 | 7 | 0 | 0 | 112 |
| `rendered-copy-components.test.mjs` | 2 | 2 | 0 | 0 | 6080 |
| `rendered-copy-expressions.test.mjs` | 2 | 2 | 0 | 0 | 6462 |
| `repo-cleanup-dryrun.test.mjs` | 13 | 13 | 0 | 0 | 436 |
| `run-ai1-tenant-b-scenarios.test.mjs` | 19 | 19 | 0 | 0 | 891 |
| `run-all-scenarios.test.mjs` | 2 | 2 | 0 | 0 | 60149 |
| `run-server-address.test.mjs` | 2 | 2 | 0 | 0 | 22425 |
| `run-server-pool.test.mjs` | 3 | 3 | 0 | 0 | 6491 |
| `scan-cap.test.mjs` | 5 | 5 | 0 | 0 | 168 |
| `second-entry-consistency.test.mjs` | 10 | 10 | 0 | 0 | 141 |
| `second-entry-unify.test.mjs` | 5 | 5 | 0 | 0 | 106 |
| `seed-ai1-embedding-model.test.mjs` | 5 | 5 | 0 | 0 | 981 |
| `tool-vocabulary.test.mjs` | 5 | 5 | 0 | 0 | 738 |
| `tools-page.test.mjs` | 5 | 5 | 0 | 0 | 1121 |
| `trace-step-vocab.test.mjs` | 4 | 4 | 0 | 0 | 370 |
| `trigger-uniqueness.test.mjs` | 15 | 15 | 0 | 0 | 1943 |
| `yd42-six-questions.test.mjs` | 49 | 49 | 0 | 0 | 119 |
| `yd45-approver-join.test.mjs` | 12 | 12 | 0 | 0 | 116 |

合计：67 文件 / 580 例 / 570 过 / 0 红 / 10 跳过。逐文件原始日志在共享笔记目录 `vpro-scripts-20261226/logs/`（不入库）。
