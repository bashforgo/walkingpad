package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.defaultStatusPollInterval
import dev.bashforgo.walkingpad.lib.model.Status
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

    abstract suspend fun send(connection: Connection)

    override suspend fun run(connection: Connection) {
        val start = TimeSource.Monotonic.markNow()
        fun log(line: String) = echo("[${start.elapsedNow().inWholeMilliseconds} ms] $line")
        coroutineScope {
            val interval = pollInterval ?: connection.walkingPad.defaultStatusPollInterval
            val printing =
                launch { connection.status(interval).collect { status -> log(status.toString()) } }
            delay(LEAD)
            log("Sending $commandName")
            send(connection)
            delay(watch)
            printing.cancel()
        }
    }

    /** Says so when a checked command had nothing to do; its reply is printed with the rest. */
    protected fun report(reply: Status?) {
        if (reply == null) echo("Nothing to do in this state; sent nothing")
    }
}
