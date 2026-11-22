package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout

/**
 * A period's best [workout] by [measure], in its [Measure.bestWorkoutOrder], and whether it's the
 * best of all.
 */
data class BestWorkout(val workout: Workout, val measure: Measure, val isBestOfAll: Boolean) {
    companion object {
        /**
         * The best of [workoutsInPeriod] by [measure], against every one of [workouts]; null with
         * none.
         */
        fun of(
            workoutsInPeriod: List<Workout>,
            workouts: List<Workout>,
            measure: Measure,
        ): BestWorkout? {
            val order = measure.bestWorkoutOrder
            val workout = workoutsInPeriod.maxWithOrNull(order) ?: return null
            return BestWorkout(workout, measure, workout == workouts.maxWith(order))
        }
    }
}
