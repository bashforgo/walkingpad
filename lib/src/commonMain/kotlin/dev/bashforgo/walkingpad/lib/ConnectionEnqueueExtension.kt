package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request

/**
 * Queues [request] and suspends until it's written: [Reply.Received] then, [Reply.NoReply] if the
 * write failed, [Reply.Disconnected] if the connection has ended or ends before it's written.
 */
internal suspend fun Connection.enqueue(request: Request): Reply<Unit> =
    transmitter.enqueue(request).then { Reply.Received(Unit) }
