package dev.bashforgo.walkingpad.lib.model

import kotlin.time.Duration

/** The treadmill's live status, as it reports it once per status poll. */
public data class Status(
    val beltState: BeltState,
    /** Not precise: while speeding up it runs well ahead of the real belt speed. */
    val speed: Speed,
    val mode: Mode,
    /**
     * Time on the console's clock for the current workout. It, [distance] and [numberOfSteps] count
     * only while someone walks: on a running belt with no one on it, they freeze.
     */
    val time: Duration,
    val distance: Distance,
    val numberOfSteps: UInt,
    /** The error, [ErrorCode.NONE] when there is none. */
    val errorCode: ErrorCode,
    /** The remote button pressed since the previous status, set in one status per press. */
    val remoteKey: RemoteKey,
) {
    /** Whether a workout is on the counters: time, distance or steps above 0. */
    val hasWorkout: Boolean
        get() {
            val hasTime = time > Duration.ZERO
            val hasDistance = distance.meters > 0u
            val hasSteps = numberOfSteps > 0u
            return hasTime || hasDistance || hasSteps
        }

    /** Whether nothing is going on: the belt neither runs nor counts down, and no [hasWorkout]. */
    val isIdle: Boolean get() = beltState !in BELT_MOVING && !hasWorkout

    /** Whether the start/stop toggle starts the belt: only from ready in manual mode. */
    val canStart: Boolean get() = beltState == BeltState.READY && mode == Mode.MANUAL

    /** Whether the start/stop toggle stops the belt: whenever it runs, in either mode. */
    val canStop: Boolean get() = beltState == BeltState.RUNNING

    /** Whether the treadmill reports an error, [errorCode]. */
    val hasError: Boolean get() = errorCode != ErrorCode.NONE

    /**
     * Whether the treadmill acts on a write of [mode]. It ignores every mode write in child lock,
     * and standby would clear a [hasWorkout], so that is refused too. See [Handrail.canSetMode].
     */
    public fun canSetMode(mode: Mode): Boolean {
        val isInChildLock = this.mode == Mode.CHILD_LOCK
        val wouldClearWorkout = mode == Mode.STANDBY && hasWorkout
        return !isInChildLock && !wouldClearWorkout
    }

    /**
     * Whether the treadmill turns the child lock on or off: not while the belt runs, also while it
     * slows down after a stop, which the status doesn't tell apart. It beeps but ignores the write.
     */
    val canSetChildLock: Boolean get() = beltState != BeltState.RUNNING

    /**
     * Whether a top speed written now applies at once. While the belt runs, the treadmill takes
     * it at the next start.
     */
    val canApplyMaxSpeedsNow: Boolean get() = beltState != BeltState.RUNNING

    /**
     * Whether the belt follows a speed set: only while it runs in manual mode. It also runs while
     * it slows down after a stop, which the status doesn't tell apart.
     */
    val canTakeSpeed: Boolean get() = beltState == BeltState.RUNNING && mode == Mode.MANUAL
}

private val BELT_MOVING = setOf(
    BeltState.RUNNING,
    BeltState.COUNTDOWN_0,
    BeltState.COUNTDOWN_1,
    BeltState.COUNTDOWN_2,
    BeltState.COUNTDOWN_3,
)
