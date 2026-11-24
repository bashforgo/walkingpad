package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.treadmill.WorkoutClock
import kotlin.time.Duration

/**
 * The open workout's current bout: from the duration counter [durationAtStart] to the workout's
 * [workoutDuration], ticking by [workoutClock] while the belt runs, and frozen while there's none:
 * while the workout is paused, while the link is stale, and after the restore until a transition.
 * The workout's duration and its workout clock come from one stored open workout, so they're
 * never two workouts'.
 */
data class CurrentBout(
    val durationAtStart: Duration,
    val workoutDuration: Duration,
    val workoutClock: WorkoutClock?,
)
