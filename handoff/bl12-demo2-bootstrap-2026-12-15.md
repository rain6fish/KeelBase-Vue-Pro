# BL-12 — demo2 fresh bootstrap and the old-contract (v1.24) call / demo2 全新基座首装与旧契约（v1.24）调用

2026-12-14/15 · host `122.51.114.205` (`VM-0-4-opencloudos`, `demo2.keelbase.com.cn`) · reading window 23:36–23:50 UTC (2026-12-15 07:36–07:50 +08) · production data untouched; no production restart, no repository change, no commit, no push.

---

## English

### 1. Result

BL-12 is **executed, in isolation**, and all three readings landed: health **200**, login **200**, and the old contract v1.24 client call **200**. The stop conditions (unreachable environment, no isolated environment) were not reached.

| Reading | Value | Timestamp (UTC) |
|---|---|---|
| Bootstrap: independent database created and platform schema loaded | database `bl12_bootstrap`; 174 tables after the seed load; tenant 1 `KeelBase`; `admin` (nickname 周敏) and `alex` present; 2217 menu rows; 21 MB | corrected run finished before 2026-12-14T23:37:35Z |
| Server Flyway on the virgin database | 19 history rows (baseline row + runtime V1–V18); 235 tables, the same count as the live database | during startup, 23:37:51–23:48:14Z |
| **health 200** | `GET /actuator/health` → HTTP **200**, body `{"code":200,"message":"操作成功","data":{"groups":["liveness","readiness"],"status":"UP"}}` | **2026-12-14T23:48:17Z** |
| **login 200** | `POST /admin-api/system/auth/login` (`tenant-id: 1`, `admin` / `Admin@2026$KeelBase`) → HTTP **200**, body `code=0`, `userId=1`, 32-character access token (redacted) | **2026-12-14T23:48:23Z** |
| **old contract v1.24 client → 200** | contract repository at tag `v1.24.0`, full-profile runner: `GET /app/capabilities` → HTTP **200** (envelope valid), `GET /app/provenance` → HTTP **200** (and valid against the v1.24 schema) | **2026-12-14T23:48:42Z** |
| Cleanup | isolated container removed, database dropped, temp files removed, forwarding stopped; port 48081 free; public site 200 | 2026-12-14T23:49:26Z |

Startup took **251.189 s** (`Started YudaoServerApplication in 251.189 seconds`), slower than the production start (58 s on 2026-12-04) because the host was under memory pressure: `MemAvailable` fell from 1018 MB before the attempt to 137 MB while the second instance ran.

### 2. Isolation premise

The first-install reading was taken on a **new, separate instance built on the same host**, never on the live deployment:

- **Database** — a new database `bl12_bootstrap` on the host's existing PostgreSQL 17.11 container (`keelbase-postgres-1`), owned by `front_app`, created from zero with the current repository's `deploy/demo-ecs/bootstrap-db.sh` (`PG_DB=bl12_bootstrap`, `PUBLIC_ORIGIN=https://demo2.keelbase.com.cn`) and the 25 `load` seeds plus the two `separate` steps named by `seed-manifest.txt`. The live database `ruoyi-vue-pro` was never opened for writes and its table count is unchanged (235 before and after).
- **Server** — a separate container `bl12-bootstrap-server` from the same pinned Temurin digest the production container uses, with `--server.port=48081` and the port published only on `127.0.0.1` (no public exposure). No `docker compose` command was issued against the production project; the live `yudao-server` was not restarted and shows `Up 2 days` before and after.
- **Cache** — the same Redis container, but **database index 5** (production uses index 1); token and cache keys therefore do not collide, though the Redis process is shared.
- **Settings** — `local,keelbase` profiles, Flyway `baseline-on-migrate=true` / `baseline-version=0`, Hikari master/slave on the fresh database, a freshly generated audit HMAC key, `--keelbase.ai.enabled=false`, `-Xms128m -Xmx384m -XX:MaxMetaspaceSize=256m`, and a hard container memory cap of **1 GiB** so that any memory squeeze would kill only the isolated container, not production.
- **Artifact** — the jar the production deployment already runs: `/opt/keelbase-yudao/yudao-server.jar`, 548,940,115 bytes, sha256 `95485ac1…08961`, embedding `keelbase4j-core-0.1.22` (the release that declares contract `v1.24.0`).

The SQL bundle used for the load was built from the current checkout (`main` `83534abd76`); its sha256 is `ca8335af…99f9`. Its `seed-manifest.txt` `load`/`separate` list is identical to the host checkout's; several seed file contents differ from the host's 2026-11-20 clone and the current repository's versions were used.

### 3. The old-contract client and what it measured

