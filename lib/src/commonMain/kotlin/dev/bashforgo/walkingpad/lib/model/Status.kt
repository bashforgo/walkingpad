package dev.bashforgo.walkingpad.lib.model

import kotlin.time.Duration

/** The treadmill's live status, as it reports it once per status poll. */
public data class Status(
    val beltState: BeltState,
    /** Not precise: while speeding up it runs well ahead of the real belt speed. */
    val speed: Speed,
    val mode: Mode,
    /**
     * The current workout's duration on the console's clock. It, [distance] and [numberOfSteps]
     * count only while someone walks: on a running belt with no one on it, they freeze.
     */
    val duration: Duration,
    val distance: Distance,
    val numberOfSteps: UInt,
    /** The error, [ErrorCode.NONE] when there is none. */
    val errorCode: ErrorCode,
    /** The remote button pressed since the previous status, set in one status per press. */
    val remoteKey: RemoteKey,
) {
    /** Whether a workout is on the counters: duration, distance or steps above 0. */
    val hasWorkout: Boolean
        get() {
            val hasDuration = duration > Duration.ZERO
            val hasDistance = distance.tensOfMeters > 0u
            val hasSteps = numberOfSteps > 0u
            return hasDuration || hasDistance || hasSteps
        }

    /** Whether nothing is going on: the belt neither runs nor counts down, and no [hasWorkout]. */
    val isIdle: Boolean get() = beltState !in RUNNING_OR_COUNTING_DOWN && !hasWorkout

    /**
     * Whether the belt moves: while it runs, and in the stopped or paused status that sometimes
     * ends a ramp-down after a stop, at 0.8 km/h, before ready.
     */
    val isBeltMoving: Boolean
        get() = when (beltState) {
            BeltState.RUNNING -> true
            BeltState.PAUSED, BeltState.STOPPED -> speed.tenths > 0u
            else -> false
        }

    /** Whether the start/stop toggle starts the belt: only from ready in manual mode. */
    val canStart: Boolean get() = beltState == BeltState.READY && mode == Mode.MANUAL

    /** Whether the start/stop toggle stops the belt: whenever it runs, in either mode. */
    val canStop: Boolean get() = beltState == BeltState.RUNNING

    /** Whether the treadmill reports an error, [errorCode]. */
    val hasError: Boolean get() = errorCode != ErrorCode.NONE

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
     * True for a ramp-down's last stopped or paused status ([isBeltMoving]): not tried there.
     */
    val canSetChildLock: Boolean get() = beltState != BeltState.RUNNING

    /**
     * Whether a top speed written now applies at once. While the belt runs, the treadmill takes
     * it at the next start. True for a ramp-down's last stopped or paused status ([isBeltMoving]):
     * not tried there.
     */
    val canApplyMaxSpeedsNow: Boolean get() = beltState != BeltState.RUNNING

    /**
     * Whether the belt follows a speed set: only while it runs in manual mode. It also runs while
     * it slows down after a stop, which the status doesn't tell apart until its last step.
     */
    val canTakeSpeed: Boolean get() = beltState == BeltState.RUNNING && mode == Mode.MANUAL
}

private val RUNNING_OR_COUNTING_DOWN = setOf(
    BeltState.RUNNING,
    BeltState.COUNTDOWN_0,
    BeltState.COUNTDOWN_1,
    BeltState.COUNTDOWN_2,
    BeltState.COUNTDOWN_3,
)
