# Statistics

Source: https://docs.lifeupapp.fun/en/#/guide/api-reference?id=get-statistics

Help topic: `query/get-statistics`

## Statistics :id=get-statistics

The following defaults apply when `include_start` is omitted or set to `false`. `GET /statistics` returns one `Statistics` object. Optional `time_range_start` and `time_range_end` use Unix milliseconds and the same SDK forwarding rule: both valid and start < end, otherwise no range is sent. Without a range, the app uses its first recorded timestamp through now; if none exists, it uses the last 30 days. `usingDays` and `companionDays` are lifetime values even when a range is provided. The other metrics are computed by their respective app statistics methods; do not assume that all underlying metric queries share identical endpoint inclusion rules.

With `include_start=true`, supply both timestamps as valid integers with `time_range_start < time_range_end`. The start can be `0`. A missing or invalid range fails the request.

`pomodoro.include_start` — Only affects focus records in a valid range. The start is excluded by default and included when enabled. `include_start=false` → `(start, end]`, `include_start=true` → `[start, end]`.

`activity` — Optional period activity summary for the eight activity metrics. When present, it always covers the inclusive `[start, end]` range regardless of `include_start` and excludes deleted records. Values are gross units, not event counts, and positive and negative flows are not combined. `expGained` and `expLost` are recorded ledger XP, not current skill balances; historical grants split across more than three skills can overlap. Each field is a signed 64-bit integer. Older app or cloud versions may omit `activity` or return `null`; `0` means a known zero.

```text
GET /statistics?time_range_start=1700000000000&time_range_end=1700086400000&include_start=true
```

```json
{"code":200,"message":"success","data":{"start":1700000000000,"end":1700086400000,"tomatoes":3,"tomatoesExact":3.5,"pomodoroMinutes":100,"focusCount":4,"tasksCompleted":3,"tasksTotal":4,"taskCompleteRate":0.75,"feelingsCount":1,"usingDays":30,"companionDays":32,"interestChanged":2,"coinPurchaseConsumed":10,"activity":{"expGained":120,"expLost":10,"itemsGained":4,"itemsPurchased":2,"itemsFromLootBoxes":1,"itemsUsed":1,"itemsInSynthesis":1,"boxesOpened":1}}}
```

### Statistics :id=model-statistics

| Field | JSON type | Meaning |
| --- | --- | --- |
| `start` | integer or null | Effective range start in Unix milliseconds. |
| `end` | integer or null | Effective range end in Unix milliseconds. |
| `tomatoes` | integer | Earned tomato statistic. |
| `tomatoesExact` | number / `null` | Includes half tomatoes. The legacy field rounds down. `tomatoesExact=3.5` → `tomatoes=3`. |
| `pomodoroMinutes` | integer | Focus duration in minutes. |
| `focusCount` | integer | Focus session count. |
| `tasksCompleted` | integer | Completed task count used by the completion statistic. |
| `tasksTotal` | integer | Total task count used by that statistic. |
| `taskCompleteRate` | number | Completion ratio. |
| `feelingsCount` | integer | Feeling count. |
| `usingDays` | integer | Lifetime usage days. |
| `companionDays` | integer | Lifetime companion days. |
| `interestChanged` | integer | Interest coin change statistic. |
| `coinPurchaseConsumed` | integer | Purchase coin consumption statistic. |
| `activity` | object or `null` | Optional period activity summary; when present, uses the inclusive `[start, end]` range regardless of `include_start` and excludes deleted records. Older app or cloud versions may omit it or return `null`; `0` means a known zero. |
| `activity.expGained` | integer | Gross ledger XP gained in the range; not current skill balance. Historical grants split across more than three skills can overlap. |
| `activity.expLost` | integer | Gross ledger XP lost in the range. |
| `activity.itemsGained` | integer | Gross positive inventory units (all increase sources) in the range; units, not events. |
| `activity.itemsPurchased` | integer | Positive units from purchases; subset of `itemsGained`, do not add again. |
| `activity.itemsFromLootBoxes` | integer | Positive units from loot-box openings; subset of `itemsGained`, do not add again. |
| `activity.itemsUsed` | integer | Units consumed by direct use. |
| `activity.itemsInSynthesis` | integer | Units consumed as synthesis ingredients. |
| `activity.boxesOpened` | integer | Boxes opened, counted as decreases. |
| `coinIconUri` | string or `null` | Optional custom coin icon (content URI). Read it through `/files/{url}`; use the default coin if missing or unavailable. |
