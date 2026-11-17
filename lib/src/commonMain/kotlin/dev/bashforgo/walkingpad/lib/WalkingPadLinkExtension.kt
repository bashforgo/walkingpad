package dev.bashforgo.walkingpad.lib

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext

/**
 * The default silence timeout of [WalkingPad.link].
 */
public val WalkingPad.Companion.DEFAULT_SILENCE_TIMEOUT: Duration get() = 6.seconds

/**
 * Keeps this WalkingPad connected while collected, and emits the state of the link:
 * [Link.Connecting], then [Link.Up] with a new [Connection] each time it connects. When
 * connecting fails, the link drops, or requests get no frame back for [silenceTimeout] (a link can
 * die silently: writes go out, nothing comes back), it disconnects, emits [Link.Down] and
 * connects again a second later, for as long as it is collected. Silence shows only while
 * requests go out, e.g. while the collector polls [status].
 *
 * It sends nothing itself. In particular it never asks for [deviceInfo], which would end a
 * stopped workout, so a workout goes on across reconnects. Requests on an ended [Connection] fail
 * and are never sent again on the next one.
 *
 * Cancel the collection to disconnect. Collect it once, and don't use [withConnection] meanwhile.
 *
 * ```
 * walkingPad.link()
 *     .filterIsInstance<Link.Up>()
 *     .flatMapLatest { up ->
 *         flow {
 *             while (true) {
 *                 emit(up.connection.status())
 *                 delay(300.milliseconds)
 *             }
 *         }
 *     }
 * ```
 */
public fun WalkingPad.link(
    silenceTimeout: Duration = WalkingPad.DEFAULT_SILENCE_TIMEOUT,
): Flow<Link> {
    require(silenceTimeout.isPositive()) { "Silence timeout must be positive: $silenceTimeout" }
    return flow {
        try {
            keepUp(this@link, silenceTimeout)
        } finally {
            withContext(NonCancellable) { disconnect() }
        }
    }
}

private val logger = KotlinLogging.logger {}

/** Keeps a connect that fails immediately from spinning. */
private val RECONNECT_DELAY = 1.seconds

private tailrec suspend fun FlowCollector<Link>.keepUp(
    walkingPad: WalkingPad,
    silenceTimeout: Duration,
): Nothing {
    emit(Link.Connecting)
    val cause = runCatching { walkingPad.connect() }.fold(
        onSuccess = { connection ->
            logger.info { "Link up" }
            emit(Link.Up(connection))
            awaitEnd(connection, silenceTimeout)
        },
        // Errors and cancellation aren't a failed connect.
        onFailure = { cause ->
            val isFailedConnect = cause is Exception && cause !is CancellationException
            if (isFailedConnect) cause else throw cause
        },
    )
    walkingPad.disconnect()
    logger.warn { "Link down: ${cause.message}; reconnecting in $RECONNECT_DELAY" }
    emit(Link.Down(cause))
    delay(RECONNECT_DELAY)
    keepUp(walkingPad, silenceTimeout)
}

/** Returns why the connection ended: it dropped, or went silent. */
private suspend fun awaitEnd(connection: Connection, silenceTimeout: Duration): Throwable = merge(
    flow {
        connection.scope.coroutineContext.job.join()
        emit(IllegalStateException("Connection lost"))
    },
    silence(connection.traffic.map { traffic -> traffic.isRequestInFlight }, silenceTimeout).map {
        IllegalStateException("No reply for $silenceTimeout")
    },
).first()

/** Emits once a request written since the last frame came has had none for [timeout]. */
@OptIn(FlowPreview::class)
private fun silence(isRequestInFlight: Flow<Boolean>, timeout: Duration): Flow<Unit> =
    isRequestInFlight
        .debounce(timeout)
        .filter { isAwaiting -> isAwaiting }
        .map {}
