# Tasks

Wiki: add_task / complete / give_up / freeze / unfreeze / delete_task / edit_task. Extra fields: `help` `api-index`.

## complete_task

Exactly one selector:

- `id` — this cycle (changes on repeat)
- `gid` — group id (stable)
- `name` — fuzzy, one match
- `ui` default `false`

Count tasks via `call_api` `complete`: `count`, `count_set_type` (`absolute`|`relative`, default relative), `count_force_sum_up`, `reward_factor`. Only unfinished tasks.

On `complete.freeze` phones, a synchronous completion can return `id`, `operation` and, when a next cycle is created, `next_task_id` and `next_frozen`. Count updates below target do not finish the cycle. Penalty tasks can return `operation=give_up`. A final cycle configured to freeze should be completed on the phone if this capability is missing.

## add_task

Common fields: `todo` (required), `notes`, `importance`, `difficulty`, `coin`, `exp`, `auto_coin`, `auto_exp`, `skills[]`, `category`, `frequency`, `weekdays`, `item_id`|`item_name`.

With `task.auto_rewards`, set `auto_coin=true` and/or `auto_exp=true` on `add_task` or `call_api` → `edit_task` to recalculate just once. For example, `{"method":"edit_task","params":{"id":123,"difficulty":2,"auto_coin":true}}` replaces coins and clears variance without changing XP. The phone uses the updated levels and, for XP, the selected skills (none means zero). Only the amounts are saved. Omit the flags to keep normal numeric edits. Changing count-task rewards can reset progress and reverse prior settlements.

`frequency`: `0` once, `1` daily, `N>1` every N days, `-1` unlimited, `-3` Ebbinghaus, `-4` monthly, `-5` yearly.

`weekdays`: `1,3,5` (Mon=1 … Sun=7), days to repeat. Implies daily (`frequency=1`). `none` is rejected on add; on edit via `call_api`, `none` clears back to daily.

Returns `task_id` / `task_gid` in `calls[].data`. Outer HTTP 200 is not enough.

Omit unused scalar fields. In `edit_task`, `remind_time=null` preserves the reminder. Use `clear_reminder=true` to remove it. Subtask reminders retain their own `null` removal rule.

Also on wiki / `call_api`: `coin_var`, `deadline`, `no_deadline`, `color`, `background_*`, `start_time`, `auto_use_item`, `remind_time`, `pin`, `words`, `frozen`, `freeze_until`, `*_penalty_factor`, `write_feelings`, `item_amount`, `items`, `task_type`, `target_times`, `is_affect_shop_reward`, `enable_proportional_settlement`, `expected_focus_minutes`, `repeat_end_*`.

## Edit a task

Read the exact current `id` and `detail=true`. For `task.edit_fields`, check `taskType`, `countProgress`, `currentCycle`, `isAutoStart` and `startAtDeadline`. Omitted values on an older phone are unknown. Use `schemeFrequency` when available. Send only fields the user changed.

- `edit_task.clear_repeat_end` allows `clear_repeat_end=true` alone with a selector. Keep the frequency, check `repeat_end_enabled=false`. To set an end, choose a count or date. Do not send both. Zero does not remove a rule. `task.repeat_end_mode` supports explicit mode and date inclusion.
- `edit_task.auto_start`, `edit_task.clear_background` and `edit_task.clear_reminder` enable `auto_start=true`, `clear_background=true` and `clear_reminder=true` respectively.
- With `task.relative_reminder`, send one of `reminder_before_start_ms` or `reminder_before_deadline_ms`. Zero is a reminder at the time itself. A new before-deadline reminder needs a deadline. Never combine relative times with an absolute reminder or a clear flag.
- Use `task_template` with `method=update` for supported patches. `method=preview` resolves the phone time zone, dates, subtask count and coins. `method=apply` creates a task. Require the matching `task_template.patch`, `task_template.preview` or `task_template.apply` capability. Use a template ID, not a task ID, for these operations.

## Focus records and timers

1. With `pomodoro.client_record_id`, save a unique ID for each session **before** sending `add_pomodoro`. Use stable positive millisecond times and a duration over 30 seconds. Pin `task_id` if linked. For example, `{"method":"add_pomodoro","params":{"client_record_id":"desk-42","start_time":1800000000000,"duration":1500000,"task_id":101,"reward_tomatoes":false,"ui":false}}`. Replace the example ID for each real session.
2. On an uncertain result, check the phone. An intentional retry must keep the same ID, times, task and reward choice. `duplicate=true` acknowledges the existing `record_id`. Stop on `record_conflict`. Old phones need a time/length lookup first. An ambiguous match requires user verification.
3. With `pomodoro.link_only`, `edit_pomodoro` with `edit_item_id` and `link_only=true` plus `task_id` changes the link. Use `clear_task=true` without a task ID to unlink. Leave time and reward fields out of a link edit.
4. For `pomodoro.expected_session_id`, read `pomodoro_timer` status. Use the appropriate `countdown_session_id` or `count_up_session_id` as `expected_session_id`. For a stopped countdown with no ID (missing, `null`, or the string `"null"` from Cloud), pass `expected_session_id=idle`. On `applied=false` refresh before acting on a different session.
