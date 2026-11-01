package dev.bashforgo.walkingpad.lib.extensions

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** [bytes] as one big-endian number of seconds. */
internal fun Duration.Companion.fromBytes(bytes: List<Byte>): Duration =
    UInt.fromBytes(bytes).toLong().seconds
