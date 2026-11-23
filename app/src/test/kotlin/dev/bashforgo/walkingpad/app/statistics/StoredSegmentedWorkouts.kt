package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.database.Workout
import kotlin.time.Duration

/** [workouts] with the stored [pausedDurations] and [bouts] by workout id, none open. */
fun storedSegmentedWorkouts(
    workouts: List<Workout>,
    pausedDurations: Map<Long, Duration> = emptyMap(),
    bouts: Map<Long, List<Bout>> = emptyMap(),
) = SegmentedWorkouts(workouts, pausedDurations, bouts, openSegmentedWorkout = null)
