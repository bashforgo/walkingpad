package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.Segment as SegmentRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class SegmentWriterTest {
    private val queries = inMemoryQueries()

    @Test
    fun `stores a workout's segments as the fold makes them`() {
        val workoutId = insertEnded(workoutFixture24)

        writeSegments(queries, workoutId)

        val expected = workoutFixture24.segments.mapIndexed { position, segment ->
            rowOf(workoutId, position, segment)
        }
        assertEquals(expected, queries.segmentsOf(workoutId).executeAsList())
        assertEquals(SEGMENT_VERSION, segmentVersionOf(workoutId))
    }

    @Test
    fun `stores a workout's segments again in place of its old ones`() {
        val workoutId = insertEnded(workoutFixture24)

        writeSegments(queries, workoutId)
        writeSegments(queries, workoutId)

        assertEquals(workoutFixture24.segments.size, numberOfStoredSegmentsOf(workoutId))
    }

    @Test
    fun `stores the outdated segments of every ended workout`() {
        val workoutIds = listOf(insertEnded(workoutFixture24), insertEnded(workoutFixture24))
        queries.setSegmentVersion(SEGMENT_VERSION - 1, workoutIds.last())

        rewriteOutdatedSegments(queries)

        workoutIds.forEach { workoutId ->
            assertEquals(workoutFixture24.segments.size, numberOfStoredSegmentsOf(workoutId))
        }
    }

    @Test
    fun `leaves the open workout out of the outdated segments`() {
        val workoutId = insertLive(workoutFixture24)

        rewriteOutdatedSegments(queries)

        assertNull(segmentVersionOf(workoutId))
    }

    @Test
    fun `sets the segment version of a workout without snapshots, with no segments`() {
        val workoutId = insertEnded(workoutFixture24.copy(snapshots = emptyList()))

        rewriteOutdatedSegments(queries)

        assertEquals(0, numberOfStoredSegmentsOf(workoutId))
        assertEquals(SEGMENT_VERSION, segmentVersionOf(workoutId))
    }

    private fun segmentVersionOf(workoutId: Long): Long? =
        queries.workoutWithId(workoutId).executeAsOne().segmentVersion

    private fun numberOfStoredSegmentsOf(workoutId: Long): Int =
        queries.segmentsOf(workoutId).executeAsList().size

    /** Stores [workoutFixture] as an ended live workout; returns its row's ID. */
    private fun insertEnded(workoutFixture: WorkoutFixture): Long =
        insertLive(workoutFixture).also(queries::endWorkout)

    /** Stores [workoutFixture] as the open workout, with its snapshots; returns its row's ID. */
    private fun insertLive(workoutFixture: WorkoutFixture): Long {
        val workout = workoutFixture.workout
        val workoutId = queries.insertLiveWorkout(
            clientRecordId = Uuid.random(),
            startedAt = workout.startedAt,
            zoneOffset = workout.zoneOffset,
            lastCountedAt = workout.lastCountedAt,
            duration = workout.duration,
            distance = workout.distance,
            numberOfSteps = workout.numberOfSteps,
            calories = workout.calories,
            recordId = null,
        ).executeAsOne()
        workoutFixture.snapshots.forEach { snapshot ->
            queries.insertSnapshot(
                workoutId = workoutId,
                at = snapshot.at,
                beltState = snapshot.beltState,
                speed = snapshot.speed,
                mode = snapshot.mode,
                errorCode = snapshot.errorCode,
                duration = snapshot.duration,
                distance = snapshot.distance,
                numberOfSteps = snapshot.numberOfSteps,
                voltage = null,
                electricCurrent = null,
            )
        }
        return workoutId
    }
}

/** [segment] as its row stores it, at [position] in the workout [workoutId]. */
private fun rowOf(workoutId: Long, position: Int, segment: Segment): SegmentRow = SegmentRow(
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
