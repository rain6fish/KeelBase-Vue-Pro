# 移动 BFF 真栈验证（E3）

> 日期：2026-12-07　|　分支：`claude/mobile-bff-f0366a`　|　结论：**79 项断言全部通过，0 失败**
> 复现脚本：[`scripts/run-mobile-bff-scenarios.mjs`](../scripts/run-mobile-bff-scenarios.mjs)
> 契约文档：[`handoff/mobile-bff-contract-2026-12-07.md`](mobile-bff-contract-2026-12-07.md)

## 1. 栈与前提

| 项 | 值 |
|---|---|
| 启动命令 | `bash scripts/dev-up.sh up --rebuild --no-ui --skip-runtime-bytes` |
| 宿主 | `http://127.0.0.1:48191`，JDK 25，`yudao-server.jar` 548,889,651 字节 |
| 数据库 | PostgreSQL 17（pgvector），容器 `keelbase-yudao-pg`，库 `ruoyi-vue-pro` |
| Redis | 容器 `keelbase-yudao-cache`，端口 56389 |
| 租户 | `tenant-id: 1` |
| 管理员 | `admin` / `admin123`（上游 schema 里的默认口令；本机未灌 `keelbase-demo-accounts.sql`） |
| 构建 | `-pl yudao-server -am -DskipTests`，`yudao-module-mobile` 编译 2.3s 并打进 jar |

**本地 schema 的一个已知缺口**：`bootstrap-datastore.sh` 只灌上游主 SQL，里面没有宿主的 `bpm_*` 扩展表；部署清单
`deploy/demo-ecs/seed-manifest.txt` **刻意跳过** `sql/keelbase-bpm.sql`。第一次部署 BPM 模型因此 500：
`relation "bpm_process_definition_info_seq" does not exist`。验证脚本现在会在检测到表缺失时**幂等加载**
`sql/keelbase-bpm.sql`（该文件全部是 `create ... if not exists`）。这是本地测试环境的补齐，不是产品代码改动。

## 2. 跑法与结果

```bash
bash scripts/dev-up.sh up --rebuild --no-ui --skip-runtime-bytes
node scripts/run-mobile-bff-scenarios.mjs
```

```text
== result: 79 passed, 0 failed ==
EXIT=0
```

脚本造的东西：经 `/bpm/model/create` + `/bpm/model/deploy` 部署一个真实的单用户任务 BPMN 模型
（`mobileBffVerify`，候选人策略 36 = 发起人），起三条真实例；直接插入三条 `system_notify_message`（带本轮标记）。
收尾删除带标记的站内信，并撤回转办后仍在运行的实例；通过/驳回的实例按引擎规则留在历史表。

## 3. 端点证据

### 3.1 `GET /app/policy`

```json
{
  "code": 0,
  "data": {
    "features": { "approvals": true, "inbox": true, "org": false, "aiGovernance": false },
    "minSupportedVersion": "1.0.0",
    "serverTime": "2026-12-07T13:30:40.7201123+08:00"
  },
  "msg": ""
}
```

断言：`code=0`、`minSupportedVersion` 非空、`features` 为对象、`serverTime` 带时区。

### 3.2 `GET /home`

断言：`code=0`；`todoCount >= 3`（三条真实待办）；`unreadMessageCount >= 3`（三条真实站内信）；
`degraded` 为数组；`serverTime` 带时区。

### 3.3 `GET /approvals/todo`

断言：`code=0`；三条真实任务 id 都在列表里；`pageSize=50` 原样回显；条目 id 是字符串。

### 3.4 `GET /approvals/{taskId}`

断言：`code=0`；返回的 `taskId` / `processInstanceId` 与真实任务一致；`actions` 含
`approve/reject/transfer`；`processInstance.id` 存在；`history` 为数组；`form` 为对象；`serverTime` 带时区。

### 3.5 `POST /approvals/{taskId}/actions`

