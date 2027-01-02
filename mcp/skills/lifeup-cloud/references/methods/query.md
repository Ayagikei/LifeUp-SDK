# query

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** query

**Description:** query parameters

`error_code=provider_only` — `query?key=profile` requires an authorized ContentProvider caller.

**Example:** - Query the current number of coins: [lifeup://api/query?key=coin](lifeup://api/query?key=coin)
- Query broadcast events switch: [lifeup://api/query?key=broadcast](lifeup://api/query?key=broadcast) → `{enabled}`

| Parameter   | Meaning              | Type                                                         | Example | Required                                    | Notes                                                        |
| ----------- | -------------------- | ------------------------------------------------------------ | ------- | ------------------------------------------- | ------------------------------------------------------------ |
| key         | type of query        | Only one of the following values:<br/>coin<br/>atm<br/>item<br/>item_id_list<br/>tomato<br/>task<br/>broadcast<br/>achievement<br/>credit_limit<br/>punishment<br/>capabilities<br/>profile | coin    | yes                                         | coin - current amount of coins<br/>atm - current ATM balance<br/>item - Item information for the specified `itemId`<br/>item_id_list - List of item IDs specified by `categoryI...
| achievement_id | Achievement ID | integer | 12 | Only for `key=achievement` | > 0 |
| item_id     | the id of the item   | a number greater than 0                                      | 1       | When the key is `item`, it must be provided |                                                              |
| category_id | the Shop category id | Number greater than or equal to 0                            | 0       | no*                                         | Required only when the key is `item_id_list`, representing the ID of the list to be queried. |
| task_id / taskId | Task ID          | Number greater than 0                                        | 1       | When key is `task`, one of three* is required | Queried task ID |
| task_gid / taskGid / task_group_id / taskGroupId | Task group ID | Number greater than 0 | 1 | When key is `task`, one of three* is required | Queried task group ID |
| task_name / taskName | Task name      | Any text                                                     | Study   | When key is `task`, one of three* is required | Fuzzy-matched task name |
| withSubTasks | Include sub-tasks   | true or false                                                | true    | No                                          | Available only when key is `task`; defaults to true |

An authorized ContentProvider caller can use `lifeup://api/query?key=capabilities` to read phone features. The `capabilities` extra is a JSON array encoded as text. For Cloud requests use `/info`, which accounts for the bridge.

With authorized ContentProvider access, `lifeup://api/query?key=profile` returns `profile_id`, the UUID of the current save. Optionally pass a positive `item_id` to also get `item_name` and `item_created_at` (milliseconds since the Unix epoch) when available.

`lifeup://api/query?key=achievement&achievement_id=12`

- `achievement_id`, `name`, `desc`, `progress`, `status`, `unlocked_time`, `color`, `secret`, `secretMasked`, `unclaimedCount`, `exp`, `coin`, `coinVariable`, `items` (JSON array as text). A locked secret achievement has `secretMasked=true`. Never write its placeholders back.
- Only when visible — `skills` (JSON array as text), `autoUseItem`, `writeFeeling`.
- `key=credit_limit` → `value`. `key=punishment` → `exp_factor`, `coin_factor`.

**`key=task` (ContentProvider)** — Authorized task queries also return the following editing fields. Treat missing optional values as unknown.

- `taskType`, `currentCycle`, `isAutoStart`, `startAtDeadline`, `isTeamTask`, `isFrozen`, `importance`, `difficulty`, `autoUseItem`, `writeFeelings`.
- `countProgressCurrent`, `countProgressTarget`, `isAffectShopReward`, `enableProportionalSettlement`, `expectedFocusMinutes`.
- `reminderBeforeStartMillis`, `reminderBeforeDeadlineMillis`.
- `repeatEndMode` (`COUNT`, `DATE`), `repeatEndBehavior` (`TERMINATE`, `FREEZE`), `repeatEndTargetCycleCount`, `repeatEndDateMillis`, `repeatEndInclusive`.

**Return Value:**

Only supported since version 1.90.2

When querying coin/atm:

| Parameter | Meaning                             | Type               | Example | Required | Notes |
| --------- | ----------------------------------- | ------------------ | ------- | -------- | ----- |
| value     | Numeric value returned by the query | number             | 1000    | yes      |       |

When querying an item:

| Parameter        | Meaning                         | Type     | Example   | Required | Notes |
| ---------------- | ------------------------------- | -------- | --------- | -------- | ----- |
| item_id          | the id of the item              | number   | 1         | yes      |       |
| name             | the name of the item            | any text | Coffee    | yes      |       |
| desc             | description                     | any text |           | no       |       |
| icon             | icon URL                        | any text | icon.webp | no       | If it is a local file, only the file name is returned |
| category_id      | category data id                | number   | 1         | yes      |       |
| stock_number     | shop stock quantity             | number   | -1        | yes      | `-1` represents infinite shop inventory |
| own_number       | the own number in the Inventory | number   | 10        | yes      |       |
| price            | the price                       | number   | 100       | yes      |       |
| order            | sort by                         | number   | 100       | yes      | Weight value when custom sorting |
| disable_purchase | Whether to disable purchase     | true or false | true | yes |       |
| purchase_limit   | Restriction rules               | JSON text | [{"limitType":0,"limitNumber":5}] | yes | Current restriction list |
| limit_scope      | Restriction scope               | purchase / use / both | use | yes | Returned as API text value |
| title_color_string | Title color | string | #66CCFF | yes |  |
| action_text | Use button text | string | "" | yes |  |
| unlist | Unlisted | boolean | false | yes |  |
| disable_use | Use disabled | boolean | false | yes |  |

When querying item_id_list:

| Parameter | Meaning                           | Type   | Example | Required | Notes |
| --------- | --------------------------------- | ------ | ------- | -------- | ----- |
| item_ids  | Comma-separated item ID array     | string | 1,2,3,4 | yes      |       |

When querying tomato:

| Parameter | Meaning                  | Type   | Example | Required | Notes |
| --------- | ------------------------ | ------ | ------- | -------- | ----- |
| total     | Total tomato count       | number | 100     | yes      |       |
| available | Available tomato count   | number | 50      | yes      |       |
| exchanged | Exchanged tomato count   | number | 50      | yes      |       |

When querying task (v1.101.0+):

| Parameter   | Meaning                      | Type        | Example | Required | Notes                           |
| ----------- | ---------------------------- | ----------- | ------- | -------- | ------------------------------- |
| _ID         | Task ID                      | number      | 1       | yes      | -                               |
| _GID        | Task group ID                | number      | 1       | yes      | -                               |
| name        | Task name                    | text        | Study   | yes      | -                               |
| notes       | Notes                        | text        | -       | no       | May be empty                    |
| status      | Task status                  | number      | 0       | yes      | 0=incomplete, 1=completed       |
| startTime   | Start time                   | number      | -       | yes      | Unix timestamp (milliseconds)   |
| deadline    | Deadline time                | number      | -       | no       | Unix timestamp (milliseconds), may be empty |
| remindTime  | Remind time                  | number      | -       | no       | Unix timestamp (milliseconds), may be empty |
| frequency   | Repetition frequency         | number      | -       | yes      | -                               |
| weekdays    | Weekdays                     | text        | 1,3,5   | no       | v1.106.0+; empty when not weekday mode. 1=Monday … 7=Sunday |
| exp         | EXP reward                   | number      | -       | yes      | -                               |
| skillIds    | Skill ID list                | JSON text   | -       | yes      | JSON array format               |
| coin        | Coin reward                  | number      | -       | no       | May be empty                    |
| coinVariable| Random coin reward           | number      | -       | no       | May be empty                    |
| itemId      | First reward item ID         | number      | -       | no       | May be empty                    |
| itemCount   | First reward item count      | number      | -       | no       | Returned when itemId exists     |
| items       | Item reward list             | JSON text   | -       | yes      | JSON array format               |
| words       | Completion incentive words   | text        | -       | no       | May be empty                    |
| categoryId  | Category ID                  | number      | -       | no       | May be empty                    |
| order       | Order                        | number      | -       | yes      | -                               |
| name_extended | Extended name              | text        | -       | yes      | Same as name                    |
| subTasks    | Sub-task list                | JSON text   | -       | yes      | JSON array format, see below    |

**Sub-tasks (subTasks) field description:**

The `subTasks` field is a JSON array, each element contains the following fields:

- `id`: Sub-task ID
- `gid`: Sub-task group ID
- `todo`: Sub-task content
- `status`: Sub-task status (0=incomplete, 1=completed)
- `remindTime`: Remind time (Unix timestamp, milliseconds)
- `exp`: EXP reward
- `coin`: Coin reward
- `coinVariable`: Random coin reward
- `items`: Item reward list
- `order`: Order
- `autoUseItem`: Whether to automatically use item

> [!NOTE]
> The tables above describe **URL Scheme Activity** `query` and **broadcast extras**. They do **not** include `effects` or `background`, to avoid leaking local image URLs. Authorized Content Provider reads, Cloud, and MCP with `detail=true` are covered below.

### Authorized reads: `effects` and task background :id=authorized-read-effects-background

Requires App **v1.109.6+** and updated Cloud/SDK.

| Read path | Item `effects` | Task `background` |
| --------- | -------------- | ------------------- |
| Authorized Content Provider (`query` with `key=item` / `key=task`) | JSON string `[{type,info}]`, same shape as `item` writes | JSON string `{"url","alpha","enableOutline","useLightRemarkTextColor"}`; **per-task custom background only** (not global/history) |
| Cloud `GET /items`, `GET /tasks` `data` entries | Structured array/object (not a nested string) | Same |
| Missing / `null` | **Unavailable** (old client or not exported), not an empty list | Missing/not exported: read **unavailable** (older provider or export limits)—**not** proof the App has no task background |
| `[]` (effects only) | No use effects | — |

**Icons and background URLs**

- Local `content://` URIs: display via Cloud `GET /files/{encodeURIComponent(uri)}`; remote `https://` links may be shown directly.
- When Cloud auth is enabled, send `Authorization` **only to Cloud**, never to third-party image hosts; display links omit the token and are **not** write parameters for `item` / `edit_task`.
- MCP with `detail=true` returns `effects`, `background`, plus display-only **`iconUrl` / `backgroundUrl`**; compact lists omit them. Full HTTP fields: `help query-index`.

- URLs in effect `info` and some background reads may include private query parameters; do not share them or auto-fetch them in untrusted contexts.
**Also on authorized reads (v1.109.6+):** `schemeFrequency` on `query` `key=task` and `/tasks` — recurrence for writes (Ebbinghaus `-3`; legacy `frequency` may still read `1`).

**Edit/write notes:** reward writes accept `amount` where reads use `itemCount`. Editing tasks, subtasks, or achievements rejects non-existent item IDs and invalid condition/skill sets; explicit empty arrays clear those collections. Count-type targets require a **positive** `target_times`.


<br/>

Use `help method/query` for this API and `help query` for listing resources.
