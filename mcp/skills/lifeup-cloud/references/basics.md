# Basics

Condensed rules for agents. Do not hand-build `lifeup://` strings.

## Connect

Phone: LifeUp **1.106.0+** + LifeUp Cloud **3.0.1+** + **Read LifeUp Data**. Same LAN. Default port `13276`. Older builds: `status.update` tells the agent to ask the user to update.

1. `discover` — auto-connects when exactly one Cloud is found (mDNS `_lifeup._tcp`, TXT `port` is HTTP)
2. `connect` `{ host }` if 0 or >1 instances
Token only if Cloud set one. Header is the **raw** token, not `Bearer`. `LIFEUP_TOKEN` is process-only. Saved token is bound to `{host,port}` and is not sent to a different discovered host.

## Flaky Cloud

Typical failures:

| Signal | Meaning | What to do |
|---|---|---|
| discover empty | Cloud off, different Wi‑Fi, or **corporate LAN** (mDNS multicast blocked / AP isolation / VLAN) | Ask for the IP:port shown in LifeUp Cloud; `connect` `{ host }`. Do not keep calling discover. |
| connect timeout / NetworkError | network failure, phone sleep, or slow LifeUp startup / Provider access | Check the network and phone state; one fresh `connect` is enough before asking for logs. A timeout alone does not identify the cause. |
| `token required or invalid` (HTTP 401) | Cloud has a token, or the token is wrong | ask user; `connect` `{ token }` |
| `LifeUp is not running, or Read LifeUp Data is not granted` (code 10001) | LifeUp closed, or Cloud has no read permission | open LifeUp / grant in Cloud |
| Cloud HTTP timeout | no result within the configured budget (default 30s) | For reads, reduce query size/concurrency or adjust `LIFEUP_TIMEOUT_MS`. For commands, treat the outcome as unknown and check state before any repeat. |
| HTTP **503**, body `code` **10003** | Admission queue timed out. The request was **not** started (a command was not executed). | Back off and retry later. Do not hammer. MCP does not retry. |
| Other HTTP **503** | Overload, proxy, or another server-side condition | Read `code` and `message`. Do not treat it as "not started" unless `code` is 10003. |
| Non-JSON response | wrong host or captive portal | check `host:port` |
| later calls fail after success | earlier connection information may be stale; the phone, Provider or network may be unavailable | `status` is only a last-known snapshot. Check the current error and use one fresh read rather than repeatedly reconnecting. |

### Diagnostics

When `connect` or **`/info`** fails, or a write times out with unknown outcome: call MCP **`get_diagnostics` once** with `{ host }` (and `token` if Cloud requires it). HTTP **`GET /diagnostics`** is the same auth story as other Cloud routes. Full workflow, schema, and privacy rules: **`references/diagnostics.md`**. Also read **`help`** topic **`diagnostics`** (`{ "topic": "diagnostics" }`).

Do not tight-loop discover. One retry is enough. Mutations are not idempotent (`complete`, `skip`, `reward`) — do not retry a write unless the user asked.

### Timeout and concurrency

The MCP client uses one HTTP deadline for headers and body, without resetting it. The default is 30000 ms. Process env `LIFEUP_TIMEOUT_MS` accepts integers from 1 through 120000; invalid settings fail at startup without changing saved connection details. Timeout errors name the method, path and budget, not query strings. Command and launch-submit timeouts do not prove the operation was cancelled; MCP does not automatically retry or resend them.

Every Cloud HTTP request from this client sends `X-LifeUp-Concurrency: limited`. A Cloud that understands the header leaves light reads unqueued, admits at most 4 heavy reads and 2 commands, and waits at most 20s in that queue. If the wait expires it returns HTTP 503 with body code 10003 and does not start the request. Back off and retry later; do not hammer. This client does not retry. Older Clouds ignore the header.

