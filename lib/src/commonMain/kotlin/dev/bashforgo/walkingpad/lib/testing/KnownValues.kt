package dev.bashforgo.walkingpad.lib.testing

import dev.bashforgo.walkingpad.lib.Property

// Values as the treadmill sends them, for tests: captured from it, unless a frame says it's
// built.

/** A [Property.VOLTAGE] value captured while running: 159. */
@TestOnly
public val runningVoltage: List<Byte> = listOf(0x9F.toByte())

/** The device info the treadmill sent. */
@TestOnly
public val deviceInfoFrame: ByteArray =
    bytes("F8 A5 4D 52 49 15 08 78 05 00 00 00 00 1C 9D 09 1E 7D 84 FD")

/** The `B2` frame that followed [deviceInfoFrame]. */
@TestOnly
public val recordIdFrame: ByteArray = bytes("F8 B2 05 19 6A E3 C5 BC 9E FD")

/** The `B2` frame that followed [recordIdFrame]. */
@TestOnly
public val durationFrame: ByteArray = bytes("F8 B2 03 0D 02 48 0C FD")

/** One `B2` frame sent for the default connect read, which left out INITIAL. */
@TestOnly
public val connectReadFrame: ByteArray = bytes("F8 B2 0B 15 00 07 3C 18 78 16 00 09 1E 01 E3 FD")

/** The property values echoed for setting MAXIMUM_SPEED to 12.0 km/h with `B3`. */
@TestOnly
public val maximumSpeedFrame: ByteArray = bytes("F8 B2 02 18 78 44 FD")

/** The property values echoed for setting MAXIMUM_WALKING_SPEED to 1.6 km/h, raised to 2.0. */
@TestOnly
public val raisedMaximumWalkingSpeedFrame: ByteArray = bytes("F8 B2 02 07 14 CF FD")

/** The property values echoed for turning CHILD_LOCK on, with the mode child lock. */
@TestOnly
public val childLockOnFrame: ByteArray = bytes("F8 B2 04 10 01 01 05 CD FD")

/** The property values for a read of STARTUP_TYPE alone. */
@TestOnly
public val startupTypeFrame: ByteArray = bytes("F8 B2 02 13 00 C7 FD")

/** Built to the `B2` layout: the property values for a read of HANDRAIL alone, down. */
@TestOnly
public val handrailDownFrame: ByteArray = bytes("F8 B2 02 15 00 C9 FD")

/** Built to the `B2` layout: the property values for a read of HANDRAIL alone, up. */
@TestOnly
public val handrailUpFrame: ByteArray = bytes("F8 B2 02 15 01 CA FD")

/** One notification with the values of a 15-ID read, in three frames. */
@TestOnly
public val splitFrames: List<ByteArray> = listOf(
    bytes("F8 B2 0F 01 02 09 00 0C 00 0D 00 00 15 00 07 3C 11 28 77 FD"),
    bytes("F8 B2 0E 02 00 00 0B 00 00 00 03 07 05 00 00 44 FD 1D FD"),
    bytes("F8 B2 0D 06 00 04 00 00 16 00 09 19 6A E4 8C 29 04 FD"),
)

/** Properties while running at 4.0 km/h in manual mode, 35 s in. */
@TestOnly
public val runningFrames: List<ByteArray> = listOf(
    bytes("F8 B2 0F 01 01 09 01 0C 28 0D 00 23 07 3C 11 28 03 07 B7 FD"),
    bytes("F8 B2 0E 02 00 03 0B 00 00 CA 05 00 00 44 FD 06 00 E6 FD"),
    bytes("F8 B2 08 04 00 00 19 6A E4 A1 A8 6E FD"),
)

/** A status running in manual mode. */
@TestOnly
public val statusFrame: ByteArray =
    bytes("F8 A2 01 28 01 00 07 6C 00 00 D2 00 0B 30 00 00 00 00 4C FD")

/**
 * The last step of a ramp-down after a stop from the app, in manual mode: stopped, at 0.8 km/h,
 * before ready.
 */
@TestOnly
public val rampDownStoppedFrame: ByteArray =
    bytes("F8 A2 03 08 01 00 1B 1D 00 02 42 00 21 E3 01 00 00 00 2F FD")

/** A status ready in manual mode, counters kept. */
@TestOnly
public val readyManualFrame: ByteArray =
    bytes("F8 A2 00 00 01 00 00 BE 00 00 0A 00 00 BF 00 00 00 00 2A FD")

/** A status ready in auto mode, counters kept. */
@TestOnly
public val readyAutoFrame: ByteArray =
    bytes("F8 A2 00 00 00 00 00 AE 00 00 09 00 00 AF 00 00 00 00 08 FD")

/** A status in standby. */
@TestOnly
public val standbyFrame: ByteArray =
    bytes("F8 A2 04 00 02 00 00 00 00 00 00 00 00 00 00 00 00 00 A8 FD")

