package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout as WorkoutRow
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.lib.model.WorkoutRecord
import kotlin.time.Duration

/**
 * The treadmill's counters, [duration], [distance] and [numberOfSteps]: where a workout stood, or
 * their change across a [Segment].
 */
data class Counters(val duration: Duration, val distance: Distance, val numberOfSteps: UInt) {
    /** Whether the duration counter is above 0: as a change, whether it rose. */
    val hasDuration: Boolean get() = duration > Duration.ZERO

    operator fun plus(other: Counters): Counters = Counters(
        duration + other.duration,
        Distance(distance.meters + other.distance.meters),
        numberOfSteps + other.numberOfSteps,
    )

    /** Whether each counter is at or above [other]'s. */
    fun isAtOrAbove(other: Counters): Boolean {
        val isDurationAtOrAbove = duration >= other.duration
        val isDistanceAtOrAbove = distance.meters >= other.distance.meters
        val isNumberOfStepsAtOrAbove = numberOfSteps >= other.numberOfSteps
        return isDurationAtOrAbove && isDistanceAtOrAbove && isNumberOfStepsAtOrAbove
    }

    /** Their change since [earlier]; fails if one dropped, as none drops inside a workout. */
    operator fun minus(earlier: Counters): Counters {
        require(isAtOrAbove(earlier)) {
            "Counters can't drop inside a workout: $earlier, then $this"
        }
        return Counters(
            duration - earlier.duration,
            Distance(distance.meters - earlier.distance.meters),
            numberOfSteps - earlier.numberOfSteps,
        )
    }

    companion object {
        /** A workout's counters at its start. */
        val ZERO = Counters(Duration.ZERO, Distance(0u), 0u)

        fun fromSnapshot(snapshot: Snapshot): Counters =
            Counters(snapshot.duration, snapshot.distance, snapshot.numberOfSteps)

        /** Returns the totals of the workout row [workout]. */
        fun fromWorkout(workout: WorkoutRow): Counters =
            Counters(workout.duration, workout.distance, workout.numberOfSteps)

        /** Returns [workout]'s totals, as the treadmill counts them. */
        fun fromWorkout(workout: Workout): Counters =
            Counters(workout.duration, workout.distance, workout.numberOfSteps)

        /** Returns [workoutRecord]'s totals. */
        fun fromWorkoutRecord(workoutRecord: WorkoutRecord): Counters = Counters(
            workoutRecord.duration,
            Distance.fromTreadmillDistance(workoutRecord.distance),
            workoutRecord.numberOfSteps,
        )
    }
}
