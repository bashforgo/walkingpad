package dev.bashforgo.walkingpad.app

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.association.Association
import dev.bashforgo.walkingpad.app.association.isLocationEnabled
import dev.bashforgo.walkingpad.app.association.locationEnabledChanges
import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillCondition
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed interface MainUiState {
    /** No treadmill yet: the association screen. Its picker finds nothing with location off. */
    data class NotAssociated(val isLocationEnabled: Boolean) : MainUiState

    /**
     * Associated: the treadmill screen, with the [linkState] for its top strip.
     * [canOpenReadoutLayout] only in [TreadmillCondition.Normal], live or last seen, where the
     * treadmill screen shows its readouts; [canOpenSettings] unless in [TreadmillCondition.Error],
     * where the treadmill's error shows alone. Two flags, not a set of destinations, while there
     * are only two buttons that come and go.
     */
    data class Associated(
        val linkState: LinkState,
        val canOpenReadoutLayout: Boolean,
        val canOpenSettings: Boolean,
    ) : MainUiState
}

class MainViewModel(private val application: Application) : AndroidViewModel(application) {
    private val macAddress = Association.macAddress

    /** Starts from the current values, so an associated app skips the association screen. */
    val uiState: StateFlow<MainUiState> =
        combine(
            macAddress,
            application.locationEnabledChanges(),
            Treadmill.linkState,
            Treadmill.state,
            ::mainUiState,
        ).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            mainUiState(
                macAddress.value,
                application.isLocationEnabled,
                Treadmill.linkState.value,
                Treadmill.state.value,
            ),
        )

    fun connect() {
        application.startForegroundService(Intent(application, MainService::class.java))
    }
}

internal fun mainUiState(
    macAddress: String?,
    isLocationEnabled: Boolean,
    linkState: LinkState,
    treadmillState: TreadmillState,
): MainUiState {
    if (macAddress == null) return MainUiState.NotAssociated(isLocationEnabled)
    val condition = treadmillState.phasedStatus?.condition
    return MainUiState.Associated(
        linkState,
        canOpenReadoutLayout = condition == TreadmillCondition.Normal,
        canOpenSettings = condition !is TreadmillCondition.Error,
    )
}
