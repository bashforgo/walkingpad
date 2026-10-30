package dev.bashforgo.walkingpad.treadmill

/** What the belt is doing. */
public enum class BeltState(internal vararg val codes: Int) {
    READY(0),
    RUNNING(1),
    PAUSED(2),
    STOPPED(3),

    /**
     * Soft powered off, with the treadmill's power button or after some idle time; this resets
     * the workout counters. Not an error by itself:
     * [Status.errorCode] tells one.
     */
    STANDBY(4),
    SLEEP(5),

    /** The countdown before the belt starts, one step per second: 3, 2, 1, 0, then [RUNNING]. */
    COUNTDOWN_0(6),
    COUNTDOWN_1(7),
    COUNTDOWN_2(8),
    COUNTDOWN_3(9),

    /** Code 10, meaning unknown. */
    OTHER(10),

    /** The safety pin is out (sent as `0xFF`). */
    LOCK_OFF(11, 0xFF),

    /** A code with no other entry. */
    UNKNOWN;

    internal companion object {
        fun fromCode(code: Int): BeltState = entries.firstOrNull { code in it.codes } ?: UNKNOWN
    }
}
