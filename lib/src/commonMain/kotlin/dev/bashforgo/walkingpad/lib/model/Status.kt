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
    /** Raw fault code; 0 when there is no fault. */
    val errorCode: UInt,
    /** The remote button pressed since the previous status, set in one status per press. */
    val remoteKey: RemoteKey
) {
    /** Whether a workout is on the counters: time, distance or steps above 0. */
    val hasWorkout: Boolean
        get() = time > Duration.ZERO || distance.meters > 0u || numberOfSteps > 0u

    /** Whether nothing is going on: the belt neither runs nor counts down, and no [hasWorkout]. */
    val isIdle: Boolean get() = beltState !in BELT_MOVING && !hasWorkout
}

private val BELT_MOVING = setOf(
    BeltState.RUNNING,
    BeltState.COUNTDOWN_0,
    BeltState.COUNTDOWN_1,
    BeltState.COUNTDOWN_2,
    BeltState.COUNTDOWN_3
)
