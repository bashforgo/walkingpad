package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.deviceInfo
import dev.bashforgo.walkingpad.lib.limits
import dev.bashforgo.walkingpad.lib.speedSettingLimits

internal class LimitsCommand : ConnectedCommand("limits") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, print its belt and speed setting limits and disconnect. " +
            "Asks for the device info, which sets the clock and so ends the workout if the belt " +
            "is stopped."

    override suspend fun run(walkingPad: WalkingPad) {
        val deviceInfo = walkingPad.deviceInfo()
        echo(walkingPad.limits(deviceInfo))
        echo(walkingPad.speedSettingLimits(deviceInfo))
    }
}
