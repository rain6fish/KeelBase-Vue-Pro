#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# Create this stack's database and load the schema into it, against the `db` service of
# docker-compose.yml beside this file.
#
#   docker compose up -d db            # first — this script starts nothing
#   bash deploy/customer-env/bootstrap-db.sh
#   RESET=1 bash deploy/customer-env/bootstrap-db.sh          # drop and reload (destructive)
#   bash deploy/customer-env/bootstrap-db.sh --print-additions # show the load order, touch nothing
#
# What goes in, in this order, and why each is a separate file:
#
#   1. `sql/postgresql/ruoyi-vue-pro.sql` — upstream's own script, loaded as upstream wrote it.
#   2. This line's own additions (`sql/keelbase-*.sql`), in the order `seed-manifest.txt` gives.
#      The manifest is the single source; this prose names no count.
#   3. `sql/keelbase-local-images.sql` — moves the example file storage off the vendor's server. It
#      takes the origin as a parameter, which is why it is a separate step.
#   4. `module-scope.sql` — turns off the menus of modules this deployment does not run.
#   5. `sql/keelbase-file-storage.sql` — makes the database-backed store master, so uploads land in
#      the database rather than on any host directory.
#
# The runtime's own migrations are not here: the server applies them on startup (Flyway, baselined
# at 0).
#
# 在本文件旁边的 docker-compose.yml 的 `db` 服务上建库、灌 schema。
#
#   docker compose up -d db            # 先跑——本脚本不启动任何东西
#   bash deploy/customer-env/bootstrap-db.sh
#   RESET=1 bash deploy/customer-env/bootstrap-db.sh          # 删库重灌（破坏性）
#   bash deploy/customer-env/bootstrap-db.sh --print-additions # 只打印 load 次序，一行不跑
#
# 灌进去的东西与顺序：
#
#   1. `sql/postgresql/ruoyi-vue-pro.sql` —— 上游自己的脚本，按上游所写原样导入。
#   2. 本线自己的增补（`sql/keelbase-*.sql`），次序由 `seed-manifest.txt` 给出。清单才是单源，
#      这段散文不写数目。
#   3. `sql/keelbase-local-images.sql` —— 把示例文件存储从厂商服务器上移开。它要 origin 参数，
#      所以是独立一步。
#   4. `module-scope.sql` —— 关掉本部署不跑的模块的菜单。
#   5. `sql/keelbase-file-storage.sql` —— 把数据库存储设为 master，上传落库、不落任何宿主目录。
#
# 运行时的迁移不在这里：服务启动时自己应用（Flyway，基线 0）。
set -uo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
COMPOSE_FILE="${COMPOSE_FILE:-$HERE/docker-compose.yml}"
ENV_FILE="${ENV_FILE:-$HERE/.env}"

if [ ! -f "$COMPOSE_FILE" ]; then
  echo "找不到 $COMPOSE_FILE / $COMPOSE_FILE is missing" >&2
  exit 1
fi
if [ ! -f "$ENV_FILE" ]; then
  echo "找不到 $ENV_FILE —— 先 cp .env.example .env 并填写" >&2
  echo "  $ENV_FILE is missing — copy .env.example to .env and fill it" >&2
  exit 1
fi

# `.env` is sourced so PG_DB / PG_USER / PUBLIC_ORIGIN are the same values Compose uses. Keep the
# values free of spaces and shell metacharacters — see .env.example.
# 把 `.env` 读进 shell，使 PG_DB / PG_USER / PUBLIC_ORIGIN 与 Compose 用的是同一批值。值里不要有空格和
# shell 元字符——见 .env.example。
set -a
# shellcheck disable=SC1090
. "$ENV_FILE"
set +a

PG_DB="${PG_DB:-ruoyi-vue-pro}"
PG_USER="${PG_USER:-root}"
HOST_HTTP_PORT="${HOST_HTTP_PORT:-18080}"
PUBLIC_ORIGIN="${PUBLIC_ORIGIN:-http://localhost:$HOST_HTTP_PORT}"

# Where the repository's `sql/` tree lives. Defaults to this checkout (the compose dir is two levels
# below the root); on a standalone copy point SQL_ROOT at a checkout that has `sql/`.
# 仓库 `sql/` 树的位置。默认取本检出（compose 目录在根下两层）；独立拷贝时把 SQL_ROOT 指向有 `sql/` 的检出。
SQL_ROOT="${SQL_ROOT:-$(cd "$HERE/../.." && pwd)}"
# The manifest and menu scope are this deployment's, not the line's. The demo-ecs copies are the
# single source today; point these elsewhere if the customer set differs.
# 清单与菜单范围属于**本部署**、不属于这条线。今天以 demo-ecs 的两份为单源；客户集合不同时改指向。
SEED_MANIFEST="${SEED_MANIFEST:-$HERE/../demo-ecs/seed-manifest.txt}"
SCOPE="${SCOPE:-$HERE/../demo-ecs/module-scope.sql}"

UPSTREAM="$SQL_ROOT/sql/postgresql/ruoyi-vue-pro.sql"
STORAGE="$SQL_ROOT/sql/keelbase-file-storage.sql"
LOCAL_IMAGES="$SQL_ROOT/sql/keelbase-local-images.sql"

# PG_DB is interpolated into SQL below; keep it to an identifier-safe alphabet.
# PG_DB 会拼进下面的 SQL；限定在标识符安全的字符集内。
case "$PG_DB" in
  *[!A-Za-z0-9_-]*)
    echo "PG_DB 只能是字母、数字、_ 或 -：$PG_DB" >&2
    echo "  PG_DB must be letters, digits, _ or -: $PG_DB" >&2
    exit 1 ;;
esac

