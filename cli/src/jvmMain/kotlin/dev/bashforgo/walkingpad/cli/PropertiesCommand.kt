package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.github.ajalt.clikt.parameters.types.choice
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.properties

/** The default connect read (`F7 B1 06 07 15 16 08 18 1E 27 FD`). */
private val DEFAULT_PROPERTIES = listOf(
    Property.MAXIMUM_WALKING_SPEED,
    Property.HANDRAIL,
    Property.MCU_VERSION,
    Property.INITIAL,
    Property.MAXIMUM_SPEED,
    Property.NO_LOAD_STOP,
)

internal class PropertiesCommand : ConnectedCommand("properties") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, print the values of these properties and disconnect. " +
            "Read-only. Without properties, reads the default connect set."

    private val numberOfRetries by numberOfRetries()
    private val properties by argument(
        name = "PROPERTY",
        help = "One of: ${Property.entries.joinToString()}",
    )
        .choice(Property.entries.associateBy(Property<*>::name), ignoreCase = true)
        .multiple(default = DEFAULT_PROPERTIES)

    override suspend fun run(connection: Connection) {
        val values = connection.properties(properties.toSet(), numberOfRetries).orFail()
        properties.distinct().forEach { property ->
            echo("$property = ${values[property] ?: "not reported"}")
        }
    }
}
