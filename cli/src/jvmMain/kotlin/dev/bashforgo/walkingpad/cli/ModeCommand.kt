package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.choice
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.setMode

private val SETTABLE_MODES = listOf(Mode.AUTO, Mode.MANUAL, Mode.STANDBY)

internal class ModeCommand :
    ControlCommand("mode", "Set the mode. Unchecked: sends it in any state.") {
    private val mode by argument(name = "MODE", help = "One of: ${SETTABLE_MODES.joinToString()}")
        .choice(SETTABLE_MODES.associateBy { it.name }, ignoreCase = true)

    override suspend fun send(walkingPad: WalkingPad) = walkingPad.setMode(mode)
}
