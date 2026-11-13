package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class AverageSpeedTest {
    private val startedAt = Instant.parse("2026-11-13T12:27:00Z")

    @Test
    fun `divides the distance by the walked duration, not the span`() {
        val workout = workoutRow(startedAt, duration = 30.minutes, distance = Distance(1500u))
            .copy(lastCountedAt = startedAt + 90.minutes)

        assertEquals(Speed(3.0), averageSpeedOf(workout))
    }

    @Test
    fun `has none with no duration walked`() {
        assertNull(averageSpeedOf(workoutRow(startedAt, duration = Duration.ZERO)))
    }
}
