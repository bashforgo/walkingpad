package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.history.treadmillStateChanges
import dev.bashforgo.walkingpad.app.history.writeHistory
import dev.bashforgo.walkingpad.app.link.LinkService
import dev.bashforgo.walkingpad.app.link.LinkState
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Link
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.deviceInfo
import dev.bashforgo.walkingpad.lib.fromMacAddress
import dev.bashforgo.walkingpad.lib.limits
import dev.bashforgo.walkingpad.lib.link
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.properties
import dev.bashforgo.walkingpad.lib.status
import dev.bashforgo.walkingpad.lib.unchecked.deviceInfo
import dev.bashforgo.walkingpad.lib.unchecked.unchecked
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.ZoneId
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaInstant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

/**
 * The associated treadmill, the only one talking to it: [run] keeps it connected and polled, and
 * every request goes through here. Its state is process-wide and outlives the link and the
 * [LinkService] that runs it, so what was last seen stays known.
 */
object Treadmill {
    /** What the link is doing, [LinkState.Stopped] while [run] isn't running. */
    val linkState: StateFlow<LinkState> = mutableLinkState.asStateFlow()

    /**
     * What the treadmill is doing, from everything it sent (a status polled or as a reply, the
     * property values), kept while the link is down and after [run] ends.
     */
    val state: StateFlow<TreadmillState> = mutableState.asStateFlow()

    /** The treadmill's device info, from the latest connection that asked for it. */
    val deviceInfo: StateFlow<DeviceInfo?> = mutableDeviceInfo.asStateFlow()

    /** The treadmill's speed limits, read right after [deviceInfo] and at every belt start. */
    val limits: StateFlow<Limits?> = mutableLimits.asStateFlow()

    /** Keeps the treadmill at [macAddress] linked and polled until canceled or the link fails. */
    suspend fun run(macAddress: String): Unit = coroutineScope {
        val logging = launch { logStateChanges() }
        val historyWriting = launch { writeHistoryChanges() }
        val walkingPad = WalkingPad.fromMacAddress(macAddress)
        try {
            linkStates(walkingPad.link())
                .catch { cause -> logger.error(cause) { "Link failed" } }
                .collect { linkState -> mutableLinkState.value = linkState }
        } finally {
            walkingPad.close()
            mutableState.update(TreadmillState::afterLinkChange)
            mutableLinkState.value = LinkState.Stopped
            logging.cancel()
            historyWriting.cancel()
        }
    }

    /**
     * Sends the device info request now, whatever the status, instead of waiting for one it can't
     * end a workout at: this **ends a stopped workout**. Only while the link is up and the
     * connection has no device info yet.
     */
    fun requestDeviceInfoNow() {
        logger.info { "Device info requested now" }
        immediateDeviceInfoRequests.tryEmit(Unit)
    }

    internal fun updateState(transform: (TreadmillState) -> TreadmillState) {
        mutableState.update(transform)
    }

    /** A reply's status goes into the state like a polled one. */
    internal suspend fun requestStatus(
        action: String,
        send: suspend (Connection) -> Reply<Status>,
    ): Reply<Status> =
        request(action, send).also { reply -> if (reply is Reply.Received) observe(reply.value) }

    /** With the link down, the same reply a connection gives once it has ended. */
    internal suspend fun <T> request(
        action: String,
        send: suspend (Connection) -> Reply<T>,
    ): Reply<T> {
        logger.debug { "$action: requesting" }
        val reply =
            mutableConnection.value?.let { connection -> send(connection) } ?: Reply.Disconnected
        logger.info { "$action: $reply" }
        return reply
    }
}

private val mutableLinkState = MutableStateFlow<LinkState>(LinkState.Stopped)

private val mutableState = MutableStateFlow(TreadmillState())

private val mutableDeviceInfo = MutableStateFlow<DeviceInfo?>(null)

private val mutableLimits = MutableStateFlow<Limits?>(null)

/** Buffered, so a request from the UI thread never waits; dropped while no sync waits. */
private val immediateDeviceInfoRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

/** While the link is up; else null. Never leaves this file. */
private val mutableConnection = MutableStateFlow<Connection?>(null)

/**
 * Every status received, also one the state flow drops as equal to the last: a pause's are all
 * alike. Dropped while the history is busy; the next one comes within a poll.
 */
private val observedStatuses =
    MutableSharedFlow<Status>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

