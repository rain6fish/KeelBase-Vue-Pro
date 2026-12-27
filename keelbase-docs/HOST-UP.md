# Host up — one command from a clean checkout

> Chinese: [HOST-UP.zh-CN.md](HOST-UP.zh-CN.md)

This page is the shortest path from a clean checkout to a running host that answers
`/app/capabilities` 200 and passes the four real-stack gates W12 moved onto the product surface. It
assumes no prior knowledge of this repository. It changes no tracked file. It writes `target/`
(git-ignored), may cache a downloaded JDK under `~/.keelbase/jdk25`, and creates Docker containers;
`down --datastore` removes the containers this run started.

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

A fresh clone has no `target/`; a "clean checkout" here means one with no `target/yudao-server.jar`.

If you reuse an older clone, **never run `git clean -fdx` in a checkout other people share.** It deletes
untracked and ignored files without asking — including another session's uncommitted work, hand-offs and
`target/host-up/` readings. Look before removing anything:

```bash
git status --short
```

If that lists files you did not write, the checkout is shared: clone fresh, or make a separate clone
beside it and run there. On a checkout that is yours alone, `git clean -fdx` removes build output;
`--rebuild` in §3 gives the same clean-build evidence without deleting anything else.

## 2. Prerequisites

- Git Bash (or any Bash), `curl`, `node`, and Docker Desktop **running**. The preflight calls
  `docker info` and stops with `docker is not answering — start Docker Desktop first` when it is not.
- JDK 25 is resolved by `scripts/jdk25.sh` for this run only; `JAVA_HOME` and the machine default are
  left alone. On a machine with no JDK 25 the first run downloads one — this and, on a first build,
  Maven's dependency download both need the network. Docker image pulls are network inside Docker.
- Maven 3.9.x on `PATH` (3.9.16 tested) and Node (v24.22.2 tested; the gates are ES modules). The
  preflight checks `docker`, `curl` and `node` but not `mvn`: without Maven the run gets through
  preflight and fails at the jar step.
- Room for the rebuilt jar (~549 MB in `yudao-server/target/`) and Maven's local repository.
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

