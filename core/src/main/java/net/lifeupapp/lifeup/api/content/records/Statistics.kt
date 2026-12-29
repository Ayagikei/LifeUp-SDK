package net.lifeupapp.lifeup.api.content.records

import kotlinx.serialization.Serializable

@Serializable
data class Statistics(
    val start: Long?,
    val end: Long?,
    val tomatoes: Int,
    val pomodoroMinutes: Int,
    val focusCount: Int,
    val tasksCompleted: Int,
    val tasksTotal: Int,
    val taskCompleteRate: Double,
    val feelingsCount: Int,
    val usingDays: Int,
    val companionDays: Int,
    val interestChanged: Long,
    val coinPurchaseConsumed: Long,
    val tomatoesExact: Double? = null,
) {
    // Keep the original JVM constructor, copy and copy$default for precompiled clients.
    constructor(
        start: Long?, end: Long?, tomatoes: Int, pomodoroMinutes: Int, focusCount: Int, tasksCompleted: Int,
        tasksTotal: Int, taskCompleteRate: Double, feelingsCount: Int, usingDays: Int, companionDays: Int,
        interestChanged: Long, coinPurchaseConsumed: Long,
    ) : this(
        start, end, tomatoes, pomodoroMinutes, focusCount, tasksCompleted, tasksTotal, taskCompleteRate,
        feelingsCount, usingDays, companionDays, interestChanged, coinPurchaseConsumed, tomatoesExact = null,
    )

    @JvmName("copy")
    fun copyLegacy(
        start: Long? = this.start, end: Long? = this.end, tomatoes: Int = this.tomatoes,
        pomodoroMinutes: Int = this.pomodoroMinutes, focusCount: Int = this.focusCount,
        tasksCompleted: Int = this.tasksCompleted, tasksTotal: Int = this.tasksTotal,
        taskCompleteRate: Double = this.taskCompleteRate, feelingsCount: Int = this.feelingsCount,
        usingDays: Int = this.usingDays, companionDays: Int = this.companionDays,
        interestChanged: Long = this.interestChanged, coinPurchaseConsumed: Long = this.coinPurchaseConsumed,
    ): Statistics = copy(
        start, end, tomatoes, pomodoroMinutes, focusCount, tasksCompleted, tasksTotal, taskCompleteRate,
        feelingsCount, usingDays, companionDays, interestChanged, coinPurchaseConsumed,
    )
}
