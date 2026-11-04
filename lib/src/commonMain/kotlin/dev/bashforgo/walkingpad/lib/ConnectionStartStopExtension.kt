package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.startStopRequest
import dev.bashforgo.walkingpad.lib.model.Status

/**
 * [start] if the belt is ready in manual mode, [stop] if it's running, and returns the
 * treadmill's reply. Otherwise sends nothing and returns [Reply.NotSent]. Two calls close
 * together act once: both see the same state, so both want the same change.
 */
public suspend fun Connection.toggleStartStop(): Reply<Status> =
    sendIf(startStopRequest, ::parseStatus) { status -> status.canStart || status.canStop }

/**
 * Starts the belt if it's ready in manual mode, with [toggleStartStop], and returns the
 * treadmill's reply. Otherwise sends nothing and returns [Reply.NotSent].
 */
public suspend fun Connection.start(): Reply<Status> =
    sendIf(startStopRequest, ::parseStatus, Status::canStart)

/**
 * Stops the belt if it's running, with [toggleStartStop], and returns the treadmill's reply.
 * Otherwise sends nothing and returns [Reply.NotSent].
 */
public suspend fun Connection.stop(): Reply<Status> =
    sendIf(startStopRequest, ::parseStatus, Status::canStop)
