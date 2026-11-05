package dev.bashforgo.walkingpad.app

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed interface MainUiState {
    /** No treadmill yet: the init screen. Its picker finds nothing while location is off. */
    data class NotAssociated(val isLocationEnabled: Boolean) : MainUiState

    /** Paired: the workout screen. */
    data object Associated : MainUiState
}

class MainViewModel(private val application: Application) : AndroidViewModel(application) {
    private val macAddress = Association.macAddress

    // Starts from the current values, so an associated app doesn't flash the init screen.
    val uiState: StateFlow<MainUiState> =
        combine(
            macAddress,
            application.locationEnabledChanges(),
            ::mainUiState,
        ).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            mainUiState(macAddress.value, application.isLocationEnabled),
        )

    fun connect() {
        application.startForegroundService(Intent(application, LinkService::class.java))
    }
}

private fun mainUiState(macAddress: String?, isLocationEnabled: Boolean): MainUiState =
    if (macAddress == null) MainUiState.NotAssociated(isLocationEnabled) else MainUiState.Associated
