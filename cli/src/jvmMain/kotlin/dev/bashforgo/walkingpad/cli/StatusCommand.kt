package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import dev.bashforgo.walkingpad.lib.Link
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.defaultStatusPollInterval
import dev.bashforgo.walkingpad.lib.link
import dev.bashforgo.walkingpad.lib.status
import dev.bashforgo.walkingpad.lib.withConnection
import kotlin.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withTimeoutOrNull

internal class StatusCommand : DeviceCommand("status") {
    override fun help(context: Context) =
        "Connect to a WalkingPad and print its live status at each poll, for --watch or until " +
            "Ctrl-C. Read-only."

    private val pollInterval by pollInterval()
    private val watch by watch(Duration.INFINITE)
    private val keepConnected by option(
        "-k",
        "--keep-connected",
        help = "Reconnect when the link drops or goes silent, and print each link state"
    ).flag()

    // flatMapLatest is experimental.
    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun run(walkingPad: WalkingPad) {
        val interval = pollInterval ?: walkingPad.defaultStatusPollInterval
        if (keepConnected) {
            // The watch covers the whole link, reconnects included.
            withTimeoutOrNull(watch) {
                walkingPad.link()
                    .onEach { link -> echo(link) }
                    .filterIsInstance<Link.Up>()
                    .flatMapLatest { up -> up.connection.status(interval) }
                    .collect(::echo)
            }
        } else {
            walkingPad.withConnection { connection ->
                withTimeoutOrNull(watch) { connection.status(interval).collect(::echo) }
            }
        }
    }
}
