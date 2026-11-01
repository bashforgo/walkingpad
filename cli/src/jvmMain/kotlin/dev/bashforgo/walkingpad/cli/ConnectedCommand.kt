package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.CliktError
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.find
import dev.bashforgo.walkingpad.lib.withConnection
import kotlinx.coroutines.withTimeoutOrNull

/** Finds the WalkingPad, connects, runs [run] with it and disconnects. */
internal abstract class ConnectedCommand(name: String) : SuspendingCliktCommand(name = name) {
    private val macAddress by macAddress()
    private val scanTimeout by scanTimeout()
    private val throttleInterval by throttleInterval()

    abstract suspend fun run(walkingPad: WalkingPad)

    final override suspend fun run() {
        val candidate = withTimeoutOrNull(scanTimeout) { WalkingPad.find(macAddress) }
            ?: throw CliktError("WalkingPad $macAddress not found within $scanTimeout")
        echo("Connecting to $candidate")
        WalkingPad.withConnection(candidate, throttleInterval, ::run)
    }
}
