# `_run/` 与今日忽略条目 · 已跟踪件核验（2026-12-29）

状态：只读核验。未改 `.gitignore`、未删任何文件、未推送。

## 结论

- `_run/` **没有盲区**：`git ls-files | grep '_run/'` 0 命中；检出里也没有 `_run/` 目录
  （两个 seed 脚本的默认 journal 已改到仓外 `../_run/`）。
- 更广的判据（覆盖 `.gitignore` + `.git/info/exclude` + 全局 ignore）：`git ls-files -ci --exclude-standard`
  → **0 行**。全仓没有任何「已跟踪但被忽略规则命中」的文件，`70af56d910` 加的 `_run/` 不会形同虚设。
- `git check-ignore -v _run/` → `.gitignore:50:_run/`（规则生效）。
- `.claude/`：仓内 0 个跟踪件，故不存在同型盲区。但它的忽略来自**本机**来源而非仓内 `.gitignore`：
  `.git/info/exclude`（`**/.claude/worktrees/`、`scheduled_tasks.json` 等）与全局
  `C:/Users/6fish/.config/git/ignore`（`**/.claude/settings.local.json`）。新克隆没有这两份，
  将来若要把 `.claude` 运行时文件在**所有克隆**里都挡在提交外，需要写进仓内 `.gitignore`；当前没有可卷的文件。
- 今日另一条（`docs/intro/keelbase-project-intro.html`）：兄弟便签称已加 `.gitignore:75` 并提交
  `4fc49de8`，但本仓查无此提交（`git cat-file -e 4fc49de8` 失败，`git log --all -- .gitignore` 无此笔），
  `.gitignore` 也没有该行；`docs/intro/` 与 `scripts/video/build-intro.mjs` 在本检出**都不存在**。
  ⇒ 该条目对本仓不适用/未落地，当前没有文件可被卷进提交，不构成今晚推送风险；疑似是另一仓的改动，
  不要把那份 `.gitignore` 当成已在 main。

## 依据命令

```text
git ls-files | grep '_run/'                      # 无输出
git ls-files -ci --exclude-standard              # 无输出
git check-ignore -v _run/                        # .gitignore:50:_run/
git status --short                               # 干净
```

## 边界

只读；未改忽略规则、未动索引。
