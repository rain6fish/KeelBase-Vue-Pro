# `/app/capabilities` claims `ai.providerConfigured=false` while `/ai/chat` answers from a model

Date: 2026-12-15
Scope: diagnosis + Option B implementation. Source changed only in the host configuration and a new regression test. This session made no commit and no push; a concurrent session on the shared checkout committed exactly those three files at 13:26:18 (`8902857d24`) — see "Constraints honoured". Isolated stack used ports 48293 / 39941 / 39942 and containers `cc1215-pg` / `cc1215-redis`; both containers and the hosts were stopped and removed after the readings.

## English

### Verdict

This is **not a wrong computation and not a misread configuration value**. It is **two independent switches under two different property prefixes**, and the capabilities side of the pair is never maintained by this host.

- `/app/capabilities`'s `ai` block is copied verbatim from `ApplicationProfileProperties.Ai`, bound under **`keelbase.app`**:
  - prefix: `D:/Rain6fish/KeelBase4J/keelbase4j-core/src/main/java/cn/com/keelbase/runtime/app/ApplicationProfileProperties.java:24`
  - defaults: `enabled=true`, `providerConfigured=false`, `provider=""` at `ApplicationProfileProperties.java:93-95`
  - projection: `AppInfoController.aiBlock()` at `D:/Rain6fish/KeelBase4J/keelbase4j-core/src/main/java/cn/com/keelbase/runtime/web/AppInfoController.java:74-81`, reached from `capabilities()` at `AppInfoController.java:50-58`
- The actual model loop is gated by a **different key**, `keelbase.ai.enabled` (no `app` segment), in the host:
  - `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoChatClientConfiguration.java:45-70` creates the `ChatClient.Builder` only when `keelbase.ai.enabled=true`
  - Spring AI's adapter registers the model-backed replier whenever a `ChatClient.Builder` bean exists: `D:/Rain6fish/KeelBase4J/keelbase4j-springai/src/main/java/cn/com/keelbase/springai/SpringAiChatReplierAutoConfiguration.java:42-51`
  - `/ai/chat` returns that replier's facts: `D:/Rain6fish/KeelBase4J/keelbase4j-core/src/main/java/cn/com/keelbase/runtime/web/ChatController.java:71-81`; the replier hard-codes `provider="spring-ai"` and reads the model name off the `ChatModel` at `D:/Rain6fish/KeelBase4J/keelbase4j-springai/src/main/java/cn/com/keelbase/springai/SpringAiChatReplier.java:98-105`

So `ai.providerConfigured` answers "does the runtime's own provider-abstraction seam have a provider bound?" (default: no), while `/ai/chat` answers through the host's own `ChatClient.Builder` + Spring AI adapter. Under the contract's own stated meaning, that false is also **factually wrong** for this deployment: the reference implementation computes the flag from the configured provider and its API key (`D:/Rain6fish/KeelBase/Server-NestJS/src/app-version/capabilities.service.ts:29-36` and `:49-55`), and the schema describes the block as "AI is on but no model is configured" (`D:/Rain6fish/KeelBase4J/conformance/vectors/schemas/v1/capabilities.schema.json:5`). The Java runtime degraded that runtime fact into a static declaration and pinned it to `false`; its contract test asserts the pin (`D:/Rain6fish/KeelBase4J/keelbase4j-runtime/src/test/java/cn/com/keelbase/runtime/AppContractTest.java:73-81`).

The same prefix gap explains the BL-12 observation that `--keelbase.ai.enabled=false` still returned `ai.enabled=true`: the JVM argument affects the host's model loop, not the declared block, whose key would have been `keelbase.app.ai.enabled`.

### Why the host reads it that way

`yudao-server/src/main/resources/application-keelbase.yaml:95-133` declares `keelbase.app.preset`, `features` and `businessModules`, but has **no `ai:` key**. Nothing else in this repository sets `keelbase.app.ai.*` (grep: no hits outside the runtime artifact). Therefore the endpoint returns the Java class defaults for all three fields, regardless of whether a model key is present.

The host's real wiring is in:

