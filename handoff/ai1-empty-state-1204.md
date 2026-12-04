# AI1 knowledge-base empty state, ai1 branch landing, work-in-tree inventory — 2026-12-04 / AI1 知识库空态、ai1 分支落盘与在途工作盘点 —— 2026-12-04

**Status.** Executed 2026-12-04 08:0x–08:3x (+08) in the isolated worktree `D:/Rain6fish/KeelBase-Vue-Pro/.claude/worktrees/ai1-empty-state-1204`, branch `ai1-empty-state-1204` cut from `origin/main` `3b7e324b17`. The product change is commit `ab362393ee` on that branch. Nothing was pushed, merged or tagged; the main checkout's uncommitted files were not touched.

**Scope.** Only assembly gap #3 from `handoff/ai1-p0-acceptance-1203.md` was implemented. Gap #4 is answered as a recommendation (§5). The ai1 branch question (§3) and the uncommitted-file inventory (§4) are read-only findings.

---

# English

## 1. Gap #3 — what was changed

The host's knowledge-base form is not in this repository: `scripts/build-host-ui.sh` fetches upstream `yudao-ui-admin-vue3` at the pinned commit `9bd6a91` and lays our delta on the disposable checkout. The delta has two directions — overlay files (new files only) and patches (edits to upstream files). The form is an upstream file, so the change ships as a **patch**, `keelbase-ui/host-patches/0010-ai1-embedding-empty-state.patch`:

