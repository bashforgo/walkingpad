@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.WorkoutRecord
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import dev.bashforgo.walkingpad.lib.testing.cumulativeRecordFrames
import dev.bashforgo.walkingpad.lib.testing.noMoreRecordsFrame
import dev.bashforgo.walkingpad.lib.testing.recordFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.workoutRecordOf
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RecordFrameTest {
    @Test
    fun firstRecordRequestStartsTheSync() {
        assertContentEquals(bytes("F7 A7 AA FF 50 FD"), firstRecordRequest.frame)
    }

    @Test
    fun nextRecordRequestCarriesTheRecordsLeft() {
        assertContentEquals(bytes("F7 A7 AA 03 54 FD"), nextRecordRequest(3u).frame)
    }

    @Test
    fun recordsLeftOverOneByteCantBeAcknowledged() {
        assertFailsWith<IllegalArgumentException> { nextRecordRequest(256u) }
    }

    @Test
    fun parsesNextRecord() {
        assertEquals(
            NextRecord.Found(
                WorkoutRecord(
                    startedAt = Instant.parse("2026-11-01T20:59:42Z"),
                    duration = 69.seconds,
                    distance = Distance(60u),
                    numberOfSteps = 82u,
                    energy = Energy(3.81),
                ),
                numberOfRecordsLeft = 0u,
            ),
            parseNextRecord(recordFrame),
        )
    }

    @Test
    fun recordsOfOneWorkoutShareItsStartTime() {
        val workoutRecords = cumulativeRecordFrames.map(::workoutRecordOf)

        assertEquals(1, workoutRecords.map(WorkoutRecord::startedAt).distinct().size)
        assertEquals(
            listOf(720.seconds, 5898.seconds, 7205.seconds),
            workoutRecords.map(WorkoutRecord::duration),
        )
    }

    @Test
    fun allZeroRecordEndsTheSync() {
        assertEquals(NextRecord.NoMore, parseNextRecord(noMoreRecordsFrame))
    }

    @Test
    fun ignoresOtherFramesForRecords() {
        assertNull(parseNextRecord(statusFrame))
    }
}
