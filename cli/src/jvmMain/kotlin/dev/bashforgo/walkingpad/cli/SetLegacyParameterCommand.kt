package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.split
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.clikt.parameters.types.double
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.find
import dev.bashforgo.walkingpad.lib.legacy.LegacyParameter
import dev.bashforgo.walkingpad.lib.legacy.setLegacyParameter
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.parameters
import dev.bashforgo.walkingpad.lib.withConnection
import kotlinx.coroutines.withTimeoutOrNull

internal class SetLegacyParameterCommand : SuspendingCliktCommand(name = "set-legacy-parameter") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, set the given parameters with the legacy A6 command one by " +
            "one and disconnect. Unchecked. Prints the parameters before and after each."

    private val macAddress by macAddress()
    private val scanTimeout by scanTimeout()
    private val throttleInterval by throttleInterval()
    private val maxSpeed by option(help = "Top speed in km/h, e.g. 12.0")
        .double()
        .convert { Speed(it) }
    private val startupSpeed by option(help = "Startup speed in km/h, e.g. 4.0")
        .double()
        .convert { Speed(it) }
    private val startupType by option(help = "One of: ${StartupType.WRITABLE.joinToString()}")
        .choice(StartupType.WRITABLE.associateBy(StartupType::name), ignoreCase = true)
    private val sensitivity by option(help = "One of: ${Sensitivity.WRITABLE.joinToString()}")
        .choice(Sensitivity.WRITABLE.associateBy(Sensitivity::name), ignoreCase = true)
    private val panel by option(
        help = "One or more of: ${PanelReadout.entries.joinToString()}, comma-separated"
    )
        .choice(PanelReadout.entries.associateBy(PanelReadout::name), ignoreCase = true)
        .split(",")
    private val unitSystem by option("--unit", help = UnitSystem.WRITABLE.joinToString())
        .choice(UnitSystem.WRITABLE.associateBy(UnitSystem::name), ignoreCase = true)
    private val childLock by option(help = "on or off")
        .choice("on" to true, "off" to false, ignoreCase = true)

    override suspend fun run() {
        val candidate = withTimeoutOrNull(scanTimeout) { WalkingPad.find(macAddress) }
            ?: throw CliktError("WalkingPad $macAddress not found within $scanTimeout")
        echo("Connecting to $candidate")
        WalkingPad.withConnection(candidate, throttleInterval) { walkingPad ->
            echo(walkingPad.parameters())
            suspend fun <T> set(parameter: LegacyParameter<T>, value: T?) {
                if (value == null) return
                echo("Setting $parameter to $value")
                try {
                    echo(walkingPad.setLegacyParameter(parameter, value))
                } catch (e: IllegalArgumentException) {
                    throw CliktError(e.message, e)
                }
            }
            set(LegacyParameter.MAX_SPEED, maxSpeed)
            set(LegacyParameter.STARTUP_SPEED, startupSpeed)
            set(LegacyParameter.STARTUP_TYPE, startupType)
            set(LegacyParameter.SENSITIVITY, sensitivity)
            set(LegacyParameter.PANEL, panel?.toSet())
            set(LegacyParameter.UNIT_SYSTEM, unitSystem)
            set(LegacyParameter.CHILD_LOCK, childLock)
        }
    }
}
