package dev.bashforgo.walkingpad.treadmill

/** A belt speed. The treadmill sends speeds in 0.1 km/h steps. */
@JvmInline
public value class Speed(public val kmh: Double) {
    override fun toString(): String = "$kmh km/h"

    internal companion object {
        private const val TENTHS_PER_KMH = 10.0

        fun fromTenthsKmh(tenthsKmh: Int): Speed = Speed(tenthsKmh / TENTHS_PER_KMH)
    }
}
