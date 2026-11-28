package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.treadmill.WorkoutClock
import kotlin.time.Instant

/**
 * The open workout as the history writer last stored it, kept in memory so its readers fold it
 * with no read of it again: its row's [workoutId], its stored [snapshots] in order, and its
 * [workout] as the treadmill counts it and the [workoutClock], both of the last transition. Its
 * times are cut to the millisecond, as the database stores them. Its workout is the row's after
 * each snapshot of it, and runs ahead of the row between them, as the row is updated only with a
 * snapshot. Not the row itself: other code writes the row's other columns.
 */
data class StoredOpenWorkout(
    val workoutId: Long,
    val workout: Workout,
    val snapshots: List<Snapshot>,
    val workoutClock: WorkoutClock?,
) {
    /** Returns this with [snapshot] stored after its snapshots. */
    fun withSnapshot(snapshot: Snapshot): StoredOpenWorkout = copy(snapshots = snapshots + snapshot)
}

/**
 * Reads the stored open workout from [queries] at process start, for the restore: none without
 * an open workout, and no workout clock before a transition.
 */
fun restoredStoredOpenWorkout(queries: HistoryQueries): StoredOpenWorkout? {
    val openWorkout = queries.openWorkout().executeAsOneOrNull() ?: return null
    val snapshots = queries.snapshotsOf(openWorkout.id).executeAsList()
    return StoredOpenWorkout(
        openWorkout.id,
        Workout.fromRow(openWorkout),
        snapshots,
        workoutClock = null,
    )
}

/**
 * Returns the stored open workout of the open workout's row [workoutId], with [workout] and the
 * transition's [workoutClock], and the snapshots stored before the transition's own:
 * [lastStoredOpenWorkout]'s for the row it has; for another (a new workout, a split included, or
 * none before), the row's, read from [queries] once, as a split moves snapshots in SQL. Runs in the
 * history writer's transaction.
 */
fun storedOpenWorkoutOf(
    workoutId: Long,
    workout: Workout,
    workoutClock: WorkoutClock?,
    lastStoredOpenWorkout: StoredOpenWorkout?,
    queries: HistoryQueries,
): StoredOpenWorkout {
    val snapshots = if (lastStoredOpenWorkout?.workoutId == workoutId) {
        lastStoredOpenWorkout.snapshots
    } else {
        queries.snapshotsOf(workoutId).executeAsList()
    }
    return StoredOpenWorkout(workoutId, storedWorkoutOf(workout), snapshots, workoutClock)
}

/**
 * Returns [workout] as the database stores it: its times cut to the millisecond, as its adapter
 * does.
 */
private fun storedWorkoutOf(workout: Workout): Workout = workout.copy(
    startedAt = cutToMilliseconds(workout.startedAt),
    recordId = workout.recordId?.let(::cutToMilliseconds),
    lastCountedAt = cutToMilliseconds(workout.lastCountedAt),
)

private fun cutToMilliseconds(instant: Instant): Instant =
    Instant.fromEpochMilliseconds(instant.toEpochMilliseconds())
