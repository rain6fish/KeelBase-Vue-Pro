#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# 与 `.github/workflows/real-stack.yml` 的 **Run every scenario gate** 那一步同形地跑全部真栈门：
# 同名的环境变量、同一条 `scripts/run-all-scenarios.sh` 调用、同样把逐门日志与证据留在工作区里。
#
# 它**不**起容器、不灌库、不构建宿主、不起宿主——那几步在工作流里是另外的 step；本地由
# `scripts/bootstrap-gates-datastore.sh` 与 `scripts/run-server.sh` 负责。本脚本只在前置缺失时点名缺了什么。
#
# 用法：
#
#   bash scripts/bootstrap-gates-datastore.sh
#   PG_PORT=39871 PG_DB=gates REDIS_PORT=39872 PORT=48171 bash scripts/run-server.sh &
#   bash scripts/run-gates-as-ci.sh
#
# 换成另一套栈：同名变量直接传进来。默认值对着上面那套本地栈，CI 的值见工作流 `env:` 块。
#
#   PG_CONTAINER PG_DB PG_PORT PG_USER PG_PASSWORD REDIS_CONTAINER REDIS_PORT
#   HOST_URL（或 HOST_PORT）  KEELBASE_AUDIT_KEY  EVIDENCE_DIR  SCENARIO_LOG_DIR
#   MVN  MVN_REPO  MVN_OFFLINE  KEELBASE_JDK25  ACCESS_LOG  SCENARIOS_EXCLUDE
#
# 与工作流那一步的逐项对应（工作流 → 本脚本）：
#
#   env: HOST_URL / PG_CONTAINER / PG_DB / PG_USER / PG_HOST / PG_PORT / PG_PASSWORD /
#        REDIS_HOST / REDIS_PORT / ACCESS_LOG / EVIDENCE_DIR / MVN          → 同名变量
#   export KEELBASE_JDK25="$JAVA_HOME"                                    → 同名变量（未设时交给 scripts/jdk25.sh 解析）
#   export MVN_REPO="$HOME/.m2/repository"                                → 同名变量（默认同值）
#   export SCENARIO_LOG_DIR="$PWD/scenario-logs"                          → 同名变量（默认同相对路径）
#   bash scripts/run-all-scenarios.sh 2>&1 | tee gate-run.log; rc=${PIPESTATUS[0]}
#                                                                          → 同一条命令，退出码不经管道丢掉
#
# 三道真模型门：工作流在「Decide which model gates can run here」里把没有 key 的三份移出 `scripts/`。
# 本脚本不改工作区：没有 `KEY_FILE`（或它是空文件）时，把这三个名字写进 `SCENARIOS_EXCLUDE`，
# `scripts/run-all-scenarios.sh` 会把它们移出发现并逐条打印理由；有 key 时照常跑。
#
# 选项：
#
#   --repeat N        透传给 run-all-scenarios.sh（两轮逐字节比对读数）
#   --artifact-dir D  跑完把工作流 artifact 的同一组路径复制到 D（模拟上传目录，红的那次用来看证据在不在）
#   --list            只打印会传的 env、门数与排除项，不跑
#   -h, --help        本说明
#
# 退出码：`scripts/run-all-scenarios.sh` 的退出码原样传出；前置缺失 ⇒ 3；参数不合法 ⇒ 2。
#
# ---
#
# Runs every real-stack gate the same shape as `.github/workflows/real-stack.yml`'s **Run every scenario
# gate** step: the same environment variable names, the same `scripts/run-all-scenarios.sh` call, and the
# same per-gate logs and evidence left in the workspace.
#
# It does **not** start containers, seed the database, build the host, or start the host — those are other
# steps in the workflow, and locally they are `scripts/bootstrap-gates-datastore.sh` and
# `scripts/run-server.sh`. This script only names what is missing when a prerequisite is absent.
#
# Usage:
#
#   bash scripts/bootstrap-gates-datastore.sh
#   PG_PORT=39871 PG_DB=gates REDIS_PORT=39872 PORT=48171 bash scripts/run-server.sh &
#   bash scripts/run-gates-as-ci.sh
#
# Another stack: pass the same-named variables. The defaults follow the local stack above; CI's values are
# in the workflow's `env:` block.
#
#   PG_CONTAINER PG_DB PG_PORT PG_USER PG_PASSWORD REDIS_CONTAINER REDIS_PORT
#   HOST_URL (or HOST_PORT)  KEELBASE_AUDIT_KEY  EVIDENCE_DIR  SCENARIO_LOG_DIR
#   MVN  MVN_REPO  MVN_OFFLINE  KEELBASE_JDK25  ACCESS_LOG  SCENARIOS_EXCLUDE
#
# Step-by-step correspondence (workflow → this script):
#
#   env: HOST_URL / PG_CONTAINER / PG_DB / PG_USER / PG_HOST / PG_PORT / PG_PASSWORD /
#        REDIS_HOST / REDIS_PORT / ACCESS_LOG / EVIDENCE_DIR / MVN          → same-named variables
#   export KEELBASE_JDK25="$JAVA_HOME"                                    → same-named variable (unset: jdk25.sh resolves)
#   export MVN_REPO="$HOME/.m2/repository"                                → same-named variable (same default)
#   export SCENARIO_LOG_DIR="$PWD/scenario-logs"                          → same-named variable (same relative path)
#   bash scripts/run-all-scenarios.sh 2>&1 | tee gate-run.log; rc=${PIPESTATUS[0]}
#                                                                          → the same command; the real exit code survives
#
# The three real-model gates: the workflow's "Decide which model gates can run here" step moves them out of
# `scripts/` when no key is configured. This script does not mutate the checkout: without a non-empty
# `KEY_FILE` it writes their names into `SCENARIOS_EXCLUDE`, and `scripts/run-all-scenarios.sh` takes them
# out of discovery and prints the reason; with a key they run as usual.
#
# Options:
#
#   --repeat N        pass through to run-all-scenarios.sh (two rounds compared byte for byte)
#   --artifact-dir D  after the run, copy the workflow artifact's path list into D (simulate the upload dir)
#   --list            print the env, gate count and exclusions; run nothing
#   -h, --help        this text
#
# Exit status: `scripts/run-all-scenarios.sh`'s status verbatim; a missing prerequisite ⇒ 3; a bad
# argument ⇒ 2.
set -uo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/.." && pwd)"
cd "$ROOT" || exit 1

