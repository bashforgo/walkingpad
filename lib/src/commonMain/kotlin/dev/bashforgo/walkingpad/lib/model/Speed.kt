package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/** A belt speed. The treadmill sends speeds in 0.1 km/h steps. */
@JvmInline
public value class Speed(public val kmh: Double) {
    override fun toString(): String = "$kmh km/h"

    internal companion object {
        private const val TENTHS_PER_KMH = 10.0

        fun fromTenthsKmh(tenthsKmh: UInt): Speed = Speed(tenthsKmh.toDouble() / TENTHS_PER_KMH)

        fun fromBytes(bytes: List<Byte>): Speed = fromTenthsKmh(UInt.fromBytes(bytes))
    }
}
