package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.Candidate
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.scan
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn

internal class ScanCommand : SuspendingCliktCommand(name = "scan") {
    override fun help(context: Context) = "List nearby WalkingPads, strongest signal first."

    private val scanTimeout by scanTimeout()

    override suspend fun run() {
        val candidates = collectCandidates()
        if (candidates.isEmpty()) {
            echo("No WalkingPad candidates found within $scanTimeout", err = true)
            return
        }
        candidates.sortedByDescending(Candidate::rssi).forEach(::echo)
    }

    // The latest advertisement of each device seen within the scan timeout.
    private suspend fun collectCandidates(): Collection<Candidate> = coroutineScope {
        val latestByDevice = WalkingPad.scan()
            .runningFold(emptyMap<String, Candidate>()) { latest, candidate ->
                latest + (candidate.identifier to candidate)
            }
            .stateIn(this)
        delay(scanTimeout)
        coroutineContext.cancelChildren()
        latestByDevice.value.values
    }
}
