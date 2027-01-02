package net.lifeupapp.lifeup.http.vo

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * CallUrlResult
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CallUrlResult(
    val url: String,
    val result: JsonObject?,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val index: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val state: String? = null,
)
