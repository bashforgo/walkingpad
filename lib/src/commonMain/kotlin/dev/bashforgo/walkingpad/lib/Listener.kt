package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.frames
import dev.bashforgo.walkingpad.lib.utilities.hex
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Hands a connection its [replies]: every reply frame, from one notification subscription. Kable
 * runs an observation's onSubscription action only for its first subscriber, so each request
 * subscribes here instead, before it writes.
 */
internal class Listener(val replies: SharedFlow<ByteArray>)

/**
 * Subscribes to notifications and emits every reply frame on the returned [Listener] while
 * [connectionScope] lasts, suspending until subscribed. Starts only after the characteristic
 * check: an observation that exists during connecting makes Kable fail the connection when
 * discovery comes back empty, defeating the retries.
 */
internal suspend fun listener(walkingPad: WalkingPad, connectionScope: CoroutineScope): Listener {
    val replies = MutableSharedFlow<ByteArray>()
    val listening = CompletableDeferred<Unit>()
    connectionScope.launch {
        walkingPad.peripheral.observe(NOTIFY_CHARACTERISTIC) { listening.complete(Unit) }
            .onEach { notification ->
                // A notification can hold several frames or part of one, so it's logged unparsed.
                walkingPad.logger.atDebug {
                    message = "Received"
                    payload = mapOf("hex" to hex(notification))
                }
            }
            .frames()
            .collect(replies)
    }.invokeOnCompletion { cause ->
        listening.completeExceptionally(cause ?: IllegalStateException("Stopped listening"))
    }
    // Kable's JVM backend only logs a failure to start observing, so it may never subscribe.
    withTimeoutOrNull(SUBSCRIBE_TIMEOUT) { listening.await() }
        ?: error("Notifications didn't start within $SUBSCRIBE_TIMEOUT")
    return Listener(replies)
}

// Notifications normally start within ~100 ms of connecting.
private val SUBSCRIBE_TIMEOUT = 5.seconds
