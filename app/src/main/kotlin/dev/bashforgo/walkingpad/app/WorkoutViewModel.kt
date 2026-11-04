package dev.bashforgo.walkingpad.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The main screen: the link, and what the treadmill is doing. */
data class WorkoutUiState(val linkState: LinkState, val treadmill: TreadmillUiState)

class WorkoutViewModel : ViewModel() {
    // Moved by a long press, sent on release.
    private val targetSpeed = MutableStateFlow<Speed?>(null)

    val state: StateFlow<WorkoutUiState> =
        combine(
            Treadmill.linkState,
            Treadmill.state,
            Treadmill.limits,
            targetSpeed,
            ::workoutUiState,
        ).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            workoutUiState(
                Treadmill.linkState.value,
                Treadmill.state.value,
                Treadmill.limits.value,
                targetSpeed.value,
            ),
        )

    init {
        viewModelScope.launch {
            Treadmill.state.collect { treadmillState ->
                val takesSpeed = treadmillState.status?.takesSpeed ?: false
                // A long press cut short by the belt stopping is never sent.
                if (treadmillState.isStale || !takesSpeed) targetSpeed.value = null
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
        Treadmill.limits.value?.let { limits -> sendSpeed(speed, limits) }
    }

    fun start() = request(Treadmill::start)

    fun stop() = request(Treadmill::stop)

    fun powerOff() = request(Treadmill::powerOff)

    fun powerOn() = request(Treadmill::powerOn)

    private fun steppedSpeed(numberOfSteps: Int, tenthsPerStep: Int): Pair<Speed, Limits>? {
        val treadmillState = Treadmill.state.value
        val status = treadmillState.status
        val limits = Treadmill.limits.value
        if (treadmillState.isStale || status == null || limits == null) return null
        val speed = targetSpeed.value ?: treadmillState.requestedSpeed ?: status.speed
        val stepped =
            speed.steppedBy(numberOfSteps, tenthsPerStep, limits.minimumSpeed, limits.maximumSpeed)
        return stepped to limits
    }

    private fun sendSpeed(speed: Speed, limits: Limits) =
        request { Treadmill.setSpeed(speed, limits) }

    private fun request(send: suspend () -> Reply<*>) {
        viewModelScope.launch { send() }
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
 * [linkState] for the link indicator, the treadmill from [treadmillState]. A long press's
 * [targetSpeed] shows over the requested speed.
 */
internal fun workoutUiState(
    linkState: LinkState,
    treadmillState: TreadmillState,
    limits: Limits?,
    targetSpeed: Speed?,
): WorkoutUiState = WorkoutUiState(
    linkState,
    TreadmillUiState.fromTreadmillState(
        treadmillState,
        limits,
        selectedSpeed = targetSpeed ?: treadmillState.requestedSpeed,
    ),
)
