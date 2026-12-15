# Idempotent-repeat execution row — why ④ says "no write happened" beside ⑥ "executed" / 幂等重复执行行 —— 第四格说「没有写入发生」、第六格却读「已执行」的成因与修法

Status: **investigation, then Option A applied at the user's direction (copy-only).** Source, judgment and
reproduction are below, with file:line. The change is the display branch only (one new message key); nothing
was committed or pushed, and no stack was started (the repro uses the page's own pure module against a
recorded row; evidence taken from the W56 run). The runtime-semantics option (B2) remains listed, not
implemented.

Status：**先调查，后按用户指示落了选项 A（只改文案）**。文案来源、判定条件与复现都在下面，并指到文件:行。
改动只落在展示分支（新增一个词条）；未提交、未推送，也未起栈（复现用页面自己的纯模块对一条已记录的行组合；
读数取自 W56 那轮）。运行时语义那一项（B2）仍只列选项、未实施。

---

## English

### 1. One-line conclusion

The two cells read from **different inputs**: ④ comes from the **write ledger** (whether a `side_effects`
row joins to this execution), ⑥ comes from the **audit row's own `outcome`**. They are not mutually
exclusive at the data layer. The contradiction is in the **copy**: the "no ledger row" branch reuses a
sentence written for the refused/blocked path — 「没有改动 —— 这次写入没有发生」 — which asserts *no write
happened*, while the row's own outcome really did execute. On the idempotent-repeat path a write did happen
(an earlier one was reused), so ④ makes a false absolute claim next to ⑥'s true "the write is in the
system".

There is a sharper finding: the repeat's own audit row **already records the reuse** in its `detail` —
`update_crm_customer -> ok (effect 3 reused: the same call)` — and the repeat's `executionId` differs from
the reused effect's. So the evidence ④ needs is on the row the read face already loads; the page's
`matchEffect` joins by `executionId` only and therefore discards it.

### 1a. Resolution applied (Option A, copy only)

Implemented at the user's direction:

- `changeLine` now takes `outcome` and `toolKind`; when `!effect && outcome==='executed' && toolKind==='write'`
  it returns the new `keelbase.sixQ.changeAbsorbed` sentence instead of `changeNone` (`sixQuestions.mjs:141-166`).
- `composeSix` passes `outcome: row?.outcome` and `toolKind` (`sixQuestions.mjs:686-702`); the page
  (`AuditChainPage.vue`, `sixOf`) and the N5 reader (`n5-acceptance-reading.mjs`) pass `toolEffect(...)`.
- The new key is in `0002-governance-ui.patch` (en + zh, hunk counts bumped), `n5-acceptance-reading.mjs`,
  and `yd42-six-questions.test.mjs`; one new test covers write→absorbed and read→changeNone.
- Post-fix reading of the same row: ④ 「本次执行未新增写入 —— 本执行名下没有台账行（重复调用可能被幂等复用）」
  beside ⑥ 「已执行 · 真的执行了，写已经在系统里」 — no contradiction, still 6/6.
- Tests run: `yd42-six-questions` 48/48, `n5-acceptance-reading` 12/12, `audit-chain-page` 27/27,
  `action-center-page` 16/16. Nothing committed or pushed.

### 2. Where each cell comes from

| Cell | Input | Judgment + copy | File:line |
| --- | --- | --- | --- |
| ④ change | the joined **ledger row** (`/ai/tool-effects`), i.e. `effect` | `if (!effect)` → `changeBlocked` when `gate==='blocked'`, else `changeNone` = 「没有改动 —— 这次写入没有发生」 | `keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs:153-158` |
| ④'s join | `matchEffect(row, effects)` | exact `executionId` first, exactly one; no `executionId` → same tool within 5 s, exactly one | `keelbase-ui/host-overlay/src/keelbase/auditQuery.mjs:104-117`; page path `AuditChainPage.vue:938-940` |
| ⑥ result word | the audit row's `outcome` | `outcomeLabelKey(row.outcome)`; falls back to ok/error | `AuditChainPage.vue:883-894`, composed at `:1102` |
| ⑥ meaning | row outcome + **tool declaration** | `executed` + `toolEffect(tool)==='write'` → `keelbase.meaning.executed` = 「真的执行了，写已经在系统里」 | `AuditChainPage.vue:1117-1124`; `sixQuestions.mjs:357-365`; text `scripts/n5-acceptance-reading.mjs:181` |
| how `changeLine` is called | `composeSix` passes `effect`, `tool`, `gate` — **no `outcome`** | the change branch cannot see the row's disposition | `sixQuestions.mjs:675-689` |
| reuse marker | the audit row's `detail` | the runtime writes `… -> ok (effect N reused: the same call)`; the read face never reads it into ④ | observed in `02-probe.json` (`result.unchangedRowFromApi.detail`); `detail` is `AuditRow.detail` at `governanceApi.ts:49` |

So ④ is a **business/ledger-layer** answer ("what changed in the ledger for this execution") and ⑥ is a
**call-disposition-layer** answer ("what this audit row came to"). Different layers, not two readings of one
fact.

### 3. Are they contradictory?

**At the data layer, no; in the rendered copy, yes.**

- ⑥ is true: for a write tool, `outcome=executed` means a write is in the system — either this execution's
  own, or a prior one the engine reused.
