package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.treadmill.extensions.isIdle
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.mapNotNull
import dev.bashforgo.walkingpad.lib.model.WorkoutRecord
import dev.bashforgo.walkingpad.lib.properties
import dev.bashforgo.walkingpad.lib.status
import dev.bashforgo.walkingpad.lib.then
import dev.bashforgo.walkingpad.lib.workoutRecords
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * The workouts the treadmill stored, each acknowledged once its collector returns, after which
 * the treadmill never sends it again: store it before. Fails while the belt moves, with the link
 * down, or on a request with no reply.
 */
fun Treadmill.workoutRecords(): Flow<WorkoutRecord> =
    requestFlow("Sync records", Connection::workoutRecords)

/**
 * The recordId while no workout is on the counters, checked against a fresh status read first,
 * which goes into the state; [Reply.NotSent] with a workout on them. Most likely the time of the
 * last power cycle, on the treadmill's clock (seen at two power cycles).
 */
suspend fun Treadmill.readIdleRecordId(): Reply<Instant> =
    requestStatus("Read status", Connection::status).then { status ->
        if (status.isIdle) {
            request("Read idle recordId") { connection ->
                connection.properties(setOf(Property.RECORD_ID)).mapNotNull { propertyValues ->
                    propertyValues[Property.RECORD_ID]
                }
            }
        } else {
            Reply.NotSent("Not read; a workout is on the counters: $status")
        }
    }
