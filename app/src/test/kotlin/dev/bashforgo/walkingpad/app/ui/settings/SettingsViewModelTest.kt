@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.ui.settings

import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.received
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.childLockFrame
import dev.bashforgo.walkingpad.lib.testing.connectReadFrame
import dev.bashforgo.walkingpad.lib.testing.handrailUpFrame
import dev.bashforgo.walkingpad.lib.testing.limitsOf
import dev.bashforgo.walkingpad.lib.testing.maximumSpeedFrame
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.rawValueOf
import dev.bashforgo.walkingpad.lib.testing.readyManualFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.speedSettingLimitsOf
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.statusOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val settings = propertyValuesOf(connectReadFrame)

    /** Live and ready, nothing being written. */
    private val writable = SettingsUiState(
        isLive = true,
        isDeviceInfoNeeded = false,
        phase = Phase.Ready,
    )

    @Test
    fun `writes while live and ready`() {
        assertTrue(writable.canWrite)
    }

    @Test
    fun `writes nothing while stale`() {
        assertFalse(writable.copy(isLive = false).canSetMode)
    }

    @Test
    fun `writes one setting at a time`() {
        assertFalse(writable.copy(isWriting = true).canSetMode)
    }

    @Test
    fun `writes nothing during the cooldown`() {
        assertFalse(writable.copy(phase = Phase.Cooldown).canSetMode)
    }

    @Test
    fun `sets the mode but no setting before the device info`() {
        val settingsUiState = writable.copy(isDeviceInfoNeeded = true)

        assertTrue(settingsUiState.canSetMode)
        assertFalse(settingsUiState.canWrite)
    }

    @Test
    fun `sets no mode with the child lock on`() {
        assertFalse(writable.copy(canTakeMode = false).canSetMode)
    }

    @Test
    fun `asks the status whether it takes a mode`() {
        val treadmillState = liveStateOf(statusOf(childLockFrame))

        assertFalse(settingsUiStateOf(treadmillState).canTakeMode)
    }

    @Test
    fun `sets no child lock the treadmill won't take`() {
        assertFalse(writable.copy(canTakeChildLock = false).canSetChildLock)
    }

    @Test
    fun `takes no child lock write while the belt runs`() {
        val treadmillState = liveStateOf(statusOf(statusFrame))

        assertFalse(settingsUiStateOf(treadmillState).canTakeChildLock)
    }

    @Test
    fun `reads the panel's unit system`() {
        val settingsUiState = settingsUiStateWithUnitSystemCode(1u)

        assertEquals(UnitSystem.IMPERIAL, settingsUiState.unitSystem)
    }

    @Test
    fun `leaves an unknown unit system unset, so either can be written`() {
        assertNull(settingsUiStateWithUnitSystemCode(7u).unitSystem)
    }

    @Test
    fun `offers no auto mode with the handrail up`() {
        val treadmillState = TreadmillState(propertyValues = propertyValuesOf(handrailUpFrame))

        assertFalse(settingsUiStateOf(treadmillState).canSetAuto)
    }

    @Test
    fun `offers auto mode before the handrail is polled`() {
        assertTrue(settingsUiStateOf(TreadmillState()).canSetAuto)
    }

    @Test
    fun `prompts for the device info while live`() {
        assertTrue(writable.copy(isDeviceInfoNeeded = true).isDeviceInfoPromptShown)
    }

    @Test
    fun `prompts for nothing while stale`() {
        val settingsUiState = writable.copy(isLive = false, isDeviceInfoNeeded = true)

        assertFalse(settingsUiState.isDeviceInfoPromptShown)
    }

    @Test
    fun `probes every 2 seconds until the treadmill answers`() = runTest {
        val replies = listOf(Reply.NoReply, Reply.NoReply, Reply.Received(settings))

        val probe = probeSettings(isDeviceInfoKnown = true, readSettingsFrom(replies))

        assertEquals(listOf(true, true, false), probe.toList())
        assertEquals(4000, currentTime)
    }

    @Test
    fun `needs the device info after an answer while it's unknown`() = runTest {
        val replies = listOf(Reply.Received(settings))

        assertEquals(
            listOf(true),
            probeSettings(isDeviceInfoKnown = false, readSettingsFrom(replies)).toList(),
        )
    }

    @Test
    fun `ends the probe on a read not sent`() = runTest {
        val replies = listOf(Reply.NotSent("Not now"))

        assertEquals(
            listOf(false),
            probeSettings(isDeviceInfoKnown = true, readSettingsFrom(replies)).toList(),
        )
    }

    @Test
    fun `ends the probe with nothing when the link drops`() = runTest {
        val replies = listOf(Reply.NoReply, Reply.Disconnected)

        assertEquals(
            listOf(true),
            probeSettings(isDeviceInfoKnown = true, readSettingsFrom(replies)).toList(),
        )
    }

    @Test
    fun `reads the child lock from the mode`() {
        val treadmillState = liveStateOf(statusOf(childLockFrame))

        assertEquals(true, settingsUiStateOf(treadmillState).isChildLockOn)
    }

    @Test
    fun `reads the child lock as off in another mode`() {
        val treadmillState = liveStateOf(statusOf(readyManualFrame))

        assertEquals(false, settingsUiStateOf(treadmillState).isChildLockOn)
    }

    @Test
    fun `knows nothing of the child lock before a status`() {
        assertNull(settingsUiStateOf(TreadmillState()).isChildLockOn)
    }

    @Test
    fun `applies max speed settings only at the next start while the belt runs`() {
        val treadmillState = liveStateOf(statusOf(statusFrame))

        assertFalse(settingsUiStateOf(treadmillState).canApplyMaximumSpeedSettingsNow)
    }

    @Test
    fun `pairs each speed setting with its limits`() {
        val maximumSpeedLimits = limitsOf(speedOf(3.0), speedOf(12.0))
        val speedSettingLimits = speedSettingLimitsOf(
            maximumSpeed = maximumSpeedLimits,
            maximumWalkingSpeed = limitsOf(speedOf(1.0), speedOf(6.0)),
            startupSpeed = limitsOf(speedOf(1.0), speedOf(3.0)),
        )

        val settingsUiState = settingsUiState(
            TreadmillState(),
            propertyValuesOf(maximumSpeedFrame),
            speedSettingLimits,
            isDeviceInfoNeeded = false,
        )

        assertEquals(SpeedSetting(speedOf(12.0), maximumSpeedLimits), settingsUiState.maximumSpeed)
    }

    /** The screen's state from [treadmillState] alone: nothing read, nothing needed. */
    private fun settingsUiStateOf(treadmillState: TreadmillState): SettingsUiState =
        settingsUiState(
            treadmillState,
            settings = null,
            speedSettingLimits = null,
            isDeviceInfoNeeded = false,
        )

    /** The screen's state with the unit system setting read as [code]. */
    private fun settingsUiStateWithUnitSystemCode(code: UInt): SettingsUiState = settingsUiState(
        TreadmillState(),
        propertyValuesOf(Property.UNIT_SYSTEM to rawValueOf(Property.UNIT_SYSTEM, code)),
        speedSettingLimits = null,
        isDeviceInfoNeeded = false,
    )

    /** Each of [replies] in turn, as one settings read each. */
    private fun readSettingsFrom(
        replies: List<Reply<PropertyValues>>,
    ): suspend () -> Reply<PropertyValues> {
        val remainingReplies = replies.iterator()
        return { remainingReplies.next() }
    }

    /** The live state after [status], with the phase it puts the belt in. */
    private fun liveStateOf(status: Status): TreadmillState =
        TreadmillState().received(status, Instant.parse("2026-11-03T08:00:00Z"))
}