- ④'s *trigger* is true: this execution has no ledger row of its own that the read face can join.
- ④'s *sentence* is false: "这次写入没有发生 / no write happened" claims nonexistence, but a write did
  happen (the earlier one). The sentence was authored for the blocked/refused path, where "no ledger row"
  really does mean nothing entered the system (see the branch's own doc, `sixQuestions.mjs:142-152`). It
  was never extended to "executed but absorbed".

The defect is therefore a **copy/semantics collision**, not a scoring regression: the row still answers
6/6 (the cell has text and leaks nothing), but two sentences on one row tell opposite stories.

### 4. The mechanism, with evidence

On the repeat (W56 run, `D:/Rain6fish/handoff/w56-two-case-gate-2026-12-15/05-unchanged-retry.log`):

- the decision returned `effectId: 5` — the **same effect** as the prior call;
- `effects for this conversation: []` and `total side_effects: 4` (unchanged) — **no new ledger row**;
- the audit chain for the new conversation is `26 pending · 27 approved · 28 attempted · 29 executed`.

The raw probe JSON shows the exact shape on the same engine path (an earlier in-probe repeat, row #17, which
is the same reuse branch as #29):

- row #17 `detail` = `update_crm_customer -> ok (effect 3 reused: the same call)` — **the reuse and the
  reused effect id are written on the audit row itself**;
- row #17 `executionId` = `92ce3457-c68e-4054-b7f9-879b23afee1a`, while effect #3 `execution_id` =
  `83b0b1c9-2a2d-477c-9187-d8089e5c7abe` (`02-probe.json` → `result.unchangedRowFromApi`,
  `result.updateEffectsFromDb`);
- the reused effect lives in the earlier conversation (`df84ae16…`), the repeat in a different one
  (`3504f313…`).

`matchEffect` joins by `executionId` only (`auditQuery.mjs:104-110`), so with the ids differing it returns
`null` — even when the repeat is within 5 s, because an exact key that finds no row does not fall back to the
5 s rule (`auditQuery.mjs:68-69`). The reused effect's id is available on `row.detail`, but `recordOf` never
reads it. This also means the probe's own simplified join (tool + 5 s, `compose-rows.mjs:146-151`) and the
real page's join can disagree on an in-5s repeat: the probe may show the effect's before/after while the page
would read "no write happened". For the 13 s #29 repeat **both** joins miss it.

The engine's reuse branch is documented as "no second business row, no second effect"
(`keelbase-docs/KEELBASE-AUDIT-TRANSACTION.md:78-79`; drill A assertions at `:141`), and the same split of
execution ids appears in the two-JVM run: the effect keeps `execution_id=9667ac83…` while the retry's
terminal row is `8069c596…|executed` (`handoff/w52-w17-l2-2026-12-14.md:101,105`). So the ledger does not hold
a per-execution row for the repeat, while the audit row still records `executed` and names the reuse.

The composition JSON confirms the join result: row 29 has `ledger: null`
(`06-six-cells.json`), and the three cells render as ③ `客户 · #1 · 修****`, ④
「没有改动 —— 这次写入没有发生」, ⑥ 「已执行 · 真的执行了，写已经在系统里」.

### 5. Reproducible fixture

A pure-function fixture that feeds the page's own `composeSix` a reused-effect row (outcome `executed`, no
joinable ledger row) and prints the six cells. It reproduces 6/6 with the contradictory pair, no stack
needed. Save as `repro.mjs` anywhere and run:

```bash
node repro.mjs
```

Source of `repro.mjs` (imports the repo module by absolute path):

```js
import { pathToFileURL } from 'node:url'
const MOD = 'D:/Rain6fish/KeelBase-Vue-Pro/keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs'
const SIX = await import(pathToFileURL(MOD).href)

const zh = {
  'keelbase.sixQ.account': '账号',
  'keelbase.record.crm_customer': '客户',
  'keelbase.sixQ.objectUnnamed': '未登记对象',
  'keelbase.sixQ.objectUnrecorded': '未记录 —— 这次调用没有写下记录',
  'keelbase.sixQ.changeNone': '没有改动 —— 这次写入没有发生',
  'keelbase.sixQ.changeBlocked': '被风险策略拦下，这次写入没有发生，因而不存在改动字段。',
  'keelbase.sixQ.changeAbsorbed': '本次执行未新增写入 —— 本执行名下没有台账行（重复调用可能被幂等复用）',
  'keelbase.sixQ.confirmSelf': '确认了这次写（本人确认；客户端未记）',
}
const t = (k) => zh[k] ?? k
const te = (k) => k in zh

// Row #29: the retry served by the reuse branch. outcome=executed, no ledger row under this execution.
const row = {
  id: 29, tool: 'update_crm_customer', action: 'tool_call', outcome: 'executed', userId: '1',
  createdAt: '2026-12-15T00:05:57.8172+00:00', executionId: 'E-retry',
  // the runtime's own reuse marker, present on the real row; composeSix ignores it today
  detail: 'update_crm_customer -> ok (effect 5 reused: the same call)',
  authorization: '{"riskStrategy":"confirmation","requiresConfirmation":true}',
}
const effects = [
  // effect #5, reused by the retry, still carries the FIRST execution's id
  { id: 5, toolName: 'update_crm_customer', executionId: 'E-first',
    createdAt: '2026-12-15T00:05:44.730+00:00' },
]

// auditQuery.matchEffect: executionId exact, exactly one
function matchEffect(r, list) {
  if (!r?.tool) return null
  if (r.executionId) {
    const exact = list.filter((e) => e.executionId === r.executionId)
    return exact.length === 1 ? exact[0] : null
  }
  return null
}
const effect = matchEffect(row, effects) // -> null

const answers = SIX.composeSix({
  row, callerName: '周敏', callerId: '1', effect, proposal: null,
  recorded: { resultType: 'crm_customer', resultId: 1 }, hostNowName: '修改客户',
  proposalName: '', approverName: '', approverRowId: null, recordState: '',
  mask: (s) => String(s).slice(0, 1) + '****',
  toolKind: 'write',
  resultWord: '已执行', resultMeaning: '真的执行了，写已经在系统里', t, te,
})

console.log('effect joined:', effect ? effect.id : 'null')
console.log('score:', SIX.scoreSix(answers).cells + '/6')
for (const a of answers) console.log(`  ${a.key.padEnd(12)} ${a.text}`)
```

Pre-fix (no `toolKind`): the same fixture's ④ read 「没有改动 —— 这次写入没有发生」 beside the same ⑥ — the
contradiction this note recorded. After Option A (`toolKind: 'write'`), current `main`:

```
effect joined: null
score: 6/6
  who          周敏（账号 #1）
  when         2026-12-15 08:05:57 UTC+08:00
  object       客户 · #1
  change       本次执行未新增写入 —— 本执行名下没有台账行（重复调用可能被幂等复用）
  confirmation 周敏 确认了这次写（本人确认；客户端未记）
  result       已执行 · 真的执行了，写已经在系统里
```

### 6. Fix options and impact

#### Option A — copy only (recommended)

Pass the row's `outcome` **and the tool's declared effect kind** into `changeLine` (the page already
computes `toolEffect(...)` for the sixth cell at `AuditChainPage.vue:1117-1124`; `n5` has `toolEffectOf` at
`:333-344`). When `!effect && outcome === 'executed' && toolKind === 'write'`, return a **new** sentence that
reports the ledger fact instead of claiming "no write happened". The gate on `toolKind === 'write'` matters:
a **read** tool also has `effect:null` and `outcome:executed`, and for a read "nothing was changed" is the
correct reading — it must keep `changeNone`. A tool the inventory cannot classify (`unknown`) must also keep
`changeNone` (do not call it a write). The sentence must stay honest about what the face can see: *this
execution added no ledger row* (and, optionally, that a repeated call **may** have been absorbed by
idempotency and that the ledger row **may** lie outside the loaded window). Using only `outcome` +
`toolKind` it cannot assert "reused" as fact (`matchEffect` does not read `detail`); to state "reused", it
has to read the reuse id off `detail` — that is Option B1.

Key `keelbase.sixQ.changeAbsorbed` (implemented): zh 「本次执行未新增写入 —— 本执行名下没有台账行（重复调用
可能被幂等复用）」 / en "No new write for this execution — no ledger row of its own (a repeated call may have
been reused by idempotency)".

