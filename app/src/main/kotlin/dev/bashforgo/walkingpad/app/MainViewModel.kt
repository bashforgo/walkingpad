package dev.bashforgo.walkingpad.app

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.association.Association
import dev.bashforgo.walkingpad.app.association.isLocationEnabled
import dev.bashforgo.walkingpad.app.association.locationEnabledChanges
import dev.bashforgo.walkingpad.app.link.LinkService
import dev.bashforgo.walkingpad.app.link.LinkState
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed interface MainUiState {
    /** No treadmill yet: the init screen. Its picker finds nothing while location is off. */
    data class NotAssociated(val isLocationEnabled: Boolean) : MainUiState

    /**
     * Paired: the workout screen, with the [linkState] for its link bar. [canOpenSettings] unless
     * the treadmill's error shows alone.
     */
    data class Associated(val linkState: LinkState, val canOpenSettings: Boolean) : MainUiState
}

class MainViewModel(private val application: Application) : AndroidViewModel(application) {
    private val macAddress = Association.macAddress

    /** Starts from the current values, so an associated app doesn't flash the init screen. */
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
        application.startForegroundService(Intent(application, LinkService::class.java))
    }
}

internal fun mainUiState(
    macAddress: String?,
    isLocationEnabled: Boolean,
    linkState: LinkState,
    treadmillState: TreadmillState,
): MainUiState {
    if (macAddress == null) return MainUiState.NotAssociated(isLocationEnabled)
    val hasError = treadmillState.status?.hasError ?: false
    return MainUiState.Associated(linkState, canOpenSettings = !hasError)
}