usage() { sed -n '3,14p' "$0" | sed 's/^# \{0,1\}//'; }

die() { echo "$*" >&2; exit 3; }

PASSTHRU=()
ARTIFACT_DIR=""
LIST_ONLY=0
while [ "$#" -gt 0 ]; do
  case "$1" in
    --repeat)
      [ "$#" -ge 2 ] || { echo "--repeat 需要跟一个正整数 / --repeat needs a positive integer" >&2; exit 2; }
      PASSTHRU+=("$1" "$2"); shift 2 ;;
    --repeat=*) PASSTHRU+=("$1"); shift ;;
    --artifact-dir)
      [ "$#" -ge 2 ] || { echo "--artifact-dir 需要跟一个目录 / --artifact-dir needs a directory" >&2; exit 2; }
      ARTIFACT_DIR="$2"; shift 2 ;;
    --artifact-dir=*) ARTIFACT_DIR="${1#*=}"; shift ;;
    --list) LIST_ONLY=1; PASSTHRU+=("--list"); shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "unknown argument: $1（只认 --repeat / --artifact-dir / --list / --help）" >&2
       echo "unknown argument: $1 (accepts --repeat / --artifact-dir / --list / --help only)" >&2
       exit 2 ;;
  esac
done

# Same names as the workflow's gate step. Defaults follow scripts/bootstrap-gates-datastore.sh.
PG_CONTAINER="${PG_CONTAINER:-gates-pg}"
REDIS_CONTAINER="${REDIS_CONTAINER:-gates-redis}"
PG_DB="${PG_DB:-gates}"
PG_USER="${PG_USER:-root}"
PG_PASSWORD="${PG_PASSWORD:-password}"
PG_HOST="${PG_HOST:-127.0.0.1}"
PG_PORT="${PG_PORT:-39871}"
REDIS_HOST="${REDIS_HOST:-127.0.0.1}"
REDIS_PORT="${REDIS_PORT:-39872}"
HOST_PORT="${HOST_PORT:-48171}"
HOST_URL="${HOST_URL:-http://127.0.0.1:$HOST_PORT}"
ACCESS_LOG="${ACCESS_LOG:-false}"
KEELBASE_AUDIT_KEY="${KEELBASE_AUDIT_KEY:-ci-real-stack-key}"
EVIDENCE_DIR="${EVIDENCE_DIR:-$ROOT/gate-evidence}"
SCENARIO_LOG_DIR="${SCENARIO_LOG_DIR:-$ROOT/scenario-logs}"
MVN="${MVN:-mvn}"
MVN_REPO="${MVN_REPO:-$HOME/.m2/repository}"

