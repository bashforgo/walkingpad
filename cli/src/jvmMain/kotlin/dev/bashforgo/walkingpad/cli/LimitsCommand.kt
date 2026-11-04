package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.limits
import dev.bashforgo.walkingpad.lib.speedSettingLimits
import dev.bashforgo.walkingpad.lib.unchecked.deviceInfo
import dev.bashforgo.walkingpad.lib.unchecked.unchecked

internal class LimitsCommand : ConnectedCommand("limits") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, print its belt and speed setting limits and disconnect. " +
            "Asks for the device info, which sets the clock and so ends the workout if the belt " +
            "is stopped."

    override suspend fun run(connection: Connection) {
        val deviceInfo = connection.unchecked.deviceInfo().orFail()
        echo(connection.limits(deviceInfo).orFail())
        echo(connection.speedSettingLimits(deviceInfo).orFail())
    }
}
