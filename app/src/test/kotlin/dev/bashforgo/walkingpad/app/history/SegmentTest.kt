package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.statistics.workoutRow
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.BeltState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

class SegmentTest {
    // Workouts from the phone's history

    /** The duration counter rose 1593 s in 1583.5 s, the belt at 2.5 km/h on both sides. */
    @Test
    fun `keeps a gap walked through at its speed`() {
        val gaps = workoutFixture24.segments.filter { segment ->
            segment.kind == SegmentKind.GAP
        }

        assertEquals(listOf(Speed(2.5)), gaps.map(Segment::speed))
        assertEquals(1593.seconds, gaps.single().counters.duration)
    }

    /** Running at 3.0 km/h, then ready; the duration counter rose 602 s in 720 s. */
    @Test
    fun `keeps a gap with a pause in it without a speed`() {
        val gap = workoutFixture27.segments.single { segment ->
            segment.kind == SegmentKind.GAP && segment.speed == null
        }

        assertEquals(602.seconds, gap.counters.duration)
    }

    @Test
    fun `joins a workout of only short segments into one at the speed held longest`() {
        val workoutFixture = workoutFixture1
        val workout = workoutFixture.workout
        val segment = Segment(
            SegmentKind.RUNNING,
            Speed(3.9),
            workout.startedAt,
            workout.lastCountedAt,
            Counters.fromWorkout(workout),
        )

        assertEquals(listOf(segment), workoutFixture.segments)
    }

    // Made-up workouts

    private val startedAt = Instant.parse("2026-11-20T10:00:00Z")

    private fun workout(lastCountedAfter: Duration, totals: Counters) = workoutRow(
        startedAt,
        duration = totals.duration,
        distance = totals.distance,
        numberOfSteps = totals.numberOfSteps,
    ).copy(lastCountedAt = startedAt + lastCountedAfter)

    private fun snapshotAfter(
        after: Duration,
        beltState: BeltState,
        speed: Speed,
        counters: Counters,
    ) = snapshotOf(startedAt + after, beltState, speed, counters)

    private fun segment(
        kind: SegmentKind,
        speed: Speed?,
        startedAfter: Duration,
        endedAfter: Duration,
        counters: Counters,
    ) = Segment(kind, speed, startedAt + startedAfter, startedAt + endedAfter, counters)

    private val fourKmh = Speed(4.0)

    /** The belt running at 4.0 km/h for 20 s from the start, a snapshot every 10 s. */
    private val first20Seconds = listOf(
        snapshotAfter(
            1.seconds,
            BeltState.RUNNING,
            fourKmh,
            counters(seconds = 1, meters = 0, numberOfSteps = 1),
        ),
        snapshotAfter(
            11.seconds,
            BeltState.RUNNING,
            fourKmh,
            counters(seconds = 11, meters = 10, numberOfSteps = 15),
        ),
        snapshotAfter(
            20.seconds,
            BeltState.RUNNING,
            fourKmh,
            counters(seconds = 20, meters = 20, numberOfSteps = 30),
        ),
    )

    /** The counters after [first20Seconds], kept while the workout is paused. */
    private val pausedCounters = counters(seconds = 20, meters = 20, numberOfSteps = 30)

    private val first20SecondsSegment = segment(
        SegmentKind.RUNNING,
        fourKmh,
        0.seconds,
        20.seconds,
        pausedCounters,
    )

    @Test
    fun `joins short segments of a start ramp into the speed they ramp to`() {
        val threeKmh = Speed(3.0)
        val snapshots = listOf(
            snapshotAfter(
                1.seconds,
                BeltState.RUNNING,
                Speed(2.0),
                counters(seconds = 1, meters = 0, numberOfSteps = 1),
            ),
            snapshotAfter(
                1800.milliseconds,
                BeltState.RUNNING,
                threeKmh,
                counters(seconds = 1, meters = 0, numberOfSteps = 2),
            ),
            snapshotAfter(
                2300.milliseconds,
                BeltState.RUNNING,
                Speed(2.9),
                counters(seconds = 2, meters = 0, numberOfSteps = 3),
            ),
            snapshotAfter(
                3.seconds,
                BeltState.RUNNING,
                threeKmh,
                counters(seconds = 2, meters = 0, numberOfSteps = 4),
            ),
            snapshotAfter(
                13.seconds,
                BeltState.RUNNING,
                threeKmh,
                counters(seconds = 13, meters = 10, numberOfSteps = 20),
            ),
            snapshotAfter(
                23.seconds,
                BeltState.RUNNING,
                threeKmh,
                counters(seconds = 23, meters = 20, numberOfSteps = 35),
            ),
        )
        val totals = counters(seconds = 30, meters = 30, numberOfSteps = 45)

        assertEquals(
            listOf(segment(SegmentKind.RUNNING, threeKmh, 0.seconds, 30.seconds, totals)),
            segmentsOf(workout(30.seconds, totals), snapshots),
        )
    }

