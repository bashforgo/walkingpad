package dev.bashforgo.walkingpad.lib.extensions

internal fun UInt.Companion.fromByte(byte: Byte): UInt = byte.toUByte().toUInt()

/** [bytes] as one big-endian number. */
internal fun UInt.Companion.fromBytes(bytes: List<Byte>): UInt =
    bytes.fold(0u) { value, byte -> (value shl Byte.SIZE_BITS) or fromByte(byte) }

internal fun UInt.Companion.fromBoolean(boolean: Boolean): UInt = if (boolean) 1u else 0u
