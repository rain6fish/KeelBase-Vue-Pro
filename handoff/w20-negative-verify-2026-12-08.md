# W20 · 负向业务状态三场景真栈验证（2026-12-08）

证据等级：**E3**（作者自跑；不是 E4，未经第二人独立复现）。
分支：`claude/w20-negative-verify-3210a4`（worktree `w20-negative-verify-3210a4`），未推送、未合 `main`。
脚本：[`scripts/run-negative-business-state-scenarios.mjs`](../scripts/run-negative-business-state-scenarios.mjs)

被测写：生成模块的 `create_generated_products`（R3、`resultType=products`）。它由 AI 回合扣下、经
`/ai/my/confirmations/{token}/decide` 裁决、批准后落一行 `products`，宿主补偿器在撤销时删掉那一行。

## 共享库干扰与重取（先说清）

第一套栈跑到一半时，另一路同样被派发 W20 的会话于 **20:01:38** 对同一个 `w20_gates` 库跑过
`run-generated-module-scenarios.mjs`（该脚本开头 `truncate ai_audit_logs`），20:02:00 又发过一次
`/ai/chat`（GBK 编码失败，未执行业务写）。第一套栈上另有一次因脚本自身审计链读数取值无防御而空指针退出的试跑。

为避免基线争议，**整套栈已从零重建**（新容器、新卷），在 20:11–20:15 期间无其他写入者的情况下，
把三场景与注入式红跑**全部重跑**。本页只保留这一次干净重跑的读数；第一套栈的读数作废。

## 栈与前置

| 项 | 值 |
| --- | --- |
| 数据存储 | 重建后的 `w20-pg` / `w20-redis`，`127.0.0.1:39891` / `39892`，库 `w20_gates`（212 表） |
| 宿主 | `http://127.0.0.1:48161` |
| 构建 | 本 worktree 当前 tip：`mvn -pl yudao-server -am -DskipTests package`，**BUILD SUCCESS**，11:23 |
| JDK | Temurin 25.0.4.1（`JAVA_HOME=D:/Develop/jdk-25`） |
| 运行时 | `keelbase4j-core 0.1.22` |
| 业务代码 | 未改 |
| 租户拦截器 | 未关闭、未绕过 |

> `KEELBASE_SKIP_RUNTIME_BYTES=1`：本跑**未核对** jar 里的运行时是否为发布字节；读数只说明这份本地构建的产物。

## 命令与退出码

```bash
# 1) 独立数据存储（避开 48171/48191；重建后重灌）
PG_CONTAINER=w20-pg REDIS_CONTAINER=w20-redis PG_PORT=39891 REDIS_PORT=39892 \
  HOST_PORT=48161 PG_DB=w20_gates bash scripts/bootstrap-gates-datastore.sh
# exit 0；表数 212

# 2) 宿主
JAVA_HOME=D:/Develop/jdk-25 PG_PORT=39891 PG_DB=w20_gates REDIS_PORT=39892 PORT=48161 \
  KEELBASE_SKIP_RUNTIME_BYTES=1 bash scripts/run-server.sh &
# GET /actuator/health -> 200

# 3) 三场景（干净绿跑）
HOST_URL=http://127.0.0.1:48161 PG_CONTAINER=w20-pg PG_DB=w20_gates \
  node scripts/run-negative-business-state-scenarios.mjs
# exit 0；pass=45 fail=0 unmet=0

# 4) 注入式红跑对照
HOST_URL=http://127.0.0.1:48161 PG_CONTAINER=w20-pg PG_DB=w20_gates W20_RED_CONTROL=1 \
  node scripts/run-negative-business-state-scenarios.mjs
# exit 1；pass=34 fail=11 unmet=0（按预期转红）
```

## 场景 1 · 拒绝后业务行不变

做法：`添加生成产品 <marker>` → 扣下待确认 → `decline`。

| 读数 | 拒绝前 | 拒绝后 |
| --- | --- | --- |
| `confirmation_requests` | `pending`（`mode=immediate`，`tool_name=create_generated_products`，`args_json` 含本轮标记） | `declined` |
| `products` 行数 | 0 | 0 |
| `products` 整表 md5 | `empty` | `empty` |
| `side_effects` 行数 | 0 | 0 |
| 本会话 `side_effects` | 0 | 0 |
| 新增 `write_claims`（高于本轮 floor） | — | 0 |
| 本会话已执行写审计 | — | 0 |

拒绝裁决答复：HTTP 200，`data.ok=true`、`data.success=false`、`data.resultId=null`。

结论：**达成**。拒绝没有改动业务行，没有新增副作用，也没有留下「执行过」的审计。

## 场景 2 · 重试不产生重复写

做法：`添加生成产品 <marker>` → 扣下 → 批准 → 用同一 token 再提交一次批准。

| 读数 | 批准后 | 重试后 |
| --- | --- | --- |
| `products` 行数（本轮标记） | 1 | 1 |
| `products` 唯一名计数 | 1 | 1 |
| 落库业务行 id | 1 | 1 |
| `side_effects`（本会话） | 1 | 1 |
| 副作用行 | `id=1`, `result_type=products`, `result_id=1`, `revoke_class=local_compensate`, `revoke_status=executed` | 不变 |
| `write_claims`（该 effect） | `1|settled` | `1|settled` |
| `ai_audit_logs` 已执行（本会话、该工具） | 1 | 1 |

