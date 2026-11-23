package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout

/**
 * A period's best [workout] by [measure], in its [Measure.bestWorkoutOrder], whether it's the
 * best of all, and its [dial]; null without segments.
 */
data class BestWorkout(
    val workout: Workout,
    val measure: Measure,
    val isBestOfAll: Boolean,
    val dial: Dial?,
) {
    companion object {
        /**
         * The best of [segmentedWorkoutsInPeriod] by [measure], against every one of
         * [segmentedWorkouts], with its dial against [hourlyCeilings]; null with none.
         */
        fun of(
            segmentedWorkoutsInPeriod: SegmentedWorkouts,
            segmentedWorkouts: SegmentedWorkouts,
            measure: Measure,
            hourlyCeilings: HourlyCeilings,
        ): BestWorkout? {
            val order = measure.bestWorkoutOrder
            val workout = segmentedWorkoutsInPeriod.workouts.maxWithOrNull(order) ?: return null
            return BestWorkout(
                workout,
                measure,
                workout == segmentedWorkouts.workouts.maxWith(order),
                segmentedWorkouts.segmentedWorkoutOf(workout).dialAt(hourlyCeilings),
            )
        }
    }
}
