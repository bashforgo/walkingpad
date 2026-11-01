package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.choice
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.startCalibration
import dev.bashforgo.walkingpad.lib.stopCalibration

private val ACTIONS = mapOf<String, suspend Connection.() -> Unit>(
    "start" to { startCalibration() },
    "stop" to { stopCalibration() }
)

internal class CalibrateCommand :
    ControlCommand(
        "calibrate",
        "Start or stop the belt calibration; the treadmill likely runs the belt. Unchecked."
    ) {
    private val action by argument(name = "ACTION", help = ACTIONS.keys.joinToString(" or "))
        .choice(ACTIONS, ignoreCase = true)

    override suspend fun send(connection: Connection) = connection.action()
}
