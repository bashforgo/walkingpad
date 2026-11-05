package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.modeRequest
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.unchecked.UncheckedConnection
import dev.bashforgo.walkingpad.lib.unchecked.setMode
import dev.bashforgo.walkingpad.lib.unchecked.setSpeed
import dev.bashforgo.walkingpad.lib.unchecked.unchecked

/**
 * [UncheckedConnection.setSpeed], but fails without sending anything if [speed] is outside
 * [limits].
 */
public suspend fun Connection.setSpeed(speed: Speed, limits: Limits): Reply<Unit> {
    limits.requireContains(speed)
    return unchecked.setSpeed(speed)
}

/**
 * [UncheckedConnection.setMode] and returns the treadmill's reply, but sends only what the
 * treadmill acts on, otherwise nothing else and [Reply.NotSent] (see [Status.canSetMode]):
 * nothing in child lock, [Mode.STANDBY] only if its status, polled first, shows no workout to
 * clear (time, distance and steps at 0). [Mode.AUTO] also needs the handrail down, so it reads
 * that first (see [Handrail.canSetMode]); a treadmill that doesn't report it is taken at its
 * word. [Mode.MANUAL] is sent whatever the workout. To end a workout, see [powerOff].
 */
public suspend fun Connection.setMode(mode: Mode): Reply<Status> =
    isHandrailOk(mode).then { isHandrailOk ->
        sendIf(modeRequest(mode), ::parseStatus) { status ->
            status.canSetMode(mode) && isHandrailOk
        }
    }

// Only auto mode depends on the handrail, so other modes don't pay for the read.
private suspend fun Connection.isHandrailOk(mode: Mode): Reply<Boolean> = if (mode == Mode.AUTO) {
    properties(setOf(Property.HANDRAIL)).map { values ->
        values[Property.HANDRAIL]?.canSetMode(mode) ?: true
    }
} else {
    Reply.Received(true)
}

/**
 * Wakes the treadmill from standby into manual mode and returns its reply.
 * Otherwise sends nothing and returns [Reply.NotSent].
 */
public suspend fun Connection.powerOn(): Reply<Status> =
    sendIf(modeRequest(Mode.MANUAL), ::parseStatus) { status -> status.mode == Mode.STANDBY }

/**
 * Puts the treadmill into standby and returns its reply; this stops a running belt and
 * **clears the workout** (see [UncheckedConnection.setMode]). Sends nothing and returns
 * [Reply.NotSent] if it's in standby already.
 */
public suspend fun Connection.powerOff(): Reply<Status> =
    sendIf(modeRequest(Mode.STANDBY), ::parseStatus) { status -> status.mode != Mode.STANDBY }

/** [powerOn] from standby, else [powerOff]. Returns the treadmill's reply. */
public suspend fun Connection.togglePower(): Reply<Status> = status().then { status ->
    exchangeStatus(modeRequest(if (status.mode == Mode.STANDBY) Mode.MANUAL else Mode.STANDBY))
}
