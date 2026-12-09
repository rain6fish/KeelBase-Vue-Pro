# W20 · 合并前复验（2026-12-09）

状态：**已复验，建议合并**；本分支**未推送、未合 `main`**。
分支：`w20-merge-ready`（worktree `w20-merge-ready-00996a`）。
源分支：`claude/w20-negative-verify-3210a4`（两笔提交 `897cc75480`、`2c56340f8d`）。
证据等级：**E3**（本会话在当前 main 上重建栈自跑；仍非 E4，未经第二人独立复现）。

## 1. 接入方式与结果

以当前 main 为基线（本 worktree 的 `main` 为 `8676869d31`，与任务所指 `11bbcf468c` **同父同树**：
两者父提交均为 `9175ba4189` + `0fdfc9093d`），新建分支后逐笔 cherry-pick：

| 源提交 | 新分支提交 | 内容 |
| --- | --- | --- |
| `897cc75480` | `e669fd190a` | 新增脚本 + 首版 handoff |
| `2c56340f8d` | `77e8a1a4d0` | 重建栈后的 handoff 更正 |

- **无冲突**，cherry-pick 两次均一次通过。
- 仓库的 post-commit 钩子在提交后改写了时间戳，故新哈希与 cherry-pick 当场打印的不同；
  已复核**文件内容与源分支逐字节一致**：
  `git diff --quiet claude/w20-negative-verify-3210a4 HEAD -- scripts/run-negative-business-state-scenarios.mjs handoff/w20-negative-verify-2026-12-08.md` → exit 0。
- 源分支没有第三笔提交（`2c56340f8d..claude/w20-negative-verify-3210a4` 为空）。
- 提交信息保持原样，英文块在前、中文块在后，**无 `Co-Authored-By`**。

### diff stat（相对当前 main）

```
 handoff/w20-negative-verify-2026-12-08.md         | 171 ++++++++++++
 scripts/run-negative-business-state-scenarios.mjs | 462 ++++++++++++++++++++++
 2 files changed, 633 insertions(+)
```

只有这两份文件，与任务预期一致。

## 2. 静态校验

| 检查 | 命令 | 结果 |
| --- | --- | --- |
| 语法 | `node --check scripts/run-negative-business-state-scenarios.mjs`（Node v24.22.2） | **exit 0** |
| 同伴测试 | 查找 `*.test.mjs` 中引用本脚本 | **无**；仓库也没有针对 `scripts/` 的 lint 配置 |
| CI 引用 | 全仓 grep 脚本名 | **无** GitHub/Gitee workflow 引用 |
| 依赖文件 | `scripts/admin-credential.mjs`、`bootstrap-gates-datastore.sh`、`run-server.sh` | 均在当前 main 上存在 |
| 凭据接口 | `admin-credential.mjs` 导出 `ADMIN_USER` / `resolveAdminPassword(psql)` | 与脚本调用一致 |
| 被测工具 | `ProductsTools.java` 返回 `create_generated_products` | 存在，且自 W20 基线以来未改动 |
| 运行时版本 | `yudao-server/pom.xml` 的 `keelbase4j-core` | `0.1.22`，与源 handoff 一致 |

### handoff 与脚本一致性

- handoff 的脚本路径 `../scripts/run-negative-business-state-scenarios.mjs`、命令里的脚本名、
  环境变量（`HOST_URL` / `PG_CONTAINER` / `PG_DB` / `W20_RED_CONTROL`）与脚本实现一致。
- 断言计数：脚本共 47 处 `check(`；绿跑路径上有 3 处在「撤销被拒」分支不执行，另有 1 处直接 `ok(`，
  故 **45 条** —— 与 handoff 的 `pass=45` 吻合；红跑 45 条中 34 通过、11 失败，与 `pass=34 fail=11` 吻合。
- 退出码口径与脚本头注释一致：0 通过、1 断言失败/红跑未变红、2 判不了、4 撤销场景 UNMET。

### 当前 main 相对 W20 基线的变化

`35ffc6eedd..8676869d31` 共 8 个文件（MCP 认证闸、审计文档、six-questions、AI 模块安全配置等），
与本次两笔提交的路径**无重叠**。其中唯一可能影响端点的
`yudao-module-ai/.../SecurityConfiguration.java` 改动只在 `spring.ai.mcp.server.enabled=true` 时生效，
默认关，脚本所用 `/ai/chat`、`/ai/confirmations`、`/ai/tool-effects` 不受影响。

## 3. 真栈复跑（当前 main）

### 环境

| 项 | 值 |
| --- | --- |
| 代码 | 当前 main 树（`8676869d31`） |
| 构建 | `JAVA_HOME=D:/Develop/jdk-25 mvn -pl yudao-server -am -DskipTests package` → **BUILD SUCCESS**，7:53 min |
| JDK | Temurin 25.0.4.1 |
| 运行时 | `keelbase4j-core 0.1.22` |
| 数据存储 | `w20m-pg` / `w20m-redis`，`127.0.0.1:39895` / `39896`，库 `w20m_gates`（**212 表**） |
| 宿主 | `http://127.0.0.1:48163` |
| 运行时字节核对 | `KEELBASE_SKIP_RUNTIME_BYTES=1`（**未核对**发布字节） |

复跑使用独立容器名与端口，避开同机另两套并发栈（`w23-*` 39881/39882、`w20v-*` 39883/39884）。

### 起栈命令与退出码

