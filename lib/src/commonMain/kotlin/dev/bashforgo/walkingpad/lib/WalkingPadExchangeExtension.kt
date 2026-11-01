package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeoutOrNull

// Replies come within ~300 ms of the request.
private val EXCHANGE_TIMEOUT = 3.seconds

/** [exchangeOrNull], but fails if no reply comes in time. */
internal suspend fun <T : Any> WalkingPad.exchange(
    request: Request,
    parse: (ByteArray) -> T?,
    timeout: Duration = EXCHANGE_TIMEOUT
): T = exchangeOrNull(request, parse, timeout) ?: error("No reply to $request within $timeout")

/**
 * Sends [request] and returns the first reply [parse] accepts, or null if none comes within
 * [timeout] of writing it. Listens from before sending, so a quick reply isn't missed.
 */
internal suspend fun <T : Any> WalkingPad.exchangeOrNull(
    request: Request,
    parse: (ByteArray) -> T?,
    timeout: Duration = EXCHANGE_TIMEOUT
): T? = coroutineScope {
    val reply = async(start = CoroutineStart.UNDISPATCHED) {
        replies.mapNotNull { parse(it) }.first()
    }
    enqueue(request)
    withTimeoutOrNull(timeout) { reply.await() }.also { reply.cancel() }
}

/**
 * Polls the status and, if [condition] holds for it, sends [request] and returns the treadmill's
 * answer; otherwise sends nothing and returns null. The treadmill answers every control frame with
 * a status frame, as it does a status poll.
 */
internal suspend fun WalkingPad.sendIf(request: Request, condition: (Status) -> Boolean): Status? =
    if (condition(exchangeStatus(statusRequest))) exchangeStatus(request) else null

/** Sends [request] and returns the [Status] the treadmill answers with. */
internal suspend fun WalkingPad.exchangeStatus(request: Request): Status =
    exchange(request, ::parseStatus)
