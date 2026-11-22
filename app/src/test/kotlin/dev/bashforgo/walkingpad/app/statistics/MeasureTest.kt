package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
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
    fun `takes a snapshot's counters in each measure's unit`() {
        val snapshot = Snapshot(
            id = 0,
            workoutId = 0,
            at = Instant.parse("2026-11-13T12:47:00Z"),
            beltState = BeltState.RUNNING,
            speed = Speed(4.0),
            mode = Mode.MANUAL,
            errorCode = ErrorCode.NONE,
            duration = 20.minutes,
            distance = Distance(1330u),
            numberOfSteps = 1820u,
            voltage = null,
            electricCurrent = null,
        )

        assertEquals(1330, Measure.Distance.of(snapshot))
        assertEquals(1200, Measure.Duration.of(snapshot))
        assertEquals(1820, Measure.Steps.of(snapshot))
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

    @Test
    fun `takes as many hourly ceilings for a day as the daily ceiling holds hours`() {
        val hourlyCeilings = HourlyCeilings(meters = 5000)

        assertEquals(12_500, Measure.Distance.dailyCeilingOf(hourlyCeilings, 150.minutes))
        assertEquals(9000, Measure.Duration.dailyCeilingOf(hourlyCeilings, 150.minutes))
        assertEquals(15_000, Measure.Steps.dailyCeilingOf(hourlyCeilings, 150.minutes))
    }
}
