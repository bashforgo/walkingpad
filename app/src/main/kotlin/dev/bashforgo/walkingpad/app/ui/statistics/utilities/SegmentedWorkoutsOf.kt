package dev.bashforgo.walkingpad.app.ui.statistics.utilities

import dev.bashforgo.walkingpad.app.extensions.throttle
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.SegmentedOpenWorkout
import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.readStoredSegments
import dev.bashforgo.walkingpad.app.history.withWorkout
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.scan

private val logger = KotlinLogging.logger {}

/**
 * Returns each of [workouts] with its segments, at most once a second, as [workouts] come. The
 * ended ones' stored segments are read from [queries] on [ioDispatcher] by [readSegments] in the
 * same step as the workouts, so a workout that just ended never shows without them. The open
 * workout's come from [segmentedOpenWorkouts], in the collector's context, with no read, while
 * the open workout's row is the segmented open workout's; otherwise the last emission stays.
 * [workouts] equal to the last are skipped before the read, as a shared flow coming back replays
 * its last before the read of fresh ones, and so is a result equal to the last, as when only the
 * workout clock changed. One read at a time, the latest waiting.
 */
fun segmentedWorkoutsOf(
    workouts: Flow<List<Workout>>,
    segmentedOpenWorkouts: Flow<SegmentedOpenWorkout?>,
    queries: HistoryQueries,
    ioDispatcher: CoroutineDispatcher,
): Flow<SegmentedWorkouts> {
    val segmentReads = workouts
        .distinctUntilChanged()
        .conflate()
        .scan<List<Workout>, SegmentRead?>(null) { lastSegmentRead, rows ->
            readSegments(queries, lastSegmentRead, rows)
        }
        .filterNotNull()
        .flowOn(ioDispatcher)
    return combine(segmentReads, segmentedOpenWorkouts, SegmentRead::segmentedWorkoutsWith)
        .filterNotNull()
        .distinctUntilChanged()
        .throttle(1.seconds)
}

/** What [readSegments] read for [workouts]: every workout's [storedSegments]. */
private data class SegmentRead(
    val workouts: List<Workout>,
    val storedSegments: Map<Long, List<Segment>>,
) {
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
 * Reads the stored segments of [workouts] from [queries], or takes [lastSegmentRead]'s while no
 * ended workout's row changed, as storing a workout's segments changes its row in the same
 * transaction (it ends, a synced record extends it, or its segment version is set).
 */
private fun readSegments(
    queries: HistoryQueries,
    lastSegmentRead: SegmentRead?,
    workouts: List<Workout>,
): SegmentRead {
    val endedWorkouts = workouts.filter(Workout::isEnded)

    /** The last read, while it holds the stored segments of the same ended workouts. */
    val lastStoredRead = lastSegmentRead?.takeIf { segmentRead ->
        segmentRead.workouts.filter(Workout::isEnded) == endedWorkouts
    }
    if (lastStoredRead != null) return SegmentRead(workouts, lastStoredRead.storedSegments)
    val (storedSegments, elapsed) = measureTimedValue { readStoredSegments(queries) }
    logger.debug { "Stored segments of ${workouts.size} workouts read in $elapsed" }
    return SegmentRead(workouts, storedSegments)
}

/** The open one of [workouts], if any. */
private fun openWorkoutOf(workouts: List<Workout>): Workout? =
    workouts.filterNot(Workout::isEnded).singleOrNull()
