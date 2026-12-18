# item

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** item

**Description:** Modify existing items, including price, stock, effects, and other properties

**Examples:**

- Adjust price: [lifeup://api/item?id=1&set_price=1&set_price_type=relative](lifeup://api/item?id=1&set_price=1&set_price_type=relative)
- Modify effects: [lifeup://api/item?effects=%5B%7B%22type%22%3A2%2C%22info%22%3A%7B%22min%22%3A100%2C%22max%22%3A200%7D%7D%5D&id=1](lifeup://api/item?effects=%5B%7B%22type%22%3A2%2C%22info%22%3A%7B%22min%22%3A100%2C%22max%22%3A200%7D%7D%5D&id=1)
  - The decoded content of effects parameter is: `[{"type":2,"info":{"min":100,"max":200}}]`

| Parameter         | Meaning             | Values               | Example   | Required | Notes                           |
| ---------------- | ------------------- | -------------------- | --------- | -------- | ------------------------------- |
| id               | Item ID             | number greater than 0| 1         | No*      | Either id or name required      |
| name             | Item name           | any text             | Treasure  | No*      | For fuzzy search, not renaming  |
| set_name         | Set name            | any text             | Treasure  | No       | Cannot be empty                 |
| set_desc         | Set description     | any text             | Get gift  | No       |                                |
| set_icon         | Set icon            | emoji, http(s) URL, or built-in sample name | ☕ | No | Same as `icon` on create. Unsupported values return `unsupported_parameter`. |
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
| effects          | Use effects         | JSON text            | `help` `item_structures` § Item Effects | No | Omit to preserve; `[]` clears. A non-empty list replaces all effects. Invalid entries fail before editing (v1.109.6+). Do not write back a missing or null read. |
| purchase_limit   | Restriction rules   | JSON text            | `help` `item_structures` § Purchase Limit | No | Pass `null` or `[]` to clear all restrictions. Malformed JSON or a list without any valid rule is rejected (v1.109.6+). |
| limit_scope      | Restriction scope   | purchase / use / both | purchase | No | Only updates when this field is provided; cleared automatically when `purchase_limit` becomes empty |
| category_id      | Category ID         | number >= 0          | 1         | No       | 0 for default category         |
| order            | Display order       | integer              | 1         | No       | Position in category           |
| unlist           | Remove from shop    | true or false        | false     | No       | Defaults to false              |

!> Either id or name parameter must be provided to locate the item to modify

?> Adjust loot box contents on an existing box item: `help` `loot_box` or `help` `loot_box/v2`. Define a new box via `effects` type 7: `help` `item_structures` § Item Effects.
