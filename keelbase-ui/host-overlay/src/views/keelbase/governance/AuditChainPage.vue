<!-- SPDX-License-Identifier: Apache-2.0 -->
<!--
  The audit trail, read the way an auditor reads it: who did what, when, and what came of it.

  The rows are the page. Each one is shown as a sentence a person can read — the caller's name (resolved
  from the host's own directory, because the runtime answers an id and nothing more about the person),
  the time, the action in plain words, and the result — and any row can be opened to lay the whole row
  out at once. Two things the earlier version did are undone here. The two result columns (`outcome` and
  `isError`) became one, because for a tool call they said the same thing twice and for a non-tool row
  only one of them was ever filled; and the hash chain, which is *evidence that the trail is intact* and
  not the trail itself, moved below the rows and folds shut.

  The chain still verifies on this page and its verdict still shows in the rows' header, because a broken
  chain is the one thing that outranks everything else here.

  审计轨，按**审计人员读它的方式**读：**谁**做了什么、**什么时候**、**结果**如何。

  那些**行**才是这一页。每一行都写成一句能读的话——调用方的**姓名**（从**宿主自己的名录**解析出来，
  因为运行时对这个人只答一个 id、别无其他）、时间、用人话写的动作、以及结果——而任何一行都能摊开、把
  整行一次看全。此前做过的两件事在这里被撤销：**结果的两列**（`outcome` 与 `isError`）合成一列，因为
  对一次工具调用它们把同一件事说了两遍，而对非工具行只有其中一列有值；以及**哈希链**——它是「这条轨**完整**」
  的**证据**、不是轨本身——挪到行下面、并折起来。

  链仍在本页校验，它的结论仍显示在行的表头，因为**一条断了的链**是这里唯一凌驾于其余一切之上的东西。