Impact:

- **Logic:** `keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs` — `changeLine` (`:141,153-158`) gains
  `outcome` and `toolKind`; `composeSix` (`:675-689`) passes `outcome: row?.outcome` and a `toolKind`; the page
  computes one `const kind = toolEffect(...)` in `sixOf` (`AuditChainPage.vue:1069-1107`) and reuses it for
  both `changeLine` and `meaningText`; `scripts/n5-acceptance-reading.mjs:398-415` passes
  `toolEffectOf(ctx.inventory.get(row.tool))`.
- **Copy:** the message table in `keelbase-ui/host-patches/0002-governance-ui.patch` (zh at `:2035`, plus the
  en block) and the mirror `scripts/n5-acceptance-reading.mjs:130`; a missing key would print the key and
  trip the leak rule.
- **Tests:** existing assertions stay green **only if** the new branch is gated on `outcome==='executed'`
  **and** `toolKind==='write'`: `scripts/yd42-six-questions.test.mjs:533-534` (declined, no `outcome` passed
  → `changeNone`), `:537-540` (refused → "nothing was changed"), and `run-audit-two-cases-scenarios.mjs:502`
  (blocked → `changeBlocked`) all lack a write/executed disposition. Add one test:
  `effect:null, outcome:'executed', toolKind:'write'` → `changeAbsorbed`, still `answered:true`, still 6/6; and
  one reading case: `effect:null, outcome:'executed', toolKind:'read'` → still `changeNone`.
- **Demo/acceptance scripts:** the W56 two-case gate (`run-audit-two-cases-scenarios.mjs`) asserts only the
  blocked change and the approved (effect-bearing) row, so 87 ok is unaffected; the N5 reading keeps 6/6;
  the CSV shape is unchanged (same six columns).
- **Runtime:** none. **Surface:** smallest.

#### Option B — change the join/decision (two variants)

