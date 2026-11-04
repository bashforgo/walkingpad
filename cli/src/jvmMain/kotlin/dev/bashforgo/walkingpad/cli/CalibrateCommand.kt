package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.choice
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.unchecked.startCalibration
import dev.bashforgo.walkingpad.lib.unchecked.stopCalibration
import dev.bashforgo.walkingpad.lib.unchecked.unchecked

private val CALIBRATION_ACTIONS: Map<String, suspend (Connection) -> Reply<Unit>> = mapOf(
    "start" to { connection -> connection.unchecked.startCalibration() },
    "stop" to { connection -> connection.unchecked.stopCalibration() },
)

internal class CalibrateCommand :
    ControlCommand(
        "calibrate",
        "Start or stop the belt calibration; the treadmill likely runs the belt. Unchecked.",
    ) {
    private val action by argument(
        name = "ACTION",
        help = "One of: ${CALIBRATION_ACTIONS.keys.joinToString()}",
    )
        .choice(CALIBRATION_ACTIONS, ignoreCase = true)

    override suspend fun send(connection: Connection) = action(connection)
}