-->
<template>
  <ContentWrap :title="t('keelbase.audit.rowsTitle')">
    <template #header>
      <!-- The chain's verdict leads, because a break outranks anything the rows can say. -->
      <!-- 链的结论打头，因为一次断裂压倒这些行能说的一切。 -->
      <el-tag v-if="verify" :type="verify.valid ? 'success' : 'danger'" size="small">
        {{ verify.valid ? t('keelbase.audit.chainValid') : t('keelbase.audit.chainBroken', { at: verify.brokenIndex ?? '-' }) }}
      </el-tag>
      <el-button class="ml-auto" size="small" :loading="rowsLoading" @click="reload">
        {{ t('keelbase.common.refresh') }}
      </el-button>
    </template>

    <!-- F-17：读者问「哈希链校验是干什么的」。这句放在链结论与表格之间，说明它能证什么、不能证什么。 -->
    <div v-if="verify" class="mb-10px text-12px text-[var(--el-text-color-secondary)]">
      {{ t('keelbase.audit.chainWhat') }}
    </div>

    <el-form :inline="true" :model="query" class="-mb-15px" @submit.prevent>
      <el-form-item :label="t('keelbase.audit.userId')">
        <el-input v-model="query.userId" clearable :placeholder="t('keelbase.audit.userIdPlaceholder')" class="!w-200px" @keyup.enter="reload" />
      </el-form-item>
      <el-form-item :label="t('keelbase.audit.since')">
        <el-date-picker
          v-model="since"
          type="datetime"
          :placeholder="t('keelbase.audit.sincePlaceholder')"
          class="!w-220px"
          @change="clearQueryResults"
        />
      </el-form-item>
      <el-form-item :label="t('keelbase.audit.isError')">
        <el-select v-model="query.isError" clearable class="!w-140px">
          <el-option :label="t('keelbase.audit.statusError')" value="true" />
          <el-option :label="t('keelbase.audit.statusOk')" value="false" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="reload">{{ t('keelbase.common.filter') }}</el-button>
      </el-form-item>
    </el-form>

    <!--
      按业务对象 + 区间查，并把六问导成 CSV。对象只按**类型 + 主键**判等：显示文本会被掩码、会被翻译，
      不能当键用。查询走的是本页**已有的几条读面**（审计行、写入台账、确认记录、记录名），扫描有上界、
      扫到哪儿就说哪儿。对象与终点**也发给读面**：会施加它们的运行时先收窄，不施加的（生成器产出的应用
      会静默忽略不认识的参数）由本页自己挑 —— 故两种运行下命中相同，页面对「读面明显更宽」有证据时说出来。
      导出的六列就是本页渲染的那六格，故文件不会与屏幕漂开。

      Search by business object + range, and export the six answers as CSV. The object is compared by
      **type + key** only: the text shown is masked and translated, so it cannot be the key. The search
      runs over the **faces this page already reads** (audit rows, write ledger, confirmation records,
      record names); the scan is bounded and says where it stopped. The object and the range's end go to
      the read face too: a runtime that applies them narrows first, and one that does not (an application
      produced by the generator silently ignores parameters it does not know) leaves the picking to this
      page — so the matched set is the same either way, and the page says so when it has evidence the
      answer came back wider. The CSV's six columns are exactly the six cells this page renders, so the
      file cannot drift from the screen.
    -->
    <el-form :inline="true" :model="objectQuery" class="-mb-15px" @submit.prevent>
      <el-form-item :label="t('keelbase.audit.colObject')">
        <el-select v-model="objectQuery.resultType" clearable class="!w-180px" @change="clearQueryResults" @clear="clearQueryResults">
          <el-option :label="t('keelbase.audit.objectAny')" value="" />
          <el-option v-for="kind in recordTypes" :key="kind" :label="t(`keelbase.record.${kind}`)" :value="kind" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('keelbase.audit.objectKey')">
        <el-input
          v-model="objectQuery.resultId"
          clearable
          placeholder="#9005"
          class="!w-140px"
          @keyup.enter="runQuery"
          @input="clearQueryResults"
          @clear="clearQueryResults"
        />
      </el-form-item>
      <el-form-item :label="t('keelbase.audit.until')">
        <el-date-picker
          v-model="until"
          type="datetime"
          :placeholder="t('keelbase.audit.untilPlaceholder')"
          class="!w-220px"
          @change="clearQueryResults"
        />
        <!--
          The list below narrows by its start alone; the end belongs to the search. Saying so here keeps a
          designed asymmetry from reading as a broken filter — the reader would otherwise expect the table
          to move when they pick an end and see nothing happen.

          下方列表只按起点收窄，终点属于检索。把这件事写在这里，是为了让一处**有意的**不对称不被读成「筛选坏了」
          —— 否则读者选完终点、看到表格不动，只会以为功能出了问题。
        -->
        <div class="query-status text-xs opacity-70">
          {{ t('keelbase.audit.untilScopeHint') }}
        </div>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="queryRunning" @click="runQuery">
          {{ t('keelbase.audit.search') }}
        </el-button>
        <el-button v-if="queryRan" @click="clearQueryResults()">
          {{ t('keelbase.audit.clearSearch') }}
        </el-button>
        <el-button :disabled="!queryRows.length || queryRunning" @click="void exportSix()">
          {{ t('keelbase.audit.exportCsv') }}
        </el-button>
        <!-- A second export: id + six answers + checks. The six-column business CSV is untouched. -->
        <!-- 第二份导出：编号 + 六问 + 判定依据。原六列业务 CSV 一个字符都不动。 -->
        <el-button :disabled="!queryRows.length || queryRunning" @click="void exportCheck()">
          {{ t('keelbase.audit.exportCheck') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!--
      Whether the read face applies this filter — proven by the face's own answer (see
      `keelbase/readFace.mjs`), never by a version or a deployment's name. When it does not, the face
      returns a wider list and raises nothing, so this line has to sit beside the search and the exports:
      the matched rows were narrowed by this console, not by the face; a face-level answer points at the
      runtime.

      读面自己施加不施加这个筛选 —— 由读面自己的答复证明（见 `keelbase/readFace.mjs`），不靠版本或部署名。
      不施加时，读面回的是更宽的列表而不报错，故这一句必须出现在检索与导出旁边：命中的行是本控制台收窄的，
      不是读面收窄的；要读面那一级的答案，请指向运行时。
    -->
    <div v-if="readFaceLimits?.objectFilterIgnored" class="query-status query-warn">
      {{ t('keelbase.audit.readFaceNoObject') }}
    </div>
    <div v-if="readFaceLimits?.untilIgnored" class="query-status query-warn">
      {{ t('keelbase.audit.readFaceNoUntil') }}
    </div>
    <div v-if="readFaceLimits?.sinceIgnored" class="query-status query-warn">
      {{ t('keelbase.audit.readFaceNoSince') }}
    </div>

    <!-- Where the scan went, how many rows matched, whether it hit its bound — an unspoken bound makes
         "no rows" read as "nothing happened". -->
    <!-- 扫到哪儿、命中几行、有没有到上界 —— 查询的边界要说出来，不然「没有行」会被读成「没有这件事」。 -->
    <div v-if="queryRan && !queryFailed" class="query-status">
      {{ t('keelbase.audit.queryHits', { n: queryRows.length }) }}
      <!-- The range is spelled out: its start shares the list's control above, and an unspoken window
           leaves the reader guessing which slice this was. -->
      <!-- 区间照写出来：「起始」与上面的列表共用同一个控件，不说出来读者不会知道这次查的是哪一段。 -->
      <span class="muted"> · {{ rangeText() }}</span>
      <span v-if="queryTruncated" class="query-warn"> · {{ t('keelbase.audit.scanBound') }}</span>
    </div>
    <!--
      只给主键的语义要在结果旁边说出来：它挑的是「这一条记录、不分类别」，命中可能比「类型 + 主键」多 ——
      读者若把多出的那一两行读成读面返回了多余的行，就会去找一个并不存在的缺陷。两份导出沿用同一份命中，
      故这一句同时说明导出。

      The key-only rule is stated beside its result: it picks this record under any kind, so it can match more
      than kind + key — a reader who takes the extra rows for a read-face bug will go looking for a defect that
      is not there. Both exports carry the same matched set, so this one line covers them too.
    -->
    <div v-if="keyOnlySearch" class="query-status muted">{{ t('keelbase.audit.keyOnlyHint') }}</div>
    <!--
      第二入口的限度写在读者开始核对的地方：同一业务对象在宿主的操作日志（行动中心里那张小表）里另有一行，
      两边只能按业务主键与时间对上 —— 两条轨之间没有共享编号，动作的叫法也各按自己的词。先在这里说清楚，
      读者走到第二入口时就不会把另一页当成同一条记录。
      The second entry's limit is stated where the cross-check starts: the same business object has another
      row in the host's operation log (the small table inside the action centre), and the two can only be
      lined up by business key and time — the trails share no id, and each words the act its own way.
      Said here, the reader who walks to that page does not take it for the same record.
    -->
    <div class="query-status muted">{{ t('keelbase.audit.secondEntryHint') }}</div>
    <!--
      读面比发出去的筛选更宽 —— 它没有施加对象/终点（生成器产出的应用会静默忽略不认识的参数）。这句只在
      **有证据**时出现（见 `readFaceIgnoredFilters`），并把读者指向运行时读面自己的答复；两份导出沿用
      同一份命中，并把这句话作为一行 `#` 注记写进文件里（见 `readFaceNote`）。

      The read face came back wider than the filters sent — it did not apply the object or the end (an
      application produced by the generator silently ignores parameters it does not know). This line is
      shown only with **evidence** (see `readFaceIgnoredFilters`) and points the reader at the read face's
      own answer; both exports carry the same matched set **and** write this same sentence into the file
      as a `#` note (see `readFaceNote`).
    -->
    <div v-if="queryRan && !queryFailed && readFaceIgnored" class="query-status muted">
      {{ t('keelbase.audit.readFaceUnfiltered') }}
    </div>
    <div v-if="exportError" class="text-[var(--el-color-danger)] mb-10px">{{ exportError }}</div>

    <!-- Coverage statement (`D57`): what this page reads, and which paths it cannot reach. -->
    <!-- 覆盖声明（`D57`）：这一页读到哪、到不了哪些路径 —— 只写事实。 -->
    <div class="mb-10px text-12px text-[var(--el-text-color-secondary)]">{{ t('keelbase.coverage.auditChain') }}</div>

    <!--
      `AW-3` 的**动态**那一半：缺口登记表自己说话。这张卡上每一行都来自运行时（`GET /audit/coverage`），
      故往登记表里加一条、这里就自动多一行 —— 前端没有会漂开的清单。**取不到就出声**：一句取不到的告诫
      会被读成「这里没有问题」，而那正是这个特性要防的事。

      `AW-3`'s **dynamic** half: the gap registry speaks for itself. Every line here comes from the
      runtime (`GET /audit/coverage`), so a new registry entry shows up with no frontend change —
      there is no list here to drift. **A failed read is loud**: a missing caveat reads as "nothing
      is wrong", which is the one thing this feature exists to prevent.
    -->
    <el-alert
      v-if="coverage"
      :type="coverage.verdict === 'complete' ? 'success' : coverage.verdict === 'partial' ? 'warning' : 'info'"
      :closable="false"
      show-icon
      class="mb-10px"
    >
      <template #title>
        {{ t('keelbase.coverage.cardTitle') }} · {{ t(`keelbase.coverage.verdict_${coverage.verdict}`) }}
      </template>
      <div class="coverage-line">{{ t('keelbase.coverage.sources') }}：{{ coverageSourceText }}</div>
      <div v-if="coverage.gaps.length" class="coverage-gaps">
        <div v-for="gap in coverage.gaps" :key="gap.id" class="coverage-row">
          <el-tag :type="gapTagType(gap.severity)" size="small">{{ severityText(gap.severity) }}</el-tag>
          <span>{{ gapText(gap) }}</span>
          <code class="coverage-gap-id">{{ gap.id }}</code>
        </div>
      </div>
      <div v-else class="coverage-line">{{ t('keelbase.coverage.noGaps') }}</div>
      <div class="coverage-line">{{ t('keelbase.coverage.registry', { rev: coverage.registryRevision }) }}</div>
      <!-- F-7：`未知` 原来只有一个词，读者读不出它相对什么而言。这里补一句参照系。 -->
      <div v-if="coverage.verdict === 'unknown'" class="coverage-line coverage-unknown-note">
        {{ t('keelbase.coverage.verdictUnknownNote') }}
      </div>
    </el-alert>
    <el-alert
      v-else-if="coverageLoaded"
      type="warning"
      :closable="false"
      show-icon
      class="mb-10px"
      :title="t('keelbase.coverage.unavailable')"
    />

    <div v-if="rowsError" class="text-[var(--el-color-danger)] mb-10px">{{ rowsError }}</div>
    <!-- A description of this page, said as such — the window is all the face gives. -->
    <!-- The table renders **what the screen is about**: the matched set after a search, the plain list
         once it is cleared. -->
    <!-- **本页**的描述，并如实这么说 —— 这条面给的就是一个窗口。 -->
    <!-- 表格渲染**屏幕上该看的那一份**：检索跑过之后是命中那份，清空后回到普通列表。 -->
    <div v-if="displayRows.length && !rowsError" class="overview">{{ overview }}</div>
    <!--
      第六位读者（2026-11-13）问过三件读不出的事：对象名为什么被掩、`账号 #n` 是谁、筛选的「状态」与结果词
      是什么关系。三句都由这一行一次说清 —— 只解释读法，不改任何判定。

      The sixth reader (2026-11-13) asked three things the page did not say: why a record name is masked, who
      「账号 #n」 is, and how the status filter relates to the result words. One line answers all three — it
      explains the reading only, and changes no verdict.
    -->
    <div v-if="displayRows.length" class="mb-10px text-12px text-[var(--el-text-color-secondary)]">
      {{ t('keelbase.audit.rowsHint') }}
    </div>
    <!--
      Tenant is not a dimension of these rows: the six questions do not ask for it, an audit row carries
      no tenant field, and an MCP connectivity test names its connection at the end of its sentence
      without saying which tenant that connection belongs to. The read face takes no tenant filter
      either, so a direct query that adds one narrows nothing — said here so a reader does not take the
      chain for one tenant's trail.

      租户不是这些行的维度：六问不问租户，审计行上也没有租户字段，而一次 MCP 连通测试在句末点了名自己的
      连接、却没说那条连接属于哪个租户。读面同样不收租户筛选，故直接带租户去查不会收窄 —— 这句话摆在这里，
      读者才不会把这条链当成某个租户的轨迹。
    -->
    <div v-if="displayRows.length" class="mb-10px text-12px text-[var(--el-text-color-secondary)]">
      {{ t('keelbase.audit.tenantHint') }}
    </div>
    <el-table
      v-loading="rowsLoading"
      :data="displayRows"
      stripe
      :empty-text="emptyText"
      @expand-change="(row: AuditRow, expandedRows: AuditRow[]) => onExpandChange(row, expandedRows)"
    >
      <!-- Opening a row lays out the whole of it in one place: the sentence the list compresses. -->
      <!-- 摊开一行，就是把列表压住的那句话一次摆全。 -->
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="row-detail">
            <!--
              `YD-42`：一次操作要按**业务词**答得出六问。这六行就是那六问，顺序固定；一格里答不出来时
              它说「未记录」，而**不是**留空 —— 空格会被读成「没有这件事」。
              `YD-42`: one operation has to answer six questions in **business words**. These six lines
              are those questions in a fixed order; a cell that cannot be answered says so instead of
              going blank, because a blank reads as "nothing happened".
            -->
            <div class="six-title">{{ t('keelbase.sixQ.title') }}</div>
            <div v-for="a in sixOf(row)" :key="a.key" class="d-row six-row">
              <span class="d-key">{{ t(`keelbase.sixQ.${a.label}`) }}</span>
              <div :class="{ 'six-missing': !a.answered }">
                <div>{{ a.text }}</div>
                <!-- The internal id rides on this muted technical line only; the primary text is the name or "name not recorded". -->
                <!-- 内部 id 只走这一条次级技术行：主文本只写名字或「姓名未记录」。 -->
                <div v-if="a.account" class="muted">#{{ a.account }}</div>
              </div>
            </div>
            <!-- F-18: the runtime has always recorded why this row was allowed or refused; the page never drew it. -->
            <!-- F-18：运行时一直把「凭什么放行 / 凭什么拒绝」记在这一行上；页面此前没有画。 -->
            <div v-if="checksOf(row).length" class="d-row">
              <span class="d-key">{{ t('keelbase.audit.colChecks') }}</span>
              <span>
                <div class="muted">{{ t('keelbase.audit.checksNote') }}</div>
                <div v-for="c in checksOf(row)" :key="c.name" class="check-row">
                  <el-tag :type="c.ok ? 'success' : 'danger'" size="small">
                    {{ c.ok ? t('keelbase.audit.checkPassed') : t('keelbase.audit.checkFailed') }}
                  </el-tag>
                  <span>{{ checkText(c.name) }}</span>
                  <span v-if="c.note" class="muted">{{ c.note }}</span>
                </div>
              </span>
            </div>
            <!-- The one thing kept in raw form: which row this is. An id is how an auditor points at it. -->
            <!-- 唯一按原样留着的一件东西：这是哪一行。id 正是审计人员指着它说话的方式。 -->
            <div class="d-row">
              <span class="d-key">{{ t('keelbase.audit.colId') }}</span>
              <span>#{{ row.id }}</span>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column :label="t('keelbase.audit.colTime')" width="200">
        <!-- With the zone: a timestamp without one cannot answer "when". -->
        <!-- 带时区：不带时区的时间戳回答不了「何时」。 -->
        <template #default="{ row }">{{ zonedTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column :label="t('keelbase.audit.colWho')" width="170">
        <template #default="{ row }">
          <div>{{ callerName(row.userId) }}</div>
          <!--
            `YD-45`：裁决行上这个人是**作裁决的那位**，不是调用方。行为那列只说「确认」时说不出这一层，
            故在这里点名。只认 `approved` / `declined`：同一种动作的 `attempted` 行是一次重试，不是裁决。

            `YD-45`: on a decision row this person is **the decider**, not the caller. The action column
            only says "confirmation" and cannot carry that distinction, so it is named here. Only
            `approved` / `declined` count — an `attempted` row of the same action is a retry, not a decision.
          -->
          <el-tag v-if="deciderText(row)" size="small" effect="plain">{{ deciderText(row) }}</el-tag>
          <!-- 没有 id 的行**不画那一行**：`#—` 读起来像一个坏掉的 id，而不是「这次没人可挂」。 -->
          <div v-if="row.userId" class="muted">#{{ row.userId }}</div>
        </template>
      </el-table-column>
      <el-table-column :label="t('keelbase.audit.colWhat')" min-width="180">
        <!-- The business word; the tool's registered name is not here — it is not on the reader's face. -->
        <!-- 业务词那一行；工具**注册名**不在这里，它不在读者这一面。 -->
        <template #default="{ row }">
          <div>{{ whatText(row) }}</div>
        </template>
      </el-table-column>
      <el-table-column :label="t('keelbase.audit.colObject')" min-width="200">
        <!-- ③ which business object: business name plus business key. -->
        <!-- ③ 哪个业务对象：业务名 + 业务主键（表名、裸 id 都不算）。 -->
        <template #default="{ row }">
          {{ objectOf(row) }}
          <el-button
            v-if="objectKeyOf(row)"
            size="small"
            link
            type="primary"
            class="copy-object-key"
            @click="copyObjectKey(row)"
          >
            {{ t('keelbase.audit.copyObjectKey') }}
          </el-button>
        </template>
      </el-table-column>
      <el-table-column :label="t('keelbase.audit.colResult')" width="150">
        <template #default="{ row }">
          <el-tag :type="outcomeTagType(row.outcome, row.isError)" size="small">{{ resultText(row) }}</el-tag>
        </template>
      </el-table-column>
    </el-table>

    <!--
      `/audit/logs` answers a bare list: it takes a window and returns what is in it, with no total
      to page against. So this is a walk forward and back over that window, and it says where it is
      rather than pretending to know how much is left.

      `/audit/logs` 回的是一个裸列表：它收一个窗口、把窗口里的东西给回来，**没有总数**可供分页。故
      这里是沿那个窗口前后走一步，并且**如实说出自己在哪**，而不是假装知道还剩多少。
    -->
    <!-- A search result is **every match** from that scan, not one window of the list's twenty; so the
         pager is not drawn while a search is showing. -->
    <!-- 检索结果是这次扫描的**全部命中**，不按列表那 20 行一窗分页；故检索期间不画翻页。 -->
    <div v-if="!queryRan" class="pager">
      <el-button size="small" :disabled="offset === 0 || rowsLoading" @click="step(-1)">
        {{ t('keelbase.audit.prev') }}
      </el-button>
      <span class="pager-pos">{{ t('keelbase.audit.window', { from: rows.length ? offset + 1 : 0, n: rows.length }) }}</span>
      <el-button size="small" :disabled="!hasMore || rowsLoading" @click="step(1)">
        {{ t('keelbase.audit.next') }}
      </el-button>
    </div>
  </ContentWrap>

  <!--
    The walk over the chain — evidence, folded shut by default so it does not read as the headline.
    It is drawn below the rows on purpose: the rows are what an auditor came for, and the chain is
    what lets them trust them.

    走一遍链——**证据**，默认折起来，免得被读成标题。它刻意画在行**下面**：行是审计人员来读的东西，
    而链是让他们**信**那些行的东西。
  -->
  <ContentWrap :title="t('keelbase.audit.chainTitle')">
    <template #header>
      <span v-if="verify" class="text-13px text-[var(--el-text-color-secondary)]">
        {{ t('keelbase.audit.chainChecked', { n: verify.checked }) }}
      </span>
      <el-button class="ml-auto" size="small" :loading="verifyLoading" @click="loadVerify">
        {{ t('keelbase.common.refresh') }}
      </el-button>
    </template>

    <div v-if="verifyError" class="text-[var(--el-color-danger)]">{{ verifyError }}</div>
    <div v-else-if="!verify" class="text-[var(--el-text-color-secondary)]">{{ t('keelbase.common.loading') }}</div>
    <el-empty v-else-if="verify.chain.length === 0" :description="t('keelbase.audit.chainEmpty')" />
    <el-collapse v-else>
      <el-collapse-item name="chain">
        <template #title>
          <span class="text-13px">
            {{ verify.valid ? t('keelbase.audit.chainValid') : t('keelbase.audit.chainBroken', { at: verify.brokenIndex ?? '-' }) }}
          </span>
        </template>
        <div class="chain">
          <div v-for="n in verify.chain" :key="n.id" class="chain-node" :class="{ broken: n.broken }">
            <span class="chain-id">#{{ n.id }}</span>
            <span class="chain-time">{{ timeText(n.createdAt) }}</span>
            <span class="chain-action">{{ actionText(n.action) }}</span>
            <code class="chain-hash">{{ short(n.prevHash) }} → {{ short(n.hash) }}</code>
            <el-tag v-if="n.broken" type="danger" size="small">{{ t('keelbase.audit.broken') }}</el-tag>
          </div>
        </div>
      </el-collapse-item>
    </el-collapse>
  </ContentWrap>
</template>

<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { ContentWrap } from '@/components/ContentWrap'
import {
  auditApi,
  confirmationApi,
  coverageApi,
  effectApi,
  toolApi,
  type AuditRow,
  type AuthorizationBasis,
  type ChainVerification,
  type ConfirmationItem,
  type CoverageStatement,
  type EffectRow,
  type ToolInventoryItem,
} from '@/keelbase/governanceApi'
import { runtimeErrorMessage } from '@/keelbase/runtime'
import {
  actionLabelKey,
  executedMeaningKey,
  outcomeLabelKey,
  outcomeMeaningKey,
  outcomeTagType,
  toolEffect,
  toolLabelKey,
} from '@/keelbase/labels'
import { resolveCallerNames } from '@/keelbase/callerNames'
import {
  CHECK_COLUMN_KEYS,
  CSV_QUESTION_KEYS,
  CsvLeak,
  checkCsvFilename,
  checkCsvText,
  csvFilename,
  csvText,
  displayRowsOf,
  emptyTextKey,
  instantOf,
  matchEffect,
  matchProposal,
  objectRefOf,
  objectKeyText,
  readFaceIgnoredFilters,
  selectRows,
  withCsvNotes,
} from '@/keelbase/auditQuery.mjs'
import { absorbChunk, resolveScanCap, scanPageRequests } from '@/keelbase/scanCap.mjs'
import {
  hasReadFaceLimits,
  readFaceLimitsOf,
  readFaceProbeKind,
  READ_FACE_PROBE_SINCE,
  READ_FACE_PROBE_UNTIL,
} from '@/keelbase/readFace.mjs'
import { maskTitle } from '@/keelbase/mask'
import { RECORD_TYPES, resolveRecordName, resolveRecordNames, toolResultType } from '@/keelbase/recordNames'
import { createRecordNameLookup } from '@/keelbase/recordNameLookup.mjs'
import {
  approverOf,
  composeSix,
  objectLine,
  OBJECT_KEY_KINDS,
  OBJECT_KEY_TYPES,
  recordedObjectIn,
  recordedTypedObject,
  windowCovers,
  zonedTime,
} from '@/keelbase/sixQuestions.mjs'
import { timeText } from '@/keelbase/time'

defineOptions({ name: 'KeelbaseGovernanceAuditChain' })

const { t, te } = useI18n()

/**
 * Known ids render from the console's own messages; an id the console does not know yet falls back to
 * the record's own statement, so a new registry entry still shows up without a frontend change.
 *
 * F-5：缺口陈述按 `gap.id` 取词条。登记表新增一条时词条还不存在，此时回落到运行时原文 ——
 * 「新条目不用改前端就出现」这条性质不变，已知的才按读者语言说。
 */
function gapText(gap: { id: string; statement: string }): string {
  const key = `keelbase.coverage.gap.${gap.id}`
  return te(key) ? t(key) : gap.statement
}

const LIMIT = 20

/** The order a summary reads outcomes in: what happened first, what is waiting last. */
/** 概览里结局的次序：先「已经发生的」，把「在等的」放在后面。 */
const OVERVIEW_ORDER = [
  'executed', 'approved', 'pending', 'attempted', 'blocked', 'refused', 'declined', 'failed', 'timeout', 'revoked',
]

const verify = ref<ChainVerification | null>(null)
const verifyLoading = ref(false)
const verifyError = ref('')

const rows = ref<AuditRow[]>([])
const rowsLoading = ref(false)
const rowsError = ref('')

/**
 * The gap registry's statement, read back (`AW-3`). `coverageLoaded` is separate so a failed read is
 * **not silent**: a missing caveat reads as completeness, which is the one thing this feature exists
 * to prevent.
 *
 * 缺口登记表读回来的那份声明（`AW-3`）。`coverageLoaded` 单拎出来，是为了让「取不到」**不静默**：
 * 一句取不到的告诫，读者会把这一页读成完整 —— 那正是这个特性要防的事。
 */
const coverage = ref<CoverageStatement | null>(null)
const coverageLoaded = ref(false)
const offset = ref(0)
const hasMore = ref(false)
const since = ref<Date | null>(null)

/** Caller names for the ids on screen, filled in after the rows land. */
/** 屏幕上那些 id 的调用方姓名，在行落地之后补上。 */
const names = ref<Record<string, string>>({})

/**
 * What each tool is, by the name it registers — read once from the inventory the runtime serves. A
 * business reader needs this: the row's action says 「工具调用」 and its tool says `create_crm_customer`,
 * and neither tells them it created a customer.
 *
 * 每个工具是什么，按它注册的名字 —— 从运行时那条清单读一次。业务读者**需要**它：行为那列写着「工具调用」、
 * 工具那列写着 `create_crm_customer`，两者都没告诉他：它新建了一个客户。
 */
const inventory = ref<Record<string, ToolInventoryItem>>({})

/**
 * The ledger of what the AI wrote, fetched beside the audit rows. It is what makes 「点开能看到新建了哪个
 * 客户」 answerable at all: the audit row names the tool, and only the ledger knows the record.
 *
 * 副作用台账 —— 与审计行一起取回来。它正是「点开能看到新建了哪个客户」答得上来的原因：审计行只说出工具，
 * **只有台账知道那条记录**。
 */
const effects = ref<EffectRow[]>([])

/**
 * How many ledger rows exist, next to the one bounded window `effects` holds. Without the total the page
 * cannot tell a window that holds everything from one that starts halfway down the ledger, and an old row
 * would answer 「没有写下记录」 for a reason that is not "nothing was written" (Q-10).
 *
 * 台账一共多少行，与 `effects` 所持的那一窗并排。没有总数，页面分不清「装着全部行」与「从中途开始」，
 * 于是一条老行会以「什么都没写」以外的原因答「没有写下记录」（Q-10）。
 */
const effectsTotal = ref(0)

/**
 * Whether the ledger and the confirmation queue have landed for the rows on screen. The list draws its
 * rows **before** those two reads; in that moment no row has a partner, and saying so as 「没有写下」 is
 * the same false negative from the other end (measured at t=47 ms). The cells say 「正在确认记录…」 until
 * this flips.
 *
 * 屏幕这些行所配的台账与确认队列是否已经到手。列表**先**画行、后读那两窗；那一刻每一行都没有伙伴，
 * 把它说成「没有写下」是同一类假否定的另一端（t=47 ms 量到）。在这个标记翻转之前，格子说「正在确认记录…」。
 */
const windowsReady = ref(false)

/**
 * One window of the confirmation queue, read-only — a **held** or **refused** call writes no ledger row,
 * but the runtime records that proposal in a confirmation record (the tool plus the arguments it would
 * have run with). Without this window the third question can only say 「未记录」 on exactly the call a
 * reader most wants to ask about, while the record sits in the database as `{"id":9004,…}`.
 *
 * The same boundary as the ledger: the two trails share no key, so a pair is drawn only when it is the
 * same tool, within five seconds, and **exactly one** candidate; otherwise nothing is drawn rather than a
 * guess. The **newest** window is read — that face orders newest first, so page 1 is that window.
 *
 * 确认队列里的一窗，只读 —— 被**扣下**或被**拒**的调用不写台账，但运行时把那次提议记在确认记录里
 * （工具名 + 它当时要用的参数）。没有这一窗，第三问（哪个业务对象）在**恰恰最该追问**的那次调用上
 * 只能答「未记录」，尽管库里记着 `{"id":9004,…}`。
 *
 * 一句边界，与台账同一条：两条轨之间没有共同的键，故只在「同一工具、五秒之内、恰好一个候选」时才配上；
 * 配不上就不画，不猜。取的是**最新**一窗（该面按最新在前排，故直接取第 1 页即是新的那一窗）。
 */
const proposals = ref<ConfirmationItem[]>([])

/**
 * What each matched record is called, asked of this host on the row that needs it. Resolved when a row
 * is opened rather than for the whole page: one request per row a reader actually looks at, and the
 * host is asked only about records the ledger already named.
 *
 * 对上的每条记录叫什么 —— 在**需要它的那一行**上问宿主。**摊开时**才解析、不是整页都解析：读者真去看的
 * 那一行才发一次请求，而宿主只会被问到台账**已经点过名**的那些记录。
 */
const recordNames = ref<Record<string, string>>({})

/**
 * The open rows' name lookups. The lookup is also the record of what is **still owed**: a row opened
 * before the ledger and the confirmation queue arrived composes no reference then, so it asks nothing;
 * `retryOpenRecordNames()` below replays it once those windows land (BL-144).
 *
 * 摊开那些行的名字查询。它同时记着**还欠什么**：在台账与确认队列到达之前摊开的行，那一刻组合不出引用、
 * 便什么都不问；下面的 `retryOpenRecordNames()` 在两窗落地后把它重放一次（BL-144）。
 */
const recordNameLookup = createRecordNameLookup({
  resolveName: resolveRecordName,
  onChange: (snapshot) => {
    recordNames.value = snapshot
  },
})

/**
 * The record this row is about, **right now** — a write that landed somewhere has a ledger row, a held or
 * refused call has only its proposal. `null` while neither window has arrived: then there is nothing to
 * ask the host about, and the replay above will ask once one does.
 *
 * 这一行此刻说的是哪条记录 —— 真写成了的有台账行，被扣下或被拒的只有提议。两窗都还没到时回 `null`：
 * 那时没有可问的对象，等有一窗到了再由重放去问。
 */
function recordRefOf(row: AuditRow): { resultType: string | null; resultId: number | string } | null {
  const e = recordOf(row)
  if (e) return { resultType: e.resultType, resultId: e.resultId }
  return proposalArgumentOf(row)
}

/**
 * Ask the host about the row's record once, when the row is opened — **whichever road the row took**: a
 * write that landed somewhere has a ledger row, and a held or refused call has only its proposal. Both
 * carry a type and a key; the name comes from the same narrow read face either way.
 *
 * 行被摊开时，问宿主一次那条记录 —— **这一行走的哪条路都算**：真写成了的有台账行，被扣下或被拒的只有提议。
 * 两条路都带着类型与主键，名字来自同一条窄读面。
 */
async function onExpand(row: AuditRow) {
  await recordNameLookup.resolveRow(row, recordRefOf)
}

/**
 * The table's expand event: it hands over **what is open after this change**, not just the clicked row.
 * The lookup is kept in step with that list, so a collapsed row is not replayed later, and the clicked
 * row is asked on its own if it is now open.
 *
 * 表格的展开事件交给的是**这次变化之后摊开着的那几行**，不只是被点的那一行。查询按这份清单对齐，收起的行
 * 之后不会被重放；被点的那一行若现在是摊开的，就当场先问一次。
 */
function onExpandChange(row: AuditRow, expandedRows?: AuditRow[]) {
  if (!Array.isArray(expandedRows)) {
    recordNameLookup.open(row.id)
    void onExpand(row)
    return
  }
  recordNameLookup.sync(expandedRows.map((open) => open.id))
  if (expandedRows.some((open) => open.id === row.id)) void onExpand(row)
}

/**
 * Replay every row still open, after the ledger and the confirmation queue land in `loadRows`. This is
 * what an early expand was missing (BL-144): it composed no reference, so it asked nothing, and nothing
 * ran it again — the third question stayed 「未记录」 with no `record-names` request at all. The lookup's
 * cache and in-flight map keep a second replay (or a double-open) at exactly one request per reference.
 *
 * 台账与确认队列在 `loadRows` 落地之后，把仍然摊开的行重放一遍。早展开缺的正是这一步（BL-144）：它当时
 * 组合不出引用，便什么都没问，也没有任何东西再跑它一次 —— 第三问停在「未记录」、`record-names` 一次都没发。
 * 查询的缓存与在途表让第二次重放（或同一行被重复摊开）对每个引用仍恰好只发一次请求。
 */
async function retryOpenRecordNames() {
  await recordNameLookup.replay({
    rowOf: (rowId) => displayRows.value.find((row) => String(row.id) === String(rowId)),
    refOf: recordRefOf,
  })
}

/** How many ledger rows to look through when matching. Bounded on purpose, and said on the page. */
/** 配对时翻多少条台账行。**刻意有界**，并在页面上说出来。 */
const EFFECT_WINDOW = 50

/** 给被扣下/被拒的调用配对时翻多少条确认记录。同一个上界。 */
/** How many confirmation records to look through when matching a held or refused call. Same bound. */
const PROPOSAL_WINDOW = 50

const query = reactive<{ userId: string; isError: string }>({ userId: '', isError: '' })

/**
 * The object + range search. It shares the list's window **start** (`since` — same face, same meaning);
 * `until` belongs to the search alone. The object and the end both go to the read face, and this page
 * picks again anyway: a runtime that applies them narrows first, and one that does not (an application
 * produced by the generator silently ignores parameters it does not know) cannot widen the answer the
 * reader sees — it is the same matched set.
 *
 * 按业务对象 + 区间查。`since` 与上面的列表**共用一个窗口起点**（同一条读面同一个含义），`until` 只属于
 * 这次检索。对象与终点都发给读面，但**本页照旧自己挑一遍**：会施加它们的运行时先收窄，不施加的（生成器
 * 产出的应用会静默忽略不认识的参数）也不会让答案变宽 —— 读者看到的是同一份命中。
 */
const objectQuery = reactive<{ resultType: string; resultId: string }>({ resultType: '', resultId: '' })
const until = ref<Date | null>(null)
const queryRows = ref<AuditRow[]>([])
const queryRan = ref(false)
/**
 * This search **did not finish** (the read face refused or failed). That is not the same as "finished, matched
 * nothing": the status line and the empty state must say so separately, or a read-face fault reads as "there
 * are indeed no such rows".
 *
 * 这一次检索**没有跑完**（读面拒绝或出错）。它与「跑完了、只是没命中」是两件事：状态行与空态都必须分开说，
 * 否则一次读面故障会被读成「确实没有这类行」。
 */
const queryFailed = ref(false)
const queryTruncated = ref(false)
/**
 * This search's **audit scan** hit its own row bound (1000 by default — see `scanCap.mjs`). It is kept
 * apart from `queryTruncated`: that one also counts the ledger's and the confirmation queue's own windows,
 * while the export's statement — and the empty state for "0 rows" — is about this audit-scan bound alone.
 * Using the merged flag would describe the ledger's window as "older rows were not read".
 *
 * 这次检索的**审计扫描**触到了它自己的行数上界（默认 1000，见 `scanCap.mjs`）。它与 `queryTruncated`
 * 分开：后者还把台账与确认记录各自的窗口算在内，而导出件的声明、以及「0 行」的空态，说的只是审计扫描
 * 这一条上界 —— 拿合并的标记去说，会把台账的窗口说成「老的行没读到」。
 */
const queryScanBound = ref(false)
/**
 * The read face came back recognisably wider than the filters sent — it did not apply the object or the
 * end. True only with **evidence** (see `readFaceIgnoredFilters`); with none the page does not guess.
 *
 * 读面明显比发出去的筛选更宽 —— 它没有施加对象/终点。只在**有证据**时为真（见
 * `readFaceIgnoredFilters`），页面据此说出来；没有证据时不猜。
 */
const readFaceIgnored = ref(false)
/**
 * What the read face itself proved about the two filters this page sends it, or `null` until the probe
 * answers. It is a property of the deployment, not of one search, so it is read once when the page opens.
 * `null` and `{ false, false }` both mean "nothing proven" — the two are kept apart only so a failed
 * probe is a fact the page knows rather than a warning it could not decide.
 *
 * 读面对这个页面发给它的两个筛选各证明了什么，探针答出来之前是 `null`。它是**部署**的属性、不是某一次
 * 检索的，故页面打开时读一次。`null` 与 `{ false, false }` 都是「什么都没证明」—— 分开留着，只为让一次
 * 失败的探针是一个页面知道的事实，而不是一条它没法判断的警告。
 */
const readFaceLimits = ref<{
  objectFilterIgnored: boolean
  untilIgnored: boolean
  sinceIgnored: boolean
} | null>(null)
const queryRunning = ref(false)
const exportError = ref('')
/** 这次检索实际扫到的那两窗证据 —— 导出时六问按它配，而不是按列表用的那一小窗。 */
/** The two evidence windows this search actually scanned — the export pairs by these, not by the
 *  small window the list uses. */
const scanEffects = ref<EffectRow[]>([])
const scanProposals = ref<ConfirmationItem[]>([])
/** 这次检索扫到的**全部**审计行（含没命中的那些）：批准人那一问要从这里配裁决行，而不是列表那一小窗。 */
/** Every audit row this search scanned (the non-matches too): the approver is paired from here, not from
 *  the list's small window. */
const scanAuditRows = ref<AuditRow[]>([])

/** 表格渲染哪一份行：检索跑过之后是命中那份，清空检索之后回到普通列表（见 `displayRowsOf`）。 */
/** Which rows the table renders: the matched set once a search ran, the plain list once it is cleared
 *  (see `displayRowsOf`). */
const displayRows = computed(() =>
  displayRowsOf({ queryRan: queryRan.value, queryRows: queryRows.value, rows: rows.value }),
)

/**
 * The table's empty text. Only a search that **finished** may say "no row matched"; when the request itself
 * failed, that sentence turns a read-face fault into "there are indeed no such rows", so it says the search
 * did not finish instead — the same thing the error line above says.
 *
 * 表格的空态文案。只有**跑完**且没命中的检索才说「没有命中任何行」；这次请求**失败**时那句话会把一次读面
 * 故障读成「确实没有这类行」，故改说「这次检索没有完成」——与旁边的错误行同一件事。
 */
const emptyText = computed(() => {
  const key = emptyTextKey({
    queryFailed: queryFailed.value,
    queryRan: queryRan.value,
    queryScanBound: queryScanBound.value,
  })
  return key ? t(key) : undefined
})

/**
 * Whether this search gave the key and no kind. Any change to the conditions clears the result, so this reads
 * the set the search actually ran under. What key-only means — this record under any kind, rows with no kind
 * recorded included — and why it can match more than kind + key is said by one line on the page; see
 * `keyOnlyHint` in the template.
 *
 * 这次检索是不是「只给主键」—— 给了主键、没给类型。条件一改就 `clearQueryResults()`，故它读到的就是刚刚
 * 跑过的那一组条件。只给主键的语义（这一条记录、不分类别，类型没记下来的行也算）与命中数可能多于
 * 「类型 + 主键」这件事，由页面上的一句说明来讲，见模板里的 `keyOnlyHint`。
 */
const keyOnlySearch = computed(
  () =>
    queryRan.value &&
    !queryFailed.value &&
    !objectQuery.resultType &&
    String(objectQuery.resultId || '').trim() !== '',
)

/**
 * Opening a row pairs its evidence against **what is on screen**: a search pairs against the windows it
 * scanned, the plain list against its own small one. Otherwise the table narrows while the expansion
 * still answers from the old 50-row window, and the third question says 「not recorded」 on the very
 * rows the search just matched.
 *
 * 摊开一行时按**屏幕上这一份**去配对证据：检索结果用它扫描到的那几窗，普通列表用列表自己那一小窗。
 * 否则表格收了窄、展开却仍按 50 行的旧窗口答，第三问会在这三条命中上说「未记录」。
 */
const viewRows = computed(() => (queryRan.value ? scanAuditRows.value : rows.value))
const viewEffects = computed(() => (queryRan.value ? scanEffects.value : effects.value))
const viewProposals = computed(() => (queryRan.value ? scanProposals.value : proposals.value))

/**
 * The oldest moment the window in hand reaches. It is the floor an old row is compared against: a row
 * before it was never read on this page, whatever the ledger holds (Q-10).
 *
 * 手上这一窗能翻到的最早一刻。老行就与这个下界比：比它更早的行在本页从来没被读到过，台账里有什么都一样（Q-10）。
 */
function windowFloor(rows: Array<{ createdAt?: string | null }>): string {
  let floor = ''
  let floorAt = Number.POSITIVE_INFINITY
  for (const row of rows) {
    const at = Date.parse(String(row?.createdAt ?? ''))
    if (Number.isNaN(at) || at >= floorAt) continue
    floorAt = at
    floor = String(row.createdAt)
  }
  return floor
}

/**
 * Whether the window in hand is the **whole** ledger (resp. the whole queue). Only then does a missing
 * partner mean something about the world rather than about the window.
 *
 * 手上这一窗是不是**整份**台账（确认队列同）。只有那时，配不上伙伴才是在说世界，而不是在说窗口。
 */
const effectWindowExhaustive = computed(() =>
  queryRan.value ? !queryTruncated.value : effectsTotal.value <= effects.value.length,
)
const proposalWindowExhaustive = computed(() =>
  queryRan.value ? !queryTruncated.value : proposals.value.length < PROPOSAL_WINDOW,
)

/**
 * Which types the object filter offers: those the ledger knows, plus the ones **only the typed key at a
 * row's end** can name (an MCP connect test writes no ledger row; its object lives in `detail` alone).
 * Either kind is listed only when the message tree has a **business word** for it — add a word and the
 * kind becomes searchable with no code change; an option without one prints a key name.
 *
 * 对象筛选能选哪些类型：台账认识的那些，加上**只靠行末带类型的键才认得出**的那几种（一次 MCP 连通测试
 * 不写台账，它的对象只在 `detail` 里）。两种都只列**消息表里有业务词**的 —— 加一个词就多一种可查的对象，
 * 不必改代码；没有词条的选项只会印出一串键名。
 */
const recordTypes = [...RECORD_TYPES, ...OBJECT_KEY_TYPES].filter((kind) => te(`keelbase.record.${kind}`))

/**
 * The audit scan's row cap. Default 1000 (the old `200 × 5`), overridable at build time with
 * `KEELBASE_AUDIT_SCAN_ROWS` inside 200–1200; an out-of-band value is clamped and marked with `clamped`
 * (see `scanCap.mjs`). The cap is a pure module, so "a query cannot exceed it" is asserted by tests
 * rather than being one constant in a page.
 *
 * 审计扫描的行数上限。默认 1000（原 `200 × 5`），可在构建期用 `KEELBASE_AUDIT_SCAN_ROWS` 调到 200–1200；
 * 区间外的值被夹住并留下 `clamped` 读数（见 `scanCap.mjs`）。上限抽成纯模块，故「查询不可能超过它」有测试
 * 可断言，而不只是页面里的一个常量。
 */
const auditScanCap = resolveScanCap(import.meta.env.VITE_KEELBASE_AUDIT_SCAN_ROWS as string | undefined)
/** 台账与确认记录各自的窗口：100 一页，台账最多往回 3 页。 */
/** The ledger's and confirmation queue's windows: 100 a page, the ledger back 3 pages at most. */
const LEDGER_PAGE = 100
const LEDGER_PAGES = 3
const PROPOSAL_LIMIT = 100

/** The name the host answered for this id, or an empty string when it answered none. */
/** 宿主为这个 id 配到的名字；没有配到时回空串。 */
function resolvedName(id: string | null | undefined): string {
  return id ? (names.value[String(id)] ?? '') : ''
}

/**
 * The "who" cell: a readable name, then the account. An id the host could not name is never printed as
 * the name — the cell says the name was not recorded and leaves the account to its own line. A row with
 * no id at all says so, rather than drawing a dash that reads as a broken value.
 *
 * 「谁」这一格：可读的名字，然后是账号。宿主配不出名字时不把 id 当名字印 —— 这一格明写「姓名未记录」，
 * 账号留给它自己那一行。连 id 都没有的行直接说出来，而不是画一个读起来像坏值的破折号。
 */
function callerName(id: string | null | undefined): string {
  if (!id) return t('keelbase.audit.userUnrecorded')
  return resolvedName(id) || t('keelbase.audit.userUnnamed')
}

/**
 * The tag on the "who" cell of a decision row: this person approved or declined the call. Rows this
 * page cannot read as a decision (`attempted` retries, other `tool_confirmation` shapes) get no tag —
 * a mislabelled decider is worse than none.
 *
 * 裁决行上「谁」那一格的标签：这个人批准了或拒绝了这次调用。读不了的两行（`attempted` 重试、别的
 * `tool_confirmation` 形态）不贴标签 —— 一个贴错标签的裁决者比不贴更糟。
 */
function deciderText(row: AuditRow): string {
  if (row.action !== 'tool_confirmation') return ''
  if (row.outcome === 'approved') return t('keelbase.audit.approverTag')
  if (row.outcome === 'declined') return t('keelbase.audit.declinerTag')
  return ''
}

/**
 * The row's authorization basis, in whichever shape it arrives: this host sends the stored canonical
 * JSON as a string, and the type also allows an already-parsed object. A string that does not parse
 * is treated as no basis rather than as an empty one — the row still renders, and nothing is invented
 * for it.
 *
 * 这一行的授权依据，到的是哪种形状都接住：本宿主把存下的规范 JSON 当字符串发，类型也允许已解析的对象。
 * 解析不了的字符串当作**没有依据**、而不是空依据 —— 行照常渲染，也不替它编一个。
 */
function basisOf(row: AuditRow): AuthorizationBasis | null {
  const raw = row.authorization
  if (!raw) return null
  if (typeof raw !== 'string') return raw
  try {
    return JSON.parse(raw) as AuthorizationBasis
  } catch {
    return null
  }
}

/** The checks this row's gate recorded — empty when it recorded no basis. */
/** 这一行的闸门记下的检查 —— 没有记下依据时为空。 */
function checksOf(row: AuditRow) {
  return basisOf(row)?.checks ?? []
}

/**
 * A check's name in the reader's language. The vocabulary is a **closed set** (`keelbase.audit.check.*`):
 * a name outside it prints 「未登记的检查」 rather than the runtime's own word, because that word is an
 * internal identifier and this page must not be the place it reaches the reader (the verification CSV
 * calls this same function, so the file is closed with the screen).
 *
 * 一道检查的名字，用读者的语言。词表是**闭集**（`keelbase.audit.check.*`）：闭集之外的名字一律印「未登记
 * 的检查」，**不**回落到运行时自己的词 —— 那个词是内部标识符，本页不能成为它到达读者的地方（核对 CSV
 * 调用的是同一个函数，故文件与屏幕一起收口）。
 */
function checkText(name: string): string {
  const key = `keelbase.audit.check.${name}`
  return te(key) ? t(key) : t('keelbase.audit.checkUnregistered')
}

/**
 * The checks squeezed onto one line for the verification CSV: one "passed/failed + name" per check, and
 * 「not recorded」 when the row recorded none. It reads the same `checksOf` the expansion draws, so the
 * file cannot drift from the screen.
 *
 * 判定依据压成一行，给核对 CSV 用：每道检查一句「通过/未通过 + 名字」，行上没有依据时如实写「未记录」。
 * 这一段与展开里画的是同一份 `checksOf`，故文件不会与屏幕漂开。
 */
function checksTextOf(row: AuditRow): string {
  const checks = checksOf(row)
  if (!checks.length) return t('keelbase.audit.checksNotRecorded')
  return checks
    .map((c) => {
      const mark = c.ok ? t('keelbase.audit.checkPassed') : t('keelbase.audit.checkFailed')
      return `${mark} ${checkText(c.name)}${c.note ? ` (${c.note})` : ''}`
    })
    .join(' · ')
}

function actionText(action: string | null | undefined): string {
  const key = actionLabelKey(action)
  return key ? t(key) : (action || '—')
}

/** One word for what came of the row: the outcome's word, or the plain status when there is none. */
/** 给这一行的**结局**一个词：outcome 的词；没有时就给朴素的状态词。 */
function resultText(row: AuditRow): string {
  const key = outcomeLabelKey(row.outcome)
  if (key) return t(key)
  return row.isError ? t('keelbase.audit.statusError') : t('keelbase.audit.statusOk')
}

/** The row's outcome as a vocabulary word, falling back to the plain status for a non-tool row. */
/** 这一行的**结局**，按词表取值；非工具行回落到朴素的状态词。 */
function effectiveOutcome(row: AuditRow): string {
  if (outcomeLabelKey(row.outcome)) return row.outcome as string
  return row.isError ? 'failed' : 'executed'
}

/**
 * The tool in the reader's language. An unknown tool's **registered name is not printed** — a registered
 * name is an identifier inside one machine (`create_crm_customer`), and this face reads in business words
 * only, so it says it has no name for it. Printing the registered name is exactly the leak `YD-42`'s
 * reverse proof catches, and inventing a business word would be worse.
 *
 * 工具名，用读者的语言。**不认识的工具不印注册名** —— 注册名是一台机器里的标识符（`create_crm_customer`），
 * 而这一面只认业务词，所以它说「一个本控制台没有名字的工具」。原样印注册名，正是 `YD-42` 的反向可证要抓的
 * 那一种泄漏，而「编一个业务名」比泄漏更糟。
 */
function toolText(name: string | null | undefined): string {
  if (!name) return '—'
  const key = toolLabelKey(name)
  return key ? t(key) : t('keelbase.audit.toolUnnamed')
}

/** What this row did, in the reader's language: the tool if there is one, else the action. */
/** 这一行**做了什么**，用读者的语言：有工具就用工具，没有就用动作。 */
function whatText(row: AuditRow): string {
  return row.tool ? toolText(row.tool) : actionText(row.action)
}

/**
 * The fifth question's basis is the `authorization` **each row recorded**, read by `gateFromRow` — not
 * typed into this page, and not asked of the tool inventory: the inventory answers the gate **now**,
 * while an audit row is about **that one time**.
 *
 * 第五问（谁确认）的依据在**每一行自己记下的 `authorization`** 里，由 `gateFromRow` 读 —— 不在这页里
 * 写死，也不问工具清单：清单答的是**此刻**的闸，而一行审计说的是**当时**那一次。
 */

/**
 * The write record this row landed on, by **the same rule the object search uses** (`matchEffect`):
 * the runtime's `executionId` first, exactly; only a row written before that key existed falls back to
 * "same tool, within five seconds, exactly one candidate". Two writes of one tool seconds apart are then
 * told apart instead of both answering "not recorded", and the six answers cannot drift from the search
 * that matched the row.
 *
 * 这一行落在哪条写入记录上，用**与对象检索同一条规则**（`matchEffect`）：先按运行时的 `executionId`
 * 精确配；只有写在那根关联键之前的老行，才回落到「同工具、五秒内、恰好一个候选」。同一工具相隔几秒的
 * 两笔写因此分得开，而不是两行都答「未记录」；六问也不会与挑中这一行的检索判成两个答案。
 */
function recordOf(row: AuditRow): EffectRow | null {
  return matchEffect(row, viewEffects.value)
}

/**
 * Which record the call **was about** when it was held or refused — it shares `matchProposal` with the
 * export's object evidence (same tool, within five seconds, exactly one candidate), read from the
 * confirmation records: the ledger only says what was really written, a confirmation says what was
 * proposed. A confirmation carries no `executionId`, so this is the only road it has.
 *
 * Either end of the clock counts: the audit row written when the call was held is near the record's
 * `createdAt`, and the one written when it was decided is near its `decidedAt`.
 *
 * 这次调用**本来**落在哪条记录上，当它被扣下或被拒时 —— 与导出的对象证据共用 `matchProposal`
 * （同一工具、五秒之内、恰好一个候选），只是读的是确认记录：台账只记「真的写成了什么」，确认记录记
 * 「提议了什么」。确认记录没有 `executionId`，故这里只有这一条配法。
 *
 * 时间对哪一端都算：扣下那一刻写的审计行离确认记录的 `createdAt` 近，裁决那一刻写的离 `decidedAt` 近。
 */
function proposalOf(row: AuditRow): ConfirmationItem | null {
  return matchProposal(row, viewProposals.value)
}

/**
 * The object of that proposal, in the two parts the third question asks for: the record **type** (looked
 * up from the tool's own declaration, see `recordNames`) and the key (the `id` among the proposed
 * arguments). A proposal whose arguments carry no id (a create — the row did not exist yet) has no object
 * to name, so it returns `null` and the cell keeps saying 「未记录」 — which is what was true then.
 *
 * 那次提议的对象，按第三问要的两样给出：记录**类型**（从工具自己的声明查，见 `recordNames`）与主键
 * （提议参数里的 `id`）。参数里没有 id 的提议（新建类，行当时还不存在）就说不出对象，回 `null`，这一格
 * 照旧说「未记录」—— 那才是当时的事实。
 */
function proposalArgumentOf(row: AuditRow): { resultType: string; resultId: number | string } | null {
  const proposal = proposalOf(row)
  const id = proposal?.arguments?.id
  if (!proposal || id === null || id === undefined) return null
  return { resultType: toolResultType(proposal.toolName), resultId: id as number | string }
}

/** Whether that record is still there — read off the ledger row, never re-derived. */
/** 那条记录**还在不在** —— 按台账行读，绝不自己重算。 */
function recordState(e: EffectRow): string {
  if (!e.targetExists) return t('keelbase.effects.stateGone')
  if (e.targetSoftDeleted) return t('keelbase.effects.stateDeleted')
  return t('keelbase.effects.statePresent')
}

/** The host's own answer for what that record is called, asked when the row was opened. Masked where drawn. */
/** 宿主自己答的「这条记录叫什么」，行被摊开时问的。画出来时掩码。 */
function hostNowNameOf(e: EffectRow | null): string {
  if (!e) return ''
  return recordNames.value[`${e.resultType ?? ''}#${e.resultId}`] || e.targetTitle || ''
}

/**
 * The same answer for a held or refused call's object — no ledger row, so nothing else could name it.
 *
 * 被扣下或被拒那次的对象，同样问宿主 —— 它没有台账行，别处没有名字可拿。
 */
function proposalNameOf(ref: { resultType: string; resultId: number | string } | null): string {
  if (!ref) return ''
  return recordNames.value[`${ref.resultType ?? ''}#${ref.resultId}`] || ''
}

/**
 * ③ which business object, for the table column: **business name plus business key**. The runtime's own
 * type name does not appear on the reader's face; a type this console does not know says so rather than
 * printing the table name.
 *
 * ③ 哪个业务对象，给表格那一列。**业务名 + 业务主键**：运行时的类型名（`crm_customer` 这类）不出现在
 * 读者这一面，控制台不认识的类型说「未登记」而不是把表名印出来。
 */
function objectOf(row: AuditRow): string {
  const e = recordOf(row)
  const proposal = e ? null : proposalArgumentOf(row)
  return objectLine({
    effect: e,
    proposal,
    recorded: recordedObjectOf(row, e, proposal),
    hostNowName: hostNowNameOf(e),
    proposalName: proposalNameOf(proposal),
    mask: maskTitle,
    t,
    te,
  }).text
}

/**
 * The object key a person can carry to another page: `resultType#resultId`, the pairing the other page
 * matches on. Never the text shown — that is masked and translated. Empty when either half is missing,
 * so the button is simply absent rather than copying something meaningless.
 *
 * 能被人带到另一个页面的对象键：`resultType#resultId`，另一页用来配对的那两个值。绝不复制屏幕文本 ——
 * 它被掩码、被翻译过。任一半缺失时为空，于是按钮直接不出现，而不是复制一个没有意义的东西。
 */
function objectKeyOf(row: AuditRow): string {
  return objectKeyText(
    objectRefOf(row, {
      effects: scanEffects.value,
      proposals: scanProposals.value,
      resultTypeOf: toolResultType,
    }),
  )
}

async function copyObjectKey(row: AuditRow): Promise<void> {
  const key = objectKeyOf(row)
  if (!key) return
  try {
    await navigator.clipboard.writeText(key)
    ElMessage.success(t('keelbase.audit.copiedObjectKey', { key }))
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : String(error))
  }
}

