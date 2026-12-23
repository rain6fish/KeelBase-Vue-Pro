# Customer environment — self-contained compose

> **Status: draft v0, not yet started.** As of 2026-12-04 12:10 +08 this stack has only passed
> `docker compose config` and file/port/variable checks. It has not been brought up, so nothing below
> is a claim that it works. The first bring-up runbook is `handoff/s4-compose-1204.md` in the
> workspace. E3, no E4; no customer and no acceptance.
>
> **状态：v0 草案，尚未起栈。** 截至 2026-12-04 12:10 +08，这套栈只通过了 `docker compose config`
> 与文件/端口/变量自查，没有真正起来过，故下面任何内容都不构成「它能用」的主张。首次起栈的 runbook 在
> 工作区的 `handoff/s4-compose-1204.md`。证据上限 E3、无 E4；没有客户、没有验收。

This directory is a stack that creates **everything it needs**: PostgreSQL with pgvector, Redis, the
Spring Boot host, and one nginx. It joins no outside network and uses no outside datastore, so it can
run on a machine that has no KeelBase stack. It is derived from `deploy/demo-ecs/`, which does the
opposite — it joins the existing `keelbase_default` network and uses that host's PostgreSQL and
Redis.

本目录是一套**自带一切**的栈：PostgreSQL（含 pgvector）、Redis、Spring Boot 宿主、一个 nginx。
它不加入任何外部网络、不使用任何外部数据存储，因此能在完全没有 KeelBase 栈的机器上跑。它由
`deploy/demo-ecs/` 派生，而那份做的是相反的事——接入既有的 `keelbase_default` 网络、用宿主的
PostgreSQL 与 Redis。

## Files

| File | Tracked | What it is |
|---|---|---|
| `docker-compose.yml` | yes | Four services: `db`, `redis`, `server`, `admin`; networks `edge` and `internal`; volumes `pgdata`, `redisdata`. |
| `.env.example` | yes | Every value the stack needs; copy to `.env` and fill. |
| `nginx.conf` | yes | The console's static files at `/`, the API and runtime surface proxied to `server`. |
| `bootstrap-db.sh` | yes | Creates the database in `db` and loads schema + seed from the repository's `sql/`. |
| `.env` | **no** | Secrets; git-ignored. |
| `yudao-server.jar` | **no** | Built from this repository; copied in. |
| `ui/` | **no** | `target/yudao-ui-admin-vue3/dist-prod/`; copied in. |

## What you need first

- Docker Engine/Desktop with Compose v2.
- The host **jar**: `bash scripts/jdk25.sh mvn -q -DskipTests package -pl yudao-server -am`
  ⇒ `yudao-server/target/yudao-server.jar`. **Which modules the jar carries is a deployment
  decision** — read `deploy/demo-ecs/README.md` §"Artifacts to produce" before choosing the set.
- The admin **UI**: `bash scripts/build-host-ui.sh` ⇒ `target/yudao-ui-admin-vue3/dist-prod/`.
- A checkout with `sql/` for `bootstrap-db.sh`, or point `SQL_ROOT` at one.
- Images: `pgvector/pgvector:pg17`, `redis:7-alpine`, `nginx:alpine` and the pinned
  `eclipse-temurin:25-jre@sha256:ecdc0ad…` must be pullable. A missing image is pulled on `up`.

## Deploy

