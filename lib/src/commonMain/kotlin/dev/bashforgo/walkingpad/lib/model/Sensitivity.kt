package dev.bashforgo.walkingpad.lib.model

/** How strongly the belt follows the user in [Mode.AUTO]. */
public enum class Sensitivity(internal val code: UInt?) {
    /** Code 0. */
    NONE(0u),
    HIGH(1u),
    MEDIUM(2u),
    LOW(3u),

    /** A code with no other entry. */
    UNKNOWN(null);

    /** This entry's code; fails if it isn't in [WRITABLE]. */
    internal fun writableCode(): UInt {
        require(this in WRITABLE) { "Can't set sensitivity $this" }
        return checkNotNull(code)
    }

    public companion object {
        /** The sensitivities the treadmill can be set to. */
        public val WRITABLE: Set<Sensitivity> = setOf(HIGH, MEDIUM, LOW)

        internal fun fromCode(code: UInt): Sensitivity =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
