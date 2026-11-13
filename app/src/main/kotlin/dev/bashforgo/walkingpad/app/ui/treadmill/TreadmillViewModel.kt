package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.extensions.ceilDiv
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.powerOff
import dev.bashforgo.walkingpad.app.treadmill.powerOn
import dev.bashforgo.walkingpad.app.treadmill.setSpeed
import dev.bashforgo.walkingpad.app.treadmill.start
import dev.bashforgo.walkingpad.app.treadmill.stop
import dev.bashforgo.walkingpad.app.treadmill.stopCalibration
import dev.bashforgo.walkingpad.app.treadmill.turnOffChildLock
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

class TreadmillViewModel : ViewModel() {
    /** Moved by a long press, sent on release. */
    private val targetSpeed = MutableStateFlow<Speed?>(null)

    val uiState: StateFlow<TreadmillUiState> =
        combine(
            Treadmill.state,
            Treadmill.limits,
            targetSpeed,
            ::treadmillUiState,
        ).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            treadmillUiState(
                Treadmill.state.value,
                Treadmill.limits.value,
                targetSpeed.value,
            ),
        )

    init {
        viewModelScope.launch {
            Treadmill.state.filter(::hasLostSpeedControl).collect { targetSpeed.value = null }
        }
    }

    /**
     * Steps the speed by [numberOfSteps] taps of half the console's unit (km/h or mph), onto whole
     * and half units, and sends it. Returns whether it's at a limit.
     */
    fun stepSpeed(numberOfSteps: Int): Boolean {
        val (speed, limits) = steppedSpeed(numberOfSteps, TENTHS_PER_TAP) ?: return false
        request { Treadmill.setSpeed(speed, limits) }
        return limits.isAtEdge(speed)
    }

    /**
     * Steps the target speed on screen by [numberOfSteps] of 0.1 of the console's unit. Returns
     * whether it's at a limit.
     */
    fun stepTargetSpeed(numberOfSteps: Int): Boolean {
        val (speed, limits) = steppedSpeed(numberOfSteps, tenthsPerStep = 1) ?: return false
        logger.debug { "Target speed: $speed" }
        targetSpeed.value = speed
        return limits.isAtEdge(speed)
    }

    /** Sends the target speed a long press moved. */
    fun sendTargetSpeed() {
        val speed = targetSpeed.value ?: return
        targetSpeed.value = null
        val limits = Treadmill.limits.value ?: return
        request { Treadmill.setSpeed(speed, limits) }
    }

    fun start() = request(Treadmill::start)

    fun stop() = request(Treadmill::stop)

    fun stopCalibration() = request(Treadmill::stopCalibration)

    fun turnOffChildLock() = request(Treadmill::turnOffChildLock)

    fun powerOff() = request(Treadmill::powerOff)

    fun powerOn() = request(Treadmill::powerOn)

    private fun steppedSpeed(numberOfSteps: Int, tenthsPerStep: Int): SteppedSpeed? = steppedSpeed(
        Treadmill.state.value,
        Treadmill.limits.value,
        targetSpeed.value,
        numberOfSteps,
        tenthsPerStep,
    )

    private fun request(send: suspend () -> Reply<*>) {
        viewModelScope.launch { send() }
    }
}

private const val TENTHS_PER_TAP = 5

/**
 * Whether a long press's target speed is dropped: while stale, or once the belt won't take a
 * speed. A long press cut short by the belt stopping is never sent.
 */
internal fun hasLostSpeedControl(treadmillState: TreadmillState): Boolean {
    val canTakeSpeed = treadmillState.status?.canTakeSpeed ?: false
    return treadmillState.isStale || !canTakeSpeed
}

/** A speed stepped to, with the [limits] it's kept within. */
internal data class SteppedSpeed(val speed: Speed, val limits: Limits)

/**
 * [numberOfSteps] steps of [tenthsPerStep] from the long press's [targetSpeed], else the speed
 * requested, else the belt's, kept within [limits]. Null while stale, or before a status or the
 * limits.
 */
internal fun steppedSpeed(
    treadmillState: TreadmillState,
    limits: Limits?,
    targetSpeed: Speed?,
    numberOfSteps: Int,
    tenthsPerStep: Int,
): SteppedSpeed? {
    val status = treadmillState.status
    if (treadmillState.isStale || status == null || limits == null) return null
    val speed = targetSpeed ?: treadmillState.requestedSpeed ?: status.speed
    val stepped = stepOnGrid(speed, numberOfSteps, tenthsPerStep, treadmillState.unitSystem)
    return SteppedSpeed(limits.coerce(stepped), limits)
}

/**
 * [speed] moved by [numberOfSteps] steps of [tenthsPerStep] tenths of [unitSystem]'s unit (km/h
 * or mph), rounded to the treadmill's 0.1 km/h. The first step only goes as far as the next
 * multiple of the step: 3.3 goes up to 3.5 and down to 3.0 in steps of 0.5.
 */
internal fun stepOnGrid(
    speed: Speed,
    numberOfSteps: Int,
    tenthsPerStep: Int,
    unitSystem: UnitSystem,
): Speed {
    /** Rounded, not floored: a speed sent from the mph grid is off it by up to 0.03 mph. */
    val tenths = speed.tenthsIn(unitSystem)

    /** Onto the step grid on the side away from the direction of travel, then whole steps. */
    val onGrid = if (numberOfSteps > 0) {
        tenths.floorDiv(tenthsPerStep)
    } else {
        tenths.ceilDiv(tenthsPerStep)
    }
    val stepped = (onGrid + numberOfSteps) * tenthsPerStep
    return Speed.ofTenths(stepped, unitSystem)
}

/** The treadmill from [treadmillState]; a long press's [targetSpeed] shows over the requested. */
internal fun treadmillUiState(
    treadmillState: TreadmillState,
    limits: Limits?,
    targetSpeed: Speed?,
): TreadmillUiState = TreadmillUiState.fromTreadmillState(
    treadmillState,
    limits,
    selectedSpeed = targetSpeed ?: treadmillState.requestedSpeed,
)
