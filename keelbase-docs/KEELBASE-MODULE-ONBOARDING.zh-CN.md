# KeelBase-YuDao —— 接入一个业务模块

> English: [KEELBASE-MODULE-ONBOARDING.md](KEELBASE-MODULE-ONBOARDING.md)

把一个业务模块纳入 KeelBase，分两半。一半**每个宿主只写一次**，之后的模块白得：身份、规划器、审计链、确认引擎。
另一半**每个模块都要写**。本文件就是后一半，写成一份清单。

它**不裁任何东西**。哪儿缺决定，它就点出是哪一条，而不是替你选。

**写于 2026-10-10**，材料是现有的两个模块：`crm`（上游自己的代码——283 个 Java 文件，我们没写、没重新生成、没改）
与 `products`（由 `specs/products.json` 生成）。两个样本是**跨 Host 共性证据**里那条同一个上限：够看见一个形状重复，
不够冻结一份契约。

**2026-10-11 修订**：`YudaoRowScope` 把范围机器那条「声明的收窄」换成了读本宿主自己的角色（§4.1 与 §5——
它改动的正是那两句所在处）。

**2026-10-12 修订**：接入**第三个**模块——`yudao-module-bpm` 的请假单（`bpm_oa_leave`），上游写的第二个模块，
门禁是 `scripts/run-bpm-oa-leave-scenarios.mjs`。它让 §4.1 那句「属主机器」得以被更正（这里的属主是
`user_id`，不是 `owner_user_id`），也第一次暴露了这条线的**运行时侧**代价：聊天请求只声明一个结构化槽，
而它叫 `customerId`（§4.5）。

**2026-10-12 修订（b）**：同一天宿主有了**数它们的地方**——`GovernedModule` + `GovernedModuleRegistry`，
以及 `scripts/check-governance-registry.mjs` 让计数不假——于是 §4.2 的「没有东西枚举受治理模块」有了答案，
§2.4 也多了第三道检查。

**2026-10-12 修订（c）**：**第四个**模块接上——`yudao-module-system` 的站内消息
（`system_notify_message`），上游写的第三个模块。它的成本与第二个相同（647 行对 642 行），且**框架一行未动**——
这正是本文件想得到的答案：逐模块的工作量是**常数**，而且会一直是常数，因为读的是上游的代码，而上游不会收敛。
它还带来了第一个**成对**属主（`user_id + user_type`，§4.1）与第一个自己就收窄的模块（§4.3）。

**2026-10-21 修订**：接入**第五个**模块——infra 的示例联系人（`yudao_demo01_contact`），也是第一个**行上
没有属主列、模块自己没有权限表**的模块。它把本文件只暗示过的两处代价写成了规则：没有调用方筛选位可传时的
分页 total（§2.1），以及工具路径创建之后必须补盖属主（§2.2）。它的门禁是
`scripts/run-demo01-contact-scenarios.mjs`。

**2026-11-02 修订 —— M2 收口。** 账本 `conformance/governance-coverage.tsv` 现在为 8 个模块的
**137 个 service** 各记一行：**seam 25 · tool-only 1 · exempt 111 · gap 0**（零 gap 的那道门是
`node scripts/check-governance-coverage.mjs --require-full`）。M2 新增的接缝有：BPM 的流程实例 /
任务 / 抄送（属主是引擎字段 `startUserId` / `assignee`，抄送则回到行上的 `user_id`）、FMS 的结账期间 /
期初余额 / 结账方案 / 报表读数（属主是模块自己的账套判权）、system 的公告（广播读 + 权限码写）、
infra 的文件（属主是审计串 `creator`，页内的 total）；CRM 另补产品与回款计划两条。还有一批对象读出来
的是**豁免**而非接缝：CRM 的产品分类 / 商机阶段 / 联系人↔商机关联，FMS 的科目 / 凭证模板 / 结账模板，
以及 ai1 的会话与消息（会话行自带 `user_id`，消息行经 `session_id` 派生）。对应真栈门见 §6。

