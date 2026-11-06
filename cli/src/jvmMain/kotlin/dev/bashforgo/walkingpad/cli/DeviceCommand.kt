package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.CliktError
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.find
import dev.bashforgo.walkingpad.lib.withConnection
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Finds the WalkingPad, runs [run] with it and closes it. */
internal abstract class DeviceCommand(name: String) : SuspendingCliktCommand(name = name) {
    private val macAddress by macAddress()
    private val scanTimeout by scanTimeout()
    private val throttleInterval by throttleInterval()

    abstract suspend fun run(walkingPad: WalkingPad)

    final override suspend fun run() {
        val candidate = withTimeoutOrNull(scanTimeout) { WalkingPad.find(macAddress) }
            ?: throw CliktError("WalkingPad $macAddress not found within $scanTimeout")
        echo("Connecting to $candidate")
        WalkingPad(candidate, throttleInterval).use { walkingPad -> run(walkingPad) }
    }

    /**
     * [withConnection] on [walkingPad], connecting up to [NUMBER_OF_CONNECT_RETRIES] more times, a
     * second apart, when connecting fails. Failures of [block] aren't retried.
     */
    protected suspend fun <T> withRetriedConnection(
        walkingPad: WalkingPad,
        block: suspend (Connection) -> T,
    ): T {
        repeat(NUMBER_OF_CONNECT_RETRIES) {
            var isConnected = false
            try {
                return walkingPad.withConnection { connection ->
                    isConnected = true
                    block(connection)
                }
            } catch (cause: IllegalStateException) {
                retryOrThrow(cause, isConnected)
            } catch (cause: IOException) {
                retryOrThrow(cause, isConnected)
            }
        }
        return walkingPad.withConnection(block)
    }

    /**
     * Rethrows a failure of the block, and a cancellation, which is an IllegalStateException too.
     */
    private suspend fun retryOrThrow(cause: Exception, isConnected: Boolean) {
        if (isConnected || cause is CancellationException) throw cause
        echo("Connecting failed (${cause.message}); retrying", err = true)
        delay(1.seconds)
    }
}

/**
 * The Linux host's BlueZ sometimes comes back from service discovery with nothing and drops the
 * link; a retry gets through unless it's a streak, which takes a bluetooth restart.
 */
private const val NUMBER_OF_CONNECT_RETRIES = 3
