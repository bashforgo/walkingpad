package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.long
import kotlin.time.Duration.Companion.seconds

private val DEFAULT_SCAN_TIMEOUT = 10.seconds

internal fun SuspendingCliktCommand.macAddress() = option(
    "-d",
    "--device",
    envvar = "WALKINGPAD_DEVICE",
    help = "MAC address of the WalkingPad, as listed by scan"
).required()

internal fun SuspendingCliktCommand.scanTimeout() =
    option("-t", "--timeout", help = "Seconds to scan for")
        .long()
        .convert { it.seconds }
        .default(DEFAULT_SCAN_TIMEOUT)
