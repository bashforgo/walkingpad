package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

// Leaves room in the queue for other requests between polls.
private const val DEFAULT_POLL_TO_THROTTLE = 1.5

/** How often [status] polls unless told otherwise: 1.5 times the [WalkingPad.throttleInterval]. */
public val WalkingPad.defaultStatusPollInterval: Duration
    get() = throttleInterval * DEFAULT_POLL_TO_THROTTLE

/**
 * The treadmill's [Status], polled every [pollInterval] while collected, never more often than
 * the [WalkingPad.throttleInterval]. Polls wait behind belt control and settings. Completes when
 * the connection ends. Polling only reads; it never changes the belt.
 */
public fun Connection.status(
    pollInterval: Duration = walkingPad.defaultStatusPollInterval
): Flow<Status> {
    require(pollInterval >= walkingPad.throttleInterval) {
        "Poll interval $pollInterval is shorter than the throttle interval " +
            "${walkingPad.throttleInterval}"
    }
    return channelFlow {
        // Undispatched, so it subscribes to the replies before the first poll goes out.
        val listening = launch(start = CoroutineStart.UNDISPATCHED) {
            listener.replies.mapNotNull(::parseStatus).collect(::send)
        }
        pollStatus(this@status, pollInterval)
        listening.cancel()
    }
}

// Polls until the connection ends.
private suspend fun pollStatus(connection: Connection, pollInterval: Duration) {
    try {
        while (true) {
            connection.enqueue(statusRequest)
            delay(pollInterval)
        }
    } catch (_: DisconnectedException) {
        // The end of the connection ends the status.
    }
}

/** Sends [request] and returns the [Status] the treadmill replies with. */
internal suspend fun Connection.exchangeStatus(request: Request): Status =
    exchange(request, ::parseStatus)
