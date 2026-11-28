package dev.bashforgo.walkingpad.app.history

import android.content.Context
import androidx.lifecycle.ProcessLifecycleInitializer
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.startup.Initializer
import app.cash.sqldelight.ColumnAdapter
import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import dev.bashforgo.walkingpad.app.history.database.HistoryDatabase
import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Segment as SegmentRow
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout as WorkoutRow
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.treadmill.WorkoutState
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

/**
 * The app's database, process-wide like [Treadmill]: every workout, its snapshots and its stored
 * segments, filled from
 * [Treadmill]'s transitions and the record sync. Started at process start by [HistoryInitializer],
 * which restores [Treadmill]'s open workout from it.
 */
object History {
    /** Set once by [start], at process start. */
    private lateinit var database: HistoryDatabase

    val queries: HistoryQueries get() = database.historyQueries

    private val mutableIsSyncPending = MutableStateFlow(false)

    /**
     * Whether the record sync is due or running: true while a workout is open and during a sync,
     * until the sync after it has run, failed or been canceled ([writeRecords]).
     */
    val isSyncPending: StateFlow<Boolean> = mutableIsSyncPending.asStateFlow()

    private val mutableRevision = MutableStateFlow<HistoryRevision>(HistoryRevision.NotRestored)

    /**
     * The history revision, so its readers know what to read again: not restored until the restore
     * has read the history, then taken to the next one by each of the three writers [start]
     * launches, after each of its transactions that changed what a reader reads. The record sync
     * takes from it whether a workout is open.
     */
    val revision: StateFlow<HistoryRevision> = mutableRevision.asStateFlow()

    /** The stored open workout; null before the restore has read it, and with no open workout. */
    private val mutableStoredOpenWorkout = MutableStateFlow<StoredOpenWorkout?>(null)

    /**
     * The stored open workout with its segments, folded off the main thread and only while
     * collected ([segmentedOpenWorkoutsOf]), so the writer never waits on the fold. Its readers
     * are the treadmill screen's current bout and the statistics' segmented workouts. A fold that
     * fails crashes the process, loudly, but only while a reader collects it: never in the writer,
     * nor at a process start with no reader. Null before the restore, and with no open workout.
     * Set once by [start].
     */
    lateinit var segmentedOpenWorkout: StateFlow<SegmentedOpenWorkout?>
        private set

    /**
     * Sets up the database, then works on [ioDispatcher]. It restores [Treadmill]'s open workout
     * from the database first, so the later read of the open workout's snapshots never holds off
     * the link. Then it restores the stored open workout and the history revision. Then it stores
     * [Treadmill]'s transitions, runs the record sync and stores again the segments that are
     * outdated ([rewriteOutdatedSegments]). The driver opens the file at its first statement, on
     * IO (the restore's, or the Health Connect writer's start), so opening and migrating never
     * block the main thread; a failure there crashes the process. [segmentedOpenWorkout] folds on
     * [defaultDispatcher].
     */
    fun start(
        context: Context,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    ) {
        val schema = HistoryDatabase.Schema
        val callback = object : AndroidSqliteDriver.Callback(schema) {
            /**
             * Turns foreign keys and write-ahead logging on, so a read outside a transaction
             * never waits for a transaction, nor a transaction for it. A transaction still waits
             * for another: the driver starts each with `BEGIN IMMEDIATE`, read-only ones too.
             */
            override fun onConfigure(db: SupportSQLiteDatabase) {
                db.setForeignKeyConstraintsEnabled(true)
                db.enableWriteAheadLogging()
            }
        }
        val driver = AndroidSqliteDriver(schema, context, DATABASE_NAME, callback = callback)
        database = historyDatabase(TimedBackgroundSqlDriver(driver))
        val processScope = ProcessLifecycleOwner.get().lifecycleScope
        segmentedOpenWorkout = segmentedOpenWorkoutsOf(mutableStoredOpenWorkout, defaultDispatcher)
            .stateIn(processScope, SharingStarted.WhileSubscribed(), initialValue = null)
        processScope.launch(ioDispatcher) {
            Treadmill.restore(restoredWorkoutState(queries))
            val storedOpenWorkout = restoredStoredOpenWorkout(queries)
            mutableStoredOpenWorkout.value = storedOpenWorkout
            mutableRevision.value = HistoryRevision.Restored.of(storedOpenWorkout)
            launch {
                writeTransitions(
                    queries,
                    Treadmill.transitions,
                    mutableStoredOpenWorkout,
                    mutableRevision,
                )
            }
            launch { writeRecords(queries, mutableRevision, mutableIsSyncPending) }
            launch { rewriteOutdatedSegments(queries, mutableRevision) }
        }
    }
}

