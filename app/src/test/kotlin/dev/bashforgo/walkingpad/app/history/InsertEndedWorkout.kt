package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.HistoryQueries

/** Stores [workoutFixture] in [queries] as an ended live workout; returns its row's ID. */
fun insertEndedWorkout(queries: HistoryQueries, workoutFixture: WorkoutFixture): Long =
    insertLiveWorkout(queries, workoutFixture).also(queries::endWorkout)