/**
 * Which record a **gate-blocked** call was about when it has neither a ledger row nor a proposal — the key
 * the runtime wrote at the end of that audit row's own sentence (see `recordedObjectIn`), with the kind
 * taken from the tool's own declaration. An action that has **no tool** at all (an MCP connect test)
 * writes a **typed** key instead (` · object MCP connection #12`), and its kind comes from the sentence
 * (see `recordedTypedObject`); that road is read first.
 *
 * The table column and the expanded six answers **both take it from here**: one audit row must answer its
 * third question one way. Composing it twice at the two call sites is exactly how they came to disagree
 * (measured on a real stack, 2026-11-08: the column read 「未记录」 while the expansion read 「项目 · #1」).
 *
 * 被**闸门拦下**的调用既没有台账行、也没有提议时，它本来落在哪条记录上 —— 读运行时写在那条审计行
 * 句末的键（见 `recordedObjectIn`），种类按工具自己的声明查。**根本没有工具**的动作（一次 MCP 连通测试）
 * 写的是**带类型**的键（` · object MCP connection #12`），种类就在句子里（见 `recordedTypedObject`）；
 * 这条路先读。
 *
 * 表格那一列与展开的六问**都从这里取**：同一条审计行的第三问只该有一个答案。两处各拼一份，正是它们
 * 会给出两个答案的方式（2026-11-08 走查实测：列上说「未记录」、展开说「项目 · #1」）。
 */
