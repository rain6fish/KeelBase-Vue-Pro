<!-- SPDX-License-Identifier: Apache-2.0 -->
<!--
  助手面板：**一块对话**。外壳（抽屉）在 `AssistantDrawer.vue`，这里只画内容，故同一块面板将来可以挂在别处。

  **它为什么长这样。** 上一版是「会话列 + 消息列 + 两张卡」三块并排，把主仓那块面板的**信息结构**搬了过来、
  却没搬它的**视觉语法**：没有头像、没有气泡、没有分隔线，卡片里的行直接是一串 `<span>`，于是原始工具名与
  `crm_customer#18` 一类的标识符裸着画出来，还各自撑出一条横向滚动条。这一版按**对话**来组织 —— 会话收进头部
  一个下拉、消息占满中间、要人决定的那一笔**就出现在它产生的地方**（对话尾部一张卡），而不再是一个并排的小格子。

  与主仓那块同名面板的差别，逐条写在这里，因为它们是**本部署**的事实、不是画法：
  **①** 会话来自 `ai1`（`/admin-api/ai1/...`），不是主仓那条；**②** 写卡走运行时的 `/ai/tool-effects`
  （它只记写），只读调用另由宿主从审计链列成一张只读卡（`/keelbase/assistant/tool-calls`）；**③** 确认卡**在这一页内决定**
  （`/ai/my/confirmations/{token}/decide`，按调用方）—— 治理控制台那几页是**管理员专属**，普通调用方跳过去
  是死路；**④** 确认卡写出**这次写入要用的业务事实**（运行时已在 `arguments` 里供出），读者才核得对要写的是谁；
  记录**自己的文字**仍不打印 —— `mask.ts` 那条红线针对的是**已有记录**，不是这份提议的入参。

  The assistant panel: **one conversation**. The shell (a drawer) is `AssistantDrawer.vue`; this draws only the
  content, so the same panel can be mounted elsewhere later.

  Why it looks like this: the previous version put a session column, a message column and two card columns side
  by side. It had carried over the main repo's **information structure** but not its **visual grammar** — no
  avatar, no bubbles, no separators, and the card rows were bare `<span>`s, so raw tool names and identifiers
  like `crm_customer#18` were drawn as they are, each column pushing out its own horizontal scrollbar. This
  version is organised as a **conversation**: the sessions fold into one select in the head, the messages take
  the body, and the write that needs a person **appears where it was caused** — a card at the tail of the flow.

  How it differs from the main repo's panel of the same name, named because each is a fact about this deployment
  rather than a drawing choice: **①** sessions come from `ai1`, not from the main repo's path; **②** the write
  card reads the runtime's `/ai/tool-effects` (writes only), and the read-only calls are a separate card the
  host draws from the audit chain (`/keelbase/assistant/tool-calls`); **③** the
  confirmation card **decides in place** (`/ai/my/confirmations/{token}/decide`, caller-scoped) because the
  governance console's pages are administrator-only; **④** the confirmation card draws **the business facts the
  write will use** (served in `arguments`), so the reader can check who or what is written; a record's **own
  text** is still never printed — `mask.ts`'s red line is about existing records, not a proposal's arguments.