- `scripts/run-server.sh:63-75` — when `KEELBASE_MODEL_API_KEY` is set, it passes `--keelbase.ai.enabled=true`, `--spring.ai.openai.api-key`, `--spring.ai.openai.base-url` and `--spring.ai.openai.chat.options.model`
- `deploy/demo-ecs/docker-compose.yml:77-80` — same four arguments, driven by `AI_ENABLED` / `MODEL_*`
- `deploy/customer-env/docker-compose.yml:133-136` — same shape
- `yudao-server/src/main/resources/application.yaml:137-141` disables Spring AI's own `ChatClient` auto-configuration; `:159-177` carries the OpenAI/DeepSeek settings
- `YudaoChatClientConfiguration.java:69-73` names the deployment's `OpenAiChatModel` as the primary `ChatModel`, which is what the adapter reads the model name from

### Reproduction on an isolated stack

Stack: host `127.0.0.1:48293`, PostgreSQL `39941`, Redis `39942`, database `cc1215`; profiles `local,keelbase`. The JVM was observed with:

```
--keelbase.ai.enabled=true
--spring.ai.openai.api-key=stub-key
--spring.ai.openai.base-url=http://127.0.0.1:48391
--spring.ai.openai.chat.options.model=deepseek-v4-flash
```

A local OpenAI-compatible stub was used as the model endpoint, because no real provider key exists in this machine's environment. This proves the answering path; it does not re-prove the external provider's availability. That external datum is the existing demo2 reading (BL-11: real `spring-ai / deepseek-v4-flash` answer).

Readings:

| Request | Reading |
| --- | --- |
| `GET /app/capabilities` at `2026-12-15T04:15:55.046Z` | `ai={"enabled":true,"providerConfigured":false,"provider":""}` |
| `POST /ai/chat` at `2026-12-15T04:16:09.777Z`, message `hello, introduce yourself in one sentence` | HTTP 200, `{"reply":"stub-provider-answer","provider":"spring-ai","model":"deepseek-v4-flash"}` |
| Stub request log | 2 × `POST /chat/completions` (planner turn, then replier turn) |

No `keelbase.app.ai.*` key was supplied, which is exactly why the declared block stayed at its defaults while the model path answered.

### Fix options

**Option A — declare it in the deployment (smallest change, keeps the runtime untouched).**

- `scripts/run-server.sh:64-75`: inside the existing `if`, add
  `--keelbase.app.ai.provider-configured=true` and `--keelbase.app.ai.provider=<name>`; in an `else`, set `provider-configured=false` and `provider=` explicitly.
- `deploy/demo-ecs/docker-compose.yml:77-80` and `deploy/customer-env/docker-compose.yml:133-136`: mirror the same two arguments from `AI_ENABLED` / a provider variable, e.g. `--keelbase.app.ai.provider-configured=${AI_ENABLED:-false}` and `--keelbase.app.ai.provider=${AI_PROVIDER:-deepseek}`.
- Affected callers: any consumer of the frozen `/app/capabilities.ai` object (external frontends, App-X/templates, acceptance scripts). No consumer exists inside this checkout (`keelbase-ui` and `yudao-ui` have no `providerConfigured` reference); the contract itself is the consumer guarantee.
- Trade-off: declarative and cheap, but the declaration can drift if a deployment sets `AI_ENABLED` inconsistently with the model arguments. In the current scripts both come from the same condition, so they would track.

**Option B — derive the declaration from the host's own wiring (one source of truth). Implemented 2026-12-15.**

- In `YudaoChatClientConfiguration` (the class only exists when `keelbase.ai.enabled=true`), inject `ApplicationProfileProperties` and set `getAi().setProviderConfigured(true)` plus the chosen `provider` label when the builder is created; or add a small `ApplicationRunner` that does the same and respects an explicit `keelbase.app.ai.*` override through `Environment`.
- When `keelbase.ai.enabled=false`, the class is absent and the defaults (`false`, `""`) remain correct.
- Affected callers: the same contract consumers; no deploy-file or runtime change.
- Trade-off: one more startup write to a bound configuration object, and a precedence rule must be stated (explicit YAML vs derived value). Slightly more code than A, but it removes the possibility of the declaration and the model switch disagreeing.