function recordedObjectOf(
  row: AuditRow,
  effect: EffectRow | null,
  proposal: { resultType: string; resultId: number | string } | null,
): { resultType: string; resultId: number | string } | null {
  // An action with no tool (an MCP connect test) writes the **typed** key, its kind in the sentence —
  // `row.tool` is not needed for it.
  // 没有工具的动作（一次 MCP 连通测试）在句末写的是**带类型**的键，种类就在句子里 —— 不需要 `row.tool`。
  if (!effect && !proposal) {
    const typed = recordedTypedObject(row)
    if (typed) return typed
  }
  const recordedId = effect || proposal ? null : recordedObjectIn(row)
  return recordedId === null || !row.tool
    ? null
    : { resultType: toolResultType(row.tool), resultId: recordedId }
}

/**
 * All six answers for one operation. `YD-42`'s criterion is exactly these six cells: answerable, and in
 * business words only.
 *
 * 六问的**全部答案**，一行操作一份。`YD-42` 的判据就是这六格：答得出、且只用业务词。
 */
function sixOf(row: AuditRow, forExport = false) {
  const e = recordOf(row)
  const proposal = e ? null : proposalArgumentOf(row)
  // The same value the table column takes (see `recordedObjectOf`), so one row cannot answer its third
  // question two ways.
  // 与表格那一列同一份（见 `recordedObjectOf`），故同一行的第三问不会两处两个答案。
  const recorded = recordedObjectOf(row, e, proposal)
  // The fifth question's **person** comes only from this operation's own evidence chain: the same
  // `executionId` first (contract v6's correlation key), then — for rows written before that key — same
  // tool, within five seconds, exactly one decision row (see `approverOf`). This page holds only the
  // rows it has loaded; no match falls back to "this row does not record who". The matched row's id is
  // handed in too, so the cell can say which row the answer came from.
  // 第五问的**人**只来自这次操作自己的证据链：先按同一个 `executionId`（契约 v6 的关联键），早于这根键
  // 写下的行才按「同会话、同工具、五秒内、恰好一行裁决」配（见 `approverOf`）。这一页只拿得到已载入的
  // 那些行；配不上就回落到「这一行没有记下」。配到的那一行 id 也交进去，这一格才能写明答案取自哪一行。
  const approver = approverOf(row, viewRows.value)
  // Whether each window in hand actually reaches this row's moment — the one fact an empty cell needs
  // before it may speak about the world (Q-10). A row still waiting on the two reads says so by tense.
  // 手上每一窗是否真的翻到了这一行的时刻 —— 空格子在对世界下判断之前唯一需要的那件事（Q-10）。
  // 还在等那两次读取的行，用现在进行时说。
  const outsideEffectWindow = !e && !windowCovers({
    rowAt: row.createdAt,
    firstInWindow: windowFloor(viewEffects.value),
    exhaustive: effectWindowExhaustive.value,
  })
  const outsideProposalWindow = !proposal && !windowCovers({
    rowAt: row.createdAt,
    firstInWindow: windowFloor(viewProposals.value),
    exhaustive: proposalWindowExhaustive.value,
  })
  const confirming = !windowsReady.value && !queryRan.value
  return composeSix({
    row,
    // The **name**, not the display fallback: an unnamed id must reach the six-question cell as "name
    // not recorded", never as a bare number standing in for a person.
    // 交进去的是**名字**、不是展示回落：配不出名字的 id 到六问那一格时必须是「姓名未记录」，不能让
    // 一串数字冒充一个人。
    callerName: resolvedName(row.userId),
    callerId: row.userId ? String(row.userId) : '',
    // The file never carries a person's internal id: the account is dropped, the wording stays.
    // 文件里永远不带人的内部 id：丢掉账号，保留措辞。
    showAccount: !forExport,
    effect: e,
    proposal,
    recorded,
    approverName: approver ? names.value[String(approver.userId)] ?? '' : '',
    approverRowId: approver ? approver.id : null,
    hostNowName: hostNowNameOf(e),
    proposalName: proposalNameOf(proposal),
    recordState: e ? recordState(e) : '',
    mask: maskTitle,
    resultWord: resultText(row),
    resultMeaning: meaningText(row),
    toolKind: toolEffect(row.tool ? inventory.value[row.tool] : null),
    outsideEffectWindow,
    outsideProposalWindow,
    confirming,
    t,
    te,
  })
}

