#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# One command: from a clean checkout to this host answering `/app/capabilities` 200, then the four
# real-stack gates that W12 moved onto the product surface.
#
#   bash scripts/host-up.sh                    # datastore + jar + host, wait for 200
#   bash scripts/host-up.sh --gates            # the same, then the four W12 gates
#   bash scripts/host-up.sh --rebuild --gates  # rebuild the jar from the current checkout first
#   bash scripts/host-up.sh --reset --gates    # drop and reload the gates schema, then the above
#   bash scripts/host-up.sh status
#   bash scripts/host-up.sh down               # stop the host this script started
#   bash scripts/host-up.sh down --datastore   # also remove the gates datastore containers it created
#
# The wrapper only sequences scripts this repository already has — `bootstrap-gates-datastore.sh`
# (upstream schema + every `load` line of `seed-manifest.txt` + the bpm and fms DDL the gates need),
# `jdk25.sh` (JDK 25 for one command) and `run-server.sh` (Flyway baseline, the runtime pin check) —
# and adds the health wait, the four gate runs, a pid file and a readings file. It changes no product
# code, does not touch `~/.m2`, does not push, and does not build the console UI.
#
# It never kills a process it did not start: the host is stopped only through the pid file this script
# wrote. `down --datastore` removes only the containers **this state created** — a Docker id is recorded
# for each container the run starts, and a same-named container created by another session (or by the
# older script, which recorded no id) is left alone. If the host port is already taken — at preflight or
# after the jar build — the run stops and says which pid holds it. A 200 is adopted only when this
# script's own pid file is alive behind it; a foreign host's 200 stops the run instead.
#
# Before the host starts, it checks that every container this run created is still the same one and still
# running. One that vanished during the jar build stops the run and is named, rather than starting a host
# that would fail on a missing database or reading a 200 as healthy. A container that is paused, and a
# Docker daemon that stopped answering, are named as such — neither is reported as a vanished container.
# A failed check also writes a fixed-name scene to `target/host-up/datastore-loss.txt`: detection time,
# reason, the inspect output of both datastore containers, the matching `docker ps -a` rows, the captured
# events that name the container, and the tail of the build-time event capture (below).
#
# Once the datastore is ready, the script starts one bounded `docker events` capture filtered to the two
# datastore containers. It appends to `target/host-up/datastore-events.log`, stops when the host has started
# or the script exits (EXIT/INT/TERM), and carries a `--until` deadline as a backstop, so it cannot outlive
# the run. It is not a daemon: nothing is left running, and a one-shot tail would miss a removal Docker's
# event ring had already evicted. On Windows the Docker Desktop launcher (`resources/bin/docker`) is a shell
# script that runs `docker.exe` as a child without `exec`, so the stop terminates the whole process tree and
# confirms it is gone before reporting a stop.
#
# `readings.txt` also records `head-after-build` after the jar step and `head-moved=1` when HEAD changed
# between the header line and that step; such a run must not be reported as built from `head=`.
#
# Inputs and defaults (avoiding this machine's reserved port ranges): `HOST_PORT` 48191,
# `GATES_PG_PORT` 39871, `GATES_REDIS_PORT` 39872, `GATES_PG_CONTAINER` gates-pg,
# `GATES_REDIS_CONTAINER` gates-redis, `GATES_DB` gates; also `WAIT_SECONDS` 420 and `HOST_UP_STATE`.
# The bootstrap script's names (`PG_CONTAINER`, `REDIS_CONTAINER`, `PG_DB`, `PG_PORT`, `REDIS_PORT`) are
# not read here and are rejected with a message naming the wrapper's variable. `HOST_PORT` is what
# `seed-manifest.txt`'s file storage is pointed at, so changing it here moves both together.
#
# Logs and readings: `target/host-up/` (or `HOST_UP_STATE`); nothing here is tracked by git.
#
# —— 中文 ——
#
# 一条命令：从干净检出到本宿主答 `/app/capabilities` 200，再跑 W12 改走产品面的四道真栈门禁。
#
#   bash scripts/host-up.sh                    # 数据存储 + jar + 宿主，等 200
#   bash scripts/host-up.sh --gates            # 同上，再跑 W12 的四道门
#   bash scripts/host-up.sh --rebuild --gates  # 先从当前检出重建 jar，再起栈跑门
#   bash scripts/host-up.sh --reset --gates    # 删 schema 重灌门禁库，再同上
#   bash scripts/host-up.sh status
#   bash scripts/host-up.sh down               # 只停本脚本起的宿主
#   bash scripts/host-up.sh down --datastore   # 连同本脚本建的 gates 数据存储容器一起删
#
# 包装只串起本仓已有的脚本 —— `bootstrap-gates-datastore.sh`（上游 schema + `seed-manifest.txt`
# 的全部 `load` 行 + 门禁需要的 bpm 与 fms 建表）、`jdk25.sh`（为一条命令解析 JDK 25）与
# `run-server.sh`（Flyway baseline、运行时 pin 核对）—— 再加健康等待、四道门、pid 文件与读数文件。
# 它不改产品代码、不碰 `~/.m2`、不推送、不构建控制台界面。
#
# 它**绝不杀自己没起的进程**：宿主只经本脚本写下的 pid 文件来停。`down --datastore` 只删**本状态创建的**
# 容器——每轮为它自己起的容器记一个 Docker id；同名容器若由别的会话创建（或由不记 id 的旧脚本创建），一律
# 不动。宿主端口若已被占用（前置阶段或 jar 构建之后），本次运行停下并说出是哪个 pid 占着。只有本脚本的
# pid 文件仍活着时才会采纳 200；外来的 200 会让本次运行停下，而不是被当成自己的宿主。
#
# 起宿主之前，它还会核对本轮创建的每个容器仍是同一个、仍在运行。若有一个在 jar 构建期间消失，本次运行
# 停下并点名，而不是起一个会因数据库缺失而失败的宿主，或把 200 误读成健康。暂停的容器、以及不再应答的
# Docker daemon 也各自点名 —— 两者都不报成「容器消失」。核对失败时还会把现场写到固定文件名
# `target/host-up/datastore-loss.txt`：检测时间、原因、两个数据存储容器的 inspect 输出、匹配的
# `docker ps -a` 行、采集里点到该容器的事件，以及构建期事件采集（见下）的尾部。
#
# 数据存储就绪后，脚本启动一次有界的 `docker events` 采集，只过滤两个数据存储容器。它追加写入
# `target/host-up/datastore-events.log`，在宿主启动完成或脚本退出（EXIT/INT/TERM）时停止，并带一个
# `--until` 截止时间兜底，故不会活过本轮。它不是常驻进程：不留下任何运行中的东西；而一次性的尾部读取会
# 漏掉已被 Docker 事件环形缓冲挤出的删除事件。Windows 上 Docker Desktop 的启动脚本
# （`resources/bin/docker`）是一个 shell 脚本，不以 `exec` 方式运行 `docker.exe`，故停止时会终止整棵
# 进程树，并确认它确实不在之后才报告停止。
#
# `readings.txt` 在 jar 步骤之后还记 `head-after-build`；若 HEAD 在头部行与该步骤之间发生变化，则记
# `head-moved=1`——这样的运行不得报成「由 `head=` 构建」。
#
# 输入与默认值（避开本机保留端口段）：`HOST_PORT` 48191、`GATES_PG_PORT` 39871、`GATES_REDIS_PORT`
# 39872、`GATES_PG_CONTAINER` gates-pg、`GATES_REDIS_CONTAINER` gates-redis、`GATES_DB` gates；另有
# `WAIT_SECONDS` 420 与 `HOST_UP_STATE`。bootstrap 脚本的名字（`PG_CONTAINER`、`REDIS_CONTAINER`、
# `PG_DB`、`PG_PORT`、`REDIS_PORT`）本脚本不读，并会报错指出应改用哪个包装器变量。`HOST_PORT` 也是
# `seed-manifest.txt` 文件存储改指的目标，故在这里换端口会让两者一起移动。
set -uo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/.." && pwd)"

