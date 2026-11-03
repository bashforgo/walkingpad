package dev.bashforgo.walkingpad.cli

import dev.bashforgo.walkingpad.lib.Reply
import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Calls [read] every [pollInterval] until the connection ends, emitting what it receives. A read
 * with no reply is skipped (the library logs it at debug), so the polls go on and `link()` notices
 * a silent link.
 */
internal fun <T> poll(pollInterval: Duration, read: suspend () -> Reply<T>): Flow<T> = flow {
    while (true) {
        when (val reply = read()) {
            is Reply.Received -> emit(reply.value)
            Reply.Disconnected -> return@flow
            is Reply.NotSent, Reply.NoReply -> Unit
        }
        delay(pollInterval)
    }
}
