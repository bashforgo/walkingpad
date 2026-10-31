package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.modeRequest
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.speedRequest
import dev.bashforgo.walkingpad.lib.frames.startStopRequest
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.withTimeoutOrNull

private val REPLY_TIMEOUT = 3.seconds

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
    write(speedRequest(speed))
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
    write(modeRequest(mode))
}

/**
 * Sends the start/stop toggle, as the remote's start/stop key does. The treadmill beeps and
 * answers with a [Status] whose [Status.remoteKey] is [RemoteKey.STOP], whatever the toggle did:
 * - ready in manual mode, it starts the belt (countdown, then up to the startup speed);
 * - running, in either mode, it stops the belt;
 * - in any other state it does nothing: ready or stopped in auto mode, standby, safety pin out,
 *   child lock on.
 *
 * See also [start] and [stop].
 */
public suspend fun WalkingPad.toggleStartStop() {
    write(startStopRequest)
}

/**
 * Starts the belt if it's ready in manual mode, with [toggleStartStop], and returns the
 * treadmill's answer. Otherwise sends nothing and returns null.
 */
public suspend fun WalkingPad.start(): Status? =
    sendIf(startStopRequest) { it.beltState == BeltState.READY && it.mode == Mode.MANUAL }

/**
 * Stops the belt if it's running, with [toggleStartStop], and returns the treadmill's answer.
 * Otherwise sends nothing and returns null.
 */
public suspend fun WalkingPad.stop(): Status? =
    sendIf(startStopRequest) { it.beltState == BeltState.RUNNING }

/**
 * Wakes the treadmill from standby into manual mode and returns its answer.
 * Otherwise sends nothing and returns null.
 */
public suspend fun WalkingPad.powerOn(): Status? =
    sendIf(modeRequest(Mode.MANUAL)) { it.mode == Mode.STANDBY }

/**
 * Puts the treadmill into standby and returns its answer; this stops a running belt and
 * **clears the workout** (see [setMode]). Sends nothing and returns null if it's in standby
 * already.
 */
public suspend fun WalkingPad.powerOff(): Status? =
    sendIf(modeRequest(Mode.STANDBY)) { it.mode != Mode.STANDBY }

/** [powerOn] from standby, else [powerOff]. Returns the treadmill's answer. */
public suspend fun WalkingPad.togglePower(): Status {
    val status = exchange(statusRequest)
    return exchange(modeRequest(if (status.mode == Mode.STANDBY) Mode.MANUAL else Mode.STANDBY))
}

// The treadmill answers every control frame with a status frame, as it does a status poll.
private suspend fun WalkingPad.sendIf(request: ByteArray, condition: (Status) -> Boolean): Status? =
    if (condition(exchange(statusRequest))) exchange(request) else null

private suspend fun WalkingPad.exchange(request: ByteArray): Status =
    withTimeoutOrNull(REPLY_TIMEOUT) {
        replies.onSubscription { write(request) }.mapNotNull(::parseStatus).first()
    } ?: error("No status reply within $REPLY_TIMEOUT")