STATE="${HOST_UP_STATE:-$ROOT/target/host-up}"
# Recorded once, here, and compared after the jar step: on a shared checkout another session can move
# HEAD between the header line and the build, and then `head=` would describe code that was never built.
# 只在这里记一次，并在 jar 步骤之后比对：共享检出上别的会话可能在头部行与构建之间移动 HEAD，那样
# `head=` 描述的就不是真正被构建的代码。
START_HEAD="$(git -C "$ROOT" rev-parse HEAD 2>/dev/null || true)"

HOST_PORT="${HOST_PORT:-48191}"
GATES_PG_CONTAINER="${GATES_PG_CONTAINER:-gates-pg}"
GATES_REDIS_CONTAINER="${GATES_REDIS_CONTAINER:-gates-redis}"
GATES_PG_PORT="${GATES_PG_PORT:-39871}"
GATES_REDIS_PORT="${GATES_REDIS_PORT:-39872}"
GATES_DB="${GATES_DB:-gates}"
GATES_PG_USER="${GATES_PG_USER:-root}"
GATES_PG_PASSWORD="${GATES_PG_PASSWORD:-password}"
# Health and gates need a warmed JVM; the clean path measured 235 s and 119 s on this machine, so a
# 300 s ceiling (the old dev-up default) is too tight. Raise it for a slower machine.
# 健康与门禁要一个暖起来的 JVM；本机干净路径实测 235 秒与 119 秒，故 300 秒上限（旧 dev-up 默认）太紧。
# 更慢的机器把它抬上去。
WAIT_SECONDS="${WAIT_SECONDS:-420}"

JAR="$ROOT/yudao-server/target/yudao-server.jar"
PID_FILE="$STATE/server.pid"
UP_LOG="$STATE/up.log"
READINGS="$STATE/readings.txt"
EVENTS_LOG="$STATE/datastore-events.log"
# Hard ceiling for the capture, in seconds: even if the stop signal does not land, `--until` ends it.
# 采集的硬上限（秒）：即使停止信号没送到，`--until` 也会让它结束。
EVENTS_MAX_SECONDS=1800
EVENTS_PID=""
# Last lines of a failed `docker info`, kept for the loss scene when the daemon stopped answering.
# 失败的 `docker info` 尾部，daemon 不再应答时留到现场文件里。
DAEMON_ERROR=""
HEALTH_PATH="/app/capabilities"

# The four gates W12 moved onto the product surface. Names match the files on disk exactly, so a
# renamed gate is a red run rather than a silently skipped check.
# W12 改走产品面的四道门。名字与盘上的文件逐字一致，故改了名的门会让本次运行变红，而不是被静默跳过。
GATES=(
  run-generated-module-scenarios.mjs
  run-crm-customer-scenarios.mjs
  run-bpm-oa-leave-scenarios.mjs
  run-fms-voucher-scenarios.mjs
)

CMD=up
if [ $# -gt 0 ]; then
  case "$1" in
    up|status|down) CMD="$1"; shift ;;
    --*) : ;;
    *)
      echo "unknown command: $1 (accepts up / status / down)" >&2
      exit 2
      ;;
  esac
fi
REBUILD=0
RUN_GATES=0
DATASTORE_DOWN=0
RESET=0
for arg in "$@"; do
  case "$arg" in
    --rebuild) REBUILD=1 ;;
    --gates) RUN_GATES=1 ;;
    --datastore) DATASTORE_DOWN=1 ;;
    --reset) RESET=1 ;;
    -h|--help) sed -n '2,/^set -uo/{/^set -uo/!p}' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "unknown argument: $arg (accepts --rebuild / --gates / --datastore / --reset / --help)" >&2; exit 2 ;;
  esac
done

