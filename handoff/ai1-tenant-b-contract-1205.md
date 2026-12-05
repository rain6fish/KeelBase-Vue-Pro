# AI1 tenant-B gate — align `/get` with the endpoint's own contract / AI1 租户 B 门：把 `/get` 的期望对齐端点自身的契约

## English

**Choice.** The gate now classifies `/ai1/knowledge/get` with a new `classifyKnowledgeGet`: `code 0` with
`data:null` is the **row-level** result, `code 0` **with** a row is a **leak**, and anything else falls back
to the existing `classifyKnowledgeRead` (`header-check` / `other` / `unreadable`). `/search` keeps the
general classifier, so `1041002000` remains its row-level reading. No backend code was touched.

**Why this is the minimal fix.** The two endpoints already have two different, deliberate contracts, both
tenant-filtered by the MyBatis-Plus interceptor:

- `/get` → `Ai1KnowledgeBaseController#getKnowledgeBase` calls `knowledgeBaseService.getKnowledgeBase(id)`,
  which is just `Ai1KnowledgeBaseMapper.selectById(id)` (`Ai1KnowledgeBaseServiceImpl.java:117-119`). A
  filtered row comes back as `null`, and `buildKnowledgeBaseRespVO` maps `null` to a `null` VO
  (`Ai1KnowledgeBaseController.java:126-130`), so the wire answer is `{"code":0,"data":null,"msg":""}`.
- `/search` → `Ai1KnowledgeBaseServiceImpl#searchKnowledgeBase` (`:157-160`) calls
  `validateKnowledgeBaseExists`, which throws `KNOWLEDGE_BASE_NOT_EXISTS` (`1041002000`) when
  `selectById` finds nothing (`:120-127`), before the vector store is touched.

The 2026-12-04 run (`handoff/ai1-tenant-b-run-1204.md`) recorded exactly that: `/get` answered
`code 0 + data:null`, `/search` answered `1041002000`, every isolation assertion held, and the gate still
exited 1 because it demanded `row-level` from `/get` in the `1041002000` shape. Changing the gate to read
the endpoint's own contract removes the false red without weakening any isolation check: a real
cross-tenant read would return `code 0` **with** tenant-1's row, which now classifies as `leak` and fails
the same `check(... 'row-level', ...)`.

**What changed.** `scripts/run-ai1-tenant-b-scenarios.mjs`: new exported `classifyKnowledgeGet`; the
tenant-B `/get` probe uses it; the two check labels say "null or 1041002000 both count as row-level"; the
header comments state both contracts. `scripts/run-ai1-tenant-b-scenarios.test.mjs`: three new cases —
`/get` null → `row-level`, `/get` with a row → `leak` (and explicitly not `row-level`, i.e. the gate fails),
and `/get` still separates the header refusal from the search-style refusal. `scripts/run-all-scenarios.sh`
needed no change; the gate stays where it is.

**Readings (2026-12-05, this worktree).** `node --check` on both files: OK. `node --test
scripts/run-ai1-tenant-b-scenarios.test.mjs`: **9 tests, 9 pass, 0 fail** (87.9 ms). No live gate run: the
task forbids starting containers, and the nightly guard refuses `docker run/exec` before 19:00 for this
session. Branch `claude/ai1-tenant-b-contract-1205`, cut from `claude/ai1-knowledge-gate-1204` tip
`cfd92c3e6f`; local commit only — nothing pushed, merged or tagged.

**Not verified.** (1) A live tenant-B run where `/get` really answers `data:null` — the classifier gets
that shape from the recorded 2026-12-04 response, not from a new call. (2) A live leak scenario — the
`leak` path is covered by unit tests only; no data was planted to make tenant-B see tenant-1's row.

**Suggestion only (not implemented).** The two contracts are defensible and match the framework's admin
CRUD style (`get` returns null; `search` must validate before it touches the vector store). If a single
answer shape is ever wanted, the cheaper direction is to keep `/get` as is and have `/search` return an
empty list for a missing row — but that would drop the "not found vs empty result" signal, so the
recommendation is to leave both endpoints unchanged and treat the split as documented contract.

---

## 中文

