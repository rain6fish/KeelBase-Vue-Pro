# AI1 knowledge gate wired into `scripts/gates.mjs` / AI1 知识库门接入 `scripts/gates.mjs`

**Status.** Written 2026-12-04 on branch `claude/gates-knowledge-1204`, cut from
`claude/ai1-knowledge-gate-1204` (`7e24a65a7b`) so the knowledge scenario and this entry travel together.
Local commit only; nothing pushed, merged or tagged. No product code, schema, seed or container was
changed. **This branch must merge together with `claude/ai1-knowledge-gate-1204`**: the entry names
`scripts/run-ai1-knowledge-scenarios.mjs`, which that branch adds.

## 0. Correction: the file is in this repository, not in KeelBase

The brief said "wire KeelBase's `scripts/gates.mjs`" and "do not change Vue-Pro". Both cannot hold:

- `D:/Rain6fish/KeelBase` at `origin/main bf05f6ba` has **no** `scripts/gates.mjs`. A clean worktree cut
  from that commit was searched; its tree carries `Server-NestJS`, `Web-Admin-*` and `Front-Flutter`, with
  no `scripts/` root.
- The gate runner that carries `ai1-tests` at `:331-343` is **this repository's**
  `scripts/gates.mjs` (1137 lines before this change).
- KeelBase's nearest equivalent is `scripts/check-all.mjs` plus the `check:*` entries in its
  `package.json`: static gates only, with no ai1 or knowledge entry. `scripts/delivery-baseline.sh`
  step (b) runs that KeelBase-local `check:all`, not this repository's runner.

The parent session ruled: wire this repository's `gates.mjs`, leave KeelBase untouched, and add no
cross-repository gate. The original brief's repository attribution was wrong.

## 1. What changed

| File | Change |
|---|---|
| `scripts/gates.mjs` | Adds the `ai1-knowledge` entry (`prereq: ai1-embedding`, `undecidedExitCode: 2`), a sixth prerequisite class with its detector, and the `LOCAL_ONLY` declaration. Header counts and alignment updated; no other gate changed. |
| `scripts/gates.test.mjs` | Updates the prerequisite-class set, the undecided-code set and the `LOCAL_ONLY` assertion; adds the knowledge gate's three-outcome test, a basename-sync test against `run-all-scenarios.sh`, and detector tests that prove no value is printed. |
| `handoff/gates-knowledge-1204.md` | This file. |

## 2. The wiring

- **Entry.** `{ id: 'ai1-knowledge', job: 'real-stack-gates', prereq: 'ai1-embedding',
  undecidedExitCode: 2, cmd: ['node', 'scripts/run-ai1-knowledge-scenarios.mjs'] }`.
- **Prerequisite.** `detectAi1Embedding()` accepts exactly the two shapes the gate itself accepts:
  `AI1_EMBEDDING_MODEL_ID` set, or all three of `AI1_EMBEDDING_BASE_URL`, `AI1_EMBEDDING_API_KEY` and
  `AI1_EMBEDDING_MODEL` set. It reads presence only; no value appears in `detail` or `fix`.
- **Local-only.** The gate is declared in `LOCAL_ONLY` with a reason and named in the file header, which
  is the repository's existing mechanism for an entry CI does not run. CI's `real-stack-gates` job has a
  stack but no embedding endpoint and no committed deterministic stub, so a step there would exit 2 and
  read as a red step. Adding it to CI requires the stub, not just the step.
- **Key handling.** The embedding variables reach the child through `process.env`; they are not repeated
  in `gate.env` and never written into the manifest or any committed file.
- **One basename.** `run-ai1-knowledge-scenarios.mjs` is the name in `run-all-scenarios.sh`'s `ORDER`,
  in this entry, and in the test that asserts they agree.

## 3. Three results

| What the gate reports | Runner verdict | Printed | Effect on the run |
|---|---|---|---|
| exit 0 | pass | `exit 0` | green |
| exit 2 (declared as `undecidedExitCode`) | undecided | `SKIP exit 2 … 判不了（未核验，不是断言失败）` | never green; normal mode exits 0, `--require-all` exits 2 |
| exit 1 (or any undeclared code) | fail | `exit N` | red; the run exits 1 |
| prerequisite missing | skipped before spawn | `SKIP … <reason>` plus the fix | never green; counted as 未跑, not passed |

