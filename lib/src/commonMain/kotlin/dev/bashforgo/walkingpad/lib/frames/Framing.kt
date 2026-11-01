package dev.bashforgo.walkingpad.lib.frames

internal const val FRAME_END: Byte = 0xFD.toByte()

internal fun checksum(body: List<Byte>): Byte = body.sumOf(Byte::toInt).toByte()
