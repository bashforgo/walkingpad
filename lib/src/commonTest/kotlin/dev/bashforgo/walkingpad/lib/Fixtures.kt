package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.utilities.hex

// Captured from the treadmill: its reply to the info request, followed by a B2 frame.
internal val infoReply = bytes("F8 A5 4D 52 49 15 08 78 05 00 00 00 00 1C 9D 09 1E 7D 84 FD")
internal val recordId = bytes("F8 B2 05 19 6A E3 C5 BC 9E FD")

// Captured from the treadmill, right after the info reply and record ID.
internal val timeReply = bytes("F8 B2 03 0D 02 48 0C FD")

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

// Captured from the treadmill: walking at 4.0 km/h in manual mode, 35 s in.
internal val walkingReply = listOf(
    bytes("F8 B2 0F 01 01 09 01 0C 28 0D 00 23 07 3C 11 28 03 07 B7 FD"),
    bytes("F8 B2 0E 02 00 03 0B 00 00 CA 05 00 00 44 FD 06 00 E6 FD"),
    bytes("F8 B2 08 04 00 00 19 6A E4 A1 A8 6E FD")
)

// Captured from the treadmill, running in manual mode.
internal val statusReply = bytes("F8 A2 01 28 01 00 07 6C 00 00 D2 00 0B 30 00 00 00 00 4C FD")

// Captured from the treadmill; the countdown one is the answer to a start/stop toggle.
internal val readyManualReply =
    bytes("F8 A2 00 00 01 00 00 BE 00 00 0A 00 00 BF 00 00 00 00 2A FD")
internal val readyAutoReply = bytes("F8 A2 00 00 00 00 00 AE 00 00 09 00 00 AF 00 00 00 00 08 FD")
internal val standbyReply = bytes("F8 A2 04 00 02 00 00 00 00 00 00 00 00 00 00 00 00 00 A8 FD")
internal val countdownReply = bytes("F8 A2 09 00 01 00 00 00 00 00 00 00 00 00 01 00 03 00 B0 FD")

// Captured from the treadmill: the answer to starting the calibration, and a poll reply while
// the child lock is on.
internal val calibrationStartReply =
    bytes("F8 A2 09 00 04 00 00 00 00 00 00 00 00 00 01 00 11 00 C1 FD")
internal val childLockReply = bytes("F8 A2 00 00 05 00 00 00 00 00 00 00 00 00 01 00 00 00 A8 FD")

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
