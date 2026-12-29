import assert from "node:assert/strict"
import { mkdtemp, rm } from "node:fs/promises"
import { tmpdir } from "node:os"
import { join } from "node:path"
import { test } from "node:test"
import { LifeUpClient, type CloudEvent, type EventsPage } from "../src/client.ts"
import { Session } from "../src/session.ts"
import { registerTools } from "../src/tools.ts"

function harness(capabilities?: string[]) {
  const session = new Session()
  Object.assign(session, { info: { apiVersion: 999, capabilities } })
  const requests: { urls: string[]; detailed?: boolean }[] = []
  let response: unknown = []
  session.client = new LifeUpClient("mock.invalid", 13276, undefined, async (_, init) => {
    requests.push(JSON.parse(init!.body!))
    return { status: 200, text: async () => JSON.stringify({ code: 200, data: response }) }
  })
  const tools = new Map<string, (args: unknown) => Promise<{ calls: Record<string, unknown>[] }>>()
  registerTools({
    registerTool(name, { inputSchema }, handler) {
      tools.set(name, async args => {
        const reply = await handler(inputSchema.parse(args))
        return JSON.parse(reply.content[0].text)
      })
    },
  } as Parameters<typeof registerTools>[0], session)
  return {
    invoke: (name: string, args: unknown) => tools.get(name)!(args),
    respond: (value: unknown) => { response = value },
    requests,
  }
}

test("only feeling append modes are normalized, including repeated values and batches", async () => {
  for (const capabilities of [undefined, ["feeling.image_patch", "cloud.batch_results"]]) {
    const { invoke, requests } = harness(capabilities)
    const call = { method: "feeling", params: { image_uris_update_mode: "APPEND", content: "APPEND" } }
    await invoke("call_api", call)
    await invoke("call_api_batch", { calls: [
      { method: "feeling", params: { image_uris_update_mode: ["Append", "aPPenD", "REPLACE"] } },
      { method: "toast", params: call.params },
    ] })
    assert.deepEqual(requests[0].urls, ["lifeup://api/feeling?image_uris_update_mode=append&content=APPEND"])
    assert.deepEqual(requests[1].urls, [
      "lifeup://api/feeling?image_uris_update_mode=append&image_uris_update_mode=append&image_uris_update_mode=REPLACE",
      "lifeup://api/toast?image_uris_update_mode=APPEND&content=APPEND",
    ])
  }
})

test("ordinary recipe edits only need ingredients and products, deletion still needs confirmation", async () => {
  const method = "synthesis_formula"
  const inputItems = '[{"item_id":1,"amount":2}]'
  const outputItems = '[{"item_id":2,"amount":1}]'
  const create = { method, params: { inputItems, outputItems } }
  const edit = { method, params: { id: 5, inputItems, outputItems } }
  const remove = { method, params: { id: 5, delete: true } }
  const { invoke, requests } = harness()
  await assert.rejects(invoke("call_api", remove), /destructive/)
  await assert.rejects(invoke("call_api_batch", { calls: [edit, remove] }), /destructive/)
  for (const params of [{ id: 5, inputItems }, { ...edit.params, desc: "" }, { ...edit.params, name: "x" }]) {
    await assert.rejects(invoke("call_api", { method, params, confirm: true }), /synthesis_formula.metadata/)
    await assert.rejects(invoke("call_api_batch", { calls: [create, { method, params }] }), /synthesis_formula.metadata/)
  }
  assert.equal(requests.length, 0)
  await invoke("call_api", edit)
  await invoke("call_api_batch", { calls: [create, edit] })
  await invoke("call_api", { method, params: { id: [5], input_items: inputItems, output_items: outputItems } })
  await invoke("call_api", { ...remove, confirm: true })
  assert.deepEqual(requests.map(request => request.urls.length), [1, 2, 1, 1])
  assert.equal(requests[0].urls[0], requests[1].urls[1])
  assert.doesNotMatch(requests[0].urls[0], /[?&](name|desc)=/)
  const modern = harness(["synthesis_formula.metadata"])
  await modern.invoke("call_api", edit)
  await modern.invoke("call_api_batch", { calls: [create, edit] })
  assert.deepEqual(modern.requests, requests.slice(0, 2))
  await modern.invoke("call_api", { method, params: { id: 5, inputItems } })
  assert.doesNotMatch(modern.requests[2].urls[0], /[?&](name|desc|outputItems)=/)
})

test("legacy restore errors cannot confirm a task or a batch, even with a returned receipt", async () => {
  const url = "lifeup://api/complete?id=5&ui=false"
  const result = { error_code: "503", error_message: "backup restore in progress" }
  for (const detailed of [false, true]) {
    const { invoke, respond, requests } = harness(detailed ? ["cloud.batch_results"] : undefined)
    respond([{ url, result }])
    const single = await invoke("complete_task", { id: 5 })
    const calls = [5, 6].map(id => ({ method: "complete", params: { id, ui: false } }))
    respond([result, { api_result: true }].map((data, index) => ({
      url: url.replace("id=5", "id=" + (5 + index)), result: data,
      ...(detailed ? { index, state: "returned" } : {}),
    })))
    const batch = await invoke("call_api_batch", { calls })
    for (const row of [single.calls[0], batch.calls[0]]) {
      assert.equal(row.ok, false)
      assert.equal(row.error, result.error_message)
      assert.deepEqual(row.data, result)
    }
    assert.equal(batch.calls[1].ok, true)
    assert.equal(requests.length, 2)
  }
})

