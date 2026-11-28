package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import kotlin.uuid.Uuid

/**
 * Stores [workoutFixture] in [queries] as the open workout, with its snapshots; returns its row's
 * ID.
 */
fun insertLiveWorkout(queries: HistoryQueries, workoutFixture: WorkoutFixture): Long {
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
    ).executeAsOne().id
    insertSnapshots(queries, workoutId, workoutFixture.snapshots)
    return workoutId
}