"Old contract v1.24 client" was taken literally as the contract repository's own consumer: `keelbase-contract` checked out at tag **`v1.24.0`** (`0d45fa1`), running `runner/verify-full-profile.mjs` against the isolated instance with `--prefix ""` (the host answers at the server root, not under `/api/v1`). It is language-neutral and imports no implementation code.

Result **6/8**. The two gaps are shape/status-policy gaps, not transport failures:

| Probe | HTTP | Verdict |
|---|---|---|
| `GET /app/capabilities` | **200** | envelope valid; F5 payload rejected — the v1.24 `capabilities` schema requires `display`, the response does not carry it |
| `GET /app/provenance` | **200** | envelope and v1.24 payload valid |
| unknown path (`/__full-profile-probe-not-found__`) | **200** | not 4xx — the host returns HTTP 200 with `{"code":401,…}` in the body |

Both endpoints the client actually calls answer **200**. The two gaps are recorded, not diagnosed: (a) the host's `capabilities` projection omits the `display` object that schema v2 (named by the v1.24 registry) requires; (b) authentication refusals are carried in the body's `code`, not in the HTTP status, which the runner's error-shape probe reads as a non-4xx.

Note that the **live** deployment answers the same two endpoints with the same shapes (read at 23:36:18Z), so the gaps are properties of the host projection, not of the isolated build. The isolated instance also reported `ai.enabled=true` with `providerConfigured=false` although the JVM was started with `--keelbase.ai.enabled=false`; this mirrors the discrepancy already recorded for BL-11 and is likewise recorded, not explained.

### 4. Failure log (kept, because it bounds the isolation)

- The very first invocation of `bootstrap-db.sh` on the host aborted immediately because the Windows checkout's CRLF line endings survived into the tar; the script and manifest were converted to LF (`sed -i 's/\r$//'`) and re-run. The timestamped `START 23:37:14Z` belongs to that aborted invocation.
- First server attempt used `-XX:MaxMetaspaceSize=192m`. The JVM died with `java.lang.OutOfMemoryError: Metaspace` at **2026-12-14T23:38:50Z**, after Flyway had already baselined and applied the runtime migrations. The container was removed at 23:43:56Z; production was not affected.
- Retry with `MaxMetaspaceSize=256m` (the production value) and a 1 GiB cap started successfully at 23:44:01Z and answered health at 23:48:17Z.
- The host has **3.6 GiB** of usable RAM (MemTotal 3,742,712 kB, no swap) and production alone holds ~1.38 GiB RAM. A second server instance is feasible only with a hard cgroup limit; without one, the kernel's choice of victim could have been the production JVM. This is recorded as a constraint on repeating the test, not as a defect.

### 5. Untouched proof and cleanup

- Production container `yudao-server`: `Up 2 days` before and after; public `https://demo2.keelbase.com.cn/` → 200 after cleanup.
- Production database `ruoyi-vue-pro`: 235 tables before and after; no write was issued to it.
- Isolated database `bl12_bootstrap` dropped; container `bl12-bootstrap-server` removed; `/tmp/bl12-*` removed; SSH forwarding stopped; local contract worktree removed; port 48081 free again.

### 6. Boundaries — what this does not claim

1. **The artifact is the deployed jar**, built on 2026-12-12 (sha256 `95485ac1…`), not a build of the current tip. This run proves a from-zero install of the shipped artifact, not build reproducibility.
2. **Not a new-host install.** The instance reused the host's PostgreSQL, Redis process and network. A true new-machine install (own datastore, own Redis, public TLS) was not performed and is not claimed.
3. **No browser/UI reading**, no governed write path, no AI model call; `AI_ENABLED` was off on the isolated instance.
4. **The v1.24 "client" is the contract's conformance runner**, not a customer implementation. The HTTP-200 criterion is met for the two endpoints it calls; the two shape gaps are recorded above.
5. **The first attempt's Metaspace failure** means the exact minimal memory envelope was not explored further; only one successful configuration is reported.
6. The public `/actuator/health` through the admin nginx is not a health signal — it returns the SPA page with HTTP 200. The 200 above is from the isolated server's own port.

### 7. Evidence

`D:/Rain6fish/handoff/bl12-evidence-2026-12-15/`

- `host-evidence.txt` — container config (image digest, 1 GiB cap, 127.0.0.1 binding), jar hash and embedded runtime, table counts, Flyway rows, seed readings, production uptime, memory
- `health.json`, `login.json` (tokens redacted), `capabilities-isolated.json`, `provenance-isolated.json`
- `full-profile-demo2-bl12-isolated-2026-12-14T23-48-42-083Z.md|json` — the v1.24.0 runner's report (6/8)

---

## 中文

