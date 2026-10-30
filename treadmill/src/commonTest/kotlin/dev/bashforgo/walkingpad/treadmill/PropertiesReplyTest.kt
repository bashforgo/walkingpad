package dev.bashforgo.walkingpad.treadmill

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource

private val REPLY_TIMEOUT = 3.seconds
private val QUIET_TIME = 1.seconds
private val FRAME_GAP = 200.milliseconds

// Virtual time can only be read through experimental test APIs.
@OptIn(ExperimentalCoroutinesApi::class)
class PropertiesReplyTest {
    private val handrail = Property.HANDRAIL to value(0x00)
    private val maxSpeed = Property.MAX_SPEED to value(0x78)
    private val initial = Property.INITIAL to value(0x04)
    private val mode = Property.MODE to value(0x01)
    private val requested = setOf(Property.HANDRAIL, Property.MAX_SPEED, Property.INITIAL)

    @Test
    fun mergesAReplySplitOverFrames() = runTest {
        assertEquals(
            rawValues(handrail, maxSpeed, initial),
            reply(rawValues(handrail, mode), rawValues(maxSpeed), rawValues(initial))
        )
    }

    @Test
    fun endsAsSoonAsAllAreIn() = runTest {
        assertEquals(
            FRAME_GAP,
            testTimeSource.measureTime {
                reply(rawValues(handrail, maxSpeed, initial))
            }
        )
    }

    @Test
    fun endsAfterTheQuietTimeWithoutTheMissingOnes() = runTest {
        assertEquals(
            FRAME_GAP + QUIET_TIME,
            testTimeSource.measureTime {
                assertEquals(rawValues(handrail, maxSpeed), reply(rawValues(handrail, maxSpeed)))
            }
        )
    }

    @Test
    fun isEmptyWhenTheReplyHoldsNoneOfThem() = runTest {
        assertEquals(
            FRAME_GAP + QUIET_TIME,
            testTimeSource.measureTime {
                assertEquals(rawValues(), reply(rawValues(mode)))
            }
        )
    }

    @Test
    fun isNullWhenNoFrameComes() = runTest {
        assertEquals(REPLY_TIMEOUT, testTimeSource.measureTime { assertNull(reply()) })
    }

    // Frames FRAME_GAP apart, then silence, as the treadmill's notifications never end.
    private suspend fun reply(vararg frames: Map<Property<*>, List<Byte>>) = flow {
        frames.forEach {
            delay(FRAME_GAP)
            emit(it)
        }
        awaitCancellation()
    }.propertiesReply(requested, REPLY_TIMEOUT, QUIET_TIME)

    private fun value(byte: Int) = listOf(byte.toByte())

    private fun rawValues(vararg values: Pair<Property<*>, List<Byte>>) = mapOf(*values)
}
