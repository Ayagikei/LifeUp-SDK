export const LIST_RESOURCES = [
  "tasks",
  "task_categories",
  "history",
  "items",
  "item_categories",
  "skills",
  "coin",
  "info",
  "lifeup_status",
  "achievements",
  "achievement_categories",
  "feelings",
  "synthesis",
  "synthesis_categories",
  "pomodoro_records",
  "skill_groups",
  "achievement_conditions",
  "coin_records",
  "inventory_records",
  "exp_records",
  "step_records",
  "level_defines",
  "statistics",
] as const

export type ListResource = (typeof LIST_RESOURCES)[number]

const SERVER_PAGED = new Set<ListResource>(["history", "feelings", "pomodoro_records", "coin_records", "inventory_records", "exp_records", "step_records"])
const SINGULAR = new Set<ListResource>(["coin", "info", "lifeup_status", "level_defines", "statistics"])

const COMPACT: Record<string, string[]> = {
  tasks: [
    "id", "gid", "name", "status", "categoryId", "frequency", "schemeFrequency", "weekdays", "coin", "exp",
    "deadline", "countProgress", "repeatEndCondition", "isFrozen", "taskType", "currentCycle", "isAutoStart", "startAtDeadline",
    "startTime", "remindTime", "reminderBeforeStartMillis", "reminderBeforeDeadlineMillis", "isTeamTask",
    "isAffectShopReward", "enableProportionalSettlement", "expectedFocusMinutes", "autoUseItem", "writeFeelings",
  ],
  history: ["id", "gid", "name", "status", "endTime", "coin", "exp", "countProgress", "isFrozen"],
  items: ["id", "name", "categoryId", "price", "ownNumber", "stockNumber", "disablePurchase", "maxPurchaseNumber", "titleColorString", "actionText", "unlist", "disableUse", "purchaseLimit", "limitScope", "purchaseLimitType"],
  skills: ["id", "name", "level", "exp", "untilNextLevelExp", "groupId", "status"],
  achievements: ["id", "name", "categoryId", "status", "progress", "exp", "coin", "color", "secret", "secretMasked", "unclaimedCount", "skills", "autoUseItem", "writeFeeling"],
  feelings: ["id", "content", "time", "isFav", "type", "relateId", "usageCount", "updateTime", "revision", "imageRevision"],
  synthesis: ["id", "name", "desc", "categoryId", "canSynthesisTimes"],

  pomodoro_records: ["id", "startTime", "endTime", "duration", "reward", "taskId"],
  task_categories: ["id", "name", "type", "order", "status"],
  item_categories: ["id", "name", "order", "hidden", "inventoryHidden"],
  achievement_categories: ["id", "name", "order"],
  synthesis_categories: ["id", "name", "order", "hidden"],
  skill_groups: ["id", "content", "order", "collapsed"],
  achievement_conditions: ["id", "type", "relatedId", "target", "current", "progress"],
  coin_records: ["id", "time", "value", "isDecrease", "totalValue", "resCode", "content"],
  inventory_records: ["id", "time", "itemId", "itemName", "changeNumber", "isDecrease", "resCode"],
  exp_records: ["id", "time", "value", "isDecrease", "resCode", "skillIds", "relatedAttributes", "content"],
  step_records: ["id", "date", "dailyStepCount", "totalStepCount", "isGotReward"],
}

export const SMART_LIST_TYPES = ["daily", "weekly", "monthly"] as const
export type SmartListTypeName = (typeof SMART_LIST_TYPES)[number]

const SMART_LIST_TYPE_SET: ReadonlySet<string> = new Set(SMART_LIST_TYPES)

export type ListArgs = {
  resource: ListResource
  categoryId?: number
  smartListType?: SmartListTypeName
  ids?: number[]
  gid?: number
  offset?: number
  limit?: number
  detail?: boolean
  timeRangeStart?: number
  timeRangeEnd?: number
  includeHidden?: boolean
  inventory?: boolean
  source?: "custom" | "builtin"
  q?: string
  includeStart?: boolean
  beforeTime?: number
  beforeId?: number
  includeRewards?: boolean
}

export function taskQueryConflict(args: {
  resource?: string
  categoryId?: number
  smartListType?: string
}): string | undefined {
  if (args.smartListType == null) return undefined
  if (!SMART_LIST_TYPE_SET.has(args.smartListType)) {
    return "smartListType must be daily, weekly, or monthly"
  }
  if (args.resource != null && args.resource !== "tasks") {
    return "smartListType is only valid for tasks"
  }
  if (args.categoryId != null) {
    return "smartListType and categoryId are mutually exclusive"
  }
  return undefined
}