A missing stack is **not** a skip: with an embedding model configured but no host, the gate exits 1 and
stays red, the same contract the scenario gate documents.

## 4. Readings taken 2026-12-04 (local, 13:14 +08)

| Check | Reading |
|---|---|
| `node --check scripts/gates.mjs` / `gates.test.mjs` | OK |
| `node --test scripts/gates.test.mjs` | **26 pass, 0 fail** (0.12 s) |
| `node --test scripts/run-all-scenarios.test.mjs` | **2 pass, 0 fail** (2.7 s) |
| `node scripts/gates.mjs --list` | 39 gates; the line reads `ai1-embedding ai1-knowledge  node scripts/run-ai1-knowledge-scenarios.mjs` |
| Gate, no `AI1_EMBEDDING_*` and no `HOST_URL` | exit **2**: the `SKIP 没有嵌入模型可用 …` line, then `READING embedding=not-configured` |
| Gate, `AI1_EMBEDDING_MODEL_ID=1`, `HOST_URL=http://127.0.0.1:48199` (closed) | exit **1**: `FAIL 宿主在跑（/app/capabilities 200） — expected [200], got [0]`, then `start the host first:` |
| Containers | none started; no stack was brought up |

## 5. What was not run

- The **green path** (knowledge base create through search) has no reading: it needs a live host and an
  embedding endpoint, and this machine refuses `docker run` / `exec` for a bypass-permissions session
  between 05:00 and 19:00. The unit test covers only the exit-code mapping.
- A **full** `node scripts/gates.mjs` run was not taken; it would run the Maven and UI gates as well.
  The parity and manifest tests above read the same list.
- **CI** behaviour is not observed. The entry is local-only precisely so CI's `gates.test.mjs` parity
  stays green; the first CI run after a merge will confirm it.

## 6. Merge note

Merge `claude/ai1-knowledge-gate-1204` first, then this branch (or merge them together). The entry's
script exists only on that branch; on its own this branch would name a missing file and
`every gate names a script that exists` would turn red.

---

# 中文

**状态。** 2026-12-04 写于分支 `claude/gates-knowledge-1204`，自 `claude/ai1-knowledge-gate-1204`
（`7e24a65a7b`）起，使知识库场景与这条门条目同行。仅本地提交，未推送、未合并、未打 tag。未改产品代码、
schema、种子或容器。**本分支须与 `claude/ai1-knowledge-gate-1204` 一并合入**：条目点名的
`scripts/run-ai1-knowledge-scenarios.mjs` 由那个分支新增。

## 零、纠错：文件在本仓，不在 KeelBase

原简报说「在 KeelBase 的 `scripts/gates.mjs` 接线」且「不改 Vue-Pro」，两条无法同时成立：

- `D:/Rain6fish/KeelBase` 的 `origin/main bf05f6ba` 上**没有** `scripts/gates.mjs`。从该提交切出的干净
  worktree 已检索过；它的树是 `Server-NestJS`、`Web-Admin-*`、`Front-Flutter`，没有脚本根目录。
- 带 `ai1-tests`（`:331-343`）的那个门禁运行器是**本仓**的 `scripts/gates.mjs`（改动前 1137 行）。
- KeelBase 最接近的东西是 `scripts/check-all.mjs` 加其 `package.json` 的 `check:*`：纯静态门禁，没有
  ai1 或 knowledge 条目；`scripts/delivery-baseline.sh` 的 (b) 步跑的是 KeelBase 本地那份 `check:all`，
  不是本仓的 runner。

父会话裁决：改本仓的 `gates.mjs`，KeelBase 不动，也不新增跨仓门。原简报把仓库归属写错了。

## 一、改了什么

| 文件 | 改动 |
|---|---|
| `scripts/gates.mjs` | 新增 `ai1-knowledge` 条目（`prereq: ai1-embedding`、`undecidedExitCode: 2`）、第六类前置及其探测器、`LOCAL_ONLY` 声明。文件头的类数与对齐同步更新；其余门禁一字未动。 |
| `scripts/gates.test.mjs` | 更新前置类集合、未决码集合与 `LOCAL_ONLY` 断言；新增知识门三结果用例、与 `run-all-scenarios.sh` 的 basename 一致性用例，以及证明不打印任何值的探测器用例。 |
| `handoff/gates-knowledge-1204.md` | 本文件。 |