# The bootstrap script and this wrapper name the same inputs differently. A caller who copies the
# bootstrap names gets an immediate error instead of silently running on the default ports/containers.
# bootstrap 与本包装器对同一组输入用了不同的名字。照抄 bootstrap 名字的调用会立刻报错，而不是静默跑在
# 默认端口/容器上。
for pair in PG_CONTAINER:GATES_PG_CONTAINER REDIS_CONTAINER:GATES_REDIS_CONTAINER \
            PG_DB:GATES_DB PG_PORT:GATES_PG_PORT REDIS_PORT:GATES_REDIS_PORT; do
  old="${pair%%:*}"; new="${pair#*:}"
  if [ -n "${!old:-}" ]; then
    echo "host-up.sh does not read $old (that is bootstrap-gates-datastore.sh's name); use $new instead." >&2
    echo "host-up.sh 不认 $old（那是 bootstrap-gates-datastore.sh 的名字）；请改用 $new。" >&2
    exit 2
  fi
done

mkdir -p "$STATE"

log() { printf '%s %s\n' "$(date '+%H:%M:%S')" "$*" | tee -a "$UP_LOG"; }
record() {
  if [ $# -eq 1 ]; then printf '%s\n' "$1" >> "$READINGS"
  else printf '%s=%s\n' "$1" "$2" >> "$READINGS"; fi
}
http_code() { curl -s -m 2 -o /dev/null -w '%{http_code}' "http://127.0.0.1:$HOST_PORT$HEALTH_PATH" 2>/dev/null; }
pid_alive() { [ -f "$PID_FILE" ] && kill -0 "$(cat "$PID_FILE")" 2>/dev/null; }
process_command() { # pid
  if [ -r "/proc/$1/cmdline" ]; then tr '\000' ' ' < "/proc/$1/cmdline"; return 0; fi
  ps -p "$1" -o args= 2>/dev/null
}
pid_owned() { # the recorded pid is alive and its command line is this stack's
  # 记录下来的 pid 仍活着，且命令行确属本栈。
  local pid cmd
  pid="$(cat "$PID_FILE" 2>/dev/null)" || return 1
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(process_command "$pid")"
  # An unreadable command line keeps the conservative behaviour: treat it as ours.
  # 命令行读不到时沿用保守行为：当作本栈。
  [ -z "$cmd" ] && return 0
  case "$cmd" in
    *yudao-server.jar*|*run-server.sh*) return 0 ;;
    *) return 1 ;;
  esac
}
port_busy() { # port
  netstat -ano 2>/dev/null | awk -v p=":$1 " 'index($0, p) && /LISTENING/ { found=1 } END { exit !found }'
}
port_holders() { # port — listening pids, as netstat reports them
  # 监听该端口的 pid，按 netstat 报的原样。
  netstat -ano 2>/dev/null | awk -v p=":$1 " 'index($0, p) && /LISTENING/ { print $NF }' | sort -u | tr '\n' ' '
}
host_ours() { # a 200 belongs to this stack only when this script's own pid file is alive behind it
  # On Git Bash/Windows netstat reports the java child's pid, not the wrapper pid in the pid file, so a
  # pid comparison cannot prove ownership; the pid file — alive and still this stack's command line —
  # is what this checks. A 200 without it is another session's host and must not be adopted.
  # 在 Git Bash / Windows 上，netstat 报的是 java 子进程的 pid，而不是 pid 文件里的包装壳 pid，故拿 pid
  # 比对证不了归属；这里靠的是 pid 文件——仍活着且命令行仍属本栈。没有这个证据的 200 属于别的会话，不得采纳。
  pid_alive && pid_owned
}

header() {
  {
    echo "== $(date -u +%Y-%m-%dT%H:%M:%SZ) $1 =="
    echo "head=$START_HEAD"
    echo "dirty=$(git -C "$ROOT" status --porcelain 2>/dev/null | wc -l | tr -d ' ')"
    echo "host-port=$HOST_PORT"
    echo "gates-datastore=$GATES_PG_CONTAINER:$GATES_PG_PORT/$GATES_DB redis=$GATES_REDIS_PORT"
  } >> "$READINGS"
}

head_after_build() {
  local now
  now="$(git -C "$ROOT" rev-parse HEAD 2>/dev/null || true)"
  record head-after-build="$now"
  if [ -n "$START_HEAD" ] && [ -n "$now" ] && [ "$START_HEAD" != "$now" ]; then
    record head-moved=1
    log "WARN HEAD moved during this run: $START_HEAD -> $now — the jar may not correspond to head=; do not report this run as built from $START_HEAD"
  fi
}

preflight() {
  local missing="" c
  for c in docker curl node; do
    command -v "$c" >/dev/null 2>&1 || missing="$missing $c"
  done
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
  if ! bash "$HERE/jdk25.sh" java -version >/dev/null 2>&1; then
    log "JDK 25 could not be resolved (scripts/jdk25.sh)"
    record preflight=no-jdk25
    return 1
  fi
  # The local ~/.m2 can hold an identically-numbered jar written by `mvn install`, which Maven never
  # re-fetches: the host then runs bytes that are not the published ones. The check is red for "bytes
  # differ" and for "cannot decide". This script does not move anything in ~/.m2; it records the
  # reading and, when the check is not green, starts the host with the host's own loud skip switch.
  # 本机 `~/.m2` 可能存着 `mvn install` 写入的同号 jar，而 Maven 不会重新取：宿主于是跑的不是发布字节。
  # 该检查对「字节不同」与「判不了」都报红。本脚本不移动 `~/.m2` 里的任何东西：它记下读数，并在检查非绿时
  # 用宿主自己的、会大声声明的跳过开关起栈。
  export NODE_USE_ENV_PROXY=1
  SKIP_RUNTIME_BYTES=0
  if node "$HERE/check-runtime-pin-bytes.mjs" > "$STATE/runtime-bytes.log" 2>&1; then
    record runtime-bytes=published
  else
    local rc=$?
    SKIP_RUNTIME_BYTES=1
    record runtime-bytes=skipped
    record runtime-bytes-exit="$rc"
    log "WARN runtime bytes are not the published copy (exit $rc) — starting with the loud skip switch; this run does NOT claim it ran the published runtime"
    tail -n 5 "$STATE/runtime-bytes.log" | sed 's/^/  /'
  fi
  if port_busy "$HOST_PORT"; then
    if pid_alive && pid_owned; then
      log "port $HOST_PORT is held by this script's own host (pid $(cat "$PID_FILE")) — reusing it"
    else
      # Never kill it: it may be another session's stack. Say who holds it and stop.
      # 绝不杀掉它：那可能是别的会话的栈。说出是谁占着，然后停下。
      log "port $HOST_PORT is already listening (pid(s):$(port_holders "$HOST_PORT")) and is not this script's host — set HOST_PORT to another free port (this run does not kill it)"
      record preflight=port-busy
      return 1
    fi
  fi
  record preflight=ok
}

