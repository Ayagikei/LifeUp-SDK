package net.lifeupapp.lifeup.http.ui

import net.lifeupapp.lifeup.http.service.LifeUpService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FloatingWindowControllerTest {

    @Test
    fun `formatServiceUptime formats sub-hour and multi-hour durations`() {
        assertEquals("00:00", formatServiceUptime(-500L))
        assertEquals("00:00", formatServiceUptime(0L))
        assertEquals("00:09", formatServiceUptime(9_999L))
        assertEquals("05:42", formatServiceUptime((5 * 60 + 42) * 1000L))
        assertEquals("01:00:00", formatServiceUptime(3600_000L))
        assertEquals("12:34:56", formatServiceUptime((12 * 3600 + 34 * 60 + 56) * 1000L))
    }

    @Test
    fun `computeServiceUptimeMs returns elapsed only while running`() {
        assertEquals(
            15_000L,
            computeServiceUptimeMs(
                state = LifeUpService.RunningState.RUNNING,
                startedAtElapsedMs = 10_000L,
                nowElapsedMs = 25_000L,
            ),
        )
        assertEquals(
            0L,
            computeServiceUptimeMs(
                state = LifeUpService.RunningState.RUNNING,
                startedAtElapsedMs = 30_000L,
                nowElapsedMs = 25_000L,
            ),
        )
        assertNull(
            computeServiceUptimeMs(
                state = LifeUpService.RunningState.STARTING,
                startedAtElapsedMs = 10_000L,
                nowElapsedMs = 25_000L,
            ),
        )
        assertNull(
            computeServiceUptimeMs(
                state = LifeUpService.RunningState.NOT_RUNNING,
                startedAtElapsedMs = 10_000L,
                nowElapsedMs = 25_000L,
            ),
        )
        assertNull(
            computeServiceUptimeMs(
                state = LifeUpService.RunningState.RUNNING,
                startedAtElapsedMs = null,
                nowElapsedMs = 25_000L,
            ),
        )
    }

    @Test
    fun `clampFloatingPosition keeps overlay within visible bounds`() {
        assertEquals(
            16 to 16,
            clampFloatingPosition(
                x = -100,
                y = -20,
                screenWidth = 1080,
                screenHeight = 2400,
                viewWidth = 300,
                viewHeight = 120,
                marginPx = 16,
            ),
        )
        assertEquals(
            764 to 2264,
            clampFloatingPosition(
                x = 2000,
                y = 3000,
                screenWidth = 1080,
                screenHeight = 2400,
                viewWidth = 300,
                viewHeight = 120,
                marginPx = 16,
            ),
        )
        assertEquals(
            16 to 16,
            clampFloatingPosition(
                x = 500,
                y = 500,
                screenWidth = 200,
                screenHeight = 100,
                viewWidth = 400,
                viewHeight = 200,
                marginPx = 16,
            ),
        )
    }
}
