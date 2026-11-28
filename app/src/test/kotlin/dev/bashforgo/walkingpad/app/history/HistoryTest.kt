@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout as WorkoutRow
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.treadmill.MAXIMUM_NUMBER_OF_POLLS_WITHOUT_RECORD_ID
import dev.bashforgo.walkingpad.app.treadmill.TreadmillInput
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.TreadmillTransition
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.treadmill.WorkoutState
import dev.bashforgo.walkingpad.app.treadmill.poll
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.rawValueOf
import dev.bashforgo.walkingpad.lib.testing.readyIdleFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.statusOf
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.test.runTest

class HistoryTest {
    private val start = Instant.parse("2026-11-03T08:00:00Z")
    private val recordId = Instant.parse("2026-11-03T08:00:20Z")
    private val laterRecordId = Instant.parse("2026-11-03T08:30:00Z")
    private val zoneOffset = ZoneOffset.ofHours(1)

    /** Captured: running at 4.0 km/h in manual mode. */
    private val capturedRunning = statusOf(statusFrame)

    /** Captured: ready in manual mode with the counters at 0. */
    private val idle = statusOf(readyIdleFrame)

    private val queries = inMemoryQueries()

    @Test
    fun `writes one ended workout`() {
        startedWorkout().status(idle)

        val workout = queries.workoutsNewestFirst().executeAsList().single()
        assertEquals(60.seconds, workout.duration)
        assertEquals(recordId, workout.recordId)
        assertEquals(zoneOffset, workout.zoneOffset)
        assertEquals(WorkoutSource.LIVE, workout.source)
        assertTrue(workout.isEnded)
    }

    @Test
    fun `stores a workout's segments as it ends`() {
        startedWorkout().status(idle)

        val workout = queries.workoutsNewestFirst().executeAsOne()
        assertEquals(SEGMENT_VERSION, workout.segmentVersion)
        val segments = queries.segmentsOf(workout.id).executeAsList()
        assertEquals(workout.lastCountedAt, segments.last().endedAt)
    }

    @Test
    fun `stores no segments for a workout still open`() {
        startedWorkout()

        val workout = queries.workoutsNewestFirst().executeAsOne()
        assertNull(workout.segmentVersion)
        assertEquals(emptyList(), queries.segmentsOf(workout.id).executeAsList())
    }

    @Test
    fun `writes a snapshot when the workout starts`() {
        val replay = startedWorkout()

        val firstSnapshot = snapshotsOfOnlyWorkout().first()
        assertEquals(1.seconds, firstSnapshot.duration)
        assertEquals(replay.startedAt + 1.seconds, firstSnapshot.at)
    }

    @Test
    fun `writes a snapshot every interval while running`() {
        startedWorkout()

        val durations = snapshotsOfOnlyWorkout().map(Snapshot::duration).drop(2)
        assertEquals((12..52 step 10).map { seconds -> seconds.seconds }, durations)
    }

    @Test
    fun `writes a snapshot at the first status after the recordId attaches`() {
        val replay = startingWorkout().poll(recordId)
        val numberOfSnapshots = snapshotsOfOnlyWorkout().size

        replay.status(running(2.seconds))

        val snapshots = snapshotsOfOnlyWorkout()
        assertEquals(numberOfSnapshots + 1, snapshots.size)
        assertEquals(2.seconds, snapshots.last().duration)
        assertEquals(recordId, onlyWorkout().recordId)
    }

    @Test
    fun `stores nothing at the poll that attaches the recordId`() {
        val replay = startingWorkout()
        val historyRevision = replay.historyRevision
        val workout = onlyWorkout()
        val numberOfSnapshots = snapshotsOfOnlyWorkout().size

        replay.poll(recordId)

        assertEquals(workout, onlyWorkout())
        assertEquals(numberOfSnapshots, snapshotsOfOnlyWorkout().size)
        assertEquals(historyRevision, replay.historyRevision)
    }

    @Test
    fun `stores the calories a poll brought with the next snapshot`() {
        val replay = startedWorkout()
        val value = rawValueOf(Property.CALORIES, 1234u)
        replay.poll(propertyValuesOf(Property.CALORIES to value), after = Duration.ZERO)
        val calories = replay.workout().calories

        replay.run(to = 62.seconds)

        assertEquals(calories, onlyWorkout().calories)
        assertNotNull(calories)
    }