```bash
# 1) copy the two artifacts next to the compose file
cp yudao-server.jar deploy/customer-env/
rm -rf deploy/customer-env/ui && cp -r target/yudao-ui-admin-vue3/dist-prod deploy/customer-env/ui

# 2) create the secrets file and fill every replace-me
cp deploy/customer-env/.env.example deploy/customer-env/.env

# 3) datastore first, then schema + seed, then the rest
docker compose -f deploy/customer-env/docker-compose.yml up -d db
bash deploy/customer-env/bootstrap-db.sh
docker compose -f deploy/customer-env/docker-compose.yml up -d

# 4) wait for the end-to-end health probe (nginx → server /app/capabilities)
docker compose -f deploy/customer-env/docker-compose.yml ps
curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:18080/app/capabilities   # ⇒ 200
curl -s http://127.0.0.1:18080/ | grep -o '<title>[^<]*</title>'                   # ⇒ <title>KeelBase</title>

# 5) the deployment must describe itself, not fall back to the CRM-only demo
curl -s http://127.0.0.1:18080/app/capabilities | python -c "import json,sys; d=json.load(sys.stdin); ids={m['id'] for m in d.get('businessModules', [])}; assert {'crm','products','oa'} <= ids, ids; print('businessModules:', sorted(ids))"
```

`admin` is healthy only when nginx can proxy `/app/capabilities` to the server, so "admin healthy"
is the same signal as "the server is answering". The server takes one to a few minutes; its log ends
with `项目启动成功！` (`docker compose logs -f server`).

## Upgrading the jar

Replacing `yudao-server.jar` is `docker compose … up -d --force-recreate server`; a plain `up` keeps
the running container, and with it the old build.

**One upgrade needs a one-time repair.** The runtime ships its schema as Flyway migrations, and
`V14__execution_link.sql` changed by one space in a comment after 0.1.24. Flyway checksums the file's
content, so a database that recorded V14 under 0.1.24 refuses to start under a later jar with
`Migration checksum mismatch for migration version 14`.

Repair the recorded checksum once, before starting the new jar. Use your `PG_USER` / `PG_DB` from
`.env` (the defaults are shown):

```bash
docker compose -f deploy/customer-env/docker-compose.yml exec -T db \
  psql -U root -d ruoyi-vue-pro -c \
  "UPDATE flyway_schema_history SET checksum = 1149739674 WHERE version = '14' AND checksum = -819984567;"

# read it back — expect one row reading 1149739674
docker compose -f deploy/customer-env/docker-compose.yml exec -T db \
  psql -U root -d ruoyi-vue-pro -c \
  "SELECT version, checksum FROM flyway_schema_history WHERE version = '14';"
```

The `WHERE` clause makes the statement a no-op on a database that already recorded V14 from a later
build, so the same command is safe on every database. `1149739674` is the checksum Flyway 12.4.0
computes for the new file (the version this host resolves); Flyway 9.22.3 returns the same number.

Do not answer this with `--spring.flyway.validate-on-migrate=false`: that hides the next real drift
as well, not just this comment.

## Ports

Only `HOST_HTTP_PORT` (default `18080`) is published. `db` and `redis` publish **no** host ports and
sit on the `internal` network, which has no route out; only `server` and `admin` can reach them. Pick
another `HOST_HTTP_PORT` in `.env` if it is taken — nothing else in the stack assumes a port.

## Secrets

`docker-compose.yml` reads every secret from the sibling `.env`; `.env` is git-ignored.

| Variable | Generate / source | Notes |
|---|---|---|
| `PG_PASSWORD` | `openssl rand -hex 24` | Created with the `db` volume; changing it later needs an `ALTER ROLE`. |
| `REDIS_PASSWORD` | `openssl rand -hex 24` | Passed to `redis-server --requirepass` and to the server. |
| `AUDIT_KEY` | `openssl rand -hex 32` | **Generate once and never change it**: the audit chain is verified by recomputing hashes, so a new key makes every earlier audit row fail verification. |
| `AI_ENABLED` | `true` / `false` | Switches the host's model loop. It does not change `/app/capabilities.ai.enabled`; that declaration follows `keelbase.app.ai.enabled` (default true), while `providerConfigured` follows this switch. |
| `MODEL_API_KEY` | provider | Only used when `AI_ENABLED=true`. |

Keep values free of spaces and shell metacharacters: `bootstrap-db.sh` sources `.env`.