export function listRequest(args: ListArgs): {
  path: string
  query: Record<string, string | number | number[] | undefined>
  serverPaged: boolean
  singular: boolean
  capability?: string
} {
  const conflict = taskQueryConflict(args)
  if (conflict) throw new Error(conflict)
  const offset = Math.max(args.offset ?? 0, 0)
  const limit = resolveListLimit(args.limit).limit
  const serverPaged = SERVER_PAGED.has(args.resource)
  const singular = SINGULAR.has(args.resource)
  const page = serverPaged ? { offset, limit } : {}
  if (args.includeStart && (!["statistics", "pomodoro_records"].includes(args.resource) ||
    args.timeRangeStart == null || args.timeRangeEnd == null || args.timeRangeStart >= args.timeRangeEnd)) {
    throw new Error("includeStart requires a valid focus time range")
  }
  const inclusive = args.includeStart ? { include_start: "true" } : {}

  switch (args.resource) {
    case "tasks":
      return {
        path: args.smartListType
          ? `/smart_lists/${args.smartListType}/tasks`
          : args.categoryId == null
            ? "/tasks"
            : `/tasks/${args.categoryId}`,
        query: taskListQuery(args.detail),
        serverPaged,
        singular,
      }
    case "task_categories":
      return { path: "/tasks_categories", query: {}, serverPaged, singular }
    case "history": {
      const { beforeTime, beforeId, timeRangeStart, timeRangeEnd } = args
      if ((beforeTime == null) !== (beforeId == null)) throw new Error("Pair beforeTime with beforeId")
      if (timeRangeStart != null && timeRangeEnd != null && timeRangeStart > timeRangeEnd) {
        throw new Error("timeRangeStart must not exceed timeRangeEnd")
      }
      const q = args.q?.trim()
      if (args.includeRewards && !q) throw new Error("includeRewards requires a history search (q)")
      const filters = {
        ...(q ? { q } : {}),
        ...(args.includeRewards ? { include_rewards: "true" } : {}),
        ...(timeRangeStart != null ? { time_range_start: timeRangeStart } : {}),
        ...(timeRangeEnd != null ? { time_range_end: timeRangeEnd } : {}),
        ...(beforeTime != null ? { before_time: beforeTime, before_id: beforeId } : {}),
      }
      return {
        path: "/history", query: { offset: beforeTime == null ? offset : 0, limit, gid: args.gid, ...filters },
        serverPaged, singular, capability: Object.keys(filters).length ? "history.search" : undefined,
      }
    }
    case "items": {
      const inventory = args.inventory ? { inventory: "true" } : {}
      const capability = args.inventory ? "item.inventory" : undefined
      if (args.ids?.length) {
        return { path: "/items", query: { id: args.ids, ...inventory }, serverPaged, singular, capability }
      }
      return {
        path: args.categoryId == null ? "/items" : `/items/${args.categoryId}`,
        query: inventory,
        capability,
        serverPaged,
        singular,
      }
    }
    case "item_categories":
      return {
        path: "/items_categories",
        query: { include_hidden: args.includeHidden ? "true" : undefined },
        serverPaged,
        singular,
      }
    case "skills":
      return {
        path: "/skills", query: args.includeHidden ? { include_hidden: "true" } : {},
        capability: args.includeHidden ? "skill.include_hidden" : undefined, serverPaged, singular,
      }
    case "skill_groups":
      return {
        path: "/skill_groups",
        query: { include_hidden: args.includeHidden ? "true" : undefined },
        serverPaged,
        singular,
      }
    case "coin":
      return { path: "/coin", query: {}, serverPaged, singular }
    case "info":
      return { path: "/info", query: {}, serverPaged, singular }
    case "lifeup_status":
      return { path: "/lifeup_status", query: {}, serverPaged, singular }
    case "achievements":
      return {
        path: args.categoryId == null ? "/achievements" : `/achievements/${args.categoryId}`,
        query: {},
        serverPaged,
        singular,
      }
    case "achievement_categories":
      return { path: "/achievement_categories", query: {}, serverPaged, singular }
    case "achievement_conditions": {
      const achievementId = Number(args.categoryId)
      if (!Number.isInteger(achievementId) || achievementId <= 0) {
        throw new Error("achievement_conditions needs categoryId = achievement id")
      }
      return {
        path: `/achievement_conditions/${achievementId}`,
        query: {},
        serverPaged,
        singular,
      }
    }
    case "feelings":
      return { path: "/feelings", query: page, serverPaged, singular }
    case "synthesis":
      return {
        path: args.categoryId == null ? "/synthesis" : `/synthesis/${args.categoryId}`,
        query: {},
        serverPaged,
        singular,
      }
    case "synthesis_categories":
      return {
        path: args.categoryId == null ? "/synthesis_categories" : `/synthesis_categories/${args.categoryId}`,
        query: { include_hidden: args.includeHidden ? "true" : undefined },
        serverPaged,
        singular,
      }
    case "pomodoro_records":
      return {
        path: "/pomodoro_records",
        capability: args.includeStart ? "pomodoro.include_start" : undefined,
        query: { ...page, ...inclusive, time_range_start: args.timeRangeStart, time_range_end: args.timeRangeEnd },
        serverPaged,
        singular,
      }
    case "coin_records":
    case "inventory_records":
    case "exp_records":
    case "step_records":
      return {
        path: `/${args.resource}`,
        query: { ...page, time_range_start: args.timeRangeStart, time_range_end: args.timeRangeEnd },
        serverPaged,
        singular,
      }
    case "level_defines":
      return {
        path: "/level_defines", query: args.source ? { source: args.source } : {},
        capability: args.source ? "level_define.source" : undefined, serverPaged, singular,
      }
    case "statistics":
      return {
        path: "/statistics",
        capability: args.includeStart ? "pomodoro.include_start" : undefined,
        query: { ...inclusive, time_range_start: args.timeRangeStart, time_range_end: args.timeRangeEnd },
        serverPaged,
        singular,
      }
  }
}