重试答复：HTTP 200，`data.ok=false`、`data.message="already decided"`。

结论：**达成**。重试没有第二条业务行、第二条副作用、第二条写占位或第二次已执行审计。

## 场景 3 · 撤销补偿完整

做法：再落一笔 `products` 写（业务行 id 2、副作用 id 2）→ 调控制台撤销入口
`DELETE /ai/tool-effects/2`。

| 读数 | 撤销前 | 撤销后 |
| --- | --- | --- |
| 撤销端点 | — | HTTP 200，`data.revoked=true`、`revokeStatus=revoked` |
| `side_effects.revoke_status` | `executed` | `revoked` |
| 新增 `effect_revoke` 审计（高于 floor） | — | 1 |
| `products` 业务面（`deleted=0`）行数（id=2） | 1 | 0 |
| 本轮唯一名在业务面 | 1 | 0 |
| 物理行 | `id=2, deleted=0` | `id=2, deleted=1` |
| `write_claims`（该 effect） | `1|settled` | `1|settled`（运行时撤销后不改写占位状态） |
| 审计链（绿跑内） | — | `valid=true`, `checked=11`, `tableRows=11` |

结论：**达成**。账本读 `revoked` 与目标在业务面不可见一致；恢复是**逻辑删除**层面的恢复
（`deleted=1`），物理行仍在。`write_claims` 保持 `settled` 是本次观测到的读数，不是补偿动作。

## 可证伪性 · 注入式红跑对照

`W20_RED_CONTROL=1` 在断言取样处注入反证：

- 场景 1：注入业务行 + 一条 `side_effects` + 一条 `write_claims` + 一条「已执行」`ai_audit_logs`；
- 场景 2：注入一行同标记业务行；
- 场景 3：把已逻辑删除的目标复活（`deleted=0`）。

读数：**exit 1，fail=11**。失败行包括：

```
FAIL  拒绝前后业务表行数一致 — expected [0], got [1]
FAIL  拒绝前后业务表整表 md5 一致 — expected [empty], got [6b7272d1...]
FAIL  拒绝前后 side_effects 行数一致 — expected [0], got [1]
FAIL  拒绝后本会话没有副作用行 — expected [0], got [1]
FAIL  拒绝后没有新增写占位 — expected [0], got [1]
FAIL  拒绝后没有已执行的写审计 — expected [0], got [1]
FAIL  [2] 最终业务行仍恰好一行 — expected [1], got [2]
FAIL  [2] 最终唯一名仍恰好一个 — expected [1], got [2]
FAIL  [3] 撤销后目标行不在业务面（deleted=0 计 0） — expected [0], got [1]
FAIL  [3] 撤销后本轮唯一名在业务面计 0 — expected [0], got [1]
FAIL  [3] 补偿读数与目标状态一致（revoked ⇒ 目标不可见） — expected [true], got [false]
```

结论：三场景的核心断言都能转红。红跑会故意把注入的审计行写进链再删掉，跑完后链会校验失败；
**绿跑结束时链是 `valid=true`（11 行）**，红跑只在一次性栈上做。

## 证据点汇总

| 证据点 | 场景 1 | 场景 2 | 场景 3 |
| --- | --- | --- | --- |
| `products` 唯一名计数 | 0 → 0 | 1 → 1 | 1 → 0（业务面） |
| `side_effects` | 无新增 | 恰好 1 条，指向落库行 | `executed` → `revoked`，审计 +1 `effect_revoke` |
| `write_claims` | 无新增 | `1|settled` | `1|settled`（不变） |
| `ai_audit_logs` | 已执行 0 | 已执行 1，重试后仍 1 | 新增 `effect_revoke` 1 |
| `confirmation_requests` | `pending` → `declined` | `pending` → `approved`；重试 `already decided` | `pending` → `approved` |

## 收尾与残留核对

- 宿主 PID 33384 已终止；`48161` 无 LISTENING。
- 容器 `w20-pg`、`w20-redis` 已删除；`docker ps -a` 无 `w20-*`。
- 干净栈的两个匿名卷已删除：
  - `3cf7c1aded52c1102853caa02426beb45e1b0d8c9e13394ecf6c78177cd31e6b`（PG，`global/1262` 内含库名 `w20_gates`）
  - `5027aef54180d7e2b1c8abe702febdafb9d0e0784538121d3248439610610dba`（Redis，空）
  - 同时间窗内别的会话的卷未动。
- `39891` / `39892` 无 LISTENING。

## 未达成 / 未覆盖

未达成项：**无**（三场景均达成）。

未覆盖项：

1. **E4 未做**：没有第二人/干净环境复现，本页全部读数为作者自跑（E3）。
2. **运行时字节未核**：`KEELBASE_SKIP_RUNTIME_BYTES=1`，不能声称跑的是发布版运行时。
3. 场景 1 只用了「拒绝确认」这一种可复现的拒绝；越权与参数校验失败两条未做。
4. 只覆盖单租户（`tenant-id: 1`）与 admin 调用方；跨租户/非管理员未纳入本轮。
5. 撤销恢复按**逻辑删除**验证（`deleted=1`、业务面不可见）；若验收口径要求物理行消失，这一条**未验证**。
6. 撤销后 `write_claims` 仍为 `settled`；本轮把它当读数记录，没有把它当补偿动作断言。
7. 第一套栈在 20:01:38 被另一路 W20 会话碰过（见文首）；本页读数已全部改为重建栈上的重跑结果。
