# 双语注释重排 · 两处逐行配对（2026-12-09）

状态：**已修复**，提交在本 worktree 的 `bilingual-fix` 分支；**未推送、未合 `main`**。

## 1. 改动

| 文件 | 位置 | 原状 | 改后 |
| --- | --- | --- | --- |
| `scripts/run-one-employee-day-scenarios.mjs` | 步骤 4「消息中心」校验上方（原 507–511，夜跑报 `:509`） | EN / ZH / EN / ZH | 英文 4 行整块在前，中文 2 行整块在后 |
| `scripts/run-negative-business-state-scenarios.mjs` | `RED_CONTROL` 注入块上方（原 260–265，报 `:263`） | EN×2 / ZH / EN×2 / ZH | 英文 4 行整块在前，中文 2 行整块在后 |

两处都只调整注释行顺序，**未改代码、字符串或断言**。两个文件其余注释块均逐块扫过，无同类混排。

## 2. 检查器与读数

检查器是私库的 `scripts/check-bilingual-order.mjs`，本仓没有副本（与 `handoff/abc-a-path-fixes-1127.md` 记录一致）。
它直接读工作区文件，故未提交的改动也能判。

| 检查 | 命令 | 读数 |
| --- | --- | --- |
| 基线（改前） | `node /d/Rain6fish/KeelBase-Private/scripts/check-bilingual-order.mjs --root <worktree>` | 两个文件各 **1 处**（`:509`、`:263`）；全树 **2 处** |
| 改第一个文件后 | 同一命令 | 该文件 0 处；全树剩 `:263` **1 处** |
| 两处都改后 | 同一命令 | 全树 **0 处**（60 056 个块） |
| 两处都改后·窗口模式 | 同一命令加 `--since 2026-12-09` | 判 47 个块，两文件均 **0 处** |

改后 `--strict`（同一 `--root`）不再有本类违规。改前 exit 1 即由这 2 处存量问题导致。

## 3. 校验

- `node --check`：两个文件均 exit 0。
- `git diff --stat`：每笔只动 1 个脚本文件（注释行换位）+ 本说明。
