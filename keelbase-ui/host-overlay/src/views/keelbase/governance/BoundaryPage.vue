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
  `stated.paths`（`D57`）把**每一条 AI 路径**的治理姿态与缺口铺成一张「路径 × 关卡」矩阵：运行时那条缝、
  `D42` 上游解析器路、`D44`-B 的 ai1 MCP、SKILL、ai1 RAG —— 五条各自「扣住什么、扣不住什么」都在这里，
  不留「默认没写 = 已覆盖」。矩阵在前，是因为读者要能**正向复述**「哪些会被扣住」，而不是从「扣不住什么」
  反推。**代码出处**（`文件:行`）对业务读者是噪声，故折进页尾的「开发者信息」，数据一个不少。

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
-->
<template>
  <ContentWrap :title="t('keelbase.boundary.title')">
    <template #header>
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
      <!-- 先给正向结论：被扣住的是哪几道关，读者才能用自己的话说出「哪些会被扣住」，
           而不必从「扣不住什么」反推。关卡取自记录自己的 `stated.held.holds`，页面不另算。 -->
      <!-- Lead with the positive conclusion: which controls hold, so a reader can say what is held
           without inferring it from what is not. The list is the record's own `stated.held.holds`. -->
      <div class="font-medium mb-4px">{{ t('keelbase.boundary.heldTitle') }}</div>
      <div class="text-12px mb-6px">{{ t('keelbase.boundary.heldWhat') }}</div>
      <div class="mb-4px">
        <el-tag
          v-for="h in boundary.stated.held.holds"
          :key="h"
          size="small"
          effect="plain"
          class="mr-4px mb-4px"
        >
          {{ t(`keelbase.boundary.holds.${h}`) }}
        </el-tag>
      </div>
      <div class="text-12px text-[var(--el-text-color-secondary)] mb-14px">
        {{ t('keelbase.boundary.heldRest') }}
      </div>

      <!-- 路径 × 关卡矩阵 —— `stated.paths` 是设计事实，页面只画、不重算；勾由 `holds` 推出。 -->
      <!-- Path × control matrix — `stated.paths` is a design fact; the page only draws it, and a
           tick is just `holds.includes(control)`. -->
      <div class="font-medium mt-16px mb-4px">{{ t('keelbase.boundary.matrixTitle') }}</div>
      <div class="text-12px mb-6px">{{ t('keelbase.boundary.matrixWhat') }}</div>
      <el-table :data="boundary.stated.paths" stripe class="boundary-matrix">
        <el-table-column :label="t('keelbase.boundary.colPath')" min-width="180">
          <template #default="{ row }">{{ t(`keelbase.boundary.path.${row.id}`) }}</template>
        </el-table-column>
        <el-table-column :label="t('keelbase.boundary.colPosture')" width="150">
          <template #default="{ row }">
            <el-tag :type="postureTagType(row.posture)" size="small">{{ t(`keelbase.boundary.posture.${row.posture}`) }}</el-tag>
          </template>
        </el-table-column>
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
        <el-table-column :label="t('keelbase.boundary.colGap')" min-width="300">
          <template #default="{ row }">{{ t(`keelbase.boundary.gap.${row.gap}`) }}</template>
        </el-table-column>
      </el-table>

      <!-- 它扣不住的：拆成「谁 / 什么条件下 / 拦在哪」三行，读者照抄不出一段现成的话来当答案。
           内容来自 `stated.notHeld`，路径名来自 `path.<id>` —— 与上面那张表同一份记录，页面不另算。 -->
      <!-- Not held by it: split into who / under what conditions / where it is stopped, so that copying
           one ready-made sentence is no longer an answer. The content comes from `stated.notHeld`, the
           path name from `path.<id>` — the same record as the table above; nothing is derived here. -->
      <div class="font-medium mt-16px mb-4px">{{ t('keelbase.boundary.notHeldTitle') }}</div>
      <div class="text-12px mb-6px">{{ t('keelbase.boundary.notHeldWhat') }}</div>
      <div class="grid grid-cols-[max-content_1fr] gap-x-16px gap-y-6px text-12px mb-6px">
        <div class="text-[var(--el-text-color-secondary)]">{{ t('keelbase.boundary.notHeldWhoLabel') }}</div>
        <div>
          {{ t('keelbase.boundary.notHeldWho', { path: t(`keelbase.boundary.path.${boundary.stated.notHeld.id}`) }) }}
        </div>
        <div class="text-[var(--el-text-color-secondary)]">{{ t('keelbase.boundary.notHeldWhenLabel') }}</div>
        <div>{{ t('keelbase.boundary.notHeldWhen') }}</div>
        <div class="text-[var(--el-text-color-secondary)]">{{ t('keelbase.boundary.notHeldWhereLabel') }}</div>
        <div>{{ t('keelbase.boundary.notHeldWhere') }}</div>
      </div>
      <div class="text-12px text-[var(--el-text-color-secondary)] mb-6px">
        {{ t('keelbase.boundary.notHeldWhy') }}
      </div>
      <el-alert
        v-if="boundary.stated.notHeld.oneBeanAway"
        type="warning"
        :closable="false"
        :title="t('keelbase.boundary.notHeldOneBean')"
      />

      <!-- 会绕过它的 bean：有才画，且是这一页唯一「坏了」的样子 / only when there are any -->
      <template v-if="boundary.computed.offenders.length">
        <div class="font-medium mt-16px mb-6px">{{ t('keelbase.boundary.offendersTitle') }}</div>
        <el-table :data="boundary.computed.offenders" stripe>
          <el-table-column :label="t('keelbase.boundary.colFile')" prop="file" min-width="320" />
          <el-table-column :label="t('keelbase.boundary.colLine')" prop="line" width="90" />
        </el-table>
      </template>

      <!-- 开发者信息：构建口径与代码出处。业务读者可以跳过；数据一个不少，只是不在主阅读路径上。 -->
      <!-- Developer information: the build's reading and the code coordinates. A business reader can
           skip it; nothing is dropped, it is only out of the main reading path. -->
      <el-collapse class="mt-20px">
        <el-collapse-item :title="t('keelbase.boundary.devTitle')" name="developer">
          <div class="text-12px text-[var(--el-text-color-secondary)] mb-6px">
            {{ t('keelbase.boundary.devWhat') }}
          </div>
          <div class="text-12px text-[var(--el-text-color-secondary)] mb-4px">
            {{ t('keelbase.boundary.scope', { files: boundary.computed.scope.filesScanned, roots: boundary.computed.scope.roots.length }) }}
          </div>
          <div class="text-12px text-[var(--el-text-color-secondary)] mb-4px">
            {{ t('keelbase.boundary.reads', { types: boundary.computed.readsTypes.join(' / ') }) }}
          </div>
          <div class="text-12px text-[var(--el-text-color-secondary)] mb-8px">
            {{ t('keelbase.boundary.excluded', { paths: boundary.computed.scope.excludedPaths.join(', ') }) }}
          </div>
          <div v-for="row in boundary.stated.paths" :key="row.id" class="mb-6px">
            <div class="text-12px font-medium">{{ t(`keelbase.boundary.path.${row.id}`) }}</div>
            <div v-for="s in row.sources" :key="s" class="text-12px text-[var(--el-text-color-secondary)]">{{ s }}</div>
          </div>
        </el-collapse-item>
      </el-collapse>
    </template>
  </ContentWrap>
