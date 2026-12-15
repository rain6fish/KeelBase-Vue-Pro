# BL-08 — W14 weekly workflow: first real scheduled run (readout, 2026-12-15)

Status: completed. The first timer-triggered run exists and is fully enumerated below.
Scope: read-only. No workflow was edited, no run was triggered, nothing was pushed.

## 1. Which workflow W14 is

- **W14 = `Weekly cross-side action gate`**, `.github/workflows/cross-side-actions-weekly.yml` in `rain6fish/KeelBase` (the TypeScript repository). The mapping is stated in the header of `scripts/check-cross-side-actions.mjs`: "Cross-side audit-action gate (W14, option B1)".
- `KeelBase-Vue-Pro` has **no scheduled workflow at all** (no `schedule:` key in any file under `.github/workflows/`), so W14 is not there.
- Cron: `37 3 * * 1` — every **Monday 03:37 UTC** (11:37 Beijing).
- Next nominal trigger: **2026-12-21 03:37 UTC** (11:37 Beijing). See §4 for the observed scheduler delay, which may shift actual dispatch by many hours.

## 2. The scheduled run

| Item | Value |
| --- | --- |
| Run id | **49378903233** |
| Event | `schedule` (first and only timer-triggered run of this workflow) |
| Conclusion | **failure** |
| Created / started | 2026-12-14T19:57:46Z |
| Updated (finished) | 2026-12-14T19:57:58Z |
| Total duration | **12 s** |
| Head | `2259841a` — "merge(ai): land the A1 regression test", 2026-12-14T18:59:36Z, branch `main` |
| URL | https://github.com/rain6fish/KeelBase/actions/runs/49378903233 |

Full run history of this workflow (3 runs, previously known two manual successes):

| Run id | Event | Conclusion | Created (UTC) | Duration |
| --- | --- | --- | --- | --- |
| 49378903233 | schedule | **failure** | 2026-12-14T19:57:46Z | 12 s |
| 48907660181 | workflow_dispatch | success | 2026-12-12T00:41:54Z | 58 s |
| 48901585262 | workflow_dispatch | success | 2026-12-11T23:53:47Z | 65 s |

## 3. All jobs and steps

The workflow defines a single job. Job id 151971829859, duration 9 s (19:57:49Z → 19:57:58Z).

| # | Step | Result | Time (UTC) |
| --- | --- | --- | --- |
| 1 | Set up job | success | 19:57:49–51 |
| 2 | Run actions/checkout@v5 | success | 19:57:51–53 |
| 3 | Check out the sibling runtime (KeelBase4J) | success | 19:57:53–54 |
| 4 | Run actions/setup-node@v5 | success | 19:57:54–55 |
| 5 | Fail with a clear message when a named test artifact is missing | success | 19:57:55 |
| 6 | The TypeScript main row matches its contract pin | success | 19:57:55 |
| 7 | **The Java rows match the 4J release pins** | **failure** | 19:57:55 |
| 8 | Run `check-cross-side-actions.mjs --java java-repo` | skipped | 19:57:55 |
| 9 | Run the gate's own regression tests | skipped | 19:57:55 |
| 10 | Run the root CLI suite | skipped | 19:57:55 |
| 11 | Run actions/setup-java@v6 | skipped | 19:57:55 |
| 12 | Run the four TypeScript specs the design names | skipped | 19:57:55 |
| 13 | Run `AuditActionTest` in the sibling runtime | skipped | 19:57:55 |
| 24 | Post Run actions/setup-node@v5 | skipped | 19:57:55 |
| 25 | Post Check out the sibling runtime | success | 19:57:55 |
| 26 | Post Run actions/checkout@v5 | success | 19:57:55–56 |
| 27 | Complete job | success | 19:57:56 |

Totals: **9 success, 1 failure, 7 skipped**. Non-success jobs: 1 of 1 — attributed in §4.

## 4. Attribution of the non-success

Step 7 runs `node scripts/sync-4j-matrix.mjs --check --4j java-repo` and exits 1:

- Both `README.md` and `README.zh-CN.md` Java compatibility rows no longer match the pins read from the sibling's release tags.
- Expected (from 4J tags): a new row `` `v0.1.23` | **v1.28.0** ``, and the `v0.1.22` row demoted to "superseded"; the `main, unreleased | v1.28.0` row already matches.
- Present: the newest row is still `` `v0.1.22` | **v1.24.0** ``, with no `v0.1.23` row.
- Timeline: 4J tag `v0.1.23` was created 2026-12-14 19:54:06 +0800 (11:54:06 UTC), with no corresponding KeelBase push, so the tables had not been regenerated.

Classification: **genuine but benign documentation drift** — exactly the cross-repository drift this weekly gate exists to catch (a Java-side release that a push-gated check cannot see). It is not a runtime defect and not a workflow-configuration defect. Fix: `node scripts/sync-4j-matrix.mjs --write --4j <KeelBase4J checkout>` and commit the two READMEs (not done here — read-only task).