-->
<template>
  <div class="assistant-panel">
    <!-- 头部：头像 · 标题 · 会话下拉 · 新会话 -->
    <div class="panel-header">
      <div class="ai-avatar">
        <Icon icon="ri:robot-2-line" :size="20" color="#fff" />
      </div>
      <div class="panel-id">
        <div class="panel-title">{{ t('keelbase.assistant.panel.title') }}</div>
        <div class="panel-sub">{{ t('keelbase.assistant.panel.sessions', { n: sessions.length }) }}</div>
      </div>
      <el-select
        v-model="sessionId"
        class="session-select"
        size="small"
        :placeholder="t('keelbase.assistant.panel.selectPlaceholder')"
        :disabled="!sessions.length"
        @change="open"
      >
        <el-option v-for="s in sessions" :key="s.id" :label="maskTitle(s.title)" :value="s.id" />
      </el-select>
      <el-button size="small" :loading="busy" :disabled="!agent.configured" @click="startNew">{{ t('keelbase.assistant.panel.newSession') }}</el-button>
    </div>

    <div v-if="!agent.configured" class="panel-note">
      {{ t('keelbase.assistant.panel.noAgentBefore') }}<code>keelbase.assistant.agent-id</code>{{ t('keelbase.assistant.panel.noAgentAfter') }}
    </div>

    <!-- 对话 -->
    <div ref="bodyRef" class="panel-body">
      <div v-if="!messages.length && !streaming && !streamError" class="panel-empty">
        {{ t('keelbase.assistant.panel.empty') }}
      </div>

      <div v-for="m in messages" :key="m.id" class="row" :class="m.role === 'user' ? 'right' : 'left'">
        <div class="bubble" :class="m.role === 'user' ? 'user-bubble' : 'assistant-bubble'">
          <!-- The reasoning is folded away by default. It is the model's own monologue — measured, and it
               often contains self-corrections like "Wait — but I just…" — and printed in full it outweighs
               the sentence actually being answered. Folding is not hiding: one click shows it, and keeping
               it is still right, because this runtime treats reasoning as something auditable. -->
          <!-- 思考过程默认折起。它是模型自己的一段独白（实测常有「Wait — but I just…」这类自我更正），
               摊出来能盖过它真正给出的那句话 —— 而这块面板要的是**回答**。折起来不等于藏起来：一次点击
               就能看到，而它留在那里仍然是对的（本运行时把推理当可审的东西记着）。 -->
          <details v-if="m.reasoning" class="thinking">
            <summary>{{ t('keelbase.assistant.panel.thinking') }}</summary>
            <div class="thinking-text">{{ m.reasoning }}</div>
          </details>
          <!-- The assistant's text is rendered with inline bold; **what the user typed is shown as typed** —
               see the note above `boldSegments`. -->
          <!-- 助手的话按行内粗体渲染；**用户自己打的字按原样显示** —— 见 `boldSegments` 上方那条注释。 -->
          <div v-if="m.role === 'user'" class="text">{{ m.content }}</div>
          <div v-else class="text">
            <template v-for="(seg, i) in boldSegments(m.content)" :key="i">
              <strong v-if="seg.bold">{{ seg.text }}</strong>
              <template v-else>{{ seg.text }}</template>
            </template>
          </div>
        </div>
      </div>

      <!-- Revoke, at the completion of the turn that produced the write, instead of sending the reader
           down to the ledger below. Only revocable rows; an audit reader gets no strip at all because the
           same write gate is absent and the server would refuse the call anyway. -->
      <!-- 助手这一轮执行完，就地给出撤销入口：入口跟着产生它的那一轮，而不是让读者去下面的台账里找。
           只列可撤的行；审计读者没有这道写闸，故整条不出现 —— 服务端本来也会拒。 -->
      <div v-if="turnEffects.length && canWrite" class="turn-effects">
        <div class="turn-effects-head">{{ t('keelbase.assistant.panel.turnEffects', { n: turnEffects.length }) }}</div>
        <div v-for="e in turnEffects" :key="e.id" class="effect-row">
          <span class="effect-tool" :title="e.toolName">{{ toolText(e.toolName) }}</span>
          <span class="muted" :title="e.resultType || ''">{{ effectRecord(e) }}</span>
          <el-button size="small" link type="danger" @click="revoke(e)">
            {{ t('keelbase.effects.revoke') }}
          </el-button>
        </div>
      </div>

      <!-- What this turn read. A read has no revoke action, so it is a separate strip and not behind the
           write gate — an audit reader sees it too. -->
      <!-- 这一轮读到了什么。只读调用没有可撤动作，故与撤销条分开、也不进写闸 —— 审计读者同样看得到。 -->
      <div v-if="turnReads.length" class="turn-effects">
        <div class="turn-effects-head">{{ t('keelbase.assistant.panel.turnReads', { n: turnReads.length }) }}</div>
        <div v-for="c in turnReads" :key="c.id" class="effect-row">
          <el-tag size="small" effect="plain" :type="outcomeTagType(c.outcome, false)">
            {{ outcomeText(c.outcome) }}
          </el-tag>
          <span class="effect-tool">{{ toolText(c.toolName) }}</span>
          <span class="muted">{{ readAt(c.createdAt) }}</span>
        </div>
      </div>

      <div v-if="streaming" class="row left">
        <div class="bubble assistant-bubble">
          <div v-if="thinking" class="thinking-live">{{ thinking }}</div>
          <div class="text">
            <template v-for="(seg, i) in boldSegments(reply)" :key="i">
              <strong v-if="seg.bold">{{ seg.text }}</strong>
              <template v-else>{{ seg.text }}</template>
            </template>
            <span class="caret">▌</span>
          </div>
        </div>
      </div>

      <!-- On failure the reader gets one plain sentence. The raw exception (the model's 401 body, its Java
           class name, the request id) goes to the console log, not here: it is for whoever maintains the
           deployment, while the reader needs to know what happened and what to do about it. -->
      <!-- 失败时只给读者一句人话。原始异常（模型的 401 报文、Java 类名、request id）进控制台日志，
           不进这一块：它是维护者看的，而读者要的是「这次没成，我该做什么」。 -->
      <div v-if="streamError" class="panel-error">
        <div>{{ errorHeadline }}</div>
        <div class="panel-error-hint">{{ t('keelbase.assistant.panel.consoleHint') }}</div>
      </div>

      <!-- When the confirmation cards cannot be read, say so: a card that looks current is exactly the
           one a reader would act on. The reader can ask again from here — a fault that leaves only a
           sentence and no way forward makes the page look dead until the next turn. -->
      <!-- 待确认卡读不到时说出来：一张看着像最新的卡，正是读者会照着去点的那一张。读者能从这一块再问一次 ——
           一次故障若只留一句话、不给去路，页面在下一轮之前看着就像死了。 -->
      <div v-if="cardsError" class="panel-error">
        <div>{{ t('keelbase.assistant.panel.cardsFailed') }}</div>
        <el-button
          size="small"
          link
          type="primary"
          :loading="cardsLoading"
          @click="loadCards()"
        >
          {{ t('keelbase.common.refresh') }}
        </el-button>
      </div>

      <!-- A write waiting on a person, at the tail of the conversation that produced it. The card shows
           **the business facts this write will use** — the runtime already serves them in `arguments` — so
           the reader can check who or what is about to be written. A record's **own text** is still not
           printed: that `mask.ts` red line is about existing records, not about this proposal's arguments. -->
      <!-- 待我确认：一笔写悬在这里，等一个人。它出现在对话尾部，因为它就是这一轮产生的。
           卡上写出**这次写入要用的业务事实**（运行时已在 `arguments` 里供出），读者才核得对「要建的到底是谁」；
           记录**自己的文字**仍不打印 —— 那是 `mask.ts` 的红线，针对的是**已有记录**，与这**一份提议**的入参不是一回事。 -->
      <div v-for="c in pending" :key="c.token" class="confirm-card">
        <div class="confirm-head">
          <el-tag size="small" effect="plain" type="warning">{{ t('keelbase.assistantCard.pending') }}</el-tag>
          <el-tag v-if="c.riskLevel" size="small" effect="plain">{{ c.riskLevel }}</el-tag>
          <!-- The registered name is the maintainer's handle on a tool: kept in the hover title, off the
               face. The card says what the tool does, not what it is called inside this machine. -->
          <!-- 注册名是维护者认这个工具的手柄：放在悬浮标题里，不上台面。卡片说这个工具做什么，而不是它在
               这台机器里叫什么。 -->
          <span class="confirm-title" :title="c.toolName || ''">{{ toolText(c.toolName) }}</span>
        </div>
        <div v-if="c.impact?.actions" class="note">
          {{ t('keelbase.assistantCard.impact', { n: c.impact.actions }) }}
        </div>
        <div class="confirm-args">
          <div class="confirm-args-title">{{ t('keelbase.assistantCard.argsTitle') }}</div>
          <div v-if="argEntries(c).length" class="confirm-args-list">
            <div v-for="a in argEntries(c)" :key="a.key" class="confirm-arg">
              <span class="confirm-arg-key">{{ argLabel(a.key) }}</span>
              <span class="confirm-arg-value">{{ a.value }}</span>
            </div>
          </div>
          <div v-else class="note">{{ t('keelbase.assistantCard.noArgs') }}</div>
        </div>
        <div class="confirm-actions">
          <el-tag v-if="expiredCard(c)" size="small" effect="plain" type="info">
            {{ t('keelbase.assistantCard.expired') }}
          </el-tag>
          <el-button
            size="small"
            :loading="deciding.get(c.token) === 'decline'"
            :disabled="deciding.has(c.token) || expiredCard(c)"
            @click="decide(c.token, 'decline')"
          >
            {{ t('keelbase.assistantCard.decline') }}
          </el-button>
          <el-button
            size="small"
            type="primary"
            :loading="deciding.get(c.token) === 'approve'"
            :disabled="deciding.has(c.token) || expiredCard(c)"
            @click="decide(c.token, 'approve')"
          >
            {{ t('keelbase.assistantCard.approve') }}
          </el-button>
        </div>
      </div>

      <!-- My recent writes: the runtime ledger records writes only; reads are the card below. -->
      <!-- 我最近的写：运行时那条台账只记写；只读调用在下面单独一张卡。 -->
      <div v-if="effects.length" class="effects">
        <div class="effects-head">{{ t('keelbase.assistant.panel.recentWrites', { n: effects.length }) }}</div>
        <div v-for="e in effects" :key="e.id" class="effect-row">
          <el-tag size="small" effect="plain" :type="outcomeTagType(e.status, false)">
            {{ outcomeText(e.status) }}
          </el-tag>
          <span class="effect-tool" :title="e.toolName">{{ toolText(e.toolName) }}</span>
          <span class="muted" :title="e.resultType || ''">{{ effectRecord(e) }}</span>
          <!-- Revoking in place, under the same write gate the governance pages use: the audit
               reader gets no button, and the server would refuse the call anyway. -->
          <!-- 就地撤销，走治理页同一道写闸：审计读者没有按钮，服务端本来也会拒这次调用。 -->
          <el-button
            v-if="e.revocable && canWrite"
            size="small"
            link
            type="danger"
            @click="revoke(e)"
          >
            {{ t('keelbase.effects.revoke') }}
          </el-button>
          <span v-else-if="e.revocable" class="muted">{{ t('keelbase.assistant.panel.revocable') }}</span>
        </div>
        <div class="note">{{ t('keelbase.assistant.panel.writesOnly') }}</div>
      </div>

      <!-- My recent reads: this session's read-only tool calls from the audit chain. Read-only, so there
           is no revoke control; the write card is above. -->
      <!-- 我最近的读：审计链里本会话的只读工具调用。只读，故没有撤销入口；写那一张在上面。 -->
      <div v-if="readCalls.length" class="effects">
        <div class="effects-head">{{ t('keelbase.assistant.panel.readCalls', { n: readCalls.length }) }}</div>
        <div v-for="c in readCalls" :key="c.id" class="effect-row">
          <el-tag size="small" effect="plain" :type="outcomeTagType(c.outcome, false)">
            {{ outcomeText(c.outcome) }}
          </el-tag>
          <span class="effect-tool">{{ toolText(c.toolName) }}</span>
          <span class="muted">{{ readAt(c.createdAt) }}</span>
        </div>
        <div class="note">{{ t('keelbase.assistant.panel.readsNote') }}</div>
      </div>
    </div>

    <!-- 输入 -->
    <div class="panel-footer">
      <el-input
        v-model="draft"
        type="textarea"
        :rows="2"
        resize="none"
        :disabled="!sessionId || busy"
        :placeholder="t('keelbase.assistant.panel.inputPlaceholder')"
        @keydown.enter.exact.prevent="send"
      />
      <el-button type="primary" :loading="busy" :disabled="!sessionId" @click="send">{{ t('keelbase.assistant.panel.send') }}</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  assistantApi,
  type AssistantAgent,
  type AssistantMessage,
  type AssistantSession,
  type AssistantToolCall,
} from '@/keelbase/assistantApi'
import { confirmationApi, effectApi, type ConfirmationItem, type EffectRow } from '@/keelbase/governanceApi'
import { maskTitle } from '@/keelbase/mask'
import { outcomeLabelKey, outcomeTagType, toolLabelKey } from '@/keelbase/labels'
import { runtimeErrorMessage } from '@/keelbase/runtime'
import { useConsoleWriteAllowed } from '@/keelbase/consoleRole'
import { useI18n } from 'vue-i18n'

