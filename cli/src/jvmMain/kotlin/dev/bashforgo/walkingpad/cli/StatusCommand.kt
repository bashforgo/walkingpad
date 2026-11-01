package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.defaultStatusPollInterval
import dev.bashforgo.walkingpad.lib.status
import kotlin.time.Duration
import kotlinx.coroutines.withTimeoutOrNull

internal class StatusCommand : ConnectedCommand("status") {
    override fun help(context: Context) =
        "Connect to a WalkingPad and print its live status at each poll, for --watch or until " +
            "Ctrl-C. Read-only."

    private val pollInterval by pollInterval()
    private val watch by watch(Duration.INFINITE)

    override suspend fun run(walkingPad: WalkingPad) {
        val interval = pollInterval ?: walkingPad.defaultStatusPollInterval
        withTimeoutOrNull(watch) { walkingPad.status(interval).collect(::echo) }
    }
}
