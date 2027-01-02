#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# One command: datastore, jar, admin UI, server, and a health check that must answer 200.
#
#   bash scripts/dev-up.sh                 # build what is missing, start, wait for 200
#   bash scripts/dev-up.sh status          # health, pid, jar/UI presence, datastore containers
#   bash scripts/dev-up.sh down            # stop the server this script started
#   bash scripts/dev-up.sh down --datastore # also stop the line datastore (shared; says so)
#
# Flags for `up`: --rebuild (rebuild jar and UI), --no-ui (skip the UI build and record it),
# --skip-runtime-bytes (pass KEELBASE_SKIP_RUNTIME_BYTES=1 to run-server.sh, recorded).
#
# The wrapper only sequences the three scripts that already exist —
# `bootstrap-datastore.sh`, `build-host-ui.sh`, `run-server.sh` — and adds a health wait, a pid file,
# an idempotent second run, and a readings file. It changes no product code.
#
# Logs and readings: target/dev-up/ (or DEV_UP_STATE). Nothing here is tracked by git.
#
# 一条命令：数据存储、jar、管理界面、宿主，以及必须答 200 的健康检查。
#
#   bash scripts/dev-up.sh                  # 缺什么建什么，起服，等 200
#   bash scripts/dev-up.sh status           # 健康、pid、jar/界面是否存在、数据存储容器
#   bash scripts/dev-up.sh down             # 只停本脚本起的宿主
#   bash scripts/dev-up.sh down --datastore # 连同本线数据存储一起停（共享栈，脚本会说出来）
#
# `up` 的开关：--rebuild（重建 jar 与界面）、--no-ui（跳过界面构建并如实记录）、
# --skip-runtime-bytes（把 KEELBASE_SKIP_RUNTIME_BYTES=1 传给 run-server.sh，并记录）。
#
# 包装只串起已有的三个脚本 —— `bootstrap-datastore.sh`、`build-host-ui.sh`、`run-server.sh` ——
# 外加健康等待、pid 文件、可重入的第二次运行与读数文件。不改任何产品代码。
#
# 日志与读数在 target/dev-up/（或 DEV_UP_STATE）。这里没有东西进版本控制。

set -uo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/.." && pwd)"
STATE="${DEV_UP_STATE:-$ROOT/target/dev-up}"
JAR="$ROOT/yudao-server/target/yudao-server.jar"
UI_DIR="${KEELBASE_YUDAO_UI:-$ROOT/target/yudao-ui-admin-vue3}"
UI_OUT="$UI_DIR/dist-prod"
ENV_FILE="${DEV_UP_ENV:-$ROOT/scripts/dev-up.env}"

if [ -f "$ENV_FILE" ]; then
  # shellcheck disable=SC1090
  set -a; . "$ENV_FILE"; set +a
fi

PORT="${PORT:-48191}"
HEALTH_PATH="${HEALTH_PATH:-/app/capabilities}"
WAIT_SECONDS="${WAIT_SECONDS:-300}"
# A non-numeric value would make the deadline arithmetic wedge the wait loop; fall back to the default.
# 非数字会让截止时间算术把等待循环卡死；退回默认值。
case "$WAIT_SECONDS" in ''|*[!0-9]*) WAIT_SECONDS=300 ;; esac
# The datastore's host, port, database, user and password are fixed by
# scripts/docker-compose.datastore.yml and bootstrap-datastore.sh: they are wiring, not knobs —
# changing them here does not move the datastore, it only breaks the connection.
# 数据存储的 host、端口、库名、用户与口令由 scripts/docker-compose.datastore.yml 与
# bootstrap-datastore.sh 固定：它们是接线，不是旋钮 —— 在这里改不会移动数据存储，只会让连接失败。
PG_HOST="${PG_HOST:-127.0.0.1}"
PG_PORT="${PG_PORT:-54329}"
PG_DB="${PG_DB:-ruoyi-vue-pro}"
PG_USER="${PG_USER:-root}"
PG_PASSWORD="${PG_PASSWORD:-password}"
REDIS_HOST="${REDIS_HOST:-127.0.0.1}"
REDIS_PORT="${REDIS_PORT:-56389}"
# Node's fetch does not read HTTP_PROXY unless this is set; check-runtime-pin-bytes.mjs uses fetch.
export NODE_USE_ENV_PROXY="${NODE_USE_ENV_PROXY:-1}"
export PG_HOST PG_PORT PG_DB PG_USER PG_PASSWORD REDIS_HOST REDIS_PORT PORT

