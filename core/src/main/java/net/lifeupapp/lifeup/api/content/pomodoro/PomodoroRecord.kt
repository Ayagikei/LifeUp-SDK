package net.lifeupapp.lifeup.api.content.pomodoro

import kotlinx.serialization.Serializable

@Serializable
data class PomodoroRecord(
    val id: Long?,
    val startTime: Long?,
    val endTime: Long?,
    val duration: Long,
    val reward: Double,
    val taskId: Long? = null,
) {
    // Keep the original JVM constructor, copy and copy$default for precompiled clients.
    constructor(
        id: Long?, startTime: Long?, endTime: Long?, duration: Long, reward: Double,
    ) : this(
        id, startTime, endTime, duration, reward, taskId = null,
    )

    @JvmName("copy")
    fun copyLegacy(
        id: Long? = this.id, startTime: Long? = this.startTime, endTime: Long? = this.endTime,
        duration: Long = this.duration, reward: Double = this.reward,
    ): PomodoroRecord = copy(
        id, startTime, endTime, duration, reward,
    )

    class Builder {
        private var taskId: Long? = null
        private var id: Long? = null
        private var startTime: Long? = null
        private var endTime: Long? = null
        private var duration: Long = 0
        private var reward: Double = 0.0

        fun setTaskId(taskId: Long?) = apply { this.taskId = taskId }
        fun setId(id: Long?) = apply { this.id = id }
        fun setStartTime(startTime: Long?) = apply { this.startTime = startTime }
        fun setEndTime(endTime: Long?) = apply { this.endTime = endTime }
        fun setDuration(duration: Long) = apply { this.duration = duration }
        fun setReward(reward: Double) = apply { this.reward = reward }

        fun build(): PomodoroRecord {
            return PomodoroRecord(
                id = id,
                startTime = startTime,
                endTime = endTime,
                duration = duration,
                reward = reward,
                taskId = taskId,
            )
        }
    }

    companion object {
        fun builder(block: Builder.() -> Unit): PomodoroRecord {
            return Builder().apply(block).build()
        }
    }
}
