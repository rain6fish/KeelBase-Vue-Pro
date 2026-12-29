# 助手入口定位（2026-12-29 白天批次）

状态：**只定位，未改 build 脚本、未改产物、未重建。** HEAD `709dc75a0d`，树在本批次前干净。

结论三选一：**另有原因**（既不是「漏打包」，也不是「补丁没打」）。

## 结论

- 构建链确实把 `keelbase-ui/host-overlay` 打进产物：`scripts/build-host-ui.sh:374-393` 先把 overlay 的每个文件
  复制进检出，`:395-406` 逐个 `git apply` `host-patches/*.patch`，`:519` 才跑 `build:prod`。三个助手组件都在
  overlay 里（`src/views/keelbase/assistant/AssistantDrawer.vue`、`AssistantPanel.vue`、`AssistantPageNote.vue`
  + `src/keelbase/assistantApi.ts`）。
- 补丁 `0001-our-ui.patch` 在顶栏 `ToolHeader.vue` 挂载了抽屉：导入见 `:359`，入口图标见 `:405-407`，
  `<AssistantDrawer v-model=… />` 见 `:426`。打补丁后的检出源码可印证：`ToolHeader.vue:6`（import）、
  `:110`（`ri:robot-2-line` 图标）、`:143`（抽屉挂载）。
- 产物里**都在**（`target/yudao-ui-admin-vue3/dist-prod`，构建于 2026-12-28 19:24）：
  `assets/AssistantDrawer-BEXtELiE.js`、`assets/AssistantPanel--f571OdK.js`、`assets/AssistantPageNote-Bj7rWiLu.js`；
  且 `assets/Layout-B6nr7rJy.js` 同时含字符串 `AssistantDrawer` 与 `ri:robot-2-line` —— 即「顶栏机器人图标入口 +
  抽屉」都编进了主布局分片。
- 入口是**图标**（`ri:robot-2-line`，线描机器人），**没有文字标签**；而 `/ai/chat` 是 `D52 ①` 停用的**旧路由/旧快捷
  入口**（`sql/keelbase-ai-app-surface-off.sql:33-49` 把 `ai/chat/index/index.vue` 等菜单 `status=1`；
  `0001-our-ui.patch:1031-1036` 删掉了指向 `/ai/chat` 的「AI 大模型」快捷入口，`:584-615` 删了 `/im` 路由）。
  所以「`/ai/chat` 404」是**旧路由已下线**的预期结果，不等于助手入口缺失。

## 证据（file:line）

| 判断项 | 证据 |
| --- | --- |
| overlay 被打进检出 | `scripts/build-host-ui.sh:271-273`（OVERLAY/PATCHES/REMOVALS 变量）、`:374-393`（逐文件 cp 进 `$UI_DIR`）、`:386-390`（放不进去则 `exit 1`，不再静默） |
| 补丁在构建中被应用 | `scripts/build-host-ui.sh:395-406`（`git apply --check` 后 `git apply`，贴不上即 `exit 1`） |
| 助手组件在 overlay | `keelbase-ui/host-overlay/src/views/keelbase/assistant/{AssistantDrawer,AssistantPanel,AssistantPageNote}.vue`、`src/keelbase/assistantApi.ts` |
| 出口挂载点 | `keelbase-ui/host-patches/0001-our-ui.patch:359`（import）、`:405-407`（入口 div + `Icon … icon="ri:robot-2-line"`）、`:426`（`<AssistantDrawer/>`）；源码 `ToolHeader.vue:6/110/143` |
| 产物含入口与抽屉 | `dist-prod/assets/AssistantDrawer-BEXtELiE.js`；`dist-prod/assets/Layout-B6nr7rJy.js` 命中 `AssistantDrawer` 与 `ri:robot-2-line`；`index.html` 构建时间 2026-12-28 19:24 |
| `/ai/chat` 是停用旧路由 | `sql/keelbase-ai-app-surface-off.sql:33-49`（`D52 ①`，按 component 关 ai 模块菜单）；`0001-our-ui.patch:1031-1036`、`:584-615` |

## 关于 18111（真栈，本次不碰）

- `scripts/dev-up.sh:50` 默认端口是 **48191**（`PORT` 可覆盖），不是 18111；18111 在本仓只出现在
  `scripts/run-pay-wallet-scenarios.mjs:23` 的 `HOST_URL` 示例里。
- `yudao-server` 是**只提供接口**的后端：本仓 `yudao-server/`/`yudao-framework/` 里没有 `addResourceHandler`
  / `forward:/index.html` 一类的 SPA 兜底（grep 无命中），也没有 `static` 资源目录。故 18111 上的「UI 壳」必是
  另一个静态/预览服务。
- `scripts/serve-host-ui.mjs:149` 对**未知 GET 走 SPA 兜底**、返回 `index.html`（HTTP 200）；且 `:67-73` 明确
  `/ai/chat` 的 GET 是**页面**、不被当作 API。换言之若 18111 用的是该脚本，`/ai/chat` 不会是 HTTP 404，而是
  前端路由的 404 页。
- 窗口外核对方法（本批次不做）：`curl` 18111 的 `index.html`，看它引用的 `Layout-*.js` 是否含 `ri:robot-2-line`、
  是否引用 `AssistantDrawer-*.js`。没有 ⇒ 该实例跑的是**早于 2026-12-28 19:24 的旧 dist-prod**。

## 若要处置（停在这里等确认）

- **构建层无需改**：现有证据不支持「漏打包」或「补丁没打」。
- 可选动作：把 18111 实例切到当前 `dist-prod`（重新部署）。代价：一次部署；回滚判据：保留上一份 dist，
  线上异常即回切到旧那份。
- 走查口径更正：助手入口是**顶栏的机器人图标**（`ri:robot-2-line`），点开右侧抽屉；不再有 `/ai/chat` 页面入口。
  之前「找不到入口」很可能是按旧 URL / 找文字按钮，而不是看顶栏图标。
