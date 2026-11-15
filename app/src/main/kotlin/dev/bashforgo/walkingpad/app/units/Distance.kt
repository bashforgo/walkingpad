package dev.bashforgo.walkingpad.app.units

import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import kotlin.math.roundToLong

/** A distance in [meters], the treadmill's unit, converted to another only to be shown or typed. */
@JvmInline
value class Distance(val meters: UInt) {
    val kilometers: Double get() = meters.toDouble() / METERS_PER_KILOMETER

    val miles: Double get() = meters.toDouble() / METERS_PER_MILE

    companion object {
        const val METERS_PER_KILOMETER = 1000.0
        const val METERS_PER_MILE = 1609.344
        private const val METERS_PER_TEN_METERS = 10u

        /** [treadmillDistance], sent in tens of meters, in meters. */
        fun fromTreadmillDistance(treadmillDistance: TreadmillDistance): Distance =
            Distance(treadmillDistance.tensOfMeters * METERS_PER_TEN_METERS)

        /** [kilometers], rounded to whole meters; fails if negative. */
        fun fromKilometers(kilometers: Double): Distance =
            fromMeters(kilometers * METERS_PER_KILOMETER)

        /** [miles], rounded to whole meters; fails if negative. */
        fun fromMiles(miles: Double): Distance = fromMeters(miles * METERS_PER_MILE)

        private fun fromMeters(meters: Double): Distance {
            require(meters >= 0) { "Distance can't be negative: $meters m" }
            return Distance(meters.roundToLong().toUInt())
        }
    }
}
