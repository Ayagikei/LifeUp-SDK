import { LifeUpClient } from "./client.js"
import {
  DEFAULT_REQUEST_TIMEOUT_MS,
  envHost,
  loadConfig,
  saveConfig,
  parseHostInput,
  resolveRequestTimeoutMs,
  resolveToken,
  tokenToPersist,
} from "./config.js"
import { discoverCloud, type CloudEndpoint } from "./discover.js"
import {
  acceptCloudDiagnostics,
  classifyCloudError,
  localDiagnostics,
  type DiagnosticsReport,
} from "./diagnostics.js"
import { versionAdvice } from "./versions.js"

export type CloudInfo = {
  capabilities?: string[]
  appVersion?: number
  appVersionName?: string
  apiVersion?: number
  cloudVersion?: number
  cloudVersionName?: string
}

export type SessionStatus = {
  connected: boolean
  host?: string
  port?: number
  name?: string
  tokenSet: boolean
  eventWs?: boolean
  eventsSubscribed?: boolean
  lastError?: string
  info?: CloudInfo
  update?: string[]
}

export function withDiscoveredName(parsed: CloudEndpoint, discovered: CloudEndpoint[]): CloudEndpoint {
  return discovered.find((item) => item.host === parsed.host && item.port === parsed.port) ?? parsed
}

export class Session {
  client: LifeUpClient | undefined
  lastError: string | undefined
  private endpoint: CloudEndpoint | undefined
  private discovered: CloudEndpoint[] = []
  private eventWs = false
  private eventSub: { close: () => void } | undefined
  private pushed: import("./client.js").CloudEvent[] = []
  private info: CloudInfo | undefined

  status(): SessionStatus {
    const update = versionAdvice(this.info)
    return {
      connected: this.client != null,
      host: this.client?.host,
      port: this.client?.port,
      name: this.endpoint?.name,
      tokenSet: Boolean(this.client?.token),
      eventWs: this.eventWs,
      eventsSubscribed: this.eventSub != null,
      lastError: this.lastError,
      info: this.info,
      update: update.length ? update : undefined,
    }
  }

  rememberDiscover(found: CloudEndpoint[]): void {
    this.discovered = found
  }

  requireClient(): LifeUpClient {
    if (!this.client) {
      throw new Error("Not connected. Call discover or connect first.")
    }
    return this.client
  }

  supports(capability: string): boolean {
    const capabilities = this.info?.capabilities
    return Array.isArray(capabilities) && capabilities.includes(capability)
  }

  requireCapability(capability: string): void {
    if (!this.supports(capability)) {
      throw new Error(`Connected /info does not advertise ${capability}. No request sent. Check versions and reconnect.`)
    }
  }

  async connect(input: { host?: string; token?: string } = {}): Promise<CloudEndpoint> {
    const saved = await loadConfig()
    const endpoint = await this.resolveEndpoint(input.host, saved)
    const token = resolveToken(input, saved, endpoint)
    const client = new LifeUpClient(endpoint.host, endpoint.port, token)
    let info: CloudInfo
    try {
      info = await client.get<CloudInfo>("/info")
      await saveConfig({
        host: endpoint.host,
        port: endpoint.port,
        token: tokenToPersist(input, saved, endpoint),
      })
    } catch (error) {
      this.lastError = error instanceof Error ? error.message : String(error)
      throw error
    }
    this.eventSub?.close()
    this.eventSub = undefined
    this.pushed = []
    this.eventWs = false
    this.info = info
    this.client = client
    this.endpoint = endpoint
    this.lastError = undefined
    return endpoint
  }

  private checkEventClient(client: LifeUpClient): void {
    if (this.client !== client) throw new Error("Cloud connection changed. Request events again on the current connection.")
  }

  async listEvents(after: number, limit: number) {
    const client = this.requireClient()
    const page = await client.listEvents(after, limit)
    this.checkEventClient(client)
    this.eventWs = page.eventWs
    return page
  }

