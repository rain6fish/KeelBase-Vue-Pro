# W61 clean-checkout reproduction — 2026-12-15 / W61 独立检出复现

**Result:** an independent fresh clone taken from the remote origins, at the same pins as W50
(K=`5999cf8d` / J=`01cbc6b` / V=`0fce8c64`, submodule `f27300c`), runs the one delivery-baseline
command to **exit 0** with all six criteria plus `checkout:clean` PASS. Run window
2026-12-15T00:13:28Z–00:25:25Z (717 s). Evidence in
`D:/Rain6fish/tmp/w61-clean-repro-20261215/evidence-3/`.

**What this is not:** it is an independent checkout on the **same machine**, not a second clean
machine, and the executor is an AI, not a non-author. There is **no non-author sign-off**. Evidence
ceiling **E3, no E4**. W61's second half — a non-author reproducing in a clean environment — is
still open.

**结论：** 从远端 origin 做的独立全新克隆，检出与 W50 相同的钉点（K=`5999cf8d` / J=`01cbc6b` /
V=`0fce8c64`，子模块 `f27300c`），跑那条唯一的交付基线命令得到 **exit 0**，六判据加
`checkout:clean` 全部 PASS。运行窗口 2026-12-15T00:13:28Z–00:25:25Z（717 秒）。证据在
`D:/Rain6fish/tmp/w61-clean-repro-20261215/evidence-3/`。

**这不是什么：** 这是**同一台机器**上的独立检出，**不是第二台干净机**；执行者是 AI，不是「非作者」，
因此**没有非作者签字**。证据等级上限 **E3，无 E4**。W61 的后半个条件 —— 非作者在干净环境复现 ——
仍未关闭。

## 1. Pins and clone moments / 钉点与克隆时刻

Live tips read with `git ls-remote <remote> refs/heads/main` at **2026-12-14T23:30:49Z**:

| Repository | Remote | `refs/heads/main` | Note |
|---|---|---|---|
| KeelBase | gitee (`origin`) | `2259841aff5d277a095ea606482aa49f9ffe1c25` | github read the same value |
| KeelBase4J | github (`origin`) | `233c870d1bfdc93b1813bb1fffa2bd322f64a6ac` | gitee read the same value |
| KeelBase-Vue-Pro | github (`origin`) | `83534abd76f91dfd8ed8fe143799600cd87b94a1` | **gitee read `fba928d60f8c...` — the two mains had diverged** |

The run uses the W50 pins, which the task allows: K=`5999cf8d363a7983bc46ff619744c2414605bb29`,
J=`01cbc6b44cc85bba1b22c44ed00a3652590af152`, V=`0fce8c64baf0a0f16fa44c3f401c17fc455c3eb0`,
contract submodule=`f27300ca3f43def598e49a03febf98fb87a2909b`. The pinned Vue-Pro SHA is an ancestor
of both diverged mains. The divergence is recorded, not resolved here.

| Clone set | Clone start (UTC) | Clone finish (UTC) | Sources |
|---|---|---|---|
| A (`KeelBase/`, `evidence/`, `evidence-2/`) | 2026-12-14T23:31:29Z | 2026-12-14T23:33:28Z | K from gitee origin; J, V, protocol from github origin |
| B (`cold3/`, `evidence-3/`) | 2026-12-15T00:10:22Z | 2026-12-15T00:13:28Z | K from gitee origin; J, V, protocol from **gitee mirrors** (github 443 unreachable at 00:11Z) |

Every clone was `git clone --no-checkout <remote>` then `git checkout --detach <pin>`; the submodule
was `git submodule update --init` from the remote (set B, gitee mirror). No local repository, worktree
or build artifact was copied in. All three checkouts read HEAD equal to the pins with `0` dirty lines
before the run and after it.

## 2. The one command / 唯一那条命令

From the clean `KeelBase` checkout of clone set B:

```
bash scripts/delivery-baseline.sh \
  --evidence D:/Rain6fish/tmp/w61-clean-repro-20261215/evidence-3 \
  --keelbase D:/Rain6fish/tmp/w61-clean-repro-20261215/cold3/KeelBase \
  --java     D:/Rain6fish/tmp/w61-clean-repro-20261215/cold3/KeelBase4J \
  --vuepro   D:/Rain6fish/tmp/w61-clean-repro-20261215/cold3/KeelBase-Vue-Pro \
  --steps all --wait-ci 600
```

Exit **0**; start `2026-12-15T00:13:28Z`, end `2026-12-15T00:25:25Z`, `duration-seconds: 717`.
Environment: Docker 29.10.1, Node v24.22.2, npm 11.14.1, host JDK Temurin 17.0.20.1, Maven 3.9.16,
Flutter 3.47.2, Git Bash 5.3.9 — identical to the W50 run's environment.

Three invocations were made; all are kept:

| Attempt | Clone set | State | Exit | Duration | Outcome |
|---|---|---|---|---|---|
| 1 | A | cold (fresh clone, deps installed during the run) | **1** | 1629 s | only `check:all` red: `check:contract-release-gate` C1/C2 UNVERIFIED on a transient `git ls-remote` failure; standalone rerun of that gate in the same clone exited 0 |
| 2 | A | warm (deps/.env already present) | **0** | 470 s | all criteria PASS, `check:all` 37/37 |
| 3 | B | cold (fresh clone, deps installed during the run) | **0** | 717 s | all criteria PASS, `check:all` 37/37 — the acceptance run |

