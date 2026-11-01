package dev.bashforgo.walkingpad.lib.extensions

/** [bytes] as UTF-8 text. */
internal fun String.Companion.fromBytes(bytes: List<Byte>): String =
    bytes.toByteArray().decodeToString()
