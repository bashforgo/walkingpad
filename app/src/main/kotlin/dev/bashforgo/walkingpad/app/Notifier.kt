package dev.bashforgo.walkingpad.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.extensions.hasError
import dev.bashforgo.walkingpad.app.treadmill.start
import dev.bashforgo.walkingpad.app.treadmill.stop
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.errorCodeStringId
import dev.bashforgo.walkingpad.app.ui.text.formatLinkState
import dev.bashforgo.walkingpad.app.ui.text.formatPhase
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Instant
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

/**
 * Default importance, so the lock screen shows it even where it hides silent notifications, but
 * no sound or vibration. A new ID: an app can't change an existing channel's sound.
 */
private const val CHANNEL_ID = "treadmill"
private const val OLD_CHANNEL_ID = "link"
private const val LINK_NOTIFICATION_ID = 1

/** Its own channel, so an error alerts while the link notification stays silent. */
private const val ERROR_CHANNEL_ID = "error"
private const val ERROR_NOTIFICATION_ID = 2

private const val ACTION_START = "dev.bashforgo.walkingpad.app.action.START"
private const val ACTION_STOP = "dev.bashforgo.walkingpad.app.action.STOP"

/**
 * Shows [Treadmill]'s state in Android notifications: the link notification, [MainService]'s
 * foreground one, and the error notification. Creates their channels, then calls
 * [startForeground] with the link notification, before [Treadmill] runs.
 */
class Notifier(
    private val context: Context,
    startForeground: (id: Int, notification: Notification) -> Unit,
) {
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    init {
        notificationManager.deleteNotificationChannel(OLD_CHANNEL_ID)
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.link_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                setSound(null, null)
                enableVibration(false)
            },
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
            linkNotification(
                LinkNotification(formatLinkState(context.resources, LinkState.NotRunning)),
            ),
        )
    }

    /**
     * Reposts both notifications at each new [Treadmill] state, and sends the link notification's
     * start and stop presses to [Treadmill], until canceled.
     */
    suspend fun run() {
        coroutineScope {
            launch { postLinkNotifications() }
            launch { postErrorNotifications() }
            launch { sendStartStopPresses() }
        }
    }

    /** The status changes at every poll; the notification is reposted only when what shows does. */
    private suspend fun postLinkNotifications() {
        combine(Treadmill.linkState, Treadmill.state) { linkState, treadmillState ->
            LinkNotification(
                formatLinkNotificationContent(linkState, treadmillState),
                startStopAction(linkState, treadmillState),
                workoutClockZeroAt(treadmillState),
                isPromoted(treadmillState),
            )
        }
            .distinctUntilChanged()
            .collect { linkNotification ->
                notificationManager.notify(LINK_NOTIFICATION_ID, linkNotification(linkNotification))
            }
    }

    /** One press at a time: the next waits for this one's reply. */
    private suspend fun sendStartStopPresses() {
        broadcasts(ACTION_START, ACTION_STOP).collect { action ->
            logger.info { "Notification press: $action" }
            when (action) {
                ACTION_START -> Treadmill.start()
                ACTION_STOP -> Treadmill.stop()
            }
        }
    }

    /** Registered only while collected, so a press after the service stopped does nothing. */
    private fun broadcasts(vararg actions: String): Flow<String?> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(intent.action)
            }
        }
        val intentFilter = IntentFilter().apply { actions.forEach(::addAction) }
        context.registerReceiver(receiver, intentFilter, Context.RECEIVER_NOT_EXPORTED)
        awaitClose { context.unregisterReceiver(receiver) }
    }

    /** The last error seen stays until a status shows none, also while the link is down. */
    private suspend fun postErrorNotifications() {
        Treadmill.state
            .map { treadmillState -> treadmillState.status?.errorCode ?: ErrorCode.NONE }
            .distinctUntilChanged()
            .collect { errorCode ->
                when (errorCode) {
                    ErrorCode.NONE -> notificationManager.cancel(ERROR_NOTIFICATION_ID)

                    else -> notificationManager.notify(
                        ERROR_NOTIFICATION_ID,
                        errorNotification(errorCode),
                    )
                }
            }
    }

    /**
     * [linkNotification] as an ongoing notification, promoted so it shows on the always-on
     * display, its status bar chip ticking the duration from its workout clock's zero while it's
     * given. Promotion needs a standard template: no custom views.
     */
    private fun linkNotification(linkNotification: LinkNotification): Notification =
        Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_walkingpad)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(linkNotification.formattedContent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setRequestPromotedOngoing(linkNotification.isPromoted)
            .setContentIntent(openApp())
            .apply {
                val workoutClockZeroAt = linkNotification.workoutClockZeroAt
                if (workoutClockZeroAt == null) {
                    setShowWhen(false)
                } else {
                    setWhen(workoutClockZeroAt.toEpochMilliseconds())
                    setUsesChronometer(true)
                    setShowWhen(true)
                }
                when (linkNotification.startStopAction) {
                    StartStopButtonState.Start ->
                        addAction(action(R.string.link_start, ACTION_START))

                    StartStopButtonState.Stop -> addAction(action(R.string.link_stop, ACTION_STOP))

                    else -> Unit
                }
            }
            .build()

    private fun action(titleStringId: Int, intentAction: String): Notification.Action =
        Notification.Action.Builder(
            null,
            context.getString(titleStringId),
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(intentAction).setPackage(context.packageName),
                PendingIntent.FLAG_IMMUTABLE,
            ),
        ).build()

    private fun errorNotification(errorCode: ErrorCode): Notification =
        Notification.Builder(context, ERROR_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(errorCodeStringId(errorCode)))
            .setCategory(Notification.CATEGORY_ERROR)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(openApp())
            .build()

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )

    /**
     * The link notification's formatted content while the link is up: the error, else [Phase]
     * and speed. Else [formatLinkState].
     */
    private fun formatLinkNotificationContent(
        linkState: LinkState,
        treadmillState: TreadmillState,
    ): String {
        val phasedStatus = treadmillState.livePhasedStatus
        val isUnknown = linkState != LinkState.Up || phasedStatus == null
        return when {
            isUnknown -> formatLinkState(context.resources, linkState)

            phasedStatus.status.hasError ->
                context.getString(errorCodeStringId(phasedStatus.status.errorCode))

            else -> context.getString(
                R.string.link_up_status,
                formatPhase(context.resources, phasedStatus.phase),
                formatSpeed(
                    context.resources,
                    Speed.fromTreadmillSpeed(phasedStatus.status.speed),
                    UnitDisplay.of(treadmillState.unitSystem),
                ),
            )
        }
    }
}