    @Test
    fun `refuses a running segment without a speed`() {
        assertFailsWith<IllegalArgumentException> {
            segment(SegmentKind.RUNNING, speed = null, 0.seconds, 10.seconds, Counters.ZERO)
        }
    }

    @Test
    fun `refuses a pause with a speed`() {
        assertFailsWith<IllegalArgumentException> {
            segment(SegmentKind.PAUSE, fourKmh, 0.seconds, 10.seconds, Counters.ZERO)
        }
    }

    @Test
    fun `has no segments for a workout without snapshots`() {
        val totals = counters(seconds = 30, meters = 30, numberOfSteps = 45)

        assertEquals(emptyList(), segmentsOf(workout(30.seconds, totals), snapshots = emptyList()))
    }

    @Test
    fun `pauses from the last count, a stop's ramp-down and the countdown in it`() {
        val snapshots = first20Seconds + listOf(
            snapshotAfter(20500.milliseconds, BeltState.RUNNING, Speed(2.8), pausedCounters),
            snapshotAfter(21.seconds, BeltState.RUNNING, Speed(1.0), pausedCounters),
            snapshotAfter(21500.milliseconds, BeltState.READY, Speed(0.0), pausedCounters),
            snapshotAfter(31500.milliseconds, BeltState.READY, Speed(0.0), pausedCounters),
            snapshotAfter(40.seconds, BeltState.COUNTDOWN_3, Speed(0.0), pausedCounters),
            snapshotAfter(43.seconds, BeltState.RUNNING, Speed(0.0), pausedCounters),
            snapshotAfter(
                44.seconds,
                BeltState.RUNNING,
                Speed(2.0),
                counters(seconds = 21, meters = 20, numberOfSteps = 31),
            ),
            snapshotAfter(
                45.seconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 22, meters = 20, numberOfSteps = 32),
            ),
            snapshotAfter(
                55.seconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 32, meters = 30, numberOfSteps = 47),
            ),
        )
        val totals = counters(seconds = 37, meters = 40, numberOfSteps = 55)

        assertEquals(
            listOf(
                first20SecondsSegment,
                segment(SegmentKind.PAUSE, speed = null, 20.seconds, 43.seconds, Counters.ZERO),
                segment(
                    SegmentKind.RUNNING,
                    fourKmh,
                    43.seconds,
                    60.seconds,
                    counters(seconds = 17, meters = 20, numberOfSteps = 25),
                ),
            ),
            segmentsOf(workout(60.seconds, totals), snapshots),
        )
    }

    /** The belt ran at 0 km/h for 3 s after the countdown, before the counter rose again. */
    @Test
    fun `pauses until the duration counter rises again, the belt at 0 kmh in it`() {
        val snapshots = first20Seconds + listOf(
            snapshotAfter(21.seconds, BeltState.READY, Speed(0.0), pausedCounters),
            snapshotAfter(40.seconds, BeltState.COUNTDOWN_3, Speed(0.0), pausedCounters),
            snapshotAfter(43.seconds, BeltState.RUNNING, Speed(0.0), pausedCounters),
            snapshotAfter(46.seconds, BeltState.RUNNING, Speed(0.0), pausedCounters),
            snapshotAfter(
                47.seconds,
                BeltState.RUNNING,
                Speed(2.0),
                counters(seconds = 21, meters = 20, numberOfSteps = 31),
            ),
            snapshotAfter(
                48.seconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 22, meters = 20, numberOfSteps = 32),
            ),
            snapshotAfter(
                58.seconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 32, meters = 30, numberOfSteps = 47),
            ),
        )
        val totals = counters(seconds = 37, meters = 40, numberOfSteps = 55)

        assertEquals(
            listOf(
                first20SecondsSegment,
                segment(SegmentKind.PAUSE, speed = null, 20.seconds, 46.seconds, Counters.ZERO),
                segment(
                    SegmentKind.RUNNING,
                    fourKmh,
                    46.seconds,
                    63.seconds,
                    counters(seconds = 17, meters = 20, numberOfSteps = 25),
                ),
            ),
            segmentsOf(workout(63.seconds, totals), snapshots),
        )
    }

    /** The pause ends where the duration counter rose again, after the last ready snapshot. */
    @Test
    fun `takes snapshots over 15 s apart with no rise between them as a pause`() {
        val snapshots = first20Seconds + listOf(
            snapshotAfter(21.seconds, BeltState.READY, Speed(0.0), pausedCounters),
            snapshotAfter(80.seconds, BeltState.READY, Speed(0.0), pausedCounters),
            snapshotAfter(
                81.seconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 21, meters = 20, numberOfSteps = 31),
            ),
            snapshotAfter(
                91.seconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 31, meters = 30, numberOfSteps = 46),
            ),
        )
        val totals = counters(seconds = 39, meters = 40, numberOfSteps = 60)

        assertEquals(
            listOf(
                first20SecondsSegment,
                segment(SegmentKind.PAUSE, speed = null, 20.seconds, 80.seconds, Counters.ZERO),
                segment(
                    SegmentKind.RUNNING,
                    fourKmh,
                    80.seconds,
                    100.seconds,
                    counters(seconds = 19, meters = 20, numberOfSteps = 30),
                ),
            ),
            segmentsOf(workout(100.seconds, totals), snapshots),
        )
    }

    @Test
    fun `ends a row a synced record extended past its snapshots in a gap with no speed`() {
        val totals = counters(seconds = 300, meters = 330, numberOfSteps = 450)

        assertEquals(
            listOf(
                first20SecondsSegment,
                segment(
                    SegmentKind.GAP,
                    speed = null,
                    20.seconds,
                    620.seconds,
                    counters(seconds = 280, meters = 310, numberOfSteps = 420),
                ),
            ),
            segmentsOf(workout(620.seconds, totals), first20Seconds),
        )
    }

    /**
     * Paused from 20 s, seen live until 41 s; a synced record then added 20 s, moving the last
     * count from 20 s to 40 s, before the snapshot at 41 s.
     */
    @Test
    fun `leaves out the snapshots past the end of a row a synced record extended`() {
        val snapshots = first20Seconds + listOf(
            snapshotAfter(21.seconds, BeltState.READY, Speed(0.0), pausedCounters),
            snapshotAfter(31.seconds, BeltState.READY, Speed(0.0), pausedCounters),
            snapshotAfter(41.seconds, BeltState.READY, Speed(0.0), pausedCounters),
        )
        val totals = counters(seconds = 40, meters = 40, numberOfSteps = 60)

        assertEquals(
            listOf(
                first20SecondsSegment,
                segment(SegmentKind.PAUSE, speed = null, 20.seconds, 31.seconds, Counters.ZERO),
                segment(
                    SegmentKind.GAP,
                    speed = null,
                    31.seconds,
                    40.seconds,
                    counters(seconds = 20, meters = 20, numberOfSteps = 30),
                ),
            ),
            segmentsOf(workout(40.seconds, totals), snapshots),
        )
    }

    /** All its snapshots, the belt at 2.9 km/h, then at 2.0 km/h, already at its totals. */
    @Test
    fun `takes the speed of the first snapshot at the totals where none comes before them`() {
        val totals = counters(seconds = 1, meters = 0, numberOfSteps = 1)
        val snapshots = listOf(
            snapshotAfter(500.milliseconds, BeltState.RUNNING, Speed(2.9), totals),
            snapshotAfter(1.seconds, BeltState.RUNNING, Speed(2.0), totals),
        )

        assertEquals(
            listOf(segment(SegmentKind.RUNNING, Speed(2.9), 0.seconds, 1.seconds, totals)),
            segmentsOf(workout(1.seconds, totals), snapshots),
        )
    }

    /** The phone's clock went back 1 h after the snapshot at 20 s, before the last count. */
    @Test
    fun `keeps the snapshots before the phone's clock went back ahead of the last count`() {
        val totals = counters(seconds = 25, meters = 20, numberOfSteps = 37)
        val snapshots = first20Seconds +
            snapshotAfter(25.seconds - 1.hours, BeltState.READY, Speed(0.0), totals)

        assertEquals(
            listOf(segment(SegmentKind.RUNNING, fourKmh, 0.seconds, 25.seconds - 1.hours, totals)),
            segmentsOf(workout(25.seconds - 1.hours, totals), snapshots),
        )
    }

    /** Its first snapshot at duration 0, already a step counted. */
    @Test
    fun `starts a workout first seen at duration 0 as its first snapshot shows the belt`() {
        val snapshots = listOf(
            snapshotAfter(
                0.seconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 0, meters = 0, numberOfSteps = 1),
            ),
            snapshotAfter(
                10.seconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 10, meters = 10, numberOfSteps = 15),
            ),
        )
        val totals = counters(seconds = 20, meters = 20, numberOfSteps = 30)

        assertEquals(
            listOf(segment(SegmentKind.RUNNING, fourKmh, 0.seconds, 20.seconds, totals)),
            segmentsOf(workout(20.seconds, totals), snapshots),
        )
    }

    /** The belt at 4.0 km/h before a link drop, at 3.0 km/h after it. */
    @Test
    fun `keeps a gap walked through at two speeds without a speed`() {
        val threeKmh = Speed(3.0)
        val snapshots = first20Seconds + listOf(
            snapshotAfter(
                80.seconds,
                BeltState.RUNNING,
                threeKmh,
                counters(seconds = 80, meters = 80, numberOfSteps = 120),
            ),
            snapshotAfter(
                90.seconds,
                BeltState.RUNNING,
                threeKmh,
                counters(seconds = 90, meters = 90, numberOfSteps = 135),
            ),
        )
        val totals = counters(seconds = 100, meters = 100, numberOfSteps = 150)

        assertEquals(
            listOf(
                first20SecondsSegment,
                segment(
                    SegmentKind.GAP,
                    speed = null,
                    20.seconds,
                    80.seconds,
                    counters(seconds = 60, meters = 60, numberOfSteps = 90),
                ),
                segment(
                    SegmentKind.RUNNING,
                    threeKmh,
                    80.seconds,
                    100.seconds,
                    counters(seconds = 20, meters = 20, numberOfSteps = 30),
                ),
            ),
            segmentsOf(workout(100.seconds, totals), snapshots),
        )
    }

    /** The duration counter rose 60 s in 60.5 s, within its 1 s resolution. */
    @Test
    fun `keeps a gap walked through at its speed when the counter rose a second short`() {
        val snapshots = first20Seconds + listOf(
            snapshotAfter(
                80500.milliseconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 80, meters = 80, numberOfSteps = 120),
            ),
            snapshotAfter(
                90500.milliseconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 90, meters = 90, numberOfSteps = 135),
            ),
        )
        val totals = counters(seconds = 100, meters = 100, numberOfSteps = 150)

        assertEquals(
            listOf(
                first20SecondsSegment,
                segment(
                    SegmentKind.GAP,
                    fourKmh,
                    20.seconds,
                    80500.milliseconds,
                    counters(seconds = 60, meters = 60, numberOfSteps = 90),
                ),
                segment(
                    SegmentKind.RUNNING,
                    fourKmh,
                    80500.milliseconds,
                    100500.milliseconds,
                    counters(seconds = 20, meters = 20, numberOfSteps = 30),
                ),
            ),
            segmentsOf(workout(100500.milliseconds, totals), snapshots),
        )
    }

    /** The belt ran at 0 km/h for 2 s after the countdown, then at 2.0 km/h for 1 s. */
    @Test
    fun `joins short segments between a pause and the end into one at the speed above zero`() {
        val snapshots = first20Seconds + listOf(
            snapshotAfter(21.seconds, BeltState.READY, Speed(0.0), pausedCounters),
            snapshotAfter(30.seconds, BeltState.COUNTDOWN_3, Speed(0.0), pausedCounters),
            snapshotAfter(33.seconds, BeltState.RUNNING, Speed(0.0), pausedCounters),
            snapshotAfter(
                35.seconds,
                BeltState.RUNNING,
                Speed(2.0),
                counters(seconds = 21, meters = 20, numberOfSteps = 31),
            ),
        )
        val totals = counters(seconds = 22, meters = 20, numberOfSteps = 32)

        assertEquals(
            listOf(
                first20SecondsSegment,
                segment(SegmentKind.PAUSE, speed = null, 20.seconds, 33.seconds, Counters.ZERO),
                segment(
                    SegmentKind.RUNNING,
                    Speed(2.0),
                    33.seconds,
                    36.seconds,
                    counters(seconds = 2, meters = 0, numberOfSteps = 2),
                ),
            ),
            segmentsOf(workout(36.seconds, totals), snapshots),
        )
    }

    /** An adopted workout, first seen 300 s in. */
    @Test
    fun `starts an adopted workout with a gap with no speed`() {
        val snapshots = listOf(
            snapshotAfter(
                300.seconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 300, meters = 330, numberOfSteps = 450),
            ),
            snapshotAfter(
                310.seconds,
                BeltState.RUNNING,
                fourKmh,
                counters(seconds = 310, meters = 340, numberOfSteps = 465),
            ),
        )
        val totals = counters(seconds = 320, meters = 350, numberOfSteps = 480)

        assertEquals(
            listOf(
                segment(
                    SegmentKind.GAP,
                    speed = null,
                    0.seconds,
                    300.seconds,
                    counters(seconds = 300, meters = 330, numberOfSteps = 450),
                ),
                segment(
                    SegmentKind.RUNNING,
                    fourKmh,
                    300.seconds,
                    320.seconds,
                    counters(seconds = 20, meters = 20, numberOfSteps = 30),
                ),
            ),
            segmentsOf(workout(320.seconds, totals), snapshots),
        )
    }

    /**
     * The phone's clock went back 1 h after 20 s at 4.0 km/h, then the belt ran at 3.0 km/h. The
     * 10 s across the jump stay at 4.0 km/h, the speed the snapshot before them showed.
     */
    @Test
    fun `keeps the snapshots before the phone's clock went back`() {
        val threeKmh = Speed(3.0)
        val jump = 1.hours
        val snapshots = first20Seconds + listOf(
            snapshotAfter(
                30.seconds - jump,
                BeltState.RUNNING,
                threeKmh,
                counters(seconds = 30, meters = 30, numberOfSteps = 45),
            ),
            snapshotAfter(
                40.seconds - jump,
                BeltState.RUNNING,
                threeKmh,
                counters(seconds = 40, meters = 40, numberOfSteps = 60),
            ),
        )
        val totals = counters(seconds = 50, meters = 50, numberOfSteps = 75)

        assertEquals(
            listOf(
                segment(
                    SegmentKind.RUNNING,
                    fourKmh,
                    0.seconds,
                    30.seconds - jump,
                    counters(seconds = 30, meters = 30, numberOfSteps = 45),
                ),
                segment(
                    SegmentKind.RUNNING,
                    threeKmh,
                    30.seconds - jump,
                    50.seconds - jump,
                    counters(seconds = 20, meters = 20, numberOfSteps = 30),
                ),
            ),
            segmentsOf(workout(50.seconds - jump, totals), snapshots),
        )
    }
}

