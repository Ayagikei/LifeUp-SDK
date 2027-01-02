---
name: lifeup-cloud
description: Use when connecting to LifeUp Cloud, checking supported phone features, querying LifeUp data, managing tasks, rewards, items, focus records or feelings, or calling LifeUp APIs over LAN.
---

# LifeUp Cloud

Talk to the LifeUp app through LifeUp Cloud on the LAN. Docs: MCP `help` (no second install).

Phone: LifeUp **1.106.0+** and LifeUp Cloud **3.0.1+**, running, with "Read LifeUp Data" granted. `status.update` warns if either is older.

## Connect

1. `discover` — mDNS `_lifeup._tcp`; auto-connects when exactly one Cloud is found. TXT `port` is HTTP. For IPv6 with a port, use `[fd00::31]:13276`.
2. `connect` `{ host }` only if 0 or >1 instances. Token only if Cloud set one — raw `Authorization`, not Bearer.

Details: `help` `discovery`. Errors / encoding / JSON: `help` `basics`. Built-in icons: `help` `sample_icons`. Shop effects / purchase limits: `help` `item_structures`. QR scan (phone app, not MCP): `help` `qr_scanning`. Ambiguous timeouts or failed `connect` / `/info`: `get_diagnostics`, `references/diagnostics.md`, and `help` `{ "topic": "diagnostics" }`.

## Check the current connection

If reads fail on an **already connected** Cloud 4 server, `list_data {"resource":"lifeup_status"}` checks access now. `check_authorization` is a hint, not proof of denial. If `connect` itself failed, use `get_diagnostics` for that host instead. Never retry a write based on this probe.

Use `status.info.capabilities` after connecting. It lists features available through **this phone and Cloud**. Reconnect after switching phones or upgrading. A missing list or key means the action is unavailable through that connection. Older versions can ignore a parameter and still perform a different write. Preserve the original fields and use `help gaps` to choose a safe path.

For instance, on `edit_task.clear_repeat_end` connections, call `call_api` with `{"method":"edit_task","params":{"id":123,"clear_repeat_end":true}}`. Verify `calls[0].ok` and `calls[0].data.repeat_end_enabled=false`. This removes the limit while keeping the schedule. Never send a trial write to test support.

Send only the fields the user wants to edit. For main tasks, `remind_time=null` leaves the reminder unchanged. Use `clear_reminder=true` only with `edit_task.clear_reminder`. Never send masked achievement values back to the phone. For an idle countdown, a missing session ID is normal. Send `expected_session_id=idle` only when supported and the timer is stopped.

On connections with `task.auto_rewards`, use `auto_coin=true` or `auto_exp=true` on `add_task` / `edit_task` only when asked to recalculate. Only amounts are saved, not the flags. See `help tasks`.

## Common ops

For period XP or inventory totals, use `list_data {"resource":"statistics"}` and check `data.activity` before reporting values. Missing is not zero. Purchases and loot-box gains are already included in `itemsGained`. See `help query/get-statistics`.

| Want | Tool |
|---|---|
| Lists | `list_data` (or `list_tasks` / `list_items` …). Compact. Use `categoryId` or `smartListType` (`daily`/`weekly`/`monthly`) for tasks, not both. |
| History / feelings / pomodoro | `list_data` resource=`history`\|`feelings`\|`pomodoro_records` (server-paged) |
| Coins / info | `get_coin` / `get_info` |
| Complete | `complete_task` — exactly one of `id` / `gid` / `name` |
| Add | `add_task` |
| Reward | `reward` |
| Buy | `purchase_item` |
| Anything else | `call_api` (`via=contentprovider` default) |
| Several APIs | `call_api_batch` with independent calls only |
| Need UI (`goto`, dialogs) | `call_api` `via=launch` |

Repeating tasks: `id` changes each cycle, `gid` does not. Prefer `gid` or `name`. Do not dump all tasks if a category exists.

Read `calls[].ok` and `calls[].data` together. With `cloud.batch_results`, each batch row includes an index and state. Verify `unknown` outcomes on the phone. Never automatically repeat a write or replay a batch. See `help basics` for receipts and `help tasks` for retrying a specific focus record safely.

## Long tail

**Actions (URL Scheme / write APIs):**

1. `help` `api-index` — method names + one-line purpose. Do not open every method file.
2. `help` with a method name for its parameters. Use `method/query` for the `query` action.
3. `call_api` / `call_api_batch` with that method.

**Queries (HTTP JSON read models):**

1. `help` `query-index` — catalog of generated query docs from [LifeUp Wiki `docs/en/guide/api-reference.md`](https://github.com/Ayagikei/LifeUp-Wiki/blob/master/docs/en/guide/api-reference.md). From the LifeUp-SDK root, regenerate with `python3 mcp/scripts/extract-wiki-queries.py`.
2. `help` `query/<anchor>` — full field tables and examples for that section, e.g. `query/task-history-models` (Task fields including `isFrozen`, `importance` / `difficulty`), `query/task-queries`, `query/response-errors`, `query/pagination`.
3. `help` `query` — compact MCP `list_data` usage on this page; not a substitute for the generated HTTP reference.

Query docs describe **Cloud HTTP JSON** (`{code, message, data}`), not raw Android Cursor columns or the MCP list envelope. Use `detail=true` on list tools when you need the full HTTP task object; compact rows omit fields such as `importance` and `difficulty`, but include `isFrozen` when the provider exposes it. Compact rows also omit `subTasks`. Compact task lists send `withSubTasks=false` so Cloud can skip that lookup. List `limit` is 1–100, default 20; an out-of-range limit is clamped and the envelope adds `limitCapped` and `requestedLimit`. HTTP 503 with body code 10003 means the call was not started — wait and retry later, do not hammer.


Get explicit permission for destructive changes. Pass `confirm: true` for `delete_task`, `edit_coin`, `export_backup`, `history_operation`, deletion flags and level-rule changes. Recipe `name` and `desc` are optional with `synthesis_formula.metadata`. Only deleting a recipe needs confirmation. Check the effective backup options before sharing anything. The default includes sensitive account information.

For restore guidance use `help query/files-backup`. A successful file transfer still requires confirmation on the phone. Offer `.db` or `.zip` only when `/info` includes `backup.import_legacy`.

For phone broadcasts use `help broadcasts`. HTTP polling uses `list_events`. `subscribe_events` uses WebSocket push. Subscribe again after a successful reconnect.
