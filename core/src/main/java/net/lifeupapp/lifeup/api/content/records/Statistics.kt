package net.lifeupapp.lifeup.api.content.records

import kotlinx.serialization.Serializable

/** Gross ledger quantities in the inclusive statistics range, not numbers of operations. */
@Serializable
data class StatisticsActivity(
    val expGained: Long,
    val expLost: Long,
    val itemsGained: Long,
    val itemsPurchased: Long,
    val itemsFromLootBoxes: Long,
    val itemsUsed: Long,
    val itemsInSynthesis: Long,
    val boxesOpened: Long,
)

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
    val activity: StatisticsActivity? = null,
    val coinIconUri: String? = null,
) {
    // Keep both previously published constructors (including Kotlin defaults) and copy bridges.
    constructor(
        start: Long?, end: Long?, tomatoes: Int, pomodoroMinutes: Int, focusCount: Int, tasksCompleted: Int,
        tasksTotal: Int, taskCompleteRate: Double, feelingsCount: Int, usingDays: Int, companionDays: Int,
        interestChanged: Long, coinPurchaseConsumed: Long, tomatoesExact: Double? = null,
    ) : this(
        start, end, tomatoes, pomodoroMinutes, focusCount, tasksCompleted, tasksTotal, taskCompleteRate,
        feelingsCount, usingDays, companionDays, interestChanged, coinPurchaseConsumed, tomatoesExact, null,
    )

    constructor(
        start: Long?, end: Long?, tomatoes: Int, pomodoroMinutes: Int, focusCount: Int, tasksCompleted: Int,
        tasksTotal: Int, taskCompleteRate: Double, feelingsCount: Int, usingDays: Int, companionDays: Int,
        interestChanged: Long, coinPurchaseConsumed: Long,
    ) : this(
        start, end, tomatoes, pomodoroMinutes, focusCount, tasksCompleted, tasksTotal, taskCompleteRate,
        feelingsCount, usingDays, companionDays, interestChanged, coinPurchaseConsumed, tomatoesExact = null,
    )

    @JvmName("copy")
    fun copyWithTomatoes(
        start: Long? = this.start, end: Long? = this.end, tomatoes: Int = this.tomatoes,
        pomodoroMinutes: Int = this.pomodoroMinutes, focusCount: Int = this.focusCount,
        tasksCompleted: Int = this.tasksCompleted, tasksTotal: Int = this.tasksTotal,
        taskCompleteRate: Double = this.taskCompleteRate, feelingsCount: Int = this.feelingsCount,
        usingDays: Int = this.usingDays, companionDays: Int = this.companionDays,
        interestChanged: Long = this.interestChanged, coinPurchaseConsumed: Long = this.coinPurchaseConsumed,
        tomatoesExact: Double? = this.tomatoesExact,
    ): Statistics = copy(
        start, end, tomatoes, pomodoroMinutes, focusCount, tasksCompleted, tasksTotal, taskCompleteRate,
        feelingsCount, usingDays, companionDays, interestChanged, coinPurchaseConsumed, tomatoesExact,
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
