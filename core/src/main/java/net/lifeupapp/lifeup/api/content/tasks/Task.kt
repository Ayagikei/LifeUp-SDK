@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package net.lifeupapp.lifeup.api.content.tasks

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import net.lifeupapp.lifeup.api.content.common.RewardItem

@Serializable
data class TaskBackground(
    val url: String,
    val alpha: Double,
    val enableOutline: Boolean,
    val useLightRemarkTextColor: Boolean
)

@Serializable
data class Task(
    val id: Long?,
    val gid: Long?,
    val name: String,
    val notes: String,
    val status: Int,
    val startTime: Long,
    val deadline: Long,
    val remindTime: Long,
    val frequency: Int,
    val exp: Int,
    val skillIds: List<Long>,
    val coin: Long,
    val coinVariable: Long,
    val itemId: Long,
    val itemAmount: Int,
    val words: String,
    val categoryId: Long,
    val order: Int,
    val nameExtended: String,
    val endTime: Long,
    val items: List<RewardItem>,
    val subTasks: List<SubTask>,
    val countProgress: TaskCountProgress? = null,
    val repeatEndCondition: TaskRepeatEndCondition? = null,
    val weekdays: String = "",
    val importance: Int? = null,
    val difficulty: Int? = null,
    val isFrozen: Boolean? = null,
    // History shares this model and must not gain current-task keys.
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val background: TaskBackground? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val schemeFrequency: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val taskType: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val currentCycle: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val isAutoStart: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val startAtDeadline: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val isTeamTask: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val isAffectShopReward: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val enableProportionalSettlement: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val expectedFocusMinutes: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val reminderBeforeStartMillis: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val reminderBeforeDeadlineMillis: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val autoUseItem: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val writeFeelings: Boolean? = null,
) {
    // Keep the original JVM constructor, copy and copy$default for precompiled clients.
    constructor(
        id: Long?, gid: Long?, name: String, notes: String, status: Int, startTime: Long, deadline: Long,
        remindTime: Long, frequency: Int, exp: Int, skillIds: List<Long>, coin: Long, coinVariable: Long,
        itemId: Long, itemAmount: Int, words: String, categoryId: Long, order: Int, nameExtended: String,
        endTime: Long, items: List<RewardItem>, subTasks: List<SubTask>,
        countProgress: TaskCountProgress? = null, repeatEndCondition: TaskRepeatEndCondition? = null,
        weekdays: String = "", importance: Int? = null, difficulty: Int? = null, isFrozen: Boolean? = null,
        background: TaskBackground? = null, schemeFrequency: Int? = null,
    ) : this(
        id, gid, name, notes, status, startTime, deadline, remindTime, frequency, exp, skillIds, coin,
        coinVariable, itemId, itemAmount, words, categoryId, order, nameExtended, endTime, items, subTasks,
        countProgress, repeatEndCondition, weekdays, importance, difficulty, isFrozen, background,
        schemeFrequency, taskType = null,
    )

    @JvmName("copy")
    fun copyLegacy(
        id: Long? = this.id, gid: Long? = this.gid, name: String = this.name, notes: String = this.notes,
        status: Int = this.status, startTime: Long = this.startTime, deadline: Long = this.deadline,
        remindTime: Long = this.remindTime, frequency: Int = this.frequency, exp: Int = this.exp,
        skillIds: List<Long> = this.skillIds, coin: Long = this.coin, coinVariable: Long = this.coinVariable,
        itemId: Long = this.itemId, itemAmount: Int = this.itemAmount, words: String = this.words,
        categoryId: Long = this.categoryId, order: Int = this.order, nameExtended: String = this.nameExtended,
        endTime: Long = this.endTime, items: List<RewardItem> = this.items,
        subTasks: List<SubTask> = this.subTasks, countProgress: TaskCountProgress? = this.countProgress,
        repeatEndCondition: TaskRepeatEndCondition? = this.repeatEndCondition,
        weekdays: String = this.weekdays, importance: Int? = this.importance,
        difficulty: Int? = this.difficulty, isFrozen: Boolean? = this.isFrozen,
        background: TaskBackground? = this.background, schemeFrequency: Int? = this.schemeFrequency,
    ): Task = copy(
        id, gid, name, notes, status, startTime, deadline, remindTime, frequency, exp, skillIds, coin,
        coinVariable, itemId, itemAmount, words, categoryId, order, nameExtended, endTime, items, subTasks,
        countProgress, repeatEndCondition, weekdays, importance, difficulty, isFrozen, background,
        schemeFrequency,
    )

    class Builder {
        private var id: Long? = null
        private var gid: Long? = null
        private var name: String = ""
        private var notes: String = ""
        private var status: Int = 0
        private var startTime: Long = 0
        private var deadline: Long? = null
        private var remindTime: Long? = null
        private var frequency: Int = 0
        private var weekdays: String = ""
        private var exp: Int = 0
        private var skillIds: List<Long> = emptyList()
        private var coin: Long = 0
        private var coinVariable: Long = 0
        private var itemId: Long? = null
        private var itemAmount: Int = 0
        private var words: String = ""
        private var categoryId: Long? = null
        private var order: Int = 0
        private var nameExtended: String = ""
        private var endTime: Long = 0
        private var items: List<RewardItem> = emptyList()
        private var subTasks: List<SubTask> = emptyList()
        private var countProgress: TaskCountProgress? = null
        private var repeatEndCondition: TaskRepeatEndCondition? = null
        private var importance: Int? = null
        private var difficulty: Int? = null
        private var isFrozen: Boolean? = null
        private var background: TaskBackground? = null
        private var schemeFrequency: Int? = null

        fun setId(id: Long?) = apply { this.id = id }

        fun setGid(gid: Long?) = apply { this.gid = gid }
        fun setName(name: String) = apply { this.name = name }
        fun setNotes(notes: String) = apply { this.notes = notes }

        fun setStatus(status: Int) = apply { this.status = status }

        fun setStartTime(startTime: Long) = apply { this.startTime = startTime }

        fun setDeadline(deadline: Long?) = apply { this.deadline = deadline }

        fun setRemindTime(remindTime: Long?) = apply { this.remindTime = remindTime }

        fun setFrequency(frequency: Int) = apply { this.frequency = frequency }
        fun setSchemeFrequency(value: Int?) = apply { schemeFrequency = value }

        fun setWeekdays(weekdays: String) = apply { this.weekdays = weekdays }

        fun setExp(exp: Int) = apply { this.exp = exp }

        fun setSkillIds(skillIds: List<Long>) = apply { this.skillIds = skillIds }

        fun setCoin(coin: Long) = apply { this.coin = coin }

        fun setCoinVariable(coinVariable: Long) = apply { this.coinVariable = coinVariable }

        fun setItemId(itemId: Long?) = apply { this.itemId = itemId }

        fun setItemAmount(itemAmount: Int) = apply { this.itemAmount = itemAmount }

        fun setWords(words: String) = apply { this.words = words }

        fun setCategoryId(categoryId: Long?) = apply { this.categoryId = categoryId }

        fun setOrder(order: Int) = apply { this.order = order }

        fun setNameExtended(nameExtended: String) = apply { this.nameExtended = nameExtended }

        fun setEndTime(endTime: Long) = apply { this.endTime = endTime }

        fun setItems(items: List<RewardItem>) = apply { this.items = items }

        fun setSubTasks(subTasks: List<SubTask>) = apply { this.subTasks = subTasks }

        fun setCountProgress(countProgress: TaskCountProgress?) = apply {
            this.countProgress = countProgress
        }

        fun setRepeatEndCondition(repeatEndCondition: TaskRepeatEndCondition?) = apply {
            this.repeatEndCondition = repeatEndCondition
        }

        fun setImportance(importance: Int?) = apply { this.importance = importance }

        fun setDifficulty(difficulty: Int?) = apply { this.difficulty = difficulty }

        fun setIsFrozen(isFrozen: Boolean?) = apply { this.isFrozen = isFrozen }
        fun setBackground(background: TaskBackground?) = apply { this.background = background }
        fun build(): Task {
            return Task(
                id = id,
                gid = gid,
                name = name,
                notes = notes,
                status = status,
                startTime = startTime,
                deadline = deadline ?: 0,
                remindTime = remindTime ?: 0,
                frequency = frequency,
                exp = exp,
                skillIds = skillIds,
                coin = coin,
                coinVariable = coinVariable,
                itemId = itemId ?: 0,
                itemAmount = itemAmount,
                words = words,
                categoryId = categoryId ?: 0,
                order = order,
                nameExtended = nameExtended,
                endTime = endTime,
                items = items,
                subTasks = subTasks,
                countProgress = countProgress,
                repeatEndCondition = repeatEndCondition,
                weekdays = weekdays,
                importance = importance,
                difficulty = difficulty,
                isFrozen = isFrozen,
                background = background,
                schemeFrequency = schemeFrequency
            )
        }
    }

    companion object {
        fun builder(block: Builder.() -> Unit): Task {
            return Builder().apply(block).build()
        }
    }
}
