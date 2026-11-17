package dev.bashforgo.walkingpad.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.generic.OptimisticUpdate
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.extensions.canApplyMaximumSpeedSettings
import dev.bashforgo.walkingpad.app.treadmill.powerOn
import dev.bashforgo.walkingpad.app.treadmill.readSettings
import dev.bashforgo.walkingpad.app.treadmill.setChildLock
import dev.bashforgo.walkingpad.app.treadmill.setMode
import dev.bashforgo.walkingpad.app.treadmill.setSetting
import dev.bashforgo.walkingpad.app.treadmill.settings
import dev.bashforgo.walkingpad.app.treadmill.speedSettingLimits
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.WritableProperty
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits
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
 * The settings screen: the [mode] and the [phase], what the latest status and handrail let be
 * written, and the settings read on opening, each null until read. [isLive] while the state isn't
 * stale; [isDeviceInfoNeeded] while the read gets no reply, or the device info
 * for the speed limits is missing. [isWriting] from a change until the treadmill's echo (or the
 * read without one), while the changed value shows as an optimistic update.
 */
data class SettingsUiState(
    val isLive: Boolean,
    val isDeviceInfoNeeded: Boolean,
    val mode: Mode? = null,
    val phase: Phase? = null,
    /** Whether the treadmill acts on a mode write: not in child lock; true before a status. */
    val canTakeMode: Boolean = true,
    /** Whether the treadmill acts on a child lock write: not while the belt runs. */
    val canTakeChildLock: Boolean = true,
    /** Whether a max speed setting written now applies immediately: not while the belt runs. */
    val canApplyMaximumSpeedSettings: Boolean = true,
    /** Whether auto mode can be chosen: the treadmill refuses it with the handrail up. */
    val canSetAuto: Boolean = true,
    val panel: Set<PanelReadout>? = null,
    val startupSpeed: SpeedSetting = SpeedSetting(),
    val maximumWalkingSpeed: SpeedSetting = SpeedSetting(),
    val maximumSpeed: SpeedSetting = SpeedSetting(),
    val sensitivity: Sensitivity? = null,
    val isChildLockOn: Boolean? = null,
    /** The unit system setting; null until read, and for an unknown one, so either is writable. */
    val unitSystem: UnitSystem? = null,
    val isWriting: Boolean = false,
) {
    /** Whether the settings can be written: they wait for the device info. */
    val canWrite: Boolean get() = canWriteSettings(isLive, isWriting, phase) && !isDeviceInfoNeeded

    /**
     * Whether the mode takes a press, its Power on segment in standby too: not in child lock. It
     * doesn't wait for the device info, it's a control request.
     */
    val canSetMode: Boolean get() = canWriteSettings(isLive, isWriting, phase) && canTakeMode

    /** Whether the child lock can be written: not while the belt runs. */
    val canSetChildLock: Boolean get() = canWrite && canTakeChildLock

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

    fun setStartupSpeed(speed: TreadmillSpeed) =
        writeSetting(optimisticUpdate, Property.STARTUP_SPEED, speed) {
            copy(startupSpeed = startupSpeed.copy(speed = speed))
        }

    fun setMaximumWalkingSpeed(speed: TreadmillSpeed) =
        writeSetting(optimisticUpdate, Property.MAXIMUM_WALKING_SPEED, speed) {
            copy(maximumWalkingSpeed = maximumWalkingSpeed.copy(speed = speed))
        }

    fun setMaximumSpeed(speed: TreadmillSpeed) =
        writeSetting(optimisticUpdate, Property.MAXIMUM_SPEED, speed) {
            copy(maximumSpeed = maximumSpeed.copy(speed = speed))
        }

    fun setSensitivity(sensitivity: Sensitivity) =
        writeSetting(optimisticUpdate, Property.SENSITIVITY, sensitivity) {
            copy(sensitivity = sensitivity)
        }

    fun setPanel(panel: Set<PanelReadout>) =
        writeSetting(optimisticUpdate, Property.PANEL, panel) { copy(panel = panel) }

    fun setUnitSystem(unitSystem: UnitSystem) =
        writeSetting(optimisticUpdate, Property.UNIT_SYSTEM, unitSystem.toTreadmillUnitSystem()) {
            copy(unitSystem = unitSystem)
        }

    fun setChildLock(isChildLockOn: Boolean) =
        optimisticUpdate.write({ copy(isChildLockOn = isChildLockOn) }) {
            Treadmill.setChildLock(isChildLockOn)
        }

    /** Sends the device info request immediately; this ends a stopped workout. */
    fun requestDeviceInfoImmediately() = Treadmill.requestDeviceInfoImmediately()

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
 * Whether the device info is needed, after each [readSettings]: a read that gets no reply needs
 * it, and is tried again. A read that gets a reply, or isn't sent, needs it only while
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

/**
 * From [treadmillState]'s status and handrail and the [settings] with their
 * [speedSettingLimits]: what the status lets be written is asked of it here, true before one.
 */
internal fun settingsUiState(
    treadmillState: TreadmillState,
    settings: PropertyValues?,
    speedSettingLimits: SpeedSettingLimits?,
    isDeviceInfoNeeded: Boolean,
): SettingsUiState {
    val status = treadmillState.status
    val handrail = treadmillState.propertyValues?.get(Property.HANDRAIL)
    return SettingsUiState(
        isLive = !treadmillState.isStale,
        isDeviceInfoNeeded = isDeviceInfoNeeded,
        mode = status?.mode,
        phase = treadmillState.phase,
        canTakeMode = status?.canSetMode(Mode.MANUAL) ?: true,
        canTakeChildLock = status?.canSetChildLock ?: true,
        canApplyMaximumSpeedSettings = status?.canApplyMaximumSpeedSettings ?: true,
        canSetAuto = handrail?.canSetMode(Mode.AUTO) ?: true,
        panel = settings?.get(Property.PANEL),
        startupSpeed = SpeedSetting(
            settings?.get(Property.STARTUP_SPEED),
            speedSettingLimits?.startupSpeed,
        ),
        maximumWalkingSpeed = SpeedSetting(
            settings?.get(Property.MAXIMUM_WALKING_SPEED),
            speedSettingLimits?.maximumWalkingSpeed,
        ),
        maximumSpeed = SpeedSetting(
            settings?.get(Property.MAXIMUM_SPEED),
            speedSettingLimits?.maximumSpeed,
        ),
        sensitivity = settings?.get(Property.SENSITIVITY),
        isChildLockOn = status?.let { latest -> latest.mode == Mode.CHILD_LOCK },
        unitSystem = settings?.get(Property.UNIT_SYSTEM)
            ?.takeUnless { unitSystem -> unitSystem == TreadmillUnitSystem.UNKNOWN }
            ?.let(UnitSystem::fromTreadmillUnitSystem),
    )
}

/** Sets [property] to [value] through [optimisticUpdate], shown with [update] until its echo. */
private fun <T> writeSetting(
    optimisticUpdate: OptimisticUpdate<SettingsUiState>,
    property: WritableProperty<T>,
    value: T,
    update: SettingsUiState.() -> SettingsUiState,
) = optimisticUpdate.write(update) { Treadmill.setSetting(property, value) }
