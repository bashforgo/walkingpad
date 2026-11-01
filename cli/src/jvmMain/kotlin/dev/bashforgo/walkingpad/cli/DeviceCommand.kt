package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.CliktError
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.find
import kotlinx.coroutines.withTimeoutOrNull

/** Finds the WalkingPad, runs [run] with it and closes it. */
internal abstract class DeviceCommand(name: String) : SuspendingCliktCommand(name = name) {
    private val macAddress by macAddress()
    private val scanTimeout by scanTimeout()
    private val throttleInterval by throttleInterval()

    abstract suspend fun run(walkingPad: WalkingPad)

    final override suspend fun run() {
        val candidate = withTimeoutOrNull(scanTimeout) { WalkingPad.find(macAddress) }
            ?: throw CliktError("WalkingPad $macAddress not found within $scanTimeout")
        echo("Connecting to $candidate")
        WalkingPad(candidate, throttleInterval).use { walkingPad -> run(walkingPad) }
    }
}
