package dev.bashforgo.walkingpad.lib.model

import kotlin.time.Duration

/** The treadmill's live status, as it reports it once per status poll. */
public data class Status(
    val beltState: BeltState,
    /** Not precise: while speeding up it runs well ahead of the real belt speed. */
    val speed: Speed,
    val mode: Mode,
    /** Time on the console's clock for the current workout. */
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
        get() = time > Duration.ZERO || distance.meters > 0u || numberOfSteps > 0u

    /** Whether nothing is going on: the belt neither runs nor counts down, and no [hasWorkout]. */
    val isIdle: Boolean get() = beltState !in BELT_MOVING && !hasWorkout

    /** Whether the start/stop toggle starts the belt: only from ready in manual mode. */
    val canStart: Boolean get() = beltState == BeltState.READY && mode == Mode.MANUAL

    /** Whether the start/stop toggle stops the belt: whenever it runs, in either mode. */
    val canStop: Boolean get() = beltState == BeltState.RUNNING

    /**
     * Whether the belt follows a speed set: only while it runs in manual mode. It also runs while
     * it slows down after a stop, which the status doesn't tell apart.
     */
    val takesSpeed: Boolean get() = beltState == BeltState.RUNNING && mode == Mode.MANUAL
}

private val BELT_MOVING = setOf(
    BeltState.RUNNING,
    BeltState.COUNTDOWN_0,
    BeltState.COUNTDOWN_1,
    BeltState.COUNTDOWN_2,
    BeltState.COUNTDOWN_3,
)
