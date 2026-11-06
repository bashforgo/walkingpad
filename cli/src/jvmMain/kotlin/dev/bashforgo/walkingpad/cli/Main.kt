package dev.bashforgo.walkingpad.cli

import ch.qos.logback.classic.Level
import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.command.parse
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.options.counted
import com.github.ajalt.clikt.parameters.options.option
import kotlin.system.exitProcess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Not Clikt's main(): it calls exitProcess from inside the command, where the shutdown hook
 * would deadlock waiting for the command to finish.
 */
fun main(args: Array<String>) {
    val cli = WalkingPadCli().subcommands(
        CalibrateCommand(),
        DeviceInfoCommand(),
        LegacyParametersCommand(),
        LimitsCommand(),
        ModeCommand(),
        PowerCommand(),
        PropertiesCommand(),
        RecordsCommand(),
        ScanCommand(),
        SetLegacyParameterCommand(),
        SetPropertyCommand(),
        SpeedCommand(),
        StartCommand(),
        StatusCommand(),
        StopCommand(),
        ToggleCommand(),
    )
    try {
        runUntilShutdown { cli.parse(args) }
    } catch (cause: CliktError) {
        cli.echoFormattedHelp(cause)
        exitProcess(cause.statusCode)
    }
}

private val VERBOSE_LEVELS = listOf(Level.INFO, Level.DEBUG, Level.TRACE)

private class WalkingPadCli : SuspendingCliktCommand(name = "walkingpad") {
    override fun help(context: Context) =
        "Exercise the WalkingPad treadmill protocol from the command line."

    private val verbosity by option(
        "-v",
        "--verbose",
        help = "Log more to stderr: -v info, -vv debug, -vvv trace " +
            "(overrides WALKINGPAD_LOG_LEVEL)",
    ).counted(limit = VERBOSE_LEVELS.size)

    override suspend fun run() {
        if (verbosity > 0) logToStderrFrom(VERBOSE_LEVELS[verbosity - 1])
    }
}

/**
 * Runs [block] until it completes or the JVM shuts down (e.g. Ctrl-C). On shutdown, [block] is
 * canceled and the JVM waits for it to finish, so its `finally` cleanup (disconnecting) runs.
 */
private fun runUntilShutdown(block: suspend CoroutineScope.() -> Unit) = runBlocking {
    val job = launch(block = block)
    Runtime.getRuntime().addShutdownHook(Thread { runBlocking { job.cancelAndJoin() } })
    job.join()
}
