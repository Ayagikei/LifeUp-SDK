# add_item

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** add_item

**Description:** Create a shop item with customizable properties including purchase limits and use effects.

**Example:** [lifeup://api/add_item?name=Take a 10-minute break&desc=Go and take a short break!&price=10&action_text=rest&icon=☕](lifeup://api/add_item?name=Take a 10-minute break&desc=Go and take a short break!&price=10&action_text=rest&icon=☕)

`/info` → `capabilities` → `item.upload_media`

Pass a Cloud LifeUp upload URI with read access. Images must decode and sounds must have an audio track. For existing sounds use a filename without a path.

- `icon` / `set_icon` → `content://net.lifeupapp.lifeup.http.fileprovider/temp_files/icon.png` (jpg, jpeg, png, webp, gif)
- `effects` → `[{"type":16,"info":{"uri":"content://net.lifeupapp.lifeup.http.fileprovider/temp_files/bell.mp3"}}]` (mp3, ogg, m4a, flac, wav, aac)
- `effects` → `[{"type":16,"info":{"file_name":"bell.mp3"}}]`

`purchase_limit` → `[{"limitType":0,"limitNumber":5}]`. One invalid rule rejects the entire change. Specify the type for every rule and the quantity for count limits. → `invalid_parameter`

| Parameter        | Meaning                | Values               | Example       | Required | Notes                           |
| --------------- | --------------------- | -------------------- | ------------- | -------- | ------------------------------- |
| name            | Item name             | any text             | 10 minute break | Yes    |                                 |
| desc            | Description           | any text             | Take a break  | No       |                                 |
| icon | Icon | emoji, http(s) URL, or built-in sample name / `content://…` | ☕ | No | Stored as `emoji_*.webp`, `lifeup_sample_*`, or URL. Name emoji does not set the icon. |
| price           | Price                 | [0, 999999]         | 10            | No       | Default is 0                    |
| stock_number    | Stock quantity        | [-1, 99999]         | -1            | No       | -1 means unlimited              |
| action_text     | Action button text    | any text             | rest          | No       |                                 |
| disable_purchase| Disable purchase      | true or false        | false         | No       | Default is false                |
| disable_use     | Disable use           | true or false        | false         | No       | Default is false                |
| category        | Category ID           | number greater than or equal to 0 | 0 | No    | 0 for default category          |
| order           | Display order         | integer              | 1             | No       | Position in category            |
| purchase_limit  | Restriction rules     | JSON text            | See `help item_structures` | No | Configurable purchase/use restrictions |
| limit_scope     | Restriction scope     | purchase / use / both | purchase | No | Only effective when `purchase_limit` is not empty; defaults to `purchase` |
| effects         | Use effects           | JSON text            | See Item Effects Structure (`help item_structures`) | No | Item usage effects |
| own_number      | Initial owned quantity | integer             | 0             | No       | Set initial inventory quantity  |
| title_color_string| Title color | color string | #66CCFF | No | Escape `#` as `%23` |
| unlist          | Hide from shop        | true or false        | false         | No       | Default is false                |

**Return Data:**

| Field    | Type    | Description    | Example | Notes                    |
| -------- | ------- | -------------- | ------- | ------------------------ |
| item_id  | Number  | Item ID        | 1000    | ID of the created item   |

> [!NOTE]
> On a single `item` request, if both `disable_use` and `effects` are sent, **`disable_use=true` wins** and forces the item unusable. On `add_item`, avoid expressing disable twice.

<br/>

For edits open `help item`.