## 1. 哪一半是哪一半

| 那一半 | 住在哪 | 新模块要动它吗 |
|---|---|---|
| 身份桥 | `YudaoCallerAuthenticator` · `YudaoIdentityResolver` · `YudaoCallerId` · `ActingCaller` | 不用 |
| 规划器 | `YudaoToolPlanner` · `YudaoToolFaceConfiguration` | **不用** |
| 行范围机器 | `YudaoModuleScope` | 不用——但有 §4 那条前提 |
| 审计 · 确认 · 撤销 · 符合性 | 平台 `keelbase4j-core` | 不用 |
| **治理切面** | 模块自己的包 | **要** |
| **工具面** | 模块自己的包 | **要** |
| **路由** | 模块自己的包 | **要** |

规划器之所以只写一次，是因为它**从不点名任何工具**。`YudaoToolFaceConfiguration` 从上下文里取
`List<ModuleRoute>`，于是**声明一个路由 bean 就是一个模块对路由的全部贡献**——加模块时 `YudaoToolPlanner` 一个字不改。

## 2. 一个新模块的成本

三件东西，落点通常是**两个文件**：一个 `*Governance` 切面、一个 `*Tools` 配置（路由是后者里的 `@Bean`）。
`ListYudaoUsersTool` 配 `YudaoUsersRoute` 则是同样三件东西摊在两个文件里——那个拆法是风格选择，不是规矩。

第四件只在**这个模块的写可以被撤销**时出现：它的 `SideEffectCompensator` 以 `@Bean` 落在**模块自己的
`*Governance`** 里，**不再**往宿主的 `YudaoLocalCompensators` 追加（`YD-44`）。这正是新模块的「宿主级件」保持
**0 行**的原因。

### 2.1 治理切面 —— 切点**就是**清单

`@Aspect @Component`，切点点名模块**自己的 service**：

```java
@Around("execution(* cn.iocoder.yudao.module.crm.service.customer.CrmCustomerService.getCustomerPage(..))")
```

**为什么在 service 上、不在工具里。** 收束写进 AI 工具，就只治理了工具自己那一次调用，模块自己的 REST 路径照旧敞开。
把通知点在模块的 service 上，REST 路径与工具才被**同一批通知**管住。生成模块的第一版犯的正是这个错，它的文件里记着。

**收窄什么——读，别套模板。** CRM 需要的那四条通知不是模板，是**读 CRM 自己的代码**找出来的四件事。能推广的是**要问任何模块的
那组问题**：

| 问 | CRM 的答案（在他们的代码里读到的） |
|---|---|
| 不给筛选时，分页返回什么？ | `sceneType` 为空时 `CrmSceneTypeEnum` **一个条件都不加**，而请求 VO 把 null 记作「全部」 |
| 按 id 读受范围约束吗？ | 不受——`getCustomer(Long)` 就是一句裸的 `customerMapper.selectById(id)` |
| 保存 VO 允许客户端指认别人为属主吗？ | 允许——属主列就在 VO 里 |
| 按 id 的更新 / 删除校验归属吗？ | 不校验 |

每个模块对这四问的答案都不同，有的会答「这里没有要堵的」。**那次阅读就是这份活本身，压缩不了。**

**M2 把答案的形状摊开了。** 四问不变，但答案不止 CRM 那一种；写切面之前先把模块读成下面某一类：

