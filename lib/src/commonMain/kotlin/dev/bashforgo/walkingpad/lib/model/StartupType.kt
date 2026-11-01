package dev.bashforgo.walkingpad.lib.model

/** How the belt is started. */
public enum class StartupType(internal val code: UInt?) {
    /** With the remote or the app. */
    REMOTE_CONTROL(0u),

    /** By stepping on the belt. */
    INTELLIGENT(1u),

    /** A code with no other entry. */
    UNKNOWN(null);

    /** This entry's code; fails if it isn't in [WRITABLE]. */
    internal fun writableCode(): UInt {
        require(this in WRITABLE) { "Can't set startup type $this" }
        return checkNotNull(code)
    }

    public companion object {
        /** The startup types the treadmill can be set to. */
        public val WRITABLE: Set<StartupType> = setOf(REMOTE_CONTROL, INTELLIGENT)

        internal fun fromCode(code: UInt): StartupType =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
