package dev.bashforgo.walkingpad.lib.extensions

internal fun UInt.Companion.fromByte(byte: Byte): UInt = byte.toUByte().toUInt()

/** [bytes] as one big-endian number. */
internal fun UInt.Companion.fromBytes(bytes: List<Byte>): UInt =
    bytes.fold(0u) { value, byte -> (value shl Byte.SIZE_BITS) or fromByte(byte) }

/** The low [numberOfBytes] bytes of this number, big-endian; higher bytes are dropped. */
internal fun UInt.toBytes(numberOfBytes: Int): ByteArray {
    require(numberOfBytes in 0..UInt.SIZE_BYTES) { "A UInt has no $numberOfBytes bytes" }
    return ByteArray(numberOfBytes) { index ->
        (this shr (Byte.SIZE_BITS * (numberOfBytes - 1 - index))).toByte()
    }
}

internal fun UInt.Companion.fromBoolean(boolean: Boolean): UInt = if (boolean) 1u else 0u
