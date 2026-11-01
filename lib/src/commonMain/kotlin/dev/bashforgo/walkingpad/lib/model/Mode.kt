package dev.bashforgo.walkingpad.lib.model

/** How the belt speed is controlled. */
public enum class Mode(internal val code: UInt?) {
    /** The belt follows the user's position on it. */
    AUTO(0u),

    /** The belt runs at the speed it's given. */
    MANUAL(1u),

    /** Soft powered off; see `BeltState.STANDBY`. */
    STANDBY(2u),

    /** Meaning unknown. */
    NEWER(3u),

    /** While the belt calibrates. */
    CALIBRATION(4u),

    /**
     * While the child lock is on. The treadmill ignores the remote and the
     * start/stop toggle.
     */
    CHILD_LOCK(5u),

    /** A code with no other entry. */
    UNKNOWN(null);

    /** This entry's code; fails if it isn't in [WRITABLE]. */
    internal fun writableCode(): UInt {
        require(this in WRITABLE) { "Can't set mode $this" }
        return checkNotNull(code)
    }

    public companion object {
        /** The modes the treadmill can be set to. */
        public val WRITABLE: Set<Mode> = setOf(AUTO, MANUAL, STANDBY)

        internal fun fromCode(code: UInt): Mode = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