  async setEventSubscription(on: boolean, after: number) {
    const client = this.requireClient()
    const page = await client.listEvents(after, 1)
    this.checkEventClient(client)
    this.eventWs = page.eventWs
    this.eventSub?.close()
    this.eventSub = undefined
    if (!on) return { subscribed: false, eventWs: this.eventWs, pushed: this.pushed, broadcasts: page.broadcasts }
    if (!page.eventWs) {
      return { subscribed: false, eventWs: false, error: "Cloud WebSocket event push is off. Use list_events or enable the Cloud setting.", broadcasts: page.broadcasts }
    }
    this.pushed = []
    const subscription = client.subscribeEvents(after, (event) => {
      if (this.eventSub !== subscription) return
      this.pushed.push(event)
      if (this.pushed.length > 200) this.pushed.shift()
    })
    this.eventSub = subscription
    return { subscribed: true, eventWs: true, after, latestId: page.latestId, broadcasts: page.broadcasts }
  }

  async getDiagnostics(input: { host?: string; token?: string } = {}): Promise<DiagnosticsReport> {
    const local = this.localReport()
    try {
      const client = await this.diagnosticsClient(input, local.requestTimeoutMs)
      if (!client) return { local, cloudError: { category: "unavailable" } }
      const accepted = acceptCloudDiagnostics(await client.get("/diagnostics"))
      if (!accepted.ok) return { local, cloudError: accepted.cloudError }
      return { local, cloud: accepted.cloud }
    } catch (error) {
      return { local, cloudError: classifyCloudError(error) }
    }
  }

  private localReport() {
    return localDiagnostics({
      requestTimeoutMs: this.configuredTimeout(),
      connected: this.client != null,
      eventsSubscribed: this.eventSub != null,
      tokenSet: Boolean(this.client?.token),
      info: this.info,
    })
  }

  private configuredTimeout(): number {
    if (this.client) return this.client.requestTimeoutMs
    try {
      return resolveRequestTimeoutMs()
    } catch {
      return DEFAULT_REQUEST_TIMEOUT_MS
    }
  }

  private async diagnosticsClient(
    input: { host?: string; token?: string },
    timeoutMs: number,
  ): Promise<LifeUpClient | undefined> {
    const hostText = input.host?.trim()
    const tokenOverride = input.token !== undefined
    if (!hostText && !tokenOverride && this.client) return this.client

    const saved = await loadConfig()
    let endpoint: CloudEndpoint | undefined
    if (hostText) endpoint = parseHostInput(hostText)
    else if (this.client) endpoint = { host: this.client.host, port: this.client.port, name: this.endpoint?.name ?? "direct" }
    else endpoint = envHost() ?? (saved.host && saved.port ? { host: saved.host, port: saved.port, name: "saved" } : undefined)
    if (!endpoint) return undefined
    // Saved tokens stay bound to their host. Never copy the live session token onto another target.
    const token = resolveToken(tokenOverride ? { token: input.token } : {}, saved, endpoint)
    return new LifeUpClient(endpoint.host, endpoint.port, token, fetch, timeoutMs)
  }

  private async resolveEndpoint(
    host: string | undefined,
    saved: { host?: string; port?: number },
  ): Promise<CloudEndpoint> {
    if (host) return withDiscoveredName(parseHostInput(host), this.discovered)
    const fromEnv = envHost()
    if (fromEnv) return withDiscoveredName(fromEnv, this.discovered)
    if (saved.host && saved.port) {
      return withDiscoveredName({ host: saved.host, port: saved.port, name: "saved" }, this.discovered)
    }
    const found = await discoverCloud()
    this.rememberDiscover(found)
    if (found.length === 1) return found[0]
    if (found.length > 1) {
      throw new Error(
        `Multiple LifeUp Cloud instances: ${found.map((item) => `${item.host}:${item.port} (${item.name})`).join(", ")}. Pass host.`,
      )
    }
    throw new Error("No LifeUp Cloud found. Pass host like 192.168.1.8:13276, or set LIFEUP_HOST.")
  }
}
