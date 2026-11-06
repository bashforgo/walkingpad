package dev.bashforgo.walkingpad.lib

import com.juul.kable.State
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

private val logger = KotlinLogging.logger {}

/**
 * Connects, runs [block] with the [Connection] and disconnects, suspending until disconnected.
 * Disconnects also when connecting or [block] fails or is canceled. Fails if already connected,
 * and if connecting fails. The already-connected check comes before the try, so it doesn't
 * disconnect the connection that is already there.
 */
public suspend fun <T> WalkingPad.withConnection(block: suspend (Connection) -> T): T {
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
 * connecting fails; the caller disconnects. A link that drops while connecting cancels the
 * connection's scope, and that cancellation surfaces as a [DisconnectedException]. Only the
 * caller's own cancellation may pass as one.
 */
internal suspend fun WalkingPad.connect(): Connection = try {
    logger.info { "Connecting" }
    val connectionScope = peripheral.connect()
    val isRequestInFlight = MutableStateFlow(false)
    val numberOfFrames = MutableStateFlow(0)
    val transmitter = transmitter(this, connectionScope, isRequestInFlight, numberOfFrames)
    val listener = listener(this, connectionScope, isRequestInFlight, numberOfFrames)
    logger.info { "Connected" }
    Connection(this, connectionScope, transmitter, listener, isRequestInFlight)
} catch (cause: CancellationException) {
    currentCoroutineContext().ensureActive()
    throw DisconnectedException(cause)
}
