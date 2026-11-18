package dev.bashforgo.walkingpad.app.ui.settings.advanced

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.association.Association
import dev.bashforgo.walkingpad.app.generic.OptimisticUpdate
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillDump
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.WorkoutState
import dev.bashforgo.walkingpad.app.treadmill.readDump
import dev.bashforgo.walkingpad.app.treadmill.setSetting
import dev.bashforgo.walkingpad.app.treadmill.settings
import dev.bashforgo.walkingpad.app.treadmill.startCalibration
import dev.bashforgo.walkingpad.app.ui.settings.canWriteSettings
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The advanced settings screen: the [phase], [isNoLoadStopOn] as last read, the [workoutState] as
 * folded, and the [dump], polled while the screen shows, null until the first read. [isWriting]
 * from a change until the treadmill's echo, while the changed value shows as an optimistic
 * update.
 */
data class AdvancedSettingsUiState(
    val isLive: Boolean,
    val phase: Phase? = null,
    val isNoLoadStopOn: Boolean? = null,
    val isWriting: Boolean = false,
    val workoutState: WorkoutState = WorkoutState.None(idleRecordId = null),
    val dump: TreadmillDump? = null,
) {
    /** Whether a setting can be written, as on the settings screen. */
    val canWrite: Boolean get() = canWriteSettings(isLive, isWriting, phase)

    /** Whether a calibration can start: only where one is known to start. */
    val canCalibrate: Boolean get() = isLive && phase in CALIBRATION_PHASES
}

/** Where a calibration is known to start: the belt still, no child lock. */
private val CALIBRATION_PHASES: Set<Phase> = setOf(Phase.Ready, Phase.Standby)

class AdvancedSettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val optimisticUpdate = OptimisticUpdate<AdvancedSettingsUiState>(viewModelScope) {
        copy(isWriting = true)
    }

    val uiState: StateFlow<AdvancedSettingsUiState> =
        optimisticUpdate.over(
            combine(
                Treadmill.state,
                Treadmill.settings,
                dumps(),
                ::advancedSettingsUiState,
            ),
        ).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            AdvancedSettingsUiState(isLive = false),
        )

    /** Turns the no-load stop on or off, shown so until the treadmill's echo. */
    fun setNoLoadStop(isNoLoadStopOn: Boolean) =
        optimisticUpdate.write({ copy(isNoLoadStopOn = isNoLoadStopOn) }) {
            Treadmill.setSetting(Property.NO_LOAD_STOP, isNoLoadStopOn)
        }

    /** Starts a calibration: after a countdown, the belt runs until it is stopped. */
    fun startCalibration() {
        viewModelScope.launch { Treadmill.startCalibration() }
    }

    /** Disconnects and drops the association: back to the association screen. */
    fun disassociate() = Association.disassociate(getApplication())
}

/** Each read waits for its replies, then a second; only while the screen collects it. */
private fun dumps(): Flow<TreadmillDump?> = flow {
    emit(null)
    while (true) {
        emit(Treadmill.readDump())
        delay(DUMP_POLL_INTERVAL)
    }
}

private val DUMP_POLL_INTERVAL = 1.seconds

private fun advancedSettingsUiState(
    treadmillState: TreadmillState,
    settings: PropertyValues?,
    dump: TreadmillDump?,
): AdvancedSettingsUiState = AdvancedSettingsUiState(
    isLive = !treadmillState.isStale,
    treadmillState.phase,
    settings?.get(Property.NO_LOAD_STOP),
    workoutState = treadmillState.workoutState,
    dump = dump,
)
