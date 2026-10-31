package dev.bashforgo.walkingpad.lib.model

/** A button on the treadmill's remote. */
public enum class RemoteKey(internal val code: UInt?) {
    NONE(0x00u),
    MODE(0x01u),
    UP(0x02u),
    STOP(0x03u),
    DOWN(0x04u),
    LONG_PRESS_MODE(0x81u),

    /** Not a remote button: the treadmill's answer to starting the belt calibration. */
    CALIBRATION(0x11u),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: UInt): RemoteKey = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
