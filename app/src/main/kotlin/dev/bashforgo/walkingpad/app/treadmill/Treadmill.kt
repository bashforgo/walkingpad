package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.generic.consecutive
import dev.bashforgo.walkingpad.app.treadmill.extensions.canRequestDeviceInfo
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Link
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.deviceInfo
import dev.bashforgo.walkingpad.lib.fromMacAddress
import dev.bashforgo.walkingpad.lib.limits
import dev.bashforgo.walkingpad.lib.link
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.properties
import dev.bashforgo.walkingpad.lib.status
import dev.bashforgo.walkingpad.lib.then
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

/**
 * The associated treadmill, the only one talking to it: [run] keeps it connected and polled, and
 * every request goes through here. Its state is process-wide and outlives the link and the
 * service that runs it, so what was last seen stays known.
 */
object Treadmill {
    /** What the link is doing, [LinkState.NotRunning] while [run] isn't running. */
    val linkState: StateFlow<LinkState> = mutableLinkState.asStateFlow()

    /**
     * What the treadmill is doing, from everything it sent (a status polled or as a reply, the
     * property values), kept while the link is down and after [run] ends.
     */
    val state: StateFlow<TreadmillState> = mutableState.asStateFlow()

    /** The treadmill's device info, from the latest connection that requested it. */
    val deviceInfo: StateFlow<DeviceInfo?> = mutableDeviceInfo.asStateFlow()

    /** The treadmill's limits, read right after [deviceInfo] and at every belt start. */
    val limits: StateFlow<Limits?> = mutableLimits.asStateFlow()

    /**
     * Keeps the treadmill at [macAddress] linked and polled until canceled or the link fails. A
     * failure is logged and ends it, so its caller still stops cleanly. Each link change is folded
     * before its link state is set, so the old status never counts as live on a new link. Waits
     * for [restore] first, so the first status is folded against the restored workout.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun run(macAddress: String): Unit = coroutineScope {
        restoration.await()
        val logging = launch { logValues() }
        val walkingPad = WalkingPad.fromMacAddress(macAddress)
        try {
            walkingPad.link()
                .transformLatest { link ->
                    fold(TreadmillInput.LinkChanged)
                    emit(LinkState.fromLink(link))
                    if (link is Link.Up) runConnection(link.connection)
                }
                .catch { cause -> logger.error(cause) { "Link failed" } }
                .collect { linkState -> mutableLinkState.value = linkState }
        } finally {
            walkingPad.close()
            fold(TreadmillInput.LinkChanged)
            mutableLinkState.value = LinkState.NotRunning
            logging.cancel()
        }
    }

    /**
     * Sends the device info request immediately, whatever the status, instead of waiting for one it
     * can't end a workout at: this **ends a stopped workout**. Only while the link is up and the
     * connection has no device info yet.
     */
    fun requestDeviceInfoImmediately() {
        logger.info { "Device info requested immediately" }
        immediateDeviceInfoRequests.tryEmit(Unit)
    }

    /**
     * Every transition of [state], in the order folded, also one that changed nothing. One
     * collector at a time; they wait while none collects.
     */
    internal val transitions: Flow<TreadmillTransition> = transitionQueue.receiveAsFlow()

    /**
     * Starts [state] from [workoutState], the workout held across a restart. Once, at process
     * start, before the first fold: [run] waits for it.
     */
    internal fun restore(workoutState: WorkoutState) {
        synchronized(stateLock) {
            check(mutableState.value == TreadmillState()) { "Restored after the first fold" }
            mutableState.value = TreadmillState(workoutState = workoutState)
        }
        restoration.complete(Unit)
    }

    /** Folds [input] into [state] and queues the transition. Every change to the state does. */
    internal fun fold(input: TreadmillInput) {
        synchronized(stateLock) {
            val previous = mutableState.value
            val transition = TreadmillTransition(input, previous, previous.next(input))
            mutableState.value = transition.current
            transitionQueue.trySend(transition)
        }
    }

    /** A reply's status goes into the state like a polled one. */
    internal suspend fun requestStatus(
        logLabel: String,
        send: suspend (Connection) -> Reply<Status>,
    ): Reply<Status> =
        request(logLabel, send).also { reply -> if (reply is Reply.Received) receive(reply.value) }

