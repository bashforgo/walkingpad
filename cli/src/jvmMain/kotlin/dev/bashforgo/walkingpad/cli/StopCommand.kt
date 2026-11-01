package dev.bashforgo.walkingpad.cli

import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.stop

internal class StopCommand :
    ControlCommand("stop", "Stop the belt if it's running; else do nothing.") {
    override suspend fun send(connection: Connection) = report(connection.stop())
}
