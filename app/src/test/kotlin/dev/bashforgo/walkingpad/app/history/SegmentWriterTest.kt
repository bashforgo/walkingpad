package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.Segment as SegmentRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.MutableStateFlow

class SegmentWriterTest {
    private val queries = inMemoryQueries()

    private val restoredRevision = HistoryRevision.Restored.of(storedOpenWorkout = null)

    private val historyRevision = MutableStateFlow<HistoryRevision>(restoredRevision)

    @Test
    fun `stores a workout's segments as the fold makes them`() {
        val workoutId = insertEndedWorkout(queries, workoutFixture24)

        writeSegments(queries, workoutId)

        val expected = workoutFixture24.segments.mapIndexed { position, segment ->
            rowOf(workoutId, position, segment)
        }
        assertEquals(expected, queries.segmentsOf(workoutId).executeAsList())
        assertEquals(SEGMENT_VERSION, segmentVersionOf(workoutId))
    }

    @Test
    fun `stores a workout's segments again in place of its old ones`() {
        val workoutId = insertEndedWorkout(queries, workoutFixture24)

        writeSegments(queries, workoutId)
        writeSegments(queries, workoutId)

        assertEquals(workoutFixture24.segments.size, numberOfStoredSegmentsOf(workoutId))
    }

    @Test
    fun `stores the outdated segments of every ended workout`() {
        val workoutIds = List(2) { insertEndedWorkout(queries, workoutFixture24) }
        queries.setSegmentVersion(SEGMENT_VERSION - 1, workoutIds.last())

        rewriteOutdatedSegments(queries, historyRevision)

        workoutIds.forEach { workoutId ->
            assertEquals(workoutFixture24.segments.size, numberOfStoredSegmentsOf(workoutId))
        }
    }

    @Test
    fun `raises the ended workouts' generation once for every outdated workout stored`() {
        repeat(2) { insertEndedWorkout(queries, workoutFixture24) }

        rewriteOutdatedSegments(queries, historyRevision)

        assertEquals(restoredRevision.afterEndedWorkoutChanged(), historyRevision.value)
    }

    @Test
    fun `keeps the ended workouts' generation with no outdated segments`() {
        val workoutId = insertEndedWorkout(queries, workoutFixture24)
        writeSegments(queries, workoutId)

        rewriteOutdatedSegments(queries, historyRevision)

        assertEquals(restoredRevision, historyRevision.value)
    }

    @Test
    fun `leaves the open workout out of the outdated segments`() {
        val workoutId = insertLiveWorkout(queries, workoutFixture24)

        rewriteOutdatedSegments(queries, historyRevision)

        assertNull(segmentVersionOf(workoutId))
    }

    @Test
    fun `sets the segment version of a workout without snapshots, with no segments`() {
        val workoutFixture = workoutFixture24.copy(snapshots = emptyList())
        val workoutId = insertEndedWorkout(queries, workoutFixture)

        rewriteOutdatedSegments(queries, historyRevision)

        assertEquals(0, numberOfStoredSegmentsOf(workoutId))
        assertEquals(SEGMENT_VERSION, segmentVersionOf(workoutId))
    }

    private fun segmentVersionOf(workoutId: Long): Long? =
        queries.workoutWithId(workoutId).executeAsOne().segmentVersion

    private fun numberOfStoredSegmentsOf(workoutId: Long): Int =
        queries.segmentsOf(workoutId).executeAsList().size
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
