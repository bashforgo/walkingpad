package dev.bashforgo.walkingpad.app.ui.statistics.utilities

import dev.bashforgo.walkingpad.app.history.boutsOf
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.inMemoryQueries
import dev.bashforgo.walkingpad.app.history.insertLiveWorkout
import dev.bashforgo.walkingpad.app.history.insertSnapshots
import dev.bashforgo.walkingpad.app.history.workoutFixture24
import dev.bashforgo.walkingpad.app.history.workoutFixture27
import dev.bashforgo.walkingpad.app.history.writeSegments
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkout
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SegmentedWorkoutsOfTest {
    private val queries = inMemoryQueries()

    /** The workout rows as stored, as the statistics read them. */
    private fun storedWorkouts(): List<Workout> = queries.workoutsNewestFirst().executeAsList()

    /**
     * Collects `segmentedWorkoutsOf` over [workouts] in the background, each step eagerly, as its
     * read is done before the next list comes.
     */
    private fun TestScope.collectSegmentedWorkouts(
        workouts: Flow<List<Workout>>,
    ): List<SegmentedWorkouts> {
        val collectedSegmentedWorkouts = mutableListOf<SegmentedWorkouts>()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(dispatcher) {
            segmentedWorkoutsOf(workouts, queries, dispatcher).toList(collectedSegmentedWorkouts)
        }
        return collectedSegmentedWorkouts
    }

    @Test
    fun `gives each workout its segments, an ended one's stored, the open one's folded`() =
        runTest {
            val endedWorkoutId = insertLiveWorkout(queries, workoutFixture24)
            queries.transaction {
                queries.endWorkout(endedWorkoutId)
                writeSegments(queries, endedWorkoutId)
            }
            val openWorkoutId = insertLiveWorkout(queries, workoutFixture27)
            val collectedSegmentedWorkouts =
                collectSegmentedWorkouts(MutableStateFlow(storedWorkouts()))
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

    /** A shared flow coming back replays its last workouts, then reads them again, unchanged. */
    @Test
    fun `skips a list of workouts equal to the last`() = runTest {
        insertLiveWorkout(queries, workoutFixture24)
        val workouts = MutableSharedFlow<List<Workout>>(replay = 1)
        val collectedSegmentedWorkouts = collectSegmentedWorkouts(workouts)

        workouts.emit(storedWorkouts())
        runCurrent()
        assertEquals(1, collectedSegmentedWorkouts.size)
        workouts.emit(storedWorkouts())
        runCurrent()

        assertEquals(1, collectedSegmentedWorkouts.size)
    }

    @Test
    fun `reads an ended workout's stored segments in the step that shows it ended`() = runTest {
        val workoutId = insertLiveWorkout(queries, workoutFixture24)
        val workouts = MutableStateFlow(storedWorkouts())
        val collectedSegmentedWorkouts = collectSegmentedWorkouts(workouts)
        runCurrent()

        queries.transaction {
            queries.endWorkout(workoutId)
            writeSegments(queries, workoutId)
        }
        workouts.value = storedWorkouts()
        runCurrent()

        val segmentedWorkouts = collectedSegmentedWorkouts.last()
        assertEquals(2, collectedSegmentedWorkouts.size)
        assertNull(segmentedWorkouts.openSegmentedWorkout)
        assertEquals(
            boutsOf(workoutFixture24.segments),
            segmentedWorkouts.boutsOf(segmentedWorkouts.workouts.single()),
        )
    }

    /** The open workout's row changes at each status; its snapshots only now and then. */
    @Test
    fun `folds the open workout again from its snapshots once another is stored`() = runTest {
        val workoutFixtureWithoutSnapshots = workoutFixture24.copy(snapshots = emptyList())
        val workoutId = insertLiveWorkout(queries, workoutFixtureWithoutSnapshots)
        val workouts = MutableStateFlow(storedWorkouts())
        val collectedSegmentedWorkouts = collectSegmentedWorkouts(workouts)
        runCurrent()

        val workout = workoutFixture24.workout
        queries.transaction {
            insertSnapshots(queries, workoutId, workoutFixture24.snapshots)
            queries.updateWorkout(
                lastCountedAt = workout.lastCountedAt,
                duration = workout.duration,
                distance = workout.distance,
                numberOfSteps = workout.numberOfSteps,
                calories = workout.calories,
                recordId = null,
                id = workoutId,
            )
        }
        workouts.value = storedWorkouts()
        runCurrent()

        val firstOpenSegmentedWorkout = collectedSegmentedWorkouts.first().openSegmentedWorkout
        assertEquals(workoutId, firstOpenSegmentedWorkout?.workout?.id)
        assertNull(firstOpenSegmentedWorkout?.segments)
        assertEquals(
            workoutFixture24.segments,
            collectedSegmentedWorkouts.last().openSegmentedWorkout?.segments,
        )
    }

    /**
     * A split moves the held workout's last snapshots to the new open one, so its last snapshot
     * is the one the held workout had: the same id, another workout.
     */
    @Test
    fun `reads a new open workout's snapshots, though its last one was the last open one's`() =
        runTest {
            val heldWorkoutId = insertLiveWorkout(queries, workoutFixture24)
            val workouts = MutableStateFlow(storedWorkouts())
            val collectedSegmentedWorkouts = collectSegmentedWorkouts(workouts)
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
            runCurrent()

            val latestRow = queries.workoutWithId(latestWorkoutId).executeAsOne()
            val latestSnapshots = queries.snapshotsOf(latestWorkoutId).executeAsList()
            assertEquals(numberOfSnapshotsMoved, latestSnapshots.size)
            assertEquals(
                SegmentedWorkout.of(latestRow, latestSnapshots),
                collectedSegmentedWorkouts.last().openSegmentedWorkout,
            )
        }
}