ensure_datastore() {
  local mode="idempotent; a run stopped mid-load needs --reset or down --datastore"
  [ "$RESET" = 1 ] && mode="RESET drops the schema and reloads"
  local existed="" c created pg_existed=0 redis_existed=0
  for c in "$GATES_PG_CONTAINER" "$GATES_REDIS_CONTAINER"; do
    if docker container inspect "$c" >/dev/null 2>&1; then
      created="$(docker container inspect -f '{{.Created}}' "$c" 2>/dev/null)"
      existed="$existed $c($created)"
      if [ "$c" = "$GATES_PG_CONTAINER" ]; then pg_existed=1; else redis_existed=1; fi
    fi
  done
  if [ -n "$existed" ]; then
    # The bootstrap script's "reuse" is silent and a same-named container may belong to another session.
    # bootstrap 的「复用」是静默的，而同名容器可能属于别的会话。
    log "datastore: pre-existing container(s):$existed — reuse would otherwise be silent; on a shared machine pick other GATES_PG_CONTAINER / GATES_REDIS_CONTAINER / GATES_DB to isolate"
    record "datastore-reused" "${existed# }"
  fi
  log "datastore: bootstrap-gates-datastore.sh ($mode)"
  local reset_args=()
  [ "$RESET" = 1 ] && reset_args+=(--reset)
  PG_CONTAINER="$GATES_PG_CONTAINER" REDIS_CONTAINER="$GATES_REDIS_CONTAINER" \
  PG_PORT="$GATES_PG_PORT" REDIS_PORT="$GATES_REDIS_PORT" HOST_PORT="$HOST_PORT" \
  PG_DB="$GATES_DB" PG_USER="$GATES_PG_USER" PG_PASSWORD="$GATES_PG_PASSWORD" \
    bash "$HERE/bootstrap-gates-datastore.sh" ${reset_args[@]+"${reset_args[@]}"} >> "$STATE/datastore.log" 2>&1
  local rc=$?
  record datastore="$rc"
  if [ "$rc" != 0 ]; then
    log "datastore failed (exit $rc) — last lines:"
    tail -n 20 "$STATE/datastore.log" | sed 's/^/  /'
    return "$rc"
  fi
  local id existed_here
  for c in "$GATES_PG_CONTAINER" "$GATES_REDIS_CONTAINER"; do
    id="$(docker container inspect -f '{{.Id}}' "$c" 2>/dev/null)"
    if [ "$c" = "$GATES_PG_CONTAINER" ]; then existed_here="$pg_existed"; else existed_here="$redis_existed"; fi
    if [ "$existed_here" = 1 ]; then
      if [ -f "$STATE/datastore-$c.id" ] && [ "$(cat "$STATE/datastore-$c.id" 2>/dev/null)" = "$id" ]; then
        # Pre-existing but recorded by this state in an earlier run (for example Docker restarted):
        # still ours, and `down --datastore` may remove it.
        # 预存在、但本状态在更早的一轮记过同一个 id（例如 Docker 重启）：仍属本状态，收尾可以删。
        record "datastore-reused-own:$c" "$id"
      else
        # Another session created it (or an older script did); this run only reuses it.
        # 别的会话创建的（或旧脚本创建的）；本轮只是复用。
        rm -f "$STATE/datastore-$c.id"
        record "datastore-adopted:$c" "$id"
      fi
    else
      # Written only for containers this run created; `down --datastore` removes only these ids.
      # 只为本轮创建的容器写；`down --datastore` 只删这些 id。
      printf '%s\n' "$id" > "$STATE/datastore-$c.id"
      record "datastore-created:$c" "$(docker container inspect -f '{{.Created}}' "$c" 2>/dev/null)"
    fi
  done
  log "datastore ready ($GATES_PG_CONTAINER:$GATES_PG_PORT/$GATES_DB)"
}

