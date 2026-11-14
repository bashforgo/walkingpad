package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.lib.model.Distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class BestWorkoutTest {
    private fun workoutOn(date: String, meters: UInt) =
        workoutRow(Instant.parse("${date}T12:00:00Z"), distance = Distance(meters))

    @Test
    fun `takes the farthest workout`() {
        val farthest = workoutOn("2026-11-12", 4990u)
        val workouts = listOf(workoutOn("2026-11-13", 2000u), farthest)

        assertEquals(BestWorkout(farthest, isBestOfAll = true), BestWorkout.of(workouts, workouts))
    }

    @Test
    fun `takes the most recent on a tie`() {
        val earlier = workoutOn("2026-11-03", 4990u)
        val later = workoutOn("2026-11-12", 4990u)
        val workouts = listOf(later, earlier)

        assertEquals(later, BestWorkout.of(workouts, workouts)?.workout)
        assertTrue(BestWorkout.of(listOf(later), workouts)?.isBestOfAll ?: false)
        assertFalse(BestWorkout.of(listOf(earlier), workouts)?.isBestOfAll ?: true)
    }

    @Test
    fun `has none without workouts`() {
        assertNull(BestWorkout.of(emptyList(), emptyList()))
    }
}
