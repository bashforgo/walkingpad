package dev.bashforgo.walkingpad.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.treadmill.WorkoutState
import dev.bashforgo.walkingpad.app.ui.DIMMED_ALPHA
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.LabeledSegmentedButton
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewAdvancedSettings
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.legacy.LegacyParameters
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import kotlin.time.Instant

/**
 * The settings few need, from the settings screen: no-load stop, calibration, disassociating, and
 * everything the treadmill reports, polled while shown.
 * [onCalibrationStart] once a calibration starts, as the workout screen stops it.
 */
@Composable
fun AdvancedSettingsScreen(
    onCalibrationStart: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdvancedSettingsViewModel = viewModel(),
) {
    val advancedSettingsUiState by viewModel.uiState.collectAsStateWithLifecycle()
    AdvancedSettingsContent(
        advancedSettingsUiState,
        onNoLoadStopChange = { isNoLoadStopOn ->
            viewModel.setSetting(Property.NO_LOAD_STOP, isNoLoadStopOn) {
                copy(isNoLoadStopOn = isNoLoadStopOn)
            }
        },
        onCalibrate = {
            viewModel.startCalibration()
            onCalibrationStart()
        },
        onDisassociate = viewModel::disassociate,
        modifier = modifier,
    )
}

/** [AdvancedSettingsScreen] without its `ViewModel`, so it previews. */
@Composable
private fun AdvancedSettingsContent(
    advancedSettingsUiState: AdvancedSettingsUiState,
    onNoLoadStopChange: (Boolean) -> Unit,
    onCalibrate: () -> Unit,
    onDisassociate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLive = advancedSettingsUiState.isLive
    val phase = advancedSettingsUiState.phase

    /** As on the settings screen: one write at a time, nothing during the cooldown. */
    val isCooldown = phase == Phase.Cooldown
    val canWrite = isLive && !advancedSettingsUiState.isWriting && !isCooldown
    Column(
        modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .alpha(if (isLive) 1f else DIMMED_ALPHA),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        LabeledSegmentedButton(
            stringResource(R.string.advanced_no_load_stop),
            NO_LOAD_STOP_OPTIONS,
            advancedSettingsUiState.isNoLoadStopOn,
            enabled = { canWrite },
            onSelect = onNoLoadStopChange,
        )
        Labeled(stringResource(R.string.advanced_calibration)) {
            OutlinedButton(
                onClick = onCalibrate,
                Modifier.fillMaxWidth(),
                enabled = isLive && phase in CALIBRATION_PHASES,
            ) {
                Text(stringResource(R.string.advanced_calibrate))
            }
        }
        Labeled(stringResource(R.string.advanced_pairing)) {
            OutlinedButton(onClick = onDisassociate, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.advanced_unpair))
            }
        }
        DumpGroup(
            stringResource(R.string.advanced_workout),
            workoutStateLines(advancedSettingsUiState.workoutState),
        )
        val dump = advancedSettingsUiState.dump
        DumpGroup(
            stringResource(R.string.advanced_device_info),
            deviceInfoLines(dump?.deviceInfo),
        )
        DumpGroup(
            stringResource(R.string.advanced_properties),
            propertyLines(dump?.propertyValues),
        )
        DumpGroup(
            stringResource(R.string.advanced_legacy_parameters),
            legacyParameterLines(dump?.legacyParameters),
        )
    }
}

/** Where a calibration is known to start: the belt still, no child lock. */
private val CALIBRATION_PHASES: Set<Phase> = setOf(Phase.Ready, Phase.Standby)

private val NO_LOAD_STOP_OPTIONS: Map<Boolean, Int> =
    mapOf(false to R.string.advanced_no_load_stop_off, true to R.string.advanced_no_load_stop_on)

/** One value per line, raw: its name in the code and its decoded value, a dash if not reported. */
@Composable
private fun DumpGroup(label: String, lines: List<Pair<String, Any?>>) {
    Labeled(label) {
        lines.forEach { (name, value) ->
            Row {
                Text(name, Modifier.weight(1f), fontFamily = FontFamily.Monospace)
                /**
                 * Times to the second: the treadmill's are whole seconds, the phone's finer than
                 * anyone reads.
                 */
                val text = when (value) {
                    null -> MISSING
                    is Instant -> Instant.fromEpochSeconds(value.epochSeconds).toString()
                    else -> value.toString()
                }
                Text(text, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

private const val MISSING = "–"

/** The same lines in every state, so none jumps: what a state lacks shows as missing. */
private fun workoutStateLines(workoutState: WorkoutState): List<Pair<String, Any?>> {
    val idleRecordId = when (workoutState) {
        is WorkoutState.None -> workoutState.idleRecordId
        is WorkoutState.Confirmed -> workoutState.idleRecordId
        is WorkoutState.Unconfirmed -> null
    }
    val unconfirmed = workoutState as? WorkoutState.Unconfirmed
    return listOf(
        "state" to workoutState::class.simpleName,
        "idleRecordId" to idleRecordId,
        "numberOfPropertyPolls" to unconfirmed?.numberOfPropertyPolls,
    ) + workoutLines("", workoutState.workout) + workoutLines("latest.", unconfirmed?.latest)
}

private fun workoutLines(prefix: String, workout: Workout?): List<Pair<String, Any?>> = listOf(
    "${prefix}startedAt" to workout?.startedAt,
    "${prefix}recordId" to workout?.recordId,
    "${prefix}duration" to workout?.duration,
    "${prefix}distance" to workout?.distance,
    "${prefix}numberOfSteps" to workout?.numberOfSteps,
    "${prefix}calories" to workout?.calories,
    "${prefix}lastCountedAt" to workout?.lastCountedAt,
)

private fun deviceInfoLines(deviceInfo: DeviceInfo?): List<Pair<String, Any?>> = listOf(
    "model" to deviceInfo?.model,
    "sportSpeed" to deviceInfo?.sportSpeed,
    "minimumSpeed" to deviceInfo?.minimumSpeed,
    "firmwareVersion" to deviceInfo?.firmwareVersion,
    "protocolVersion" to deviceInfo?.protocolVersion,
)

private fun propertyLines(propertyValues: PropertyValues?): List<Pair<String, Any?>> =
    Property.entries.map { property -> property.name to propertyValues?.get(property) }

private fun legacyParameterLines(legacyParameters: LegacyParameters?): List<Pair<String, Any?>> =
    listOf(
        "maxSpeed" to legacyParameters?.maxSpeed,
        "startupSpeed" to legacyParameters?.startupSpeed,
        "startupType" to legacyParameters?.startupType,
        "sensitivity" to legacyParameters?.sensitivity,
        "panel" to legacyParameters?.panel,
        "childLock" to legacyParameters?.isChildLockOn,
        "unitSystem" to legacyParameters?.unitSystem,
        "maxWalkingSpeed" to legacyParameters?.maxWalkingSpeed,
    )

@Composable
private fun AdvancedSettingsContentPreview(advancedSettingsUiState: AdvancedSettingsUiState) =
    Theme {
        Surface {
            AdvancedSettingsContent(
                advancedSettingsUiState,
                onNoLoadStopChange = {},
                onCalibrate = {},
                onDisassociate = {},
            )
        }
    }

@PreviewLightDark
@Composable
private fun AdvancedSettingsPreview() = AdvancedSettingsContentPreview(previewAdvancedSettings)

@PreviewLightDark
@Composable
private fun LinkDownPreview() = AdvancedSettingsContentPreview(
    previewAdvancedSettings.copy(isLive = false),
)
