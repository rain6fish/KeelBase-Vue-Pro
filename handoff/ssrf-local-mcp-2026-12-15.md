# Decision sheet: should the MCP gateway accept local / loopback MCP servers?

Date: 2026-12-15
Scope: read-only analysis of `D:/Rain6fish/KeelBase` (`Server-NestJS`). No source change, no commit, no push. Nothing was executed against a running stack; every claim below is read from the source at the checkout's current `main`, and each is paired with a check that can refute it.

## English

### 1. What the implementation actually does

Registration is guarded at exactly one point:

- `Server-NestJS/src/mcp/gateway/mcp-gateway.service.ts:153-163` — `registerServer()` calls `assertPublicUrl(url)` at `:155` before writing, then appends to the `mcp_servers` settings value at `:161`.
- `Server-NestJS/src/mcp/gateway/mcp-gateway.controller.ts:51-56` — the only caller is `POST /api/v1/admin/mcp/servers`, gated by `CheckPolicies(can('manage','all'))`, i.e. admin only.
- `Server-NestJS/src/common/utils/ssrf.ts:41-62` — `assertPublicUrl` resolves the hostname with `dns.lookup(all:true)` and refuses if **any** resolved address is private; resolution failure also refuses. The refusal is a plain `Error` carrying `目标地址为内网/回环/链接本地，已阻止（防 SSRF）`.
- `Server-NestJS/src/common/utils/ssrf.ts:10-25` — the blocked set is `0/8`, `10/8`, `127/8`, `169.254/16`, `172.16-31`, `192.168/16`, plus IPv6 `::`, `::1`, `fe80::/10`, `fc00::/7`.

Three properties of that guard matter for the decision:

1. **The check runs at registration only.** `_makeTransport` (`mcp-gateway.service.ts:385-390`) and `_callRemote` (`:361-383`) perform no address check. A hostname that resolves public when registered and internal later (DNS rebinding, split-horizon change, a record edited in place) connects to the internal address for every subsequent call. The guard is a registration-time gate, not an egress control.
2. **The settings key is an unchecked, unaudited bypass.** `PUT /api/v1/settings/mcp_servers` reaches `SettingsService.set` (`Server-NestJS/src/settings/settings.service.ts:112-126`), which stringifies whatever value it is given and writes it; there is no URL, scheme, array-shape or address validation anywhere on that path. The endpoint carries `@SkipAudit()` (`Server-NestJS/src/settings/settings.controller.ts:28-34`). So the "workaround" is admin-only, unvalidated, and leaves no operation-audit row. `listServers()` (`mcp-gateway.service.ts:142-151`) reads that value back and the gateway will connect to whatever is in it.
3. **A refusal is reported as a server fault.** The thrown plain `Error` is not a `HttpException`, so `AllExceptionsFilter` maps it to HTTP 500 with the generic body `服务器内部错误` and keeps the real text in the log only (`Server-NestJS/src/common/filters/http-exception.filter.ts:43-45, 96-99`). Any 5xx triggers the alert webhook (`:106-118`). A blocked registration therefore looks like a crash and pages whoever is on call, instead of saying "this address is refused".

Origin: the check was added in `b5c72068` (2026-08-28), a P0 hardening pass driven by an external security review, together with the webhook guard. The deployment checklist still carries it as a launch gate (`docs/integrator-kit/governance-deployment-guide.md:61`).

There is a deliberate counter-example in the same codebase: the sidecar registry refuses only **literal** private IPs and explicitly does **not** resolve hostnames, because its standard deployment uses internal names like `http://sidecar:3200` (`Server-NestJS/src/governance/sidecar-registry.service.ts:18-36`). The product has therefore already accepted "internal target by name" once; the MCP gateway is the stricter of the two.

### 2. Affected scenarios today