| 答案形状 | 读自哪里 |
|---|---|
| 属主是行上的列 | CRM 的 `owner_user_id`；BPM 请假单与抄送行的 `user_id` |
| 属主是入参或引擎字段 | `BpmProcessInstanceGovernance` 认 `startUserId`；`BpmTaskGovernance` 认 `assignee`（转办/委派后另有 `owner`）——都不是本宿主 schema 上的列 |
| 属主是模块自己的账套判权 | FMS 四个读接缝钉住 `userId` 实参、让 `validateAccountSetReadPermission` / `WritePermission` 回答：`FmsClosingPeriodGovernance` · `FmsInitialBalanceGovernance` · `FmsClosingSchemeGovernance` · `FmsReportingGovernance` |
| 模块已自窄，切面只欠身份 | `SystemNotifyMessageGovernance` 的 `(user_id, user_type)` 一对，以及上面 FMS 四个 —— 即 §4.3 的第三种答案 |
| 广播式读 + 权限码式写 | `SystemNoticeGovernance`：读不收窄，因为公告人人可读；写问的是 REST 同一个 `system:notice:*` 权限码 |
| 完全没有属主列：后过滤并重算页内 total | `Demo01ContactGovernance`（审计串 `creator`）与 `InfraFileGovernance` |
| 配置面 / 关联表 ⇒ **豁免**，不是接缝 | 账本行：CRM `product-category` / `business-status` / `contact-business`；FMS `subject` / `voucher-template` / `closing-template` |

最后一类是**最容易被误读成缺口**的一类。配置表（分类树、状态字典）与关联表（联系人↔商机）自己不持有业务行，
拥有它们的对象已经是接缝，账本把前者记成 **exempt** 并写清理由与复核日期。豁免是一条**带理由的决定**，不是
一个被忘掉的模块。

**分页没有属主筛选位可传时，total 必须说清它是哪一种 total。** 有的模块分页 VO 里没有调用方 / 属主列——
属主只是持久层填的审计串 `creator`。通知没法把查询收窄，只能让模块先答、再过滤它交回的**这一页**。这比
「保住总量的筛选」更窄，也改变了 `total` 的含义：模块自己的 total 数的是整张表，收窄后的 total 只能数
**这一页**留下的行。诚实的写法是把 `total` 重算成「留下的行数」，并在读得到的地方**声明**这个选择——模块
注释与本文件——免得有人把它当成整表计数。需要每个调用方真实总量的模块，得在**它自己的**查询里加调用方筛选
（或带同一筛选的 count 查询）；通知造不出这个筛选。门禁要用一对断言把口径钉住：豁免调用方看到模块总量，
收窄调用方看到本页总量（`run-demo01-contact-scenarios.mjs` 场景 3.5）。`InfraFileGovernance` 是第二个例子，
`scripts/run-infra-file-scenarios.mjs` 用同一对断言钉它。

**把收窄声明成收窄。** CRM 那条通知只问属主这一问，而上游的 `crm_permission` 除负责人外**还给参与方** READ 与 WRITE。
所以那条通知**比模块更严、不等于模块**——它的文件这么写着；要放宽到权限表，是对**这个宿主词表**的决定，
**留而未决、不猜**。每个模块都欠同一句话。

### 2.2 工具面 —— `AiTool` bean

一个 `@Configuration` + `@Bean AiTool`：一读（R1）一写（R3）。**写**要声明 `parameters()`——一份写了工具不读的参数的提议，
会在闸口以 `invalid_arguments` 被拒，**到不了人**。

**写的结果必须带 `id`。** 引擎为每个结果记一条副作用，而 `side_effects.result_id` 是 `NOT NULL`——故一个不返回
id 的写不只是「报告得不好」：它会在**写已经落库之后失败**（`Updates: 1`，然后账本插入抛错，调用方拿到一个错误）。
这是在系统模块的批量写上碰出来的，它的结果行是 `{"id": …, "changed": …}`。**批量写没有逐行结果**，故那里要照抄
的形状是：按**实际变了什么**给结果类型命名（一个信箱，不是一封信），并让它拥有它的那个东西当 id。无参数写还有
第二个后果值得知道：它的调用签名永不变化，故**一次失败的批准会把它的认领留在 `write_claims` 的 `claimed` 上**，
引擎此后拒绝同一次调用（`409 … the same call is not run twice`）。这两条都是运行时行为，不是模块缺陷；两条都记在
项目清单上。

**把调用方带着。** 上游自己的分页查询把用户 id 作为**入参**，故身份必须**传递**、不只是「能拿到」：
`ActingCaller.as(principal.userId(), …)`，外加宿主的租户（`TenantUtils.execute(...)`）——宿主 service 调用没有租户会被拒。

