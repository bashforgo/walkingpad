package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.RECORD_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.RecordReply
import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.firstRecordRequest
import dev.bashforgo.walkingpad.lib.frames.nextRecordRequest
import dev.bashforgo.walkingpad.lib.frames.parseRecordReply
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private const val INDEX_OF_RECORD_REQUEST_BYTE = 3

class WorkoutRecordsTest {
    @Test
    fun acknowledgesEachRecordUntilNoMore() = runTest {
        val peripheral = fakePeripheral(
            readyManualReply,
            mapOf(
                0xFF.toByte() to listOf(firstRecordReply),
                1.toByte() to listOf(lastRecordReply),
                0.toByte() to listOf(noMoreRecordsReply),
            ),
        )

        val workoutRecords = peripheral.withConnection { workoutRecords().toList() }

        assertEquals(
            listOf(firstRecordReply, lastRecordReply).map(::workoutRecordOf),
            workoutRecords,
        )
        assertEquals(
            frames(statusRequest, firstRecordRequest, nextRecordRequest(1u), nextRecordRequest(0u)),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun repeatedRecordIsNotAcknowledgedAgain() = runTest {
        val peripheral = fakePeripheral(
            readyManualReply,
            mapOf(
                0xFF.toByte() to listOf(firstRecordReply),
                1.toByte() to listOf(firstRecordReply, noMoreRecordsReply),
            ),
        )

        val workoutRecords = peripheral.withConnection { workoutRecords().toList() }

        assertEquals(listOf(workoutRecordOf(firstRecordReply)), workoutRecords)
        assertEquals(
            frames(statusRequest, firstRecordRequest, nextRecordRequest(1u)),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun failsWhileTheBeltMoves() = runTest {
        val peripheral = fakePeripheral(statusReply, emptyMap())

        assertFailsWith<IllegalStateException> {
            peripheral.withConnection { workoutRecords().toList() }
        }
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    private fun workoutRecordOf(frame: ByteArray) =
        (parseRecordReply(frame) as RecordReply.Found).workoutRecord

    // Replies to each record request by its count byte.
    private fun TestScope.fakePeripheral(status: ByteArray, records: Map<Byte, List<ByteArray>>) =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            when (request.command) {
                STATUS_COMMAND_BYTE -> listOf(status)
                RECORD_COMMAND_BYTE -> records[request[INDEX_OF_RECORD_REQUEST_BYTE]].orEmpty()
                else -> emptyList()
            }
        }
}
