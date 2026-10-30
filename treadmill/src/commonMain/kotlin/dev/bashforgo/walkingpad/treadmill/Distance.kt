package dev.bashforgo.walkingpad.treadmill

/** A distance walked. The treadmill sends distances in 10 m steps. */
@JvmInline
public value class Distance(public val meters: UInt) {
    override fun toString(): String = "$meters m"

    internal companion object {
        private const val METERS_PER_TEN_METERS = 10u

        fun fromTensOfMeters(tensOfMeters: UInt): Distance =
            Distance(tensOfMeters * METERS_PER_TEN_METERS)
    }
}
