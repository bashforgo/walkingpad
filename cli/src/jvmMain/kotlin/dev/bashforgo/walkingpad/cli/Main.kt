package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.command.main
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.long
import dev.bashforgo.walkingpad.treadmill.WalkingPad
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull

private class WalkingPadCli : SuspendingCliktCommand(name = "walkingpad") {
    override fun help(context: Context) =
        "Exercise the WalkingPad treadmill protocol from the command line."

    override suspend fun run() = Unit
}

private class Scan : SuspendingCliktCommand() {
    override fun help(context: Context) =
        "List nearby devices that look like WalkingPads, most likely first, then by signal strength."

    private val timeout by option(
        "-t",
        "--timeout",
        help = "Seconds to scan for"
    ).long().convert { it.seconds }.default(DEFAULT_SCAN_TIMEOUT)

    override suspend fun run() {
        val candidates = collectCandidates()
        if (candidates.isEmpty()) {
            echo("No WalkingPad candidates found within $timeout", err = true)
            return
        }
        candidates.sortedWith(MOST_LIKELY_FIRST).forEach { echo(it.describe()) }
    }

    /** Scans for [timeout], keeping each device's latest advertisement so RSSI is current. */
    private suspend fun collectCandidates(): Collection<WalkingPad.Candidate> {
        val latestByDevice = mutableMapOf<String, WalkingPad.Candidate>()
        withTimeoutOrNull(timeout) {
            WalkingPad.scan().collect { latestByDevice[it.identifier] = it }
        }
        return latestByDevice.values
    }
}

private val MOST_LIKELY_FIRST =
    compareBy<WalkingPad.Candidate> { it.match }.thenByDescending { it.rssi }

private fun WalkingPad.Candidate.describe(): String =
    "$match  $identifier  rssi=$rssi  name=${name ?: "-"}"

private val DEFAULT_SCAN_TIMEOUT = 10.seconds

suspend fun main(args: Array<String>) = WalkingPadCli().subcommands(Scan()).main(args)
