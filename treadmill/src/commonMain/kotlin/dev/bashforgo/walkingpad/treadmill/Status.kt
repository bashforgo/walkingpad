package dev.bashforgo.walkingpad.treadmill

import kotlin.time.Duration

/** The treadmill's live status, as it reports it once per status poll. */
public data class Status(
    val beltState: BeltState,
    /** Not precise: while speeding up it runs well ahead of the real belt speed. */
    val speed: Speed,
    val mode: Mode,
    /** Time on the console's clock for the current workout. */
    val time: Duration,
    val distanceMeters: Int,
    val steps: Int,
    /** Raw fault code; 0 when there is no fault. */
    val errorCode: Int,
    /** The remote button pressed since the previous status, set in one status per press. */
    val remoteKey: RemoteKey
)

/** What the belt is doing. */
public enum class BeltState(internal vararg val codes: Int) {
    READY(0),
    RUNNING(1),
    PAUSED(2),
    STOPPED(3),

    /**
     * Soft powered off, with the treadmill's power button or after some idle time, as seen on the
     * R2; this resets the workout counters. Not an error by itself:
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

    /** The safety pin is out (seen as `0xFF` on the R2). */
    LOCK_OFF(11, 0xFF),

    /** A code with no other entry. */
    UNKNOWN
}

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
    UNKNOWN(null)
}

/** A button on the treadmill's remote. */
public enum class RemoteKey(internal val code: Int?) {
    NONE(0x00),
    MODE(0x01),
    UP(0x02),
    STOP(0x03),
    DOWN(0x04),
    LONG_PRESS_MODE(0x81),

    /** A code with no other entry. */
    UNKNOWN(null)
}
