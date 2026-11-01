package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Status
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeoutOrNull

private val logger = KotlinLogging.logger {}

// Replies come within ~300 ms of the request.
private val EXCHANGE_TIMEOUT = 3.seconds

/** [exchangeOrNull], but fails if no reply comes in time. */
internal suspend fun <T : Any> Connection.exchange(
    request: Request,
    parse: (ByteArray) -> T?,
    timeout: Duration = EXCHANGE_TIMEOUT
): T = exchangeOrNull(request, parse, timeout) ?: error("No reply to $request within $timeout")

/**
 * Sends [request] and returns the first reply [parse] accepts, or null if none comes within
 * [timeout] of writing it. Listens from before sending, so a quick reply isn't missed.
 */
internal suspend fun <T : Any> Connection.exchangeOrNull(
    request: Request,
    parse: (ByteArray) -> T?,
    timeout: Duration = EXCHANGE_TIMEOUT
): T? = coroutineScope {
    val reply = async(start = CoroutineStart.UNDISPATCHED) {
        listener.replies.mapNotNull(parse).first()
    }
    enqueue(request)
    withTimeoutOrNull(timeout) { reply.await() }.also { parsed ->
        reply.cancel()
        logger.atDebug {
            message = if (parsed != null) {
                "Reply: $parsed"
            } else {
                "No reply within $timeout"
            }
            payload = request.logPayload()
        }
    }
}

/**
 * Polls the status and, if [condition] holds for it, sends [request] and returns the treadmill's
 * reply; otherwise sends nothing and returns null. The treadmill replies to every control frame
 * with a status frame, as it does to a status poll.
 */
internal suspend fun Connection.sendIf(request: Request, condition: (Status) -> Boolean): Status? {
    val status = exchangeStatus(statusRequest)
    if (condition(status)) return exchangeStatus(request)
    logger.atDebug {
        message = "Not sent; the status doesn't allow it: $status"
        payload = request.logPayload()
    }
    return null
}
