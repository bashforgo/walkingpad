package dev.bashforgo.walkingpad.treadmill

/** How the belt speed is controlled. */
public enum class Mode(internal val code: Int?) {
    /** The belt follows the user's position on it. */
    AUTO(0),

    /** The belt runs at the speed it's given. */
    MANUAL(1),
    STANDBY(2),

    /** Meaning unknown. */
    NEWER(3),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: Int): Mode = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
