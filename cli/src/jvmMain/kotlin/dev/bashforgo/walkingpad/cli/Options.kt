package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.parameters.options.RawOption
import com.github.ajalt.clikt.parameters.options.check
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.long
import dev.bashforgo.walkingpad.lib.DEFAULT_NUMBER_OF_PROPERTY_RETRIES
import dev.bashforgo.walkingpad.lib.WalkingPad
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal fun SuspendingCliktCommand.macAddress() = option(
    "-d",
    "--device",
    envvar = "WALKINGPAD_DEVICE",
    help = "MAC address of the WalkingPad, as listed by scan",
).required()

private val DEFAULT_SCAN_TIMEOUT = 10.seconds

internal fun SuspendingCliktCommand.scanTimeout() =
    option("-t", "--timeout", help = "Seconds to scan for")
        .long()
        .convert { timeout -> timeout.seconds }
        .default(DEFAULT_SCAN_TIMEOUT)

internal fun SuspendingCliktCommand.throttleInterval() = option(
    "--throttle",
    help = "Least time between two frames sent, e.g. 200ms",
)
    .duration()
    .default(WalkingPad.DEFAULT_THROTTLE_INTERVAL)
    .check("must be positive", Duration::isPositive)

private val DEFAULT_POLL_INTERVAL = 300.milliseconds

internal fun SuspendingCliktCommand.pollInterval() = option(
    "-i",
    "--interval",
    help = "How long to wait after each poll's reply, e.g. 500ms or 2s",
)
    .duration()
    .default(DEFAULT_POLL_INTERVAL)

internal fun SuspendingCliktCommand.watch(default: Duration) = option(
    "-w",
    "--watch",
    help = "How long to print the status, e.g. 30s, or Infinity to keep going until Ctrl-C",
)
    .duration()
    .default(default)

internal fun SuspendingCliktCommand.numberOfRetries() = option(
    "-r",
    "--retries",
    help = "How often to ask again for properties left out of a reply",
)
    .int()
    .default(WalkingPad.DEFAULT_NUMBER_OF_PROPERTY_RETRIES)
    .check("must not be negative") { numberOfRetries -> numberOfRetries >= 0 }

private fun RawOption.duration() =
    convert("duration") { text -> Duration.parseOrNull(text) ?: fail("Not a duration: $text") }