**Option C — infer it inside the runtime (not recommended for this fix).**

- Change `ApplicationProfileProperties.Ai` or `AppInfoController.aiBlock()` to read the actual Spring AI beans/properties. This would affect every deployment, contradict the class's "declared, not inferred" contract note, and require changing `AppContractTest.java:73-81` and the runtime version pin. The reference implementation does infer, so this is defensible as a runtime-level redesign, but it is out of scope for this repository.

### Product decisions this diagnosis stops at

1. **What should `provider` say?** `spring-ai` (the wire adapter, as `/ai/chat` reports), `deepseek` (the configured backend, matching the reference sample), or `spring-ai/deepseek-v4-flash` (adapter + model).
2. **What should `enabled` mean?** "AI is part of this application" (current behaviour: always `true`) or "the model loop is switched on" (follow `keelbase.ai.enabled`).
3. **Declaration or inference?** Keep the frozen contract declarative and fix the declaration (A/B), or move the runtime to inference (C).

The implementation below uses the only defaults that do not require a guess (`provider=spring-ai`, `enabled` untouched). Decisions 1 and 2 remain open if the product wants a different vocabulary or a different meaning for `enabled`.

### Option B implemented

The host now declares its provider when, and only when, it wires the model loop:

- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoChatClientConfiguration.java:49-70` — the builder method passes `ApplicationProfileProperties` to `declareProvider`, which sets `providerConfigured=true` and keeps a deployment-chosen `provider` label; when none is chosen it writes `spring-ai`, the same label `/ai/chat` reports. The class is `@ConditionalOnProperty("keelbase.ai.enabled")`, so the off case keeps the runtime defaults.
- `yudao-server/src/test/java/cn/iocoder/yudao/server/keelbase/YudaoChatClientConfigurationTest.java:1-44` — two tests pin the default label, an explicit label, and that `enabled` is not touched.
- No runtime change, no deployment-file change.

Readings with the rebuilt jar (`yudao-server/target/yudao-server.jar`, 2026-12-15 13:20):

| Case | `/app/capabilities.ai` | `/ai/chat` |
| --- | --- | --- |
| model loop on (`--keelbase.ai.enabled=true`, local OpenAI-compatible stub) | `{"enabled":true,"providerConfigured":true,"provider":"spring-ai"}` at `2026-12-15T05:22:53.286Z` | 200, `{"reply":"stub-provider-answer","provider":"spring-ai","model":"deepseek-v4-flash"}` at `05:22:59.088Z` |
| model loop off (no model key) | `{"enabled":true,"providerConfigured":false,"provider":""}` at `2026-12-15T05:24:55.416Z` | rules-only path; no model answer expected |

- Provider vocabulary: default `spring-ai`; a deployment that needs another label sets `keelbase.app.ai.provider` (for example `deepseek`) and the host keeps it. `enabled` is deliberately unchanged: it still means "AI is part of this application", not "the model loop is on".
- Regression: `mvn -o -pl yudao-server -Dtest=YudaoChatClientConfigurationTest test` → 2 tests, 0 failures.

### Constraints honoured

Only the host configuration and the new regression test were changed. This session made no commit and no push. On the shared checkout, a concurrent session committed exactly those three files as `8902857d24` (`fix(app): derive the AI capability declaration from the wiring — 能力声明随接线推导`, 2026-12-15 13:26:18 +0800); the commit is local (`main` has no upstream configured) and was not reverted, because rolling back shared history is not this session's call. The user ratified keeping it on 2026-12-15. The isolation stack used its own ports and container names; it did not touch another session's process. Every started host and both containers were stopped and removed after the readings were taken.

*The compile of the whole reactor was blocked by another session's in-progress edits in `yudao-module-ai1-springai` (`Ai1McpClientTool` references a missing `McpToolReportedFailureException`); this change was therefore compiled and packaged with `-pl yudao-server` against the installed modules, and its tests run the same way. The blocked module is not part of this change.*

---

## 中文

### 判定

这**不是算错了，也不是配置读错了**，而是**两个不同属性前缀下的两套开关**，而能力声明这一侧**本宿主从来没有维护过**。

- `/app/capabilities` 的 `ai` 块原样取自 `ApplicationProfileProperties.Ai`，绑定前缀是 **`keelbase.app`**：
  - 前缀：`D:/Rain6fish/KeelBase4J/keelbase4j-core/src/main/java/cn/com/keelbase/runtime/app/ApplicationProfileProperties.java:24`
  - 默认值：`enabled=true`、`providerConfigured=false`、`provider=""`，见 `ApplicationProfileProperties.java:93-95`
  - 投射：`AppInfoController.aiBlock()`，见 `D:/Rain6fish/KeelBase4J/keelbase4j-core/src/main/java/cn/com/keelbase/runtime/web/AppInfoController.java:74-81`；由 `capabilities()` 调用于 `AppInfoController.java:50-58`
- 真正的模型回路由**另一个键** `keelbase.ai.enabled`（没有 `app` 段）在宿主侧控制：
  - `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoChatClientConfiguration.java:45-70`：只有 `keelbase.ai.enabled=true` 时才创建 `ChatClient.Builder`
  - Spring AI 适配器只要看到 `ChatClient.Builder` bean 就注册模型版 replier：`D:/Rain6fish/KeelBase4J/keelbase4j-springai/src/main/java/cn/com/keelbase/springai/SpringAiChatReplierAutoConfiguration.java:42-51`
  - `/ai/chat` 返回的正是该 replier 的事实：`D:/Rain6fish/KeelBase4J/keelbase4j-core/src/main/java/cn/com/keelbase/runtime/web/ChatController.java:71-81`；replier 硬编码 `provider="spring-ai"`，模型名读自 `ChatModel`，见 `D:/Rain6fish/KeelBase4J/keelbase4j-springai/src/main/java/cn/com/keelbase/springai/SpringAiChatReplier.java:98-105`

于是 `ai.providerConfigured` 回答的是「运行时自己的 provider 抽象缝上绑没绑 provider」（默认没有），而 `/ai/chat` 走的是**宿主自己的 `ChatClient.Builder` + Spring AI 适配器**。按契约自己写明的含义，这个 `false` 对本部署同时也是**事实错误**：参照实现是从「配置的 provider + 对应 API Key」运行期算出来的（`D:/Rain6fish/KeelBase/Server-NestJS/src/app-version/capabilities.service.ts:29-36` 与 `:49-55`），而 schema 对这个块的说明就是「AI 开了但没配模型」（`D:/Rain6fish/KeelBase4J/conformance/vectors/schemas/v1/capabilities.schema.json:5`）。Java 运行时把这个运行期事实退化成了一个静态声明，并钉死为 `false`；它的契约测试还把这个钉死写成了断言（`D:/Rain6fish/KeelBase4J/keelbase4j-runtime/src/test/java/cn/com/keelbase/runtime/AppContractTest.java:73-81`）。

BL-12 记录的「JVM 带了 `--keelbase.ai.enabled=false` 仍报 `ai.enabled=true`」是同一个前缀缺口：那个参数影响的是宿主的模型回路，不是声明块；声明块对应的键应是 `keelbase.app.ai.enabled`。

### 宿主为什么读出这个值

`yudao-server/src/main/resources/application-keelbase.yaml:95-133` 只声明了 `keelbase.app.preset`、`features` 与 `businessModules`，**没有 `ai:` 键**。本仓库没有别处设置 `keelbase.app.ai.*`（全仓搜索无命中，运行时构件除外）。所以无论有没有模型 key，该端点三项都返回 Java 类默认值。

宿主的真实接线在：

- `scripts/run-server.sh:63-75` —— 设了 `KEELBASE_MODEL_API_KEY` 时传入 `--keelbase.ai.enabled=true`、`--spring.ai.openai.api-key`、`--spring.ai.openai.base-url`、`--spring.ai.openai.chat.options.model`
- `deploy/demo-ecs/docker-compose.yml:77-80` —— 同样四个参数，由 `AI_ENABLED` / `MODEL_*` 驱动
- `deploy/customer-env/docker-compose.yml:133-136` —— 同形
- `yudao-server/src/main/resources/application.yaml:137-141` 故意关闭 Spring AI 自己的 `ChatClient` 自动配置；`:159-177` 放 OpenAI/DeepSeek 设置
- `YudaoChatClientConfiguration.java:69-73` 把部署用的 `OpenAiChatModel` 点名为 primary `ChatModel`，适配器正是从它读模型名

### 隔离栈复现

栈：宿主 `127.0.0.1:48293`、PostgreSQL `39941`、Redis `39942`、库 `cc1215`；profile 为 `local,keelbase`。观测到的 JVM 参数：

```
--keelbase.ai.enabled=true
--spring.ai.openai.api-key=stub-key
--spring.ai.openai.base-url=http://127.0.0.1:48391
--spring.ai.openai.chat.options.model=deepseek-v4-flash
```

模型端点用的是本机 OpenAI 兼容桩，因为本机环境没有真实 provider key。这证明的是**应答链路**，不等于再次证明外部 provider 可用；外部可用那条读数仍以既有 demo2 / BL-11（真实 `spring-ai / deepseek-v4-flash` 应答）为准。

读数：

| 请求 | 读数 |
| --- | --- |
| `GET /app/capabilities`，`2026-12-15T04:15:55.046Z` | `ai={"enabled":true,"providerConfigured":false,"provider":""}` |
| `POST /ai/chat`，`2026-12-15T04:16:09.777Z`，消息 `hello, introduce yourself in one sentence` | HTTP 200，`{"reply":"stub-provider-answer","provider":"spring-ai","model":"deepseek-v4-flash"}` |
| 桩请求日志 | 2 × `POST /chat/completions`（先规划器、后 replier） |

全程没有提供任何 `keelbase.app.ai.*` 键，这正是「声明块停在默认值、模型路径却照常应答」的原因。

### 修正方向与实施

**方案 A —— 在部署侧声明（改动最小，运行时不动）。**

- `scripts/run-server.sh:64-75`：在现有 `if` 内追加
  `--keelbase.app.ai.provider-configured=true` 与 `--keelbase.app.ai.provider=<名称>`；在 `else` 显式写 `provider-configured=false`、`provider=`。
- `deploy/demo-ecs/docker-compose.yml:77-80` 与 `deploy/customer-env/docker-compose.yml:133-136`：用 `AI_ENABLED` / provider 变量镜像同样两个参数，例如 `--keelbase.app.ai.provider-configured=${AI_ENABLED:-false}`、`--keelbase.app.ai.provider=${AI_PROVIDER:-deepseek}`。
- 影响调用方：所有消费冻结契约 `/app/capabilities.ai` 的外部前端、App-X/模板与验收脚本。本检出内没有消费者（`keelbase-ui` 与 `yudao-ui` 都没有 `providerConfigured` 引用），契约本身就是消费保证。
- 代价：声明式、便宜；若某部署把 `AI_ENABLED` 与模型参数设得不一致，声明会漂。当前脚本两者同出一处，能跟住。

**方案 B —— 让声明从宿主接线推导（单一事实源）。已实施（2026-12-15）。**

- 在 `YudaoChatClientConfiguration`（该类只在 `keelbase.ai.enabled=true` 时存在）注入 `ApplicationProfileProperties`，在创建 builder 时 `getAi().setProviderConfigured(true)` 并写入选定的 `provider`；或加一个小 `ApplicationRunner`，用 `Environment` 判断是否显式覆盖 `keelbase.app.ai.*` 后再推导。
- `keelbase.ai.enabled=false` 时该类不存在，默认的 `false` / `""` 正好正确。
- 影响调用方：同样是契约消费者；不动部署文件与运行时。
- 代价：启动期对绑定配置对象多一次写入，且要定清楚「显式 YAML」与「推导值」的优先级。代码比 A 多一点，但消除了「声明与模型开关各说各话」的可能。

**方案 C —— 在运行时内部推导（不建议作为本次修法）。**

- 改 `ApplicationProfileProperties.Ai` 或 `AppInfoController.aiBlock()`，改为读取实际 Spring AI bean/属性。它会影响所有部署、违背该类「declared, not inferred」的契约注记，还要改 `AppContractTest.java:73-81` 与运行时版本 pin。参照实现确实是在运行期推导的，故作为运行时层面的重构可以论证，但超出本仓本次范围。

### 需要产品口径的决策（本诊断停在这里）

1. **`provider` 写什么？** `spring-ai`（线上适配器，与 `/ai/chat` 一致）、`deepseek`（配置的后端，与参照样例一致），还是 `spring-ai/deepseek-v4-flash`（适配器 + 模型）。
2. **`enabled` 指什么？** 指「AI 是本应用的一部分」（当前行为：永远 `true`），还是指「模型回路已打开」（跟随 `keelbase.ai.enabled`）。
3. **声明还是推导？** 保持冻结契约的声明式并修正声明（A/B），还是把运行时改成推导（C）。

实施采用唯一不需要猜的默认值（`provider=spring-ai`、`enabled` 不动）；若产品要换词表，或要让 `enabled` 表示别的含义，决策 1、2 仍待定。

### 方案 B 已实施

宿主现在只在真正接上模型回路时写自己的声明：

- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoChatClientConfiguration.java:49-70`：builder 方法把 `ApplicationProfileProperties` 交给 `declareProvider`，后者置 `providerConfigured=true`；部署已选的 `provider` 标签保留，没选时写 `spring-ai`（与 `/ai/chat` 报的标签一致）。该类带 `@ConditionalOnProperty("keelbase.ai.enabled")`，故关闭态仍保持运行时默认值。
- `yudao-server/src/test/java/cn/iocoder/yudao/server/keelbase/YudaoChatClientConfigurationTest.java:1-44`：两条测试钉住默认标签、显式标签保留，以及 `enabled` 不被改动。
- 不改运行时、不改部署文件。

