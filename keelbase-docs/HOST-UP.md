# Host up — one command from a clean checkout

> Chinese: [HOST-UP.zh-CN.md](HOST-UP.zh-CN.md)

This page is the shortest path from a clean checkout to a running host that answers
`/app/capabilities` 200 and passes the four real-stack gates W12 moved onto the product surface. It
assumes no prior knowledge of this repository and changes nothing outside the checkout.

`scripts/host-up.sh` is a wrapper: it sequences scripts this repository already has —
`scripts/bootstrap-gates-datastore.sh`, `scripts/jdk25.sh` and `scripts/run-server.sh` — and adds the
health wait, the four gate runs, a pid file and a readings file. It changes no product code, does not
touch `~/.m2`, does not push, and does not build the console UI.

## 1. Prerequisites

- Git Bash (or any Bash), `curl`, `node`, and Docker Desktop running.
- JDK 25 is resolved by `scripts/jdk25.sh` for this run only; `JAVA_HOME` and the machine default are
  left alone. On a machine with no JDK 25 the first run downloads one (the only networked step).
- Ports `48191` (host), `39871` (PostgreSQL) and `39872` (Redis) free. The script refuses to run when
  `48191` is taken and names the pid holding it; it never kills another process.
- Docker can pull `pgvector/pgvector:pg17` and `redis:7-alpine` the first time.

## 2. The one command

```bash
bash scripts/host-up.sh --gates
```

What it does, in order:

1. Preflight: Docker answers, JDK 25 resolves, the runtime-bytes check runs, the host port is free.
2. Datastore: `scripts/bootstrap-gates-datastore.sh` loads the upstream PostgreSQL schema, every
   `load` line of `deploy/demo-ecs/seed-manifest.txt`, then `sql/keelbase-bpm.sql` and
   `sql/keelbase-fms.sql`. It is idempotent.
3. Jar: reuses `yudao-server/target/yudao-server.jar`; since a clean checkout has none, it builds it
   on JDK 25 with tests skipped (about 4–5 minutes, roughly 549 MB). Add `--rebuild` to force a
   rebuild from the current checkout.
4. Host: `scripts/run-server.sh` on port `48191`, pointed at the gates datastore.
5. Health: polls `http://127.0.0.1:48191/app/capabilities` until 200 (up to 420 s).
6. Gates: generated module, CRM customer, BPM OA leave, FMS voucher — each with its exit code and
   `N ok / M failed` line recorded.

Add `--reset` to drop and reload the gates schema (destructive); use it when a run was stopped
mid-load (see the trap below).

## 3. What a good run prints

```
health 200 after <seconds>
  ok   run-generated-module-scenarios: 27 ok / 0 failed
  ok   run-crm-customer-scenarios: 48 ok / 0 failed
  ok   run-bpm-oa-leave-scenarios: 22 ok / 0 failed
  ok   run-fms-voucher-scenarios: 37 ok / 0 failed
PASS host-up: /app/capabilities 200 and all four gates green
```

Readings and logs are in `target/host-up/` (ignored by git): `readings.txt` carries the HEAD,
timings, `health=200` and one `gate:<name>` line per gate; `server.log`, `jar.log` and each gate's
log sit beside it.

## 4. Status and teardown

```bash
bash scripts/host-up.sh status           # health, pid, jar, containers
bash scripts/host-up.sh down             # stop only the host this script started
bash scripts/host-up.sh down --datastore # also remove the gates containers it created
```

`down` stops only the pid in this script's pid file. `down --datastore` removes only containers
carrying the `keelbase.gates-datastore=1` label, so another session's containers are left alone.

## 5. Traps, and what to do

- **Port taken.** The run stops with `port 48191 is already listening (pid(s): …)` and exits 1.
  Choose another port: `HOST_PORT=48192 GATES_PG_PORT=39881 GATES_REDIS_PORT=39882 bash scripts/host-up.sh --gates`.
  Pick ports outside this machine's excluded ranges and outside other sessions' stacks.
- **Run stopped mid-load.** The datastore loader treats "more than five tables" as loaded. A load
  interrupted halfway can leave a partial schema, and the next run skips the load; gates then fail on
  missing tables. Recover with `bash scripts/host-up.sh down --datastore` (fresh containers) or
  `bash scripts/host-up.sh --reset --gates`.
- **Runtime bytes are not the published copy.** The preflight records `runtime-bytes=published` when
  the three artefacts are the published bytes. Otherwise it records `skipped`, prints the reason, and
  starts with the host's own loud skip switch; that run must not be reported as "ran the published
  runtime". The script never edits `~/.m2`.
- **Slow first start.** The wait is a deadline in seconds (`WAIT_SECONDS`, default 420). Raise it on a
  loaded machine rather than editing the script.
- **A gate fails.** The host is left running for inspection and the run exits 1; each gate's full log
  is in `target/host-up/`.

## 6. What the 200 does not prove

A 200 on `/app/capabilities` proves the host is serving and the gates could run. It does not prove a
business screen works in a browser: the console UI is not built by this command, and no browser is
opened.

## Replay checklist for a non-author

1. Docker Desktop is running; ports 48191 / 39871 / 39872 are free.
2. Run `bash scripts/host-up.sh --gates`.
3. Expect the `PASS host-up` line and four `0 failed` gate lines.
4. Read `target/host-up/readings.txt` if anything looks off.
5. Run `bash scripts/host-up.sh down --datastore` when done; confirm the three ports are free again.
