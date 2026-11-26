package dev.bashforgo.walkingpad.app.ui.statistics.utilities

import dev.bashforgo.walkingpad.app.extensions.throttle
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.SegmentedOpenWorkout
import dev.bashforgo.walkingpad.app.history.StoredSegmentsKey
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.withWorkout
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val logger = KotlinLogging.logger {}

/**
 * Returns each of [workouts] with its segments, at most once a second, as [workouts] come. The
 * ended ones' stored segments are read by [readStoredSegments] on [ioDispatcher] in the same step
 * as the workouts, so a workout that just ended never shows without them, and again only when what
 * an ended one's stored segments come from changed ([StoredSegmentsKey]). The last segment read
 * outlives a collection of the flow returned, and it's held while nobody collects, so a collector
 * coming back reads the workouts again, but not their segments. The open workout's come from
 * [segmentedOpenWorkouts], in the collector's context, with no read, while the open workout's row
 * is the segmented open workout's; otherwise the last emission stays. [workouts]
 * equal to the last are skipped before the read, and so is a result equal to the last, as when
 * only the workout clock changed. One read at a time, the newest waiting; one collection at a
 * time, as the last segment read is shared: share the flow.
 */
fun segmentedWorkoutsOf(
    workouts: Flow<List<Workout>>,
    segmentedOpenWorkouts: Flow<SegmentedOpenWorkout?>,
    readStoredSegments: () -> Map<Long, List<Segment>>,
    ioDispatcher: CoroutineDispatcher,
): Flow<SegmentedWorkouts> {
    /** The last segment read, kept across collections. */
    val lastSegmentRead = MutableStateFlow<SegmentRead?>(null)
    val segmentReads = workouts
        .distinctUntilChanged()
        .conflate()
        .map { rows -> readSegments(readStoredSegments, lastSegmentRead.value, rows) }
        .onEach { segmentRead -> lastSegmentRead.value = segmentRead }
        .flowOn(ioDispatcher)
    return combine(segmentReads, segmentedOpenWorkouts, SegmentRead::segmentedWorkoutsWith)
        .filterNotNull()
        .distinctUntilChanged()
        .throttle(1.seconds)
}

/** What [readSegments] read for [workouts]: their [storedSegments]. */
private data class SegmentRead(
    val workouts: List<Workout>,
    val storedSegments: Map<Long, List<Segment>>,
) {
    /** What the ended ones of [workouts] have their stored segments from. */
    val storedSegmentsKeys: List<StoredSegmentsKey> =
        workouts.filter(Workout::isEnded).map(StoredSegmentsKey::fromRow)

    /**
     * Returns [workouts] with their segments, the open workout's from [segmentedOpenWorkout]
     * ([withSegmentedOpenWorkout]). Returns null while the open workout's row isn't
     * [segmentedOpenWorkout]'s: [workouts] and the stored open workout each follow the commits at
     * their own pace, and only [workouts] says which workouts exist and which is open. So a
     * segmented open workout left over from a workout [workouts] shows ended never counts.
     */
    fun segmentedWorkoutsWith(segmentedOpenWorkout: SegmentedOpenWorkout?): SegmentedWorkouts? {
        val openWorkout = openWorkoutOf(workouts)
        return when {
            openWorkout == null -> SegmentedWorkouts(workouts, storedSegments)
            segmentedOpenWorkout?.storedOpenWorkout?.workoutId != openWorkout.id -> null
            else -> withSegmentedOpenWorkout(segmentedOpenWorkout)
        }
    }

    /**
     * Returns [workouts] with their segments, the open workout's [segmentedOpenWorkout]'s: its row
     * stores the stored open workout's workout ([withWorkout]), the one its segments were folded
     * from, so its totals agree with them however old the row is. Its stored segments, if any,
     * stay where it has none.
     */
    private fun withSegmentedOpenWorkout(
        segmentedOpenWorkout: SegmentedOpenWorkout,
    ): SegmentedWorkouts {
        val storedOpenWorkout = segmentedOpenWorkout.storedOpenWorkout
        val openWorkoutId = storedOpenWorkout.workoutId
        val openSegments = segmentedOpenWorkout.segments
        val rows = workouts.map { workout ->
            if (workout.id == openWorkoutId) {
                workout.withWorkout(storedOpenWorkout.workout)
            } else {
                workout
            }
        }
        val segmentsByWorkoutId = if (openSegments.isEmpty()) {
            storedSegments
        } else {
            storedSegments + (openWorkoutId to openSegments)
        }
        return SegmentedWorkouts(rows, segmentsByWorkoutId)
    }
}

/**
 * Reads the stored segments of [workouts] with [readStoredSegments], or takes [lastSegmentRead]'s
 * while the ended workouts' [StoredSegmentsKey]s are the same: the Health Connect export's
 * bookkeeping on a row never makes them read again.
 */
private fun readSegments(
    readStoredSegments: () -> Map<Long, List<Segment>>,
    lastSegmentRead: SegmentRead?,
    workouts: List<Workout>,
): SegmentRead {
    /** [workouts] with the last segment read's stored segments, while the ended ones match. */
    val reusedSegmentRead = lastSegmentRead
        ?.let { segmentRead -> SegmentRead(workouts, segmentRead.storedSegments) }
        ?.takeIf { segmentRead ->
            segmentRead.storedSegmentsKeys == lastSegmentRead.storedSegmentsKeys
        }
    if (reusedSegmentRead != null) return reusedSegmentRead
    val (storedSegments, elapsed) = measureTimedValue(readStoredSegments)
    logger.debug { "Stored segments of ${workouts.size} workouts read in $elapsed" }
    return SegmentRead(workouts, storedSegments)
}

/** The open one of [workouts], if any. */
private fun openWorkoutOf(workouts: List<Workout>): Workout? =
    workouts.filterNot(Workout::isEnded).singleOrNull()
