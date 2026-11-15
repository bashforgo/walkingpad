package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.lib.model.Distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class BestWorkoutTest {
    private fun workoutOn(date: String, meters: UInt, duration: Duration = 30.minutes) = workoutRow(
        Instant.parse("${date}T12:00:00Z"),
        duration = duration,
        distance = Distance(meters),
    )

    @Test
    fun `takes the most of the measure`() {
        val farthest = workoutOn("2026-11-12", 4990u)
        val longest = workoutOn("2026-11-13", 2000u, duration = 1.hours)
        val workouts = listOf(longest, farthest)

        assertEquals(
            BestWorkout(farthest, Measure.Distance, isBestOfAll = true),
            BestWorkout.of(workouts, workouts, Measure.Distance),
        )
        assertEquals(longest, BestWorkout.of(workouts, workouts, Measure.Duration)?.workout)
    }

    @Test
    fun `takes the farthest on a tie`() {
        val farther = workoutOn("2026-11-03", 7990u, duration = 2.hours)
        val workouts = listOf(workoutOn("2026-11-12", 6000u, duration = 2.hours), farther)

        assertEquals(farther, BestWorkout.of(workouts, workouts, Measure.Duration)?.workout)
    }

    @Test
    fun `takes the most recent on a tie`() {
        val earlier = workoutOn("2026-11-03", 4990u)
        val later = workoutOn("2026-11-12", 4990u)
        val workouts = listOf(later, earlier)

        assertEquals(later, BestWorkout.of(workouts, workouts, Measure.Distance)?.workout)
        assertTrue(BestWorkout.of(listOf(later), workouts, Measure.Distance)?.isBestOfAll ?: false)
        assertFalse(
            BestWorkout.of(listOf(earlier), workouts, Measure.Distance)?.isBestOfAll ?: true,
        )
    }

    @Test
    fun `takes the most recent on a tie by steps`() {
        val earlier = workoutRow(Instant.parse("2026-11-03T12:00:00Z"), numberOfSteps = 4000u)
        val later = workoutRow(Instant.parse("2026-11-12T12:00:00Z"), numberOfSteps = 4000u)
        val workouts = listOf(earlier, later)

        assertEquals(later, BestWorkout.of(workouts, workouts, Measure.Steps)?.workout)
    }

    @Test
    fun `has none without workouts`() {
        assertNull(BestWorkout.of(emptyList(), emptyList(), Measure.Distance))
    }
}
