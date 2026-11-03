package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.bytes
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.WorkoutRecord
import dev.bashforgo.walkingpad.lib.noMoreRecordsReply
import dev.bashforgo.walkingpad.lib.recordReply
import dev.bashforgo.walkingpad.lib.statusReply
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
    fun parsesRecordReply() {
        assertEquals(
            RecordReply.Found(
                WorkoutRecord(
                    time = Instant.parse("2026-11-01T20:59:42Z"),
                    duration = 69.seconds,
                    distance = Distance(60u),
                    numberOfSteps = 82u,
                    energy = Energy(3.81),
                ),
                numberOfRecordsLeft = 0u,
            ),
            parseRecordReply(recordReply),
        )
    }

    @Test
    fun allZeroRecordEndsTheSync() {
        assertEquals(RecordReply.NoMore, parseRecordReply(noMoreRecordsReply))
    }

    @Test
    fun ignoresOtherFramesForRecords() {
        assertNull(parseRecordReply(statusReply))
    }
}
