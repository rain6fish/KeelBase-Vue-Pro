# S4 customer-environment stack merged into local main — 2026-12-05 / S4 客户环境自足栈并入本地 main · 2026-12-05

## English

**What.** `claude/s4-customer-compose-1204` (`597d5e99d1`) was merged into local `main` with `--no-ff` as `5217191887`. Seven new files under `deploy/customer-env/` (+782): `.env.example`, `.gitattributes`, `.gitignore`, `README.md`, `bootstrap-db.sh`, `docker-compose.yml`, `nginx.conf`. `git merge-tree` rehearsal reported no conflict and the `ort` merge applied cleanly.

**Contents.** A self-contained customer environment (own PG/Redis/network, nginx, env template) with the LF attributes and the keelbase-profile fix carried by the branch's three commits (`9817ab0481`, `a61b01ca9d`, `597d5e99d1`).

**Checks.** `git diff --check` clean; `bash -n deploy/customer-env/bootstrap-db.sh` passes; all seven files are LF in both index and working tree.

**Not done.** The stack was not started (daytime docker guard). Its real-stack verification stays with the S8 rehearsal, whose handbook plans ports 48182/18080/54329/56389 in the 21:30–23:00 window.

**State.** Local `main` is `5217191887`, four commits ahead of `origin/main` `01c71498c6` (this merge plus the branch's three commits). Nothing was pushed; no tag. The merge was executed while the main worktree `delivery-merge-main-1204` still existed; that worktree was removed and the primary checkout switched to `main` by another session during this task, so this record was written in the primary checkout.

## 中文

**做了什么。** 把 `claude/s4-customer-compose-1204`（`597d5e99d1`）以 `--no-ff` 合入本地 `main`，合并提交 `5217191887`。`deploy/customer-env/` 下新增七个文件（+782）：`.env.example`、`.gitattributes`、`.gitignore`、`README.md`、`bootstrap-db.sh`、`docker-compose.yml`、`nginx.conf`。`git merge-tree` 预演无冲突，`ort` 合并干净落地。

**内容。** 一套自足的客户环境（自有 PG/Redis/网络、nginx、env 模板），加上该分支三笔提交（`9817ab0481`、`a61b01ca9d`、`597d5e99d1`）带来的 LF 属性与 keelbase profile 修复。

**校验。** `git diff --check` 干净；`bash -n deploy/customer-env/bootstrap-db.sh` 通过；七个文件在索引与工作树中都是 LF。

**未做。** 没有起栈（白天 docker 守卫）。真栈验证留给 S8 排练，手册规划的端口是 48182/18080/54329/56389，窗口 21:30–23:00。

**状态。** 本地 `main` 为 `5217191887`，领先 `origin/main` `01c71498c6` 四笔（本次合并加分支三笔）。未推送、未打 tag。合并执行时 main worktree `delivery-merge-main-1204` 仍在；该 worktree 随后被另一会话移除、主检出被切到 `main`，故本记录写于主检出。
