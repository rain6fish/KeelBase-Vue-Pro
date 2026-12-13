#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Keeper for the inputs of `scripts/host-up.sh`. The wrapper and `bootstrap-gates-datastore.sh` name
// the same inputs differently, and a caller who copies the bootstrap names used to get a silent run on
// the default ports/containers — exactly the failure a non-author replay hit on 2026-12-09. These
// tests pin the two halves that need no Docker: `--help` names the wrapper's inputs, and every
// bootstrap-only name is rejected with the variable to use instead.
//
// `scripts/host-up.sh` 输入名的看门测试。包装器与 `bootstrap-gates-datastore.sh` 对同一组输入用了不同的
// 名字，照抄 bootstrap 名字的调用过去会静默跑在默认端口/容器上 —— 这正是 2026-12-09 非作者复读撞上的失败。
// 这里钉住两件不需要 Docker 的事：`--help` 列出包装器的输入名；每个只在 bootstrap 里用的名字都会被拒绝，
// 并指出该改用哪个变量。
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { spawn, spawnSync } from 'node:child_process'
import { createServer } from 'node:http'
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { delimiter, dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const HERE = dirname(fileURLToPath(import.meta.url))
const WRAPPER = join(HERE, 'host-up.sh')
const STATE = join(process.env.TEMP ?? '/tmp', 'host-up-test-state')

// A caller that exported the stack env (`PG_CONTAINER`, `PG_DB`, …) must not decide this test: the
// wrapper rejects those bootstrap-only names, so they are stripped unless the test passes them on
// purpose (the rejection test does).
// 调用方如果导出了栈变量（`PG_CONTAINER`、`PG_DB`…），不该由它们决定本测试：包装器会拒绝这些只在
// bootstrap 里用的名字，故除测试有意传入（拒绝那条会传）外，一律剥掉。
const BOOTSTRAP_ONLY = ['PG_CONTAINER', 'REDIS_CONTAINER', 'PG_DB', 'PG_PORT', 'REDIS_PORT']

const childEnv = (overrides = {}) => {
  const env = { ...process.env, HOST_UP_STATE: STATE, ...overrides }
  for (const name of BOOTSTRAP_ONLY) {
    if (!(name in overrides)) delete env[name]
  }
  return env
}

const run = (env, ...args) =>
  spawnSync('bash', [WRAPPER, ...args], {
    cwd: HERE,
    encoding: 'utf8',
    env: childEnv(env),
  })

const runAsync = (env, ...args) =>
  new Promise((resolve) => {
    const child = spawn('bash', [WRAPPER, ...args], {
      cwd: HERE,
      env: childEnv(env),
    })
    let output = ''
    child.stdout.on('data', (chunk) => { output += chunk })
    child.stderr.on('data', (chunk) => { output += chunk })
    child.on('close', (status) => resolve({ status, output }))
  })

test('--help names the wrapper inputs and the foreign-200 rule', () => {
  const result = run({}, '--help')
  const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
  assert.equal(result.status, 0, `--help exited ${result.status}:\n${output}`)
  for (const name of ['GATES_PG_CONTAINER', 'GATES_REDIS_CONTAINER', 'GATES_DB', 'WAIT_SECONDS']) {
    assert.match(output, new RegExp(name), `--help does not mention ${name}`)
  }
  assert.match(output, /foreign host's 200 stops the run/, '--help does not state the foreign-200 rule')
})

test('bootstrap-only names are rejected with the wrapper name to use', () => {
  const mapping = {
    PG_CONTAINER: 'GATES_PG_CONTAINER',
    REDIS_CONTAINER: 'GATES_REDIS_CONTAINER',
    PG_DB: 'GATES_DB',
    PG_PORT: 'GATES_PG_PORT',
    REDIS_PORT: 'GATES_REDIS_PORT',
  }
  for (const [oldName, newName] of Object.entries(mapping)) {
    const result = run({ [oldName]: 'from-bootstrap' }, 'status')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 2, `${oldName} was not rejected (exit ${result.status}):\n${output}`)
    assert.match(output, new RegExp(newName), `${oldName} rejection does not name ${newName}`)
  }
})

test('a 200 without this script\'s pid file is reported as foreign, never as ours', async () => {
  const server = createServer((_req, res) => { res.writeHead(200); res.end('{}') })
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve))
  const { port } = server.address()
  // The gates runner exports the stack env; this run must not inherit it. / 全门入口会导出栈环境，本次不得继承。
  const saved = Object.fromEntries(BOOTSTRAP_ONLY.map((name) => [name, process.env[name]]))
  for (const name of BOOTSTRAP_ONLY) process.env[name] = 'from-ambient-stack'
  try {
    const result = await runAsync({ HOST_PORT: String(port) }, 'status')
    assert.equal(result.status, 0, `status exited ${result.status}:\n${result.output}`)
    assert.match(result.output, /health: 200/, 'the 200 on the port was not seen')
    assert.match(result.output, /owner:\s+foreign/, 'a foreign 200 was not labelled foreign')
  } finally {
    for (const [name, value] of Object.entries(saved)) {
      if (value === undefined) delete process.env[name]
      else process.env[name] = value
    }
    server.close()
  }
})