## 二、接线方式

- **条目。** `{ id: 'ai1-knowledge', job: 'real-stack-gates', prereq: 'ai1-embedding',
  undecidedExitCode: 2, cmd: ['node', 'scripts/run-ai1-knowledge-scenarios.mjs'] }`。
- **前置。** `detectAi1Embedding()` 与门自己接受的两种给法逐字同义：`AI1_EMBEDDING_MODEL_ID` 有值，或
  `AI1_EMBEDDING_BASE_URL`、`AI1_EMBEDDING_API_KEY`、`AI1_EMBEDDING_MODEL` 三样齐。它只看有没有，
  `detail` 与 `fix` 里不出现任何值。
- **本地-only。** 本门登记在 `LOCAL_ONLY`、理由写全、并在文件头点名 —— 这是本仓既有的「CI 不跑」机制。
  CI 的 `real-stack-gates` job 有栈，却没有嵌入端点、也没有入库的确定性 stub，加一步只会以 exit 2 收场、
  读起来像红。要接进 CI，先得有 stub，而不只是那一步。
- **密钥。** 嵌入变量经 `process.env` 传给子进程；不在 `gate.env` 里重复，也不写进清单或任何入库文件。
- **一处 basename。** `run-ai1-knowledge-scenarios.mjs` 在 `run-all-scenarios.sh` 的 `ORDER`、本条目与
  断言二者一致的测试里同名。

## 三、三种结果

| 门的报法 | runner 判定 | 打印 | 对整轮的影响 |
|---|---|---|---|
| exit 0 | pass | `exit 0` | 绿 |
| exit 2（已声明 `undecidedExitCode`） | undecided | `SKIP exit 2 … 判不了（未核验，不是断言失败）` | 绝不判绿；正常模式退 0，`--require-all` 退 2 |
| exit 1（或任何未声明的码） | fail | `exit N` | 红；整轮退 1 |
| 前置缺失 | spawn 前跳过 | `SKIP … <原因>` 加补法 | 绝不判绿；记为未跑，不算通过 |

**缺宿主不是跳过**：嵌入模型已配、宿主没起来时，门以 exit 1 收场、照样红 —— 与场景门自己的约定一致。

## 四、2026-12-04 取的读数（本机 13:14 +08）

| 检查 | 读数 |
|---|---|
| `node --check scripts/gates.mjs` / `gates.test.mjs` | 通过 |
| `node --test scripts/gates.test.mjs` | **26 通过 / 0 失败**（0.12 秒） |
| `node --test scripts/run-all-scenarios.test.mjs` | **2 通过 / 0 失败**（2.7 秒） |
| `node scripts/gates.mjs --list` | 39 道；该行为 `ai1-embedding ai1-knowledge  node scripts/run-ai1-knowledge-scenarios.mjs` |
| 门，无 `AI1_EMBEDDING_*`、无 `HOST_URL` | exit **2**：先打 `SKIP 没有嵌入模型可用 …`，再打 `READING embedding=not-configured` |
| 门，`AI1_EMBEDDING_MODEL_ID=1`、`HOST_URL=http://127.0.0.1:48199`（关着） | exit **1**：`FAIL 宿主在跑（/app/capabilities 200） — expected [200], got [0]`，随后 `start the host first:` |
| 容器 | 未启任何容器；未起栈 |

## 五、没跑的部分

- **绿路径**（建库到检索）没有读数：它要活的宿主与一个嵌入端点，而本机对 bypass 权限会话在 05:00–19:00
  拒绝 `docker run` / `exec`。单测只覆盖退出码映射。
- **全量** `node scripts/gates.mjs` 没有跑；它会把 Maven 与界面门禁也带上。上面的比对与清单测试读的是
  同一份清单。
- **CI** 行为未观察。本条目之所以是本地-only，正是为了让 CI 的 `gates.test.mjs` 双向断言保持绿；合入后
  第一次 CI 会确认这一点。

## 六、合并提示

先合 `claude/ai1-knowledge-gate-1204`，再合本分支（或两者一起合）。条目点名的脚本只存在于那个分支；
单独合本分支会引用一个不存在的文件，`every gate names a script that exists` 会红。
