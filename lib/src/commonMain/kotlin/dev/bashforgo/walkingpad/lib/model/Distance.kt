package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import kotlin.math.roundToInt

/** A distance walked. The treadmill sends distances in 10 m steps. */
@JvmInline
public value class Distance(public val meters: UInt) {
    override fun toString(): String = "$meters m"

    /** In [unitSystem]'s unit, as the console shows it: miles in imperial, else km. */
    public fun valueIn(unitSystem: UnitSystem): Double = when (unitSystem) {
        UnitSystem.IMPERIAL -> meters.toDouble() / METERS_PER_MILE
        else -> meters.toDouble() / METERS_PER_KM
    }

    public companion object {
        private const val METERS_PER_TEN_METERS = 10u
        private const val METERS_PER_KM = 1000.0
        private const val METERS_PER_MILE = 1609.344
        private const val TENTHS_PER_UNIT = 10

        /** [tenths] of [unitSystem]'s unit ([valueIn]), by default km, rounded to whole meters. */
        public fun ofTenths(tenths: Int, unitSystem: UnitSystem = UnitSystem.METRIC): Distance {
            require(tenths >= 0) { "Distance can't be negative: $tenths tenths" }
            val metersPerUnit = when (unitSystem) {
                UnitSystem.IMPERIAL -> METERS_PER_MILE
                else -> METERS_PER_KM
            }
            return Distance((tenths * metersPerUnit / TENTHS_PER_UNIT).roundToInt().toUInt())
        }

        internal fun fromTensOfMeters(tensOfMeters: UInt): Distance =
            Distance(tensOfMeters * METERS_PER_TEN_METERS)

        internal fun fromBytes(bytes: List<Byte>): Distance =
            fromTensOfMeters(UInt.fromBytes(bytes))
    }
}