**选择。** 门里新增 `classifyKnowledgeGet` 专门给 `/ai1/knowledge/get` 分类：`code 0` 且 `data:null` 记为
**行级**结果；`code 0` **带行** 记为**泄漏**；其余情况交回原有的 `classifyKnowledgeRead`
（`header-check` / `other` / `unreadable`）。`/search` 仍用通用分类器，`1041002000` 依旧是它的行级读数。
后端一行未改。

**为什么这是最小修法。** 两个端点本来就有两条不同且刻意的契约，且都由 MyBatis-Plus 租户拦截器收窄：

- `/get` → `Ai1KnowledgeBaseController#getKnowledgeBase` 调 `knowledgeBaseService.getKnowledgeBase(id)`，
  后者就是 `Ai1KnowledgeBaseMapper.selectById(id)`（`Ai1KnowledgeBaseServiceImpl.java:117-119`）。被租户
  过滤掉的行返回 `null`，`buildKnowledgeBaseRespVO` 把 `null` 映射成空 VO
  （`Ai1KnowledgeBaseController.java:126-130`），故线上应答是 `{"code":0,"data":null,"msg":""}`。
- `/search` → `Ai1KnowledgeBaseServiceImpl#searchKnowledgeBase`（`:157-160`）先调
  `validateKnowledgeBaseExists`，`selectById` 查不到时抛 `KNOWLEDGE_BASE_NOT_EXISTS`（`1041002000`，
  `:120-127`），根本进不到向量库。

2026-12-04 的实跑（`handoff/ai1-tenant-b-run-1204.md`）记的正是这个：`/get` 答 `code 0 + data:null`，
`/search` 答 `1041002000`，隔离相关断言全部成立，门却因要求 `/get` 以 `1041002000` 的形状回
`row-level` 而 exit 1。让门按端点自己的契约读，就去掉了这个假红，且没有放松任何一条隔离检查：真的跨租户
读到数据时，`/get` 会回 `code 0` **带 tenant-1 的行**，现在被分类成 `leak`，同一条
`check(... 'row-level', ...)` 照样判红。

**改了什么。** `scripts/run-ai1-tenant-b-scenarios.mjs`：新增导出的 `classifyKnowledgeGet`；tenant-B 的
`/get` 探针改用它；两条断言的名字改成「null 或 1041002000 均算行级」；文件头注释写明两条契约。
`scripts/run-ai1-tenant-b-scenarios.test.mjs`：新增三例 —— `/get` 空应答 → `row-level`、`/get` 带行 →
`leak`（并显式断言它不是 `row-level`，即门会红）、`/get` 仍能把头校验拒绝对检索式拒绝分开。
`scripts/run-all-scenarios.sh` 无需改动，门的位置不变。

**读数（2026-12-05，本工作树）。** 两个文件 `node --check`：OK。`node --test
scripts/run-ai1-tenant-b-scenarios.test.mjs`：**9 例、9 过、0 败**（87.9 ms）。没有实跑门：本任务禁止起
容器，且夜间守卫在本会话 19:00 前拒绝 `docker run/exec`。分支 `claude/ai1-tenant-b-contract-1205`，自
`claude/ai1-knowledge-gate-1204` tip `cfd92c3e6f` 切出；仅本地提交 —— 未推送、未合并、未打 tag。

**未验证项。**（1）活栈上 tenant-B 的 `/get` 真回 `data:null` 的那次运行 —— 分类器用的这个形状取自
2026-12-04 记录的应答，不是新一轮调用。（2）活的泄漏场景 —— `leak` 分支只有单元测试覆盖；本轮没有造数据
让 tenant-B 看见 tenant-1 的行。

**仅建议（未实施）。** 两条契约都站得住，也符合框架管理端 CRUD 的风格（`get` 查不到回 null；`search`
访问向量库前必须先校验）。若将来真要统一成一种应答形状，代价较小的是保持 `/get` 不动、让 `/search`
对查不到回空列表 —— 但那会丢掉「查不到 vs 结果为空」的信号，故建议两个端点都不改，把这一分为二当作已
documented 的契约。

---

*未推送、未合并、未打 tag；原分支 `claude/ai1-knowledge-gate-1204` 未改动。*
