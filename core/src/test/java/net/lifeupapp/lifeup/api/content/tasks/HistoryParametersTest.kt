package net.lifeupapp.lifeup.api.content.tasks

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HistoryParametersTest {
    @Test fun oldCallsKeepTheirQueryShape() {
        assertEquals(mapOf("offset" to "7", "limit" to "50", "gid" to "9"),
            historyParameters(7, 50, 9, " ", null, null, null, null, true))
    }

    @Test fun cursorAndLiteralQueryTravelTogether() {
        assertEquals(mapOf("offset" to "0", "limit" to "5", "q" to "A&B +%_",
            "time_range_start" to "0", "time_range_end" to "1234567890123",
            "before_time" to "42", "before_id" to "12", "include_rewards" to "true"),
            historyParameters(2, 5, null, " A&B +%_ ", 0, 1234567890123, 42, 12, true))
        assertThrows(IllegalArgumentException::class.java) {
            historyParameters(0, 5, null, null, null, null, 42, null, false)
        }
        assertThrows(IllegalArgumentException::class.java) {
            historyParameters(0, 5, null, null, 5, 4, null, null, false)
        }
    }
}
