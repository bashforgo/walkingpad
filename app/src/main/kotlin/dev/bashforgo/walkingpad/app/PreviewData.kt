package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

// Made-up values for the previews.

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
    voltage = 228u,
    electricCurrent = 31u,
    recordId = Instant.parse("2026-11-03T08:12:40Z"),
    startStopButtonState = StartStopButtonState.Stop,
    canChangeSpeed = true,
    selectedSpeed = null,
)
