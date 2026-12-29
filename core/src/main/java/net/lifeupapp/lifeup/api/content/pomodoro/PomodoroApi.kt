package net.lifeupapp.lifeup.api.content.pomodoro

import android.content.Context
import android.database.Cursor
import android.net.Uri
import net.lifeupapp.lifeup.api.content.ContentProviderApi
import net.lifeupapp.lifeup.api.content.ContentProviderUrl
import net.lifeupapp.lifeup.api.content.forEachContent
import net.lifeupapp.lifeup.api.content.records.focusParameters
import net.lifeupapp.lifeup.api.utils.getDoubleOrNull
import net.lifeupapp.lifeup.api.utils.getLongOrNull

class PomodoroApi(private val context: Context) : ContentProviderApi {

    fun listRecords(
        offset: Int = 0,
        limit: Int = 100,
        timeRangeStart: Long? = null,
        timeRangeEnd: Long? = null
    ): Result<List<PomodoroRecord>> = listRecordsForRange(offset, limit, timeRangeStart, timeRangeEnd, includeStart = false)

    fun listRecordsForRange(
        offset: Int, limit: Int, timeRangeStart: Long?, timeRangeEnd: Long?, includeStart: Boolean
    ): Result<List<PomodoroRecord>> {
        val records = mutableListOf<PomodoroRecord>()
        try {
            val filters = focusParameters(timeRangeStart, timeRangeEnd, includeStart)
            val uri = Uri.parse(ContentProviderUrl.POMODORO_RECORDS).buildUpon()
                .appendQueryParameter("offset", offset.toString())
                .appendQueryParameter("limit", limit.toString())
                .apply { filters.forEach { (key, value) -> appendQueryParameter(key, value) } }
                .build()

            context.forEachContent(uri.toString()) {
                records.add(it.toPomodoroRecord())
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(records)
    }
}

internal fun Cursor.toPomodoroRecord() = PomodoroRecord(
    id = getLongOrNull("_ID"),
    startTime = getLongOrNull("startTime"),
    endTime = getLongOrNull("endTime"),
    duration = getLongOrNull("duration") ?: 0L,
    reward = getDoubleOrNull("reward") ?: 0.0,
    taskId = getLongOrNull("taskId"),
)