**B1 — read-face only (possible today).** The reuse is already on the row: `detail` carries
`… -> ok (effect N reused: the same call)` (`02-probe.json` row #17). The read face can parse that
id — the same end-anchored, single-spelling way `recordedObjectIn`/`recordedTypedObject` already read keys
out of `detail` (`sixQuestions.mjs:516-581`) — then attach that effect from the loaded ledger and let ④ show
that write's before/after, **labelled as the reused write, not this call's**. No runtime change; the join
rule in `matchEffect` stays "exact executionId, no heuristic".

Impact: `auditQuery.mjs` (a reuse-aware join beside `matchEffect`), `AuditChainPage.vue:938-940` (`recordOf`)
and `:1069-1107`, `sixQuestions.mjs` (`changeLine` shows the reused before/after with a "reused" label),
`scripts/n5-acceptance-reading.mjs` (same join), and the page/acceptance tests. Two caveats: (i) the reuse
sentence is **not** in a contract/doc — coupling to it is a new dependency on a runtime detail string, so it
should be documented/pinned before relying on it; (ii) the reused effect must be inside the loaded
`/ai/tool-effects` window (it usually is), or the read face must fetch it by id.

**B2 — runtime/contract (cleanest, needs semantics).** Make the reuse structured rather than a sentence:
an `effectId` (or `reusedEffectId`) field on the audit row, or the retry's `executionId` equal to the reused
effect's, or an explicit marker in the row shape. Then no sentence parsing is needed.

Impact (if pursued): runtime `GovernedExecutionEngine` reuse branch (`KEELBASE-AUDIT-TRANSACTION.md:78-79`
cites `:640-644,868-873`), the contract's row/effect shape, the read face, the W1/W2 drills (`:128-233`), the
two-JVM idempotency test (W52), and every fixture that reads the idempotent path. Risk either way: presenting
the earlier write's "after" as this call's. **Stop condition: B2 listed, not implemented.**

#### Option C — add a "重复调用 / 未新增写入" state on the read face

Derive a display state from `outcome==='executed'` **and** no joined effect, and let ④ and ⑥ read
consistently under it (e.g. ⑥ becomes 「已执行 · 引擎未为本次执行新增写入」 rather than the write landed
sentence). Display-layer only, no runtime change.

Impact: broader than A — page rendering and result/meaning (`AuditChainPage.vue:883-894,1117-1124`), a new
vocabulary word plus colour in `labels.ts` (`outcomeTagType`, `:375-394`), the message table, the CSV export
(`auditQuery.mjs` `csvText`/`checkCsvText`), and the page/CSV/acceptance tests. Must stay in business words
(the `leaksIn` rules, `sixQuestions.mjs:787-805`). Plain C (from `outcome` + no join alone) can only state
"no new ledger row"; C can state "reused" only if it also reads the `detail` reuse id (i.e. it borrows B1's
parse), which is the honest way to make the state say "被幂等吸收".

### 7. Recommendation

Take **Option A now**: it removes the false "no write happened" claim, keeps 6/6, needs no runtime change,
and leaves the existing blocked/refused/declined readings untouched. If the product wants ④ to show the
*reused* write's before/after, **B1** is reachable at the read face by reading the reuse id the row already
carries — after the detail sentence is documented/pinned. Open **B2** only as a runtime/contract decision.
Use **Option C** if the state should be visible as a badge/word.

### 8. Boundaries / not verified

1. No stack was started; the repro is a pure-module fixture over a recorded row. The real-site reading is the
   one already in `D:/Rain6fish/handoff/w56-two-case-gate-2026-12-15/`.
2. The execution-id split is **evidenced** by the probe's in-5s repeat (row #17 `executionId=92ce3457…` vs
   effect #3 `execution_id=83b0b1c9…`). Row #29's own `detail` was not byte-quoted in the evidence (the 05
   projection omits `detail`), but it is the same reuse branch and the same split; the real page's
   `executionId` join misses both. The fix options do not depend on the 13 s gap.
3. The probe's simplified join (tool + 5 s) and the real page's join (exact `executionId`) can disagree on an
   in-5s repeat; only the page's rule is authoritative for what a reader sees.
4. Whether the defect should be closed as "copy", "state" or "join" is a product call; this note does not
   edit the message table.
5. No existing test pins `executed` + `effect:null` → `changeNone`; the impacted tests were read, not run.

### 9. Evidence

| File | Content |
| --- | --- |
| `D:/Rain6fish/handoff/w56-two-case-gate-2026-12-15/05-unchanged-retry.log` | the true repeat: `effectId: 5`, `effects for this conversation: []`, `total side_effects: 4`, chain 26–29 |
| `.../06-six-cells.json` | row 29 `ledger: null`; ④/⑥ wording |
| `.../02-probe.log` | changed update `effectId: 3`; repeat returns the same effect |
| `.../02-probe.json` | row #17 `detail` = `… (effect 3 reused: the same call)`; row #17 `executionId=92ce3457…` vs effect #3 `execution_id=83b0b1c9…` |
| `handoff/w52-w17-l2-2026-12-14.md:101,105` | effect keeps the first execution id; retry terminal row has its own |
| `keelbase-docs/KEELBASE-AUDIT-TRANSACTION.md:78-79,141` | reuse branch: no second business row, no second effect |

---

## 中文

### 一、一句话结论