const { t, te } = useI18n()
/** The same write gate as the governance pages: the audit reader gets no revoke control. */
/** 与治理页同一道写闸：审计读者没有撤销控件。 */
const { canWrite } = useConsoleWriteAllowed()

/** How many ledger rows the card and the turn strip read at a time. */
/** 卡片与撤销条一次读多少行台账。 */
const EFFECT_WINDOW = 10

const agent = ref<AssistantAgent>({ configured: false, agentId: null })
const sessions = ref<AssistantSession[]>([])
const sessionId = ref<number | null>(null)
const messages = ref<AssistantMessage[]>([])
const effects = ref<EffectRow[]>([])
/**
 * The read-only tool calls of the open session, and those this page's latest turn produced. A read has
 * no revoke action, so the two lists are display only; the per-turn one uses the audit row's id as its
 * floor, the same monotonic key the effect strip uses.
 *
 * 当前会话的**只读**工具调用，以及本页最近一轮产生的那部分。读没有可撤动作，故两张列表都只读；
 * 逐轮那份用审计行 id 当起点，与撤销条用的是同一种单调键。
 */
const readCalls = ref<AssistantToolCall[]>([])
const turnReads = ref<AssistantToolCall[]>([])
const turnReadFloor = ref<number | null>(null)
const pending = ref<ConfirmationItem[]>([])
/**
 * The tokens whose decision is on the wire. A second click on either button is a no-op while its first
 * one is in flight — two decisions for one write race each other, and the loser shows the reader a raw
 * 「裁决没有通过」 for a decision that was already taken (2026-12-27 review).
 *
 * 正在途中的那几张卡的 token。第一笔还在路上时，两个按钮上的第二次点击都是空操作 —— 一条写发出两条裁决
 * 会互抢，输掉的那条会给读者看一句原始的「裁决没有通过」，而那笔裁决其实已经生效（2026-12-27 评审）。
 */
