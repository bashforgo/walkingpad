package dev.bashforgo.walkingpad.lib.model

/** What the belt is doing. */
public enum class BeltState(internal val code: UInt?, internal val otherCode: UInt? = null) {
    READY(0u),
    RUNNING(1u),
    PAUSED(2u),
    STOPPED(3u),

    /**
     * Soft powered off, with the treadmill's power button or after some minutes ready; this
     * resets the workout counters. Polling the status doesn't keep the treadmill out of it, and
     * it comes straight from ready, with no [SLEEP] first. Not an error by itself:
     * [Status.errorCode] tells one.
     */
    STANDBY(4u),
    SLEEP(5u),

    /** The countdown before the belt starts, one step per second: 3, 2, 1, 0, then [RUNNING]. */
    COUNTDOWN_0(6u),
    COUNTDOWN_1(7u),
    COUNTDOWN_2(8u),
    COUNTDOWN_3(9u),

    /** Code 10, meaning unknown. */
    OTHER(10u),

    /** The safety pin is out (sent as `0xFF`). */
    LOCK_OFF(11u, 0xFFu),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: UInt): BeltState =
            entries.firstOrNull { code == it.code || code == it.otherCode } ?: UNKNOWN
    }
}
