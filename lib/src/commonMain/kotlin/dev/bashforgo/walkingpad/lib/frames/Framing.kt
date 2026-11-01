package dev.bashforgo.walkingpad.lib.frames

internal const val FRAME_END: Byte = 0xFD.toByte()

private const val INDEX_OF_COMMAND_BYTE = 1

internal val ByteArray.command: Byte get() = this[INDEX_OF_COMMAND_BYTE]

internal val List<Byte>.command: Byte? get() = getOrNull(INDEX_OF_COMMAND_BYTE)

internal fun checksum(body: List<Byte>): Byte = body.sumOf(Byte::toInt).toByte()
