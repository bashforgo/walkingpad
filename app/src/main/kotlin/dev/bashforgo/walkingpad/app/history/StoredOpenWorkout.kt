package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.treadmill.WorkoutClock
import kotlin.time.Instant

/**
 * The open workout as the history writer last stored it, kept in memory so its readers fold it
 * with no read of it again: its row's [workoutId], its [workout] as the treadmill counts it, its
 * stored [snapshots] in order, and the [workoutClock] of the transition stored, which isn't
 * stored. Its times are cut to the millisecond, as the database stores them, so it equals what
 * the database holds. Not the row itself: other code writes the row's other columns.
 */
data class StoredOpenWorkout(
    val workoutId: Long,
    val workout: Workout,
    val snapshots: List<Snapshot>,
    val workoutClock: WorkoutClock?,
)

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
 * Returns the stored open workout after [historyWrite] has committed: none without an open
 * workout. For the row [storedOpenWorkout] has, its snapshots with the one stored, if any,
 * appended. For another (a new workout, a split included, or none before), the row's snapshots
 * read back from [queries] once, as a split moves snapshots in SQL.
 */
fun storedOpenWorkoutAfter(
    storedOpenWorkout: StoredOpenWorkout?,
    historyWrite: HistoryWrite?,
    queries: HistoryQueries,
): StoredOpenWorkout? {
    if (historyWrite == null) return null
    val workoutId = historyWrite.workoutId
    val snapshots = if (storedOpenWorkout?.workoutId == workoutId) {
        storedOpenWorkout.snapshots + listOfNotNull(historyWrite.snapshot)
    } else {
        queries.snapshotsOf(workoutId).executeAsList()
    }
    return StoredOpenWorkout(
        workoutId,
        storedWorkoutOf(historyWrite.workout),
        snapshots,
        historyWrite.workoutClock,
    )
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
