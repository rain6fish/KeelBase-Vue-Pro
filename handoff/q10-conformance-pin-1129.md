# Q10 — 4J conformance scenario-pack pin, v1.2.0 → v1.5.0 (2026-11-29)

## English

**Branch / commit.** `q10/conformance-pin-v1.5.0` in worktree `bold-visvesvaraya-70f026`, commit
`d5cbe59` — two files: the "Check out the main repo's scenario packs" step in `ci.yml` and the same
step in `release.yml`, `ref: v1.2.0` → `ref: v1.5.0` in both, plus the dated bilingual raise note
above each pin. Not pushed, not merged, no assertion touched, the vendored snapshot not re-synced
(there was nothing to re-sync — see below).

**State before the change.** Both workflows pinned `rain6fish/KeelBase` at `v1.2.0` — `ci.yml` (line
265 in this tree; the weekly plan's `ci.yml:221` is an older line number, the file has grown) and
`release.yml:184`. Both are raised in this one commit, with a dated bilingual note above each pin,
because the two workflows are documented as pinning one version.

**Newest KeelBase release.** `v1.5.0` — tag object `93ccdb39`, commit `92d38267`. Gitee and GitHub
`ls-remote` agree. The local clone carried stale tags before a force-fetch (local `v1.2.0` was
`4bc49a45`, no `scenarios/`; local `v1.5.0` was `132856fd`); the remote `v1.2.0` is tag object
`f17c012b` → commit `53a5b6c` (2026-10-18).

**Core reading — the raise changes zero scenario bytes.** `v1.2.0` (`53a5b6c`) and `v1.5.0`
(`92d38267`) carry the **same** scenarios tree: `7afd765756d03653c3b9f8b9ef087c8bad2a8b9e`. The
vendored snapshot already equals it byte-for-byte (the seven `*.json` packs; upstream's `README.md`
is deliberately not vendored by `sync-vectors.sh`). So the "stale pin" is stale in *name only* — the
pinned tag was re-cut in October to a commit whose scenario corpus is the current one.

**Verified the way CI takes it.**

| Step | Command (sources are `git archive` exports of the tags) | Reading |
|---|---|---|
| scenario-pack drift gate (CI job `vector-drift`) | unmodified `scripts/sync-vectors.sh --check --contract <v1.24.0> --main <v1.5.0 scenarios>` run in `node:22-bookworm-slim` | **exit 0 — `vendored snapshot matches its sources (250 files, no drift)`** |
| contract-pin gate | `bash scripts/check-pin-lag.sh --pins-only --strict` | exit 0 — `ci.yml=v1.24.0 release.yml=v1.24.0` |
| Java consumer of the corpus | `mvn -B -pl keelbase4j-runtime -am test -Dtest=ScenarioReplayTest -Dsurefire.failIfNoSpecifiedTests=false` | **Tests run: 4, Failures: 0, Errors: 0, Skipped: 0; BUILD SUCCESS** |

(The drift check was run in Docker because this host's Git Bash takes about a minute per file in
`sync-vectors.sh`, a known cost recorded in Q2's hand-off. CI runs on Ubuntu and is unaffected.)

**Failures.** None. Every entry that the corpus cannot be served is still asserted as unservable,
not skipped: `ScenarioReplayTest` asserts the exact sets (`TRUST_UNSERVABLE`, `GOLDEN_UNSERVABLE`,
`CROSS_ENTRY_UNSERVABLE`).

**What this raise does *not* accomplish (Review 2's actual concern).** Review 2 objected that Java
and the TypeScript implementation were not comparing against the same corpus. Raising the pin to
`v1.5.0` does not close that gap in content: `v1.5.0` predates Q1's S7 corpus fix (2026-11-28), and
its `trust-proof-v1.json` still expects `keelbase-audit-evidence/4`, while KeelBase `main` after Q1
expects `/6`. The corpus becomes genuinely newer only at the first release tag that contains Q1's
fix. And even at that point Java would not go red: Java has no evidence-package producer (zero hits
for `keelbase-audit-evidence` in Java sources), and `ScenarioReplayTest` classifies `evidence_root`
as unservable by ruling — a `/4` → `/6` corpus change leaves the entry key untouched, so the Java
evidence gap stays recorded as "unservable" rather than exposed. The "same corpus" claim therefore
stays blocked on two things: a tag carrying the `/6` corpus, and a producer for the evidence package
(or an explicit boundary decision).

**A fact worth carrying into the decision.** Both pins are by version *name*, and both `v1.2.0` and
`v1.5.0` have been re-cut at the remotes. A tag pin is not an immutable content pin; today's green
depends on what the tag points at now, not on what it pointed at when it was first cut.

**Recommendation.** From the gate's standpoint this raise is safe and green, but it is a name-only
change. Adopted on 2026-11-29 (see the decision below): both `ci.yml` and `release.yml` are raised in
the same commit, with the dated bilingual note above each pin. If the goal is "the same corpus as the
TypeScript side", this raise does not reach it; the meaningful target is the first tag carrying Q1's
S7 fix, and until then the cross-language comparison should be stated as not same-source.

**Not done.** No push (ci.yml runs only on a `main` push or a PR → main, so a pushed branch would
not produce a run anyway), no merge, no snapshot re-sync, no full `mvn verify` (the pin changes zero
bytes, so the full build outcome is unchanged by construction; the direct consumer test above was run
instead).

**Logs.** `D:/Rain6fish/tmp/q10-1129/vector-drift-v1.5.0.log`,
`D:/Rain6fish/tmp/q10-1129/ScenarioReplayTest.log`.

**Decision (2026-11-29, the user).** Not merged. The branch `q10/conformance-pin-v1.5.0` (`c65ba8d`) stays local, unpushed and unmerged. The reason is the finding above: the raise is zero-byte (the remote `v1.2.0` was re-pointed to a tree identical to `v1.5.0`), and it does not close the same-source gap, since `v1.5.0` predates Q1's `/6` fix. The cross-repo gap stays with Q11.

**〔2026-11-29 confirmation: the landed state governs.〕** The user confirmed on 2026-11-29 that the landed state is authoritative. 4J `main` is at `060bd13` (both packs pinned to `v1.5.1`), which includes `d5cbe59`, and `origin/main` matches. The earlier "not merged" decision and the review note that followed are superseded; the throwaway branch `q10/conformance-pin-v1.5.0` is redundant and stays unmerged. The zero-byte and `/6` findings above are unchanged.

**Superseding decision (2026-11-29, the user).** After the report above, the user chose to adopt: both
scenario pins are raised together. The branch is now commit `d5cbe59` (both workflows, both notes).
It is still local — not pushed, not merged. The zero-byte and `/6` findings above stand unchanged;
they shape what the raise does (and does not) buy, not whether it is green.

**Final state (2026-11-29, recorded by the session that did the work).** That session received two
direct instructions from the user in sequence: "采纳，两处一起改" (adopt; change both places) and
"合到 main 并推送" (merge to main and push). Both were carried out: `main` was fast-forwarded to
`d5cbe59`, and the result was pushed — `origin/main` and `gitee/main` both read `d5cbe59`
(`git ls-remote`, verified). The "not merged" decision and the review paragraph above record earlier
judgments; the user's two instructions supersede them. Q10's change is now on `main`.

**CI evidence (2026-11-29).** GitHub Actions run `46206246050` on `main` at `d5cbe59` (push):
**completed success**, 3m23s, 11 of 11 jobs green. The decisive one for this change is "Vendored
snapshot matches its sources" — CI checked out KeelBase `v1.5.0` per the raised pin on Ubuntu and
reported no drift, matching the local Docker reading (250 files, no drift). The other jobs:
Protocol conformance (JDK 17 and JDK 25), the release-rehearsal legs (JDK 17 and JDK 25), the
contract-pin pair, the bilingual comment and commit-message gates, the two object-key gates, the
built-from-coordinate check, and the dependency scan — all success.

## 中文

**分支 / 提交。** 工作树 `bold-visvesvaraya-70f026` 上的 `q10/conformance-pin-v1.5.0`，提交
`d5cbe59` —— 两个文件：`ci.yml` 与 `release.yml` 里各自的「Check out the main repo's scenario
packs」那一步，`ref: v1.2.0` → `ref: v1.5.0`，并在两处 pin 上方各补一段带日期的双语抬动注解。
未推送、未合并、未动任何断言、未重新同步快照（也没有可同步的差异，见下）。

**改动前的现状。** 两个工作流都把 `rain6fish/KeelBase` 钉在 `v1.2.0` —— `ci.yml`（本树里是第 265 行；
周计划写的 `ci.yml:221` 是旧行号，文件后来长长了）与 `release.yml:184`。这次在同一次提交里一起抬，
并在两处 pin 上方各补一段带日期的双语注解，因为两个工作流被文档写明钉同一个版本。

**KeelBase 最新发布。** `v1.5.0` —— tag 对象 `93ccdb39`，提交 `92d38267`。Gitee 与 GitHub 的
`ls-remote` 一致。本地克隆在强制 fetch 之前标签是旧的（本地 `v1.2.0` 曾是 `4bc49a45`、没有
`scenarios/`；本地 `v1.5.0` 曾是 `132856fd`）；远端的 `v1.2.0` 是 tag 对象 `f17c012b` → 提交
`53a5b6c`（2026-10-18）。

**核心读数 —— 这次抬动没有改变场景语料的任何一个字节。** `v1.2.0`（`53a5b6c`）与 `v1.5.0`
（`92d38267`）带的是**同一棵** scenarios 树：`7afd765756d03653c3b9f8b9ef087c8bad2a8b9e`。vendored
快照早已与它逐字节相同（七个 `*.json` 场景包；上游的 `README.md` 是 `sync-vectors.sh` 有意不 vendor
的）。所以这个「过期 pin」只在**名字上**过期 —— 被钉的那个 tag 在十月被重指到了一个提交，其场景语料
正是当下的那一份。

**按 CI 的真实取法验证。**

| 步骤 | 命令（源均为 tag 的 `git archive` 导出） | 读数 |
|---|---|---|
| 场景包漂移闸（CI job `vector-drift`） | 未改动的 `scripts/sync-vectors.sh --check --contract <v1.24.0> --main <v1.5.0 scenarios>`，在 `node:22-bookworm-slim` 里跑 | **exit 0 —— `vendored snapshot matches its sources (250 files, no drift)`** |
| 契约 pin 一致性闸 | `bash scripts/check-pin-lag.sh --pins-only --strict` | exit 0 —— `ci.yml=v1.24.0 release.yml=v1.24.0` |
| 语料的 Java 消费方 | `mvn -B -pl keelbase4j-runtime -am test -Dtest=ScenarioReplayTest -Dsurefire.failIfNoSpecifiedTests=false` | **Tests run: 4, Failures: 0, Errors: 0, Skipped: 0；BUILD SUCCESS** |

（漂移闸放进 Docker 跑，是因为本机 Git Bash 上 `sync-vectors.sh` 每个文件约一分钟，这个代价 Q2 的
交接件里已记过。CI 在 Ubuntu 上不受影响。）

**失败项。** 无。语料里本运行时无法服务的条目仍按「不适用」被断言、没有被跳过：`ScenarioReplayTest`
断言的是精确集合（`TRUST_UNSERVABLE`、`GOLDEN_UNSERVABLE`、`CROSS_ENTRY_UNSERVABLE`）。

**这次抬动*没有*解决的事（评审二的真正关切）。** 评审二的意见是：Java 与 TypeScript 实现并没有对照
同一份语料。把 pin 抬到 `v1.5.0` 并不在内容上弥合这个缺口：`v1.5.0` 早于 Q1 对 S7 语料的修复
（2026-11-28），它的 `trust-proof-v1.json` 仍断 `keelbase-audit-evidence/4`，而 Q1 之后的 KeelBase
`main` 断 `/6`。语料真正变新要等到第一个带上 Q1 修复的发布 tag。即便到那时，Java 也不会变红：Java
没有证据包的生产者（Java 源码里 `keelbase-audit-evidence` 零命中），而 `ScenarioReplayTest` 依裁定把
`evidence_root` 归为不适用 —— 语料把 `/4` 改成 `/6` 不会动这个条目键，Java 的证据包缺口仍以「不适用」
被记录、而不是被暴露。「同一份语料」的主张因此卡在两件事上：一个带着 `/6` 语料的 tag，以及一个证据包
生产者（或一次明确的边界决定）。

**一件要带进决定的实情。** 两处 pin 都是按版本**名字**钉的，而 `v1.2.0` 与 `v1.5.0` 都已在远端被重指过。
版本 pin 不是不可变的内容 pin；今天的绿取决于 tag 现在指向什么，而不取决于它最初打出时指向什么。

**建议。** 从闸的角度看，这次抬动是安全且绿的，但它只是改了个名字。**已于 2026-11-29 采纳**（见文末
裁定）：`ci.yml` 与 `release.yml` 在同一次提交里一起抬，并在两处 pin 上方各补了带日期的双语注解。若目标
是「与 TypeScript 侧同一份语料」，这次抬动达不到；有意义的目标是第一个带上 Q1 S7 修复的 tag，在那之前，
跨语言对照应表述为「非同源」。

**未做。** 未推送（ci.yml 只在推 `main` 或 PR → main 时触发，推分支本来也不会产生 run）、未合并、未重新
同步快照、未跑全量 `mvn verify`（pin 改动零字节，全量构建结果由构造决定不变；改为跑了直接消费方那一个
测试）。

**日志。** `D:/Rain6fish/tmp/q10-1129/vector-drift-v1.5.0.log`、
`D:/Rain6fish/tmp/q10-1129/ScenarioReplayTest.log`。

**裁定（2026-11-29，用户）。** 不合。分支 `q10/conformance-pin-v1.5.0`（`c65ba8d`）保留在本地，不推送、不合 main。理由即上文：这次抬动是零字节的（远端 `v1.2.0` 已重指到与 `v1.5.0` 相同的场景树），且不解决同源语料偏旧的问题，因为 `v1.5.0` 早于 Q1 的 `/6` 修复。跨仓缺口仍归 Q11。

**取代裁定（2026-11-29，用户）。** 上文报告之后，用户选择采纳：两处场景 pin 一起抬。分支现为提交
`d5cbe59`（两个工作流、两段注解）。仍在本地 —— 未推送、未合并。上面那条「零字节」与 `/6` 的发现不变；
它们决定这次抬动**买到**什么、买不到什么，而不改变它是否绿。

**〔2026-11-29 确认：以落库为准。〕** 用户已确认以落库状态为准。4J `main` 现为 `060bd13`（两处场景包
pin 均为 `v1.5.1`），含 `d5cbe59`；`origin/main` 一致。上文的「不合」与「未核实、不生效」两段记录被取代；
一次性分支 `q10/conformance-pin-v1.5.0` 冗余，保持不合并。上文「零字节」与 `/6` 的发现不变。

**〔最终状态（2026-11-29，由执行本改动的会话记录）〕** 该会话先后收到用户两条直接指示：「采纳，两处一起改」
与「合到 main 并推送」，两条均已执行：`main` 已快进到 `d5cbe59`，并推送完成 —— `origin/main` 与
`gitee/main` 均为 `d5cbe59`（`git ls-remote` 核过）。上文「不合」与「不生效」两段记录的是更早的判断；
用户这两条指示取代它们。Q10 的改动现已在 `main` 上。

**〔CI 读数（2026-11-29）〕** GitHub Actions run `46206246050`（push，`main`，`d5cbe59`）：**completed
success**，3m23s，11/11 个 job 全绿。对本改动最关键的是「Vendored snapshot matches its sources」—— CI 在
Ubuntu 上按抬起后的 pin 真实检出 KeelBase `v1.5.0`，报无漂移，与本地 Docker 读数（250 files, no drift）
一致。其余 job：Protocol conformance（JDK 17 / JDK 25）、发布彩排两条腿（JDK 17 / JDK 25）、契约 pin
一致性、注释与提交信息的双语闸、两道 object-key 闸、坐标构建来源检查、依赖漏洞扫描 —— 均 success。
