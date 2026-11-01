package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.defaultStatusPollInterval
import dev.bashforgo.walkingpad.lib.find
import dev.bashforgo.walkingpad.lib.status
import dev.bashforgo.walkingpad.lib.withConnection
import kotlin.time.Duration
import kotlinx.coroutines.withTimeoutOrNull

internal class StatusCommand : SuspendingCliktCommand(name = "status") {
    override fun help(context: Context) =
        "Connect to a WalkingPad and print its live status at each poll, for --watch or until " +
            "Ctrl-C. Read-only."

    private val macAddress by macAddress()
    private val scanTimeout by scanTimeout()
    private val throttleInterval by throttleInterval()
    private val pollInterval by pollInterval()
    private val watch by watch(Duration.INFINITE)

    override suspend fun run() {
        val candidate = withTimeoutOrNull(scanTimeout) { WalkingPad.find(macAddress) }
            ?: throw CliktError("WalkingPad $macAddress not found within $scanTimeout")
        echo("Connecting to $candidate")
        WalkingPad.withConnection(candidate, throttleInterval) { walkingPad ->
            val interval = pollInterval ?: walkingPad.defaultStatusPollInterval
            withTimeoutOrNull(watch) { walkingPad.status(interval).collect(::echo) }
        }
    }
}
