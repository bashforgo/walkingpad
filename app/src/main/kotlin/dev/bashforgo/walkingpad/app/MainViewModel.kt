package dev.bashforgo.walkingpad.app

import android.app.Application
import android.content.Intent
import android.content.IntentSender
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed interface MainUiState {
    data object NotAssociated : MainUiState

    data class Associated(val macAddress: String, val linkState: LinkState) : MainUiState
}

class MainViewModel(private val application: Application) : AndroidViewModel(application) {
    private val macAddress = MutableStateFlow(application.associatedMacAddress())

    val state: StateFlow<MainUiState> =
        combine(macAddress, LinkService.state) { macAddress, linkState ->
            macAddress?.let { MainUiState.Associated(macAddress, linkState) }
                ?: MainUiState.NotAssociated
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), MainUiState.NotAssociated)

    fun associate(onPending: (IntentSender) -> Unit) =
        application.associate(onPending, onCreated = macAddress::value::set)

    fun connect() {
        application.startForegroundService(linkServiceIntent())
    }

    fun disconnect() {
        application.stopService(linkServiceIntent())
    }

    private fun linkServiceIntent() = Intent(application, LinkService::class.java)
}
