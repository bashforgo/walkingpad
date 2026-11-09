@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.history

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.bashforgo.walkingpad.app.history.HistoryDatabase
import dev.bashforgo.walkingpad.app.history.HistoryQueries
import dev.bashforgo.walkingpad.app.history.Snapshot
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.treadmill.WorkoutState
import dev.bashforgo.walkingpad.app.treadmill.poll
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.rawValueOf
import dev.bashforgo.walkingpad.lib.testing.readyIdleFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.statusOf
import java.time.ZoneOffset
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

class HistoryTest {
    private val start = Instant.parse("2026-11-03T08:00:00Z")
    private val recordId = Instant.parse("2026-11-03T08:00:20Z")
    private val laterRecordId = Instant.parse("2026-11-03T08:30:00Z")
    private val zoneOffset = ZoneOffset.ofHours(1)

    /** Captured: running at 4.0 km/h in manual mode. */
    private val walking = statusOf(statusFrame)

    /** Captured: ready in manual mode with the counters at 0. */
    private val idle = statusOf(readyIdleFrame)

    private val queries = inMemoryQueries()

    @Test
    fun writesAWalkAsOneEndedWorkout() {
        startedWalk().status(idle)

        val workout = queries.workouts().executeAsList().single()
        assertEquals(60.seconds, workout.time)
        assertEquals(recordId, workout.recordId)
        assertEquals(zoneOffset, workout.zoneOffset)
        assertEquals(WorkoutSource.LIVE, workout.source)
        assertTrue(workout.isEnded)
    }

    @Test
    fun writesASnapshotWhenTheWorkoutStarts() {
        val replay = startedWalk()

        val firstSnapshot = snapshotsOfOnlyWorkout().first()
        assertEquals(1.seconds, firstSnapshot.time)
        assertEquals(replay.startedAt + 1.seconds, firstSnapshot.at)
    }

    @Test
    fun writesASnapshotEveryIntervalWhileWalking() {
        startedWalk()

        val times = snapshotsOfOnlyWorkout().map(Snapshot::time)
        assertEquals((1..51 step 10).map { seconds -> seconds.seconds }, times)
    }

    @Test
    fun writesASnapshotOnASpeedChange() {
        startedWalk().status(running(61.seconds).copy(speed = Speed(5.0)))

        assertEquals(Speed(5.0), snapshotsOfOnlyWorkout().last().speed)
    }

    @Test
    fun writesSnapshotsWhilePaused() {
        val replay = startedWalk()
        repeat(30) { replay.status(stopped(60.seconds)) }

        val pausedSnapshots = snapshotsOfOnlyWorkout().filter { snapshot ->
            snapshot.beltState == BeltState.READY
        }
        val spacings = pausedSnapshots.zipWithNext { snapshot, next -> next.at - snapshot.at }
        assertEquals(listOf(SNAPSHOT_INTERVAL, SNAPSHOT_INTERVAL), spacings)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun writesSnapshotsWhilePausedThroughTheStateFlow() = runTest {
        val replay = startedWalk()
        val states = MutableStateFlow(replay.treadmillState)
        val statuses = MutableSharedFlow<Status>(extraBufferCapacity = 1)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            treadmillStateChanges(states, statuses).collect { change ->
                writeHistory(queries, change.previous, change.current, replay.at, zoneOffset)
            }
        }

        repeat(30) {
            replay.at += 1.seconds
            val status = stopped(60.seconds)
            states.update { treadmillState -> treadmillState.after(status, replay.at) }
            statuses.emit(status)
        }

        val pausedSnapshots = snapshotsOfOnlyWorkout().filter { snapshot ->
            snapshot.beltState == BeltState.READY
        }
        val spacings = pausedSnapshots.zipWithNext { snapshot, next -> next.at - snapshot.at }
        assertEquals(listOf(SNAPSHOT_INTERVAL, SNAPSHOT_INTERVAL), spacings)
    }

    @Test
    fun writesNoSnapshotOutsideAWorkoutWhileNothingChanges() {
        Replay().status(idle).status(idle).status(idle, after = 1.minutes)

        assertEquals(1, queries.lastSnapshot().executeAsList().size)
        assertEquals(null, queries.lastSnapshot().executeAsOne().workoutId)
    }

    @Test
    fun takesTheCountdownsStepsInTheFirstRunFrame() {
        Replay()
            .status(idle)
            .countdown(idle.copy(numberOfSteps = 0u))
            .status(running(1.seconds).copy(numberOfSteps = 9007u))

        val firstSnapshot = snapshotsOfOnlyWorkout().first()
        assertEquals(0u, firstSnapshot.numberOfSteps)
    }

    @Test
    fun keepsTheHeldWorkoutWhileUnconfirmed() {
        startedWalk()
            .linkChange()
            .status(running(10.minutes), after = 30.minutes)

        assertEquals(60.seconds, queries.workouts().executeAsOne().time)
    }

