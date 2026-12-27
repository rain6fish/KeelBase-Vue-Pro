# Registry field drift — `conformance/ai-execution-paths.tsv`

2026-12-15. Branch `claude/affectionate-almeida-a24847`, based on `38bb5f245a`. The gate used to compare
only `id` sets, so a row that named the right path but wrote the wrong `kind`, `carrier` or `posture` read
green. It now pairs rows with the scan and checks each column.

## Before / after readings

Default scan, real tree:

```
before  AI execution paths: 157 declared / 157 scanned (32 module / 51 tool / 69 tool-bean / 5 published-tool) — 0 unregistered, 0 stale, 0 allowlisted
after   AI execution paths: 157 declared / 157 scanned (32 module / 51 tool / 69 tool-bean / 5 published-tool) — 0 unregistered, 0 stale, 0 drift, 0 posture, 0 allowlisted
```

`--whole-build` after the change: `2 tool @Bean(s) over 7115 main-source file(s)`, `2 ok / 0 failed`,
exit 0. The emitted boundary JSON is byte-identical to `HEAD` — this change adds checks, not data.

## What is now asserted

- **`kind` and `carrier`** are compared per `id` against the scan. A mismatch prints
  `DRIFT  <id>  <field>: registry=<value> scanned=<value>` and fails the run. The `published-tool` rows
  compare cleanly because the scanner emits the same fixed carrier the registry writes.
- **`posture`** has two checks. The value must be `seam | governed | partially-governed`; a row that
  claims `partially-governed` must be backed by the boundary itself — a `GOVERNANCE_PATHS` entry with
  posture `partially-governed` that cites the row's class, or a mention in
  `YudaoMcpGovernanceDeclarationGuard.java`. A failure prints `POSTURE-BAD  <id>  <reason>` and fails.
- The reading gains `drift` and `posture` counters; the exit code fails on either.
- The scanner produces no posture, so the posture half can only be confirmed against the boundary, never
  derived from source. That is why it is a declaration check rather than a comparison.

The posture backing source exists, so the stop condition did not trigger. All four `partially-governed`
rows in the real table are backed: `Ai1McpToolFactory` and `Ai1SkillToolFactory` by their own classes in
the `ai1-mcp` / `ai1-skill` boundary entries, `YudaoAi1ToolGovernor` likewise, and `YudaoChatToolGovernor`
by `ai-chat`. The declaration guard itself currently names none of them; it is read as a second possible
source, not the primary one. The backing text is built only from boundary entries whose posture is
`partially-governed`, so a `governed` path citing the class does not back a partial claim.

## The four reverse proofs

Each fixture lays its own tree and runs the script itself through `KEELBASE_ROOT`; the readings below are
from those runs, all `0 ok / 1 failed`, exit 1.

```
1  kind wrong
   DRIFT         tool-bean:DemoConfig#demoTool  kind: registry=tool scanned=tool-bean
   AI execution paths: 1 declared / 1 scanned (0 module / 0 tool / 1 tool-bean / 0 published-tool) — 0 unregistered, 0 stale, 1 drift, 0 posture, 0 allowlisted

2  carrier wrong
   DRIFT         tool-bean:DemoConfig#demoTool  carrier: registry=…/Wrong.java scanned=…/DemoConfig.java
   AI execution paths: 1 declared / 1 scanned (0 module / 0 tool / 1 tool-bean / 0 published-tool) — 0 unregistered, 0 stale, 1 drift, 0 posture, 0 allowlisted

3  posture outside the enum
   POSTURE-BAD   tool-bean:DemoConfig#demoTool  posture=mostly-governed is not one of seam | governed | partially-governed
   AI execution paths: 1 declared / 1 scanned (0 module / 0 tool / 1 tool-bean / 0 published-tool) — 0 unregistered, 0 stale, 0 drift, 1 posture, 0 allowlisted

4  partially-governed with no boundary declaration
   POSTURE-BAD   tool:GhostFactory  partially-governed but GhostFactory is cited by no partially-governed boundary path and is not named in YudaoMcpGovernanceDeclarationGuard.java
   AI execution paths: 1 declared / 1 scanned (0 module / 1 tool / 0 tool-bean / 0 published-tool) — 0 unregistered, 0 stale, 0 drift, 1 posture, 0 allowlisted
```

