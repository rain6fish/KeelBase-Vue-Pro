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
# 可用环境变量覆盖：VUEPRO（默认本 worktree）、KEELBASE、JAVA、EVIDENCE、STEPS。
set -euo pipefail

VUEPRO="${VUEPRO:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)}"
KEELBASE="${KEELBASE:-D:/Rain6fish/KeelBase}"
JAVA="${JAVA:-D:/Rain6fish/KeelBase4J}"
EVIDENCE="${EVIDENCE:-D:/Rain6fish/handoff/q5-delivery-1130/evidence}"
STEPS="${STEPS:-checks,e2e,rehearsal,audit}"

exec bash "$KEELBASE/scripts/delivery-baseline.sh" \
  --evidence "$EVIDENCE" \
  --keelbase "$KEELBASE" \
  --java "$JAVA" \
  --vuepro "$VUEPRO" \
  --steps "$STEPS"