    @Test
    fun `publishes the stored open workout and the history revision of every transition`() =
        runTest {
            val replay = startedWorkout().linkChange()
                .status(running(10.minutes), after = 30.minutes)
                .poll(laterRecordId)
            val storedOpenWorkout = MutableStateFlow<StoredOpenWorkout?>(null)
            val historyRevision = MutableStateFlow<HistoryRevision>(
                HistoryRevision.Restored.of(storedOpenWorkout = null),
            )

            writeTransitions(
                inMemoryQueries(),
                replay.transitions.asFlow(),
                storedOpenWorkout,
                historyRevision,
            )

            assertEquals(replay.historyRevision, historyRevision.value)
            assertEquals(replay.storedOpenWorkout, storedOpenWorkout.value)
        }

    @Test
    fun `writes a snapshot on a speed change`() {
        startedWorkout().status(running(61.seconds).copy(speed = speedOf(5.0)))

        assertEquals(Speed(5.0), snapshotsOfOnlyWorkout().last().speed)
    }

    @Test
    fun `writes snapshots while paused`() {
        val replay = startedWorkout()
        repeat(30) { replay.status(stopped(60.seconds)) }

        val pausedSnapshots = snapshotsOfOnlyWorkout().filter { snapshot ->
            snapshot.beltState == BeltState.READY
        }
        val spacings = pausedSnapshots.zipWithNext { snapshot, next -> next.at - snapshot.at }
        assertEquals(listOf(SNAPSHOT_INTERVAL, SNAPSHOT_INTERVAL), spacings)
    }

    @Test
    fun `writes a snapshot only for a status received`() {
        val replay = startedWorkout()
        val numberOfSnapshots = snapshotsOfOnlyWorkout().size

        replay.poll(recordId, after = SNAPSHOT_INTERVAL)

        assertEquals(numberOfSnapshots, snapshotsOfOnlyWorkout().size)
    }

    @Test
    fun `writes no snapshot outside a workout while nothing changes`() {
        Replay().status(idle).status(idle).status(idle, after = 1.minutes)

        assertEquals(1, queries.lastSnapshot().executeAsList().size)
        assertEquals(null, queries.lastSnapshot().executeAsOne().workoutId)
    }

    @Test
    fun `takes the countdown's steps in the first run frame`() {
        Replay()
            .status(idle)
            .countdown(idle.copy(numberOfSteps = 0u))
            .status(running(1.seconds).copy(numberOfSteps = 9007u))

        val firstSnapshot = snapshotsOfOnlyWorkout().first()
        assertEquals(0u, firstSnapshot.numberOfSteps)
    }

    @Test
    fun `keeps the held workout while unconfirmed`() {
        startedWorkout()
            .linkChange()
            .status(running(10.minutes), after = 30.minutes)

        assertEquals(60.seconds, queries.workoutsNewestFirst().executeAsOne().duration)
    }

    @Test
    fun `moves the new workout's snapshots on a split`() {
        val replay = startedWorkout()
            .linkChange()
            .status(running(10.minutes), after = 30.minutes)
            .poll(laterRecordId)

        val (workout, ended) = queries.workoutsNewestFirst().executeAsList()
        assertTrue(ended.isEnded)
        assertEquals(60.seconds, ended.duration)
        assertFalse(workout.isEnded)
        assertEquals(replay.at - 10.minutes, workout.startedAt)
        val movedSnapshot = queries.snapshotsOf(workout.id).executeAsOne()
        assertEquals(10.minutes, movedSnapshot.duration)
    }

    @Test
    fun `stores the segments of the workout a split ends`() {
        startedWorkout()
            .linkChange()
            .status(running(10.minutes), after = 30.minutes)
            .poll(laterRecordId)

        val (workout, endedWorkout) = queries.workoutsNewestFirst().executeAsList()
        assertEquals(SEGMENT_VERSION, endedWorkout.segmentVersion)
        assertEquals(
            endedWorkout.lastCountedAt,
            queries.segmentsOf(endedWorkout.id).executeAsList().last().endedAt,
        )
        assertNull(workout.segmentVersion)
    }

    /**
     * A workout held across a link drop, then one started unseen with less distance, found on the
     * counters with no recordId in [MAXIMUM_NUMBER_OF_POLLS_WITHOUT_RECORD_ID] polls: a merge
     * would leave the held one's snapshots farther than its totals.
     */
    @Test
    fun `stores an unseen workout with less distance apart from the one held`() {
        val shorter = running(10.minutes).copy(distance = TreadmillDistance(30u))
        val replay = startedWorkout()
            .linkChange()
            .status(shorter, after = 30.minutes)
        repeat(MAXIMUM_NUMBER_OF_POLLS_WITHOUT_RECORD_ID) { replay.pollWithoutRecordId() }

        replay.status(idle)

        val (newestWorkout, heldWorkout) = queries.workoutsNewestFirst().executeAsList()
        assertEquals(60.seconds, heldWorkout.duration)
        assertEquals(10.minutes, newestWorkout.duration)
        assertTrue(newestWorkout.isEnded && heldWorkout.isEnded)
    }

