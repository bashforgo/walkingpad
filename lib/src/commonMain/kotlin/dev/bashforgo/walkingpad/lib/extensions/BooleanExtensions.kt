package dev.bashforgo.walkingpad.lib.extensions

/** [byte] read as a flag: any non-zero value is true. */
internal fun Boolean.Companion.fromByte(byte: Byte): Boolean = UInt.fromByte(byte) != 0u

/** [bytes] as one big-endian number, read as a flag: any non-zero value is true. */
internal fun Boolean.Companion.fromBytes(bytes: List<Byte>): Boolean = UInt.fromBytes(bytes) != 0u
