# 移动 BFF v1 契约（`yudao-module-mobile`）

> 日期：2026-12-07　|　分支：`claude/mobile-bff-f0366a`
> 依据：`KeelBase-App-X/docs/architecture.md` §4.2–4.4；`企业通用交付底座-一页能力复用矩阵与验收场景_2026-12-07.md` §4「现在做」第 2、3 项。
> 范围：policy、home、审批待办/详情/动作、站内信列表/已读、组织树/搜索。
> 真栈验证：2026-12-07，79/79 断言通过（E3），见 [mobile-bff-realstack-2026-12-07.md](mobile-bff-realstack-2026-12-07.md)。

## 1. 模块位置与形态

| 项 | 值 |
|---|---|
| Maven 模块 | `yudao-module-mobile`（`jar`） |
| Java 包 | `cn.iocoder.yudao.module.mobile` |
| 端点前缀 | `/admin-api/mobile/v1/*`（由宿主 `**.controller.admin.**` 规则加 `/admin-api`） |
| 已注册 | 根 `pom.xml` 的 `<modules>`；`yudao-server/pom.xml` 的未注释依赖 |
| 登录态 / 租户 / 权限 | 复用宿主：`getLoginUserId()`、租户上下文拦截器、`@PreAuthorize` / `PermissionService` |
| DAO / Mapper | 无。模块不持有表、不引 Mapper |
| 依赖的现有模块 | `yudao-module-system`、`yudao-module-bpm` |

## 2. 端点

### 2.1 `GET /admin-api/mobile/v1/app/policy`

返回应用策略。任意已登录用户可读；无额外权限码。

响应 `data`：

```json
{
  "minSupportedVersion": "1.0.0",
  "features": {
    "approvals": true,
    "inbox": true,
    "org": true,
    "aiGovernance": false
  },
  "serverTime": "2026-12-07T13:08:17.123+08:00"
}
```

- `minSupportedVersion` 来自配置 `keelbase.mobile.min-supported-version`，默认 `1.0.0`。
- `features` 来自 `keelbase.mobile.feature.*`：`approvals` / `inbox` / `org` 默认 `true`，`ai-governance`（输出键 `aiGovernance`）默认 `false`。
- `serverTime`：ISO 8601 带时区。

### 2.2 `GET /admin-api/mobile/v1/home`

当前登录人的首页聚合。任意已登录用户可读。

响应 `data`：

```json
{
  "todoCount": 3,
  "unreadMessageCount": 12,
  "degraded": [],
  "serverTime": "2026-12-07T13:08:17.123+08:00"
}
```

- `todoCount` 为 BPM 待办总数；调用方没有 `bpm:task:query` 时该分区降级，字段为 `null`，`degraded` 含 `"approvals"`。
- `unreadMessageCount` 为站内信未读数；失败时字段为 `null`，`degraded` 含 `"messages"`。
- 两个分区各自 try/catch：单区异常只记录 `degraded`，不使整页失败。
- `degraded` 永远返回数组（可能为空）。

### 2.3 `GET /admin-api/mobile/v1/approvals/todo`

当前登录人的 BPM 待办分页，已裁剪为手机字段。需要 `bpm:task:query`（与现有 `/bpm/task/todo-page` 一致）。

请求参数：

| 参数 | 必填 | 说明 |
|---|---|---|
| `pageNo` | 否 | 从 1 开始；小于 1 时按 1 处理 |
| `pageSize` | 否 | 默认 20；服务端上限 50；小于 1 时按默认值处理 |

响应 `data`：

```json
{
  "list": [
    {
      "taskId": "2048",
      "name": "请假审批",
      "processInstanceId": "4096",
      "processDefinitionId": "leave:1:8192",
      "taskDefinitionKey": "Activity_one",
      "createTime": "2026-12-07T13:08:17.123+08:00"
    }
  ],
  "total": 12,
  "pageNo": 1,
  "pageSize": 20
}
```

- 服务端限定为当前登录人：`BpmTaskService.getTaskTodoPage(loginUserId, …)` 的第一个参数就是属主。
- ID 全部是字符串（Flowable 本身返回 `String`）。
- 不返回管理台字段（`formConf`、`buttonsSetting`、`formVariables`、`signPicUrl` 等）。

### 2.4 `GET /admin-api/mobile/v1/approvals/{taskId}`

当前登录人的审批详情。需要 `bpm:task:query`。先以 `BpmTaskService.getTodoTask(loginUserId, taskId, null)` 判属主；不是自己的任务、任务不存在或已办结，一律返回同一个错误码 `1_098_000_008`，不泄露对象存在性。