build_jar() {
  if [ -f "$JAR" ] && [ "$REBUILD" = 0 ]; then
    log "jar present — skipping the Maven build (use --rebuild to build from the current checkout)"
    record jar=present
    return 0
  fi
  log "jar: mvn -pl yudao-server -am package on JDK 25 (tests skipped)"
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

start_datastore_events() {
  # One capture for the whole build window, before the host starts: a one-shot tail read only after a loss
  # is detected can find the removal already evicted from Docker's event ring. The process is this run's
  # child, filtered to the two datastore containers, and stopped explicitly (or by the EXIT/INT/TERM trap).
  # 整个构建窗口只开一次采集：等检测到消失后才一次性读尾部，删除事件可能已被 Docker 的事件环形缓冲挤出。
  # 进程是本轮的子进程，只过滤两个数据存储容器，并由显式调用（或 EXIT/INT/TERM 的 trap）停止。
  [ -n "$EVENTS_PID" ] && return 0
  local until args=(
    events
    --format '{{.Time}} {{.Type}} {{.Action}} {{.Actor.Attributes.name}} {{.Actor.ID}}'
    --filter "container=$GATES_PG_CONTAINER"
    --filter "container=$GATES_REDIS_CONTAINER"
  )
  until="$(date -u -d "+${EVENTS_MAX_SECONDS} seconds" +%Y-%m-%dT%H:%M:%SZ 2>/dev/null || true)"
  [ -n "$until" ] && args+=(--until "$until")
  : > "$EVENTS_LOG"
  docker "${args[@]}" >> "$EVENTS_LOG" 2>&1 &
  EVENTS_PID=$!
  log "datastore: event capture started (pid $EVENTS_PID) -> $EVENTS_LOG"
}

# `$!` is not always the process that writes the log. On Windows, `docker` on PATH is Docker Desktop's
# launcher (`resources/bin/docker`), a shell script that runs `docker.exe` as a child without `exec`; a
# plain `kill` on `$!` kills only the launcher and orphans the native CLI, which keeps appending events
# until its `--until` deadline. Terminating the tree needs the Windows pid: `taskkill /T /F`.
# `$!` 不一定是写日志的那个进程。Windows 上 PATH 里的 `docker` 是 Docker Desktop 的启动脚本
# （`resources/bin/docker`），它以子进程方式运行 `docker.exe` 而不用 `exec`；对 `$!` 直接 `kill` 只会杀掉
# 启动脚本，把原生 CLI 变成孤儿，它会一直追加事件到 `--until` 截止。要终止整棵树需用 Windows pid：
# `taskkill /T /F`。
windows_like() {
  case "$(uname -o 2>/dev/null || true)" in
    *[Mm]sys*|*[Cc]ygwin*) return 0 ;;
  esac
  return 1
}

winpid_of() { # msys-pid — the Windows pid, or empty when there is no numeric mapping
  # Cygwin's `ps` has no Windows-pid column (`-W` there means wide output), so anything that is not a
  # plain number is rejected and the POSIX branch is used instead.
  # Cygwin 的 `ps` 没有 Windows pid 列（它的 `-W` 表示宽输出），故不是纯数字的结果一律拒绝，
  # 改用 POSIX 分支。
  local w
  w="$(ps -W -p "$1" 2>/dev/null | awk 'NR == 2 { print $4 }')"
  case "$w" in
    ''|0|*[!0-9]*) return 0 ;;
  esac
  printf '%s\n' "$w"
}

events_descendants() { # pid — every descendant, direct children first
  ps -eo pid=,ppid= 2>/dev/null | awk -v root="$1" '
    { kids[$2] = kids[$2] " " $1 }
    END {
      frontier = root; out = ""
      while (frontier != "") {
        nextf = ""
        n = split(frontier, level, " ")
        for (i = 1; i <= n; i++) {
          m = split(kids[level[i]], child, " ")
          for (j = 1; j <= m; j++) { out = out " " child[j]; nextf = nextf " " child[j] }
        }
        frontier = nextf
      }
      print out
    }'
}

events_process_running() { # pid — alive and not yet a zombie
  kill -0 "$1" 2>/dev/null || return 1
  case "$(ps -p "$1" -o stat= 2>/dev/null | tr -d ' ')" in
    Z*) return 1 ;;
  esac
  return 0
}

events_capture_gone() { # pid winpid
  events_process_running "$1" && return 1
  if [ -n "${2:-}" ] && ps -W 2>/dev/null | awk -v w="$2" '$4 == w { found = 1 } END { exit !found }'; then
    return 1
  fi
  return 0
}

stop_datastore_events() {
  [ -n "$EVENTS_PID" ] || return 0
  local pid="$EVENTS_PID" winpid="" kids="" i
  EVENTS_PID=""
  windows_like && winpid="$(winpid_of "$pid")"
  if [ -n "$winpid" ]; then
    # A console child cannot be closed gracefully by taskkill; try the tree without /F first (it works
    # for windowed processes), then force it below if the tree is still there.
    # 控制台子进程无法由 taskkill 优雅关闭；先不带 /F 试整棵树（对窗口程序有效），树仍在则下面强制。
    taskkill //PID "$winpid" //T >/dev/null 2>&1 || true
  else
    kids="$(events_descendants "$pid")"
    [ -n "$kids" ] && kill $kids 2>/dev/null
    kill "$pid" 2>/dev/null
  fi
  i=0
  while [ "$i" -lt 20 ] && ! events_capture_gone "$pid" "$winpid"; do
    sleep 0.1
    i=$((i + 1))
    if [ "$i" -eq 5 ]; then
      if [ -n "$winpid" ]; then
        taskkill //PID "$winpid" //T //F >/dev/null 2>&1 || true
      else
        [ -n "$kids" ] && kill -9 $kids 2>/dev/null
        kill -9 "$pid" 2>/dev/null
      fi
    fi
  done
  wait "$pid" 2>/dev/null || true
  if events_capture_gone "$pid" "$winpid"; then
    log "datastore: event capture stopped (pid $pid)"
  else
    log "datastore: WARNING event capture still running (pid $pid${winpid:+, winpid $winpid}) — it ends at its --until deadline"
  fi
}