Cloud still runs blocking ContentProvider work on **`Dispatchers.IO`**. Binder and in-process locks still limit parallel I/O. URLs within one `call_api_batch` remain sequential. A client timeout or disconnect is not proof that a write was cancelled.

An open TCP port or working root page does not prove Provider access works. A fresh `GET /info` reads versions without the Scheme mutex, but may still wait on LifeUp startup or Binder. It does not guarantee later business calls will succeed or isolate them from LifeUp/Binder delays.


## Encoding (MCP does it)

Pass **raw** values in tool `params`. `call_api` / typed tools encode query values.

- Do **not** percent-encode yourself (`%20`, `%26`, …). MCP uses `%20` for spaces (not `+`). `#` becomes `%23`.
- Do **not** paste a finished `lifeup://api/...?` string into `call_api` unless the user already gave that exact URL; prefer `{ method, params }`.
- Nested APIs (`random.api`, `confirm_dialog.*_action`): pass the inner URL as a **plain** `lifeup://api/...` string in `params`. MCP encodes it once.
- Wiki examples often show **already-encoded** inner URLs (`lifeup:%2F%2Fapi%2Ftoast%3F...`). Do not copy that form into `params`.
- `#` in colors: pass `#66CCFF` raw.
- Arrays: pass JSON arrays in params (`skills: [1,2]`); MCP repeats the key.
- Extra query keys that are not in that method's parameter table are ignored; the call can still succeed. Use `help` `<method>` for the real keys.

## JSON fields

Wiki JSON blobs (`items`, `effects`, `purchase_limit`, `conditions_json`, `sort_json`, `inputItems`, `outputItems`) are **strings** in the URL. Pass the JSON text as one param value; MCP encodes the string.

Minimal shapes:

```json
[{"item_id":1,"amount":2}]
```

