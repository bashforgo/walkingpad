package dev.bashforgo.walkingpad.lib.model

/**
 * The units the console shows. Only the console converts: the treadmill reports and takes speeds
 * and distances in metric either way.
 */
public enum class UnitSystem(internal val codes: Set<UInt> = emptySet()) {
    METRIC(0u),
    IMPERIAL(1u),

    /** A code with no other entry. */
    UNKNOWN;

    constructor(code: UInt) : this(setOf(code))

    /** This entry's code; fails if it isn't in [WRITABLE]. */
    internal fun writableCode(): UInt = writableCodeOf(this, WRITABLE, UnitSystem::codes)

    public companion object {
        /** The unit systems the treadmill can be set to. */
        public val WRITABLE: Set<UnitSystem> = setOf(METRIC, IMPERIAL)

        internal fun fromCode(code: UInt): UnitSystem = entryOf(code, UNKNOWN, UnitSystem::codes)
    }
}