const writeExecutable = (path, body) => writeFileSync(path, body, { mode: 0o755 })

// The capture records MSYS pids, which Node's own `process.kill` cannot address on Windows; a fresh
// bash sees the same pid table, so liveness is asked there.
// 采集记下的是 MSYS pid，Node 的 `process.kill` 在 Windows 上认不了；新起的 bash 看的是同一张 pid 表，
// 故在那里问存活。
const pidAlive = (pid) =>
  spawnSync('bash', ['-c', `kill -0 ${Number(pid)} 2>/dev/null`]).status === 0

const heartbeat = (path) => (existsSync(path) ? readFileSync(path, 'utf8').split('\n').length - 1 : 0)

const pause = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

// The real-client smoke is opt-in: it needs an answering daemon and touches the real Docker CLI. When
// HOST_UP_REAL_DOCKER=1 is not set (or the daemon is down) the test is skipped, not failed.
// 真实客户端冒烟是自愿开启的：它需要可应答的 daemon，并用真实 Docker CLI。未设 HOST_UP_REAL_DOCKER=1
// （或 daemon 不在）时该用例跳过，而不是失败。
const realDockerClient = process.env.HOST_UP_REAL_DOCKER === '1'
  ? spawnSync('bash', ['-c', 'docker info >/dev/null 2>&1 && command -v docker'], { encoding: 'utf8' }).stdout.trim()
  : ''

// The client's argv shows only in the native process's command line on Windows; on POSIX the process table
// carries it. Both are asked for this test's unique container name, so other sessions' captures never count.
// 客户端的参数在 Windows 上只出现在原生进程的命令行里；POSIX 上进程表里就有。两边都按本测试唯一的容器名
// 来问，故别的会话的采集不会被算进来。
const captureProcesses = (marker) => {
  if (process.platform === 'win32') {
    const r = spawnSync('powershell', ['-NoProfile', '-Command',
      `Get-CimInstance Win32_Process -Filter "Name='docker.exe'" | Where-Object { $_.CommandLine -like '*${marker}*' } | ForEach-Object { $_.ProcessId }`],
      { encoding: 'utf8' })
    return (r.stdout ?? '').split(/\s+/).filter(Boolean)
  }
  const r = spawnSync('bash', ['-c', `ps -eo pid=,args= | awk -v m='${marker}' 'index($0, m) && $0 ~ /docker/ { print }'`], { encoding: 'utf8' })
  return (r.stdout ?? '').trim() ? [r.stdout.trim()] : []
}

