package dev.bashforgo.walkingpad.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.powerOn
import dev.bashforgo.walkingpad.app.treadmill.readSettings
import dev.bashforgo.walkingpad.app.treadmill.setChildLock
import dev.bashforgo.walkingpad.app.treadmill.setMode
import dev.bashforgo.walkingpad.app.treadmill.setSetting
import dev.bashforgo.walkingpad.app.treadmill.settings
import dev.bashforgo.walkingpad.app.treadmill.speedSettingLimits
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.WritableProperty
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The settings screen: the [status] with its [mode] and the [phase], the [handrail]
 * from the property poll and the settings read on opening, each null until read. [isLive] while
 * the status is current; [isDeviceInfoNeeded] while the treadmill doesn't answer the read, or the
 * device info for the speed limits is missing.
 * [isWriting] from a change until the treadmill's echo (or the read without one), while the
 * changed value shows as an optimistic update.
 */
data class SettingsUiState(
    val isLive: Boolean,
    val isDeviceInfoNeeded: Boolean,
    val mode: Mode? = null,
    val status: Status? = null,
    val phase: Phase? = null,
    val handrail: Handrail? = null,
    val panel: Set<PanelReadout>? = null,
    val startupSpeed: SpeedSetting = SpeedSetting(),
    val maxWalkingSpeed: SpeedSetting = SpeedSetting(),
    val maxSpeed: SpeedSetting = SpeedSetting(),
    val sensitivity: Sensitivity? = null,
    val isChildLockOn: Boolean? = null,
    val unitSystem: UnitSystem? = null,
    val isWriting: Boolean = false,
)

/** A speed setting and the speeds it can be set to, each null until read. */
data class SpeedSetting(val speed: Speed? = null, val limits: Limits? = null)

class SettingsViewModel : ViewModel() {
    private val isDeviceInfoNeeded = MutableStateFlow(false)

    /** The written value over what was read, while a write is on. */
    private val optimisticUpdate = MutableStateFlow<(SettingsUiState.() -> SettingsUiState)?>(null)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            Treadmill.state,
            Treadmill.settings,
            Treadmill.speedSettingLimits,
            isDeviceInfoNeeded,
            ::settingsUiState,
        ).combine(optimisticUpdate) { settingsUiState, optimisticUpdate ->
            optimisticUpdate?.invoke(settingsUiState)?.copy(isWriting = true) ?: settingsUiState
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            SettingsUiState(isLive = false, isDeviceInfoNeeded = false),
        )

    init {
        viewModelScope.launch { readSettings() }
    }

    fun setMode(mode: Mode) = write({ copy(mode = mode) }) { Treadmill.setMode(mode) }

    /** Powers the treadmill on from standby, into manual mode. */
    fun powerOn() = write({ copy(mode = Mode.MANUAL) }) { Treadmill.powerOn() }

    /** Sets [property] to [value], shown with [optimisticUpdate] until the treadmill's echo. */
    fun <T> setSetting(
        property: WritableProperty<T>,
        value: T,
        optimisticUpdate: SettingsUiState.() -> SettingsUiState,
    ) = write(optimisticUpdate) { Treadmill.setSetting(property, value) }

    fun setChildLock(isChildLockOn: Boolean) =
        write({ copy(isChildLockOn = isChildLockOn) }) { Treadmill.setChildLock(isChildLockOn) }

    /** Sends the device info request now; this ends a stopped workout. */
    fun requestDeviceInfoNow() = Treadmill.requestDeviceInfoNow()

    /**
     * On opening, on every link (the first status), and once the device info comes. Without a
     * reply, the treadmill wants a device info request first, from this app or another; it asks
     * again until then.
     */
    private suspend fun readSettings() {
        combine(Treadmill.state, Treadmill.deviceInfo) { treadmillState, deviceInfo ->
            SettingsProbe(!treadmillState.isStale, deviceInfo != null)
        }.distinctUntilChanged().collectLatest { probe ->
            if (probe.isLive) probeSettings(probe.isDeviceInfoKnown)
        }
    }

    private suspend fun probeSettings(isDeviceInfoKnown: Boolean) {
        while (true) {
            when (Treadmill.readSettings()) {
                is Reply.Received, is Reply.NotSent -> {
                    isDeviceInfoNeeded.value = !isDeviceInfoKnown
                    return
                }

                Reply.NoReply -> isDeviceInfoNeeded.value = true

                Reply.Disconnected -> return
            }
            delay(PROBE_INTERVAL)
        }
    }

    /**
     * Set before the launch, so the value shows from the frame it was changed in. Every outcome
     * ends it: a reply, never an exception.
     */
    private fun write(update: SettingsUiState.() -> SettingsUiState, send: suspend () -> Reply<*>) {
        optimisticUpdate.value = update
        viewModelScope.launch {
            send()
            optimisticUpdate.value = null
        }
    }
}

private val PROBE_INTERVAL = 2.seconds

private data class SettingsProbe(val isLive: Boolean, val isDeviceInfoKnown: Boolean)

/** From [treadmillState]'s status and the [settings] with their [speedSettingLimits]. */
internal fun settingsUiState(
    treadmillState: TreadmillState,
    settings: PropertyValues?,
    speedSettingLimits: SpeedSettingLimits?,
    isDeviceInfoNeeded: Boolean,
): SettingsUiState = SettingsUiState(
    isLive = !treadmillState.isStale,
    isDeviceInfoNeeded,
    treadmillState.status?.mode,
    treadmillState.status,
    treadmillState.phase,
    treadmillState.propertyValues?.get(Property.HANDRAIL),
    settings?.get(Property.PANEL),
    SpeedSetting(settings?.get(Property.STARTUP_SPEED), speedSettingLimits?.startupSpeed),
    SpeedSetting(settings?.get(Property.MAX_WALKING_SPEED), speedSettingLimits?.maxWalkingSpeed),
    SpeedSetting(settings?.get(Property.MAX_SPEED), speedSettingLimits?.maxSpeed),
    settings?.get(Property.SENSITIVITY),
    treadmillState.status?.let { status -> status.mode == Mode.CHILD_LOCK },
    settings?.get(Property.UNIT_SYSTEM),
)
