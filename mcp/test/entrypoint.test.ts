import assert from "node:assert/strict"
import { spawnSync } from "node:child_process"
import { mkdtempSync, rmSync, symlinkSync, writeFileSync } from "node:fs"
import { tmpdir } from "node:os"
import { join } from "node:path"
import { test, type TestContext } from "node:test"
import { fileURLToPath } from "node:url"

const entryUrl = new URL("../src/index.ts", import.meta.url)
const mcpRoot = new URL("../", import.meta.url)
const initialize = JSON.stringify({
  jsonrpc: "2.0",
  id: 1,
  method: "initialize",
  params: {
    protocolVersion: "2025-11-25",
    capabilities: {},
    clientInfo: { name: "entrypoint-test", version: "1.0.0" },
  },
}) + "\n"

function testDir(t: TestContext): string {
  const dir = mkdtempSync(join(tmpdir(), "lifeup-mcp-entrypoint-"))
  t.after(() => rmSync(dir, { recursive: true, force: true }))
  return dir
}

function runEntry(entry: string): string {
  const result = spawnSync(process.execPath, ["--import", "tsx", entry], {
    cwd: mcpRoot,
    env: { ...process.env, LIFEUP_TIMEOUT_MS: "30000" },
    input: initialize,
    encoding: "utf8",
    timeout: 5000,
  })
  assert.ifError(result.error)
  assert.equal(result.status, 0, result.stderr)
  return result.stdout
}

test("the lifeup-mcp bin symlink starts the stdio server", (t) => {
  const bin = join(testDir(t), "lifeup-mcp")
  symlinkSync(fileURLToPath(entryUrl), bin)

  const stdout = runEntry(bin).trim()
  assert.notEqual(stdout, "", "the server exited without an initialize response")
  const response = JSON.parse(stdout)
  assert.equal(response.id, 1)
  assert.equal(response.result.serverInfo.name, "lifeup")
})

test("importing the MCP entrypoint from another index.js does not start stdio", (t) => {
  const dir = testDir(t)
  const importer = join(dir, "index.js")
  writeFileSync(join(dir, "package.json"), '{"type":"module"}')
  writeFileSync(importer, `import { createServer } from ${JSON.stringify(entryUrl.href)}\nconsole.log(typeof createServer)\n`)

  assert.equal(runEntry(importer).trim(), "function")
})
