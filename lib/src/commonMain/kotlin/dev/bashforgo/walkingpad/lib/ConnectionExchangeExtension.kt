package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.model.Status
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeoutOrNull

private val logger = KotlinLogging.logger {}

/** The treadmill's frame for a request comes within ~300 ms of it. */
private val EXCHANGE_TIMEOUT = 3.seconds

/**
 * Sends [request] and returns the first frame [parse] accepts, or [Reply.NoReply] if none comes
 * within [timeout] of writing it. Listens from before sending, so a quick frame isn't missed, but
 * takes only frames received after the write: one that came while the request waited in the
 * queue answers an earlier request.
 */
internal suspend fun <T : Any> Connection.exchange(
    request: Request,
    parse: (ByteArray) -> T?,
    timeout: Duration = EXCHANGE_TIMEOUT,
): Reply<T> = coroutineScope {
    val numberOfEarlierFrames = CompletableDeferred<Int>()
    val parsed = async(start = CoroutineStart.UNDISPATCHED) {
        listener.frames
            .filter { (index, _) -> index >= numberOfEarlierFrames.await() }
            .mapNotNull { (_, frame) -> parse(frame) }
            .first()
    }
    transmitter.enqueue(request)
        .mapNotNull { numberOfFrames ->
            numberOfEarlierFrames.complete(numberOfFrames)
            withTimeoutOrNull(timeout) { parsed.await() }
        }
        .also { reply ->
            parsed.cancel()
            logger.atDebug {
                message = "Reply: $reply"
                payload = request.logPayload()
            }
        }
}

/**
 * Polls the status and, if [condition] holds for it, sends [request] and returns the first frame
 * [parse] accepts; otherwise sends nothing and returns [Reply.NotSent] with the status.
 */
internal suspend fun <T : Any> Connection.sendIf(
    request: Request,
    parse: (ByteArray) -> T?,
    condition: (Status) -> Boolean,
): Reply<T> = ifStatus(condition) { exchange(request, parse) }.also { reply ->
    if (reply is Reply.NotSent) {
        logger.atDebug {
            message = reply.message
            payload = request.logPayload()
        }
    }
}

/**
 * Polls the status and, if [condition] holds for it, runs [send]; otherwise sends nothing and
 * returns [Reply.NotSent] with the status.
 */
internal suspend fun <T> Connection.ifStatus(
    condition: (Status) -> Boolean,
    send: suspend () -> Reply<T>,
): Reply<T> = status().then { status ->
    if (condition(status)) {
        send()
    } else {
        Reply.NotSent("Not sent; the status doesn't allow it: $status")
    }
}