The forward side is pinned too: the same `partially-governed` posture on `Ai1McpToolFactory`, which the
`ai1-mcp` boundary entry cites, is `0 unregistered, 0 stale, 0 drift, 0 posture` and `1 ok / 0 failed`.

## Verification

- `node scripts/check-ungoverned-tool-beans.mjs` — exit 0 (reading above).
- `node scripts/check-ungoverned-tool-beans.mjs --whole-build` — exit 0, `2 ok / 0 failed`.
- `node --test scripts/check-ungoverned-tool-beans.test.mjs` — 20/20 (15 existing, 5 added: four reverse
  proofs and one forward).
- `node scripts/check-governance-registry.mjs` — 79 ok / 0 failed.
- `node --test scripts/boundary-page.test.mjs` — 19/19.

## Files

- `scripts/check-ungoverned-tool-beans.mjs` — `runRegistryCheck` now builds a `scannedById` map, computes
  `drift` and `posture` failures, prints them, and counts both in the reading and the exit code. The
  `stated.paths` array was hoisted to a module-level `GOVERNANCE_PATHS` so the check can read the boundary
  before printing it; the emitted object still carries the same array.
- `scripts/check-ungoverned-tool-beans.test.mjs` — five new cases; the real-tree case asserts the expanded
  reading.
- `conformance/ai-execution-paths.tsv` — header only: states that all four columns are asserted. No row
  had a wrong field, so no row changed.

---

# 登记表字段漂移 —— `conformance/ai-execution-paths.tsv`

2026-12-15。分支 `claude/affectionate-almeida-a24847`，基于 `38bb5f245a`。此前门禁只比 `id` 集合，
于是「路径点对了、`kind`、`carrier` 或 `posture` 写错了」的行读出来是绿的。现在它把行与扫描按 `id`
配对，逐列校验。

## 改前 / 改后读数

真实树默认扫描：

```
改前  AI execution paths: 157 declared / 157 scanned (32 module / 51 tool / 69 tool-bean / 5 published-tool) — 0 unregistered, 0 stale, 0 allowlisted
改后  AI execution paths: 157 declared / 157 scanned (32 module / 51 tool / 69 tool-bean / 5 published-tool) — 0 unregistered, 0 stale, 0 drift, 0 posture, 0 allowlisted
```

改后 `--whole-build`：`2 tool @Bean(s) over 7115 main-source file(s)`，`2 ok / 0 failed`，退出码 0。
发出的边界 JSON 与 `HEAD` 逐字节相同 —— 本次加的是校验，不是数据。

## 现在断言什么

- **`kind` 与 `carrier`**：按 `id` 与扫描结果逐项比对。不一致打印
  `DRIFT  <id>  <字段>: registry=<登记值> scanned=<扫描值>` 并计入失败。`published-tool` 行两边给的
  是同一个固定 carrier，不会误判。
- **`posture`**：两道校验。取值必须是 `seam | governed | partially-governed`；声明
  `partially-governed` 的行必须在边界里站得住 —— `GOVERNANCE_PATHS` 中姿态为 `partially-governed`
  的条目引用了该行的类，或 `YudaoMcpGovernanceDeclarationGuard.java` 点了名。失败打印
  `POSTURE-BAD  <id>  <原因>` 并计入失败。
- 读数新增 `drift` 与 `posture` 两个计数，任一非零即失败。
- 扫描器不产出 posture，故这半边只能对着边界确认，推不出来；所以它是声明校验，不是比对。

