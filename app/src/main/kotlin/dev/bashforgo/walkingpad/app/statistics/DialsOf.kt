package dev.bashforgo.walkingpad.app.statistics

/**
 * Returns the dial of each of [segmentedWorkouts]' workouts, by its id, against [hourlyCeilings].
 * A workout without segments, as a synced record, has none.
 */
fun dialsOf(segmentedWorkouts: SegmentedWorkouts, hourlyCeilings: HourlyCeilings): Map<Long, Dial> =
    segmentedWorkouts.workouts
        .mapNotNull { workout ->
            segmentedWorkouts.segmentedWorkoutOf(workout).dialAt(hourlyCeilings)?.let { dial ->
                workout.id to dial
            }
        }
        .toMap()
