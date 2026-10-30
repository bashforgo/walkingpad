package dev.bashforgo.walkingpad.treadmill

import kotlin.time.Duration
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.withTimeoutOrNull

private const val READ_PROPERTIES: Byte = 0xB1.toByte()
private const val PROPERTY_VALUES: Byte = 0xB2.toByte()

private const val FIRST_PROPERTY = 3
private const val CHECKSUM_AND_END = 2

/**
 * The most IDs one `B1` frame can carry: 15 make a 20-byte frame, the most one write holds at the
 * default BLE MTU. A 15-ID read is answered; a 30-ID (35-byte) one gets nothing.
 */
internal const val MAX_PROPERTIES_PER_REQUEST = 15

/**
 * `F7 B1 N ID1 … IDN CHK FD`: read-only, answered by `B2` frames.
 */
internal fun propertiesRequest(properties: Set<Property<*>>): ByteArray {
    require(properties.size in 1..MAX_PROPERTIES_PER_REQUEST) {
        "Can read 1 to $MAX_PROPERTIES_PER_REQUEST properties per request: $properties"
    }
    return request(
        READ_PROPERTIES,
        byteArrayOf(properties.size.toByte()) + properties.map { it.id.toByte() }
    )
}

/**
 * The property values in a `B2` frame, or null for any other frame. Read
 * from byte 3: an ID, then its length's worth of
 * value bytes, until the payload ends or an unknown ID shows up.
 */
internal fun parseProperties(frame: ByteArray): Map<Property<*>, List<Byte>>? =
    frame.takeIf { it[1] == PROPERTY_VALUES }?.propertyValues(FIRST_PROPERTY, emptyMap())

private tailrec fun ByteArray.propertyValues(
    index: Int,
    values: Map<Property<*>, List<Byte>>
): Map<Property<*>, List<Byte>> {
    val payloadEnd = size - CHECKSUM_AND_END
    val property = Property.entries.firstOrNull { index < payloadEnd && it.id == unsigned(index) }
        ?: return values
    val valueEnd = index + 1 + property.length
    return if (valueEnd > payloadEnd) {
        values
    } else {
        propertyValues(valueEnd, values + (property to slice(index + 1 until valueEnd)))
    }
}

/**
 * The requested [properties] among these reported values, merged across frames. The treadmill
 * can split its reply over several `B2` frames, mixed with values nobody asked for, and can leave
 * requested ones out. So: wait up to [replyTimeout] for the first frame, then merge until all are
 * in or no frame has come for [quietTime]. Empty if the reply held none of them; null if no frame
 * came at all.
 */
internal suspend fun Flow<Map<Property<*>, List<Byte>>>.propertiesReply(
    properties: Set<Property<*>>,
    replyTimeout: Duration,
    quietTime: Duration
): Map<Property<*>, List<Byte>>? = coroutineScope {
    val requested = map { values -> values.filterKeys { it in properties } }.produceIn(this)
    requested.receiveWithin(replyTimeout)
        ?.let { requested.merge(it, properties, quietTime) }
        .also { requested.cancel() }
}

private tailrec suspend fun ReceiveChannel<Map<Property<*>, List<Byte>>>.merge(
    values: Map<Property<*>, List<Byte>>,
    properties: Set<Property<*>>,
    quietTime: Duration
): Map<Property<*>, List<Byte>> {
    val next = if (values.keys.containsAll(properties)) null else receiveWithin(quietTime)
    return if (next == null) values else merge(values + next, properties, quietTime)
}

private suspend fun <T> ReceiveChannel<T>.receiveWithin(timeout: Duration): T? =
    withTimeoutOrNull(timeout) { receiveCatching().getOrNull() }
