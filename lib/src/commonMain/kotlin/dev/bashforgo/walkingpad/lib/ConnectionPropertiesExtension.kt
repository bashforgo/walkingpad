package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.MAX_NUMBER_OF_PROPERTIES_PER_REQUEST
import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.frames
import dev.bashforgo.walkingpad.lib.frames.parseProperties
import dev.bashforgo.walkingpad.lib.frames.propertiesRequest
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** How often [Connection.properties] asks again for properties left out of a reply. */
public val WalkingPad.Companion.DEFAULT_NUMBER_OF_PROPERTY_RETRIES: Int get() = 3

/**
 * Reads these [properties] from the connected treadmill. Read-only. The treadmill often
 * leaves some out of a reply, so those still missing are asked for again, up to [numberOfRetries]
 * times; any still missing then are missing from the values. Fails only if nothing replies.
 *
 * **After the treadmill is powered on, this gets no reply until something has asked for
 * [deviceInfo].** The treadmill ignores property reads until it has answered one device info
 * request since power-on, on any connection, from any app. But asking for [deviceInfo] while
 * the belt is stopped ends the workout, so decide which matters more before reading properties
 * after a power cycle. The same goes for everything built on this: [limits],
 * [speedSettingLimits] and [setProperty]'s read-back.
 */
public suspend fun Connection.properties(
    properties: Set<Property<*>>,
    numberOfRetries: Int = WalkingPad.DEFAULT_NUMBER_OF_PROPERTY_RETRIES
): PropertyValues {
    require(properties.isNotEmpty()) { "No properties to read" }
    require(numberOfRetries >= 0) { "Retries must not be negative: $numberOfRetries" }
    return checkNotNull(reportedProperties(properties, numberOfRetries)) {
        "No reply to reading $properties"
    }
}

// Reply frames come within ~300 ms of the request.
private val REPLY_TIMEOUT = 1.seconds

/** [properties], or null if nothing replies. */
internal suspend fun Connection.reportedProperties(
    properties: Set<Property<*>>,
    numberOfRetries: Int = WalkingPad.DEFAULT_NUMBER_OF_PROPERTY_RETRIES
): PropertyValues? =
    readProperties(listener.replies, this::enqueue, properties, numberOfRetries, REPLY_TIMEOUT)

/**
 * Reads these [properties] by [enqueue]ing `B1` requests and collecting the `B2` frames among
 * [replies]. Every frame that comes during the read fills in values, whichever request it
 * replies to. Each round asks for all properties still missing, in as few requests as fit; each
 * request waits until its properties are in, or for [replyTimeout]. After the first round, up to
 * [numberOfRetries] more. Null if no `B2` frame comes at all.
 */
internal suspend fun readProperties(
    replies: Flow<ByteArray>,
    enqueue: suspend (Request) -> Unit,
    properties: Set<Property<*>>,
    numberOfRetries: Int,
    replyTimeout: Duration
): PropertyValues? = coroutineScope {
    val values = MutableStateFlow<RawPropertyValues>(emptyMap())
    // Undispatched, so it subscribes to the replies before the first request goes out.
    val listening = launch(start = CoroutineStart.UNDISPATCHED) {
        replies.mapNotNull(::parseProperties).collect { reply ->
            values.update { reported -> reported + reply }
        }
    }

    tailrec suspend fun ask(numberOfRetriesLeft: Int) {
        val missing = properties - values.value.keys
        if (missing.isEmpty() || numberOfRetriesLeft < 0) return
        missing.chunked(MAX_NUMBER_OF_PROPERTIES_PER_REQUEST).forEach { chunk ->
            enqueue(propertiesRequest(chunk.toSet()))
            withTimeoutOrNull(replyTimeout) {
                values.first { reported -> reported.keys.containsAll(chunk) }
            }
        }
        ask(numberOfRetriesLeft - 1)
    }

    ask(numberOfRetries)
    listening.cancel()
    values.value.takeIf { reported -> reported.isNotEmpty() }
        ?.let { reported -> PropertyValues(reported.filterKeys(properties::contains)) }
}