/**
 * What the outcome means, in one line — the part a single word cannot carry. `executed` is split by what
 * the tool itself declares (§ `toolEffect`): a query did not put a write into the system, and saying it
 * did is the one reading this page must not give an auditor.
 *
 * 这个结局**意味着什么**，一句话 —— 一个词载不动的那部分。`executed` 按工具**自己声明的性质**分句
 * （见 `toolEffect`）：一次查询并没有把一次写放进系统，而说它放了，正是这一页最不该给审计人员的读法。
 */
function meaningText(row: AuditRow): string {
  const outcome = effectiveOutcome(row)
  if (outcome === 'executed') {
    return t(executedMeaningKey(toolEffect(row.tool ? inventory.value[row.tool] : null)))
  }
  const key = outcomeMeaningKey(outcome)
  return key ? t(key) : ''
}

/**
 * A summary of **this page**, said as such. The window is all this face gives — there is no total
 * behind it to divide by — so it is drawn as a description of what is on screen rather than as a
 * statistic, which would be a claim the runtime cannot back.
 *
 * **本页**的概览，并**如实这么说**。这条面给的就是一个窗口 —— 它背后没有总数可供去除 —— 故这一段画的是
 * **屏幕上这些行**的描述，而不是一个统计量：后者是运行时**撑不住**的主张。
 */
