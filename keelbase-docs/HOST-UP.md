# Host up — one command from a clean checkout

> Chinese: [HOST-UP.zh-CN.md](HOST-UP.zh-CN.md)

This page is the shortest path from a clean checkout to a running host that answers
`/app/capabilities` 200 and passes the four real-stack gates W12 moved onto the product surface. It
assumes no prior knowledge of this repository. It changes no tracked file and no file outside the
checkout; the Docker containers it creates are removed by `down --datastore`.

`scripts/host-up.sh` is a wrapper: it sequences scripts this repository already has —
`scripts/bootstrap-gates-datastore.sh`, `scripts/jdk25.sh` and `scripts/run-server.sh` — and adds the
health wait, the four gate runs, a pid file and a readings file. It changes no product code, does not
touch `~/.m2`, does not push, and does not build the console UI.

## 1. Get the checkout

```bash
git clone https://gitee.com/rain6fish/KeelBase-Vue-Pro.git
cd KeelBase-Vue-Pro
git switch main
```

`main` is what this page was written and replayed against (2026-12-10). The procedure does not depend
on a tag.

## 2. Prerequisites

- Git Bash (or any Bash), `curl`, `node`, and Docker Desktop **running**. The preflight calls
  `docker info` and stops with `docker is not answering — start Docker Desktop first` when it is not.
- JDK 25 is resolved by `scripts/jdk25.sh` for this run only; `JAVA_HOME` and the machine default are
  left alone. On a machine with no JDK 25 the first run downloads one — this is the only step outside
  Docker that needs the network.
- Ports `48191` (host), `39871` (PostgreSQL) and `39872` (Redis) free. The script refuses to run when
  `48191` is taken and names the pid holding it; it never kills another process.
- On Windows the defaults were chosen to stay outside the system's excluded port ranges. Check this
  machine's ranges with:

  ```bash
  netsh interface ipv4 show excludedportrange protocol=tcp
  ```

  If a chosen port falls inside one, Docker cannot publish it — pick a port outside every listed range.
- Docker can pull `pgvector/pgvector:pg17` and `redis:7-alpine` the first time (also network, but
  inside Docker rather than on the host). If both images are already cached, no pull happens.

## 3. The one command

```bash
bash scripts/host-up.sh --gates
```

What it does, in order:

1. Preflight: Docker answers, JDK 25 resolves, the runtime-bytes check runs, the host port is free.
   This phase can take one to two minutes before the first datastore line appears — the runtime-bytes
   check and JDK resolution run first. That is not a hang.
2. Datastore: `scripts/bootstrap-gates-datastore.sh` loads the upstream PostgreSQL schema, every
   `load` line of `deploy/demo-ecs/seed-manifest.txt`, then `sql/keelbase-bpm.sql` and
   `sql/keelbase-fms.sql`. It is idempotent. A fresh load takes about two minutes.
3. Jar: reuses `yudao-server/target/yudao-server.jar`; since a clean checkout has none, it builds it
   on JDK 25 with tests skipped — **5–10 minutes** on a loaded machine (about 6m45s was measured
   alongside other builds; about 549 MB). Add `--rebuild` to force a rebuild from the current
   checkout.
4. Host: `scripts/run-server.sh` on port `48191`, pointed at the gates datastore.
5. Health: polls `http://127.0.0.1:48191/app/capabilities` until 200 (up to 420 s).
6. Gates: generated module, CRM customer, BPM OA leave, FMS voucher — each with its exit code and
   `N ok / M failed` line recorded.

Add `--reset` to drop and reload the gates schema (destructive); use it when a run was stopped
mid-load (see the trap below).

The port is checked twice: at preflight and again after the jar build. The second check matters
because the build can take several minutes, and another process can take `48191` inside that window.

## 4. What a good run prints

```
health 200 after <seconds>
  ok   run-generated-module-scenarios: 27 ok / 0 failed
  ok   run-crm-customer-scenarios: 48 ok / 0 failed
  ok   run-bpm-oa-leave-scenarios: 22 ok / 0 failed
  ok   run-fms-voucher-scenarios: 37 ok / 0 failed
PASS host-up: /app/capabilities 200 and all four gates green
```

Readings and logs are in `target/host-up/` (ignored by git). `readings.txt` carries the HEAD, the
configured ports/containers, `runtime-bytes=`, `datastore-created:<container>=` (the Docker creation
time), `host-pid=`, `host-adopted=`, `health=200`, the wait time and one `gate:<name>` line per gate.

- `host-adopted=false` means this run started the host; `host-adopted=true` means it reused a host
  that was already running from this script's own pid file.
