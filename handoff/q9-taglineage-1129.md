# Q9 — Contract `Tag lineage` green certificate (2026-11-29)

**Verdict: GREEN. The green run already exists; no re-run was needed and none was issued.**

## Certificate

| Field | Value |
|---|---|
| Workflow | `Tag lineage` (`keelbase-contract/.github/workflows/tag-lineage.yml`, workflow id `411082611`) |
| Run | **`46108143952`** — https://github.com/rain6fish/keelbase-contract/actions/runs/46108143952 |
| Event / ref | `push` on tag `v1.24.0`; attempt 1 |
| Result | `completed` / `success`; 2026-11-28T04:34:01Z → 04:34:10Z |
| **head SHA** | **`0d45fa19b3980d2941dd0a5c0fed2be39e84ad16`** |
| Job | `The tag is on main and its commit ran CI` — success |

Gate's own verdict line, verbatim from the job log:

```
OK v1.24.0 = 0d45fa19b398 is on origin/main and has a green CI run / v1.24.0 在 origin/main 上，且有绿的 CI 运行
```

The CI run the gate accepted as load-bearing:

| Field | Value |
|---|---|
| Run | `45983270460`, workflow `CI`, event `push` to `main`, **success** |
| head SHA | `0d45fa19b3980d2941dd0a5c0fed2be39e84ad16` |
| Created | 2026-11-27T10:34:40Z |
| Jobs | `Commit messages keep the bilingual order` success; `The contract checks itself` success |

## Tag state

- `refs/tags/v1.24.0` is annotated tag object `076f2e56`, taggerdate **2026-11-28 12:33:12 +0800**, dereferencing to `0d45fa1`.
- Both remotes agree: `origin` (github) and `gitee` both advertise `076f2e56` → `0d45fa1^{}`.
- The tag message records the re-point from `0ffd8674` to `0d45fa19` and states the two trees differ only in `CONTRIBUTING.md`. Verified: `git diff 0ffd8674 0d45fa1` = `CONTRIBUTING.md | 4 ++++`.

## Why the original run was red, and what changed

`45983214965` (created 2026-11-27T10:34:17Z, head `0ffd8674`) was red on **both** attempts — attempt 2 is a manual re-run performed 2026-11-28T03:39Z, and it failed again at the same step:

```
FAIL no completed successful CI run for 0ffd86745f48… — push main, wait for CI, then tag
```

Root cause at that moment:

1. `0ffd8674` was only ever a branch tip. It headed the **tag** push, never a push to `main`; main's CI ran on the merge commit `0d45fa1` (run `45983270460`), which carried it onto main.
2. The copy of `scripts/check-tag-lineage.mjs` at `0ffd8674` had no carrier fallback — verified `git show 0ffd8674:scripts/check-tag-lineage.mjs | grep -c ancestry-path` = `0`, against `3` at `0e370fd`. So the gate could see neither a green run for the tagged commit nor any way to fall back to the commit that introduced it.

Two fixes landed, in this order:

- **2026-11-28T04:34Z** — the tag was re-pointed to `0d45fa19`, which has its own green CI run. This produced the green run `46108143952` above. (`0d45fa19` is the merge that carries `0ffd8674`; tree diff is `CONTRIBUTING.md` +4 lines.)
- **2026-11-28T05:26Z** — commit `0e370fd` added the carrier fallback, so future tags on hook-rewritten commits are judged through the push that carried them onto main (its own CI run `46112121328` is green).

## Precision for the review record

- The green certificate is a **new push-triggered run after the tag was re-pointed**, not a re-run of `45983214965`. That red run remains red at attempts 1–2.
- A literal re-run of `45983214965` re-executes the workflow **as it existed at `0ffd8674`**, which lacks the carrier fallback — it would fail again by construction. The re-run path is not how this gate reaches green.
- TAG-1's acceptance, as written in the plan, is "workflow success, or a written reason why not". The workflow is now `success` on the current `v1.24.0`. If the reviewer requires the *same run* to flip, that is not achievable without undoing the tag move that already happened — recommend recording it as green, with the re-point named.
- Stale lines: minutes §5 row 16, §十二 TAG-1 and §十四 "未核" all say the gate has not been re-run since the commit landed on main. Those were true before 2026-11-28T04:34Z; the green run postdates them.

## Boundary

Read-only. No re-run issued, nothing written to the contract repo, no tag, no push. A local `git fetch origin --tags` was run to read tag state; the working tree stayed clean and HEAD unchanged.

## Reproduce

```
gh api "repos/rain6fish/keelbase-contract/actions/workflows/tag-lineage.yml/runs?per_page=50" \
  --jq '.workflow_runs[] | [.id,.event,.conclusion,.head_sha[0:12],.created_at,.run_attempt] | @tsv'
gh run view 46108143952 --log | grep -E "OK |FAIL "
gh api repos/rain6fish/keelbase-contract/git/tags/076f2e560d059665e55b5d0bd0a64ceedaaa7692 --jq .object.sha
```

## Next step

Done 2026-11-29: the minutes (`notes/CTO每周例会/2026-11-28.md`) now record the green run `46108143952` in the §二 baseline table, §5 row 16, §十二 TAG-1, §十七 "unverified", and their English mirrors; the review's original "ran and failed" statements stay as history. Same day: the Q9 row and a new "Q9 result" paragraph in the week plan (`2026-11-28-下周开发计划.md`, both language blocks) now cite run `46108143952`; that file's uncommitted Q10 edits from another session were left as found. Nothing else is outstanding for Q9.

---

# Q9 — 契约仓 `Tag lineage` 绿证（2026-11-29）

**结论：已绿。绿 run 已经存在，不需要重跑，也没有发起重跑。**

