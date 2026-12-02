#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# One command for the delivery-line half of the Q5 reproducible delivery baseline. It reuses the
# repository-level script and re-implements no criterion.
#
# 一条命令跑 Q5 可复现交付基线的交付线半。它复用仓级脚本，不重新实现任何判据。
#
# Recorded run: 2026-11-30, exit 0, six criteria PASS; see README.md in this directory.
# 记录的运行：2026-11-30，exit 0，六项判据全过；见本目录 README.md。
#
# Environment overrides: VUEPRO (default: this worktree), KEELBASE, JAVA, EVIDENCE, STEPS.
# STEPS defaults to `all` — the script's own default, all five steps (ci, checks, e2e, rehearsal,
# audit), so one run also reads the audit acceptance's R1–R8 instead of narrowing to the four delivery
# steps. The wrapper re-implements nothing; it only forwards.
#
# 可用环境变量覆盖：VUEPRO（默认本 worktree）、KEELBASE、JAVA、EVIDENCE、STEPS。STEPS 默认 `all`
# —— 脚本自己的默认，即五步全跑（ci、checks、e2e、rehearsal、audit），于是一次运行也读审计验收的
# R1–R8，而不是收窄成交付四项。包装不重新实现任何东西，只转发。
set -euo pipefail

VUEPRO="${VUEPRO:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)}"
KEELBASE="${KEELBASE:-D:/Rain6fish/KeelBase}"
JAVA="${JAVA:-D:/Rain6fish/KeelBase4J}"
EVIDENCE="${EVIDENCE:-D:/Rain6fish/handoff/q5-delivery-1130/evidence}"
STEPS="${STEPS:-all}"

exec bash "$KEELBASE/scripts/delivery-baseline.sh" \
  --evidence "$EVIDENCE" \
  --keelbase "$KEELBASE" \
  --java "$JAVA" \
  --vuepro "$VUEPRO" \
  --steps "$STEPS"
