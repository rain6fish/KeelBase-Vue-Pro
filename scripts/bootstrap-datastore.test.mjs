#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Keeper for the readiness line of `scripts/bootstrap-datastore.sh`. The loop counts probes, but on a
// loaded machine one `docker exec` costs about 2 s, so two probes 4 s apart used to print "ready after
// 2s". This test runs the script against a fake Docker that makes the first probe fail after 2 s and the
// second succeed after 2 s, and pins the line to wall-clock seconds plus the probe count.
//
// `scripts/bootstrap-datastore.sh` 就绪行的看门测试。循环数的是探针轮次，而负载下一次 `docker exec`
// 约 2 秒，故两次相隔 4 秒的探针会打印「ready after 2s」。本测试对着一套假 Docker 跑该脚本：第一次探针
// 2 秒后失败、第二次 2 秒后成功，断言该行报的是挂钟秒数加探针轮次。
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { delimiter, dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const HERE = dirname(fileURLToPath(import.meta.url))
const SCRIPT = join(HERE, 'bootstrap-datastore.sh')

const FAKE_DOCKER = `#!/usr/bin/env bash
set -u
STATE="\${FAKE_DOCKER_STATE:?}"
cmd="\${1:-}"; shift || true
case "$cmd" in
  compose) exit 0 ;;
  exec)
    while [ $# -gt 0 ]; do
      case "$1" in
        -i|-t) shift ;;
        -e) shift 2 ;;
        *) break ;;
      esac
    done
    name="\${1:-}"; shift || true
    if [ "\${1:-}" = "pg_isready" ]; then
      [ "\${FAKE_PG_PROBE_SECONDS:-0}" != 0 ] && sleep "\$FAKE_PG_PROBE_SECONDS"
      n=0; [ -f "$STATE/pg-probes" ] && n="\$(cat "$STATE/pg-probes")"
      n=\$((n + 1)); printf '%s\\n' "\$n" > "$STATE/pg-probes"
      [ "\$n" -le "\${FAKE_PG_FAIL_PROBES:-0}" ] && exit 1
      exit 0
    fi
    case "$*" in
      *"select 'vector '"*) echo "vector 0.7.0" ;;
      *"count(*) from information_schema.tables"*) echo 212 ;;
    esac
    exit 0 ;;
  *) exit 0 ;;
esac
`

// The budget has to cover process starts, not just the two seconds of fake probe sleep. This script
// starts a fresh process for every `docker exec` and every psql call, and on a Windows/Git Bash host one
// start costs about 4.4 s (measured 2027-01-02: three `bash -c 'exit 0'` took 13.16 s). Two probes plus
// the extension, version and table-count calls come to roughly 70-100 s here, so the previous 60 s cap
// killed the child mid-run (`status: null`) instead of failing an assertion — a red gate that said
// nothing about the script. Three minutes leaves room for a loaded machine and still catches a real hang.
// 预算要覆盖的是**进程启动**，不只是两次假探测的 2 秒睡眠：这个脚本每次 `docker exec`、每次 psql 调用
// 都起一个新进程，而 Windows/Git Bash 上一次启动约 4.4 秒（2027-01-02 实测：3 个 `bash -c 'exit 0'`
// 用了 13.16 秒）。两次探测加上扩展、版本、表数三次调用，本机约 70–100 秒；原先 60 秒的上限会把子进程
// 直接杀掉（`status: null`），而不是让断言失败 —— 那样的红没有说明脚本的任何问题。三分钟给忙碌的机器
// 留出余量，同时仍能盖住真正的挂死。
const BOOTSTRAP_SPAN_BUDGET_MS = 180000

test('the readiness line reports elapsed seconds, not the probe count', () => {
  const tmp = mkdtempSync(join(tmpdir(), 'bootstrap-datastore-'))
  const bin = join(tmp, 'bin')
  const state = join(tmp, 'state')
  mkdirSync(bin, { recursive: true })
  mkdirSync(state, { recursive: true })
  writeFileSync(join(bin, 'docker'), FAKE_DOCKER, { mode: 0o755 })
  try {
    const result = spawnSync('bash', [SCRIPT], {
      encoding: 'utf8',
      timeout: BOOTSTRAP_SPAN_BUDGET_MS,
      env: {
        ...process.env,
        PATH: `${bin}${delimiter}${process.env.PATH}`,
        FAKE_DOCKER_STATE: state,
        FAKE_PG_PROBE_SECONDS: '2',
        FAKE_PG_FAIL_PROBES: '1',
      },
    })
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 0, `bootstrap-datastore.sh exited ${result.status}:\n${output}`)
    const line = output.match(/ready after (\d+)s \((\d+) probes\)/)
    assert.ok(line, `no elapsed-time line with a probe count:\n${output}`)
    assert.equal(Number(line[2]), 2, `expected 2 probes, got ${line[2]}:\n${output}`)
    assert.ok(Number(line[1]) >= 4, `elapsed ${line[1]}s does not reflect ~2 s per probe:\n${output}`)
  } finally {
    rmSync(tmp, { recursive: true, force: true })
  }
})
