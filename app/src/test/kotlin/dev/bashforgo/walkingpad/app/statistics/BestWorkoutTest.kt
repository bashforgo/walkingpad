package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.units.Distance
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

    /** Returns the best of [workoutsInPeriod] by [measure] against [workouts], with no segments. */
    private fun bestWorkoutOf(
        workoutsInPeriod: List<Workout>,
        workouts: List<Workout>,
        measure: Measure,
    ) = BestWorkout.of(
        storedSegmentedWorkouts(workoutsInPeriod),
        storedSegmentedWorkouts(workouts),
        measure,
        HourlyCeilings.DEFAULT,
    )

    @Test
    fun `takes the most of the measure`() {
        val farthest = workoutOn("2026-11-12", 4990u)
        val longest = workoutOn("2026-11-13", 2000u, duration = 1.hours)
        val workouts = listOf(longest, farthest)

        assertEquals(
            BestWorkout(
                farthest,
                Measure.Distance,
                isBestOfAll = true,
                dial = null,
                speedTrace = null,
            ),
            bestWorkoutOf(workouts, workouts, Measure.Distance),
        )
        assertEquals(longest, bestWorkoutOf(workouts, workouts, Measure.Duration)?.workout)
    }

    @Test
    fun `takes the farthest on a tie`() {
        val farther = workoutOn("2026-11-03", 7990u, duration = 2.hours)
        val workouts = listOf(workoutOn("2026-11-12", 6000u, duration = 2.hours), farther)

        assertEquals(farther, bestWorkoutOf(workouts, workouts, Measure.Duration)?.workout)
    }

    @Test
    fun `takes the most recent on a tie`() {
        val earlier = workoutOn("2026-11-03", 4990u)
        val later = workoutOn("2026-11-12", 4990u)
        val workouts = listOf(later, earlier)

        assertEquals(later, bestWorkoutOf(workouts, workouts, Measure.Distance)?.workout)
        assertTrue(bestWorkoutOf(listOf(later), workouts, Measure.Distance)?.isBestOfAll ?: false)
        assertFalse(
            bestWorkoutOf(listOf(earlier), workouts, Measure.Distance)?.isBestOfAll ?: true,
        )
    }

    @Test
    fun `takes the most recent on a tie by steps`() {
        val earlier = workoutRow(Instant.parse("2026-11-03T12:00:00Z"), numberOfSteps = 4000u)
        val later = workoutRow(Instant.parse("2026-11-12T12:00:00Z"), numberOfSteps = 4000u)
        val workouts = listOf(earlier, later)

        assertEquals(later, bestWorkoutOf(workouts, workouts, Measure.Steps)?.workout)
    }

    @Test
    fun `has none without workouts`() {
        assertNull(bestWorkoutOf(emptyList(), emptyList(), Measure.Distance))
    }

    @Test
    fun `gives the best workout its dial, from its segments`() {
        val workout = workoutOn("2026-11-12", 2000u).copy(id = 7)
        val segments = listOf(runningMinuteSegment(4.0, 0..30))
        val segmentedWorkouts = SegmentedWorkouts(
            listOf(workout),
            storedSegments = mapOf(workout.id to segments),
            openSegmentedWorkout = null,
        )

        val bestWorkout = BestWorkout.of(
            segmentedWorkouts,
            segmentedWorkouts,
            Measure.Distance,
            HourlyCeilings.DEFAULT,
        )

        assertEquals(Dial.of(SpeedProfile.of(segments), HourlyCeilings.DEFAULT), bestWorkout?.dial)
    }

    @Test
    fun `gives the best workout its speed trace, its own best bout thicker`() {
        val workout = workoutOn("2026-11-12", 2000u).copy(id = 7)
        val segments = listOf(runningMinuteSegment(4.0, 0..30))
        val segmentedWorkouts = SegmentedWorkouts(
            listOf(workout),
            storedSegments = mapOf(workout.id to segments),
            openSegmentedWorkout = null,
        )

        val bestWorkout = BestWorkout.of(
            segmentedWorkouts,
            segmentedWorkouts,
            Measure.Distance,
            HourlyCeilings.DEFAULT,
        )

        assertEquals(
            SegmentedWorkout(workout, segments).speedTraceAt(
                HourlyCeilings.DEFAULT,
                SegmentedWorkout(workout, segments).bestBoutBy(Measure.Distance),
            ),
            bestWorkout?.speedTrace,
        )
        assertEquals(listOf(true), bestWorkout?.speedTrace?.traceLines?.map(TraceLine::isBestBout))
    }
}
