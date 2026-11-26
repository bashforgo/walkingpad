package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.Workout as WorkoutRow
import dev.bashforgo.walkingpad.app.treadmill.Workout

/**
 * What an ended workout's stored segments come from, as its row shows it: the [workout] the
 * segment fold takes of the row ([segmentsOf]) and the [segmentVersion] they were stored by.
 * Storing them changes it in the same transaction: the workout ends, a synced record extends it,
 * or its segment version is set. The fold's other input, its snapshots, moves only on a split,
 * which ends the workout. So a reader holding a workout's stored segments reads them again only
 * when this changed.
 */
@ConsistentCopyVisibility
data class StoredSegmentsKey private constructor(
    val workoutId: Long,
    val workout: Workout,
    val segmentVersion: Long?,
) {
    companion object {
        fun fromRow(row: WorkoutRow): StoredSegmentsKey =
            StoredSegmentsKey(row.id, Workout.fromRow(row), row.segmentVersion)
    }
}
