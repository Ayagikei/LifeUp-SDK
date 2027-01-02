package net.lifeupapp.lifeup.api.content.achievements

import android.database.Cursor
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

class AchievementCursorTest {
    private fun read(vararg fields: Pair<String, String>): Achievement {
        val cursor = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(Cursor::class.java)) { _, method, args ->
            val arg = args.single()
            when (method.name) {
                "getColumnIndex" -> fields.indexOfFirst { it.first == arg }
                "isNull" -> false
                "getString" -> fields[arg as Int].second
                "getInt" -> fields[arg as Int].second.toInt()
                "getLong" -> fields[arg as Int].second.toLong()
                else -> error(method.name)
            }
        } as Cursor
        return cursor.readAchievement()
    }

    @Test
    fun missingFieldsDifferFromEmptyAndMultipleSkills() {
        val old = read("name" to "old")
        assertNull(old.skills)
        assertNull(old.secret)
        assertNull(old.unclaimedCount)
        assertEquals(emptyList<Long>(), read("skills" to "[]").skills)
        val current = read("secret" to "1", "status" to "1", "skills" to "[5,7]",
            "unclaimedCount" to "3", "autoUseItem" to "0", "writeFeeling" to "1")
        assertEquals(listOf(5L, 7L), current.skills)
        assertEquals(3, current.unclaimedCount)
        assertEquals(false, current.autoUseItem)
        assertEquals(true, current.writeFeeling)
    }

    @Test
    fun lockedSecretCannotExposeRewardsOrDetails() {
        val hidden = read("name" to "hidden", "icon" to "file", "desc" to "answer", "secret" to "1",
            "status" to "0", "coin" to "5", "skills" to "[7]", "itemId" to "5")
        assertEquals(true, hidden.secretMasked)
        assertEquals("???", hidden.name)
        assertEquals("", hidden.iconUri)
        assertEquals("", hidden.desc)
        assertEquals(0L, hidden.coin)
        assertNull(hidden.skills)
        assertNull(hidden.itemId)
    }
}
