# add_pomodoro

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** add_pomodoro

**Description:** Add tomato timing record

`error_code=save_failed` — The new Pomodoro record could not be saved.

**Example:**

- Add a timing record with a duration of 25 minutes (1500000 ms) and point to a task whose name contains learning: [lifeup://api/add_pomodoro?task_name=learning&duration=1500000](lifeup://api/add_pomodoro?task_name=learning&duration=1500000)
- Add timing record for `2022-08-01 11:00:00` - `2022-08-01 12:00:00`: [lifeup://api/add_pomodoro?start_time=1659322800000&end_time=1659326400000](lifeup://api/add_pomodoro?start_time=1659322800000&end_time=1659326400000)

**Explanation:**

| Parameter        | Meaning                    | Type                    | Example       | Required | Notes |
| ---------------- | -------------------------- | ----------------------- | ------------- | -------- | ----- |
| start_time       | timing start time          | timestamp               | 1659322800000 | no*      | If you know nothing about Timestamp, google it! |
| duration         | focus duration             | number (in milliseconds) <br/>must be greater than 30000 | 1500000 | no* | |
| end_time         | timing end time            | timestamp               | 1659326400000 | no*      |       |
| reward_tomatoes  | whether to reward tomatoes | true or false           | true          | no       | default is false |
| task_id          | task id                    | a number greater than 0 | 1             | no       |       |
| task_gid         | task group id              | a number greater than 0 | 1             | no       | Incompatible with `client_record_id` |
| task_name        | name                       | any text                | learning      | no       | fuzzy search, only one of the tasks found<br/> Incompatible with `client_record_id` |
| ui               | Display rewarded tomatoes UI | true or false         | true          | no       | Introduced in v1.94.0, defaults to true |
| client_record_id | Client record ID | Text | desk-42 | No | `pomodoro.client_record_id` |

Without a client ID, `start_time` or `duration` alone implies an end time of now. `end_time` alone is invalid. `0 < start_time < end_time`, `30000 < duration ≤ end_time - start_time` (ms).

First check that `capabilities` in `/info` includes `pomodoro.client_record_id`. Use a nonblank ID and at least two of the three time fields, all positive integers in milliseconds. Only a valid `task_id` can identify a task. Retrying with the same start, end, duration, task and `reward_tomatoes` returns the original record with `duplicate=true` and no extra reward. Differences or a deleted record cause `record_conflict`. `reward_tomatoes=true` / `false`.

An exact retry with the same `client_record_id` returns the original record’s receipt even if its task was later deleted. A new record referencing a missing or deleted task returns `task_not_found`.

`lifeup://api/add_pomodoro?client_record_id=desk-42&start_time=1659322800000&duration=1500000&task_id=101&reward_tomatoes=true`

**Response** `{"record_id":123,"task_id":101,"tomatoes":1,"duplicate":false}`. An unlinked record has `task_id=0`. `tomatoes` is the record’s tomato count. `ui` controls only the notification.

<br/>