```bash
PG_CONTAINER=w20m-pg REDIS_CONTAINER=w20m-redis PG_PORT=39895 REDIS_PORT=39896 \
  HOST_PORT=48163 PG_DB=w20m_gates bash scripts/bootstrap-gates-datastore.sh
# 首次 exit 1：PG 初始化竞态，pg_isready 提前返回，CREATE DATABASE 撞「已存在」；
# 容器就绪后重跑同一命令 → exit 0，表数 212。这是环境竞态，不是脚本或业务缺陷。

JAVA_HOME=D:/Develop/jdk-25 PG_PORT=39895 PG_DB=w20m_gates REDIS_PORT=39896 PORT=48163 \
  KEELBASE_SKIP_RUNTIME_BYTES=1 bash scripts/run-server.sh &
# GET /app/capabilities -> 200
```

### 绿跑

```bash
HOST_URL=http://127.0.0.1:48163 PG_CONTAINER=w20m-pg PG_DB=w20m_gates \
  node scripts/run-negative-business-state-scenarios.mjs
# exit 0；pass=45 fail=0 unmet=0
# READING {"marker":"w20-1796772375344","redControl":false,"pass":45,"fail":0,"unmet":0,
#          "products":{"count":2,"uniqueNames":1},"sideEffects":2,"writeClaims":2,
#          "auditRows":11,"confirmations":3}
# 审计链：{"valid":true,"checked":11,"tableRows":11,"brokenIndex":null}
```

三场景读数与 2026-12-08 干净重跑一致：

1. **拒绝后业务行不变**：`products` 0→0、整表 md5 `empty`→`empty`、`side_effects` 0→0、
   新增 `write_claims` 0、已执行审计 0；确认行 `pending`→`declined`。
2. **重试不重复写**：批准后业务行 1、唯一名 1、副作用 1、写占位 `1|settled`、已执行审计 1；
   同一 token 重试答 `already decided`，各项仍 1/1/1/1。
3. **撤销补偿完整**：`DELETE /ai/tool-effects/{id}` → HTTP 200 `revoked=true`；
   账本 `executed`→`revoked`，新增 1 条 `effect_revoke` 审计；业务面 1→0，
   物理行 `deleted=1`；写占位仍 `1|settled`；审计链 `valid=true checked=11`。

### 注入式红跑

```bash
HOST_URL=http://127.0.0.1:48163 PG_CONTAINER=w20m-pg PG_DB=w20m_gates W20_RED_CONTROL=1 \
  node scripts/run-negative-business-state-scenarios.mjs
# exit 1；pass=34 fail=11 unmet=0（按预期转红）
```

11 条失败行与源 handoff 列举的完全一致（拒绝场景 6 条、重试场景 2 条、撤销场景 3 条），
其中场景 1 的 md5 期望 `empty`、实得 `07bda1c5...`（注入行的具体哈希随数据而变，不影响语义）。

### 第二轮独立复跑（2026-12-09 追加）

在同一构建产物上再起一套**全新**数据栈（`w20m2-pg` / `w20m2-redis`，`39897` / `39898`，
宿主 `48164`，库 `w20m2_gates`，**212 表**），重跑两遍：

| 跑次 | 退出码 | 读数 |
| --- | --- | --- |
| 绿跑 | 0 | `pass=45 fail=0 unmet=0`；审计链 `valid=true checked=11 tableRows=11` |
| 红跑 | 1 | `pass=34 fail=11 unmet=0`；11 条失败行与首轮完全一致 |

两轮独立重建栈的读数**逐项一致**。

### 收尾

- 两套栈均已拆除（第一轮 `w20m-*` / 48163，第二轮 `w20m2-*` / 48164）。
- 宿主 PID 40912、32004 已终止，`48163` / `48164` 无 LISTENING。
- 容器 `w20m-pg`、`w20m-redis` 已删除；`docker ps -a` 无 `w20m-*`。
- 两个匿名卷 `1ba0dc141c60…`（PG）、`eaf85970a603…`（Redis）随容器一并删除，已核对不存在。
- `39895` / `39896` 无 LISTENING。

## 4. 合并建议

**建议合并**。理由：

- 两笔提交在当前 main 上**零冲突**，文件内容与源分支逐字节一致；
- 静态依赖（凭据脚本、被测工具、运行时版本）在 main 上均成立；
- 当前 main 的真栈复跑读数与源 handoff **完全一致**（绿 45/0/0、红 34/11/0）；
- 新增文件与近期 main 改动无路径重叠，MCP 相关改动默认关。

合并方式：保留两笔提交或压成一笔均可；若压成一笔，建议保留「脚本 + handoff」的完整说明。

## 5. 风险与未做项

1. **聚合门禁会自动纳入本脚本**：`scripts/run-all-scenarios.sh` 按 `run-*-scenarios.mjs` 通配自动发现，
   新脚本无需登记即会接在 `ORDER` 之后按字母序执行。脚本按标记/会话 id 收束数据、只比较前后一致性，
   预计可与其他门共存；但**尚未在聚合序列里实跑过**，这是唯一未验证的集成面。
2. **E4 未做**：没有第二人/干净链环境复现，本页为 E3。
3. **发布运行时字节未核**：`KEELBASE_SKIP_RUNTIME_BYTES=1`，不能声称跑的是发布字节。
4. **首次灌库竞态**：`bootstrap-gates-datastore.sh` 在 PG 初始化期可能提前判定 ready 并因重复建库退出；
   重跑即恢复。若 CI/他人脚本化调用，建议重试一次或等待 PG 完全就绪。
5. **撤销口径**：恢复按逻辑删除验证（`deleted=1`、业务面不可见）；物理行消失未验证。
6. **未推送、未合 main**：本分支只做了提交，没有 push，也没有动 `main`。
