package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.parameters

internal class ParametersCommand : ConnectedCommand("parameters") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, print its parameters (A6) and disconnect. Read-only."

    override suspend fun run(connection: Connection) {
        echo(connection.parameters().orFail())
    }
}
