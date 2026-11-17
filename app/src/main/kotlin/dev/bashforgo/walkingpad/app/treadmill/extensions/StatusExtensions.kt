package dev.bashforgo.walkingpad.app.treadmill.extensions

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration

/** Whether a workout is on the counters: duration, distance or steps above 0. */
val Status.hasWorkout: Boolean
    get() {
        val hasDuration = duration > Duration.ZERO
        val hasDistance = distance.tensOfMeters > 0u
        val hasSteps = numberOfSteps > 0u
        return hasDuration || hasDistance || hasSteps
    }

/** Whether nothing is going on: the belt neither runs nor counts down, and no [hasWorkout]. */
val Status.isIdle: Boolean get() = beltState !in RUNNING_OR_COUNTING_DOWN && !hasWorkout

private val RUNNING_OR_COUNTING_DOWN = setOf(
    BeltState.RUNNING,
    BeltState.COUNTDOWN_0,
    BeltState.COUNTDOWN_1,
    BeltState.COUNTDOWN_2,
    BeltState.COUNTDOWN_3,
)

/**
 * Whether the belt moves: while it runs, and in the stopped or `PAUSED` status that sometimes
 * ends a ramp-down after a stop, at 0.8 km/h, before ready.
 */
val Status.isBeltMoving: Boolean
    get() = when (beltState) {
        BeltState.RUNNING -> true
        BeltState.PAUSED, BeltState.STOPPED -> speed.tenths > 0u
        else -> false
    }

/** Whether the treadmill reports an error, [Status.errorCode]. */
val Status.hasError: Boolean get() = errorCode != ErrorCode.NONE

/**
 * Whether a max speed setting written now applies at once. While the belt runs, the treadmill
 * takes it at the next start. True for a ramp-down's last stopped or `PAUSED` status
 * ([isBeltMoving]): not tried there.
 */
val Status.canApplyMaximumSpeedSettingsNow: Boolean get() = beltState != BeltState.RUNNING

/**
 * Whether the belt follows a speed set: only while it runs in manual mode. It also runs while it
 * slows down after a stop, which the status doesn't tell apart until its last step.
 */
val Status.canTakeSpeed: Boolean get() = beltState == BeltState.RUNNING && mode == Mode.MANUAL

/**
 * Whether a device info request now keeps the workout: while the belt runs, or with no workout
 * to end. Stopped, the request ends it: its counters go to 0.
 */
val Status.canAskDeviceInfo: Boolean
    get() {
        val isBeltRunning = beltState == BeltState.RUNNING
        return isBeltRunning || !hasWorkout
    }
