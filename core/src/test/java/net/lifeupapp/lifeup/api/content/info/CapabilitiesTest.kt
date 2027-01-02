package net.lifeupapp.lifeup.api.content.info

import org.junit.Assert.assertEquals
import org.junit.Test

class CapabilitiesTest {
    @Test
    fun absentOrUnreadableListsCannotEnableNewCommands() {
        for (value in listOf(null, "", "null", "{}", """["a", null]""")) {
            assertEquals(emptyList<String>(), parseCapabilities(value))
        }
        assertEquals(listOf("a", "b"), parseCapabilities("""["a", "b", "", "a"]"""))
    }
}
