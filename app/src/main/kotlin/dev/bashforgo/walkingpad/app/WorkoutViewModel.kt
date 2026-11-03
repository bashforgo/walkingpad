package dev.bashforgo.walkingpad.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.powerOff
import dev.bashforgo.walkingpad.lib.powerOn
import dev.bashforgo.walkingpad.lib.setSafeSpeed
import dev.bashforgo.walkingpad.lib.start
import dev.bashforgo.walkingpad.lib.stop
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

/** The main screen: the link, and what the treadmill is doing. */
data class WorkoutUiState(val linkState: LinkState, val treadmill: TreadmillUiState)

class WorkoutViewModel : ViewModel() {
    // Moved by a long press, sent on release.
    private val targetSpeed = MutableStateFlow<Speed?>(null)

    // The last speed sent, to step from until the status catches up with it.
    private val requestedSpeed = MutableStateFlow<Speed?>(null)

    private val isRampingDown = MutableStateFlow(false)

    val state: StateFlow<WorkoutUiState> =
        combine(
            LinkService.state,
            LinkService.readings,
            isRampingDown,
            LinkService.limits,
            combine(targetSpeed, requestedSpeed) { target, requested -> target ?: requested },
            ::workoutUiState,
        ).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            workoutUiState(
                LinkService.state.value,
                LinkService.readings.value,
                isRampingDown.value,
                LinkService.limits.value,
                targetSpeed.value ?: requestedSpeed.value,
            ),
        )

    init {
        viewModelScope.launch {
            LinkService.state.collect { linkState ->
                val status = (linkState as? LinkState.Up)?.status
                if (!keepsRequestedSpeed(status)) requestedSpeed.value = null
                // A long press cut short by the belt stopping is never sent.
                if (status?.takesSpeed != true) targetSpeed.value = null
                isRampingDown.value = isRampingDownAt(status, isRampingDown.value)
            }
        }
    }

    /**
     * Steps the speed by [numberOfSteps] taps of 0.5 km/h, onto whole and half km/h, and sends it.
     * Returns whether it's at a limit.
     */
    fun stepSpeed(numberOfSteps: Int): Boolean {
        val (speed, limits) = steppedSpeed(numberOfSteps, TENTHS_PER_TAP) ?: return false
        sendSpeed(speed, limits)
        return speed.isAtLimit(limits)
    }

    /**
     * Steps the target speed on screen by [numberOfSteps] of 0.1 km/h. Returns whether it's at a
     * limit.
     */
    fun stepTargetSpeed(numberOfSteps: Int): Boolean {
        val (speed, limits) = steppedSpeed(numberOfSteps, tenthsPerStep = 1) ?: return false
        targetSpeed.value = speed
        return speed.isAtLimit(limits)
    }

    /** Sends the target speed a long press moved. */
    fun sendTargetSpeed() {
        val speed = targetSpeed.value ?: return
        targetSpeed.value = null
        LinkService.limits.value?.let { limits -> sendSpeed(speed, limits) }
    }

    fun start() = request(Connection::start)

    fun stop() = request { connection ->
        connection.stop().also { reply ->
            if (reply is Reply.Received) {
                isRampingDown.value = isRampingDownAt(reply.value, isRampingDown.value)
            }
        }
    }

    fun powerOff() = request(Connection::powerOff)

    fun powerOn() = request(Connection::powerOn)

    private fun steppedSpeed(numberOfSteps: Int, tenthsPerStep: Int): Pair<Speed, Limits>? {
        val status = (LinkService.state.value as? LinkState.Up)?.status
        val limits = LinkService.limits.value
        if (status == null || limits == null) return null
        val speed = targetSpeed.value ?: requestedSpeed.value ?: status.speed
        val stepped =
            speed.steppedBy(numberOfSteps, tenthsPerStep, limits.minimumSpeed, limits.maximumSpeed)
        return stepped to limits
    }

    private fun sendSpeed(speed: Speed, limits: Limits) {
        requestedSpeed.value = speed
        request { connection -> connection.setSafeSpeed(speed, limits) }
    }

    private fun request(send: suspend (Connection) -> Reply<*>) {
        val connection = LinkService.connection.value ?: return
        viewModelScope.launch {
            val reply = send(connection)
            if (reply !is Reply.Received) logger.info { "Request not done: $reply" }
        }
    }
}

private fun Speed.isAtLimit(limits: Limits) =
    kmh == limits.minimumSpeed.kmh || kmh == limits.maximumSpeed.kmh

private const val TENTHS_PER_KMH = 10

private const val TENTHS_PER_TAP = 5

/**
 * This speed moved by [numberOfSteps] steps of [tenthsPerStep] tenths of a km/h (the
 * treadmill's resolution), kept between [minimumSpeed] and [maximumSpeed]. The first step only
 * goes as far as the next multiple of the step: 3.3 goes up to 3.5 and down to 3.0 in steps of
 * 0.5 km/h.
 */
internal fun Speed.steppedBy(
    numberOfSteps: Int,
    tenthsPerStep: Int,
    minimumSpeed: Speed,
    maximumSpeed: Speed,
): Speed {
    fun tenths(speed: Speed) = (speed.kmh * TENTHS_PER_KMH).roundToInt()
    // Onto the step grid on the side away from the direction of travel, then whole steps.
    val onGrid = if (numberOfSteps > 0) {
        tenths(this).floorDiv(tenthsPerStep)
    } else {
        -(-tenths(this)).floorDiv(tenthsPerStep)
    }
    val stepped = (onGrid + numberOfSteps) * tenthsPerStep
    val kept = stepped.coerceIn(tenths(minimumSpeed), tenths(maximumSpeed))
    return Speed(kept.toDouble() / TENTHS_PER_KMH)
}

/**
 * Whether a speed the app sent still counts as the belt's speed after [status]: only while the
 * belt runs in manual mode and the remote doesn't change it.
 */
internal fun keepsRequestedSpeed(status: Status?): Boolean =
    status != null && status.takesSpeed && status.remoteKey !in REMOTE_SPEED_KEYS

// MODE switches a running belt to auto mode, where the user's position sets the speed.
private val REMOTE_SPEED_KEYS = setOf(RemoteKey.UP, RemoteKey.DOWN, RemoteKey.MODE)

/**
 * Whether the belt is slowing down after a stop at [status]. The status doesn't say: the belt
 * keeps running while it slows, so this follows the stop key ([RemoteKey.STOP], from the remote
 * or the toggle) from the status that carries it, [wasRampingDown], until the belt is no longer
 * running. A missing status (no link) changes nothing.
 */
internal fun isRampingDownAt(status: Status?, wasRampingDown: Boolean): Boolean = when {
    status == null -> wasRampingDown
    status.beltState != BeltState.RUNNING -> false
    else -> wasRampingDown || status.remoteKey == RemoteKey.STOP
}

/** [linkState] for the link indicator, the treadmill from [readings]. */
internal fun workoutUiState(
    linkState: LinkState,
    readings: Readings,
    isRampingDown: Boolean,
    limits: Limits?,
    selectedSpeed: Speed?,
): WorkoutUiState = WorkoutUiState(
    linkState,
    TreadmillUiState.fromReadings(linkState, readings, isRampingDown, limits, selectedSpeed),
)
