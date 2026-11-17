package dev.bashforgo.walkingpad.lib.testing

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.RawPropertyValues
import dev.bashforgo.walkingpad.lib.extensions.toBytes
import dev.bashforgo.walkingpad.lib.frames.parseProperties
import dev.bashforgo.walkingpad.lib.utilities.hex

/** [PropertyValues] from each property's value bytes, as the treadmill sends them. */
@TestOnly
public fun propertyValuesOf(vararg values: Pair<Property<*>, List<Byte>>): PropertyValues =
    PropertyValues.fromRawPropertyValues(values.toMap())

/**
 * The [PropertyValues] in `B2` [frames], such as those in `KnownValues.kt`, merged into one set
 * of values: a later frame's value wins.
 */
@TestOnly
public fun propertyValuesOf(vararg frames: ByteArray): PropertyValues =
    PropertyValues.fromRawPropertyValues(
        frames.fold(emptyMap()) { rawPropertyValues, frame ->
            val values = parseProperties(frame)
            rawPropertyValues + requireNotNull(values) { "Not a properties frame: ${hex(frame)}" }
        },
    )

/** [property]'s value bytes for [value], big-endian, as the treadmill sends them. */
@TestOnly
public fun rawValueOf(property: Property<*>, value: UInt): List<Byte> =
    value.toBytes(property.length).asList()

/** The raw values the treadmill sends, from each property's value bytes. */
@TestOnly
internal fun rawPropertyValuesOf(vararg values: Pair<Property<*>, List<Byte>>): RawPropertyValues =
    values.toMap()

/** A property's value bytes, as the treadmill sends them, from [hex]. */
@TestOnly
internal fun value(hex: String): List<Byte> = bytes(hex).asList()