test("single provider writes require a matching receipt only when Cloud advertises batch results", async () => {
  const url = "lifeup://api/complete?id=5"
  const args = { method: "complete", params: { id: 5 } }
  const { invoke, respond, requests } = harness(["cloud.batch_results"])
  const receipt = { url, result: {} }
  const missing = [null, [], [null], [{ url }], [{ url, result: null }], [{ url: url + "0", result: {} }], [receipt, receipt]]
  for (const data of missing) {
    respond(data)
    const { calls } = await invoke("call_api", args)
    assert.deepEqual(calls, [{ url, method: "complete", index: 0, state: "unknown", ok: false, data: null, error: "unknown" }])
  }
  assert.deepEqual(requests, missing.map(() => ({ urls: [url] })))
  respond([receipt])
  assert.equal((await invoke("call_api", args)).calls[0].ok, true)
  respond([{ url, result: { api_result: false, error_code: "denied" } }])
  assert.equal((await invoke("call_api", args)).calls[0].error, "denied")
  respond(null)
  assert.equal((await invoke("complete_task", { id: 5 })).calls[0].state, "unknown")
  assert.equal((await invoke("call_api", { ...args, via: "launch" })).calls[0].ok, true)
  const legacy = harness()
  legacy.respond([{ url, result: null }])
  assert.equal((await legacy.invoke("call_api", args)).calls[0].ok, true)
})

test("only a successful reconnect retires prior event subscriptions, buffered events and pending reads", async t => {
  const dir = await mkdtemp(join(tmpdir(), "lifeup-events-"))
  const saved = process.env.LIFEUP_MCP_CONFIG
  t.after(async () => {
    if (saved === undefined) delete process.env.LIFEUP_MCP_CONFIG
    else process.env.LIFEUP_MCP_CONFIG = saved
    await rm(dir, { recursive: true, force: true })
  })
  process.env.LIFEUP_MCP_CONFIG = join(dir, "session.json")
  t.mock.method(globalThis, "fetch", async (href: string) => {
    const { hostname, pathname } = new URL(href)
    if (hostname === "failed.invalid") return new Response("", { status: 401 })
    const data = pathname === "/info" ? { capabilities: [hostname] } : { latestId: 1, eventWs: true, events: [] }
    return Response.json({ code: 200, data })
  })
  const session = new Session()
  await session.connect({ host: "old.invalid", token: "" })
  const old = session.requireClient()
  let push!: (event: CloudEvent) => void
  let closed = 0
  t.mock.method(LifeUpClient.prototype, "subscribeEvents", (_: number, callback: (event: CloudEvent) => void) => {
    push = callback
    return { close: () => { closed++ } }
  })
  await session.setEventSubscription(true, 0)
  const event = { id: 1, time: 1, action: "old", extras: {} }
  push(event)
  await assert.rejects(session.connect({ host: "failed.invalid", token: "" }), /token required/)
  assert.equal(session.client, old)
  assert.equal(session.supports("old.invalid"), true)
  assert.equal(session.status().eventsSubscribed, true)
  assert.equal(closed, 0)
  const stalePush = push
  let resolve!: (page: EventsPage) => void
  const pending = new Promise<EventsPage>(done => { resolve = done })
  old.listEvents = () => pending
  const list = session.listEvents(0, 10)
  const subscribe = session.setEventSubscription(true, 0)
  await session.connect({ host: "new.invalid", token: "" })
  assert.equal(closed, 1)
  assert.equal(session.supports("new.invalid"), true)
  assert.equal(session.status().eventsSubscribed, false)
  resolve({ latestId: 1, eventWs: true, events: [event] })
  await Promise.all([assert.rejects(list, /connection changed/), assert.rejects(subscribe, /connection changed/)])
  assert.equal(session.status().eventWs, false)
  stalePush(event)
  assert.deepEqual((await session.setEventSubscription(false, 0)).pushed, [])
  await session.setEventSubscription(true, 0)
  stalePush(event)
  const current = { ...event, action: "new" }
  push(current)
  assert.deepEqual((await session.setEventSubscription(false, 0)).pushed, [current])
})

test("an invalid privacy flag cannot silently export the default account data", async () => {
  const { invoke, requests } = harness(["backup.options"])
  const change = (value: unknown) => ({
    method: "export_backup", confirm: true,
    params: { withMedia: true, includeAccountSensitiveInfo: value },
  })
  for (const value of ["False", 0, ["true", "false"], ""]) {
    await assert.rejects(invoke("call_api", change(value)), /includeAccountSensitiveInfo/)
    await assert.rejects(invoke("call_api_batch", { calls: [{ method: "toast" }, change(value)] }), /includeAccountSensitiveInfo/)
  }
  assert.equal(requests.length, 0)
  await invoke("call_api", change(false))
  await invoke("call_api", change("false"))
  assert.equal(requests.length, 2)
  for (const request of requests) assert.match(request.urls[0], /includeAccountSensitiveInfo=false/)
})