两格读的是**两份不同的输入**：④ 来自**写入台账**（这次执行名下有没有一条 `side_effects` 行能与它对上），
⑥ 来自**审计行自己的 `outcome`**。在数据层它们并不互斥；矛盾出在**文案**上 —— 「没有台账行」这一支沿用了
为「被拒 / 被拦」写的那句话「没有改动 —— 这次写入没有发生」，它断言的是*什么都没写*，而这一行自己的结局
确实是**执行了**。在幂等重复这条路上，写入是发生过的（复用了此前那一笔），于是 ④ 在 ⑥ 那句真实的「写已经
在系统里」旁边，说了一句假的绝对话。

还有一处更关键的发现：重复行自己的审计 `detail` **已经记下了复用** ——
`update_crm_customer -> ok (effect 3 reused: the same call)` —— 而重复行的 `executionId` 与被复用的 effect
的那个**不同**。也就是说，④ 需要的证据就在读面已经加载的这一行上；只是页面的 `matchEffect` 只按
`executionId` 配，把它丢掉了。

### 一a、已落地的修法（选项 A，只改文案）

按用户指示已实施：

- `changeLine` 新增 `outcome` 与 `toolKind`；当 `!effect && outcome==='executed' && toolKind==='write'` 时
  返回新词条 `keelbase.sixQ.changeAbsorbed`，不再用 `changeNone`（`sixQuestions.mjs:141-166`）。
- `composeSix` 传 `outcome: row?.outcome` 与 `toolKind`（`sixQuestions.mjs:686-702`）；页面
  （`AuditChainPage.vue` 的 `sixOf`）与 N5 取数（`n5-acceptance-reading.mjs`）传 `toolEffect(...)`。
- 新词条写进 `0002-governance-ui.patch`（中英各一条，hunk 计数已调）、`n5-acceptance-reading.mjs` 与
  `yd42-six-questions.test.mjs`；新增一条测试覆盖「写 → changeAbsorbed」与「读 → changeNone」。
- 同一条行修后的读数：④「本次执行未新增写入 —— 本执行名下没有台账行（重复调用可能被幂等复用）」与 ⑥
  「已执行 · 真的执行了，写已经在系统里」并置 —— 不再矛盾，仍 6/6。
- 已跑测试：`yd42-six-questions` 48/48、`n5-acceptance-reading` 12/12、`audit-chain-page` 27/27、
  `action-center-page` 16/16。未提交、未推送。

### 二、两格各自的来源

| 格 | 输入 | 判定与文案 | 文件:行 |
| --- | --- | --- | --- |
| ④ 改动 | 与它对上的那条**台账行**（`/ai/tool-effects`），即 `effect` | `if (!effect)` → `gate==='blocked'` 用 `changeBlocked`，否则 `changeNone` =「没有改动 —— 这次写入没有发生」 | `keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs:153-158` |
| ④ 的配对 | `matchEffect(row, effects)` | 先按 `executionId` 精确配、恰好一条；没有 `executionId` 才退回「同工具、五秒内、恰好一条」 | `keelbase-ui/host-overlay/src/keelbase/auditQuery.mjs:104-117`；页面入口 `AuditChainPage.vue:938-940` |
| ⑥ 结局词 | 审计行的 `outcome` | `outcomeLabelKey(row.outcome)`；无结局时回落 ok/error | `AuditChainPage.vue:883-894`，组合于 `:1102` |
| ⑥ 含义句 | 行结局 + **工具声明** | `executed` 且 `toolEffect==='write'` → `keelbase.meaning.executed`=「真的执行了，写已经在系统里」 | `AuditChainPage.vue:1117-1124`；`sixQuestions.mjs:357-365`；文案 `scripts/n5-acceptance-reading.mjs:181` |
| `changeLine` 的调用 | `composeSix` 传了 `effect`、`tool`、`gate`，**没传 `outcome`** | 改动这一支看不见这一行的结局 | `sixQuestions.mjs:675-689` |
| 复用记号 | 审计行的 `detail` | 运行时写下 `… -> ok (effect N reused: the same call)`；读面从不把它读进 ④ | 见 `02-probe.json` 的 `result.unchangedRowFromApi.detail`；`detail` 即 `AuditRow.detail`（`governanceApi.ts:49`） |

所以 ④ 是**业务 / 台账层**的答案（这次执行在台账里改了什么），⑥ 是**调用结局层**的答案（这条审计行怎么了）。
两层，不是对同一件事的两种读法。

### 三、它们真的互斥吗

**数据层不互斥；渲染出来的句子互斥。**

- ⑥ 是真的：对写类工具，`outcome=executed` 意味着系统里有一笔写 —— 要么本次执行自己的，要么是引擎复用的
  此前那一笔。
- ④ 的**触发条件**是真的：这次执行名下没有一条读面能对上的台账行。
- ④ 的**句子**是假的：「这次写入没有发生」断言的是不存在，但写入确实发生过（此前那一笔）。这句话是为
  被拦 / 被拒那条路写的，那里「没有台账行」确实等于什么都没进系统（见该分支自己的说明，
  `sixQuestions.mjs:142-152`）；它从未扩展到「执行了但被吸收」。

所以这是一次**文案与语义的相撞**，不是格数回退：那一行仍答 6/6（格子有字、不泄漏内部名），但同一行上两句
话讲了相反的故事。

### 四、机制与证据

在重复调用上（W56 那轮，`D:/Rain6fish/handoff/w56-two-case-gate-2026-12-15/05-unchanged-retry.log`）：

