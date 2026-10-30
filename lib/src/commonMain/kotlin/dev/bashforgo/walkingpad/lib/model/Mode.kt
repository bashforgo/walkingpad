package dev.bashforgo.walkingpad.lib.model

/** How the belt speed is controlled. */
public enum class Mode(internal val code: UInt?) {
    /** The belt follows the user's position on it. */
    AUTO(0u),

    /** The belt runs at the speed it's given. */
    MANUAL(1u),
    STANDBY(2u),

    /** Meaning unknown. */
    NEWER(3u),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: UInt): Mode = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