# Without a non-empty KEY_FILE the three real-model gates cannot pass; take them out of discovery exactly as
# the workflow's earlier step takes them out of `scripts/`.
MODEL_GATES=(run-ai1-crm-scenarios.mjs run-assistant-drawer-scenarios.mjs run-mcp-governance-scenarios.mjs)
if [ -n "${KEY_FILE:-}" ] && [ -s "${KEY_FILE}" ]; then
  MODEL_NOTE="KEY_FILE=${KEY_FILE}: the three real-model gates run"
else
  MODEL_NOTE="no non-empty KEY_FILE: the three real-model gates are excluded, as on CI without SPRING_AI_ENV"
  _model_exclude="${MODEL_GATES[*]}"
  if [ -n "${SCENARIOS_EXCLUDE:-}" ]; then
    SCENARIOS_EXCLUDE="$SCENARIOS_EXCLUDE $_model_exclude"
  else
    SCENARIOS_EXCLUDE="$_model_exclude"
  fi
  unset _model_exclude
  SCENARIOS_EXCLUDE_REASON="${SCENARIOS_EXCLUDE_REASON:-no KEY_FILE (or it is empty): the three real-model gates are out, the same as CI without SPRING_AI_ENV}"
fi

export PG_CONTAINER REDIS_CONTAINER PG_DB PG_USER PG_PASSWORD PG_HOST PG_PORT
export REDIS_HOST REDIS_PORT HOST_URL ACCESS_LOG KEELBASE_AUDIT_KEY
export EVIDENCE_DIR SCENARIO_LOG_DIR MVN MVN_REPO
export SCENARIOS_EXCLUDE SCENARIOS_EXCLUDE_REASON
[ -n "${KEELBASE_JDK25:-}" ] && export KEELBASE_JDK25
[ -n "${MVN_OFFLINE:-}" ] && export MVN_OFFLINE

echo "════════════════════════════════════════════════════════════════════"
echo " 同形于 .github/workflows/real-stack.yml · Run every scenario gate"
echo "════════════════════════════════════════════════════════════════════"
printf ' %-20s = %s\n' \
  HOST_URL "$HOST_URL" \
  PG_CONTAINER "$PG_CONTAINER" \
  PG_HOST "$PG_HOST" \
  PG_PORT "$PG_PORT" \
  PG_DB "$PG_DB" \
  PG_USER "$PG_USER" \
  PG_PASSWORD '******' \
  REDIS_CONTAINER "$REDIS_CONTAINER" \
  REDIS_HOST "$REDIS_HOST" \
  REDIS_PORT "$REDIS_PORT" \
  ACCESS_LOG "$ACCESS_LOG" \
  KEELBASE_AUDIT_KEY "$KEELBASE_AUDIT_KEY" \
  EVIDENCE_DIR "$EVIDENCE_DIR" \
  SCENARIO_LOG_DIR "$SCENARIO_LOG_DIR" \
  MVN "$MVN" \
  MVN_REPO "$MVN_REPO" \
  KEELBASE_JDK25 "${KEELBASE_JDK25:-<unset: scripts/jdk25.sh resolves one>}"
echo " $MODEL_NOTE"
echo "════════════════════════════════════════════════════════════════════"

if [ "$LIST_ONLY" = 1 ]; then
  exec bash scripts/run-all-scenarios.sh "${PASSTHRU[@]}"
fi

# ── the stack the workflow's earlier steps would have built ─────────────────────────────────────────────
command -v docker >/dev/null 2>&1 \
  || die "找不到 docker —— 本脚本要先有一套跑着的栈 / docker not found: this script needs the stack the workflow builds"
