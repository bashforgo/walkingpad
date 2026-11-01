package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch

// Leaves room in the queue for other requests between polls.
private const val DEFAULT_POLL_TO_THROTTLE = 1.5

/** How often [status] polls unless told otherwise: 1.5 times the [WalkingPad.throttleInterval]. */
public val WalkingPad.defaultStatusPollInterval: Duration
    get() = throttleInterval * DEFAULT_POLL_TO_THROTTLE

/**
 * The connected treadmill's [Status], polled every [pollInterval] while collected, never more
 * often than the [WalkingPad.throttleInterval]. Polls wait behind belt control and settings.
 * Polling only reads; it never changes the belt.
 */
public fun WalkingPad.status(pollInterval: Duration = defaultStatusPollInterval): Flow<Status> {
    require(pollInterval >= throttleInterval) {
        "Poll interval $pollInterval is shorter than the throttle interval $throttleInterval"
    }
    return channelFlow {
        replies.onSubscription { launch { pollStatus(this@status, pollInterval) } }
            .mapNotNull(::parseStatus)
            .collect(::send)
    }
}

private suspend fun pollStatus(walkingPad: WalkingPad, pollInterval: Duration): Nothing {
    while (true) {
        walkingPad.enqueue(statusRequest)
        delay(pollInterval)
    }
}

/** Sends [request] and returns the [Status] the treadmill replies with. */
internal suspend fun WalkingPad.exchangeStatus(request: Request): Status =
    exchange(request, ::parseStatus)