PID_FILE="$STATE/server.pid"
UP_LOG="$STATE/up.log"
READINGS="$STATE/readings.txt"

CMD="${1:-up}"
[ $# -gt 0 ] && shift || true
REBUILD=0
NO_UI=0
DATABASE_DOWN=0
for arg in "$@"; do
  case "$arg" in
    --rebuild) REBUILD=1 ;;
    --no-ui) NO_UI=1 ;;
    --skip-runtime-bytes) export KEELBASE_SKIP_RUNTIME_BYTES=1 ;;
    --datastore) DATABASE_DOWN=1 ;;
    -h|--help) sed -n '2,/^set -uo/{/^set -uo/!p}' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "unknown argument: $arg" >&2; exit 64 ;;
  esac
done

mkdir -p "$STATE"

log() { printf '%s %s\n' "$(date '+%H:%M:%S')" "$*" | tee -a "$UP_LOG"; }
record() {
  if [ $# -eq 1 ]; then printf '%s\n' "$1" >> "$READINGS"
  else printf '%s=%s\n' "$1" "$2" >> "$READINGS"; fi
}
json_code() { curl -s -m 2 -o /dev/null -w '%{http_code}' "http://127.0.0.1:$PORT$HEALTH_PATH" 2>/dev/null; }
is_up() { [ "$(json_code)" = "200" ]; }
pid_alive() { [ -f "$PID_FILE" ] && kill -0 "$(cat "$PID_FILE")" 2>/dev/null; }
process_command() { # pid — empty when the command line cannot be read
  # /proc first (Linux, Git Bash); `ps -o` where /proc is absent (macOS, BSD).
  # 先读 /proc（Linux、Git Bash）；没有 /proc 的平台用 `ps -o`（macOS、BSD）。
  if [ -r "/proc/$1/cmdline" ]; then tr '\000' ' ' < "/proc/$1/cmdline"; return 0; fi
  ps -p "$1" -o args= 2>/dev/null
}
pid_owned() { # the recorded pid is alive and its command line is this stack's
  # 记录下来的 pid 仍活着，且命令行确属本栈。
  local pid cmd
  pid="$(cat "$PID_FILE" 2>/dev/null)" || return 1
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(process_command "$pid")"
  # An unreadable command line keeps the old, conservative behaviour: treat it as ours.
  # 命令行读不到时沿用旧的保守行为：当作本栈。
  [ -z "$cmd" ] && return 0
  case "$cmd" in
    *yudao-server.jar*"--server.port=$PORT"*) return 0 ;;
    *run-server.sh*) return 0 ;;
    *) return 1 ;;
  esac
}

header() {
  {
    echo "== $(date -u +%Y-%m-%dT%H:%M:%SZ) $1 =="
    echo "head=$(git -C "$ROOT" rev-parse HEAD 2>/dev/null)"
    echo "dirty=$(git -C "$ROOT" status --porcelain 2>/dev/null | wc -l | tr -d ' ')"
    echo "port=$PORT"
    echo "skip-runtime-bytes=${KEELBASE_SKIP_RUNTIME_BYTES:-0}"
  } >> "$READINGS"
}

preflight() {
  local missing=""
  for c in docker curl node; do command -v "$c" >/dev/null 2>&1 || missing="$missing $c"; done
  if [ -n "$missing" ]; then
    log "missing prerequisite(s):$missing"
    record preflight=missing
    return 1
  fi
  if ! docker info >/dev/null 2>&1; then
    log "docker is not answering — start Docker Desktop first"
    record preflight=docker-down
    return 1
  fi
  if [ ! -f "$HERE/jdk25.sh" ]; then
    log "jdk25.sh is not beside this script"
    record preflight=no-jdk25
    return 1
  fi
  record preflight=ok
}