const deciding = reactive(new Map<string, 'approve' | 'decline'>())
/**
 * The card read failed. Kept apart from 「没有卡」: a fault that leaves yesterday's cards on screen reads
 * as current, which is the one thing a confirmation card must never do.
 *
 * 卡片读取失败。与「没有卡」分开：一次故障把上一批卡片留在屏幕上，看着像最新的 —— 确认卡最不能这样。
 */
const cardsError = ref('')
/**
 * A card read is on the wire. It keeps the error block's retry from being pressed twice into two reads,
 * and it gives that button its own loading state.
 *
 * 一次卡片读取正在路上。它让错误块的重试不会被连按成两次读取，也给那个按钮自己的 loading 状态。
 */
const cardsLoading = ref(false)
/**
 * The clock the expiry test reads. A card can pass its expiry **while it sits on screen**, and nothing
 * else on the panel changes at that moment — `Date.now()` inside a template is not reactive, so without
 * this the card kept two live buttons (and no 「已超时」) until some unrelated re-render.
 *
 * 过期判断读的这一只钟。一张卡可能在**停在屏幕上**的时候越过有效期，而那一刻面板上没有任何别的东西会变 ——
 * 模板里直接读 `Date.now()` 不进响应式，没有它，卡片会一直摆着两个还能点的按钮（也不显示「已超时」），
 * 直到某次无关的重画。
 */
const nowMs = ref(Date.now())
/**
 * The revocable writes this page's latest turn produced, and the ledger id the turn started after.
 * The strip by the completed reply reads from these; `null` means no turn has run on this page yet.
 *
 * 本页最近一轮产生、可撤销的写，以及这一轮开始时的台账 id。完成消息旁的撤销条读这两个值；
 * `null` 表示本页还没跑过一轮。
 */
const turnEffects = ref<EffectRow[]>([])
const turnFloor = ref<number | null>(null)
const draft = ref('')
const busy = ref(false)
const streaming = ref(false)
const thinking = ref('')
const reply = ref('')
const streamError = ref('')
const bodyRef = ref<HTMLElement | null>(null)

/**
 * One plain line saying what failed, split by **what the reader can do**: a 401-class failure (the key
 * was refused) only an administrator can fix, while any other failure the reader may retry. The raw
 * body never takes part in rendering — it carries a Java class name, a `request_id` and the tail of the
 * key, which are the maintainer's material and are recorded by `console.error` below.
 *
 * 一行给人读的失败说明。分两句是由**读者能做什么**定的：401 那一类（密钥被拒）只有管理员能处理，
 * 其余失败读者可以稍后重试。原始报文不参与渲染 —— 它含 Java 类名、`request_id`、密钥尾号，
 * 是维护者的材料，已由 `console.error` 记下。
 */
const errorHeadline = computed(() => {
  if (/401|unauthori[sz]ed|invalid[_\s-]?api[_\s-]?key|api key.*invalid/i.test(streamError.value)) {
    return t('keelbase.assistant.panel.errorUnreachable')
  }
  return t('keelbase.assistant.panel.errorFailed')
})

/** The tool in the reader's language, falling back to the registered name. */
/** 工具名，用读者的语言；不认识就保留注册名。 */
function toolText(name: string | null | undefined): string {
  if (!name) return '—'
  const key = toolLabelKey(name)
  return key ? t(key) : name
}

/**
 * An argument's **name** in the reader's language; a key this console does not know is shown as itself,
 * never guessed.
 *
 * 入参的**键**用读者的语言说；控制台不认识的键原样显示 —— 不猜。
 */
function argLabel(key: string): string {
  const i18nKey = `keelbase.assistantCard.arg.${key}`
  return te(i18nKey) ? t(i18nKey) : key
}

/**
 * An argument's **value**: an object is flattened to compact JSON and anything else is shown as it is —
 * what is drawn is the value that will be written. The record's own text is not on this path, so the
 * masking rule is untouched.
 *
 * 入参的**值**：对象压成紧凑 JSON，其余原样 —— 画出来的就是**将要写入**的那个值。记录自己的文字不在
 * 这条路径上，故那段掩码规矩不受影响。
 */
function argEntries(c: ConfirmationItem): { key: string; value: string }[] {
  return Object.entries(c.arguments ?? {}).map(([key, value]) => ({
    key,
    value:
      value === null || value === undefined
        ? '—'
        : typeof value === 'object'
          ? JSON.stringify(value)
          : String(value),
  }))
}

/** An outcome in the reader's language, falling back to the raw word the runtime used. */
/** 结局，用读者的语言；不认识就保留运行时用的那个词。 */
function outcomeText(outcome: string | null | undefined): string {
  if (!outcome) return '—'
  const key = outcomeLabelKey(outcome)
  return key ? t(key) : outcome
}

