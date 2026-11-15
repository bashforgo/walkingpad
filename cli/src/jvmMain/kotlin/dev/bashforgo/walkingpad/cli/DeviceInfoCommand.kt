package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.deviceInfo

internal class DeviceInfoCommand : ConnectedCommand("info") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, print its device info and disconnect. " +
            "This sets its clock, which ends the workout if the belt is stopped."

    override suspend fun run(connection: Connection) {
        echo(connection.deviceInfo().orFail())
    }
}
