package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.legacy.legacyParameters
import dev.bashforgo.walkingpad.lib.unchecked.unchecked

internal class LegacyParametersCommand : ConnectedCommand("legacy-parameters") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, print its legacy parameters (A6) and disconnect. Read-only."

    override suspend fun run(connection: Connection) {
        echo(connection.unchecked.legacyParameters().orFail())
    }
}