// A fake Docker answers every call `host-up.sh` and `bootstrap-gates-datastore.sh` make while keeping
// container state in files. `lost` is the phase switch: once the (fake) Maven build touches it, every
// container is gone — exactly the 2026-12-10 shared-machine case. The fake Maven creates the jar and
// flips that switch, so the run reaches the guard after a successful datastore and build.
// 一个假 Docker 应答 host-up.sh 与 bootstrap-gates-datastore.sh 的全部调用，用文件保存容器状态。
// `lost` 是阶段开关：假 Maven 一碰它，所有容器就算消失 —— 正是 2026-12-10 共享机器上那种情形。
// 假 Maven 会造出 jar 并翻转该开关，故本次运行在数据存储与构建都成功之后才走到保护检查。
const FAKE_DOCKER = `#!/usr/bin/env bash
set -u
STATE="\${FAKE_DOCKER_STATE:?}"
cmd="\${1:-}"; shift || true
case "$cmd" in
  info)
    # A daemon that stopped answering fails here, which is how the wrapper tells an outage apart from a
    # container that is really gone; the message is what the loss scene must keep.
    # daemon 掉线时这里失败；包装器据此把「掉线」与「容器真消失」分开，这条错误信息要留在现场里。
    if [ -f "$STATE/daemon-down" ]; then
      echo "Cannot connect to the Docker daemon at unix:///var/run/docker.sock. Is the docker daemon running?" >&2
      exit 1
    fi
    exit 0 ;;
  ps)
    if [ -f "$STATE/daemon-down" ]; then
      echo "Cannot connect to the Docker daemon at unix:///var/run/docker.sock. Is the docker daemon running?" >&2
      exit 1
    fi
    exit 0 ;;
  run)
    name=""
    while [ $# -gt 0 ]; do
      case "$1" in
        --name) name="$2"; shift 2 ;;
        *) shift ;;
      esac
    done
    [ -n "$name" ] || exit 1
    printf 'fake-id-%s\\n' "$name" > "$STATE/$name.id"
    exit 0 ;;
  start)
    printf 'fake-id-%s\\n' "$1" > "$STATE/$1.id"
    exit 0 ;;
  rm)
    name="\${@: -1}"
    rm -f "$STATE/$name.id"
    exit 0 ;;
  exec)
    while [ $# -gt 0 ]; do
      case "$1" in
        -i|-t) shift ;;
        -e) shift 2 ;;
        *) break ;;
      esac
    done
    name="\${1:-}"; shift || true
    if [ -f "$STATE/lost" ] || [ ! -f "$STATE/$name.id" ]; then exit 1; fi
    case "$*" in
      *pg_isready*)
        # A loaded machine spends about 2 s inside one \`docker exec\`. The test can ask for that cost and
        # for the first probes to fail, so the probe count and the elapsed time come out different.
        # 负载下一次 \`docker exec\` 约 2 秒。测试可要求这份耗时并让前几次探针失败，使轮次与实际耗时不同。
        [ "\${FAKE_PG_PROBE_SECONDS:-0}" != 0 ] && sleep "\$FAKE_PG_PROBE_SECONDS"
        n=0; [ -f "$STATE/pg-probes" ] && n="\$(cat "$STATE/pg-probes")"
        n=\$((n + 1)); printf '%s\\n' "\$n" > "$STATE/pg-probes"
        [ "\$n" -le "\${FAKE_PG_FAIL_PROBES:-0}" ] && exit 1
        exit 0 ;;
    esac
    case "$name" in
      *redis*)
        if [ "\${1:-}" = "redis-cli" ]; then
          # Same shape as the PostgreSQL probe: optional per-probe cost and failures, so the probe count
          # and the elapsed time can differ.
          # 与 PostgreSQL 探针同形：可选的每次耗时与失败次数，使轮次与实际耗时不相等。
          [ "\${FAKE_REDIS_PROBE_SECONDS:-0}" != 0 ] && sleep "\$FAKE_REDIS_PROBE_SECONDS"
          n=0; [ -f "$STATE/redis-probes" ] && n="\$(cat "$STATE/redis-probes")"
          n=\$((n + 1)); printf '%s\\n' "\$n" > "$STATE/redis-probes"
          [ "\$n" -le "\${FAKE_REDIS_FAIL_PROBES:-0}" ] && exit 1
          echo PONG; exit 0
        fi ;;
    esac
    if [ "\${1:-}" = "psql" ]; then
      case "$*" in
        *"pg_database where datname"*) echo 1 ;;
        *extversion*) echo "vector 0.7.0" ;;
        *information_schema.tables*) echo 212 ;;
        *infra_file_config*) echo "master id = 1" ;;
      esac
      exit 0
    fi
    exit 0 ;;
  events)
    # A stream, not a one-shot tail: record the pid, emit the destroy this run must capture, then block
    # until host-up stops us (TERM/INT) or the test ends. The child is the writer, mirroring Docker
    # Desktop's launcher on Windows, where \`docker\` is a shell script that runs \`docker.exe\` as a child
    # without \`exec\` — the process the 2026-12-12 run leaked. The heartbeat keeps a surviving child visible
    # after the run, and FAKE_EVENTS_IGNORE_TERM makes the graceful attempt fail so the forced stop is used.
    # FAKE_REAL_DOCKER hands this command to the real client, which then owns the same launcher/child tree.
    # 流式而非一次性尾部：记下 pid，发出本轮必须采集到的 destroy，然后阻塞到 host-up 停掉我们（TERM/INT）
    # 或测试结束。子进程才是写者，对应 Windows 上 Docker Desktop 的启动脚本（\`docker\` 是不用 \`exec\` 的
    # shell 脚本，\`docker.exe\` 是它的子进程）—— 2026-12-12 泄漏的正是它。心跳让运行后仍存活的子进程可见；
    # FAKE_EVENTS_IGNORE_TERM 让优雅停止失败，从而走强制终止。FAKE_REAL_DOCKER 把这条命令交给真实客户端，
    # 由它产生同样的启动脚本/子进程树。停止时写 events-stopped 标记，证明信号确实送到。
    echo "$$" > "$STATE/events.pid"
    if [ -n "\${FAKE_REAL_DOCKER:-}" ]; then exec "\$FAKE_REAL_DOCKER" "\$@"; fi
    (
      printf '2026-12-10T00:00:00.000000000Z container destroy w21t-pg fake-id-w21t-pg'
      # Docker's CLI can leave NUL padding in the capture file; FAKE_EVENTS_NUL=1 reproduces that so the
      # scene can be checked for staying text.
      # Docker CLI 可能在采集文件里留下 NUL 填充；FAKE_EVENTS_NUL=1 复现它，用于核对现场仍是文本。
      [ "\${FAKE_EVENTS_NUL:-0}" = 1 ] && printf '\\0\\0\\0'
      printf '\\n'
      # An action can carry its own arguments (\`exec_create: …\`), which pushes the name right of the
      # fourth field; the per-container excerpt must still attribute it.
      # 动作可能自带参数（\`exec_create: …\`），会把名称挤到第 4 字段之后；按容器摘录仍须能归到它。
      echo "2026-12-10T00:00:01.000000000Z container exec_create: pg_isready -h 127.0.0.1 w21t-pg fake-id-w21t-pg"
      while :; do echo tick >> "$STATE/events-child.ticks"; sleep 0.1; done
    ) &
    echo "$!" > "$STATE/events-child.pid"
    trap 'printf "%s\\n" stopped > "$STATE/events-stopped"; [ "\${FAKE_EVENTS_IGNORE_TERM:-0}" = 1 ] || exit 0' TERM INT
    while :; do sleep 0.2; done ;;
  container)
    sub="\${1:-}"; shift || true
    [ "$sub" = "inspect" ] || exit 1
    if [ -f "$STATE/daemon-down" ]; then
      echo "Cannot connect to the Docker daemon at unix:///var/run/docker.sock. Is the docker daemon running?" >&2
      exit 1
    fi
    fmt=""; name=""
    while [ $# -gt 0 ]; do
      case "$1" in
        -f) fmt="$2"; shift 2 ;;
        *) name="$1"; shift ;;
      esac
    done
    if [ -f "$STATE/lost" ] || [ ! -f "$STATE/$name.id" ]; then exit 1; fi
    case "$fmt" in
      *".Id"*) cat "$STATE/$name.id" ;;
      *".Created"*) echo "2026-12-10T00:00:00Z" ;;
      *".State.Running"*) if [ -f "$STATE/$name.running" ]; then cat "$STATE/$name.running"; else echo true; fi ;;
      *".State.Paused"*) if [ -f "$STATE/$name.paused" ]; then cat "$STATE/$name.paused"; else echo false; fi ;;
      *Labels*) echo 1 ;;
      *) : ;;
    esac
    exit 0 ;;
  *) exit 0 ;;
esac
`

