package net.lifeupapp.lifeup.api.content.skills

import android.content.Context
import android.database.Cursor
import net.lifeupapp.lifeup.api.content.ContentProviderApi
import net.lifeupapp.lifeup.api.content.ContentProviderUrl
import net.lifeupapp.lifeup.api.content.forEachContent
import net.lifeupapp.lifeup.api.utils.getIntOrNull
import net.lifeupapp.lifeup.api.utils.getLongOrNull
import net.lifeupapp.lifeup.api.utils.getStringOrNull

class SkillsApi(private val context: Context) : ContentProviderApi {

    fun listSkills(): Result<List<Skill>> = listSkillsWithVisibility(includeHidden = false)

    fun listSkillsWithVisibility(includeHidden: Boolean): Result<List<Skill>> {
        val skills = mutableListOf<Skill>()
        try {
            context.forEachContent(skillsUri(includeHidden)) {
                skills.add(it.toSkill())
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return Result.success(skills)
    }

    fun listSkillGroups(includeHidden: Boolean = false): Result<List<SkillGroup>> {
        val groups = mutableListOf<SkillGroup>()
        try {
            val uri = buildString {
                append(ContentProviderUrl.SKILL_GROUPS)
                if (includeHidden) append("?include_hidden=true")
            }
            context.forEachContent(uri) {
                groups.add(
                    SkillGroup(
                        id = it.getLongOrNull("_ID"),
                        content = it.getStringOrNull("content") ?: "",
                        order = it.getIntOrNull("order") ?: 0,
                        collapsed = it.getStringOrNull("collapsed") == "true"
                    )
                )
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return Result.success(groups)
    }
}

internal fun skillsUri(includeHidden: Boolean) =
    ContentProviderUrl.SKILLS + if (includeHidden) "?include_hidden=true" else ""

internal fun Cursor.toSkill(): Skill = Skill.builder {
    setId(getLongOrNull("_ID"))
    setName(getStringOrNull("name") ?: "ERROR: name is null")
    setDesc(getStringOrNull("desc") ?: "")
    setIconUri(getStringOrNull("icon") ?: "")
    setOrder(getIntOrNull("order") ?: 0)
    setColorInt(getIntOrNull("color") ?: 0)
    setExp(getIntOrNull("exp") ?: 0)
    setLevel(getIntOrNull("level") ?: 1)
    setUntilNextLevelExp(getIntOrNull("until_next_level_exp") ?: 0)
    setCurrentLevelExp(getIntOrNull("current_level_exp") ?: 0)
    setType(getIntOrNull("type") ?: 0)
    setGroupId(getLongOrNull("group_id"))
    setStatus(getIntOrNull("status"))
}
