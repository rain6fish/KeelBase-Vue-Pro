#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# A lease over the shared datastore stack.
#
# Ports and container names are not enough. `dev-up.sh down --datastore` stops containers another
# session may be using, and whoever does that holds no port — so nothing that watches ports can see
# it coming. What can is a lease: one holder at a time, named, with a witness that decides whether
# the holder is still alive.
#
#   bash scripts/stack-lease.sh acquire [--witness=<pid>] [--witness-file=<path>]
#   bash scripts/stack-lease.sh release [--force]
#   bash scripts/stack-lease.sh guard
#   bash scripts/stack-lease.sh status
#
# Exit codes: 0 ok, 75 the lease is held by a live holder, 1 usage or a release that is not yours.
#
# The witness is the stack's own pid file (`$STATE/server.pid`), not the pid of whoever acquired:
# `dev-up.sh up` exits once the server is started, so its pid would make the lease stale the moment
# it returns. The witness file outlives that invocation and disappears when the stack goes down.
#
# 共享数据存储栈的租约。
#
# 端口与容器名不够用。`dev-up.sh down --datastore` 会把别的会话正在用的容器停掉，而这么做的人**不占端口**，
# 所以任何盯着端口的机制都看不见他。看得见的是租约：同一时刻只有一个持有者、写清是谁、并且用一个见证者
# 判断持有者是否还活着。
#
# 见证者是栈自己的 pid 文件（`$STATE/server.pid`），不是获取租约那个进程的 pid：`dev-up.sh up` 起完宿主
# 就退出，用它自己的 pid 会让租约在返回的那一刻就变成陈旧。见证文件比那次调用活得久，栈停掉时它才消失。
#
# 退出码：0 正常、75 租约被活着的持有者占着、1 用法错误或释放的不是自己的。
#
# Note on how the owner file is read: by shell builtins only, in one pass. An earlier version piped
# `sed` into `head` per field, and on this machine that pipeline intermittently blocked — the lease
# check ran four of them per call and hung on the fourth. Reading the file once removes the
# subprocesses, and with them the failure mode.
#
# 关于怎么读持有者文件：只用 shell 内建、一次读完。早先的版本每个字段都开一条 `sed | head` 管道，
# 而在这台机器上那条管道会间歇性地卡住——一次租约检查要开四条，卡在第四条上。改成一次读完，
# 既没有子进程，也就没有这个失败模式。
set -uo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/.." && pwd)"

# Outside the checkout on purpose: the datastore is shared across checkouts, so a lease inside one of
# them would guard nothing. Same shape as the family's other cross-session locks.
# 刻意放在检出之外：数据存储是跨检出的共享资源，放在某个检出里的租约什么也守不住。与本家族其它跨会话锁同形。
LEASE_DIR="${KEELBASE_STACK_LEASE:-/d/Rain6fish/.stack-lease}"
OWNER_FILE="$LEASE_DIR/owner"

CMD="${1:-status}"
[ $# -gt 0 ] && shift || true

WITNESS_FILE=""
WITNESS_PID=""
FORCE=0
for arg in "$@"; do
  case "$arg" in
    --force) FORCE=1 ;;
    --witness=*) WITNESS_PID="${arg#--witness=}" ;;
    --witness-file=*) WITNESS_FILE="${arg#--witness-file=}" ;;
    *) echo "unknown argument: $arg" >&2; exit 1 ;;
  esac
done

L_CHECKOUT=""; L_STARTED=""; L_WPID=""; L_WFILE=""; L_CMD=""

load_owner() {
  L_CHECKOUT=""; L_STARTED=""; L_WPID=""; L_WFILE=""; L_CMD=""
  [ -r "$OWNER_FILE" ] || return 1
  local k v line
  while IFS= read -r line || [ -n "$line" ]; do
    k="${line%%=*}"
    v="${line#*=}"
    case "$k" in
      checkout) L_CHECKOUT="$v" ;;
      started) L_STARTED="$v" ;;
      witness_pid) L_WPID="$v" ;;
      witness_file) L_WFILE="$v" ;;
      cmd) L_CMD="$v" ;;
    esac
  done < "$OWNER_FILE"
  return 0
}

# A witness pid that can no longer be signalled is a dead holder. An unreadable witness file means
# the stack it names was never started or is already gone — also dead, for our purpose.
# 叫不应的见证进程就是死持有者。见证文件读不出来，说明它所指的那套栈没起过或已经没了 —— 对我们而言同样是死。
witness_alive() { # <witness-file> <witness-pid>
  local file="$1" pid="$2" fpid=""
  if [ -n "$file" ] && [ -r "$file" ]; then
    IFS= read -r fpid < "$file" || true
  fi
  if [ -n "$fpid" ] && kill -0 "$fpid" 2>/dev/null; then return 0; fi
  if [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null; then return 0; fi
  return 1
}

holder_alive() {
  witness_alive "$L_WFILE" "$L_WPID"
}

describe_holder() {
  # When the witness is a file, its pid is the useful number — resolve it for the reader.
  # 见证者给的是文件时，对读者有用的是里面那个 pid —— 读出来给他看。
  local shown="$L_WPID"
  if [ -z "$shown" ] && [ -n "$L_WFILE" ] && [ -r "$L_WFILE" ]; then
    IFS= read -r shown < "$L_WFILE" || true
  fi
  printf 'held by checkout=%s pid=%s witness=%s since=%s\n' \
    "${L_CHECKOUT:-?}" "${shown:-?}" "${L_WFILE:-none}" "${L_STARTED:-?}"
}

take() {
  mkdir -p "$LEASE_DIR" 2>/dev/null || true
  {
    printf 'checkout=%s\n' "$ROOT"
    printf 'started=%s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)"
    printf 'witness_pid=%s\n' "$WITNESS_PID"
    printf 'witness_file=%s\n' "$WITNESS_FILE"
    printf 'cmd=%s %s\n' "${0##*/}" "$CMD"
  } > "$OWNER_FILE" || { echo "cannot write $OWNER_FILE" >&2; exit 1; }
}

drop() {
  # Remove the one known file, then the directory: no recursive delete, so the nightly guard and the
  # deletions register both stay quiet about this script.
  # 只删那一个已知文件再删目录：不做递归删除，夜间守卫与删除登记闸都不会因此报警。
  rm -f "$OWNER_FILE" 2>/dev/null || true
  rmdir "$LEASE_DIR" 2>/dev/null || true
}

case "$CMD" in
  acquire)
    if load_owner; then
      if holder_alive; then
        echo "stack lease is held — refusing." >&2
        describe_holder >&2
        exit 75
      fi
      echo "taking over a stale lease: $(describe_holder)" >&2
      drop
    fi
    take
    load_owner
    echo "stack lease acquired: $(describe_holder)"
    ;;

  release)
    if ! load_owner; then
      echo "no lease to release"
      exit 0
    fi
    if [ "$FORCE" != 1 ] && [ "$L_CHECKOUT" != "$ROOT" ]; then
      echo "refusing to release someone else's lease — $(describe_holder)" >&2
      exit 1
    fi
    drop
    echo "stack lease released"
    ;;

  guard)
    if load_owner && holder_alive; then
      echo "refusing: the shared datastore is in use — $(describe_holder)" >&2
      exit 75
    fi
    echo "no live holder; proceeding"
    ;;

  status)
    if load_owner; then
      describe_holder
      if holder_alive; then echo "state=alive"; else echo "state=stale"; fi
    else
      echo "free"
    fi
    ;;

  *)
    echo "unknown command: $CMD (expected acquire, release, guard, status)" >&2
    exit 1
    ;;
esac
