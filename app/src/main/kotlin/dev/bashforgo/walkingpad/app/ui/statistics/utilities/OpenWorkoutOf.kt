package dev.bashforgo.walkingpad.app.ui.statistics.utilities

import dev.bashforgo.walkingpad.app.history.database.Workout

/** The open one of [workouts], if any. */
fun openWorkoutOf(workouts: List<Workout>): Workout? =
    workouts.filterNot(Workout::isEnded).singleOrNull()
