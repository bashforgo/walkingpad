package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.units.Speed
import kotlinx.serialization.Serializable

/**
 * The non-default hourly ceilings: distance in [meters] and [numberOfSteps]; null for the
 * measure's default. Duration has none: an hour holds no more than an hour.
 */
@Serializable
data class HourlyCeilings(val meters: Long? = null, val numberOfSteps: Long? = null) {
    /**
     * The distance's hourly ceiling as a speed (4 km is 4 km/h): where the dial chart's ceiling
     * circle and the speed trace's ceiling line sit.
     */
    val distanceCeilingAsSpeed: Speed
        get() = Speed.fromMetersPerHour(Measure.Distance.hourlyCeilingOf(this))

    /** These with the distance ceiling at [meters], null where that's the default. */
    fun withMeters(meters: Long?): HourlyCeilings =
        copy(meters = meters?.takeUnless { meters == Measure.Distance.hourlyCeilingOf(DEFAULT) })

    /** These with the steps ceiling at [numberOfSteps], null where that's the default. */
    fun withNumberOfSteps(numberOfSteps: Long?): HourlyCeilings = copy(
        numberOfSteps = numberOfSteps?.takeUnless {
            numberOfSteps == Measure.Steps.hourlyCeilingOf(DEFAULT)
        },
    )

    companion object {
        /** Every hourly ceiling at its default. */
        val DEFAULT = HourlyCeilings()

        /**
         * The speed reach, as a multiple of the distance's hourly ceiling as a speed: how fast the
         * charts of speed draw to scale. The dial chart's overflow band ends there, and the speed
         * trace's speed axis reaches at least as far.
         */
        const val SPEED_REACH_IN_HOURLY_CEILINGS = 1.5
    }
}
