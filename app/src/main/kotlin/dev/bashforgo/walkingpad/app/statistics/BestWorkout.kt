package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout

/**
 * A period's best [workout] by [measure], in its [Measure.bestWorkoutOrder], whether it's the
 * best of all, and its [dial] and [speedTrace]: both null without segments, the speed trace also
 * without a segment with a speed.
 */
data class BestWorkout(
    val workout: Workout,
    val measure: Measure,
    val isBestOfAll: Boolean,
    val dial: Dial?,
    val speedTrace: SpeedTrace?,
) {
    companion object {
        /**
         * The best of [segmentedWorkoutsInPeriod] by [measure], against every one of
         * [segmentedWorkouts], with its dial and its speed trace against [hourlyCeilings], the
         * speed trace's best bout by [measure] too; null with none.
         */
        fun of(
            segmentedWorkoutsInPeriod: SegmentedWorkouts,
            segmentedWorkouts: SegmentedWorkouts,
            measure: Measure,
            hourlyCeilings: HourlyCeilings,
        ): BestWorkout? {
            val order = measure.bestWorkoutOrder
            val workout = segmentedWorkoutsInPeriod.workouts.maxWithOrNull(order) ?: return null
            val segmentedWorkout = segmentedWorkouts.segmentedWorkoutOf(workout)
            return BestWorkout(
                workout,
                measure,
                workout == segmentedWorkouts.workouts.maxWith(order),
                segmentedWorkout.dialAt(hourlyCeilings),
                segmentedWorkout.speedTraceAt(hourlyCeilings, segmentedWorkout.bestBoutBy(measure)),
            )
        }
    }
}
