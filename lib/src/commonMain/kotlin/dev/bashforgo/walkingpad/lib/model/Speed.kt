package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/**
 * A belt speed, in [tenths] of a km/h: what the treadmill sends and takes, whichever unit system
 * the panel shows. Speeds compare by it.
 */
@JvmInline
public value class Speed(public val tenths: UInt) : Comparable<Speed> {
    override fun compareTo(other: Speed): Int = tenths.compareTo(other.tenths)

    override fun toString(): String = "${tenths / TENTHS_PER_KMH}.${tenths % TENTHS_PER_KMH} km/h"

    internal fun toCode(): UInt = tenths

    public companion object {
        private const val TENTHS_PER_KMH = 10u

        internal fun fromCode(code: UInt): Speed = Speed(code)

        internal fun fromByte(byte: Byte): Speed = fromCode(UInt.fromByte(byte))

        internal fun fromBytes(bytes: List<Byte>): Speed = fromCode(UInt.fromBytes(bytes))
    }
}
