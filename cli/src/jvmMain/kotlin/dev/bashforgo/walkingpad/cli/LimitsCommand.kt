package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.deviceInfo
import dev.bashforgo.walkingpad.lib.find
import dev.bashforgo.walkingpad.lib.limits
import dev.bashforgo.walkingpad.lib.speedSettingLimits
import dev.bashforgo.walkingpad.lib.withConnection
import kotlinx.coroutines.withTimeoutOrNull

internal class LimitsCommand : SuspendingCliktCommand(name = "limits") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, print its belt and speed setting limits and disconnect. " +
            "Asks for the device info, which sets the clock and so ends the workout if the belt " +
            "is stopped."

    private val macAddress by macAddress()
    private val scanTimeout by scanTimeout()
    private val throttleInterval by throttleInterval()

    override suspend fun run() {
        val candidate = withTimeoutOrNull(scanTimeout) { WalkingPad.find(macAddress) }
            ?: throw CliktError("WalkingPad $macAddress not found within $scanTimeout")
        echo("Connecting to $candidate")
        WalkingPad.withConnection(candidate, throttleInterval) { walkingPad ->
            val deviceInfo = walkingPad.deviceInfo()
            echo(walkingPad.limits(deviceInfo))
            echo(walkingPad.speedSettingLimits(deviceInfo))
        }
    }
}