Consequence: steps 8–13 were skipped, so **the gate body itself** (cross-side action comparison, its regression tests, root CLI suite, the four TypeScript specs, `AuditActionTest`) has still not executed on a schedule. There is no scheduled evidence for those checks yet.

Timing anomaly:

- Nominal slot **2026-12-14 03:37 UTC**; actual dispatch **19:57:46 UTC** — **+16 h 20 min**.
- Same-repository comparison on the same day shows the scheduler is late repo-wide: `image-scan-weekly` (nominal 04:17 UTC) ran at 20:44:55Z (+16 h 28 min); `codeql` (nominal 04:23 UTC) ran at 21:10:36Z (+16 h 48 min); `p019-readings-nightly` and `dependabot-merge` also show multi-hour lag. Order among the three Monday crons was preserved (03:37 → 19:57, 04:17 → 20:44, 04:23 → 21:10).
- Conclusion: repository-level GitHub Actions scheduling delay, not a W14-specific problem. Cause not derivable from the run record; GitHub documents schedule delays under load.

## 5. Local reproduction

- `node scripts/sync-4j-matrix.mjs --check --4j D:/Rain6fish/KeelBase4J` → **exit 1** with the identical diff (the local 4J checkout carries tag `v0.1.23`).
- The workflow file is unchanged between the run's head and the local `main`, so the local check is representative.

## 6. Verdict for BL-08