- 裁决返回 `effectId: 5` —— 与上一次调用是**同一个 effect**；
- `effects for this conversation: []`、`total side_effects: 4`（未变）—— **没有新增台账行**；
- 新会话的审计链是 `26 pending · 27 approved · 28 attempted · 29 executed`。

原始探针 JSON 把同一条引擎路径上的形状记了下来（同一轮里更早的一次重复，第 17 行，与 #29 是同一条重用分支）：

- 第 17 行 `detail` = `update_crm_customer -> ok (effect 3 reused: the same call)` —— **复用与被复用的 effect
  id 就写在审计行本身**；
- 第 17 行 `executionId` = `92ce3457-c68e-4054-b7f9-879b23afee1a`，而 effect #3 的 `execution_id` =
  `83b0b1c9-2a2d-477c-9187-d8089e5c7abe`（`02-probe.json` → `result.unchangedRowFromApi`、
  `result.updateEffectsFromDb`）；
- 被复用的 effect 在更早的会话里（`df84ae16…`），重复调用在另一个会话（`3504f313…`）。

`matchEffect` 只按 `executionId` 配（`auditQuery.mjs:104-110`），两个 id 不同就回 `null` —— 即使重复落在五秒
之内也一样，因为「带了执行键却找不到那一行」**不**回落到五秒规则（`auditQuery.mjs:68-69`）。复用 effect 的 id
就在 `row.detail` 上，但 `recordOf` 从不读它。这也意味着探针自己那套简化配对（工具 + 五秒，
`compose-rows.mjs:146-151`）与真页面的配对在「五秒内的重复」上可能不一致：探针可能显示那一笔的改前 / 改后，
而真页面会读成「没有写入发生」。对相隔 13 秒的 #29，**两套都会漏**。

引擎的重用分支有文档为证：「no second business row, no second effect」
（`keelbase-docs/KEELBASE-AUDIT-TRANSACTION.md:78-79`；Drill A 的断言在 `:141`）；两 JVM 那轮也是同一个执行
id 分叉：台账行保持 `execution_id=9667ac83…`，而重试终态行是 `8069c596…|executed`
（`handoff/w52-w17-l2-2026-12-14.md:101,105`）。故台账里没有这条重复调用自己的行，而审计行仍记着 `executed`、
并写着复用了哪一笔。

组合 JSON 印证了配对结果：第 29 行 `ledger: null`（`06-six-cells.json`），三格读作 ③ `客户 · #1 · 修****`、
④「没有改动 —— 这次写入没有发生」、⑥「已执行 · 真的执行了，写已经在系统里」。

### 五、可复现夹具

一支纯函数夹具：把「effect 被重用、但本执行名下没有可配对的台账行」的那一行喂给页面自己的 `composeSix`，
打印六格。不需要起栈，就能复现 6/6 且带这对矛盾。把下面存成任意目录下的 `repro.mjs` 再跑：

```bash
node repro.mjs
```

`repro.mjs` 源码（用绝对路径 import 仓库里的模块）：

```js
import { pathToFileURL } from 'node:url'
const MOD = 'D:/Rain6fish/KeelBase-Vue-Pro/keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs'
const SIX = await import(pathToFileURL(MOD).href)

const zh = {
  'keelbase.sixQ.account': '账号',
  'keelbase.record.crm_customer': '客户',
  'keelbase.sixQ.objectUnnamed': '未登记对象',
  'keelbase.sixQ.objectUnrecorded': '未记录 —— 这次调用没有写下记录',
  'keelbase.sixQ.changeNone': '没有改动 —— 这次写入没有发生',
  'keelbase.sixQ.changeBlocked': '被风险策略拦下，这次写入没有发生，因而不存在改动字段。',
  'keelbase.sixQ.changeAbsorbed': '本次执行未新增写入 —— 本执行名下没有台账行（重复调用可能被幂等复用）',
  'keelbase.sixQ.confirmSelf': '确认了这次写（本人确认；客户端未记）',
}
const t = (k) => zh[k] ?? k
const te = (k) => k in zh

// 第 29 行：被重用分支服务的那次重试。outcome=executed，本执行名下没有台账行。
const row = {
  id: 29, tool: 'update_crm_customer', action: 'tool_call', outcome: 'executed', userId: '1',
  createdAt: '2026-12-15T00:05:57.8172+00:00', executionId: 'E-retry',
  // the runtime's own reuse marker, present on the real row; composeSix ignores it today
  detail: 'update_crm_customer -> ok (effect 5 reused: the same call)',
  authorization: '{"riskStrategy":"confirmation","requiresConfirmation":true}',
}
const effects = [
  // effect #5 被重试复用，仍带着第一次执行的 id
  { id: 5, toolName: 'update_crm_customer', executionId: 'E-first',
    createdAt: '2026-12-15T00:05:44.730+00:00' },
]

// auditQuery.matchEffect：executionId 精确、恰好一条
function matchEffect(r, list) {
  if (!r?.tool) return null
  if (r.executionId) {
    const exact = list.filter((e) => e.executionId === r.executionId)
    return exact.length === 1 ? exact[0] : null
  }
  return null
}
const effect = matchEffect(row, effects) // -> null

const answers = SIX.composeSix({
  row, callerName: '周敏', callerId: '1', effect, proposal: null,
  recorded: { resultType: 'crm_customer', resultId: 1 }, hostNowName: '修改客户',
  proposalName: '', approverName: '', approverRowId: null, recordState: '',
  mask: (s) => String(s).slice(0, 1) + '****',
  toolKind: 'write',
  resultWord: '已执行', resultMeaning: '真的执行了，写已经在系统里', t, te,
})

console.log('effect joined:', effect ? effect.id : 'null')
console.log('score:', SIX.scoreSix(answers).cells + '/6')
for (const a of answers) console.log(`  ${a.key.padEnd(12)} ${a.text}`)
```