dc() { docker compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" "$@"; }
psql_super() { dc exec -T db psql -U "$PG_USER" -d postgres "$@"; }
psql_db()    { dc exec -T db psql -U "$PG_USER" -d "$PG_DB" "$@"; }

for f in "$UPSTREAM" "$STORAGE" "$LOCAL_IMAGES" "$SEED_MANIFEST"; do
  if [ ! -f "$f" ]; then
    echo "缺少 $f / missing $f" >&2
    exit 1
  fi
done

# Every `sql/keelbase-*.sql` is classified once in the manifest — `load` (applied here, in that
# file's order, which is the dependency order), `separate` (its own step) or `skip` (with a reason).
# 每一份 `sql/keelbase-*.sql` 都在清单里被归类一次 —— `load`（这里按该文件顺序导入，顺序即依赖顺序）·
# `separate`（由自己的步骤跑）· `skip`（带理由）。
ADDITIONS=()
while IFS= read -r name; do
  [ -n "$name" ] || continue
  ADDITIONS+=("$SQL_ROOT/sql/$name")
done < <(awk '$1 == "load" { print $2 }' "$SEED_MANIFEST" | tr -d '\r')
if [ "${#ADDITIONS[@]}" -eq 0 ]; then
  echo "⚠ $SEED_MANIFEST 里没有 load 行 —— 拒绝灌空清单" >&2
  echo "  $SEED_MANIFEST has no load lines — refusing to load an empty seed list" >&2
  exit 1
fi

if [ "${1:-}" = "--print-additions" ]; then
  printf '%s\n' "${ADDITIONS[@]}"
  exit 0
fi

if ! dc ps --status running --services 2>/dev/null | grep -qx db; then
  echo "db 服务没在跑 —— 先跑：docker compose -f $COMPOSE_FILE up -d db" >&2
  echo "  db is not running — run: docker compose -f $COMPOSE_FILE up -d db" >&2
  exit 2
fi

echo "== 0) 等 db 就绪 =="
ready=0
for _ in $(seq 1 30); do
  if dc exec -T db pg_isready -U "$PG_USER" -d postgres >/dev/null 2>&1; then ready=1; break; fi
  sleep 2
done
if [ "$ready" != 1 ]; then
  echo "  db 60 秒内没有就绪 / db did not become ready within 60s" >&2
  exit 3
fi
echo "  就绪 / ready"

echo "== 1) 确保库在（$PG_DB）=="
if psql_super -tAc "select 1 from pg_database where datname='$PG_DB'" | grep -q 1; then
  echo "  已存在"
else
  psql_super -v ON_ERROR_STOP=1 -c "CREATE DATABASE \"$PG_DB\" OWNER $PG_USER;" || exit 1
  echo "  已建"
fi

echo "== 2) 向量扩展（知识层的语义路径要靠它）=="
psql_db -v ON_ERROR_STOP=1 -c 'CREATE EXTENSION IF NOT EXISTS vector;' || exit 1
psql_db -tAc "select '  vector ' || extversion from pg_extension where extname='vector';"

if [ "${RESET:-0}" = "1" ]; then
  echo "== 2b) RESET=1 ⇒ 删 schema 重灌（破坏性）=="
  psql_db -v ON_ERROR_STOP=1 -c 'DROP SCHEMA public CASCADE; CREATE SCHEMA public;' || exit 1
  psql_db -v ON_ERROR_STOP=1 -c 'CREATE EXTENSION IF NOT EXISTS vector;' || exit 1
fi

COUNT="$(psql_db -tAc "select count(*) from information_schema.tables where table_schema='public';")"
if [ "$COUNT" -gt 5 ]; then
  echo "== 3) 已有 schema（$COUNT 张表），跳过导入；要重灌用 RESET=1 =="
  exit 0
fi

echo "== 3) 导入上游 PG schema（$(wc -c < "$UPSTREAM") 字节）=="
dc exec -T db psql -U "$PG_USER" -d "$PG_DB" -v ON_ERROR_STOP=1 -q < "$UPSTREAM" || {
  echo "  ⚠ 上游那份是机器转换的（见文件头）；失败处见上" >&2; exit 1; }

echo "== 4) 导入本线的增补（${#ADDITIONS[@]} 份，按序）=="
for f in "${ADDITIONS[@]}"; do
  printf '  %s\n' "$(basename "$f")"
  dc exec -T db psql -U "$PG_USER" -d "$PG_DB" -v ON_ERROR_STOP=1 -q < "$f" || {
    echo "  ⚠ $f 导入失败" >&2; exit 1; }
done

echo "== 4b) 把指向厂商文件服务器的行改掉（origin=$PUBLIC_ORIGIN）=="
dc exec -T db psql -U "$PG_USER" -d "$PG_DB" -v ON_ERROR_STOP=1 -q \
  -v origin="$PUBLIC_ORIGIN" < "$LOCAL_IMAGES" || exit 1

echo "== 5) 收掉本部署不跑的模块的菜单 =="
if [ -f "$SCOPE" ]; then
  dc exec -T db psql -U "$PG_USER" -d "$PG_DB" -v ON_ERROR_STOP=1 -q < "$SCOPE" || exit 1
else
  echo "  ⚠ 找不到 $SCOPE —— 菜单不会收，侧栏会出现「模块已禁用」的死页" >&2
fi

echo "== 6) 上传落到数据库存储（origin=$PUBLIC_ORIGIN）=="
dc exec -T db psql -U "$PG_USER" -d "$PG_DB" -v ON_ERROR_STOP=1 -q \
  -v origin="$PUBLIC_ORIGIN" < "$STORAGE" || exit 1

echo "== 7) 收尾 =="
psql_db -tAc "select '  表数 = ' || count(*) from information_schema.tables where table_schema='public';"
psql_db -tAc "select '  租户 1 = ' || name from system_tenant where id=1;"