/** The status after a start/stop toggle: countdown 3, with the stop key. */
@TestOnly
public val countdownFrame: ByteArray =
    bytes("F8 A2 09 00 01 00 00 00 00 00 00 00 00 00 01 00 03 00 B0 FD")

/** The status after starting the calibration. */
@TestOnly
public val calibrationStartFrame: ByteArray =
    bytes("F8 A2 09 00 04 00 00 00 00 00 00 00 00 00 01 00 11 00 C1 FD")

/** A status while the child lock is on. */
@TestOnly
public val childLockFrame: ByteArray =
    bytes("F8 A2 00 00 05 00 00 00 00 00 00 00 00 00 01 00 00 00 A8 FD")

/**
 * The status after standby was sent while the child lock is on: standby, followed by
 * [childLockStandbyPropertiesFrame].
 */
@TestOnly
public val childLockStandbyFrame: ByteArray =
    bytes("F8 A2 04 00 02 00 00 00 00 00 00 00 00 00 02 00 00 00 AA FD")

/** The `B2` frame that followed [childLockStandbyFrame]: CHILD_LOCK off, the mode standby. */
@TestOnly
public val childLockStandbyPropertiesFrame: ByteArray = bytes("F8 B2 04 10 00 01 02 C9 FD")

/**
 * The status after powering on from [childLockStandbyFrame]'s standby: back in child lock,
 * followed by the bytes of [childLockOnFrame].
 */
@TestOnly
public val childLockPowerOnFrame: ByteArray =
    bytes("F8 A2 00 00 05 00 00 00 00 00 00 00 00 00 05 00 00 00 AC FD")

/** Every status in the 30 min cooldown after a 2 h workout. */
@TestOnly
public val cooldownFrame: ByteArray =
    bytes("F8 A2 07 00 01 00 1C 25 00 02 E1 00 27 FF 23 00 00 00 17 FD")

/** A status ready in manual mode with the counters at 0. */
@TestOnly
public val readyIdleFrame: ByteArray =
    bytes("F8 A2 00 00 01 00 00 00 00 00 00 00 00 00 01 00 00 00 A4 FD")

/** A status an hour into a workout at 4.0 km/h, the first after connecting. */
@TestOnly
public val runningHourFrame: ByteArray =
    bytes("F8 A2 01 28 01 00 0E 21 00 01 91 00 14 F2 01 00 00 00 94 FD")

/** The recordId of the workout [runningHourFrame] is in. */
@TestOnly
public val runningHourRecordIdFrame: ByteArray = bytes("F8 B2 05 19 6A ED FF 02 28 FD")

/** Properties polled late in the workout [runningHourFrame] is in, calories 251.21 kcal. */
@TestOnly
public val runningHourPropertiesFrame: ByteArray =
    bytes("F8 B2 0F 02 01 94 0B 00 62 21 15 00 17 00 1B 99 1C 2C 0E FD")

/**
 * A status right after standby was set while running: mode standby, the belt still running down,
 * the counters kept and the duration frozen.
 */
@TestOnly
public val standbyWhileRunningFrame: ByteArray =
    bytes("F8 A2 01 28 02 00 0E 3A 00 01 94 00 15 17 02 00 00 00 D8 FD")

/**
 * The property poll after [standbyWhileRunningFrame], before the status zeroed: calories 0 and
 * the idle recordId, in two frames.
 */
@TestOnly
public val standbyPropertiesFrames: List<ByteArray> = listOf(
    bytes("F8 B2 0F 02 00 00 0B 00 00 00 15 00 17 00 1B 9C 1C 00 CD FD"),
    bytes("F8 B2 0C 09 00 0C 00 0D 00 00 19 6A E9 23 CA 39 FD"),
)

/** The idle recordId, polled with no workout on the counters. */
@TestOnly
public val idleRecordIdFrame: ByteArray = bytes("F8 B2 05 19 6A E9 23 CA 10 FD")

/**
 * The new workout's recordId, unrequested, between the last countdown status and
 * [firstRunFrame].
 */
@TestOnly
public val startRecordIdFrame: ByteArray = bytes("F8 B2 05 19 6A EE 0E 62 98 FD")

/** The first status running after a countdown from counters 0, its steps right. */
@TestOnly
public val firstRunFrame: ByteArray =
    bytes("F8 A2 01 00 01 00 00 00 00 00 00 00 00 00 01 00 00 00 A5 FD")

/** Countdown 0 from counters 0. */
@TestOnly
public val countdownFromIdleFrame: ByteArray =
    bytes("F8 A2 06 00 01 00 00 00 00 00 00 00 00 00 01 00 00 00 AA FD")

/** The first status running after [countdownFromIdleFrame], with wrong steps: 142. */
@TestOnly
public val wrongStepsFirstRunFrame: ByteArray =
    bytes("F8 A2 01 00 01 00 00 00 00 00 00 00 00 8E 01 00 00 00 33 FD")

/** The status after [wrongStepsFirstRunFrame], the steps 0 again. */
@TestOnly
public val afterWrongStepsFrame: ByteArray =
    bytes("F8 A2 01 0B 01 00 00 00 00 00 00 00 00 00 01 00 00 00 B0 FD")

