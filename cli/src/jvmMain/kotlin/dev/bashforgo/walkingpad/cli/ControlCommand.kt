package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.defaultStatusPollInterval
import dev.bashforgo.walkingpad.lib.find
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.status
import dev.bashforgo.walkingpad.lib.withConnection
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val LEAD = 2.seconds
private val DEFAULT_WATCH = 10.seconds

/**
 * Connects, prints the status for a short lead, sends one control command, prints the status for
 * a while longer and disconnects.
 */
internal abstract class ControlCommand(name: String, private val description: String) :
    SuspendingCliktCommand(name = name) {
    override fun help(context: Context) = "$description Prints the status before and after."

    private val macAddress by macAddress()
    private val scanTimeout by scanTimeout()
    private val throttleInterval by throttleInterval()
    private val pollInterval by pollInterval()
    private val watch by watch(DEFAULT_WATCH)

    abstract suspend fun send(walkingPad: WalkingPad)

    override suspend fun run() {
        val candidate = withTimeoutOrNull(scanTimeout) { WalkingPad.find(macAddress) }
            ?: throw CliktError("WalkingPad $macAddress not found within $scanTimeout")
        echo("Connecting to $candidate")
        WalkingPad.withConnection(candidate, throttleInterval) { walkingPad ->
            val start = TimeSource.Monotonic.markNow()
            fun log(line: String) = echo("[${start.elapsedNow().inWholeMilliseconds} ms] $line")
            coroutineScope {
                val interval = pollInterval ?: walkingPad.defaultStatusPollInterval
                val printing = launch { walkingPad.status(interval).collect { log(it.toString()) } }
                delay(LEAD)
                log("Sending $commandName")
                send(walkingPad)
                delay(watch)
                printing.cancel()
            }
        }
    }

    /** Says so when a checked command had nothing to do; its answer is printed with the rest. */
    protected fun report(answer: Status?) {
        if (answer == null) echo("Nothing to do in this state; sent nothing")
    }
}
