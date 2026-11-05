@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.limitsOf
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.walkingVoltage
import kotlin.time.Duration.Companion.minutes

// Made-up values for the previews, so they may use the test-only builders.

internal val previewStatus = Status(
    beltState = BeltState.RUNNING,
    speed = Speed(3.5),
    mode = Mode.MANUAL,
    time = 23.minutes,
    distance = Distance(1340u),
    numberOfSteps = 2051u,
    errorCode = ErrorCode.NONE,
    remoteKey = RemoteKey.NONE,
)

internal val previewAwake = TreadmillView.Awake(
    previewStatus,
    calories = Energy(84.5),
    startStopButtonState = StartStopButtonState.Stop,
    canChangeSpeed = true,
    selectedSpeed = null,
    unitSystem = UnitSystem.METRIC,
)

internal val previewSettings = SettingsUiState(
    LinkState.Up,
    isLive = true,
    isDeviceInfoNeeded = false,
    mode = Mode.AUTO,
    phase = Phase.Ready,
    handrail = Handrail.DOWN,
    panel = setOf(PanelReadout.TIME, PanelReadout.DISTANCE, PanelReadout.SPEED),
    startupSpeed = SpeedSetting(Speed(4.0), limitsOf(Speed(0.5), Speed(6.0))),
    maxWalkingSpeed = SpeedSetting(Speed(6.0), limitsOf(Speed(4.0), Speed(6.0))),
    maxSpeed = SpeedSetting(Speed(12.0), limitsOf(Speed(4.0), Speed(12.0))),
    sensitivity = Sensitivity.MEDIUM,
    childLock = false,
    unitSystem = UnitSystem.METRIC,
)

internal val previewAdvancedSettings = AdvancedSettingsUiState(
    LinkState.Up,
    isLive = true,
    phase = Phase.Ready,
    noLoadStop = true,
    dump = TreadmillDump(
        deviceInfo = null,
        propertyValues = propertyValuesOf(Property.VOLTAGE to walkingVoltage),
        legacyParameters = null,
    ),
)
