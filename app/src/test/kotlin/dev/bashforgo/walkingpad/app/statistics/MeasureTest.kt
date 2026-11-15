package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.lib.model.Distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class MeasureTest {
    private val workout = workoutRow(
        Instant.parse("2026-11-13T12:27:00Z"),
        duration = 45.minutes,
        distance = Distance(2990u),
        numberOfSteps = 4100u,
    )

    @Test
    fun `takes a workout's distance in meters`() {
        assertEquals(2990, Measure.Distance.of(workout))
    }

    @Test
    fun `takes a workout's duration in seconds`() {
        assertEquals(2700, Measure.Duration.of(workout))
    }

    @Test
    fun `takes a workout's steps`() {
        assertEquals(4100, Measure.Steps.of(workout))
    }

    @Test
    fun `takes a non-default hourly ceiling, else the default`() {
        assertEquals(4000, Measure.Distance.hourlyCeilingOf(HourlyCeilings()))
        assertEquals(5000, Measure.Distance.hourlyCeilingOf(HourlyCeilings(meters = 5000)))
        assertEquals(6000, Measure.Steps.hourlyCeilingOf(HourlyCeilings()))
        assertEquals(7000, Measure.Steps.hourlyCeilingOf(HourlyCeilings(numberOfSteps = 7000)))
    }

    @Test
    fun `keeps duration's hourly ceiling at an hour`() {
        assertEquals(3600, Measure.Duration.hourlyCeilingOf(HourlyCeilings(5000, 7000)))
    }
}
