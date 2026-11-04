package dev.bashforgo.walkingpad.lib.unchecked

import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.enqueue
import dev.bashforgo.walkingpad.lib.frames.startStopRequest
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.toggleStartStop

/**
 * Sends the start/stop toggle unchecked, as the remote's start/stop key does. The treadmill
 * beeps and replies with a [Status] whose [Status.remoteKey] is [RemoteKey.STOP], whatever the
 * toggle did:
 * - ready in manual mode, it starts the belt (countdown, then up to the startup speed);
 * - running, in either mode, it stops the belt;
 * - in any other state it does nothing: ready or stopped in auto mode, standby, safety pin out,
 *   child lock on.
 *
 * Two toggles queued at the same time are sent once. See also [Connection.toggleStartStop].
 * [Reply.Received] once written.
 */
public suspend fun UncheckedConnection.toggleStartStop(): Reply<Unit> =
    connection.enqueue(startStopRequest)