/**
 * A read call's time as a short local clock reading. The card answers **when** in this turn it read,
 * not which day — the session card is already scoped to one session, so a date would crowd a row.
 *
 * 一次读调用的时间，按本地短时钟画。卡片答的是「这一轮什么时候读的」，不是哪一天 —— 会话卡本来就限定在
 * 一条会话里，日期只会挤占一行。
 */
function readAt(iso: string): string {
  const when = new Date(iso)
  if (Number.isNaN(when.getTime())) return iso
  return when.toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit', second: '2-digit' })
}

/**
 * A piece of the assistant's text, and whether it was marked as bold.
 *
 * 助手的一段文字，以及它有没有被标成粗体。
 */
interface Segment {
  text: string
  bold: boolean
}

/**
 * Splits the assistant's text on `**bold**` runs, so those read as bold instead of as asterisks.
 *
 * **Why not `v-html`.** This text is the model's output — content the deployment does not author and does not
 * control. Handing it to `v-html` would make every reply an HTML injection surface, and escaping it first is a
 * second thing to get right. Instead the text is only ever *split*, and the pieces are rendered as ordinary
 * Vue children: there is no HTML parsing anywhere on this path, so there is nothing to inject into.
 *
 * **Only the assistant's side.** What the user typed is shown as typed — turning their own `**` into bold would
 * be this panel editing their words back at them. The model's output is the only thing here that arrives with
 * markdown in it.
 *
 * **An unterminated `**` stays literal**, which is what streaming looks like: while the model is still emitting
 * a bold run, the opening marker is not yet paired, so it shows as a marker for a moment and settles. Pairing
 * it early would mean guessing where a run ends.
 *
 * 把助手的文字按 `**粗体**` 切开，好让它们读作粗体、而不是星号。
 *
 * **为什么不用 `v-html`。** 这段文字是**模型的输出** —— 本部署既不是它的作者、也控制不了它。把它交给
 * `v-html`，等于让每条回复都成为一处 HTML 注入面；而先转义再交出去，是多一件要做对的事。这里只做**切分**，
 * 各段按普通 Vue 子节点渲染：这条路径上**没有任何 HTML 解析**，也就没有可注入的地方。
 *
 * **只管助手那一侧。** 用户自己打的字按原样显示 —— 把他们的 `**` 变成粗体，是本面板在替他们改自己的话。
 * 这里唯一会带着 markdown 来的，是模型的输出。
 *
 * **没配对的 `**` 保持字面**，而那正是流式过程中的样子：模型还在往外吐一段粗体时，起始标记尚未配对，于是它
 * 先像个标记、随后落定。提前配对它，等于去猜那一段在哪儿结束。
 */
function boldSegments(text: string | null | undefined): Segment[] {
  if (!text) return []
  const segments: Segment[] = []
  const pattern = /\*\*([\s\S]+?)\*\*/g
  let end = 0
  for (const match of text.matchAll(pattern)) {
    if (match.index > end) segments.push({ text: text.slice(end, match.index), bold: false })
    segments.push({ text: match[1], bold: true })
    end = match.index + match[0].length
  }
  if (end < text.length) segments.push({ text: text.slice(end), bold: false })
  return segments
}

/**
 * The record a write landed on, one line: what it is, which one, and — when the ledger carried one —
 * its masked title.
 *
 * **Why this does not ask the host.** The governance pages do ask (`resolveRecordName`), and that is
 * right for them: they are administrator-only. This panel is the *ordinary* caller's — the `ai1` grant
 * exists so a non-administrator can use the assistant — and the host's CRM directory needs a CRM
 * permission that caller may simply not hold. Asking anyway is not harmless: the console's axios layer
 * turns each refusal into a visible error toast, so a caller without `crm:customer:query` would see one
 * error per listed write, on a page that is working correctly. Measured on this deployment: an ordinary
 * caller opened the drawer and got four 「没有该操作权限」 toasts for the four rows drawn. The ledger's
 * own fields need no permission and are what this panel draws from.
 *
 * 一次写落在哪条记录上，一行说完：是什么、哪一条，以及（台账带了的时候）**掩码后的**标题。
 *
 * **为什么这里不问宿主。** 治理那几页确实会问（`resolveRecordName`），对它们是**对的**：那几页是管理员专属。
 * 而这一块是**普通调用方**的——`ai1` 那条授权正是为了让非管理员能用助手——而宿主的 CRM 名录要一条**那个调用
 * 方未必持有**的 CRM 权限。**问了不是无害的**：控制台的 axios 层把每次拒绝弹成一条可见的错误提示，于是一个没有
 * `crm:customer:query` 的调用方会在一个**本身工作正常**的页面上、每条被列出的写看到一条错误。本部署实测：普通
 * 调用方打开抽屉，为画出的四行拿到四条「没有该操作权限」。台账自己的字段不需要任何权限，本面板就画它。
 */
function effectRecord(e: EffectRow): string {
  // The type goes through the console's own words (`keelbase.record.*`, the audit page's table); an
  // unknown type keeps the runtime's spelling rather than inventing a word for it.
  // 类型走控制台自己的词条（`keelbase.record.*`，审计页那张表）；不认识的类型保留运行时的写法，不替它编词。
  const typeKey = e.resultType ? `keelbase.record.${e.resultType}` : ''
  const typeWord = typeKey && te(typeKey) ? t(typeKey) : (e.resultType || '—')
  const parts = [typeWord, `#${e.resultId ?? '—'}`]
  if (e.targetTitle) parts.push(maskTitle(e.targetTitle))
  return parts.join(' · ')
}

/**
 * Whether this card can no longer be decided. The queue is read as `pending`, but a card whose expiry
 * passed while it sat on screen is expired all the same — it says so instead of offering two live buttons.
 *
 * 这张卡是否已经不能再裁决。队列按 `pending` 读，但一张在屏幕上放过了有效期的卡同样已经过期 —— 它直接
 * 说出来，而不是摆着两个还能点的按钮。
 */
