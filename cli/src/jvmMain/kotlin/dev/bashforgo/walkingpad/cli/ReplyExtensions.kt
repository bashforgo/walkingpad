package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.CliktError
import dev.bashforgo.walkingpad.lib.Reply

/** The [Reply.Received] value; any other reply fails the command. */
internal fun <T> Reply<T>.orFail(): T = when (this) {
    is Reply.Received -> value
    is Reply.NotSent -> throw CliktError(message)
    Reply.NoReply -> throw CliktError("No reply")
    Reply.Disconnected -> throw CliktError("Disconnected")
}
