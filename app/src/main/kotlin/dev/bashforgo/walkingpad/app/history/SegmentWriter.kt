package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * The segment version: the version of the segment fold ([segmentsOf]) the stored segments come
 * from, stored with them as each workout's `segmentVersion`. A change to the fold raises it, so
 * [rewriteOutdatedSegments] stores every workout's segments again at the next start.
 */
const val SEGMENT_VERSION = 1L

private val logger = KotlinLogging.logger {}

/**
 * Stores again the segments of every ended workout whose segments are outdated, each in a
 * transaction of its own, so a kill midway keeps the ones done: after migration 4, every workout
 * stored before it; after a change to the fold, every workout. Then, if it stored any, takes the
 * [historyRevision] to the next ended workouts' generation once for them all, not once per
 * workout, which after a change to the fold would have the readers read everything again
 * thousands of times.
 */
fun rewriteOutdatedSegments(
    queries: HistoryQueries,
    historyRevision: MutableStateFlow<HistoryRevision>,
) {
    val workoutIds = queries.workoutIdsWithOutdatedSegments(SEGMENT_VERSION).executeAsList()
    if (workoutIds.isEmpty()) return
    workoutIds.forEach { workoutId -> writeSegments(queries, workoutId) }
    historyRevision.update(HistoryRevision::afterEndedWorkoutChanged)
    logger.info { "Segments stored for ${workoutIds.size} workouts" }
}

/**
 * Stores the ended workout [workoutId]'s segments, folded from its snapshots, in place of its old
 * ones, and sets its `segmentVersion` to [SEGMENT_VERSION]. A workout without snapshots, as a
 * record workout is, gets none. Runs in one transaction, its caller's if it has one, so storing
 * again is safe.
 */
fun writeSegments(queries: HistoryQueries, workoutId: Long) = queries.transaction {
    val workout = queries.workoutWithId(workoutId).executeAsOne()
    val snapshots = queries.snapshotsOf(workoutId).executeAsList()
    val segments = segmentsOf(workout, snapshots)
    queries.deleteSegments(workoutId)
    segments.forEachIndexed { position, segment ->
        insertSegment(queries, workoutId, position, segment)
    }
    queries.setSegmentVersion(SEGMENT_VERSION, workoutId)
}

private fun insertSegment(
    queries: HistoryQueries,
    workoutId: Long,
    position: Int,
    segment: Segment,
) {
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