docker container inspect "$PG_CONTAINER" >/dev/null 2>&1 \
  || die "PG_CONTAINER=$PG_CONTAINER 不存在——先跑 bash scripts/bootstrap-gates-datastore.sh
PG_CONTAINER=$PG_CONTAINER does not exist — run scripts/bootstrap-gates-datastore.sh first"
docker exec "$PG_CONTAINER" pg_isready -U "$PG_USER" -d "$PG_DB" >/dev/null 2>&1 \
  || die "PostgreSQL 容器 $PG_CONTAINER 没有应答 pg_isready -U $PG_USER -d $PG_DB
PostgreSQL container $PG_CONTAINER does not answer pg_isready -U $PG_USER -d $PG_DB"
if docker container inspect "$REDIS_CONTAINER" >/dev/null 2>&1; then
  [ "$(docker exec "$REDIS_CONTAINER" redis-cli ping 2>/dev/null)" = "PONG" ] \
    || die "Redis 容器 $REDIS_CONTAINER 没有应答 PONG / Redis container $REDIS_CONTAINER does not answer PONG"
fi
HOST_CODE="$(curl -s -o /dev/null -w '%{http_code}' "$HOST_URL/app/capabilities" || true)"
[ "$HOST_CODE" = "200" ] \
  || die "宿主没有在 $HOST_URL 应答 /app/capabilities（HTTP ${HOST_CODE:-none}）——先按 KEELBASE-DEV.md 起宿主
the host did not answer /app/capabilities at $HOST_URL (HTTP ${HOST_CODE:-none}) — start it as KEELBASE-DEV.md says"

mkdir -p "$EVIDENCE_DIR" "$SCENARIO_LOG_DIR" \
  || die "建不出证据/日志目录：$EVIDENCE_DIR / $SCENARIO_LOG_DIR"

GATE_RUN_LOG="$ROOT/gate-run.log"

# Mirror the step: its shell has `-e`, so `set +e` is what lets the real exit code be recorded.
# 同形于那一步：壳带 `-e`，故 `set +e` 只为让真实退出码被记下来。
set +e
bash scripts/run-all-scenarios.sh "${PASSTHRU[@]}" 2>&1 | tee "$GATE_RUN_LOG"
rc=${PIPESTATUS[0]}
set -e
echo "run-all-scenarios.sh exited $rc"

if [ -d "$EVIDENCE_DIR" ]; then
  echo "证据目录 / evidence directory: $EVIDENCE_DIR"
  find "$EVIDENCE_DIR" -maxdepth 2 -type f 2>/dev/null | sed 's/^/  /' || true
fi
echo "逐门日志 / per-gate logs: $SCENARIO_LOG_DIR"
echo "控制台日志 / console log: $GATE_RUN_LOG"

copy_artifacts() {
  local dest="$1" p name src
  mkdir -p "$dest" || { echo "建不出 $dest / cannot create $dest" >&2; return 1; }
  echo
  echo "== 模拟 artifact：与工作流 Upload the readings 同一组路径 =="
  echo "== simulated artifact: the same path list as the workflow's Upload the readings =="
  for p in host.log seed.log build.log gate-run.log jar-runtime.txt ci-skip-notices.txt; do
    if [ -e "$p" ]; then
      mkdir -p "$dest/$(dirname "$p")"
      cp -a "$p" "$dest/$p"
      echo "  + $p"
    else
      echo "  - $p（本次没有产生 / not produced by this run）"
    fi
  done
  for pair in "scenario-logs:$SCENARIO_LOG_DIR" "gate-evidence:$EVIDENCE_DIR"; do
    name="${pair%%:*}"
    src="${pair#*:}"
    if [ -d "$src" ] && [ -n "$(ls -A "$src" 2>/dev/null)" ]; then
      mkdir -p "$dest/$name"
      cp -a "$src/." "$dest/$name/"
      echo "  + $name/（来自 / from $src）"
    else
      echo "  - $name/（$src 是空的或不存在 / empty or absent）"
    fi
  done
}

if [ -n "$ARTIFACT_DIR" ]; then
  copy_artifacts "$ARTIFACT_DIR"
fi

exit "$rc"
