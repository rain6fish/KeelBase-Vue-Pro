# 移动 BFF v1 契约（`yudao-module-mobile`）

> 日期：2026-12-07　|　分支：`claude/mobile-bff-f0366a`
> 依据：`KeelBase-App-X/docs/architecture.md` §4.2–4.4；`企业通用交付底座-一页能力复用矩阵与验收场景_2026-12-07.md` §4「现在做」第 2、3 项。
> 范围：最小 v1 的三个只读端点。审批详情/动作、消息列表/已读、组织树/搜索列为后续批次。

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
    "org": false,
    "aiGovernance": false
  },
  "serverTime": "2026-12-07T13:08:17.123+08:00"
}
```

- `minSupportedVersion` 来自配置 `keelbase.mobile.min-supported-version`，默认 `1.0.0`。
- `features` 来自 `keelbase.mobile.feature.*`，默认值见上：`approvals`、`inbox`、`org`、`ai-governance`（输出键为 `aiGovernance`）。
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

## 3. 服务与委托目标

| 服务接口 | 委托的现有接口 | 说明 |
|---|---|---|
| `cn.iocoder.yudao.module.mobile.service.policy.MobilePolicyService` | 无 | 读 Spring 配置与宿主时钟 |
| `cn.iocoder.yudao.module.mobile.service.home.MobileHomeService` | `cn.iocoder.yudao.module.bpm.service.task.BpmTaskService#getTaskTodoPage`；`cn.iocoder.yudao.module.system.service.notify.NotifyMessageService#getUnreadNotifyMessageCount`；`cn.iocoder.yudao.module.system.service.permission.PermissionService#hasAnyPermissions` | 聚合两区，按区降级 |
| `cn.iocoder.yudao.module.mobile.service.approval.MobileApprovalService` | `cn.iocoder.yudao.module.bpm.service.task.BpmTaskService#getTaskTodoPage` | 分页 + 字段裁剪 |

BPM 没有现成的 `*Api` 暴露待办分页；这里用的是 `BpmTaskService` 这个**公开 service 接口**，不是 DAO/Mapper。站内信同样走 `NotifyMessageService` 公开接口。

## 4. 治理账本

三行已写入 `conformance/governance-coverage.tsv`（module = `mobile`）：

| object | service | posture |
|---|---|---|
| `policy` | `...service.policy.MobilePolicyService` | `exempt` |
| `home` | `...service.home.MobileHomeService` | `exempt` |
| `approval` | `...service.approval.MobileApprovalService` | `exempt` |

姿态理由（每行同一句，机器可证）：**无自有表、无属主列（聚合读，不复制业务逻辑；…）**。

- `no-own-table`：模块无 `Mobile*DO`、无落在自有 DO 上的 Mapper。
- `no-owner-columns`：服务不引用任何 DO，故没有可收窄的属主列。
- 不是 `seam`：本模块没有任何 `*Governance` 点切点名。
- 不是 `tool-only`：本模块没有工具面。
- 不是 `gap`：不是「未接入、已排期」——这批只读聚合不存在待补的业务行收窄。

校验命令与结果（2026-12-07）：

```text
node scripts/check-governance-coverage.mjs --module mobile   # exit 0，mobile 3 行全 exempt
node scripts/check-exempt-claims.mjs                         # exit 0，3 条理由均被断言证实
```

## 5. 已遵守的契约规则

- 信封：沿用 `CommonResult` → `{ code, data, msg }`，HTTP 200。
- 版本在路径：`/v1` 固化。
- ID 一律字符串。
- 时间一律 ISO 8601 带时区（`MobileTimeUtils`）。
- 分页上限：服务端钳制到 50，禁止无界列表。
- 写操作：v1 没有写端点，故未引入 `Idempotency-Key`；后续写端点必须要求。
- 敏感字段：v1 三个端点不含手机号/证件/记录名等敏感字段，无需掩码。
- 不改现有模块行为，不碰 App-X。

## 6. 已知缺口 / 未做项

1. **审批详情 / 动作未做**：`GET /approvals/{taskId}`、`POST /approvals/{taskId}/actions`（approve / reject / transfer + `Idempotency-Key`）。
2. **消息列表 / 已读未做**：`GET /messages`、`POST /messages/read`。
3. **组织通讯录未做**：`GET /org/tree`、`GET /org/search`。
4. **待办列表缺流程标题与发起人**：最小 v1 只输出 Flowable `Task` 自带字段。要补 `processInstanceName` / `startUser`，需要 `BpmProcessInstanceService.getProcessInstanceMap(...)` 与 `AdminUserApi`，或 BPM 侧新增批量 `*Api`。当前没有为此扩 BPM。
5. **`/app/policy` 需要登录**：若客户端要在登录前做版本闸，需要把该路径加入宿主 permit-all 或另设公开端点；本批未改宿主安全配置。
6. **功能开关是配置默认值**：`keelbase.mobile.feature.*` 尚未写入 `application-*.yaml`，目前全部走默认值；若要按环境切换，需在部署配置里补键。
7. **未跑真实栈**：本批只做模块编译与治理门；端点的真实 HTTP 形状尚未在真栈上取证（E3 未证）。
