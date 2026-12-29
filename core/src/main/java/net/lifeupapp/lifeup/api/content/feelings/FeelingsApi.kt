package net.lifeupapp.lifeup.api.content.feelings

import android.content.Context
import android.database.Cursor
import android.net.Uri
import kotlinx.serialization.decodeFromString
import net.lifeupapp.lifeup.api.content.ContentProviderApi
import net.lifeupapp.lifeup.api.content.ContentProviderUrl
import net.lifeupapp.lifeup.api.content.forEachContent
import net.lifeupapp.lifeup.api.utils.getIntOrNull
import net.lifeupapp.lifeup.api.utils.getLongOrNull
import net.lifeupapp.lifeup.api.utils.getStringOrNull
import net.lifeupapp.lifeup.api.utils.json

class FeelingsApi(private val context: Context) : ContentProviderApi {

    fun listFeelings(offset: Int = 0, limit: Int = 100): Result<List<Feelings>> {
        val feelings = mutableListOf<Feelings>()
        try {
            val uri = Uri.parse(ContentProviderUrl.FEELINGS).buildUpon()
                .appendQueryParameter("offset", offset.toString())
                .appendQueryParameter("limit", limit.toString())
                .build()

            context.forEachContent(uri.toString()) {
                feelings.add(it.readFeeling())
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(feelings)
    }
}

internal fun Cursor.readFeeling(): Feelings = Feelings.builder {
    setId(getLongOrNull("_ID"))
    setContent(getStringOrNull("content") ?: "ERROR: content is null")
    setIsFav(getIntOrNull("isFav") == 1)
    setTitle(getStringOrNull("title") ?: "ERROR: title is null")
    setTime(getLongOrNull("time") ?: 0L)
    setAttachments(json.decodeFromString<List<String>?>(getStringOrNull("attachments") ?: "[]").orEmpty())
    setType(getIntOrNull("type") ?: 0)
    setRelateId(getLongOrNull("relateId"))
    setUsageCount(getIntOrNull("usageCount"))
    setUpdateTime(getLongOrNull("updateTime"))
    setRevision(getStringOrNull("revision"))
    setImageRevision(getStringOrNull("imageRevision"))
}
