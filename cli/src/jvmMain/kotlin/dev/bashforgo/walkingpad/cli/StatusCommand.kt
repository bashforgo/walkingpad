package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.treadmill.WalkingPad
import dev.bashforgo.walkingpad.treadmill.find
import dev.bashforgo.walkingpad.treadmill.status
import dev.bashforgo.walkingpad.treadmill.withConnection
import kotlinx.coroutines.withTimeoutOrNull

internal class StatusCommand : SuspendingCliktCommand(name = "status") {
    override fun help(context: Context) =
        "Connect to a WalkingPad and print its live status at each poll until Ctrl-C. Read-only."

    private val macAddress by macAddress()
    private val scanTimeout by scanTimeout()
    private val pollInterval by pollInterval()

    override suspend fun run() {
        val candidate = withTimeoutOrNull(scanTimeout) { WalkingPad.find(macAddress) }
            ?: throw CliktError("WalkingPad $macAddress not found within $scanTimeout")
        echo("Connecting to $candidate")
        WalkingPad.withConnection(candidate) { walkingPad ->
            walkingPad.status(pollInterval).collect { echo(it) }
        }
    }
}