响应 `data`：

```json
{
  "taskId": "2048",
  "name": "请假审批",
  "processInstanceId": "4096",
  "processDefinitionId": "leave:1:8192",
  "taskDefinitionKey": "Activity_one",
  "createTime": "2026-12-07T13:08:17.123+08:00",
  "assigneeId": "1",
  "ownerId": null,
  "signEnable": false,
  "reasonRequire": true,
  "actions": ["approve", "reject", "transfer"],
  "attachments": ["https://.../leave.pdf"],
  "processInstance": {
    "id": "4096",
    "name": "张三的请假",
    "status": 2,
    "startTime": "2026-12-07T09:00:00+08:00",
    "endTime": null,
    "businessKey": null,
    "startUserId": "2",
    "startUserName": "张三"
  },
  "form": {
    "name": "请假表单",
    "fields": ["day", "reason"],
    "variables": { "day": 3, "reason": "回家" },
    "permissions": { "day": "READ", "reason": "READ" }
  },
  "history": [
    {
      "taskId": "StartUserNode",
      "nodeName": "发起人",
      "assigneeId": "2",
      "assigneeName": "张三",
      "ownerId": null,
      "ownerName": null,
      "status": 2,
      "reason": null,
      "attachments": [],
      "startTime": "2026-12-07T09:00:00+08:00",
      "endTime": "2026-12-07T09:00:01+08:00"
    }
  ],
  "serverTime": "2026-12-07T13:08:17.123+08:00"
}
```

- `actions` 是客户端可展示的动作提示（`approve` / `reject` / `transfer`）；服务端在写入时再次校验任务状态与属主。
- `form` 是「schema 子集 + 已提交值」：只给字段名、字段权限与表单值，不给 `formConf` 整套设计器配置；表单值按 `fields` 裁剪，引擎内部变量不下发。
- `history` 来自 BPM 审批详情的活动节点，按节点展开；包含审批人、状态、意见、附件与节点起止时间。
- `status` 为上游枚举整数（任务状态见 `BpmTaskStatusEnum`，流程实例状态见 `BpmProcessInstanceStatusEnum`）。

### 2.5 `POST /admin-api/mobile/v1/approvals/{taskId}/actions`

对当前登录人的任务执行 `approve` / `reject` / `transfer`。需要 `bpm:task:update`；必须带 `Idempotency-Key` 请求头。

请求体：

| 字段 | 必填 | 说明 |
|---|---|---|
| `action` | 是 | `approve` / `reject` / `transfer` |
| `reason` | 否/是 | `reject`、`transfer` 必填；`approve` 是否必填由节点配置决定 |
| `signPicUrl` | 否 | 节点要求签名时必填 |
| `attachments` | 否 | 附件 URL 数组 |
| `variables` | 否 | 当前节点可编辑的动态表单值 |
| `nextAssignees` | 否 | 下一节点审批人，值里的用户 ID 用字符串 |
| `assigneeUserId` | `transfer` 必填 | 新审批人的用户 ID，字符串 |

响应 `data`：

```json
{
  "taskId": "2048",
  "processInstanceId": "4096",
  "action": "approve",
  "accepted": true
}
```

- 写路径委托：`BpmTaskService#approveTask` / `#rejectTask` / `#transferTask`。三者内部都先过 `validateTask(userId, taskId)`，再由引擎完成状态流转、评论与审计；BFF 不复制业务规则。
- 幂等：同一 `Idempotency-Key` + 同一请求体，10 分钟内重放返回同一条已存结果；同一键配不同请求体返回 `1_098_000_004`；并发重复返回 `1_098_000_003`。
- 动作抛错时删除该幂等键，不缓存失败。若动作已成功但结果写入 Redis 失败，重试会因任务已办结而得到 `1_098_000_008`（不会二次流转，但客户端看到的是失败）；见 §6。

错误码（`data` 为空，`code` 如下）：

| code | 含义 |
|---|---|
| `1_098_000_001` | 缺少 `Idempotency-Key` |
| `1_098_000_002` | `Idempotency-Key` 格式不合法 |
| `1_098_000_003` | 同一幂等键的请求正在处理中 |
| `1_098_000_004` | 同一幂等键用于不同请求 |
| `1_098_000_005` | 不支持的审批动作 |
| `1_098_000_006` | 动作要求填写理由 |
| `1_098_000_007` | 请求参数不合法（如用户 ID 非数字） |
| `1_098_000_008` | 审批任务不存在、不是当前登录人的或已被处理 |
| `1_098_000_009` | 标记已读时既没有 ids 也没有 `all=true` |
| `1_098_000_010` | ids 与 `all=true` 同时给出，或 ids 超过 200 条 |
| `1_098_000_011` | 消息编号不是合法数字 |
| `1_098_000_012` | 通讯录搜索关键词为空 |
| `1_098_000_013` | 通讯录搜索关键词超过 50 个字符 |

