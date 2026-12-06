<!-- SPDX-License-Identifier: Apache-2.0 -->
<!--
  What the AI is waiting on this person for, and what it has already written on their behalf.

  The reference console also lists recent conversations here and offers a history drawer per row.
  Neither is drawn: this runtime has no route for a conversation list, and the drawer reads a
  business-object history it does not keep. What is drawn is what the runtime answers — the pending
  decisions and the effect ledger, both scoped to the caller by the server.

  A pending row whose mode is not `immediate` is not decidable here, and the page says where it
  belongs instead of showing a button that cannot work.

  这个人在等 AI 的哪一笔，以及 AI 已经替他写了什么。

  参照实现还会在这里列出最近会话、并为每一行给一个历史抽屉。两者都不画：本运行时没有会话列表这条
  路由，抽屉读的是一份它不保留的业务对象历史。画出来的是运行时答得出来的——待决的那些，以及副作用
  台账，两者的范围都由**服务端**按调用方定。

  `mode` 不是 `immediate` 的待决行**不能在这里裁决**，页面说的是它归哪儿，而不是给一个按不动的按钮。
-->
<template>
  <ContentWrap :title="t('keelbase.actionCenter.pendingTitle')">
    <template #header>
      <el-tag v-if="pending.length" size="small" type="warning" effect="plain">
        {{ t('keelbase.actionCenter.pendingCount', { n: pending.length }) }}
      </el-tag>
      <el-button class="ml-auto" size="small" :loading="pendingLoading" @click="loadPending">
        {{ t('keelbase.common.refresh') }}
      </el-button>
    </template>

    <!-- 覆盖声明（`D57`）：这一页读到哪、到不了哪些路径 —— 只写事实。 -->
    <!-- Coverage statement (`D57`): what this page reads, and which paths it cannot reach. -->
    <div class="mb-10px text-12px text-[var(--el-text-color-secondary)]">{{ t('keelbase.coverage.actionCenter') }}</div>

    <div v-if="pendingLoading && !pending.length" class="text-[var(--el-text-color-secondary)]">
      {{ t('keelbase.common.loading') }}
    </div>
    <el-empty v-else-if="!pending.length" :description="t('keelbase.actionCenter.pendingEmpty')" />
    <div v-else>
      <div v-for="c in pending" :key="c.token" class="row">
        <div class="row-main">
          <div class="row-head">
            <span class="font-weight-medium">{{ toolText(c.toolName) }}</span>
            <el-tag v-if="c.riskLevel" size="small" effect="plain">{{ c.riskLevel }}</el-tag>
            <el-tag v-if="c.mode !== 'immediate'" size="small" type="info" effect="plain">{{ c.mode }}</el-tag>
          </div>
          <!-- F-18：为什么需要一个人点头，以及它停在哪一步 —— 两句都由行上已有的字段说。 -->
          <!-- F-18: why a person is needed, and which step it stopped at — both from fields the row already carries. -->
          <div class="row-reason">{{ reasonText(c) }}</div>
          <div class="row-step">{{ stepLine(c) }}</div>
          <!--
            A human-readable summary is a field the runtime sends as null: it has no presentation
            layer. The arguments are shown as one recorded line each — still exactly what the call
            would carry, but read as business words rather than a bare JSON block at the moment a
            person decides whether to approve it.

            给人读的摘要是运行时**送 null** 的字段：它没有展示层。故把参数按「记下一个、一行」摊开——
            仍是这次调用真会带的东西，但在人决定批不批的这一刻，读起来是业务词，而不是一块裸 JSON。
          -->
          <div class="args-label">{{ t('keelbase.actionCenter.argsLabel') }}</div>
          <pre class="args">{{ formatArgs(c.arguments) }}</pre>
          <div class="row-meta">
            {{ zonedTime(c.createdAt) }}
            <template v-if="c.expiresAt"> · {{ t('keelbase.actionCenter.expiresAt', { at: zonedTime(c.expiresAt) }) }}</template>
          </div>
        </div>
        <!-- The audit reader gets no write control at all; the server would refuse it anyway. -->
        <!-- 审计读者一个写控件都不给；服务端本来也会拒。 -->
        <div v-if="c.mode === 'immediate' && canWrite" class="row-actions">
          <el-button size="small" type="primary" :loading="deciding === c.token" :disabled="deciding !== null" @click="decide(c, 'approve')">
            {{ t('keelbase.actionCenter.approve') }}
          </el-button>
          <el-button size="small" :loading="deciding === c.token" :disabled="deciding !== null" @click="decide(c, 'decline')">
            {{ t('keelbase.actionCenter.decline') }}
          </el-button>
        </div>
        <div v-else-if="c.mode !== 'immediate'" class="row-actions text-12px text-[var(--el-text-color-secondary)]">
          {{ t('keelbase.actionCenter.notDecidableHere') }}
        </div>
        <!-- F-18：只读角色看到的是同一行、没有按钮 —— 这里把「为什么没有」说出来，而不是留白。 -->
        <!-- F-18: a read-only role sees the same row with no buttons — say why instead of leaving it blank. -->
        <div v-else class="row-actions text-12px text-[var(--el-text-color-secondary)]">
          {{ t('keelbase.actionCenter.readOnlyNote') }}
        </div>
      </div>
    </div>
  </ContentWrap>

  <!--
    等待第二人批准（U2）：全局确认队列里 `mode=approval`、`status=pending` 的那些。那条队列只有管理员
    够得到，故这张卡也只对管理员取数；普通用户与审计读者看不到它，更不会因此收到一条 403 提示。发起人由
    相邻的 `tool_call/pending` 审计行配对读出（见 `pendingJoin.mjs`），配不到时**明说**定不出来，不点一个
    猜的名字。

    Waiting for a second person (U2): the global confirmation queue's `mode=approval`, `status=pending` rows.
    Only an administrator can reach that queue, so only an administrator asks for it; an ordinary user and an
    audit reader see no card and no 403 toast. The initiator is paired from the adjacent `tool_call/pending`
    audit row (see `pendingJoin.mjs`), and when that pairing fails the card **says so** instead of naming a
    guess.
  -->
  <ContentWrap
    v-if="isAdmin && approvalVisible && (approvalRows.length || approvalError)"
    :title="t('keelbase.actionCenter.approvalTitle')"
  >
    <template #header>
      <el-tag v-if="approvalRows.length" size="small" type="warning" effect="plain">
        {{ t('keelbase.actionCenter.approvalCount', { n: approvalRows.length }) }}
      </el-tag>
      <el-button class="ml-auto" size="small" :loading="approvalLoading" @click="loadApprovals">
        {{ t('keelbase.common.refresh') }}
      </el-button>
    </template>

    <div class="mb-10px text-12px text-[var(--el-text-color-secondary)]">{{ t('keelbase.actionCenter.approvalHint') }}</div>
    <div v-if="approvalScanBound" class="mb-10px text-12px text-[var(--el-text-color-secondary)]">
      {{ t('keelbase.actionCenter.approvalScanBound') }}
    </div>
    <div v-if="approvalError" class="text-[var(--el-color-danger)] mb-10px">{{ approvalError }}</div>

    <div v-for="c in approvalRows" :key="c.token" class="row">
      <div class="row-main">
        <div class="row-head">
          <span class="font-weight-medium">{{ toolText(c.toolName) }}</span>
          <el-tag v-if="c.riskLevel" size="small" effect="plain">{{ c.riskLevel }}</el-tag>
          <el-tag size="small" type="info" effect="plain">{{ c.mode }}</el-tag>
        </div>
        <div class="row-step">{{ initiatorText(c) }}</div>
        <div class="row-reason">{{ reasonText(c) }}</div>
        <div class="args-label">{{ t('keelbase.actionCenter.argsLabel') }}</div>
        <pre class="args">{{ formatArgs(c.arguments) }}</pre>
        <div class="row-meta">
          {{ zonedTime(c.createdAt) }}
          <template v-if="c.expiresAt"> · {{ t('keelbase.actionCenter.expiresAt', { at: zonedTime(c.expiresAt) }) }}</template>
        </div>
      </div>
      <!-- 自己发起的那一行不给批准：服务端对它答 403，页面在给按钮之前就说清楚。 -->
      <!-- A row the caller raised offers no approve: the server answers 403, and the page says so first. -->
      <div v-if="initiatedByMe(c)" class="row-actions text-12px text-[var(--el-text-color-secondary)]">
        {{ t('keelbase.actionCenter.approvalOwnRow') }}
      </div>
      <!-- 与其余写控件同一条角色规则：审计读者一个都不给（服务端本来也会拒）。 -->
      <!-- The same role rule as every other write control: an audit reader gets none (the server would refuse). -->
      <div v-else-if="canWrite" class="row-actions">
        <el-button
          size="small"
          type="primary"
          :loading="decidingApproval === c.token"
          :disabled="decidingApproval !== null"
          @click="decideApproval(c, 'approve')"
        >
          {{ t('keelbase.actionCenter.approve') }}
        </el-button>
        <el-button
          size="small"
          :loading="decidingApproval === c.token"
          :disabled="decidingApproval !== null"
          @click="decideApproval(c, 'decline')"
        >
          {{ t('keelbase.actionCenter.decline') }}
        </el-button>
      </div>
      <div v-else class="row-actions text-12px text-[var(--el-text-color-secondary)]">
        {{ t('keelbase.actionCenter.readOnlyNote') }}
      </div>
    </div>
  </ContentWrap>

  <!-- F-18：判决落下的那些行不该消失。这里只渲染运行时已经返回、而页面过去没要的字段。 -->
  <!-- F-18: rows that were decided should not vanish. This renders only fields the runtime already
       returns and the page never asked for. -->
  <ContentWrap :title="t('keelbase.actionCenter.historyTitle')">
    <template #header>
      <el-tag v-if="historyRows.length" size="small" effect="plain">
        {{ t('keelbase.actionCenter.historyCount', { n: historyRows.length }) }}
      </el-tag>
      <el-button class="ml-auto" size="small" :loading="pendingLoading" @click="loadPending">
        {{ t('keelbase.common.refresh') }}
      </el-button>
    </template>

    <div class="mb-10px text-12px text-[var(--el-text-color-secondary)]">{{ t('keelbase.actionCenter.historyHint') }}</div>
    <div v-if="approverHistoryError" class="text-[var(--el-color-danger)] mb-10px">{{ approverHistoryError }}</div>

    <!-- A failed read is already stated above; do not also draw it as "nothing has been decided". -->
    <!-- 读失败上面已经说了；不再同时画成「最近没有裁决过」。 -->
    <el-empty
      v-if="!historyRows.length && !approverHistoryError"
      :description="t('keelbase.actionCenter.historyEmpty')"
    />
    <div v-else-if="historyRows.length">
      <div v-for="h in historyRows" :key="h.token" class="row">
        <div class="row-main">
          <div class="row-head">
            <span class="font-weight-medium">{{ toolText(h.toolName) }}</span>
            <el-tag :type="historyTagType(h)" size="small">{{ historyOutcome(h) }}</el-tag>
          </div>
          <!-- 这一笔是别人发起、由当前这个人作为第二批准人裁决的 —— 说清楚，免得读者以为它是自己发起的。 -->
          <!-- This one was raised by someone else and decided by the current person as the second approver — say so. -->
          <div v-if="approverDecidedTokens.has(h.token)" class="row-step">
            {{ t('keelbase.actionCenter.historyApproverNote') }}
          </div>
          <div class="row-step">{{ t('keelbase.actionCenter.stepReached', { step: historyStep(h) }) }}</div>
          <div v-if="historyReason(h)" class="row-reason">
            {{ t('keelbase.actionCenter.reasonLabel', { reason: historyReason(h) }) }}
          </div>
          <div class="row-meta">{{ t('keelbase.actionCenter.decidedLabel', { at: zonedTime(h.decidedAt) }) }}</div>
        </div>
      </div>
    </div>
    <div class="mt-8px text-12px text-[var(--el-text-color-secondary)]">{{ t('keelbase.actionCenter.notHereNote') }}</div>
  </ContentWrap>

  <ContentWrap :title="t('keelbase.actionCenter.writesTitle')">
    <template #header>
      <el-tag v-if="total" size="small" effect="plain">{{ t('keelbase.actionCenter.writesTotal', { n: total }) }}</el-tag>
      <el-button class="ml-auto" size="small" :loading="effectsLoading" @click="loadEffects">
        {{ t('keelbase.common.refresh') }}
      </el-button>
    </template>

    <!--
      第六位读者（2026-11-13）问：「谁」那一列的破折号是不是表示没记操作人？宿主日志里那个裸数字是谁？
      下面这行把三件事一次说清（破折号、数字 id、目标掩码），只解释读法，不改任何判定。

      The sixth reader (2026-11-13) asked whether the dash in 「谁」 means no operator was recorded, and who
      the bare number in the host log is. The line below answers all three (dash, numeric id, masked target)
      — it explains the reading only, and changes no verdict.
    -->
    <div class="mb-10px text-12px text-[var(--el-text-color-secondary)]">{{ t('keelbase.effects.writesHint') }}</div>
    <div v-if="effectsError" class="text-[var(--el-color-danger)] mb-10px">{{ effectsError }}</div>
    <el-table v-loading="effectsLoading" :data="effects" stripe @expand-change="onExpand">
      <!-- One panel, because the row is the evidence for both. Opened, it lays out the record the
           write landed on — the one place the two trails agree without a guess, because here the row
           **is** the effect; the record's own text is masked, since what a record is about is the thing
           this console must not print (CLAUDE.md §5.5 ②). Below it, the business leg (YD-T18 / D50):
           an AI write leaves a row here and a row in YuDao's own operate log, and both carry the same
           business object id — so the second is shown beside the first. It is labelled a correlation
           and not a link: nothing writes a shared id, every traceId in that log is empty, and the
           AI-caused row carries no user at all. Whether a caller may read it is the host's own
           decision — this host grants `system:operate-log:query` to its `common` role — so the leg's
           scope is the host's, and a refusal is shown as it comes.

           一个面板，因为这一行**同时**是这两件事的证据。摊开时先摆「这次写落在哪条记录上」—— 那是两条轨
           **无需猜测**就一致的地方（这里这一行**本身就是**那条副作用）；记录自己的文字是**掩码的**，因为一条
           记录讲的是什么，正是本控制台不得打印的东西（`CLAUDE.md` §5.5 ②）。它下面就是**业务那一腿**
           （`YD-T18` / `D50`）：一次 AI 写在这边留一行、在芋道自己的操作日志里也留一行，两者握着同一个业务
           对象 id —— 故把第二行摆在第一行旁边。它被标成**相关**、不是链接：没有任何东西写共享 id，那张日志里
           每个 `traceId` 都是空的，而 AI 引起的那行根本不带用户。**谁能读是宿主的决定** —— 本宿主把
           `system:operate-log:query` 授给了 `common` 角色 —— 故这一腿的范围是**宿主自己的**，被拒就照原样显示。
      -->
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="row-detail">
            <div class="d-row"><span class="d-key">{{ t('keelbase.effects.colTool') }}</span><span>{{ toolText(row.toolName) }}</span></div>
            <div class="d-row">
              <span class="d-key">{{ t('keelbase.effects.colResultType') }}</span>
              <span>
                {{ resultTypeText(row.resultType) }}
                <span v-if="resultTypeText(row.resultType) !== (row.resultType || '—')" class="muted">{{ row.resultType }}</span>
              </span>
            </div>
            <div class="d-row"><span class="d-key">{{ t('keelbase.effects.colTargetId') }}</span><span>{{ idText(row.resultId) }}</span></div>
            <div class="d-row">
              <span class="d-key">{{ t('keelbase.effects.colTarget') }}</span>
              <span>
                {{ targetText(row) }}
                <!-- 掩码那句话属于**真有过名字**的情形。运行时与宿主都没答内容时说「已掩码」，是在描述
                     一件没人做过的事。这里那句话也点了下方那条业务腿：那张表是**宿主自己的日志**、按
                     宿主的读权限显示，故这句话不能声称本控制台什么都不打印。 -->
                <!-- The masking note belongs to a name that exists. Where neither the runtime nor the
                     host answers one, saying "masked" would describe an act nobody performed. Here the
                     note also names the business leg below it: that table is the host's own log, shown
                     under the host's read permission, so this sentence must not claim the console prints
                     nothing. -->
                <span v-if="targetNamed(row)" class="muted">{{ t('keelbase.effects.maskedNoteHostLog') }}</span>
              </span>
            </div>
            <div class="d-row"><span class="d-key">{{ t('keelbase.effects.colState') }}</span><span>{{ stateText(row) }}</span></div>
            <div class="d-row"><span class="d-key">{{ t('keelbase.effects.colTime') }}</span><span>{{ zonedTime(row.createdAt) }}</span></div>
          </div>
          <!-- The six answers, on the caller's own row. Same composer and fields as the audit chain
               page; the evidence comes from `/ai/my/...`, narrowed by the server. -->
          <!-- 六问，画在调用方**本人**的行上。与审计链页同一个组合器、同一组字段；证据来自
               `/ai/my/...`，范围由服务端收窄。 -->
          <div class="six">
            <div class="six-title">{{ t('keelbase.sixQ.title') }}</div>
            <div v-if="sixError[row.id]" class="biz-note text-[var(--el-color-danger)]">{{ sixError[row.id] }}</div>
            <div v-else-if="!sixRows[row.id]" class="biz-note">{{ t('keelbase.common.loading') }}</div>
            <template v-else>
              <div v-for="a in sixOf(row)" :key="a.key" class="d-row">
                <span class="d-key">{{ t(`keelbase.sixQ.${a.label}`) }}</span>
                <span :class="{ muted: !a.answered }">{{ a.text }}</span>
              </div>
              <div v-if="sixOf(row).length === 0" class="biz-note">{{ t('keelbase.sixQ.objectUnrecorded') }}</div>
            </template>
          </div>
          <div class="biz">
            <div class="biz-hint">{{ t('keelbase.effects.businessLogHint') }}</div>
            <!--
              第二入口与六问对齐的三样，各用六问自己的写法：对象取与第三问同一组词（`keelbase.record.*`）
              和同一个主键；时间由 `zonedTime` 出，与六问答案及其导出是同一个钟面；「谁」在下面那一列按
              第一问的形状「名字（账号 #n）」写。它仍被标成**相关**、不是硬链接 —— 宿主那张日志里没有
              一个共享 id 可指（`traceId` 全空、AI 引起的那行不带用户），要硬链就得往宿主日志里写一个
              id，那是宿主业务侧的事，本任务只到展示与文案。

              The three alignments with the six answers, each in the six answers' own notation: the object
              takes the third answer's words (`keelbase.record.*`) and key, the time comes from `zonedTime`
              — the one clock the six answers and their export use — and "Who" in the column below takes
              the first answer's shape, name (account #n). It stays labelled **related**, not a hard link:
              the host log carries no shared id to point at (every `traceId` is empty, and the AI-caused
              row carries no user), so a hard link would mean writing one into the host log — the host's
              own business side. This task stops at display and copy.
            -->
            <div class="biz-head">
              <el-tag size="small" type="info" effect="plain">{{ t('keelbase.effects.relatedLabel') }}</el-tag>
              <span class="muted">{{ t('keelbase.effects.businessLogObject', { object: objectHead(row) }) }}</span>
            </div>
            <div v-if="!businessLogApi.mappedType(row.resultType)" class="biz-note">
              {{ t('keelbase.effects.businessLogUnmapped') }}
            </div>
            <div v-else-if="bizError[row.id]" class="biz-note text-[var(--el-color-danger)]">{{ bizError[row.id] }}</div>
            <div v-else-if="!bizLoaded[row.id]" class="biz-note">{{ t('keelbase.common.loading') }}</div>
            <el-empty
              v-else-if="!(bizRows[row.id]?.length)"
              :description="t('keelbase.effects.businessLogEmpty')"
              :image-size="48"
            />
            <el-table v-else :data="bizRows[row.id]" size="small" border>
              <el-table-column :label="t('keelbase.effects.businessLogColWhen')" width="210">
                <template #default="{ row: r }">{{ zonedTime(r.createTime) }}</template>
              </el-table-column>
              <el-table-column :label="t('keelbase.effects.businessLogColWhat')" prop="subType" width="140" />
              <!-- 「谁」按六问第一问的形状一格写完「名字（账号 #n）」—— 两页并排时读者能直接确认是同一个人。 -->
              <!-- "Who" in the first answer's shape, name (account #n) in one cell — a reader comparing the
                   two pages can see at once that it is the same person. -->
              <el-table-column :label="t('keelbase.effects.businessLogColWho')" width="150">
                <template #default="{ row: r }">{{ whoText(r) }}</template>
              </el-table-column>
              <el-table-column :label="t('keelbase.effects.businessLogColAction')" prop="action" show-overflow-tooltip />
            </el-table>
          </div>
        </template>
      </el-table-column>
      <el-table-column :label="t('keelbase.effects.colTool')" width="220">
        <template #default="{ row }">{{ toolText(row.toolName) }}</template>
      </el-table-column>
      <!-- Who caused the write: the row's own `userId` when it carries one; a read-only reader's rows do
           not (`JV-63 B5 ②`), so the initiator comes from the `tool_call` audit row of the same
           `executionId` (see `effectCallers.mjs`). With neither, the cell says "not recorded" rather than
           drawing a dash or a bare id. Names are still resolved by the host's directory
           (`callerNames.ts`). -->
      <!-- 谁发起的这次写：行上带 `userId` 时用它自己记的；只读读者的行不带（`JV-63 B5 ②`），故按同一
           `executionId` 的 `tool_call` 审计行取发起人（见 `effectCallers.mjs`）。两处都没有时这一格写
           「未记录」，不拿破折号或裸编号冒充。名字仍由宿主名录译（口径见 `callerNames.ts`）。 -->
      <el-table-column :label="t('keelbase.effects.colWho')" width="170">
        <template #default="{ row }">
          <div>{{ callerName(callerOf(row)) }}</div>
          <div v-if="callerOf(row)" class="muted">#{{ callerOf(row) }}</div>
        </template>
      </el-table-column>
      <el-table-column :label="t('keelbase.effects.colTarget')" width="240">
        <template #default="{ row }">
          {{ targetText(row) }} <span class="muted">{{ idText(row.resultId) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('keelbase.effects.colResultType')" width="150">
        <template #default="{ row }">
          <div>{{ resultTypeText(row.resultType) }}</div>
          <div v-if="resultTypeText(row.resultType) !== (row.resultType || '—')" class="muted">{{ row.resultType }}</div>
        </template>
      </el-table-column>
      <el-table-column :label="t('keelbase.effects.colStatus')" width="120" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <!-- 与六问答案及其导出同一个钟面（带偏移）：同一操作的「何时」两处必须逐字可比。 -->
      <!-- The same clock the six answers and their export use (with the offset): one operation's
           "when" has to read identically in both entries. -->
      <el-table-column :label="t('keelbase.effects.colTime')" width="210">
        <template #default="{ row }">{{ zonedTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column :label="t('keelbase.effects.colActions')" width="110" align="center">
        <template #default="{ row }">
          <!-- The server decides revocability, and the page believes it rather than re-deriving it. -->
          <!-- 可撤性由**服务端**定，页面信它，而不是自己重算一遍。 -->
          <el-button v-if="row.revocable && canWrite" link type="danger" @click="confirmRevoke(row)">
            {{ t('keelbase.effects.revoke') }}
          </el-button>
          <span v-else class="text-[var(--el-text-color-secondary)]">—</span>
        </template>
      </el-table-column>
    </el-table>

    <Pagination
      v-if="total > 0"
      v-model:page="page"
      v-model:limit="limit"
      :total="total"
      @pagination="loadEffects"
    />
  </ContentWrap>
</template>

<script lang="ts" setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ContentWrap } from '@/components/ContentWrap'
import Pagination from '@/components/Pagination/index.vue'
import {
  auditApi,
  businessLogApi,
  confirmationApi,
  effectApi,
  type AuditRow,
  type BusinessLogRow,
  type ConfirmationItem,
  type EffectRow,
} from '@/keelbase/governanceApi'
import { resolveCallerNames } from '@/keelbase/callerNames'
import { resolveRecordNames } from '@/keelbase/recordNames'
import { runtimeErrorMessage } from '@/keelbase/runtime'
import { resultTypeWordKey, toolLabelKey } from '@/keelbase/labels'
import { maskTitle } from '@/keelbase/mask'
import { argsText } from '@/keelbase/argsText.mjs'
import {
  EFFECT_AUDIT_LIMIT,
  EFFECT_AUDIT_MAX_PAGES,
  auditWindowForEffects,
  joinEffectCallers,
  needsCallerJoin,
} from '@/keelbase/effectCallers.mjs'
import { approverOf, composeSix, zonedTime } from '@/keelbase/sixQuestions.mjs'
import { PENDING_INITIATOR_WINDOW_MS, initiatorOf } from '@/keelbase/pendingJoin.mjs'
import { pairDecidedByApprover } from '@/keelbase/approverDecisions.mjs'
import { useConsoleAdministrator, useConsoleWriteAllowed } from '@/keelbase/consoleRole'

defineOptions({ name: 'KeelbaseGovernanceActionCenter' })

const { t, te } = useI18n()
/** The audit reader sees no write control (revoke, approve, decline); the server's verdict is unchanged. */
/** 审计读者不出现写控件（撤销、批准、拒绝）；服务端裁决不变。 */
const { canWrite } = useConsoleWriteAllowed()
/** 全局确认队列只有管理员够得到；「是不是我自己发起的」也要用到当前用户。 */
/** Only an administrator reaches the global queue, and "is this one mine" needs the current user too. */
const { isAdmin, userId: myUserId } = useConsoleAdministrator()

/**
 * The result type in the reader's language: a type this console knows is said in business words
 * (`crm_customer` → customer), and an unknown value is shown **as itself** — never hidden, never guessed
 * from its spelling. The sixth reader (2026-11-13) named `crm_customer` as a word no business reader uses;
 * the vocabulary already existed, this page just did not use it.
 *
 * A demo-only kind the effects vocabulary does not carry (`follow_up`) is named by the six questions'
 * record word instead, so the ledger and the chain say the same object word. Only when neither
 * vocabulary has a word does the raw code stand for itself.
 *
 * 结果类型，用读者的语言：控制台认识的类型按业务词说（`crm_customer` → 客户），不认识的取值**原样**显示
 * —— 不隐藏，也不从拼写去猜。第六位读者（2026-11-13）点名过 `crm_customer`「不像普通业务人员会使用的
 * 名称」；词表本来就有，只是这一页没用它。
 *
 * 结果类型用读者的语言说：控制台认识的类型给业务词（`crm_customer` → 客户），不认识的取值**原样**
 * 显示——不隐藏，也不从拼写去猜。第六位读者（2026-11-13）点名过 `crm_customer`
 * 「不像普通业务人员会使用的名称」；词表本来就有，只是这一页没用它。
 *
 * effects 词表没有的演示类型（`follow_up`）改用六问的 record 词条，让台账与审计链说出同一个对象词。
 * 两套词表都没有词时，才由原码代表它自己。
 */
function resultTypeText(value: string | null | undefined): string {
  const key = resultTypeWordKey(value, te)
  return key ? t(key) : value || '—'
}

/** The tool in the reader's language, falling back to the registered name. */
/** 工具名，用读者的语言；不认识就保留注册名。 */
function toolText(name: string | null | undefined): string {
  if (!name) return '—'
  const key = toolLabelKey(name)
  return key ? t(key) : name
}

/**
 * The caller the host's own row recorded, in the **first answer's shape**: name (account #n). The host's
 * own name wins; when it kept only an id, that id is named through **the same narrow directory the audit
 * chain reads** (`callerName` — same names, same cache), and an id the directory cannot name says the name
 * was not recorded — the same fallback the first answer takes, so the same person reads identically in both
 * entries. A row that recorded **nobody** (not even an id) says "not recorded": a dash reads as "we could
 * not get it", while this row genuinely has nobody to record — the AI-caused row has no user. The console
 * keeps one word each for "not recorded" and "name not recorded" and does not mint a third here.
 *
 * 宿主那一行记下的调用方，按**第一问的形状**写：「名字（账号 #n）」。名字先取宿主**自己配好的**那个
 * （它的操作日志页本就拿自己的用户表译过一遍）；它没给时走**审计链同一条**窄读面（`callerName`，同一份
 * 名录、同一个缓存），名录也认不出时写「姓名未记录」—— 与六问那一格的回落一致，于是同一个人两处逐字
 * 可比。宿主**没记**调用方（连 id 都没有）的行写「未记录」：破折号会被读成「没取到」，而这一行是**确实
 * 没有人可记** —— AI 引起的那一行本就没人。同一条留痕上「未记录」「姓名未记录」各只有一个词，全控制台
 * 共用，不在这里另造说法。
 */
function whoText(row: BusinessLogRow): string {
  const id = row.userId
  if (id === null || id === undefined) return t('keelbase.audit.userUnrecorded')
  const name = row.userName || callerName(String(id))
  return `${name}（${t('keelbase.sixQ.account')} #${id}）`
}

/**
 * The leg's object, in the **third answer's notation**: business word (`keelbase.record.*`, the six answers'
 * own words) · key. Both entries use the same `(resultType, resultId)`, so the reader does not have to
 * guess the object from how the panel was fetched. A type this console has no word for says so, rather than
 * printing the runtime's type name — the same rule the third answer follows.
 *
 * 这一腿的对象，按**第三问的写法**：业务词（`keelbase.record.*`，与六问同一组词）· 主键。两处用的是同
 * 一个 `(resultType, resultId)`，故读者不必从面板的取数方式里猜「这是哪个对象」。控制台没有词的类型
 * 说「本控制台没有给它名字的业务对象」，不印运行时的类型名 —— 与第三问同一条规则。
 */
function objectHead(row: EffectRow): string {
  const key = `keelbase.record.${row.resultType ?? ''}`
  const word = row.resultType ? (te(key) ? t(key) : t('keelbase.sixQ.objectUnnamed')) : ''
  const id = row.resultId === null || row.resultId === undefined ? '' : `#${row.resultId}`
  return [word, id].filter(Boolean).join(' · ') || t('keelbase.sixQ.objectUnrecorded')
}

/**
 * 记录编号：有编号时给 `#id`，没有时给一个破折号 —— **不给占位符配井号**（那读起来像个坏掉的 id）。
 */
function idText(value: number | string | null | undefined): string {
  return value === null || value === undefined ? '—' : `#${value}`
}

/**
 * What this cell says: the host's name when it has one (masked), else the runtime's title, else "name
 * not registered". The dash is left to rows that really carry no object, not to "we did not ask".
 *
 * 这一格写什么：宿主答得出就给它的名字（已掩码），否则用运行时给的标题，再没有就说「未登记名称」。
 * 破折号留给**真没有对象**的行，不再用来表示「没问到」。
 */
function targetText(row: EffectRow): string {
  const named = targetNames.value[`${row.resultType ?? ''}#${row.resultId ?? ''}`]
  if (named) return named
  if (row.targetTitle) return maskTitle(row.targetTitle)
  return t('keelbase.effects.targetUnnamed')
}

/** 这一格真有个名字（宿主或运行时给的），掩码那句说明才该出现。 / Whether the cell holds a real name. */
function targetNamed(row: EffectRow): boolean {
  return Boolean(targetNames.value[`${row.resultType ?? ''}#${row.resultId ?? ''}`] || row.targetTitle)
}

/**
 * This row's caller, read the way the audit chain reads it: a name the directory answered, or an
 * explicit "name not recorded" with the account left to its own line. A bare id never stands in for a
 * name, and a dash never stands in for "no caller".
 *
 * 这一行的发起人，与审计链同一个读法：名录答出的名字，或明写「姓名未记录」、账号留给它自己那一行。
 * 不拿裸 id 冒充名字，也不拿破折号冒充「没有调用方」。
 */
function callerName(id: string | null | undefined): string {
  if (!id) return t('keelbase.audit.userUnrecorded')
  return names.value[String(id)] || t('keelbase.audit.userUnnamed')
}

/**
 * The initiator id of one row: its own `userId` when it carries one (a manager's or a caller's own view);
 * a read-only reader's rows do not, so it comes from the `tool_call` audit row of the same `executionId`
 * (`effectCallers.mjs`). A failed audit read, a window that hit its scan bound before reaching the row, or
 * an execution naming more than one person leaves the row **unmapped** — the cell says "not recorded",
 * the same reading as before, instead of guessing.
 *
 * 这一行的发起人 id：行上带着 `userId` 的（管理员、本人视图）用它自己记的；只读读者的行不带，故取审计里
 * 同一个 `executionId` 的 `tool_call` 行（`effectCallers.mjs`）。审计读失败、扫到上界仍没覆盖到，或同一执行
 * 报出不止一个人时，这一行**没有**映射 —— 格子写「未记录」，保持原先的读法而不猜。
 */
function callerOf(row: EffectRow): string | null {
  if (row.userId) return String(row.userId)
  return effectCallers.value[String(row.id)] ?? null
}

/** Whether the record this write landed on is still there — read off the row, never re-derived. */
/** 这次写落在的那条记录**还在不在** —— 按行读，绝不自己重算。 */
function stateText(row: EffectRow): string {
  if (!row.targetExists) return t('keelbase.effects.stateGone')
  if (row.targetSoftDeleted) return t('keelbase.effects.stateDeleted')
  return t('keelbase.effects.statePresent')
}

const pending = ref<ConfirmationItem[]>([])
/** Decisions that have already been taken — the endpoint answers them when `status` is left out. */
/** 已经裁决过的记录 —— 不带 `status` 时端点就会把它们答回来。 */
const decided = ref<ConfirmationItem[]>([])
/**
 * Rows raised by someone else and decided by **this person** as the second approver.
 * `/ai/my/confirmations` answers only the caller's own `immediate` rows, so an R4 row is not in it; this
 * half is paired from the global queue and the caller's own decision audit rows (see
 * `loadApproverDecisions`). It is only non-empty for an administrator, the only role that may decide.
 *
 * 别人发起、由**当前这个人**作为第二批准人裁决过的行。`/ai/my/confirmations` 只答调用方自己发起的
 * `mode=immediate` 行，故 R4 那一笔不在它里面 —— 这一半从全局队列与自己的审计裁决行配出来（见
 * `loadApproverDecisions`）。它只对管理员有内容：只有管理员能裁决。
 */
const decidedAsApprover = ref<ConfirmationItem[]>([])
const approverHistoryError = ref('')
const pendingLoading = ref(false)
const deciding = ref<string | null>(null)

/** 这一页展示的裁决：自己发起的那些，加上自己作为第二批准人裁决的那些，按裁决时刻从新到旧。 */
/** The decisions this page lists: the caller's own, plus those they decided as the second approver, newest first. */
function decidedAtMs(row: ConfirmationItem): number {
  const at = Date.parse(row.decidedAt ?? row.createdAt ?? '')
  return Number.isNaN(at) ? 0 : at
}

const historyRows = computed(() => {
  const byToken = new Map<string, ConfirmationItem>()
  for (const row of [...decided.value, ...decidedAsApprover.value]) byToken.set(row.token, row)
  return [...byToken.values()].sort((a, b) => decidedAtMs(b) - decidedAtMs(a))
})

const approverDecidedTokens = computed(() => new Set(decidedAsApprover.value.map((row) => row.token)))

/**
 * The global queue of writes waiting for a second person. It is **not** "my pending": `/ai/my/confirmations`
 * answers `mode=immediate` only, which is why an R4 row was invisible in everyone's action centre. This reads
 * `GET /ai/confirmations`, and only when an administrator is signed in.
 *
 * 等待第二人批准的全局队列。它**不是**「我的待决」：`/ai/my/confirmations` 只答 `mode=immediate`，
 * 故 R4 行在过去任何人的行动中心里都看不到。这里读的是 `GET /ai/confirmations`，并只在管理员登录时读。
 */
const approvalRows = ref<ConfirmationItem[]>([])
/** 每条待批确认的发起人 id；配对不出来时为 null（页面明说，不猜）。 */
/** The initiator id of each pending confirmation; null when the pairing cannot be made (the page says so). */
const approvalInitiators = ref<Record<string, string | null>>({})
/** 名录给发起人配好的名字，按 id 索引。 / Names the directory holds for the initiators, keyed by id. */
const approvalNames = ref<Record<string, string>>({})
const approvalVisible = ref(false)
const approvalScanBound = ref(false)
const approvalLoading = ref(false)
const approvalError = ref('')
const decidingApproval = ref<string | null>(null)

/** 队列一页 100（运行时的上限），最多读五页；读到上界就明说还有更早的没读。 */
/** A queue page is 100 (the runtime's cap), five pages at most; hitting the bound is said out loud. */
const APPROVAL_QUEUE_LIMIT = 100
const APPROVAL_QUEUE_MAX_PAGES = 5
/** 配对用的审计窗：一页 200 行，与追溯页同一口径。 / The audit window for pairing: 200 rows, as the trace page reads it. */
const APPROVAL_AUDIT_LIMIT = 200

const effects = ref<EffectRow[]>([])
/** 名录给发起人配好的名字，按 id 索引；取不到时列回落成 id 本身。 */
/** Names the directory holds for the callers, keyed by id; the column falls back to the id. */
const names = ref<Record<string, string>>({})
/**
 * Ledger row id → the initiator id paired from the audit. A read-only reader's rows carry no `userId`, and
 * this is where the "who" cell gets one (the rule is `callerOf`'s). Rows whose audit row could not be read
 * are absent.
 *
 * 台账行 id → 从审计里配出来的发起人 id。只读读者的行不带 `userId`，这一份就是「谁」那一格的来源
 * （口径见 `callerOf`）。取不到审计行的行不在这里。
 */
const effectCallers = ref<Record<string, string>>({})
/**
 * The host's name (masked) for **the record this row landed on**, keyed by `type#key`; the same rule as
 * the write ledger's page. The runtime's `targetTitle` is **null** for a customer row (measured on a real
 * stack, 2026-11-04), so the cell used to carry a dash and a key and nothing else.
 *
 * 宿主给这一行**落在哪条记录**配好的名字（已掩码），按 `类型#主键` 索引。口径与写入台账页同一份：
 * 运行时的 `targetTitle` 对客户这类记录是 **null**（2026-11-04 真栈实测）。
 */
const targetNames = ref<Record<string, string>>({})
const total = ref(0)
const page = ref(1)
const limit = ref(20)
const effectsLoading = ref(false)
const effectsError = ref('')

const bizRows = ref<Record<number, BusinessLogRow[]>>({})
const bizLoaded = ref<Record<number, boolean>>({})
const bizLoading = ref<Record<number, boolean>>({})
const bizError = ref<Record<number, string>>({})

/**
 * The six answers' evidence for an opened effect, keyed by effect id. The server narrows it to this
 * caller; the page composes the six lines with the same module the audit chain page uses, so one
 * operation cannot answer its third question two ways on the two pages.
 *
 * 摊开的副作用对应的六问证据，按副作用 id 索引。服务按调用方收窄；页面用与审计链页**同一个模块**拼
 * 六行，故同一次操作不会在两页对第三问答出两个答案。
 */
const sixRows = ref<Record<number, AuditRow[]>>({})
/** The owner's own snapshots from the single-row read; the ledger list carries only a change summary. */
/** 单行读数带回的属主快照；台账清单只带变更摘要。 */
const sixEffect = ref<Record<number, { beforeSnapshot?: string | null; afterSnapshot?: string | null }>>({})
const sixLoading = ref<Record<number, boolean>>({})
const sixError = ref<Record<number, string>>({})

function formatArgs(args: Record<string, unknown> | null): string {
  return argsText(args, { t, te })
}

/**
 * Why this row needs a person. Built from what the row already carries (`mode` + `riskLevel`) —
 * no new field, and no guess about a check list the runtime does not store on the row.
 *
 * 这一行为什么需要一个人。由行上已有的 `mode` + `riskLevel` 拼出 —— 不加字段，也不去猜运行时
 * 并没有存在行上的那份检查清单。
 */
function reasonText(c: ConfirmationItem): string {
  if (c.mode === 'approval') return t('keelbase.actionCenter.reasonApproval')
  if (c.mode === 'run') return t('keelbase.actionCenter.reasonRun')
  return t('keelbase.actionCenter.reasonImmediate')
}

/** Which step the row stopped at, and who it is waiting for. */
/** 这一行停在哪一步、在等谁。 */
function stepLine(c: ConfirmationItem): string {
  const who = c.mode === 'immediate'
    ? t('keelbase.actionCenter.stepWaitingYou')
    : t('keelbase.actionCenter.stepWaitingOther')
  return `${t('keelbase.actionCenter.stepConfirm')} · ${t('keelbase.actionCenter.stepHere')} · ${who}`
}

/** The word for a decided row: the decision axis first, then whether the approved write ran. */
/** 一条已裁决记录的词：先看决策轴，再看批准的那次写到底跑没跑成。 */
function historyOutcome(h: ConfirmationItem): string {
  if (h.status === 'declined') return t('keelbase.actionCenter.outcomeDeclined')
  if (h.status === 'timeout') return t('keelbase.actionCenter.outcomeTimeout')
  if (h.status === 'approved') {
    if (h.executionState === 'failed') return t('keelbase.actionCenter.outcomeFailed')
    if (h.executionState === 'succeeded') return t('keelbase.actionCenter.outcomeExecuted')
    return t('keelbase.actionCenter.outcomeApproved')
  }
  return h.status
}

function historyTagType(h: ConfirmationItem): 'success' | 'warning' | 'info' | 'danger' {
  if (h.status !== 'approved') return 'info'
  if (h.executionState === 'failed') return 'danger'
  if (h.executionState === 'succeeded') return 'success'
  return 'warning'
}

/** Where the row got to: the decision gate closed, or the write reached execution and how that went. */
/** 这一行走到了哪：裁决门关上了，或者这次写到了执行、结果如何。 */
function historyStep(h: ConfirmationItem): string {
  if (h.status !== 'approved') return t('keelbase.actionCenter.stepConfirm')
  if (h.executionState === 'succeeded') return t('keelbase.actionCenter.stepLedger')
  if (h.executionState === 'failed') {
    return `${t('keelbase.actionCenter.stepExecute')} · ${t('keelbase.actionCenter.stepFailed')}`
  }
  if (h.executionState === 'running') {
    return `${t('keelbase.actionCenter.stepExecute')} · ${t('keelbase.actionCenter.stepRunning')}`
  }
  return t('keelbase.actionCenter.stepExecute')
}

/** Why an approved write did not run — the runtime's own message, or the honest "no reason recorded". */
/** 批准的那次写为什么没跑成 —— 运行时自己的那句话，或诚实的「没有记下原因」。 */
function historyReason(h: ConfirmationItem): string {
  if (h.executionState !== 'failed') return ''
  return h.executionError || t('keelbase.actionCenter.unknownReason')
}

function statusLabel(status: string): string {
  if (status === 'revoked') return t('keelbase.effects.statusRevoked')
  return t('keelbase.effects.statusExecuted')
}

function statusTag(status: string): 'success' | 'info' {
  return status === 'revoked' ? 'info' : 'success'
}

/**
 * The global queue, page after page until a short page or the bound. It is newest first, so the bound drops
 * the **older** rows — and the page says that out loud.
 *
 * 全局队列，按页读到短页或到上界。最新在前，故上界截掉的是**更早**的行 —— 页面把这一点说出来。
 */
async function readApprovalQueue(): Promise<{ items: ConfirmationItem[]; bound: boolean }> {
  const items: ConfirmationItem[] = []
  for (let page = 1; page <= APPROVAL_QUEUE_MAX_PAGES; page += 1) {
    const res = await confirmationApi.listAll(page, APPROVAL_QUEUE_LIMIT)
    const pageItems = res?.items ?? []
    items.push(...pageItems)
    if (pageItems.length < APPROVAL_QUEUE_LIMIT) return { items, bound: false }
  }
  return { items, bound: true }
}

/**
 * The initiator recorded on the pending `tool_call/pending` audit row; when the pairing fails, say so. The
 * name is joined through the host's directory and masked; a directory that cannot name the id falls back to
 * `User #id` rather than masking the id too, which would hide the very person it names.
 *
 * 那条 `tool_call/pending` 审计行记下的发起人；配对不出来时明说。名字经宿主名录联出并掩码，名录答不出
 * 名字时回落 `用户 #id` —— 不把 id 也掩掉，那会把「谁」掩成谁也认不出的一个数字。
 */
function initiatorText(c: ConfirmationItem): string {
  const id = approvalInitiators.value[c.token] ?? null
  if (!id) return t('keelbase.actionCenter.initiatorUnknown')
  const name = approvalNames.value[id]
  const who = name && name !== id
    ? t('keelbase.actionCenter.initiatorNamed', { name: maskTitle(name), id })
    : t('keelbase.actionCenter.initiatorIdOnly', { id })
  return t('keelbase.actionCenter.initiatorLabel', { who })
}

/** 这一笔是不是调用方自己发起的：是的话不给批准按钮，服务端也会拒（403）。 */
/** Whether the caller raised this one: if so, no approve button — the server refuses it (403) anyway. */
function initiatedByMe(c: ConfirmationItem): boolean {
  const id = approvalInitiators.value[c.token] ?? null
  return Boolean(id && myUserId.value && id === myUserId.value)
}

/**
 * The other half of "recent decisions": rows raised by someone else and decided by **me**.
 *
 * The confirmation projection carries no approver id (the frozen object has no such field), while the
 * decision has its own audit row — `action=tool_confirmation`, `outcome=approved|declined` — whose
 * `user_id` is the decider. So read `/audit/logs?userId=` for my own decision rows, and pair each with a
 * **decided** approval row from the global queue. The two records share no key, so the only honest match
 * is **same tool, within five seconds, exactly one candidate** — the rule the initiator join and the
 * trace's approver join already use. No match (none, or more than one) **lists nothing**: reporting
 * someone else's decision as mine is worse than one row short.
 *
 * A failed read does not take the waiting card down with it: it clears this half only and says so on the
 * card, rather than drawing it as "you have decided nothing".
 *
 * 「最近裁决」的另一半：别人发起、由**我**裁决过的行。
 *
 * 确认记录的投影不带裁决人 id（冻结对象里没有这个字段），而那次裁决在审计链上另有一行：
 * `action=tool_confirmation`、`outcome=approved|declined`，它的 `user_id` 就是裁决人。故按调用方读
 * `/audit/logs?userId=` 拿我自己的裁决行，再把它配到全局队列里**已裁决**的 approval 行上。两条记录之间
 * 没有共同的键，故唯一诚实的配法是 **同一工具、五秒之内、恰好一个候选** —— 与发起人配对、轨迹上的裁决人
 * 配对用的同一条规则。配不上（没有、或不止一个）就**不列**：把别人的裁决说成自己的，比少一行更糟。
 *
 * 读失败不拖垮那张待批卡：这里只清空这一半，并在卡片上说一句「这次没有读到」，而不是把它画成
 * 「你没有裁决过」。
 */
async function loadApproverDecisions(queue: ConfirmationItem[]) {
  decidedAsApprover.value = []
  approverHistoryError.value = ''
  const me = myUserId.value
  if (!me) return
  const candidates = queue.filter((c) => c.mode === 'approval' && c.status !== 'pending' && c.decidedAt)
  if (!candidates.length) return
  let rows: AuditRow[] = []
  try {
    rows = await auditApi.logs({
      userId: me,
      since: new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString(),
      limit: APPROVAL_AUDIT_LIMIT,
    })
  } catch (e) {
    approverHistoryError.value = runtimeErrorMessage(e, t('keelbase.actionCenter.historyApproverUnread'))
    return
  }
  decidedAsApprover.value = pairDecidedByApprover(queue, rows)
}

/**
 * Read the queue only an administrator can reach. A refusal (403) means the role list is not reliable here:
 * the card is **not drawn and nothing is toasted** — a page everyone uses must not report an error for a card
 * that is not theirs. Any other failure is an error this administrator should see.
 *
 * 读那条只有管理员够得到的队列。拒绝（403）意味着角色表在这里不可靠：这张卡**不渲染、也不弹错** ——
 * 一个人人都会用的页面不该为一张不属于他的卡报错。其余失败才是这个管理员该看见的错误。
 */
async function loadApprovals() {
  if (!isAdmin.value || approvalLoading.value) return
  approvalLoading.value = true
  approvalError.value = ''
  try {
    const { items, bound } = await readApprovalQueue()
    approvalVisible.value = true
    approvalScanBound.value = bound
    approvalRows.value = items.filter((c) => c.mode === 'approval' && c.status === 'pending')
    // The other half of "recent decisions" reads the **same queue**: it is already here, so no second read.
    // 「最近裁决」的另一半用的是**同一份队列**：这里已经读过，就不再为它读第二遍。
    await loadApproverDecisions(items)
    if (!approvalRows.value.length) {
      approvalInitiators.value = {}
      return
    }
    // The pending row and its audit row share an instant, so the window opens one pairing span before the
    // earliest of them; one page of 200 rows, the same rule the trace page reads with.
    // 待决行与它的审计行写在同一刻，故从最早的那一条往前让出配对窗；一页 200 行，与追溯页同一口径。
    const times = approvalRows.value
      .map((c) => Date.parse(c.createdAt))
      .filter((n) => !Number.isNaN(n))
    // The pairing only **adds a name**: a failed audit read still draws the queue, and the initiator cell says
    // it cannot tell.
    // 配对只是**补一个名字**：这次审计读失败时仍把队列画出来，发起人那一格说「定不出来」。
    let rows: AuditRow[] = []
    try {
      rows = times.length
        ? await auditApi.logs({
            since: new Date(Math.min(...times) - PENDING_INITIATOR_WINDOW_MS).toISOString(),
            limit: APPROVAL_AUDIT_LIMIT,
          })
        : []
    } catch {
      rows = []
    }
    const joined: Record<string, string | null> = {}
    for (const c of approvalRows.value) joined[c.token] = initiatorOf(c, rows)
    approvalInitiators.value = joined
    approvalNames.value = {
      ...approvalNames.value,
      ...(await resolveCallerNames(Object.values(joined).filter((id): id is string => Boolean(id)))),
    }
  } catch (e) {
    const status = (e as { response?: { status?: number } })?.response?.status
    if (status === 403) {
      approvalVisible.value = false
      approvalRows.value = []
      approvalInitiators.value = {}
      decidedAsApprover.value = []
      approverHistoryError.value = ''
    } else {
      approvalVisible.value = true
      approvalError.value = runtimeErrorMessage(e, t('keelbase.common.loadFailed'))
    }
  } finally {
    approvalLoading.value = false
  }
}

/**
 * Approve or decline another person's held write. The message branches on the runtime's `status`:
 * `executed` / `declined` are done, `error` / `blocked` carry the runtime's own reason, and any other word is
 * repeated as it came — an outcome this page does not know is never read as success.
 *
 * 批准或拒绝别人的待批写。提示语按运行时答的 `status` 分岔：`executed` / `declined` 是完成，
 * `error` / `blocked` 带着运行时自己的原因，其余的词照实说出来 —— 不把不认识的结局当成成功。
 */
async function decideApproval(item: ConfirmationItem, decision: 'approve' | 'decline') {
  decidingApproval.value = item.token
  try {
    const res = await confirmationApi.approveBy(item.token, decision)
    const status = res?.status
    if (status === 'executed') {
      ElMessage.success(t('keelbase.actionCenter.approvalExecuted'))
    } else if (status === 'declined') {
      ElMessage.success(t('keelbase.actionCenter.approvalDeclined'))
    } else if (status === 'error' || status === 'blocked') {
      ElMessage.warning(
        t('keelbase.actionCenter.approvalRefused', { reason: res?.error || t('keelbase.actionCenter.unknownReason') }),
      )
    } else {
      ElMessage.warning(t('keelbase.actionCenter.approvalUnknown', { status: status || '—' }))
    }
    // An approval really runs the write (as the initiator), so the ledger and the queue refresh together.
    // 批准会**真的执行**那笔写（以发起人的身份），故台账与队列一起刷新。
    await Promise.all([loadApprovals(), loadEffects()])
  } catch (e) {
    ElMessage.error(runtimeErrorMessage(e, t('keelbase.actionCenter.approvalFailed')))
    await loadApprovals()
  } finally {
    decidingApproval.value = null
  }
}

async function loadPending() {
  pendingLoading.value = true
  // One call asks only for what is waiting; the other leaves `status` out, which is how the same
  // endpoint answers the caller's decided rows. The two are **settled independently**: a history read
  // that fails (403, a broken envelope) must not empty the card that is waiting on the person — that
  // card is the one they came to act on.
  //
  // 一次只问在等的那些；另一次不带 `status`，同一端点就会把调用方**已裁决**的行答回来。两次**各自结算**：
  // 「历史」那一半失败（403、坏信封）不得把「等这个人处理」的那张卡清空 —— 那张卡正是他来这里要做的事。
  const [waiting, all] = await Promise.allSettled([confirmationApi.mine('pending'), confirmationApi.mine()])
  if (waiting.status === 'fulfilled') {
    pending.value = waiting.value
  } else {
    pending.value = []
    ElMessage.error(runtimeErrorMessage(waiting.reason, t('keelbase.common.loadFailed')))
  }
  if (all.status === 'fulfilled') {
    decided.value = all.value.filter((r) => r.status !== 'pending')
  } else {
    decided.value = []
    // Say it once: if the pending half already reported, a second toast would describe the same outage.
    // 只说一次：待决那一半已经报过时，再来一条只是在描述同一次故障。
    if (waiting.status === 'fulfilled') {
      ElMessage.warning(runtimeErrorMessage(all.reason, t('keelbase.common.loadFailed')))
    }
  }
  pendingLoading.value = false
  // The same "refresh" carries the waiting-for-a-second-person card too, which those two reads do not cover.
  // A non-administrator returns from `loadApprovals` at once.
  // 同一个「刷新」也把等待第二人批准的那张卡带上：它不在这两次读里。非管理员在 `loadApprovals` 里直接返回。
  void loadApprovals()
}

/**
 * Read the audit rows that cover this page of the ledger and pair each row's initiator by `executionId`.
 * A read-only reader's half has to take this road (see `effectCallers.mjs`). A failed read does not take
 * the ledger down: the page still draws, and an unpaired row says "not recorded"; hitting the scan bound
 * degrades the same way, as `callerOf`'s comment states.
 *
 * 读审计里这一页台账行对应的那些行，按 `executionId` 配上发起人。只读读者那一半必须走这条路（见
 * `effectCallers.mjs`）。读失败不拖垮台账：这一页照画，配不上的行「谁」写「未记录」；读满上界也照这个
 * 口径降级，并在 `callerOf` 的注释里说明。
 */
async function loadEffectCallers(rows: EffectRow[]): Promise<Record<string, string>> {
  if (!rows.some(needsCallerJoin)) return {}
  const window = auditWindowForEffects(rows)
  if (!window) return {}
  const auditRows: AuditRow[] = []
  try {
    for (let page = 0; page < EFFECT_AUDIT_MAX_PAGES; page += 1) {
      const chunk = await auditApi.logs({
        ...window,
        limit: EFFECT_AUDIT_LIMIT,
        offset: page * EFFECT_AUDIT_LIMIT,
      })
      auditRows.push(...chunk)
      if (chunk.length < EFFECT_AUDIT_LIMIT) break
    }
  } catch {
    return {}
  }
  return joinEffectCallers(rows, auditRows)
}

async function loadEffects() {
  effectsLoading.value = true
  effectsError.value = ''
  try {
    const res = await effectApi.list(page.value, limit.value)
    effects.value = res.items
    total.value = res.total
    // A read-only reader's rows carry no `userId`, so the directory is asked for the paired ids too.
    // 只读读者的行不带 `userId`，故名字要连同审计里配出来的那些 id 一起问名录。
    effectCallers.value = await loadEffectCallers(res.items)
    names.value = {
      ...names.value,
      ...(await resolveCallerNames([
        ...res.items.map((r) => r.userId),
        ...Object.values(effectCallers.value),
      ])),
    }
    targetNames.value = {
      ...targetNames.value,
      ...Object.fromEntries(await resolveRecordNames(res.items.map((r) => ({ type: r.resultType, id: r.resultId })))),
    }
  } catch (e) {
    effects.value = []
    total.value = 0
    effectsError.value = runtimeErrorMessage(e, t('keelbase.common.loadFailed'))
  } finally {
    effectsLoading.value = false
  }
}

/**
 * Load the host's business-log row(s) for a row whose module this page can name. Fetched when the row
 * is expanded, not with the ledger: the call is the host's admin API and most rows are never opened.
 *
 * 为这一页认得出模块的那些行，取宿主那一侧的业务日志行。**展开时才取**、不随台账取：这个调用打的是宿主的
 * admin API，而多数行根本不会被打开。
 */
async function onExpand(row: EffectRow, expandedRows: EffectRow[]) {
  const isOpen = expandedRows.some((r) => r.id === row.id)
  if (!isOpen) return
  // The six answers are read for every row; the host's business log only for a module this page can
  // name. Starting the six-answer read first means an unmapped module does not hide it.
  // 六问对每一行都取；宿主的业务日志只对认得出模块的行取。先起六问，模块认不出时也不会把它一起挡掉。
  void loadSixAnswers(row)
  if (bizLoaded.value[row.id] || bizLoading.value[row.id]) return
  const businessType = businessLogApi.mappedType(row.resultType)
  if (!businessType || row.resultId === null || row.resultId === undefined) return
  bizLoading.value = { ...bizLoading.value, [row.id]: true }
  try {
    const res = await businessLogApi.byObject(businessType, row.resultId)
    const list = res.list ?? []
    bizRows.value = { ...bizRows.value, [row.id]: list }
    // The "who" on these rows is named from the first answer's source: rows the host named keep that name,
    // and rows it did not go through the caller directory — when the directory cannot name one, `callerName`
    // says the name was not recorded, the same fallback the first answer takes. The lookup never rejects.
    //
    // 这些行上的「谁」按第一问同一个来源补名：宿主自己给了名字的行原样用，没给的行经调用方名录 ——
    // 名录认不出时 `callerName` 说「姓名未记录」，与六问那一格的回落一致。补名从不 reject。
    const resolved = await resolveCallerNames(list.map((r) => r.userId))
    names.value = { ...names.value, ...resolved }
  } catch (e) {
    bizError.value = { ...bizError.value, [row.id]: runtimeErrorMessage(e, t('keelbase.common.loadFailed')) }
  } finally {
    bizLoaded.value = { ...bizLoaded.value, [row.id]: true }
    bizLoading.value = { ...bizLoading.value, [row.id]: false }
  }
}

/**
 * Read the audit evidence behind one effect, once per opened row. The face is `/ai/my/...`, so the
 * server decides the scope; the page does not filter it again.
 *
 * 取一条副作用背后的审计证据，每一行只读一次。读面是 `/ai/my/...`，范围由服务端定，页面不再筛。
 */
async function loadSixAnswers(row: EffectRow) {
  if (sixRows.value[row.id] || sixLoading.value[row.id]) return
  sixLoading.value = { ...sixLoading.value, [row.id]: true }
  sixError.value = { ...sixError.value, [row.id]: '' }
  try {
    const res = await effectApi.audit(row.id)
    const rows = res.rows ?? []
    sixRows.value = { ...sixRows.value, [row.id]: rows }
    sixEffect.value = { ...sixEffect.value, [row.id]: res.effect ?? {} }
    const resolved = await resolveCallerNames(rows.map((r) => r.userId))
    names.value = { ...names.value, ...resolved }
  } catch (e) {
    sixError.value = { ...sixError.value, [row.id]: runtimeErrorMessage(e, t('keelbase.common.loadFailed')) }
  } finally {
    sixLoading.value = { ...sixLoading.value, [row.id]: false }
  }
}

/**
 * The six answers for one opened effect, composed by `sixQuestions.mjs` — the same module the audit
 * chain page uses. The `tool_call` row supplies the authorization and the result; the `effect` supplies
 * the before/after snapshots and the target; the approver comes only from the operation's own evidence
 * chain (`approverOf`), never from the tool inventory's setting today.
 *
 * 一条摊开的副作用的六问，由 `sixQuestions.mjs` 组合 —— 审计链页用的是同一个模块。`tool_call` 行给授权
 * 与结果，`effect` 给改前 / 改后与目标，批准人只来自这次操作自己的证据链（`approverOf`），不拿工具清单
 * 今天的设定去猜。
 */
function sixOf(row: EffectRow) {
  const rows = sixRows.value[row.id]
  if (!rows || rows.length === 0) return []
  const primary =
    rows.find(
      (r) =>
        r.action === 'tool_call' &&
        r.tool === row.toolName &&
        (!row.userId || String(r.userId) === String(row.userId)),
    ) ??
    rows.find((r) => r.action === 'tool_call') ??
    null
  if (!primary) return []
  const approver = approverOf(primary, rows)
  // The ledger list sends a change summary, not the snapshots; the single-row read carries them.
  // 台账清单发的是变更摘要，不是快照；快照由单行读数带回。
  const effect = { ...row, ...(sixEffect.value[row.id] ?? {}) }
  return composeSix({
    row: primary,
    callerName: callerName(primary.userId),
    callerId: primary.userId ? String(primary.userId) : '',
    effect,
    proposal: null,
    recorded: null,
    approverName: approver ? callerName(String(approver.userId)) : '',
    hostNowName: row.targetTitle || '',
    proposalName: '',
    recordState: stateText(row),
    mask: maskTitle,
    resultWord: statusLabel(row.status),
    resultMeaning: '',
    t,
    te,
  })
}

async function decide(item: ConfirmationItem, decision: 'approve' | 'decline') {
  deciding.value = item.token
  try {
    const res = await confirmationApi.decide(item.token, decision)
    // `ok=false` means nothing moved (already decided, past the window, not this caller's row).
    // Saying "approved" here would describe a decision the server did not take.
    //
    // `ok=false` 指这一行什么都没改（已被裁决、过了窗口、不是这个调用方的行）。在这里说「已批准」，
    // 等于描述一次服务端并没有作出的裁决。
    if (res?.ok === false) {
      ElMessage.error(res.message || t('keelbase.actionCenter.decideFailed'))
      await loadPending()
      return
    }
    if (decision === 'decline') {
      ElMessage.success(t('keelbase.actionCenter.declined'))
    } else if (res?.success === true) {
      ElMessage.success(t('keelbase.actionCenter.executedOk'))
    } else if (res?.success === false) {
      // Approved, but the write did not run. The reason is the runtime's own message; when it
      // recorded none (a crash or a hang), say exactly that instead of inventing one.
      //
      // 已批准，但写没跑成。原因是运行时自己的那句话；它没记下原因时（崩溃或挂起），就照实这么说。
      ElMessage.warning(
        res.message
          ? t('keelbase.actionCenter.approvedNotRun', { reason: res.message })
          : t('keelbase.actionCenter.approvedNotRunUnknown'),
      )
    } else {
      // No answer about execution (an older runtime, or an empty body). Say exactly that rather
      // than announcing "approved" — the write below is the part we do not know.
      // 对执行结果没有答复（旧运行时，或空正文）。就照实这么说，而不是宣布「已批准」—— 下面那件事
      // 正是我们不知道的。
      ElMessage.warning(t('keelbase.actionCenter.approvedNoResult'))
    }
    // An approval runs the write, so the ledger is refreshed alongside the pending list.
    // 批准会**真的执行**那笔写，故台账与待决列表一起刷新。
    await Promise.all([loadPending(), loadEffects()])
  } catch (e) {
    ElMessage.error(runtimeErrorMessage(e, t('keelbase.actionCenter.decideFailed')))
    await loadPending()
  } finally {
    deciding.value = null
  }
}

function confirmRevoke(row: EffectRow) {
  ElMessageBox.confirm(
    t('keelbase.effects.revokeConfirm', { title: row.targetTitle || `#${row.resultId}` }),
    t('keelbase.effects.revoke'),
    { type: 'warning' },
  )
    .then(async () => {
      try {
        await effectApi.revoke(row.id)
        ElMessage.success(t('keelbase.effects.revoked'))
        await loadEffects()
      } catch (e) {
        ElMessage.error(runtimeErrorMessage(e, t('keelbase.effects.revokeFailed')))
      }
    })
    .catch(() => undefined)
}

onMounted(() => {
  void loadPending()
  void loadEffects()
  // `loadPending` carries it too; on first entry this call lands before that one finishes, and the in-flight
  // guard makes the second one a no-op.
  // `loadPending` 也会带它；首次进入时它还没跑完就已返回，故这里再叫一次并无重复的代价（有在途守卫）。
  void loadApprovals()
})
</script>

<style scoped>
.row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.row:last-child {
  border-bottom: none;
}
.row-main {
  flex: 1;
  min-width: 0;
}
.row-head {
  display: flex;
  align-items: center;
  gap: 8px;
}
.row-meta {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-top: 6px;
}
.row-reason {
  margin-top: 6px;
  font-size: 13px;
}
.row-step {
  margin-top: 2px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.row-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
  align-items: center;
}
.args-label {
  margin-top: 6px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.muted {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.row-detail {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 4px 8px 8px 40px;
}
.d-row {
  display: flex;
  align-items: baseline;
  gap: 12px;
  font-size: 13px;
}
.d-key {
  min-width: 72px;
  color: var(--el-text-color-secondary);
}
.args {
  margin: 6px 0 0;
  padding: 6px 8px;
  border-radius: 6px;
  background: var(--el-fill-color-light);
  font-size: 12px;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 160px;
  overflow: auto;
}
.biz {
  padding: 8px 12px;
}
.biz-hint {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-bottom: 8px;
}
.biz-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 12px;
}
.biz-note {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.six {
  padding: 4px 8px 8px 40px;
}
.six-title {
  font-weight: 500;
  margin-bottom: 6px;
}
</style>
