package dev.bashforgo.walkingpad.app.statistics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DialsOfTest {
    private val startedAt = Instant.parse("2026-11-20T10:00:00Z")
    private val segments = listOf(runningMinuteSegment(4.0, 0..30))

    @Test
    fun `gives each workout with segments its dial, by its id`() {
        val workout = workoutRow(startedAt).copy(id = 7)
        val segmentedWorkouts = SegmentedWorkouts(
            listOf(workout),
            storedSegments = mapOf(workout.id to segments),
            openSegmentedWorkout = null,
        )

        val dials = dialsOf(segmentedWorkouts, HourlyCeilings.DEFAULT)

        assertEquals(
            mapOf(7L to Dial.of(SpeedProfile.of(segments), HourlyCeilings.DEFAULT)),
            dials,
        )
    }

    @Test
    fun `gives a workout without segments no dial`() {
        val workout = workoutRow(startedAt).copy(id = 7)
        val segmentedWorkouts = SegmentedWorkouts(
            listOf(workout),
            storedSegments = emptyMap(),
            openSegmentedWorkout = null,
        )

        val dials = dialsOf(segmentedWorkouts, HourlyCeilings.DEFAULT)

        assertEquals(emptyMap(), dials)
    }
}
