package dev.bashforgo.walkingpad.lib.unchecked

import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.enqueue
import dev.bashforgo.walkingpad.lib.frames.modeRequest
import dev.bashforgo.walkingpad.lib.frames.speedRequest
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.powerOff
import dev.bashforgo.walkingpad.lib.powerOn
import dev.bashforgo.walkingpad.lib.setMode
import dev.bashforgo.walkingpad.lib.setSpeed

/**
 * Sets the belt [speed], checking only that it fits in a frame (0 to 25.5 km/h). The treadmill
 * beeps, and while running in manual mode ramps to it within a few seconds. It caps the speed at
 * the max walking speed setting with the handrail down, else at the max speed setting. Below the
 * minimum speed it stops the belt.
 * In any other state, or in auto mode, it ignores the speed. It never starts the belt.
 *
 * At the lowest speeds, [Status.speed] can be higher than the speed set and shown on the
 * panel. For a checked speed, see [Connection.setSpeed]. [Reply.Received] once written.
 */
public suspend fun UncheckedConnection.setSpeed(speed: Speed): Reply<Unit> =
    connection.enqueue(speedRequest(speed))

/**
 * Sets the [mode]:[Mode.AUTO], [Mode.MANUAL] or [Mode.STANDBY]. The treadmill beeps and
 * switches in any state, also with the safety pin out, but refuses [Mode.AUTO] while the handrail
 * is up ([Property.HANDRAIL]), as it does from the remote.
 * - [Mode.STANDBY] is the soft power-off. It stops a running belt and **clears the workout**
 *   (duration, distance and steps).
 * - [Mode.AUTO] and [Mode.MANUAL] take the treadmill out of standby to ready. A running belt
 *   keeps its speed.
 *
 * It never starts the belt itself, but in auto mode the belt starts when someone steps to the
 * front of it, whatever the startup type. See also [Connection.setMode], [powerOn] and
 * [powerOff]. [Reply.Received] once written.
 */
public suspend fun UncheckedConnection.setMode(mode: Mode): Reply<Unit> =
    connection.enqueue(modeRequest(mode))
