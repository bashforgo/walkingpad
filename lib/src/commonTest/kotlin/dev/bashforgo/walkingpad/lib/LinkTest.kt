package dev.bashforgo.walkingpad.lib

import arrow.resilience.Schedule
import com.juul.kable.DiscoveredService
import com.juul.kable.State
import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource

// flatMapLatest and the test scheduler's clock are experimental.
@OptIn(ExperimentalCoroutinesApi::class)
class LinkTest {
    private val links = mutableListOf<Link>()

    @Test
    fun connectsAndStaysUpWhileRepliesCome() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { listOf(statusReply) })

        collectStatus(link(walkingPad))
        advanceTimeBy(60.seconds)

        assertEquals(listOf("Connecting", "Up"), links.map(Link::toString))
    }

    @Test
    fun reconnectsAfterTheLinkDrops() = runTest {
        val peripheral = fakePeripheral { listOf(statusReply) }
        val walkingPad = WalkingPad(peripheral)

        collectStatus(link(walkingPad))
        runCurrent()
        walkingPad.disconnect()
        advanceTimeBy(1.5.seconds)

        assertEquals(listOf("Connecting", "Up", "Down", "Connecting", "Up"), links.map(::kind))
        assertEquals(Link.Down(down().cause, 1, 1.seconds), down())
        assertEquals(2, peripheral.numberOfConnections)
    }

    @Test
    fun neverAsksForDeviceInfoOnReconnect() = runTest {
        val peripheral = fakePeripheral { listOf(statusReply) }
        val walkingPad = WalkingPad(peripheral)

        collectStatus(link(walkingPad))
        runCurrent()
        walkingPad.disconnect()
        advanceTimeBy(5.seconds)

        assertEquals(
            setOf(STATUS_COMMAND_BYTE),
            peripheral.writes.map(ByteArray::command).toSet()
        )
    }

    @Test
    fun reconnectsWhenRequestsGetNoReply() = runTest {
        val peripheral = fakePeripheral { emptyList() }

        collectStatus(link(WalkingPad(peripheral)))
        // Polls go out from 0 s on, nothing replies; the reconnect comes after 7 s.
        advanceTimeBy(6.5.seconds)

        assertEquals(listOf("Connecting", "Up", "Down"), links.map(::kind))
        assertEquals("No reply for 6s", down().cause.message)
    }

    @Test
    fun staysUpWithoutRequests() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { emptyList() })

        backgroundScope.launch { link(walkingPad).collect(links::add) }
        advanceTimeBy(60.seconds)

        assertEquals(listOf("Connecting", "Up"), links.map(Link::toString))
    }

    @Test
    fun backsOffWhileConnectingFails() = runTest {
        val walkingPad =
            WalkingPad(fakePeripheral(discoveries = listOf(emptyList())) { emptyList() })

        backgroundScope.launch { link(walkingPad).collect(links::add) }
        advanceTimeBy(60.seconds)

        val downs = links.filterIsInstance<Link.Down>().take(6)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), downs.map(Link.Down::numberOfFailures))
        assertEquals(
            listOf(1, 2, 4, 8, 16, 30).map { seconds -> seconds.seconds },
            downs.map(Link.Down::retryIn)
        )
    }

    @Test
    fun startsTheScheduleOverAfterEachUp() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { listOf(statusReply) })

        collectStatus(link(walkingPad))
        runCurrent()
        walkingPad.disconnect()
        advanceTimeBy(1.5.seconds)
        walkingPad.disconnect()
        advanceTimeBy(1.5.seconds)

        assertEquals(
            listOf(1.seconds, 1.seconds),
            links.filterIsInstance<Link.Down>().map(Link.Down::retryIn)
        )
    }

    @Test
    fun failsWithTheLastCauseWhenTheScheduleIsDone() = runTest {
        val walkingPad =
            WalkingPad(fakePeripheral(discoveries = listOf(emptyList())) { emptyList() })

        val failure = assertFailsWith<IllegalStateException> {
            link(walkingPad, reconnectSchedule = Schedule.recurs(1)).collect(links::add)
        }

        assertEquals(listOf("Connecting", "Down", "Connecting"), links.map(::kind))
        assertEquals("Gave up reconnecting", failure.message)
        assertTrue(failure.cause?.message.orEmpty().startsWith("Service discovery missed"))
    }

    @Test
    fun givesUpWithoutALinkForTwoMinutes() = runTest {
        val walkingPad =
            WalkingPad(fakePeripheral(discoveries = listOf(emptyList())) { emptyList() })

        val failure = assertFailsWith<IllegalStateException> {
            link(walkingPad).collect(links::add)
        }

        // Each attempt takes 2 s. The first fails at 2 s; the one after 107 s would start after
        // 2 min more.
        assertEquals(
            listOf(1, 2, 4, 8, 16, 30, 30).map { seconds -> seconds.seconds },
            links.filterIsInstance<Link.Down>().map(Link.Down::retryIn)
        )
        assertEquals("Gave up reconnecting", failure.message)
        assertTrue(failure.cause?.message.orEmpty().startsWith("Service discovery missed"))
    }

    @Test
    fun disconnectsWhenCollectionStops() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { listOf(statusReply) })

        val collecting = backgroundScope.launch { link(walkingPad).collect(links::add) }
        runCurrent()
        collecting.cancel()
        runCurrent()

        assertIs<State.Disconnected>(walkingPad.connectionState.value)
    }

    // Collects the status of each connection, noting each link state.
    private fun TestScope.collectStatus(link: Flow<Link>) {
        backgroundScope.launch {
            link.onEach(links::add)
                .filterIsInstance<Link.Up>()
                .flatMapLatest { up -> up.connection.status() }
                .collect {}
        }
    }

    @Test
    fun refusesAMaxDelayBelowTheInitialDelay() {
        assertFailsWith<IllegalArgumentException> {
            WalkingPad.reconnectSchedule(initialDelay = 10.seconds, maxDelay = 5.seconds)
        }
    }

    // link() with the default reconnect schedule on the test scheduler's clock.
    private fun TestScope.link(
        walkingPad: WalkingPad,
        reconnectSchedule: Schedule<Throwable, *> =
            reconnectSchedule(
                WalkingPad.DEFAULT_INITIAL_RECONNECT_DELAY,
                WalkingPad.DEFAULT_MAX_RECONNECT_DELAY,
                WalkingPad.DEFAULT_GIVE_UP_AFTER,
                testTimeSource
            )
    ) = walkingPad.link(reconnectSchedule = reconnectSchedule)

    private fun down() = links.filterIsInstance<Link.Down>().first()

    private fun kind(link: Link) = link.toString().substringBefore("(")

    private fun TestScope.fakePeripheral(
        discoveries: List<List<DiscoveredService>> = listOf(walkingPadServices),
        reply: (ByteArray) -> List<ByteArray>
    ) = FakePeripheral(backgroundScope.coroutineContext, discoveries, reply = reply)
}
