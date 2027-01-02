import type { CallUrlResult } from "./client.js"

export type CallVia = "contentprovider" | "launch"

type ReturnKind = "void" | "payload" | "code" | "bool" | "flag"

const CODE_OK: Partial<Record<string, Set<number>>> = {
  purchase_item: new Set([0, 4]),
  use_item: new Set([0]),
  synthesize: new Set([0]),
  synthesis_formula: new Set([0]),
  app_settings: new Set([0]),
}

export const KIND: Record<string, ReturnKind> = {

  toast: "void",
  reward: "void",
  penalty: "void",
  edit_coin: "void",
  complete: "void",
  give_up: "void",
  freeze: "void",
  unfreeze: "void",
  delete_task: "void",
  shop_settings: "void",
  goto: "void",
  loot_box: "void",
  "loot_box/v2": "void",
  unlock_condition: "void",
  step: "void",
  level_define: "payload",
  edit_exp: "void",
  feeling: "void",
  confirm_dialog: "void",
  random: "void",
  placeholder: "void",
  item: "void",
  add_task: "payload",
  edit_task: "payload",
  add_item: "payload",
  task_template: "payload",
  history_operation: "payload",
  subtask: "payload",
  subtask_operation: "payload",
  category: "payload",
  achievement: "payload",
  skill: "payload",
  skill_group: "payload",
  export_backup: "payload",
  query: "payload",
  query_skill: "payload",
  query_skill_group: "payload",
  tomato: "payload",
  add_pomodoro: "payload",
  edit_pomodoro: "payload",
  complete_achievement: "payload",
  purchase_item: "code",
  use_item: "code",
  synthesize: "code",
  synthesis_formula: "code",
  app_settings: "code",
  deposit: "bool",
  withdraw: "bool",
  pomodoro_timer: "flag",
}

export function methodFromUrl(url: string): string {
  return url.replace(/^lifeup:\/\/api\//, "").split("?")[0] ?? url
}

export function presentCalls(via: CallVia, rows: CallUrlResult[]) {
  return {
    via,
    note:
      via === "launch"
        ? "Launch has no return payload. Use via=contentprovider to get data."
        : rows.some(row => row.state != null)
          ? "index starts at 0. returned only means a reply arrived. Check ok and data. Verify unknown outcomes on the phone before retrying. Never replay a batch."
          : "Read each call.ok and call.data (full API return). data is not just ids.",
    calls: rows.map((row) => presentOne(via, row)),
  }
}

function presentOne(via: CallVia, row: CallUrlResult) {
  const method = methodFromUrl(row.url)
  if (via === "launch") {
    return { url: row.url, method, ok: true, data: null }
  }
  const result = hydrate(row.result)
  if (row.state == null) return interpret(method, row.url, result)
  const { index, state } = row
  if (state !== "returned") {
    const data = asRecord(result)
    const error = String(data?.error_message ?? data?.error_code ?? state)
    return { index, state, url: row.url, method, ok: false, data: result, error }
  }
  return { index, state, ...interpret(method, row.url, result) }
}

function interpret(method: string, url: string, result: unknown) {
  const rec = asRecord(result)
  // Older providers report a restore in progress before the scheme handler sets api_result.
  if (rec?.api_result === false || (rec?.api_result == null && rec?.error_code === "503")) {
    const error = String(rec.error_message ?? rec.error_code ?? "api_result=false")
    return { url, method, ok: false, data: rec, error }
  }
  const kind = KIND[method] ?? inferKind(result)

  if (kind === "void") {
    return { url, method, ok: true, data: rec ?? {} }
  }

  if (result == null) {
    return { url, method, ok: false, data: null, error: "empty result" }
  }

  if (kind === "bool") {
    const ok = rec?.result === true
    return { url, method, ok, data: rec, error: ok ? undefined : "result=false" }
  }

  if (kind === "flag") {
    if (method === "pomodoro_timer" && rec?.applied === false) {
      const params = new URLSearchParams(url.slice(url.indexOf("?") + 1))
      if (params.has("expected_session_id") && params.get("action") !== "status") {
        return { url, method, ok: false, data: rec, error: "Timer command was not applied. Check the current session." }
      }
    }
    return { url, method, ok: true, data: rec, error: undefined }
  }

  if (kind === "code") {
    const code = typeof rec?.result === "number" ? rec.result : undefined
    const okCodes = CODE_OK[method] ?? new Set([0])
    const ok = code != null && okCodes.has(code)
    return {
      url,
      method,
      ok,
      data: rec,
      error: ok ? undefined : String(rec?.desc ?? rec?.error_message ?? `code ${code}`),
    }
  }

  if (rec?.success === false) {
    return { url, method, ok: false, data: rec, error: String(rec.desc ?? rec.error ?? "success=false") }
  }
  return { url, method, ok: true, data: rec ?? result }
}


function inferKind(result: unknown): ReturnKind {
  const rec = asRecord(result)
  if (result == null) return "void"
  if (typeof rec?.api_result === "boolean") return "flag"
  if (typeof rec?.result === "boolean") return "bool"
  if (typeof rec?.result === "number") return "code"
  return "payload"
}

function asRecord(value: unknown): Record<string, unknown> | null {
  if (value && typeof value === "object" && !Array.isArray(value)) {
    return value as Record<string, unknown>
  }
  return null
}

function hydrate(value: unknown): unknown {
  if (typeof value === "string") {
    const text = value.trim()
    if (
      (text.startsWith("{") && text.endsWith("}")) ||
      (text.startsWith("[") && text.endsWith("]"))
    ) {
      try {
        return JSON.parse(text)
      } catch {
        return value
      }
    }
    return value
  }
  const rec = asRecord(value)
  if (!rec) return value
  return Object.fromEntries(Object.entries(rec).map(([key, nested]) => [key, hydrate(nested)]))
}