- A 200 with no live pid file from this script is **not** adopted: the run stops with
  `health=foreign-200`, so a `health=200` line always refers to a host this script's pid file owns.
- `server.log` is written only when this run starts the host. When a host is reused, the log beside
  `readings.txt` is the one its own earlier run wrote.

## 5. Status and teardown

```bash
bash scripts/host-up.sh status           # health, pid, owner, jar, containers
bash scripts/host-up.sh down             # stop only the host this script started
bash scripts/host-up.sh down --datastore # also remove the gates containers it created
```

`down` stops only the pid in this script's pid file. `down --datastore` removes only the two
containers this script names (`GATES_PG_CONTAINER` / `GATES_REDIS_CONTAINER`, default `gates-pg` /
`gates-redis`), and only when each carries the `keelbase.gates-datastore=1` label. It does not sweep
every labelled container, so another session's containers are left alone.

## 6. Traps, and what to do

- **Port taken at preflight.** The run stops with `port 48191 is already listening (pid(s): …)` and
  exits 1. Choose a fully isolated set — ports **and** container names and database:
  ```bash
  HOST_PORT=48192 \
  GATES_PG_PORT=39881 GATES_REDIS_PORT=39882 \
  GATES_PG_CONTAINER=w21-pg GATES_REDIS_CONTAINER=w21-redis GATES_DB=w21 \
  bash scripts/host-up.sh --gates
  ```
  Choose ports outside this machine's excluded ranges (see §2) and outside other sessions' stacks.
  These are the **wrapper's** input names. `bootstrap-gates-datastore.sh` uses different names
  (`PG_CONTAINER`, `REDIS_CONTAINER`, `PG_DB`, `PG_PORT`, `REDIS_PORT`); the wrapper does not read
  them and stops with a message naming the variable to use instead.
- **Another session takes the port during the build.** The preflight check is point-in-time. If the
  port starts answering 200 while the jar is building, that 200 is not proof this run started a host:
  the script re-checks after the build and refuses, recording `health=foreign-200` or
  `health=foreign-port`. Run `status` — `owner` says whether the 200 belongs to this script's pid file.
  Re-run with `HOST_PORT` set to a free port.
- **Shared machine: a container of the same name already exists.** The datastore loader treats an
  existing `gates-pg` / `gates-redis` as "reuse" even when another session created it, and a partial
  schema is skipped silently. Run `docker ps` before starting; default container names belong to
  whichever session created them. The wrapper logs and records
  `datastore: pre-existing container(s): …` (with the Docker creation time) when this happens. To
  isolate, pass the full set above. Never recover with `--reset` or `down --datastore` on containers
  you did not create — both destroy whatever schema is inside.
- **Run stopped mid-load.** The datastore loader treats "more than five tables" as loaded. A load
  interrupted halfway can leave a partial schema, and the next run skips the load; gates then fail on
  missing tables. Recover with `bash scripts/host-up.sh down --datastore` (fresh containers) or
  `bash scripts/host-up.sh --reset --gates` — only on containers this run owns.
- **Runtime bytes are not the published copy.** The preflight records `runtime-bytes=published` when
  the three artefacts are the published bytes. Otherwise it records `skipped`, prints the reason, and
  starts with the host's own loud skip switch; that run must not be reported as "ran the published
  runtime". The script never edits `~/.m2`.
- **Slow first start.** The wait is a deadline in seconds; raise it on a loaded machine rather than
  editing the script:
  ```bash
  WAIT_SECONDS=900 bash scripts/host-up.sh --gates
  ```
- **A gate fails.** The host is left running for inspection and the run exits 1; each gate's full log
  is in `target/host-up/`.

## 7. What the 200 does not prove

A 200 on `/app/capabilities` proves the host is serving and the gates could run. It does not prove a
business screen works in a browser: the console UI is not built by this command, and no browser is
opened.

## Replay checklist for a non-author

1. Checkout `main` (§1); Docker Desktop is running.
2. Check ports 48191 / 39871 / 39872 are free, and run `docker ps` to see whether `gates-pg` /
   `gates-redis` already exist. If a port or a default container is taken, use the full isolated set
   from §6.
3. Run `bash scripts/host-up.sh --gates`.
4. Expect the `PASS host-up` line and four `0 failed` gate lines.
5. Read `target/host-up/readings.txt` if anything looks off; `host-pid` / `host-adopted` say whose
   host answered, and `server.log` exists only when this run started one.
6. Run `bash scripts/host-up.sh down --datastore` when done; confirm the three ports are free again.
