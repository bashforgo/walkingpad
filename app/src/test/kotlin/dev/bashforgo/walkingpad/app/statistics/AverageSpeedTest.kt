package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class AverageSpeedTest {
    @Test
    fun `divides the distance by the duration`() {
        assertEquals(Speed(3.0), averageSpeedOf(Distance(1500u), 30.minutes))
    }

    @Test
    fun `has none with no duration`() {
        assertNull(averageSpeedOf(Distance(1500u), Duration.ZERO))
    }
}