const overview = computed(() => {
  const counts = new Map<string, number>()
  for (const row of displayRows.value) {
    const key = effectiveOutcome(row)
    counts.set(key, (counts.get(key) ?? 0) + 1)
  }
  const parts = OVERVIEW_ORDER.filter((o) => counts.has(o)).map(
    (o) => `${t(`keelbase.vocab.outcome.${o}`)} ${counts.get(o)}`,
  )
  const tools = new Set(displayRows.value.map((r) => r.tool).filter(Boolean)).size
  const callers = new Set(displayRows.value.map((r) => r.userId).filter(Boolean)).size
  const head = t('keelbase.audit.overviewRows', { n: displayRows.value.length })
  const scope = t('keelbase.audit.overviewScope', { tools, callers })
  return `${head}${parts.length ? '：' + parts.join(' · ') : ''} ｜ ${scope}`
})

function short(v: string | null | undefined): string {
  return (v || '—').slice(0, 10)
}

/** 这份声明**真的问过**哪些源 —— 是「问过谁」，不是「系统里有什么」，故照运行时的答复画。 */
/** The sources this statement **actually consulted** — "what was asked", not "what exists". */
const coverageSourceText = computed(() =>
  (coverage.value?.sources ?? [])
    .map((s) => `${s.id}=${s.state}${s.rows === null || s.rows === undefined ? '' : `(${s.rows})`}`)
    .join(' · '),
)

/** 缺口的严重度用读者的语言；不在词表里的原样显示 —— 前端没跟上不能让一个等级变成空白。 */
/** Severity in the reader's language; one outside the vocabulary is shown as itself, never blanked. */
function severityText(severity: string): string {
  const key = `keelbase.coverage.severity_${severity}`
  return te(key) ? t(key) : severity
}

/** 缺口的严重度，用屏幕上读得懂的那种标签颜色。 */
/** A gap's severity, in the tag colour that reads as the same thing on screen. */
function gapTagType(severity: string): 'danger' | 'warning' | 'info' {
  if (severity === 'high') return 'danger'
  if (severity === 'medium') return 'warning'
  return 'info'
}

/**
 * Reads audit rows from the window's start, walking `scanPageRequests`' plan: its per-page `limit`s add
 * up to the configured cap, and every answer is trimmed by `absorbChunk`, so the total cannot cross it
 * even if the read face ignores `limit`. `complete=false` means the **bound was hit**: older rows in the
 * range were not read, and the page has to say so — an unspoken bound turns "no rows" into "nothing
 * happened".
 *
 * The range's end and the business object go to the read face too: a runtime that applies them answers
 * an already narrowed list, and one that does not (an older runtime, or an application produced by the
 * generator) ignores the two parameters while the page's own narrowing still decides — so the answer is
 * the same under either, and only the number of rows scanned differs.
 *
 * 从窗口起点往后读审计行，按 `scanPageRequests` 的计划取页：每页 `limit` 之和恰等于配置的上限，且每份
 * 答复都经 `absorbChunk` 裁剪，故累计不越界 —— 读面无视 `limit` 时也一样。`complete=false` 表示**到了
 * 上界**：区间里更早的行没读到，页面必须把这件事说出来 —— 一句不说的上界会让「没有行」读成「没有这件事」。
 *
 * 区间的终点与业务对象一并发给读面：会施加它们的运行时回一份已经收窄的列表，不施加的（旧运行时、
 * 生成器产出的应用）忽略这两个参数、页面自己的收窄照旧决定结果 —— 故两种运行时下答案一致，差别只在
 * 扫回来的行数。
 */
async function scanAudit(
  sinceIso: string | undefined,
  untilIso?: string,
  object?: { type: string; id: string },
) {
  let all: AuditRow[] = []
  for (const page of scanPageRequests(auditScanCap.rows)) {
    const chunk = await auditApi.logs({
      since: sinceIso,
      until: untilIso,
      objectType: object?.type || undefined,
      objectId: object?.id || undefined,
      limit: page.limit,
      offset: page.offset,
    })
    all = absorbChunk(all, chunk, auditScanCap.rows)
    if (chunk.length < page.limit) return { rows: all, complete: true }
  }
  return { rows: all, complete: false }
}

/**
 * The ledger walks back from the **newest** page (`/ai/tool-effects` is oldest-first, so the last page
 * is taken), at most `LEDGER_PAGES` pages, and stops once a row older than the window's start is seen.
 * The rows are joined in time order, the order that face itself uses.
 *
 * 台账从**最新**一页往回走（`/ai/tool-effects` 是最旧在前，故取末页），最多 `LEDGER_PAGES` 页；走到
 * 比窗口起点更早的一行就停。扫到的行按时间升序拼好，与那条面自己的次序一致。
 */
async function scanLedger(from: Date | null) {
  const head = await effectApi.list(1, 1)
  const last = Math.max(1, Math.ceil(head.total / LEDGER_PAGE))
  const items: EffectRow[] = []
  for (let step = 0; step < LEDGER_PAGES; step += 1) {
    const page = last - step
    if (page < 1) return { items, complete: true }
    const chunk = await effectApi.list(page, LEDGER_PAGE)
    items.unshift(...chunk.items)
    const oldest = instantOf(chunk.items[0]?.createdAt)
    if (from && oldest !== null && oldest <= from.getTime()) return { items, complete: true }
  }
  return { items, complete: last - LEDGER_PAGES < 1 }
}

/**
 * Asks the read face two parameters it either applies or ignores. A kind that cannot exist paired with a
 * window that ends in 1970: any row coming back can only mean that parameter was not applied. An empty
 * answer proves nothing (the chain may simply be empty), so it is recorded as "no evidence".
 *
 * A failed probe changes nothing about the page: nothing proven means nothing said — a guessed criterion
 * is never printed as a warning.
 *
 * 问读面两个它要么施加、要么忽略的参数。不可能存在的种类词配 1970 年结束的区间：任何一行命中都只可能
 * 是那个参数没有被施加。答空什么都不证明（链可能本来就是空的），故只记「没有证据」。
 *
 * 探针失败不改变页面的任何功能：没证明就不说，绝不用猜的判据把一句警告印上去。
 */
async function probeReadFace() {
  const [objectAnswer, untilAnswer, sinceAnswer] = await Promise.allSettled([
    auditApi.logs({ objectType: readFaceProbeKind(String(Date.now())), objectId: '0', limit: 1 }),
    auditApi.logs({ until: READ_FACE_PROBE_UNTIL, limit: 1 }),
    auditApi.logs({ since: READ_FACE_PROBE_SINCE, limit: 1 }),
  ])
  readFaceLimits.value = readFaceLimitsOf({
    objectRows: objectAnswer.status === 'fulfilled' ? objectAnswer.value.length : null,
    untilRows: untilAnswer.status === 'fulfilled' ? untilAnswer.value.length : null,
    sinceRows: sinceAnswer.status === 'fulfilled' ? sinceAnswer.value.length : null,
  })
}

/**
 * The whole-file notes both exports carry: each filter the read face did not apply, said in turn. An empty
 * array when there is nothing to say — on a face that applies the filters the export is unchanged, character
 * for character.
 *
 * 两份导出都带上的整份说明：读面没有施加的筛选，逐条写出来。没有可写的时候返回空数组 —— 导出在会施加
 * 筛选的读面上一个字符都不变。
 */
