package dev.bashforgo.walkingpad.app.statistics

/**
 * Each workout's dial by its id, [dialsByWorkoutId], computed against [hourlyCeilings] from its
 * segments in [segmentedWorkouts], so the next dials can tell which ones still hold.
 */
class Dials private constructor(
    private val segmentedWorkouts: SegmentedWorkouts,
    private val hourlyCeilings: HourlyCeilings,
    val dialsByWorkoutId: Map<Long, Dial>,
) {
    /**
     * The dial of [workoutId], if the segments [segmentedWorkouts] holds for it now and
     * [hourlyCeilings] are the ones this dial was computed from; else null.
     */
    private fun reusableDialOf(
        workoutId: Long,
        segmentedWorkouts: SegmentedWorkouts,
        hourlyCeilings: HourlyCeilings,
    ): Dial? {
        val segments = segmentedWorkouts.segmentsByWorkoutId[workoutId]
        val isSameHourlyCeilings = hourlyCeilings == this.hourlyCeilings
        val isSameSegments = segments == this.segmentedWorkouts.segmentsByWorkoutId[workoutId]
        return dialsByWorkoutId[workoutId]?.takeIf { isSameHourlyCeilings && isSameSegments }
    }

    companion object {
        /**
         * Returns the dial of each of [segmentedWorkouts]' workouts against [hourlyCeilings]:
         * [lastDials]' where the workout's segments and the hourly ceilings are the same, the same
         * instance, so a dial chart showing it isn't drawn again; else computed anew, as all of
         * them are with no [lastDials]. So during a workout only the open one's is computed
         * again. A workout without segments, as a record workout, has none.
         */
        fun of(
            segmentedWorkouts: SegmentedWorkouts,
            hourlyCeilings: HourlyCeilings,
            lastDials: Dials?,
        ): Dials {
            val dialsByWorkoutId = segmentedWorkouts.workouts
                .mapNotNull { workout ->
                    val dial =
                        lastDials?.reusableDialOf(workout.id, segmentedWorkouts, hourlyCeilings)
                            ?: segmentedWorkouts.segmentedWorkoutOf(workout).dialAt(hourlyCeilings)
                    dial?.let { knownDial -> workout.id to knownDial }
                }
                .toMap()
            return Dials(segmentedWorkouts, hourlyCeilings, dialsByWorkoutId)
        }
    }
}