- Acceptance criterion met: run id + per-job readout (all jobs enumerated, not just the web table's first 12 rows) + total duration; the single non-success is attributed.
- Caveat: the first scheduled run stopped at a precondition (step 7), so the gate body has no timed-run evidence yet. After the matrix tables are regenerated, the next scheduled run (nominal 2026-12-21 03:37 UTC, likely dispatched several hours later) should be read for a green gate body — still inside the 2026-12-28 deadline.
- Nothing was changed, triggered, or pushed.

Evidence commands:

```bash
gh run list --workflow cross-side-actions-weekly.yml --limit 30 \
  --json databaseId,event,conclusion,createdAt,updatedAt,headSha,url
gh run view 49378903233 --json jobs
gh run view 49378903233 --log-failed
node scripts/sync-4j-matrix.mjs --check --4j <KeelBase4J checkout>
```

---

# BL-08 — W14 每周工作流：首次真实定时运行读数（2026-12-15）

状态：已完成。首次由定时器触发的运行已经存在，下面逐项列全。
范围：只读。未改工作流、未触发运行、未推送。

## 1. W14 是哪一个工作流

- **W14 = `Weekly cross-side action gate`**，即 `rain6fish/KeelBase`（TypeScript 仓）的 `.github/workflows/cross-side-actions-weekly.yml`。依据是 `scripts/check-cross-side-actions.mjs` 文件头写的 "Cross-side audit-action gate (W14, option B1)"。
- `KeelBase-Vue-Pro` **没有任何定时工作流**（`.github/workflows/` 下没有 `schedule:` 键），所以 W14 不在那边。
- cron：`37 3 * * 1` —— 每周一 **03:37 UTC**（北京时间 11:37）。
- 下一次名义触发：**2026-12-21 03:37 UTC**（北京时间 11:37）。实际派发可能因调度延迟晚很多小时，见 §4。

## 2. 定时运行

| 项 | 值 |
| --- | --- |
| run id | **49378903233** |
| 事件 | `schedule`（该工作流首次、也是唯一一次定时触发） |
| 结论 | **failure** |
| 创建 / 开始 | 2026-12-14T19:57:46Z |
| 结束 | 2026-12-14T19:57:58Z |
| 总耗时 | **12 秒** |
| 运行提交 | `2259841a`——"merge(ai): land the A1 regression test"，2026-12-14T18:59:36Z，分支 `main` |
| 链接 | https://github.com/rain6fish/KeelBase/actions/runs/49378903233 |

该工作流的全部运行记录（共 3 次，此前已知的两次手工 success 如下）：

| run id | 事件 | 结论 | 创建时间（UTC） | 耗时 |
| --- | --- | --- | --- | --- |
| 49378903233 | schedule | **failure** | 2026-12-14T19:57:46Z | 12 秒 |
| 48907660181 | workflow_dispatch | success | 2026-12-12T00:41:54Z | 58 秒 |
| 48901585262 | workflow_dispatch | success | 2026-12-11T23:53:47Z | 65 秒 |

## 3. 全部 job 与步骤

工作流只定义了一个 job。job id 151971829859，耗时 9 秒（19:57:49Z → 19:57:58Z）。

| # | 步骤 | 结果 | 时间（UTC） |
| --- | --- | --- | --- |
| 1 | Set up job | success | 19:57:49–51 |
| 2 | Run actions/checkout@v5 | success | 19:57:51–53 |
| 3 | 检出同级运行时（KeelBase4J） | success | 19:57:53–54 |
| 4 | Run actions/setup-node@v5 | success | 19:57:54–55 |
| 5 | 缺少点名测试构件时明确报错 | success | 19:57:55 |
| 6 | TypeScript main 行与契约 pin 一致 | success | 19:57:55 |
| 7 | **Java 行与 4J 发布 pin 一致** | **failure** | 19:57:55 |
| 8 | 运行 `check-cross-side-actions.mjs --java java-repo` | skipped | 19:57:55 |
| 9 | 运行门禁自身回归测试 | skipped | 19:57:55 |
| 10 | 运行根 CLI 全量套件 | skipped | 19:57:55 |
| 11 | Run actions/setup-java@v6 | skipped | 19:57:55 |
| 12 | 运行设计点名的四个 TypeScript spec | skipped | 19:57:55 |
| 13 | 在同级运行时运行 `AuditActionTest` | skipped | 19:57:55 |
| 24 | Post Run actions/setup-node@v5 | skipped | 19:57:55 |
| 25 | Post 检出同级运行时 | success | 19:57:55 |
| 26 | Post Run actions/checkout@v5 | success | 19:57:55–56 |
| 27 | Complete job | success | 19:57:56 |

合计：**9 个 success、1 个 failure、7 个 skipped**。非 success 的 job 为 1 个（共 1 个），归因见 §4。

## 4. 非 success 归因

第 7 步执行 `node scripts/sync-4j-matrix.mjs --check --4j java-repo`，退出码 1：

- `README.md` 与 `README.zh-CN.md` 的 Java 兼容矩阵行，与从同级仓发布 tag 读出的 pin 不再一致。
- 期望（来自 4J tag）：新增一行 `` `v0.1.23` | **v1.28.0** ``，并把 `v0.1.22` 行改标为"已被取代"；`main，未发布 | v1.28.0` 行本来就一致。
- 现状：最新行仍是 `` `v0.1.22` | **v1.24.0** ``，没有 `v0.1.23` 行。
- 时间线：4J 的 `v0.1.23` tag 创建于 2026-12-14 19:54:06 +0800（11:54:06 UTC），KeelBase 侧没有相应推送，于是两张表没被重写。

定性：**真实但无害的文档漂移** —— 正是这道每周门禁要抓的跨仓漂移（Java 侧发布，推送触发的检查看不见）。它不是运行时缺陷，也不是工作流配置缺陷。修法：`node scripts/sync-4j-matrix.mjs --write --4j <KeelBase4J checkout>` 后提交两张 README（本次为只读任务，未执行）。

后果：第 8–13 步被跳过，因此**门禁主体**（跨侧动作比对、其回归测试、根 CLI 套件、四个 TypeScript spec、`AuditActionTest`）至今还没有在定时运行里执行过，这部分暂无定时证据。

触发时间异常：

- 名义时点 **2026-12-14 03:37 UTC**，实际派发 **19:57:46 UTC** —— **晚 16 小时 20 分**。
- 同日同仓对比显示是仓库级延迟：`image-scan-weekly`（名义 04:17 UTC）实际 20:44:55Z 触发（晚 16 小时 28 分）；`codeql`（名义 04:23 UTC）实际 21:10:36Z（晚 16 小时 48 分）；`p019-readings-nightly` 与 `dependabot-merge` 同样晚数小时。三个周一 cron 的先后顺序保持一致（03:37 → 19:57，04:17 → 20:44，04:23 → 21:10）。
- 结论：GitHub Actions 仓库级调度延迟，不是 W14 自身问题。原因无法从运行记录判定；GitHub 官方文档承认高负载下计划任务会延迟。

## 5. 本地复现

- `node scripts/sync-4j-matrix.mjs --check --4j D:/Rain6fish/KeelBase4J` → **退出码 1**，diff 与 CI 完全一致（本地 4J 检出带 `v0.1.23` tag）。
- 运行提交与本地 `main` 之间工作流文件没有变化，故本地检查可代表当次 CI。

## 6. BL-08 判定

- 验收判据满足：给出 run id + 逐 job 读数（枚举了全部 job，没有只看网页前 12 行）+ 总耗时；唯一的非 success 已归因。
- 保留意见：首次定时运行停在前置条件（第 7 步），门禁主体尚无定时证据。矩阵表重写之后，下一次定时运行（名义 2026-12-21 03:37 UTC，实际可能晚数小时）应再读一次门禁主体是否全绿 —— 仍在 2026-12-28 截止期内。
- 本次未改动、未触发、未推送任何东西。

取证命令：

```bash
gh run list --workflow cross-side-actions-weekly.yml --limit 30 \
  --json databaseId,event,conclusion,createdAt,updatedAt,headSha,url
gh run view 49378903233 --json jobs
gh run view 49378903233 --log-failed
node scripts/sync-4j-matrix.mjs --check --4j <KeelBase4J checkout>
```