> JSON 里的 `code` 是**数字**（例如 `1098000001`）；上表的下划线只是分组写法。

### 2.6 `GET /admin-api/mobile/v1/messages`

当前登录人的站内信分页。任意已登录用户可读；服务端固定按当前登录人 + `ADMIN` 用户类型过滤。

请求参数：

| 参数 | 必填 | 说明 |
|---|---|---|
| `pageNo` | 否 | 从 1 开始；小于 1 时按 1 处理 |
| `pageSize` | 否 | 默认 20；服务端上限 50 |
| `readStatus` | 否 | `true` / `false`，不传则全部 |

响应 `data`：

```json
{
  "list": [
    {
      "id": "1024",
      "templateCode": "bpm_task_created",
      "title": "待办提醒",
      "content": "你有一条新的待办任务",
      "readStatus": false,
      "readTime": null,
      "createTime": "2026-12-07T09:00:00+08:00"
    }
  ],
  "total": 12,
  "pageNo": 1,
  "pageSize": 20
}
```

- 只返回手机需要的字段；`templateParams`、`templateType`、`userId` 不下发。
- 消息编号输出字符串；时间为 ISO 8601 带时区。

### 2.7 `POST /admin-api/mobile/v1/messages/read`

标记当前登录人的消息已读。任意已登录用户可调用；必须带 `Idempotency-Key`。

请求体二选一：

```json
{ "ids": ["1024", "2048"] }
```

```json
{ "all": true }
```

- `ids` 最多 200 条；不允许与 `all=true` 同时出现。
- 服务端只更新 `user_id` = 当前登录人的行（上游 mapper 条件），传别人的消息 id 不会改到别人。

响应 `data`：

```json
{ "updated": 2, "all": false }
```

- `updated` 是本次真正从未读变成已读的行数；重复标记同一批消息会得到 `updated=0`，但同一 `Idempotency-Key` 的重放返回首次结果。
- 幂等错误码复用 §2.5 的 `1_098_000_001`–`1_098_000_004`。

### 2.8 `GET /admin-api/mobile/v1/org/tree`

只读部门树。任意已登录用户可读；只返回启用状态的部门。

响应 `data`：

```json
{
  "list": [
    {
      "id": "1",
      "parentId": "0",
      "name": "总公司",
      "sort": 1,
      "leaderUserId": "2",
      "children": [
        { "id": "2", "parentId": "1", "name": "研发部", "sort": 1, "leaderUserId": "5", "children": [] }
      ]
    }
  ],
  "truncated": false,
  "serverTime": "2026-12-07T13:22:57.123+08:00"
}
```

- 只给 `id/parentId/name/sort/leaderUserId/children`；部门的 `phone` / `email` 不下发。
- 停用的部门不出现；若某启用部门的父部门被停用或缺失，该部门按根节点输出，避免整棵子树消失。
- 服务端限制节点数 5000、深度 64；触顶时 `truncated=true`。
- ID 一律字符串。

### 2.9 `GET /admin-api/mobile/v1/org/search`

按昵称关键词搜索启用用户。任意已登录用户可读。

请求参数：

| 参数 | 必填 | 说明 |
|---|---|---|
| `keyword` | 是 | 昵称关键词，1–50 个字符 |
| `pageNo` | 否 | 从 1 开始；小于 1 时按 1 处理 |
| `pageSize` | 否 | 默认 20；服务端上限 50 |

响应 `data`：

```json
{
  "list": [
    {
      "userId": "5",
      "nickname": "张三",
      "avatar": "https://.../avatar.png",
      "deptId": "2",
      "deptName": "研发部",
      "mobile": "138****8000"
    }
  ],
  "total": 12,
  "pageNo": 1,
  "pageSize": 20,
  "truncated": false,
  "serverTime": "2026-12-07T13:22:57.123+08:00"
}
```

- 只返回 `userId/nickname/avatar/deptId/deptName/mobile`；`username`、`email`、`postIds`、`password` 等不下发。
- `mobile` 由服务端掩码（保留前 3 后 4，中间 `****`）。
- 只返回启用用户；结果按用户编号排序后分页，服务端最多翻 500 条，触顶时 `truncated=true` 且 `total` 为 500。
- 搜索只按昵称匹配，不支持拼音或手机号检索。

## 3. 服务与委托目标

