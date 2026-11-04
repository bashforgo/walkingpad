package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.choice
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.unchecked.setMode
import dev.bashforgo.walkingpad.lib.unchecked.unchecked

internal class ModeCommand :
    ControlCommand("mode", "Set the mode. Unchecked: sends it in any state.") {
    private val mode by argument(name = "MODE", help = "One of: ${Mode.WRITABLE.joinToString()}")
        .choice(Mode.WRITABLE.associateBy(Mode::name), ignoreCase = true)

    override suspend fun send(connection: Connection) = connection.unchecked.setMode(mode)
}