/** Countdown 0 when continuing a workout at 36 s, 30 m and 39 steps. */
@TestOnly
public val continuingAt39StepsCountdownFrame: ByteArray =
    bytes("F8 A2 06 00 01 00 00 24 00 00 03 00 00 27 01 00 00 00 F8 FD")

/** The first status running after [continuingAt39StepsCountdownFrame], with wrong steps: 83. */
@TestOnly
public val continuingWrongStepsFirstRunFrame: ByteArray =
    bytes("F8 A2 01 00 01 00 00 24 00 00 03 00 00 53 01 00 00 00 1F FD")

/** The status after [continuingWrongStepsFirstRunFrame], the steps 39 again. */
@TestOnly
public val continuingAfterWrongStepsFrame: ByteArray =
    bytes("F8 A2 01 0E 01 00 00 24 00 00 03 00 00 27 01 00 00 00 01 FD")

/** A status ready in manual mode, paused at 98 s, 100 m and 132 steps. */
@TestOnly
public val pausedFrame: ByteArray =
    bytes("F8 A2 00 00 01 00 00 62 00 00 0A 00 00 84 01 00 00 00 94 FD")

/** Countdown 0 when continuing the workout [pausedFrame] is in. */
@TestOnly
public val continuingCountdownFrame: ByteArray =
    bytes("F8 A2 06 00 01 00 00 62 00 00 0A 00 00 84 01 00 00 00 9A FD")

/** The first status running after [continuingCountdownFrame], its steps right. */
@TestOnly
public val continuingFirstRunFrame: ByteArray =
    bytes("F8 A2 01 04 01 00 00 62 00 00 0A 00 00 84 01 00 00 00 99 FD")

/** The legacy parameters the treadmill sent. */
@TestOnly
public val legacyParametersFrame: ByteArray =
    bytes("F8 A6 00 00 44 FD 00 78 28 00 02 07 00 00 3C 00 00 00 CC FD")

/** The legacy parameters sent after setting the startup speed to 3.5 km/h. */
@TestOnly
public val startupSpeedWriteFrame: ByteArray =
    bytes("F8 A6 00 00 44 FD 00 78 23 00 02 07 00 00 3C 00 00 00 C7 FD")

/**
 * The legacy parameters sent after the max walking speed setting (`B3` 0x07) was set to
 * 5.0 km/h.
 */
@TestOnly
public val maximumWalkingSpeedSetFrame: ByteArray =
    bytes("F8 A6 00 00 33 FD 00 78 28 00 02 0F 00 00 32 00 00 00 B9 FD")

/** The first of a sync of two one-minute workouts, each ended with standby. */
@TestOnly
public val firstRecordFrame: ByteArray =
    bytes("F8 A7 6A E7 AA BE 00 4C 00 07 00 63 00 00 01 C3 00 01 DB FD")

/** The last of the sync [firstRecordFrame] starts. */
@TestOnly
public val lastRecordFrame: ByteArray =
    bytes("F8 A7 6A E7 AB 17 00 3B 00 05 00 49 00 00 01 46 00 00 8A FD")

/** The only record stored, 69 s, 60 m and 82 steps into a workout. */
@TestOnly
public val recordFrame: ByteArray =
    bytes("F8 A7 6A E7 A8 3E 00 45 00 06 00 52 00 00 01 7D 00 00 F9 FD")

/**
 * One sync during the cooldown after a 2 h workout: three records of that one workout, all with
 * its start time, oldest first, each with higher totals than the one before. The last equals the
 * frozen counters.
 */
@TestOnly
public val cumulativeRecordFrames: List<ByteArray> = listOf(
    bytes("F8 A7 6A EA 46 AF 02 D0 00 4F 04 3C 00 00 13 40 00 02 A6 FD"),
    bytes("F8 A7 6A EA 46 AF 17 0A 02 51 20 78 00 00 90 0E 00 01 9B FD"),
    bytes("F8 A7 6A EA 46 AF 1C 25 02 E1 27 FF 00 00 B3 03 00 00 F0 FD"),
)

/**
 * One sync after a 2 min workout with no app connected, one pause at about 1 min, ended in
 * standby: two records of that workout, one per stop.
 */
@TestOnly
public val pausedWorkoutRecordFrames: List<ByteArray> = listOf(
    bytes("F8 A7 6A F6 56 B2 00 3D 00 04 00 3E 00 00 00 FC 00 01 8B FD"),
    bytes("F8 A7 6A F6 56 B2 00 74 00 07 00 76 00 00 01 C3 00 00 C4 FD"),
)

/** The all-zero frame the treadmill sent for the first record request, with no records stored. */
@TestOnly
public val noMoreRecordsFrame: ByteArray =
    bytes("F8 A7 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 A7 FD")

@TestOnly
internal fun bytes(hex: String): ByteArray =
    hex.hexToByteArray(HexFormat { bytes.byteSeparator = " " })
