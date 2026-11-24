package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.treadmill.WorkoutClock
import dev.bashforgo.walkingpad.lib.model.BeltState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

class SegmentedOpenWorkoutTest {
    private val workout = Workout.fromRow(workoutFixture45.workout)
    private val snapshots = workoutFixture45.snapshots
    private val storedOpenWorkout =
        StoredOpenWorkout(workoutFixture45.workout.id, workout, snapshots, workoutClock = null)
    private val segmentedOpenWorkout =
        SegmentedOpenWorkout.of(storedOpenWorkout, lastSegmentedOpenWorkout = null)

    @Test
    fun `emits each stored open workout folded, null with none, and no null first`() = runTest {
        val defaultDispatcher = StandardTestDispatcher(testScheduler)
        val storedOpenWorkouts = flowOf(storedOpenWorkout, null, storedOpenWorkout)

        val segmentedOpenWorkouts =
            segmentedOpenWorkoutsOf(storedOpenWorkouts, defaultDispatcher).toList()

        assertEquals(
            listOf(segmentedOpenWorkout, null, segmentedOpenWorkout),
            segmentedOpenWorkouts,
        )
    }

    @Test
    fun `keeps the last segments while only the workout clock changed`() {
        val storedOpenWorkoutWithWorkoutClock =
            storedOpenWorkout.copy(workoutClock = WorkoutClock(workout.startedAt))

        val segments = SegmentedOpenWorkout
            .of(storedOpenWorkoutWithWorkoutClock, segmentedOpenWorkout)
            .segments

        assertSame(segmentedOpenWorkout.segments, segments)
    }

    @Test
    fun `folds again once a snapshot was stored`() {
        val storedOpenWorkoutWithoutLastSnapshot =
            storedOpenWorkout.copy(snapshots = snapshots.dropLast(1))
        val lastSegmentedOpenWorkout = SegmentedOpenWorkout.of(
            storedOpenWorkoutWithoutLastSnapshot,
            lastSegmentedOpenWorkout = null,
        )

        val segments = SegmentedOpenWorkout.of(storedOpenWorkout, lastSegmentedOpenWorkout).segments

        assertNotSame(lastSegmentedOpenWorkout.segments, segments)
    }

    @Test
    fun `folds again once the workout counted on`() {
        val countedOn = workout.copy(
            duration = workout.duration + 1.seconds,
            lastCountedAt = workout.lastCountedAt + 1.seconds,
        )
        val storedOpenWorkoutCountedOn = storedOpenWorkout.copy(workout = countedOn)

        val segments = SegmentedOpenWorkout
            .of(storedOpenWorkoutCountedOn, segmentedOpenWorkout)
            .segments

        assertNotSame(segmentedOpenWorkout.segments, segments)
    }
}

/** [SegmentedOpenWorkout.currentBout] on made-up stored open workouts, through a pause. */
class SegmentedOpenWorkoutCurrentBoutTest {
    private val startedAt = Instant.parse("2026-11-24T10:00:00Z")

    /** At 4.0 km/h from [startedAt]: a snapshot every 10 s from 1 s to 51 s, and one at 60 s. */
    private val runningSnapshots = ((1..51 step 10) + 60).map { atSecond ->
        snapshotAt(atSecond, BeltState.RUNNING, tenthsOfKmh = 40, seconds = atSecond)
    }

    /** Running ended by a stop: the ramp-down, ready, and ready again 10 s later. */
    private val pausedSnapshots = runningSnapshots + listOf(
        snapshotAt(61, BeltState.STOPPED, tenthsOfKmh = 8, seconds = 60),
        snapshotAt(62, BeltState.READY, tenthsOfKmh = 0, seconds = 60),
        snapshotAt(72, BeltState.READY, tenthsOfKmh = 0, seconds = 60),
    )

    /** The pause, then the countdown, the duration counter still at 60 s. */
    private val countdownSnapshots = pausedSnapshots + listOf(
        BeltState.COUNTDOWN_3,
        BeltState.COUNTDOWN_2,
        BeltState.COUNTDOWN_1,
        BeltState.COUNTDOWN_0,
    ).mapIndexed { index, beltState ->
        snapshotAt(80 + index, beltState, tenthsOfKmh = 0, seconds = 60)
    }

    /**
     * The countdown, then the workout continued: the belt running at 0 km/h, before the duration
     * counter rises.
     */
    private val continuedSnapshots =
        countdownSnapshots + snapshotAt(84, BeltState.RUNNING, tenthsOfKmh = 0, seconds = 60)