边界来源存在，停止条件未触发。真实表的四个 `partially-governed` 行都有出处：`Ai1McpToolFactory`、
`Ai1SkillToolFactory` 由 `ai1-mcp` / `ai1-skill` 条目里的自身类引用，`YudaoAi1ToolGovernor` 同理，
`YudaoChatToolGovernor` 由 `ai-chat` 条目引用。声明守卫本身今天没有点名其中任何一个；它被当作第二个
可能的出处读，不是主出处。出处文本只由姿态为 `partially-governed` 的边界条目拼成，故一条 `governed`
路径引用该类，撑不起一条 partial 申报。

## 四条反证

每个用例各铺一棵临时树，通过 `KEELBASE_ROOT` 跑**脚本本身**；下面读数来自那几次运行，均为
`0 ok / 1 failed`、退出码 1。

```
1  kind 写错
   DRIFT         tool-bean:DemoConfig#demoTool  kind: registry=tool scanned=tool-bean
   AI execution paths: 1 declared / 1 scanned (0 module / 0 tool / 1 tool-bean / 0 published-tool) — 0 unregistered, 0 stale, 1 drift, 0 posture, 0 allowlisted

2  carrier 写错
   DRIFT         tool-bean:DemoConfig#demoTool  carrier: registry=…/Wrong.java scanned=…/DemoConfig.java
   AI execution paths: 1 declared / 1 scanned (0 module / 0 tool / 1 tool-bean / 0 published-tool) — 0 unregistered, 0 stale, 1 drift, 0 posture, 0 allowlisted

3  posture 落在枚举外
   POSTURE-BAD   tool-bean:DemoConfig#demoTool  posture=mostly-governed is not one of seam | governed | partially-governed
   AI execution paths: 1 declared / 1 scanned (0 module / 0 tool / 1 tool-bean / 0 published-tool) — 0 unregistered, 0 stale, 0 drift, 1 posture, 0 allowlisted

4  partially-governed 但边界没有声明
   POSTURE-BAD   tool:GhostFactory  partially-governed but GhostFactory is cited by no partially-governed boundary path and is not named in YudaoMcpGovernanceDeclarationGuard.java
   AI execution paths: 1 declared / 1 scanned (0 module / 1 tool / 0 tool-bean / 0 published-tool) — 0 unregistered, 0 stale, 0 drift, 1 posture, 0 allowlisted
```

正向也钉住了：同样的 `partially-governed` 姿态用在被 `ai1-mcp` 条目引用的 `Ai1McpToolFactory` 上，
读数为 `0 unregistered, 0 stale, 0 drift, 0 posture`，`1 ok / 0 failed`。

## 核验

- `node scripts/check-ungoverned-tool-beans.mjs` —— 退出码 0（读数见上）。
- `node scripts/check-ungoverned-tool-beans.mjs --whole-build` —— 退出码 0，`2 ok / 0 failed`。
- `node --test scripts/check-ungoverned-tool-beans.test.mjs` —— 20/20（原有 15 条，新增 5 条：四条反证
  加一条正向）。
- `node scripts/check-governance-registry.mjs` —— 79 ok / 0 failed。
- `node --test scripts/boundary-page.test.mjs` —— 19/19。

## 改动文件

- `scripts/check-ungoverned-tool-beans.mjs` —— `runRegistryCheck` 现在建 `scannedById` 映射，算出
  `drift` 与 `posture` 两类失败，打印并计入读数与退出码。`stated.paths` 数组提升为模块级常量
  `GOVERNANCE_PATHS`，好让检查在打印边界之前就能读到它；发出的对象仍带同一个数组。
- `scripts/check-ungoverned-tool-beans.test.mjs` —— 新增五个用例；真实树用例断言扩充后的读数。
- `conformance/ai-execution-paths.tsv` —— 只改表头：写明四列都被断言。没有哪一行的字段写错，故没有
  改动任何行。
