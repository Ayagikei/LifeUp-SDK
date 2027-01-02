import { McpServer } from "@modelcontextprotocol/server"
import { z } from "zod"
import { assertCallableMethod, checkCallCapabilities } from "./methods.js"
import { DIAGNOSTICS_GUIDANCE, HELP_TOOL_DESCRIPTION, HELP_TOPIC_DESCRIPTION, readHelp } from "./help.js"

import type { Session } from "./session.js"
import type { LifeUpParamValue } from "./lifeup-url.js"
import { presentCalls, type CallVia } from "./results.js"
import { buildLifeUpUrl } from "./lifeup-url.js"
import { listRequest, presentList, LIST_RESOURCES, SMART_LIST_TYPES, taskQueryConflict, type ListArgs } from "./query.js"


function preflight(session: Session, method: string, params: Record<string, unknown>, confirm?: boolean, via?: CallVia) {
  assertCallableMethod(method, confirm, params)
  checkCallCapabilities(method, params, capability => {
    if (capability === "item.profile_guard" && via === "launch") {
      throw new Error("Item profile checks require via=contentprovider.")
    }
    session.requireCapability(capability)
  })
}

async function mutate(
  session: Session,
  method: string,
  params: Record<string, LifeUpParamValue | undefined>,
  via: CallVia = "contentprovider",
  confirm?: boolean,
) {
  preflight(session, method, params, confirm, via)
  const client = session.requireClient()
  const rows = await client.callApi(method, params, via, session.supports("cloud.batch_results"))
  return text(presentCalls(via, rows))
}

async function queryList(session: Session, args: ListArgs) {
  const request = listRequest(args)
  const client = session.requireClient()
  if (request.capability) session.requireCapability(request.capability)
  const raw = await client.get(request.path, request.query)
  return text(presentList(args.resource, raw, args, client.baseUrl))
}


function text(value: unknown) {

  return {
    content: [{ type: "text" as const, text: typeof value === "string" ? value : JSON.stringify(value, null, 2) }],
  }
}

function oneOf<T extends Record<string, unknown>>(obj: T, keys: (keyof T)[]): keyof T {
  const present = keys.filter((key) => obj[key] !== undefined && obj[key] !== null && obj[key] !== "")
  if (present.length !== 1) {
    throw new Error(`Provide exactly one of: ${keys.join(", ")}`)
  }
  return present[0]
}

const LIST_LIMIT_NOTE = "limit 1-100, default 20"

const listLimitSchema = z.number().int().optional().describe(LIST_LIMIT_NOTE)

const historyFilters = {
  q: z.string().optional().describe("History search text"),
  timeRangeStart: z.number().int().optional(),
  timeRangeEnd: z.number().int().optional(),
  beforeTime: z.number().int().optional().describe("History cursor: last endTime in ms, paired with beforeId. Overrides offset."),
  beforeId: z.number().int().optional().describe("History cursor: last task id, paired with beforeTime."),
  includeRewards: z.boolean().optional().describe("Search rewards too. Requires history q."),
}

export const listTasksInputSchema = z.object({
  categoryId: z.number().int().optional(),
  smartListType: z.enum(SMART_LIST_TYPES).optional(),
  offset: z.number().int().optional(),
  limit: listLimitSchema,
  detail: z.boolean().optional(),
}).superRefine((value, ctx) => {
  const message = taskQueryConflict({ resource: "tasks", ...value })
  if (message) ctx.addIssue(message)
})

export const listDataInputSchema = z.object({
  resource: z.enum(LIST_RESOURCES),
  categoryId: z.number().int().optional(),
  smartListType: z.enum(SMART_LIST_TYPES).optional(),
  ids: z.array(z.number().int()).optional(),
  gid: z.number().int().optional(),
  offset: z.number().int().optional(),
  limit: listLimitSchema,
  detail: z.boolean().optional(),
  ...historyFilters,
  includeStart: z.boolean().optional().describe("Include focus records ending exactly at timeRangeStart (statistics or pomodoro_records)"),
  inventory: z.boolean().optional().describe("items only: owned items, including unlisted stock"),
  source: z.enum(["custom", "builtin"]).optional().describe("level_defines only: omit for active levels"),
  includeHidden: z.boolean().optional(),
}).superRefine((value, ctx) => {
  const message = taskQueryConflict(value)
  if (message) ctx.addIssue(message)
})

