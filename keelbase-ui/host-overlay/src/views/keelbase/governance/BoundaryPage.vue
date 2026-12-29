<!-- SPDX-License-Identifier: Apache-2.0 -->
<!--
  哪些 AI 路径被治理扣住、哪些不被扣住 —— 一页说清楚。

  **这一页不自己下判断，也不重算任何东西。** 它读的是 UI 构建时由门禁 `check-ungoverned-tool-beans.mjs`
  的 `--emit` 铺进产物的一份记录（`/keelbase-governance-boundary.json`）—— 与 CI 跑的是**同一次计算**。
  记录里只有**标识与枚举**（结论、射程、路径 id、每个 `holds` 项、违规 bean 的坐标），**没有散文**：词由
  这一页按读者的语言给，因为管理台双语是一条红线。
  ⚠ 词条里凡出现**字面 `@`**，必须写成 `{'@'}` —— vue-i18n 把 `@` 当**链接消息**的引导符，未转义的那条消息
  **编译失败**（`SyntaxError`），而 `t()` 是**渲染期**懒编译的 ⇒ 那一下会把**整页渲染**打死，屏幕上只留一个
  空注释、什么也不说。本页的 `reads` 与 `notHeldOneBean` 就踩过这一脚（2026-10-16 实测，见执行日志）。

  底线那半（`stated`）不可能由一次运行**推出** —— 它是设计事实：运行时的缝扣住哪五样；上游那条路今天为什么
  无害（本构建里唯一的 `ToolCallback` bean 是上游自己的示例），以及它**离「不再无害」只差一个 `@Bean`**。
  门禁只能**确认**它。页面上如实画出来，包括那句「只差一个 bean」的告诫。
  `stated.paths`（`D57`）再把**每一条 AI 路径**的治理姿态、缺口与**代码出处**列成一张表：运行时那条缝、
  `D42` 上游解析器路、`D44`-B 的 ai1 MCP、SKILL、ai1 RAG —— 五条各自「扣住什么、扣不住什么」都在这里，
  不留「默认没写 = 已覆盖」。

  再往下一节是**治理覆盖账本**（M0）：部署范围里每个业务 service 一个姿态（接缝受治理 / 只有工具面 / 已排期 /
  明确不接）。它与上面同一份记录的性质 —— 取自构建带着的 `conformance/governance-coverage.tsv`，由同一个门禁
  的 `--emit` 铺进产物；账本里的「理由」是散文、不进产物，故这一页不画它。

  Which AI paths this build's governance holds, and which it does not.

  This page decides nothing and recomputes nothing: it reads the record the UI build lays into the artefact
  from the gate's own `--emit` (`/keelbase-governance-boundary.json`) — the same computation CI runs. The
  record carries identifiers and enums only (verdict, scope, path ids, each `holds` entry, an offender's
  coordinates) and no prose, because the console is bilingual by a standing rule and its words come from its
  own i18n.
  ⚠ A literal `@` in a message **has** to be written `{'@'}` — vue-i18n reads `@` as the linked-message sigil,
  the unescaped message fails to compile (`SyntaxError`), and `t()` compiles lazily *at render time*, so that
  one failure takes the whole page's render down and leaves an empty comment saying nothing. This page's
  `reads` and `notHeldOneBean` were bitten by exactly that (measured 2026-10-16; see the execution log).

  The `stated` half cannot be derived by a run — it is a design fact: which five things the runtime's seam
  holds, why upstream's path is harmless today (the only `ToolCallback` bean in this build is upstream's own
  sample), and that it is one `@Bean` away from not being. The gate can only confirm it. What is drawn here
  includes that warning.

  Below that sits the **onboarding ledger** (M0): one posture per business service in the deployed scope
  (onboarded at the seam / tool face only / scheduled / out of scope). It is the same kind of record as the
  paths above — carried from `conformance/governance-coverage.tsv` into the artefact by the same gate's
  `--emit`; the ledger's reason column is prose and stays out of the artefact, so the page does not draw it.
