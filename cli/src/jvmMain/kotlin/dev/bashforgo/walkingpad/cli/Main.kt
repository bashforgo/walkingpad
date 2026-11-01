package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.command.parse
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.subcommands
import kotlin.system.exitProcess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

// Not Clikt's main(): it calls exitProcess from inside the command, where the shutdown hook
// would deadlock waiting for the command to finish.
fun main(args: Array<String>) {
    val cli = WalkingPadCli().subcommands(
        CalibrateCommand(),
        DeviceInfoCommand(),
        LimitsCommand(),
        ModeCommand(),
        ParametersCommand(),
        PowerCommand(),
        PropertiesCommand(),
        ScanCommand(),
        SetLegacyParameterCommand(),
        SetPropertyCommand(),
        SpeedCommand(),
        StartCommand(),
        StatusCommand(),
        StopCommand(),
        ToggleCommand()
    )
    try {
        runUntilShutdown { cli.parse(args) }
    } catch (e: CliktError) {
        cli.echoFormattedHelp(e)
        exitProcess(e.statusCode)
    }
}

private class WalkingPadCli : SuspendingCliktCommand(name = "walkingpad") {
    override fun help(context: Context) =
        "Exercise the WalkingPad treadmill protocol from the command line."

    override suspend fun run() = Unit
}

/**
 * Runs [block] until it completes or the JVM shuts down (e.g. Ctrl-C). On shutdown, [block] is
 * cancelled and the JVM waits for it to finish, so its `finally` cleanup (disconnecting) runs.
 */
private fun runUntilShutdown(block: suspend CoroutineScope.() -> Unit) = runBlocking {
    val job = launch(block = block)
    Runtime.getRuntime().addShutdownHook(Thread { runBlocking { job.cancelAndJoin() } })
    job.join()
}