### 1. 结论

BL-12 **已在隔离条件下执行**，三项读数齐：health **200**、登录 **200**、旧契约 v1.24 客户端调用 **200**。停止条件（环境不可达、无法隔离）均未触发。

| 读数 | 值 | 时刻（UTC） |
|---|---|---|
| 首装：建独立库并灌平台 schema | 库 `bl12_bootstrap`；种子灌完 174 张表；租户 1 `KeelBase`；`admin`（昵称周敏）与 `alex` 在；菜单 2217 行；21 MB | 修正后的那轮在 2026-12-14T23:37:35Z 前完成 |
| 服务端在新库上跑 Flyway | 记账 19 行（基线行 + 运行时 V1–V18）；235 张表，与现网库同数 | 启动过程中，23:37:51–23:48:14Z |
| **health 200** | `GET /actuator/health` → HTTP **200**，响应体 `{"code":200,"message":"操作成功","data":{"groups":["liveness","readiness"],"status":"UP"}}` | **2026-12-14T23:48:17Z** |
| **登录 200** | `POST /admin-api/system/auth/login`（`tenant-id: 1`，`admin` / `Admin@2026$KeelBase`）→ HTTP **200**，体 `code=0`、`userId=1`、32 位 access token（已脱敏） | **2026-12-14T23:48:23Z** |
| **旧契约 v1.24 客户端 → 200** | 契约仓 `v1.24.0` 标签的 full-profile runner：`GET /app/capabilities` → HTTP **200**（信封合法），`GET /app/provenance` → HTTP **200**（且合 v1.24 schema） | **2026-12-14T23:48:42Z** |
| 清理 | 隔离容器删除、库删除、临时文件清除、转发停止；48081 已空闲；公网站点 200 | 2026-12-14T23:49:26Z |

启动耗时 **251.189 秒**（`Started YudaoServerApplication in 251.189 seconds`），比现网 2026-12-04 那次（58 秒）慢，原因是宿主内存吃紧：第二实例运行期间 `MemAvailable` 从动手前的 1018 MB 降到 137 MB。

### 2. 隔离前提

首装读数取自**同一台主机上另建的一套独立实例**，从不落在运行中的部署上：

- **库** —— 在宿主既有的 PostgreSQL 17.11 容器（`keelbase-postgres-1`）里新建库 `bl12_bootstrap`，属主 `front_app`；用**当前仓**的 `deploy/demo-ecs/bootstrap-db.sh` 从零灌入（`PG_DB=bl12_bootstrap`、`PUBLIC_ORIGIN=https://demo2.keelbase.com.cn`），即 `seed-manifest.txt` 里的 25 份 `load` 加两步 `separate`。现网库 `ruoyi-vue-pro` 未开写，前后表数不变（235）。
- **服务** —— 另起容器 `bl12-bootstrap-server`，镜像用生产同一个钉死摘要的 Temurin，`--server.port=48081`，端口只发布在 `127.0.0.1`，不对外。没有对生产 compose 项目执行任何命令；现网 `yudao-server` 未重启，前后都是 `Up 2 days`。
- **缓存** —— 同一个 Redis 容器，但用 **5 号库**（生产用 1 号）；令牌与缓存键因此不冲突，不过 Redis 进程是共用的。
- **参数** —— `local,keelbase` profile、Flyway `baseline-on-migrate=true` / `baseline-version=0`、Hikari 主从指向新库、新生成的审计 HMAC 键、`--keelbase.ai.enabled=false`、`-Xms128m -Xmx384m -XX:MaxMetaspaceSize=256m`，并给容器加 **1 GiB 硬上限**：真出现内存挤压，只会杀这个隔离容器，不会波及生产。
- **产物** —— 用的就是生产在跑的那份 jar：`/opt/keelbase-yudao/yudao-server.jar`，548,940,115 字节，sha256 `95485ac1…08961`，内嵌 `keelbase4j-core-0.1.22`（声明契约 `v1.24.0` 的那个发布）。

灌库用的 SQL 包取自当前检出（`main` `83534abd76`），sha256 `ca8335af…99f9`。它 `seed-manifest.txt` 的 `load`/`separate` 清单与主机检出完全一致；若干种子文件的内容与主机 2026-11-20 的克隆不同，本次用的是当前仓的版本。

### 3. 旧契约客户端与它量了什么

「旧契约 v1.24 客户端」按字面取为契约仓自己的消费方：`keelbase-contract` 检出到标签 **`v1.24.0`**（`0d45fa1`），跑 `runner/verify-full-profile.mjs` 打隔离实例，`--prefix ""`（本宿主的契约面在服务根，不在 `/api/v1` 下）。它是语言中性的，不 import 任何实现源码。

