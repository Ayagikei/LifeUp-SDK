#!/usr/bin/env node
import { readFileSync } from "node:fs"
import { realpath } from "node:fs/promises"
import { pathToFileURL } from "node:url"
import { McpServer } from "@modelcontextprotocol/server"
import { serveStdio } from "@modelcontextprotocol/server/stdio"
import { resolveRequestTimeoutMs } from "./config.js"
import { SERVER_INSTRUCTIONS, skillsDir } from "./help.js"
import { Session } from "./session.js"
import { registerTools } from "./tools.js"

const { version } = JSON.parse(readFileSync(new URL("../package.json", import.meta.url), "utf8"))

function createServer(): McpServer {
  const server = new McpServer({
    name: "lifeup",
    version,
    title: "LifeUp Cloud",
    description: SERVER_INSTRUCTIONS,
  })

  const session = new Session()
  registerTools(server, session)
  return server
}


export { createServer, skillsDir }

if (import.meta.main ?? (await isMainEntry(process.argv[1]))) {
  try {
    resolveRequestTimeoutMs()
  } catch (error) {
    console.error(error instanceof Error ? error.message : String(error))
    process.exit(1)
  }
  serveStdio(() => createServer())
}

// Older Node releases lack import.meta.main, and npm bin paths can be symlinks.
async function isMainEntry(entry: string | undefined): Promise<boolean> {
  if (!entry) return false
  if (pathToFileURL(entry).href === import.meta.url) return true
  const resolved = await realpath(entry).catch(() => undefined)
  return resolved !== undefined && pathToFileURL(resolved).href === import.meta.url
}