    /** With the link down, the same reply a connection gives once it has ended. */
    internal suspend fun <T> request(
        logLabel: String,
        send: suspend (Connection) -> Reply<T>,
    ): Reply<T> {
        logger.debug { "$logLabel: requesting" }
        val reply =
            mutableConnection.value?.let { connection -> send(connection) } ?: Reply.Disconnected
        logger.info { "$logLabel: $reply" }
        return reply
    }

    /** What [open] streams from the connection; fails with the link down. */
    internal fun <T> requestFlow(logLabel: String, open: (Connection) -> Flow<T>): Flow<T> = flow {
        val connection = checkNotNull(mutableConnection.value) { "$logLabel: link down" }
        logger.debug { "$logLabel: requesting" }
        emitAll(open(connection))
        logger.info { "$logLabel: done" }
    }
}

private val mutableLinkState = MutableStateFlow<LinkState>(LinkState.NotRunning)

private val mutableState = MutableStateFlow(TreadmillState())

/** Held for each fold, so a transition's previous state is the one it folded. */
private val stateLock = Any()

/** Completed by [Treadmill.restore], once, at process start. */
private val restoration = CompletableDeferred<Unit>()

private val transitionQueue = Channel<TreadmillTransition>(Channel.UNLIMITED)

private val mutableDeviceInfo = MutableStateFlow<DeviceInfo?>(null)

private val mutableLimits = MutableStateFlow<Limits?>(null)

/** Buffered, so a request from the UI thread never waits; dropped while no connection collects. */
private val immediateDeviceInfoRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

/** While the link is up; else null. Never leaves this file. */
private val mutableConnection = MutableStateFlow<Connection?>(null)

/**
 * Folds in [status], polled or a reply, at the time it came. Every status the app gets goes
 * through here.
 *
 * shortcut: a status the library reads for its own checks (before a checked start, stop, mode
 * or child lock write, and before a record sync) never comes here, so a remote key in
 * it is missed: a STOP shows no ramp-down, a speed key keeps the requested speed. It takes a press
 * in the half second of such a read; fold every status frame from the listener if it ever matters.
 */
private fun receive(status: Status) {
    Treadmill.fold(TreadmillInput.StatusReceived(status, Clock.System.now()))
}

/**
 * Logs each of [Treadmill]'s values whenever it differs from the last one logged.
 *
 * shortcut: the state flows conflate, so a value replaced within a moment can go unlogged; log
 * where it's set if one ever must not.
 */
private suspend fun logValues(): Unit = coroutineScope {
    fun <T> logDistinct(values: Flow<T>, message: (T) -> String) = launch {
        values.distinctUntilChanged().collect { value -> logger.info { message(value) } }
    }
    logDistinct(mutableLinkState) { linkState -> "Link: $linkState" }
    logDistinct(mutableState.map { treadmillState -> treadmillState.isStale }) { isStale ->
        "Stale: $isStale"
    }
    logDistinct(mutableState.map { treadmillState -> treadmillState.phase }) { phase ->
        "Phase: $phase"
    }
    logDistinct(mutableState.map { treadmillState -> treadmillState.requestedSpeed }) { speed ->
        "Requested speed: $speed"
    }
    logDistinct(mutableState.map { treadmillState -> treadmillState.unitSystem }) { unitSystem ->
        "Unit system: $unitSystem"
    }
    logDistinct(mutableDeviceInfo) { deviceInfo -> "Device info: $deviceInfo" }
    logDistinct(mutableLimits) { limits -> "Limits: $limits" }
    logWorkoutStates()
    logUnexpectedPhases()
}

/**
 * shortcut: the state flow conflates, so an unknown phase replaced within a moment can go
 * unlogged; log in receive() if one ever must not.
 */
private fun CoroutineScope.logUnexpectedPhases(): Job = launch {
    mutableState
        .map { treadmillState -> treadmillState.phase }
        .distinctUntilChanged()
        .filterIsInstance<Phase.Unknown>()
        .collect { phase -> logger.error { "Unexpected belt state: ${phase.beltState}" } }
}

/**
 * Logs the workout states, each with its previous one, from the second: the first is where the
 * process starts, with no previous one.
 *
 * shortcut: the state flow conflates, so a workout's last counters before its end can go
 * unlogged; log where it's folded if they ever must not.
 */
private fun CoroutineScope.logWorkoutStates(): Job = launch {
    mutableState
        .map { treadmillState -> treadmillState.workoutState }
        .consecutive()
        .drop(1)
        .collect(::logWorkoutStates)
}

