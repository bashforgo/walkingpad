package dev.bashforgo.walkingpad.app.ui.text

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class PaceStringIdTest {
    private val paceStringId = PaceStringId(stringId = 0)
    private val pace = 17.minutes + 8.seconds

    @Test
    fun `rounds a half up to the second`() {
        assertEquals(pace + 1.seconds, paceStringId.shownValueOf(pace + 500.milliseconds))
        assertEquals(pace, paceStringId.shownValueOf(pace + 499.milliseconds))
    }

    @Test
    fun `rounds a pace's seconds up into the next minute`() {
        assertEquals(7.minutes, paceStringId.shownValueOf(7.minutes - 300.milliseconds))
    }
}
