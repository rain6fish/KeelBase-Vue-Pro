// SPDX-License-Identifier: Apache-2.0
//
// Asserts every PostgreSQL launch path pins both datasources to Hikari. On PostgreSQL, Druid answers
// "this statement has already been closed" (2026-10-09), and no Druid property can change that; the
// fix is the pool swap, so both master and slave must carry it. `run-server.sh` is exercised through a
// fake `java` so the assertion reads the argv it really builds; the two compose files are read as text
// and only non-comment lines count.
//
// Run with: node --test scripts/run-server-pool.test.mjs
//
// 断言每条 PostgreSQL 启动路径都把两个数据源钉在 Hikari 上。Druid 在 PostgreSQL 上会报
// 「这个 statement 已经被关闭」（2026-10-09），且任何 Druid 属性都改不动它；修法就是换池，故主库与
// 从库都必须带上。`run-server.sh` 经一枚假的 `java` 捕获真实 argv；两份 compose 按文本读取，只数
// 非注释行。
//
// 运行：node --test scripts/run-server-pool.test.mjs
import test from 'node:test';
import assert from 'node:assert/strict';
import { chmodSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawnSync } from 'node:child_process';

const here = dirname(fileURLToPath(import.meta.url));
const script = resolve(here, 'run-server.sh');
const HIKARI = 'com.zaxxer.hikari.HikariDataSource';

function fakeJdkHome() {
  const home = mkdtempSync(join(tmpdir(), 'keelbase-fake-jdk-'));
  mkdirSync(join(home, 'bin'), { recursive: true });
  const java = join(home, 'bin', 'java');
  writeFileSync(
    java,
    [
      '#!/usr/bin/env bash',
      'if [ "${1:-}" = "-version" ]; then',
      '  echo \'openjdk version "25.0.1" 2025-10-21\' >&2',
      '  exit 0',
      'fi',
      'for a in "$@"; do printf \'%s\\n\' "$a"; done',
      '',
    ].join('\n'),
  );
  chmodSync(java, 0o755);
  return home;
}

function startArgs() {
  const home = fakeJdkHome();
  try {
    const run = spawnSync('bash', [script], {
      encoding: 'utf8',
      env: { ...process.env, KEELBASE_SKIP_RUNTIME_BYTES: '1', KEELBASE_JDK25: home },
      timeout: 60_000,
    });
    assert.equal(run.status, 0, `run-server.sh exited ${run.status}: ${run.stderr}`);
    return run.stdout.split(/\r?\n/);
  } finally {
    rmSync(home, { recursive: true, force: true });
  }
}

test('run-server.sh pins master and slave to Hikari', () => {
  const args = startArgs();
  assert.ok(args.includes('-jar'), `expected a java -jar invocation, got: ${args.join(' ')}`);
  for (const name of ['master', 'slave']) {
    assert.ok(
      args.includes(`--spring.datasource.dynamic.datasource.${name}.type=${HIKARI}`),
      `expected ${name} on Hikari, got: ${args.join(' ')}`,
    );
  }
});

for (const file of ['../deploy/demo-ecs/docker-compose.yml', '../deploy/customer-env/docker-compose.yml']) {
  test(`${file} pins master and slave to Hikari`, () => {
    const lines = readFileSync(resolve(here, file), 'utf8')
      .split(/\r?\n/)
      .map((line) => line.trim())
      .filter((line) => line && !line.startsWith('#'));
    for (const name of ['master', 'slave']) {
      assert.ok(
        lines.some((line) => line.includes(`datasource.${name}.type=${HIKARI}`)),
        `expected ${name} on Hikari in ${file}`,
      );
    }
  });
}
