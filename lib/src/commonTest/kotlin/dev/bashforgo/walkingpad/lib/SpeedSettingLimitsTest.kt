package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class SpeedSettingLimitsTest {
    // Captured: minimum speed 0.5 km/h, sport speed 12.0 km/h.
    private val deviceInfo = assertNotNull(parseDeviceInfo(infoReply))

    @Test
    fun followTheTreadmillsSpeedSettings() {
        assertEquals(
            SpeedSettingLimits(
                maxSpeed = Limits(Speed(4.0), Speed(12.0)),
                maxWalkingSpeed = Limits(Speed(4.0), Speed(6.0)),
                startupSpeed = Limits(Speed(0.5), Speed(6.0))
            ),
            speedSettingLimitsOf(deviceInfo, speedSettings(max = "78", maxWalking = "3C"))
        )
    }

    @Test
    fun startupSpeedGoesUpToTheTopSpeedWithoutATopWalkingSpeed() {
        assertEquals(
            Limits(Speed(0.5), Speed(12.0)),
            speedSettingLimitsOf(deviceInfo, speedSettings(max = "78", maxWalking = "00"))
                .startupSpeed
        )
    }

    @Test
    fun failsWithoutTheStartupSpeed() {
        assertFailsWith<IllegalStateException> {
            speedSettingLimitsOf(
                deviceInfo,
                PropertyValues(
                    rawValues(
                        Property.MAX_SPEED to value("78"),
                        Property.MAX_WALKING_SPEED to value("3C")
                    )
                )
            )
        }
    }

    private fun speedSettings(max: String, maxWalking: String) = PropertyValues(
        rawValues(
            Property.MAX_SPEED to value(max),
            Property.MAX_WALKING_SPEED to value(maxWalking),
            Property.STARTUP_SPEED to value("28")
        )
    )
}
