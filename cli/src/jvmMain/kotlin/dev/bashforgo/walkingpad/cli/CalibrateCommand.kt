package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.choice
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.startCalibration
import dev.bashforgo.walkingpad.lib.stopCalibration

private val CALIBRATION_ACTIONS: Map<String, suspend (Connection) -> Reply<Unit>> = mapOf(
    "start" to Connection::startCalibration,
    "stop" to Connection::stopCalibration,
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