function readFaceNoteLines(): string[] {
  const limits = readFaceLimits.value
  if (!hasReadFaceLimits(limits)) return []
  const lines: string[] = []
  if (limits?.objectFilterIgnored) lines.push(t('keelbase.audit.readFaceNoObject'))
  if (limits?.untilIgnored) lines.push(t('keelbase.audit.readFaceNoUntil'))
  if (limits?.sinceIgnored) lines.push(t('keelbase.audit.readFaceNoSince'))
  return lines
}

/**
 * The range this search used, both ends written out (a missing end reads `—`).
 *
 * 这次检索的区间，两头都写出来（没给的那一头是 `—`）。
 */
function rangeText(): string {
  return `${zonedTime(since.value?.toISOString())} → ${zonedTime(until.value?.toISOString())}`
}

/**
 * Back to the plain list. A search result holds only for **the conditions it ran under**: change one, or
 * press 「clear search」/「filter」/「refresh」, and the matched set is stale — so it goes back to the list.
 *
 * 回到普通列表。检索结果只对**那一组条件**成立：条件一改、或者读者按了「清空检索」/「筛选」/「刷新」，
 * 那份命中就过期了，故一律回到列表。
 */
function clearQueryResults() {
  queryRan.value = false
  queryFailed.value = false
  queryRows.value = []
  queryTruncated.value = false
  queryScanBound.value = false
  readFaceIgnored.value = false
  scanAuditRows.value = []
  scanEffects.value = []
  scanProposals.value = []
  exportError.value = ''
}

/**
 * Runs one search: read the three evidence windows, then pick rows by "object + range". The object's
 * three roads are the page's own evidence chain (ledger → confirmation record → the key at the end of
 * the row), all of it done in one place by `objectRefOf`.
 *
 * With neither an object nor an end of the range filled in, this "search" is just the list under the
 * current caller / start / status filters — so it returns to the plain list instead of dressing an
 * empty condition up as a search.
 *
 * 跑一次检索：读三窗证据 → 按「对象 + 区间」挑行。对象的三条来路与页面同一条证据链（台账 → 确认记录 →
 * 行末的键），全部由 `objectRefOf` 在一个地方做。
 *
 * 对象与终点都没填时，这次「检索」就是把列表按当前的调用方/起点/状态筛一遍，故回到普通列表，而不是
 * 用一个空条件装成一次检索。
 */