| 场景 | 结果 |
|---|---|
| 不带 `Idempotency-Key` | `code=1098000001` |
| `approve` + key | `code=0`，`accepted=true`，`action=approve` |
| 同 key 同 body 重放 | `code=0`，返回同一 `taskId` 与 `accepted` |
| 同 key 换 body（reject） | `code=1098000004`（键复用被拒） |
| 通过后引擎行 | `act_ru_task` 中任务已消失；`act_hi_procinst.end_time_` 非空 |
| `reject` + reason + key | `code=0`，`accepted=true`，任务消失 |
| `transfer` 给用户 100 + reason + key | `code=0`，`accepted=true`；`act_ru_task.assignee_ = '100'` |
| 转走后原调用方读详情 | `code=1098000008`（不是自己的任务） |
| 转走后原调用方执行动作 | `code=1098000008` |

### 3.6 `GET /messages` + `POST /messages/read`

断言：三条真实站内信都在未读列表里；`id` 是字符串；`content` 带本轮标记；`readStatus=false`；
`createTime` 带时区。

| 场景 | 结果 |
|---|---|
| 不带 `Idempotency-Key` | `code=1098000001` |
| `ids` 与 `all=true` 同时给 | `code=1098000010` |
| 两者都不给 | `code=1098000009` |
| `ids` + key | `code=0`，`updated=1` |
| 同 key 同 body 重放 | `code=0`，`updated` 与首次相同 |
| 同 key 换 body（all） | `code=1098000004` |
| 数据库行 | `read_status=true` |
| `all=true` + key | `code=0`，`updated>=1`；三条标记行全部 `read_status=true` |

### 3.7 `GET /org/tree`

```json
{
  "code": 0,
  "root": {
    "id": "100", "parentId": "0", "name": "芋道源码", "sort": 0,
    "leaderUserId": "1", "children": 2
  },
  "truncated": false,
  "serverTime": "2026-12-07T13:30:40.9106463+08:00"
}
```

断言：`code=0`；根节点 id 为 `100`；有子节点；响应里**不含** `phone` / `email`；`truncated=false`。

### 3.8 `GET /org/search`

```json
{
  "code": 0,
  "total": 2,
  "pageNo": 1,
  "pageSize": 50,
  "truncated": false,
  "admin": {
    "avatar": "http://test.yudao.iocoder.cn/20260517/blob_1778998103688.png",
    "deptId": "103",
    "deptName": "研发部门",
    "mobile": "188****0272",
    "nickname": "芋道源码",
    "userId": "1"
  },
  "serverTime": "2026-12-07T13:30:41.0926915+08:00"
}
```

断言：`code=0`；能搜到 admin；手机号 `188****0272`（服务端掩码）；响应里**不含** `email` / `username`；
`total` 为数字；空关键词 `code=1098000012`；51 字符关键词 `code=1098000013`；`pageSize=1` 时页内不超过 1 条。

## 4. 发现与边界

1. **错误码在 JSON 里是数字**：契约文档里的 `1_098_000_001` 只是分组写法，实际 `code` 是
   `1098000001`。客户端按数字判读。
2. **`features.org` 默认是 `false`**：org 端点已可用，但策略默认把该功能关着。要让 App-X 展示通讯录，
   需要把 `keelbase.mobile.feature.org` 设为 `true`（或在代码里翻转默认值）。`approvals` / `inbox` 默认为 `true`，
   `aiGovernance` 默认 `false`（该面未实现）。
3. **本地 dev schema 缺 BPM 扩展表**：见 §1。任何本机真栈 BPM 验证都会碰到；脚本已自愈。
4. **`keelbase_bypass_log` 表缺失**：服务端日志里写旁路审计时报警
   `relation "keelbase_bypass_log" does not exist`。不影响移动端点，但本机 `/admin-api/**` 写的旁路留痕没有落库；
   这是宿主自身的本地 schema 缺口。
5. **证据等级是 E3**：作者在本机真栈跑通。E4（非作者在干净环境按 recipe 复现）未做。
6. **未覆盖**：弱网/超时、并发双写同一幂等键的竞争窗口、审批动作部分成功窗口、跨租户负例、App-X 真机联调。

## 5. 栈的保留

验证后主栈仍在 `127.0.0.1:48191` 运行。停止：

```bash
bash scripts/dev-up.sh down
```

连数据存储一起停（共享栈）：

```bash
bash scripts/dev-up.sh down --datastore
```
