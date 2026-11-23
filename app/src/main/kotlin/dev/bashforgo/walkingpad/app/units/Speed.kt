package dev.bashforgo.walkingpad.app.units

import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed

/**
 * A speed in [kmh], the treadmill's unit, converted to another only to be shown or typed. It may
 * be off the treadmill's 0.1 km/h, as an average is.
 */
@JvmInline
value class Speed(val kmh: Double) {
    val mph: Double get() = kmh * Distance.METERS_PER_KILOMETER / Distance.METERS_PER_MILE

    /** This speed rounded to the treadmill's 0.1 km/h; fails if negative. */
    fun toTreadmillSpeed(): TreadmillSpeed {
        require(kmh >= 0) { "Speed can't be negative: $kmh km/h" }
        return TreadmillSpeed(tenthsOf(kmh).toUInt())
    }

    companion object {
        /** [treadmillSpeed], sent in tenths of a km/h, in km/h. */
        fun fromTreadmillSpeed(treadmillSpeed: TreadmillSpeed): Speed =
            Speed(valueOfTenths(treadmillSpeed.tenths.toInt()))

        fun fromMph(mph: Double): Speed =
            Speed(mph * Distance.METERS_PER_MILE / Distance.METERS_PER_KILOMETER)

        /** The speed that covers [meters] in an hour. */
        fun fromMetersPerHour(meters: Long): Speed = Speed(meters / Distance.METERS_PER_KILOMETER)
    }
}