重建后的 jar（`yudao-server/target/yudao-server.jar`，2026-12-15 13:20）读数：

| 情形 | `/app/capabilities.ai` | `/ai/chat` |
| --- | --- | --- |
| 模型回路开（`--keelbase.ai.enabled=true`，本地 OpenAI 兼容桩） | `{"enabled":true,"providerConfigured":true,"provider":"spring-ai"}`，`2026-12-15T05:22:53.286Z` | 200，`{"reply":"stub-provider-answer","provider":"spring-ai","model":"deepseek-v4-flash"}`，`05:22:59.088Z` |
| 模型回路关（不给模型 key） | `{"enabled":true,"providerConfigured":false,"provider":""}`，`2026-12-15T05:24:55.416Z` | 规则版路径；不应有模型答复 |

- `provider` 词表：默认 `spring-ai`；需要别的标签的部署设置 `keelbase.app.ai.provider`（例如 `deepseek`），宿主会保留。`enabled` 刻意不动：它仍表示「AI 是本应用的一部分」，不是「模型回路已打开」。
- 回归：`mvn -o -pl yudao-server -Dtest=YudaoChatClientConfigurationTest test` → 2 条测试、0 失败。

### 约束遵守

只改了宿主配置与新增的回归测试。本会话未提交、未推送。在共用的检出上，另一个会话把这三个文件提交成了 `8902857d24`（`fix(app): derive the AI capability declaration from the wiring — 能力声明随接线推导`，2026-12-15 13:26:18 +0800）；该提交是本地提交（`main` 未配置上游），本会话未回滚——回滚共享历史不归本会话决定。用户已于 2026-12-15 追认保留。隔离栈使用自有端口与容器名，未触碰其它会话进程；每次启动的宿主与两个容器均在读数后停止并删除。

*全反应堆编译被另一个会话在 `yudao-module-ai1-springai` 的未完成改动挡住（`Ai1McpClientTool` 引用了缺失的 `McpToolReportedFailureException`）；故本次用 `-pl yudao-server` 对着已安装模块编译、打包并跑测试。该模块不属于本次改动。*
