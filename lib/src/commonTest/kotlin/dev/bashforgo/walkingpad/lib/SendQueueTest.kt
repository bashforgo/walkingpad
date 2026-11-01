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
import kotlin.time.Duration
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
        val (peripheral, walkingPad) = treadmill()

        walkingPad.withConnection {
            walkingPad.enqueue(statusRequest)
            enqueueAll(walkingPad, modeRead, unitWrite, speed, speedRead, mode)
        }

        assertEquals(
            frames(statusRequest, speed, mode, unitWrite, modeRead, speedRead),
            peripheral.frames()
        )
    }

    @Test
    fun keepsTheOrderTheyCameWithinAPriority() = runTest {
        val (peripheral, walkingPad) = treadmill()
        val reads = Property.entries.take(3).map { propertiesRequest(setOf(it)) }

        walkingPad.withConnection {
            walkingPad.enqueue(statusRequest)
            enqueueAll(walkingPad, *reads.toTypedArray())
        }

        assertEquals(frames(statusRequest, *reads.toTypedArray()), peripheral.frames())
    }

    @Test
    fun letsControlOvertakeReadsThatCameEarlier() = runTest {
        val (peripheral, walkingPad) = treadmill()

        walkingPad.withConnection {
            walkingPad.enqueue(statusRequest)
            coroutineScope {
                launch { walkingPad.enqueue(modeRead) }
                launch { walkingPad.enqueue(speedRead) }
                delay(100.milliseconds)
                launch { walkingPad.enqueue(speed) }
            }
        }

        assertEquals(frames(statusRequest, speed, modeRead, speedRead), peripheral.frames())
    }

    // Pacing

    @Test
    fun sendsAtMostOneFramePerThrottleInterval() = runTest {
        val (_, walkingPad) = treadmill()

        walkingPad.withConnection {
            repeat(3) { walkingPad.enqueue(speedRequest(Speed(2.0 + it))) }
        }

        assertEquals(listOf(0L, 200L, 400L), writtenAt)
    }

    @Test
    fun usesTheThrottleIntervalItIsGiven() = runTest {
        val (_, walkingPad) = treadmill(throttleInterval = 500.milliseconds)

        walkingPad.withConnection {
            repeat(3) { walkingPad.enqueue(speedRequest(Speed(2.0 + it))) }
        }

        assertEquals(listOf(0L, 500L, 1000L), writtenAt)
    }

    @Test
    fun sendsAtOnceAfterBeingIdle() = runTest {
        val (_, walkingPad) = treadmill()

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            delay(1000.milliseconds)
            walkingPad.enqueue(mode)
        }

        assertEquals(listOf(0L, 1000L), writtenAt)
    }

    @Test
    fun spendsNoThrottleIntervalOnADroppedRequest() = runTest {
        val (_, walkingPad) = treadmill()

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
        val (peripheral, walkingPad) = treadmill()

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            List(2) { async { walkingPad.enqueue(statusRequest) } }.awaitAll()
        }

        assertEquals(frames(speed, statusRequest), peripheral.frames())
    }

    @Test
    fun sendsARequestAgainOnceTheFirstWasWritten() = runTest {
        val (peripheral, walkingPad) = treadmill()

        walkingPad.withConnection {
            walkingPad.enqueue(statusRequest)
            walkingPad.enqueue(statusRequest)
        }

        assertEquals(frames(statusRequest, statusRequest), peripheral.frames())
    }

    @Test
    fun sendsAMergedRequestWhileOneOfItsCallersStillWaits() = runTest {
        val (peripheral, walkingPad) = treadmill()

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            val gaveUp = launch { walkingPad.enqueue(statusRequest) }
            val waits = async { walkingPad.enqueue(statusRequest) }
            runCurrent()
            gaveUp.cancel()
            waits.await()
        }

        assertEquals(frames(speed, statusRequest), peripheral.frames())
    }

    // Giving up

    @Test
    fun dropsARequestAllItsCallersGaveUpOn() = runTest {
        val (peripheral, walkingPad) = treadmill()

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            val gaveUp = List(2) { launch { walkingPad.enqueue(statusRequest) } }
            runCurrent()
            gaveUp.forEach(Job::cancel)
            walkingPad.enqueue(mode)
        }

        assertEquals(frames(speed, mode), peripheral.frames())
    }

    // Failures

    @Test
    fun failsOnlyTheCallersOfAFailedWrite() = runTest {
        val (peripheral, walkingPad) = treadmill(
            failure = { frame ->
                IllegalStateException("BLE").takeIf { frame.contentEquals(speed.frame) }
            }
        )

        walkingPad.withConnection {
            assertFailsWith<IllegalStateException> { walkingPad.enqueue(speed) }
            walkingPad.enqueue(mode)
        }

        assertEquals(frames(mode), peripheral.frames())
    }

    @Test
    fun failsWhatIsQueuedOnDisconnect() = runTest {
        val (_, walkingPad) = treadmill()

        walkingPad.withConnection {
            walkingPad.enqueue(speed)
            val queued = List(3) { async { runCatching { walkingPad.enqueue(modeRead) } } }
            runCurrent()
            walkingPad.disconnect()
            queued.awaitAll().forEach { assertIs<IllegalStateException>(it.exceptionOrNull()) }
        }
    }

    @Test
    fun failsWhatIsQueuedWhenTheConnectionEndedBeforeSendingStarted() = runTest {
        val (_, walkingPad) = treadmill()
        val endedConnection =
            CoroutineScope(StandardTestDispatcher(testScheduler) + Job()).apply { cancel() }

        transmit(walkingPad, endedConnection)

        assertFailsWith<IllegalStateException> { walkingPad.enqueue(statusRequest) }
    }

    @Test
    fun failsAtOnceWhenNeverConnected() = runTest {
        val (_, walkingPad) = treadmill()

        assertFailsWith<IllegalStateException> { walkingPad.enqueue(statusRequest) }
    }

    @Test
    fun failsAtOnceAfterDisconnecting() = runTest {
        val (_, walkingPad) = treadmill()

        walkingPad.withConnection { walkingPad.enqueue(speed) }
        runCurrent()

        assertFailsWith<IllegalStateException> { walkingPad.enqueue(statusRequest) }
    }

    @Test
    fun sendsAgainAfterReconnecting() = runTest {
        val (peripheral, walkingPad) = treadmill()

        walkingPad.withConnection { walkingPad.enqueue(speed) }
        runCurrent()
        walkingPad.withConnection { walkingPad.enqueue(mode) }

        assertEquals(frames(speed, mode), peripheral.frames())
    }

    // Concurrency

    @Test
    fun sendsEachOfManyRequestsFromManyThreadsOnce() = runTest {
        val (peripheral, walkingPad) = treadmill(throttleInterval = 1.milliseconds)
        val requests = (0 until 100).map { speedRequest(Speed(it / 10.0)) }

        walkingPad.withConnection {
            withContext(Dispatchers.Default) {
                requests.map { async { walkingPad.enqueue(it) } }.awaitAll()
            }
        }

        assertEquals(requests.size, peripheral.writes.size)
        assertEquals(frames(*requests.toTypedArray()).toSet(), peripheral.frames().toSet())
    }

    // Settings

    @Test
    fun refusesAThrottleIntervalThatIsNotPositive() = runTest {
        assertFailsWith<IllegalArgumentException> { treadmill(throttleInterval = Duration.ZERO) }
    }

    @Test
    fun pollsEveryOneAndAHalfThrottleIntervalsByDefault() = runTest {
        val (_, walkingPad) = treadmill(throttleInterval = 500.milliseconds)

        assertEquals(750.milliseconds, walkingPad.defaultStatusPollInterval)
    }

    @Test
    fun refusesToPollMoreOftenThanTheThrottleAllows() = runTest {
        val (_, walkingPad) = treadmill()

        assertFailsWith<IllegalArgumentException> { walkingPad.status(100.milliseconds) }
    }

    // Answers nothing; notes the virtual time of each written frame.
    private fun TestScope.treadmill(
        throttleInterval: Duration = WalkingPad.DEFAULT_THROTTLE_INTERVAL,
        failure: (ByteArray) -> Throwable? = { null }
    ): Pair<FakePeripheral, WalkingPad> {
        val peripheral = FakePeripheral(backgroundScope.coroutineContext, failure = failure) {
            writtenAt += currentTime
            emptyList()
        }
        return peripheral to WalkingPad(peripheral, throttleInterval)
    }

    // Queues all of [requests] at once and waits until they're written.
    private suspend fun enqueueAll(walkingPad: WalkingPad, vararg requests: Request) =
        coroutineScope { requests.forEach { launch { walkingPad.enqueue(it) } } }

    private fun FakePeripheral.frames() = writes.map(ByteArray::asList)

    private fun frames(vararg requests: Request) = requests.map { it.frame.asList() }
}
