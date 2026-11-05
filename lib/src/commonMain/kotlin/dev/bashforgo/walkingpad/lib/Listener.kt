package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.frames
import dev.bashforgo.walkingpad.lib.utilities.hex
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.launch

/**
 * Hands a connection its [frames]: every frame the treadmill sends, from one notification
 * subscription, numbered from 0 as they come. Kable runs an observation's onSubscription action
 * only for its first subscriber, so each request subscribes here instead, before it writes, and
 * takes only the frames numbered from its write on.
 */
internal class Listener(val frames: SharedFlow<IndexedValue<ByteArray>>)

private val logger = KotlinLogging.logger {}

/**
 * Subscribes to notifications and emits every frame on the returned [Listener] while
 * [connectionScope] lasts, suspending until subscribed. Clears [isRequestInFlight] and counts
 * [numberOfFrames] at each frame, before emitting it.
 */
internal suspend fun listener(
    walkingPad: WalkingPad,
    connectionScope: CoroutineScope,
    isRequestInFlight: MutableStateFlow<Boolean>,
    numberOfFrames: MutableStateFlow<Int>,
): Listener {
    // Buffered, so a request holding frames until its write doesn't hold them for the others.
    val frames = MutableSharedFlow<IndexedValue<ByteArray>>(extraBufferCapacity = 64)
    val listening = CompletableDeferred<Unit>()
    connectionScope.launch {
        walkingPad.peripheral.observe(NOTIFY_CHARACTERISTIC) { listening.complete(Unit) }
            .onEach { notification ->
                // A notification can hold several frames or part of one, so it's logged unparsed.
                logger.atDebug {
                    message = "Received"
                    payload = mapOf("hex" to hex(notification))
                }
            }
            .frames()
            .withIndex()
            .onEach { (index, frame) ->
                logger.atTrace {
                    message = "Reassembled"
                    payload = mapOf("hex" to hex(frame))
                }
                isRequestInFlight.value = false
                numberOfFrames.value = index + 1
            }
            .collect(frames)
    }.invokeOnCompletion { cause ->
        logger.debug { "Stopped listening: ${cause?.message ?: "notifications ended"}" }
        listening.completeExceptionally(cause ?: IllegalStateException("Stopped listening"))
    }
    listening.await()
    logger.debug { "Listening" }
    return Listener(frames)
}
