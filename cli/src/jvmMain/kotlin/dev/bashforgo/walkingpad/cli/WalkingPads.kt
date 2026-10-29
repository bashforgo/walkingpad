package dev.bashforgo.walkingpad.cli

import dev.bashforgo.walkingpad.treadmill.WalkingPad
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal fun WalkingPad.Candidate.describe(): String =
    "${macAddress ?: "-"}  rssi=$rssi  name=${name ?: "-"}"

internal suspend fun <T> WalkingPad.connected(block: suspend () -> T): T = try {
    connect()
    block()
} finally {
    withContext(NonCancellable) { disconnect() }
}
