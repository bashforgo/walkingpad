package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.utilities.hex

// Captured from the treadmill: its reply to the info request, followed by a B2 frame.
internal val infoReply = bytes("F8 A5 4D 52 49 15 08 78 05 00 00 00 00 1C 9D 09 1E 7D 84 FD")
internal val recordId = bytes("F8 B2 05 19 6A E3 C5 BC 9E FD")

// Captured from the treadmill: one reply to the default connect read, which left out INITIAL.
internal val connectReadReply = bytes("F8 B2 0B 15 00 07 3C 18 78 16 00 09 1E 01 E3 FD")

// Captured from the treadmill: its answer to setting MAX_SPEED to 12.0 km/h with B3.
internal val maxSpeedEcho = bytes("F8 B2 02 18 78 44 FD")

// Captured from the treadmill: its reply to reading STARTUP_TYPE alone.
internal val startupTypeReply = bytes("F8 B2 02 13 00 C7 FD")

// Captured from the treadmill: one notification answering a 15-ID read, in three frames.
internal val splitReply = listOf(
    bytes("F8 B2 0F 01 02 09 00 0C 00 0D 00 00 15 00 07 3C 11 28 77 FD"),
    bytes("F8 B2 0E 02 00 00 0B 00 00 00 03 07 05 00 00 44 FD 1D FD"),
    bytes("F8 B2 0D 06 00 04 00 00 16 00 09 19 6A E4 8C 29 04 FD")
)

// Captured from the treadmill, running in manual mode.
internal val statusReply = bytes("F8 A2 01 28 01 00 07 6C 00 00 D2 00 0B 30 00 00 00 00 4C FD")

// Captured from the treadmill: its reply to the parameters query.
internal val parametersReply =
    bytes("F8 A6 00 00 44 FD 00 78 28 00 02 07 00 00 3C 00 00 00 CC FD")

// Captured from the treadmill: its reply to setting the startup speed to 3.5 km/h.
internal val startupSpeedWriteReply =
    bytes("F8 A6 00 00 44 FD 00 78 23 00 02 07 00 00 3C 00 00 00 C7 FD")

internal fun bytes(hex: String): ByteArray =
    hex.split(" ").map { it.toInt(16).toByte() }.toByteArray()

internal fun value(hex: String) = bytes(hex).asList()

internal fun rawValues(vararg values: Pair<Property<*>, List<Byte>>) = mapOf(*values)
