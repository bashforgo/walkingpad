package dev.bashforgo.walkingpad.treadmill

/** A button on the treadmill's remote. */
public enum class RemoteKey(internal val code: Int?) {
    NONE(0x00),
    MODE(0x01),
    UP(0x02),
    STOP(0x03),
    DOWN(0x04),
    LONG_PRESS_MODE(0x81),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: Int): RemoteKey = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
