package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

class SegmentReaderTest {
    private val queries = inMemoryQueries()
    private val startedAt = Instant.parse("2026-11-20T10:00:00Z")

    @Test
    fun `starts a bout at its first segment and ends it at its last, though the clock went back`() {
        val workoutId =
            insertEndedWorkout(queries, workoutFixture24.copy(snapshots = emptyList()))
        val segments = listOf(
            running(Speed(4.0), startSecond = 0, endSecond = -10),
            running(Speed(3.0), startSecond = -10, endSecond = 10),
            running(Speed(4.0), startSecond = 10, endSecond = 5),
        )
        segments.forEachIndexed { position, segment ->
            insertSegment(workoutId, position, segment)
        }

        val bout = readBouts(queries).getValue(workoutId).single()

        assertEquals(startedAt..startedAt + 5.seconds, bout.startedAt..bout.endedAt)
        assertEquals(boutsOf(segments), listOf(bout))
    }

    /** A running segment at [speed] from [startSecond] to [endSecond], 10 s on its counters. */
    private fun running(speed: Speed, startSecond: Int, endSecond: Int) = Segment(
        SegmentKind.RUNNING,
        speed,
        startedAt + startSecond.seconds,
        startedAt + endSecond.seconds,
        counters(seconds = 10, meters = 10, numberOfSteps = 15),
    )

    private fun insertSegment(workoutId: Long, position: Int, segment: Segment) =
        queries.insertSegment(
            workoutId = workoutId,
            position = position.toLong(),
            kind = segment.kind,
            speed = segment.speed,
            startedAt = segment.startedAt,
            endedAt = segment.endedAt,
            duration = segment.counters.duration,
            distance = segment.counters.distance,
            numberOfSteps = segment.counters.numberOfSteps,
        )
}

/**
 * The stored segments of every workout from the phone's history, read back across workouts as
 * the fold's bouts and paused duration: a run each, named after it.
 */
@RunWith(Parameterized::class)
class WorkoutFixtureSegmentReaderTest(private val workoutFixture: WorkoutFixture) {
    private val queries = inMemoryQueries()
    private val workoutId = insertEndedWorkout(queries, workoutFixture)

    @Test
    fun `reads the bouts boutsOf makes of the segments`() {
        writeSegments(queries, workoutId)

        val bouts = readBouts(queries)[workoutId].orEmpty()

        assertEquals(boutsOf(workoutFixture.segments), bouts)
    }

    @Test
    fun `reads the pause segments' spans as the paused duration`() {
        writeSegments(queries, workoutId)
        val pauses = workoutFixture.segments.filter { segment ->
            segment.kind == SegmentKind.PAUSE
        }

        val pausedDuration = readPausedDurations(queries)[workoutId] ?: Duration.ZERO

        assertEquals(spanOf(pauses), pausedDuration)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun workoutFixtures() = WorkoutFixtureSegmentTest.workoutFixtures()
    }
}
