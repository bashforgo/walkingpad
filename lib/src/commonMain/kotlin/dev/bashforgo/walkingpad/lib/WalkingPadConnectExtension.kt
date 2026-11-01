package dev.bashforgo.walkingpad.lib

import arrow.resilience.Schedule
import arrow.resilience.retry
import com.juul.kable.Characteristic
import com.juul.kable.DiscoveredService
import com.juul.kable.State
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private val logger = KotlinLogging.logger {}

/**
 * Connects, runs [block] with the [Connection] and disconnects, suspending until disconnected.
 * Disconnects also when connecting or [block] fails or is canceled. Fails if already connected,
 * and if connecting still fails after a few attempts.
 */
public suspend fun <T> WalkingPad.withConnection(block: suspend (Connection) -> T): T {
    // Checked before the try, so it doesn't disconnect the connection that is already there.
    check(connectionState.value !is State.Connected) { "Already connected" }
    return try {
        block(connect())
    } finally {
        withContext(NonCancellable) { disconnect() }
    }
}

/**
 * Disconnects, or cancels a connection attempt, suspending until disconnected. This ends the
 * current [Connection].
 */
public suspend fun WalkingPad.disconnect() {
    logger.info { "Disconnecting" }
    peripheral.disconnect()
}

/**
 * Connects and starts sending and listening, suspending until all are ready. Fails if
 * connecting still fails after a few attempts; the caller disconnects.
 */
internal suspend fun WalkingPad.connect(): Connection = try {
    logger.info { "Connecting" }
    val connectionScope = connectWithRetries(this)
    val transmitter = transmitter(this, connectionScope)
    val listener = listener(this, connectionScope)
    logger.info { "Connected" }
    Connection(this, connectionScope, transmitter, listener)
} catch (cause: CancellationException) {
    // A link that drops while connecting cancels the connection's scope, and that cancellation
    // surfaces here. Only the caller's own cancellation may pass as one.
    currentCoroutineContext().ensureActive()
    throw DisconnectedException(cause)
}

private const val NUMBER_OF_CONNECT_RETRIES = 2L

// Retries only missing characteristics; any other failure goes to the caller at once. Kable's JVM
// backend cancels the current connection when BlueZ reports a disconnect. That report can arrive
// after disconnect() returns and would cancel the next one, hence the pause.
private val CONNECT_RETRY_SCHEDULE: Schedule<MissingCharacteristicsException, Long> =
    Schedule.spaced<MissingCharacteristicsException>(1.seconds) zipLeft
        Schedule.recurs(NUMBER_OF_CONNECT_RETRIES)

private suspend fun connectWithRetries(walkingPad: WalkingPad): CoroutineScope =
    CONNECT_RETRY_SCHEDULE
        .log { cause, _ -> logger.warn { "${cause.message}; reconnecting" } }
        .retry { connectOnce(walkingPad) }

// A normal connect takes 0.3–11 s. One can also block with no end, e.g. on BlueZ when the device
// went away meanwhile.
private val CONNECT_TIMEOUT = 15.seconds

// Disconnects again if connecting takes too long or the WalkingPad characteristics are missing.
private suspend fun connectOnce(walkingPad: WalkingPad): CoroutineScope {
    val connectionScope = withTimeoutOrNull(CONNECT_TIMEOUT) { walkingPad.peripheral.connect() }
        ?: run {
            walkingPad.peripheral.disconnect()
            error("Connecting took over $CONNECT_TIMEOUT")
        }
    val missing = missingCharacteristics(walkingPad)
    if (missing.isEmpty()) return connectionScope
    walkingPad.peripheral.disconnect()
    throw MissingCharacteristicsException(missing)
}

private class MissingCharacteristicsException(missing: List<Characteristic>) :
    IllegalStateException(
        "Service discovery missed ${missing.map(Characteristic::characteristicUuid)}"
    )

// On the CLI host, BlueZ often finishes service discovery with no services at all. Kable
// discovers once per connection, so reconnect.
private fun missingCharacteristics(walkingPad: WalkingPad): List<Characteristic> {
    val discovered = walkingPad.peripheral.services.value.orEmpty().flatMap(
        DiscoveredService::characteristics
    )
    return listOf(NOTIFY_CHARACTERISTIC, WRITE_CHARACTERISTIC).filter { wanted ->
        discovered.none { characteristic ->
            characteristic.serviceUuid == wanted.serviceUuid &&
                characteristic.characteristicUuid == wanted.characteristicUuid
        }
    }
}
