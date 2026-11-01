package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.modeRequest
import dev.bashforgo.walkingpad.lib.frames.propertiesRequest
import dev.bashforgo.walkingpad.lib.frames.propertyWriteRequest
import dev.bashforgo.walkingpad.lib.frames.speedRequest
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

private val speed = speedRequest(Speed(2.0))
private val mode = modeRequest(Mode.MANUAL)
private val unitWrite = propertyWriteRequest(Property.UNIT_SYSTEM, 0u)
private val modeRead = propertiesRequest(setOf(Property.MODE))
private val speedRead = propertiesRequest(setOf(Property.SPEED))

// The test scheduler's clock and runCurrent are experimental test APIs.
@OptIn(ExperimentalCoroutinesApi::class)
class SendQueueTest {
    private val writtenAt = mutableListOf<Long>()

    // Order

    @Test
    fun sendsControlThenSettingsThenReadsEachInTheOrderTheyCame() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection {
            walkingPad.enqueue(statusRequest)
            enqueueAll(walkingPad, modeRead, unitWrite, speed, speedRead, mode)
        }

        assertEquals(
            frames(statusRequest, speed, mode, unitWrite, modeRead, speedRead),
            peripheral.writtenFrames
        )
    }

    @Test
    fun keepsTheOrderTheyCameWithinAPriority() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)
        val reads = Property.entries.take(3).map { property -> propertiesRequest(setOf(property)) }

        walkingPad.withConnection {
            walkingPad.enqueue(statusRequest)
            enqueueAll(walkingPad, *reads.toTypedArray())
        }

        assertEquals(frames(statusRequest, *reads.toTypedArray()), peripheral.writtenFrames)
    }

    @Test
    fun letsControlOvertakeReadsThatCameEarlier() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection {
            walkingPad.enqueue(statusRequest)
            coroutineScope {
                launch { walkingPad.enqueue(modeRead) }
                launch { walkingPad.enqueue(speedRead) }
                delay(100.milliseconds)
                launch { walkingPad.enqueue(speed) }
            }
        }

        assertEquals(frames(statusRequest, speed, modeRead, speedRead), peripheral.writtenFrames)
    }

    // Pacing

    @Test
    fun sendsAtMostOneFramePerThrottleInterval() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection {
            repeat(3) { index -> walkingPad.enqueue(speedRequest(Speed(2.0 + index))) }
        }

        assertEquals(listOf(0L, 200L, 400L), writtenAt)
    }

    @Test
    fun usesTheThrottleIntervalItIsGiven() = runTest {
        val walkingPad = WalkingPad(fakePeripheral(), 500.milliseconds)

        walkingPad.withConnection {
            repeat(3) { index -> walkingPad.enqueue(speedRequest(Speed(2.0 + index))) }
        }

        assertEquals(listOf(0L, 500L, 1000L), writtenAt)
    }

    @Test
    fun sendsAtOnceAfterBeingIdle() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            delay(1000.milliseconds)
            walkingPad.enqueue(mode)
        }

        assertEquals(listOf(0L, 1000L), writtenAt)
    }

    @Test
    fun spendsNoThrottleIntervalOnADroppedRequest() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            val gaveUp = launch { walkingPad.enqueue(statusRequest) }
            runCurrent()
            gaveUp.cancel()
            walkingPad.enqueue(unitWrite)
            walkingPad.enqueue(mode)
        }

        assertEquals(listOf(0L, 200L, 400L), writtenAt)
    }

    // Merging

    @Test
    fun sendsARequestQueuedTwiceOnce() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            List(2) { async { walkingPad.enqueue(statusRequest) } }.awaitAll()
        }

        assertEquals(frames(speed, statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun sendsARequestAgainOnceTheFirstWasWritten() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection {
            walkingPad.enqueue(statusRequest)
            walkingPad.enqueue(statusRequest)
        }

        assertEquals(frames(statusRequest, statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun sendsAMergedRequestWhileOneOfItsCallersStillWaits() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            val gaveUp = launch { walkingPad.enqueue(statusRequest) }
            val waits = async { walkingPad.enqueue(statusRequest) }
            runCurrent()
            gaveUp.cancel()
            waits.await()
        }

        assertEquals(frames(speed, statusRequest), peripheral.writtenFrames)
    }

    // Giving up

    @Test
    fun dropsARequestAllItsCallersGaveUpOn() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            val gaveUp = List(2) { launch { walkingPad.enqueue(statusRequest) } }
            runCurrent()
            gaveUp.forEach(Job::cancel)
            walkingPad.enqueue(mode)
        }

        assertEquals(frames(speed, mode), peripheral.writtenFrames)
    }

    // Failures

    @Test
    fun failsOnlyTheCallersOfAFailedWrite() = runTest {
        val peripheral = fakePeripheral { frame ->
            IllegalStateException("BLE").takeIf { frame.contentEquals(speed.frame) }
        }
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection {
            assertFailsWith<IllegalStateException> { walkingPad.enqueue(speed) }
            walkingPad.enqueue(mode)
        }

        assertEquals(frames(mode), peripheral.writtenFrames)
    }

    @Test
    fun failsWhatIsQueuedOnDisconnect() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            val queued = List(3) { async { runCatching { walkingPad.enqueue(modeRead) } } }
            runCurrent()
            walkingPad.disconnect()
            queued.awaitAll().forEach { result ->
                assertIs<IllegalStateException>(result.exceptionOrNull())
            }
        }
    }

    @Test
    fun failsWhatIsQueuedWhenTheConnectionEndedBeforeSendingStarted() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())
        val endedConnection =
            CoroutineScope(StandardTestDispatcher(testScheduler) + Job()).apply { cancel() }

        transmit(walkingPad, endedConnection)

        assertFailsWith<IllegalStateException> { walkingPad.enqueue(statusRequest) }
    }

    @Test
    fun failsAtOnceWhenNeverConnected() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        assertFailsWith<IllegalStateException> { walkingPad.enqueue(statusRequest) }
    }

    @Test
    fun failsAtOnceAfterDisconnecting() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection { walkingPad.enqueue(speed) }
        runCurrent()

        assertFailsWith<IllegalStateException> { walkingPad.enqueue(statusRequest) }
    }

    @Test
    fun sendsAgainAfterReconnecting() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { walkingPad.enqueue(speed) }
        runCurrent()
        walkingPad.withConnection { walkingPad.enqueue(mode) }

        assertEquals(frames(speed, mode), peripheral.writtenFrames)
    }

    // Concurrency

    @Test
    fun sendsEachOfManyRequestsFromManyThreadsOnce() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral, 1.milliseconds)
        val requests = (0 until 100).map { tenths -> speedRequest(Speed(tenths / 10.0)) }

        walkingPad.withConnection {
            withContext(Dispatchers.Default) {
                requests.map { request -> async { walkingPad.enqueue(request) } }.awaitAll()
            }
        }

        assertEquals(requests.size, peripheral.writes.size)
        assertEquals(frames(*requests.toTypedArray()).toSet(), peripheral.writtenFrames.toSet())
    }

    // Sends no replies; notes the virtual time of each written frame.
    private fun TestScope.fakePeripheral(failure: (ByteArray) -> Throwable? = { null }) =
        FakePeripheral(backgroundScope.coroutineContext, failure = failure) {
            writtenAt += currentTime
            emptyList()
        }

    // Queues all of [requests] at once and waits until they're written.
    private suspend fun enqueueAll(walkingPad: WalkingPad, vararg requests: Request) =
        coroutineScope { requests.forEach { request -> launch { walkingPad.enqueue(request) } } }
}