## 绿证

| 字段 | 值 |
|---|---|
| 工作流 | `Tag lineage`（`keelbase-contract/.github/workflows/tag-lineage.yml`，workflow id `411082611`） |
| Run | **`46108143952`** — https://github.com/rain6fish/keelbase-contract/actions/runs/46108143952 |
| 事件 / ref | tag `v1.24.0` 的 `push`；第 1 次尝试 |
| 结果 | `completed` / `success`；2026-11-28T04:34:01Z → 04:34:10Z |
| **head SHA** | **`0d45fa19b3980d2941dd0a5c0fed2be39e84ad16`** |
| 作业 | `The tag is on main and its commit ran CI` —— success |

闸门自己的判定行（作业日志原文）：

```
OK v1.24.0 = 0d45fa19b398 is on origin/main and has a green CI run / v1.24.0 在 origin/main 上，且有绿的 CI 运行
```

闸门采信的承重 CI 运行：

| 字段 | 值 |
|---|---|
| Run | `45983270460`，工作流 `CI`，`push` 到 `main`，**success** |
| head SHA | `0d45fa19b3980d2941dd0a5c0fed2be39e84ad16` |
| 创建时间 | 2026-11-27T10:34:40Z |
| 作业 | `Commit messages keep the bilingual order` success；`The contract checks itself` success |

## tag 现状

- `refs/tags/v1.24.0` 是 annotated tag 对象 `076f2e56`，taggerdate **2026-11-28 12:33:12 +0800**，解引用到 `0d45fa1`。
- 两个远端一致：`origin`（github）与 `gitee` 都公布 `076f2e56` → `0d45fa1^{}`。
- tag 说明记录了从 `0ffd8674` 到 `0d45fa19` 的重指，并称两笔的树只差 `CONTRIBUTING.md`。已核：`git diff 0ffd8674 0d45fa1` = `CONTRIBUTING.md | 4 ++++`。

## 原始 run 为什么红、后来改了什么

`45983214965`（创建于 2026-11-27T10:34:17Z，head `0ffd8674`）在**两次尝试**上都是红的——第 2 次是 2026-11-28T03:39Z 的人工复跑，仍卡在同一步：

```
FAIL no completed successful CI run for 0ffd86745f48… — push main, wait for CI, then tag
```

当时的根因：

1. `0ffd8674` 一直只是分支 tip。它当过 **tag** 推送的 head，从未当过推 `main` 的 head；main 上的 CI 跑在那笔把它带进 main 的合并 `0d45fa1` 上（run `45983270460`）。
2. `0ffd8674` 处那份 `scripts/check-tag-lineage.mjs` 没有 carrier 回退——已核 `git show 0ffd8674:scripts/check-tag-lineage.mjs | grep -c ancestry-path` = `0`，而 `0e370fd` 处为 `3`。因此闸门既看不到被 tag 提交自己的绿 run，也没有回退到「带它进 main 的那笔」的路径。

两处修正按此顺序落地：

- **2026-11-28T04:34Z** —— tag 重指到 `0d45fa19`，它有自己绿的 CI。这产生了上文的绿 run `46108143952`。（`0d45fa19` 是带着 `0ffd8674` 的那笔合并；树差异只有 `CONTRIBUTING.md` +4 行。）
- **2026-11-28T05:26Z** —— 提交 `0e370fd` 加了 carrier 回退，今后打在「被钩子改写」的提交上的 tag，经带它进 main 的那次推送来判（其 CI run `46112121328` 为绿）。

## 给评审记录的口径

- 这张绿证是** tag 重指后由新推送触发的新 run**，不是 `45983214965` 的复跑。那条红 run 的第 1、2 次尝试仍是红。
- 对 `45983214965` 做字面复跑，会**按 `0ffd8674` 处的旧工作流定义**执行——那份没有 carrier 回退，按构造必然再红。复跑不是这道闸到达绿的方式。
- TAG-1 写在计划里的验收是「workflow success，或写明不重跑的理由」。当前 `v1.24.0` 上工作流已是 `success`。若评审要求**同一条 run** 翻绿，则在不撤销已经发生的 tag 重指的前提下无法做到——建议按绿记录，并写明重指这一事实。
- 已过时的行：纪要 §5 第 16 行、§十二 TAG-1、§十四「未核」都写「该提交进 main 后未取绿证」。这些在 2026-11-28T04:34Z 之前成立；绿 run 晚于它们。

## 边界

只读。未发起复跑，未写契约仓，未打 tag，未 push。仅本地跑过一次 `git fetch origin --tags` 以读 tag 状态；工作树保持干净，HEAD 未变。

## 复算命令

```
gh api "repos/rain6fish/keelbase-contract/actions/workflows/tag-lineage.yml/runs?per_page=50" \
  --jq '.workflow_runs[] | [.id,.event,.conclusion,.head_sha[0:12],.created_at,.run_attempt] | @tsv'
gh run view 46108143952 --log | grep -E "OK |FAIL "
gh api repos/rain6fish/keelbase-contract/git/tags/076f2e560d059665e55b5d0bd0a64ceedaaa7692 --jq .object.sha
```

## 下一步

2026-11-29 已完成：纪要（`notes/CTO每周例会/2026-11-28.md`）已在 §二 基线表、§5 第 16 行、§十二 TAG-1、§十七「未核」及对应英文镜像段记入绿 run `46108143952`；评审原话「跑过并红」作为历史保留。同日：周计划（`2026-11-28-下周开发计划.md`）的 Q9 行与新增的「Q9 结果」段（中英两处）已记入 run `46108143952`；该文件里另一会话未提交的 Q10 改动原样保留。Q9 本身没有别的未结项。