// Build a fake stack on PATH: Docker with file-backed container state, a JDK stub, and a Maven stub that
// writes the jar and flips the `lost` switch, so the gap opens after a successful datastore and build.
// `loseOnBuild: false` keeps the containers alive past the build (for paused/daemon cases), and
// `daemonDownOnBuild: true` makes the stub stop the (fake) daemon instead of deleting containers.
// 在 PATH 上搭一套假栈：用文件保存容器状态的 Docker、JDK 桩，以及会造出 jar 并翻转 `lost` 开关的 Maven 桩，
// 让缺口在数据存储与构建都成功之后才出现。`loseOnBuild: false` 让容器活过构建（用于暂停/daemon 用例），
// `daemonDownOnBuild: true` 让桩停掉（假的）daemon，而不是删容器。
const fakeStack = (t, { loseOnBuild = true, daemonDownOnBuild = false, buildSeconds = 0 } = {}) => {
  const root = join(HERE, '..')
  const jar = join(root, 'yudao-server', 'target', 'yudao-server.jar')
  if (existsSync(jar)) {
    t.skip('a real jar is present; this test builds its own')
    return null
  }
  const tmp = mkdtempSync(join(tmpdir(), 'host-up-guard-'))
  const fakeBin = join(tmp, 'bin')
  const dockerState = join(tmp, 'docker-state')
  const state = join(tmp, 'state')
  const jdk = join(tmp, 'jdk25')
  mkdirSync(fakeBin, { recursive: true })
  mkdirSync(dockerState, { recursive: true })
  mkdirSync(state, { recursive: true })
  mkdirSync(join(jdk, 'bin'), { recursive: true })
  writeExecutable(join(jdk, 'bin', 'java'),
    '#!/usr/bin/env bash\nif [ "${1:-}" = "-version" ]; then echo \'openjdk version "25.0.1" 2025-10-21\' >&2; fi\nexit 0\n')
  writeExecutable(join(fakeBin, 'docker'), FAKE_DOCKER)
  writeExecutable(join(fakeBin, 'node'), '#!/usr/bin/env bash\nexit 0\n')
  writeExecutable(join(fakeBin, 'netstat'), '#!/usr/bin/env bash\nexit 0\n')
  writeExecutable(join(fakeBin, 'mvn'), `#!/usr/bin/env bash
set -e
${buildSeconds > 0 ? `sleep ${buildSeconds}` : ':'}
mkdir -p "$FAKE_REPO/yudao-server/target"
printf 'fake jar\\n' > "$FAKE_REPO/yudao-server/target/yudao-server.jar"
${loseOnBuild ? ': > "$FAKE_DOCKER_STATE/lost"' : ':'}
${daemonDownOnBuild ? ': > "$FAKE_DOCKER_STATE/daemon-down"' : ':'}
`)
  return {
    root,
    jar,
    state,
    dockerState,
    env: {
      PATH: `${fakeBin}${delimiter}${process.env.PATH}`,
      KEELBASE_JDK25: jdk,
      FAKE_DOCKER_STATE: dockerState,
      FAKE_REPO: root,
      HOST_UP_STATE: state,
      HOST_PORT: '1',
      GATES_PG_CONTAINER: 'w21t-pg',
      GATES_REDIS_CONTAINER: 'w21t-redis',
      GATES_DB: 'w21t',
    },
    cleanup() {
      rmSync(tmp, { recursive: true, force: true })
      rmSync(jar, { force: true })
    },
  }
}