落选项 A 之前（不传 `toolKind`）：同一支夹具的 ④ 读作「没有改动 —— 这次写入没有发生」，与同一个 ⑥ 并置 ——
正是本笔记记下的矛盾。落选项 A 之后（`toolKind: 'write'`），当前 `main`：

```
effect joined: null
score: 6/6
  who          周敏（账号 #1）
  when         2026-12-15 08:05:57 UTC+08:00
  object       客户 · #1
  change       本次执行未新增写入 —— 本执行名下没有台账行（重复调用可能被幂等复用）
  confirmation 周敏 确认了这次写（本人确认；客户端未记）
  result       已执行 · 真的执行了，写已经在系统里
```

### 六、修法选项与影响面

#### 选项 A —— 只改文案（推荐）

把行的 `outcome` **与工具声明的 effect 性质**一起传进 `changeLine`（页面本来就在 `AuditChainPage.vue:1117-1124`
为第六格算 `toolEffect(...)`；`n5` 在 `:333-344` 有 `toolEffectOf`）。当
`!effect && outcome === 'executed' && toolKind === 'write'` 时返回一句**新**文案，陈述台账事实，而不是断言
「没有写入发生」。**写**这个门槛很重要：**读**类工具同样会是 `effect:null`、`outcome:executed`，而对一次读，
「没有改动」正是对的读法 —— 它必须继续用 `changeNone`；清单答不上来的工具（`unknown`）也必须继续用
`changeNone`（不能把它当成写）。这句话必须对读面能看到的东西保持诚实：*本次执行没有新增台账行*（可选补一句：
重复调用**可能**被幂等复用、台账行也**可能**在读取窗口之外）。若只用 `outcome` + `toolKind`，证不出「被复用」
（`matchEffect` 不读 `detail`）；要把「被复用」写成事实，需按选项 B1 去读 `detail` 里的复用 id。

已落地键 `keelbase.sixQ.changeAbsorbed`：中文「本次执行未新增写入 —— 本执行名下没有台账行（重复调用可能被
幂等复用）」/ 英文 "No new write for this execution — no ledger row of its own (a repeated call may have been
reused by idempotency)"。

影响面：

- **逻辑：** `keelbase-ui/host-overlay/src/keelbase/sixQuestions.mjs` —— `changeLine`（`:141,153-158`）新增
  `outcome` 与 `toolKind`；`composeSix`（`:675-689`）传 `outcome: row?.outcome` 与 `toolKind`；页面在
  `sixOf`（`AuditChainPage.vue:1069-1107`）里算一次 `const kind = toolEffect(...)`，同时给 `changeLine` 与
  `meaningText` 用；`scripts/n5-acceptance-reading.mjs:398-415` 传
  `toolEffectOf(ctx.inventory.get(row.tool))`。
- **文案：** `keelbase-ui/host-patches/0002-governance-ui.patch` 的词条表（中文在 `:2035`，另有英文块）与
  镜像 `scripts/n5-acceptance-reading.mjs:130`；缺键会把键名印出来、触发泄漏判据。
- **测试：** 只要新分支以 `outcome==='executed'` **且** `toolKind==='write'` 为门槛，原有断言**全部保持绿**：
  `scripts/yd42-six-questions.test.mjs:533-534`（declined，未传 `outcome` → `changeNone`）、`:537-540`
  （refused →「nothing was changed」）与 `run-audit-two-cases-scenarios.mjs:502`（blocked → `changeBlocked`）
  都没有「写 + 执行」的结局。新增一条测试：`effect:null, outcome:'executed', toolKind:'write'` →
  `changeAbsorbed`，仍 `answered:true`、仍 6/6；再加一个读数例：`effect:null, outcome:'executed',
  toolKind:'read'` → 仍是 `changeNone`。
- **演示 / 验收脚本：** W56 两例门（`run-audit-two-cases-scenarios.mjs`）只断言 blocked 的改动格与那条带
  effect 的批准行，故 87 ok 不受影响；N5 读数仍是 6/6；CSV 形状不变（仍是那六列）。
- **运行时：** 不动。**改动面：** 最小。

#### 选项 B —— 改判定 / 配对（两个变体）

**B1 —— 只改读面（今天就能做）。** 复用已经写在行上：`detail` 带着
`… -> ok (effect N reused: the same call)`（`02-probe.json` 第 17 行）。读面可以像
`recordedObjectIn`/`recordedTypedObject` 读 `detail` 里行末的键那样（`sixQuestions.mjs:516-581`），按同一种
「单拼写、钉住句末」的方式把 effect id 读出来，再从已加载的台账里挂上那条 effect，让 ④ 展示那一笔的改前 / 改后，
且**标明这是被复用的写、不是本次调用的**。不动运行时；`matchEffect` 仍是「精确 `executionId`、不猜」。