> **Workday guard.** Some operator machines carry a pre-command hook that refuses Docker-changing
> commands during workday hours (05:00–19:00 on this line's machines). It scans the body of a script
> passed to `bash`, and this wrapper's body contains `docker run/exec/rm` — so `--gates`, `status`,
> `down` and even `--help` are all refused in that window, with a message about "push, deploy, migrate
> or delete". The refusal is the machine's policy, not a script failure: nothing ran. Run outside the
> window, or ask the machine's owner for an exemption; do not work around the hook.

What it does, in order:

1. Preflight: Docker answers, JDK 25 resolves, the runtime-bytes check runs, the host port is free.
   This phase takes **10 seconds to about 4 minutes depending on machine load** before the first
   datastore line appears — the runtime-bytes check and JDK resolution run first, and a warm cache is
   at the low end. That is not a hang.
2. Datastore: `scripts/bootstrap-gates-datastore.sh` loads the upstream PostgreSQL schema, every
   `load` line of `deploy/demo-ecs/seed-manifest.txt`, then `sql/keelbase-bpm.sql` and
   `sql/keelbase-fms.sql`. It is idempotent. A fresh load takes about **2 minutes on an idle machine,
   up to about 9 minutes when other builds run in parallel**.
3. Jar: reuses `yudao-server/target/yudao-server.jar`; since a clean checkout has none, it builds it
   on JDK 25 with tests skipped — **5–10 minutes** on a loaded machine (about 6m45s was measured
   alongside other builds; about 549 MB). Add `--rebuild` to force a rebuild from the current
   checkout. A jar already in `target/` is reused even when it came from an earlier commit;
   `readings.txt` records `jar=present`, not the jar's provenance. For clean-checkout evidence, use
   `--rebuild` or start from a fresh clone. Before reusing a checkout another session may have used,
   read the last `head=` line in `target/host-up/readings.txt`: it names the checkout the previous run
   read, and a `jar=present` beside it means the jar is at least that old — not necessarily built from
   that HEAD. `--rebuild` is the only way to make the jar's commit an answer rather than an inference.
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
07:23:53 datastore: bootstrap-gates-datastore.sh (idempotent; ...)
07:24:56 datastore ready (gates-pg:39871/gates)
07:24:56 jar present — skipping the Maven build (...)      # or: "jar built: <bytes> bytes"
07:27:54 health 200 after 176s (46 checks)
health: 200 http://127.0.0.1:48191/app/capabilities
pid:    3996
owner:  this script's pid file
jar:    present (...)
state:  .../target/host-up
container: gates-pg Up ...
container: gates-redis Up ...
  ok   run-generated-module-scenarios: 27 ok / 0 failed
  ok   run-crm-customer-scenarios: 48 ok / 0 failed
  ok   run-bpm-oa-leave-scenarios: 24 ok / 0 failed
  ok   run-fms-voucher-scenarios: 39 ok / 0 failed
PASS host-up: /app/capabilities 200 and all four gates green
```

Timings, the jar line and the container lines vary between runs. The gate counts track the gate
scripts: the numbers above were read on 2026-12-16 (`ed542eac66`), and a tree with newer gates may
print larger counts — the PASS line does not depend on matching them.

Readings and logs are in `target/host-up/` (ignored by git). `readings.txt` carries the HEAD, the
configured ports/containers, `runtime-bytes=`, `head-after-build=` (read again after the jar step) and
`head-moved=1` when the checkout moved during the run, `datastore-created:<container>=` for containers
this run started (the Docker creation time), `datastore-reused-own:<container>=` for a container this
state recorded earlier and found again (for example after a Docker restart),
`datastore-adopted:<container>=` for pre-existing ones created by another session, `datastore-intact=ok`
when the containers this run created were still present before the host started — or
`datastore-gone:<container>=`, `datastore-replaced:<container>=` / `datastore-stopped:<container>=` /
`datastore-paused:<container>=`, or `datastore-daemon-down=<container>` when
one was not, `host-pid=`,
`host-adopted=`, `health=200`, the wait time and one `gate:<name>` line per gate.
When `--rebuild` replaces a host this script already started, the stop is recorded as
`previous-host=stopped` rather than as a `down=` line for the new run.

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

`down` stops only the pid in this script's pid file. `down --datastore` removes only the containers
**this state started or already owned**: the run records each container's Docker id under
`target/host-up/`, and removal checks that id before deleting. A same-named container created by
another session — or by an older version of this script, which recorded no id — is left alone even
when it carries the `keelbase.gates-datastore=1` label. A container this state recorded earlier and
found again (for example after Docker restarted) is still owned and is removed.

Pass the same `HOST_PORT`, `GATES_PG_PORT`, `GATES_REDIS_PORT`, `GATES_PG_CONTAINER`,
`GATES_REDIS_CONTAINER` and `GATES_DB` to `status` and `down` that you passed to `up`; otherwise they
look at the default names and ports instead of the stack you started.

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
  them and stops with a message naming the variable to use instead. Keep the same variables for
  `status` and `down`; the block above assigns them only for one command.
- **Check what a port is doing.** To see whether the three ports are free (Git Bash):
  ```bash
  netstat -ano | grep -E ':(48191|39871|39872) '
  ```
- **Another session takes the port during the build or at start-up.** The preflight check is
  point-in-time. If the port starts answering 200 while the jar is building, that 200 is not proof this
  run started a host: the script re-checks after the build and refuses, recording `health=foreign-200`
  or `health=foreign-port`. The same check runs while it waits for its own host: a 200 with no live pid
  from this run behind it is recorded as `health=foreign-200` and the run exits 1, even when another
  process won the bind race in the moment between the post-build check and the start. Run `status` —
  `owner` says whether the 200 belongs to this script's pid file. Re-run with `HOST_PORT` set to a free
  port.
- **Shared machine: a container of the same name already exists.** The datastore loader treats an
  existing `gates-pg` / `gates-redis` as "reuse" even when another session created it, and a partial
  schema is skipped silently. Run `docker ps` before starting; default container names belong to
  whichever session created them. Containers under **other** names (`w55-pg`, `w56-redis`, …) are not a
  reuse hazard — the loader never adopts them — but they do hold host ports, so a full listing is what
  tells you which ports are really free:

  ```bash
  docker ps --format '{{.Names}}\t{{.Ports}}'
  docker ps --filter label=keelbase.gates-datastore=1 --format '{{.Names}}\t{{.Ports}}'
  ```

  The second line lists the containers that belong to some gates stack, this session's or another one's.
  A foreign pair is fine as long as your three ports are outside its published ports; if they overlap,
  use the isolated set. The wrapper logs and records
  `datastore: pre-existing container(s): …` (with the Docker creation time) when this happens. To
  isolate, pass the full set above. Never recover with `--reset` or `down --datastore` on containers
  you did not create — both destroy whatever schema is inside.
- **Run stopped mid-load.** The datastore loader treats "more than five tables" as loaded. A load
  interrupted halfway can leave a partial schema, and the next run skips the load; gates then fail on
  missing tables. Recover with `bash scripts/host-up.sh down --datastore` (fresh containers) or
  `bash scripts/host-up.sh --reset --gates` — only on containers this run owns.
- **Cold first init.** On a brand-new container the PostgreSQL entrypoint briefly runs a temporary
  initdb server. The loader now waits for the final server's TCP port before `CREATE DATABASE` (and
  retries the shutdown/startup window, including a connection cut mid-statement), so a cold first run
  no longer hits `database system is shutting down`; if it still does, re-run the command — the database
  is created once and the next run reuses it.
- **A container disappears during the build.** Another session's teardown or a Docker engine restart can
  remove a container this run created while the jar is building. Before starting the host, the wrapper
  checks that every container it created is still the same id and still running; otherwise it stops,
  records `datastore-gone:<container>=` (or `datastore-replaced` / `datastore-stopped`) and starts no
  host. A paused container is recorded as `datastore-paused:<container>=`, and a Docker daemon that
  stopped answering as `datastore-daemon-down=<container>` — an empty `inspect` is read as "gone" only
  while the daemon answers. Re-run, or use the session-unique set from the isolated recipe above. The
  failed check also leaves
  a fixed-name scene at `target/host-up/datastore-loss.txt` (or `$HOST_UP_STATE`): UTC and local detection
  time, the reason and recorded/current ids, a full `docker container inspect` for both datastore
  containers (`inspect failed` plus stderr when one is gone), the last lines of a failed `docker info`
  when the daemon did not answer, the same-name and
  `keelbase.gates-datastore=1` rows of `docker ps -a` with the status and exit code Docker reports, the
  captured event lines that name the container (time, type, action, name, id; `<unrecognized: …>` when
  none does), and the tail of the build-time event capture. That capture is one bounded `docker events`
  process filtered
  to the two datastore containers: it starts once the datastore is ready, appends to
  `target/host-up/datastore-events.log` (or `$HOST_UP_STATE`), and stops when the host has started or the
  script exits (EXIT/INT/TERM), with an `--until` deadline as a backstop. It is not a daemon and leaves
  nothing running, but unlike a one-shot tail it records removals that happen while the jar builds. Read
  the scene first when attributing the loss: a Docker engine restart shows die/stop events without a
  destroy from another client, a teardown by another session shows destroy, and an empty capture means the
  removal happened before the capture started or Docker no longer retained it.
- **Runtime bytes are not the published copy.** The preflight records `runtime-bytes=published` when
  the three artefacts are the published bytes. Otherwise it records `skipped`, prints the reason, and
  starts with the host's own loud skip switch; that run must not be reported as "ran the published
  runtime". The script never edits `~/.m2`. On Git Bash/MSYS, if `unzip` itself fails with a loader
  error, the artefact reader falls back to PowerShell's built-in .NET zip reader; no extra tool is
  needed.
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
opened. If you do want the console in a browser, `scripts/serve-host-ui.mjs` serves a built UI and
proxies the API to a running host; that path is outside this command's scope.

## 8. One audit task

`--gates` proves the stack answers; it does not name an "audit task". Any one of the three below is one,
shortest first. Each ends in a reading of the audit trail — not in the chat answer, which carries no
tool result.

### (a) Read the generated-module gate's audit assertions

The generated-module gate counts `ai_audit_logs` rows before and after each caller's turn and asserts
the count grew (the checks `admin 的执行状态（审计轨）` and `它的执行状态（审计轨）` in
`scripts/run-generated-module-scenarios.mjs`). Completing `bash scripts/host-up.sh --gates` therefore
already includes one audit-trail-verified task.

Success shape: the output line `ok run-generated-module-scenarios: 27 ok / 0 failed`, whose 27 checks
include those two. They are read from the database; the chat answer alone is not the evidence.

### (b) Read the rows with `psql`

The gates leave their audit rows in the gates database — but at the end of a full `--gates` run the
table holds the **last** gate's rows (see the note below). With the default containers and ports:

```bash
docker exec -i -e PGPASSWORD=password gates-pg psql -U root -d gates \
  -tAc "select id, tool, outcome, user_id from ai_audit_logs order by id desc limit 5"
```

Success shape: at least one row with `tool = list_generated_products` and `outcome = executed` — the
tool the generated-module gate runs. If you started an isolated stack (§6), pass its container and
database. This reads the trail directly and needs no token.

**After a full `--gates` run, the rows above are already gone.** Several gates truncate `ai_audit_logs`
when they start (`run-crm-customer-scenarios.mjs`, `run-bpm-oa-leave-scenarios.mjs`, …), and they run
after the generated-module gate — so the last five rows belong to the last gate (read on 2026-12-16:
all `review_fms_voucher`). To see the generated-module gate's own row, run that gate alone once the
stack is up:

```bash
HOST_URL=http://127.0.0.1:48191 PG_CONTAINER=gates-pg PG_DB=gates \
  node scripts/run-generated-module-scenarios.mjs
```

It truncates, runs, and leaves its rows: `list_generated_products` / `executed` then appears in the
last five. Option (a) needs none of this.

### (c) Ask the audit face with a token

The host answers the runtime's audit read face at `/audit/logs` (root, not under `/admin-api`). Sign in
first; the token is the envelope's `data.accessToken`:

```bash
curl -s -X POST http://127.0.0.1:48191/admin-api/system/auth/login \
  -H 'Content-Type: application/json' -H 'tenant-id: 1' \
  -d '{"username":"admin","password":"Admin@2026$KeelBase"}'
```

A database bootstrapped from zero since the demo accounts landed holds that password; an older one still
holds upstream's `admin123`. If login answers a non-zero `code`, the `system_users` row's hash names the
state — `scripts/admin-credential.mjs` lists both. Then:

```bash
curl -s "http://127.0.0.1:48191/audit/logs?limit=5" \
  -H "Authorization: Bearer <accessToken>" -H 'tenant-id: 1'
```

Success shape: an array of rows, newest first, each carrying who, when, action, tool, outcome and
authorization; the gate's `list_generated_products` rows are among them only when the generated-module
gate was the last to touch the table (the note under (b) explains why, and how to make it so).
`/audit/logs` takes `userId`, `since`, `until`, `objectType` + `objectId`, `isError`, `limit`, `offset`,
and refuses a parameter it does not declare (half an object filter is a 400). For the full auditor
question — "everything that happened to object X, in a range" — see
[`KEELBASE-AUDIT-SEARCH.md`](KEELBASE-AUDIT-SEARCH.md).

Options (b) and (c) are written from the repository's own scripts and the host's login face. The page's
2026-12-10 replay predates them, and the 2026-12-14 second-operator readthrough was stopped by the
workday guard before start-up. Both were replayed on a fresh clone on 2026-12-16 — which is where the
truncation caveat under (b) comes from. If one diverges, the script and the host's answer are the
authority.

**Not measured here: "help requests ≤ 2".** A page cannot count how many times a reader has to ask a
person for help; only a human run can. This page does not claim that criterion was met.

## Replay checklist for a non-author

1. Checkout `main` (§1) — a fresh clone, not a shared checkout; Docker Desktop is running.
2. Check ports 48191 / 39871 / 39872 are free, and run `docker ps` to see whether `gates-pg` /
   `gates-redis` already exist. If a port or a default container is taken, use the full isolated set
   from §6.
3. Run `bash scripts/host-up.sh --gates` — outside any workday-guard window (§3).
4. Expect the `PASS host-up` line and four `0 failed` gate lines.
5. Do one audit task (§8), for example (b): read the last `ai_audit_logs` rows and find the gate's
   `list_generated_products` / `executed` row.
6. Read `target/host-up/readings.txt` if anything looks off; the last `head=` also says which checkout
   the previous run read. `host-pid` / `host-adopted` say whose host answered, and `server.log` exists
   only when this run started one.
7. Run `bash scripts/host-up.sh down --datastore` when done; confirm the three ports are free again:
   `netstat -ano | grep -E ':(48191|39871|39872) '` prints nothing.
