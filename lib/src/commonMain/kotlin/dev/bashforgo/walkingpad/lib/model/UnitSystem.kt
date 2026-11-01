package dev.bashforgo.walkingpad.lib.model

/**
 * The units the console shows. Only the console converts: the treadmill reports and takes speeds
 * and distances in metric either way.
 */
public enum class UnitSystem(internal val code: UInt?) {
    METRIC(0u),
    IMPERIAL(1u),

    /** A code with no other entry. */
    UNKNOWN(null);

    /** This entry's code; fails if it isn't in [WRITABLE]. */
    internal fun writableCode(): UInt {
        require(this in WRITABLE) { "Can't set unit system $this" }
        return checkNotNull(code)
    }

    public companion object {
        /** The unit systems the treadmill can be set to. */
        public val WRITABLE: Set<UnitSystem> = setOf(METRIC, IMPERIAL)

        internal fun fromCode(code: UInt): UnitSystem =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
