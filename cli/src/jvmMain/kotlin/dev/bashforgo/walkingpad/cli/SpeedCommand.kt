package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.convert
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.double
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.deviceInfo
import dev.bashforgo.walkingpad.lib.limits
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.setSafeSpeed
import dev.bashforgo.walkingpad.lib.setSpeed

internal class SpeedCommand :
    ControlCommand("speed", "Set the belt speed. Unchecked unless --safe.") {
    private val speed by argument(name = "KMH", help = "Speed in km/h, e.g. 3.5")
        .double()
        .convert { kmh -> Speed(kmh) }
    private val safe by option(
        "--safe",
        help = "Read the limits first (ends a stopped workout); refuse speeds outside"
    )
        .flag()

    override suspend fun send(walkingPad: WalkingPad) = if (safe) {
        val limits = walkingPad.limits(walkingPad.deviceInfo())
        echo(limits)
        try {
            walkingPad.setSafeSpeed(speed, limits)
        } catch (e: IllegalArgumentException) {
            throw CliktError(e.message, e)
        }
    } else {
        walkingPad.setSpeed(speed)
    }
}
