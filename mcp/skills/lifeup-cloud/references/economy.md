# Economy

## reward / penalty

`type` + `content` + `number` (+ `silent`):

- `coin`
- `exp` requires `skills[]`
- `item` requires `item_id` or `item_name`

`penalty` is the same shape via `call_api`.

## purchase_item

Wiki: `id` **or** `name`, plus optional `purchase_quantity` (default 1).  
First-slice tool currently takes `id` only; use `call_api` for `name`.

With `item.purchase_preview`, check `maxPurchaseNumber` and `purchaseLimitType` before buying. A limit type of 30 can indicate full inventory. The purchase itself checks the current balance, stock and rules. Purchase codes 0 and 4 are successful. Only 0 indicates successful use.

With `item.inventory` use `list_items` with `inventory=true` for owned items, including unlisted stock. Buying and using are separate requests. Check `disableUse` before `use_item`. On compatible phones `item` supports `clear_desc=true` and `relist=true`.

For recipes, use the list, ingredients, products and quantities. With `synthesis_formula.metadata`, send only changed fields, including `name` or `desc` when requested. Omit unchanged text and use an empty string to clear it. Older phones require both arrays and may clear existing text. Only deletion requires `confirm=true`. Never rebuild a recipe from a shop list that omits unlisted ingredients.

## Achievements and skills

- Check `secretMasked`. Never reveal, match or save placeholders as actual achievement data. For `achievement.condition_ids` keep the saved condition IDs in `conditions_json` and send `condition_ids=true`. Include every condition to keep.
- For rewards use `achievement.claim_only`, `status=1` and `{"method":"complete_achievement","params":{"id":42,"claim_only":true}}`. `claimedCount` reports the actual number. Zero means nothing was claimed. On `claim_unconfirmed`, check rewards on the phone. Repeating the call may duplicate rewards. Older builds can unlock manual achievements. Do not automate claims on them.
- Use `skill.include_hidden` to list hidden skills, `skill.clear_desc` to clear a description, and `level_define.source` to preview a stored custom table. `activeCustom` identifies the active setting. Replacement requires confirmation. Start at level 1 without overlaps. Gaps inherit the previous XP cost. Extend the previous range to cover gaps before sending to older versions. Built-in skills hidden by older versions can be restored with `skill` using only `id` and `status=0`. On `database_error` reload the existing table.

## coins / ATM / tomatoes

- `get_coin` → `data.value` (also `call_api` `query` `key=coin`)
- `edit_coin` absolute `coin`, needs `confirm: true`
- `deposit` / `withdraw` `amount` (balance-checked)
- `shop_settings` `key`+`value` (atm_interest, credit_interest, line_of_credit, discount_rate_for_returning, atm_balance)
- `tomato` `number` + `action` (increase|decrease|set)