- **Empty state.** On opening the create dialog the form loads the enabled embedding models (`GET /ai1/model/simple-list?type=1`, `providerId` omitted so it spans all providers). If the list loaded and is empty, an `el-alert` explains that a type=1 (embedding) model is required, names the actual route (AI Assistant → Provider → that provider's model list), and offers a button that closes the dialog and navigates to the provider page (`Ai1Provider`). The submit button is disabled in that state.
- **Actionable rejection.** Before the request, the selected model is checked against the loaded embedding list. If it is not there, an `ElMessageBox.alert` states that the model cannot be used for vectorisation, names backend code **1041001006**, says to pick an enabled embedding model, and says where to create one if none exists. The submit stops. This turns the backend's fail-closed rejection into guidance; it does not change the backend, which still refuses a non-embedding model exactly as before.
- **No contract change.** No API file, VO, controller, service or SQL is touched. `providerId` being optional on `simple-list` is the existing controller signature (`Ai1ModelController.java:89`), not a new endpoint.

A failed list load does not block creation: the empty state is only asserted after a successful load, and the backend validation remains the final word.

## 2. Test readings (2026-12-04, all +08)

| Reading | Command | Result |
|---|---|---|
| The new test | `node --test scripts/ai1-knowledge-empty-state.test.mjs` | 6 tests, 6 pass, 0 fail |
| The CI test set | `node --test $(ls scripts/*.test.mjs \| grep -Ev "^(scripts/rendered-copy-expressions.test.mjs\|scripts/rendered-copy-components.test.mjs)$")` | **406 tests, 406 pass, 0 fail** (18.9 s) |
| Patch applies on the patched checkout | `git apply --check` in `target/yudao-ui-admin-vue3` (patches 0001–0009 already applied) | clean |
| The edited SFC compiles | `@vue/compiler-sfc` 3.5.34: `parse` + `compileScript` + `compileTemplate` | OK |
| Static gates | `check-console-pages` / `check-seed-list` / `check-governance-registry` / `check-ungoverned-tool-beans` | all OK |

The new test is source-level for the repository's existing reason: this repository ships no Vue test runner, and the host checkout is disposable, so a test that mounted the SFC would pass on this machine and vanish on the next fetch. It pins the empty-state flag, the blocked submit, the 1041001006 message, the provider-page target, and that no API or backend file is in the patch. This mirrors `audit-chain-page.test.mjs` and `boundary-page.test.mjs`.

**Not verified:** the page was not rendered in a browser, and the host UI was not rebuilt end to end. The evidence above is compile-level, patch-application-level and gate-level, not a visual reading.

## 3. ai1 branch landing — what is actually unique

Facts read on 2026-12-04:

- `95c1b368d3` (seed script, first cut) and `4900683ed3` (cloud-explicit) are **not** ancestors of `origin/main`.
- `bde955bde5`'s own changes are **already on the remote**: `git show … | git patch-id --stable` gives `58318f358fddfc210c456f85f5765c2f6da46205` for both `bde955bde5` and `3b7e324b17`.
- The branch's **only unique content** is `scripts/seed-ai1-embedding-model.mjs` (+197 lines). Cherry-picking the two seed commits onto `3b7e324b17` with `git cherry-pick -n` applied cleanly and produced exactly that one added file; `node --check` passed.

**Recommendation: option A (cherry-pick the two seed commits onto a branch cut from `origin/main`, then let the owner push/PR).** Do not cherry-pick `bde955bde5` — it is the same patch as the remote commit and would duplicate it.

```bash
# from any checkout; a fresh worktree keeps the main checkout and its uncommitted handoff files untouched
git -C D:/Rain6fish/KeelBase-Vue-Pro worktree add --detach D:/Rain6fish/tmp/vuepro-ai1-main-1204 origin/main
cd D:/Rain6fish/tmp/vuepro-ai1-main-1204
git switch -c ai1-embedding-main-1204
git cherry-pick 95c1b368d3 4900683ed3
node --check scripts/seed-ai1-embedding-model.mjs
node --test $(ls scripts/*.test.mjs | grep -Ev "^(scripts/rendered-copy-expressions.test.mjs|scripts/rendered-copy-components.test.mjs)$")
# the owner pushes outside the weekday hold window:
git push origin refs/heads/ai1-embedding-main-1204
```

Risks: the two commits get new SHAs, so the acceptance document's citations (`95c1b368d3`, `4900683ed3`) become local-only — record the new SHAs in the acceptance document or here when they exist. The seed script is deliberately **not** in the seed manifest, and `check-seed-list` only classifies `sql/keelbase-*.sql`, so landing it does not create a seed-manifest obligation.

**Landed 2026-12-04.** Option A was approved and executed locally: the two commits are `f3a6971780` and `0e4920c53a` on branch `ai1-embedding-main-1204`, cut from `3b7e324b17` in worktree `D:/Rain6fish/tmp/vuepro-ai1-main-1204`. `git diff origin/main..HEAD` is the single script (+197); its blob is byte-identical to `4900683ed3`'s (`1233580f…`), `node --check` passes, `check-seed-list` passes, and the CI-equivalent suite passes **400/400**. The push is still pending: the weekday guard blocks pushes between 05:00 and 19:00, so it has to run after 19:05.

**Option B (push the branch as-is):** `git push --set-upstream origin ai1-embedding-setup-1203`. Simple and preserves the SHAs the acceptance document names, but leaves `main` without the script, and the branch tip carries a duplicate of remote content — merging it later would add a redundant documentation commit.

**Option C (merge the branch into main):** run it in a temporary worktree, never in the main checkout (which has uncommitted handoff files). `git merge --no-ff ai1-embedding-setup-1203` would bring `bde955bde5` as well, so history gains a merge whose content is already upstream. No conflict is expected (the remote change is handoff docs; the branch adds a script), but the history is noisier than A.

After A lands, the old branch can be archived and deleted only when all three branch rules hold (content on `main`, no worktree holds it, a lightweight archive tag exists).

## 4. Uncommitted files in the main checkout (read-only inventory)

Measured with `git status --porcelain`: **9 untracked + 2 modified**, not 10 untracked as briefed. `pre-push-review-1202.md` (outside the repository) already listed 7 of the 9; the two ai1 documents were created after it.

| File | Disposition | Reason |
|---|---|---|
| `handoff/ai1-rag-p0-acceptance-1202.md` | **Commit** | The plan that the 12-03 run executed; `ai1-p0-acceptance-1203.md` names it as its premise. Commit the pair together. |
| `handoff/ai1-p0-acceptance-1203.md` | **Commit** | The P0 acceptance reading and gap list; source of this task and of the ai1 branch decision. |
| `handoff/recipe-rerun-1130.md` | **Commit** | The 11-30 rerun report; referenced by the pending `abc-b-track-1127.md` correction. |
| `handoff/recipe-n1-nomination-1201.md` | **Commit** | N1 nomination sheet with the owner's 12-01 answer; referenced by `abc-b-track-1127.md`. |
| `handoff/recipe-n1-runbook-1201.md` | **Commit** | Companion runbook to the nomination sheet; they cite each other. |
| `handoff/signoff-pack-1201.md` | **Commit** | D5/D7/D8 sign-off materials; nothing else in the tree carries them. |
| `handoff/signoff-blocks-1201.md` | **Commit** | Companion to the pack; cite each other. |
| `handoff/abc-b-track-1127.md` (modified) | **Commit** | Adds dated corrections and marks a paste block as superseded; it references the two recipe files above, so it should land with them. |
| `handoff/b-line-status-1129.md` (modified) | **Commit** | Adds §6 correcting §2 (three defects fixed in `0aa7660f`, one schedule run exists). Self-contained; the correction is factual. |
| `handoff/g5-1205-onepager-1201.md` | **Hold / verify first** | A compression of tracked `g5-1205-decision-1130.md` and `g5-1205-addendum-1201.md`, with 12-01 readings. Check whether the 12-05 review pack already carries an equivalent page; if it does, discard — no information is lost because the sources are tracked. |
| `handoff/q8-q11-landing-1130.md` | **Hold / verify first** | Its conclusion is “already landed, nothing to do”. I re-ran its criterion: `3d7ba8c5` and `6d3ee2fc` are still ancestors of `KeelBase` `main`. Commit it only if the audit trail of the stale premise is wanted; otherwise discarding it changes no fact. |

None of the 11 exists under `D:/Rain6fish/handoff`, so none is a duplicate of the out-of-repo hand-off folder.

## 5. Gap #4 — minimal way to bind the console assistant to a knowledge base

**Recommendation: keep it as a runbook step, do not bind in the seed.** Reasons:

- A knowledge base's id is created at runtime; a seed cannot know it. Binding in the seed would either hard-code an id or create a KB from SQL, and the latter must also create a vector table with the embedding model's dimension — exactly the runtime work the seed is not the owner of.
- The existing seed is already safe to re-run: its `ai1_agent` upsert (`sql/keelbase-assistant-agent.sql`) updates name/introduction/provider/model/prompt/status but **not** `knowledge_base_ids`, so re-seeding after an operator binds a KB does not clear the binding.
- The minimum runbook step after §3's seed script and the UI's empty-state guidance is: create the KB (now guided), vectorise its documents, then edit “AI Assistant → Agent → 控制台助手” and pick the knowledge base, or call `PUT /admin-api/ai1/agent/update` with `id=9001`, `name`, `providerId`, `modelId` and `knowledgeBaseIds: [<kbId>]` (the VO requires name/provider/model on every update). A future knowledge gate (gap #5) can assert that the console assistant's `knowledgeBaseIds` is non-empty; that belongs to the gate's slice, not this one.

## 6. Not done / not verified

- No browser rendering and no full `build-host-ui.sh` run; the evidence is compile-, patch- and gate-level (§2).
- No push, merge, tag or release; the main checkout and the other repositories were not modified.
- The temporary worktree used for the cherry-pick dry run, `D:/Rain6fish/tmp/ai1-cp-check-1204a`, still exists: the weekday guard blocks `git worktree remove` between 05:00 and 19:00. It needs `git worktree remove --force D:/Rain6fish/tmp/ai1-cp-check-1204a` after the window, otherwise it stays listed in `git worktree list` with a staged seed-script file.
- The claim table row in `KeelBase-Private` is appended but not committed, as required.

---

# 中文

## 一、缺口 #3——改了什么

宿主的后台界面不在本仓：`scripts/build-host-ui.sh` 按钉住的提交 `9bd6a91` 拉取上游 `yudao-ui-admin-vue3`，再把我们的增量铺到那份一次性检出上。增量有两个方向——覆盖文件（只新增）与补丁（改上游文件）。表单是上游文件，故本次以**补丁**交付：`keelbase-ui/host-patches/0010-ai1-embedding-empty-state.patch`。

- **空状态。** 打开新增弹窗时先取启用的嵌入模型列表（`GET /ai1/model/simple-list?type=1`，不传 `providerId` 即跨全部供应商）。若列表取成功且为空，用 `el-alert` 说明必须有一个 type=1（嵌入）模型，写清实际路径（AI 助手 → 供应商 → 该供应商的模型列表），并给出一个按钮：关闭弹窗、跳到供应商页（`Ai1Provider`）。此时「确定」按钮禁用。
- **可操作拒绝。** 提交前按已加载的嵌入模型列表核对所选模型；不在列表里就弹出 `ElMessageBox.alert`：说明该模型不能用于向量化、点明后端错误码 **1041001006**、要求改选一个启用的嵌入模型、没有可选项时说明去哪里创建，并中止提交。这把后端「失败关闭」的拒绝翻译成引导；后端一行未改，非嵌入模型照旧被拒。
- **不动契约。** 未碰任何 API 文件、VO、控制器、服务或 SQL。`simple-list` 的 `providerId` 本来就可选（`Ai1ModelController.java:89`），不是新接口。

列表取失败不阻断创建：只有取成功才据此判断「没有可用模型」，最终判据仍是后端校验。

## 二、测试读数（2026-12-04，均为 +08）

| 读数 | 命令 | 结果 |
|---|---|---|
| 新增测试 | `node --test scripts/ai1-knowledge-empty-state.test.mjs` | 6 项，6 过，0 失败 |
| CI 同款测试集 | `node --test $(ls scripts/*.test.mjs \| grep -Ev "^(scripts/rendered-copy-expressions.test.mjs\|scripts/rendered-copy-components.test.mjs)$")` | **406 项，406 过，0 失败**（18.9 秒） |
| 补丁可应用 | 在 `target/yudao-ui-admin-vue3`（已应用 0001–0009）里 `git apply --check` | 干净 |
| 改后组件可编译 | `@vue/compiler-sfc` 3.5.34：`parse` + `compileScript` + `compileTemplate` | 通过 |
| 静态门禁 | `check-console-pages` / `check-seed-list` / `check-governance-registry` / `check-ungoverned-tool-beans` | 全部通过 |

新测试停在源码层，理由与仓库既有页面测试相同：本仓不带 Vue 测试运行器，宿主检出又是一次性的，挂载 SFC 的测试只会在本机绿、下次取树就没了。它钉住空状态标志、被禁用的提交、1041001006 的提示文案、跳转目标，以及补丁里不含任何 API 或后端文件——与 `audit-chain-page.test.mjs`、`boundary-page.test.mjs` 同形。

**未验证：** 没有在浏览器里渲染，也没有完整重建宿主界面。上面是编译级、补丁应用级与门禁级证据，不是视觉读数。

## 三、ai1 分支落盘——真正独有的内容

2026-12-04 读数：

- `95c1b368d3`（种子脚本初版）与 `4900683ed3`（云端显式）**不是** `origin/main` 的祖先。
- `bde955bde5` 自身的改动**已在远端**：`git show … | git patch-id --stable` 对 `bde955bde5` 与 `3b7e324b17` 得到同一个 `58318f358fddfc210c456f85f5765c2f6da46205`。
- 分支**唯一独有**的内容是 `scripts/seed-ai1-embedding-model.mjs`（+197 行）。在 `3b7e324b17` 上 `git cherry-pick -n` 两笔种子提交无冲突，结果恰好只新增这一个文件；`node --check` 通过。

**建议：选项 A——从 `origin/main` 切分支、cherry-pick 两笔种子提交，再由所有者推送/提 PR。** 不要 cherry-pick `bde955bde5`：它与远端提交是同一补丁，pick 过来只会复制一份。

```bash
# 任意检出皆可；用新 worktree，避免动主检出与它未提交的 handoff 文件
git -C D:/Rain6fish/KeelBase-Vue-Pro worktree add --detach D:/Rain6fish/tmp/vuepro-ai1-main-1204 origin/main
cd D:/Rain6fish/tmp/vuepro-ai1-main-1204
git switch -c ai1-embedding-main-1204
git cherry-pick 95c1b368d3 4900683ed3
node --check scripts/seed-ai1-embedding-model.mjs
node --test $(ls scripts/*.test.mjs | grep -Ev "^(scripts/rendered-copy-expressions.test.mjs|scripts/rendered-copy-components.test.mjs)$")
# 工作日禁推窗口之外，由所有者推送：
git push origin refs/heads/ai1-embedding-main-1204
```

风险：两笔提交会换新 SHA，验收件里引用的 `95c1b368d3`、`4900683ed3` 就只在本地还能对上——新 SHA 出来时，回填到验收件或本页。种子脚本**刻意不**进种子清单，而 `check-seed-list` 只归类 `sql/keelbase-*.sql`，故它落地不会新增清单义务。

**2026-12-04 已落盘。** 方案 A 获批并已在本地执行：两笔为 `f3a6971780`、`0e4920c53a`，在从 `3b7e324b17` 切出的分支 `ai1-embedding-main-1204` 上（worktree `D:/Rain6fish/tmp/vuepro-ai1-main-1204`）。`git diff origin/main..HEAD` 只有那一个脚本（+197）；其 blob 与 `4900683ed3` 的逐字节相同（`1233580f…`），`node --check` 通过，`check-seed-list` 通过，CI 同款测试 **400/400**。推送仍待进行：工作日 05:00–19:00 守卫禁推，须在 19:05 之后执行。

**选项 B（原样推分支）：** `git push --set-upstream origin ai1-embedding-setup-1203`。简单、保留验收件点名的 SHA，但 `main` 上仍没有该脚本；且分支末端带着一份与远端重复的内容，日后合并会多出一个冗余的文档提交。

**选项 C（把分支合进 main）：** 必须在临时 worktree 里做，绝不在主检出（它有无提交的 handoff 文件）。`git merge --no-ff ai1-embedding-setup-1203` 会把 `bde955bde5` 一并带进，历史里多出一个内容已在上游的合并。预计不会冲突（远端改的是 handoff 文档，分支加的是脚本），但历史比 A 乱。

A 落地后，旧分支要按三条判据同时成立才可归档删除（内容已在 `main`、无 worktree 持有、有轻量归档标签）。

## 四、主检出未提交文件（只读盘点）

`git status --porcelain` 实测：**未跟踪 9 个 + 修改 2 个**，不是简报说的 10 个未跟踪。仓外的 `pre-push-review-1202.md` 已列过其中 7 个；两份 ai1 文档是它之后才建的。

| 文件 | 处置 | 理由 |
|---|---|---|
| `handoff/ai1-rag-p0-acceptance-1202.md` | **提交** | 12-03 那次运行所执行的就是这份方案；`ai1-p0-acceptance-1203.md` 以它为前件。两件一并提交。 |
| `handoff/ai1-p0-acceptance-1203.md` | **提交** | P0 验收读数与缺口清单；本任务与 ai1 分支决定的来源。 |
| `handoff/recipe-rerun-1130.md` | **提交** | 11-30 复跑报告；被待提交的 `abc-b-track-1127.md` 修正引用。 |
| `handoff/recipe-n1-nomination-1201.md` | **提交** | N1 具名提名单，含所有者 12-01 的答复；被 `abc-b-track-1127.md` 引用。 |
| `handoff/recipe-n1-runbook-1201.md` | **提交** | 提名件的配套手册，两者互相引用。 |
| `handoff/signoff-pack-1201.md` | **提交** | D5/D7/D8 签字前材料；树里没有别处承载。 |
| `handoff/signoff-blocks-1201.md` | **提交** | 与 pack 配套，互相引用。 |
| `handoff/abc-b-track-1127.md`（修改） | **提交** | 加了带日期的更正、并把一段粘贴稿标成已过时；它引用上面两份 recipe 件，应一起落地。 |
| `handoff/b-line-status-1129.md`（修改） | **提交** | 新增 §6 更正 §2（三处缺陷已在 `0aa7660f` 修好、存在一次 schedule 运行）。内容自洽、属事实更正。 |
| `handoff/g5-1205-onepager-1201.md` | **待核** | 它是两份受跟踪 g5 文档（`g5-1205-decision-1130.md`、`g5-1205-addendum-1201.md`）的压缩件，读数是 12-01 的。先核 12-05 复核包是否已有等价页；有则丢弃——源文件都在，不丢信息。 |
| `handoff/q8-q11-landing-1130.md` | **待核** | 结论是「已落地、无需动作」。我复跑了它的判据：`3d7ba8c5`、`6d3ee2fc` 仍是 `KeelBase` `main` 的祖先。只有想保留「旧前提已核」的审计痕迹才提交，否则丢弃不改变任何事实。 |

这 11 份在 `D:/Rain6fish/handoff` 都没有同名副本，不是仓外交接目录的重复件。

## 五、缺口 #4——把 console 助手绑到知识库的最小做法

**建议：留作 runbook 步骤，不在种子里绑定。** 理由：

- 知识库 id 是运行期建出来的，种子无从预知。在种子里绑定，要么写死一个 id，要么用 SQL 建库；后者还必须按嵌入模型的维度建向量表，正是种子不该承担的运行期工作。
- 现有种子本来就适合重跑：`ai1_agent` 的 upsert（`sql/keelbase-assistant-agent.sql`）只更新 name/introduction/provider/model/prompt/status，**不碰** `knowledge_base_ids`，故操作员绑定之后再灌种子不会把绑定清掉。
- 在第三节的种子脚本与界面空态引导之后，最小步骤是：建知识库（现在有引导）、把文档向量化，然后到「AI 助手 → 智能体 → 控制台助手」选中知识库并保存；或调 `PUT /admin-api/ai1/agent/update`，带 `id=9001`、`name`、`providerId`、`modelId` 与 `knowledgeBaseIds: [<kbId>]`（该 VO 每次更新都要求这三个必填字段）。将来知识库门禁（缺口 #5）可以断言 console 助手的 `knowledgeBaseIds` 非空；那属于门禁那一片，不属于本次。

## 六、未做 / 未验证

- 没有浏览器渲染，也没有跑完整的 `build-host-ui.sh`；证据停在编译级、补丁级与门禁级（见第二节）。
- 没有推送、合并、打 tag 或发布；主检出与其它仓库均未改动。
- cherry-pick 预演用的临时 worktree `D:/Rain6fish/tmp/ai1-cp-check-1204a` 仍然存在：工作日 05:00–19:00 的守卫禁止 `git worktree remove`。窗口过后需执行 `git worktree remove --force D:/Rain6fish/tmp/ai1-cp-check-1204a`，否则它会一直挂在 `git worktree list` 里，且带着一个已暂存的种子脚本文件。
- `KeelBase-Private` 的认领行只追加、未提交，符合约定。
