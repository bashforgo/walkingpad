package dev.bashforgo.walkingpad.app.ui.statistics.summary

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.readBouts
import dev.bashforgo.walkingpad.app.history.readPausedDurations
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkout
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration
import kotlin.time.measureTimedValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan

private val logger = KotlinLogging.logger {}

/**
 * Each of [workouts] with its segments' paused durations and bouts, read from [queries] on
 * [ioDispatcher] by [readSegments] in the same step, so a workout that just ended never shows
 * without them; the open workout folded again in the collector's context at each change of its
 * row. A list equal to the last one is skipped, as a shared flow coming back replays its last
 * list before the read of a fresh one. One read at a time, the latest waiting.
 */
fun segmentedWorkoutsOf(
    workouts: Flow<List<Workout>>,
    queries: HistoryQueries,
    ioDispatcher: CoroutineDispatcher,
): Flow<SegmentedWorkouts> = workouts
    .distinctUntilChanged()
    .conflate()
    .scan<List<Workout>, SegmentRead?>(null) { lastSegmentRead, rows ->
        readSegments(queries, lastSegmentRead, rows)
    }
    .filterNotNull()
    .flowOn(ioDispatcher)
    .map(SegmentRead::toSegmentedWorkouts)

/**
 * What [readSegments] read for [workouts]: every workout's [pausedDurations] and [bouts] from its
 * stored segments, and the open workout's [openWorkoutSnapshots], none without one.
 */
private data class SegmentRead(
    val workouts: List<Workout>,
    val pausedDurations: Map<Long, Duration>,
    val bouts: Map<Long, List<Bout>>,
    val openWorkoutSnapshots: List<Snapshot>,
) {
    /** [workouts] with their segments, the open workout's folded from its snapshots. */
    fun toSegmentedWorkouts() = SegmentedWorkouts(
        workouts,
        pausedDurations,
        bouts,
        openWorkoutOf(workouts)?.let { openWorkout ->
            SegmentedWorkout.of(openWorkout, openWorkoutSnapshots)
        },
    )
}

/**
 * Reads the segments of [workouts] from [queries] in one transaction, taking from
 * [lastSegmentRead] what can't have changed: the stored ones while no ended workout's row
 * changed, as storing a workout's segments changes its row in the same transaction (it ends, a
 * synced record extends it, or its segment version is set); the open workout's snapshots while
 * its last snapshot is the same.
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
    val (segmentRead, elapsed) = measureTimedValue {
        queries.transactionWithResult {
            SegmentRead(
                workouts,
                lastStoredRead?.pausedDurations ?: readPausedDurations(queries),
                lastStoredRead?.bouts ?: readBouts(queries),
                readOpenWorkoutSnapshots(queries, lastSegmentRead, openWorkoutOf(workouts)),
            )
        }
    }
    logger.debug {
        val hasReadStoredSegments = lastStoredRead == null
        "Segments of ${workouts.size} workouts, stored ones read: $hasReadStoredSegments, " +
            "in $elapsed"
    }
    return segmentRead
}

/**
 * Reads [openWorkout]'s snapshots from [queries], or takes [lastSegmentRead]'s while it read the
 * same workout's and its last snapshot is the same; none without an open workout.
 */
private fun readOpenWorkoutSnapshots(
    queries: HistoryQueries,
    lastSegmentRead: SegmentRead?,
    openWorkout: Workout?,
): List<Snapshot> {
    if (openWorkout == null) return emptyList()
    val lastSnapshotId =
        queries.lastSnapshotIdOf(openWorkout.id).executeAsOne().lastSnapshotId
    val lastOpenWorkout = lastSegmentRead?.workouts?.let(::openWorkoutOf)
    val lastOpenWorkoutSnapshots = lastSegmentRead?.openWorkoutSnapshots.orEmpty()
    val isSameWorkout = lastOpenWorkout?.id == openWorkout.id
    val isSameLastSnapshot = lastOpenWorkoutSnapshots.lastOrNull()?.id == lastSnapshotId
    return if (isSameWorkout && isSameLastSnapshot) {
        lastOpenWorkoutSnapshots
    } else {
        queries.snapshotsOf(openWorkout.id).executeAsList()
    }
}

/** The open one of [workouts], if any. */
private fun openWorkoutOf(workouts: List<Workout>): Workout? =
    workouts.filterNot(Workout::isEnded).singleOrNull()
