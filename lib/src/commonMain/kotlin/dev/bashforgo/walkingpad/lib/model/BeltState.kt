package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/** What the belt is doing. */
public enum class BeltState(internal val codes: Set<UInt> = emptySet()) {
    READY(0u),
    RUNNING(1u),

    /** Seen only as the last step of some ramp-downs after a stop, at 0.8 km/h, before [READY]. */
    PAUSED(2u),

    /**
     * Held after a stop in auto mode, at speed 0. Also the last step of some ramp-downs after a
     * stop in manual mode, at 0.8 km/h, before [READY].
     */
    STOPPED(3u),

    /**
     * Soft powered off, with the treadmill's power button (ignored while the belt runs), a mode
     * write or after some minutes ready; this
     * resets the workout counters. Polling the status doesn't keep the treadmill out of it, and
     * it comes straight from ready, with no [SLEEP] first. Not an error by itself:
     * [Status.errorCode] tells one.
     */
    STANDBY(4u),
    SLEEP(5u),

    /** The countdown before the belt starts, one step per second: 3, 2, 1, 0, then [RUNNING]. */
    COUNTDOWN_0(6u),

    /**
     * Also the cooldown for 30 min after a 2 h workout: held at speed 0 with the counters frozen,
     * until it turns [READY] with the counters reset. Only its duration tells it from the
     * countdown; the treadmill doesn't report how long is left.
     */
    COUNTDOWN_1(7u),
    COUNTDOWN_2(8u),
    COUNTDOWN_3(9u),

    /** Code 10, meaning unknown. */
    OTHER(10u),

    /**
     * The safety pin is out (sent as `0xFF`); code 11
     * means the same.
     */
    SAFETY_PIN_OUT(setOf(11u, 0xFFu)),

    /** A code with no other entry. */
    UNKNOWN,

    ;

    constructor(code: UInt) : this(setOf(code))

    /** Whether this is a countdown step, [COUNTDOWN_3] to [COUNTDOWN_0], or the cooldown. */
    public val isCountdown: Boolean get() = this in COUNTDOWN

    internal companion object {
        fun fromCode(code: UInt): BeltState = entryOf(code, UNKNOWN, BeltState::codes)

        fun fromByte(byte: Byte): BeltState = fromCode(UInt.fromByte(byte))

        fun fromBytes(bytes: List<Byte>): BeltState = fromCode(UInt.fromBytes(bytes))
    }
}

private val COUNTDOWN = setOf(
    BeltState.COUNTDOWN_3,
    BeltState.COUNTDOWN_2,
    BeltState.COUNTDOWN_1,
    BeltState.COUNTDOWN_0,
)
