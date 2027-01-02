package net.lifeupapp.lifeup.api.content.records

import android.content.Context
import android.net.Uri
import net.lifeupapp.lifeup.api.content.ContentProviderApi
import net.lifeupapp.lifeup.api.content.ContentProviderUrl
import net.lifeupapp.lifeup.api.content.forEachContent
import net.lifeupapp.lifeup.api.utils.getDoubleOrNull
import net.lifeupapp.lifeup.api.utils.getIntOrNull
import net.lifeupapp.lifeup.api.utils.getLongOrNull
import net.lifeupapp.lifeup.api.utils.getStringOrNull

class StatisticsApi(private val context: Context) : ContentProviderApi {

    fun getStatistics(timeRangeStart: Long? = null, timeRangeEnd: Long? = null): Result<Statistics> =
        getStatisticsForRange(timeRangeStart, timeRangeEnd, includeStart = false)

    fun getStatisticsForRange(timeRangeStart: Long?, timeRangeEnd: Long?, includeStart: Boolean): Result<Statistics> {
        return try {
            val filters = focusParameters(timeRangeStart, timeRangeEnd, includeStart)
            val uri = Uri.parse(ContentProviderUrl.STATISTICS).buildUpon().apply {
                filters.forEach { (key, value) -> appendQueryParameter(key, value) }
            }.build()
            var found: Statistics? = null
            context.forEachContent(uri.toString()) {
                found = Statistics(
                    start = it.getLongOrNull("start"),
                    end = it.getLongOrNull("end"),
                    tomatoes = it.getIntOrNull("tomatoes") ?: 0,
                    tomatoesExact = it.getDoubleOrNull("tomatoesExact"),
                    activity = readActivity(it::getStringOrNull),
                    coinIconUri = it.getStringOrNull("coinIconUri")?.takeIf { uri -> uri.startsWith("content://") },
                    pomodoroMinutes = it.getIntOrNull("pomodoroMinutes") ?: 0,
                    focusCount = it.getIntOrNull("focusCount") ?: 0,
                    tasksCompleted = it.getIntOrNull("tasksCompleted") ?: 0,
                    tasksTotal = it.getIntOrNull("tasksTotal") ?: 0,
                    taskCompleteRate = it.getDoubleOrNull("taskCompleteRate") ?: 0.0,
                    feelingsCount = it.getIntOrNull("feelingsCount") ?: 0,
                    usingDays = it.getIntOrNull("usingDays") ?: 0,
                    companionDays = it.getIntOrNull("companionDays") ?: 0,
                    interestChanged = it.getLongOrNull("interestChanged") ?: 0L,
                    coinPurchaseConsumed = it.getLongOrNull("coinPurchaseConsumed") ?: 0L,
                )
            }
            found?.let { Result.success(it) } ?: Result.failure(IllegalAccessException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// SQLite cursors can coerce nonnumeric text to zero. Never turn missing or malformed totals
// into a plausible empty period, or let an optional metric hide the original summary.
internal fun readActivity(column: (String) -> String?): StatisticsActivity? {
    fun amount(key: String) = column(key)?.toLongOrNull()?.takeIf { it >= 0 }
    val activity = StatisticsActivity(
        expGained = amount("expGained") ?: return null,
        expLost = amount("expLost") ?: return null,
        itemsGained = amount("itemsGained") ?: return null,
        itemsPurchased = amount("itemsPurchased") ?: return null,
        itemsFromLootBoxes = amount("itemsFromLootBoxes") ?: return null,
        itemsUsed = amount("itemsUsed") ?: return null,
        itemsInSynthesis = amount("itemsInSynthesis") ?: return null,
        boxesOpened = amount("boxesOpened") ?: return null,
    )
    return activity.takeIf { it.itemsGained - it.itemsPurchased >= it.itemsFromLootBoxes }
}
