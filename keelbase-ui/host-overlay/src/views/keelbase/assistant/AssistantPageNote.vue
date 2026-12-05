<!-- SPDX-License-Identifier: Apache-2.0 -->
<!--
  A page-level note for the assistant console: what this page is for, and what each of its fields does.

  Upstream ships these pages without a word of explanation — the field labels are the only text, and
  several of them do not say enough on their own (`模型标识` could be a display name; it is in fact the
  string sent to the model service). This component is mounted from `0003-assistant-page-notes.patch`,
  which adds one line per page; the prose lives here and only here, so a wording change is one edit.

  Compact mode exists for the session page: it is a full-height chat layout with no room for a block
  above the content, so its note goes inline in the header instead.

  助手管理台的页面级说明：这一页是干什么的，以及它的每个字段分别管什么。

  上游把这些页面交出来时一个字说明都没有——字段标签就是全部文字，而其中几个光看标签不够（`模型标识` 看着
  像显示名，实际是**发给模型服务的那串名字**）。本组件由 `0003-assistant-page-notes.patch` 挂上去，每页一行；
  文字只住在这里一处，改措辞只改这里。

  紧凑模式是给会话页的：那是一套全高的聊天布局，内容之上没有放整块提示的地方，故它的说明改放标题栏里一行。
-->
<template>
  <el-alert
    v-if="!compact"
    class="mb-16px"
    type="info"
    :closable="false"
    show-icon
  >
    <template #title>
      <span class="font-600">{{ note.title }}</span>
    </template>
    <p class="mt-4px mb-0"><template v-for="(s, i) in segments(note.summary)" :key="i"><strong v-if="s.b">{{ s.t }}</strong><span v-else>{{ s.t }}</span></template></p>
    <ul v-if="note.fields?.length" class="mt-6px mb-0 pl-18px">
      <li v-for="f in note.fields" :key="f.k">
        <span class="font-600">{{ f.k }}</span>：<template v-for="(s, i) in segments(f.v)" :key="i"><strong v-if="s.b">{{ s.t }}</strong><span v-else>{{ s.t }}</span></template>
      </li>
    </ul>
  </el-alert>
  <span v-else class="text-13px text-[var(--el-text-color-secondary)] truncate">
    {{ note.title }} — {{ note.summary }}
  </span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

/**
 * Splits on `**…**` so the emphasis renders as `<strong>` rather than as literal asterisks — the prose
 * carries the same markers as everywhere else in this repository, and Vue interpolation would otherwise
 * print them.
 *
 * Returned as data rather than as a component on purpose: the template renders the parts with plain
 * `<strong>` / `<span>`, so there is no second component to resolve. (A `<script setup>` arrow function
 * used as `<RichText>` looked right and compiled, but the host's build dropped the whole block at
 * runtime — measured, not guessed.)
 *
 * 把 `**…**` 拆开，好让强调渲染成 `<strong>` 而不是原样打出星号——这些文字带着本仓各处一致的标记，而 Vue
 * 的插值会把它照字面打出来。
 *
 * 刻意**返回数据、不返回组件**：模板用朴素的 `<strong>` / `<span>` 渲染这些片段，于是没有第二个组件需要解析。
 *（把 `<script setup>` 里的箭头函数当 `<RichText>` 用，看着对、也编译得过，但本宿主的构建在运行时整块丢掉——
 *  这是实测的，不是猜的。）
 */
const segments = (text?: string) =>
  (text ?? '').split(/\*\*(.+?)\*\*/g).map((t, i) => ({ t, b: i % 2 === 1 }))

type Field = { k: string; v: string }
type Note = { title: string; summary: string; fields?: Field[] }

const props = defineProps<{ page: string; compact?: boolean }>()

