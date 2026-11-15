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
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.model.UnitSystem as TreadmillUnitSystem
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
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
    val unitSystem: TreadmillUnitSystem? = null,
    val isWriting: Boolean = false,
) {
    /** Whether the settings can be written: they wait for the device info. */
    val canWrite: Boolean get() = canWriteSettings(isLive, isWriting, phase) && !isDeviceInfoNeeded

    /**
     * Whether the mode takes a press, its Power on segment in standby too: not in child lock. It
     * doesn't wait for the device info, it's a control request.
     */
    val canSetMode: Boolean
        get() {
            val canStatusTakeMode = status?.canSetMode(Mode.MANUAL) ?: true
            return canWriteSettings(isLive, isWriting, phase) && canStatusTakeMode
        }

    /** Whether auto mode can be chosen: the treadmill refuses it with the handrail up. */
    val canSetAuto: Boolean get() = handrail?.canSetMode(Mode.AUTO) ?: true

    /** Whether the child lock can be written: not while the belt runs. */
    val canSetChildLock: Boolean get() = canWrite && status?.canSetChildLock ?: true

    /** Whether the device info prompt shows: only while live, as a request needs the link. */
    val isDeviceInfoPromptShown: Boolean get() = isLive && isDeviceInfoNeeded
}

/** A speed setting and the speeds it can be set to, each null until read. */
data class SpeedSetting(val speed: TreadmillSpeed? = null, val limits: Limits? = null)

class SettingsViewModel : ViewModel() {
    private val isDeviceInfoNeeded = MutableStateFlow(false)

    private val optimisticUpdate = OptimisticUpdate<SettingsUiState>(viewModelScope) {
        copy(isWriting = true)
    }

    val uiState: StateFlow<SettingsUiState> =
        optimisticUpdate.over(
            combine(
                Treadmill.state,
                Treadmill.settings,
                Treadmill.speedSettingLimits,
                isDeviceInfoNeeded,
                ::settingsUiState,
            ),
        ).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            SettingsUiState(isLive = false, isDeviceInfoNeeded = false),
        )

    init {
        viewModelScope.launch { readSettings() }
    }

    fun setMode(mode: Mode) =
        optimisticUpdate.write({ copy(mode = mode) }) { Treadmill.setMode(mode) }

    /** Powers the treadmill on from standby, into manual mode. */
    fun powerOn() = optimisticUpdate.write({ copy(mode = Mode.MANUAL) }) { Treadmill.powerOn() }

    /** Sets [property] to [value], shown with [update] until the treadmill's echo. */
    fun <T> setSetting(
        property: WritableProperty<T>,
        value: T,
        update: SettingsUiState.() -> SettingsUiState,
    ) = optimisticUpdate.write(update) { Treadmill.setSetting(property, value) }

    fun setChildLock(isChildLockOn: Boolean) =
        optimisticUpdate.write({ copy(isChildLockOn = isChildLockOn) }) {
            Treadmill.setChildLock(isChildLockOn)
        }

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
            if (probe.isLive) {
                isDeviceInfoNeeded.emitAll(
                    probeSettings(probe.isDeviceInfoKnown, Treadmill::readSettings),
                )
            }
        }
    }
}

private data class SettingsProbe(val isLive: Boolean, val isDeviceInfoKnown: Boolean)

/**
 * Whether the device info is needed, after each [readSettings]: a read the treadmill doesn't
 * answer needs it, and is tried again. A read answered, or not sent, needs it only while
 * [isDeviceInfoKnown] is false, and ends the probe; so does the link dropping, with nothing.
 */
internal fun probeSettings(
    isDeviceInfoKnown: Boolean,
    readSettings: suspend () -> Reply<PropertyValues>,
): Flow<Boolean> = flow {
    while (true) {
        when (readSettings()) {
            is Reply.Received, is Reply.NotSent -> {
                emit(!isDeviceInfoKnown)
                return@flow
            }

            Reply.NoReply -> emit(true)

            Reply.Disconnected -> return@flow
        }
        delay(PROBE_INTERVAL)
    }
}

private val PROBE_INTERVAL = 2.seconds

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
