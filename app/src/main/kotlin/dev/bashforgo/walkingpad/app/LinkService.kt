package dev.bashforgo.walkingpad.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Link
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.deviceInfo
import dev.bashforgo.walkingpad.lib.fromMacAddress
import dev.bashforgo.walkingpad.lib.link
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.properties
import dev.bashforgo.walkingpad.lib.status
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

private const val CHANNEL_ID = "link"
private const val NOTIFICATION_ID = 1

/**
 * Keeps the associated treadmill connected while it runs, polling its status and properties, so
 * the link survives the screen going off and the app going to the background. Started when the
 * app comes to the foreground, it stops itself as [stopAfter] says.
 */
class LinkService : LifecycleService() {
    override fun onCreate() {
        super.onCreate()
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.link_channel),
                NotificationManager.IMPORTANCE_LOW
            )
        )
        startForeground(
            NOTIFICATION_ID,
            notification(LinkState.Stopped.description(resources)),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        )
        val macAddress = associatedMacAddress()
        if (macAddress == null) {
            logger.warn { "No treadmill associated" }
            stopSelf()
            return
        }
        val walkingPad = WalkingPad.fromMacAddress(macAddress)
        lifecycleScope.launch {
            try {
                walkingPad.linkStates()
                    .catch { cause -> logger.error(cause) { "Link failed" } }
                    .onEach { linkState -> mutableState.value = linkState }
                    .map { linkState -> linkState.description(resources) }
                    // Status changes at every poll; repost only when the text does.
                    .distinctUntilChanged()
                    .collect { description ->
                        notificationManager.notify(NOTIFICATION_ID, notification(description))
                    }
                stopSelf()
            } finally {
                walkingPad.close()
                mutableState.value = LinkState.Stopped
            }
        }
        lifecycleScope.launch {
            val lastStatuses = state.scan(null as Status?) { lastStatus, linkState ->
                (linkState as? LinkState.Up)?.status ?: lastStatus
            }
            combine(isAppVisible(), state, lastStatuses) { isAppVisible, linkState, lastStatus ->
                stopAfter(isAppVisible, linkState is LinkState.Up, lastStatus)
            }
                .distinctUntilChanged()
                .collectLatest { stopDelay ->
                    if (stopDelay != null) {
                        delay(stopDelay)
                        logger.info { "Stopping: app hidden and no workout" }
                        stopSelf()
                    }
                }
        }
    }

    private fun isAppVisible(): Flow<Boolean> =
        ProcessLifecycleOwner.get().lifecycle.currentStateFlow.map { lifecycleState ->
            lifecycleState.isAtLeast(Lifecycle.State.STARTED)
        }

    private fun notification(description: String): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(description)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    companion object {
        private val mutableState = MutableStateFlow<LinkState>(LinkState.Stopped)

        /** What the running service is doing, [LinkState.Stopped] while it isn't running. */
        val state: StateFlow<LinkState> = mutableState.asStateFlow()

        /** The treadmill's device info, from the latest connection that asked for it. */
        val deviceInfo: StateFlow<DeviceInfo?> = mutableDeviceInfo.asStateFlow()
    }
}

private val mutableDeviceInfo = MutableStateFlow<DeviceInfo?>(null)

// Once per connection, at the first status it can't end the workout at, so the info is current
// after a power cycle, which also needs one device info request before the treadmill answers
// property reads. A failure (no reply, link ended) keeps the link; the next connection asks again.
// Asks again only when what decides it changes: deviceInfo() polls the status itself.
private suspend fun Connection.syncDeviceInfo(statuses: Flow<Status>) {
    val reply = statuses
        .distinctUntilChangedBy { status -> status.beltState to status.hasWorkout }
        .map { deviceInfo() }
        .first { reply -> reply !is Reply.NotSent }
    if (reply is Reply.Received) {
        mutableDeviceInfo.value = reply.value
    } else {
        logger.warn { "No device info: $reply" }
    }
}

// transformLatest is experimental.
@OptIn(ExperimentalCoroutinesApi::class)
private fun WalkingPad.linkStates(): Flow<LinkState> = link().transformLatest { link ->
    when (link) {
        Link.Connecting -> emit(LinkState.Connecting)

        is Link.Down -> emit(LinkState.Down(link.cause))

        is Link.Up -> coroutineScope {
            emit(LinkState.Up())
            val connection = link.connection
            val statuses =
                poll(STATUS_POLL_INTERVAL, connection::status)
                    .shareIn(this, SharingStarted.Eagerly)
            launch { connection.syncDeviceInfo(statuses) }
            val propertyValues =
                poll(PROPERTY_POLL_INTERVAL) {
                    connection.properties(POLLED_PROPERTIES)
                }.onStart<PropertyValues?> { emit(null) }
            emitAll(combine(statuses, propertyValues, LinkState::Up))
        }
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
    Property.RECORD_ID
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

/** How long [LinkService] keeps trying with the app hidden and the link down. */
internal val HIDDEN_RECONNECT_TIMEOUT: Duration = 5.minutes

/**
 * When [LinkService] stops: null while it keeps running, else after the returned delay. It runs
 * while the app is visible or [lastStatus] isn't [Status.isIdle] (a pause counts as busy). With
 * the app hidden and the link down, it stops after
 * [HIDDEN_RECONNECT_TIMEOUT], as the treadmill may have lost power.
 */
internal fun stopAfter(isAppVisible: Boolean, isLinkUp: Boolean, lastStatus: Status?): Duration? =
    when {
        isAppVisible -> null
        lastStatus?.isIdle == true -> Duration.ZERO
        isLinkUp -> null
        else -> HIDDEN_RECONNECT_TIMEOUT
    }