/** Every status goes through here, polled or a reply, so none that carries a key is missed. */
private fun observe(status: Status) {
    mutableState.update { treadmillState -> treadmillState.after(status, Clock.System.now()) }
    observedStatuses.tryEmit(status)
}

/**
 * shortcut: the state flows conflate, so a value replaced within a moment can go unlogged; log
 * where it's set if one ever must not.
 */
private suspend fun logStateChanges(): Unit = coroutineScope {
    fun <T> logChanges(values: Flow<T>, message: (T) -> String) = launch {
        values.distinctUntilChanged().collect { value -> logger.info { message(value) } }
    }
    logChanges(mutableLinkState) { linkState -> "Link: $linkState" }
    logChanges(mutableState.map { treadmillState -> treadmillState.isStale }) { isStale ->
        "Stale: $isStale"
    }
    logChanges(mutableState.map { treadmillState -> treadmillState.phase }) { phase ->
        "Phase: $phase"
    }
    logChanges(mutableState.map { treadmillState -> treadmillState.requestedSpeed }) { speed ->
        "Requested speed: $speed"
    }
    logChanges(mutableState.map { treadmillState -> treadmillState.unitSystem }) { unitSystem ->
        "Unit system: $unitSystem"
    }
    logChanges(mutableDeviceInfo) { deviceInfo -> "Device info: $deviceInfo" }
    logChanges(mutableLimits) { limits -> "Limits: $limits" }
    logWorkoutChanges()
    logUnexpectedPhases()
}

/**
 * Writes every state change to [History] on [dispatcher], in the phone's time and zone, and checks
 * at every status received whether a snapshot is due, also while the state stays the same.
 *
 * shortcut: the state flow conflates, so a state replaced within a moment can go unwritten. Each
 * write follows from the two states it compares, so that loses at most the snapshot of a change
 * undone within the moment; write where it's folded if that ever matters.
 */
private suspend fun writeHistoryChanges(dispatcher: CoroutineDispatcher = Dispatchers.IO) {
    treadmillStateChanges(mutableState, observedStatuses)
        .onEach { change ->
            val at = Clock.System.now()
            val zoneOffset = ZoneId.systemDefault().rules.getOffset(at.toJavaInstant())
            writeHistory(History.queries, change.previous, change.current, at, zoneOffset)
        }
        .flowOn(dispatcher)
        .collect()
}

/**
 * shortcut: the state flow conflates, so an unknown phase replaced within a moment can go
 * unlogged; log in observe() if one ever must not.
 */
private fun CoroutineScope.logUnexpectedPhases(): Job = launch {
    mutableState
        .map { treadmillState -> treadmillState.phase }
        .distinctUntilChanged()
        .filterIsInstance<Phase.Unknown>()
        .collect { phase -> logger.error { "Unexpected belt state: ${phase.beltState}" } }
}

/**
 * shortcut: the state flow conflates, so a workout's last counters before its end can go
 * unlogged; log where it's folded if they ever must not.
 */
private fun CoroutineScope.logWorkoutChanges(): Job = launch {
    mutableState
        .map { treadmillState -> treadmillState.workoutState }
        .runningReduce { previous, workoutState ->
            logWorkoutChange(previous, workoutState)
            workoutState
        }
        .collect()
}

private fun logWorkoutChange(previous: WorkoutState, current: WorkoutState) {
    val previousWorkout = previous.workout
    val workout = current.workout
    val previousRecordId = previousWorkout?.recordId
    val recordId = workout?.recordId
    val isNewWorkout = workout?.startedAt != previousWorkout?.startedAt
    if (previous::class != current::class) {
        logger.info { "Workout state: ${current::class.simpleName}" }
    }
    when {
        isNewWorkout -> {
            if (previousWorkout != null) logger.info { "Workout ended: $previousWorkout" }
            if (workout != null) logger.info { "Workout started: $workout" }
        }

        recordId == previousRecordId -> Unit

        previousRecordId == null -> logger.info { "Workout record ID: $recordId" }

        else -> logger.warn { "Workout record ID replaced: $previousRecordId → $recordId" }
    }
}

/**
 * The [LinkState] of each of [links]. The state is updated for the link change before the new link
 * state, so the old status never counts as current on a new link. The connection is cleared when
 * its link ends: the next link value cancels its block.
 */