-->
<template>
  <ContentWrap :title="t('keelbase.boundary.title')">
    <template #header>
      <!-- The tag reports **this scan's** result only: whether any of our own declarations bypasses
           governance. It does not say "everything is governed", which would contradict the third
           summary tier below. -->
      <!-- 标签只报**本次扫描**的结论：我们自己的声明有没有绕开治理。不说「全都管住了」——
           那与下面第三档「完全不设防」自相矛盾。 -->
      <el-tag
        v-if="boundary"
        :type="boundary.computed.verdict === 'ok' ? 'success' : 'danger'"
        size="small"
        effect="plain"
      >
        {{
          boundary.computed.verdict === 'ok'
            ? t('keelbase.boundary.verdictOk')
            : t('keelbase.boundary.verdictViolated', { n: boundary.computed.offenders.length })
        }}
      </el-tag>
    </template>

    <div v-if="error" class="text-[var(--el-color-danger)] mb-10px">{{ error }}</div>
    <div v-else-if="missing" class="text-[var(--el-text-color-secondary)]">
      {{ t('keelbase.boundary.missing') }}
    </div>

    <template v-if="boundary">
      <div class="text-12px text-[var(--el-text-color-secondary)] mb-4px">
        {{ t('keelbase.boundary.scope', { files: boundary.computed.scope.filesScanned, roots: boundary.computed.scope.roots.length }) }}
      </div>
      <div class="text-12px text-[var(--el-text-color-secondary)] mb-4px">
        {{ t('keelbase.boundary.reads', { types: boundary.computed.readsTypes.join(' / ') }) }}
      </div>
      <div class="text-12px text-[var(--el-text-color-secondary)] mb-14px">
        {{ t('keelbase.boundary.excluded', { paths: boundary.computed.scope.excludedPaths.join(', ') }) }}
      </div>

      <!-- 一页结论：先给读者一句能复述的答案，再展开下面那张表。
           M7 F-9：此前只有五条路径铺开，读者读完整页仍说不出「哪些扣」，只能反推「扣不住之外的」。
           这三行把同一份记录归并成三个集合 —— 仍不重算任何东西，只按每一行自己的 `holds` 分组。
           / In one line: the restatable answer first, the table second. Same record, grouped by each row's own `holds`. -->
      <div class="font-medium mt-16px mb-4px">{{ t('keelbase.boundary.summaryTitle') }}</div>
      <div class="mb-2px">
        <span class="text-12px mr-6px">{{ t('keelbase.boundary.summaryHeld') }}</span>
        <el-tag
          v-for="a in heldActionIds"
          :key="a"
          size="small"
          type="success"
          class="mr-4px mb-4px"
        >
          {{ t(`keelbase.boundary.actions.${a}`) }}
        </el-tag>
      </div>
      <div class="mb-2px">
        <span class="text-12px mr-6px">{{ t('keelbase.boundary.summaryAudited') }}</span>
        <el-tag
          v-for="a in auditedActionIds"
          :key="a"
          size="small"
          type="warning"
          effect="plain"
          class="mr-4px mb-4px"
        >
          {{ t(`keelbase.boundary.actions.${a}`) }}
        </el-tag>
      </div>
      <div class="mb-2px">
        <span class="text-12px mr-6px">{{ t('keelbase.boundary.summaryNotHeld') }}</span>
        <el-tag
          v-for="a in ungovernedActionIds"
          :key="a"
          size="small"
          type="danger"
          effect="plain"
          class="mr-4px mb-4px"
        >
          {{ t(`keelbase.boundary.actions.${a}`) }}
        </el-tag>
      </div>
      <div class="text-12px text-[var(--el-text-color-secondary)] mb-10px">
        {{
          t('keelbase.boundary.summaryNote', {
            held: heldActionIds.length,
            audited: auditedActionIds.length,
            none: ungovernedActionIds.length
          })
        }}
      </div>

      <!-- F-17：「已知缺口」这一列读者不知道是干什么用的；「上游模型→工具解析器」也没人解释。一句图例。 -->
      <div class="text-12px text-[var(--el-text-color-secondary)] mb-12px">{{ t('keelbase.boundary.legend') }}</div>

      <!-- Every AI path and its posture — `stated.paths` is a design fact; the page only draws it. -->
      <!-- 每条 AI 路径及其治理姿态 —— `stated.paths` 是设计事实，页面只画、不重算。 -->
      <div class="font-medium mt-16px mb-4px">{{ t('keelbase.boundary.pathsTitle') }}</div>
      <div class="text-12px mb-6px">{{ t('keelbase.boundary.pathsWhat') }}</div>
      <el-table :data="boundary.stated.paths" stripe class="boundary-matrix">
        <!-- 代码出处收进展开行：读者要先看结论，给开发者的坐标放在随手可得但不挡路的地方。
             M7 F-8：此前它是一整列（260px），与「扣住/不扣」并排，把主结论稀释掉了。
             / The code coordinates moved into an expandable row: available, but not in the reading path. -->
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="text-12px mb-4px">{{ t('keelbase.boundary.sourceTitle') }}</div>
            <div v-for="s in row.sources" :key="s" class="text-12px text-[var(--el-text-color-secondary)]">{{ s }}</div>
          </template>
        </el-table-column>
        <el-table-column :label="t('keelbase.boundary.colPath')" min-width="190">
          <template #default="{ row }">{{ t(`keelbase.boundary.path.${row.id}`) }}</template>
        </el-table-column>
        <el-table-column :label="t('keelbase.boundary.colPosture')" width="170">
          <template #default="{ row }">
            <el-tag :type="postureTagType(row.posture)" size="small">{{ t(`keelbase.boundary.posture.${row.posture}`) }}</el-tag>
          </template>
        </el-table-column>
        <!-- Out of the box: whether this path's tools may run in a deployment nobody has written a
             policy for — taken from the row's own `defaults` and its two tool lists. Nothing is
             recomputed here, and what the record does not carry is not drawn. -->
        <!-- 开箱时：这条路上的工具在「还没人写过策略」的部署里能不能调。取自本行自己的 `defaults`
             （`on` / `writes-off`）与两个工具名清单 —— 页面不重算，记录里没有的不画。
             2026-11-04 实测：SKILL 的七个工具（含只读 SKILL.md 的 `Skill`）注册时就写成 `enabled:false`，
             新部署里模型连技能说明都拿不到；这一列把这件事摆在读者眼前，而不是只留在取证文件里。 -->
        <el-table-column :label="t('keelbase.boundary.colDefault')" min-width="200">
          <template #default="{ row }">
            <el-tag
              :type="row.defaults === 'on' ? 'success' : 'warning'"
              size="small"
              effect="plain"
            >{{ t(`keelbase.boundary.defaults.${row.defaults}`) }}</el-tag>
            <div v-if="row.onTools" class="text-12px mt-4px">
              {{ t('keelbase.boundary.defaultsOnTools', { tools: row.onTools.join(', ') }) }}
            </div>
            <div v-if="row.offTools" class="text-12px mt-4px text-[var(--el-text-color-secondary)]">
              {{ t('keelbase.boundary.defaultsOffTools', { tools: row.offTools.join(', ') }) }}
            </div>
          </template>
        </el-table-column>
        <!-- Path × control matrix: one column per control, a tick comes from the row's own `holds`
             (`holds.includes(control)`). The tags used to read as a run-on string, so seeing which path
             misses which control meant comparing rows; as a matrix the answer is one horizontal read.
             Nothing is derived here — a control absent from `stated.paths` simply never ticks. -->
        <!-- 路径 × 关卡矩阵：一列一道关，勾只由本行自己的 `holds` 推出（`holds.includes(control)`）。
             原来把这一行的关卡画成标签串，读者要比对好几行才看得出「哪条路少了哪道关」；摆成矩阵后
             横向一读就是答案。页面仍不重算任何东西 —— `stated.paths` 里没有的关卡就不会被打勾。 -->
        <el-table-column :label="t('keelbase.boundary.colActions')" min-width="260">
          <template #default="{ row }">
            <el-tag
              v-for="a in row.actions"
              :key="a"
              size="small"
              effect="plain"
              class="mr-4px mb-4px"
            >
              {{ t(`keelbase.boundary.actions.${a}`) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('keelbase.boundary.colHolds')" align="center">
          <el-table-column
            v-for="c in CONTROLS"
            :key="c"
            :label="t(`keelbase.boundary.holds.${c}`)"
            width="110"
            align="center"
          >
            <template #default="{ row }">
              <span v-if="row.holds.includes(c)" class="text-[var(--el-color-success)]">✓</span>
              <span v-else class="text-[var(--el-text-color-placeholder)]">—</span>
            </template>
          </el-table-column>
        </el-table-column>
        <el-table-column :label="t('keelbase.boundary.colGap')" min-width="300">
          <template #default="{ row }">{{ t(`keelbase.boundary.gap.${row.gap}`) }}</template>
        </el-table-column>
      </el-table>
      <!-- "Writes off" is neither a missing feature nor a one-off refusal: it is what the default policy
           says at registration, each call still reaches the engine and a refusal row is written, and an
           administrator lifts it tool by tool in the Policy Center. -->
      <!-- 「写类关闭」不是缺了功能，也不是它在某次调用上被临时拒绝：注册时写下的默认策略就是这样，
           每次调用仍到引擎、由策略拒绝并留审计行。要放开就在策略中心逐项启用。 -->
      <div class="text-12px text-[var(--el-text-color-secondary)] mt-6px mb-10px">
        {{ t('keelbase.boundary.defaultsHow') }}
      </div>

      <!-- Not held by it: its own block, so a reader walking the page top to bottom meets upstream's
           path and the "one bean away" warning. The content comes from `stated.notHeld`, the path name
           from `path.<id>` — the same record as the table above; the page derives nothing new. -->
      <!-- M7 F-10: was one copyable paragraph; now four labelled facts. -->
      <!-- 它扣不住的：独立成块，读者从上到下走一遍就能读到上游那条路与「只差一个 bean」的告诫。
           内容来自 `stated.notHeld`，路径名来自 `path.<id>` —— 与上面那张表同一份记录，页面不另算。 -->
      <!-- M7 F-10：这一段原来是一整段可以逐字照抄的散文；读者抄下来就算答对。改成四条带标签的事实，
           每一行各自回答一个问题，抄一整段不再能替代理解。 -->
      <div class="font-medium mt-16px mb-6px">{{ t('keelbase.boundary.notHeldTitle') }}</div>
      <el-descriptions :column="1" border size="small">
        <el-descriptions-item :label="t('keelbase.boundary.notHeldWho')">
          <el-tag size="small" effect="plain">
            {{ t(`keelbase.boundary.path.${boundary.stated.notHeld.id}`) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('keelbase.boundary.notHeldHow')">
          {{ t('keelbase.boundary.notHeldWhat') }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('keelbase.boundary.notHeldWhyLabel')">
          {{ t('keelbase.boundary.notHeldWhy') }}
        </el-descriptions-item>
        <el-descriptions-item v-if="boundary.stated.notHeld.oneBeanAway" :label="t('keelbase.boundary.notHeldWhenLabel')">
          {{ t('keelbase.boundary.notHeldOneBean') }}
        </el-descriptions-item>
      </el-descriptions>

      <!-- 治理覆盖账本（M0）：每个业务 service 一个姿态。与上面那两张表同一份记录的性质 —— 取自构建里带着的
           账本、由门禁 `check-ungoverned-tool-beans.mjs` 的 `--emit` 铺进产物；页面只画、不重算。
           账本里的「理由」是散文，不进产物，故这一页不画它；「未接入」那一态在这里是可读的事实，不是待办编号。
           / The onboarding ledger (M0): one posture per business service, carried the same way as the record
           above; drawn, never recomputed. The ledger's reason column is prose and stays out of the artefact,
           so this page does not draw it — "scheduled" here is a readable fact, not a to-do number. -->
      <template v-if="boundary.coverage">
        <div class="font-medium mt-16px mb-4px">{{ t('keelbase.boundary.ledgerTitle') }}</div>
        <div class="text-12px mb-6px">{{ t('keelbase.boundary.ledgerWhat') }}</div>
        <div class="text-12px text-[var(--el-text-color-secondary)] mb-6px">
          {{
            t('keelbase.boundary.ledgerTotals', {
              services: boundary.coverage.totals.services,
              seam: boundary.coverage.totals.seam,
              toolOnly: boundary.coverage.totals['tool-only'],
              gap: boundary.coverage.totals.gap,
              exempt: boundary.coverage.totals.exempt
            })
          }}
        </div>
        <el-table :data="boundary.coverage.rows" stripe class="ledger-table">
          <el-table-column :label="t('keelbase.boundary.ledgerColModule')" prop="module" width="150" />
          <el-table-column :label="t('keelbase.boundary.ledgerColObject')" prop="object" min-width="190" />
          <el-table-column :label="t('keelbase.boundary.ledgerColPosture')" width="240">
            <template #default="{ row }">
              <el-tag :type="ledgerTagType(row.posture)" size="small">
                {{ t(`keelbase.boundary.ledgerPosture.${row.posture}`) }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </template>

      <!-- 两条写痕**并列**：左边是上游控制台的 REST 写（只记不改），右边是 AI 经引擎的写（受治理）。同一页、
           两张表、**永不合成一行** —— 「有痕」与「受治理」是两件事，这一节让读者在同一屏里看到它们。
           数据全部来自端点（`/admin-api/keelbase/bypass-log` 与运行时的 `/audit/logs`），页面不重算。
           / Two write trails **side by side**: upstream console REST writes (recorded only) on the left, AI
           writes through the engine (governed) on the right. Same page, two tables, **never one row** —
           "traced" and "governed" are different facts, and this section shows them on one screen. Every cell
           comes from an endpoint; nothing is recomputed here. -->
      <div class="font-medium mt-16px mb-4px flex items-center">
        {{ t('keelbase.boundary.trailsTitle') }}
        <el-button class="ml-auto" size="small" :loading="trailsLoading" @click="loadTrails">
          {{ t('keelbase.common.refresh') }}
        </el-button>
      </div>
      <div class="text-12px text-[var(--el-text-color-secondary)] mb-8px">{{ t('keelbase.boundary.trailsWhat') }}</div>
      <el-row :gutter="12" class="trails">
        <el-col :span="12">
          <div class="font-medium mb-4px">{{ t('keelbase.boundary.bypassTitle') }}</div>
          <div v-if="bypassError" class="text-12px text-[var(--el-color-danger)] mb-4px">{{ bypassError }}</div>
          <div
            v-else-if="bypass && bypass.items.length === 0"
            class="text-12px text-[var(--el-text-color-secondary)]"
          >
            {{ t('keelbase.boundary.bypassEmpty') }}
          </div>
          <el-table v-else :data="bypass?.items ?? []" stripe size="small" class="boundary-trail">
            <el-table-column :label="t('keelbase.boundary.colTime')" width="200">
              <template #default="{ row }">{{ timeText(row.occurredAt) }}</template>
            </el-table-column>
            <el-table-column :label="t('keelbase.boundary.colRequest')" min-width="210">
              <template #default="{ row }">
                <div>
                  <el-tag size="small" effect="plain">{{ row.method }}</el-tag>
                  <span class="ml-4px text-12px break-all">{{ row.path }}</span>
                </div>
                <div class="text-12px text-[var(--el-text-color-secondary)]">
                  {{ subjectText(row) }} · {{ callerName(row.callerId) }} · {{ row.durationMs }} ms
                </div>
              </template>
            </el-table-column>
            <el-table-column :label="t('keelbase.boundary.colPosture')" width="105">
              <template #default>
                <el-tag size="small" type="warning" effect="plain">
                  {{ t('keelbase.boundary.postureRecorded') }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="t('keelbase.boundary.colResult')" width="110">
              <template #default="{ row }">{{ resultText(row) }}</template>
            </el-table-column>
            <el-table-column :label="t('keelbase.boundary.colBody')" min-width="160">
              <template #default="{ row }">
                <span class="text-12px">{{ bodyText(row) }}</span>
              </template>
            </el-table-column>
          </el-table>
        </el-col>
        <el-col :span="12">
          <div class="font-medium mb-4px">{{ t('keelbase.boundary.governedTitle') }}</div>
          <div v-if="governedError" class="text-12px text-[var(--el-color-danger)] mb-4px">{{ governedError }}</div>
          <div
            v-else-if="governed && governed.length === 0"
            class="text-12px text-[var(--el-text-color-secondary)]"
          >
            {{ t('keelbase.boundary.governedEmpty') }}
          </div>
          <el-table v-else :data="governed ?? []" stripe size="small" class="boundary-trail">
            <el-table-column :label="t('keelbase.boundary.colTime')" width="200">
              <template #default="{ row }">{{ timeText(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column :label="t('keelbase.boundary.colAction')" min-width="180">
              <template #default="{ row }">
                <span class="text-12px">{{ row.tool ?? row.action ?? '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('keelbase.boundary.colWho')" width="100">
              <template #default="{ row }">
                <div>{{ callerName(row.userId) }}</div>
                <!-- 内部 id 只走这条次级技术行。 / The internal id rides on this muted technical line only. -->
                <div v-if="row.userId" class="muted">#{{ row.userId }}</div>
              </template>
            </el-table-column>
            <el-table-column :label="t('keelbase.boundary.colPosture')" width="105">
              <template #default>
                <el-tag size="small" type="success">{{ t('keelbase.boundary.postureGoverned') }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="t('keelbase.boundary.colResult')" width="110">
              <template #default="{ row }">
                {{ row.outcome ?? (row.isError ? t('keelbase.boundary.resultError') : t('keelbase.boundary.resultOk')) }}
              </template>
            </el-table-column>
          </el-table>
        </el-col>
      </el-row>

      <!-- 会绕过它的 bean：有才画，且是这一页唯一「坏了」的样子 / only when there are any -->
      <template v-if="boundary.computed.offenders.length">
        <div class="font-medium mt-16px mb-6px">{{ t('keelbase.boundary.offendersTitle') }}</div>
        <el-table :data="boundary.computed.offenders" stripe>
          <el-table-column :label="t('keelbase.boundary.colFile')" prop="file" min-width="320" />
          <el-table-column :label="t('keelbase.boundary.colLine')" prop="line" width="90" />
        </el-table>
      </template>
    </template>
  </ContentWrap>
</template>

<script lang="ts" setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ContentWrap } from '@/components/ContentWrap'
import request from '@/config/axios'
import { auditApi, type AuditRow } from '@/keelbase/governanceApi'
import { resolveCallerNames } from '@/keelbase/callerNames'
import { timeText } from '@/keelbase/time'

defineOptions({ name: 'KeelbaseGovernanceBoundary' })

const { t } = useI18n()

/** The record, as the gate writes it. Identifiers and enums only — no prose, in any language. */
/** 那份记录，如门禁所写。只有标识与枚举 —— 任何一种语言的散文都不在里面。 */
type PathRow = {
  id: 'runtime-seam' | 'upstream-resolver' | 'ai1-mcp' | 'ai1-skill' | 'ai1-rag' | 'ai-chat'
  posture: 'governed' | 'partially-governed' | 'not-governed'
  holds: string[]
  doesNotHold: string[]
  /** 这条路上可被模型调用的业务动作（id，词由这一页给）。 / Business actions callable on this path (ids). */
  actions: string[]
  gap:
    | 'none'
    | 'one-bean-away'
    | 'declaration-quality'
    | 'shell-on-host'
    | 'retrieval-unlogged'
    | 'external-effect-no-ledger'
    | 'host-write-no-result-id'
  /** 代码出处（`文件:行`）—— 与产物同源，读者可核对。 / code coordinates (`file:line`), from the same record. */
  sources: string[]
}

/** 治理覆盖账本的一行（M0）：只有标识与枚举，没有散文。 / One ledger row (M0): identifiers and enums only. */
type LedgerRow = {
  module: string
  object: string
  posture: 'seam' | 'tool-only' | 'gap' | 'exempt'
}

type LedgerTotals = { services: number; seam: number; 'tool-only': number; gap: number; exempt: number }

type Coverage = {
  schema: string
  totals: LedgerTotals
  modules: ({ module: string } & LedgerTotals)[]
  rows: LedgerRow[]
}

type Boundary = {
  schema: string
  coverage: Coverage | null
  computed: {
    scope: { roots: string[]; filesScanned: number; excludedPaths: string[] }
    reads: string
    readsTypes: string[]
    offenders: { file: string; line: number }[]
    verdict: 'ok' | 'violated'
  }
  stated: {
    held: { id: string; holds: string[] }
    notHeld: { id: string; whyHarmlessNow: string; oneBeanAway: boolean }
    paths: PathRow[]
  }
}

/**
 * The matrix's column order is the record's `holds` vocabulary; whether a cell ticks is read from the
 * row's own `holds`, so this constant decides layout only.
 *
 * 矩阵的列顺序 = 记录里 `holds` 关键词表的顺序。是否打勾只看本行自己的 `holds`，这里只决定**排布**。
 */
const CONTROLS = [
  'authorization',
  'identity',
  'confirmation',
  'audit',
  'refusal',
  'side-effect-ledger',
] as const

/** 姿态 → 标签颜色：受治理绿、部分受治理黄、未纳入红。 / posture → tag colour. */
function postureTagType(posture: PathRow['posture']): 'success' | 'warning' | 'danger' {
  if (posture === 'governed') return 'success'
  if (posture === 'partially-governed') return 'warning'
  return 'danger'
}

/** 账本姿态 → 标签颜色：seam 绿、tool-only 黄、gap 红、exempt 灰。 / ledger posture → tag colour. */
function ledgerTagType(posture: LedgerRow['posture']): 'success' | 'warning' | 'danger' | 'info' {
  if (posture === 'seam') return 'success'
  if (posture === 'tool-only') return 'warning'
  if (posture === 'gap') return 'danger'
  return 'info'
}

const boundary = ref<Boundary | null>(null)
const error = ref('')
const missing = ref(false)

/**
 * Grouped by the row's own `holds`, not by `posture`: posture describes a **path**, while the M7
 * question — which actions are held — is about an **action** stopping for confirmation. The RAG read is
 * governed (authorization, identity, an audit row) and never waits for confirmation; grouping by posture
 * put it under "a write waits for confirmation". Measured 2026-10-31. Nothing is recomputed: `holds` is
 * the record's own field, read the same way the matrix reads it.
 *
 * 按**这一行自己声明的关卡**分组，而不是按 `posture` 分：姿态说的是**路径**被治理到什么程度，
 * 而读者那一问「哪些动作会被扣住」问的是**动作**会不会停下来等人确认。两者不是同一件事 ——
 * RAG 检索是受治理的读（授权、身份、审计行），从不等人确认；按姿态分组会把它摆进
 * 「写会被扣下等确认」那一行。2026-10-31 复核实测。
 */
const actionsWhere = (test: (p: PathRow) => boolean) =>
  (boundary.value?.stated.paths ?? []).filter(test).flatMap((p) => p.actions)
const heldActionIds = computed(() => actionsWhere((p) => p.holds.includes('confirmation')))
const auditedActionIds = computed(() =>
  actionsWhere((p) => p.posture !== 'not-governed' && !p.holds.includes('confirmation'))
)

/**
 * One bypass-trail row, as the read endpoint answers it. All three body columns null means "not read"; the
 * endpoint never returns a body value — none is in the table to begin with.
 *
 * 一行旁路留痕，按只读端点的答复（`GET /admin-api/keelbase/bypass-log`）。正文三列同时为 null 是「没读」；
 * 接口从不返回正文的值 —— 它本来就不在库里（见 `YudaoBypassAuditBody`）。
 */
type BypassRow = {
  id: number
  occurredAt: string
  method: string
  path: string
  module: string | null
  object: string | null
  callerId: number | null
  httpStatus: number
  resultCode: number | null
  durationMs: number
  bodyLength: number | null
  bodySha256: string | null
  bodyFields: string | null
}

type BypassPage = { total: number; page: number; limit: number; items: BypassRow[] }

const bypass = ref<BypassPage | null>(null)
const governed = ref<AuditRow[] | null>(null)
const bypassError = ref('')
const governedError = ref('')
const trailsLoading = ref(false)
const callerNames = ref<Record<string, string>>({})

// Same reading as the other two trails: a name the host answered, or an explicit "name not recorded" —
// never a bare id standing in for a person and never a dash.
//
// 与另外两条留痕同一个读法：宿主答出的名字，或明写「姓名未记录」—— 不拿裸 id 冒充人名，也不画破折号。
const callerName = (id: number | string | null | undefined) => {
  if (id === null || id === undefined || id === '') return t('keelbase.audit.userUnrecorded')
  return callerNames.value[String(id)] || t('keelbase.audit.userUnnamed')
}

const subjectText = (row: BypassRow) => [row.module, row.object].filter(Boolean).join(' / ') || '—'

const resultText = (row: BypassRow) =>
  row.resultCode === null
    ? t('keelbase.boundary.resultNoCode', { http: row.httpStatus })
    : t('keelbase.boundary.resultBoth', { http: row.httpStatus, code: row.resultCode })

const bodyText = (row: BypassRow) => {
  if (row.bodyLength === null) return t('keelbase.boundary.bodyNone')
  const shape = { length: row.bodyLength, digest: row.bodySha256 ?? '—' }
  return row.bodyFields
    ? t('keelbase.boundary.bodyParts', { ...shape, fields: row.bodyFields })
    : t('keelbase.boundary.bodyNoFields', shape)
}

/**
 * The two trails are fetched independently: **one failing does not take the other down**, and the failed side
 * says "unreadable" instead of drawing an empty table — an empty governance table reads as "nothing was
 * written", the one misreading this section must never produce.
 *
 * 两条写痕各自去取：**一边失败不拖累另一边**，且失败那一侧写明「读不到」而不是画一张空表 —— 一张空的治理表
 * 会被读成「没有任何写」，那正是这一节最不该给出的误读。
 */
async function loadTrails() {
  trailsLoading.value = true
  const [trail, chain] = await Promise.allSettled([
    request.get({ url: '/keelbase/bypass-log', params: { page: 1, limit: 8 } }) as Promise<BypassPage>,
    auditApi.logs({ limit: 8 }),
  ])
  if (trail.status === 'fulfilled') {
    bypass.value = trail.value
    bypassError.value = ''
  } else {
    bypass.value = null
    bypassError.value = t('keelbase.boundary.trailsUnreadable')
  }
  if (chain.status === 'fulfilled') {
    governed.value = chain.value
    governedError.value = ''
  } else {
    governed.value = null
    governedError.value = t('keelbase.boundary.trailsUnreadable')
  }
  try {
    callerNames.value = await resolveCallerNames([
      ...(bypass.value?.items ?? []).map((row) => row.callerId),
      ...(governed.value ?? []).map((row) => row.userId),
    ])
  } catch {
    // Names only ever add; ids stand in when they cannot be had. / 名字只是补充；取不到就用 id 顶替。
  }
  trailsLoading.value = false
}
const ungovernedActionIds = computed(() => actionsWhere((p) => p.posture === 'not-governed'))

// The UI build lays this file in from the gate's own `--emit`; nothing here recomputes it. `no-store`
// because a console that showed a remembered boundary would be showing a build that is no longer the one
// running. / 这个文件是 UI 构建用门禁自己的 `--emit` 铺进来的，这里不重算；`no-store`，因为一个显示
// 「记住的」边界的控制台，显示的会是不再在跑的那一版。
const SOURCE = '/keelbase-governance-boundary.json'

onMounted(async () => {
  // The two trails do not depend on that build record: they come from endpoints and are read even when the
  // record is missing (that section says so on its own).
  // 两条写痕与那份构建记录**无关**：它们来自端点，构建里没有记录时也照读（那一节自己说读不到）。
  void loadTrails()
  try {
    const res = await fetch(SOURCE, { cache: 'no-store' })
    // A build without the record is a different fact from a failed read, and it is said differently.
    // 构建里没有这份记录，与「读失败」是两件事，故说的也是两句。
    if (res.status === 404) {
      missing.value = true
      return
    }
    if (!res.ok) throw new Error(`HTTP ${res.status}`)
    boundary.value = (await res.json()) as Boundary
  } catch {
    error.value = t('keelbase.boundary.loadFailed')
  }
})
</script>

<style scoped>
/* 矩阵有九列（路径 + 姿态 + 六道关 + 缺口），英文关卡名比中文长：表头缩到 12px，避免长单词在 110px 的列里
   被从中间断开（真栈实测过 `authorizatio n`）。只动表头字号与断行，数据与文案未动。
   The matrix has nine columns and the English control names are longer than the Chinese ones: a 12px
   header keeps a long word from breaking mid-word inside a 110px column. Header size only. */
.boundary-matrix :deep(th .cell) {
  font-size: 12px;
  word-break: normal;
}
</style>