## Data

- `pgdata` holds the database (`/var/lib/postgresql/data` in `db`).
- `redisdata` holds Redis AOF (`/data` in `redis`).
- `docker compose down` removes containers and networks but **keeps** both volumes.
- `docker compose down -v` removes the volumes too — **all data is lost**.
- Backup: `docker compose exec -T db pg_dump -U "$PG_USER" "$PG_DB" > backup.sql`.
- The compose project is named `keelbase-customer`, so the volumes are `keelbase-customer_pgdata`
  and `keelbase-customer_redisdata` unless the project name is overridden.

## Things worth knowing

- **The jar must exist before `up`.** A missing `yudao-server.jar` makes Docker create a *directory*
  at that path and the server then fails. Copy both artifacts first; `.gitignore` keeps them out of
  the index.
- **Module set and menus.** `bootstrap-db.sh` reads its load order from
  `deploy/demo-ecs/seed-manifest.txt` and its menu scope from `deploy/demo-ecs/module-scope.sql` —
  those two files are the single source today. If the customer set differs, point `SEED_MANIFEST`
  and `SCOPE` at the customer's copies rather than editing them in place.
- **The `keelbase` profile is what makes this deployment describe itself.** The server command
  passes `--spring.profiles.active=local,keelbase`, the same pair `scripts/run-server.sh` passes.
  Drop it and `application-keelbase.yaml` never loads: `/app/capabilities` reports the repository's
  CRM-only demo instead of crm/products/oa, `coverage.host` falls back to `none`, and the console
  assistant's standing agent (id 9001) comes back unset.
- **No TLS here.** This nginx answers plain HTTP. A customer-facing deployment puts a TLS terminator
  in front of `HOST_HTTP_PORT`; that is out of scope for v0.
- **The `internal` network** means the datastore can never be reached from another machine, even if
  the host firewall is misconfigured.
