package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.startStopRequest
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status

/**
 * [start] if the belt is ready in manual mode, [stop] if it's running, and returns the
 * treadmill's reply. Otherwise sends nothing and returns [Reply.NotSent]. Two calls close
 * together act once: both see the same state, so both want the same change.
 */
public suspend fun Connection.toggleStartStop(): Reply<Status> =
    sendIf(startStopRequest, ::parseStatus) { status -> canStart(status) || canStop(status) }

/**
 * Sends the start/stop toggle unchecked, as the remote's start/stop key does. The treadmill
 * beeps and replies with a [Status] whose [Status.remoteKey] is [RemoteKey.STOP], whatever the
 * toggle did:
 * - ready in manual mode, it starts the belt (countdown, then up to the startup speed);
 * - running, in either mode, it stops the belt;
 * - in any other state it does nothing: ready or stopped in auto mode, standby, safety pin out,
 *   child lock on.
 *
 * Two toggles queued at the same time are sent once. See also [toggleStartStop]. [Reply.Received]
 * once written.
 */
public suspend fun Connection.rawToggleStartStop(): Reply<Unit> = enqueue(startStopRequest)

/**
 * Starts the belt if it's ready in manual mode, with [toggleStartStop], and returns the
 * treadmill's reply. Otherwise sends nothing and returns [Reply.NotSent].
 */
public suspend fun Connection.start(): Reply<Status> =
    sendIf(startStopRequest, ::parseStatus, ::canStart)

/**
 * Stops the belt if it's running, with [toggleStartStop], and returns the treadmill's reply.
 * Otherwise sends nothing and returns [Reply.NotSent].
 */
public suspend fun Connection.stop(): Reply<Status> =
    sendIf(startStopRequest, ::parseStatus, ::canStop)

private fun canStart(status: Status) =
    status.beltState == BeltState.READY && status.mode == Mode.MANUAL

private fun canStop(status: Status) = status.beltState == BeltState.RUNNING
