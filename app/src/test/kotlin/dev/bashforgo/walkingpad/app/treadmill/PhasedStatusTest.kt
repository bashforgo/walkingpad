@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.speedOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** A phase and the condition it gives with no error. */
data class PhaseCondition(val phase: Phase, val condition: TreadmillCondition)

@RunWith(Parameterized::class)
class PhasedStatusTest(phaseCondition: PhaseCondition) {
    private val phase = phaseCondition.phase
    private val condition = phaseCondition.condition

    /** The phase alone decides it, so the status is the same for every phase. */
    private val status = Status(
        beltState = BeltState.RUNNING,
        speed = speedOf(3.5),
        mode = Mode.MANUAL,
        duration = 12.minutes,
        distance = TreadmillDistance(70u),
        numberOfSteps = 1100u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )

    @Test
    fun `allows what the phase allows with no error`() {
        assertEquals(condition, PhasedStatus(phase, status).condition)
    }

    @Test
    fun `gives the error whatever the phase`() {
        val error = status.copy(errorCode = ErrorCode.LOW_VOLTAGE)

        assertEquals(
            TreadmillCondition.Error(ErrorCode.LOW_VOLTAGE),
            PhasedStatus(phase, error).condition,
        )
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun phaseConditions() = listOf(
            PhaseCondition(Phase.Standby, TreadmillCondition.Standby),
            PhaseCondition(Phase.ChildLocked, TreadmillCondition.ChildLocked),
            PhaseCondition(Phase.Calibrating, TreadmillCondition.Calibrating),
            PhaseCondition(Phase.Ready, TreadmillCondition.Normal),
            PhaseCondition(Phase.Countdown(numberOfSecondsToStart = 3), TreadmillCondition.Normal),
            PhaseCondition(Phase.Running, TreadmillCondition.Normal),
            PhaseCondition(Phase.RampingDown, TreadmillCondition.Normal),
            PhaseCondition(Phase.Stopped, TreadmillCondition.Normal),
            PhaseCondition(Phase.Cooldown, TreadmillCondition.Normal),
            PhaseCondition(Phase.SafetyPinOut, TreadmillCondition.Normal),
            PhaseCondition(Phase.Unknown(BeltState.PAUSED), TreadmillCondition.Normal),
        )
    }
}