- **Memory.** The server runs with `-Xmx384m` (the demo host's proven setting) and takes roughly
  600 MB resident. Size the customer host accordingly.

---

## 中文

> **状态：v0 草案，尚未起栈。** 截至 2026-12-04 12:10 +08，这套栈只通过了 `docker compose config`
> 与文件/端口/变量自查，没有真正起来过，故下面任何内容都不构成「它能用」的主张。首次起栈的 runbook 在
> 工作区的 `handoff/s4-compose-1204.md`。证据上限 E3、无 E4；没有客户、没有验收。

本目录是一套**自带一切**的栈：PostgreSQL（含 pgvector）、Redis、Spring Boot 宿主、一个 nginx。
它不加入任何外部网络、不使用任何外部数据存储，因此能在完全没有 KeelBase 栈的机器上跑。它由
`deploy/demo-ecs/` 派生，而那份做的是相反的事——接入既有的 `keelbase_default` 网络、用宿主的
PostgreSQL 与 Redis。

### 文件

| 文件 | 是否受跟踪 | 是什么 |
|---|---|---|
| `docker-compose.yml` | 是 | 四个服务：`db`、`redis`、`server`、`admin`；网络 `edge` 与 `internal`；卷 `pgdata`、`redisdata`。 |
| `.env.example` | 是 | 本栈需要的全部值；复制成 `.env` 再填。 |
| `nginx.conf` | 是 | 根路径是控制台静态文件，接口与运行时面转给 `server`。 |
| `bootstrap-db.sh` | 是 | 在 `db` 里建库，并从仓库 `sql/` 灌 schema 与种子。 |
| `.env` | **否** | 密钥；已被 git 忽略。 |
| `yudao-server.jar` | **否** | 由本仓构建后拷入。 |
| `ui/` | **否** | `target/yudao-ui-admin-vue3/dist-prod/`，拷入。 |

### 先要有什么

- Docker Engine/Desktop 与 Compose v2。
- 宿主 **jar**：`bash scripts/jdk25.sh mvn -q -DskipTests package -pl yudao-server -am`
  ⇒ `yudao-server/target/yudao-server.jar`。**jar 带哪些模块是部署决定**——选集合前先读
  `deploy/demo-ecs/README.md` 的 "Artifacts to produce" 一节。
- 管理 **界面**：`bash scripts/build-host-ui.sh` ⇒ `target/yudao-ui-admin-vue3/dist-prod/`。
- 一份带 `sql/` 的检出供 `bootstrap-db.sh` 用，或用 `SQL_ROOT` 指向一份。
- 镜像：`pgvector/pgvector:pg17`、`redis:7-alpine`、`nginx:alpine` 与钉住的
  `eclipse-temurin:25-jre@sha256:ecdc0ad…` 必须可拉取；缺的镜像会在 `up` 时拉。

### 部署

```bash
# 1) 把两份产物拷到 compose 文件旁边
cp yudao-server.jar deploy/customer-env/
rm -rf deploy/customer-env/ui && cp -r target/yudao-ui-admin-vue3/dist-prod deploy/customer-env/ui

# 2) 建密钥文件，把每个 replace-me 填掉
cp deploy/customer-env/.env.example deploy/customer-env/.env

# 3) 先数据存储，再 schema + 种子，最后起其余
docker compose -f deploy/customer-env/docker-compose.yml up -d db
bash deploy/customer-env/bootstrap-db.sh
docker compose -f deploy/customer-env/docker-compose.yml up -d

# 4) 等端到端健康探针（nginx → 宿主 /app/capabilities）
docker compose -f deploy/customer-env/docker-compose.yml ps
curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:18080/app/capabilities   # ⇒ 200
curl -s http://127.0.0.1:18080/ | grep -o '<title>[^<]*</title>'                   # ⇒ <title>KeelBase</title>

# 5) 部署必须如实自述，不能退回「只有 CRM 的演示」
curl -s http://127.0.0.1:18080/app/capabilities | python -c "import json,sys; d=json.load(sys.stdin); ids={m['id'] for m in d.get('businessModules', [])}; assert {'crm','products','oa'} <= ids, ids; print('businessModules:', sorted(ids))"
```

`admin` 只有在 nginx 能把 `/app/capabilities` 转给宿主时才健康，故「admin healthy」与「宿主在应答」
是同一个信号。宿主起来要一到几分钟，日志以 `项目启动成功！` 结束（`docker compose logs -f server`）。

### 升级 jar

换 `yudao-server.jar` 是 `docker compose … up -d --force-recreate server`；普通的 `up` 会沿用正在跑的
容器，连同它的旧构建。

**有一次升级需要一次性 repair。** 运行时的 schema 以 Flyway 迁移随 jar 走，而 `V14__execution_link.sql`
在 0.1.24 之后改了一个注释里的空格。Flyway 按文件内容算校验和，故在 0.1.24 下记录过 V14 的库，换更新的
jar 后会起不来，报 `Migration checksum mismatch for migration version 14`。

在新 jar 启动**之前**把记录里的校验和改一次。用户名 / 库名取 `.env` 里的 `PG_USER` / `PG_DB`（下面是默认值）：

```bash
docker compose -f deploy/customer-env/docker-compose.yml exec -T db \
  psql -U root -d ruoyi-vue-pro -c \
  "UPDATE flyway_schema_history SET checksum = 1149739674 WHERE version = '14' AND checksum = -819984567;"

# 回读——应得一行 1149739674
docker compose -f deploy/customer-env/docker-compose.yml exec -T db \
  psql -U root -d ruoyi-vue-pro -c \
  "SELECT version, checksum FROM flyway_schema_history WHERE version = '14';"
```

`WHERE` 子句让这条语句在「V14 已按更新构建记录过」的库上是空操作，所以同一条命令在每个库上都安全。
`1149739674` 是 Flyway 12.4.0（本宿主解析到的版本）对新文件算出的校验和；Flyway 9.22.3 给出同一个数。

不要用 `--spring.flyway.validate-on-migrate=false` 了事：那会把下一次真正的漂移一起藏掉，不只这一个注释。

### 端口

只发布 `HOST_HTTP_PORT`（默认 `18080`）。`db` 与 `redis` **不发布**任何宿主端口，且在 `internal`
网络上——该网络没有对外路由，只有 `server` 与 `admin` 够得到它们。端口被占时在 `.env` 里换一个即可，
栈里没有别处假设端口。

### 密钥

`docker-compose.yml` 的所有密钥都读自同目录 `.env`；`.env` 已被 git 忽略。

| 变量 | 生成 / 来处 | 注意 |
|---|---|---|
| `PG_PASSWORD` | `openssl rand -hex 24` | 与 `db` 卷一同建出；以后改它要对角色做 `ALTER ROLE`。 |
| `REDIS_PASSWORD` | `openssl rand -hex 24` | 同时交给 `redis-server --requirepass` 与宿主。 |
| `AUDIT_KEY` | `openssl rand -hex 32` | **生成一次、永不更换**：审计链靠它重算哈希验证，换 key 会让此前每一行审计都验不过。 |
| `AI_ENABLED` | `true` / `false` | 开关宿主的模型回路。不改变 `/app/capabilities.ai.enabled`：后者跟随 `keelbase.app.ai.enabled`（默认 true），跟随本开关的是 `providerConfigured`。 |
| `MODEL_API_KEY` | 提供方 | 仅在 `AI_ENABLED=true` 时使用。 |

值里不要有空格和 shell 元字符：`bootstrap-db.sh` 会 source `.env`。

### 数据

- `pgdata` 存数据库（`db` 里的 `/var/lib/postgresql/data`）。
- `redisdata` 存 Redis 的 AOF（`redis` 里的 `/data`）。
- `docker compose down` 收掉容器与网络，但**保留**两个卷。
- `docker compose down -v` 连卷一起删——**数据全丢**。
- 备份：`docker compose exec -T db pg_dump -U "$PG_USER" "$PG_DB" > backup.sql`。
- compose 项目名为 `keelbase-customer`，故卷名是 `keelbase-customer_pgdata` 与
  `keelbase-customer_redisdata`，除非另改了项目名。

### 需要知道的

- **jar 必须在 `up` 之前就位。** 缺 `yudao-server.jar` 时 Docker 会在该路径建一个**目录**，宿主随后
  起不来。两份产物先拷；`.gitignore` 已把它们挡在索引外。
- **模块集与菜单。** `bootstrap-db.sh` 的 load 次序读自 `deploy/demo-ecs/seed-manifest.txt`、菜单范围
  读自 `deploy/demo-ecs/module-scope.sql`——这两份今天是单源。客户集合不同时，把 `SEED_MANIFEST` 与
  `SCOPE` 指向客户的副本，而不是就地改它们。
- **`keelbase` profile 是本部署「自述」的来源。** 服务命令传 `--spring.profiles.active=local,keelbase`，
  与 `scripts/run-server.sh` 同一对。丢掉它 `application-keelbase.yaml` 就不会加载：`/app/capabilities`
  报成仓库「只有 CRM 的演示」而不是 crm/products/oa，`coverage.host` 退回 `none`，控制台助手的常驻
  agent（id 9001）也变回未配置。
- **这里没有 TLS。** 这个 nginx 只答明文 HTTP。面向客户的部署要在 `HOST_HTTP_PORT` 前面放一个 TLS
  终止；那不在 v0 范围。
- **`internal` 网络**意味着数据存储即使宿主机防火墙配错，也不可能被另一台机器够到。
- **内存。** 宿主按 demo 机器验证过的 `-Xmx384m` 跑，常驻约 600 MB。客户机器按此估算。
