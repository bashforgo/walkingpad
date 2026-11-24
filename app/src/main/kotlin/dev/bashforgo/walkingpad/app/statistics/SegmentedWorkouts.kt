package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.Workout
import kotlin.time.Duration

/**
 * [workouts], each with its segments, by its id in [segmentsByWorkoutId]: an ended workout's
 * stored ones, read across workouts, the open one's the history's segmented open workout's. A
 * workout has none without segments: a synced record, or an ended one whose segments aren't
 * stored yet.
 */
data class SegmentedWorkouts(
    val workouts: List<Workout>,
    /** One without segments isn't in it. */
    val segmentsByWorkoutId: Map<Long, List<Segment>>,
) {
    /** Returns [workout] with its segments; none without any. */
    fun segmentedWorkoutOf(workout: Workout): SegmentedWorkout =
        SegmentedWorkout(workout, segmentsByWorkoutId[workout.id])

    /** [workout]'s paused duration, as [segmentedWorkoutOf] has it; zero without a pause. */
    fun pausedDurationOf(workout: Workout): Duration =
        segmentedWorkoutOf(workout).pausedDuration ?: Duration.ZERO

    /** [workout]'s bouts, in order, as [segmentedWorkoutOf] has them; none without a bout. */
    fun boutsOf(workout: Workout): List<Bout> = segmentedWorkoutOf(workout).bouts.orEmpty()

    /**
     * The ones of [workouts] that [predicate] holds for, with their segments: the map is shared,
     * not copied, still holding every workout's, so only [workouts] says which ones count.
     */
    fun filter(predicate: (Workout) -> Boolean): SegmentedWorkouts =
        copy(workouts = workouts.filter(predicate))
}
