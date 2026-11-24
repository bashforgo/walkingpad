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

/**
 * Returns this row with [workout]'s fields, the columns [fromRow] reads; the other columns, which
 * other code writes, stay as they are.
 */
fun WorkoutRow.withWorkout(workout: Workout): WorkoutRow = copy(
    startedAt = workout.startedAt,
    recordId = workout.recordId,
    duration = workout.duration,
    distance = workout.distance,
    numberOfSteps = workout.numberOfSteps,
    calories = workout.calories,
    lastCountedAt = workout.lastCountedAt,
)