test('a container that vanished during the build stops the run before the host starts', (t) => {
  const stack = fakeStack(t)
  if (!stack) return
  try {
    const result = run(stack.env, 'up')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 1, `up exited ${result.status}:\n${output}`)
    assert.match(output, /container w21t-pg created by this run is gone/, 'the vanished container was not named')
    const readings = readFileSync(join(stack.state, 'readings.txt'), 'utf8')
    assert.match(readings, /datastore-gone:w21t-pg=fake-id-w21t/, `readings do not record the loss:\n${readings}`)
    assert.equal(existsSync(join(stack.state, 'server.pid')), false, 'a host was started despite the missing container')
  } finally {
    stack.cleanup()
  }
})

test('a container lost during the build leaves a fixed-name loss scene for attribution', (t) => {
  const stack = fakeStack(t)
  if (!stack) return
  try {
    const result = run(stack.env, 'up')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 1, `up exited ${result.status}:\n${output}`)
    const evidence = join(stack.state, 'datastore-loss.txt')
    assert.equal(existsSync(evidence), true, `no loss scene at ${evidence}:\n${output}`)
    const scene = readFileSync(evidence, 'utf8')
    assert.match(scene, /^== datastore loss evidence ==/m, 'the scene has no header')
    assert.match(scene, /^detected-utc: \d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z$/m, 'UTC detection time missing')
    assert.match(scene, /^detected-local: \d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2} [+-]\d{4}$/m, 'local detection time missing')
    assert.match(scene, /^reason: datastore-gone:w21t-pg$/m, 'the reason is not recorded')
    assert.match(scene, /^container: w21t-pg$/m, 'the lost container is not named')
    assert.match(scene, /^recorded-id: fake-id-w21t-pg$/m, 'the recorded id is missing')
    assert.match(scene, /^current-id: none$/m, 'the absent current id is not recorded')
    assert.match(scene, /--- docker container inspect w21t-pg ---/, 'the lost container was not inspected')
    assert.match(scene, /--- docker container inspect w21t-redis ---/, 'the surviving container was not inspected')
    assert.match(scene, /inspect failed \(exit \d+\):/, 'a failed inspect is not recorded as such')
    assert.match(scene, /docker ps -a --filter name=\^w21t-pg\$/, 'the same-name ps query is missing')
    assert.match(scene, /docker ps -a --filter label=keelbase\.gates-datastore=1/, 'the label ps query is missing')
    assert.match(scene, /--- build-time docker events for the datastore containers \(tail 200 of .*datastore-events\.log\) ---/, 'the build-time event section is missing')
    assert.match(scene, /container destroy w21t-pg fake-id-w21t-pg/, 'the captured destroy event is not in the scene')
    assert.equal(existsSync(join(stack.state, 'server.pid')), false, 'a host was started despite the missing container')
  } finally {
    stack.cleanup()
  }
})

test('the event capture starts after the datastore is ready and is stopped when the run ends', (t) => {
  const stack = fakeStack(t)
  if (!stack) return
  try {
    const result = run(stack.env, 'up')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 1, `up exited ${result.status}:\n${output}`)
    // Started: the stream wrote both its pid and the event it was meant to catch.
    assert.equal(existsSync(join(stack.dockerState, 'events.pid')), true, 'the capture was never started')
    const eventsLog = join(stack.state, 'datastore-events.log')
    assert.equal(existsSync(eventsLog), true, `no capture log at ${eventsLog}:\n${output}`)
    assert.match(readFileSync(eventsLog, 'utf8'), /container destroy w21t-pg fake-id-w21t-pg/, 'the capture log has no destroy event')
    // Stopped: neither the launcher nor the child that writes is left, and the heartbeat has stopped.
    // 已停止：启动脚本与真正写入的子进程都不在了，心跳也已停止。
    const launcher = readFileSync(join(stack.dockerState, 'events.pid'), 'utf8').trim()
    const writer = readFileSync(join(stack.dockerState, 'events-child.pid'), 'utf8').trim()
    assert.equal(pidAlive(launcher), false, `the capture launcher (pid ${launcher}) survived the run`)
    assert.equal(pidAlive(writer), false, `the capture writer (pid ${writer}) survived the run`)
    const ticks = heartbeat(join(stack.dockerState, 'events-child.ticks'))
    spawnSync('bash', ['-c', 'sleep 1'])
    assert.equal(heartbeat(join(stack.dockerState, 'events-child.ticks')), ticks, 'the capture writer kept writing after the run')
    const upLog = readFileSync(join(stack.state, 'up.log'), 'utf8')
    const ready = upLog.indexOf('datastore ready')
    const started = upLog.indexOf('event capture started')
    assert.ok(ready >= 0, 'the datastore-ready line is missing')
    assert.ok(started > ready, 'the capture did not start after the datastore was ready')
    assert.match(upLog, /event capture stopped/, 'the stop was not logged')
  } finally {
    stack.cleanup()
  }
})