Attempt 1's red is attributed to a remote read, not to the tree: `check-contract-release-gate` treats
an unreadable remote as red by design; the same gate passed standalone immediately after, reading
`pin f27300c = refs/tags/v1.28.0^{}` and `v1.28.0 = f27300ca3f43`. See
`evidence/attempt1-failure-attribution.txt`.

## 3. Six criteria / 六判据

Cold run (attempt 3, exit 0):

| Criterion | Status | Reading |
|---|---|---|
| `checkout:clean` | **PASS** | three checkouts at the pinned HEAD, `0` dirty lines before and after |
| `ci` | **PASS** | K [49081632120](https://github.com/rain6fish/KeelBase/actions/runs/49081632120); J [49103653962](https://github.com/rain6fish/KeelBase4J/actions/runs/49103653962); V [49103679543](https://github.com/rain6fish/KeelBase-Vue-Pro/actions/runs/49103679543) + Real-stack [49103679588](https://github.com/rain6fish/KeelBase-Vue-Pro/actions/runs/49103679588), all success |
| `check:all` | **PASS** | `[check-all] 37/37 全过（52.3s）`, exit 0 |
| `e2e` | **PASS** | 4 shards, 13+13+13+12 suites = 51; 129+86+214+60 = 489 cases, exit 0 — the same counts as W50 |
| `release-rehearsal` | **PASS** | `keelbase:delivery-baseline-20261215001831`, id `sha256:492360bcbbff302ba62bbd975545c6a457860cedd26857e1553c6fd314a0b8a8`, 932,368,662 B; `pushed: no`, `tagged: no` |
| `audit-reader` | **PASS** | execution `fc3c4484-3aac-4e8b-987d-955ccaaa051a`; twelve cells 6/6; `/audit/verify` valid `checked=9`; second entry aligned on object/time/who; R1–R8 read; acceptance reading exit 0 |
| `evidence` | **PASS** | evidence directory complete |

Audit detail: update-case customer `1`; approver 李静 (account #9901) is not the walkthrough reader
(account #9001); the executed/attempted/approved rows are `#9/#8/#7`; the two console CSVs were
written by the console's own export functions (headless) and their hashes recorded.

## 4. Boundaries and honest limits / 边界与如实限度

- **Same machine, not a second clean machine.** Same Docker daemon, same host JDKs (Temurin 17.0.20.1
  default; Temurin 25.0.5.1 under `C:\Users\6fish\.keelbase\jdk25` used by the platform host build),
  same Node/Maven/Flutter, same network. This is a reproduction from an independent checkout, not a
  reproduction by another person or on another host.
- **AI executor, no sign-off.** Evidence ceiling **E3, no E4**. Nothing here may be recorded as
  "reproduced by a non-author".
- **Docker image cache was warm.** The base images and 16 build steps were `CACHED` from prior runs;
  the rehearsal build was not a cold pull. The rehearsal image id differs on every invocation
  (`1452d7af` / `9f64392e` / `492360bc`) with size ~932,368,6xx B: the build is reproducible in
  outcome, not bit-identical. No image was pushed.
- **Network readings are the flakiest part.** GitHub 443 was intermittently unreachable at
  ~00:11Z: two `git clone` calls failed with `curl 28` after ~21 s, so clone set B took J, V and the
  contract submodule from gitee mirrors instead of `origin`. The CI readings still came from the
  GitHub Actions API and succeeded. Attempt 1's `check:contract-release-gate` red was a transient
  `git ls-remote` failure on the contract remote.
- **Vue-Pro mains diverged.** At 23:30Z github `main` was `83534abd76` and gitee `main`
  `fba928d60f`; the pinned `0fce8c64` is in both histories. Recorded, not resolved; no push was made.
- **CI JDK 25 legs** on KeelBase4J report success but are **reported, not counted as code green**
  (Q4 ruling).
- **R5/R6/R8** come from the console's own headless export, not a browser click.
- **Read-only against the three repositories.** No commit, tag, or push; only scratch clones, evidence
  directories, and this hand-off were written. A `p0-03-pg` container belonging to another session was
  left untouched; the script picked free ports.
- Scratch clones remain at `D:/Rain6fish/tmp/w61-clean-repro-20261215/` and may be deleted.

## 5. Evidence / 证据

- `D:/Rain6fish/tmp/w61-clean-repro-20261215/evidence-3/` — the acceptance run: `summary.txt`,
  `SUMMARY.md`, `run-exit.txt`, `readings.txt`, `environment.txt`, `ci.json`, `logs/`,
  `console-export/`; pins and clone times in `../evidence-3-pins.txt` and `../cold3/clone-*.txt`.
- `evidence/` — attempt 1 (exit 1) with `attempt1-failure-attribution.txt`.
- `evidence-2/` — attempt 2 (warm rerun, exit 0).
- `pins.txt`, `live-tips-2330z.txt` — clone set A pins and the live tips read at 23:30Z.

---

*Read-only against the three repositories; only scratch clones, the evidence directories, and this
hand-off were written. — 对三个仓库只读；只写了临时克隆、证据目录与本交接件。*
