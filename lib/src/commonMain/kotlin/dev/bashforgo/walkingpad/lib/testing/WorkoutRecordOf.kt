package dev.bashforgo.walkingpad.lib.testing

import dev.bashforgo.walkingpad.lib.frames.NextRecord
import dev.bashforgo.walkingpad.lib.frames.parseNextRecord
import dev.bashforgo.walkingpad.lib.model.WorkoutRecord
import dev.bashforgo.walkingpad.lib.utilities.hex

/** The [WorkoutRecord] in an `A7` [frame], such as one in `KnownValues.kt`. */
@TestOnly
public fun workoutRecordOf(frame: ByteArray): WorkoutRecord {
    val nextRecord = parseNextRecord(frame)
    require(nextRecord is NextRecord.Found) { "Not a stored workout frame: ${hex(frame)}" }
    return nextRecord.workoutRecord
}
