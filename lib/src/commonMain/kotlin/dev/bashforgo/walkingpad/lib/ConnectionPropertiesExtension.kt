package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.MAXIMUM_NUMBER_OF_PROPERTIES_PER_REQUEST
import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.parseProperties
import dev.bashforgo.walkingpad.lib.frames.propertiesRequest
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** How often [Connection.properties] asks again for properties left out of the property values. */
public val WalkingPad.Companion.DEFAULT_NUMBER_OF_PROPERTY_RETRIES: Int get() = 3

/**
 * Reads these [properties] from the connected treadmill. Read-only. The treadmill often
 * leaves some out of its property values, so those still missing are asked for again, up to
 * [numberOfRetries] times; any still missing then are missing from the values. [Reply.NoReply]
 * only if nothing replies.
 *
 * **After a power cycle, this gets no reply until something has asked for [deviceInfo].** The
 * treadmill ignores property reads until it has answered one device info request since the
 * power cycle, on any connection, from any app. But asking for [deviceInfo] while the belt is
 * stopped ends the workout, so decide which matters more before a property read after a power
 * cycle. The same goes for everything built on this: [limits], [speedSettingLimits] and
 * [setProperty]'s read-back.
 */
public suspend fun Connection.properties(
    properties: Set<Property<*>>,
    numberOfRetries: Int = WalkingPad.DEFAULT_NUMBER_OF_PROPERTY_RETRIES,
): Reply<PropertyValues> {
    require(properties.isNotEmpty()) { "No properties to read" }
    require(numberOfRetries >= 0) { "Retries must not be negative: $numberOfRetries" }
    return readProperties(
        listener.frames,
        transmitter::enqueue,
        properties,
        numberOfRetries,
        REPLY_TIMEOUT,
    )
}

/** Property values come within ~300 ms of the request. */
private val REPLY_TIMEOUT = 1.seconds

/**
 * Reads these [properties] by [enqueue]ing `B1` requests and collecting the `B2` frames among
 * [frames], numbered as they came; [enqueue] replies with the number of frames before the write.
 * Every frame from the first write on fills in values, whichever request it answers. Each
 * round asks for all properties still missing, in as few requests as fit; each request waits
 * until its properties are in, or for [replyTimeout]; one not written doesn't wait.
 * After the first round, up to [numberOfRetries] more. [Reply.NoReply] if no `B2` frame comes at
 * all, [Reply.Disconnected] as soon as the connection ends.
 */
internal suspend fun readProperties(
    frames: Flow<IndexedValue<ByteArray>>,
    enqueue: suspend (Request) -> Reply<Int>,
    properties: Set<Property<*>>,
    numberOfRetries: Int,
    replyTimeout: Duration,
): Reply<PropertyValues> = coroutineScope {
    val values = MutableStateFlow<RawPropertyValues>(emptyMap())
    val numberOfEarlierFrames = CompletableDeferred<Int>()

    /** Undispatched, so it subscribes to the frames before the first request goes out. */
    val listening = launch(start = CoroutineStart.UNDISPATCHED) {
        frames
            .filter { (index, _) -> index >= numberOfEarlierFrames.await() }
            .mapNotNull { (_, frame) -> parseProperties(frame) }
            .collect { rawPropertyValues ->
                values.update { reported -> reported + rawPropertyValues }
            }
    }

    tailrec suspend fun ask(numberOfRetriesLeft: Int): Reply<Unit> {
        val missing = properties - values.value.keys
        if (missing.isEmpty() || numberOfRetriesLeft < 0) return Reply.Received(Unit)
        val isDisconnected = missing.chunked(
            MAXIMUM_NUMBER_OF_PROPERTIES_PER_REQUEST,
        ).any { chunk ->
            val written = enqueue(propertiesRequest(chunk.toSet()))
            if (written is Reply.Received) {
                numberOfEarlierFrames.complete(written.value)
                withTimeoutOrNull(replyTimeout) {
                    values.first { reported -> reported.keys.containsAll(chunk) }
                }
            }
            written == Reply.Disconnected
        }
        return if (isDisconnected) Reply.Disconnected else ask(numberOfRetriesLeft - 1)
    }

    val asked = ask(numberOfRetries)
    listening.cancel()
    asked.mapNotNull {
        values.value.takeIf { reported -> reported.isNotEmpty() }
            ?.filterKeys(properties::contains)
            ?.let(PropertyValues::fromRawPropertyValues)
    }
}