**工具路径创建之后补盖属主。** 框架的审计字段处理器从安全上下文取 `creator`；AI 工具那条路把调用方发布在
`ActingCaller` 里，不在安全上下文里。故经工具创建的行会带着空 `creator` 落库、对它自己的属主不可见。模块的
service 必须在 insert **之后**把正在行动的调用方写回——按 id、在同一次受治理调用里（也就是同一个租户上下文）。
先例：`Demo01ContactGovernance.stampCreator`（读 `scope.creatingCaller()`、调 service、再只更新
`{id, creator}`）；门禁断言的是**补盖后的值**，不只是「行存在」。这是逐模块的代码，不做宿主 helper：保存 VO
与 mapper 都属于模块，共享 helper 得同时猜这两样。

**投影。** 输出时把身份字段与联系字段去掉；管理端那条红线是**身份字段在边缘掩码**。

### 2.3 路由

每个工具一条 `ModuleRoute`：`toolName()` · `triggers()` · `args(context)`。规划器先匹配触发词，
宿主没说的**一律回落到**运行时的 `RuleBasedPlanner`——**这条回落是承重的**：提供任何一个 `ToolCallPlanner`
都会让运行时自己的自动配置**让位**。

### 2.4 构建会来查你的三处

**手写的 SQL 要声明。** 上游不发布其 schema 的上游模块，会有一份我们推导的 `sql/keelbase-<module>.sql`。
把它加进 `keelbase-codegen/src/main/java/cn/iocoder/yudao/codegen/SpecCodegen.java` 的 `HAND_WRITTEN`，
否则 `bash scripts/gen-from-spec.sh --check-boundary` 会把它报成 `UNDECLARED` 并以 1 退出。

**手写的 Java 别放进 `generated/`。** 边界检查只管两个命名空间：`sql/keelbase-*.sql` 与 `keelbase/generated/*.java`。
我们手写的模块（CRM）把 `*Governance` 与 `*Tools` 留在**上一级**包 `cn.iocoder.yudao.server.keelbase`，
**不是** `…server.keelbase.generated`。放进 `generated/` 会把检查搞红——这是**被强制**的，不是命名偏好。

**你要自报受治理。** 模块的 `*Governance` 切面必须 `implements GovernedModule`，并从 `module()` 返回它自己
切点指向的那个段——`CrmCustomerGovernance` 说 `crm`，`BpmOALeaveGovernance` 说 `bpm`，生成的模块说它的
Spec 的模块名。漏了，或说了自己没指向的模块，`node scripts/check-governance-registry.mjs` 会打印
`UNDECLARED` 并以 1 退出。Spec 的模板带着它，故生成的模块一出生就是已声明的。

### 2.5 门禁

新模块配一个自己的场景脚本，抄 `scripts/run-crm-customer-scenarios.mjs` 的形状。它断言的是 `D28 ④` 所称的**第一道验收门**
四件事：能以**明确身份**访问 · 越权被拒 · 高风险写入被扣下等人 · 副作用可审计。
**第四条是 best-effort、不是保证**：宿主写的是**它自己的库**、审计行走的是**另一个库**，故**写入成功而审计那次追加失败**时，
这次写就**没有记录**（`D36 ①`，2026-10-11）。对外只能说「**原则上会被记录**」，**不能**说「每一笔写都在链上」。
**每条断言都用本次唯一的名字收束，绝不按整张表计数**——这样门禁在**一个已经跑过的库上**、
**以及跟它自己的另一次运行并排**时都成立。

属主是审计串的模块，除那四件事外还欠两条断言：分页 total 的声明口径（§2.1）与工具创建行的属主补盖
（§2.2）。两条都在 `run-demo01-contact-scenarios.mjs` 里（场景 3 与 3.5）。

