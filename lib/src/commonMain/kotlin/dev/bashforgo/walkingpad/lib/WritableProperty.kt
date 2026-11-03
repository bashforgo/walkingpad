package dev.bashforgo.walkingpad.lib

/**
 * A [Property] that can be set (`Connection.setProperty`), only to known values.
 * The entries are in [Property]'s companion object, e.g. [Property.UNIT_SYSTEM].
 */
public class WritableProperty<T> internal constructor(
    name: String,
    id: Byte,
    length: Int,
    decode: (List<Byte>) -> T,
    internal val encode: (T) -> UInt,
) : Property<T>(name, id, length, decode)
