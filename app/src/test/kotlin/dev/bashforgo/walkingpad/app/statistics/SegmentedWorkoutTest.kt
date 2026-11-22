package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.counters
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.history.workoutFixture6
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class SegmentedWorkoutTest {
    private val startedAt = Instant.parse("2026-11-20T10:00:00Z")
    private val workout = workoutRow(startedAt)

    private fun segment(
        kind: SegmentKind,
        speed: Speed?,
        startMinute: Int,
        endMinute: Int,
        counters: Counters = Counters.ZERO,
    ) = Segment(
        kind,
        speed,
        startedAt + startMinute.minutes,
        startedAt + endMinute.minutes,
        counters,
    )

    @Test
    fun `sums the pauses' spans, not a gap's`() {
        val segmentedWorkout = SegmentedWorkout(
            workout,
            listOf(
                segment(SegmentKind.RUNNING, Speed(3.0), 0, 10),
                segment(SegmentKind.PAUSE, speed = null, 10, 12),
                segment(SegmentKind.GAP, speed = null, 12, 20),
                segment(SegmentKind.PAUSE, speed = null, 20, 23),
            ),
        )

        assertEquals(5.minutes, segmentedWorkout.pausedDuration)
    }

    @Test
    fun `knows no paused duration and no bout without snapshots`() {
        val segmentedWorkout = SegmentedWorkout.of(workout, snapshots = emptyList())

        assertNull(segmentedWorkout.pausedDuration)
        assertNull(segmentedWorkout.bestBoutBy(Measure.Distance))
    }

    /** Workout 6 covers 740 m in its 1,069 s bout, against 710 m in its 1,281 s one. */
    @Test
    fun `picks the best bout by distance`() {
        val segmentedWorkout = SegmentedWorkout.of(
            workoutFixture6.workout,
            workoutFixture6.snapshots,
        )

        val bout = segmentedWorkout.bestBoutBy(Measure.Distance)

        assertEquals(1069.seconds, bout?.counters?.duration)
        assertEquals(740u, bout?.counters?.distance?.meters)
    }

    @Test
    fun `picks the best bout by duration`() {
        val segmentedWorkout = SegmentedWorkout.of(
            workoutFixture6.workout,
            workoutFixture6.snapshots,
        )

        val bout = segmentedWorkout.bestBoutBy(Measure.Duration)

        assertEquals(1281.seconds, bout?.counters?.duration)
        assertEquals(710u, bout?.counters?.distance?.meters)
    }

    @Test
    fun `picks the earliest of bouts that tie`() {
        val tiedCounters = counters(seconds = 600, meters = 500, numberOfSteps = 800)
        val segmentedWorkout = SegmentedWorkout(
            workout,
            listOf(
                segment(SegmentKind.RUNNING, Speed(3.0), 0, 10, tiedCounters),
                segment(SegmentKind.PAUSE, speed = null, 10, 12),
                segment(SegmentKind.RUNNING, Speed(3.0), 12, 22, tiedCounters),
            ),
        )

        val bout = segmentedWorkout.bestBoutBy(Measure.Distance)

        assertEquals(startedAt, bout?.startedAt)
    }

    @Test
    fun `has no best bout in a workout of pauses`() {
        val segments = listOf(segment(SegmentKind.PAUSE, speed = null, 0, 5))
        val segmentedWorkout = SegmentedWorkout(workout, segments)

        assertNull(segmentedWorkout.bestBoutBy(Measure.Distance))
    }
}