test('a capture that ignores the graceful signal is force-stopped with its child', (t) => {
  const stack = fakeStack(t)
  if (!stack) return
  try {
    const result = run({ ...stack.env, FAKE_EVENTS_IGNORE_TERM: '1' }, 'up')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 1, `up exited ${result.status}:\n${output}`)
    const launcher = readFileSync(join(stack.dockerState, 'events.pid'), 'utf8').trim()
    const writer = readFileSync(join(stack.dockerState, 'events-child.pid'), 'utf8').trim()
    assert.equal(pidAlive(launcher), false, `the TERM-ignoring launcher (pid ${launcher}) survived the run`)
    assert.equal(pidAlive(writer), false, `the TERM-ignoring writer (pid ${writer}) survived the run`)
    const ticks = heartbeat(join(stack.dockerState, 'events-child.ticks'))
    spawnSync('bash', ['-c', 'sleep 1'])
    assert.equal(heartbeat(join(stack.dockerState, 'events-child.ticks')), ticks, 'the force-stopped writer kept writing')
    assert.match(readFileSync(join(stack.state, 'up.log'), 'utf8'), /event capture stopped/, 'the forced stop was not logged as a stop')
    assert.doesNotMatch(readFileSync(join(stack.state, 'up.log'), 'utf8'), /WARNING event capture still running/, 'a stopped capture was warned about')
  } finally {
    stack.cleanup()
  }
})

test('a real docker events capture leaves neither launcher nor client behind', { skip: realDockerClient === '' }, (t) => {
  const stack = fakeStack(t)
  if (!stack) return
  const marker = `hostup-rt-${process.pid}`
  try {
    const result = run({
      ...stack.env,
      FAKE_REAL_DOCKER: realDockerClient,
      GATES_PG_CONTAINER: `${marker}-pg`,
      GATES_REDIS_CONTAINER: `${marker}-redis`,
      GATES_DB: 'hostuprt',
    }, 'up')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 1, `up exited ${result.status}:\n${output}`)
    assert.equal(existsSync(join(stack.state, 'datastore-events.log')), true, `the real capture never wrote a log:\n${output}`)
    const launcher = readFileSync(join(stack.dockerState, 'events.pid'), 'utf8').trim()
    assert.equal(pidAlive(launcher), false, `the real capture launcher (pid ${launcher}) survived the run`)
    assert.deepEqual(captureProcesses(marker), [], 'a real docker client for this test is still running')
    assert.match(readFileSync(join(stack.state, 'up.log'), 'utf8'), /event capture stopped/, 'the real capture was not reported as stopped')
  } finally {
    stack.cleanup()
  }
})

test('every exit path stops the capture through the same function', () => {
  // The normal path stops it after the host starts; EXIT/INT/TERM must reach the identical function, so a
  // fix to the stop cannot land on only one of them. The end-to-end tests above exercise the EXIT path.
  // 正常路径在宿主启动后显式停止；EXIT/INT/TERM 必须接到同一个函数，这样对停止的修复不会只落在其中一条上。
  // 上面的端到端用例走的是 EXIT 路径。
  const script = readFileSync(WRAPPER, 'utf8')
  for (const sig of ['EXIT', 'INT', 'TERM']) {
    assert.match(script, new RegExp(`^trap 'stop_datastore_events[^']*' ${sig}$`, 'm'), `the ${sig} trap does not stop the capture`)
  }
  assert.match(script, /^\s+stop_datastore_events$/m, 'the normal path has no explicit stop')
})

