@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import com.juul.kable.State
import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/** advanceTimeBy and runCurrent are experimental. */
@OptIn(ExperimentalCoroutinesApi::class)
class LinkTest {
    private val links = mutableListOf<Link>()

    @Test
    fun `connects and stays up while statuses come`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { listOf(statusFrame) })

        collectStatus(walkingPad.link())
        advanceTimeBy(60.seconds)

        assertEquals(listOf("Connecting", "Up"), links.map(Link::toString))
    }

    @Test
    fun `reconnects after the link drops`() = runTest {
        val peripheral = fakePeripheral { listOf(statusFrame) }
        val walkingPad = WalkingPad(peripheral)

        collectStatus(walkingPad.link())
        runCurrent()
        walkingPad.disconnect()
        advanceTimeBy(1.5.seconds)

        assertEquals(listOf("Connecting", "Up", "Down", "Connecting", "Up"), links.map(::kind))
        assertEquals("Connection lost", down().cause.message)
        assertEquals(2, peripheral.numberOfConnections)
    }

    @Test
    fun `never asks for device info on reconnect`() = runTest {
        val peripheral = fakePeripheral { listOf(statusFrame) }
        val walkingPad = WalkingPad(peripheral)

        collectStatus(walkingPad.link())
        runCurrent()
        walkingPad.disconnect()
        advanceTimeBy(5.seconds)

        assertEquals(
            setOf(STATUS_COMMAND_BYTE),
            peripheral.writes.map(ByteArray::command).toSet(),
        )
    }

    /** The poll at 0 s gets no reply; the reconnect comes 6 s after it. */
    @Test
    fun `reconnects when requests get no reply`() = runTest {
        val peripheral = fakePeripheral { emptyList() }

        collectStatus(WalkingPad(peripheral).link())
        advanceTimeBy(6.5.seconds)

        assertEquals(listOf("Connecting", "Up", "Down"), links.map(::kind))
        assertEquals("No reply for 6s", down().cause.message)
    }

    /** Every poll fails to write from 0 s on; the reconnect comes 6 s after the first. */
    @Test
    fun `reconnects when writes fail`() = runTest {
        val peripheral = FakePeripheral(
            backgroundScope.coroutineContext,
            failure = { IllegalStateException("Write failed") },
        ) { listOf(statusFrame) }

        collectStatus(WalkingPad(peripheral).link())
        advanceTimeBy(5.5.seconds)
        assertEquals(listOf("Connecting", "Up"), links.map(::kind))
        advanceTimeBy(1.seconds)

        assertEquals(listOf("Connecting", "Up", "Down"), links.map(::kind))
        assertEquals("No reply for 6s", down().cause.message)
    }

    @Test
    fun `stays up after an answered request`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { listOf(statusFrame) })

        backgroundScope.launch {
            walkingPad.link().onEach(links::add).filterIsInstance<Link.Up>().collect { up ->
                up.connection.status()
            }
        }
        advanceTimeBy(60.seconds)

        assertEquals(listOf("Connecting", "Up"), links.map(Link::toString))
    }

    @Test
    fun `stays up without requests`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { emptyList() })

        backgroundScope.launch { walkingPad.link().collect(links::add) }
        advanceTimeBy(60.seconds)

        assertEquals(listOf("Connecting", "Up"), links.map(Link::toString))
    }

    @Test
    fun `retries every second while connecting fails`() = runTest {
        val peripheral = fakePeripheral(shouldFailToConnect = true) { emptyList() }

        backgroundScope.launch { WalkingPad(peripheral).link().collect(links::add) }
        advanceTimeBy(2.5.seconds)

        assertEquals(
            listOf("Connecting", "Down", "Connecting", "Down", "Connecting", "Down"),
            links.map(::kind),
        )
        assertEquals("Connecting failed", down().cause.message)
        assertEquals(3, peripheral.numberOfConnections)
    }

    @Test
    fun `disconnects when collection stops`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { listOf(statusFrame) })

        val collecting = backgroundScope.launch { walkingPad.link().collect(links::add) }
        runCurrent()
        collecting.cancel()
        runCurrent()

        assertIs<State.Disconnected>(walkingPad.connectionState.value)
    }

    /** Polls the status of each connection, noting each link state. */
    private fun TestScope.collectStatus(link: Flow<Link>) {
        backgroundScope.launch {
            link.onEach(links::add)
                .filterIsInstance<Link.Up>()
                .collectLatest { up -> pollStatus(up.connection) }
        }
    }

    /** Polls as a host does: a poll with no reply is skipped; the end of the connection ends it. */
    private tailrec suspend fun pollStatus(connection: Connection) {
        if (connection.status() == Reply.Disconnected) return
        delay(300.milliseconds)
        pollStatus(connection)
    }

    private fun down() = links.filterIsInstance<Link.Down>().first()

    private fun kind(link: Link) = link.toString().substringBefore("(")

    private fun TestScope.fakePeripheral(
        shouldFailToConnect: Boolean = false,
        notificationsFor: (ByteArray) -> List<ByteArray>,
    ) = FakePeripheral(
        backgroundScope.coroutineContext,
        shouldFailToConnect = shouldFailToConnect,
        notificationsFor = notificationsFor,
    )
}
