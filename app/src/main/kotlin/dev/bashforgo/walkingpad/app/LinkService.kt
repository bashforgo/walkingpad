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
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Status
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

private const val CHANNEL_ID = "link"
private const val NOTIFICATION_ID = 1

// Its own channel, so an error alerts while the link notification stays silent.
private const val ERROR_CHANNEL_ID = "error"
private const val ERROR_NOTIFICATION_ID = 2

/**
 * Runs [Treadmill] in the foreground, so the link survives the screen going off and the app going
 * to the background, and shows the link state in its notification. Started when the app comes to
 * the foreground, it stops itself as [stopAfter] says.
 */
class LinkService : LifecycleService() {
    override fun onCreate() {
        super.onCreate()
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.link_channel),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        notificationManager.createNotificationChannel(
            NotificationChannel(
                ERROR_CHANNEL_ID,
                getString(R.string.error_channel),
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )
        startForeground(
            NOTIFICATION_ID,
            notification(linkDescription(resources, LinkState.Stopped)),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
        )
        val macAddress = associatedMacAddress()
        if (macAddress == null) {
            logger.warn { "No treadmill associated" }
            stopSelf()
            return
        }
        lifecycleScope.launch {
            Treadmill.run(macAddress)
            stopSelf()
        }
        lifecycleScope.launch {
            combine(Treadmill.linkState, Treadmill.state) { linkState, treadmillState ->
                notificationText(linkState, treadmillState)
            }
                // Status changes at every poll; repost only when the text does.
                .distinctUntilChanged()
                .collect { text -> notificationManager.notify(NOTIFICATION_ID, notification(text)) }
        }
        lifecycleScope.launch { notifyErrors(notificationManager) }
        lifecycleScope.launch {
            combine(isAppVisible(), Treadmill.linkState, Treadmill.state, ::stopAfter)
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

    // The last error seen stays until a status shows none, also while the link is down.
    private suspend fun notifyErrors(notificationManager: NotificationManager) {
        Treadmill.state
            .map { treadmillState -> treadmillState.status?.errorCode ?: ErrorCode.NONE }
            .distinctUntilChanged()
            .collect { errorCode ->
                if (errorCode == ErrorCode.NONE) {
                    notificationManager.cancel(ERROR_NOTIFICATION_ID)
                } else {
                    notificationManager.notify(ERROR_NOTIFICATION_ID, errorNotification(errorCode))
                }
            }
    }

    private fun isAppVisible(): Flow<Boolean> =
        ProcessLifecycleOwner.get().lifecycle.currentStateFlow.map { lifecycleState ->
            lifecycleState.isAtLeast(Lifecycle.State.STARTED)
        }

    private fun notification(text: String): Notification = Notification.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
        .setContentTitle(getString(R.string.app_name))
        .setContentText(text)
        .setOnlyAlertOnce(true)
        .setContentIntent(openApp())
        .build()

    private fun errorNotification(errorCode: ErrorCode): Notification =
        Notification.Builder(this, ERROR_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(errorCodeText(errorCode)))
            .setCategory(Notification.CATEGORY_ERROR)
            .setContentIntent(openApp())
            .build()

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )

    /**
     * The notification's text while the link is up: the error, else [Phase] and speed. Else
     * [linkDescription].
     */
    private fun notificationText(linkState: LinkState, treadmillState: TreadmillState): String {
        val status = treadmillState.status.takeUnless { treadmillState.isStale }
        val phase = treadmillState.phase
        return when {
            linkState != LinkState.Up || status == null || phase == null ->
                linkDescription(resources, linkState)

            status.errorCode != ErrorCode.NONE -> getString(errorCodeText(status.errorCode))

            else -> getString(R.string.link_up_status, phaseText(phase), status.speed.kmh)
        }
    }

    private fun phaseText(phase: Phase): String = when (phase) {
        Phase.Standby -> resources.getString(R.string.link_phase_standby)

        Phase.Ready -> resources.getString(R.string.link_phase_ready)

        is Phase.Countdown ->
            resources.getString(R.string.link_phase_countdown, phase.numberOfSecondsToStart)

        Phase.Running -> resources.getString(R.string.link_phase_running)

        Phase.RampingDown -> resources.getString(R.string.link_phase_ramping_down)

        Phase.Stopped -> resources.getString(R.string.link_phase_stopped)

        Phase.Cooldown -> resources.getString(R.string.link_phase_cooldown)

        Phase.SafetyPinOut -> resources.getString(R.string.link_phase_safety_pin_out)

        Phase.Calibrating -> resources.getString(R.string.link_phase_calibrating)

        Phase.ChildLocked -> resources.getString(R.string.link_phase_child_locked)

        is Phase.Unknown -> resources.getString(R.string.link_phase_unknown, phase.beltState)
    }
}

/** How long [LinkService] keeps trying with the app hidden and the link down. */
internal val HIDDEN_RECONNECT_TIMEOUT: Duration = 5.minutes

/**
 * When [LinkService] stops: null while it keeps running, else after the returned delay. It runs
 * while the app is visible or [treadmillState]'s last status isn't [Status.isIdle] (a pause
 * counts as busy). With the app hidden and [linkState] not up, it stops after
 * [HIDDEN_RECONNECT_TIMEOUT], as the treadmill may have lost power.
 */
internal fun stopAfter(
    isAppVisible: Boolean,
    linkState: LinkState,
    treadmillState: TreadmillState,
): Duration? = when {
    isAppVisible -> null
    treadmillState.status?.isIdle ?: false -> Duration.ZERO
    linkState == LinkState.Up -> null
    else -> HIDDEN_RECONNECT_TIMEOUT
}
