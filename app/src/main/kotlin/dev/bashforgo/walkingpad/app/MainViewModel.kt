package dev.bashforgo.walkingpad.app

import android.app.Application
import android.content.Intent
import android.content.IntentSender
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed interface MainUiState {
    data object NotAssociated : MainUiState

    data class Associated(
        val macAddress: String,
        val deviceInfo: DeviceInfo?,
        val linkState: LinkState
    ) : MainUiState
}

class MainViewModel(private val application: Application) : AndroidViewModel(application) {
    private val macAddress = MutableStateFlow(application.associatedMacAddress())

    val state: StateFlow<MainUiState> =
        combine(
            macAddress,
            LinkService.deviceInfo,
            LinkService.state
        ) { macAddress, deviceInfo, linkState ->
            macAddress?.let { MainUiState.Associated(macAddress, deviceInfo, linkState) }
                ?: MainUiState.NotAssociated
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), MainUiState.NotAssociated)

    fun associate(onPending: (IntentSender) -> Unit) =
        application.associate(onPending, onCreated = macAddress::value::set)

    fun connect() {
        application.startForegroundService(Intent(application, LinkService::class.java))
    }
}
