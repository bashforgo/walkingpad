package dev.bashforgo.walkingpad.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import dev.bashforgo.walkingpad.lib.Link
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.fromMacAddress
import dev.bashforgo.walkingpad.lib.link
import dev.bashforgo.walkingpad.lib.status
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

private const val CHANNEL_ID = "link"
private const val NOTIFICATION_ID = 1

/**
 * Keeps the associated treadmill connected while it runs, polling its status, so the link
 * survives the screen going off and the app going to the background.
 */
class LinkService : LifecycleService() {
    override fun onCreate() {
        super.onCreate()
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Treadmill link", NotificationManager.IMPORTANCE_LOW)
        )
        startForeground(
            NOTIFICATION_ID,
            notification(LinkState.Stopped.description),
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
                    .catch { cause -> logger.error(cause) { "Gave up reconnecting" } }
                    .onEach { linkState -> mutableState.value = linkState }
                    .map { linkState -> linkState.description }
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
    }

    private fun notification(description: String): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("WalkingPad")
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
    }
}

// transformLatest is experimental.
@OptIn(ExperimentalCoroutinesApi::class)
private fun WalkingPad.linkStates(): Flow<LinkState> = link().transformLatest { link ->
    when (link) {
        Link.Connecting -> emit(LinkState.Connecting)

        is Link.Down -> emit(LinkState.Down(link.cause, link.retryIn))

        is Link.Up -> {
            emit(LinkState.Up())
            emitAll(link.connection.status().map(LinkState::Up))
        }
    }
}
