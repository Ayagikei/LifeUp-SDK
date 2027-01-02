# edit_pomodoro

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** edit_pomodoro

**Description:** Only existing records can be edited. Missing records return `entity_not_found`. Omitted times and task links remain unchanged.

`error_code=save_failed` — The record could not be updated or deleted, or its task link could not be saved.

**Example:**

- Edit a record with a specified ID, set duration to 45 minutes (2700000 ms), and reward tomatoes: [lifeup://api/edit_pomodoro?edit_item_id=123&duration=2700000&reward_tomatoes=true](lifeup://api/edit_pomodoro?edit_item_id=123&duration=2700000&reward_tomatoes=true)
- Edit a record by start and end time: [lifeup://api/edit_pomodoro?start_time=1659322800000&end_time=1659326400000&edit_item_id=456](lifeup://api/edit_pomodoro?start_time=1659322800000&end_time=1659326400000&edit_item_id=456)

**Parameters:**

| Parameter       | Meaning                    | Type                  | Example       | Required | Notes                                            |
| --------------- | -------------------------- | --------------------- | ------------- | -------- | ------------------------------------------------ |
| task_id         | Task ID                    | Number greater than 0 | 101           | No       | Unique identifier for the task                   |
| task_gid | Task group ID | Number greater than 0 | 5 | No |  |
| task_name | Task name | Any text | Study | No |  |
| start_time | Timing start time | Timestamp | 1659322800000 | No | `0 < start_time < end_time` (ms) |
| end_time | Timing end time | Timestamp | 1659326400000 | No |  |
| duration | Focus duration | Number (milliseconds) | 2700000 | No | `30000 < duration ≤ end_time - start_time` (ms) |
| reward_tomatoes | Whether to reward tomatoes | true or false         | true          | No       | Default is false                                 |
| edit_item_id    | ID of the item to edit     | Number greater than 0 | 123           | Yes      | Specifies the record ID to edit                  |
| ui              | Display reward tomatoes UI | true or false         | true          | No       |                                                  |
| delete          | Delete the record          | true or false         | true          | No       | v1.105.1+. Soft-deletes the pomodoro record (`isDel`), same as the app |
| link_only | Edit task link only | boolean | true | No | Default `false` |
| clear_task | Unlink task | boolean | true | No | Default `false` |

First check that `capabilities` in `/info` includes `pomodoro.link_only`. With `link_only=true`, pass `task_id` to switch tasks or omit it to keep the link. Use `clear_task=true` alone to unlink, without `task_id`. Both operations preserve duration and rewards. Omit all of the following. `duration`, `start_time`, `end_time`, `reward_tomatoes`, `task_gid`, `task_name`, `delete=true`.

`reward_tomatoes=true` deducts the previous reward, including half tomatoes, then recalculates the reward in whole tomatoes. `link_only=true` leaves rewards unchanged.

`lifeup://api/edit_pomodoro?edit_item_id=123&link_only=true&task_id=101`

`lifeup://api/edit_pomodoro?edit_item_id=123&clear_task=true`

**Response** An unlinked record has `task_id=0`. `tomatoes` is the record’s tomato count. `ui` controls only the notification.

- `edit_pomodoro` → `record_id`, `task_id`, `tomatoes`
- `link_only=true` / `clear_task=true` → `record_id`, `task_id`
- `delete=true` → `id`

<br/>
