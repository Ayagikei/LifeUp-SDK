# Items and categories

Source: https://docs.lifeupapp.fun/en/#/guide/api-reference?id=get-items

Help topic: `query/get-items`

## Items and categories :id=get-items

`GET /items` returns `ShopItem[]`. Optional repeated query parameter `id` selects item IDs: `/items?id=1&id=2`. Non-integer values are discarded. Missing IDs are skipped; valid IDs retain request order, including duplicates. If every supplied ID is invalid, the SDK sends no ID filter and the result is the normal item list. There is no pagination.

`item.inventory` — `GET /items?inventory=true`, `GET /items/{listId}?inventory=true`. `ownNumber > 0`. Only owned items, including unlisted ones. Also applies to `id` selections.

`item.profile_guard` (preview) — Check `/info` → `capabilities` for this flag before using `query?key=profile` and guarded `use_item` via an authorized ContentProvider.

`GET /items/{listId}` returns `ShopItem[]` in a **category**, not a single item. `listId` is a signed 64-bit category ID; `-1` means all. An invalid path value falls back to all. The normal list excludes unlisted/deleted items (`isDel=0`) and follows the configured shop/category sorting. ID selection can retrieve an item independently of that normal list filter.

```json
{"code":200,"message":"success","data":[{"id":1,"name":"Coffee","desc":"A small reward","icon":"","categoryId":0,"stockNumber":-1,"ownNumber":2,"price":10,"order":0,"disablePurchase":false,"maxPurchaseNumber":5,"titleColorString":"","actionText":"Use","unlist":false,"disableUse":false,"purchaseLimit":"[]","limitScope":"purchase"}]}
```

### ShopItem :id=model-shop-item

| Field | JSON type | Meaning |
| --- | --- | --- |
| `id` | integer or null | Item ID. |
| `name` | string | Item name. |
| `desc` | string | Description. |
| `icon` | string | Readable image URI when exported (`content://` or remote), or empty. Resolve local URIs for display via `/files/{encodeURIComponent(uri)}`; do not paste read values or MCP `iconUrl` into item writes. |
| `effects` | array or `null` | **v1.109.6+**. Usage effects `[{type,info}]`. `null` or missing key: **unavailable** (old provider or effects could not be exported); `[]`: explicitly no effects. |
| `categoryId` | integer | Shop category ID. |
| `stockNumber` | integer | Available stock; negative stock is treated as unlimited when calculating `maxPurchaseNumber`. |
| `ownNumber` | integer | Owned inventory quantity. |
| `price` | integer | Coin price. |
| `order` | integer | Stored order within its category. |
| `disablePurchase` | boolean | Purchase disabled flag. |
| `maxPurchaseNumber` | integer or null | `item.purchase_preview` — Estimate based on balance, credit, stock, purchase restrictions and limits. Rechecked at purchase. |
| `purchaseLimitType` | integer / `null` | Type of limit that further reduced the estimate. `purchaseLimitType=30` — Remaining inventory capacity caps the quantity. A full inventory allows zero purchases of this item. |
| `titleColorString` | string or null | Custom title color. |
| `actionText` | string or null | Custom use-button text. |
| `unlist` | boolean | Unlisted/deleted flag; normally false for list results. |
| `disableUse` | boolean | Whether the item has an unusable effect. |
| `purchaseLimit` | string or null | **JSON encoded string**, not a nested array; the item's purchase-limit configuration. |
| `limitScope` | string or null | `purchase`, `use`, or `both`. |

### GET /items_categories :id=get-items-categories

Returns `ShopCategory[]`. Optional `include_hidden` defaults to `false`; only the exact lowercase strings `true` and `false` are parsed, and any other value falls back to false. Includes the virtual all category. The HTTP server does not expose `/items_categories/{id}`.

```json
{"code":200,"message":"success","data":[{"id":0,"name":"Default","isAsc":true,"sort":"order","order":0,"hidden":false,"inventoryHidden":false}]}
```

### ShopCategory :id=model-shop-category

| Field | JSON type | Meaning |
| --- | --- | --- |
| `id` | integer or null | Category ID. |
| `name` | string | Category name. |
| `isAsc` | boolean | Configured ascending sort flag. |
| `sort` | string | Stored sort preference. |
| `order` | integer | Category order. |
| `hidden` | boolean | Hidden in shop. |
| `inventoryHidden` | boolean | Hidden in inventory. |

### GET /tasks_categories :id=get-tasks-categories

Returns `TaskCategory[]`, including the all category and archived categories. Enabled daily/weekly/monthly smart lists appear with `type` `10`/`11`/`12` and their stored category `id`; disabled smart lists are omitted. No query parameters or pagination. The HTTP server does not expose `/tasks_categories/{id}`. Category sort/filter values are stored app preferences; this endpoint does not apply them as request filters.

```json
{"code":200,"message":"success","data":[{"id":1,"name":"Daily","isAsc":true,"sort":"order","filter":"","order":0,"status":0,"type":0}]}
```

### TaskCategory :id=model-task-category

| Field | JSON type | Meaning |
| --- | --- | --- |
| `id` | integer or null | Category ID. |
| `name` | string | Name. |
| `isAsc` | boolean | Stored ascending sort flag. |
| `sort` | string | Stored sort preference. |
| `filter` | string | Stored grouping/filter preference. |
| `order` | integer | Category order. |
| `status` | integer | 0 normal; 1 archived. |
| `type` | integer | 0 normal; smart lists use 10 daily, 11 weekly, 12 monthly. |
