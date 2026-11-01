package dev.bashforgo.walkingpad.lib.extensions

import kotlin.time.Instant

/** [bytes] as one big-endian number of seconds since the epoch. */
internal fun Instant.Companion.fromBytes(bytes: List<Byte>): Instant =
    fromEpochSeconds(UInt.fromBytes(bytes).toLong())
