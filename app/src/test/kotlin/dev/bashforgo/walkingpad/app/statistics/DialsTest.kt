package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Segment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.time.Instant

class DialsTest {
    private val startedAt = Instant.parse("2026-11-20T10:00:00Z")
    private val workout = workoutRow(startedAt).copy(id = 7)
    private val segments = listOf(runningMinuteSegment(4.0, 0..30))

    private fun segmentedWorkoutsWith(segments: List<Segment>) =
        SegmentedWorkouts(listOf(workout), mapOf(workout.id to segments))

    /** The dials of [workout] with [segments] at the default hourly ceilings, computed anew. */
    private val firstDials = Dials.of(
        segmentedWorkoutsWith(segments),
        HourlyCeilings.DEFAULT,
        lastDials = null,
    )

    @Test
    fun `gives each workout with segments its dial, by its id`() {
        assertEquals(
            mapOf(7L to Dial.of(SpeedProfile.of(segments), HourlyCeilings.DEFAULT)),
            firstDials.dialsByWorkoutId,
        )
    }

    @Test
    fun `gives a workout without segments no dial`() {
        val segmentedWorkouts = SegmentedWorkouts(listOf(workout), emptyMap())

        val dials = Dials.of(segmentedWorkouts, HourlyCeilings.DEFAULT, lastDials = null)

        assertEquals(emptyMap(), dials.dialsByWorkoutId)
    }

    @Test
    fun `keeps the last dial while the segments and the hourly ceilings are the same`() {
        val dials = Dials.of(
            segmentedWorkoutsWith(segments),
            HourlyCeilings.DEFAULT,
            firstDials,
        )

        assertSame(firstDials.dialsByWorkoutId[workout.id], dials.dialsByWorkoutId[workout.id])
    }

    @Test
    fun `computes the dial again when the segments changed`() {
        val longerSegments = listOf(runningMinuteSegment(4.0, 0..31))

        val dials = Dials.of(
            segmentedWorkoutsWith(longerSegments),
            HourlyCeilings.DEFAULT,
            firstDials,
        )

        assertEquals(
            Dial.of(SpeedProfile.of(longerSegments), HourlyCeilings.DEFAULT),
            dials.dialsByWorkoutId[workout.id],
        )
    }

    @Test
    fun `computes the dial again when the hourly ceilings changed`() {
        val hourlyCeilings = HourlyCeilings(meters = 5000)

        val dials =
            Dials.of(segmentedWorkoutsWith(segments), hourlyCeilings, firstDials)

        assertEquals(
            Dial.of(SpeedProfile.of(segments), hourlyCeilings),
            dials.dialsByWorkoutId[workout.id],
        )
    }
}