bootstrap() {
  log "datastore: bootstrap-datastore.sh (idempotent; RESET=1 reloads)"
  bash "$HERE/bootstrap-datastore.sh" >> "$STATE/bootstrap.log" 2>&1
  local rc=$?
  record bootstrap="$rc"
  if [ "$rc" != 0 ]; then
    log "datastore failed (exit $rc) — last lines:"
    tail -n 20 "$STATE/bootstrap.log" | sed 's/^/  /'
    return "$rc"
  fi
  log "datastore ready"
}

build_jar() {
  if [ -f "$JAR" ] && [ "$REBUILD" = 0 ]; then
    log "jar present — skipping the Maven build (use --rebuild to force)"
    record jar=present
    return 0
  fi
  log "jar: mvn -pl yudao-server -am package (JDK 25 via jdk25.sh)"
  ( cd "$ROOT" && bash scripts/jdk25.sh mvn -B -ntp -pl yudao-server -am -DskipTests -Dmaven.test.skip=true package ) \
    >> "$STATE/jar.log" 2>&1
  local rc=$?
  record jar-build="$rc"
  if [ "$rc" != 0 ] || [ ! -f "$JAR" ]; then
    log "jar build failed (exit $rc) — last lines:"
    tail -n 20 "$STATE/jar.log" | sed 's/^/  /'
    return 1
  fi
  log "jar built: $(wc -c < "$JAR") bytes"
}

build_ui() {
  if [ "$NO_UI" = 1 ]; then
    log "UI build skipped by --no-ui; this run records ui=skipped"
    record ui=skipped
    return 0
  fi
  if [ -d "$UI_OUT" ] && [ "$REBUILD" = 0 ]; then
    log "UI present — re-injecting without install/build"
    ( cd "$ROOT" && bash scripts/build-host-ui.sh --skip-build ) >> "$STATE/ui.log" 2>&1
  else
    log "UI: build-host-ui.sh (fetch, install, build, inject)"
    ( cd "$ROOT" && bash scripts/build-host-ui.sh ) >> "$STATE/ui.log" 2>&1
  fi
  local rc=$?
  record ui-build="$rc"
  if [ "$rc" != 0 ] || [ ! -d "$UI_OUT" ]; then
    log "UI build failed (exit $rc) — last lines:"
    tail -n 20 "$STATE/ui.log" | sed 's/^/  /'
    return 1
  fi
  log "UI built: $UI_OUT"
}

start_server() {
  if is_up; then
    log "server already answers 200 at http://127.0.0.1:$PORT$HEALTH_PATH"
    record health=200
    return 0
  fi
  if pid_alive && ! pid_owned; then
    log "pid $(cat "$PID_FILE") is alive but does not look like this stack — ignoring the stale pid file"
    rm -f "$PID_FILE"
  fi
  if pid_alive; then
    log "server pid $(cat "$PID_FILE") is alive but not answering yet — waiting"
  else
    log "starting run-server.sh on port $PORT (log: $STATE/server.log)"
    nohup bash "$ROOT/scripts/run-server.sh" > "$STATE/server.log" 2>&1 &
    echo $! > "$PID_FILE"
  fi
  # WAIT_SECONDS is a deadline in seconds, not a number of checks: one `curl -m 2` can outlast a second.
  # WAIT_SECONDS 是秒级截止时间，不是检查次数：一次 `curl -m 2` 可能超过一秒。
  local i=0 t0=$SECONDS deadline=$((SECONDS + WAIT_SECONDS))
  while :; do
    i=$((i + 1))
    if is_up; then
      record health=200
      record wait-seconds=$((SECONDS - t0))
      record wait-checks="$i"
      log "health 200 after $((SECONDS - t0))s (${i} checks)"
      return 0
    fi
    if ! pid_alive; then
      log "server exited before answering — last lines:"
      tail -n 30 "$STATE/server.log" | sed 's/^/  /'
      record health=dead
      return 1
    fi
    [ "$SECONDS" -ge "$deadline" ] && break
    sleep 1
  done
  log "no 200 after ${WAIT_SECONDS}s — last lines:"
  tail -n 30 "$STATE/server.log" | sed 's/^/  /'
  record health=timeout
  return 1
}

