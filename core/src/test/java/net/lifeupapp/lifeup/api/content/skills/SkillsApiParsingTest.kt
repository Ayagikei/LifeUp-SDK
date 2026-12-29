package net.lifeupapp.lifeup.api.content.skills

import android.database.Cursor
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SkillsApiParsingTest {
    @Test
    fun hiddenSkillsRequireExplicitOptIn() {
        assertEquals(false, skillsUri(false).contains('?'))
        assertEquals(skillsUri(false) + "?include_hidden=true", skillsUri(true))
    }

    @Test
    fun newProvider_preservesLongGroupIdAndZeroStatus() {
        val skill = skillFrom(mapOf<String, Any?>("group_id" to 4_000_000_000L, "status" to 0))
        assertEquals(4_000_000_000L, skill.groupId)
        assertEquals(0, skill.status)
    }

    @Test
    fun oldProvider_missingColumnsStayNullAndLegacyDefaultsArePreserved() {
        val skill = skillFrom(mapOf("name" to "Focus", "type" to 2))
        assertNull(skill.groupId)
        assertNull(skill.status)
        assertEquals("Focus", skill.name)
        assertEquals(2, skill.type)
        assertEquals(1, skill.level)
    }

    @Test
    fun nullGroupId_doesNotDiscardStatus() {
        val skill = skillFrom(mapOf("group_id" to null, "status" to 1))
        assertNull(skill.groupId)
        assertEquals(1, skill.status)
    }

    private fun skillFrom(columns: Map<String, Any?>): Skill {
        val cursor = Proxy.newProxyInstance(Cursor::class.java.classLoader, arrayOf(Cursor::class.java)) { _, method, args ->
            when (method.name) {
                "getColumnIndex" -> columns.keys.indexOf(args!![0])
                "isNull" -> columns.values.elementAt(args!![0] as Int) == null
                "getString", "getLong", "getInt" -> columns.values.elementAt(args!![0] as Int)
                else -> error(method.name)
            }
        } as Cursor
        return cursor.toSkill()
    }
}
