package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.choice
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.powerOff
import dev.bashforgo.walkingpad.lib.powerOn
import dev.bashforgo.walkingpad.lib.togglePower

private val POWER_ACTIONS: Map<String, suspend (WalkingPad) -> Status?> = mapOf(
    "on" to WalkingPad::powerOn,
    "off" to WalkingPad::powerOff,
    "toggle" to WalkingPad::togglePower
)

internal class PowerCommand :
    ControlCommand(
        "power",
        "Wake from standby into manual mode (on), go to standby (off: ends the workout), or " +
            "switch between them (toggle). On and off do nothing if already there."
    ) {
    private val action by argument(
        name = "ACTION",
        help = "One of: ${POWER_ACTIONS.keys.joinToString()}"
    )
        .choice(POWER_ACTIONS)

    override suspend fun send(walkingPad: WalkingPad) = report(action(walkingPad))
}