收尾必须收回**本轮标记命中的全部确认行**，不只 `pending`。批准过的行同样属于本轮的痕迹；按
`status = 'pending'` 删会把它留给下一轮。要按本轮唯一 marker 与夹具行 id 匹配，并把 `approved` 与
`rejected` 一并纳入删除。

## 3. 生成那条路是同样三件东西，由机器产出

`specs/products.json` → `bash scripts/gen-from-spec.sh specs/products.json`，产出该模块的 DDL、它的 `*Tools`、它的 `*Governance`。
同样三个形状，是**产出**的、不是手打的。

这条路有一处更容易，方向值得写下来，因为它与通常方向相反：分页请求 VO 是**我们自己的**，故它本身就带属主列、
生成的 mapper 也已经把它变成 `eqIfPresent`。收束一次分页 = 调用前一句 `setOwnerUserId`——而且**总数一起收窄**，
没有哪一页的 total 与它的行不一致。

**这条路「不用手工重复」只对由我们生成的模块成立。** 对上游写的模块，没有 Spec 可写——见 §2。

## 4. 五件事决定「每模块一次」是贵还是便宜

1. **那台范围机器是「属主机」，而属主是模块自己点名的那个字段。** `YudaoModuleScope.belongsToCaller` 把属主当
   字符串收——CRM 是 `owner_user_id`，BPM 请假单是 `user_id`——故机器本身不随列名改变；变的是**某条通知读哪个
   字段**，而那次阅读压缩不了。行范围按**部门**、**权限表**、**租户**，或**引擎自己的表**（BPM 的任务与流程实例面
   从 `assignee` / `startUserId` 取属主，不从列取）的模块，套不上它，要长出**第二台**机器。这就是「每次一个样」
   与「每次都一样」的分界线。第二台现在**部分**到位——`YudaoRowScope` 读的是**本宿主自己的**角色表——但它答的是
   另一问：调用方是否覆盖全部行、从而整条豁免，**不是**「这个人看得见哪些行」。收窄本身仍是属主字段。
   **⚠ 2026-10-12 扩展（`YD-15`）**：属主不总是**一个**字段。系统模块的站内消息属于 `(user_id, user_type)`——
   只钉 id 会留下另一半可伪造，因为管理员与会员共用同一个数字 id 空间。`ownerField()` 假定单一字段，而第四个模块
   第一次证明它是**假定**、不是事实；这里的答法是把这一对当成一个字符串返回，推广它是等样本说了再做的决定，
   不是现在。

   **⚠ 2026-11-02 扩展（M2）**：属主形态现在是一张清单，不再是一条例外。M2 读到的是：(a) **行上的列** ——
   CRM 的 `owner_user_id`、BPM 请假与抄送行的 `user_id`；(b) **入参或引擎字段** —— 流程实例的 `startUserId`、
   任务的 `assignee`（转办/委派后另有 `owner`）；(c) **模块自己的账套判权** —— FMS 四个读接缝钉住 `userId`，
   由 `validateAccountSetReadPermission` 回答，行范围属于账套而不属于某个人；(d) **一对** ——
   `system_notify_message` 是 `(user_id, user_type)`；(e) **权限表** —— CRM 的行按 `crm_permission`，
   负责人 + 参与方；(f) **根本没有属主** —— 公告是广播，没有行范围可收，切面改问写权限码；(g) **没有属主列、
   属主是审计串 `creator`** —— 示例联系人与 infra 文件，查询之后过滤并重算页内 total。配置面与关联表不是一种
   属主形态：它们是豁免（§2.1）。

2. **没有任何东西能枚举「哪些模块被治理了」。** RuoYi 有 `GovernedModule` 接口与注册表；YuDao 的
   `CrmCustomerGovernance`、`BpmOALeaveGovernance` 与 `ProductsGovernance` 只是裸 `@Component`。**没有一个地方列出
   被治理的模块**——于是也没地方能读出「有个模块被漏了」。
   **⚠ 2026-10-12 更正（`YD-13`）**：本宿主现在带着同一对——`GovernedModule` + `GovernedModuleRegistry`，
   与 RuoYi 一样是宿主本地的（核过，不是假定）——且那三个切面自报。跑着的宿主会在自己的日志里说出这个集合，而
   `scripts/check-governance-registry.mjs` 会拒绝一个点名了模块自己的 service 却不自报的 `*Governance`。
   上面那段在写下时是真的。仍然开着的是这条 bullet 真正要问的：注册表**计数**、检查让计数不假，但两者都答不出
   「本该被治理却没被治理」——那仍是人的阅读。

