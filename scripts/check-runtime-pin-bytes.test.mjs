#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Keep the artefact-surface reader working when `unzip` itself dies under Git Bash/MSYS: the check must
// fall back to PowerShell's built-in .NET zip reader, read the same entries, and still compare the sha1s
// against the published ones instead of reporting "cannot decide". A child PATH with no `unzip` at all
// proves the fallback; a local HTTP server serves the published sha1s so the comparison can go green.
//
// 钉住产物面的读取器在 Git Bash/MSYS 下 `unzip` 本身死掉时仍能工作：回退到 PowerShell 自带的 .NET
// zip 读取器，读到同样的条目，并继续与发布 sha1 比对，而不是报「判不了」。子进程 PATH 上完全没有
// `unzip` 即可证明回退确实发生；本地 HTTP 服务提供发布 sha1，使比对可以走到绿。
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { execFileSync, spawn } from 'node:child_process'
import { createHash } from 'node:crypto'
import { createServer } from 'node:http'
import { mkdtempSync, readFileSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { delimiter, dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const HERE = dirname(fileURLToPath(import.meta.url))
const SCRIPT = join(HERE, 'check-runtime-pin-bytes.mjs')
const ARTIFACTS = ['keelbase4j-core', 'keelbase4j-protocol', 'keelbase4j-springai']

const pinnedVersion = () => {
  const pom = readFileSync(join(HERE, '..', 'yudao-server', 'pom.xml'), 'utf8')
  return pom.match(/<artifactId>keelbase4j-core<\/artifactId>\s*<version>\s*([^<\s]+)\s*<\/version>/)?.[1]
}

test('a failing unzip falls back to the Windows zip reader', {
  skip: process.platform !== 'win32' ? 'the PowerShell fallback is Windows-only' : false,
}, async () => {
  const version = pinnedVersion()
  assert.ok(version, 'could not read the pinned keelbase4j version from yudao-server/pom.xml')
  const tmp = mkdtempSync(join(tmpdir(), 'pin-bytes-'))
  const fatJar = join(tmp, 'fake-fat.jar')
  try {
    const entries = ARTIFACTS.map((artifact) => `BOOT-INF/lib/${artifact}-${version}.jar`)
    const entryBytes = new Map(entries.map((entry) => [entry, Buffer.from(`content:${entry}`)]))
    // Create the fixture with the same .NET reader the fallback uses, but explicitly named entries so
    // the archive holds `BOOT-INF/lib/...` with forward slashes.
    // 用回退本身要用的 .NET 读取器造夹具，但显式命名条目，使压缩包里是正斜杠的 `BOOT-INF/lib/...`。
    execFileSync('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', [
      'Add-Type -AssemblyName System.IO.Compression.FileSystem',
      '$zip = [System.IO.Compression.ZipFile]::Open($env:KEEL_OUT, "Create")',
      'try { foreach ($name in $env:KEEL_ENTRIES.Split(";")) { $entry = $zip.CreateEntry($name); $stream = $entry.Open(); $bytes = [Text.Encoding]::UTF8.GetBytes("content:" + $name); $stream.Write($bytes, 0, $bytes.Length); $stream.Dispose() } } finally { $zip.Dispose() }',
    ].join('; ')], {
      env: { ...process.env, KEEL_OUT: fatJar, KEEL_ENTRIES: entries.join(';') },
      stdio: 'pipe',
    })
    const sha1s = new Map(ARTIFACTS.map((artifact) => {
      const entry = `BOOT-INF/lib/${artifact}-${version}.jar`
      return [artifact, createHash('sha1').update(entryBytes.get(entry)).digest('hex')]
    }))
    const server = createServer((req, res) => {
      const artifact = ARTIFACTS.find((name) => req.url.includes(`/${name}/`))
      if (artifact && req.url.endsWith('.sha1')) {
        res.writeHead(200)
        res.end(sha1s.get(artifact))
        return
      }
      res.writeHead(404)
      res.end()
    })
    await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve))
    try {
      const { port } = server.address()
      // Async spawn: the in-process HTTP server above cannot answer while spawnSync blocks the loop.
      // Give the child no `unzip` at all (only System32 is on its PATH, where PowerShell lives), so the
      // check must take its fallback rather than reporting "cannot decide".
      //
      // 异步 spawn：上面的进程内 HTTP 服务在 spawnSync 阻塞事件循环时无法应答。
      // 子进程的 PATH 上没有任何 `unzip`（只有 PowerShell 所在的 System32），故检查必须走回退，
      // 而不是报「判不了」。
      const windowsDir = process.env.SystemRoot ?? 'C:\\Windows'
      const childPath = [
        join(windowsDir, 'System32'),
        join(windowsDir, 'System32', 'WindowsPowerShell', 'v1.0'),
      ].join(delimiter)
      const result = await new Promise((resolve) => {
        const child = spawn(process.execPath, [SCRIPT, '--jar', fatJar, '--repo', `http://127.0.0.1:${port}`], {
          cwd: HERE,
          env: { ...process.env, PATH: childPath },
        })
        let output = ''
        child.stdout.on('data', (chunk) => { output += chunk })
        child.stderr.on('data', (chunk) => { output += chunk })
        child.on('close', (status) => resolve({ status, output }))
      })
      assert.equal(result.status, 0, `exit ${result.status}:\n${result.output}`)
      assert.match(result.output, /matches the bytes actually resolved/, `the comparison did not go green:\n${result.output}`)
      assert.match(result.output, /via PowerShell/, `the reading does not name the fallback:\n${result.output}`)
    } finally {
      server.close()
    }
  } finally {
    rmSync(tmp, { recursive: true, force: true })
  }
})
