package dev.bashforgo.walkingpad.app.statistics

import kotlinx.serialization.Serializable

/**
 * The non-default hourly ceilings: distance in [meters] and [numberOfSteps]; null for the
 * measure's default. Duration has none: an hour holds no more than an hour.
 */
@Serializable
data class HourlyCeilings(val meters: Long? = null, val numberOfSteps: Long? = null) {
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
    }
}
