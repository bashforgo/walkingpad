package dev.bashforgo.walkingpad.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "link"
private const val LINK_NOTIFICATION_ID = 1

// Its own channel, so an error alerts while the link notification stays silent.
private const val ERROR_CHANNEL_ID = "error"
private const val ERROR_NOTIFICATION_ID = 2

/**
 * Shows [Treadmill]'s state in Android notifications: the link notification, [LinkService]'s
 * foreground one, and the error notification. Creates their channels, then calls
 * [startForeground] with the link notification, before [Treadmill] runs.
 */
class Notifier(
    private val context: Context,
    startForeground: (id: Int, notification: Notification) -> Unit,
) {
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    init {
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.link_channel),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        notificationManager.createNotificationChannel(
            NotificationChannel(
                ERROR_CHANNEL_ID,
                context.getString(R.string.error_channel),
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )
        startForeground(
            LINK_NOTIFICATION_ID,
            linkNotification(linkDescription(context.resources, LinkState.Stopped)),
        )
    }

    /** Reposts both notifications as [Treadmill]'s state changes, until canceled. */
    suspend fun postUpdates() {
        coroutineScope {
            launch { postLinkNotifications() }
            launch { postErrorNotifications() }
        }
    }

    private suspend fun postLinkNotifications() {
        combine(Treadmill.linkState, Treadmill.state, ::linkNotificationText)
            // Status changes at every poll; repost only when the text does.
            .distinctUntilChanged()
            .collect { text ->
                notificationManager.notify(LINK_NOTIFICATION_ID, linkNotification(text))
            }
    }

    // The last error seen stays until a status shows none, also while the link is down.
    private suspend fun postErrorNotifications() {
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

    private fun linkNotification(text: String): Notification =
        Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setContentIntent(openApp())
            .build()

    private fun errorNotification(errorCode: ErrorCode): Notification =
        Notification.Builder(context, ERROR_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(errorCodeText(errorCode)))
            .setCategory(Notification.CATEGORY_ERROR)
            .setContentIntent(openApp())
            .build()

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )

    /**
     * The link notification's text while the link is up: the error, else [Phase] and speed. Else
     * [linkDescription].
     */
    private fun linkNotificationText(
        linkState: LinkState,
        treadmillState: TreadmillState,
    ): String {
        val status = treadmillState.status.takeUnless { treadmillState.isStale }
        val phase = treadmillState.phase
        return when {
            linkState != LinkState.Up || status == null || phase == null ->
                linkDescription(context.resources, linkState)

            status.errorCode != ErrorCode.NONE -> context.getString(errorCodeText(status.errorCode))

            else -> context.getString(R.string.link_up_status, phaseText(phase), status.speed.kmh)
        }
    }

    private fun phaseText(phase: Phase): String = when (phase) {
        Phase.Standby -> context.getString(R.string.link_phase_standby)

        Phase.Ready -> context.getString(R.string.link_phase_ready)

        is Phase.Countdown ->
            context.getString(R.string.link_phase_countdown, phase.numberOfSecondsToStart)

        Phase.Running -> context.getString(R.string.link_phase_running)

        Phase.RampingDown -> context.getString(R.string.link_phase_ramping_down)

        Phase.Stopped -> context.getString(R.string.link_phase_stopped)

        Phase.Cooldown -> context.getString(R.string.link_phase_cooldown)

        Phase.SafetyPinOut -> context.getString(R.string.link_phase_safety_pin_out)

        Phase.Calibrating -> context.getString(R.string.link_phase_calibrating)

        Phase.ChildLocked -> context.getString(R.string.link_phase_child_locked)

        is Phase.Unknown -> context.getString(R.string.link_phase_unknown, phase.beltState)
    }
}
