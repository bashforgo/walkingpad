package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.split
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.clikt.parameters.types.double
import com.github.ajalt.clikt.parameters.types.restrictTo
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem

internal fun SuspendingCliktCommand.maximumSpeed() = speed("Top speed in km/h, e.g. 12.0")

internal fun SuspendingCliktCommand.maximumWalkingSpeed() =
    speed("Top walking speed in km/h, e.g. 6.0")

internal fun SuspendingCliktCommand.startupSpeed() = speed("Startup speed in km/h, e.g. 4.0")

internal fun SuspendingCliktCommand.startupType() =
    option(help = "One of: ${StartupType.WRITABLE.joinToString()}")
        .choice(StartupType.WRITABLE.associateBy(StartupType::name), ignoreCase = true)

internal fun SuspendingCliktCommand.sensitivity() =
    option(help = "One of: ${Sensitivity.WRITABLE.joinToString()}")
        .choice(Sensitivity.WRITABLE.associateBy(Sensitivity::name), ignoreCase = true)

internal fun SuspendingCliktCommand.panel() =
    option(help = "One or more of: ${PanelReadout.entries.joinToString()}, comma-separated")
        .choice(PanelReadout.entries.associateBy(PanelReadout::name), ignoreCase = true)
        .split(",")

internal fun SuspendingCliktCommand.unitSystem() =
    option("--unit", help = UnitSystem.WRITABLE.joinToString())
        .choice(UnitSystem.WRITABLE.associateBy(UnitSystem::name), ignoreCase = true)

internal fun SuspendingCliktCommand.childLock() = onOff()

internal fun SuspendingCliktCommand.noLoadStop() = onOff()

private fun SuspendingCliktCommand.speed(help: String) =
    option(help = help).double().restrictTo(min = 0.0).convert { kmh -> Speed.fromKmh(kmh) }

private fun SuspendingCliktCommand.onOff() =
    option(help = "on or off").choice("on" to true, "off" to false, ignoreCase = true)
