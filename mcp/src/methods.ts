export const KNOWN_METHODS = [
  "toast",
  "reward",
  "penalty",
  "edit_coin",
  "add_task",
  "complete",
  "give_up",
  "freeze",
  "unfreeze",
  "delete_task",
  "edit_task",
  "task_template",
  "history_operation",
  "shop_settings",
  "goto",
  "add_item",
  "item",
  "loot_box",
  "loot_box/v2",
  "use_item",
  "deposit",
  "withdraw",
  "pomodoro_timer",
  "add_pomodoro",
  "edit_pomodoro",
  "complete_achievement",
  "unlock_condition",
  "step",
  "level_define",
  "edit_exp",
  "feeling",
  "tomato",
  "purchase_item",
  "synthesize",
  "synthesis_formula",
  "subtask",
  "subtask_operation",
  "category",
  "achievement",
  "skill",
  "skill_group",
  "export_backup",
  "app_settings",
  "query",
  "query_skill",
  "query_skill_group",
  "random",
  "confirm_dialog",
  "placeholder",
] as const

export type KnownMethod = (typeof KNOWN_METHODS)[number]

export const DESTRUCTIVE_METHODS = new Set<string>([
  "delete_task",
  "edit_coin",
  "export_backup",
  "history_operation",
])

function flagTrue(value: unknown): boolean {
  return String(firstParam(value)).toLowerCase() === "true"
}

function firstParam(value: unknown): unknown {
  return Array.isArray(value) ? value[0] : value
}

export function isDestructiveCall(
  method: string,
  params: Record<string, unknown> = {},
): boolean {
  if (DESTRUCTIVE_METHODS.has(method)) return true
  if (method === "task_template" && String(firstParam(params.method)).toLowerCase() === "delete") return true
  if (method === "subtask_operation" && String(firstParam(params.operation)).toLowerCase() === "delete") return true
  if (
    (method === "synthesis_formula" ||
      method === "skill" ||
      method === "skill_group" ||
      method === "achievement" ||
      method === "feeling" ||
      method === "edit_pomodoro") &&
    flagTrue(params.delete)
  ) {
    return true
  }
  if (method === "level_define" && (params.levels != null || params.custom != null)) {
    return true
  }
  return false
}

export function assertCallableMethod(
  method: string,
  confirm?: boolean,
  params: Record<string, unknown> = {},
): void {
  if (!KNOWN_METHODS.includes(method as KnownMethod)) {
    throw new Error(`Unknown LifeUp API method: ${method}. Use help topic=api-index.`)
  }
  if (isDestructiveCall(method, params) && confirm !== true) {
    throw new Error(`${method} is destructive. Pass confirm=true to proceed.`)
  }

}

// Only gate new semantics. Older phones can silently ignore a parameter and still execute the rest.
export function checkCallCapabilities(
  method: string,
  params: Record<string, unknown>,
  requireCapability: (capability: string) => void,
): void {
  const has = (...keys: string[]) => keys.some(key => firstParam(params[key]) !== undefined)
  const value = (key: string) => String(firstParam(params[key]))
  switch (method) {
    case "edit_task":
    case "add_task": {
      if (value("auto_coin") === "true" || value("auto_exp") === "true") requireCapability("task.auto_rewards")
      if (has("clear_repeat_end")) requireCapability("edit_task.clear_repeat_end")
      if (has("auto_start")) requireCapability("edit_task.auto_start")
      if (has("clear_background")) requireCapability("edit_task.clear_background")
      if (has("clear_reminder")) requireCapability("edit_task.clear_reminder")
      if (has("reminder_before_start_ms", "reminder_before_deadline_ms")) requireCapability("task.relative_reminder")
      // add_task already supported repeat_end_mode.
      const mode = value("repeat_end_mode")
      if (has("repeat_end_inclusive") ||
          (method === "edit_task" && has("repeat_end_mode") && mode.trim() !== "" && mode !== "null")) {
        requireCapability("task.repeat_end_mode")
      }
      break
    }
    case "task_template": {
      const action = value("method").toLowerCase()
      if (action === "preview" || action === "apply") requireCapability(`task_template.${action}`)
      if (action === "update" && has("todo", "notes", "words", "category", "category_id", "importance",
        "difficulty", "exp", "coin", "coin_var", "frequency", "weekdays")) requireCapability("task_template.patch")
      break
    }
    case "query":
      if (value("key") === "profile") requireCapability("item.profile_guard")
      break
    case "use_item":
      if (has("guarded_item_id", "expected_profile_id", "expected_item_created_at")) {
        requireCapability("item.profile_guard")
      }
      break
    case "item":
    case "add_item":
      if (has("relist")) requireCapability("item.relist")
      if (has("clear_desc")) requireCapability("item.clear_desc")
      if (/^content:/i.test(value(method === "item" ? "set_icon" : "icon").trim()) ||
        value("effects").includes("net.lifeupapp.lifeup.http.fileprovider")) requireCapability("item.upload_media")
      break
    case "synthesis_formula": {
      const metadata = "synthesis_formula.metadata"
      const editing = has("id") && !flagTrue(params.delete)
      const full = has("inputItems", "input_items") && has("outputItems", "output_items")
      if (has("name", "desc") || (editing && !full)) {
        requireCapability(metadata)
      }
      break
    }
    case "complete_achievement":
      if (has("claim_only")) requireCapability("achievement.claim_only")
      break
    case "achievement":
      if (has("condition_ids")) requireCapability("achievement.condition_ids")
      if (has("manage_secret")) requireCapability("achievement.secret_masked")
      break
    case "skill":
      if (has("clear_desc")) requireCapability("skill.clear_desc")
      break
    case "level_define":
      if (has("source")) requireCapability("level_define.source")
      break
    case "feeling":
      if (has("expected_revision", "expected_update_time")) requireCapability("feeling.edit_fields")
      if (has("expected_image_revision", "remove_image_uris")) requireCapability("feeling.image_patch")
      break
    case "pomodoro_timer":
      if (has("expected_session_id")) requireCapability("pomodoro.expected_session_id")
      break
    case "add_pomodoro":
      if (has("client_record_id")) requireCapability("pomodoro.client_record_id")
      break
    case "edit_pomodoro":
      if (has("link_only", "clear_task")) requireCapability("pomodoro.link_only")
      break
    case "export_backup":
      // The raw provider keeps legacy defaults on malformed flags, including account data.
      for (const key of ["withMedia", "includeAccountSensitiveInfo", "includeEmojiImages"]) {
        const option = params[key]
        if (option !== undefined && typeof option !== "boolean" && option !== "true" && option !== "false") {
          throw new Error(`${key} must be true or false. No backup requested.`)
        }
      }
      if (has("includeAccountSensitiveInfo", "includeEmojiImages")) requireCapability("backup.options")
      break
  }
}