</template>

<script lang="ts" setup>
import { onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ContentWrap } from '@/components/ContentWrap'

defineOptions({ name: 'KeelbaseGovernanceBoundary' })

const { t } = useI18n()

/** The record, as the gate writes it. Identifiers and enums only — no prose, in any language. */
/** 那份记录，如门禁所写。只有标识与枚举 —— 任何一种语言的散文都不在里面。 */
type PathRow = {
  id: 'runtime-seam' | 'upstream-resolver' | 'ai1-mcp' | 'ai1-skill' | 'ai1-rag'
  posture: 'governed' | 'partially-governed' | 'not-governed'
  holds: string[]
  doesNotHold: string[]
  gap: 'none' | 'one-bean-away' | 'declaration-quality' | 'shell-on-host' | 'retrieval-unlogged'
  /** 代码出处（`文件:行`）—— 与产物同源，画在页尾的开发者信息里。 / code coordinates (`file:line`), drawn under developer information. */
  sources: string[]
}

type Boundary = {
  schema: string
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
 * 矩阵的列顺序 = 记录里 `holds` 关键词表的顺序。是否打勾只看行自己的 `holds`，这里只决定**排布**。
 * The matrix's column order is the record's `holds` vocabulary; whether a cell ticks is read from the
 * row's own `holds`, so this constant decides layout only.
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

const boundary = ref<Boundary | null>(null)
const error = ref('')
const missing = ref(false)

// The UI build lays this file in from the gate's own `--emit`; nothing here recomputes it. `no-store`
// because a console that showed a remembered boundary would be showing a build that is no longer the one
// running. / 这个文件是 UI 构建用门禁自己的 `--emit` 铺进来的，这里不重算；`no-store`，因为一个显示
// 「记住的」边界的控制台，显示的会是不再在跑的那一版。
const SOURCE = '/keelbase-governance-boundary.json'

onMounted(async () => {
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
/* 矩阵有九列，英文关卡名比中文长：表头缩到 12px，避免长单词在 110px 的列里被从中间断开。
   The matrix has nine columns and the English control names are longer than the Chinese ones:
   a 12px header keeps a long word from breaking mid-word inside a 110px column. */
.boundary-matrix :deep(th .cell) {
  font-size: 12px;
  word-break: normal;
}
</style>