    @Test
    fun `restores the open workout as unconfirmed, as of its last snapshot`() {
        val replay = startedWorkout()

        val workoutState = assertIs<WorkoutState.Unconfirmed>(restoredWorkoutState(queries))
        val restored = workoutState.workout
        val workout = replay.workout()
        assertEquals(workout.startedAt, restored.startedAt)
        assertEquals(snapshotsOfOnlyWorkout().last().duration, restored.duration)
        assertEquals(workout.recordId, restored.recordId)
    }

    @Test
    fun `continues the open workout after a restart`() {
        startedWorkout()
        val restarted = TreadmillState(workoutState = restoredWorkoutState(queries))

        Replay(restarted, at = start + 2.minutes)
            .status(running(70.seconds))
            .poll(recordId)
            .status(running(71.seconds))
            .status(idle)

        val workout = onlyWorkout()
        assertEquals(71.seconds, workout.duration)
        assertTrue(workout.isEnded)
    }

    @Test
    fun `keeps the open workout's totals at its last snapshot's`() {
        startedWorkout()

        val workout = onlyWorkout()
        val lastSnapshot = snapshotsOfOnlyWorkout().last()
        assertEquals(lastSnapshot.duration, workout.duration)
        assertEquals(lastSnapshot.distance, workout.distance)
        assertEquals(lastSnapshot.numberOfSteps, workout.numberOfSteps)
    }

    @Test
    fun `writes nothing to the open workout's row during a pause`() {
        val replay = startedWorkout().status(stopped(60.seconds))
        val clientRecordVersion = onlyWorkout().clientRecordVersion

        repeat(60) { replay.status(stopped(60.seconds)) }

        assertEquals(clientRecordVersion, onlyWorkout().clientRecordVersion)
    }

    @Test
    fun `writes the final totals at a workout's end`() {
        startedWorkout().status(idle)

        val workout = onlyWorkout()
        assertEquals(60.seconds, workout.duration)
        assertTrue(snapshotsOfOnlyWorkout().last().duration < workout.duration)
    }

    @Test
    fun `gives a started workout its first open workout revision`() {
        val replay = startingWorkout()

        val openWorkoutRevision = OpenWorkoutRevision(onlyWorkout().id)
        val historyRevision =
            HistoryRevision.Restored(endedWorkoutsGeneration = 0, openWorkoutRevision)
        assertEquals(historyRevision, replay.historyRevision)
    }

    @Test
    fun `raises the open workout's generation with each snapshot of it`() {
        val replay = startedWorkout()
        val historyRevision = replay.historyRevision
        val numberOfSnapshots = snapshotsOfOnlyWorkout().size

        replay.status(running(61.seconds).copy(speed = speedOf(5.0)))

        assertEquals(numberOfSnapshots + 1, snapshotsOfOnlyWorkout().size)
        val openWorkoutRevision = checkNotNull(historyRevision.openWorkoutRevision).next()
        val nextHistoryRevision = historyRevision.copy(openWorkoutRevision = openWorkoutRevision)
        assertEquals(nextHistoryRevision, replay.historyRevision)
    }

    @Test
    fun `raises the open workout's generation with the recordId's snapshot`() {
        val replay = startingWorkout().poll(recordId)
        val historyRevision = replay.historyRevision

        replay.status(running(2.seconds))

        val openWorkoutRevision = checkNotNull(historyRevision.openWorkoutRevision).next()
        val nextHistoryRevision = historyRevision.copy(openWorkoutRevision = openWorkoutRevision)
        assertEquals(nextHistoryRevision, replay.historyRevision)
    }

    @Test
    fun `changes no revision with a status that stores no snapshot`() {
        val replay = startedWorkout()
        val historyRevision = replay.historyRevision
        val numberOfSnapshots = snapshotsOfOnlyWorkout().size

        replay.status(running(61.seconds))

        assertEquals(numberOfSnapshots, snapshotsOfOnlyWorkout().size)
        assertEquals(historyRevision, replay.historyRevision)
    }

