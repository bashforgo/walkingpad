package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/**
 * A distance walked, in [tensOfMeters]: what the treadmill sends, whichever unit system the panel
 * shows.
 */
@JvmInline
public value class Distance(public val tensOfMeters: UInt) {
    override fun toString(): String = "${tensOfMeters * METERS_PER_TEN_METERS} m"

    public companion object {
        private const val METERS_PER_TEN_METERS = 10u

        internal fun fromBytes(bytes: List<Byte>): Distance = Distance(UInt.fromBytes(bytes))
    }
}
