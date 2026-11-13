package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.calibrationStartRequest
import dev.bashforgo.walkingpad.lib.frames.calibrationStopRequest
import dev.bashforgo.walkingpad.lib.unchecked.startCalibration
import dev.bashforgo.walkingpad.lib.unchecked.stopCalibration
import dev.bashforgo.walkingpad.lib.unchecked.unchecked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class CalibrationTest {
    @Test
    fun `calibration starts and stops`() = runTest {
        val peripheral = FakePeripheral(backgroundScope.coroutineContext) { emptyList() }

        peripheral.withConnection {
            unchecked.startCalibration()
            unchecked.stopCalibration()
        }

        assertEquals(
            frames(calibrationStartRequest, calibrationStopRequest),
            peripheral.writtenFrames,
        )
    }
}