async function runQuery() {
  queryRunning.value = true
  exportError.value = ''
  queryFailed.value = false
  try {
    const wantedType = objectQuery.resultType || ''
    const wantedKey = String(objectQuery.resultId || '').trim().replace(/^#/, '')
    if (!wantedType && !wantedKey && !until.value) {
      reload()
      return
    }
    // Both halves of an object filter go to the read face together; sending only one would be a 400
    // on a runtime that applies them, and the page only ever asks with both. The type half is the
    // **kind word** for a kind that only the row's own sentence can name (`MCP connection`): the
    // runtime resolves the pair through the ledger first and, when that answers nothing, matches the
    // pair against the typed key at the end of a sentence, word for word. A ledger kind goes as its
    // result type, which is what the ledger is keyed by.
    // 对象过滤的两半一起发给读面；只发一半在会施加它的运行时上是 400，而页面从来只用两半一起问。类型那一半
    // 对**只由行末句子点名**的种类发**种类词**（`MCP connection`）：运行时先把这一对经台账解析，台账什么都没
    // 答时再把它与句末带类型的键**逐字**对上。台账认识的种类照旧发它的结果类型 —— 那才是台账的键。
    const serverType = OBJECT_KEY_KINDS[wantedType] || wantedType
    const objectForServer =
      wantedType && wantedKey ? { type: serverType, id: wantedKey } : undefined
    const sinceIso = since.value ? since.value.toISOString() : undefined
    const untilIso = until.value ? until.value.toISOString() : undefined
    let audit = await scanAudit(sinceIso, untilIso, objectForServer)
    // Evidence comes from the **first** answer only: that is the one asked for with the filters. The
    // by-range rescan below is this page deliberately widening the ask, and counting it as "the read
    // face ignored the filters" would be a false statement.
    //
    // 取证只用**第一次**扫回来的那份：它才是带着筛选问出去的答复。下面按区间重扫的那一次是页面自己
    // 有意放宽的，把它算成「读面忽略了筛选」会是一句假话。
    const firstAnswer = audit.rows
    // The read face's object filter goes through the **ledger** alone. When the ledger has no such pair
    // it answers empty — but the row may still exist: an action with no tool (an MCP connect test)
    // writes no ledger row and names its object in the typed key at the end of its sentence. So an
    // empty answer is scanned again by range, and the local evidence chain below picks from it; a
    // ledger hit never gets here, so "the ledger wins" still holds.
    //
    // 读面的对象筛选只走**台账**。台账里没有这一对时它答空 —— 但这一行可能仍在：没有工具的动作（一次
    // MCP 连通测试）不写台账，它在句末的带类型键里说得出自己是哪条对象。故空答案按区间重扫一次，由下面
    // 本地那条证据链再挑；台账命中时这一步不发生，台账优先的语义不变。
    if (objectForServer && audit.rows.length === 0) {
      audit = await scanAudit(sinceIso, untilIso, undefined)
    }
    const ledger = await scanLedger(since.value)
    let proposals: ConfirmationItem[] = []
    try {
      proposals = (await confirmationApi.listAll(1, PROPOSAL_LIMIT)).items
    } catch {
      proposals = []
    }
    scanAuditRows.value = audit.rows
    scanEffects.value = ledger.items
    scanProposals.value = proposals
    const wanted = {
      resultType: objectQuery.resultType || '',
      resultId: String(objectQuery.resultId || '').trim().replace(/^#/, ''),
    }
    const picked = selectRows(audit.rows, {
      object: wanted.resultType || wanted.resultId ? wanted : null,
      since: since.value,
      until: until.value,
      effects: ledger.items,
      proposals,
      resultTypeOf: toolResultType,
    })
    queryRows.value = picked.map((entry) => entry.row)
    queryScanBound.value = !audit.complete
    queryTruncated.value = !audit.complete || !ledger.complete || proposals.length >= PROPOSAL_LIMIT
    // The object is evidence only when it was **actually sent** (both halves); a kind-only or key-only
    // search sends no object filter at all, and calling those rows "the read face ignored the object"
    // would be a false statement. Compare by the **console's own type**, not the kind word sent to the
    // read face: a typed key at the end of a sentence is `MCP connection` to the runtime and `ai1_mcp`
    // here, and comparing against the word would mark every row as "the read face ignored the filter".
    //
    // 只有**真的把对象发出去过**（类型 + 主键两半都有）才拿它取证；只给种类或只给主键时页面从不发对象
    // 筛选，把那时的行说成「读面忽略了对象」会是一句假话。判等按**控制台自己的类型**，不按发给读面的
    // 种类词：句末带类型的键在运行时那边叫 `MCP connection`、在这边叫 `ai1_mcp`，拿种类词去比会把每一行
    // 都误判成「读面忽略了筛选」。
    readFaceIgnored.value = readFaceIgnoredFilters(firstAnswer, {
      object: objectForServer ? wanted : null,
      since: since.value,
      until: until.value,
      effects: ledger.items,
      proposals,
      resultTypeOf: toolResultType,
    })
    queryRan.value = true
  } catch (e) {
    queryRows.value = []
    queryTruncated.value = false
    queryScanBound.value = false
    readFaceIgnored.value = false
    queryRan.value = true
    queryFailed.value = true
    exportError.value = runtimeErrorMessage(e, t('keelbase.common.loadFailed'))
  } finally {
    queryRunning.value = false
  }
}

/**
 * The bound statement that rides in an export. When the 1000-row bound was hit it says "this file holds only
 * what the scan read within its bound"; when it was not, it is an empty string (the file gains nothing). Both
 * buttons take it from here, so the two exports cannot drift apart.
 *
 * 导出件里那一行上界声明。扫到 1000 行上界时给一句「这份只含上限内读到的行」，没触到时给空串（文件一个字
 * 都不多）；两个按钮共用它，故两份导出的说法不会分叉。
 */
// The sentence names the cap, and the cap is a build-time setting; passing it keeps the file from
// claiming 1000 when the scan was configured to 200 or 1200.
// 这句话点名上限，而上限是构建期设置；把实际值传进去，文件才不会在 200 / 1200 档仍声称 1000。
function scanBoundNote(): string {
  return queryScanBound.value ? t('keelbase.audit.exportScanBound', { n: auditScanCap.rows }) : ''
}

/**
 * The export's read-face note — the same sentence the page shows, from the same key, and only with evidence.
 * `readFaceIgnored` is set solely from the first answer's rows (`readFaceIgnoredFilters`); an empty chain, a
 * failed request or a search that never ran leaves it false, so the file gains no line it did not earn.
 * It comes **before** the bound note: it says why these rows are the console's own narrowing, which is the
 * premise the bound note then limits.
 *
 * 导出里的读面注记 —— 与页面同一句话、同一个词条，且只在有证据时写。`readFaceIgnored` 只由第一次答复
 * 的行决定（`readFaceIgnoredFilters`）；空链、请求失败、没跑过检索都保持 false，文件不会多出赚不来的行。
 * 它排在扫描上限注记**之前**：先说明这些行为什么是控制台自己挑的，上限注记再限定这次挑拣读到多远。
 *
 * 部署级的两句（`readFaceNoteLines`，探针证明的那两条）排在这句之前，合成同一行 `#` 注记：说明行只
 * 放在表头之前这一处，下游（`splitCsvNotes`）不必在数据行之后另找注记。
 */
function readFaceNote(): string {
  const search = readFaceIgnored.value ? t('keelbase.audit.readFaceUnfiltered') : ''
  return [...readFaceNoteLines(), search].filter(Boolean).join(' ')
}

/**
 * Exports the six answers as CSV. The six columns are the six cells this page renders — the **same**
 * `sixOf` composes them, in the export shape: the "who" cell keeps its wording (a name, or "name not
 * recorded") but drops the account, so the file never carries a person's internal id. A cell carrying an
 * internal name refuses the whole export (`csvText` throws `CsvLeak`), and the error names **which
 * question** without echoing the name.
 *
 * 导出六问 CSV。六列就是本页渲染的那六格 —— 用的是**同一个** `sixOf`，取导出形态：「谁」那一格保留
 * 措辞（名字或「姓名未记录」）但丢掉账号，故文件里永远不带人的内部 id。任何一格带内部名时整份拒绝
 * （`csvText` 抛 `CsvLeak`），错误里只说**是哪一问**，不回显那串名字。
 */
async function exportSix() {
  exportError.value = ''
  try {
    const labels = CSV_QUESTION_KEYS.map((key) => t(`keelbase.sixQ.${key}`))
    const callers = await resolveCallerNames(queryRows.value.map((row) => row.userId))
    names.value = { ...names.value, ...callers }
    const refs = queryRows.value
      .map((row) =>
        objectRefOf(row, {
          effects: scanEffects.value,
          proposals: scanProposals.value,
          resultTypeOf: toolResultType,
        }),
      )
      .filter((ref): ref is { resultType: string; resultId: number | string } => Boolean(ref))
    const named = await resolveRecordNames(refs.map((ref) => ({ type: ref.resultType, id: ref.resultId })))
    // Kept in the lookup, not just on screen: a later replay of an open row must not ask again for a
    // reference this batch already answered.
    // 记进查询本身、不只放到屏幕上：之后重放某行时，这批已经答过的引用不该再问一次。
    recordNameLookup.merge(Object.fromEntries(named))
    // The six answers pair by the windows this search scanned (ledger, confirmation records, and the
    // audit rows the approver is paired from); they are put back afterwards (all synchronous, so no
    // render can observe the half state).
    // 六问按这次检索扫到的那几窗配（台账、确认记录，以及配批准人用的审计行）；配完换回列表自己那一小窗
    // （同步区间内，不会被渲染读到半态）。
    const prior = { rows: rows.value, effects: effects.value, proposals: proposals.value }
    rows.value = scanAuditRows.value
    effects.value = scanEffects.value
    proposals.value = scanProposals.value
    let answerRows: Array<{ answers: ReturnType<typeof sixOf> }>
    try {
      answerRows = queryRows.value.map((row) => ({ answers: sixOf(row, true) }))
    } finally {
      rows.value = prior.rows
      effects.value = prior.effects
      proposals.value = prior.proposals
    }
    downloadCsv(csvFilename(), withCsvNotes(csvText(answerRows, labels), [readFaceNote(), scanBoundNote()]))
  } catch (e) {
    exportError.value =
      e instanceof CsvLeak
        ? t('keelbase.audit.exportRefused', { column: t(`keelbase.sixQ.${e.column}`) })
        : runtimeErrorMessage(e, t('keelbase.common.loadFailed'))
  }
}

/** 核对 CSV 某一列在读者语言里的名字（六问之外的列也各有一格）。 */
/** One verification CSV column's name in the reader's language (the columns outside the six have theirs too). */
function exportColumnLabel(column: string): string {
  if (column === 'id') return t('keelbase.audit.colId')
  if (column === 'checks') return t('keelbase.audit.colChecks')
  return t(`keelbase.sixQ.${column}`)
}

/**
 * Exports the **verification CSV**: id + the six answers + the checks. It is a **second** export; the
 * original six-column business CSV stays exactly as it is — that one is U1's acceptance reading, so no
 * column is added to it. The id is the audit row's `id`, so a line matches back to the chain; the checks
 * are the ones that row recorded, and a row with none says 「not recorded」.
 *
 * The six answers are still composed by `sixOf` (the same one the screen draws, in its export shape:
 * the "who" cell drops the account, so no person's internal id reaches the file); a cell carrying an
 * internal name refuses the whole file, and the error names the column only.
 *
 * 导出**核对 CSV**：编号 + 六问 + 判定依据。它是**另一份**导出，原六列业务 CSV 原样保留 —— 那一份是
 * U1 的验收口径，故不往里加列。编号取审计行的 `id`，读者拿回去能直接对回链上的行号；判定依据取这一行
 * 自己记下的检查，没有就写「未记录」。
 *
 * 六问仍由 `sixOf` 组合（与屏幕同一份，取导出形态：「谁」那一格丢掉账号，故文件里没有人的内部 id），
 * 任何一格带内部名时整份拒绝，错误只说哪一列。
 */
async function exportCheck() {
  exportError.value = ''
  try {
    const labels = CHECK_COLUMN_KEYS.map((key) => exportColumnLabel(key))
    const callers = await resolveCallerNames(queryRows.value.map((row) => row.userId))
    names.value = { ...names.value, ...callers }
    const refs = queryRows.value
      .map((row) =>
        objectRefOf(row, {
          effects: scanEffects.value,
          proposals: scanProposals.value,
          resultTypeOf: toolResultType,
        }),
      )
      .filter((ref): ref is { resultType: string; resultId: number | string } => Boolean(ref))
    const named = await resolveRecordNames(refs.map((ref) => ({ type: ref.resultType, id: ref.resultId })))
    recordNameLookup.merge(Object.fromEntries(named))
    // Same as `exportSix`: the six answers pair by the windows this search scanned, then the list's own
    // small windows are put back.
    // 与 `exportSix` 同一条做法：六问按这次检索扫到的那几窗配，配完换回列表自己那一小窗。
    const prior = { rows: rows.value, effects: effects.value, proposals: proposals.value }
    rows.value = scanAuditRows.value
    effects.value = scanEffects.value
    proposals.value = scanProposals.value
    let entryRows: Array<{ id: number | string; answers: ReturnType<typeof sixOf>; checks: string }>
    try {
      entryRows = queryRows.value.map((row) => ({ id: row.id, answers: sixOf(row, true), checks: checksTextOf(row) }))
    } finally {
      rows.value = prior.rows
      effects.value = prior.effects
      proposals.value = prior.proposals
    }
    // The note before the header gains one more sentence: the six columns both exports share ask
    // nothing about a tenant, and no row in the file carries one. It is metadata, not a data row — the
    // file is still one line per operation. The read-face and bound statements keep their own lines
    // ahead of it, in the order they already had.
    //
    // 表头前那行说明再加一句：两份导出共用的六列都不问租户，文件里也没有哪一行带着租户。它是**元数据**、
    // 不是数据行 —— 文件仍是一行一次操作。读面与上限那两条说明仍按原有次序各占一行、排在它之前。
    const exportNotes = [t('keelbase.audit.exportNote'), t('keelbase.audit.exportTenantNote')].join(' ')
    downloadCsv(
      checkCsvFilename(),
      withCsvNotes(checkCsvText(entryRows, labels, exportNotes), [
        readFaceNote(),
        scanBoundNote(),
      ]),
    )
  } catch (e) {
    exportError.value =
      e instanceof CsvLeak
        ? t('keelbase.audit.exportRefused', { column: exportColumnLabel(e.column) })
        : runtimeErrorMessage(e, t('keelbase.common.loadFailed'))
  }
}

/**
 * Saves the file. It is prefixed with a BOM: without it Excel reads a UTF-8 CSV as mojibake, and these
 * columns are business words in Chinese.
 *
 * 存成文件。前置一个 BOM：Excel 读 UTF-8 的 CSV 时不带它会把中文读成乱码，而这一列里全是中文的业务词。
 */
function downloadCsv(filename: string, text: string) {
  const url = URL.createObjectURL(new Blob([String.fromCharCode(0xfeff) + text], { type: 'text/csv;charset=utf-8' }))
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}

/**
 * Read the registry's statement over the same window the rows are read over. It is kept out of
 * `loadRows` on purpose: a failure here must not take the rows down with it, and it must not pass
 * silently either — the card turns into an explicit warning.
 *
 * 按与行**同一个时间窗**读登记表的声明。它刻意不放进 `loadRows`：这里失败不能连累那些行，也不能
 * **无声**过去 —— 卡片会变成一条明确的警告。
 */
async function loadCoverage() {
  try {
    coverage.value = await coverageApi.read({ since: since.value ? since.value.toISOString() : undefined })
  } catch {
    coverage.value = null
  } finally {
    coverageLoaded.value = true
  }
}

async function loadVerify() {
  verifyLoading.value = true
  verifyError.value = ''
  try {
    verify.value = await auditApi.verify()
  } catch (e) {
    verify.value = null
    verifyError.value = runtimeErrorMessage(e, t('keelbase.common.loadFailed'))
  } finally {
    verifyLoading.value = false
  }
}

async function loadRows() {
  rowsLoading.value = true
  rowsError.value = ''
  // A new window is a new set of rows: an open row from the old one is not open here.
  // 新的一窗就是另一批行：旧窗口里摊开的行在这里并没有摊开。
  recordNameLookup.reset()
  // Two windows are read after the rows are drawn; until they land, "nothing is recorded" is not a fact.
  // 行画完之后才读那两窗；它们落地之前，「没有记录」不是一个事实。
  windowsReady.value = false
  try {
    const data = await auditApi.logs({
      userId: query.userId || undefined,
      isError: query.isError || undefined,
      since: since.value ? since.value.toISOString() : undefined,
      limit: LIMIT,
      offset: offset.value,
    })
    rows.value = data
    // A full window means there may be more; a short one means this is the end of it.
    // 窗口满了就**可能**还有；不满就说明这里是它的尽头。
    hasMore.value = data.length === LIMIT
    // Names are an enrichment: the rows are already rendered, and an id stands in until the host's
    // directory answers. The lookup never rejects, so a failure here leaves the ids in place.
    // 姓名是**补上去的**：行已经渲染，在宿主的名录答复之前由 id 顶着。那次查询从不 reject，故它失败时
    // 留下的就是那些 id。
    const resolved = await resolveCallerNames(data.map((r) => r.userId))
    names.value = { ...names.value, ...resolved }
    // The inventory is read once and kept: it answers the same for every window, and it is what turns a
    // tool's registered name into something a business reader can act on.
    // 清单只读一次并留着：它对每个窗口都一样，而它正是把工具的注册名变成业务读者看得懂的东西的那一步。
    if (!Object.keys(inventory.value).length) {
      const tools = await toolApi.inventory()
      inventory.value = Object.fromEntries(tools.map((toolItem) => [toolItem.name, toolItem]))
    }
    // The ledger, for the drill-down only: it is the one face that knows which record a write landed
    // on. Bounded to one window of it, and the page says so where it uses it.
    //
    // ⚠ The window has to be the **newest** one. `/ai/tool-effects` orders oldest first, so asking for
    // page 1 under a bounded limit returned the *oldest* rows — every fresh write fell outside the
    // window and its drill-down said 「未记录」 while the ledger held the record. The total is read
    // first and the last page is asked for, so the window follows the money.
    //
    // 台账，只给下钻用：它是唯一知道「这次写落在哪条记录上」的那条面。只取一窗，且页面在用到它的地方
    // 把这一点说出来。
    //
    // ⚠ 这一窗必须是**最新**的那一窗。`/ai/tool-effects` 按最旧在前排，故在有界 limit 下取第 1 页拿到的
    // 是**最旧**的行 —— 每一次新的写都落在窗口外，下钻说「未记录」，而台账其实记着。故先读总数、再取最后一页。
    const head = await effectApi.list(1, 1)
    const lastPage = Math.max(1, Math.ceil(head.total / EFFECT_WINDOW))
    const ledger = await effectApi.list(lastPage, EFFECT_WINDOW)
    effects.value = ledger.items
    effectsTotal.value = head.total
    // The confirmation queue, for the calls that never reached the ledger. It has its own guard
    // (`read Confirmation`), so a caller the audit page reaches but that guard refuses still gets the
    // page: the third question on a held or refused call then says 「未记录」, which is where it was.
    //
    // 确认队列，给那些从没进过台账的调用用。它有自己的闸（`read Confirmation`），故一个能打开审计页、
    // 却被那道闸拒的调用方照样拿到这一页：被扣下/被拒的调用第三问说「未记录」，也就是它原来的样子。
    try {
      const held = await confirmationApi.listAll(1, PROPOSAL_WINDOW)
      proposals.value = held.items
    } catch {
      proposals.value = []
    } finally {
      windowsReady.value = true
    }
    // BL-144: both windows are now in hand. A row the reader opened while the rows were already drawn
    // and these were still on the wire composed no reference then — replay it here, once, so the third
    // question gets its name instead of staying 「未记录」 forever.
    //
    // BL-144：两窗此刻都到手了。读者在行已画好、这两窗还在途时摊开的行，当时组合不出引用 —— 在这里把它
    // 重放一次，第三问于是拿得到名字，而不是永远停在「未记录」。
    void retryOpenRecordNames()
  } catch (e) {
    rows.value = []
    hasMore.value = false
    rowsError.value = runtimeErrorMessage(e, t('keelbase.common.loadFailed'))
  } finally {
    rowsLoading.value = false
  }
}

function reload() {
  // Filtering or refreshing the list leaves the search result: that set held only for its own conditions.
  // 列表的筛选与刷新都会离开检索结果：那份命中只对原来那组条件成立。
  clearQueryResults()
  offset.value = 0
  void loadRows()
  // The statement follows the window, not the page cursor — a new page is the same window.
  // 声明跟的是**时间窗**、不是页码 —— 翻一页还是同一个窗口。
  void loadCoverage()
}

function step(delta: number) {
  offset.value = Math.max(0, offset.value + delta * LIMIT)
  void loadRows()
}

onMounted(() => {
  void loadVerify()
  void loadRows()
  void loadCoverage()
  void probeReadFace()
})
</script>

<style scoped>
.muted {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.overview {
  margin-bottom: 10px;
  font-size: 13px;
  color: var(--el-text-color-regular);
}
.query-status {
  margin: 4px 0 10px;
  font-size: 13px;
  color: var(--el-text-color-regular);
}
.query-warn {
  color: var(--el-color-warning);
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
.six-title {
  margin: 2px 0 4px;
  font-size: 13px;
  font-weight: 600;
}
.six-row .d-key {
  min-width: 148px;
  white-space: nowrap;
}
.six-missing {
  color: var(--el-color-warning);
}
.check-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-top: 4px;
}
.chain {
  display: flex;
  flex-direction: column;
  gap: 4px;
  max-height: 280px;
  overflow-y: auto;
}
.chain-node {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px;
  border-radius: 6px;
  background: var(--el-fill-color-light);
  font-size: 12px;
}
.chain-node.broken {
  background: var(--el-color-danger-light-9);
  color: var(--el-color-danger);
}
.chain-id {
  font-weight: 600;
  min-width: 44px;
}
.chain-time {
  color: var(--el-text-color-secondary);
  min-width: 200px;
}
.chain-action {
  flex: 1;
}
.chain-hash {
  font-family: monospace;
  color: var(--el-text-color-secondary);
}
.pager {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
}
.pager-pos {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}
.coverage-line {
  font-size: 12px;
  color: var(--el-text-color-regular);
}
.coverage-gaps {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin: 4px 0;
}
.coverage-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
  font-size: 12px;
}
.coverage-gap-id {
  font-family: monospace;
  font-size: 11px;
  color: var(--el-text-color-secondary);
}
</style>
