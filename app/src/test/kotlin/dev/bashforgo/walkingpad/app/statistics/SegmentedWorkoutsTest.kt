package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.counters
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SegmentedWorkoutsTest {
    private val startedAt = Instant.parse("2026-11-20T10:00:00Z")
    private val endedWorkout = workoutRow(startedAt).copy(id = 1)
    private val openWorkout = workoutRow(startedAt + 1.minutes).copy(id = 2, isEnded = false)
    private val storedCounters = counters(seconds = 600, meters = 600, numberOfSteps = 1000)
    private val storedBout = Bout(
        startedAt,
        startedAt + 10.minutes,
        storedCounters,
        durationAtStart = Duration.ZERO,
    )
    private val runningCounters = counters(seconds = 600, meters = 500, numberOfSteps = 900)

    /** Stored segments: 10 min at 4 km/h, then a 3 min pause. */
    private val storedSegments = listOf(
        Segment(SegmentKind.RUNNING, Speed(4.0), startedAt, startedAt + 10.minutes, storedCounters),
        Segment(
            SegmentKind.PAUSE,
            speed = null,
            startedAt + 10.minutes,
            startedAt + 13.minutes,
            counters(seconds = 0, meters = 0, numberOfSteps = 0),
        ),
    )

    /** The open workout's segments: 10 min at 3 km/h, then a 2 min pause. */
    private val openSegments = listOf(
        Segment(
            SegmentKind.RUNNING,
            Speed(3.0),
            openWorkout.startedAt,
            openWorkout.startedAt + 10.minutes,
            runningCounters,
        ),
        Segment(
            SegmentKind.PAUSE,
            speed = null,
            openWorkout.startedAt + 10.minutes,
            openWorkout.startedAt + 12.minutes,
            counters(seconds = 0, meters = 0, numberOfSteps = 0),
        ),
    )

    /** The stored ones hold old values for the open workout too, which its fold wins over. */
    private val segmentedWorkouts = SegmentedWorkouts(
        listOf(openWorkout, endedWorkout),
        storedSegments = mapOf(endedWorkout.id to storedSegments, openWorkout.id to storedSegments),
        openSegmentedWorkout = SegmentedWorkout(openWorkout, openSegments),
    )

    @Test
    fun `takes an ended workout's segments from its stored ones, the open one's from its fold`() {
        assertEquals(storedSegments, segmentedWorkouts.segmentedWorkoutOf(endedWorkout).segments)
        assertEquals(openSegments, segmentedWorkouts.segmentedWorkoutOf(openWorkout).segments)
    }

    @Test
    fun `takes an ended workout's paused duration and bouts from its stored segments`() {
        assertEquals(3.minutes, segmentedWorkouts.pausedDurationOf(endedWorkout))
        assertEquals(listOf(storedBout), segmentedWorkouts.boutsOf(endedWorkout))
    }

    @Test
    fun `takes the open workout's paused duration and bouts from its fold`() {
        val openBout = Bout(
            openWorkout.startedAt,
            openWorkout.startedAt + 10.minutes,
            runningCounters,
            durationAtStart = Duration.ZERO,
        )

        assertEquals(2.minutes, segmentedWorkouts.pausedDurationOf(openWorkout))
        assertEquals(listOf(openBout), segmentedWorkouts.boutsOf(openWorkout))
    }

    @Test
    fun `knows no paused duration and no bout of a record workout`() {
        val recordWorkout = workoutRow(startedAt).copy(id = 3, source = WorkoutSource.RECORD)

        assertEquals(Duration.ZERO, segmentedWorkouts.pausedDurationOf(recordWorkout))
        assertEquals(emptyList(), segmentedWorkouts.boutsOf(recordWorkout))
    }

    @Test
    fun `filters its workouts, keeping their segments`() {
        val filtered = segmentedWorkouts.filter { workout -> workout.isEnded }

        assertEquals(listOf(endedWorkout), filtered.workouts)
        assertEquals(3.minutes, filtered.pausedDurationOf(endedWorkout))
    }
}