stop_server() {
  if [ ! -f "$PID_FILE" ]; then
    log "no pid file — nothing this script started is known to be running"
    record down=no-pid
    return 0
  fi
  local pid outcome=stopped
  pid="$(cat "$PID_FILE")"
  if kill -0 "$pid" 2>/dev/null; then
    if ! pid_owned; then
      log "pid $pid is alive but does not look like this stack — not killing it"
      outcome=foreign-pid
    else
      log "stopping server pid $pid"
      kill "$pid" 2>/dev/null
      local i
      for i in $(seq 1 20); do kill -0 "$pid" 2>/dev/null || break; sleep 1; done
      if kill -0 "$pid" 2>/dev/null; then
        log "pid $pid still alive — kill -9"
        kill -9 "$pid" 2>/dev/null
        sleep 1
      fi
    fi
  else
    log "pid $pid is already gone"
  fi
  rm -f "$PID_FILE"
  record down="$outcome"
  if is_up; then
    log "note: something still answers 200 on port $PORT — it was not started by this pid file"
    record down=port-still-open
  fi
}

status() {
  local code; code="$(json_code)"
  local pid="none"
  if [ -f "$PID_FILE" ]; then
    pid="$(cat "$PID_FILE")"
    kill -0 "$pid" 2>/dev/null && ! pid_owned && pid="$pid (not this stack)"
  fi
  echo "health: ${code:-000} http://127.0.0.1:$PORT$HEALTH_PATH"
  echo "pid:    $pid"
  echo "jar:    $([ -f "$JAR" ] && echo present || echo absent) ($JAR)"
  echo "ui:     $([ -d "$UI_OUT" ] && echo present || echo absent) ($UI_OUT)"
  echo "state:  $STATE"
  docker ps --format '{{.Names}} {{.Status}}' 2>/dev/null | grep -E 'keelbase-yudao-(pg|cache)' | sed 's/^/container: /'
  return 0
}

case "$CMD" in
  -h|--help)
    sed -n '2,/^set -uo/{/^set -uo/!p}' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
    exit 0
    ;;
  up)
    header up
    preflight || exit 1
    if is_up && [ "$REBUILD" = 0 ]; then
      log "already up — nothing to do (use --rebuild to rebuild and restart)"
      status
      exit 0
    fi
    if [ "$REBUILD" = 1 ]; then stop_server; fi
    # One holder at a time over the shared datastore. The witness is the server pid file, which
    # outlives this invocation; the recorded pid covers the window before the server writes it.
    # 共享数据存储同一时刻只有一个持有者。见证者是 server 的 pid 文件，比这次调用活得久；
    # 记下的 pid 覆盖 server 尚未写出 pid 的那段窗口。
    bash "$HERE/stack-lease.sh" acquire --witness-file="$PID_FILE" --witness=$$ || exit $?
    bootstrap || exit $?
    build_jar || exit $?
    build_ui || exit $?
    start_server || exit $?
    status
    ;;
  down)
    header down
    stop_server
    if [ "$DATABASE_DOWN" = 1 ]; then
      # Refuse to stop the shared datastore while another live session holds the lease — that is
      # exactly the accident this lease exists to prevent.
      # 别人还活着持有租约时拒绝停共享数据存储 —— 这正是这份租约要防的那次事故。
      if ! bash "$HERE/stack-lease.sh" guard; then
        log "datastore left running: another session holds the stack lease"
        record datastore-kept=held-by-other
        exit 75
      fi
      log "stopping the line datastore (shared with other runs)"
      docker compose -f "$HERE/docker-compose.datastore.yml" down >> "$UP_LOG" 2>&1
      record datastore-down="$?"
    fi
    bash "$HERE/stack-lease.sh" release || true
    record stack-lease=released
    ;;
  status)
    status
    ;;
  *)
    echo "unknown command: $CMD (expected up, down, status)" >&2
    exit 64
    ;;
esac
