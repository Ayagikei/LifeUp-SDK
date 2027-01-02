package net.lifeupapp.lifeup.api.content.records

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatisticsActivityTest {
    private val columns = mapOf(
        "expGained" to "3000000000", "expLost" to "30",
        "itemsGained" to "11", "itemsPurchased" to "3", "itemsFromLootBoxes" to "5",
        "itemsUsed" to "2", "itemsInSynthesis" to "6", "boxesOpened" to "1",
    )

    @Test fun optionalColumnsDistinguishZeroFromIncompleteOrCorrupt() {
        assertNull(readActivity { null })
        columns.keys.forEach { key ->
            for (invalid in listOf(null, "oops", "-1", "9223372036854775808")) {
                assertNull(readActivity { if (it == key) invalid else columns[it] })
            }
        }
        assertNull(readActivity { if (it == "itemsGained") "7" else columns[it] })
        assertEquals(StatisticsActivity(0, 0, 0, 0, 0, 0, 0, 0), readActivity { "0" })
    }

    @Test fun statisticsRoundTripsWithAndWithoutActivity() {
        val old = Statistics(0, 100, 1, 2, 3, 4, 5, 0.8, 7, 8, 9, -10, 11)
        assertNull(Json.decodeFromString<Statistics>(Json.encodeToString(old)).activity)
        assertNull(Json.decodeFromString<Statistics>(Json.encodeToString(old)).coinIconUri)
        val summary = old.copy(tomatoesExact = 1.5, activity = readActivity(columns::get),
            coinIconUri = "content://net.sarasarasa.lifeup.provider/custom/custom_coin.webp")
        assertEquals(StatisticsActivity(3000000000, 30, 11, 3, 5, 2, 6, 1), summary.activity)
        assertEquals(summary, Json.decodeFromString<Statistics>(Json.encodeToString(summary)))
        assertEquals(summary, summary.copyLegacy())
        assertEquals(summary, summary.copyWithTomatoes())
    }
}
