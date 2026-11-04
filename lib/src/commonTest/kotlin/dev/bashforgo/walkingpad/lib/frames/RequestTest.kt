package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class RequestTest {
    @Test
    fun equalWhenTheFramesAre() {
        assertEquals(speedRequest(Speed(2.0)), speedRequest(Speed(2.0)))
        assertEquals(speedRequest(Speed(2.0)).hashCode(), speedRequest(Speed(2.0)).hashCode())
    }

    @Test
    fun differentWhenTheFramesAre() {
        assertNotEquals(speedRequest(Speed(2.0)), speedRequest(Speed(2.1)))
    }

    @Test
    fun showsItsFrameAsHex() {
        assertEquals("F7 A2 00 00 A2 FD", statusRequest.toString())
    }

    @Test
    fun ranksControlBeforeSettingsBeforeReads() {
        assertEquals(
            listOf(Priority.CONTROL, Priority.SETTING, Priority.READ),
            Priority.entries.sortedBy(Priority::rank),
        )
    }

    @Test
    fun givesBeltControlTheControlPriority() {
        assertEquals(Priority.CONTROL, speedRequest(Speed(2.0)).priority)
        assertEquals(Priority.CONTROL, startStopRequest.priority)
        assertEquals(Priority.CONTROL, calibrationStopRequest.priority)
    }

    @Test
    fun givesReadsTheReadPriority() {
        assertEquals(Priority.READ, statusRequest.priority)
        assertEquals(Priority.READ, legacyParametersRequest.priority)
    }
}
