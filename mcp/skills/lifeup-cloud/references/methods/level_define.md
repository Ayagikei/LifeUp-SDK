# level_define

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** level_define

**Description:** Preview, switch or replace level rules

`/info` → `capabilities` → `level_define.source` → `lifeup://api/level_define?query=true&source=custom`

| Parameter | Meaning | Example |
| --- | --- | --- |
| query | Read only. Omit the source for the active rules. | true |
| source | `query=true` → `custom` / `builtin` | custom |
| custom | Switch to custom or built-in rules. | `true` / `false` |
| levels | Save and activate custom rules, overriding the switch. Start at 1 and avoid overlaps. Gaps use the previous range’s XP cost. Fill gaps before sending to older versions. Use positive integer XP per level and generate 1 to 10,000 levels. | `[{"levelStart":1,"levelEnd":10,"perLevelExp":100}]` |

Returns whether the requested rules are custom, whether custom rules are active, and the ranges as JSON.

- `level_define` → `custom`, `activeCustom`, `levels`
- `GET /level_defines?source=builtin` → `custom`, `activeCustom`, `levels`
- ContentProvider → `active_custom`
- `levelStart` / `level_start`, `levelEnd` / `level_end`, `perLevelExp` / `per_level_exp`
- `source` → `invalid_parameter`
- `levels` → `invalid_levels` / `invalid_level_row`
- `error_code=database_error` — Saving the custom rules or level table failed. Changes to both were rolled back.

<br/>

Writing `custom` or `levels` requires `confirm=true`. Pass `levels` as JSON text.
