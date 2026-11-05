package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import kotlin.math.roundToInt

/** A belt speed. The treadmill sends speeds in 0.1 km/h steps. */
@JvmInline
public value class Speed(public val kmh: Double) {
    override fun toString(): String = "$kmh km/h"

    /** In 0.1 km/h, the treadmill's resolution, rounded. */
    public val tenths: Int get() = tenthsIn(UnitSystem.METRIC)

    /** In 0.1 of [unitSystem]'s unit ([valueIn]), rounded, as the console rounds mph. */
    public fun tenthsIn(unitSystem: UnitSystem): Int =
        (valueIn(unitSystem) * TENTHS_PER_UNIT).roundToInt()

    /** In [unitSystem]'s unit, as the console shows it: mph in imperial, else km/h. */
    public fun valueIn(unitSystem: UnitSystem): Double =
        if (unitSystem == UnitSystem.IMPERIAL) kmh / KMH_PER_MPH else kmh

    /** In 0.1 km/h, rounded. */
    internal fun toCode(): UInt {
        require(kmh >= 0) { "Speed can't be negative: $this" }
        return tenths.toUInt()
    }

    public companion object {
        private const val TENTHS_PER_UNIT = 10.0
        private const val KMH_PER_MPH = 1.609344

        /**
         * [tenths] of [unitSystem]'s unit ([valueIn]), by default km/h, rounded to the
         * treadmill's 0.1 km/h.
         */
        public fun ofTenths(tenths: Int, unitSystem: UnitSystem = UnitSystem.METRIC): Speed =
            when (unitSystem) {
                UnitSystem.IMPERIAL -> ofTenths((tenths * KMH_PER_MPH).roundToInt())
                else -> Speed(tenths / TENTHS_PER_UNIT)
            }

        internal fun fromCode(code: UInt): Speed = ofTenths(code.toInt())

        internal fun fromByte(byte: Byte): Speed = fromCode(UInt.fromByte(byte))

        internal fun fromBytes(bytes: List<Byte>): Speed = fromCode(UInt.fromBytes(bytes))
    }
}