    @Test
    fun `raises the ended workouts' generation and closes the open workout's revision at an end`() {
        val replay = startedWorkout().status(idle)

        val historyRevision =
            HistoryRevision.Restored(endedWorkoutsGeneration = 1, openWorkoutRevision = null)
        assertEquals(historyRevision, replay.historyRevision)
    }

    @Test
    fun `raises the ended workouts' generation and opens the new workout's revision on a split`() {
        val replay = startedWorkout()
            .linkChange()
            .status(running(10.minutes), after = 30.minutes)

        replay.poll(laterRecordId)

        val workout = queries.workoutsNewestFirst().executeAsList().first()
        val openWorkoutRevision = OpenWorkoutRevision(workout.id)
        val historyRevision =
            HistoryRevision.Restored(endedWorkoutsGeneration = 1, openWorkoutRevision)
        assertEquals(historyRevision, replay.historyRevision)
    }

    @Test
    fun `publishes the stored open workout with every snapshot stored`() {
        val replay = startedWorkout()

        val storedOpenWorkout = assertNotNull(replay.storedOpenWorkout)
        assertEquals(snapshotsOfOnlyWorkout(), storedOpenWorkout.snapshots)
    }

    @Test
    fun `publishes the stored open workout with the workout clock of the last transition`() {
        val replay = startedWorkout()

        val workoutClock = assertNotNull(replay.storedOpenWorkout?.workoutClock)
        assertEquals(replay.treadmillState.workoutClock, workoutClock)
    }

    @Test
    fun `publishes no stored open workout once the workout ends`() {
        val replay = startedWorkout().status(idle)

        assertNull(replay.storedOpenWorkout)
    }

    @Test
    fun `publishes the stored open workout with the new workout's moved snapshots after a split`() {
        val replay = startedWorkout()
            .linkChange()
            .status(running(10.minutes), after = 30.minutes)
            .poll(laterRecordId)

        val workout = queries.workoutsNewestFirst().executeAsList().first()
        val storedOpenWorkout = assertNotNull(replay.storedOpenWorkout)
        assertEquals(workout.id, storedOpenWorkout.workoutId)
        assertEquals(listOf(10.minutes), storedOpenWorkout.snapshots.map(Snapshot::duration))
    }

    @Test
    fun `publishes the stored open workout's times to the millisecond, as stored`() {
        val replay = Replay(at = start + 1_234_567.nanoseconds)
            .status(idle)
            .countdown(idle)
            .status(running(Duration.ZERO).copy(speed = speedOf(0.0)))
            .run(to = 5.seconds)

        val startedAt = assertNotNull(replay.storedOpenWorkout).workout.startedAt
        assertEquals(start + 6.seconds + 1.milliseconds, startedAt)
        assertNotEquals(replay.startedAt, startedAt)
    }

    @Test
    fun `writes a snapshot when the phone's clock went back`() {
        val snapshot = startedWorkout().let { snapshotsOfOnlyWorkout().last() }

        val shouldWrite = shouldWriteSnapshot(
            snapshot,
            running(snapshot.duration).copy(speed = snapshot.speed.toTreadmillSpeed()),
            snapshot.workoutId,
            snapshot.at - 1.minutes,
            hasNewRecordId = false,
        )

        assertTrue(shouldWrite)
    }

    @Test
    fun `writes a snapshot when the open workout has a recordId its row lacks`() {
        val snapshot = startedWorkout().let { snapshotsOfOnlyWorkout().last() }

        val shouldWrite = shouldWriteSnapshot(
            snapshot,
            running(snapshot.duration).copy(speed = snapshot.speed.toTreadmillSpeed()),
            snapshot.workoutId,
            snapshot.at + 1.seconds,
            hasNewRecordId = true,
        )

        assertTrue(shouldWrite)
    }

    /** From idle, through the countdown, 60 s run, recordId polled once running. */
    private fun startedWorkout(): Replay = startingWorkout()
        .poll(recordId)
        .run(to = 60.seconds)

    /** From idle, through the countdown, to the workout's first second, with no recordId yet. */
    private fun startingWorkout(): Replay = Replay()
        .status(idle)
        .countdown(idle)
        .status(running(Duration.ZERO).copy(speed = speedOf(0.0)))
        .run(to = 1.seconds)

    private fun onlyWorkout(): WorkoutRow = queries.workoutsNewestFirst().executeAsOne()

    private fun snapshotsOfOnlyWorkout(): List<Snapshot> =
        queries.snapshotsOf(onlyWorkout().id).executeAsList()

