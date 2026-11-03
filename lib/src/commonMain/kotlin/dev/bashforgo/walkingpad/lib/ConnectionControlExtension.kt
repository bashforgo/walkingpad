package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.modeRequest
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.speedRequest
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
 * console. For a checked speed, see [setSafeSpeed]. [Reply.Received] once written.
 */
public suspend fun Connection.setSpeed(speed: Speed): Reply<Unit> = enqueue(speedRequest(speed))

/** [setSpeed], but fails without sending anything if [speed] is outside [limits]. */
public suspend fun Connection.setSafeSpeed(speed: Speed, limits: Limits): Reply<Unit> {
    require(speed in limits) { "$speed is outside $limits" }
    return setSpeed(speed)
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
 * front of it, whatever the startup type. See also [powerOn] and [powerOff]. [Reply.Received] once
 * written.
 */
public suspend fun Connection.setMode(mode: Mode): Reply<Unit> = enqueue(modeRequest(mode))

/**
 * Wakes the treadmill from standby into manual mode and returns its reply.
 * Otherwise sends nothing and returns [Reply.NotSent].
 */
public suspend fun Connection.powerOn(): Reply<Status> =
    sendIf(modeRequest(Mode.MANUAL), ::parseStatus) { status -> status.mode == Mode.STANDBY }

/**
 * Puts the treadmill into standby and returns its reply; this stops a running belt and
 * **clears the workout** (see [setMode]). Sends nothing and returns [Reply.NotSent] if it's in
 * standby already.
 */
public suspend fun Connection.powerOff(): Reply<Status> =
    sendIf(modeRequest(Mode.STANDBY), ::parseStatus) { status -> status.mode != Mode.STANDBY }

/** [powerOn] from standby, else [powerOff]. Returns the treadmill's reply. */
public suspend fun Connection.togglePower(): Reply<Status> = status().then { status ->
    exchangeStatus(modeRequest(if (status.mode == Mode.STANDBY) Mode.MANUAL else Mode.STANDBY))
}
