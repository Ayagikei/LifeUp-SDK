package net.lifeupapp.lifeup.api.content.feelings

import android.database.Cursor
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

class FeelingsCursorTest {
    private fun read(vararg fields: Pair<String, String>): Feelings {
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
        return cursor.readFeeling()
    }

    @Test
    fun editFieldsAreOptionalOnLegacyProviders() {
        val old = read("title" to "shared")
        assertNull(old.relateId)
        assertNull(old.usageCount)
        assertNull(old.updateTime)
        assertNull(old.revision)
        assertNull(old.imageRevision)
        val updated = read("title" to "shared", "type" to "3", "relateId" to "5000000001",
            "usageCount" to "4", "updateTime" to "1700000000000", "revision" to "r", "imageRevision" to "i")
        assertEquals(5000000001L, updated.relateId)
        assertEquals(4, updated.usageCount)
        assertEquals(1700000000000L, updated.updateTime)
        assertEquals("r", updated.revision)
        assertEquals("i", updated.imageRevision)
    }
}
