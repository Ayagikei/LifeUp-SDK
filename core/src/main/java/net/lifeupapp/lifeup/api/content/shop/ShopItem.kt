package net.lifeupapp.lifeup.api.content.shop

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class ShopItemEffect(val type: Int, val info: JsonObject)

@Serializable
data class ShopItem(
    val id: Long?,
    val name: String,
    val desc: String,
    val icon: String,
    val categoryId: Long,
    val stockNumber: Int,
    val ownNumber: Int,
    val price: Long,
    val order: Int,
    val disablePurchase: Boolean,
    val maxPurchaseNumber: Int?,
    val titleColorString: String? = null,
    val actionText: String? = null,
    val unlist: Boolean = false,
    val disableUse: Boolean = false,
    val purchaseLimit: String? = null,
    val limitScope: String? = null,
    val effects: List<ShopItemEffect>? = null,
    val purchaseLimitType: Int? = null
) {
    // Keep the original JVM constructor, copy and copy$default for precompiled clients.
    constructor(
        id: Long?, name: String, desc: String, icon: String, categoryId: Long, stockNumber: Int,
        ownNumber: Int, price: Long, order: Int, disablePurchase: Boolean, maxPurchaseNumber: Int?,
        titleColorString: String? = null, actionText: String? = null, unlist: Boolean = false,
        disableUse: Boolean = false, purchaseLimit: String? = null, limitScope: String? = null,
        effects: List<ShopItemEffect>? = null,
    ) : this(
        id, name, desc, icon, categoryId, stockNumber, ownNumber, price, order, disablePurchase,
        maxPurchaseNumber, titleColorString, actionText, unlist, disableUse, purchaseLimit, limitScope,
        effects, purchaseLimitType = null,
    )

    @JvmName("copy")
    fun copyLegacy(
        id: Long? = this.id, name: String = this.name, desc: String = this.desc, icon: String = this.icon,
        categoryId: Long = this.categoryId, stockNumber: Int = this.stockNumber,
        ownNumber: Int = this.ownNumber, price: Long = this.price, order: Int = this.order,
        disablePurchase: Boolean = this.disablePurchase, maxPurchaseNumber: Int? = this.maxPurchaseNumber,
        titleColorString: String? = this.titleColorString, actionText: String? = this.actionText,
        unlist: Boolean = this.unlist, disableUse: Boolean = this.disableUse,
        purchaseLimit: String? = this.purchaseLimit, limitScope: String? = this.limitScope,
        effects: List<ShopItemEffect>? = this.effects,
    ): ShopItem = copy(
        id, name, desc, icon, categoryId, stockNumber, ownNumber, price, order, disablePurchase,
        maxPurchaseNumber, titleColorString, actionText, unlist, disableUse, purchaseLimit, limitScope,
        effects,
    )

    class Builder {
        private var id: Long? = null
        private var name: String = ""
        private var desc: String = ""
        private var icon: String = ""
        private var categoryId: Long? = null
        private var stockNumber: Int = 0
        private var ownNumber: Int = 0
        private var price: Long = 0
        private var order: Int = 0
        private var disablePurchase: Boolean = false
        private var maxPurchaseNumber: Int? = null
        private var purchaseLimitType: Int? = null
        private var titleColorString: String? = null
        private var actionText: String? = null
        private var unlist: Boolean = false
        private var disableUse: Boolean = false
        private var purchaseLimit: String? = null
        private var limitScope: String? = null
        private var effects: List<ShopItemEffect>? = null
        fun setId(id: Long?) = apply { this.id = id }
        fun setName(name: String) = apply { this.name = name }
        fun setDesc(notes: String) = apply { this.desc = notes }
        fun setIconUri(icon: String) = apply { this.icon = icon }
        fun setCategoryId(categoryId: Long?) = apply { this.categoryId = categoryId }
        fun setStockNumber(stockNumber: Int) = apply { this.stockNumber = stockNumber }
        fun setOwnNumber(ownNumber: Int) = apply { this.ownNumber = ownNumber }
        fun setPrice(price: Long) = apply { this.price = price }
        fun setOrder(order: Int) = apply { this.order = order }
        fun setDisablePurchase(disablePurchase: Boolean) =
            apply { this.disablePurchase = disablePurchase }
        fun setMaxPurchaseNumber(maxPurchaseNumber: Int?) =
            apply { this.maxPurchaseNumber = maxPurchaseNumber }
        fun setPurchaseLimitType(value: Int?) = apply { purchaseLimitType = value }
        fun setTitleColorString(titleColorString: String?) =
            apply { this.titleColorString = titleColorString }
        fun setActionText(actionText: String?) = apply { this.actionText = actionText }
        fun setUnlist(unlist: Boolean) = apply { this.unlist = unlist }
        fun setDisableUse(disableUse: Boolean) = apply { this.disableUse = disableUse }
        fun setPurchaseLimit(purchaseLimit: String?) = apply { this.purchaseLimit = purchaseLimit }
        fun setLimitScope(limitScope: String?) = apply { this.limitScope = limitScope }
        fun setEffects(effects: List<ShopItemEffect>?) = apply { this.effects = effects }

        fun build(): ShopItem {
            return ShopItem(
                id = id,
                name = name,
                desc = desc,
                icon = icon,
                categoryId = categoryId ?: 0,
                stockNumber = stockNumber,
                ownNumber = ownNumber,
                price = price,
                order = order,
                disablePurchase = disablePurchase,
                maxPurchaseNumber = maxPurchaseNumber,
                purchaseLimitType = purchaseLimitType,
                titleColorString = titleColorString,
                actionText = actionText,
                unlist = unlist,
                disableUse = disableUse,
                purchaseLimit = purchaseLimit,
                limitScope = limitScope,
                effects = effects
            )
        }
    }

    companion object {
        fun builder(block: Builder.() -> Unit): ShopItem {
            return Builder().apply(block).build()
        }
    }
}
