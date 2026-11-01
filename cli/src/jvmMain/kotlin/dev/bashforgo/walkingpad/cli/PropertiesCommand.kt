package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.github.ajalt.clikt.parameters.types.choice
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.find
import dev.bashforgo.walkingpad.lib.properties
import dev.bashforgo.walkingpad.lib.withConnection
import kotlinx.coroutines.withTimeoutOrNull

// The default connect read (`F7 B1 06 07 15 16 08 18 1E 27 FD`).
private val DEFAULT_PROPERTIES = listOf(
    Property.MAX_WALKING_SPEED,
    Property.HANDRAIL,
    Property.MCU_VERSION,
    Property.INITIAL,
    Property.MAX_SPEED,
    Property.NO_LOAD_STOP
)

internal class PropertiesCommand : SuspendingCliktCommand(name = "properties") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, print the values of these properties and disconnect. " +
            "Read-only. Without properties, reads the default connect set."

    private val macAddress by macAddress()
    private val scanTimeout by scanTimeout()
    private val throttleInterval by throttleInterval()
    private val retries by retries()
    private val properties by argument(
        name = "PROPERTY",
        help = "One of: ${Property.entries.joinToString()}"
    )
        .choice(Property.entries.associateBy(Property<*>::name), ignoreCase = true)
        .multiple(default = DEFAULT_PROPERTIES)

    override suspend fun run() {
        val candidate = withTimeoutOrNull(scanTimeout) { WalkingPad.find(macAddress) }
            ?: throw CliktError("WalkingPad $macAddress not found within $scanTimeout")
        echo("Connecting to $candidate")
        WalkingPad.withConnection(candidate, throttleInterval) { walkingPad ->
            val values = walkingPad.properties(properties.toSet(), retries)
            properties.distinct().forEach { echo("$it = ${values[it] ?: "not reported"}") }
        }
    }
}
