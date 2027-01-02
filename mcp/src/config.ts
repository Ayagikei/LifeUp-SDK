import { chmod, mkdir, readFile, writeFile } from "node:fs/promises"
import { isIPv6 } from "node:net"
import { homedir } from "node:os"
import { dirname, join } from "node:path"
import type { CloudEndpoint } from "./discover.js"

export type PersistedConfig = {
  host?: string
  port?: number
  token?: string
}

export function configPath(): string {
  return process.env.LIFEUP_MCP_CONFIG ?? join(homedir(), ".lifeup-mcp.json")
}

export function parseHostInput(input: string): CloudEndpoint {
  const value = input.trim()
  const trimmed = isIPv6(value) ? `[${value}]` : value
  const withScheme = trimmed.includes("://") ? trimmed : `http://${trimmed}`
  const url = new URL(withScheme)
  const port = url.port ? Number(url.port) : 13276
  if (!url.hostname || !Number.isInteger(port)) {
    throw new Error(`Invalid LIFEUP_HOST: ${input}`)
  }
  return { host: url.hostname, port, name: "direct" }
}

export async function loadConfig(): Promise<PersistedConfig> {
  try {
    return JSON.parse(await readFile(configPath(), "utf8")) as PersistedConfig
  } catch {
    return {}
  }
}

export async function saveConfig(config: PersistedConfig): Promise<void> {
  const path = configPath()
  await mkdir(dirname(path), { recursive: true })
  await writeFile(path, `${JSON.stringify(config, null, 2)}\n`, { encoding: "utf8", mode: 0o600 })
  await chmod(path, 0o600)
}

export function envHost(): CloudEndpoint | undefined {
  const raw = process.env.LIFEUP_HOST
  return raw ? parseHostInput(raw) : undefined
}

export function envToken(): string | undefined {
  return process.env.LIFEUP_TOKEN || undefined
}

export function boundToken(config: PersistedConfig, endpoint: CloudEndpoint): string | undefined {
  if (!config.token) return undefined
  if (config.host !== endpoint.host || config.port !== endpoint.port) return undefined
  return config.token
}

export function resolveToken(
  input: { token?: string },
  saved: PersistedConfig,
  endpoint: CloudEndpoint,
): string | undefined {
  if (input.token !== undefined) return input.token || undefined
  return envToken() ?? boundToken(saved, endpoint)
}

export function tokenToPersist(
  input: { token?: string },
  saved: PersistedConfig,
  endpoint: CloudEndpoint,
): string | undefined {
  if (input.token !== undefined) return input.token || undefined
  return boundToken(saved, endpoint)
}

export const DEFAULT_REQUEST_TIMEOUT_MS = 30_000
export const MAX_REQUEST_TIMEOUT_MS = 120_000

export function assertRequestTimeoutMs(value: number, label = "timeoutMs"): number {
  if (typeof value !== "number" || !Number.isSafeInteger(value) || value < 1 || value > MAX_REQUEST_TIMEOUT_MS) {
    throw new Error(`Invalid ${label}: ${String(value)}. Expected a positive integer from 1 to 120000.`)
  }
  return value
}

export function resolveRequestTimeoutMs(raw: string | undefined = process.env.LIFEUP_TIMEOUT_MS): number {
  if (raw === undefined) return DEFAULT_REQUEST_TIMEOUT_MS
  if (!/^[1-9]\d*$/.test(raw)) {
    throw new Error(`Invalid LIFEUP_TIMEOUT_MS: ${JSON.stringify(raw)}. Expected a positive integer from 1 to 120000.`)
  }
  return assertRequestTimeoutMs(Number(raw), "LIFEUP_TIMEOUT_MS")
}
