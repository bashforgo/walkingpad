package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.counters
import dev.bashforgo.walkingpad.app.history.database.Workout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class BestBoutTest {
    private val thisWeek = workoutRow(Instant.parse("2026-11-20T10:00:00Z")).copy(id = 1)
    private val alsoThisWeek = workoutRow(Instant.parse("2026-11-19T10:00:00Z")).copy(id = 2)
    private val lastWeek = workoutRow(Instant.parse("2026-11-12T10:00:00Z")).copy(id = 3)

    /**
     * A bout from [startMinute] into [workout] for [minutes], covering [meters], the stored
     * segments before it counting [durationAtStart].
     */
    private fun boutIn(
        workout: Workout,
        startMinute: Int,
        minutes: Int,
        meters: Int,
        durationAtStart: Duration = Duration.ZERO,
    ) = Bout(
        workout.startedAt + startMinute.minutes,
        workout.startedAt + (startMinute + minutes).minutes,
        counters(seconds = minutes * 60, meters = meters, numberOfSteps = minutes * 100),
        durationAtStart,
    )

    private fun bestBoutOf(
        bouts: Map<Long, List<Bout>>,
        measure: Measure = Measure.Distance,
    ): BestBout? {
        val segmentedWorkouts =
            storedSegmentedWorkouts(listOf(thisWeek, alsoThisWeek, lastWeek), bouts = bouts)
        val segmentedWorkoutsInPeriod =
            segmentedWorkouts.filter { workout -> workout != lastWeek }
        return BestBout.of(segmentedWorkoutsInPeriod, segmentedWorkouts, measure)
    }

    @Test
    fun `takes the period's bout with the most of the measure, across its workouts`() {
        val farthest = boutIn(alsoThisWeek, startMinute = 0, minutes = 10, meters = 900)
        val longest = boutIn(thisWeek, startMinute = 0, minutes = 20, meters = 800)

        val bouts = mapOf(thisWeek.id to listOf(longest), alsoThisWeek.id to listOf(farthest))

        val bestBout = bestBoutOf(bouts)

        assertEquals(
            BestBout(farthest, alsoThisWeek, Measure.Distance, isBestOfAll = true),
            bestBout,
        )
        assertEquals(longest, bestBoutOf(bouts, Measure.Duration)?.bout)
    }

    @Test
    fun `takes the earliest of bouts with as much of the measure`() {
        val later = boutIn(thisWeek, startMinute = 20, minutes = 12, meters = 800)

        /**
         * Its segments are stored after [later]'s, in the list's order below, so it starts at the
         * 12 min [later] counted.
         */
        val earlier = boutIn(
            thisWeek,
            startMinute = 0,
            minutes = 10,
            meters = 800,
            durationAtStart = 12.minutes,
        )

        val bestBout = bestBoutOf(mapOf(thisWeek.id to listOf(later, earlier)))

        assertEquals(earlier, bestBout?.bout)
    }

    @Test
    fun `is the best of all only when no bout has more of the measure`() {
        val best = boutIn(thisWeek, startMinute = 0, minutes = 10, meters = 800)
        val farther = boutIn(lastWeek, startMinute = 0, minutes = 10, meters = 810)
        val asFar = boutIn(lastWeek, startMinute = 0, minutes = 10, meters = 800)

        val beaten =
            bestBoutOf(mapOf(thisWeek.id to listOf(best), lastWeek.id to listOf(farther)))
        val tied = bestBoutOf(mapOf(thisWeek.id to listOf(best), lastWeek.id to listOf(asFar)))

        assertFalse(beaten?.isBestOfAll ?: true)
        assertTrue(tied?.isBestOfAll ?: false)
    }

    @Test
    fun `has none without a bout in the period`() {
        val lastWeekBout = boutIn(lastWeek, startMinute = 0, minutes = 10, meters = 800)

        val bestBout = bestBoutOf(mapOf(lastWeek.id to listOf(lastWeekBout)))

        assertNull(bestBout)
    }
}
