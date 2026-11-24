package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.Workout as WorkoutRow
import dev.bashforgo.walkingpad.app.treadmill.Workout

/**
 * Returns the workout [row] stores, as the treadmill counts it. A companion extension, as
 * `treadmill` can't import the database's rows.
 */
fun Workout.Companion.fromRow(row: WorkoutRow): Workout = Workout(
    startedAt = row.startedAt,
    recordId = row.recordId,
    duration = row.duration,
    distance = row.distance,
    numberOfSteps = row.numberOfSteps,
    calories = row.calories,
    lastCountedAt = row.lastCountedAt,
)
