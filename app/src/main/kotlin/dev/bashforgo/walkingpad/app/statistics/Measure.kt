package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Workout
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What a chart sums or ranks workouts by, with all the maths a chart needs of it, one object per
 * measure. A workout's amount of it is a whole number in the measure's own unit: meters, seconds
 * or steps.
 */
@Serializable
sealed interface Measure {
    /** [workout]'s amount of this measure, in its unit. */
    fun of(workout: Workout): Long

    /** What makes a workout the best by this measure: the most of it, then a tiebreak. */
    val bestWorkoutOrder: Comparator<Workout>

    @Serializable
    @SerialName("DISTANCE")
    data object Distance : Measure {
        override fun of(workout: Workout): Long = workout.distance.meters.toLong()

        /** On a tie, the most recent. */
        override val bestWorkoutOrder: Comparator<Workout> =
            compareBy(::of).thenBy(Workout::startedAt)
    }

    @Serializable
    @SerialName("DURATION")
    data object Duration : Measure {
        override fun of(workout: Workout): Long = workout.duration.inWholeSeconds

        /**
         * On a tie, the farthest, since workouts that reach the 2 h cooldown tie on duration; then
         * the most recent.
         */
        override val bestWorkoutOrder: Comparator<Workout> =
            compareBy(::of).thenBy(Distance::of).thenBy(Workout::startedAt)
    }

    @Serializable
    @SerialName("STEPS")
    data object Steps : Measure {
        override fun of(workout: Workout): Long = workout.numberOfSteps.toLong()

        /** On a tie, the most recent. */
        override val bestWorkoutOrder: Comparator<Workout> =
            compareBy(::of).thenBy(Workout::startedAt)
    }
}
