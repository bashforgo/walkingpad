package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.Energy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class PeriodSummaryTest {
    private val startedAt = Instant.parse("2026-11-13T12:27:00Z")

    @Test
    fun `sums the workouts`() {
        val summary = PeriodSummary.fromWorkouts(
            listOf(
                workoutRow(startedAt, duration = 30.minutes, distance = Distance(1500u)),
                workoutRow(startedAt, duration = 60.minutes, distance = Distance(4500u)),
            ),
        )

        assertEquals(2, summary.numberOfWorkouts)
        assertEquals(Distance(6000u), summary.distance)
        assertEquals(90.minutes, summary.duration)
        assertEquals(6000u, summary.numberOfSteps)
    }

    @Test
    fun `averages over the sums, so each workout weighs by its size`() {
        val summary = PeriodSummary.fromWorkouts(
            listOf(
                workoutRow(startedAt, duration = 1.minutes, distance = Distance(0u)),
                workoutRow(startedAt, duration = 59.minutes, distance = Distance(4000u)),
            ),
        )

        assertEquals(Speed(4.0), summary.averageSpeed)
    }

    @Test
    fun `sums the calories the workouts have`() {
        val hundred = workoutRow(startedAt).copy(calories = Energy(100.0))
        val fifty = workoutRow(startedAt).copy(calories = Energy(50.0))
        val unknown = workoutRow(startedAt)

        val calories = PeriodSummary.fromWorkouts(listOf(hundred, fifty, unknown)).calories

        assertEquals(Energy(150.0), calories)
    }

    @Test
    fun `takes the paused duration as each span less its duration, at least 0`() {
        val paused = workoutRow(startedAt, duration = 30.minutes)
            .copy(lastCountedAt = startedAt + 35.minutes)
        val countedFast = workoutRow(startedAt, duration = 30.minutes)
            .copy(lastCountedAt = startedAt + 30.minutes - 10.seconds)

        val pausedDuration = PeriodSummary.fromWorkouts(listOf(paused, countedFast)).pausedDuration

        assertEquals(5.minutes, pausedDuration)
    }

    @Test
    fun `takes the step length and the cadence from the sums`() {
        val summary = PeriodSummary.fromWorkouts(
            listOf(
                workoutRow(
                    startedAt,
                    duration = 20.minutes,
                    distance = Distance(1500u),
                    numberOfSteps = 2400u,
                ),
            ),
        )

        assertEquals(0.625, summary.stepLength)
        assertEquals(120.0, summary.cadence)
    }

    @Test
    fun `has no step length without steps, nor cadence without duration`() {
        val summary = PeriodSummary.fromWorkouts(
            listOf(workoutRow(startedAt, duration = Duration.ZERO, numberOfSteps = 0u)),
        )

        assertNull(summary.stepLength)
        assertNull(summary.cadence)
    }
}