private const val DATABASE_NAME = "history.db"

/** The database on [driver], which must have foreign keys on. */
fun historyDatabase(driver: SqlDriver): HistoryDatabase = HistoryDatabase(
    driver,
    snapshotAdapter = Snapshot.Adapter(
        atAdapter = instantAdapter,
        beltStateAdapter = EnumColumnAdapter(),
        speedAdapter = speedAdapter,
        modeAdapter = EnumColumnAdapter(),
        errorCodeAdapter = EnumColumnAdapter(),
        durationAdapter = durationAdapter,
        distanceAdapter = distanceAdapter,
        numberOfStepsAdapter = uIntAdapter,
        voltageAdapter = uIntAdapter,
        electricCurrentAdapter = uIntAdapter,
    ),
    workoutAdapter = WorkoutRow.Adapter(
        clientRecordIdAdapter = columnAdapter(Uuid::parse, Uuid::toString),
        sourceAdapter = EnumColumnAdapter(),
        startedAtAdapter = instantAdapter,
        zoneOffsetAdapter = columnAdapter(
            { seconds -> ZoneOffset.ofTotalSeconds(seconds.toInt()) },
            { zoneOffset -> zoneOffset.totalSeconds.toLong() },
        ),
        lastCountedAtAdapter = instantAdapter,
        durationAdapter = durationAdapter,
        distanceAdapter = distanceAdapter,
        numberOfStepsAdapter = uIntAdapter,
        caloriesAdapter = columnAdapter(::Energy, Energy::kcal),
        recordIdAdapter = instantAdapter,
    ),
    segmentAdapter = SegmentRow.Adapter(
        kindAdapter = EnumColumnAdapter(),
        speedAdapter = speedAdapter,
        startedAtAdapter = instantAdapter,
        endedAtAdapter = instantAdapter,
        durationAdapter = durationAdapter,
        distanceAdapter = distanceAdapter,
        numberOfStepsAdapter = uIntAdapter,
    ),
)

/**
 * After a restart, the open workout as [WorkoutState.Unconfirmed]: the counters may since be an
 * unseen new workout's.
 */
fun restoredWorkoutState(queries: HistoryQueries): WorkoutState {
    val openWorkout = queries.openWorkout().executeAsOneOrNull()
    if (openWorkout == null) {
        logger.info { "No open workout to restore" }
        return WorkoutState.None(idleRecordId = null)
    }
    val workout = Workout.fromRow(openWorkout)
    logger.info { "Restored workout ${openWorkout.id}: $workout" }
    return WorkoutState.Unconfirmed(workout, latest = null, numberOfPropertyPolls = 0)
}

private val instantAdapter =
    columnAdapter(Instant::fromEpochMilliseconds, Instant::toEpochMilliseconds)

private val durationAdapter =
    columnAdapter<Duration, Long>({ seconds -> seconds.seconds }, Duration::inWholeSeconds)

/** In the treadmill's 0.1 km/h, as it sent them. */
private val speedAdapter = columnAdapter<Speed, Long>(
    { tenths -> Speed.fromTreadmillSpeed(TreadmillSpeed(tenths.toUInt())) },
    { speed -> speed.toTreadmillSpeed().tenths.toLong() },
)

private val distanceAdapter = columnAdapter<Distance, Long>(
    { meters -> Distance(meters.toUInt()) },
    { distance -> distance.meters.toLong() },
)

private val uIntAdapter = columnAdapter(Long::toUInt, UInt::toLong)

private fun <T : Any, S> columnAdapter(
    fromDatabase: (S) -> T,
    toDatabase: (T) -> S,
): ColumnAdapter<T, S> = object : ColumnAdapter<T, S> {
    override fun decode(databaseValue: S): T = fromDatabase(databaseValue)

    override fun encode(value: T): S = toDatabase(value)
}

/** Starts [History] at process start, through `androidx.startup` (see the manifest). */
class HistoryInitializer : Initializer<History> {
    override fun create(context: Context): History = History.apply { start(context) }

    override fun dependencies(): List<Class<out Initializer<*>>> =
        listOf(ProcessLifecycleInitializer::class.java)
}
