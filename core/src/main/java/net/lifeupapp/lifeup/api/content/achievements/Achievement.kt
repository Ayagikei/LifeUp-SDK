package net.lifeupapp.lifeup.api.content.achievements

import kotlinx.serialization.Serializable
import net.lifeupapp.lifeup.api.content.common.RewardItem

@Serializable
data class Achievement(
    val id: Long?,
    val name: String,
    val desc: String,
    val iconUri: String,
    val categoryId: Long,
    val status: Int,
    val exp: Int,
    val coin: Long,
    val coinVariable: Long,
    val type: Int,
    val progress: Int,
    val order: Int,
    val itemId: Long?,
    val itemAmount: Int?,
    val unlockedTime: Long?,
    val items: List<RewardItem>?,
    val color: String? = null,
    val secret: Boolean? = null,
    val secretMasked: Boolean? = null,
    val skills: List<Long>? = null,
    val autoUseItem: Boolean? = null,
    val writeFeeling: Boolean? = null,
    val unclaimedCount: Int? = null,
) {
    // Keep the original JVM constructor, copy and copy$default for precompiled clients.
    constructor(
        id: Long?, name: String, desc: String, iconUri: String, categoryId: Long, status: Int, exp: Int,
        coin: Long, coinVariable: Long, type: Int, progress: Int, order: Int, itemId: Long?, itemAmount: Int?,
        unlockedTime: Long?, items: List<RewardItem>?, color: String? = null,
    ) : this(
        id, name, desc, iconUri, categoryId, status, exp, coin, coinVariable, type, progress, order, itemId,
        itemAmount, unlockedTime, items, color, secret = null,
    )

    @JvmName("copy")
    fun copyLegacy(
        id: Long? = this.id, name: String = this.name, desc: String = this.desc,
        iconUri: String = this.iconUri, categoryId: Long = this.categoryId, status: Int = this.status,
        exp: Int = this.exp, coin: Long = this.coin, coinVariable: Long = this.coinVariable,
        type: Int = this.type, progress: Int = this.progress, order: Int = this.order,
        itemId: Long? = this.itemId, itemAmount: Int? = this.itemAmount,
        unlockedTime: Long? = this.unlockedTime, items: List<RewardItem>? = this.items,
        color: String? = this.color,
    ): Achievement = copy(
        id, name, desc, iconUri, categoryId, status, exp, coin, coinVariable, type, progress, order, itemId,
        itemAmount, unlockedTime, items, color,
    )

    class Builder {
        private var id: Long? = null
        private var name: String = ""
        private var desc: String = ""
        private var iconUri: String = ""
        private var categoryId: Long = 0
        private var status: Int = 0
        private var exp: Int = 0
        private var coin: Long = 0
        private var coinVariable: Long = 0
        private var type: Int = 0
        private var progress: Int = 0
        private var order: Int = 0
        private var itemId: Long? = null
        private var itemAmount: Int? = null
        private var unlockedTime: Long? = null
        private var items: List<RewardItem>? = null
        private var color: String? = null
        fun setId(id: Long?) = apply { this.id = id }
        fun setName(name: String) = apply { this.name = name }
        fun setDesc(notes: String) = apply { this.desc = notes }
        fun setIconUri(iconUri: String) = apply { this.iconUri = iconUri }
        fun setCategoryId(categoryId: Long) = apply { this.categoryId = categoryId }
        fun setStatus(status: Int) = apply { this.status = status }
        fun setExp(exp: Int) = apply { this.exp = exp }
        fun setCoin(coin: Long) = apply { this.coin = coin }
        fun setCoinVariable(coinVariable: Long) = apply { this.coinVariable = coinVariable }
        fun setType(type: Int) = apply { this.type = type }
        fun setProgress(progress: Int) = apply { this.progress = progress }
        fun setOrder(order: Int) = apply { this.order = order }
        fun setItemId(itemId: Long?) = apply { this.itemId = itemId }
        fun setItemAmount(itemAmount: Int?) = apply { this.itemAmount = itemAmount }
        fun setItems(items: List<RewardItem>?) = apply { this.items = items }
        fun setUnlockedTime(unlockedTime: Long?) = apply { this.unlockedTime = unlockedTime }
        fun setColor(color: String?) = apply { this.color = color }

        fun build(): Achievement {
            return Achievement(
                id = id,
                name = name,
                desc = desc,
                iconUri = iconUri,
                categoryId = categoryId,
                status = status,
                exp = exp,
                coin = coin,
                coinVariable = coinVariable,
                type = type,
                progress = progress,
                order = order,
                itemId = itemId,
                itemAmount = itemAmount,
                unlockedTime = unlockedTime,
                items = items,
                color = color
            )
        }
    }

    companion object {
        fun builder(block: Builder.() -> Unit): Achievement {
            return Builder().apply(block).build()
        }

        private const val TYPE_NORMAL = 0
        private const val TYPE_SUBCATEGORY = 1
    }

    fun isNormalAchievement() = type == TYPE_NORMAL

    fun isSubcategory() = type == TYPE_SUBCATEGORY
}