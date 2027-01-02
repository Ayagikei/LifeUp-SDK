# item

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** item

**Description:** Modify existing items, including price, stock, effects, and other properties

**Examples:**

- Adjust price: [lifeup://api/item?id=1&set_price=1&set_price_type=relative](lifeup://api/item?id=1&set_price=1&set_price_type=relative)
- Modify effects: [lifeup://api/item?effects=%5B%7B%22type%22%3A2%2C%22info%22%3A%7B%22min%22%3A100%2C%22max%22%3A200%7D%7D%5D&id=1](lifeup://api/item?effects=%5B%7B%22type%22%3A2%2C%22info%22%3A%7B%22min%22%3A100%2C%22max%22%3A200%7D%7D%5D&id=1)
  - The decoded content of effects parameter is: `[{"type":2,"info":{"min":100,"max":200}}]`

`/info` → `capabilities` → `item.upload_media`

Pass a Cloud LifeUp upload URI with read access. Images must decode and sounds must have an audio track. For existing sounds use a filename without a path.

- `icon` / `set_icon` → `content://net.lifeupapp.lifeup.http.fileprovider/temp_files/icon.png` (jpg, jpeg, png, webp, gif)
- `effects` → `[{"type":16,"info":{"uri":"content://net.lifeupapp.lifeup.http.fileprovider/temp_files/bell.mp3"}}]` (mp3, ogg, m4a, flac, wav, aac)
- `effects` → `[{"type":16,"info":{"file_name":"bell.mp3"}}]`

`purchase_limit` → `[{"limitType":0,"limitNumber":5}]`. One invalid rule rejects the entire change. Specify the type for every rule and the quantity for count limits. → `invalid_parameter`

`/info` → `capabilities` → `item.clear_desc` → `lifeup://api/item?id=1&clear_desc=true`

`/info` → `capabilities` → `item.inventory` / `item.relist`

- `/items?inventory=true` → `ownNumber > 0`. List owned items, including unlisted ones.
- `lifeup://api/item?id=1&relist=true` → `/items?id=1` → `unlist=0`

| Parameter         | Meaning             | Values               | Example   | Required | Notes                           |
| ---------------- | ------------------- | -------------------- | --------- | -------- | ------------------------------- |
| id               | Item ID             | number greater than 0| 1         | No*      | Either id or name required      |
| name             | Item name           | any text             | Treasure  | No*      | For fuzzy search, not renaming  |
| set_name         | Set name            | any text             | Treasure  | No       | Cannot be empty                 |
| set_desc         | Set description     | any text             | Get gift  | No       |                                |
| clear_desc | Clear description | true / false | true | No | Omitted or blank text keeps the description. Do not send nonempty text when clearing it. (`set_desc`) |
| set_icon | Set icon | emoji, http(s) URL, or built-in sample name / `content://…` | ☕ | No | Same as `icon`. Unsupported values return `unsupported_parameter`. |
| set_price        | Adjust price        | integer              | 1         | No       |                                |
| set_price_type   | Price adjust method | absolute or relative | relative  | No       | absolute-set directly<br/>relative-add/subtract |
| own_number       | Adjust owned quantity| integer             | 1         | No       | Supports negative with relative |
| own_number_type  | Own number adjustment| absolute or relative| relative  | No       | absolute-set directly<br/>relative-add/subtract |
| stock_number     | Adjust stock        | [-1, 99999]         | 1         | No       | -1 means unlimited stock        |
| stock_number_type| Stock adjust method | absolute or relative | relative  | No       | absolute-set directly<br/>relative-add/subtract |
| disable_purchase | Disable purchase    | true or false        | false     | No       | Defaults to false              |
| disable_use      | Disable use         | true or false        | false     | No       | Defaults to false              |
| action_text      | Use button text     | any text             | Use       | No       |                                |
| title_color_string| Title color        | color string         | #66CCFF   | No       | # must be escaped as %23<br/>Empty value restores default |
| effects          | Use effects         | JSON text            | See Item Effects Structure (`help item_structures`) | No | **Omit** to keep; `[]` clears; non-empty replaces the full list. Invalid/unknown entries return `invalid_parameter` (no partial replace) |
| purchase_limit | Restriction rules | JSON text | See `help item_structures` | No | `null` / `[]` → `[]` |
| limit_scope      | Restriction scope   | purchase / use / both | purchase | No | Only updates when this field is provided; cleared automatically when `purchase_limit` becomes empty |
| category_id      | Category ID         | number >= 0          | 1         | No       | 0 for default category         |
| order            | Display order       | integer              | 1         | No       | Position in category           |
| unlist           | Remove from shop    | true or false        | false     | No       | Defaults to false              |
| relist | Relist | true / false | true | No | Only for an unlisted item you still own. Send the ID alone with this flag. |

!> Either id or name parameter must be provided to locate the item to modify

<br/>

For loot box contents open `help loot_box` or `help loot_box/v2`.
