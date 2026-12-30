# 上游 check-commit-order 改退 4（2026-12-30）

## 结论

- `scripts/check-commit-order.mjs` 的空区间不再返回 3，改返回 `NOT_COVERED_EXIT = 4`（`scripts/check-commit-order.mjs:85`、
  `:543`）。输出文案一字未动（「未覆盖 / NOT COVERED / 0 commit(s) judged」）。
- 与主仓 `KeelBase` 的同义改动对齐：主仓已按本仓 `3153dfed09` 重 vendor，pin 指向该提交。
- 本脚本内**没有**「真错误 ⇒ 3」的路径：用法错误与基线解析失败一律 2，违规 1，干净 0，未覆盖 4。
  3 属于主仓 `check-dependency-scan` 的「意外失败」；「3 不得被当作未覆盖」由 `scripts/gates.mjs:1120` 兜住 ——
  只有声明了 `undecidedExitCode` 的码记「未核验」，其余非零（含 3）仍判红。
- 同时把门禁清单的 `commit-order` 条目声明为 `undecidedExitCode: 4`（`scripts/gates.mjs`），
  刚推完 `origin/main` 等于 HEAD 时这一门记「未核验」，而不是判红。

## 提交与标识

- 本仓提交：`3153dfed093d2fac60637ecb7bba3a99080baf2c`（4 文件：`check-commit-order.mjs`、其 `.test.mjs`、
  `gates.mjs`、`gates.test.mjs`）；双语提交信息、无 `Co-Authored-By`。
- `git rev-parse HEAD:scripts/check-commit-order.mjs` = `7ddfe983815521212d9e0ac5dc6afba8e5c4309c`
- `git show HEAD:scripts/check-commit-order.mjs | sha256sum` = `fd442ffa3d1ba2ae03c2b9102fb4ee813fca864aaf2c6d9bf8eaaf5193eea145`

## 读数

| 范围 | 命令 | 读数 |
| --- | --- | --- |
| 本门用例 | `node --test scripts/check-commit-order.test.mjs` | 12/12 通过 |
| 内建回归 | `node scripts/check-commit-order.mjs --self-test` | 18/18 通过 |
| 全仓脚本测试（CI 同款 glob） | `node --test scripts/*.test.mjs` | 600 tests / 590 通过 / 0 失败 / 10 跳过 / exit 0 |
| 主仓 pin 用例 | 主仓 `node --test scripts/check-commit-order.test.mjs` | 14/14 通过 |
| 主仓全量门禁 | 主仓 `npm run check:all` | 38/38 全过（134.1s） |

## 主仓消费侧

- 主仓提交 `f6b10cff6e9a0a0233e14c088bff56ba03feeb20`：副本按本仓 `3153dfed09` 逐字节重 vendor，
  `check-commit-order.vendor.json` 的 `sourceCommit`/`sha256` 前移，`upstreamSha256` 与 `divergence` 删除。
- **遗留风险**：该上游提交目前只存在于本机检出，**推送之前 `sourceCommit` 在别的克隆里无法核验**；
  推送前若被改写，主仓 pin 会指向不存在的提交（pin 用例只哈希本地副本，仍会绿）。

## 并发说明

- 改动先由同一检出里的并行会话写入并提交（首提 `00ab4d1e`，12:06 重建为 `3153dfed`，内容相同）；
  核验与标识由另一会话完成，期间未重复编辑。主仓侧同样由并行会话在写入后抢先提交，内容逐字核对一致。
- 未推送、未合并。
