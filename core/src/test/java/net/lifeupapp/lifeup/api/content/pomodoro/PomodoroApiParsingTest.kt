package net.lifeupapp.lifeup.api.content.pomodoro

import android.database.Cursor
import java.lang.reflect.Proxy
import net.lifeupapp.lifeup.api.content.records.focusParameters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class PomodoroApiParsingTest {
    @Test
    fun inclusiveRangeRequiresBothBoundariesAndDoesNotBroadenToAllTime() {
        for ((start, end) in listOf(null to null, 0L to null, null to 2L, 1L to 1L, 3L to 2L)) {
            assertTrue(focusParameters(start, end, false).isEmpty())
            assertTrue(runCatching { focusParameters(start, end, true) }.exceptionOrNull() is IllegalArgumentException)
        }
        val open = mapOf("time_range_start" to "0", "time_range_end" to "1")
        assertEquals(open, focusParameters(0L, 1L, false))
        assertEquals(open + ("include_start" to "true"), focusParameters(0L, 1L, true))
    }

    @Test
    fun taskLinkIsOptionalAndKeepsLongIds() {
        assertNull(parse(mapOf("_ID" to 42L)).taskId)
        assertNull(parse(mapOf("taskId" to null)).taskId)
        val linked = parse(mapOf("taskId" to 4_000_000_000L, "reward" to 0.5))
        assertEquals(4_000_000_000L, linked.taskId)
        assertEquals(0.5, linked.reward, 0.0)
    }

    private fun parse(columns: Map<String, Any?>): PomodoroRecord {
        val cursor = Proxy.newProxyInstance(Cursor::class.java.classLoader, arrayOf(Cursor::class.java)) { _, method, args ->
            when (method.name) {
                "getColumnIndex" -> columns.keys.indexOf(args!![0])
                "isNull" -> columns.values.elementAt(args!![0] as Int) == null
                "getLong", "getDouble" -> columns.values.elementAt(args!![0] as Int)
                else -> error(method.name)
            }
        } as Cursor
        return cursor.toPomodoroRecord()
    }
}
