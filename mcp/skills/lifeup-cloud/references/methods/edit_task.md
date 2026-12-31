# edit_task

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** edit_task

**Description:** Edit content and properties of an existing task

**Example:**
[lifeup://api/edit_task?id=1&todo=Modified task content&notes=notes&coin=10&exp=20&skills=1&skills=2&category=0](lifeup://api/edit_task?id=1&todo=Modified task content&notes=notes&coin=10&exp=20&skills=1&skills=2&category=0)

`lifeup://api/edit_task?id=1&auto_start=true&clear_reminder=true`

`task.auto_rewards` — Set either flag or both to `true` to calculate rewards from the final `importance` and `difficulty`. XP also uses the number of distinct selectable `skills`. Only the amounts are saved. Omit a flag or pass `false` for normal numeric behavior.

This edit recalculates only coins. Send the flag again on later edits to recalculate.

`lifeup://api/edit_task?id=1&difficulty=3&auto_coin=true`

For monthly or yearly repeats, changing a date updates that day in future cycles. The last day of a month stays at month end.

`/info` → `capabilities` — Check the corresponding capabilities first. Older clients may ignore new parameters and still apply other changes.

- Choose only one of `remind_time`, either relative reminder or clearing the reminder. Offsets require the corresponding time. Zero means at that time.
- An explicit mode selects the matching positive value. Otherwise add prefers a supplied date and edit prefers a positive count. Zero alone never clears a rule. The count must be at least the current cycle. Omitted behavior and inclusivity retain their values, defaulting to termination and an inclusive end.
- Use valid numbers and the flags `true` or `false`. For example, `repeat_target_times=abc` returns `invalid_parameter` and leaves the title and rewards in the same edit unchanged.
- `task.edit_fields` — Omitted fields keep their values. `skills=` clears attributes and `items=[]` clears item rewards. Changing count targets or rewards may reset progress and reverse settled rewards. If changing the target count or attributes resets proportional settlement, previously awarded XP is deducted from the original attributes.
- Unfinished, unfrozen tasks schedule reminders using the saved, recalculated time. Removing the deadline disables the old deadline reminder.
- For local tasks set to start on the due date, changing `deadline` recalculates the start time and relative reminders. Only `start_time` or `auto_start=true` explicitly switches the start mode.

| Parameter           | Meaning              | Values                | Example   | Required | Notes                           |
| ------------------ | -------------------- | -------------------- | --------- | -------- | ------------------------------- |
| id                 | Task ID              | number greater than 0 | 1        | No*      | One of id, gid, or name required |
| gid                | Task group ID        | number greater than 0 | 1        | No*      | One of id, gid, or name required |
| name               | Task name            | any text             | Write diary| No*      | One of id, gid, or name required |
| todo               | Task content         | any text             | Write weekly| No      |                                |
| notes              | Notes                | any text             | Note content| No      |                                |
| coin               | Coin reward          | number >= 0         | 10        | No       | Coins earned upon completion, subject to system limits    |
| coin_var           | Coin variance        | number greater than 0 | 1        | No       | Random reward between [coin, coin+coin_var] |
| auto_coin | Calculate coins once | `true`, `false` | true | No | Replaces `coin` and sets `coin_var` to 0. |
| auto_exp | Calculate XP once | `true`, `false` | true | No | Replaces `exp`. No eligible skills means 0 XP. |
| exp                | Experience reward    | number >= 0          | 20        | No       | Experience points earned, subject to system limits        |
| skills             | Skill IDs            | array of numbers greater than 0 | 1 | No    | Supports arrays (e.g., &skills=1&skills=2) |
| category           | List ID              | number greater than or equal to 0 | 0 | No  | 0 for default list, smart lists not supported |
| frequency          | Repeat frequency     | integer              | 0         | No       | Defaults to 0 (once)<br/>0 - Once<br/>1 - Daily<br/>N (N>1) - Every N days<br/>-1 - Unlimited<br/>-3 - Ebbinghaus (requires v1.99.1)<br/>-4 - Monthly<br/>-5 - Yearly |
| weekdays           | Weekdays             | `1,3,5` or `none`    | 1,3,5     | No       | v1.106.0+; same as add_task. Omit to leave unchanged; `none` clears to daily; setting frequency to a non-1 value also clears weekdays |
| importance         | Importance level     | [1, 4]              | 1         | No       | Defaults to 1                   |
| difficulty         | Difficulty level     | [1, 4]              | 2         | No       | Defaults to 1                   |
| deadline           | Due date             | timestamp (milliseconds) | 1640995200000 | No |                               |
| no_deadline        | No deadline          | true/false         | true     | No       | v1.104.0+; only valid for repeating tasks. Passing `&no_deadline=true` clears the specific due time |
| remind_time        | Reminder time        | timestamp (milliseconds) | 1640995200000 | No |                               |
| reminder_before_start_ms | Reminder before start | ≥ 0 ms | 0 | No | `task.relative_reminder` |
| reminder_before_deadline_ms | Reminder before deadline | ≥ 0 ms | 600000 | No | `task.relative_reminder` |
| clear_reminder | Clear reminder | `true` / `false` | true | No | `remind_time=null` leaves the reminder unchanged.<br/>`edit_task.clear_reminder` |
| auto_start | Restore automatic start | `true` / `false` | true | No | Local non-Ebbinghaus tasks only. Cannot combine with `start_time`<br/>`edit_task.auto_start` |
| clear_background | Remove background | `true` / `false` | true | No | Cannot combine with `background_url`, `background_alpha`, `enable_outline`, `use_light_remark_text_color`<br/>`edit_task.clear_background` |
| start_time         | Start time           | timestamp (milliseconds) | 1640995200000 | No |                               |
| color              | Tag color            | color string         | #66CCFF   | No       | # must be escaped as %23        |
| background_url     | Background image URL | web URL address      | http://example.com/bg.jpg | No |                         |
| background_alpha   | Background opacity   | floating point between [0, 1] | 0.5 | No   |                                |
| enable_outline | Enable text outline | true or false | false | No | Can style an existing background without replacing it |
| use_light_remark_text_color | Use light text for notes | true or false | false | No | Can style an existing background without replacing it |
| item_id            | Item ID              | number greater than 0 | 1        | No*      | One of item_id or item_name required |
| item_name          | Item name            | any text             | Treasure  | No*      | One of item_id or item_name required |
| item_amount        | Item amount          | [1, 99]             | 1         | No       | Defaults to 1                   |
| items              | Items reward JSON    | JSON text           | [{"itemId":1,"amount":1}] | No | Set multiple item rewards |
| auto_use_item      | Auto use item        | true or false        | false     | No       |                                |
| frozen             | Freeze status        | true or false        | false     | No       | Defaults to false              |
| freeze_until       | Freeze until         | timestamp (milliseconds) | 1640995200000 | No | Only effective when frozen is true |
| coin_penalty_factor| Coin penalty factor  | floating point between [0, 100) | 0.5 | No |                                |
| exp_penalty_factor | Experience penalty factor | floating point between [0, 100) | 0.5 | No |                             |
| write_feelings     | Enable feelings      | true or false        | false     | No       |                                |
| pin                | Pin task             | true or false        | false     | No       |                                |
| words              | Completion reward text | any text           | Great job!| No       | Motivational text shown when task is completed |
| task_type        | Task type           | [0, 4]              | 0          | No       | Requires v1.99.1<br/>0 - Normal task<br/>1 - Count task<br/>2 - Negative task<br/>3 - API task<br/>4 - Timed task (v1.102.0+) |
| target_times     | Target times        | number > 0          | 1          | No       | Only valid when task_type is 1 (count task) |
| is_affect_shop_reward | Affect shop reward | true/false      | false    | No       | Only valid when task_type is 1 (count task), whether to affect the reward calculation of items |
| enable_proportional_settlement | Enable proportional settlement | true/false | false | No | v1.104.0+; only valid when task_type is 1 (count task). For existing count tasks, this parameter can be passed alone to turn proportional settlement on or off; changing this setting or reward configuration may reset or roll back settled progress according to app rules |
| expected_focus_minutes | Expected focus minutes | number > 0 | 25 | No | Only valid when task_type is 4 (timed task); defaults to 25 (v1.102.0+) |
| repeat_end_mode | Repeat end mode | 0 or 1 | 0 | No | 0 → `repeat_target_times`, 1 → `repeat_end_date`. `task.repeat_end_mode` |
| repeat_target_times | Repeat end count | number > 0 | 3 | No | `repeat_end_mode=0`, ≥ `current_cycle` (v1.102.0+) |
| repeat_end_date | Repeat end date | timestamp (milliseconds) | 1640995200000 | No | Only valid for repeating tasks (frequency is not 0 / -1) (v1.102.0+) |
| repeat_end_behavior | Repeat end behavior | 0 or 1 | 0 | No | 0 - Terminate task after reaching end condition<br/>1 - Freeze task after reaching end condition (v1.102.0+) |
| repeat_end_inclusive | Include end time | `true` / `false` | true | No | `repeat_end_mode=1`<br/>`task.repeat_end_mode` |
| clear_repeat_end | Remove repeat end | `true` / `false` | true | No | Local non-Ebbinghaus tasks only. Removing the end rule also requires an unfinished task. Cannot combine with `repeat_target_times`, `repeat_end_*`<br/>`edit_task.clear_repeat_end` |
| coin_set_type     | How to set coin value | One of:<br/>absolute<br/>relative | absolute | No | absolute - directly set coin to value<br/>relative - add/subtract from original coin value |
| exp_set_type      | How to set exp value | One of:<br/>absolute<br/>relative | absolute | No | absolute - directly set exp to value<br/>relative - add/subtract from original exp value |

**Response:**

| Field     | Type    | Description      | Example | Notes             |
| --------- | ------- | ---------------- | ------- | ---------------- |
| task_id   | Number  | Task ID          | 1000    |                  |
| task_gid  | Number  | Task group ID    | 1000    |                  |
| current_cycle | Number | Current cycle | 2 |  |
| repeat_end_enabled | `true` / `false` | Repeat end set | true |  |
| repeat_end_mode | Number | Repeat end mode | 0 | `repeat_end_enabled=true` |
| repeat_end_behavior | Number | Repeat end behavior | 1 | `repeat_end_enabled=true` |
| repeat_end_inclusive | `true` / `false` | Include end time | true | `repeat_end_enabled=true` |
| repeat_target_times | Number | Repeat end count | 3 | `repeat_end_mode=0` |
| repeat_end_date | Number | Repeat end date | 1924992000000 | `repeat_end_mode=1` |
| auto_start | `true` / `false` | Automatic start | true |  |
| reminder_enabled | `true` / `false` | Reminder set | true |  |
| background_enabled | `true` / `false` | Custom background set | false |  |

<br/>
