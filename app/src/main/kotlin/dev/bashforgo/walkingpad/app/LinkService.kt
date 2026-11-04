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
        startForeground(
            NOTIFICATION_ID,
            notification(LinkState.Stopped.description(resources)),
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
                val status = treadmillState.status.takeUnless { treadmillState.isStale }
                linkState.description(resources, status)
            }
                // Status changes at every poll; repost only when the text does.
                .distinctUntilChanged()
                .collect { description ->
                    notificationManager.notify(NOTIFICATION_ID, notification(description))
                }
        }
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
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .build()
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
