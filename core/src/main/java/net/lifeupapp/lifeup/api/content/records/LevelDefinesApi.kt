package net.lifeupapp.lifeup.api.content.records

import android.content.Context
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import net.lifeupapp.lifeup.api.content.ContentProviderApi
import net.lifeupapp.lifeup.api.content.ContentProviderUrl
import net.lifeupapp.lifeup.api.content.forEachContent
import net.lifeupapp.lifeup.api.utils.getIntOrNull
import net.lifeupapp.lifeup.api.utils.getStringOrNull
import net.lifeupapp.lifeup.api.utils.json

class LevelDefinesApi(private val context: Context) : ContentProviderApi {

    fun getDefines(): Result<LevelDefines> = getDefinesBySource(source = null)

    fun getDefinesBySource(source: String?): Result<LevelDefines> {
        return try {
            var found: LevelDefines? = null
            context.forEachContent(levelDefinesUri(source)) {
                val custom = it.getIntOrNull("custom") == 1
                val active = it.getIntOrNull("active_custom")
                if (source != null && (active == null || custom != (source == "custom"))) {
                    throw UnsupportedOperationException("Provider does not support level source selection")
                }
                found = LevelDefines(
                    custom = custom,
                    activeCustom = active?.let { value -> value == 1 } ?: custom,
                    levels = decodeLevelRows(it.getStringOrNull("levels")),
                )
            }
            found?.let { Result.success(it) } ?: Result.failure(IllegalAccessException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

internal fun decodeLevelRows(raw: String?): List<LevelDefine> = try {
    json.decodeFromString<List<LevelDefine>>(raw ?: "[]")
} catch (_: SerializationException) {
    // Older providers can return unreadable rows. Keep the mode and the rest of the response.
    emptyList()
}

internal fun levelDefinesUri(source: String?) = when (source) {
    null -> ContentProviderUrl.LEVEL_DEFINES
    "builtin", "custom" -> "${ContentProviderUrl.LEVEL_DEFINES}?source=$source"
    else -> throw IllegalArgumentException("source must be builtin or custom")
}