| Deployment / target | Address shape | Current outcome |
|---|---|---|
| Local development, server and MCP server both on the host | `http://127.0.0.1:PORT/mcp` or `http://localhost:PORT/mcp` | **Refused** (resolves to `127.0.0.1` / `::1`) |
| Single-machine `docker compose`, MCP server on the host | `http://host.docker.internal:PORT/mcp` | **Refused** (host gateway / LAN address is RFC1918) |
| Single-machine `docker compose`, MCP server as another compose service | `http://mcp:9000/mcp` | **Refused** (service name resolves to `172.x`) |
| Single container (`Dockerfile.single` / `docker-single.sh`) | `127.0.0.1` is the container's own loopback | **Refused**, and even permitting loopback would not reach a host-side server |
| MCP server on another machine in the LAN | `10.x` / `192.168.x` / `172.16-31` | **Refused** |
| Internal DNS name (split-horizon) | resolves to a private address | **Refused** |
| Public MCP server | public A/AAAA record | **Allowed** |
| Hostname with both public and private records | mixed | **Refused** (any private address wins) |
| Cloud metadata | `169.254.169.254` | **Refused** |

Net effect: the only deployment that can register an MCP server through the governed path is one whose MCP server is reachable on the public internet. Every in-house deployment — which is the product's normal shape — must use the unaudited settings key, or not use the feature.

### 3. Options

#### Option A — keep the refusal; document the settings-key workaround

**Boundary.** No code change. `registerServer` keeps refusing every private target. The manual states that a local MCP server is registered by writing the `mcp_servers` settings value, and that this path is unsupported by the SSRF check.

**Risk.** This makes the documented answer a path that is unaudited (`@SkipAudit()`), unvalidated (any string, any scheme, any shape) and unchecked at use. Whatever the governance collateral says about "who registered which MCP server and when" would then be false for exactly the deployment most users run. It also teaches operators that the security control has an official bypass, which removes the incentive to ever fix it properly. The refusal continues to surface as a 500 plus an alert.