| 服务接口 | 委托的现有接口 | 说明 |
|---|---|---|
| `cn.iocoder.yudao.module.mobile.service.policy.MobilePolicyService` | 无 | 读 Spring 配置与宿主时钟 |
| `cn.iocoder.yudao.module.mobile.service.home.MobileHomeService` | `cn.iocoder.yudao.module.bpm.service.task.BpmTaskService#getTaskTodoPage`；`cn.iocoder.yudao.module.system.service.notify.NotifyMessageService#getUnreadNotifyMessageCount`；`cn.iocoder.yudao.module.system.service.permission.PermissionService#hasAnyPermissions` | 聚合两区，按区降级 |
| `cn.iocoder.yudao.module.mobile.service.approval.MobileApprovalService` | `BpmTaskService#getTaskTodoPage`；`BpmTaskService#getTodoTask`；`BpmProcessInstanceService#getApprovalDetail`；`BpmTaskService#getAttachments`；`BpmTaskService#approveTask` / `#rejectTask` / `#transferTask` | 分页、详情聚合、三个写动作；属主由 `getTodoTask` / `validateTask` 判，BFF 不复制业务规则 |
| `cn.iocoder.yudao.module.mobile.service.message.MobileMessageService` | `NotifyMessageService#getMyMyNotifyMessagePage`；`NotifyMessageService#updateNotifyMessageRead`；`NotifyMessageService#updateAllNotifyMessageRead` | 我的站内信分页与已读；上游按当前登录人 + ADMIN 用户类型过滤，BFF 不复制业务规则 |
| `cn.iocoder.yudao.module.mobile.service.org.MobileOrgService` | `DeptService#getDeptList`；`AdminUserService#getUserListByNickname`；`DeptApi#getDeptMap` | 只读通讯录：部门树与人员搜索；BFF 只做树装配、分页、裁剪与手机号掩码 |

BPM 没有现成的 `*Api` 暴露待办分页；这里用的是 `BpmTaskService` 这个**公开 service 接口**，不是 DAO/Mapper。站内信同样走 `NotifyMessageService` 公开接口；它返回 `NotifyMessageDO`，BFF 只读其字段做裁剪，不引用任何 Mapper。通讯录走 `DeptService` / `AdminUserService` 公开接口（返回 `DeptDO` / `AdminUserDO`），只读字段；部门名补全用 `DeptApi`。

## 4. 治理账本

五行已写入 `conformance/governance-coverage.tsv`（module = `mobile`）：

| object | service | posture |
|---|---|---|
| `policy` | `...service.policy.MobilePolicyService` | `exempt` |
| `home` | `...service.home.MobileHomeService` | `exempt` |
| `approval` | `...service.approval.MobileApprovalService` | `exempt` |
| `message` | `...service.message.MobileMessageService` | `exempt` |
| `org` | `...service.org.MobileOrgService` | `exempt` |

姿态理由（机器可证）：`policy` / `home` 为「无自有表、无属主列」；`approval` 补「不持有业务行」并写明读写都委托 BPM 任务服务；`message` 用「个人视图：站内信行自带属主 userId，读与写均按当前登录人收窄；不持有自有表、不持有业务行，委托站内信服务」——它引用了 `NotifyMessageDO`，所以不能声称「无属主列」，而是断言属主在行上、由上游 `userId` 条件收窄；`org` 为「无自有表、无属主列、不持有业务行」的只读通讯录，引用 `DeptDO` / `AdminUserDO`，两者都没有 `userId` 列。

- `no-own-table`：五个服务都没有以 `Mobile*` 命名的 DO，也没有落在这种 DO 上的 Mapper。
- `no-owner-columns`：`policy` / `home` / `approval` 不引用任何 DO；`org` 引用的 `DeptDO` / `AdminUserDO` 没有 `userId` 列，故都没有可收窄的属主列。
- `personal` / `owner-column`：`message` 引用了 `NotifyMessageDO`，它带 `userId` 列；断言的是「属主在行上、由上游按当前登录人收窄」，不是「无属主列」。
- `no-owned-rows`：服务的 Mapper 上没有任何落在带 `userId` 的 DO 上的写调用（本模块没有 Mapper）。
- 不是 `seam`：本模块没有任何 `*Governance` 点切点名。
- 不是 `tool-only`：本模块没有工具面。
- 不是 `gap`：不是「未接入、已排期」——这批聚合与代理不存在待补的业务行收窄。
- **代理写路径的治理理由**：写请求落在已登记为 `seam` 的两个上游服务上——审批动作落到 `BpmTaskService`（`BpmTaskGovernance` 点名其读方法；写方法由模块自己的 `validateTask(userId, …)` 判属主），标记已读落到 `NotifyMessageService`（`SystemNotifyMessageGovernance`；分页与更新都由 mapper 的 `userId + userType` 条件收窄）。本模块的 `exempt` 只说它自己不持有业务行，不改变上游写路径的门控。若后续要求本模块自身也进切面，需要新增 `*Governance` 点切并重新裁决，而不是把现有行改成 `seam`。