test('TERM during the build stops the capture on the signal path', async (t) => {
  // The build is the only long window the capture spans, so a stub build that outlives the signal holds
  // it open. A trap in bash runs after the foreground command returns, so the stub's sleep bounds the wait.
  // 构建是采集覆盖的唯一长窗口，故用一次比信号更久的桩构建把它撑开。bash 的 trap 在前台命令返回后才执行，
  // 故桩的睡眠时长决定了等待上限。
  const stack = fakeStack(t, { loseOnBuild: false, buildSeconds: 6 })
  if (!stack) return
  let child
  try {
    child = spawn('bash', [WRAPPER, 'up'], { cwd: HERE, env: childEnv(stack.env) })
    let output = ''
    child.stdout.on('data', (chunk) => { output += chunk })
    child.stderr.on('data', (chunk) => { output += chunk })
    const exited = new Promise((resolve) => child.on('close', (status) => resolve(status)))
    const capture = [join(stack.dockerState, 'events.pid'), join(stack.dockerState, 'events-child.pid')]
    const deadline = Date.now() + 180000
    while (!capture.every((path) => existsSync(path)) && Date.now() < deadline) {
      await pause(200)
    }
    assert.ok(capture.every((path) => existsSync(path)), `the capture never started:\n${output}`)
    const launcher = readFileSync(capture[0], 'utf8').trim()
    const writer = readFileSync(capture[1], 'utf8').trim()
    // Node's pid is a Windows pid; the signal must reach the MSYS process, so the pid table is asked.
    // Node 的 pid 是 Windows pid；信号要送到 MSYS 进程，故查 pid 表换算。
    const msysPid = process.platform === 'win32'
      ? Number(spawnSync('bash', ['-c', `ps -W | awk -v w=${child.pid} '$4 == w { print $1 }'`], { encoding: 'utf8' }).stdout.trim())
      : child.pid
    assert.ok(msysPid > 0, `no MSYS pid for the host-up process:\n${output}`)
    spawnSync('bash', ['-c', `kill -TERM ${msysPid}`])
    const status = await Promise.race([exited, pause(60000).then(() => 'timeout')])
    assert.equal(status, 143, `TERM did not take the 143 path (got ${status}):\n${output}`)
    assert.equal(pidAlive(launcher), false, `the launcher (pid ${launcher}) survived TERM`)
    assert.equal(pidAlive(writer), false, `the writer (pid ${writer}) survived TERM`)
    assert.match(readFileSync(join(stack.state, 'up.log'), 'utf8'), /event capture stopped/, 'the signal path did not report the stop')
  } finally {
    if (child && child.exitCode === null) child.kill('SIGKILL')
    stack.cleanup()
  }
})

test('the datastore-ready line reports elapsed seconds, not the probe count', (t) => {
  const stack = fakeStack(t)
  if (!stack) return
  try {
    // Two probes: the first costs 2 s and fails, the run sleeps 1 s, the second costs 2 s and succeeds.
    // The old line would have said "after 2s"; elapsed time is about 5 s.
    // 两次探针：第一次耗 2 秒且失败，脚本睡 1 秒，第二次耗 2 秒且成功。旧行会写「after 2s」，
    // 实际耗时约 5 秒。
    const result = run({ ...stack.env, FAKE_PG_PROBE_SECONDS: '2', FAKE_PG_FAIL_PROBES: '1' }, 'up')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 1, `up exited ${result.status}:\n${output}`)
    const datastoreLog = readFileSync(join(stack.state, 'datastore.log'), 'utf8')
    const line = datastoreLog.match(/PostgreSQL ready after (\d+)s \((\d+) probes\)/)
    assert.ok(line, `no elapsed-time line with a probe count:\n${datastoreLog}`)
    assert.equal(Number(line[2]), 2, `expected 2 probes, got ${line[2]}:\n${datastoreLog}`)
    assert.ok(Number(line[1]) >= 4, `elapsed ${line[1]}s does not reflect ~2 s per probe:\n${datastoreLog}`)
    assert.notEqual(Number(line[1]), Number(line[2]), 'the seconds field is still the probe count')
  } finally {
    stack.cleanup()
  }
})

test('the Redis-ready line reports elapsed seconds, not the probe count', (t) => {
  const stack = fakeStack(t)
  if (!stack) return
  try {
    // PostgreSQL pays 3 s per probe, Redis 1 s, one failure each: their own waits are ~7 s and ~3 s.
    // Redis must report its own wait, not its own wait plus PostgreSQL's: with a shared clock start it
    // would be ~10 s, i.e. no longer clearly shorter than PostgreSQL's.
    // PostgreSQL 每次探针 3 秒、Redis 1 秒，各失败一次：各自的等待约 7 秒与 3 秒。Redis 必须只报自己的等待，
    // 而不是再叠加 PostgreSQL 的：共用时钟起点会得到约 10 秒，就不再明显短于 PostgreSQL。
    const result = run({
      ...stack.env,
      FAKE_PG_PROBE_SECONDS: '3', FAKE_PG_FAIL_PROBES: '1',
      FAKE_REDIS_PROBE_SECONDS: '1', FAKE_REDIS_FAIL_PROBES: '1',
    }, 'up')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 1, `up exited ${result.status}:\n${output}`)
    const datastoreLog = readFileSync(join(stack.state, 'datastore.log'), 'utf8')
    const redis = datastoreLog.match(/Redis ready after (\d+)s \((\d+) probes\)/)
    const pg = datastoreLog.match(/PostgreSQL ready after (\d+)s \((\d+) probes\)/)
    assert.ok(redis, `no elapsed-time line for Redis:\n${datastoreLog}`)
    assert.ok(pg, `no elapsed-time line for PostgreSQL:\n${datastoreLog}`)
    assert.equal(Number(redis[2]), 2, `expected 2 Redis probes, got ${redis[2]}:\n${datastoreLog}`)
    assert.ok(Number(redis[1]) >= 2, `Redis elapsed ${redis[1]}s does not reflect ~1 s per probe:\n${datastoreLog}`)
    assert.ok(Number(redis[1]) < Number(pg[1]) + 3, `Redis elapsed ${redis[1]}s includes the PostgreSQL wait (${pg[1]}s):\n${datastoreLog}`)
  } finally {
    stack.cleanup()
  }
})

