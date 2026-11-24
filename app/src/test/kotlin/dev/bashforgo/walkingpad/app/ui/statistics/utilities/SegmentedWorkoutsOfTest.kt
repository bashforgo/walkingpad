package dev.bashforgo.walkingpad.app.ui.statistics.utilities

import dev.bashforgo.walkingpad.app.history.SegmentedOpenWorkout
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.inMemoryQueries
import dev.bashforgo.walkingpad.app.history.insertLiveWorkout
import dev.bashforgo.walkingpad.app.history.restoredStoredOpenWorkout
import dev.bashforgo.walkingpad.app.history.segmentsOf
import dev.bashforgo.walkingpad.app.history.withWorkout
import dev.bashforgo.walkingpad.app.history.workoutFixture24
import dev.bashforgo.walkingpad.app.history.workoutFixture27
import dev.bashforgo.walkingpad.app.history.writeSegments
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkout
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import dev.bashforgo.walkingpad.app.treadmill.WorkoutClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SegmentedWorkoutsOfTest {
    private val queries = inMemoryQueries()

    /** The workout rows as stored, as the statistics read them. */
    private fun storedWorkouts(): List<Workout> = queries.workoutsNewestFirst().executeAsList()

    /**
     * The segmented open workout of the database's open workout, as the history publishes it
     * after the restore.
     */
    private fun restoredSegmentedOpenWorkout(): SegmentedOpenWorkout = SegmentedOpenWorkout.of(
        checkNotNull(restoredStoredOpenWorkout(queries)),
        lastSegmentedOpenWorkout = null,
    )

    /**
     * Returns [segmentedOpenWorkout] with its workout counted on by [later]: its duration and
     * last count later, its segments folded again.
     */
    private fun countedOn(
        segmentedOpenWorkout: SegmentedOpenWorkout,
        later: Duration,
    ): SegmentedOpenWorkout {
        val storedOpenWorkout = segmentedOpenWorkout.storedOpenWorkout
        val workout = storedOpenWorkout.workout
        val laterWorkout = workout.copy(
            duration = workout.duration + later,
            lastCountedAt = workout.lastCountedAt + later,
        )
        return SegmentedOpenWorkout.of(
            storedOpenWorkout.copy(workout = laterWorkout),
            segmentedOpenWorkout,
        )
    }

    /**
     * Collects `segmentedWorkoutsOf` over [workouts] and [segmentedOpenWorkouts] in the
     * background, each step eagerly, as its read is done before the next list comes.
     */
    private fun TestScope.collectSegmentedWorkouts(
        workouts: Flow<List<Workout>>,
        segmentedOpenWorkouts: Flow<SegmentedOpenWorkout?>,
    ): List<SegmentedWorkouts> {
        val collectedSegmentedWorkouts = mutableListOf<SegmentedWorkouts>()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(dispatcher) {
            segmentedWorkoutsOf(workouts, segmentedOpenWorkouts, queries, dispatcher)
                .toList(collectedSegmentedWorkouts)
        }
        return collectedSegmentedWorkouts
    }

    /** Advances time by the throttle's interval, so whatever came meanwhile is emitted. */
    private fun TestScope.awaitThrottle() {
        advanceTimeBy(1.seconds)
        runCurrent()
    }

    @Test
    fun `takes the open workout's segments from its segmented open workout`() = runTest {
        val endedWorkoutId = insertLiveWorkout(queries, workoutFixture24)
        queries.transaction {
            queries.endWorkout(endedWorkoutId)
            writeSegments(queries, endedWorkoutId)
        }
        val openWorkoutId = insertLiveWorkout(queries, workoutFixture27)
        val collectedSegmentedWorkouts = collectSegmentedWorkouts(
            MutableStateFlow(storedWorkouts()),
            MutableStateFlow(restoredSegmentedOpenWorkout()),
        )
        runCurrent()

        val segmentedWorkouts = collectedSegmentedWorkouts.single()
        val segmentsById = segmentedWorkouts.workouts.associate { workout ->
            workout.id to segmentedWorkouts.segmentedWorkoutOf(workout).segments
        }
        assertEquals(
            mapOf(
                endedWorkoutId to workoutFixture24.segments,
                openWorkoutId to workoutFixture27.segments,
            ),
            segmentsById,
        )
    }

    /** The workouts may be a second older than the segmented open workout. */
    @Test
    fun `gives the open workout's row the segmented open workout's workout`() = runTest {
        insertLiveWorkout(queries, workoutFixture24)
        val row = storedWorkouts().single()
        val laterSegmentedOpenWorkout = countedOn(restoredSegmentedOpenWorkout(), 1.seconds)
        val collectedSegmentedWorkouts = collectSegmentedWorkouts(
            MutableStateFlow(listOf(row)),
            MutableStateFlow(laterSegmentedOpenWorkout),
        )
        runCurrent()

        val segmentedWorkouts = collectedSegmentedWorkouts.single()
        val laterRow = row.withWorkout(laterSegmentedOpenWorkout.storedOpenWorkout.workout)
        assertEquals(listOf(laterRow), segmentedWorkouts.workouts)
        assertEquals(
            SegmentedWorkout(laterRow, laterSegmentedOpenWorkout.segments),
            segmentedWorkouts.segmentedWorkoutOf(laterRow),
        )
    }

    /** A shared flow coming back replays its last workouts, then reads them again, unchanged. */
    @Test
    fun `skips a list of workouts equal to the last`() = runTest {
        insertLiveWorkout(queries, workoutFixture24)
        val workouts = MutableSharedFlow<List<Workout>>(replay = 1)
        val collectedSegmentedWorkouts =
            collectSegmentedWorkouts(workouts, MutableStateFlow(restoredSegmentedOpenWorkout()))

        workouts.emit(storedWorkouts())
        runCurrent()
        assertEquals(1, collectedSegmentedWorkouts.size)
        workouts.emit(storedWorkouts())
        awaitThrottle()

        assertEquals(1, collectedSegmentedWorkouts.size)
    }

    /**
     * Only the workouts say which workout is open, so a segmented open workout left over from one
     * they show ended never counts.
     */
    @Test
    fun `takes an ended workout's stored segments over its segmented open workout`() = runTest {
        val workoutId = insertLiveWorkout(queries, workoutFixture24)
        val workouts = MutableStateFlow(storedWorkouts())
        val leftOverSegmentedOpenWorkout = countedOn(restoredSegmentedOpenWorkout(), 60.seconds)
        val collectedSegmentedWorkouts =
            collectSegmentedWorkouts(workouts, MutableStateFlow(leftOverSegmentedOpenWorkout))
        runCurrent()

        queries.transaction {
            queries.endWorkout(workoutId)
            writeSegments(queries, workoutId)
        }
        workouts.value = storedWorkouts()
        awaitThrottle()

        val segmentedWorkouts = collectedSegmentedWorkouts.last()
        val segments =
            segmentedWorkouts.segmentedWorkoutOf(segmentedWorkouts.workouts.single()).segments
        assertEquals(2, collectedSegmentedWorkouts.size)
        assertNotEquals(leftOverSegmentedOpenWorkout.segments, segments)
        assertEquals(workoutFixture24.segments, segments)
    }

    /**
     * A split ends the held workout and opens a new one in one commit; the workouts show it before
     * the history publishes the new workout's segmented open workout.
     */
    @Test
    fun `keeps the last emission while the segmented open workout is another workout's`() =
        runTest {
            val heldWorkoutId = insertLiveWorkout(queries, workoutFixture24)
            val workouts = MutableStateFlow(storedWorkouts())
            val segmentedOpenWorkouts = MutableStateFlow(restoredSegmentedOpenWorkout())
            val collectedSegmentedWorkouts =
                collectSegmentedWorkouts(workouts, segmentedOpenWorkouts)
            runCurrent()

            val numberOfSnapshotsMoved = 5
            val since = workoutFixture24.snapshots.takeLast(numberOfSnapshotsMoved).first().at
            val latestWorkoutFixture = workoutFixture24.copy(
                workout = workoutFixture24.workout.copy(startedAt = since),
                snapshots = emptyList(),
            )
            val latestWorkoutId = queries.transactionWithResult {
                queries.endWorkout(heldWorkoutId)
                insertLiveWorkout(queries, latestWorkoutFixture).also { workoutId ->
                    queries.moveSnapshots(workoutId, heldWorkoutId, since)
                    writeSegments(queries, heldWorkoutId)
                }
            }
            workouts.value = storedWorkouts()
            awaitThrottle()
            assertEquals(1, collectedSegmentedWorkouts.size)
            segmentedOpenWorkouts.value = restoredSegmentedOpenWorkout()
            awaitThrottle()

            val latestRow = queries.workoutWithId(latestWorkoutId).executeAsOne()
            val latestSnapshots = queries.snapshotsOf(latestWorkoutId).executeAsList()
            assertEquals(numberOfSnapshotsMoved, latestSnapshots.size)
            assertEquals(
                SegmentedWorkout(latestRow, segmentsOf(latestRow, latestSnapshots)),
                collectedSegmentedWorkouts.last().segmentedWorkoutOf(latestRow),
            )
            assertEquals(2, collectedSegmentedWorkouts.size)
        }

    @Test
    fun `emits nothing while the open workout has no segmented open workout yet`() = runTest {
        val workoutId = insertLiveWorkout(queries, workoutFixture24)
        val segmentedOpenWorkouts = MutableStateFlow<SegmentedOpenWorkout?>(null)
        val collectedSegmentedWorkouts =
            collectSegmentedWorkouts(MutableStateFlow(storedWorkouts()), segmentedOpenWorkouts)
        runCurrent()
        assertEquals(0, collectedSegmentedWorkouts.size)

        segmentedOpenWorkouts.value = restoredSegmentedOpenWorkout()
        runCurrent()

        assertEquals(
            workoutFixture24.segments,
            collectedSegmentedWorkouts.single().segmentsByWorkoutId[workoutId],
        )
    }

    @Test
    fun `skips a segmented open workout that changed only its workout clock`() = runTest {
        insertLiveWorkout(queries, workoutFixture24)
        val segmentedOpenWorkout = restoredSegmentedOpenWorkout()
        val segmentedOpenWorkouts = MutableStateFlow(segmentedOpenWorkout)
        val collectedSegmentedWorkouts =
            collectSegmentedWorkouts(MutableStateFlow(storedWorkouts()), segmentedOpenWorkouts)
        runCurrent()

        val storedOpenWorkout = segmentedOpenWorkout.storedOpenWorkout
        val workoutClock = WorkoutClock(zeroAt = storedOpenWorkout.workout.startedAt)
        segmentedOpenWorkouts.value = SegmentedOpenWorkout.of(
            storedOpenWorkout.copy(workoutClock = workoutClock),
            segmentedOpenWorkout,
        )
        awaitThrottle()

        assertEquals(1, collectedSegmentedWorkouts.size)
    }

    /** The segmented open workout changes about twice a second while the belt runs. */
    @Test
    fun `emits at most once a second, with the latest segmented open workout`() = runTest {
        insertLiveWorkout(queries, workoutFixture24)
        val segmentedOpenWorkout = restoredSegmentedOpenWorkout()
        val segmentedOpenWorkouts = MutableStateFlow(segmentedOpenWorkout)
        val collectedSegmentedWorkouts =
            collectSegmentedWorkouts(MutableStateFlow(storedWorkouts()), segmentedOpenWorkouts)
        runCurrent()

        val laterSegmentedOpenWorkouts = (1..2).map { numberOfSeconds ->
            countedOn(segmentedOpenWorkout, numberOfSeconds.seconds)
        }
        laterSegmentedOpenWorkouts.forEach { laterSegmentedOpenWorkout ->
            segmentedOpenWorkouts.value = laterSegmentedOpenWorkout
            runCurrent()
        }
        assertEquals(1, collectedSegmentedWorkouts.size)
        awaitThrottle()

        assertEquals(2, collectedSegmentedWorkouts.size)
        assertEquals(
            laterSegmentedOpenWorkouts.last().storedOpenWorkout.workout.duration,
            collectedSegmentedWorkouts.last().workouts.single().duration,
        )
    }
}
