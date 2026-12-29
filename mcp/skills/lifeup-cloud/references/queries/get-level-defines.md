# Level definitions

Source: https://docs.lifeupapp.fun/en/#/guide/api-reference?id=get-level-defines

Help topic: `query/get-level-defines`

## Level definitions :id=get-level-defines

`GET /level_defines` → `LevelDefines`. `level_define.source` — `GET /level_defines?source=builtin`, `GET /level_defines?source=custom`. Defaults to the active definitions. Request built-in or custom levels without switching modes.

```json
{"code":200,"message":"success","data":{"custom":true,"activeCustom":false,"levels":[{"id":1,"levelStart":1,"levelEnd":10,"perLevelExp":100}]}}
```

### LevelDefines :id=model-level-defines

| Field | JSON type | Meaning |
| --- | --- | --- |
| `custom` | boolean | The returned definitions are custom. |
| `activeCustom` | boolean | Custom levels are currently active. |
| `levels` | LevelDefine[] | Level ranges. |

### LevelDefine :id=model-level-define

| Field | JSON type | Meaning |
| --- | --- | --- |
| `id` | integer or null | Definition ID. |
| `levelStart` | integer | Starting level. |
| `levelEnd` | integer | Ending level. |
| `perLevelExp` | integer | EXP required per level in the range. |

Malformed level JSON currently becomes an empty `levels` array rather than failing the complete request.
