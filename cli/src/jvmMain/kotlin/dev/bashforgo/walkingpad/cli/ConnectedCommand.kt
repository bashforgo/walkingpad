package dev.bashforgo.walkingpad.cli

import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.withConnection

/** Finds the WalkingPad, connects, runs [run] with the connection and disconnects. */
internal abstract class ConnectedCommand(name: String) : DeviceCommand(name) {
    abstract suspend fun run(connection: Connection)

    final override suspend fun run(walkingPad: WalkingPad) {
        walkingPad.withConnection { connection -> run(connection) }
    }
}