结果 **6/8**。两处缺口属于形状/状态码口径，不是传输失败：

| 探针 | HTTP | 判定 |
|---|---|---|
| `GET /app/capabilities` | **200** | 信封合法；F5 载荷被拒 —— v1.24 的 `capabilities` schema 要求 `display`，响应里没有 |
| `GET /app/provenance` | **200** | 信封与 v1.24 载荷均合法 |
| 未知路径（`/__full-profile-probe-not-found__`） | **200** | 不是 4xx —— 宿主以 HTTP 200 返回体内 `{"code":401,…}` |

客户端真正调用的两个端点都答 **200**。两处缺口只记录、不下诊断：(a) 宿主的 `capabilities` 投影没有带 v1.24 registry 所指 schema v2 要求的 `display`；(b) 鉴权拒绝写在体内 `code`，不写在 HTTP 状态，故 runner 的错误形状探针读到非 4xx。

注意：**现网**部署对同样两个端点给出同样形状（23:36:18Z 读取），因此缺口属于宿主投影本身，不是隔离构建引入的。隔离实例在 JVM 已带 `--keelbase.ai.enabled=false` 的情况下仍报 `ai.enabled=true`、`providerConfigured=false`；这与 BL-11 已记录的那处不一致同形，同样只记录、不解释。

### 4. 失败记录（保留，因为它界定了隔离的边界）

- `bootstrap-db.sh` 在主机上的第一次调用立即中止：Windows 检出的 CRLF 行尾被打进了 tar。把脚本与清单转成 LF（`sed -i 's/\r$//'`）后重跑；带时间戳的 `START 23:37:14Z` 属于那次中止的调用。
- 服务首次尝试用 `-XX:MaxMetaspaceSize=192m`，JVM 在 **2026-12-14T23:38:50Z** 因 `java.lang.OutOfMemoryError: Metaspace` 死亡；此前 Flyway 已完成基线并应用了运行时迁移。容器于 23:43:56Z 删除，生产未受影响。
- 改用 `MaxMetaspaceSize=256m`（生产同值）与 1 GiB 上限重试，23:44:01Z 启动成功，23:48:17Z 答 health。
- 宿主可用内存 **3.6 GiB**（MemTotal 3,742,712 kB，无 swap），仅生产就占约 1.38 GiB。第二套服务实例只有在 cgroup 硬上限下才可行；否则内核挑中的牺牲者可能是生产 JVM。这一条记为「复跑该测试的约束」，不是缺陷。

### 5. 未触碰证明与清理

- 生产容器 `yudao-server`：前后均为 `Up 2 days`；清理后公网 `https://demo2.keelbase.com.cn/` → 200。
- 生产库 `ruoyi-vue-pro`：前后均 235 张表；对它未发任何写。
- 隔离库 `bl12_bootstrap` 已删；容器 `bl12-bootstrap-server` 已删；`/tmp/bl12-*` 已清；SSH 转发已停；本地契约工作树已移除；48081 端口已空闲。

### 6. 边界 —— 本次不主张什么

1. **产物是部署中的那份 jar**（2026-12-12 构建，sha256 `95485ac1…`），不是当前尖端的构建。本次证明的是「出厂产物能从零装上」，不是构建可复现。
2. **不是新机首装**：复用了宿主的 PostgreSQL、Redis 进程与网络。真正的新机安装（自带数据存储、自带 Redis、公网 TLS）没有做，也不主张。
3. **没有浏览器/界面读数**，没有受治理写路径，没有 AI 模型调用；隔离实例的 `AI_ENABLED` 是关的。
4. **v1.24「客户端」是契约仓的合规 runner**，不是客户实现。它调用的两个端点满足 HTTP 200 判据；两处形状缺口如上记录。
5. **首次尝试的 Metaspace 失败**意味着最小内存包络没有再往下探；只报一套成功的配置。
6. 经管理端 nginx 访问公网 `/actuator/health` 不是健康信号 —— 它返回 SPA 页而 HTTP 200。上文那个 200 来自隔离服务器自己的端口。

### 7. 证据

`D:/Rain6fish/handoff/bl12-evidence-2026-12-15/`

- `host-evidence.txt` —— 容器配置（镜像摘要、1 GiB 上限、127.0.0.1 绑定）、jar 哈希与内嵌运行时、表数、Flyway 行数、种子读数、生产运行时长、内存
- `health.json`、`login.json`（令牌已脱敏）、`capabilities-isolated.json`、`provenance-isolated.json`
- `full-profile-demo2-bl12-isolated-2026-12-14T23-48-42-083Z.md|json` —— v1.24.0 runner 的报告（6/8）
