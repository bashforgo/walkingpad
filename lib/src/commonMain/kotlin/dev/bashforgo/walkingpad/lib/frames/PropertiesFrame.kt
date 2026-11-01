package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.RawPropertyValues
import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/**
 * The most IDs one `B1` frame can carry: 15 make a 20-byte frame, the most one write holds at the
 * default BLE MTU. A 15-ID read gets a reply; a 30-ID (35-byte) one gets nothing.
 */
internal const val MAX_PROPERTIES_PER_REQUEST = 15

private const val READ_PROPERTIES: Byte = 0xB1.toByte()

/**
 * `F7 B1 N ID1 … IDN CHK FD`: read-only; the replies are `B2` frames.
 */
internal fun propertiesRequest(properties: Set<Property<*>>): Request {
    require(properties.size in 1..MAX_PROPERTIES_PER_REQUEST) {
        "Can read 1 to $MAX_PROPERTIES_PER_REQUEST properties per request: $properties"
    }
    return request(
        READ_PROPERTIES,
        byteArrayOf(properties.size.toByte()) + properties.map { property -> property.id.toByte() },
        Priority.READ
    )
}

private const val WRITE_PROPERTY: Byte = 0xB3.toByte()

/**
 * `F7 B3 (L+1) ID V… CHK FD`: sets [property] to [code], sent big-endian in the property's length
 * `L`; higher bytes are refused.
 */
internal fun propertyWriteRequest(property: Property<*>, code: UInt): Request {
    val value = (property.length - 1 downTo 0).map { byteIndex ->
        (code shr byteIndex * Byte.SIZE_BITS).toByte()
    }
    require(UInt.fromBytes(value) == code) { "$property value doesn't fit in a frame: $code" }
    return request(
        WRITE_PROPERTY,
        byteArrayOf((property.length + 1).toByte(), property.id.toByte()) + value,
        Priority.SETTING
    )
}

private const val PROPERTY_VALUES: Byte = 0xB2.toByte()
private const val FIRST_PROPERTY = 3
private const val CHECKSUM_AND_END = 2

/**
 * The property values in a `B2` frame, or null for any other frame. Read
 * from byte 3: an ID, then its length's worth of value bytes,
 * until the payload ends or an unknown ID shows up.
 */
internal fun parseProperties(frame: ByteArray): RawPropertyValues? {
    if (frame[1] != PROPERTY_VALUES) return null
    return parsePayload(
        frame.asList().subList(FIRST_PROPERTY, frame.size - CHECKSUM_AND_END),
        emptyMap()
    )
}

private tailrec fun parsePayload(
    payload: List<Byte>,
    values: RawPropertyValues
): RawPropertyValues {
    val property = payload.firstOrNull()?.let(Property.Companion::fromId)
        ?: return values
    val value = payload.drop(1).take(property.length)
    return if (value.size < property.length) {
        values
    } else {
        parsePayload(payload.drop(1 + property.length), values + (property to value))
    }
}
