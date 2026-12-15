# `ai.enabled` vs `keelbase.ai.enabled`: two switches, two meanings

Date: 2026-12-15
Scope: read-only diagnosis. No source change, no commit, no push. The isolated stack used app `127.0.0.1:48411`, PostgreSQL `39871` (container `aien-pg`), Redis `39872` (container `aien-redis`) and database `aien_cap`; the jar was `yudao-server/target/yudao-server.jar` (sha256 `84cab1ada266af0d…`, JDK 25, build 2026-12-15 13:20). Both containers and the host were removed after the readings.

## Verdict

`/app/capabilities.ai.enabled` is **not** a projection of `keelbase.ai.enabled`, and it is **not a defect** that `--keelbase.ai.enabled=false` leaves it `true`. They are two independent switches on two different axes:

| Key | Read by | Controls | Default |
| --- | --- | --- | --- |
| `keelbase.app.ai.enabled` (with `providerConfigured`, `provider`) | runtime `ApplicationProfileProperties`, `@ConfigurationProperties(prefix = "keelbase.app")` | what `/app/capabilities.ai` declares | `enabled=true`, `providerConfigured=false`, `provider=""` |
| `keelbase.ai.enabled` | host `YudaoChatClientConfiguration`, `@ConditionalOnProperty` | whether the host builds a `ChatClient.Builder` and therefore whether the model-backed replier exists | absent = off |

No code path copies one into the other. The runtime jar (0.1.22) contains no `keelbase.ai` string, and no host/deployment file sets `keelbase.app.ai.*`.

## Where the declaration comes from

- Prefix and defaults: `D:/Rain6fish/KeelBase4J/keelbase4j-core/src/main/java/cn/com/keelbase/runtime/app/ApplicationProfileProperties.java:24` (`@ConfigurationProperties(prefix = "keelbase.app")`), `:93-95` (`enabled = true`, `providerConfigured = false`, `provider = ""`).
- Projection: `D:/Rain6fish/KeelBase4J/keelbase4j-core/src/main/java/cn/com/keelbase/runtime/web/AppInfoController.java:50-58` (`capabilities()`); `:74-81` (`aiBlock()`, with `block.put("enabled", ai.isEnabled())` at `:77`).
- The host declares `keelbase.app.preset`, `features` and `businessModules` in `yudao-server/src/main/resources/application-keelbase.yaml:95-139`, but has **no `ai:` key**; the `features` map (`:110-118`) has no `ai` entry either. The class defaults are therefore what the endpoint returns.

## Where the model loop comes from

- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoChatClientConfiguration.java:46` — `@ConditionalOnProperty(name = "keelbase.ai.enabled", havingValue = "true")`. The class, its `ChatClient.Builder` and its primary `ChatModel` exist only while that key is true.
- `:49-70` — when the loop is on, `declareProvider` sets `providerConfigured=true` and a provider label (commit `8902857d24`). When the loop is off the class is absent, so the runtime default `providerConfigured=false` remains.
- The Spring AI adapter registers the model-backed replier from the presence of that builder, and `/ai/chat` answers through it.

After `8902857d24`, `providerConfigured` already follows the model loop. `enabled` deliberately does not.

## Why `enabled=true` is intentional, not a bug

Four independent code statements:

1. Runtime javadoc, `ApplicationProfileProperties.java:86-90`: "`enabled` and `providerConfigured` are separate on purpose: the frontend has to tell 'AI is part of this application' from 'a model is actually wired up', and this runtime has the former without the latter".
2. Runtime contract test, `D:/Rain6fish/KeelBase4J/keelbase4j-runtime/src/test/java/cn/com/keelbase/runtime/AppContractTest.java:73-81`: the test is named `capabilitiesAiDistinguishesEnabledFromConfigured` and asserts exactly `enabled=true`, `providerConfigured=false`, with the comment "that difference is the whole reason the contract carries both flags".
3. Reference implementation, `D:/Rain6fish/KeelBase/Server-NestJS/src/app-version/capabilities.service.ts:49-52`: `enabled: flags.ai !== false` — the `ai` feature flag (`src/feature-flags/feature-flags.constants.ts:6,10`: env `FEATURE_AI_ENABLED`, default true) — while `providerConfigured` is computed from the configured provider and its API key (`:30-36`).
4. Contract schema, `D:/Rain6fish/KeelBase4J/conformance/vectors/schemas/v1/capabilities.schema.json:5`: the block exists so the frontend can tell "AI is on but no model is configured".

For this deployment, `enabled=true` is also factually correct: the product ships AI features (AI CRM, the deterministic planner, governed tools); the model loop is an optional provider behind them.

## Readings under two startup parameters

Common arguments: `--spring.profiles.active=local,keelbase`, the isolated datasources and Redis, `--keelbase.audit.hmac-key=…`, and no `spring.ai.openai.*` key. Only the last argument differs.

| Startup argument | `/app/capabilities.ai` | Read at |
| --- | --- | --- |
| `--keelbase.ai.enabled=false` | `{"enabled":true,"providerConfigured":false,"provider":""}` | `2026-12-15T10:29:54.239Z` |
| `--keelbase.app.ai.enabled=false` | `{"enabled":false,"providerConfigured":false,"provider":""}` | `2026-12-15T10:27:16.248Z` |
| BL-12 isolated bootstrap, same first case | `{"enabled":true,"providerConfigured":false,"provider":""}` | `2026-12-14T23:48Z` |

The second row proves the binding: the declaration listens to `keelbase.app.ai.enabled`, not to `keelbase.ai.enabled`.

## Deployment entrypoints: which key each sets

| Entrypoint | What it sets | Sets `keelbase.app.ai.*`? |
| --- | --- | --- |
| `scripts/run-server.sh:64-75` | `--keelbase.ai.enabled=true` only when `KEELBASE_MODEL_API_KEY` is set, plus `spring.ai.openai.*` | no |
| `deploy/demo-ecs/docker-compose.yml:77` | `--keelbase.ai.enabled=${AI_ENABLED:-false}` | no |
| `deploy/customer-env/docker-compose.yml:133` | `--keelbase.ai.enabled=${AI_ENABLED:-false}` | no |
| `scripts/dev-up.sh:224`, `scripts/host-up.sh:653-658` | delegate to `run-server.sh` | no |
| Helm | no chart in this checkout | — |
| `yudao-server/src/main/resources/application-keelbase.yaml:95-139` | `keelbase.app.preset/features/businessModules` | no `ai:` key |

No entrypoint sets `keelbase.app.ai.enabled`, so the runtime default `true` always applies. That is the operator-facing gap: `AI_ENABLED` looks like "the AI switch", but it only moves the model loop.

## Fix options

**Option A — make the declaration follow the model switch.**

- Add `--keelbase.app.ai.enabled=${AI_ENABLED:-false}` beside `--keelbase.ai.enabled` in both compose files, and `keelbase.app.ai.enabled=true` in the `run-server.sh` key branch (with an explicit `false` in the else); or add an unconditional host runner that reads `keelbase.ai.enabled` and writes `profile.getAi().setEnabled(...)`.
- Impact: `enabled` would mean "model loop on"; the state "AI on but no model configured" could no longer be expressed, contradicting the runtime javadoc, `AppContractTest` and the reference. Frontends that hide AI navigation on `enabled=false` would hide working deterministic AI features. Affects every `/app/capabilities.ai` consumer and the contract's intended vocabulary. Small diff, large semantic change.

**Option B — unify the key namespace.**

- Rename the host switch to something unambiguous under one prefix, for example `keelbase.app.ai.model-enabled`, keeping `keelbase.app.ai.enabled` as the product-feature declaration. The moderate version changes only the host key (three entrypoints plus docs and scripts); a full version also exposes `modelEnabled` in the runtime and extends the contract schema.
- Impact: removes the naming trap permanently. The moderate version leaves the frozen contract untouched; the full version touches runtime, schema, `AppContractTest`, docs and every deployment entrypoint. Renaming is breaking for existing deployments unless the old key is accepted during a transition.

**Option C — keep the code and document the two axes (recommended for this round).**

- Add a note beside `AI_ENABLED` in `deploy/demo-ecs/.env.example:31-48`, `deploy/customer-env/.env.example:49-54`, `deploy/demo-ecs/README.md:203-206` / `deploy/demo-ecs/README.zh-CN.md:174-177`, and `deploy/customer-env/README.md:89`: `keelbase.ai.enabled` switches the host's model loop; `/app/capabilities.ai.enabled` declares that the AI feature is part of the application and is controlled by `keelbase.app.ai.enabled` (default true); `providerConfigured` is the field that follows the loop.
- Impact: docs only; zero behaviour change; no contract change; removes the misreading that produced the BL-12 note. Optional companion (a product call): align Java's `ai.enabled` with the `features.ai` map the way the reference does, or state that the two are independent declarations.

**Recommendation:** C now, because the evidence says the current value is correct and the only harm is the name/doc gap. Choose A only if the product decides `enabled` should mean the model loop; that would be a contract-semantics change. Choose B if a namespace cleanup is already scheduled.

### Option C implemented

Documentation only; no code, contract or behaviour change, and no commit.

- `deploy/demo-ecs/.env.example:31-45` — the `AI_ENABLED` block now states that the switch moves the model loop only; `/app/capabilities.ai.enabled` follows `keelbase.app.ai.enabled` (default true), and `providerConfigured` is the field that follows the switch.
- `deploy/customer-env/.env.example:49-59` — the same note.
- `deploy/demo-ecs/README.md:203-210` and `deploy/demo-ecs/README.zh-CN.md:174-179` — the same sentence in the model-loop bullet.
- `deploy/customer-env/README.md:89,203` — an `AI_ENABLED` row added to both the English and the Chinese variable tables.

## Product decisions this diagnosis stops at

1. Does `ai.enabled` keep its current meaning ("AI is part of this application"), or should it follow the model loop? The runtime javadoc, its contract test and the reference implementation all say the former.
2. If the namespace is to be cleaned, is renaming `keelbase.ai.enabled` acceptable as a breaking deployment change, and is a transition alias needed?
3. Should Java's `ai.enabled` be derived from `features.ai` (reference behaviour), or remain a separate declared field?

## Constraints honoured

No source file was changed, nothing was committed or pushed. The isolated stack used only ports `48411` / `39871` / `39872` and containers `aien-pg` / `aien-redis`; both were removed after the readings, and the temporary bootstrap copy lived outside the repository. Production and other sessions' containers were not touched.

---

# `ai.enabled` 与 `keelbase.ai.enabled`：两个开关、两种含义

日期：2026-12-15
范围：只读诊断。未改源码、未提交、未推送。隔离栈使用宿主 `127.0.0.1:48411`、PostgreSQL `39871`（容器 `aien-pg`）、Redis `39872`（容器 `aien-redis`）、库 `aien_cap`；jar 为 `yudao-server/target/yudao-server.jar`（sha256 `84cab1ada266af0d…`，JDK 25，构建于 2026-12-15 13:20）。读数后两个容器与宿主均已删除。

## 判定

`/app/capabilities.ai.enabled` **不是** `keelbase.ai.enabled` 的投影；`--keelbase.ai.enabled=false` 之后它仍为 `true` **不是缺陷**。这是两个不同轴上的独立开关：

| 键 | 谁读它 | 控制什么 | 默认值 |
| --- | --- | --- | --- |
| `keelbase.app.ai.enabled`（连同 `providerConfigured`、`provider`） | 运行时 `ApplicationProfileProperties`，`@ConfigurationProperties(prefix = "keelbase.app")` | `/app/capabilities.ai` 声明什么 | `enabled=true`、`providerConfigured=false`、`provider=""` |
| `keelbase.ai.enabled` | 宿主 `YudaoChatClientConfiguration`，`@ConditionalOnProperty` | 宿主是否创建 `ChatClient.Builder`，从而模型版 replier 是否存在 | 不设即关闭 |

没有任何代码把两者连起来：运行时 jar（0.1.22）里没有 `keelbase.ai` 这个字符串，宿主与部署文件也没有任何一处设置 `keelbase.app.ai.*`。

## 声明的取值来源

- 前缀与默认值：`D:/Rain6fish/KeelBase4J/keelbase4j-core/src/main/java/cn/com/keelbase/runtime/app/ApplicationProfileProperties.java:24`（`@ConfigurationProperties(prefix = "keelbase.app")`）、`:93-95`（`enabled = true`、`providerConfigured = false`、`provider = ""`）。
- 投射：`D:/Rain6fish/KeelBase4J/keelbase4j-core/src/main/java/cn/com/keelbase/runtime/web/AppInfoController.java:50-58`（`capabilities()`）；`:74-81`（`aiBlock()`，`:77` 为 `block.put("enabled", ai.isEnabled())`）。
- 宿主在 `yudao-server/src/main/resources/application-keelbase.yaml:95-139` 只声明了 `keelbase.app.preset`、`features` 与 `businessModules`，**没有 `ai:` 键**；`features`（`:110-118`）里也没有 `ai` 一项。因此端点返回的就是类默认值。

## 模型回路的取值来源

- `yudao-server/src/main/java/cn/iocoder/yudao/server/keelbase/YudaoChatClientConfiguration.java:46` —— `@ConditionalOnProperty(name = "keelbase.ai.enabled", havingValue = "true")`。该类、它的 `ChatClient.Builder` 与 primary `ChatModel` 只在这个键为真时存在。
- `:49-70` —— 回路打开时，`declareProvider` 置 `providerConfigured=true` 并写 provider 标签（提交 `8902857d24`）。回路关闭时该类不存在，运行时的默认 `providerConfigured=false` 保留。
- Spring AI 适配器见着这个 builder 就注册模型版 replier，`/ai/chat` 经由它作答。

`8902857d24` 之后，`providerConfigured` 已经跟随模型回路；`enabled` 是刻意不跟随的。

## 为什么 `enabled=true` 是设计如此，不是缺陷

四条相互独立的代码依据：

1. 运行时 javadoc，`ApplicationProfileProperties.java:86-90`：`enabled` 与 `providerConfigured` 是**刻意分开**的 —— 前端要区分「AI 是本应用的一部分」与「模型确实接上了」，而本运行时正是前者有、后者无。
2. 运行时契约测试，`D:/Rain6fish/KeelBase4J/keelbase4j-runtime/src/test/java/cn/com/keelbase/runtime/AppContractTest.java:73-81`：测试名为 `capabilitiesAiDistinguishesEnabledFromConfigured`，断言的正是 `enabled=true`、`providerConfigured=false`，注释写着「这个差别正是契约同时带两个标志的全部理由」。
3. 参照实现，`D:/Rain6fish/KeelBase/Server-NestJS/src/app-version/capabilities.service.ts:49-52`：`enabled: flags.ai !== false` —— 即 `ai` 特性开关（`src/feature-flags/feature-flags.constants.ts:6,10`：环境变量 `FEATURE_AI_ENABLED`，默认 true）；而 `providerConfigured` 由配置的 provider 与对应 API Key 运行期算出（`:30-36`）。
4. 契约 schema，`D:/Rain6fish/KeelBase4J/conformance/vectors/schemas/v1/capabilities.schema.json:5`：这个块的存在意义就是让前端判断「AI 开了但没配模型」。

对本部署而言，`enabled=true` 在事实上也成立：产品本身带 AI 功能（AI CRM、确定性 planner、受治理工具），模型回路只是其后可选的 provider。

## 两种启动参数下的读数

公共参数：`--spring.profiles.active=local,keelbase`、隔离的数据源与 Redis、`--keelbase.audit.hmac-key=…`，且不给 `spring.ai.openai.*` 的 key。只有最后一个参数不同。

| 启动参数 | `/app/capabilities.ai` | 读取时间 |
| --- | --- | --- |
| `--keelbase.ai.enabled=false` | `{"enabled":true,"providerConfigured":false,"provider":""}` | `2026-12-15T10:29:54.239Z` |
| `--keelbase.app.ai.enabled=false` | `{"enabled":false,"providerConfigured":false,"provider":""}` | `2026-12-15T10:27:16.248Z` |
| BL-12 隔离首装，同一第一种情形 | `{"enabled":true,"providerConfigured":false,"provider":""}` | `2026-12-14T23:48Z` |

第二行证明绑定关系：声明听的是 `keelbase.app.ai.enabled`，不是 `keelbase.ai.enabled`。

## 部署入口各自设置的键

| 入口 | 设置了什么 | 是否设置 `keelbase.app.ai.*` |
| --- | --- | --- |
| `scripts/run-server.sh:64-75` | 仅当 `KEELBASE_MODEL_API_KEY` 存在时传 `--keelbase.ai.enabled=true`，外加 `spring.ai.openai.*` | 否 |
| `deploy/demo-ecs/docker-compose.yml:77` | `--keelbase.ai.enabled=${AI_ENABLED:-false}` | 否 |
| `deploy/customer-env/docker-compose.yml:133` | `--keelbase.ai.enabled=${AI_ENABLED:-false}` | 否 |
| `scripts/dev-up.sh:224`、`scripts/host-up.sh:653-658` | 转调 `run-server.sh` | 否 |
| Helm | 本检出无 chart | — |
| `yudao-server/src/main/resources/application-keelbase.yaml:95-139` | `keelbase.app.preset/features/businessModules` | 无 `ai:` 键 |

没有任何入口设置 `keelbase.app.ai.enabled`，故运行时默认 `true` 一直生效。这就是面向部署方的缺口：`AI_ENABLED` 看起来像「AI 总开关」，实际只拨动模型回路。

## 修正选项

**方案 A —— 让声明跟随模型开关。**

- 在两个 compose 文件里、紧挨 `--keelbase.ai.enabled` 增加 `--keelbase.app.ai.enabled=${AI_ENABLED:-false}`；在 `run-server.sh` 的 key 分支写 `keelbase.app.ai.enabled=true`（else 分支显式写 `false`）。或者加一个无条件的宿主 runner，读 `keelbase.ai.enabled` 后写 `profile.getAi().setEnabled(...)`。
- 影响：`enabled` 将表示「模型回路已开」，「AI 开了但没配模型」这一状态不再可表达，与运行时 javadoc、`AppContractTest` 和参照实现都相悖。以 `enabled=false` 隐藏 AI 导航的前端，会把仍可工作的确定性 AI 功能一并藏掉。影响所有 `/app/capabilities.ai` 消费方与契约既有词表。改动小，语义变化大。

**方案 B —— 统一键命名空间。**

- 把宿主开关改成一个在同一前缀下不含歧义的名字，例如 `keelbase.app.ai.model-enabled`，`keelbase.app.ai.enabled` 保留为产品特性声明。中度版本只改宿主键（三个入口加文档、脚本）；完整版本还在运行时暴露 `modelEnabled` 并扩展契约 schema。
- 影响：永久消除命名陷阱。中度版本不碰冻结契约；完整版本要动运行时、schema、`AppContractTest`、文档与全部部署入口。改名对既有部署是破坏性的，除非过渡期同时接受旧键。

**方案 C —— 代码不动，把两条轴写进文档（本轮推荐）。**

- 在 `deploy/demo-ecs/.env.example:31-48`、`deploy/customer-env/.env.example:49-54`、`deploy/demo-ecs/README.md:203-206` / `deploy/demo-ecs/README.zh-CN.md:174-177`、`deploy/customer-env/README.md:89` 的 `AI_ENABLED` 旁加一段说明：`keelbase.ai.enabled` 开关的是宿主模型回路；`/app/capabilities.ai.enabled` 声明的是「AI 是本应用的一部分」，由 `keelbase.app.ai.enabled` 控制（默认 true）；跟随回路的是 `providerConfigured`。
- 影响：只改文档；行为零变化；契约不动；消除产生 BL-12 那条记录的误读。可选的配套（属产品口径）：像参照实现那样让 Java 的 `ai.enabled` 与 `features.ai` 联动，或明确说明二者是各自独立的声明。

**建议：** 本轮选 C。证据表明当前取值是对的，唯一的问题是名字与文档造成的误读。只有产品决定让 `enabled` 表示模型回路时才选 A —— 那是契约语义变更。若已计划清理命名空间，再选 B。

### 方案 C 已实施

只改文档；不改代码、不改契约、不改行为，也未提交。

- `deploy/demo-ecs/.env.example:31-45` —— `AI_ENABLED` 注释块写明：本开关只拨模型回路；`/app/capabilities.ai.enabled` 跟随 `keelbase.app.ai.enabled`（默认 true），跟随本开关的是 `providerConfigured`。
- `deploy/customer-env/.env.example:49-59` —— 同样的说明。
- `deploy/demo-ecs/README.md:203-210` 与 `deploy/demo-ecs/README.zh-CN.md:174-179` —— 在模型回路那一条里补同一句话。
- `deploy/customer-env/README.md:89,203` —— 英文与中文变量表各加一行 `AI_ENABLED`。

## 需要产品定夺的地方（本诊断停在这里）

1. `ai.enabled` 保持现在的含义（「AI 是本应用的一部分」），还是改为跟随模型回路？运行时 javadoc、契约测试与参照实现都指向前者。
2. 若要清理命名空间，把 `keelbase.ai.enabled` 改名作为破坏性部署变更是否可接受？过渡期是否需要同时接受旧键？
3. Java 的 `ai.enabled` 是否应像参照实现那样由 `features.ai` 推导，还是保留为独立声明字段？

## 约束遵守

未改任何源码文件，未提交、未推送。隔离栈只使用端口 `48411` / `39871` / `39872` 与容器 `aien-pg` / `aien-redis`；读数后均已删除，临时灌库脚本副本放在仓库之外。未触碰生产环境与其它会话的容器。