    @Test
    fun movesTheNewWalksSnapshotsOnASplit() {
        val replay = startedWalk()
            .linkChange()
            .status(running(10.minutes), after = 30.minutes)
            .poll(laterRecordId)

        val (ended, workout) = queries.workouts().executeAsList()
        assertTrue(ended.isEnded)
        assertEquals(60.seconds, ended.time)
        assertFalse(workout.isEnded)
        assertEquals(replay.at - 10.minutes, workout.startedAt)
        val movedSnapshot = queries.snapshotsOf(workout.id).executeAsOne()
        assertEquals(10.minutes, movedSnapshot.time)
    }

    @Test
    fun restoresTheOpenWorkoutAsUnconfirmed() {
        val replay = startedWalk()

        val workoutState = assertIs<WorkoutState.Unconfirmed>(restoredWorkoutState(queries))
        val restored = workoutState.workout
        val workout = replay.workout()
        assertEquals(workout.startedAt, restored.startedAt)
        assertEquals(workout.time, restored.time)
        assertEquals(workout.recordId, restored.recordId)
    }

    @Test
    fun continuesTheOpenWorkoutAfterARestart() {
        startedWalk()
        val restarted = TreadmillState(workoutState = restoredWorkoutState(queries))

        Replay(restarted, at = start + 2.minutes)
            .status(running(70.seconds))
            .poll(recordId)
            .status(running(71.seconds))

        val workout = queries.workouts().executeAsOne()
        assertEquals(71.seconds, workout.time)
        assertFalse(workout.isEnded)
    }

    @Test
    fun writesASnapshotWhenThePhonesClockWentBack() {
        val snapshot = startedWalk().let { snapshotsOfOnlyWorkout().last() }

        val shouldWrite = shouldWriteSnapshot(
            snapshot,
            running(snapshot.time).copy(speed = snapshot.speed),
            snapshot.workoutId,
            snapshot.at - 1.minutes,
        )

        assertTrue(shouldWrite)
    }

    /** From idle, through the countdown, 60 s walked, record ID polled once walking. */
    private fun startedWalk(): Replay = Replay()
        .status(idle)
        .countdown(idle)
        .status(running(Duration.ZERO).copy(speed = Speed(0.0)))
        .walk(to = 1.seconds)
        .poll(recordId)
        .walk(to = 60.seconds)

    private fun snapshotsOfOnlyWorkout(): List<Snapshot> =
        queries.snapshotsOf(queries.workouts().executeAsOne().id).executeAsList()

    /** Walking at about 3.6 km/h and a step every half second, [time] in. */
    private fun running(time: Duration): Status = walking.copy(
        speed = Speed(3.6),
        time = time,
        distance = Distance(time.inWholeSeconds.toUInt()),
        numberOfSteps = (2 * time.inWholeSeconds).toUInt(),
    )

    private fun stopped(time: Duration): Status =
        running(time).copy(beltState = BeltState.READY, speed = Speed(0.0))

    /** Every change through TreadmillState and into the history, as Treadmill does. */
    private inner class Replay(
        var treadmillState: TreadmillState = TreadmillState(),
        var at: Instant = start,
    ) {
        val startedAt: Instant get() = workout().startedAt

        fun status(status: Status, after: Duration = 1.seconds) =
            step(after) { treadmillState -> treadmillState.after(status, at) }

        fun countdown(counters: Status): Replay = COUNTDOWN.fold(this) { replay, beltState ->
            replay.status(counters.copy(beltState = beltState, speed = Speed(0.0)))
        }

        /** A status a second up to [to]. */
        fun walk(to: Duration): Replay {
            val from = treadmillState.status?.time ?: Duration.ZERO
            return generateSequence(from + 1.seconds) { time -> time + 1.seconds }
                .takeWhile { time -> time <= to }
                .fold(this) { replay, time -> replay.status(running(time)) }
        }

        fun poll(recordId: Instant) = step(Duration.ZERO) { state ->
            val value = rawValueOf(Property.RECORD_ID, recordId.epochSeconds.toUInt())
            state.after(propertyValuesOf(Property.RECORD_ID to value))
        }

        fun linkChange() = step(Duration.ZERO, TreadmillState::afterLinkChange)

        fun workout(): Workout = assertIs<Workout>(treadmillState.workoutState.workout)

        private fun step(after: Duration, transform: (TreadmillState) -> TreadmillState): Replay {
            at += after
            val previous = treadmillState
            treadmillState = transform(treadmillState)
            writeHistory(queries, previous, treadmillState, at, zoneOffset)
            return this
        }
    }
}

private fun inMemoryQueries(): HistoryQueries {
    val properties = Properties().apply { setProperty("foreign_keys", "true") }
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, properties)
    HistoryDatabase.Schema.create(driver)
    return historyDatabase(driver).historyQueries
}

private val COUNTDOWN = listOf(
    BeltState.COUNTDOWN_3,
    BeltState.COUNTDOWN_2,
    BeltState.COUNTDOWN_1,
    BeltState.COUNTDOWN_0,
)
