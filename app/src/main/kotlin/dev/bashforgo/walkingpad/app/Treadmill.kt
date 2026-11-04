package dev.bashforgo.walkingpad.app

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
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.powerOff
import dev.bashforgo.walkingpad.lib.powerOn
import dev.bashforgo.walkingpad.lib.properties
import dev.bashforgo.walkingpad.lib.setProperty
import dev.bashforgo.walkingpad.lib.setSpeed
import dev.bashforgo.walkingpad.lib.start
import dev.bashforgo.walkingpad.lib.status
import dev.bashforgo.walkingpad.lib.stop
import dev.bashforgo.walkingpad.lib.unchecked.stopCalibration
import dev.bashforgo.walkingpad.lib.unchecked.unchecked
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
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

    /** The treadmill's speed limits, read right after [deviceInfo]. */
    val limits: StateFlow<Limits?> = mutableLimits.asStateFlow()

    /** Keeps the treadmill at [macAddress] linked and polled until canceled or the link fails. */
    suspend fun run(macAddress: String): Unit = coroutineScope {
        val logging = launch { logUnexpectedPhases() }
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
        }
    }

    suspend fun start(): Reply<Status> = requestStatus(Connection::start)

    suspend fun stop(): Reply<Status> = requestStatus(Connection::stop)

    /** Ends a calibration; unchecked, and ignored by the treadmill outside one. */
    suspend fun stopCalibration(): Reply<Unit> =
        request { connection -> connection.unchecked.stopCalibration() }

    suspend fun turnOffChildLock(): Reply<Boolean> =
        request { connection -> connection.setProperty(Property.CHILD_LOCK, false) }

    suspend fun powerOff(): Reply<Status> = requestStatus(Connection::powerOff)

    suspend fun powerOn(): Reply<Status> = requestStatus(Connection::powerOn)

    /** Sends [speed], kept within [limits], and keeps it as [TreadmillState.requestedSpeed]. */
    suspend fun setSpeed(speed: Speed, limits: Limits): Reply<Unit> {
        mutableState.update { treadmillState -> treadmillState.copy(requestedSpeed = speed) }
        return request { connection -> connection.setSpeed(speed, limits) }
    }

    // A reply's status goes into the state like a polled one.
    private suspend fun requestStatus(send: suspend (Connection) -> Reply<Status>): Reply<Status> =
        request(send).also { reply -> if (reply is Reply.Received) observe(reply.value) }

    // With the link down, the same reply a connection gives once it has ended.
    private suspend fun <T> request(send: suspend (Connection) -> Reply<T>): Reply<T> {
        val reply =
            mutableConnection.value?.let { connection -> send(connection) } ?: Reply.Disconnected
        if (reply !is Reply.Received) logger.info { "Request not done: $reply" }
        return reply
    }
}

private val mutableLinkState = MutableStateFlow<LinkState>(LinkState.Stopped)

private val mutableState = MutableStateFlow(TreadmillState())

private val mutableDeviceInfo = MutableStateFlow<DeviceInfo?>(null)

private val mutableLimits = MutableStateFlow<Limits?>(null)

// While the link is up; else null. Never leaves this file.
private val mutableConnection = MutableStateFlow<Connection?>(null)

// Every status goes through here, polled or a reply, so none that carries a key is missed.
private fun observe(status: Status) {
    mutableState.update { treadmillState -> treadmillState.after(status, Clock.System.now()) }
}

// shortcut: the state flow conflates, so an unknown phase replaced within a moment can go
// unlogged; log in observe() if one ever must not.
private suspend fun logUnexpectedPhases() {
    mutableState
        .map { treadmillState -> treadmillState.phase }
        .distinctUntilChanged()
        .filterIsInstance<Phase.Unknown>()
        .collect { phase -> logger.error { "Unexpected belt state: ${phase.beltState}" } }
}

// transformLatest is experimental.
@OptIn(ExperimentalCoroutinesApi::class)
private fun linkStates(links: Flow<Link>): Flow<LinkState> = links.transformLatest { link ->
    // Before the new link state, so the old status never counts as current on a new link.
    mutableState.update(TreadmillState::afterLinkChange)
    when (link) {
        Link.Connecting -> emit(LinkState.Connecting)

        is Link.Down -> emit(LinkState.Down(link.cause))

        is Link.Up -> coroutineScope {
            emit(LinkState.Up)
            val connection = link.connection
            mutableConnection.value = connection
            // Cleared when this link ends: the next link value cancels this block.
            coroutineContext.job.invokeOnCompletion {
                mutableConnection.value = null
            }
            val statuses =
                poll(STATUS_POLL_INTERVAL, connection::status)
                    .onEach(::observe)
                    .shareIn(this, SharingStarted.Eagerly)
            launch { syncDeviceInfo(connection, statuses) }
            poll(PROPERTY_POLL_INTERVAL) { connection.properties(POLLED_PROPERTIES) }
                .collect { propertyValues ->
                    mutableState.update { treadmillState -> treadmillState.after(propertyValues) }
                }
        }
    }
}

// Once per connection, at the first status it can't end the workout at, so the info is
// current after a power cycle, which also needs one device info request before the treadmill
// answers property reads. A failure (no reply, link ended) keeps the link; the next connection
// asks again. Asks again only when what decides it changes: deviceInfo() polls the status
// itself.
private suspend fun syncDeviceInfo(connection: Connection, statuses: Flow<Status>) {
    val reply = statuses
        .distinctUntilChangedBy { status -> status.beltState to status.hasWorkout }
        .map { connection.deviceInfo() }
        .first { reply -> reply !is Reply.NotSent }
    if (reply is Reply.Received) {
        mutableDeviceInfo.value = reply.value
        syncLimits(connection, reply.value)
    } else {
        logger.warn { "No device info: $reply" }
    }
}

// shortcut: read once per connection, so a moved handrail or a new top speed shows only on
// the next one; the treadmill caps the speed itself meanwhile. Read again once the app writes
// them.
private suspend fun syncLimits(connection: Connection, deviceInfo: DeviceInfo) {
    val reply = connection.limits(deviceInfo)
    if (reply is Reply.Received) {
        mutableLimits.value = reply.value
    } else {
        logger.warn { "No limits: $reply" }
    }
}

// What's worth charting, and the record ID to file the workout under. Distance is there because
// the treadmill sends calories only when distance is asked for too. The read's retries ask again
// for those left out; calories stay best effort.
private val POLLED_PROPERTIES: Set<Property<*>> = setOf(
    Property.DISTANCE,
    Property.CALORIES,
    Property.VOLTAGE,
    Property.ELECTRIC_CURRENT,
    Property.RECORD_ID,
)

// Each poll waits for its reply first, so a status comes about every 400 ms.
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
