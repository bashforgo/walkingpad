package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.Workout
import kotlin.time.Duration

/**
 * [workouts], each with its segments: an ended workout's stored ones, read across workouts into
 * [storedSegments] by its id, the open one's from its own fold, [openSegmentedWorkout]. A workout
 * has none without segments: a synced record, or an ended one whose segments aren't stored yet.
 */
data class SegmentedWorkouts(
    val workouts: List<Workout>,
    /** By workout id; one without stored segments isn't in it. */
    val storedSegments: Map<Long, List<Segment>>,
    /** The open workout, folded; null with none. */
    val openSegmentedWorkout: SegmentedWorkout?,
) {
    /**
     * [workout] with its segments: the open workout's fold over any stored ones, the stored ones
     * where the fold has no segments; none without either.
     */
    fun segmentedWorkoutOf(workout: Workout): SegmentedWorkout =
        openSegmentedWorkoutOf(workout)?.takeIf { segmentedWorkout ->
            segmentedWorkout.segments != null
        } ?: SegmentedWorkout(workout, storedSegments[workout.id])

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

    /** [openSegmentedWorkout] if it's [workout]'s. */
    private fun openSegmentedWorkoutOf(workout: Workout): SegmentedWorkout? =
        openSegmentedWorkout?.takeIf { segmentedWorkout ->
            segmentedWorkout.workout.id == workout.id
        }
}
