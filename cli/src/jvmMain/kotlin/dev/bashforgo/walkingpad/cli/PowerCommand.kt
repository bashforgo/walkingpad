package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.choice
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.powerOff
import dev.bashforgo.walkingpad.lib.powerOn
import dev.bashforgo.walkingpad.lib.togglePower

private val POWER_ACTIONS: Map<String, suspend (Connection) -> Reply<Status>> = mapOf(
    "on" to Connection::powerOn,
    "off" to Connection::powerOff,
    "toggle" to Connection::togglePower,
)

internal class PowerCommand :
    ControlCommand(
        "power",
        "Wake from standby into manual mode, or child lock if it was on (on), go to standby " +
            "(off: ends the workout), or " +
            "switch between them (toggle). On and off do nothing if already there.",
    ) {
    private val action by argument(
        name = "ACTION",
        help = "One of: ${POWER_ACTIONS.keys.joinToString()}",
    )
        .choice(POWER_ACTIONS, ignoreCase = true)

    override suspend fun send(connection: Connection) = action(connection)
}