const NOTES: Record<string, Note> = {
  home: {
    title: t('keelbase.assistant.note.home.title'),
    summary: t('keelbase.assistant.note.home.summary'),
    fields: [
      { k: t('keelbase.assistant.note.home.f0k'), v: t('keelbase.assistant.note.home.f0v') },
      { k: t('keelbase.assistant.note.home.f1k'), v: t('keelbase.assistant.note.home.f1v') },
      { k: t('keelbase.assistant.note.home.f2k'), v: t('keelbase.assistant.note.home.f2v') },
    ],
  },
  provider: {
    title: t('keelbase.assistant.note.provider.title'),
    summary: t('keelbase.assistant.note.provider.summary'),
    fields: [
      { k: t('keelbase.assistant.note.provider.f0k'), v: t('keelbase.assistant.note.provider.f0v') },
      { k: t('keelbase.assistant.note.provider.f1k'), v: t('keelbase.assistant.note.provider.f1v') },
      { k: t('keelbase.assistant.note.provider.f2k'), v: t('keelbase.assistant.note.provider.f2v') },
      { k: t('keelbase.assistant.note.provider.f3k'), v: t('keelbase.assistant.note.provider.f3v') },
      { k: t('keelbase.assistant.note.provider.f4k'), v: t('keelbase.assistant.note.provider.f4v') },
    ],
  },
  model: {
    title: t('keelbase.assistant.note.model.title'),
    summary: t('keelbase.assistant.note.model.summary'),
    fields: [
      { k: t('keelbase.assistant.note.model.f0k'), v: t('keelbase.assistant.note.model.f0v') },
      { k: t('keelbase.assistant.note.model.f1k'), v: t('keelbase.assistant.note.model.f1v') },
      { k: t('keelbase.assistant.note.model.f2k'), v: t('keelbase.assistant.note.model.f2v') },
      { k: t('keelbase.assistant.note.model.f3k'), v: t('keelbase.assistant.note.model.f3v') },
    ],
  },
  agent: {
    title: t('keelbase.assistant.note.agent.title'),
    summary: t('keelbase.assistant.note.agent.summary'),
    fields: [
      { k: t('keelbase.assistant.note.agent.f0k'), v: t('keelbase.assistant.note.agent.f0v') },
      { k: t('keelbase.assistant.note.agent.f1k'), v: t('keelbase.assistant.note.agent.f1v') },
      { k: t('keelbase.assistant.note.agent.f2k'), v: t('keelbase.assistant.note.agent.f2v') },
      { k: t('keelbase.assistant.note.agent.f3k'), v: t('keelbase.assistant.note.agent.f3v') },
      { k: t('keelbase.assistant.note.agent.f4k'), v: t('keelbase.assistant.note.agent.f4v') },
      { k: t('keelbase.assistant.note.agent.f5k'), v: t('keelbase.assistant.note.agent.f5v') },
    ],
  },
  knowledge: {
    title: t('keelbase.assistant.note.knowledge.title'),
    summary: t('keelbase.assistant.note.knowledge.summary'),
    fields: [
      { k: t('keelbase.assistant.note.knowledge.f0k'), v: t('keelbase.assistant.note.knowledge.f0v') },
      { k: t('keelbase.assistant.note.knowledge.f1k'), v: t('keelbase.assistant.note.knowledge.f1v') },
      { k: t('keelbase.assistant.note.knowledge.f2k'), v: t('keelbase.assistant.note.knowledge.f2v') },
    ],
  },
  mcp: {
    title: t('keelbase.assistant.note.mcp.title'),
    summary: t('keelbase.assistant.note.mcp.summary'),
    fields: [
      { k: t('keelbase.assistant.note.mcp.f0k'), v: t('keelbase.assistant.note.mcp.f0v') },
      { k: t('keelbase.assistant.note.mcp.f1k'), v: t('keelbase.assistant.note.mcp.f1v') },
      { k: t('keelbase.assistant.note.mcp.f2k'), v: t('keelbase.assistant.note.mcp.f2v') },
      { k: t('keelbase.assistant.note.mcp.f3k'), v: t('keelbase.assistant.note.mcp.f3v') },
    ],
  },
  skill: {
    title: t('keelbase.assistant.note.skill.title'),
    summary: t('keelbase.assistant.note.skill.summary'),
    fields: [
      { k: t('keelbase.assistant.note.skill.f0k'), v: t('keelbase.assistant.note.skill.f0v') },
      { k: t('keelbase.assistant.note.skill.f1k'), v: t('keelbase.assistant.note.skill.f1v') },
      { k: t('keelbase.assistant.note.skill.f2k'), v: t('keelbase.assistant.note.skill.f2v') },
    ],
  },
  session: {
    title: t('keelbase.assistant.note.session.title'),
    summary: t('keelbase.assistant.note.session.summary'),
    fields: [
      { k: t('keelbase.assistant.note.session.f0k'), v: t('keelbase.assistant.note.session.f0v') },
      { k: t('keelbase.assistant.note.session.f1k'), v: t('keelbase.assistant.note.session.f1v') },
    ],
  },
}

const note = computed<Note>(() => NOTES[props.page] ?? { title: '', summary: '' })
</script>
