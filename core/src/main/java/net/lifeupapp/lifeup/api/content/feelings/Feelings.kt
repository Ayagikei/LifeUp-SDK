package net.lifeupapp.lifeup.api.content.feelings

import kotlinx.serialization.Serializable

@Serializable
data class Feelings(
    val id: Long?,
    val content: String,
    val isFav: Boolean,
    val title: String,
    val time: Long,
    val attachments: List<String>,
    val type: Int,
    val relateId: Long? = null,
    val usageCount: Int? = null,
    val updateTime: Long? = null,
    val revision: String? = null,
    val imageRevision: String? = null
) {
    // Keep the original JVM constructor, copy and copy$default for precompiled clients.
    constructor(
        id: Long?, content: String, isFav: Boolean, title: String, time: Long, attachments: List<String>,
        type: Int,
    ) : this(
        id, content, isFav, title, time, attachments, type, relateId = null,
    )

    @JvmName("copy")
    fun copyLegacy(
        id: Long? = this.id, content: String = this.content, isFav: Boolean = this.isFav,
        title: String = this.title, time: Long = this.time, attachments: List<String> = this.attachments,
        type: Int = this.type,
    ): Feelings = copy(
        id, content, isFav, title, time, attachments, type,
    )

    @Suppress("unused")
    enum class FeelingType(val value: Int) {
        TASKS(0),
        ACHIEVEMENTS(1),
        TYPE_RAW(2)
    }

    class Builder {
        private var id: Long? = null
        private var content: String = ""
        private var isFav: Boolean = false
        private var title: String = ""
        private var time: Long = 0
        private var attachments: List<String> = emptyList()
        private var type: Int = 0
        private var relateId: Long? = null
        private var usageCount: Int? = null
        private var updateTime: Long? = null
        private var revision: String? = null
        private var imageRevision: String? = null

        fun setId(id: Long?) = apply { this.id = id }
        fun setContent(content: String) = apply { this.content = content }
        fun setIsFav(isFav: Boolean) = apply { this.isFav = isFav }
        fun setTitle(title: String) = apply { this.title = title }
        fun setTime(time: Long) = apply { this.time = time }
        fun setAttachments(attachments: List<String>) = apply { this.attachments = attachments }
        fun setType(type: Int) = apply { this.type = type }
        fun setRelateId(relateId: Long?) = apply { this.relateId = relateId }
        fun setUsageCount(usageCount: Int?) = apply { this.usageCount = usageCount }
        fun setUpdateTime(updateTime: Long?) = apply { this.updateTime = updateTime }
        fun setRevision(revision: String?) = apply { this.revision = revision }
        fun setImageRevision(imageRevision: String?) = apply { this.imageRevision = imageRevision }

        fun build(): Feelings {
            return Feelings(
                id = id,
                content = content,
                isFav = isFav,
                title = title,
                time = time,
                attachments = attachments,
                type = type,
                relateId = relateId,
                usageCount = usageCount,
                updateTime = updateTime,
                revision = revision,
                imageRevision = imageRevision
            )
        }
    }

    companion object {
        const val TYPE_ITEM_USAGE = 3

        fun builder(block: Builder.() -> Unit): Feelings {
            return Builder().apply(block).build()
        }
    }
}
