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
 * treadmill acts on, as its status, polled first, tells (see [Status.canSetMode]), otherwise
 * nothing else and [Reply.NotSent]: in child lock only [Mode.STANDBY]. [Mode.AUTO] also needs
 * the handrail down, so it reads that first (see [Handrail.canSetMode]); a treadmill that
 * doesn't report it is taken at its word. [Mode.STANDBY] stops a running belt and **clears the
 * workout**.
 */
public suspend fun Connection.setMode(mode: Mode): Reply<Status> = sendModeIf(mode) { true }

/**
 * Takes the treadmill out of standby into manual mode and returns its reply. The child lock
 * outlasts standby: if it was on, the treadmill leaves standby into child lock instead.
 * Otherwise sends nothing and returns [Reply.NotSent].
 */
public suspend fun Connection.powerOn(): Reply<Status> =
    sendModeIf(Mode.MANUAL) { status -> status.mode == Mode.STANDBY }

/**
 * [setMode] to [Mode.STANDBY], also in child lock, unless it's in standby already: then it sends
 * nothing and returns [Reply.NotSent]. In standby the treadmill reports the child lock off, but
 * keeps it for [powerOn].
 */
public suspend fun Connection.powerOff(): Reply<Status> =
    sendModeIf(Mode.STANDBY) { status -> status.mode != Mode.STANDBY }

/** [powerOn] from standby, else [powerOff]. Returns the treadmill's reply. */
public suspend fun Connection.togglePower(): Reply<Status> = status().then { status ->
    exchangeStatus(modeRequest(if (status.mode == Mode.STANDBY) Mode.MANUAL else Mode.STANDBY))
}

/** The path of every checked mode write: [setMode]'s checks, and [condition] on the status. */
private suspend fun Connection.sendModeIf(
    mode: Mode,
    condition: (Status) -> Boolean,
): Reply<Status> = isHandrailOk(mode).then { isHandrailOk ->
    sendIf(modeRequest(mode), ::parseStatus) { status ->
        condition(status) && status.canSetMode(mode) && isHandrailOk
    }
}

/** Only auto mode depends on the handrail, so other modes don't pay for the read. */
private suspend fun Connection.isHandrailOk(mode: Mode): Reply<Boolean> = if (mode == Mode.AUTO) {
    properties(setOf(Property.HANDRAIL)).map { values ->
        values[Property.HANDRAIL]?.canSetMode(mode) ?: true
    }
} else {
    Reply.Received(true)
}
