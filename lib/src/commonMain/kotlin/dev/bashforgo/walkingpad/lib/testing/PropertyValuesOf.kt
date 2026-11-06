package dev.bashforgo.walkingpad.lib.testing

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues

/** [PropertyValues] from each property's value bytes, as the treadmill sends them. */
@TestOnly
public fun propertyValuesOf(vararg values: Pair<Property<*>, List<Byte>>): PropertyValues =
    PropertyValues.fromRawPropertyValues(values.toMap())
