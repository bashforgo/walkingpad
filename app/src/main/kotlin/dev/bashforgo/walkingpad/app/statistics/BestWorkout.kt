package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Workout

/** A period's best [workout], by [bestWorkoutOrder], and whether it's the best of all. */
data class BestWorkout(val workout: Workout, val isBestOfAll: Boolean) {
    companion object {
        /** The best of [workoutsInPeriod], against every one of [workouts]; null with none. */
        fun of(workoutsInPeriod: List<Workout>, workouts: List<Workout>): BestWorkout? {
            val workout = workoutsInPeriod.maxWithOrNull(bestWorkoutOrder) ?: return null
            return BestWorkout(workout, workout == workouts.maxWith(bestWorkoutOrder))
        }
    }
}

/**
 * What makes a workout the best, the one place that says so: the farthest, since workouts that
 * reach the cooldown at 2 h tie on duration; on a tie, the most recent. Orders the worst first.
 */
val bestWorkoutOrder: Comparator<Workout> =
    compareBy<Workout> { workout -> workout.distance.meters }.thenBy(Workout::startedAt)