capture_datastore_loss() { # reason container recorded-id current-id
  # The containers may already be gone, so leave what Docker still answers: the time, the reason, a full
  # inspect of both datastore containers, the same-name and label rows of `docker ps -a`, and the tail of
  # the capture started before the build. Nothing new is launched here.
  # 容器可能已经没了，故留下 Docker 仍能回答的内容：时间、原因、两个数据存储容器的完整 inspect、`docker ps -a`
  # 的同名与标签行，以及构建前就已启动的采集的尾部。这里不再另起进程。
  local reason="$1" container="$2" recorded="$3" current="$4"
  local evidence="$STATE/datastore-loss.txt" c out rc
  {
    echo "== datastore loss evidence =="
    echo "detected-utc: $(date -u +%Y-%m-%dT%H:%M:%SZ)"
    echo "detected-local: $(date '+%Y-%m-%d %H:%M:%S %z')"
    echo "reason: $reason"
    echo "container: $container"
    echo "recorded-id: ${recorded:-none}"
    echo "current-id: ${current:-none}"
    if [ -n "$DAEMON_ERROR" ]; then
      echo
      # The daemon's own words: an inspect can still answer through a proxy while `info` fails.
      # daemon 自己的话：`inspect` 仍可能经代理应答，而 `info` 已失败。
      echo "--- docker info (daemon probe failed) ---"
      printf '%s\n' "$DAEMON_ERROR"
    fi
    echo "run-head: ${START_HEAD:-unknown}"
    echo "host-port: $HOST_PORT"
    echo "datastore: $GATES_PG_CONTAINER:$GATES_PG_PORT/$GATES_DB redis=$GATES_REDIS_PORT"
    for c in "$GATES_PG_CONTAINER" "$GATES_REDIS_CONTAINER"; do
      echo
      echo "--- docker container inspect $c ---"
      out="$(docker container inspect "$c" 2>&1)"
      rc=$?
      if [ "$rc" -eq 0 ]; then
        printf '%s\n' "$out"
      else
        echo "inspect failed (exit $rc):"
        printf '%s\n' "$out"
      fi
    done
    echo
    echo "--- docker ps -a --filter name=^${container}$ (last status) ---"
    out="$(docker ps -a --filter "name=^${container}$" --format '{{.Names}}\t{{.Status}}\t{{.State}}' 2>&1)"
    printf '%s\n' "${out:-<no matching container>}"
    echo
    echo "--- docker ps -a --filter label=keelbase.gates-datastore=1 ---"
    out="$(docker ps -a --filter 'label=keelbase.gates-datastore=1' --format '{{.Names}}\t{{.Status}}\t{{.State}}\t{{.Label "keelbase.gates-datastore"}}' 2>&1)"
    printf '%s\n' "${out:-<no matching container>}"
    echo
    # What the capture actually recorded for the named container, kept verbatim (time, type, action,
    # name, id) so a reader can judge it. No inferred cause: when nothing names the container, say so.
    # Docker's CLI can leave NUL padding in the capture file, so it is stripped here — the scene stays text.
    # 采集里真正记到该容器的行，原样保留（时间、类型、动作、名称、id），供读的人自行判断。不写推断出的
    # 原因：没有任何一行点到该容器时，就写「未识别」。Docker CLI 可能在采集文件里留下 NUL 填充，这里去掉，
    # 现场文件保持为文本。
    echo "--- captured events naming $container (time type action name id; last 10 of $EVENTS_LOG) ---"
    if [ -s "$EVENTS_LOG" ]; then
      # Strip NUL before matching, then key on the field before the id: an action can carry its own
      # arguments (`exec_create: pg_isready …`), which pushes the name right of field 4; the id is
      # always last, so the name is the field before it.
      # 先剥 NUL 再匹配，并按 id 前一个字段取名称：动作可能自带参数（`exec_create: pg_isready …`），会把
      # 名称挤到第 4 字段之后；id 永远在最后，故名称就是它的前一个字段。
      out="$(tr -d '\000' < "$EVENTS_LOG" | awk -v c="$container" '$(NF-1) == c' | tail -n 10)"
      printf '%s\n' "${out:-<unrecognized: no captured event names $container>}"
    else
      echo "<unrecognized: no events captured before the loss>"
    fi
    echo
    echo "--- build-time docker events for the datastore containers (tail 200 of $EVENTS_LOG) ---"
    if [ -s "$EVENTS_LOG" ]; then
      tail -n 200 "$EVENTS_LOG" | tr -d '\000'
    else
      echo "<no events captured before the loss>"
    fi
  } > "$evidence" 2>&1
  log "datastore: wrote the loss scene to $evidence"
}

verify_datastore_owned() {
  # A same-named container can disappear while the jar builds (another session's teardown, a Docker
  # engine restart). Starting a host against it would fail later with a database error, and a 200 from
  # something else must not be read as this run's health. Check every container this state recorded
  # before the host starts; a gone, replaced, paused or stopped one stops the run and is named. An empty
  # `inspect` means "gone" only while the daemon answers, and a paused container reports Running=true, so
  # both are told apart here rather than left to fail at the database connection.
  # jar 构建期间，同名容器可能消失（别的会话收尾、Docker 引擎重启）。对着它起宿主，稍后只会以数据库
  # 错误失败；而别的东西回的 200 也不得读成本轮的健康。起宿主前核对本状态记下的每个容器；消失、被替换、
  # 已暂停或已停止的都停下并点名。只在 daemon 仍应答时，空 `inspect` 才等于「消失」；暂停的容器又报
  # Running=true，故这两类都在这里分出来，而不是留到数据库连接处才失败。
  local c id_file want got running paused daemon_up="" info_out=""
  for c in "$GATES_PG_CONTAINER" "$GATES_REDIS_CONTAINER"; do
    id_file="$STATE/datastore-$c.id"
    # No recorded id = another session's container this run only reuses; there is nothing this run
    # promised to keep alive.
    # 没有记录的 id = 本轮只是复用别的会话的容器；本轮没有「保持它活着」的承诺。
    [ -f "$id_file" ] || continue
    want="$(cat "$id_file" 2>/dev/null)"
    # A container that is really gone and a daemon that stopped answering both make `inspect` return
    # empty; ask the daemon first so the reason names the right one. Its error is kept for the scene:
    # a live outage's `inspect` can still succeed through a proxy while `info` fails.
    # 真消失的容器与不再应答的 daemon 都会让 `inspect` 返回空；先问 daemon，原因才能指对。它的错误留给
    # 现场：活体里 `inspect` 仍可能经代理成功，而 `info` 失败。
    if [ -z "$daemon_up" ]; then
      if info_out="$(docker info 2>&1)"; then
        daemon_up=1
      else
        daemon_up=0
        DAEMON_ERROR="$(printf '%s\n' "$info_out" | tail -n 5)"
      fi
    fi
    if [ "$daemon_up" = 0 ]; then
      log "datastore: the Docker daemon is not answering — container $c cannot be verified (this is not a vanished container) — stopping before the host starts"
      record datastore-daemon-down="$c"
      # The id could not be read, but "none" would claim the container is absent; say it is unknown.
      # 读不到 id，但写「none」会被读成容器不存在；这里写「unknown」。
      capture_datastore_loss "datastore-daemon-down:$c" "$c" "$want" "unknown"
      return 1
    fi
    got="$(docker container inspect -f '{{.Id}}' "$c" 2>/dev/null)"
    if [ -z "$got" ]; then
      log "datastore: container $c created by this run is gone (recorded ${want:0:12}) — stopping before the host starts; re-run or pick another set"
      record "datastore-gone:$c" "${want:0:12}"
      capture_datastore_loss "datastore-gone:$c" "$c" "$want" ""
      return 1
    fi
    if [ "$want" != "$got" ]; then
      log "datastore: container $c is no longer the one this run created (recorded ${want:0:12}, current ${got:0:12}) — stopping before the host starts"
      record "datastore-replaced:$c" "${got:0:12}"
      capture_datastore_loss "datastore-replaced:$c" "$c" "$want" "$got"
      return 1
    fi
    paused="$(docker container inspect -f '{{.State.Paused}}' "$c" 2>/dev/null)"
    if [ "$paused" = "true" ]; then
      log "datastore: container $c created by this run is paused — it would fail at the database connection; unpause it or stop it before the host starts"
      record "datastore-paused:$c" paused
      capture_datastore_loss "datastore-paused:$c" "$c" "$want" "$got"
      return 1
    fi
    running="$(docker container inspect -f '{{.State.Running}}' "$c" 2>/dev/null)"
    if [ "$running" != "true" ]; then
      log "datastore: container $c created by this run is not running (state: ${running:-unknown}) — stopping before the host starts"
      record "datastore-stopped:$c" "${running:-unknown}"
      capture_datastore_loss "datastore-stopped:$c" "$c" "$want" "$got"
      return 1
    fi
  done
  record datastore-intact=ok
  return 0
}