function expiredCard(c: ConfirmationItem): boolean {
  const at = Date.parse(String(c.expiresAt ?? ''))
  return !Number.isNaN(at) && at <= nowMs.value
}

/** Scroll the newest message into view — a chat that does not is a chat you have to scroll by hand. */
/** 把最新一条滚进视野 —— 不这么做的对话，等于要人自己往下拉。 */
async function scrollToEnd() {
  await nextTick()
  const el = bodyRef.value
  if (el) el.scrollTop = el.scrollHeight
}

/** 两张卡的数据，跑完一轮要重取——写正是在那一轮里落下的。 */
/** The two cards' data; re-read after a turn, because that is when a write lands. */
async function readCards() {
  // `'pending'` has to be said: without it this face answers with **every** confirmation the caller has —
  // approved, declined and timed out alike — so the 「待我确认」 card drew an already-decided row, buttons
  // and all. Measured on this deployment: after a decline the card stayed put with both buttons live. The
  // gate script passes `?status=pending` for the same reason.
  //
  // The cards read **this session's** ledger, not the newest global page: two sessions open in the
  // console otherwise share one window, and a busy session can push this turn's writes out of it. The
  // host's agent-session id is what the governor records as the effect's `conversationId`; before a
  // session is chosen there is nothing to narrow by, and the old global window is kept.
  //
  // `'pending'` 是**要说出来的**：不带它时这条面回的是调用方**全部**的确认（已批的、已拒的、超时的都在），
  // 于是「待我确认」那张卡会把一条**已经决过**的记录也画出来，还配着可点的批准/拒绝。实测本部署：
  // 一次拒绝之后卡片照旧在原处、两个按钮照旧亮着。门禁脚本自己用的就是 `?status=pending`。
  // 两张卡读**本会话**的台账，而不是全局最新页：控制台里两个会话同时开着时，否则会共用一窗，
  // 一个忙的会话就能把本轮的写挤出窗口。宿主 agent 会话号正是治理器记进 effect `conversationId` 的值；
  // 还没选会话时无从收窄，保留原来的全局窗口。
  const sessionConversationId = sessionId.value === null ? undefined : String(sessionId.value)
  // The read face is the host's own (the audit chain), and it needs a session to narrow by; before one
  // is chosen there is nothing to ask for. It starts here so it runs beside the ledger reads.
  //
  // 读面是宿主自己的（审计链），要一个会话才能收窄；还没选会话时没有可问的。在这里起跑，与台账那两读并行。
  const reads = sessionId.value === null
    ? Promise.resolve<AssistantToolCall[]>([])
    : assistantApi.toolCalls(sessionId.value, EFFECT_WINDOW)
  const head = await effectApi.list(1, 1, undefined, sessionConversationId)
  // `/ai/tool-effects` orders oldest first, so page 1 under a bounded limit is the **oldest** window and
  // every fresh write falls outside it. The total is read first and the last page is asked for, so the
  // card keeps following the money. (Measured elsewhere in this console: `AuditChainPage` hit the same
  // edge and now reads the last page for the same reason.)
  //
  // `/ai/tool-effects` 按最旧在前排，故在有界 limit 下取第 1 页拿到的是**最旧**的那一窗，每一次新的写
  // 都落在窗口外。先读总数、再取最后一页，卡片才会跟着钱走。（本控制台别处同样踩过：`AuditChainPage`
  // 出于同一理由改读末页。）
  const lastPage = Math.max(1, Math.ceil(head.total / EFFECT_WINDOW))
  const [written, waiting, readRows] = await Promise.all([
    effectApi.list(lastPage, EFFECT_WINDOW, undefined, sessionConversationId),
    confirmationApi.mine('pending'),
    reads,
  ])
  effects.value = written.items ?? []
  pending.value = waiting
  readCalls.value = readRows
  const floor = turnFloor.value
  turnEffects.value = floor === null ? [] : effects.value.filter((e) => e.id > floor && e.revocable)
  const readFloor = turnReadFloor.value
  turnReads.value = readFloor === null ? [] : readCalls.value.filter((c) => c.id > readFloor)
}

/**
 * The two cards' data, re-read after a turn and after every decision. A failed read is **said**: the
 * confirmation list is emptied rather than left showing cards from before the fault, because a card that
 * looks current is exactly what a reader would act on.
 *
 * 两张卡的数据，跑完一轮、每次裁决之后重取。读取失败要**说出来**：确认卡清空，而不是留着故障之前那一批 ——
 * 一张看着像最新的卡，正是读者会照着去点的那一张。
 */
async function loadCards() {
  cardsLoading.value = true
  try {
    await readCards()
    // Cleared only once a read **succeeds**: clearing up front would make the error block (and the retry
    // on it) vanish the moment the reader presses it, before knowing whether the fault is gone.
    //
    // 只有在一次读取**成功**之后才清：开读就清的话，读者一按重试，错误块（连同重试按钮）立刻消失，
    // 而故障走没走还不知道。
    cardsError.value = ''
  } catch (err) {
    console.error(err)
    cardsError.value = runtimeErrorMessage(err, t('keelbase.assistant.panel.cardsFailed'))
    pending.value = []
  } finally {
    cardsLoading.value = false
  }
}

async function loadSessions() {
  if (!agent.value.agentId) {
    sessions.value = []
    return
  }
  sessions.value = await assistantApi.mySessions(Number(agent.value.agentId))
}

