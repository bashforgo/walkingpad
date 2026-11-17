package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.RawPropertyValues
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import dev.bashforgo.walkingpad.lib.extensions.toBytes
import dev.bashforgo.walkingpad.lib.utilities.hex
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * The most IDs one `B1` frame can carry: 15 make a 20-byte frame, the most one write holds at the
 * default BLE MTU. A 15-ID read gets property values; a 30-ID (35-byte) one gets nothing.
 */
internal const val MAXIMUM_NUMBER_OF_PROPERTIES_PER_REQUEST = 15

internal const val READ_PROPERTIES_COMMAND_BYTE: Byte = 0xB1.toByte()

/**
 * `F7 B1 N ID1 … IDN CHK FD`: read-only; the treadmill sends the values in `B2` frames.
 */
internal fun propertiesRequest(properties: Set<Property<*>>): Request {
    require(properties.size in 1..MAXIMUM_NUMBER_OF_PROPERTIES_PER_REQUEST) {
        "Can read 1 to $MAXIMUM_NUMBER_OF_PROPERTIES_PER_REQUEST properties per request: " +
            "$properties"
    }
    return request(
        READ_PROPERTIES_COMMAND_BYTE,
        byteArrayOf(properties.size.toByte()) + properties.map { property -> property.id },
        Priority.READ,
    )
}

internal const val WRITE_PROPERTY_COMMAND_BYTE: Byte = 0xB3.toByte()

/**
 * `F7 B3 (L+1) ID V… CHK FD`: sets [property] to [code], sent big-endian in the property's length
 * `L`; higher bytes are refused.
 */
internal fun propertyWriteRequest(property: Property<*>, code: UInt): Request {
    val value = code.toBytes(property.length)
    require(UInt.fromBytes(value.asList()) == code) {
        "$property value doesn't fit in a frame: $code"
    }
    return request(
        WRITE_PROPERTY_COMMAND_BYTE,
        byteArrayOf((property.length + 1).toByte(), property.id) + value,
        Priority.SETTING,
    )
}

internal const val PROPERTY_VALUES_COMMAND_BYTE: Byte = 0xB2.toByte()
private const val INDEX_OF_FIRST_PROPERTY_BYTE = 3
private const val NUMBER_OF_CHECKSUM_AND_END_BYTES = 2

/**
 * The property values in a `B2` frame, or null for any other frame. Read
 * from byte 3: an ID, then its length's worth of value bytes,
 * until the payload ends or an unknown ID shows up.
 */
internal fun parseProperties(frame: ByteArray): RawPropertyValues? =
    if (frame.command == PROPERTY_VALUES_COMMAND_BYTE) {
        parsePayload(
            frame.asList().subList(
                INDEX_OF_FIRST_PROPERTY_BYTE,
                frame.size - NUMBER_OF_CHECKSUM_AND_END_BYTES,
            ),
            emptyMap(),
        )
    } else {
        null
    }

private tailrec fun parsePayload(
    payload: List<Byte>,
    values: RawPropertyValues,
): RawPropertyValues {
    val id = payload.firstOrNull() ?: return values
    val property = Property.fromId(id)
    val value = payload.drop(1).take(property?.length ?: 0)
    return when {
        property == null -> values.also {
            logger.warn { "Unknown property ID ${hex(byteArrayOf(id))}; rest skipped" }
        }

        value.size < property.length -> values

        else -> parsePayload(payload.drop(1 + property.length), values + (property to value))
    }
}
