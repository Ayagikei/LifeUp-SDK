package net.lifeupapp.lifeup.api.content.achievements

import android.content.Context
import android.database.Cursor
import net.lifeupapp.lifeup.api.content.ContentProviderApi
import net.lifeupapp.lifeup.api.content.ContentProviderUrl
import net.lifeupapp.lifeup.api.content.achievements.category.AchievementCategory
import net.lifeupapp.lifeup.api.content.common.RewardItem
import net.lifeupapp.lifeup.api.content.forEachContent
import net.lifeupapp.lifeup.api.utils.decodeFromStringOrNull
import net.lifeupapp.lifeup.api.utils.getBooleanOrNull
import net.lifeupapp.lifeup.api.utils.getIntOrNull
import net.lifeupapp.lifeup.api.utils.getLongOrNull
import net.lifeupapp.lifeup.api.utils.getStringOrNull

class AchievementApi(private val context: Context) : ContentProviderApi {

    fun listCategories(): Result<List<AchievementCategory>> {
        val categories = mutableListOf<AchievementCategory>()
        try {
            context.forEachContent(ContentProviderUrl.ACHIEVEMENT_CATEGORIES) {
                val id = it.getLongOrNull("_ID")
                val name = it.getStringOrNull("name")
                val desc = it.getStringOrNull("desc")
                val icon = it.getStringOrNull("icon")
                val isAsc = it.getBooleanOrNull("isAsc")
                val sort = it.getStringOrNull("sort")
                val filter = it.getStringOrNull("filter")
                val order = it.getIntOrNull("order")
                val type = it.getIntOrNull("type")

                categories.add(
                    AchievementCategory.builder {
                        setId(id)
                        setName(name ?: "ERROR: name is null")
                        setDesc(desc ?: "")
                        setIconUri(icon ?: "")
                        setIsAsc(isAsc ?: false)
                        setSort(sort ?: "")
                        setFilter(filter ?: "")
                        setOrder(order ?: 0)
                        setType(type ?: 0)
                    }
                )
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(categories)
    }

    fun listAchievements(categoryId: Long? = null): Result<List<Achievement>> {
        return if (categoryId == null) {
            listAllAchievements()
        } else {
            listAchievementsInCategory(categoryId)
        }
    }

    private fun listAllAchievements(): Result<List<Achievement>> {
        return try {
            val categoryIds = resolveAchievementCategoryIds(null, listCategories().getOrThrow())
            val achievements = categoryIds.flatMap { categoryId ->
                listAchievementsInCategory(categoryId).getOrThrow()
            }
            Result.success(achievements)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun listAchievementsInCategory(categoryId: Long): Result<List<Achievement>> {
        val uri = buildString {
            append(ContentProviderUrl.ACHIEVEMENTS)
            append("/$categoryId")
        }
        val achievements = mutableListOf<Achievement>()
        try {
            context.forEachContent(uri) {
                achievements.add(it.readAchievement())
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(achievements)
    }

    fun listConditions(achievementId: Long): Result<List<AchievementCondition>> {
        val conditions = mutableListOf<AchievementCondition>()
        try {
            context.forEachContent("${ContentProviderUrl.ACHIEVEMENT_CONDITIONS}/$achievementId") {
                conditions.add(
                    AchievementCondition(
                        id = it.getLongOrNull("_ID"),
                        type = it.getIntOrNull("type") ?: 0,
                        relatedId = it.getLongOrNull("related_id") ?: 0L,
                        target = it.getIntOrNull("target") ?: 0,
                        current = it.getIntOrNull("current") ?: 0,
                        progress = it.getIntOrNull("progress") ?: 0
                    )
                )
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return Result.success(conditions)
    }
}

internal fun resolveAchievementCategoryIds(
    categoryId: Long?,
    categories: List<AchievementCategory>
): List<Long> {
    return categoryId?.let(::listOf) ?: categories.mapNotNull { it.id }
}

internal fun Cursor.readAchievement(): Achievement {
    val id = getLongOrNull("_ID")
    val name = getStringOrNull("name")
    val desc = getStringOrNull("desc")
    val icon = getStringOrNull("icon")
    val contentCategoryId = getLongOrNull("categoryId")
    val status = getIntOrNull("status")
    val exp = getIntOrNull("exp")
    val coin = getLongOrNull("coin")
    val coinVariable = getLongOrNull("coinVariable")
    val type = getIntOrNull("type")
    val progress = getIntOrNull("progress")
    val order = getIntOrNull("order")
    val itemId = getLongOrNull("itemId")
    val itemAmount = getIntOrNull("itemAmount")
    val unlockedTime = getLongOrNull("unlocked_time")
    val itemsJson = getStringOrNull("items")
    val items = itemsJson?.decodeFromStringOrNull<List<RewardItem>>() ?: emptyList()
    val color = getStringOrNull("color")

    val secret = getBooleanOrNull("secret")
    val masked = getBooleanOrNull("secretMasked")
    val hidden = masked == true || (secret == true && status == 0)
    return Achievement.builder {
        setId(id)
        setCategoryId(contentCategoryId ?: 0)
        setStatus(status ?: 0)
        setType(type ?: 0)
        setOrder(order ?: 0)
        if (hidden) {
            setName("???")
            setItems(emptyList())
        } else {
            setName(name ?: "ERROR: name is null")
            setDesc(desc ?: "")
            setIconUri(icon ?: "")
            setExp(exp ?: 0)
            setCoin(coin ?: 0)
            setCoinVariable(coinVariable ?: 0)
            setProgress(progress ?: 0)
            setItemId(itemId)
            setItemAmount(itemAmount)
            setUnlockedTime(unlockedTime)
            setItems(items)
            setColor(color)
        }
    }.copy(
        secret = secret,
        secretMasked = if (hidden) true else masked,
        skills = if (hidden) null else getStringOrNull("skills")?.decodeFromStringOrNull<List<Long>>(),
        autoUseItem = if (hidden) null else getBooleanOrNull("autoUseItem"),
        writeFeeling = if (hidden) null else getBooleanOrNull("writeFeeling"),
        unclaimedCount = if (hidden) 0 else getIntOrNull("unclaimedCount")
    )
}
