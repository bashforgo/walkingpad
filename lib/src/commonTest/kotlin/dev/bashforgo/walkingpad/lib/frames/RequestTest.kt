@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.speedOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class RequestTest {
    @Test
    fun `equal when the frames are`() {
        assertEquals(speedRequest(speedOf(2.0)), speedRequest(speedOf(2.0)))
        assertEquals(speedRequest(speedOf(2.0)).hashCode(), speedRequest(speedOf(2.0)).hashCode())
    }

    @Test
    fun `different when the frames are`() {
        assertNotEquals(speedRequest(speedOf(2.0)), speedRequest(speedOf(2.1)))
    }

    @Test
    fun `shows its frame as hex`() {
        assertEquals("F7 A2 00 00 A2 FD", statusRequest.toString())
    }

    @Test
    fun `ranks control before settings before reads`() {
        assertEquals(
            listOf(Priority.CONTROL, Priority.SETTING, Priority.READ),
            Priority.entries.sortedBy(Priority::rank),
        )
    }

    @Test
    fun `gives belt control the control priority`() {
        assertEquals(Priority.CONTROL, speedRequest(speedOf(2.0)).priority)
        assertEquals(Priority.CONTROL, startStopRequest.priority)
        assertEquals(Priority.CONTROL, calibrationStopRequest.priority)
    }

    @Test
    fun `gives reads the read priority`() {
        assertEquals(Priority.READ, statusRequest.priority)
        assertEquals(Priority.READ, legacyParametersRequest.priority)
    }
}
