package dev.bashforgo.walkingpad.lib.model

import kotlin.time.Duration

/**
 * The treadmill's live status, as it reports it once per status poll. Its predicates are only
 * what the library's requests check to do what their names say.
 */
public data class Status(
    val beltState: BeltState,
    /** Not precise: while speeding up it runs well ahead of the real belt speed. */
    val speed: Speed,
    val mode: Mode,
    /**
     * The current workout's duration on the treadmill's clock. It, [distance] and [numberOfSteps]
     * count only while someone is on the belt: on a running belt with no one on it, they freeze.
     */
    val duration: Duration,
    val distance: Distance,
    val numberOfSteps: UInt,
    /** The error, [ErrorCode.NONE] when there is none. */
    val errorCode: ErrorCode,
    /** The remote button pressed since the previous status, set in one status per press. */
    val remoteKey: RemoteKey,
) {
    /** Whether the start/stop toggle starts the belt: only from ready in manual mode. */
    val canStart: Boolean get() = beltState == BeltState.READY && mode == Mode.MANUAL

    /** Whether the start/stop toggle stops the belt: whenever it runs, in either mode. */
    val canStop: Boolean get() = beltState == BeltState.RUNNING

    /**
     * Whether the treadmill acts on a write of [mode]: in child lock it ignores every mode write
     * but standby. See [Handrail.canSetMode].
     */
    public fun canSetMode(mode: Mode): Boolean {
        val isInChildLock = this.mode == Mode.CHILD_LOCK
        return mode == Mode.STANDBY || !isInChildLock
    }

    /**
     * Whether the treadmill turns the child lock on or off: not while the belt runs, also while it
     * slows down after a stop, which the status doesn't tell apart. It beeps but ignores the write.
     * True for a ramp-down's last stopped or `PAUSED` status, at 0.8 km/h: not tried there.
     */
    val canSetChildLock: Boolean get() = beltState != BeltState.RUNNING
}
