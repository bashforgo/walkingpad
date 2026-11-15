package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.NextRecord
import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.firstRecordRequest
import dev.bashforgo.walkingpad.lib.frames.nextRecordRequest
import dev.bashforgo.walkingpad.lib.frames.parseNextRecord
import dev.bashforgo.walkingpad.lib.model.WorkoutRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow

/**
 * The workouts stored on the connected treadmill, one at a time, then completes. The current
 * workout counts as stored once its duration, distance and steps are all non-zero, also while it
 * goes on. Records survive standby, but not a power cut. Each record is acknowledged only after
 * it has been emitted, and the treadmill never sends an acknowledged record again, from any app:
 * store it before returning from the collector.
 *
 * Fails, sending nothing more, unless the belt speed is 0: records are never synced while the
 * belt moves. Fails if a request doesn't get its [Reply.Received], e.g. no reply in time.
 */
public fun Connection.workoutRecords(): Flow<WorkoutRecord> = flow {
    val status = when (val reply = status()) {
        is Reply.Received -> reply.value
        else -> error("Records sync stopped: $reply")
    }
    check(status.speed.tenths == 0u) { "Records can't be read while the belt moves: $status" }
    syncRecords(this@workoutRecords, firstRecordRequest, previous = null)
}

/** The treadmill may repeat a record; the same acknowledgment is never sent twice in a row. */
private tailrec suspend fun FlowCollector<WorkoutRecord>.syncRecords(
    connection: Connection,
    request: Request,
    previous: NextRecord?,
) {
    val reply = connection.exchange(request, { frame ->
        parseNextRecord(frame)?.takeIf { record -> record != previous }
    })
    when (reply) {
        is Reply.Received if reply.value is NextRecord.Found -> {
            emit(reply.value.workoutRecord)
            syncRecords(connection, nextRecordRequest(reply.value.numberOfRecordsLeft), reply.value)
        }

        is Reply.Received -> return

        else -> error("Records sync stopped: $reply")
    }
}
