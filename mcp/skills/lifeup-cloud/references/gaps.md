# Compatibility across phone and Cloud versions

Use the current connection’s `status.info.capabilities`. A higher version number alone cannot establish support. If a required capability is missing, omit the unsupported option, keep existing data and explain any action that still needs the phone. Never test by writing.

| Goal | Required support | Older connections |
| --- | --- | --- |
| Clear a repeat end without changing the schedule | `edit_task.clear_repeat_end` | Edit the positive target only. Remove it on the phone. |
| Finish a final cycle and keep the next frozen | `complete.freeze` | Use the phone for the last cycle. |
| Recalculate coins or XP on a single task write | `task.auto_rewards` | Ask for explicit amounts or use the phone. Do not silently drop an automatic reward request. |
| Resolve dates and auto rewards before applying a template | `task_template.preview` and `task_template.apply` | Keep list, get, rename and create-from-task operations. |
| Search history on the phone | `history.search` | Use `gid` or offset paging. |
| Include unlisted owned items | `item.inventory` | Some inventory may be invisible. |
| Change one part of a recipe | `synthesis_formula.metadata` | Send both ingredient and product arrays on older phones. Only deletion needs confirmation. |
| Preserve condition progress or claim without unlocking | `achievement.condition_ids` or `achievement.claim_only` | Keep conditions untouched. Claim on the phone. |
| Preview saved levels or restore a hidden skill | `level_define.source` or `skill.include_hidden` | Query active rules or visible skills only. |
| Retry a focus record with a stable ID | `pomodoro.client_record_id` | Look up start, end and duration first. |
| Relink without changing rewards | `pomodoro.link_only` | Use the phone. |
| Guard a remote timer action | `pomodoro.expected_session_id` | Get a fresh status before acting. A later session can still replace this one. |
| Edit feelings without overwriting phone changes | `feeling.edit_fields` and `feeling.image_patch` | Use lowercase `append` to add images. Avoid replacing the list. |
| Exclude sensitive account data | `backup.options` | Do not assume the old export excludes it. |
| Hand off an older database or ZIP backup from another client | `backup.import_legacy` | Use a standard `.lfbak` backup. Confirm restoration separately on the phone. See `help query/files-backup`. |
| See each step of a batch | `cloud.batch_results` | Keep separate writes. Recheck uncertain outcomes on the phone. |

Open `help api-index` for commands and `help query-index` for HTTP resources. For levels, item / coin / experience journals, steps and aggregate statistics, use `list_data` as described in `help query`. For conditions, global penalty factors, shop settings or loot-box contents, see `achievement_conditions` under `help query` and the `method/query`, `shop_settings` and `loot_box/v2` topics.
