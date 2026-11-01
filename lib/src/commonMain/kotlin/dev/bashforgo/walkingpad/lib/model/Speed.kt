package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import kotlin.math.roundToInt

/** A belt speed. The treadmill sends speeds in 0.1 km/h steps. */
@JvmInline
public value class Speed(public val kmh: Double) {
    override fun toString(): String = "$kmh km/h"

    /** In 0.1 km/h, rounded. */
    internal fun toCode(): UInt {
        require(kmh >= 0) { "Speed can't be negative: $this" }
        return (kmh * TENTHS_PER_KMH).roundToInt().toUInt()
    }

    internal companion object {
        private const val TENTHS_PER_KMH = 10.0

        fun fromCode(code: UInt): Speed = Speed(code.toDouble() / TENTHS_PER_KMH)

        fun fromByte(byte: Byte): Speed = fromCode(UInt.fromByte(byte))

        fun fromBytes(bytes: List<Byte>): Speed = fromCode(UInt.fromBytes(bytes))
    }
}
