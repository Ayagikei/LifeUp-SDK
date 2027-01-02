package net.lifeupapp.lifeup.api.content.tasks

import android.content.Context
import android.database.Cursor
import android.net.Uri
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.lifeupapp.lifeup.api.content.ContentProviderApi
import net.lifeupapp.lifeup.api.content.ContentProviderUrl
import net.lifeupapp.lifeup.api.content.common.RewardItem
import net.lifeupapp.lifeup.api.content.forEachContent
import net.lifeupapp.lifeup.api.content.tasks.category.TaskCategory
import net.lifeupapp.lifeup.api.utils.decodeFromStringOrNull
import net.lifeupapp.lifeup.api.utils.getBooleanOrNull
import net.lifeupapp.lifeup.api.utils.getIntOrNull
import net.lifeupapp.lifeup.api.utils.getLongOrNull
import net.lifeupapp.lifeup.api.utils.getStringOrNull
import net.lifeupapp.lifeup.api.utils.json

class TasksApi(private val context: Context) : ContentProviderApi {

    fun listCategories(): Result<List<TaskCategory>> {
        val categories = mutableListOf<TaskCategory>()
        try {
            context.forEachContent(ContentProviderUrl.TASKS_CATEGORIES) {
                val id = it.getLongOrNull("_ID")
                val name = it.getStringOrNull("name")
                val isAsc = it.getBooleanOrNull("isAsc")
                val sort = it.getStringOrNull("sort")
                val filter = it.getStringOrNull("filter")
                val order = it.getIntOrNull("order")
                val status = it.getIntOrNull("status")
                val type = it.getIntOrNull("type")

                categories.add(
                    TaskCategory.builder {
                        setId(id)
                        setName(name ?: "ERROR: name is null")
                        setIsAsc(isAsc ?: false)
                        setSort(sort ?: "")
                        setFilter(filter ?: "")
                        setOrder(order ?: 0)
                        setStatus(status ?: 0)
                        setType(type ?: 0)
                    }
                )
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(categories)
    }

    fun listTasks(categoryId: Long?): Result<List<Task>> {
        return listTasks(categoryId, withSubTasks = true)
    }

    /**
     * [withSubTasks] defaults to the provider's historical behavior.
     * The query is appended only when it is false.
     */
    fun listTasks(categoryId: Long?, withSubTasks: Boolean): Result<List<Task>> {
        val tasks = mutableListOf<Task>()
        try {
            context.forEachContent(tasksContentUri(categoryId, withSubTasks)) {
                tasks.add(it.toTask(includeEndTime = false, includeRepeatEndCondition = true))
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(tasks)
    }

    fun listSmartListTasks(type: SmartListType): Result<List<Task>> {
        return listSmartListTasks(type, withSubTasks = true)
    }

    /** See [listTasks]. The one-argument method stays for binary compatibility. */
    fun listSmartListTasks(type: SmartListType, withSubTasks: Boolean): Result<List<Task>> {
        return querySmartListTasks(type, withSubTasks) { uri, onEach ->
            context.forEachContent(uri, onEach)
        }
    }
    fun listHistory(
        offset: Int = 0,
        limit: Int = 100,
        filterGid: Long? = null
    ): Result<List<Task>> = searchHistory(offset, limit, filterGid, q = null)

    /**
     * Inclusive completion-time bounds in epoch milliseconds. For a subsequent page, pass
     * the last row's endTime and id together. The exclusive cursor takes precedence over offset.
     */
    fun searchHistory(
        offset: Int = 0,
        limit: Int = 100,
        filterGid: Long? = null,
        q: String?,
        timeRangeStart: Long? = null,
        timeRangeEnd: Long? = null,
        beforeTime: Long? = null,
        beforeId: Long? = null,
        includeRewards: Boolean = false
    ): Result<List<Task>> {
        val tasks = mutableListOf<Task>()
        try {
            val params = historyParameters(offset, limit, filterGid, q, timeRangeStart, timeRangeEnd,
                beforeTime, beforeId, includeRewards)
            val uri = Uri.parse(ContentProviderUrl.HISTORY).buildUpon()
                .apply { params.forEach { (key, value) -> appendQueryParameter(key, value) } }
                .build()

            context.forEachContent(uri.toString()) {
                tasks.add(it.toTask(includeEndTime = true, includeRepeatEndCondition = false))
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(tasks)
    }
}

internal fun historyParameters(
    offset: Int, limit: Int, filterGid: Long?, q: String?, timeRangeStart: Long?, timeRangeEnd: Long?,
    beforeTime: Long?, beforeId: Long?, includeRewards: Boolean
): Map<String, String> = buildMap {
    require((beforeTime == null) == (beforeId == null)) { "before_time and before_id must be paired" }
    require(timeRangeStart == null || timeRangeEnd == null || timeRangeStart <= timeRangeEnd) {
        "time_range_start must not exceed time_range_end"
    }
    put("offset", if (beforeTime == null) offset.toString() else "0")
    put("limit", limit.toString())
    filterGid?.let { put("gid", it.toString()) }
    q?.trim()?.takeIf { it.isNotEmpty() }?.let {
        put("q", it)
        if (includeRewards) put("include_rewards", "true")
    }
    timeRangeStart?.let { put("time_range_start", it.toString()) }
    timeRangeEnd?.let { put("time_range_end", it.toString()) }
    beforeTime?.let { put("before_time", it.toString()) }
    beforeId?.let { put("before_id", it.toString()) }
}

internal fun tasksContentUri(categoryId: Long?, withSubTasks: Boolean): String {
    val base = buildString {
        append(ContentProviderUrl.TASK)
        if (categoryId != null) {
            append('/')
            append(categoryId)
        }
    }
    return appendWithSubTasks(base, withSubTasks)
}

internal fun smartListTasksContentUri(type: SmartListType): String {
    return "${ContentProviderUrl.SMART_LISTS}/${type.pathSegment}/tasks"
}

internal fun smartListTasksContentUri(type: SmartListType, withSubTasks: Boolean): String {
    return appendWithSubTasks(smartListTasksContentUri(type), withSubTasks)
}

internal fun querySmartListTasks(
    type: SmartListType,
    withSubTasks: Boolean = true,
    query: (uri: String, onEach: (Cursor) -> Unit) -> Unit,
): Result<List<Task>> {
    val tasks = mutableListOf<Task>()
    try {
        query(smartListTasksContentUri(type, withSubTasks)) { cursor ->
            tasks.add(cursor.toTask(includeEndTime = false, includeRepeatEndCondition = true))
        }
    } catch (e: Exception) {
        return Result.failure(e)
    }
    return Result.success(tasks)
}

private fun appendWithSubTasks(base: String, withSubTasks: Boolean): String {
    if (withSubTasks) return base
    return "$base?withSubTasks=false"
}

internal fun Cursor.toTask(includeEndTime: Boolean, includeRepeatEndCondition: Boolean): Task {
    val id = getLongOrNull("_ID")
    val gid = getLongOrNull("_GID")
    val name = getStringOrNull("name")
    val notes = getStringOrNull("notes")
    val status = getIntOrNull("status")
    val startTime = getLongOrNull("startTime")
    val deadline = getLongOrNull("deadline")
    val remindTime = getLongOrNull("remindTime")
    val frequency = getIntOrNull("frequency")
    val weekdays = getStringOrNull("weekdays")
    val exp = getIntOrNull("exp")
    val skillIds = getStringOrNull("skillIds")
    val coin = getLongOrNull("coin")
    val coinVariable = getLongOrNull("coinVariable")
    val itemId = getLongOrNull("itemId")
    val itemAmount = getIntOrNull("itemCount")
    val words = getStringOrNull("words")
    val categoryId = getLongOrNull("categoryId")
    val order = getIntOrNull("order")
    val nameExtended = getStringOrNull("name_extended")
    val endTime = if (includeEndTime) getLongOrNull("endTime") else null
    val itemsJson = getStringOrNull("items")
    val subTasksJson = getStringOrNull("subTasks")
    val countProgress = buildCountProgress(
        currentCount = getIntOrNull("countProgressCurrent"),
        targetCount = getIntOrNull("countProgressTarget")
    )
    val repeatEndCondition = if (includeRepeatEndCondition) {
        buildRepeatEndCondition(
            mode = getStringOrNull("repeatEndMode"),
            behavior = getStringOrNull("repeatEndBehavior"),
            targetCycleCount = getIntOrNull("repeatEndTargetCycleCount"),
            endDateMillis = getLongOrNull("repeatEndDateMillis"),
            inclusive = getBooleanOrNull("repeatEndInclusive")
        )
    } else {
        null
    }

    val importance = getIntOrNull("importance")
    val difficulty = getIntOrNull("difficulty")
    val isFrozen = getBooleanOrNull("isFrozen")
    val task = Task.builder {
        setId(id)
        setGid(gid)
        setName(name ?: "ERROR: name is null")
        setNotes(notes ?: "")
        setStatus(status ?: 0)
        setStartTime(startTime ?: 0)
        setDeadline(deadline ?: 0)
        setRemindTime(remindTime ?: 0)
        setFrequency(frequency ?: 0)
        setWeekdays(weekdays ?: "")
        setExp(exp ?: 0)
        setSkillIds(parseSkillIds(skillIds))
        setCoin(coin ?: 0L)
        setCoinVariable(coinVariable ?: 0L)
        setItemId(itemId ?: 0)
        setItemAmount(itemAmount ?: 0)
        setWords(words ?: "")
        setCategoryId(categoryId)
        setOrder(order ?: 0)
        setNameExtended(nameExtended ?: "")
        setEndTime(endTime ?: 0)
        setItems(itemsJson?.decodeFromStringOrNull<List<RewardItem>>() ?: emptyList())
        setSubTasks(parseSubTasksJson(subTasksJson))
        setCountProgress(countProgress)
        setRepeatEndCondition(repeatEndCondition)
        setImportance(importance)
        setDifficulty(difficulty)
        setIsFrozen(isFrozen)
        if (!includeEndTime) {
            setBackground(getStringOrNull("background")?.let(::parseBackground))
            setSchemeFrequency(getIntOrNull("schemeFrequency"))
        }
    }
    if (includeEndTime) return task
    return task.copy(
        taskType = getIntOrNull("taskType"),
        currentCycle = getIntOrNull("currentCycle"),
        isAutoStart = getBooleanOrNull("isAutoStart"),
        startAtDeadline = getBooleanOrNull("startAtDeadline"),
        isTeamTask = getBooleanOrNull("isTeamTask"),
        isAffectShopReward = getBooleanOrNull("isAffectShopReward"),
        enableProportionalSettlement = getBooleanOrNull("enableProportionalSettlement"),
        expectedFocusMinutes = getIntOrNull("expectedFocusMinutes"),
        reminderBeforeStartMillis = getLongOrNull("reminderBeforeStartMillis"),
        reminderBeforeDeadlineMillis = getLongOrNull("reminderBeforeDeadlineMillis"),
        autoUseItem = getBooleanOrNull("autoUseItem"),
        writeFeelings = getBooleanOrNull("writeFeelings"),
    )
}

private fun parseBackground(raw: String): TaskBackground? = runCatching {
    val fields = Json.parseToJsonElement(raw).jsonObject
    val url = fields.getValue("url").jsonPrimitive
    val alpha = fields.getValue("alpha").jsonPrimitive
    val outline = fields.getValue("enableOutline").jsonPrimitive
    val lightText = fields.getValue("useLightRemarkTextColor").jsonPrimitive
    require(url.isString && !alpha.isString && !outline.isString && !lightText.isString)
    TaskBackground(
        url = url.content,
        alpha = requireNotNull(alpha.doubleOrNull?.takeIf { it.isFinite() }),
        enableOutline = requireNotNull(outline.booleanOrNull),
        useLightRemarkTextColor = requireNotNull(lightText.booleanOrNull)
    )
}.getOrNull()

internal fun buildCountProgress(currentCount: Int?, targetCount: Int?): TaskCountProgress? {
    if (currentCount == null || targetCount == null) {
        return null
    }
    return TaskCountProgress(
        currentCount = currentCount,
        targetCount = targetCount
    )
}

internal fun buildRepeatEndCondition(
    mode: String?,
    behavior: String?,
    targetCycleCount: Int?,
    endDateMillis: Long?,
    inclusive: Boolean?
): TaskRepeatEndCondition? {
    val normalizedMode = mode?.trim()?.takeUnless { it.isEmpty() } ?: return null
    val normalizedBehavior = behavior?.trim()?.takeUnless { it.isEmpty() } ?: return null

    when (normalizedMode) {
        "COUNT" -> if (targetCycleCount == null || targetCycleCount <= 0) {
            return null
        }

        "DATE" -> if (endDateMillis == null) {
            return null
        }
    }

    return TaskRepeatEndCondition(
        mode = normalizedMode,
        behavior = normalizedBehavior,
        targetCycleCount = targetCycleCount,
        endDateMillis = endDateMillis,
        inclusive = inclusive ?: false
    )
}

internal fun parseSkillIds(skillIds: String?): List<Long> {
    if (skillIds.isNullOrBlank()) {
        return emptyList()
    }
    return runCatching {
        json.decodeFromString<List<Long>>(skillIds)
    }.getOrDefault(emptyList())
}

@Serializable
private data class ProviderSubTask(
    val id: Long? = null,
    val gid: Long? = null,
    val todo: String = "",
    val status: Int? = null,
    val remindTime: Long? = null,
    val endTime: Long? = null,
    val exp: Int = 0,
    val coin: Long? = null,
    val coinVariable: Long? = null,
    val items: List<RewardItem> = emptyList(),
    val order: Int? = 0,
    val autoUseItem: Boolean? = false
)

internal fun parseSubTasksJson(subTasksJson: String?): List<SubTask> {
    if (subTasksJson.isNullOrBlank()) {
        return emptyList()
    }

    return subTasksJson.decodeFromStringOrNull<List<ProviderSubTask>>()
        ?.map {
            SubTask(
                id = it.id ?: 0L,
                gid = it.gid ?: 0L,
                todo = it.todo,
                status = it.status ?: 0,
                remindTime = it.remindTime,
                endTime = it.endTime,
                exp = it.exp,
                coin = it.coin,
                coinVariable = it.coinVariable,
                items = it.items,
                order = it.order,
                autoUseItem = it.autoUseItem
            )
        }
        ?: emptyList()
}
