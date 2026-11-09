package dev.bashforgo.walkingpad.app.link

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import dev.bashforgo.walkingpad.app.MainActivity
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.start
import dev.bashforgo.walkingpad.app.treadmill.stop
import dev.bashforgo.walkingpad.app.ui.errorCodeText
import dev.bashforgo.walkingpad.app.ui.linkDescription
import dev.bashforgo.walkingpad.app.ui.phaseDescription
import dev.bashforgo.walkingpad.app.ui.speedText
import dev.bashforgo.walkingpad.app.ui.treadmill.StartStopButtonState
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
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
            linkNotification(linkDescription(context.resources, LinkState.Stopped)),
        )
    }

    /**
     * Reposts both notifications as [Treadmill]'s state changes, and sends the link notification's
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
            val workoutTime = treadmillState.status?.time
            val isTicking = isWorkoutTimeTicking(linkState, treadmillState)
            LinkNotification(
                linkNotificationText(linkState, treadmillState),
                startStopAction(linkState, treadmillState),
                workoutTime?.let { Clock.System.now() - workoutTime }?.takeIf { isTicking },
                isPromoted(treadmillState),
            )
        }
            .distinctUntilChanged(::showsTheSame)
            .collect { linkNotification ->
                notificationManager.notify(
                    LINK_NOTIFICATION_ID,
                    linkNotification(
                        linkNotification.text,
                        linkNotification.startStopAction,
                        linkNotification.chronometerBase,
                        linkNotification.isPromoted,
                    ),
                )
            }
    }

    /** One press at a time: the next waits for the treadmill's answer to this one. */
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
                if (errorCode == ErrorCode.NONE) {
                    notificationManager.cancel(ERROR_NOTIFICATION_ID)
                } else {
                    notificationManager.notify(ERROR_NOTIFICATION_ID, errorNotification(errorCode))
                }
            }
    }

    /**
     * A promoted ongoing notification (a Live Update), so it shows on the always-on display, its
     * status bar chip ticking the workout time from [chronometerBase] while it's given. Promotion
     * needs a standard template: no custom views. Not promoted if [isPromoted] is false.
     */
    private fun linkNotification(
        text: String,
        startStopAction: StartStopButtonState? = null,
        chronometerBase: Instant? = null,
        isPromoted: Boolean = true,
    ): Notification = Notification.Builder(context, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
        .setContentTitle(context.getString(R.string.app_name))
        .setContentText(text)
        .setVisibility(Notification.VISIBILITY_PUBLIC)
        .setOnlyAlertOnce(true)
        .setOngoing(true)
        .setRequestPromotedOngoing(isPromoted)
        .setContentIntent(openApp())
        .apply {
            if (chronometerBase == null) {
                setShowWhen(false)
            } else {
                setWhen(chronometerBase.toEpochMilliseconds())
                setUsesChronometer(true)
                setShowWhen(true)
            }
            when (startStopAction) {
                StartStopButtonState.Start -> addAction(action(R.string.link_start, ACTION_START))
                StartStopButtonState.Stop -> addAction(action(R.string.link_stop, ACTION_STOP))
                else -> Unit
            }
        }
        .build()

    private fun action(title: Int, intentAction: String): Notification.Action =
        Notification.Action.Builder(
            null,
            context.getString(title),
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
            .setContentText(context.getString(errorCodeText(errorCode)))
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
     * The link notification's text while the link is up: the error, else [Phase] and speed. Else
     * [linkDescription].
     */
    private fun linkNotificationText(
        linkState: LinkState,
        treadmillState: TreadmillState,
    ): String {
        val status = treadmillState.status.takeUnless { treadmillState.isStale }
        val phase = treadmillState.phase
        val isUnknown = linkState != LinkState.Up || status == null || phase == null
        return when {
            isUnknown -> linkDescription(context.resources, linkState)

            status.hasError -> context.getString(errorCodeText(status.errorCode))

            else -> context.getString(
                R.string.link_up_status,
                phaseDescription(context.resources, phase),
                speedText(context.resources, status.speed, treadmillState.unitSystem),
            )
        }
    }
}

/**
 * What the link notification shows. [chronometerBase] is when the workout time was zero by the
 * phone's clock, while it ticks.
 */
internal data class LinkNotification(
    val text: String,
    val startStopAction: StartStopButtonState?,
    val chronometerBase: Instant?,
    val isPromoted: Boolean,
)

/**
 * Whether [next] shows the same as [posted]. The chronometer ticks by the phone's clock, the
 * workout time by the treadmill's, so it counts as the same only until the two drift apart.
 */
internal fun showsTheSame(posted: LinkNotification, next: LinkNotification): Boolean {
    /** None at the distant past: two match, and one never drifts close to a ticking one. */
    val postedBase = posted.chronometerBase ?: Instant.DISTANT_PAST
    val nextBase = next.chronometerBase ?: Instant.DISTANT_PAST
    val isSameChronometer = (nextBase - postedBase).absoluteValue < MAX_CHRONOMETER_DRIFT
    val isSameRest = posted.copy(chronometerBase = null) == next.copy(chronometerBase = null)
    return isSameChronometer && isSameRest
}

/**
 * The workout time comes in whole seconds, a poll late: closer, and it would repost all the time.
 */
private val MAX_CHRONOMETER_DRIFT = 2.seconds

/**
 * Whether the link notification is promoted (a Live Update): only around a workout, while the belt
 * can be started or stopped.
 */
internal fun isPromoted(treadmillState: TreadmillState): Boolean = when (treadmillState.phase) {
    Phase.Ready, is Phase.Countdown, Phase.Running, Phase.RampingDown, Phase.Stopped,
    Phase.SafetyPinOut,
    -> true

    Phase.Standby, Phase.Cooldown, Phase.Calibrating, Phase.ChildLocked, is Phase.Unknown, null,
    -> false
}

/**
 * The link notification's start/stop action, as the main screen's start/stop button offers it:
 * [StartStopButtonState.Start] or [StartStopButtonState.Stop], else null. Only while the link is
 * up, the state is current and no error shows, as the screen sends no requests otherwise.
 */
internal fun startStopAction(
    linkState: LinkState,
    treadmillState: TreadmillState,
): StartStopButtonState? {
    val status = treadmillState.status
    val phase = treadmillState.phase
    val isUnknown =
        linkState != LinkState.Up || treadmillState.isStale || status == null || phase == null
    return when {
        isUnknown -> null

        status.hasError -> null

        else -> StartStopButtonState.fromPhaseAndStatus(phase, status)
            .takeIf { startStopButtonState -> startStopButtonState in START_STOP_ACTIONS }
    }
}

private val START_STOP_ACTIONS = setOf(StartStopButtonState.Start, StartStopButtonState.Stop)

/**
 * Whether the link notification's chronometer ticks the workout time: while the belt runs, the
 * link is up and the state is current.
 */
internal fun isWorkoutTimeTicking(linkState: LinkState, treadmillState: TreadmillState): Boolean =
    linkState == LinkState.Up && !treadmillState.isStale && treadmillState.phase == Phase.Running