    @Test
    fun `keeps the bout that just ended while the workout is paused`() {
        val currentBout = currentBoutOf(pausedSnapshots, seconds = 60, lastCountedSecond = 60)

        assertEquals(CurrentBout(Duration.ZERO, 60.seconds, workoutClock = null), currentBout)
    }

    @Test
    fun `keeps the bout that just ended through the countdown`() {
        val currentBout = currentBoutOf(countdownSnapshots, seconds = 60, lastCountedSecond = 60)

        assertEquals(Duration.ZERO, currentBout.durationAtStart)
    }

    @Test
    fun `starts the current bout at the workout's duration once the workout continues`() {
        val currentBout = currentBoutOf(continuedSnapshots, seconds = 60, lastCountedSecond = 60)

        assertEquals(60.seconds, currentBout.durationAtStart)
    }

    @Test
    fun `keeps the bout the workout continued with once the duration counter rises`() {
        val snapshots =
            continuedSnapshots + snapshotAt(85, BeltState.RUNNING, tenthsOfKmh = 5, seconds = 61)

        val currentBout = currentBoutOf(snapshots, seconds = 61, lastCountedSecond = 85)

        assertEquals(60.seconds, currentBout.durationAtStart)
    }

    /**
     * A link drop of 69 s after running at 4.0 km/h, the counter rising 49 s and the belt at
     * 5.0 km/h after it: a gap with no speed at the end, which ended the bout.
     */
    @Test
    fun `starts the current bout at the workout's duration after a gap with no speed`() {
        val snapshots = runningSnapshots.dropLast(1) +
            snapshotAt(120, BeltState.RUNNING, tenthsOfKmh = 50, seconds = 100)

        val currentBout = currentBoutOf(snapshots, seconds = 100, lastCountedSecond = 120)

        assertEquals(100.seconds, currentBout.durationAtStart)
    }

    /** An adopted workout, 10 min in: a gap with no speed from the start, so no bout yet. */
    @Test
    fun `starts the current bout at the workout's duration with no bout yet`() {
        val snapshots = listOf(snapshotAt(600, BeltState.RUNNING, tenthsOfKmh = 40, seconds = 600))

        val currentBout = currentBoutOf(snapshots, seconds = 600, lastCountedSecond = 600)

        assertEquals(600.seconds, currentBout.durationAtStart)
    }

    /** A snapshot [atSecond] s after [startedAt], with the duration counter at [seconds] s. */
    private fun snapshotAt(atSecond: Int, beltState: BeltState, tenthsOfKmh: Int, seconds: Int) =
        snapshot(
            startedAt + atSecond.seconds,
            beltState,
            tenthsOfKmh,
            counters(seconds, meters = seconds, numberOfSteps = 2 * seconds),
        )

    /**
     * Returns the current bout of the open workout from [startedAt] with [snapshots], its duration
     * counter at [seconds] s, last counted [lastCountedSecond] s after its start.
     */
    private fun currentBoutOf(
        snapshots: List<Snapshot>,
        seconds: Int,
        lastCountedSecond: Int,
    ): CurrentBout {
        val totals = counters(seconds, meters = seconds, numberOfSteps = 2 * seconds)
        val workout = Workout(
            startedAt,
            recordId = null,
            totals.duration,
            totals.distance,
            totals.numberOfSteps,
            calories = null,
            lastCountedAt = startedAt + lastCountedSecond.seconds,
        )
        val storedOpenWorkout = StoredOpenWorkout(1, workout, snapshots, workoutClock = null)
        return SegmentedOpenWorkout.of(storedOpenWorkout, lastSegmentedOpenWorkout = null)
            .currentBout
    }
}

/** Every workout fixture folded as a stored open workout, against its fold as a stored row. */
@RunWith(Parameterized::class)
class WorkoutFixtureSegmentedOpenWorkoutTest(private val workoutFixture: WorkoutFixture) {
    @Test
    fun `folds the same segments as the stored row`() {
        val row = workoutFixture.workout
        val storedOpenWorkout = StoredOpenWorkout(
            row.id,
            Workout.fromRow(row),
            workoutFixture.snapshots,
            workoutClock = null,
        )

        val segments =
            SegmentedOpenWorkout.of(storedOpenWorkout, lastSegmentedOpenWorkout = null).segments

        assertEquals(workoutFixture.segments, segments)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun workoutFixtures() = WorkoutFixtureSegmentTest.workoutFixtures()
    }
}
