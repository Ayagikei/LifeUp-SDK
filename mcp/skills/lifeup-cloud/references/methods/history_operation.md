# history_operation

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** history_operation

**Description:** Operate on completed/abandoned/expired tasks

**Examples:**

- Delete history task: [lifeup://api/history_operation?id=1&operation=delete](lifeup://api/history_operation?id=1&operation=delete)
- Mark task as given up: [lifeup://api/history_operation?id=1&operation=set_to_give_up](lifeup://api/history_operation?id=1&operation=set_to_give_up)
- Restart task: [lifeup://api/history_operation?id=1&operation=restart](lifeup://api/history_operation?id=1&operation=restart)
- Undo completion: [lifeup://api/history_operation?id=1&operation=undo_complete](lifeup://api/history_operation?id=1&operation=undo_complete)

!> This API is only applicable to non-uncompleted tasks (completed, given up, or expired)

| Parameter      | Meaning           | Values               | Example    | Required | Notes                           |
| ------------- | ----------------- | -------------------- | ---------- | -------- | ------------------------------- |
| id            | Task ID           | number greater than 0 | 1         | Yes      | ID of the history task          |
| operation     | Operation type    | One of:<br/>delete<br/>complete<br/>undo_complete<br/>set_to_give_up<br/>set_to_overdue<br/>edit_completed_time<br/>restart | delete | Yes | delete - Delete task<br/>complete - Mark as completed<br/>undo_complete - Undo completion<br/>set_to_give_up - Mark as given up<br/>set_to_overdue - Mark as expired<br/>edit_completed_time - Modify completion time<br/>restart - Restart task |
| completed_time | Completion time   | timestamp (milliseconds) | 1640995200000 | No* | Required only when operation is edit_completed_time |

**Response:**

| Field    | Type    | Description    | Example | Notes                    |
| -------- | ------- | -------------- | ------- | ------------------------ |
| task_id  | Number  | Task ID        | 1000    | ID of the operated task  |

#### Notes on `undo_complete`

> [!NOTE]
> Cross-day undo for recurring tasks requires **v1.107.3+**.

When `operation` is `undo_complete`:

- If undo is not allowed, the call fails with `error_code=undo_not_allowed` and the task is left unchanged.
- On success, the response still contains `task_id`; the specified history task becomes uncompleted again.

**Non-repeating tasks:** Rules are unchanged from earlier versions.

**Ordinary local repeating tasks** (on a fixed repeat schedule—every N days (including daily or weekly), monthly, or yearly—with a finite deadline for each period; not Ebbinghaus, not team tasks, not unlimited repeat, and not no-deadline):

**Shared conditions** (same completion day and cross-day):

- The target must be the **latest completed period** in its repeat group.
- There is **at most one** active successor, and it must be the **direct** successor of the period you are undoing.

- **Same calendar day as completion:** Undo is allowed when the shared conditions above are met (other same-day behavior is unchanged from earlier versions).
- **Cross-day** (from v1.107.3): Undo is also allowed when the shared conditions above are met and the **deadline of that completed period** has not passed yet. Here “deadline” means the period’s scheduled due time, **not** the actual completion time recorded when you finished the task.
- Cross-day undo additionally requires:
  - No other **ended** subsequent periods exist in the group (given up, overdue, or hidden records count).
  - That direct successor is still pristine: not edited, frozen, or completed.
  - The successor has no count progress, proportional settlement, completed subtasks, or focus (Pomodoro) records tied to it.
- **No new cross-day support** for: no-deadline tasks, unlimited repeat, Ebbinghaus mode, or team tasks. Other existing rules still apply.

When undo succeeds for a repeating task, the completed period is restored to uncompleted, and the original start/deadline settings of that period are kept unchanged. For **cross-day** undo specifically, any unmodified direct successor generated for the next period is also removed.

<br/>
