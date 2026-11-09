package dev.bashforgo.walkingpad.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.association.Association
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillDump
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.WorkoutState
import dev.bashforgo.walkingpad.app.treadmill.readDump
import dev.bashforgo.walkingpad.app.treadmill.setSetting
import dev.bashforgo.walkingpad.app.treadmill.settings
import dev.bashforgo.walkingpad.app.treadmill.startCalibration
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.WritableProperty
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
)

class AdvancedSettingsViewModel(application: Application) : AndroidViewModel(application) {
    /** The written value over what was read, while a write is on. */
    private val optimisticUpdate =
        MutableStateFlow<(AdvancedSettingsUiState.() -> AdvancedSettingsUiState)?>(null)

    val uiState: StateFlow<AdvancedSettingsUiState> =
        combine(
            Treadmill.state,
            Treadmill.settings,
            dumps(),
            ::advancedSettingsUiState,
        ).combine(optimisticUpdate) { advancedSettingsUiState, optimisticUpdate ->
            optimisticUpdate?.invoke(advancedSettingsUiState)?.copy(isWriting = true)
                ?: advancedSettingsUiState
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            AdvancedSettingsUiState(isLive = false),
        )

    /** Sets [property] to [value], shown with [optimisticUpdate] until the treadmill's echo. */
    fun <T> setSetting(
        property: WritableProperty<T>,
        value: T,
        optimisticUpdate: AdvancedSettingsUiState.() -> AdvancedSettingsUiState,
    ) = write(optimisticUpdate) { Treadmill.setSetting(property, value) }

    /** Starts a calibration: after a countdown, the belt runs until it is stopped. */
    fun startCalibration() {
        viewModelScope.launch { Treadmill.startCalibration() }
    }

    /** Disconnects and drops the association: back to pairing. */
    fun disassociate() = Association.disassociate(getApplication())

    /**
     * Set before the launch, so the value shows from the frame it was changed in. Every outcome
     * ends it: a reply, never an exception.
     */
    private fun write(
        update: AdvancedSettingsUiState.() -> AdvancedSettingsUiState,
        send: suspend () -> Reply<*>,
    ) {
        optimisticUpdate.value = update
        viewModelScope.launch {
            send()
            optimisticUpdate.value = null
        }
    }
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
