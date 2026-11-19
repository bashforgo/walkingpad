package dev.bashforgo.walkingpad.app

import android.content.pm.ServiceInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import dev.bashforgo.walkingpad.app.association.Association
import dev.bashforgo.walkingpad.app.health.connect.HealthConnectWriter
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.extensions.isIdle
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

/**
 * The app's foreground service, a thin layer that keeps the process up for the parts doing the
 * work: [Treadmill] keeps the link, [Notifier] shows its state, [HealthConnectWriter] gets written
 * before it stops. Started when the app comes to the foreground, it stops itself as [stopAfter]
 * says, or once the treadmill is disassociated.
 */
class MainService : LifecycleService() {
    override fun onCreate() {
        super.onCreate()
        val notifier = Notifier(this) { id, notification ->
            startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        }
        val macAddress = Association.macAddress.value
        if (macAddress == null) {
            logger.warn { "No treadmill associated" }
            stopSelf()
            return
        }
        lifecycleScope.launch {
            Treadmill.run(macAddress)
            stop()
        }
        lifecycleScope.launch { notifier.run() }
        lifecycleScope.launch {
            Association.macAddress.first { currentMacAddress -> currentMacAddress == null }
            logger.info { "Stopping: treadmill disassociated" }
            stop()
        }
        lifecycleScope.launch {
            combine(
                isAppVisible(),
                Treadmill.linkState,
                Treadmill.state,
                History.isSyncPending,
                ::stopAfter,
            )
                .distinctUntilChanged()
                .collectLatest { stopDelay ->
                    if (stopDelay == null) return@collectLatest
                    delay(stopDelay)
                    logger.info { "Stopping: app hidden, no workout and no sync pending" }
                    stop()
                }
        }
    }

    /**
     * Writes to Health Connect first, while still in the foreground: once stopped, with the app
     * hidden, the process gets frozen. Stopped immediately by [stopAfter] after a workout, the
     * history has already ended it and, but for a rare shortcut (`syncRecords`), run its sync,
     * which may have failed; the write has what the history stored.
     */
    private suspend fun stop() {
        HealthConnectWriter.writeImmediately()
        stopSelf()
    }

    private fun isAppVisible(): Flow<Boolean> =
        ProcessLifecycleOwner.get().lifecycle.currentStateFlow.map { lifecycleState ->
            lifecycleState.isAtLeast(Lifecycle.State.STARTED)
        }
}

/** How long [MainService] keeps trying with the app hidden and the link down. */
internal val HIDDEN_RECONNECT_TIMEOUT: Duration = 5.minutes

/**
 * When [MainService] stops: null while it keeps running, else after the returned delay. It runs
 * while the app is visible. With the app hidden, it stops immediately when [treadmillState]'s last
 * status is [isIdle] (a pause counts as busy) and no sync is pending ([isSyncPending] false);
 * else it runs while [linkState] is up, and stops after [HIDDEN_RECONNECT_TIMEOUT] while it isn't,
 * as the treadmill may have lost power.
 */
internal fun stopAfter(
    isAppVisible: Boolean,
    linkState: LinkState,
    treadmillState: TreadmillState,
    isSyncPending: Boolean,
): Duration? {
    val isIdle = treadmillState.status?.isIdle ?: false
    val isSynced = !isSyncPending
    return when {
        isAppVisible -> null
        isIdle && isSynced -> Duration.ZERO
        linkState == LinkState.Up -> null
        else -> HIDDEN_RECONNECT_TIMEOUT
    }
}
