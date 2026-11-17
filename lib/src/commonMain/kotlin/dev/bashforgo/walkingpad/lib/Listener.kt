package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.frames
import dev.bashforgo.walkingpad.lib.utilities.hex
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.launch

/**
 * Hands a connection its [frames]: every frame the treadmill sends, from one notification
 * subscription, numbered from 0 as they come. Kable runs an observation's onSubscription action
 * only for its first subscriber, so each request subscribes here instead, before it writes, and
 * takes only the frames numbered from its write on.
 */
internal class Listener(val frames: SharedFlow<NumberedFrame>)

/** A frame with its number, counted from 0 on each connection as frames come. */
internal typealias NumberedFrame = IndexedValue<ByteArray>

/**
 * The frames among these numbered from [numberOfEarlierFrames] on: the ones received after a
 * write, held until its count is known.
 */
internal fun Flow<NumberedFrame>.afterWrite(
    numberOfEarlierFrames: Deferred<Int>,
): Flow<ByteArray> = filter { (number, _) -> number >= numberOfEarlierFrames.await() }
    .map { (_, frame) -> frame }

private val logger = KotlinLogging.logger {}

/**
 * Subscribes to notifications and emits every frame on the returned [Listener] while
 * [connectionScope] lasts, suspending until subscribed. Counts each frame in [traffic] and clears
 * its request in flight, in one step, before emitting it. Each notification is logged unparsed,
 * as it can hold several frames or part of one.
 */
internal suspend fun listener(
    walkingPad: WalkingPad,
    connectionScope: CoroutineScope,
    traffic: MutableStateFlow<Traffic>,
): Listener {
    /** Buffered, so a request holding frames until its write doesn't hold them for the others. */
    val frames = MutableSharedFlow<NumberedFrame>(extraBufferCapacity = 64)
    val listening = CompletableDeferred<Unit>()
    connectionScope.launch {
        walkingPad.peripheral.observe(NOTIFY_CHARACTERISTIC) { listening.complete(Unit) }
            .onEach { notification ->
                logger.atDebug {
                    message = "Received"
                    payload = mapOf("hex" to hex(notification))
                }
            }
            .frames()
            .withIndex()
            .onEach { (number, frame) ->
                logger.atTrace {
                    message = "Reassembled"
                    payload = mapOf("hex" to hex(frame))
                }
                traffic.value = Traffic(numberOfFrames = number + 1, isRequestInFlight = false)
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
