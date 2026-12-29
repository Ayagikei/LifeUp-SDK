package net.lifeupapp.lifeup.api.content.records

import kotlinx.serialization.Serializable

@Serializable
data class LevelDefine(
    val id: Long? = null,
    val levelStart: Int,
    val levelEnd: Int,
    val perLevelExp: Int,
)

@Serializable
data class LevelDefines(
    val custom: Boolean,
    val levels: List<LevelDefine>,
    val activeCustom: Boolean = custom,
) {
    // Keep the original JVM constructor, copy and copy$default for precompiled clients.
    constructor(
        custom: Boolean, levels: List<LevelDefine>,
    ) : this(
        custom, levels, activeCustom = custom,
    )

    @JvmName("copy")
    fun copyLegacy(
        custom: Boolean = this.custom, levels: List<LevelDefine> = this.levels,
    ): LevelDefines = copy(
        custom, levels,
    )
}
