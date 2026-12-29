export type LifeUpParamValue = string | number | boolean | Array<string | number>

export function buildLifeUpUrl(
  method: string,
  params: Record<string, LifeUpParamValue | undefined> = {},
): string {
  const path = method.replace(/^\/+/, "")
  const pairs: string[] = []
  for (const [key, value] of Object.entries(params)) {
    if (value === undefined) continue
    const items = Array.isArray(value) ? value : [value]
    for (const item of items) {
      // Older phones treat every spelling except lowercase "append" as replacement.
      const append = path === "feeling" && key === "image_uris_update_mode" && String(item).toLowerCase() === "append"
      pairs.push(`${encodeURIComponent(key)}=${encodeURIComponent(append ? "append" : String(item))}`)
    }
  }
  return pairs.length ? `lifeup://api/${path}?${pairs.join("&")}` : `lifeup://api/${path}`
}