async function open(id: number, refresh = true) {
  sessionId.value = id
  // A turn's revoke strip belongs to the turn that has just run on this page; opening or switching a
  // session leaves it behind, and `send()` re-establishes the floor after this call returns.
  // 本轮撤销条只属于本页刚跑完的那一轮；打开或切换会话就不该带着它，`send()` 会在本调用返回后重设起点。
  turnEffects.value = []
  turnFloor.value = null
  turnReads.value = []
  turnReadFloor.value = null
  messages.value = await assistantApi.messages(id)
  // `streamError` is deliberately **not** cleared here. `send()` ends by calling this to re-read the
  // transcript, so clearing it here wiped the error the send had just recorded — measured: a send that
  // never reached the network showed no error at all, and the page looked like it had simply done
  // nothing. The error is cleared where a send starts, which is where a stale one belongs.
  //
  // Opening or switching a session is a read of **that** session: the ledger card has to follow, or the
  // page shows the previous session's writes until the next turn. `send()` passes `false` because it
  // re-reads once more after setting the turn floor; two reads of one turn are one too many.
  //
  // 这里**刻意不**清 `streamError`。`send()` 结尾会调它重读一次记录，于是清在这里会**抹掉那次发送刚记下的错误**
  // —— 实测：一次根本没走到网络的发送**一个错都不显示**，页面看上去只是「什么都没做」。错误在**一次发送开始时**清，
  // 那才是陈旧错误该被清掉的地方。
  // 打开或切换会话就是对**那一条**会话的读取：台账卡必须跟着换，否则页面会一直显示上一会话的写，直到下一轮。
  // `send()` 传 `false`，因为它在设好本轮起点后会再读一次；一轮读两次就多了一次。
  if (refresh) await loadCards()
  await scrollToEnd()
}

async function startNew() {
  if (!agent.value.agentId) return
  busy.value = true
  try {
    const id = await assistantApi.createSession(Number(agent.value.agentId))
    await loadSessions()
    await open(id)
  } finally {
    busy.value = false
  }
}

async function send() {
  const content = draft.value.trim()
  if (!content || sessionId.value === null) return
  draft.value = ''
  streamError.value = ''
  thinking.value = ''
  reply.value = ''
  // The ledger id before this turn: whatever lands above it was written by this turn, and is offered for
  // revoke beside the reply. The id is monotonic, so no clock comparison is involved.
  // 本轮之前的台账 id：高于它的就是这一轮写下的，回复旁就地给出撤销。id 单调递增，故不涉及时钟比较。
  const floor = effects.value.reduce((max, e) => (e.id > max ? e.id : max), 0)
  // The same floor for reads, from the audit row's own monotonic id: the read list is newest first, so
  // this is the newest read the page knew about before the turn. What lands above it is this turn's.
  //
  // 读调用的同一个起点，取自审计行自己的单调 id：读列表最新在前，故这就是本轮之前页面知道的最新一条读。
  // 高于它的，就是这一轮读到的。
  const readFloor = readCalls.value.reduce((max, c) => (c.id > max ? c.id : max), 0)
  turnEffects.value = []
  turnFloor.value = null
  turnReads.value = []
  turnReadFloor.value = null
  // F-13：先把这条消息插进列表。此前它要等流结束、重读会话之后才出现，读者看到的是
  // 「先思考、后出现我的问题」。流结束后 open() 会用服务端记录整份替换，这一行随之退场。
  // Negative id: never collides with a server id. / 负数 id，不会与服务端 id 撞。
  messages.value.push({
    id: -Date.now(),
    sessionId: sessionId.value,
    role: 'user',
    reasoning: null,
    content,
    status: 0,
    createTime: new Date().toISOString(),
  })
  busy.value = true
  streaming.value = true
  await scrollToEnd()
  try {
    await assistantApi.sendStream(sessionId.value, content, (event) => {
      if (event.event === 'thinking') thinking.value += event.data
      else if (event.event === 'message') reply.value += event.data
      else if (event.event === 'error') {
        streamError.value = event.data
        console.error('[assistant] the model stream reported an error:', event.data)
      }
      scrollToEnd()
    })
  } catch (e) {
    const raw = e instanceof Error ? e.message : String(e)
    streamError.value = raw
    console.error('[assistant] send failed:', raw)
  } finally {
    streaming.value = false
    busy.value = false
    await open(sessionId.value, false)
    // `open()` just cleared the turn floors; they are re-established here so the strips can be computed
    // from the freshly read pages in `loadCards()`.
    // `open()` 刚把本轮起点清空；这里把它们重设好，好让 `loadCards()` 按新读到的两页算出两条列表。
    turnFloor.value = floor
    turnReadFloor.value = readFloor
    await loadCards()
  }
}

/**
 * Revoke one of the caller's own writes here, so the label "revocable" leads somewhere. The server
 * judges ownership and revocability; the page only asks first, then re-reads the cards.
 *
 * 在面板里撤销调用方本人的一次写，好让「可撤销」不只是个标签。归属与可撤性由服务端判定；页面只先问一句，
 * 再把两张卡重读一遍。
 */
function revoke(e: EffectRow) {
  ElMessageBox.confirm(
    t('keelbase.effects.revokeConfirm', { title: e.targetTitle || `#${e.resultId}` }),
    t('keelbase.effects.revoke'),
    { type: 'warning' },
  )
    .then(async () => {
      try {
        await effectApi.revoke(e.id)
        ElMessage.success(t('keelbase.effects.revoked'))
        await loadCards()
      } catch (err) {
        ElMessage.error(runtimeErrorMessage(err, t('keelbase.effects.revokeFailed')))
      }
    })
    .catch(() => undefined)
}

async function decide(token: string, decision: 'approve' | 'decline') {
  if (deciding.has(token)) return
  deciding.set(token, decision)
  try {
    const res = await confirmationApi.decide(token, decision)
    // The server says whether the approved write actually ran. Reporting only "已批准" hid a failed
    // execution: the row left this card and no ledger row appeared, so the reader saw success.
    //
    // 服务端会说批准的那次写到底跑没跑成。只报「已批准」会把失败的执行藏起来：那一行从这张卡上消失、
    // 台账也没有新行，读者看到的就成了成功。
    if (res?.ok === false) {
      ElMessage.error(res.message || t('keelbase.assistant.panel.decisions.failed'))
    } else if (decision === 'decline') {
      ElMessage.success(t('keelbase.assistant.panel.decisions.declined'))
    } else if (res?.success === true) {
      ElMessage.success(t('keelbase.assistant.panel.decisions.approved'))
    } else if (res?.success === false) {
      ElMessage.warning(
        res.message
          ? t('keelbase.assistant.panel.decisions.approvedNotRun', { message: res.message })
          : t('keelbase.assistant.panel.decisions.approvedNoReason'),
      )
    } else {
      // No answer about execution; say exactly that rather than announcing "approved".
      // 对执行结果没有答复；就照实这么说，而不是宣布「已批准」。
      ElMessage.warning(t('keelbase.assistant.panel.decisions.approvedNoAnswer'))
    }
    await loadCards()
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : String(e))
  } finally {
    deciding.delete(token)
  }
}

