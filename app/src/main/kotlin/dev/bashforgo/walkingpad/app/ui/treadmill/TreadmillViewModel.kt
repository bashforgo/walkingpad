package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.history.CurrentBout
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.extensions.canTakeSpeed
import dev.bashforgo.walkingpad.app.treadmill.powerOff
import dev.bashforgo.walkingpad.app.treadmill.powerOn
import dev.bashforgo.walkingpad.app.treadmill.setSpeed
import dev.bashforgo.walkingpad.app.treadmill.start
import dev.bashforgo.walkingpad.app.treadmill.stop
import dev.bashforgo.walkingpad.app.treadmill.stopCalibration
import dev.bashforgo.walkingpad.app.treadmill.turnOffChildLock
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.stepOnGrid
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

class TreadmillViewModel : ViewModel() {
    /** Moved by a long press, sent on release. */
    private val targetSpeed = MutableStateFlow<TreadmillSpeed?>(null)

    /** The stored open workout's current bout, as the history folds it. */
    private val currentBouts: Flow<CurrentBout?> =
        History.segmentedOpenWorkout.map { segmentedOpenWorkout ->
            segmentedOpenWorkout?.currentBout
        }

    /**
     * The stored readout layout, null until first read, so the status never waits on the read.
     * Followed for as long as the view model lives, so the treadmill screen shows what was picked
     * on the readout layout screen as soon as it shows again.
     */
    private val readoutLayout: StateFlow<ReadoutLayout?> =
        StoredReadoutLayout.readoutLayouts.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            initialValue = null,
        )

    val uiState: StateFlow<TreadmillUiState> =
        combine(
            Treadmill.state,
            Treadmill.limits,
            targetSpeed,
            currentBouts,
            readoutLayout,
            ::treadmillUiState,
        ).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            treadmillUiState(
                Treadmill.state.value,
                Treadmill.limits.value,
                targetSpeed.value,
                History.segmentedOpenWorkout.value?.currentBout,
                readoutLayout.value,
            ),
        )

    init {
        viewModelScope.launch {
            Treadmill.state.filter(::hasLostSpeedControl).collect { targetSpeed.value = null }
        }
    }

    /**
     * Steps the speed by [numberOfSteps] taps of half the panel's unit (km/h or mph), onto whole
     * and half units, and sends it. Returns whether it's at a limit.
     */
    fun stepSpeed(numberOfSteps: Int): Boolean {
        val (speed, limits) = steppedSpeed(numberOfSteps, TENTHS_PER_TAP) ?: return false
        request { Treadmill.setSpeed(speed, limits) }
        return limits.isAtEdge(speed)
    }

    /**
     * Steps the target speed on screen by [numberOfSteps] of 0.1 of the panel's unit. Returns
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
    val canTakeSpeed = treadmillState.liveStatus?.canTakeSpeed ?: false
    return !canTakeSpeed
}

/** A speed stepped to, with the [limits] it's kept within. */
internal data class SteppedSpeed(val speed: TreadmillSpeed, val limits: Limits)

/**
 * [numberOfSteps] steps of [tenthsPerStep] tenths of the panel's unit from the long press's
 * [targetSpeed], else the speed requested, else the belt's, rounded to the treadmill's 0.1 km/h
 * and kept within [limits]. Null while stale, or before a status or the limits.
 */
internal fun steppedSpeed(
    treadmillState: TreadmillState,
    limits: Limits?,
    targetSpeed: TreadmillSpeed?,
    numberOfSteps: Int,
    tenthsPerStep: Int,
): SteppedSpeed? {
    val status = treadmillState.liveStatus
    if (status == null || limits == null) return null
    val treadmillSpeed = targetSpeed ?: treadmillState.requestedSpeed ?: status.speed
    val speed = Speed.fromTreadmillSpeed(treadmillSpeed)
    val stepped = stepOnGrid(speed, numberOfSteps, tenthsPerStep, treadmillState.unitSystem)
    return SteppedSpeed(limits.coerce(stepped.toTreadmillSpeed()), limits)
}

/**
 * Returns the treadmill's UI state from [treadmillState], with the history's [currentBout] and the
 * stored [readoutLayout]; a long press's [targetSpeed] shows over the requested speed.
 */
internal fun treadmillUiState(
    treadmillState: TreadmillState,
    limits: Limits?,
    targetSpeed: TreadmillSpeed?,
    currentBout: CurrentBout?,
    readoutLayout: ReadoutLayout?,
): TreadmillUiState = TreadmillUiState.fromTreadmillState(
    treadmillState,
    limits,
    selectedSpeed = targetSpeed ?: treadmillState.requestedSpeed,
    currentBout,
    readoutLayout,
)