@OptIn(ExperimentalCoroutinesApi::class)
private fun linkStates(links: Flow<Link>): Flow<LinkState> = links.transformLatest { link ->
    mutableState.update(TreadmillState::afterLinkChange)
    when (link) {
        Link.Connecting -> emit(LinkState.Connecting)

        is Link.Down -> emit(LinkState.Down(link.cause))

        is Link.Up -> coroutineScope {
            emit(LinkState.Up)
            val connection = link.connection
            mutableConnection.value = connection
            coroutineContext.job.invokeOnCompletion {
                mutableConnection.value = null
            }
            val statuses =
                poll(STATUS_POLL_INTERVAL, connection::status)
                    .onEach(::observe)
                    .shareIn(this, SharingStarted.Eagerly)
            launch { syncDeviceInfo(connection, statuses) }
            launch { syncLimitsAtStarts(connection, statuses) }
            poll(PROPERTY_POLL_INTERVAL) { connection.properties(POLLED_PROPERTIES) }
                .collect { propertyValues ->
                    mutableState.update { treadmillState -> treadmillState.after(propertyValues) }
                }
        }
    }
}

/**
 * Once per connection, at the first status it can't end the workout at, or when asked now, so the
 * info is current after a power cycle, which also needs one device info request before the
 * treadmill answers property reads. A failure (no reply, link ended) keeps the link; the next
 * connection asks again. Asks again only when what decides it changes: deviceInfo() polls the
 * status itself.
 */
private suspend fun syncDeviceInfo(connection: Connection, statuses: Flow<Status>) {
    val reply = merge(
        statuses
            .distinctUntilChanged { previous, status ->
                previous.beltState == status.beltState && previous.hasWorkout == status.hasWorkout
            }
            .map { connection.deviceInfo() },
        immediateDeviceInfoRequests.map { connection.unchecked.deviceInfo() },
    ).first { reply -> reply !is Reply.NotSent }
    if (reply is Reply.Received) {
        mutableDeviceInfo.value = reply.value
        syncLimits(connection, reply.value)
    } else {
        logger.warn { "No device info: $reply" }
    }
}

/**
 * The treadmill takes its speed cap when the belt starts: a top speed written or the handrail
 * moved while it runs caps it only from the next start. So the limits are read again at every
 * start.
 */
private suspend fun syncLimitsAtStarts(connection: Connection, statuses: Flow<Status>) {
    statuses
        .map { status -> status.beltState == BeltState.RUNNING }
        .distinctUntilChanged()
        .filter { isRunning -> isRunning }
        .collect {
            mutableDeviceInfo.value?.let { deviceInfo -> syncLimits(connection, deviceInfo) }
        }
}

private suspend fun syncLimits(connection: Connection, deviceInfo: DeviceInfo) {
    val reply = connection.limits(deviceInfo)
    if (reply is Reply.Received) {
        mutableLimits.value = reply.value
    } else {
        logger.warn { "No limits: $reply" }
    }
}

/**
 * What's worth charting, and the record ID to file the workout under. Distance is there because
 * the treadmill sends calories only when distance is asked for too. The handrail, as moving it
 * sends nothing and auto mode needs it down. The unit system, for every speed and distance shown.
 * The read's retries ask again for those left out; calories stay best effort.
 */
private val POLLED_PROPERTIES: Set<Property<*>> = setOf(
    Property.DISTANCE,
    Property.CALORIES,
    Property.VOLTAGE,
    Property.ELECTRIC_CURRENT,
    Property.RECORD_ID,
    Property.HANDRAIL,
    Property.UNIT_SYSTEM,
)

/** Each poll waits for its reply first, so a status comes about every 400 ms. */
private val STATUS_POLL_INTERVAL = 300.milliseconds

private val PROPERTY_POLL_INTERVAL = 1.seconds

/**
 * Calls [read] every [interval] until the connection ends, emitting what it receives. A read with
 * no reply is skipped, so requests keep going out and `link()` notices a silent link.
 */
internal fun <T> poll(interval: Duration, read: suspend () -> Reply<T>): Flow<T> = flow {
    while (true) {
        when (val reply = read()) {
            is Reply.Received -> emit(reply.value)
            Reply.Disconnected -> return@flow
            is Reply.NotSent, Reply.NoReply -> logger.info { "No reply; polling on" }
        }
        delay(interval)
    }
}
