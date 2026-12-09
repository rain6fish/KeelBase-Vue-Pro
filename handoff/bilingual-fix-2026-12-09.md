# 双语注释重排 · run-one-employee-day-scenarios.mjs（2026-12-09）

状态：**已修复**，提交在本 worktree 的 `bilingual-fix` 分支；**未推送、未合 `main`**。

## 1. 改动

- 文件：`scripts/run-one-employee-day-scenarios.mjs`
- 位置：步骤 4「消息中心」校验上方的注释块（原 507–511 行，夜跑报 `:509`）。
- 原状：EN / ZH / EN / ZH **逐行配对**（`[interleaved]`）。
- 改后：英文两段（4 行）自成一整块在前，中文两段自成一整块在后。只调整注释行顺序，
  **未改代码、字符串或断言**。
- 同文件其余注释块：逐块扫过，无同类混排。

## 2. 检查器与读数

检查器是私库的 `scripts/check-bilingual-order.mjs`，本仓没有副本（与 `handoff/abc-a-path-fixes-1127.md` 记录一致）。
它直接读工作区文件，故未提交的改动也能判。

| 检查 | 命令 | 读数 |
| --- | --- | --- |
| 基线（改前） | `node /d/Rain6fish/KeelBase-Private/scripts/check-bilingual-order.mjs --root <worktree>` | 该文件 **1 处**：`:509 [interleaved]`；全树 **2 处** |
| 复验（改后） | 同一命令 | 该文件 **0 处**；全树剩 **1 处** |
| 复验（提交后·窗口模式） | 同一命令加 `--since 2026-12-09` | 判 47 个块，该文件 **0 处**；1 处仍在上述另一文件 |

全树剩下的 1 处位于 `scripts/run-negative-business-state-scenarios.mjs:263`（`[interleaved]`），
属**另一文件、存量问题**，超出本次「只限本文件」的范围，未改动。

`--strict` 模式全树 exit 1 由存量问题导致；对本文件的判读以逐文件读数为准（0 找见）。

## 3. 校验

- `node --check scripts/run-one-employee-day-scenarios.mjs`：exit 0。
- `git diff --stat`：1 file changed，1 insertion / 1 deletion（仅注释行换位）。
