@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.NextRecord
import dev.bashforgo.walkingpad.lib.frames.RECORD_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.firstRecordRequest
import dev.bashforgo.walkingpad.lib.frames.nextRecordRequest
import dev.bashforgo.walkingpad.lib.frames.parseNextRecord
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.firstRecordFrame
import dev.bashforgo.walkingpad.lib.testing.lastRecordFrame
import dev.bashforgo.walkingpad.lib.testing.noMoreRecordsFrame
import dev.bashforgo.walkingpad.lib.testing.readyManualFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private const val INDEX_OF_RECORD_REQUEST_BYTE = 3

class WorkoutRecordsTest {
    @Test
    fun `acknowledges each record until there are no more`() = runTest {
        val peripheral = fakePeripheral(
            readyManualFrame,
            mapOf(
                0xFF.toByte() to listOf(firstRecordFrame),
                1.toByte() to listOf(lastRecordFrame),
                0.toByte() to listOf(noMoreRecordsFrame),
            ),
        )

        val workoutRecords = peripheral.withConnection { workoutRecords().toList() }

        assertEquals(
            listOf(firstRecordFrame, lastRecordFrame).map(::workoutRecordOf),
            workoutRecords,
        )
        assertEquals(
            frames(statusRequest, firstRecordRequest, nextRecordRequest(1u), nextRecordRequest(0u)),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun `a repeated record is not acknowledged again`() = runTest {
        val peripheral = fakePeripheral(
            readyManualFrame,
            mapOf(
                0xFF.toByte() to listOf(firstRecordFrame),
                1.toByte() to listOf(firstRecordFrame, noMoreRecordsFrame),
            ),
        )

        val workoutRecords = peripheral.withConnection { workoutRecords().toList() }

        assertEquals(listOf(workoutRecordOf(firstRecordFrame)), workoutRecords)
        assertEquals(
            frames(statusRequest, firstRecordRequest, nextRecordRequest(1u)),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun `fails while the belt moves`() = runTest {
        val peripheral = fakePeripheral(statusFrame, emptyMap())

        assertFailsWith<IllegalStateException> {
            peripheral.withConnection { workoutRecords().toList() }
        }
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    private fun workoutRecordOf(frame: ByteArray) =
        (parseNextRecord(frame) as NextRecord.Found).workoutRecord

    /** Replies to each record request by its count byte. */
    private fun TestScope.fakePeripheral(
        statusFrame: ByteArray,
        records: Map<Byte, List<ByteArray>>,
    ) = FakePeripheral(backgroundScope.coroutineContext) { request ->
        when (request.command) {
            STATUS_COMMAND_BYTE -> listOf(statusFrame)
            RECORD_COMMAND_BYTE -> records[request[INDEX_OF_RECORD_REQUEST_BYTE]].orEmpty()
            else -> emptyList()
        }
    }
}