3. **每个模块欠一次收窄决定**（§2.1）：只认属主，还是对齐模块自己的权限表——**或者系统模块给出的第三种答案：
   模块自己已经收窄，切面只欠身份**。最后一种更便宜，而写切面之前值得先读出模块给的是哪一种答案：在
   `system_notify_message` 上，模块自己的「我的」查询按调用方那一对过滤，故跨主体写是**静默 no-op**、不是拒绝，
   门禁断言的是行没被动过，而不是断言被拒。

4. **抽象边界尚未定。** `YD-T7` 开着，而跨 Host 共性证据把 `ActingCaller` · `ModuleRoute` · 「路由+回落」式规划器
   列为**上提候选**。现在写的接缝，将来包位置可能挪——因为样本仍然只有两个宿主。

5. **运行时的请求形状点了某一个模块的字段——现在不再如此。** 聊天请求
   （`cn.com.keelbase.runtime.web.ChatRequest`）声明 `message`、`conversationId` 与 **`customerId`**——一个
   结构化槽，而它按 CRM 命名。第二个模块的行没有自己的槽，故 BPM 的路由把请假 id 放进 `customerId`。它行得通，
   它被记在工具面的类注释里而不是粉饰，也是这条线找到的第一笔落在**模块之外**的代价。把槽通用化是运行时改动，
   落在平台线，不在这里。

   **⚠ 2026-10-15 更正（`YD-35`）：槽现在通用了，上面那段不再描述运行时。** 组件是 `targetId`；路由把自己的行
   id 放进去，BPM 与系统消息两条路由都读那个键。旧名仍然绑定，作为 JSON 别名，因为调用方不都在这个仓里——按
   `customerId` 写的路由继续工作；它只是不该是新代码写的名字。

## 5. 本文件不主张什么

- **数样本的是账本，不是本文件。** 截至 2026-11-02，账本记着 8 个模块的 137 个业务 service——seam 25、
  tool-only 1、exempt 111、gap 0——而 `node scripts/check-governance-coverage.mjs --require-full` 就是说这句话的
  那道门。前四个模块给出的仍是本文件当初想学的那条**数字**：第二个 642 行、第三个 647 行，故每模块的工作量是
  平的、不是在下降。M2 随后补上一批任何单个样本都没同时展示过的形状（§2.1、§4.1）；它们重复过的仍是形状，
  不是契约。
- **账本里每条接缝都有真栈门。** CRM 的八条接缝、BPM 请假切片与示例联系人保留它们接入时的门；M2 新增了
  `scripts/run-bpm-process-instance-scenarios.mjs`、`scripts/run-bpm-task-scenarios.mjs`、
  `scripts/run-bpm-process-copy-scenarios.mjs`、`scripts/run-fms-read-seams-scenarios.mjs`、
  `scripts/run-system-notice-scenarios.mjs`、`scripts/run-infra-file-scenarios.mjs` 与
  `scripts/run-bypass-audit-scenarios.mjs`。`products` 不再是例外：它的门是
  `scripts/run-generated-module-scenarios.mjs`，2026-11-02 有一次独立真栈复跑——读数见交接件
  `D:/Rain6fish/handoff/products-gate-20261102.md`。
- 范围机器的管理员判定**仍是占位**：「管理员」指用户 1，直到角色映射定下。这半条**未变**。变的是另一半
  （**2026-10-11**）——宿主角色表现在**真去读**了（`YudaoRowScope`），但只为「全部行」那条豁免服务。
  在那之前本文件写的是「还没有这一步」，而那句话在写下时是真的。

