package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request

/**
 * Queues [request] and suspends until it's written. Fails with [DisconnectedException] when the
 * connection has ended, or ends before it's written.
 */
internal suspend fun Connection.enqueue(request: Request) {
    transmitter.enqueue(request)
}
