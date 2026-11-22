package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlin.math.roundToLong
import kotlin.time.Duration as TimeDuration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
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

    /** [snapshot]'s amount of this measure, in its unit: where its workout stood then. */
    fun of(snapshot: Snapshot): Long

    /** [counters]' amount of this measure, in its unit: a segment's or a bout's change. */
    fun of(counters: Counters): Long

    /** What makes a workout the best by this measure: the most of it, then a tiebreak. */
    val bestWorkoutOrder: Comparator<Workout>

    /**
     * The most of this measure an hour counts for in a chart, the same in every period: the
     * non-default one in [hourlyCeilings], else the default.
     */
    fun hourlyCeilingOf(hourlyCeilings: HourlyCeilings): Long

    /**
     * The most of this measure a day counts for in a chart, the same in every period: as many of
     * its [hourlyCeilingOf] as [dailyCeilingHours] holds hours, so a day of duration tops out at
     * [dailyCeilingHours] itself. Rounded to its unit.
     */
    fun dailyCeilingOf(hourlyCeilings: HourlyCeilings, dailyCeilingHours: TimeDuration): Long =
        (hourlyCeilingOf(hourlyCeilings) * (dailyCeilingHours / 1.hours)).roundToLong()

    /** A workout length bin's width in [unitSystem], in this measure's unit: a round number. */
    fun binWidthIn(unitSystem: UnitSystem): Long

    @Serializable
    @SerialName("DISTANCE")
    data object Distance : Measure {
        /**
         * About an hour at the moderate-intensity threshold: a speed of about 2.7 mph, ~4.3 km/h,
         * where the cadence reaches 100 steps/min (Tudor-Locke et al., "Walking cadence
         * (steps/min) and intensity in 21–40 year olds: CADENCE-adults", 2019), rounded down to
         * 4 km, a round number for the workout length chart's bins in km.
         */
        private const val DEFAULT_HOURLY_CEILING_METERS = 4000L

        override fun of(workout: Workout): Long = workout.distance.meters.toLong()

        override fun of(snapshot: Snapshot): Long = snapshot.distance.meters.toLong()

        override fun of(counters: Counters): Long = counters.distance.meters.toLong()

        /** On a tie, the most recent. */
        override val bestWorkoutOrder: Comparator<Workout> =
            compareBy<Workout>(::of).thenBy(Workout::startedAt)

        override fun hourlyCeilingOf(hourlyCeilings: HourlyCeilings): Long =
            hourlyCeilings.meters ?: DEFAULT_HOURLY_CEILING_METERS

        /** 1 km, or half a mile in imperial. */
        override fun binWidthIn(unitSystem: UnitSystem): Long {
            val width = if (unitSystem == UnitSystem.IMPERIAL) 0.5 else 1.0
            return unitSystem.distanceOf(width).meters.toLong()
        }
    }

    @Serializable
    @SerialName("DURATION")
    data object Duration : Measure {
        private val HOURLY_CEILING = 1.hours
        private val BIN_WIDTH = 15.minutes

        override fun of(workout: Workout): Long = workout.duration.inWholeSeconds

        override fun of(snapshot: Snapshot): Long = snapshot.duration.inWholeSeconds

        override fun of(counters: Counters): Long = counters.duration.inWholeSeconds

        /**
         * On a tie, the farthest, since workouts that reach the 2 h cooldown tie on duration; then
         * the most recent.
         */
        override val bestWorkoutOrder: Comparator<Workout> =
            compareBy<Workout>(::of).thenBy(Distance::of).thenBy(Workout::startedAt)

        /** An hour holds no more: never a non-default one. */
        override fun hourlyCeilingOf(hourlyCeilings: HourlyCeilings): Long =
            HOURLY_CEILING.inWholeSeconds

        override fun binWidthIn(unitSystem: UnitSystem): Long = BIN_WIDTH.inWholeSeconds
    }

    @Serializable
    @SerialName("STEPS")
    data object Steps : Measure {
        /**
         * An hour at the moderate-intensity threshold of about 100 steps/min (Tudor-Locke et al.,
         * "How fast is fast enough? Walking cadence (steps/min) as a practical estimate of
         * intensity in adults: a narrative review", 2018, of 38 studies).
         */
        private const val DEFAULT_HOURLY_CEILING_NUMBER_OF_STEPS = 6000L
        private const val NUMBER_OF_STEPS_PER_BIN = 1000L

        override fun of(workout: Workout): Long = workout.numberOfSteps.toLong()

        override fun of(snapshot: Snapshot): Long = snapshot.numberOfSteps.toLong()

        override fun of(counters: Counters): Long = counters.numberOfSteps.toLong()

        /** On a tie, the most recent. */
        override val bestWorkoutOrder: Comparator<Workout> =
            compareBy<Workout>(::of).thenBy(Workout::startedAt)

        override fun hourlyCeilingOf(hourlyCeilings: HourlyCeilings): Long =
            hourlyCeilings.numberOfSteps ?: DEFAULT_HOURLY_CEILING_NUMBER_OF_STEPS

        override fun binWidthIn(unitSystem: UnitSystem): Long = NUMBER_OF_STEPS_PER_BIN
    }
}