**M2 之后的边界，用一句话说清。** 账本里 137 个 service 的每一行都有一个姿态（seam / tool-only / exempt），
25 条接缝都有真栈门，生成模块 `products` 也有门（`scripts/run-generated-module-scenarios.mjs`）——2026-11-02
同日复跑，读数见该交接件 `D:/Rain6fish/handoff/products-gate-20261102.md`。这份文件仍然只描述已经读出来的
形状，不把任何一条写成契约。

## 6. 真源在哪

| 问题 | 读 |
|---|---|
| 这个仓是什么、不做什么 | `KEELBASE-HOST.md` |
| 怎么弄出一个能跑的检出，以及路上的坑 | `KEELBASE-DEV.md` |
| 同一个问题在已冻结的 RuoYi 宿主上（写得更细） | `../../KeelBase-RuoYi/keelbase-docs/KEELBASE-AI-GUIDE.md` |
| 一个模块的门禁断言了什么 | `scripts/run-crm-customer-scenarios.mjs` |
| 什么说明一个模块已完全接入、什么被豁免 | `conformance/governance-coverage.tsv`，由 `node scripts/check-governance-coverage.mjs --require-full` 把守 |
| BPM 流程面由什么把守 | `scripts/run-bpm-process-instance-scenarios.mjs`、`scripts/run-bpm-task-scenarios.mjs`、`scripts/run-bpm-process-copy-scenarios.mjs` |
| FMS 接缝由什么把守 | `scripts/run-fms-voucher-scenarios.mjs` 与 `scripts/run-fms-read-seams-scenarios.mjs` |
| 广播面与文件面由什么把守 | `scripts/run-system-notice-scenarios.mjs`、`scripts/run-infra-file-scenarios.mjs` |
| REST 旁路记录由什么把守 | `scripts/run-bypass-audit-scenarios.mjs` |
| 生成模块由什么把守 | `scripts/run-generated-module-scenarios.mjs` |
| 一条完整的业务闭环长什么样、由哪道门把守 | `scripts/run-flagship-crm-scenarios.mjs`（见 §7） |
| 哪些文件归 Spec、哪些是手写 | `bash scripts/gen-from-spec.sh --check-boundary` |

## 7. 旗舰闭环，作为一个可以照抄的例子

上面说的都是怎么把一个**模块**纳入治理。这一节指出：当这些零件被装成**一条人真的能跑起来的业务闭环**时，
它们长什么样——新开发者该照抄的是这个整体，而不是分散的零件。

这条闭环是 `CrmFollowUpTools` 加上把守它的那道门：

- **一条给判断、而不是替你做判断的读。** `crm_follow_up_queue`（R1）至多返回调用方自己的十个客户，每条都带一个
  由模块自己字段算出来的理由——上次何时联系、下次何时该跟、是否被标记为待跟进、是否已关闭。联系方式与联系
  **内容**不投影。「有限且可解释」在这里的含义是：一个上限，加每一行一个 `why`。
- **一条走模块自己对象的写。** `record_crm_followup`（R3）调 `CrmFollowUpRecordService`，被扣下等人，并先读客户
  来定归属——这次读已经被模块自己的通知收窄，故「不存在」与「不是你的」得到同一个答案。
- **一次够得着模块的撤销。** 该结果类型在 `YudaoLocalCompensators` 里注册了补偿器；没有它，运行时会拒绝这次撤销，
  并说清缺了哪一件。
- **一道会说清「它没断言什么」的门。** `scripts/run-flagship-crm-scenarios.mjs` 走完八步，并明确说队列的**内容**
  不在线缆上——故它的绿灯只意味着「这条闭环在这个调用方下跑通了」，从不意味着「排序是对的」。

两条夹具教训写在那道门里，写下一道门之前值得先读：用裸 SQL 种的客户需要补一行 `crm_permission` 负责人行，
否则模块自己的删除会拒掉一次它本该允许的撤销；而审计行带的是**运行时签发**的会话号，不是调用方发来的那个。