// Expiry is wall-clock, so the panel needs a tick of its own: a card that passes its expiry while it
// sits on screen has to change on screen, with nothing else having happened to trigger a render.
// Fifteen seconds is finer than any card's remaining life can matter to a person, and coarse enough to
// cost nothing. The interval is the panel's, so it is cleared when the panel goes away.
//
// 过期是墙钟上的事，故面板要有自己的一拍：一张在屏幕上越过有效期的卡必须在屏幕上变样，而不是等着别的事情
// 顺带触发重画。十五秒比任何一张卡剩下的寿命对人要紧的精度都细，又粗到不花什么代价。这一拍属于本面板，
// 面板消失时清掉。
let expiryTick: ReturnType<typeof setInterval> | undefined

onMounted(async () => {
  expiryTick = setInterval(() => {
    nowMs.value = Date.now()
  }, 15_000)
  agent.value = await assistantApi.agent()
  await Promise.all([loadSessions(), loadCards()])
  const first = sessions.value[0]
  if (first) await open(first.id)
})

onUnmounted(() => {
  if (expiryTick) clearInterval(expiryTick)
  expiryTick = undefined
})
</script>

<style scoped>
.assistant-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  font-size: 13px;
}
.panel-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.ai-avatar {
  width: 38px;
  height: 38px;
  border-radius: var(--keel-radius-md, 10px);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: linear-gradient(
    135deg,
    var(--keel-brand-gradient-from, var(--el-color-primary)) 0%,
    var(--keel-brand-gradient-to, var(--el-color-primary)) 100%
  );
  box-shadow: 0 4px 12px var(--keel-glow, rgba(79, 70, 229, 0.3));
}
.panel-id {
  flex: 1;
  min-width: 0;
}
.panel-title {
  font-weight: 600;
  font-size: 15px;
  line-height: 1.3;
}
.panel-sub {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.4;
}
.session-select {
  width: 150px;
  flex-shrink: 0;
}
.panel-body {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 12px 2px;
}
.row {
  display: flex;
  margin-bottom: 10px;
}
.row.left {
  justify-content: flex-start;
}
.row.right {
  justify-content: flex-end;
}
.bubble {
  max-width: 85%;
  padding: 8px 12px;
  border-radius: 10px;
  white-space: pre-wrap;
  word-break: break-word;
}
.user-bubble {
  background: var(--el-color-primary);
  color: #fff;
  border-top-right-radius: 4px;
}
.assistant-bubble {
  background: var(--el-fill-color-light);
  border-top-left-radius: 4px;
}
.thinking {
  margin-bottom: 6px;
}
.thinking > summary {
  cursor: pointer;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  list-style: none;
  user-select: none;
}
.thinking > summary::-webkit-details-marker {
  display: none;
}
.thinking > summary::before {
  content: '▸ ';
}
.thinking[open] > summary::before {
  content: '▾ ';
}
.thinking-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  border-left: 2px solid var(--el-border-color);
  padding-left: 6px;
  margin-top: 4px;
  white-space: pre-wrap;
}
.thinking-live {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  border-left: 2px solid var(--el-border-color);
  padding-left: 6px;
  margin-bottom: 4px;
  white-space: pre-wrap;
}
.confirm-card {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
  padding: 10px 12px;
  margin-top: 12px;
  background: var(--el-bg-color);
}
.confirm-head {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}
.confirm-args {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed var(--el-border-color-lighter);
}
.confirm-args-title {
  margin-bottom: 4px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.confirm-args-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.confirm-arg {
  display: flex;
  gap: 10px;
  font-size: 12px;
}
.confirm-arg-key {
  flex: 0 0 auto;
  min-width: 72px;
  color: var(--el-text-color-secondary);
}
.confirm-arg-value {
  word-break: break-all;
}
.confirm-title {
  font-weight: 600;
}
.confirm-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}
.effects {
  margin-top: 14px;
  padding-top: 10px;
  border-top: 1px solid var(--el-border-color-lighter);
}
.turn-effects {
  margin-top: 4px;
  padding: 8px 10px;
  border: 1px dashed var(--el-border-color-lighter);
  border-radius: 10px;
  background: var(--el-bg-color);
}
.turn-effects-head {
  font-weight: 600;
  margin-bottom: 4px;
}
.effects-head {
  font-weight: 600;
  margin-bottom: 6px;
}
.effect-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 2px 0;
  line-height: 1.6;
}
.effect-tool {
  flex-shrink: 0;
}
.note,
.panel-note,
.panel-empty,
.muted {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.panel-note {
  padding-top: 10px;
  line-height: 1.6;
}
.panel-empty {
  padding: 24px 8px;
  text-align: center;
  line-height: 1.6;
}
.panel-error {
  color: var(--el-color-danger);
  padding: 4px 2px;
  line-height: 1.6;
}
.panel-error-hint {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
.panel-footer {
  display: flex;
  gap: 8px;
  align-items: flex-end;
  padding-top: 12px;
  border-top: 1px solid var(--el-border-color-lighter);
  background: var(--el-bg-color);
}
.caret {
  animation: blink 1s step-start infinite;
}
@keyframes blink {
  50% {
    opacity: 0;
  }
}
</style>
