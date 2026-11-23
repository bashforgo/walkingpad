package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.database.Workout
import kotlin.time.Duration

/**
 * [workouts], each with its paused duration and its bouts from its segments: an ended workout's
 * from its stored segments, read across workouts into [pausedDurations] and [bouts] by its id, the
 * open one's from its own fold, [openSegmentedWorkout]. A workout has neither without segments: a
 * synced record, or an ended one whose segments aren't stored yet.
 */
data class SegmentedWorkouts(
    val workouts: List<Workout>,
    /** By workout id; one with no pause segment isn't in it. */
    val pausedDurations: Map<Long, Duration>,
    /** By workout id; one without a bout isn't in it. */
    val bouts: Map<Long, List<Bout>>,
    /** The open workout, folded; null with none. */
    val openSegmentedWorkout: SegmentedWorkout?,
) {
    /**
     * [workout]'s paused duration, zero without a pause segment: the open workout's fold's over
     * any stored one, the stored one where the fold has no segments.
     */
    fun pausedDurationOf(workout: Workout): Duration =
        openSegmentedWorkoutOf(workout)?.pausedDuration
            ?: pausedDurations[workout.id]
            ?: Duration.ZERO

    /** [workout]'s bouts, in order, as [pausedDurationOf] picks; none without a bout. */
    fun boutsOf(workout: Workout): List<Bout> =
        (openSegmentedWorkoutOf(workout)?.bouts ?: bouts[workout.id]).orEmpty()

    /**
     * The ones of [workouts] that [predicate] holds for, with their segments: the maps are shared,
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
