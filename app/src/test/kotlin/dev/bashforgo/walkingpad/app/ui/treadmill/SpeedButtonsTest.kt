package dev.bashforgo.walkingpad.app.ui.treadmill

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class SpeedButtonsTest {
    @Test
    fun `repeats faster the longer it is pressed`() {
        assertTrue(longPressRepeatDelay(5) < longPressRepeatDelay(0))
    }

    @Test
    fun `repeats no faster than the minimum`() {
        assertEquals(30.milliseconds, longPressRepeatDelay(1000))
    }
}
