# Single-identity acceptance — one ordinary account, 25 minutes / 单身份验收 — 一个普通账号，25 分钟

> **Status**: prepared, **not executed**. No real non-developer has run this session. Evidence ceiling
> **E3**; no E4. Do not write "passed" until the session and its readings are attached.
>
> **Decision**: 2026-12-01 monthly meeting §11 item 4 — the six answers must be answerable on the
> caller's own action, in one identity, without opening the audit chain to an ordinary account.
>
> **状态**：已备好，**未执行**。尚无真实非开发者跑过本场次。证据上限 **E3**；无 E4。在拿到场次与读数之前，
> 不要写「通过」。
>
> **决议**：2026-12-01 月会 §11 第 4 项 —— 六问必须在调用方**本人**的动作上、用**一个身份**答出，且不把
> 审计链开放给普通账号。

## English

### Preconditions

- An **ordinary account** (role `user`; not `admin`, not `audit_reader`). The seeded `alex` account is
  the intended one.
- The demo host is up with its seed data; the clock is +08.
- The person has **no author help** and is not a developer. One 25-minute timer.
- The effect used for step 4 must be one this account caused. Open it in the action center
  (`/keelbase-governance/action-center`) and expand the row.

### Five steps and what to record

| # | Do | Record | Pass looks like |
|---|---|---|---|
| 1 | Sign in as the ordinary account; ask the AI "which customers need attention this week?" | The answer and the customers it names | The answer names the seeded high/critical customers by business name, not by a bare id |
| 2 | Approve one follow-up from the action center (or the confirmation card) | Tool name, effect id, time | The write is approved and executed; the row appears in the ledger |
| 3 | Open CRM and find the record the write landed on | Record name and key | The record is found without a developer's help |
| 4 | Back in the action center, expand the same effect; read the six questions | The six lines verbatim; mark each answered or not | **6/6** answered; the "change" cell contains the note the write recorded (for `escalate_customer`); "who confirmed" names the approver or says it was not recorded |
| 5 | Revoke the effect | What the target looks like afterwards; the audit row | The target is gone/soft-deleted; the audit row remains |

### Acceptance

All of: zero help, ≤ 25 minutes, six answers **6/6**, the "change" cell contains the written content,
and after revoke the target is gone while the audit row remains. E3 only; no E4.

### Failure conditions

Any step needs a developer; fewer than 6/6; the "change" cell is blank or says "not recorded" for a
write that did record the note; revoke leaves the target visible; the audit row is missing.

### Known boundary

The host's write tools return only an `id`, so a host update's "change" cell may honestly say the
after value was not recorded. That is the registered host-integration gap, not a pass. Use the
follow-up tool that returns its `note` for the 6/6 reading.

## 中文

### 前置

- 一个**普通账号**（角色 `user`；不是 `admin`、不是 `audit_reader`）。种子账号 `alex` 即预期账号。
- 演示宿主已起、种子数据在；时钟为 +08。
- 执行人**零求助**、不是开发者；一只 25 分钟计时器。
- 第 4 步用的副作用必须是该账号自己造成的。在行动中心
  （`/keelbase-governance/action-center`）摊开那一行。

### 五步与要记什么

| # | 做什么 | 记什么 | 通过的样子 |
|---|---|---|---|
| 1 | 用普通账号登录；问 AI「本周哪些客户需要关注？」 | 回答，以及它点名的客户 | 用业务名点出种子里 high/critical 的客户，不是裸 id |
| 2 | 在行动中心（或确认卡）批准一条跟进 | 工具名、副作用 id、时间 | 写被批准并执行；台账出现这一行 |
| 3 | 打开 CRM，找到这次写落在的那条记录 | 记录名与主键 | 无需开发者帮助即可找到 |
| 4 | 回行动中心，摊开同一条副作用；读六问 | 六行原文；逐格标「有答 / 无答」 | **6/6** 有答；「改成什么」写出这次写记下的内容（`escalate_customer` 为跟进文字）；「谁确认」点名批准人或如实说未记录 |
| 5 | 撤销这条副作用 | 目标之后的样子；审计行 | 目标消失 / 软删；审计行仍在 |

### 验收

同时满足：零求助、≤ 25 分钟、六问 **6/6**、「改成什么」含写入内容、撤销后目标消失且审计行仍在。
只到 E3，无 E4。

### 失败条件

任何一步需要开发者；少于 6/6；对一条确实记了文字的写，「改成什么」为空或写「未记录」；撤销后目标仍
可见；审计行缺失。

### 已知边界

宿主的写工具只交回 `id`，故一次宿主改行的「改成什么」可能如实写「改后未记录」。那是已登记的宿主集成
缺口，不是通过。要让 6/6 成立，用会交回自身 `note` 的跟进工具。

---

**Evidence to attach / 要附上的证据**：account / 账号 · start and end time / 起止时刻 · tool and effect
id / 工具与副作用 id · the six lines verbatim / 六行原文 · screenshots or a recording / 截图或录屏 ·
what the target looked like after revoke / 撤销后目标的样子 · the audit row id / 审计行 id.