function resolveListLimit(requested: number | undefined): {
  limit: number
  limitCapped?: true
  requestedLimit?: number
} {
  const specified = typeof requested === "number" ? requested : undefined
  const limit = Math.min(Math.max(specified ?? 20, 1), 100)
  if (specified !== undefined && (specified > 100 || specified < 1)) {
    return { limit, limitCapped: true, requestedLimit: specified }
  }
  return { limit }
}

function taskListQuery(detail: boolean | undefined): Record<string, string | number | number[] | undefined> {
  return detail === true ? {} : { withSubTasks: "false" }
}

function withDisplayUrl(resource: ListResource, item: unknown, baseUrl?: string): unknown {
  if (!baseUrl || !item || typeof item !== "object") return item
  const row = item as Record<string, unknown>
  const background = row.background as { url?: unknown } | null
  const source = resource === "items" ? row.icon : resource === "tasks" ? background?.url : undefined
  if (typeof source !== "string") return item
  const url = source.startsWith("content://")
    ? `${baseUrl}/files/${encodeURIComponent(source)}`
    : /^https:\/\//i.test(source) ? source : undefined
  if (!url) return item
  return resource === "items" ? { ...row, iconUrl: url } : { ...row, backgroundUrl: url }
}

export function presentList(
  resource: ListResource,
  raw: unknown,
  args: Pick<ListArgs, "offset" | "limit" | "detail" | "beforeTime">,
  baseUrl?: string,
) {
  const offset = Math.max(args.offset ?? 0, 0)
  const { limit, ...limitCap } = resolveListLimit(args.limit)
  const detail = args.detail === true

  if (SINGULAR.has(resource)) {
    const source = resource === "lifeup_status" ? "cloud" : "contentprovider"
    return { ok: true, code: 200, source, resource, data: raw, ...limitCap }
  }

  const all = Array.isArray(raw) ? raw : []
  const serverPaged = SERVER_PAGED.has(resource)
  const page = serverPaged ? all : all.slice(offset, offset + limit)
  const items = page.map((item) => detail ? withDisplayUrl(resource, item, baseUrl) : compact(resource, item))
  const total = serverPaged ? undefined : all.length
  const hasMore = serverPaged ? page.length >= limit : offset + limit < all.length

  return {
    ok: true,
    code: 200,
    source: "contentprovider",
    resource,
    offset: resource === "history" && args.beforeTime != null ? 0 : offset,
    limit,
    total,
    count: items.length,
    hasMore,
    detail,
    items,
    note: detail
      ? "Full objects. Prefer detail=false and a categoryId."
      : "Compact rows. Pass detail=true only for the rows you need.",
    ...limitCap,
  }
}

function compact(resource: ListResource, item: unknown): unknown {
  const keys = COMPACT[resource]
  if (!keys || !item || typeof item !== "object") return item
  const rec = item as Record<string, unknown>
  const out: Record<string, unknown> = {}
  for (const key of keys) {
    if (rec[key] !== undefined) out[key] = rec[key]
  }
  return out
}
