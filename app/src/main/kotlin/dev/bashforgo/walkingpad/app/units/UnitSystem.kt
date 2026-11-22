package dev.bashforgo.walkingpad.app.units

import dev.bashforgo.walkingpad.lib.model.UnitSystem as TreadmillUnitSystem
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * The units the panel shows speeds and distances in, which the app shows them in too. Each
 * converts the treadmill's km/h and meters to the numbers it shows, and back for what's typed or
 * stepped to, and gives a speed's pace over its distance unit.
 */
enum class UnitSystem {
    METRIC {
        override fun speedValueOf(speed: Speed): Double = speed.kmh

        override fun speedOf(speedValue: Double): Speed = Speed(speedValue)

        override fun distanceValueOf(distance: Distance): Double = distance.kilometers

        override fun distanceOf(distanceValue: Double): Distance =
            Distance.fromKilometers(distanceValue)

        override fun stepLengthValueOf(meters: Double): Double = meters
    },

    IMPERIAL {
        override fun speedValueOf(speed: Speed): Double = speed.mph

        override fun speedOf(speedValue: Double): Speed = Speed.fromMph(speedValue)

        override fun distanceValueOf(distance: Distance): Double = distance.miles

        override fun distanceOf(distanceValue: Double): Distance = Distance.fromMiles(distanceValue)

        /** In inches: both the US and the UK measure a step in feet and inches. */
        override fun stepLengthValueOf(meters: Double): Double = meters / METERS_PER_INCH
    },
    ;

    /** [speed] in this unit system's unit: km/h or mph. */
    abstract fun speedValueOf(speed: Speed): Double

    /** The speed of [speedValue] in this unit system's unit. */
    abstract fun speedOf(speedValue: Double): Speed

    /** [distance] in this unit system's unit: km or miles. */
    abstract fun distanceValueOf(distance: Distance): Double

    /** The distance of [distanceValue] in this unit system's unit, rounded to whole meters. */
    abstract fun distanceOf(distanceValue: Double): Distance

    /** A step's length of [meters] in this unit system's unit for it: meters or inches. */
    abstract fun stepLengthValueOf(meters: Double): Double

    /**
     * Gives the pace of [speed]: how long it takes to cover this unit system's distance unit, a
     * km or a mile; null at a speed of zero, which never covers it.
     */
    fun paceOf(speed: Speed): Duration? {
        val speedValue = speedValueOf(speed)
        return if (speedValue == 0.0) null else (1 / speedValue).hours
    }

    /** This unit system as the panel's setting. */
    fun toTreadmillUnitSystem(): TreadmillUnitSystem = when (this) {
        METRIC -> TreadmillUnitSystem.METRIC
        IMPERIAL -> TreadmillUnitSystem.IMPERIAL
    }

    companion object {
        /** The panel's [treadmillUnitSystem]; metric for an unknown one. */
        fun fromTreadmillUnitSystem(treadmillUnitSystem: TreadmillUnitSystem): UnitSystem =
            when (treadmillUnitSystem) {
                TreadmillUnitSystem.IMPERIAL -> IMPERIAL
                TreadmillUnitSystem.METRIC, TreadmillUnitSystem.UNKNOWN -> METRIC
            }
    }
}

private const val METERS_PER_INCH = 0.0254
