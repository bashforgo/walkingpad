package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.modeRequest
import dev.bashforgo.walkingpad.lib.frames.speedRequest
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status

/**
 * Sets the belt [speed], checking only that it fits in a frame (0 to 25.5 km/h). The treadmill
 * beeps, and while running in manual mode ramps to it within a few seconds. It caps the speed at
 * the top walking speed with the handrail down, else at the top speed. Below the minimum speed it
 * stops the belt.
 * In any other state, or in auto mode, it ignores the speed. It never starts the belt.
 *
 * At the lowest speeds, [Status.speed] can read higher than the speed set and shown on the
 * console. For a checked speed, see [setSafeSpeed].
 */
public suspend fun WalkingPad.setSpeed(speed: Speed) {
    enqueue(speedRequest(speed))
}

/** [setSpeed], but fails without sending anything if [speed] is outside [limits]. */
public suspend fun WalkingPad.setSafeSpeed(speed: Speed, limits: Limits) {
    require(speed in limits) { "$speed is outside $limits" }
    setSpeed(speed)
}

/**
 * Sets the [mode]: [Mode.AUTO], [Mode.MANUAL] or [Mode.STANDBY]. The treadmill beeps and
 * switches in any state, also with the safety pin out:
 * - [Mode.STANDBY] is the soft power-off. It stops a running belt and **clears the workout**
 *   (time, distance and steps).
 * - [Mode.AUTO] and [Mode.MANUAL] wake the treadmill from standby to ready. A running belt keeps
 *   its speed.
 *
 * It never starts the belt itself, but in auto mode the belt starts when someone steps to the
 * front of it, whatever the startup type. See also [powerOn] and [powerOff].
 */
public suspend fun WalkingPad.setMode(mode: Mode) {
    enqueue(modeRequest(mode))
}

/**
 * Wakes the treadmill from standby into manual mode and returns its reply.
 * Otherwise sends nothing and returns null.
 */
public suspend fun WalkingPad.powerOn(): Status? =
    sendIf(modeRequest(Mode.MANUAL)) { status -> status.mode == Mode.STANDBY }

/**
 * Puts the treadmill into standby and returns its reply; this stops a running belt and
 * **clears the workout** (see [setMode]). Sends nothing and returns null if it's in standby
 * already.
 */
public suspend fun WalkingPad.powerOff(): Status? =
    sendIf(modeRequest(Mode.STANDBY)) { status -> status.mode != Mode.STANDBY }

/** [powerOn] from standby, else [powerOff]. Returns the treadmill's reply. */
public suspend fun WalkingPad.togglePower(): Status {
    val status = exchangeStatus(statusRequest)
    return exchangeStatus(
        modeRequest(if (status.mode == Mode.STANDBY) Mode.MANUAL else Mode.STANDBY)
    )
}
