package dev.bashforgo.walkingpad.lib

// Captured from the treadmill: its reply to the info request, followed by a B2 frame.
internal val deviceInfoFrame = bytes("F8 A5 4D 52 49 15 08 78 05 00 00 00 00 1C 9D 09 1E 7D 84 FD")
internal val recordIdFrame = bytes("F8 B2 05 19 6A E3 C5 BC 9E FD")

// Captured from the treadmill, right after the info reply and record ID.
internal val timeFrame = bytes("F8 B2 03 0D 02 48 0C FD")

// Captured from the treadmill: one reply to the default connect read, which left out INITIAL.
internal val connectReadFrame = bytes("F8 B2 0B 15 00 07 3C 18 78 16 00 09 1E 01 E3 FD")

// Captured from the treadmill: its reply to setting MAX_SPEED to 12.0 km/h with B3.
internal val maxSpeedFrame = bytes("F8 B2 02 18 78 44 FD")

// Captured from the treadmill: its reply to setting MAX_WALKING_SPEED to 1.6 km/h, raised to 2.0.
internal val raisedMaxWalkingSpeedFrame = bytes("F8 B2 02 07 14 CF FD")

// Captured from the treadmill: its reply to turning CHILD_LOCK on, with the mode child lock.
internal val childLockOnFrame = bytes("F8 B2 04 10 01 01 05 CD FD")

// Captured from the treadmill: its reply to reading STARTUP_TYPE alone.
internal val startupTypeFrame = bytes("F8 B2 02 13 00 C7 FD")

// Built to the treadmill's B2 layout: its reply to reading HANDRAIL alone.
internal val handrailDownFrame = bytes("F8 B2 02 15 00 C9 FD")
internal val handrailUpFrame = bytes("F8 B2 02 15 01 CA FD")

// Captured from the treadmill: one notification replying to a 15-ID read, in three frames.
internal val splitFrames = listOf(
    bytes("F8 B2 0F 01 02 09 00 0C 00 0D 00 00 15 00 07 3C 11 28 77 FD"),
    bytes("F8 B2 0E 02 00 00 0B 00 00 00 03 07 05 00 00 44 FD 1D FD"),
    bytes("F8 B2 0D 06 00 04 00 00 16 00 09 19 6A E4 8C 29 04 FD"),
)

// Captured from the treadmill: walking at 4.0 km/h in manual mode, 35 s in.
internal val walkingFrames = listOf(
    bytes("F8 B2 0F 01 01 09 01 0C 28 0D 00 23 07 3C 11 28 03 07 B7 FD"),
    bytes("F8 B2 0E 02 00 03 0B 00 00 CA 05 00 00 44 FD 06 00 E6 FD"),
    bytes("F8 B2 08 04 00 00 19 6A E4 A1 A8 6E FD"),
)

// Captured from the treadmill, running in manual mode.
internal val statusFrame = bytes("F8 A2 01 28 01 00 07 6C 00 00 D2 00 0B 30 00 00 00 00 4C FD")

// Captured from the treadmill; the countdown one is the reply to a start/stop toggle.
internal val readyManualFrame =
    bytes("F8 A2 00 00 01 00 00 BE 00 00 0A 00 00 BF 00 00 00 00 2A FD")
internal val readyAutoFrame = bytes("F8 A2 00 00 00 00 00 AE 00 00 09 00 00 AF 00 00 00 00 08 FD")
internal val standbyFrame = bytes("F8 A2 04 00 02 00 00 00 00 00 00 00 00 00 00 00 00 00 A8 FD")
internal val countdownFrame = bytes("F8 A2 09 00 01 00 00 00 00 00 00 00 00 00 01 00 03 00 B0 FD")

// Captured from the treadmill: the reply to starting the calibration, and a poll reply while
// the child lock is on.
internal val calibrationStartFrame =
    bytes("F8 A2 09 00 04 00 00 00 00 00 00 00 00 00 01 00 11 00 C1 FD")
internal val childLockFrame = bytes("F8 A2 00 00 05 00 00 00 00 00 00 00 00 00 01 00 00 00 A8 FD")

// Captured from the treadmill: every poll reply in the 30 min cooldown after a 2 h workout.
internal val cooldownFrame = bytes("F8 A2 07 00 01 00 1C 25 00 02 E1 00 27 FF 23 00 00 00 17 FD")

// Captured from the treadmill: its reply to the parameters query.
internal val legacyParametersFrame =
    bytes("F8 A6 00 00 44 FD 00 78 28 00 02 07 00 00 3C 00 00 00 CC FD")

// Captured from the treadmill: its reply to setting the startup speed to 3.5 km/h.
internal val startupSpeedWriteFrame =
    bytes("F8 A6 00 00 44 FD 00 78 23 00 02 07 00 00 3C 00 00 00 C7 FD")

// Captured from the treadmill: its reply to the parameters query after the top walking speed
// (B3 0x07) was set to 5.0 km/h.
internal val maxWalkingSpeedSetFrame =
    bytes("F8 A6 00 00 33 FD 00 78 28 00 02 0F 00 00 32 00 00 00 B9 FD")

internal fun bytes(hex: String): ByteArray =
    hex.hexToByteArray(HexFormat { bytes.byteSeparator = " " })

internal fun value(hex: String) = bytes(hex).asList()

internal fun rawPropertyValues(vararg values: Pair<Property<*>, List<Byte>>) = mapOf(*values)

internal fun propertyValues(vararg values: Pair<Property<*>, List<Byte>>) =
    PropertyValues.fromRawPropertyValues(mapOf(*values))

// Captured from the treadmill: a sync of two one-minute walks, each ended with standby.
internal val firstRecordFrame = bytes("F8 A7 6A E7 AA BE 00 4C 00 07 00 63 00 00 01 C3 00 01 DB FD")
internal val lastRecordFrame = bytes("F8 A7 6A E7 AB 17 00 3B 00 05 00 49 00 00 01 46 00 00 8A FD")

// Captured from the treadmill: its only record, 69 s, 60 m and 82 steps into a workout.
internal val recordFrame = bytes("F8 A7 6A E7 A8 3E 00 45 00 06 00 52 00 00 01 7D 00 00 F9 FD")

// Captured from the treadmill: its reply to the first record request, with no records stored.
internal val noMoreRecordsFrame =
    bytes("F8 A7 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 A7 FD")
