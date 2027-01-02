package net.lifeupapp.lifeup.api.content

import net.lifeupapp.lifeup.api.content.achievements.Achievement
import net.lifeupapp.lifeup.api.content.achievements.category.AchievementCategory
import net.lifeupapp.lifeup.api.content.skills.Skill
import net.lifeupapp.lifeup.api.content.tasks.category.TaskCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelTypeTest {
    @Test fun achievementTypeIsIndependentOfCategoryType() {
        val achievement = Achievement.builder { setType(0) }
        assertTrue(achievement.isNormalAchievement())
        assertFalse(achievement.isSubcategory())
        assertTrue(achievement.copy(type = 1).isSubcategory())
        assertFalse(achievement.copy(type = 1).isNormalAchievement())
        assertEquals(0, AchievementCategory.AchievementType.USER.type)
        assertEquals(1, AchievementCategory.AchievementType.SYSTEM.type)
        assertEquals((0..6).toList(), Skill.SkillType.values().map { it.type })
    }

    @Test fun regularListIdentityIsIndependentOfArchival() {
        val regular = TaskCategory.builder { setId(42) }
        assertTrue(regular.isNormalList())
        assertTrue(regular.isNotArchived())
        assertFalse(regular.copy(status = 1).isNotArchived())
        assertFalse(regular.copy(type = 10).isNormalList())
        for (id in listOf(null, -1L, 0L)) assertFalse(regular.copy(id = id).isNormalList())
    }
}
