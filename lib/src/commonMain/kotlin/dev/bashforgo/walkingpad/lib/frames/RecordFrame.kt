package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.WorkoutRecord
import kotlin.time.Duration
import kotlin.time.Instant

internal const val RECORD_COMMAND_BYTE: Byte = 0xA7.toByte()
private const val RECORD_REQUEST: Byte = 0xAA.toByte()
private const val FIRST_RECORD: Byte = 0xFF.toByte()

/** `F7 A7 AA FF 50 FD`: read-only; starts a record sync. */
internal val firstRecordRequest: Request =
    request(RECORD_COMMAND_BYTE, byteArrayOf(RECORD_REQUEST, FIRST_RECORD), Priority.READ)

/**
 * `F7 A7 AA <n> CHK FD`: acknowledges a record that left [numberOfRecordsLeft] and asks for the
 * next.
 */
internal fun nextRecordRequest(numberOfRecordsLeft: UInt): Request {
    require(numberOfRecordsLeft <= UByte.MAX_VALUE) {
        "$numberOfRecordsLeft records left doesn't fit in a frame"
    }
    return request(
        RECORD_COMMAND_BYTE,
        byteArrayOf(RECORD_REQUEST, numberOfRecordsLeft.toByte()),
        Priority.READ,
    )
}

/** An `A7` frame: the next stored record, or the end of the sync. */
internal sealed interface NextRecord {
    data class Found(val workoutRecord: WorkoutRecord, val numberOfRecordsLeft: UInt) :
        NextRecord

    data object NoMore : NextRecord
}

private val INDEXES_OF_RECORD_BYTES = 2..17
private val INDEXES_OF_STARTED_AT_BYTES = 2..5
private val INDEXES_OF_DURATION_BYTES = 6..7
private val INDEXES_OF_DISTANCE_BYTES = 8..9
private val INDEXES_OF_NUMBER_OF_STEPS_BYTES = 10..11
private val INDEXES_OF_ENERGY_BYTES = 12..15
private const val INDEX_OF_NUMBER_OF_RECORDS_LEFT_BYTE = 17

/**
 * The [NextRecord] in an `A7` frame, or null for any other frame. All-zero record bytes end the
 * sync. Protocol version 20 and up, as the treadmill sends it; byte 16 is ignored.
 */
internal fun parseNextRecord(frame: ByteArray): NextRecord? = when {
    frame.command != RECORD_COMMAND_BYTE -> null

    frame.slice(INDEXES_OF_RECORD_BYTES).all { byte -> byte == 0.toByte() } -> NextRecord.NoMore

    else -> NextRecord.Found(
        WorkoutRecord(
            startedAt = Instant.fromBytes(frame.slice(INDEXES_OF_STARTED_AT_BYTES)),
            duration = Duration.fromBytes(frame.slice(INDEXES_OF_DURATION_BYTES)),
            distance = Distance.fromBytes(frame.slice(INDEXES_OF_DISTANCE_BYTES)),
            numberOfSteps = UInt.fromBytes(frame.slice(INDEXES_OF_NUMBER_OF_STEPS_BYTES)),
            energy = Energy.fromBytes(frame.slice(INDEXES_OF_ENERGY_BYTES)),
        ),
        numberOfRecordsLeft = UInt.fromByte(frame[INDEX_OF_NUMBER_OF_RECORDS_LEFT_BYTE]),
    )
}
