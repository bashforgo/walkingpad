package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.status
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val LEAD = 2.seconds
private val DEFAULT_WATCH = 10.seconds

/**
 * Prints the status for a short lead, sends one control command and prints the status for a while
 * longer.
 */
internal abstract class ControlCommand(name: String, private val description: String) :
    ConnectedCommand(name) {
    override fun help(context: Context) = "$description Prints the status before and after."

    private val pollInterval by pollInterval()
    private val watch by watch(DEFAULT_WATCH)

    abstract suspend fun send(connection: Connection): Reply<*>

    override suspend fun run(connection: Connection) {
        val start = TimeSource.Monotonic.markNow()
        fun log(line: String) = echo("[${start.elapsedNow().inWholeMilliseconds} ms] $line")
        coroutineScope {
            val printing = launch {
                poll(pollInterval, connection::status).collect { status -> log(status.toString()) }
            }
            delay(LEAD)
            log("Sending $commandName")
            report(send(connection))
            delay(watch)
            printing.cancel()
        }
    }

    /**
     * Says so when a checked command had nothing to do, and fails on no reply; a received status
     * is printed with the rest.
     */
    private fun report(reply: Reply<*>) {
        if (reply is Reply.NotSent) {
            echo(reply.message)
        } else {
            reply.orFail()
        }
    }
}