校验命令与结果（2026-12-07）：

```text
node scripts/check-governance-coverage.mjs --module mobile   # exit 0，mobile 5 行全 exempt
node scripts/check-exempt-claims.mjs                         # exit 0，5 条理由均被断言证实
```

## 5. 已遵守的契约规则

- 信封：沿用 `CommonResult` → `{ code, data, msg }`，HTTP 200。
- 版本在路径：`/v1` 固化。
- ID 一律字符串。
- 时间一律 ISO 8601 带时区（`MobileTimeUtils`）。
- 分页上限：服务端钳制到 50，禁止无界列表。
- 写操作：`POST /approvals/{taskId}/actions` 与 `POST /messages/read` 都强制 `Idempotency-Key`，同一键重放返回同一结果。
- 敏感字段：通讯录的人员手机号已服务端掩码，部门 `phone` / `email` 不下发；列表、首页与消息分页不含敏感字段。详情里的 `form.variables` 是审批人有权查看的业务表单值，消息 `content` 是收件人自己的站内信内容，两者本批**未做字段级掩码**（宿主没有字段敏感度元数据），见 §6。
- 不改现有模块行为，不碰 App-X。

## 6. 已知缺口 / 未做项

1. **通讯录没有独立权限码与部门数据范围**：`/org/tree`、`/org/search` 只要求登录，租户边界由框架保证；不按调用方的部门做数据范围收窄（公司通讯录按设计是全公司可见）。若项目要求“只看本部门”，需要另立权限与数据范围规则。
2. **通讯录搜索只按昵称**：不支持拼音首字母或手机号检索；上游 `AdminUserService#getUserListByNickname` 只做昵称 `LIKE`。搜索最多翻 500 条，触顶返回 `truncated=true`。
3. **树不含人员与负责人姓名**：`/org/tree` 只给部门节点与 `leaderUserId`；要显示负责人姓名需要在 BFF 再按用户 ID 补全（本批未做）。
4. **待办列表缺流程标题与发起人**：最小 v1 只输出 Flowable `Task` 自带字段。要补 `processInstanceName` / `startUser`，需要 `BpmProcessInstanceService.getProcessInstanceMap(...)` 与 `AdminUserApi`，或 BPM 侧新增批量 `*Api`。当前没有为此扩 BPM。
5. **详情与消息内容未做字段级掩码**：`form.variables` 与消息 `content` 原样返回。查看者本就有权看这些业务字段，但若内容含手机号 / 证件等 PII，宿主没有字段敏感度元数据可供服务端统一掩码；需要时另立字段白名单 / 掩码规则。
6. **动作按钮未按节点配置裁剪**：`actions` 固定给 `approve` / `reject` / `transfer`。上游的 `buttonsSetting` 用整数按钮 ID，映射在管理端流程设计器（不在本仓），本批没有可靠映射，故只作提示；服务端仍以状态与属主复核为准。
7. **写动作的部分成功窗口**：动作已成功、结果写 Redis 失败时，重试会得到「任务已办结」而非原成功结果；不会二次流转。若需要严格“恰好一次”的可见结果，需要把结果落库或与 BPM 同一事务。
8. **`/app/policy` 需要登录**：若客户端要在登录前做版本闸，需要把该路径加入宿主 permit-all 或另设公开端点；本批未改宿主安全配置。
9. **功能开关是配置默认值**：`keelbase.mobile.feature.*` 尚未写入 `application-*.yaml`，目前全部走默认值；若要按环境切换，需在部署配置里补键。
10. **写动作的 `variables` 未按节点字段权限二次过滤**：与现有 `/bpm/task/approve` 行为一致，BPM 侧把动态表单值并入流程变量；管理端同样依赖前端限制。若要防篡改，需要在 BPM 侧补节点字段权限校验，而不是在 BFF 复制一套。
11. **真实栈验证是 E3，不是 E4**：2026-12-07 已在主栈跑通 79 项断言（policy / home / 审批待办·详情·动作 / 站内信 / 通讯录 + 幂等重放 + 跨人负例），见 [mobile-bff-realstack-2026-12-07.md](mobile-bff-realstack-2026-12-07.md)；E4（非作者在干净环境复现）未做。
