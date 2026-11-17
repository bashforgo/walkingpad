package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.legacy.LegacyParameter
import dev.bashforgo.walkingpad.lib.legacy.legacyParameters
import dev.bashforgo.walkingpad.lib.legacy.setLegacyParameter
import dev.bashforgo.walkingpad.lib.unchecked.unchecked

internal class SetLegacyParameterCommand : ConnectedCommand("set-legacy-parameter") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, set the given parameters with the legacy A6 command one by " +
            "one and disconnect. Unchecked. Prints the parameters before and after each."

    private val maximumSpeed by maximumSpeed()
    private val startupSpeed by startupSpeed()
    private val startupType by startupType()
    private val sensitivity by sensitivity()
    private val panel by panel()
    private val unitSystem by unitSystem()
    private val childLock by childLock()

    override suspend fun run(connection: Connection) {
        echo(connection.unchecked.legacyParameters().orFail())
        suspend fun <T> set(parameter: LegacyParameter<T>, value: T?) {
            if (value == null) return
            echo("Setting $parameter to $value")
            try {
                echo(connection.unchecked.setLegacyParameter(parameter, value).orFail())
            } catch (cause: IllegalArgumentException) {
                throw CliktError(cause.message, cause)
            }
        }
        set(LegacyParameter.MAXIMUM_SPEED, maximumSpeed)
        set(LegacyParameter.STARTUP_SPEED, startupSpeed)
        set(LegacyParameter.STARTUP_TYPE, startupType)
        set(LegacyParameter.SENSITIVITY, sensitivity)
        set(LegacyParameter.PANEL, panel?.toSet())
        set(LegacyParameter.UNIT_SYSTEM, unitSystem)
        set(LegacyParameter.CHILD_LOCK, childLock)
    }
}
