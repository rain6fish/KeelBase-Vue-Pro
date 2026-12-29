# VP 环境说明（2026-12-29）

用途：把两个会被误当成缺陷的环境现象记在一处，下一个会话查「`/ai/chat` 404」「找不到助手入口」
「接口怎么打到 404」时先读这里。只记现象与出处，不改代码。

## 1. `/ai/chat` 返回 404 属预期

- 它是 `D52 ①` 停用的旧应用面：`sql/keelbase-ai-app-surface-off.sql:33-49` 按 component 把
  `ai/chat/index/index.vue` 等菜单置 `status=1`；`keelbase-ui/host-patches/0001-our-ui.patch:1034`
  删掉了指向 `/ai/chat` 的快捷入口，同补丁 `:585-600` 删了 `/im` 路由。
- 所以**页面路由 `/ai/chat` 不存在不是缺陷**。助手入口实际是**顶栏机器人图标**
  （`ri:robot-2-line`，无文字标签），点开右侧抽屉；定位与产物证据见
  `handoff/assistant-entry-locate-20261229.md`。
- 别把两件事混了：GET `/ai/chat`（旧页面）已下线；POST `/ai/chat`（运行时 AI 回路端点）仍在
  根路径应答 —— nginx 与本地预览脚本都按方法区分（`deploy/demo-ecs/admin-nginx.conf:81-84`、
  `scripts/serve-host-ui.mjs:67-73`）。

## 2. 根路径 vs `/admin-api` 前缀（本批所说的 Q-10 那条）

- 宿主（yudao 后台）的接口在 `/admin-api`、`/app-api` 之下；KeelBase 运行时自己的面挂在
  **站点根路径**：`/ai/...`、`/app/capabilities`、`/app/provenance`、`/audit/...`。见
  `keelbase-ui/host-overlay/src/keelbase/runtime.ts:5-10,14-17`、
  `deploy/demo-ecs/admin-nginx.conf:77-84`、`deploy/demo-ecs/README.zh-CN.md:154`。
- 因此拿 `/admin-api/ai/chat` 之类去探测会 404，但那不代表运行时缺这个面 —— 换到根路径再试。
- 注意：审计页六问里的「Q-10」是另一件事（「窗口没读到 ≠ 没有写下」，见 `sixQuestions.mjs`）；
  本条只是沿用编号指环境前缀，不要互相代入。

## 3. 端口

- `scripts/dev-up.sh:50` 默认端口是 **48191**（`PORT` 可覆盖）；仓里出现的 18111 只是
  `scripts/run-pay-wallet-scenarios.mjs:23` 的 `HOST_URL` 示例。
- 18111 上的「UI 壳」若跑的是本仓 `scripts/serve-host-ui.mjs`，未知 GET 会走 SPA 兜底返回
  `index.html`（`:149`），此时 `/ai/chat` 表现为**前端路由的 404 页**而不是 HTTP 404；若是
  货真价实的 HTTP 404，说明该实例不是这个脚本，或跑的是旧 dist-prod（核对方法见
  `handoff/assistant-entry-locate-20261229.md` §关于 18111）。

## 4. 18111 服务的是哪份产物（2026-12-29 白天补充）

- **当前没有 18111 监听**（`Get-NetTCPConnection -LocalPort 18111 -State Listen` 为空），所以这一节
  是**凭据归纳**，不是现场读数；栈起后再按文末判据一眼复核。
- **唯一有记录的 18111 启动**：`g4-q11-20261228.md` §八——本会话用
  `serve-host-ui.mjs --dir target/yudao-ui-admin-vue3/dist-prod --port 18111 --backend http://127.0.0.1:48291`
  起静态壳，页面读数取自 `http://localhost:18111`。⇒ **18111 跑的是 `dist-prod`。**
- `scripts/serve-host-ui.mjs` 的**默认目录就是 `dist-prod`**（`:43`，用法注释在 `:27`；默认端口
  18099、默认后端 `127.0.0.1:48080`）。全仓没有第二种启动方式默认指向 `dist`：runbook
  （`handoff/ai1-deployment-runbook-1205.md:607`）也显式传 `--dir …/dist-prod`。
- 两份产物对照（本文件同上读于 2026-12-29 白天）：

| 项 | `target/yudao-ui-admin-vue3/dist` | `target/yudao-ui-admin-vue3/dist-prod` |
|---|---|---|
| `index.html` 文件时间 | 2026-12-17 13:28:28 | **2026-12-28 19:24:08** |
| 页面标题 | `芋道管理系统` | **`KeelBase`** |
| 入口脚本 | `/assets/index-B_GuOfrO.js` | **`/assets/index-BDKBv4Ng.js`** |
| 文件数 | 2621 | 2627 |
| 助手入口 | 有（`AssistantDrawer-C_2mO0PG.js`；`Layout-h-J4ESGY.js` 含 `AssistantDrawer` 与 `ri:robot-2-line`） | 有（`AssistantDrawer-BEXtELiE.js`；`Layout-B6nr7rJy.js` 同含两串） |

- 差异范围：去掉内容哈希后的逻辑分片名基本一致，唯一的集合差是 `rolldown-*.js`（打包运行时块）只在
  `dist-prod` 里；其余差别是重建后的内容哈希与页面标题、以及 6 个文件的增减。**不是「一份有助手、一份
  没有」**——12-17 的 `dist` 也带入口。
- 结论：18111（2026-12-28 那次）服务的是 `dist-prod`，**构建于 2026-12-28 19:24:08**，助手入口在这份
  里。栈起后复核：`curl` 18111 的 `index.html`，标题 `KeelBase` + 入口 `index-BDKBv4Ng.js` ⇒ 当前
  `dist-prod`；标题 `芋道管理系统` + 入口 `index-B_GuOfrO.js` ⇒ 误用了旧 `dist`。

## 读数（2026-12-29 07:31 墙钟）

- 双语注释顺序检查器：
  `node /d/Rain6fish/KeelBase-Private/scripts/check-bilingual-order.mjs --since=2026-12-28 --strict`
  ⇒ **0 findings / exit 0**（76 块 / 6 仓）。
- HEAD 读于 07:31：`20a12e504b`。同日 07:28:59 那笔提交被钩子改写过时间戳，SHA 会漂；
  引用时带上读取时刻。