/** What the link notification shows. */
internal data class LinkNotification(
    val formattedContent: String,
    val startStopAction: StartStopButtonState? = null,
    val workoutClockZeroAt: Instant? = null,
    val isPromoted: Boolean = true,
)

/**
 * The [TreadmillState.workoutClock]'s zero while it ticks, where the link notification's chip
 * counts the duration from.
 */
internal fun workoutClockZeroAt(treadmillState: TreadmillState): Instant? =
    treadmillState.workoutClock?.zeroAt

/**
 * Whether the link notification is promoted: only around a workout, while the belt can be started
 * or stopped.
 */
internal fun isPromoted(treadmillState: TreadmillState): Boolean = when (treadmillState.phase) {
    Phase.Ready, is Phase.Countdown, Phase.Running, Phase.RampingDown, Phase.Stopped,
    Phase.SafetyPinOut,
    -> true

    Phase.Standby, Phase.Cooldown, Phase.Calibrating, Phase.ChildLocked, is Phase.Unknown, null,
    -> false
}

/**
 * The link notification's start/stop action, as the treadmill screen's start/stop button offers it:
 * [StartStopButtonState.Start] or [StartStopButtonState.Stop], else null. Only while the link is
 * up, the status is live and no error shows, as the screen sends no requests otherwise.
 */
internal fun startStopAction(
    linkState: LinkState,
    treadmillState: TreadmillState,
): StartStopButtonState? {
    val phasedStatus = treadmillState.livePhasedStatus
    val isUnknown = linkState != LinkState.Up || phasedStatus == null
    return when {
        isUnknown -> null

        phasedStatus.status.hasError -> null

        else -> StartStopButtonState.fromPhasedStatus(phasedStatus)
            .takeIf { startStopButtonState -> startStopButtonState in START_STOP_ACTIONS }
    }
}

private val START_STOP_ACTIONS = setOf(StartStopButtonState.Start, StartStopButtonState.Stop)
