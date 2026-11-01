package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.workoutRecords

internal class RecordsCommand : ConnectedCommand("records") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, print the workouts it stored (A7) and disconnect. Fails " +
            "while the belt moves."

    override suspend fun run(connection: Connection) {
        connection.workoutRecords().collect(::echo)
    }
}