**Falsifiable acceptance criteria.**
- A1. `POST /api/v1/admin/mcp/servers` with `{"name":"x","url":"http://127.0.0.1:9000/mcp"}` returns HTTP 500 with the generic body, and the process log contains the SSRF sentence.
- A2. `PUT /api/v1/settings/mcp_servers` with `[{"name":"x","url":"http://127.0.0.1:9000/mcp"}]` returns 200; `GET /api/v1/admin/mcp/tools` lists that server's tools; `POST /api/v1/admin/mcp/call` executes.
- A3. `operation_audit_logs` contains a row for the successful `POST /admin/mcp/servers` (public URL) and **no** row for the `PUT /settings/mcp_servers` that added the loopback one. If a row exists, `@SkipAudit()` is not doing what this sheet says.
- A4. Neither `docs/project.spec.md` nor the manuals mention a route to register a local MCP server. If they already do, the "document it" part is not new work.
- A5. `PUT /api/v1/settings/mcp_servers` with the string value `not json` returns 200 and stores it; `listServers()` then silently returns `[]` (`mcp-gateway.service.ts:145-149`), so the feature goes dark with no error. The bypass accepts the write, not the semantics — if this returns 4xx, the path is narrower than stated. (An object body fails the DTO's `IsString` and returns 400; only string-typed garbage gets through, so the criterion is about the string form.)

#### Option B — explicit switch, loopback only

**Boundary.** An opt-in switch (env/config, e.g. `KEELBASE_MCP_ALLOW_LOOPBACK=true`, default off). When on, a target is permitted only if **every** resolved address is in `127.0.0.0/8` or `::1`. `169.254/16`, `0/8`, RFC1918 and IPv6 link-local/ULA stay blocked unconditionally. The switch state is read at registration and recorded with the registration event.

**Risk.** It fixes the developer-laptop case and nothing else. Every Docker shape (compose service name, `host.docker.internal`, LAN host) still fails, so the pressure to use the unaudited settings key stays for the product's main deployments — the exception would be bought without removing the bypass. It also opens the whole loopback interface: an admin can point the gateway at any local service (database, admin UI, a local proxy), and the tool result is fed into the assistant's model context — external MCP tools are merged into the LLM tool definitions at `Server-NestJS/src/ai/tools/tool-exposure.service.ts:103-119` — so data that never left the machine can reach an external LLM provider. The blast radius is smaller than RFC1918 but not zero.

**Falsifiable acceptance criteria.**
- B1. Switch off, `http://127.0.0.1:9000/mcp` → refused. (After the error-mapping fix: HTTP 400 with a stable code, not 500.)
- B2. Switch on, same URL → registration succeeds; `discoverTools` returns at least one tool; `callExternalTool` executes against a local test server.
- B3. Switch on, `http://10.0.0.5:9000/mcp` → still refused.
- B4. Switch on, `http://169.254.169.254/latest/meta-data` → still refused.
- B5. Switch on, a hostname that resolves to both `127.0.0.1` and `10.0.0.5` → refused (the rule is "all addresses loopback", not "any address loopback").
- B6. Switch on, `http://localhost` on a machine whose `localhost` maps to `::1` only → permitted (IPv6 loopback is in the boundary).
- B7. The successful registration writes one operation-audit row naming the actor, the URL, the resolved addresses and the switch state; with the switch off there is no such row because the request was refused — and the refusal itself is audited.

#### Option C — explicit allowlist / per-registration declaration, default empty

**Boundary.** An allowlist of named private targets (env `KEELBASE_MCP_ALLOWED_PRIVATE_HOSTS=host.docker.internal,192.168.1.10`, and/or a `allowPrivate: true` plus a free-text `reason` field on the registration body), default empty. A target is permitted only when its hostname matches an entry **and** every resolved address is in `127/8`, `::1` or RFC1918. `169.254/16` and `0/8` remain a hard floor that no allowlist entry can lift. The matched entry and the resolved addresses are recorded with the registration; if the implementation can pin the resolved address at registration and connect to that address, DNS rebinding is closed as well.

**Risk.** More configuration surface than B, and the allowlist is only as good as its maintenance. `host.docker.internal` resolves to a host-gateway address that can differ per platform, so an entry that works on one machine may not on another. A broad entry (`192.168.0.0/16`) reintroduces the whole RFC1918 surface, including the cloud metadata path if link-local were ever included — hence the hard floor. It is still admin-level: it does not stop a compromised admin, only records what they did. And it still expands data egress when the model provider is external, because tool results enter the model context.

**Falsifiable acceptance criteria.**
- C1. Allowlist empty (default) → `127.0.0.1` and `10.0.0.5` are both refused.
- C2. Allowlist `127.0.0.1` → loopback registers; `10.0.0.5` still refused.
- C3. Allowlist `192.168.1.10` → that host registers; `192.168.1.11` is refused.
- C4. Allowlist `host.docker.internal` on a compose deployment → registration succeeds and a tool call reaches a host-side test server.
- C5. Allowlist containing `169.254.169.254` → still refused (hard floor). If this one ever succeeds, the option has lost its floor.
- C6. Allowlist `127.0.0.1`, register `http://othername:9000/mcp` where `othername` resolves to `127.0.0.1` → refused (matching is on the hostname as written, not on the address alone). If the intended semantics are address-based, this criterion is the one to rewrite before implementation.
- C7. Successful private registration leaves one audit row with actor, timestamp, URL, resolved addresses, matched entry and the `reason` text; a refused attempt leaves one with the refusal.
- C8. With address pinning implemented: a name allowed at registration whose DNS record is changed to an address outside the allowlist is refused at call time. Without pinning, this criterion fails and the sheet says so.

### 4. Audit and governance impact

What is traceable today, per path:

| Path | Operation audit | AI audit | Validation |
|---|---|---|---|
| `POST /admin/mcp/servers` (governed) | Yes on success: actor, method, path, body, status, IP, UA (`operation-audit.interceptor.ts:77-125`) | No event; only `tool_call` rows exist | SSRF only |
| `POST /admin/mcp/servers` refused | **No** — the interceptor logs in `tap`, which does not fire when the handler throws | No | — |
| `PUT /settings/mcp_servers` (workaround) | **No** — `@SkipAudit()` | No | String type only; content unchecked |
| Data written straight into the `settings` table | No | No | None |
| `POST /admin/mcp/call` (every call) | Yes | Yes: `tool_call` row with outcome, provider `mcp`, tool name, detail (`mcp-gateway.service.ts:250-286`, `:294-317`) | — |

Consequences for each option:

- **A** leaves "who registered this server, when, with what URL" answerable only for the governed path — that is, never for the deployments that need the workaround. A refusal leaves nothing in the audit tables at all. The honest statement becomes "MCP registration is not audited for local targets", which contradicts the governance story the product tells elsewhere.
- **B** and **C** keep registration on the governed `POST`, so the existing success row already answers actor/when/URL. What they must add is: (i) the switch/allowlist state and resolved addresses in the row, since "allowed because the flag was on" is not an answer to "who decided this"; (ii) a row for refused attempts; (iii) an audit row for `mcp_servers` written through the generic settings endpoint — or a refusal of that key there, which is cheaper and closes the bypass instead of documenting it.
- Independent of the option: the check should also run at connect time, or the resolved address should be pinned, or else "private target allowed" and "private target blocked" are both statements about registration time only.

### 5. Recommendation

**Option C.** Reasons, in order:

1. B does not remove the pressure that produced this decision. The deployment modes that actually need an in-house MCP server are Docker and LAN, and loopback-only covers neither; teams would keep using the unaudited settings key, so the governance fix would not land where it is needed.
2. C keeps the default posture the external review asked for — deny by default, metadata unreachable — while making the exception a named, reviewable, auditable fact rather than a boolean that quietly widens to a whole address class.
3. The data-egress angle is specific to MCP and argues for names over ranges: a private tool's output enters the assistant's model context, so the smaller and more explicit the target set, the better the record of what could have left the network.

B remains acceptable as a first increment **only** if the near-term goal is developer laptops and the Docker answer is accepted as "not yet". It should then be stated in the sheet and in the docs that Docker and LAN remain unsupported, so the settings-key pressure is a known, scheduled follow-up rather than a silent gap.

Regardless of the option chosen, three companion changes belong in the same decision, because without them any exception is cosmetic:

- Map the refusal to HTTP 400 with a stable error code instead of 500, and stop paging on-call for a policy refusal.
- Audit refused registrations, and audit (or refuse) `mcp_servers` writes through `PUT /settings/:key`.
- Record switch/allowlist state, matched entry and resolved addresses with the registration; re-check or pin the address at connect time.

### 6. What this sheet does not decide

- Whether private MCP servers are a supported product capability at all, or a developer-only convenience. That determines whether the work is "an exception" or "a first-class deployment mode with its own docs and acceptance tests".
- Whether MCP tool results reaching an external model provider is acceptable when the target is private. That is an AI data-egress question, not an SSRF one.
- The exact configuration surface (`KEELBASE_*` env vs. per-registration field). C benefits from the per-registration declaration because the reason belongs with the registration; B only needs the env flag.

### 7. Ruling

**Option C, decided 2026-12-15.** The decision is the mechanism, not a relaxation of the default: private targets stay refused unless a named entry in `KEELBASE_MCP_ALLOWED_PRIVATE_HOSTS` (and/or a per-registration `allowPrivate` + `reason` declaration) matches the hostname; `169.254.0.0/16` and `0.0.0.0/8` remain refused even when listed.

Implementation scope, taken from criteria C1–C8 plus the companion changes in section 5:

- allowlist/declaration parsing, default empty, with the hard floor evaluated **before** the allowlist;
- the "every resolved address is inside an allowed range" rule, not "any";
- registration records actor, timestamp, URL, resolved addresses, matched entry and `reason`; refused attempts write an audit row too;
- SSRF refusal maps to HTTP 400 with a stable error code, and no longer pages on-call;
- `mcp_servers` writes through `PUT /settings/:key` are audited or the key is refused there;
- connect-time re-check, or the registration-time resolved address is pinned.

Still open under this ruling: the three items in section 6. In particular, whether private MCP servers become a documented product capability (with acceptance tests) or stay an operator opt-in. C makes the mechanism available; it does not by itself answer that.

## 中文

### 1. 实现的实际行为

注册路径上只有一处校验：

- `Server-NestJS/src/mcp/gateway/mcp-gateway.service.ts:153-163` —— `registerServer()` 在写入前调用 `assertPublicUrl(url)`（`:155`），然后在 `:161` 追加到 `mcp_servers` 设置值。
- `Server-NestJS/src/mcp/gateway/mcp-gateway.controller.ts:51-56` —— 唯一调用方是 `POST /api/v1/admin/mcp/servers`，由 `CheckPolicies(can('manage','all'))` 把关，即仅管理员。
- `Server-NestJS/src/common/utils/ssrf.ts:41-62` —— `assertPublicUrl` 用 `dns.lookup(all:true)` 解析主机名，任一解析结果为私网即拒绝；解析失败也拒绝。拒绝文案是普通 `Error`：`目标地址为内网/回环/链接本地，已阻止（防 SSRF）`。
- `Server-NestJS/src/common/utils/ssrf.ts:10-25` —— 拦截集合为 `0/8`、`10/8`、`127/8`、`169.254/16`、`172.16-31`、`192.168/16`，以及 IPv6 的 `::`、`::1`、`fe80::/10`、`fc00::/7`。

这条防护有三个与决策相关的性质：

1. **只在注册时校验。** `_makeTransport`（`mcp-gateway.service.ts:385-390`）与 `_callRemote`（`:361-383`）不做任何地址检查。注册时解析为公网、之后解析为内网的主机名（DNS 重绑定、分离解析变更、记录被改）在之后的每次调用都会连到内网地址。这是一道注册时闸门，不是出网控制。
2. **设置键是一条无校验、无审计的旁路。** `PUT /api/v1/settings/mcp_servers` 走到 `SettingsService.set`（`Server-NestJS/src/settings/settings.service.ts:112-126`），把给什么值就字符串化写入什么值；这条路径上没有任何 URL、协议、数组形状或地址校验。该端点带 `@SkipAudit()`（`Server-NestJS/src/settings/settings.controller.ts:28-34`）。所以所谓「变通做法」是：仅管理员、未校验、不留操作审计行。`listServers()`（`mcp-gateway.service.ts:142-151`）会把那个值读回来，网关连的就是它。
3. **拒绝被报成服务端故障。** 抛出的普通 `Error` 不是 `HttpException`，`AllExceptionsFilter` 把它映射成 HTTP 500、响应体是笼统的 `服务器内部错误`，真实文本只进日志（`Server-NestJS/src/common/filters/http-exception.filter.ts:43-45, 96-99`）。任何 5xx 还会触发告警 webhook（`:106-118`）。也就是说，一次被拦下的注册看起来像崩溃，并且会叫醒值班，而不是说明「这个地址被拒」。

来历：该校验由 `b5c72068`（2026-08-28）引入，是外部安全评审核实后的 P0 加固，与 webhook 防护同批。上线核对清单仍把它列为安全门（`docs/integrator-kit/governance-deployment-guide.md:61`）。

同一代码库里有一个刻意的反例：sidecar 注册只拒**字面**私网 IP，并且**明确不解析主机名**，因为它的标准部署就用内网名，如 `http://sidecar:3200`（`Server-NestJS/src/governance/sidecar-registry.service.ts:18-36`）。也就是说「按名字访问内网目标」在产品里已经被接受过一次；MCP 网关是两个里更严的那个。

### 2. 现在受影响的场景

| 部署 / 目标 | 地址形态 | 现状 |
|---|---|---|
| 本机开发，server 与 MCP 服务都在宿主机 | `http://127.0.0.1:PORT/mcp` 或 `http://localhost:PORT/mcp` | **拒绝**（解析为 `127.0.0.1` / `::1`） |
| 单机 `docker compose`，MCP 服务在宿主机 | `http://host.docker.internal:PORT/mcp` | **拒绝**（宿主网关 / 局域网地址属 RFC1918） |
| 单机 `docker compose`，MCP 服务是同编排里的另一个服务 | `http://mcp:9000/mcp` | **拒绝**（服务名解析为 `172.x`） |
| 单容器（`Dockerfile.single` / `docker-single.sh`） | `127.0.0.1` 是容器自己的回环 | **拒绝**；且即便放行回环，也到不了宿主侧的服务 |
| 内网另一台机器上的 MCP 服务 | `10.x` / `192.168.x` / `172.16-31` | **拒绝** |
| 内网 DNS 名（分离解析） | 解析到私网地址 | **拒绝** |
| 公网 MCP 服务 | 公网 A/AAAA 记录 | **放行** |
| 同时有公网与私网记录的主机名 | 混合 | **拒绝**（任一私网地址即拒） |
| 云元数据 | `169.254.169.254` | **拒绝** |

净效果：唯一能走治理路径注册 MCP 服务的部署，是 MCP 服务在公网可达的那种。所有自建部署——也就是产品的常态——要么走无审计的设置键，要么用不了这个能力。

### 3. 选项

#### 选项 A —— 维持拒绝，把设置键的变通写进文档

**边界。** 不改代码。`registerServer` 继续拒绝所有私网目标。手册写明：本地 MCP 服务通过写 `mcp_servers` 设置值接入，并写明该路径不受 SSRF 校验保护。

**风险。** 这等于把一条**无审计**（`@SkipAudit()`）、**无校验**（任意字符串、任意协议、任意形状）、**使用时也不再校验**的路径定为官方答案。治理材料里关于「谁在什么时候注册了哪个 MCP 服务」的说法，恰好对用户最常跑的那种部署不成立。它还会教给运维「这个安全控制有官方旁路」，从而打消以后正经修掉它的动力。拒绝仍然表现为 500 加一次告警。

**可反向证伪的验收判据。**
- A1. `POST /api/v1/admin/mcp/servers`，body 为 `{"name":"x","url":"http://127.0.0.1:9000/mcp"}`，返回 HTTP 500、笼统响应体，进程日志里出现 SSRF 那句话。
- A2. `PUT /api/v1/settings/mcp_servers`，值为 `[{"name":"x","url":"http://127.0.0.1:9000/mcp"}]`，返回 200；`GET /api/v1/admin/mcp/tools` 能列出该服务的工具；`POST /api/v1/admin/mcp/call` 能执行。
- A3. `operation_audit_logs` 里有成功 `POST /admin/mcp/servers`（公网 URL）的行，而**没有**那条写入回环地址的 `PUT /settings/mcp_servers` 的行。若存在该行，说明 `@SkipAudit()` 的行为与本单所述不符。
- A4. `docs/project.spec.md` 与各手册都没有写「如何接入本地 MCP 服务」。若已经写了，则「补文档」不是新增工作量。
- A5. `PUT /api/v1/settings/mcp_servers` 写入字符串值 `not json` 返回 200 并将其存下；随后 `listServers()` 静默返回 `[]`（`mcp-gateway.service.ts:145-149`），功能无声失效、不报错。这说明旁路接受的是「写入」，不是语义；若返回 4xx，则该路径比本单所述更窄。（对象形式的 body 会被 DTO 的 `IsString` 拦下返回 400；只有字符串形式的垃圾能过，故判据针对字符串形式。）

#### 选项 B —— 显式开关，只放行回环

**边界。** 一个需显式开启的开关（env/配置，如 `KEELBASE_MCP_ALLOW_LOOPBACK=true`，默认关）。开启后，仅当**全部**解析地址都落在 `127.0.0.0/8` 或 `::1` 时才放行。`169.254/16`、`0/8`、RFC1918、IPv6 链路本地/ULA 无条件继续拦截。开关状态在注册时读取，并随注册事件记录。

**风险。** 它只修好开发者笔记本那一种情形，别的都不动。所有 Docker 形态（compose 服务名、`host.docker.internal`、局域网主机）仍然失败，因此产品主要部署形态上「走无审计设置键」的压力原样保留——例外是付出了，旁路却没消掉。它还打开了整个回环面：管理员可以把网关指向任一本地服务（数据库、管理台、本地代理），而工具结果会进入助手的模型上下文——外部 MCP 工具在 `Server-NestJS/src/ai/tools/tool-exposure.service.ts:103-119` 被并入 LLM 工具定义——于是原本没出过机器的数据可能流到外部 LLM 供应商。影响面比 RFC1918 小，但不是零。

**可反向证伪的验收判据。**
- B1. 开关关，`http://127.0.0.1:9000/mcp` → 拒绝。（错误映射修好后应为 HTTP 400 且带稳定错误码，而不是 500。）
- B2. 开关开，同一 URL → 注册成功；`discoverTools` 至少返回一个工具；`callExternalTool` 能对本地测试服务执行。
- B3. 开关开，`http://10.0.0.5:9000/mcp` → 仍拒绝。
- B4. 开关开，`http://169.254.169.254/latest/meta-data` → 仍拒绝。
- B5. 开关开，某主机名同时解析到 `127.0.0.1` 与 `10.0.0.5` → 拒绝（规则是「全部地址都是回环」，不是「任一地址是回环」）。
- B6. 开关开，机器上 `localhost` 只映射到 `::1` 时，`http://localhost` → 放行（IPv6 回环在边界内）。
- B7. 成功的注册写一条操作审计行，含操作者、URL、解析地址与开关状态；开关关闭时因请求被拒而没有这条行——且拒绝本身有审计。

#### 选项 C —— 显式白名单 / 逐次注册声明，默认为空

**边界。** 一份具名私网目标白名单（env `KEELBASE_MCP_ALLOWED_PRIVATE_HOSTS=host.docker.internal,192.168.1.10`，和/或注册 body 上的 `allowPrivate: true` 加自由文本 `reason`），默认为空。仅当主机名命中某个条目、**且**全部解析地址落在 `127/8`、`::1` 或 RFC1918 时才放行。`169.254/16` 与 `0/8` 是任何白名单条目都抬不动的硬底线。命中的条目与解析地址随注册一起记录；若实现能在注册时固定解析地址并连到该地址，DNS 重绑定也一并封死。

**风险。** 配置面比 B 大，白名单的成色取决于维护。`host.docker.internal` 解析出的宿主网关地址各平台不一，同一条目在一台机器上可用、在另一台未必。宽条目（如 `192.168.0.0/16`）会把整个 RFC1918 面放回来，一旦把链路本地也放进去就包含云元数据路径——所以需要硬底线。它仍然是管理员级别：拦不住被攻陷的管理员，只能记录他做了什么。并且当模型供应商在外部时，工具结果进入模型上下文，数据外流面仍然扩大。

**可反向证伪的验收判据。**
- C1. 白名单为空（默认）→ `127.0.0.1` 与 `10.0.0.5` 均被拒。
- C2. 白名单含 `127.0.0.1` → 回环可注册；`10.0.0.5` 仍被拒。
- C3. 白名单含 `192.168.1.10` → 该主机可注册；`192.168.1.11` 被拒。
- C4. compose 部署下白名单含 `host.docker.internal` → 注册成功，工具调用能到达宿主侧测试服务。
- C5. 白名单写入 `169.254.169.254` → 仍被拒（硬底线）。这一条一旦放行，选项就失去了底线。
- C6. 白名单含 `127.0.0.1`，注册 `http://othername:9000/mcp` 且 `othername` 解析到 `127.0.0.1` → 被拒（按书写的主机名匹配，而非只看地址）。若意图是按地址匹配，这条判据要在实现前改写。
- C7. 成功的私网注册留下一条审计行，含操作者、时间、URL、解析地址、命中条目与 `reason` 文本；被拒的尝试也留一条。
- C8. 实现地址固定后：注册时被允许的名字，其 DNS 记录被改到白名单之外的地址，调用时被拒。若不做地址固定，本条失败，本单如实写明。

### 4. 审计与治理影响

现状按路径逐条：

| 路径 | 操作审计 | AI 审计 | 校验 |
|---|---|---|---|
| `POST /admin/mcp/servers`（治理路径） | 成功时有：操作者、方法、路径、body、状态码、IP、UA（`operation-audit.interceptor.ts:77-125`） | 无事件；只有 `tool_call` 行 | 仅 SSRF |
| `POST /admin/mcp/servers` 被拒 | **无** —— 拦截器在 `tap` 里写，handler 抛错时 `tap` 不触发 | 无 | — |
| `PUT /settings/mcp_servers`（变通做法） | **无** —— `@SkipAudit()` | 无 | 仅限字符串类型；内容不校验 |
| 直接写 `settings` 表 | 无 | 无 | 无 |
| `POST /admin/mcp/call`（每次调用） | 有 | 有：`tool_call` 行，含 outcome、provider `mcp`、工具名、detail（`mcp-gateway.service.ts:250-286`、`:294-317`） | — |

对各选项的后果：

- **A** 让「谁注册了这个服务、何时、用什么 URL」只在治理路径上可答——也就是在最需要它的部署上永远答不出来。被拒的尝试在审计表里什么都不留。于是诚实的说法会变成「本地目标的 MCP 注册没有审计」，这与产品在别处讲的治理故事相冲突。
- **B** 与 **C** 把注册留在治理路径 `POST` 上，现有的成功行已经能回答操作者/时间/URL。需要补的是：① 行里记录开关/白名单状态与解析地址——「因为开关开着所以放行」回答不了「谁决定的」；② 被拒尝试也落一行；③ 为经通用设置端点写入 `mcp_servers` 落审计——或者直接拒绝该键，这更省事，是消掉旁路而不是记录旁路。
- 与选项无关的一条：校验还应发生在连接时，或者把解析地址固定下来；否则「允许私网目标」与「禁止私网目标」都只是关于注册时刻的陈述。

### 5. 结论

**选选项 C。** 理由按重要性排列：

1. B 没有消掉产生这份决定单的压力。真正需要自建 MCP 服务的部署形态是 Docker 与局域网，只放行回环两者都不覆盖；团队仍会用无审计的设置键，治理修复落不到需要它的地方。
2. C 保住了外部评审要求的默认姿态——默认拒绝、元数据不可达——同时把例外变成一条具名、可复核、可审计的事实，而不是一个会悄悄放大到一整类地址的布尔开关。
3. 数据外流这一点是 MCP 特有的，且支持「名字优先于网段」：私网工具的输出会进入助手的模型上下文，目标集合越小、越具名，能出网的东西就记录得越清楚。

只有当近期目标就是开发者笔记本、并且明确接受「Docker 暂不支持」时，B 才可以作为第一步增量。那样的话，本单和文档都要写清 Docker 与局域网仍不支持，让设置键的压力成为一项已知的、排期中的后续，而不是一个无声的缺口。

无论选哪个，以下三项伴随改动应放进同一个决定，否则任何例外都只是表面功夫：

- 把拒绝映射为 HTTP 400 加稳定错误码，而不是 500，并停止因策略拒绝给值班告警。
- 审计被拒的注册；并为经 `PUT /settings/:key` 写入 `mcp_servers` 落审计（或直接拒绝该键）。
- 注册时记录开关/白名单状态、命中条目与解析地址；连接时复核或固定地址。

### 6. 本单不决定的事

- 私网 MCP 服务到底是不是产品能力，还是仅限开发者便利。这决定了工作性质是「开一个例外」还是「一种带文档与验收测试的一等部署形态」。
- 当目标是私网时，MCP 工具结果进入外部模型供应商是否可以接受。这是 AI 数据出网问题，不是 SSRF 问题。
- 配置面具体长什么样（`KEELBASE_*` env 对逐次注册字段）。C 更适合逐次声明，因为理由应当与注册放在一起；B 只需要 env 开关。

### 7. 裁定

**选选项 C，2026-12-15 定。** 裁定的是机制，不是把默认姿态放松：私网目标默认仍拒，只有当主机名命中 `KEELBASE_MCP_ALLOWED_PRIVATE_HOSTS` 的具名条目（和/或注册 body 上的 `allowPrivate` + `reason` 声明）时才放行；`169.254.0.0/16` 与 `0.0.0.0/8` 即使写进白名单也继续拒绝。

实施范围取自判据 C1–C8 与本单第 5 节的三项伴随改动：

- 白名单/声明的解析，默认空；硬底线在查白名单**之前**判定；
- 「全部解析地址都落在允许范围内」的规则，而不是「任一」；
- 注册记录操作者、时间、URL、解析地址、命中条目与 `reason`；被拒尝试同样落一行；
- SSRF 拒绝映射为 HTTP 400 加稳定错误码，不再给值班告警；
- 经 `PUT /settings/:key` 写 `mcp_servers` 要落审计，或直接在该端点拒绝这个键；
- 连接时复核，或在注册时固定解析地址。

本裁定之下仍未决的：第 6 节三项。尤其是私网 MCP 服务是否成为有文档、有验收测试的产品能力，还是仅作为运维可选开关。C 提供的是机制，本身不回答这个问题。
