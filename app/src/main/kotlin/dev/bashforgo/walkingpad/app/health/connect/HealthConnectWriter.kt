package dev.bashforgo.walkingpad.app.health.connect

import android.content.Context
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.lifecycle.ProcessLifecycleInitializer
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.startup.Initializer
import app.cash.sqldelight.coroutines.asFlow
import dev.bashforgo.walkingpad.app.extensions.throttle
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.history.HistoryInitializer
import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Workout
import io.github.oshai.kotlinlogging.KotlinLogging
import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val logger = KotlinLogging.logger {}

/**
 * Exports [History] to Health Connect for as long as the process lives, started at process start
 * by [HealthConnectInitializer], while all [HEALTH_CONNECT_PERMISSIONS] are granted: what's left
 * from earlier immediately, then every workout change.
 */
object HealthConnectWriter {
    /** Set once by [start], at process start. */
    private lateinit var client: HealthConnectClient

    /**
     * Whether all [HEALTH_CONNECT_PERMISSIONS] are granted: checked at [start], then told by
     * [updatePermissions]. Revoking one kills the process, as for runtime permissions, so it never
     * turns false while running.
     */
    private val arePermissionsGranted = MutableStateFlow(false)

    /** Takes the gate's request's [grantedPermissions]: once all are granted, writing starts. */
    fun updatePermissions(grantedPermissions: Set<String>) {
        arePermissionsGranted.value = grantedPermissions.containsAll(HEALTH_CONNECT_PERMISSIONS)
    }

    /**
     * Writes what's left on [ioDispatcher] immediately, while all permissions are granted: before
     * the process may get frozen. Alongside a write under way, it writes the same versions again;
     * harmless.
     */
    suspend fun writeImmediately(ioDispatcher: CoroutineDispatcher = Dispatchers.IO) {
        if (arePermissionsGranted.value) {
            withContext(ioDispatcher) { writeWorkouts(client, History.queries) }
        }
    }

    /** Writes on [ioDispatcher], as the database's statements block. */
    fun start(context: Context, ioDispatcher: CoroutineDispatcher = Dispatchers.IO) {
        client = HealthConnectClient.getOrCreate(context)
        ProcessLifecycleOwner.get().lifecycleScope.launch(ioDispatcher) {
            markOutdatedHealthConnectExports(History.queries)
            val grantedPermissions = client.permissionController.getGrantedPermissions()
            updatePermissions(grantedPermissions)
            writeChanges(client, History.queries, arePermissionsGranted)
        }
    }
}

/**
 * Marks every workout written to Health Connect by another Health Connect export version than
 * [HEALTH_CONNECT_EXPORT_VERSION], or before there was one, to write again. One never written is
 * written anyway.
 */
fun markOutdatedHealthConnectExports(queries: HistoryQueries) {
    val numberOfWorkouts = queries
        .markOutdatedHealthConnectExports(HEALTH_CONNECT_EXPORT_VERSION)
        .value
    if (numberOfWorkouts > 0) {
        logger.info { "$numberOfWorkouts workouts marked to write to Health Connect again" }
    }
}

/**
 * While [arePermissionsGranted], writes the workouts to write immediately, then at their changes,
 * at most every [HEALTH_CONNECT_WRITE_INTERVAL]: the latest change waits out the interval.
 */
suspend fun writeChanges(
    client: HealthConnectClient,
    queries: HistoryQueries,
    arePermissionsGranted: Flow<Boolean>,
) {
    arePermissionsGranted.collectLatest { areGranted ->
        if (areGranted) {
            queries.workoutsToWrite().asFlow().throttle(HEALTH_CONNECT_WRITE_INTERVAL).collect {
                writeWorkouts(client, queries)
            }
        }
    }
}

/**
 * Health Connect limits writes per period and per day, foreground and background, and publishes
 * no numbers (developer.android.com/health-and-fitness/health-connect/rate-limiting). shortcut: a
 * minute is a guess that keeps a 2 h workout at 120 writes; measure if it's ever limited.
 */
val HEALTH_CONNECT_WRITE_INTERVAL: Duration = 1.minutes

/** What [writeWorkouts] writes. */
val HEALTH_CONNECT_PERMISSIONS: Set<String> = setOf(
    ExerciseSessionRecord::class,
    StepsRecord::class,
    DistanceRecord::class,
    ActiveCaloriesBurnedRecord::class,
    SpeedRecord::class,
).map(HealthPermission::getWritePermission).toSet()

/**
 * Writes every workout changed since its last write, each with its snapshots, but one that ends
 * after [now]. A workout that fails is logged and stays to write next time, and the rest are
 * still written: none of what Health Connect throws (the client maps its errors to the five
 * caught here, a rate limit to [IllegalStateException], a Health Connect record it refuses to
 * [IllegalArgumentException]) stops the others, nor a segment the fold can't make
 * ([IllegalArgumentException]). A database error still does.
 */
suspend fun writeWorkouts(
    client: HealthConnectClient,
    queries: HistoryQueries,
    now: Instant = Clock.System.now(),
) {
    queries.workoutsToWrite().executeAsList().forEach { workout ->
        try {
            writeWorkout(client, queries, workout, now)
        } catch (cause: RemoteException) {
            logWriteFailure(workout, cause)
        } catch (cause: IOException) {
            logWriteFailure(workout, cause)
        } catch (cause: SecurityException) {
            logWriteFailure(workout, cause)
        } catch (cause: IllegalArgumentException) {
            logWriteFailure(workout, cause)
        } catch (cause: IllegalStateException) {
            // A coroutine's cancellation is an IllegalStateException too: it is rethrown.
            if (cause is CancellationException) throw cause
            logWriteFailure(workout, cause)
        }
    }
}

private fun logWriteFailure(workout: Workout, cause: Exception) {
    logger.error(cause) { "Workout ${workout.id} not written to Health Connect: left to write" }
}

/**
 * Marked as written at the version read, so a change made meanwhile stays to write, and with
 * [HEALTH_CONNECT_EXPORT_VERSION], the Health Connect export version it was written by. No
 * transaction: Health Connect can't join one, and holding one over its call blocks the history.
 * A workout ending after [now], as a stored one can on the treadmill's clock, is left unwritten,
 * as Health Connect refuses a workout in the future: it stays to write.
 */
private suspend fun writeWorkout(
    client: HealthConnectClient,
    queries: HistoryQueries,
    workout: Workout,
    now: Instant,
) {
    if (workout.lastCountedAt > now) {
        logger.warn { "Workout ${workout.id} ends in the future: left to write" }
        return
    }
    val snapshots = queries.snapshotsOf(workout.id).executeAsList()
    val records = healthConnectRecords(workout, snapshots)
    if (records.isNotEmpty()) client.insertRecords(records)
    queries.markWritten(workout.clientRecordVersion, HEALTH_CONNECT_EXPORT_VERSION, workout.id)
    logger.info {
        "Workout ${workout.id} written to Health Connect: " +
            "${records.size} Health Connect records, " +
            "client record version ${workout.clientRecordVersion}"
    }
}

/**
 * Starts [HealthConnectWriter] at process start, through `androidx.startup` (see the manifest),
 * once [History] has started.
 */
class HealthConnectInitializer : Initializer<HealthConnectWriter> {
    override fun create(context: Context): HealthConnectWriter =
        HealthConnectWriter.apply { start(context) }

    override fun dependencies(): List<Class<out Initializer<*>>> =
        listOf(HistoryInitializer::class.java, ProcessLifecycleInitializer::class.java)
}
