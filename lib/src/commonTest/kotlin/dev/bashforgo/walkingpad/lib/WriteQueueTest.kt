package dev.bashforgo.walkingpad.lib

import com.juul.kable.NotConnectedException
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
import kotlinx.coroutines.flow.MutableStateFlow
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
class WriteQueueTest {
    private val writtenAt = mutableListOf<Long>()

    // Order

    @Test
    fun sendsControlThenSettingsThenReadsEachInTheOrderTheyCame() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(statusRequest)
            enqueueAll(connection, modeRead, unitWrite, speed, speedRead, mode)
        }

        assertEquals(
            frames(statusRequest, speed, mode, unitWrite, modeRead, speedRead),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun keepsTheOrderTheyCameWithinAPriority() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)
        val reads = Property.entries.take(3).map { property -> propertiesRequest(setOf(property)) }

        walkingPad.withConnection { connection ->
            connection.enqueue(statusRequest)
            enqueueAll(connection, *reads.toTypedArray())
        }

        assertEquals(frames(statusRequest, *reads.toTypedArray()), peripheral.writtenFrames)
    }

    @Test
    fun letsControlOvertakeReadsThatCameEarlier() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(statusRequest)
            coroutineScope {
                launch { connection.enqueue(modeRead) }
                launch { connection.enqueue(speedRead) }
                delay(100.milliseconds)
                launch { connection.enqueue(speed) }
            }
        }

        assertEquals(frames(statusRequest, speed, modeRead, speedRead), peripheral.writtenFrames)
    }

    // Pacing

    @Test
    fun sendsAtMostOneFramePerThrottleInterval() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection { connection ->
            repeat(3) { index -> connection.enqueue(speedRequest(Speed(2.0 + index))) }
        }

        assertEquals(listOf(0L, 200L, 400L), writtenAt)
    }

    @Test
    fun usesTheThrottleIntervalItIsGiven() = runTest {
        val walkingPad = WalkingPad(fakePeripheral(), 500.milliseconds)

        walkingPad.withConnection { connection ->
            repeat(3) { index -> connection.enqueue(speedRequest(Speed(2.0 + index))) }
        }

        assertEquals(listOf(0L, 500L, 1000L), writtenAt)
    }

    @Test
    fun sendsAtOnceAfterBeingIdle() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection { connection ->
            connection.enqueue(speed)
            delay(1000.milliseconds)
            connection.enqueue(mode)
        }

        assertEquals(listOf(0L, 1000L), writtenAt)
    }

    @Test
    fun spendsNoThrottleIntervalOnADroppedRequest() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection { connection ->
            connection.enqueue(speed)
            val gaveUp = launch { connection.enqueue(statusRequest) }
            runCurrent()
            gaveUp.cancel()
            connection.enqueue(unitWrite)
            connection.enqueue(mode)
        }

        assertEquals(listOf(0L, 200L, 400L), writtenAt)
    }

    // Merging

    @Test
    fun sendsARequestQueuedTwiceOnce() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(speed)
            List(2) { async { connection.enqueue(statusRequest) } }.awaitAll()
        }

        assertEquals(frames(speed, statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun sendsARequestAgainOnceTheFirstWasWritten() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(statusRequest)
            connection.enqueue(statusRequest)
        }

        assertEquals(frames(statusRequest, statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun sendsAMergedRequestWhileOneOfItsCallersStillWaits() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(speed)
            val gaveUp = launch { connection.enqueue(statusRequest) }
            val waits = async { connection.enqueue(statusRequest) }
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

        walkingPad.withConnection { connection ->
            connection.enqueue(speed)
            val gaveUp = List(2) { launch { connection.enqueue(statusRequest) } }
            runCurrent()
            gaveUp.forEach(Job::cancel)
            connection.enqueue(mode)
        }

        assertEquals(frames(speed, mode), peripheral.writtenFrames)
    }

    // Failures

    @Test
    fun repliesNoReplyOnlyToTheCallersOfAFailedWrite() = runTest {
        val peripheral = fakePeripheral { frame ->
            IllegalStateException("BLE").takeIf { frame.contentEquals(speed.frame) }
        }
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            assertEquals(Reply.NoReply, connection.enqueue(speed))
            assertEquals(Reply.Received(Unit), connection.enqueue(mode))
        }

        assertEquals(frames(mode), peripheral.writtenFrames)
    }

    @Test
    fun repliesDisconnectedToWhatIsQueuedOnDisconnect() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection { connection ->
            connection.enqueue(speed)
            val queued = List(3) { async { connection.enqueue(modeRead) } }
            runCurrent()
            walkingPad.disconnect()
            assertEquals(List(3) { Reply.Disconnected }, queued.awaitAll())
        }
    }

    @Test
    fun repliesDisconnectedWhenTheConnectionEndedBeforeSendingStarted() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())
        val endedConnectionScope =
            CoroutineScope(StandardTestDispatcher(testScheduler) + Job()).apply { cancel() }

        val transmitter = transmitter(walkingPad, endedConnectionScope, MutableStateFlow(false))

        assertEquals(Reply.Disconnected, transmitter.enqueue(statusRequest))
    }

    @Test
    fun awaitsAReplyFromBeforeTheWrite() = runTest {
        lateinit var connection: Connection
        val awaitingReplyDuringWrites = mutableListOf<Boolean>()
        val peripheral = FakePeripheral(
            backgroundScope.coroutineContext,
            failure = {
                awaitingReplyDuringWrites += connection.awaitingReply.value
                null
            },
        ) { listOf(statusReply) }

        WalkingPad(peripheral).withConnection { connected ->
            connection = connected
            connected.status()
        }

        assertEquals(listOf(true), awaitingReplyDuringWrites)
    }

    @Test
    fun repliesDisconnectedAtOnceOnAnEndedConnection() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        val ended = walkingPad.withConnection { connection ->
            connection.enqueue(speed)
            connection
        }
        runCurrent()

        assertEquals(Reply.Disconnected, ended.enqueue(statusRequest))
    }

    @Test
    fun sendsOnTheNextConnectionNothingQueuedOnAnEndedOne() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        val ended = walkingPad.withConnection { connection ->
            connection.enqueue(speed)
            connection
        }
        runCurrent()
        walkingPad.withConnection { connection ->
            ended.enqueue(unitWrite)
            connection.enqueue(mode)
        }

        assertEquals(frames(speed, mode), peripheral.writtenFrames)
    }

    @Test
    fun repliesDisconnectedWhenTheLinkDropsDuringAWrite() = runTest {
        val peripheral = fakePeripheral { frame ->
            NotConnectedException().takeIf { frame.contentEquals(speed.frame) }
        }

        peripheral.withConnection {
            assertEquals(Reply.Disconnected, enqueue(speed))
        }
    }

    // Concurrency

    @Test
    fun sendsEachOfManyRequestsFromManyThreadsOnce() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral, 1.milliseconds)
        val requests = (0 until 100).map { tenths -> speedRequest(Speed(tenths / 10.0)) }

        walkingPad.withConnection { connection ->
            withContext(Dispatchers.Default) {
                requests.map { request -> async { connection.enqueue(request) } }.awaitAll()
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
    private suspend fun enqueueAll(connection: Connection, vararg requests: Request) =
        coroutineScope { requests.forEach { request -> launch { connection.enqueue(request) } } }
}
