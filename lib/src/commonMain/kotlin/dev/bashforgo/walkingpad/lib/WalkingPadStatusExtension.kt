package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch

/**
 * How often [WalkingPad.status] polls unless told otherwise. One frame per 1000 ms
 * tick, a status poll when nothing else is queued, is known to work.
 */
public val WalkingPad.Companion.DEFAULT_STATUS_POLL_INTERVAL: Duration get() = 1.seconds

/**
 * The connected treadmill's [Status], polled every [pollInterval] while collected. Polling only
 * reads; it never changes the belt.
 */
public fun WalkingPad.status(
    pollInterval: Duration = WalkingPad.DEFAULT_STATUS_POLL_INTERVAL
): Flow<Status> {
    require(pollInterval.isPositive()) { "Poll interval must be positive: $pollInterval" }
    return channelFlow {
        replies.onSubscription { launch { pollStatus(this@status, pollInterval) } }
            .mapNotNull(::parseStatus)
            .collect { send(it) }
    }
}

private suspend fun pollStatus(walkingPad: WalkingPad, pollInterval: Duration): Nothing {
    while (true) {
        walkingPad.write(statusRequest)
        delay(pollInterval)
    }
}
