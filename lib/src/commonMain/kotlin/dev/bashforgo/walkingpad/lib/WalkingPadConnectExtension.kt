package dev.bashforgo.walkingpad.lib

import com.juul.kable.Bluetooth
import com.juul.kable.Characteristic
import com.juul.kable.DiscoveredService
import com.juul.kable.State
import com.juul.kable.characteristicOf
import dev.bashforgo.walkingpad.lib.frames.frames
import dev.bashforgo.walkingpad.lib.utilities.hex
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val NOTIFY_CHARACTERISTIC =
    characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe01)

private const val CONNECT_ATTEMPTS = 3
private val RECONNECT_PAUSE = 1.seconds

/**
 * Connects and starts listening for notifications, suspending until both are done. Returns at
 * once if already connected. Fails if the WalkingPad characteristics are still missing after a
 * few connections.
 */
public suspend fun WalkingPad.connect() {
    if (connectionState.value is State.Connected) return
    val connection = connectWithRetries(this)
    transmit(this, connection)
    listen(this, connection)
}

/** Disconnects, or cancels a connection attempt, suspending until disconnected. */
public suspend fun WalkingPad.disconnect() {
    peripheral.disconnect()
}

/**
 * Connects, runs [block] and disconnects, suspending until disconnected. Disconnects also when
 * connecting or [block] fails or is cancelled.
 */
public suspend fun <T> WalkingPad.withConnection(block: suspend () -> T): T = try {
    connect()
    block()
} finally {
    withContext(NonCancellable) { disconnect() }
}

/**
 * Creates a [WalkingPad] for [candidate] and runs [block] with it [withConnection], then closes
 * it. For one-off work; to reconnect later, keep a [WalkingPad] and connect it again.
 */
public suspend fun <T> WalkingPad.Companion.withConnection(
    candidate: Candidate,
    throttleInterval: Duration = WalkingPad.DEFAULT_THROTTLE_INTERVAL,
    block: suspend (WalkingPad) -> T
): T = WalkingPad(candidate, throttleInterval).use { walkingPad ->
    walkingPad.withConnection { block(walkingPad) }
}

// Starts only after the characteristic check: an observation that exists during connect()
// makes Kable fail the connection when discovery comes back empty, defeating the retries.
private suspend fun listen(walkingPad: WalkingPad, connection: CoroutineScope) {
    val listening = CompletableDeferred<Unit>()
    connection.launch {
        walkingPad.peripheral.observe(NOTIFY_CHARACTERISTIC) { listening.complete(Unit) }
            .onEach { notification ->
                // A notification can hold several frames or part of one, so it's logged unparsed.
                walkingPad.logger.atDebug {
                    message = "Received"
                    payload = mapOf("hex" to hex(notification))
                }
            }
            .frames()
            .collect(walkingPad.replies)
    }.invokeOnCompletion { cause ->
        listening.completeExceptionally(cause ?: IllegalStateException("Stopped listening"))
    }
    listening.await()
}

private suspend fun connectWithRetries(walkingPad: WalkingPad): CoroutineScope {
    repeat(CONNECT_ATTEMPTS - 1) { attempt ->
        val connection = walkingPad.peripheral.connect()
        val missing = missingCharacteristics(walkingPad)
        if (missing.isEmpty()) return connection
        walkingPad.logger.warn {
            "Connection ${attempt + 1}: service discovery missed " +
                "${missing.map(Characteristic::characteristicUuid)}; reconnecting"
        }
        walkingPad.peripheral.disconnect()
        // Kable's JVM backend cancels the current connection when BlueZ reports a disconnect.
        // That report can arrive after disconnect() returns and would cancel the next one.
        delay(RECONNECT_PAUSE)
    }
    val connection = walkingPad.peripheral.connect()
    val missing = missingCharacteristics(walkingPad)
    check(missing.isEmpty()) {
        "Service discovery missed ${missing.map(Characteristic::characteristicUuid)} " +
            "after $CONNECT_ATTEMPTS connections"
    }
    return connection
}

// On the CLI host, BlueZ often finishes service discovery with no services at all. Kable
// discovers once per connection, so reconnect.
private fun missingCharacteristics(walkingPad: WalkingPad): List<Characteristic> {
    val discovered = walkingPad.peripheral.services.value.orEmpty().flatMap(
        DiscoveredService::characteristics
    )
    return listOf(NOTIFY_CHARACTERISTIC, WRITE_CHARACTERISTIC).filter { wanted ->
        discovered.none {
            it.serviceUuid == wanted.serviceUuid &&
                it.characteristicUuid == wanted.characteristicUuid
        }
    }
}
