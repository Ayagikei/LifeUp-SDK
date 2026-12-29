# app_settings

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** app_settings

**Description:** Adjust app interface settings

**Examples:**

- Enable compact mode: [lifeup://api/app_settings?is_enable_compact_mode=true](lifeup://api/app_settings?is_enable_compact_mode=true)
- Enable Material You theme: [lifeup://api/app_settings?is_enable_material_you=true](lifeup://api/app_settings?is_enable_material_you=true)
- Change settings and restart UI immediately: [lifeup://api/app_settings?is_enable_compact_mode=true&restart_activities=true](lifeup://api/app_settings?is_enable_compact_mode=true&restart_activities=true)

| Parameter              | Meaning           | Values          | Example | Required | Notes                           |
| --------------------- | ----------------- | --------------- | ------- | -------- | ------------------------------- |
| is_enable_compact_mode| Enable compact mode| true or false  | true    | No       | Simplify interface elements     |
| is_enable_material_you| Enable Material You| true or false  | true    | No       | Enable Material You theme       |
| restart_activities    | Restart interface | true or false   | true    | No       | Apply interface changes immediately |
| broadcast_event | LifeUp Labs broadcast events | true or false | true | No | Default off. Same switch as Settings → Labs |
| exp_punishment_factor | Experience penalty factor | float [0, 10] | 0.2 | No | Default 0.2 |
| coin_punishment_factor | Coin penalty factor | float [0, 10] | 0 | No | Default 0 |

All settings are validated before saving. Factors must be finite. Values below 0 or above 10 are clamped to 0 or 10.

`lifeup://api/query?key=punishment` → `exp_factor`, `coin_factor`

**Response:**

| Field  | Type    | Description  | Example | Notes                    |
| ------ | ------- | ------------ | ------- | ------------------------ |
| result | Integer | Result code  | 0       | 0 indicates success      |

<br/>