private fun logWorkoutStates(workoutStates: Consecutive<WorkoutState>) {
    val workouts = workoutStates.map(WorkoutState::workout)
    val previousWorkout = workouts.previous
    val workout = workouts.current
    val previousRecordId = previousWorkout?.recordId
    val recordId = workout?.recordId
    val workoutStateClasses = workoutStates.map { workoutState -> workoutState::class }
    if (workoutStateClasses.previous != workoutStateClasses.current) {
        logger.info { "Workout state: ${workoutStateClasses.current.simpleName}" }
    }
    when {
        workouts.isNewWorkout -> {
            if (previousWorkout != null) logger.info { "Workout ended: $previousWorkout" }
            if (workout != null) logger.info { "Workout started: $workout" }
        }

        recordId == previousRecordId -> Unit

        previousRecordId == null -> logger.info { "Workout recordId: $recordId" }

        else -> logger.warn { "Workout recordId replaced: $previousRecordId → $recordId" }
    }
}

/**
 * Polls [connection] and reads its device info and limits until its link ends, and holds it for
 * requests meanwhile.
 */
private suspend fun runConnection(connection: Connection): Unit = coroutineScope {
    mutableConnection.value = connection
    coroutineContext.job.invokeOnCompletion {
        mutableConnection.value = null
    }
    val statuses =
        poll(STATUS_POLL_INTERVAL, connection::status)
            .onEach(::receive)
            .shareIn(this, SharingStarted.Eagerly)
    launch { requestDeviceInfo(connection, statuses) }
    launch { readLimitsAtStarts(connection, statuses) }
    poll(PROPERTY_POLL_INTERVAL) { connection.properties(POLLED_PROPERTIES) }
        .collect { propertyValues ->
            Treadmill.fold(TreadmillInput.PropertiesPolled(propertyValues))
        }
}

/**
 * Once per connection, at the first status it can't end the workout at, or immediately on
 * [Treadmill.requestDeviceInfoImmediately], so the device info is up to date after a power
 * cycle, which also needs one device info request before a property read gets a reply. A
 * failure (no reply, link ended) keeps the link; the next connection requests it again. Requests
 * it again only when what decides it changes, on a fresh status.
 */
private suspend fun requestDeviceInfo(connection: Connection, statuses: Flow<Status>) {
    val reply = merge(
        deviceInfoDecidingStatuses(statuses).map { deviceInfoKeepingWorkout(connection) },
        immediateDeviceInfoRequests.map { connection.deviceInfo() },
    ).first { reply -> reply !is Reply.NotSent }
    when (reply) {
        is Reply.Received -> {
            mutableDeviceInfo.value = reply.value
            readLimits(connection, reply.value)
        }

        else -> logger.warn { "No device info: $reply" }
    }
}

/**
 * The device info, requested only if a fresh status shows the request keeps the workout
 * ([canRequestDeviceInfo]); else [Reply.NotSent], with nothing more sent.
 */
private suspend fun deviceInfoKeepingWorkout(connection: Connection): Reply<DeviceInfo> =
    connection.status().then { status ->
        if (status.canRequestDeviceInfo) {
            connection.deviceInfo()
        } else {
            Reply.NotSent("Not sent; it would end the workout: $status")
        }
    }

/**
 * The treadmill takes its limits when the belt starts: a max speed setting written or the
 * handrail moved while it runs changes them only from the next start. So the limits are read
 * again at every start.
 */
private suspend fun readLimitsAtStarts(connection: Connection, statuses: Flow<Status>) {
    beltStarts(statuses).collect {
        mutableDeviceInfo.value?.let { deviceInfo -> readLimits(connection, deviceInfo) }
    }
}

private suspend fun readLimits(connection: Connection, deviceInfo: DeviceInfo) {
    val reply = connection.limits(deviceInfo)
    when (reply) {
        is Reply.Received -> mutableLimits.value = reply.value
        else -> logger.warn { "No limits: $reply" }
    }
}

/**
 * What's worth charting, and the recordId to file the workout under. Distance is there because
 * the treadmill sends calories only when distance is requested too. The handrail, as moving it
 * sends nothing and auto mode needs it down. The unit system, for every speed and distance shown.
 * The read's retries request those left out again; calories stay best effort.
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

/**
 * Each poll waits for its reply first, a round trip of 170–200 ms, so a status comes about every
 * 500 ms.
 */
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