影响面：`auditQuery.mjs`（在 `matchEffect` 旁加一条识别复用的配对）、`AuditChainPage.vue:938-940`
（`recordOf`）与 `:1069-1107`、`sixQuestions.mjs`（`changeLine` 展示被复用的改前 / 改后并带「复用」标注）、
`scripts/n5-acceptance-reading.mjs`（同一配对），以及页面 / 验收测试。两个前提：(i) 那句复用文案**不在**契约/
文档里 —— 依赖它就是新添一条对运行时 detail 串的耦合，需先把它写进文档 / 用测试钉住；(ii) 被复用的 effect 要在
已加载的 `/ai/tool-effects` 窗口内（一般都在），否则读面得按 id 单独取。

**B2 —— 运行时 / 契约（最干净，需要语义改动）。** 把复用做成结构化字段：审计行上的 `effectId`（或
`reusedEffectId`）、或让重试的 `executionId` 等于被复用 effect 的那个、或在行形状里留一个显式记号。这样就不必
解析文案。

影响面（若推进）：运行时 `GovernedExecutionEngine` 的重用分支（`KEELBASE-AUDIT-TRANSACTION.md:78-79` 引
`:640-644,868-873`）、契约的行 / 台账形状、读面、W1/W2 各 Drill（`:128-233`）、W52 的两 JVM 幂等测试，以及
一切读幂等路径的夹具。两种做法都有同一个风险：把此前那一笔的「改后」当成这次调用的「改后」。
**停止条件：B2 只列选项，不实施。**

#### 选项 C —— 在读面加一条「重复调用 / 未新增写入」状态

由 `outcome==='executed'` **且**没有可配对 effect 推出一个展示状态，让 ④ 与 ⑥ 在该状态下口径一致（例如 ⑥
改为「已执行 · 引擎未为本次执行新增写入」，而不是「写已经在系统里」那一句）。纯展示层，不动运行时。

影响面：比 A 大 —— 页面渲染与结果 / 含义句（`AuditChainPage.vue:883-894,1117-1124`）、`labels.ts` 里新增一个
词与配色（`outcomeTagType`，`:375-394`）、词条表、CSV 导出（`auditQuery.mjs` 的 `csvText`/`checkCsvText`），
以及页面 / CSV / 验收测试。必须全程用业务词（`leaksIn` 规则，`sixQuestions.mjs:787-805`）。只靠
`outcome` + 无配对 effect 的朴素 C，只能说「没有新增台账行」；要让它说「被幂等吸收」，就得同时读 `detail` 里
的复用 id（即借用 B1 的解析）—— 那才是把这个状态说得诚实的方式。

### 七、建议

先做**选项 A**：它去掉「没有写入发生」这句假话，保住 6/6，不需要运行时改动，也不碰既有的被拦 / 被拒 /
被驳回读数。若产品希望 ④ 展示*被复用*那笔写的改前 / 改后，**B1** 在读面上可达 —— 用行上已有的复用 id 即可，
但先把那句 detail 写进文档 / 钉住。**B2** 只作为运行时 / 契约的决策来开。若希望状态以徽标或词可见，做**选项 C**。

### 八、边界 / 未验证

1. 未起栈；复现是对一条已记录行的纯模块夹具。真栈读数是 `D:/Rain6fish/handoff/w56-two-case-gate-2026-12-15/`
   里已有的那一次。
2. 执行 id 的分叉**有证据**：探针里五秒内的那次重复（第 17 行 `executionId=92ce3457…` vs effect #3
   `execution_id=83b0b1c9…`）。第 #29 行自己的 `detail` 没有被逐字引在证据里（05 那份投影不含 `detail`），但
   它与第 17 行是同一条重用分支、同一个 id 分叉；真页面的 `executionId` 配对两处都漏。修法选项不依赖那 13 秒。
3. 探针的简化配对（工具 + 五秒）与真页面的配对（精确 `executionId`）在「五秒内的重复」上可能不一致；读者所见
   以页面的规则为准。
4. 这个缺陷该按「文案」「状态」还是「配对」关，是产品口径；本笔记不改词条表。
5. 没有现成测试钉住「`executed` + `effect:null` → `changeNone`」；受影响的测试是**读过**，不是**跑过**。

### 九、证据

| 文件 | 内容 |
| --- | --- |
| `D:/Rain6fish/handoff/w56-two-case-gate-2026-12-15/05-unchanged-retry.log` | 真正的重复：`effectId: 5`、`effects for this conversation: []`、`total side_effects: 4`、链 26–29 |
| `.../06-six-cells.json` | 第 29 行 `ledger: null`；④/⑥ 的措辞 |
| `.../02-probe.log` | 有变化的更新 `effectId: 3`；重复调用返回同一个 effect |
| `.../02-probe.json` | 第 17 行 `detail` = `… (effect 3 reused: the same call)`；第 17 行 `executionId=92ce3457…` vs effect #3 `execution_id=83b0b1c9…` |
| `handoff/w52-w17-l2-2026-12-14.md:101,105` | 台账保留第一次执行 id；重试终态行有它自己的 id |
| `keelbase-docs/KEELBASE-AUDIT-TRANSACTION.md:78-79,141` | 重用分支：无第二条业务行、无第二条 effect |
