package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.convert
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.double
import com.github.ajalt.clikt.parameters.types.restrictTo
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.limits
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.setSpeed
import dev.bashforgo.walkingpad.lib.then
import dev.bashforgo.walkingpad.lib.unchecked.deviceInfo
import dev.bashforgo.walkingpad.lib.unchecked.setSpeed
import dev.bashforgo.walkingpad.lib.unchecked.unchecked

internal class SpeedCommand :
    ControlCommand("speed", "Set the belt speed. Unchecked unless --safe.") {
    private val speed by argument(name = "KMH", help = "Speed in km/h, e.g. 3.5")
        .double()
        .restrictTo(min = 0.0)
        .convert { kmh -> Speed.fromKmh(kmh) }
    private val isSafe by option(
        "--safe",
        help = "Read the limits first (ends a stopped workout); refuse speeds outside",
    )
        .flag()

    override suspend fun send(connection: Connection) = if (isSafe) {
        val limits = connection.unchecked.deviceInfo()
            .then { deviceInfo -> connection.limits(deviceInfo) }
            .orFail()
        echo(limits)
        try {
            connection.setSpeed(speed, limits)
        } catch (cause: IllegalArgumentException) {
            throw CliktError(cause.message, cause)
        }
    } else {
        connection.unchecked.setSpeed(speed)
    }
}