start_host() {
  if [ "$(http_code)" = 200 ]; then
    if host_ours; then
      log "host already answers 200 at http://127.0.0.1:$HOST_PORT$HEALTH_PATH (pid $(cat "$PID_FILE")) — reusing it"
      record health=200
      record host-pid="$(cat "$PID_FILE")"
      record host-adopted=true
      return 0
    fi
    log "port $HOST_PORT answers 200 but no live pid from this script is behind it (pid file: $(cat "$PID_FILE" 2>/dev/null || echo none); listening pid(s):$(port_holders "$HOST_PORT")) — that is another session's host; not adopting it. Set HOST_PORT to a free port."
    record health=foreign-200
    return 1
  fi
  # The preflight port check is point-in-time; the jar build can take several minutes and another
  # session may take the port inside that window. Re-check here, after the build, before starting.
  # 前置端口检查只是一次性的；jar 构建可能要好几分钟，别的会话可能在这段窗口里占走端口。构建之后、
  # 起栈之前在这里再查一次。
  if port_busy "$HOST_PORT" && ! host_ours; then
    log "port $HOST_PORT is already listening (pid(s):$(port_holders "$HOST_PORT")) and is not this script's host — set HOST_PORT to another free port (this run does not kill it)"
    record health=foreign-port
    return 1
  fi
  if pid_alive && ! pid_owned; then
    log "pid $(cat "$PID_FILE") is alive but does not look like this stack — ignoring the stale pid file"
    rm -f "$PID_FILE"
  fi
  if pid_alive; then
    log "host pid $(cat "$PID_FILE") is alive but not answering yet — waiting"
    record host-pid="$(cat "$PID_FILE")"
    record host-adopted=true
  else
    log "starting run-server.sh on port $HOST_PORT (log: $STATE/server.log)"
    PORT="$HOST_PORT" PG_HOST=127.0.0.1 PG_PORT="$GATES_PG_PORT" PG_DB="$GATES_DB" \
    PG_USER="$GATES_PG_USER" PG_PASSWORD="$GATES_PG_PASSWORD" \
    REDIS_HOST=127.0.0.1 REDIS_PORT="$GATES_REDIS_PORT" \
    KEELBASE_SKIP_RUNTIME_BYTES="$SKIP_RUNTIME_BYTES" \
      nohup bash "$HERE/run-server.sh" > "$STATE/server.log" 2>&1 &
    echo $! > "$PID_FILE"
    record host-pid="$!"
    record host-adopted=false
  fi
  local i=0 t0=$SECONDS deadline=$((SECONDS + WAIT_SECONDS))
  while :; do
    i=$((i + 1))
    if [ "$(http_code)" = 200 ]; then
      if host_ours; then
        record health=200
        record wait-seconds=$((SECONDS - t0))
        record wait-checks="$i"
        log "health 200 after $((SECONDS - t0))s (${i} checks)"
        return 0
      fi
      # Another process can take the port between the post-build check and this run's bind; a 200 with
      # no live pid from this run behind it is that process, not this host.
      # 别的进程可能在构建后检查与本轮 bind 之间占走端口；背后没有本轮活 pid 的 200 是它的，不是本宿主。
      log "port $HOST_PORT answers 200 but this run's host is not alive behind it (listening pid(s):$(port_holders "$HOST_PORT")) — not adopting it"
      record health=foreign-200
      return 1
    fi
    if ! pid_alive; then
      log "host exited before answering — last lines:"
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

run_gates() {
  local failed=0 f name rc summary
  for f in "${GATES[@]}"; do
    name="${f%.mjs}"
    log "gate: $f"
    HOST_URL="http://127.0.0.1:$HOST_PORT" PG_CONTAINER="$GATES_PG_CONTAINER" PG_DB="$GATES_DB" \
      node "$HERE/$f" > "$STATE/$name.log" 2>&1
    rc=$?
    summary="$(grep -E '^[0-9]+ ok / [0-9]+ failed$' "$STATE/$name.log" | tail -1)"
    [ -n "$summary" ] || summary="no summary line"
    record "gate:$name" "$summary exit=$rc"
    if [ "$rc" = 0 ]; then
      log "  ok   $name: $summary"
    else
      failed=$((failed + 1))
      log "  FAIL $name: $summary (exit $rc) — log: $STATE/$name.log"
    fi
  done
  return "$failed"
}

status() {
  local code pid owner="none"
  code="$(http_code)"
  pid="none"
  if [ -f "$PID_FILE" ]; then
    pid="$(cat "$PID_FILE")"
    kill -0 "$pid" 2>/dev/null && ! pid_owned && pid="$pid (not this stack)"
  fi
  if host_ours; then
    owner="this script's pid file"
  elif [ "$code" = 200 ]; then
    owner="foreign — no live pid file from this script"
  fi
  echo "health: ${code:-000} http://127.0.0.1:$HOST_PORT$HEALTH_PATH"
  echo "pid:    $pid"
  echo "owner:  $owner"
  echo "jar:    $([ -f "$JAR" ] && echo present || echo absent) ($JAR)"
  echo "state:  $STATE"
  docker ps --format '{{.Names}} {{.Status}}' 2>/dev/null | grep -E "($GATES_PG_CONTAINER|$GATES_REDIS_CONTAINER)" | sed 's/^/container: /'
  return 0
}

stop_host() { # [record-key] — `previous-host` when --rebuild replaces a host it already started
  local key="${1:-down}"
  if [ ! -f "$PID_FILE" ]; then
    log "no pid file — nothing this script started is known to be running"
    record "$key=no-pid"
    return 0
  fi
  local pid outcome=stopped
  pid="$(cat "$PID_FILE")"
  if kill -0 "$pid" 2>/dev/null; then
    if ! pid_owned; then
      log "pid $pid is alive but does not look like this stack — not killing it"
      outcome=foreign-pid
    else
      log "stopping host pid $pid"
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
  record "$key=$outcome"
  if [ "$(http_code)" = 200 ]; then
    log "note: something still answers 200 on port $HOST_PORT — it was not started by this pid file"
    record "$key=port-still-open"
  fi
}

down_datastore() {
  local c label id_file want got
  for c in "$GATES_PG_CONTAINER" "$GATES_REDIS_CONTAINER"; do
    if ! docker container inspect "$c" >/dev/null 2>&1; then
      log "container $c absent — nothing to remove"
      rm -f "$STATE/datastore-$c.id"
      continue
    fi
    id_file="$STATE/datastore-$c.id"
    if [ ! -f "$id_file" ]; then
      # No recorded id means this state did not create it: either another session's container or a
      # stack started by the older script. Either way it is not ours to delete.
      # 没有记录的 id 意味着本状态没创建它：要么是别的会话的，要么是旧脚本起的栈。两者都不该由我们删。
      log "container $c was not created by this state (no recorded id) — leaving it alone"
      continue
    fi
    want="$(cat "$id_file" 2>/dev/null)"
    got="$(docker container inspect -f '{{.Id}}' "$c" 2>/dev/null)"
    if [ -z "$want" ]; then
      log "container $c has no usable recorded id — leaving it alone"
      continue
    fi
    if [ "$want" != "$got" ]; then
      # Same name, different container: someone replaced it after this state recorded its own.
      # 同名但不同容器：本状态记录之后被别的东西替换了。
      log "container $c is not the one this state created (recorded ${want:0:12}, current ${got:0:12}) — leaving it alone"
      continue
    fi
    label="$(docker container inspect -f '{{ index .Config.Labels "keelbase.gates-datastore" }}' "$c" 2>/dev/null)"
    if [ "$label" != "1" ]; then
      log "container $c exists but was not created by bootstrap-gates-datastore.sh — leaving it alone"
      continue
    fi
    log "removing container $c"
    docker rm -f "$c" >/dev/null 2>&1 || log "could not remove $c"
    rm -f "$id_file"
  done
  record datastore-down=done
}

# The event capture lives only for this run: every exit path stops it, not just the happy one.
# 事件采集只活本轮：每条退出路径都停它，不只成功路径。
trap 'stop_datastore_events' EXIT
trap 'stop_datastore_events; exit 130' INT
trap 'stop_datastore_events; exit 143' TERM

case "$CMD" in
  -h|--help)
    sed -n '2,/^set -uo/{/^set -uo/!p}' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
    exit 0
    ;;
  up)
    header up
    preflight || exit 1
    if [ "$(http_code)" = 200 ] && [ "$REBUILD" = 0 ] && host_ours; then
      log "already up — reusing the host on port $HOST_PORT (use --rebuild to rebuild and restart)"
      record health=200
      record reuse=own
      record host-pid="$(cat "$PID_FILE")"
      record host-adopted=true
      status
    else
      if [ "$(http_code)" = 200 ] && ! host_ours; then
        log "port $HOST_PORT answers 200 but is not this script's host — refusing before touching the datastore"
        record health=foreign-200
        exit 1
      fi
      if [ "$REBUILD" = 1 ]; then stop_host previous-host; fi
      ensure_datastore || exit $?
      start_datastore_events
      build_jar || exit $?
      head_after_build
      verify_datastore_owned || exit $?
      start_host || exit $?
      stop_datastore_events
      status
    fi
    if [ "$RUN_GATES" = 1 ]; then
      if run_gates; then
        echo "PASS host-up: /app/capabilities 200 and all four gates green"
        exit 0
      fi
      echo "FAIL host-up: /app/capabilities 200 but at least one gate failed; the host is left running for inspection (stop it with: bash scripts/host-up.sh down)"
      exit 1
    fi
    echo "PASS host-up: /app/capabilities 200 (gates not run; add --gates)"
    exit 0
    ;;
  status)
    status
    ;;
  down)
    header down
    stop_host
    [ "$DATASTORE_DOWN" = 1 ] && down_datastore
    exit 0
    ;;
  *)
    echo "unknown command: $CMD (accepts up / status / down)" >&2
    exit 2
    ;;
esac
