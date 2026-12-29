# Pomodoro records

Source: https://docs.lifeupapp.fun/en/#/guide/api-reference?id=get-pomodoro-records

Help topic: `query/get-pomodoro-records`

## Pomodoro records :id=get-pomodoro-records

The following defaults apply when `include_start` is omitted or set to `false`. `GET /pomodoro_records` returns `PomodoroRecord[]`. `offset` defaults to 0, `limit` to 100; no explicit clamp. Optional `time_range_start` and `time_range_end` are Unix milliseconds. The SDK forwards the range only when both parse as 64-bit integers and start is less than end; otherwise the range is silently omitted.

Without a range, completed, nondeleted records with `startTime != endTime` and positive `endTime` are returned in `endTime DESC, startTime DESC, id DESC` order. A valid range selects `start < endTime <= end` (`include_start=false`) and excludes deleted rows.

With `include_start=true`, supply both timestamps as valid integers with `time_range_start < time_range_end`. The start can be `0`. A missing or invalid range fails the request.

`pomodoro.include_start` — Only affects focus records in a valid range. The start is excluded by default and included when enabled. `include_start=false` → `(start, end]`, `include_start=true` → `[start, end]`.

```text
GET /pomodoro_records?time_range_start=1700000000000&time_range_end=1700086400000&include_start=true
```

> [!WARNING]
> Some older builds can miss records during time-filtered pagination. If unsure, omit the range and filter locally after paging.

```json
{"code":200,"message":"success","data":[{"id":1,"startTime":1700000000000,"endTime":1700001500000,"duration":1500000,"reward":1.0}]}
```

### PomodoroRecord :id=model-pomodoro-record

| Field | JSON type | Meaning |
| --- | --- | --- |
| `id` | integer or null | Record ID. |
| `startTime` | integer or null | Start Unix time in milliseconds. |
| `endTime` | integer or null | End Unix time in milliseconds. |
| `duration` | integer | Milliseconds: stored nonzero `lastTime`, otherwise end minus start. |
| `reward` | number | Earned tomato amount: abandoned = 0; half = 0.5 × multiplier; otherwise multiplier. |
| `taskId` | integer / `null` | Linked task ID |
