package dev.bashforgo.walkingpad.treadmill

/** How the belt is started. */
public enum class StartupType(internal val code: Int?) {
    /** With the remote or the app. */
    REMOTE_CONTROL(0),

    /** By stepping on the belt. */
    INTELLIGENT(1),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: Int): StartupType = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