test('a paused container is named as paused, never as gone', (t) => {
  const stack = fakeStack(t, { loseOnBuild: false })
  if (!stack) return
  writeFileSync(join(stack.dockerState, 'w21t-pg.paused'), 'true\n')
  try {
    // FAKE_EVENTS_NUL makes the capture carry NUL padding, as Docker's CLI did in the live run.
    // FAKE_EVENTS_NUL 让采集带上 NUL 填充，与活体里 Docker CLI 的表现一致。
    const result = run({ ...stack.env, FAKE_EVENTS_NUL: '1' }, 'up')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 1, `up exited ${result.status}:\n${output}`)
    assert.match(output, /container w21t-pg created by this run is paused/, 'the paused container was not named')
    const readings = readFileSync(join(stack.state, 'readings.txt'), 'utf8')
    assert.match(readings, /datastore-paused:w21t-pg=paused/, `readings do not record the pause:\n${readings}`)
    assert.doesNotMatch(readings, /datastore-gone|datastore-stopped/, `a paused container was recorded as gone/stopped:\n${readings}`)
    const scene = readFileSync(join(stack.state, 'datastore-loss.txt'), 'utf8')
    assert.match(scene, /^reason: datastore-paused:w21t-pg$/m, 'the scene names the wrong reason')
    // The captured event lines that name the container (time, action, name, id) are in the scene, both
    // as the focused excerpt and in the tail.
    // 采集里点到该容器的事件行（时间、动作、名称、id）出现在现场里，既有聚焦小节也有尾部。
    assert.match(scene, /--- captured events naming w21t-pg \(time type action name id; last 10 of .*\) ---/, 'the per-container event section is missing')
    const named = scene.match(/2026-12-10T00:00:00\.000000000Z container destroy w21t-pg fake-id-w21t-pg/g) ?? []
    assert.ok(named.length >= 2, `the per-container excerpt did not carry the captured event (${named.length} occurrence(s))`)
    assert.equal(scene.includes('\u0000'), false, 'the loss scene still carries NUL padding')
    assert.match(scene, /container exec_create: pg_isready -h 127\.0\.0\.1 w21t-pg fake-id-w21t-pg/, 'the per-container excerpt dropped an event whose action carries arguments')
    assert.doesNotMatch(output, /ignored null byte/, 'a command substitution carried NUL padding')
    assert.equal(existsSync(join(stack.state, 'server.pid')), false, 'a host was started despite the paused container')
  } finally {
    stack.cleanup()
  }
})

test('a Docker daemon outage is named as such, never as a vanished container', (t) => {
  const stack = fakeStack(t, { loseOnBuild: false, daemonDownOnBuild: true })
  if (!stack) return
  try {
    const result = run(stack.env, 'up')
    const output = `${result.stdout ?? ''}${result.stderr ?? ''}`
    assert.equal(result.status, 1, `up exited ${result.status}:\n${output}`)
    assert.match(output, /Docker daemon is not answering/, 'the daemon outage was not named')
    const readings = readFileSync(join(stack.state, 'readings.txt'), 'utf8')
    assert.match(readings, /datastore-daemon-down=w21t-pg/, `readings do not record the outage:\n${readings}`)
    assert.doesNotMatch(readings, /datastore-gone|datastore-stopped|datastore-replaced/, `a daemon outage was recorded as a container loss:\n${readings}`)
    const scene = readFileSync(join(stack.state, 'datastore-loss.txt'), 'utf8')
    assert.match(scene, /^reason: datastore-daemon-down:w21t-pg$/m, 'the scene names the wrong reason')
    assert.match(scene, /^current-id: unknown$/m, 'the unreadable id is not recorded as unknown')
    assert.match(scene, /--- docker info \(daemon probe failed\) ---/, 'the daemon probe section is missing')
    assert.match(scene, /Cannot connect to the Docker daemon/, 'the daemon error is not kept as evidence')
    assert.equal(existsSync(join(stack.state, 'server.pid')), false, 'a host was started during the daemon outage')
  } finally {
    stack.cleanup()
  }
})
