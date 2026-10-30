package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.treadmill.Candidate
import dev.bashforgo.walkingpad.treadmill.WalkingPad
import dev.bashforgo.walkingpad.treadmill.scan
import kotlinx.coroutines.withTimeoutOrNull

internal class ScanCommand : SuspendingCliktCommand(name = "scan") {
    override fun help(context: Context) = "List nearby WalkingPads, strongest signal first."

    private val scanTimeout by scanTimeout()

    override suspend fun run() {
        val candidates = collectCandidates()
        if (candidates.isEmpty()) {
            echo("No WalkingPad candidates found within $scanTimeout", err = true)
            return
        }
        candidates.sortedByDescending { it.rssi }.forEach { echo(it) }
    }

    private suspend fun collectCandidates(): Collection<Candidate> {
        val latestByDevice = mutableMapOf<String, Candidate>()
        withTimeoutOrNull(scanTimeout) {
            WalkingPad.scan().collect { latestByDevice[it.identifier] = it }
        }
        return latestByDevice.values
    }
}