/** The checks every workout from the phone's history gets, a run each, named after it. */
@RunWith(Parameterized::class)
class WorkoutFixtureSegmentTest(workoutFixture: WorkoutFixture) {
    private val workout = workoutFixture.workout
    private val segments = workoutFixture.segments

    @Test
    fun `adds up to the workout's totals`() {
        val counters = segments.map(Segment::counters).reduce(Counters::plus)

        assertEquals(Counters.fromWorkout(workout), counters)
    }

    @Test
    fun `runs from the workout's start to its last count, each segment where the last ended`() {
        assertEquals(workout.startedAt, segments.first().startedAt)
        assertEquals(workout.lastCountedAt, segments.last().endedAt)
        segments.zipWithNext { segment, next -> assertEquals(segment.endedAt, next.startedAt) }
    }

    @Test
    fun `counts no duration in a pause`() {
        val pauses = segments.filter { segment -> segment.kind == SegmentKind.PAUSE }

        assertTrue(pauses.all { pause -> pause.counters.duration == Duration.ZERO }, "$pauses")
    }

    /**
     * The pauses and the gaps with no speed take the workout's paused duration, give or take the
     * duration counter running ~0.5 % fast and counting whole seconds; idle statuses and the
     * cooldown after the last count (over 25 min in workouts 24, 40 and 45) would be far more.
     */
    @Test
    fun `leaves idle statuses and the cooldown out of the pauses`() {
        val segmentsWithoutSpeed = segments.filter { segment -> segment.speed == null }
        val segmentsPausedDuration = segmentsWithoutSpeed.fold(Duration.ZERO) { sum, segment ->
            sum + segment.span - segment.counters.duration
        }
        val workoutPausedDuration = workout.lastCountedAt - workout.startedAt - workout.duration

        /** The duration counter's ~0.5 % fast, with some to spare. */
        val tolerance = workout.duration * 0.006

        assertTrue(
            (segmentsPausedDuration - workoutPausedDuration).absoluteValue <=
                maxOf(tolerance, 1.seconds),
            "$segmentsPausedDuration, against $workoutPausedDuration",
        )
    }

    @Test
    fun `keeps a short segment only with no running segment beside it`() {
        val isRunning = { segment: Segment? -> segment?.kind == SegmentKind.RUNNING }
        val shortIndexesBesideRunning = segments.indices.filter { index ->
            val segmentsBeside =
                listOf(segments.getOrNull(index - 1), segments.getOrNull(index + 1))
            segments[index].isShort && segmentsBeside.any(isRunning)
        }

        assertEquals(emptyList(), shortIndexesBesideRunning)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun workoutFixtures() = listOf(
            workoutFixture1,
            workoutFixture6,
            workoutFixture24,
            workoutFixture27,
            workoutFixture40,
            workoutFixture45,
        )
    }
}
