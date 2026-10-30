package dev.bashforgo.walkingpad.treadmill

/** How the belt is started. */
public enum class StartupType(internal val code: UInt?) {
    /** With the remote or the app. */
    REMOTE_CONTROL(0u),

    /** By stepping on the belt. */
    INTELLIGENT(1u),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: UInt): StartupType = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