export function registerTools(server: McpServer, session: Session): void {
  server.registerTool("status", {
    description: "Show LifeUp Cloud connection status, including versions and capabilities from GET /info at connect time.",
    inputSchema: z.object({}),
  }, async () => text(session.status()))

  server.registerTool("discover", {
    description: "Browse LAN for LifeUp Cloud via mDNS (_lifeup._tcp). Auto-connects if exactly one. Empty on corporate Wi-Fi is normal — ask for IP:port from the Cloud app and call connect.",
    inputSchema: z.object({}),
  }, async () => {
    const { discoverCloud } = await import("./discover.js")
    const found = await discoverCloud()
    session.rememberDiscover(found)
    if (found.length === 1) {
      const endpoint = await session.connect({ host: `${found[0].host}:${found[0].port}` })
      return text({ found, endpoint, ...session.status() })
    }
    return text({
      found,
      connected: false,
      hint:
        found.length > 1
          ? "Multiple Clouds. Pass host to connect, like 192.168.1.8:13276."
          : "mDNS found nothing. Common on corporate Wi-Fi (multicast blocked / AP isolation / different VLAN). Ask the user for the IP:port shown in LifeUp Cloud, then connect { host }. Default port 13276.",
    })
  })

  server.registerTool("connect", {
    description: "Connect to LifeUp Cloud. Omit host if discover already found one. host like 192.168.1.8:13276. token is the raw Authorization value if Cloud set one.",
    inputSchema: z.object({
      host: z.string().optional(),
      token: z.string().optional(),
    }),
  }, async ({ host, token }) => {
    const endpoint = await session.connect({ host, token })
    return text({ endpoint, ...session.status() })
  })

  server.registerTool("get_diagnostics", {
    description: `${DIAGNOSTICS_GUIDANCE} Optional host and token select a target for this read only; they are not saved, not written to the phone, and not echoed. local.connected, local.eventsSubscribed, and local.tokenSet describe the current session. Returns {local, cloud?, cloudError?}. cloudError.category is timeout, unauthorized, unsupported for an older Cloud without this route, or unavailable.`,
    inputSchema: z.object({
      host: z.string().optional().describe("Optional Cloud host like 192.168.1.8:13276. Not saved and not included in the result."),
      token: z.string().optional().describe("Optional raw Authorization token for this read only. Not saved and not included in the result."),
    }),
  }, async ({ host, token }) => text(await session.getDiagnostics({ host, token })))

  server.registerTool("help", {
    description: HELP_TOOL_DESCRIPTION,
    inputSchema: z.object({
      topic: z.string().optional().describe(HELP_TOPIC_DESCRIPTION),
    }),
  }, async ({ topic }) => text(await readHelp(topic ?? "overview")))

  server.registerTool("list_data", {
    description:
      "Query LifeUp ContentProvider lists (GET). Compact by default. Also coin_records, inventory_records, exp_records, step_records, level_defines, statistics. lifeup_status checks live app read access on a connected Cloud 4 server. smartListType is only for resource=tasks and excludes categoryId. limit 1-100, default 20.",
    inputSchema: listDataInputSchema,
  }, async (args) => queryList(session, args as ListArgs))

  server.registerTool("list_task_categories", {
    description: "List task categories (compact). Same as list_data resource=task_categories. limit 1-100, default 20.",
    inputSchema: z.object({
      offset: z.number().int().optional(),
      limit: listLimitSchema,
      detail: z.boolean().optional(),
    }),
  }, async (args) => queryList(session, { resource: "task_categories", ...args }))

  server.registerTool("list_tasks", {
    description: "List tasks. Use categoryId or smartListType (daily, weekly, monthly), not both. Compact; detail=true for full objects. limit 1-100, default 20.",
    inputSchema: listTasksInputSchema,
  }, async (args) => queryList(session, { resource: "tasks", ...args }))

  server.registerTool("list_history", {
    description: "Task history. Optional gid. history.search adds q, reward search, time range and paired cursor. limit 1-100, default 20.",
    inputSchema: z.object({
      ...historyFilters,
      offset: z.number().int().optional(),
      limit: listLimitSchema,
      gid: z.number().int().optional(),
      detail: z.boolean().optional(),
    }),
  }, async (args) => queryList(session, { resource: "history", ...args }))

  server.registerTool("list_item_categories", {
    description: "List shop categories (compact). limit 1-100, default 20.",
    inputSchema: z.object({
      offset: z.number().int().optional(),
      limit: listLimitSchema,
      detail: z.boolean().optional(),
      includeHidden: z.boolean().optional(),
    }),
  }, async (args) => queryList(session, { resource: "item_categories", ...args }))

  server.registerTool("list_items", {
    description: "List shop items. Use categoryId or ids. inventory=true includes owned unlisted items and excludes unowned items. limit 1-100, default 20.",
    inputSchema: z.object({
      inventory: z.boolean().optional(),
      categoryId: z.number().int().optional(),
      ids: z.array(z.number().int()).optional(),
      offset: z.number().int().optional(),
      limit: listLimitSchema,
      detail: z.boolean().optional(),
    }),
  }, async (args) => queryList(session, { resource: "items", ...args }))

  server.registerTool("list_skills", {
    description: "List attributes/skills (compact). limit 1-100, default 20.",
    inputSchema: z.object({
      includeHidden: z.boolean().optional(),
      offset: z.number().int().optional(),
      limit: listLimitSchema,
      detail: z.boolean().optional(),
    }),
  }, async (args) => queryList(session, { resource: "skills", ...args }))

  server.registerTool("get_coin", {
    description: "Get coin balance (GET /coin).",
    inputSchema: z.object({}),
  }, async () => queryList(session, { resource: "coin" }))

  server.registerTool("get_info", {
    description: "Get LifeUp / Cloud info.",
    inputSchema: z.object({}),
  }, async () => queryList(session, { resource: "info" }))


  server.registerTool("complete_task", {
    description: "Complete a task. Exactly one of id, gid, or name. Count tasks: count + count_set_type (relative|absolute).",
    inputSchema: z.object({
      id: z.number().int().optional(),
      gid: z.number().int().optional(),
      name: z.string().optional(),
      ui: z.boolean().optional(),
      count: z.number().optional(),
      count_set_type: z.enum(["relative", "absolute"]).optional(),
      count_force_sum_up: z.boolean().optional(),
      reward_factor: z.number().optional(),
    }),
  }, async (args) => {
    const key = oneOf(args, ["id", "gid", "name"])
    return mutate(session, "complete", {
      [key]: args[key],
      ui: args.ui ?? false,
      count: args.count,
      count_set_type: args.count_set_type,
      count_force_sum_up: args.count_force_sum_up,
      reward_factor: args.reward_factor,
    })
  })

  server.registerTool("add_task", {
    description: "Create a task. Common fields only. For other fields use call_api with method=add_task. Read calls[].data.task_id / task_gid.",

    inputSchema: z.object({
      todo: z.string(),
      notes: z.string().optional(),
      importance: z.number().int().optional(),
      difficulty: z.number().int().optional(),
      coin: z.number().int().optional(),
      exp: z.number().int().optional(),
      auto_coin: z.boolean().optional().describe("Recalculate coins once; replaces coin and clears variance."),
      auto_exp: z.boolean().optional().describe("Recalculate XP once from the selected skills and task levels."),
      skills: z.array(z.number().int()).optional(),
      category: z.number().int().optional(),
      frequency: z.number().int().optional(),
      weekdays: z.string().optional(),
      repeat_target_times: z.number().int().optional(),
      repeat_end_date: z.number().int().optional(),
      repeat_end_mode: z.number().int().optional(),
      repeat_end_behavior: z.number().int().optional(),
      repeat_end_inclusive: z.boolean().optional(),
      start_time: z.number().int().optional(),
      deadline: z.number().int().optional(),
      remind_time: z.number().int().optional(),
      reminder_before_start_ms: z.number().int().optional(),
      reminder_before_deadline_ms: z.number().int().optional(),
      item_id: z.number().int().optional(),
      item_name: z.string().optional(),
    }),
  }, async (args) => mutate(session, "add_task", args))

  server.registerTool("reward", {
    description: "Grant coin, exp, or item. exp needs skills; item needs item_id or item_name.",
    inputSchema: z.object({
      type: z.enum(["coin", "exp", "item"]),
      content: z.string(),
      number: z.number(),
      skills: z.array(z.number().int()).optional(),
      item_id: z.number().int().optional(),
      item_name: z.string().optional(),
    }),
  }, async (args) => {
    if (args.type === "exp" && !args.skills?.length) {
      throw new Error("reward type=exp requires skills")
    }
    if (args.type === "item" && args.item_id == null && !args.item_name) {
      throw new Error("reward type=item requires item_id or item_name")
    }
    return mutate(session, "reward", args)
  })

  server.registerTool("purchase_item", {
    description: "Buy a shop item by id. Read calls[].ok and data.result / data.desc / data.itemId.",

    inputSchema: z.object({
      id: z.number().int(),
      purchase_quantity: z.number().int().optional(),
    }),
  }, async ({ id, purchase_quantity }) => mutate(session, "purchase_item", {
    id,
    purchase_quantity: purchase_quantity ?? 1,
  }))

  const paramSchema = z.record(z.string(), z.union([
    z.string(),
    z.number(),
    z.boolean(),
    z.array(z.union([z.string(), z.number()])),
  ])).optional()

  server.registerTool("call_api", {
    description:
      "Call one lifeup://api method. Default via=contentprovider (returns ids). via=launch opens UI and has no result. Destructive methods need confirm=true.",
    inputSchema: z.object({
      method: z.string(),
      params: paramSchema,
      confirm: z.boolean().optional(),
      via: z.enum(["contentprovider", "launch"]).optional(),
    }),
  }, async ({ method, params, confirm, via }) => {
    return mutate(session, method, params ?? {}, via, confirm)
  })

  server.registerTool("call_api_batch", {
    description:
      "Call several lifeup://api methods in order. Default via=contentprovider. Check each ok and state. No rollback. Never replay a batch after a timeout. Destructive methods need confirm=true on that call or the batch.",
    inputSchema: z.object({
      calls: z.array(z.object({
        method: z.string(),
        params: paramSchema,
        confirm: z.boolean().optional(),
      })).min(1).max(20),
      via: z.enum(["contentprovider", "launch"]).optional(),
      confirm: z.boolean().optional(),
    }),
  }, async ({ calls, via, confirm }) => {
    const client = session.requireClient()
    for (const item of calls) {
      preflight(session, item.method, item.params ?? {}, item.confirm ?? confirm, via)
    }
    const path = via ?? "contentprovider"
    const urls = calls.map((item) => buildLifeUpUrl(item.method, (item.params ?? {}) as Record<string, LifeUpParamValue>))
    const detailed = path === "contentprovider" && session.supports("cloud.batch_results")
    return text(presentCalls(path, await client.callApis(urls, path, detailed)))
  })

  server.registerTool("list_events", {
    description: "Pull LifeUp broadcast events over HTTP GET /events. Default. after= last id.",
    inputSchema: z.object({
      after: z.number().int().optional(),
      limit: z.number().int().optional(),
    }),
  }, async ({ after, limit }) => text(await session.listEvents(after ?? 0, limit ?? 50)))

  server.registerTool("subscribe_events", {
    description: "Open Cloud WebSocket /events (on by default in Cloud 3.0.1+). HTTP list_events still works. on=false closes.",
    inputSchema: z.object({
      after: z.number().int().optional(),
      on: z.boolean().optional(),
    }),
  }, async ({ after, on }) => text(await session.setEventSubscription(on ?? true, after ?? 0)))
}

