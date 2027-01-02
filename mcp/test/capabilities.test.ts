import assert from "node:assert/strict"
import { test } from "node:test"
import { LifeUpClient } from "../src/client.ts"
import { readHelp } from "../src/help.ts"
import { checkCallCapabilities } from "../src/methods.ts"
import { listRequest, presentList } from "../src/query.ts"
import { presentCalls } from "../src/results.ts"
import { Session } from "../src/session.ts"
import { registerTools } from "../src/tools.ts"

function harness(capabilities?: unknown) {
  const session = new Session()
  Object.assign(session, { info: { apiVersion: 999, capabilities } })
  const requests: { url: string; body?: { urls: string[]; detailed?: boolean } }[] = []
  let response: unknown = []
  session.client = new LifeUpClient("127.0.0.1", 13276, undefined, async (url, init) => {
    requests.push({ url, body: init?.body && JSON.parse(init.body) })
    if (response instanceof Error) throw response
    return { status: 200, text: async () => JSON.stringify({ code: 200, message: "success", data: response }) }
  })
  const tools = new Map<string, (args: unknown) => Promise<unknown>>()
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

test("live LifeUp status is a single Cloud probe, not a list or a cached capability", async () => {
  const { invoke, respond, requests } = harness()
  for (const status of ["check_authorization", "ready", "not_running", "not_installed", "unknown"]) {
    respond({ status })
    const result = await invoke("list_data", { resource: "lifeup_status" })
    assert.deepEqual(result, { ok: true, code: 200, source: "cloud", resource: "lifeup_status", data: { status } })
  }
  assert.deepEqual(requests.map(r => new URL(r.url).pathname + new URL(r.url).search), Array(5).fill("/lifeup_status"))
})

test("legacy connection keeps old calls but rejects unsupported semantics before any batch or launch", async () => {
  for (const capabilities of [undefined, [], "edit_task.clear_repeat_end"]) {
    const { invoke, requests } = harness(capabilities)
    const edit = { method: "edit_task", params: { id: 1, clear_repeat_end: true } }
    const old = { method: "edit_task", params: { id: 1, notes: "" } }
    await assert.rejects(invoke("call_api", { ...edit, via: "launch" }), /edit_task.clear_repeat_end/)
    await assert.rejects(invoke("call_api_batch", { calls: [old, edit] }), /edit_task.clear_repeat_end/)
    await assert.rejects(invoke("list_items", { inventory: true }), /item.inventory/)
    await assert.rejects(invoke("list_skills", { includeHidden: true }), /skill.include_hidden/)
    await assert.rejects(invoke("list_history", { timeRangeStart: 0 }), /history.search/)
    await assert.rejects(invoke("list_data", { resource: "level_defines", source: "builtin" }), /level_define.source/)
    assert.equal(requests.length, 0)
    await invoke("call_api_batch", { calls: [old] })
    assert.deepEqual(requests[0].body, { urls: ["lifeup://api/edit_task?id=1&notes="] })
    await invoke("list_history", { gid: 10 })
    await invoke("list_data", { resource: "skill_groups", includeHidden: true })
    await invoke("add_task", { todo: "x", frequency: 1, repeat_end_mode: 0, repeat_target_times: 2 })
    assert.equal(requests.length, 4)
  }
})

test("profile-bound use requires the provider and the phone capability before dispatch", async () => {
  const legacy = harness([])
  const phone = harness(["item.profile_guard"])
  const profile = { method: "query", params: { key: "profile", item_id: 9 } }
  const use = { method: "use_item", params: {
    guarded_item_id: 9, expected_profile_id: "p", expected_item_created_at: 123,
  } }
  await assert.rejects(legacy.invoke("call_api", profile), /item.profile_guard/)
  await assert.rejects(legacy.invoke("call_api_batch", { calls: [use] }), /item.profile_guard/)
  await assert.rejects(phone.invoke("call_api", { ...use, via: "launch" }), /contentprovider/)
  await assert.rejects(phone.invoke("call_api_batch", { calls: [profile], via: "launch" }), /contentprovider/)
  assert.equal(phone.requests.length + legacy.requests.length, 0)
  await phone.invoke("call_api", use)
  assert.deepEqual(phone.requests[0].body, { urls: [
    "lifeup://api/use_item?guarded_item_id=9&expected_profile_id=p&expected_item_created_at=123",
  ] })
})

test("legacy schedule placeholders do not require new capabilities", () => {
  for (const method of ["add_task", "edit_task"]) {
    for (const remind_time of ["", "null"]) {
      checkCallCapabilities(method, { remind_time, repeat_end_mode: remind_time }, key => assert.fail(key))
    }
  }
})

test("one-shot rewards require phone support only when requested", async () => {
  const old = harness([])
  await assert.rejects(old.invoke("add_task", { todo: "Read", auto_coin: true }), /task.auto_rewards/)
  await assert.rejects(old.invoke("call_api_batch", { calls: [
    { method: "add_task", params: { todo: "Read" } },
    { method: "edit_task", params: { id: 1, auto_exp: "true" } },
  ] }), /task.auto_rewards/)
  assert.equal(old.requests.length, 0)
  await old.invoke("add_task", { todo: "Read", auto_exp: false, coin: 0 })
  assert.equal(old.requests.length, 1)

  const current = harness(["task.auto_rewards"])
  await current.invoke("add_task", {
    todo: "Read", importance: 4, difficulty: 2, skills: [2], auto_coin: true, auto_exp: true,
  })
  const params = new URL(current.requests[0].body!.urls[0]).searchParams
  assert.deepEqual(Object.fromEntries(params), {
    todo: "Read", importance: "4", difficulty: "2", skills: "2", auto_coin: "true", auto_exp: "true",
  })
  await current.invoke("call_api", { method: "edit_task", params: { id: 1, auto_exp: true } })
  assert.deepEqual(current.requests[1].body, { urls: ["lifeup://api/edit_task?id=1&auto_exp=true"] })
  for (const topic of ["overview", "tasks", "add_task", "edit_task", "gaps"]) {
    assert.match(await readHelp(topic), /task\.auto_rewards/)
  }
})

test("new parameters map to the phone capability names", () => {
  const cases: [string, Record<string, unknown>, string][] = [
    ["edit_task", { clear_reminder: true }, "edit_task.clear_reminder"],
    ["edit_task", { auto_start: true }, "edit_task.auto_start"],
    ["edit_task", { clear_background: true }, "edit_task.clear_background"],
    ["edit_task", { repeat_end_mode: 0 }, "task.repeat_end_mode"],
    ["add_task", { reminder_before_start_ms: 0 }, "task.relative_reminder"],
    ["task_template", { method: "preview" }, "task_template.preview"],
    ["task_template", { method: ["APPLY"] }, "task_template.apply"],
    ["task_template", { method: "update", notes: "" }, "task_template.patch"],
    ["query", { key: "profile" }, "item.profile_guard"],
    ["use_item", { guarded_item_id: 2, expected_profile_id: "x", expected_item_created_at: "12" }, "item.profile_guard"],
    ["item", { relist: true }, "item.relist"],
    ["add_item", { icon: "content://net.lifeupapp.lifeup.http.fileprovider/temp_files/a.png" }, "item.upload_media"],
    ["synthesis_formula", { name: "New" }, "synthesis_formula.metadata"],
    ["complete_achievement", { claim_only: true }, "achievement.claim_only"],
    ["achievement", { condition_ids: true }, "achievement.condition_ids"],
    ["skill", { clear_desc: true }, "skill.clear_desc"],
    ["level_define", { source: "custom" }, "level_define.source"],
    ["feeling", { expected_revision: "a" }, "feeling.edit_fields"],
    ["feeling", { remove_image_uris: ["a"] }, "feeling.image_patch"],
    ["pomodoro_timer", { expected_session_id: "a" }, "pomodoro.expected_session_id"],
    ["add_pomodoro", { client_record_id: "a" }, "pomodoro.client_record_id"],
    ["edit_pomodoro", { link_only: true }, "pomodoro.link_only"],
    ["export_backup", { includeAccountSensitiveInfo: false }, "backup.options"],
  ]
  for (const [method, params, capability] of cases) {
    const required: string[] = []
    checkCallCapabilities(method, params, key => required.push(key))
    assert.deepEqual(required, [capability], method)
  }
})

test("capabilities do not replace destructive confirmations or change single calls", async () => {
  const { invoke, requests } = harness(["backup.options", "edit_task.clear_repeat_end", "cloud.batch_results"])
  await assert.rejects(invoke("call_api", { method: "export_backup", params: { includeEmojiImages: true } }), /confirm/)
  await assert.rejects(invoke("call_api", { method: "task_template", params: { method: ["DELETE"] } }), /confirm/)
  await invoke("call_api", { method: "edit_task", params: { id: 3, clear_repeat_end: true } })
  assert.deepEqual(requests.map(r => r.body), [{ urls: ["lifeup://api/edit_task?id=3&clear_repeat_end=true"] }])
})

test("list tools preserve filters, reward search and cursor ordering", async () => {
  const { invoke, requests } = harness(["item.inventory", "history.search", "skill.include_hidden", "level_define.source"])
  await invoke("list_items", { inventory: true, ids: [1, 4] })
  await invoke("list_skills", { includeHidden: true })
  await invoke("list_data", { resource: "level_defines", source: "custom" })
  const args = { q: "A + B", timeRangeStart: 0, timeRangeEnd: 100, beforeTime: 88, beforeId: 9, includeRewards: true, offset: 50 }
  const history = await invoke("list_history", args)
  await invoke("list_data", { resource: "history", ...args })
  const urls = requests.map(r => new URL(r.url))
  assert.deepEqual(urls[0].searchParams.getAll("id"), ["1", "4"])
  assert.equal(urls[0].searchParams.get("inventory"), "true")
  assert.equal(urls[1].searchParams.get("include_hidden"), "true")
  assert.equal(urls[2].searchParams.get("source"), "custom")
  assert.equal(history.offset, 0)
  assert.equal(urls[3].href, urls[4].href)
  assert.deepEqual(Object.fromEntries(urls[3].searchParams), {
    q: "A + B", time_range_start: "0", time_range_end: "100", before_time: "88", before_id: "9",
    include_rewards: "true", limit: "20", offset: "0",
  })
  assert.throws(() => listRequest({ resource: "history", beforeId: 4 }), /beforeTime/)
  assert.throws(() => listRequest({ resource: "history", timeRangeStart: 5, timeRangeEnd: 4 }), /timeRangeEnd/)
  assert.throws(() => listRequest({ resource: "history", includeRewards: true }), /requires/)
})

test("compact fields keep known false, zero and null values separate from missing data", () => {
  const fields = {
    tasks: { currentCycle: 4, isAutoStart: false, reminderBeforeStartMillis: 0, taskType: 1, expectedFocusMinutes: null },
    items: { purchaseLimitType: 0, maxPurchaseNumber: 0 },
    skills: { status: 0, groupId: null },
    achievements: { secretMasked: true, unclaimedCount: 0 },
    pomodoro_records: { taskId: null },
    feelings: { relateId: 7, revision: "v", imageRevision: "i", usageCount: 0 },
  }
  for (const resource of Object.keys(fields) as (keyof typeof fields)[]) {
    const rows = [fields[resource], {}]
    assert.deepEqual(presentList(resource, rows, {}).items, rows)
  }
  assert.deepEqual(presentList("history", [{ repeatEndCondition: {}, currentCycle: 3 }], {}).items, [{}])
})

test("detailed batches distinguish transport and business results and never replay", async () => {
  const { invoke, requests, respond } = harness(["cloud.batch_results"])
  const methods = ["purchase_item", "purchase_item", "item", "complete", "complete", "complete"]
  const calls = methods.map(method => ({ method, params: { id: 1 } }))
  const urls = methods.map(method => `lifeup://api/${method}?id=1`)
  const states = ["returned", "returned", "failed", "unknown", "skipped"]
  const results = [{ result: 4 }, { result: 6 }, { api_result: false, error_code: "bad_item" }, null, null]
  respond(states.map((state, index) => ({ url: urls[index], index, state, result: results[index] })))
  const reply = await invoke("call_api_batch", { calls })
  assert.deepEqual(requests[0].body, { urls, detailed: true })
  assert.deepEqual(reply.calls.map(c => c.ok), [true, false, false, false, false, false])
  assert.deepEqual(reply.calls.map(c => c.index), [0, 1, 2, 3, 4, 5])
  assert.deepEqual(reply.calls.map(c => c.state), [...states, "unknown"])
  assert.equal(reply.calls[2].error, "bad_item")
  respond(new Error("disconnected"))
  await assert.rejects(invoke("call_api_batch", { calls }), /disconnected/)
  assert.equal(requests.length, 2)
})

test("native query method help is reachable without replacing the query workflow", async () => {
  assert.match(await readHelp("method/query"), /\*\*Method name:\*\* query/)
  assert.match(await readHelp("query"), /list_data/)
})

test("an unapplied guarded timer command is distinguishable from status and a provider rejection", () => {
  const root = "lifeup://api/pomodoro_timer?expected_session_id=a&action="
  const result = { applied: false, countdown_session_id: "b" }
  const { calls } = presentCalls("contentprovider", [
    { url: root + "pause", result },
    { url: root + "status", result },
    { url: root + "pause", result: { ...result, api_result: false, error_code: "invalid_parameter" } },
  ])
  assert.deepEqual(calls.map(c => c.ok), [false, true, false])
  assert.deepEqual(calls[0].data, result)
  assert.equal(calls[2].error, "invalid_parameter")
})

test("help exposes supported edits and legacy limits through the shipped topics", async () => {
  const examples: Record<string, string[]> = {
    overview: ["capabilities", "method/query", "lifeup_status", "data.activity"],
    diagnostics: ["lifeup_status", "check_authorization"],
    export_backup: ["backup_failed"],
    use_item: ["provider_only"],
    edit_task: ["clear_repeat_end", "repeat_end_enabled", "auto_start", "reminder_before_start_ms"],
    complete: ["next_frozen", "next_task_id"],
    add_pomodoro: ["save_failed", "client_record_id", "record_conflict"],
    edit_pomodoro: ["save_failed", "link_only", "clear_task"],
    complete_achievement: ["claim_only", "claim_unconfirmed"],
    level_define: ["activeCustom", "database_error"],
    feeling: ["expected_revision", "remove_image_uris"],
    task_template: ["preview", "apply"],
    achievement: ["save_failed", "condition_ids", "secretMasked"],
    query: ["beforeTime", "beforeId", "includeStart", "includeHidden"],
    "method/query": ["capabilities", "provider_only"],
    "query/representations": ["_lifeup._tcp", "[fd00::31]:13276"],
    "query/get-info": ["/lifeup_status", "check_authorization", "not_running", "not_installed", "unknown"],
    "query/get-statistics": [
      "include_start", "tomatoesExact", "coinIconUri", "activity.expGained", "activity.expLost",
      "activity.itemsGained", "activity.itemsPurchased", "activity.itemsFromLootBoxes",
      "activity.itemsUsed", "activity.itemsInSynthesis", "activity.boxesOpened",
    ],
    "query/files-backup": ["backup.options", "includeAccountSensitiveInfo", "backup.import_legacy", "HTTP 422"],
    "query/invoke-api": ["cloud.batch_results", "skipped", "64 KiB"],
  }
  const missing: string[] = []
  for (const [topic, keys] of Object.entries(examples)) {
    const doc = await readHelp(topic)
    for (const key of keys) if (!doc.includes(key)) missing.push(topic + " " + key)
  }
  assert.deepEqual(missing, [])
})

test("inclusive focus reports and record lists require matching boundaries and phone support", async () => {
  const old = harness()
  const next = harness(["pomodoro.include_start"])
  for (const resource of ["statistics", "pomodoro_records"]) {
    const args = { resource, includeStart: true, timeRangeStart: 0, timeRangeEnd: 99 }
    await assert.rejects(old.invoke("list_data", args), /pomodoro.include_start/)
    await assert.rejects(next.invoke("list_data", { ...args, timeRangeEnd: undefined }), /valid focus time range/)
    await next.invoke("list_data", args)
    const url = new URL(next.requests.at(-1)!.url)
    assert.equal(url.searchParams.get("include_start"), "true")
    assert.equal(url.searchParams.get("time_range_start"), "0")
    assert.equal(url.searchParams.get("time_range_end"), "99")
  }
  assert.equal(old.requests.length, 0)
  assert.equal(next.requests.length, 2)
})