`purchase_limit`: `[{ "limitType": 0, "limitNumber": 5 }]`.  
`effects`: `[{ "type": 2, "info": { "min": 100, "max": 200 } }]`.  
`conditions_json`: `[{ "type": 10, "related_id": 1, "target": 5 }]` (canonical snake_case `related_id`, not query's `relatedId`; see `help` `achievement`).

Item rewards / shop limits / effects tables: `help` `item_structures`.

`extendInfo` inside `purchase_limit` is itself a JSON string.

## Two ways to run an API

Cloud has two HTTP entry points. MCP `via` picks one.

| via | Cloud | What happens | Result |
|---|---|---|---|
| `contentprovider` (default) | `POST /api/contentprovider` | LifeUp API ContentProvider, stays in background | `{ url, result }` per call. **Use this** when you need ids. |
| `launch` | `POST /api` | Starts a LifeUp Activity (URL scheme) | Transport OK only. **No payload.** |

MCP uses JSON `POST` even for one command. Older clients can run into the request-line limit by putting encoded notes in `GET`. Cloud now accepts request lines up to 64 KiB. After an uncertain write, check the phone before retrying.

Use `launch` when you need UI: `goto`, `confirm_dialog`, `toast` with a visible banner, or `pomodoro_timer` start if CP returns `background_start_not_allowed` (Android 12+ needs battery-optimization ignore for CP timer start).

Do not use `launch` if you need `task_id` / `itemId` back.

## Feature checks

Read `status.info.capabilities` for the active connection. `get_info` is a fresh HTTP read. Reconnect to update the session after an upgrade. `call_api` with `method=query` and `params={"key":"capabilities"}` reports the phone layer, which may support more than Cloud can forward.

Check all parameters before a batch. MCP rejects unsupported new semantics before sending any URL. Keep the old request shape for legacy operations. For example, only send `claim_only=true` when `achievement.claim_only` is listed. An older manual achievement could otherwise be unlocked.

## Batch

`call_api_batch` sends up to 20 methods in one request (`urls: [...]`). Order is kept. Same `via` for the whole batch. Any destructive method still needs `confirm: true` (on that call or the batch).

Later calls cannot see earlier results inside the same batch. If you need a new `task_id`, add first, read `calls[].data`, then call again.

With `cloud.batch_results`, MCP opts into detailed batch responses. Each requested URL gets a zero-based `index` and one state.

| State | What to do |
| --- | --- |
| `returned` | Check `ok` and the method-specific result. A reply can report a business failure. |
| `failed` | Read the returned error. Check current state before any follow-up. |
| `unknown` | Read back the affected phone data. The action may have run. |
| `skipped` | Cloud stopped before this step. Re-evaluate the remaining actions individually. |

There is no batch rollback. Missing or mismatched receipts on a capable connection are unknown, including single provider calls. A successful `launch` only confirms that the request was dispatched.

## Errors vs success

Cloud envelope: `{ code, message, data }`. MCP mutation tools return `{ via, calls: [{ url, method, ok, data, error? }] }`.

- HTTP 200 + `code=200` = transport OK, not “the API did the thing”.
- Always read `ok` and **`data` (full return)**. Not just ids.
- Older Cloud versions may return a null bundle on successful void actions. Only legacy void calls use that convention. A negative `api_result` always means failure. During a restore, an older phone may return `error_code="503"` without `api_result`. This also means failure, even when the batch state is `returned`.
- Payload APIs (`add_task`, `query`, `tomato`, …): `data` is the wiki return table (`task_id`, `value`, `tomatoes`, `backup_file_uri`, …). Empty = fail.
- Code APIs: `data.result` is a **status code**. Success sets differ: `purchase_item` 0 or 4; `use_item` / `synthesize` only 0 (`use_item` 4 = countdown conflict, fail).
- `deposit`/`withdraw`: `data.result` is boolean.
- For `pomodoro_timer`, read `applied` and the updated state. An unapplied guarded command cannot be reported as a timer change. Refresh status before a new command.
- JSON-looking strings inside `data` are parsed (e.g. `skillIds`).


## Personal data

- For `feeling` edits read `revision` and `imageRevision` first. Use `expected_revision` for content and relations, `expected_image_revision` for replacement or deletion. Supply both to guard a delete. On a conflict reload and keep the draft. Adding pictures uses `image_uris_update_mode=append`. Omitting it replaces the images. With `feeling.image_patch` remove individual original URIs via `remove_image_uris`. Preserve attachments added later on the phone.
- With `backup.options`, a private export can use `{"method":"export_backup","confirm":true,"params":{"withMedia":true,"includeAccountSensitiveInfo":false,"includeEmojiImages":false}}` after user approval. Pass a single boolean per option. MCP rejects invalid flags before starting any export. Verify the effective options. Omitted account inclusion defaults to **true**. An older connection cannot guarantee exclusion. Do not share an archive automatically.
- For `app_settings`, read `query` with `key=punishment` or `key=broadcast` first. New phone builds validate the entire settings request before writing. Booleans use lowercase `true` / `false`. Penalty factors are finite numbers clamped to 0–10.

## Icons

Three inline forms for `icon` / `set_icon` / `icon_uri`:

| Form | Example | Notes |
| --- | --- | --- |
| Emoji | `☕` | Stored as `emoji_*.webp`. Name emoji does **not** set the icon. |
| Built-in sample | `lifeup_sample_122.png` | 208 flat icons; pass filename directly. Full catalog: `help` `sample_icons`. |
| URL | `https://...` | Remote image. |

## IDs and names

Agents: prefer MCP `list_tasks` / `list_items` / `list_data` (`resource=skills`, etc.) with `detail=true` when you need ids. Human wiki readers: enable LifeUp Labs → Developer mode in the app.

- Task `id` changes each repeat cycle; `gid` does not.
- Name match: exact case-insensitive first, then substring. Prefer id when names collide.
- Provide exactly one selector when the wiki marks a param as `No*` (one of `id` | `gid` | `name`).
- `order` is only relative; do not change one item’s `order` alone.