    /** Running at about 3.6 km/h and a step every half second, [duration] in. */
    private fun running(duration: Duration): Status = capturedRunning.copy(
        speed = speedOf(3.6),
        duration = duration,
        distance = TreadmillDistance(duration.inWholeSeconds.toUInt()),
        numberOfSteps = (2 * duration.inWholeSeconds).toUInt(),
    )

    private fun stopped(duration: Duration): Status =
        running(duration).copy(beltState = BeltState.READY, speed = speedOf(0.0))

    /**
     * Every change through TreadmillState and into the history, as Treadmill does, with the
     * [storedOpenWorkout] and the [historyRevision] as [writeTransitions] keeps them, the stored
     * open workout checked against the database after every write.
     */
    private inner class Replay(
        var treadmillState: TreadmillState = TreadmillState(),
        var at: Instant = start,
    ) {
        var storedOpenWorkout: StoredOpenWorkout? = restoredStoredOpenWorkout(queries)

        var historyRevision = HistoryRevision.Restored.of(storedOpenWorkout)

        /** Every transition replayed, in order. */
        val transitions = mutableListOf<TreadmillTransition>()

        val startedAt: Instant get() = workout().startedAt

        fun status(status: Status, after: Duration = 1.seconds): Replay {
            at += after
            return fold(TreadmillInput.StatusReceived(status, at))
        }

        fun countdown(counters: Status): Replay = COUNTDOWN.fold(this) { replay, beltState ->
            replay.status(counters.copy(beltState = beltState, speed = speedOf(0.0)))
        }

        /** A status a second up to [to]. */
        fun run(to: Duration): Replay {
            val from = treadmillState.status?.duration ?: Duration.ZERO
            return generateSequence(from + 1.seconds) { duration -> duration + 1.seconds }
                .takeWhile { duration -> duration <= to }
                .fold(this) { replay, duration -> replay.status(running(duration)) }
        }

        fun poll(recordId: Instant, after: Duration = Duration.ZERO): Replay {
            val value = rawValueOf(Property.RECORD_ID, recordId.epochSeconds.toUInt())
            return poll(propertyValuesOf(Property.RECORD_ID to value), after)
        }

        fun poll(propertyValues: PropertyValues, after: Duration): Replay {
            at += after
            return fold(TreadmillInput.PropertiesPolled(propertyValues))
        }

        /** A property poll with the recordId left out, as the treadmill may leave it. */
        fun pollWithoutRecordId(): Replay {
            val value = rawValueOf(Property.VOLTAGE, 159u)
            return poll(propertyValuesOf(Property.VOLTAGE to value), after = Duration.ZERO)
        }

        fun linkChange() = fold(TreadmillInput.LinkChanged)

        fun workout(): Workout = assertIs<Workout>(treadmillState.workoutState.workout)

        /**
         * Folds [input] as Treadmill does, writes the transition, and takes the stored open workout
         * and the history revision after it, as [writeTransitions] does. The stored open workout
         * must then have the open workout's row ID and snapshots, and, after a snapshot of it or
         * a start or split of another, its row's workout.
         */
        private fun fold(input: TreadmillInput): Replay {
            val previous = treadmillState
            treadmillState = previous.next(input)
            val transition = TreadmillTransition(input, previous, treadmillState)
            transitions += transition
            val lastWorkoutId = storedOpenWorkout?.workoutId
            val transitionWrite = writeHistory(queries, transition, zoneOffset, storedOpenWorkout)
            val openWorkoutWrite = transitionWrite.openWorkoutWrite
            storedOpenWorkout = openWorkoutWrite?.storedOpenWorkout
            historyRevision = historyRevision.after(transitionWrite)
            val restored = restoredStoredOpenWorkout(queries)
            assertEquals(restored?.workoutId, storedOpenWorkout?.workoutId)
            assertEquals(restored?.snapshots, storedOpenWorkout?.snapshots)
            val hasChanged = openWorkoutWrite?.hasChanged ?: false
            val isOtherWorkout = storedOpenWorkout?.workoutId != lastWorkoutId
            if (hasChanged || isOtherWorkout) {
                assertEquals(restored?.workout, storedOpenWorkout?.workout)
            }
            return this
        }
    }
}

private val COUNTDOWN = listOf(
    BeltState.COUNTDOWN_3,
    BeltState.COUNTDOWN_2,
    BeltState.COUNTDOWN_1,
    BeltState.COUNTDOWN_0,
)
