package dev.bashforgo.walkingpad.cli

import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.start

internal class StartCommand :
    ControlCommand("start", "Start the belt if it's ready in manual mode; else do nothing.") {
    override suspend fun send(connection: Connection) = report(connection.start())
}
