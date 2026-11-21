package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.units.Distance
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

    /** Their change since [earlier]; fails if one dropped, as none drops inside a workout. */
    operator fun minus(earlier: Counters): Counters {
        val isDurationAtOrAbove = duration >= earlier.duration
        val isDistanceAtOrAbove = distance.meters >= earlier.distance.meters
        val isNumberOfStepsAtOrAbove = numberOfSteps >= earlier.numberOfSteps
        require(isDurationAtOrAbove && isDistanceAtOrAbove && isNumberOfStepsAtOrAbove) {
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

        /** [workout]'s totals. */
        fun fromWorkout(workout: Workout): Counters =
            Counters(workout.duration, workout.distance, workout.numberOfSteps)
    }
}
