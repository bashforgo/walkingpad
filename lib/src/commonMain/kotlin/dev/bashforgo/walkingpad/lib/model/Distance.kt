package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/** A distance walked. The treadmill sends distances in 10 m steps. */
@JvmInline
public value class Distance(public val meters: UInt) {
    override fun toString(): String = "$meters m"

    internal companion object {
        private const val METERS_PER_TEN_METERS = 10u

        fun fromTensOfMeters(tensOfMeters: UInt): Distance =
            Distance(tensOfMeters * METERS_PER_TEN_METERS)

        fun fromBytes(bytes: List<Byte>): Distance = fromTensOfMeters(UInt.fromBytes(bytes))
    }
}
