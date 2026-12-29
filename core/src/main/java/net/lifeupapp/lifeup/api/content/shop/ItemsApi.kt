package net.lifeupapp.lifeup.api.content.shop

import android.content.Context
import android.database.Cursor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.lifeupapp.lifeup.api.content.ContentProviderApi
import net.lifeupapp.lifeup.api.content.ContentProviderUrl
import net.lifeupapp.lifeup.api.content.forEachContent
import net.lifeupapp.lifeup.api.content.shop.category.ShopCategory
import net.lifeupapp.lifeup.api.utils.getBooleanOrNull
import net.lifeupapp.lifeup.api.utils.getIntOrNull
import net.lifeupapp.lifeup.api.utils.getLongOrNull
import net.lifeupapp.lifeup.api.utils.getStringOrNull

class ItemsApi(private val context: Context) : ContentProviderApi {

    fun listCategories(includeHidden: Boolean = false): Result<List<ShopCategory>> {
        val categories = mutableListOf<ShopCategory>()
        try {
            val uri = buildString {
                append(ContentProviderUrl.SHOP_CATEGORIES)
                if (includeHidden) append("?include_hidden=true")
            }
            context.forEachContent(uri) {
                val id = it.getLongOrNull("_ID")
                val name = it.getStringOrNull("name")
                val isAsc = it.getBooleanOrNull("isAsc")
                val sort = it.getStringOrNull("sort")
                val order = it.getIntOrNull("order")
                val hidden = (it.getIntOrNull("hidden") ?: 0) == 1
                val inventoryHidden = (it.getIntOrNull("inventory_hidden") ?: 0) == 1

                categories.add(
                    ShopCategory.builder {
                        setId(id)
                        setName(name ?: "ERROR: name is null")
                        setIsAsc(isAsc ?: false)
                        setSort(sort ?: "")
                        setOrder(order ?: 0)
                        setHidden(hidden)
                        setInventoryHidden(inventoryHidden)
                    }
                )
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(categories)
    }

    fun listItems(categoryId: Long?): Result<List<ShopItem>> = listItemsByScope(categoryId, inventory = false)

    fun listItemsByScope(categoryId: Long?, inventory: Boolean): Result<List<ShopItem>> {
        val items = mutableListOf<ShopItem>()
        try {
            val uri = buildString {
                append(ContentProviderUrl.ITEMS)
                if (categoryId != null) {
                    append("/$categoryId")
                }
                if (inventory) append("?inventory=true")
            }
            context.forEachContent(uri) {
                val item = it.toShopItem()
                if (!inventory || item.ownNumber > 0) items.add(item)
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(items)
    }

    fun listItemsByIds(ids: List<Long>): Result<List<ShopItem>> {
        val items = mutableListOf<ShopItem>()
        try {
            val uri = buildString {
                append(ContentProviderUrl.ITEMS)
                if (ids.isNotEmpty()) {
                    append("?${ids.joinToString("&") { "id=$it" }}")
                }
            }
            context.forEachContent(uri) {
                items.add(it.toShopItem())
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(items)
    }
}

internal fun Cursor.toShopItem(): ShopItem = ShopItem.builder {
    setId(getLongOrNull("_ID"))
    setName(getStringOrNull("name") ?: "ERROR: name is null")
    setDesc(getStringOrNull("desc") ?: "")
    setIconUri(getStringOrNull("icon") ?: "")
    setCategoryId(getLongOrNull("categoryId"))
    setStockNumber(getIntOrNull("stockNumber") ?: 0)
    setOwnNumber(getIntOrNull("ownNumber") ?: 0)
    setPrice(getLongOrNull("price") ?: 0)
    setOrder(getIntOrNull("order") ?: 0)
    setDisablePurchase(getIntOrNull("disablePurchase") == 1)
    setMaxPurchaseNumber(getIntOrNull("maxPurchaseNumber"))
    setPurchaseLimitType(getIntOrNull("purchaseLimitType"))
    setTitleColorString(getStringOrNull("titleColorString"))
    setActionText(getStringOrNull("actionText"))
    setUnlist(getIntOrNull("unlist") == 1)
    setDisableUse(getIntOrNull("disableUse") == 1)
    setPurchaseLimit(getStringOrNull("purchaseLimit"))
    setLimitScope(getStringOrNull("limitScope"))
    setEffects(getStringOrNull("effects")?.let(::parseEffects))
}

private fun parseEffects(raw: String): List<ShopItemEffect>? = runCatching {
    Json.parseToJsonElement(raw).jsonArray.map { element ->
        val effect = element.jsonObject
        val type = effect.getValue("type").jsonPrimitive
        require(!type.isString)
        ShopItemEffect(requireNotNull(type.intOrNull), effect.getValue("info").jsonObject)
    }
}.getOrNull()
