package dev.bashforgo.walkingpad.lib

import com.juul.kable.Bluetooth
import com.juul.kable.WriteType
import com.juul.kable.characteristicOf
import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.utilities.hex
import io.github.oshai.kotlinlogging.KLogger
import java.util.PriorityQueue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val WRITE_CHARACTERISTIC =
    characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe02)

/**
 * The default [WalkingPad.throttleInterval]. One frame per 1000 ms tick is known to
 * work; frames a few milliseconds apart can get lost.
 */
public val WalkingPad.Companion.DEFAULT_THROTTLE_INTERVAL: Duration get() = 200.milliseconds

/**
 * Queues [request] and suspends until it's written. Fails at once when not connected, and when
 * the connection ends before it's written.
 */
internal suspend fun WalkingPad.enqueue(request: Request) {
    val sent = CompletableDeferred<Unit>()
    try {
        checkNotNull(inbox.value) { "Not connected" }.send(Submission(request, sent))
        sent.await()
    } finally {
        // Tells the sender this caller gave up; does nothing once written.
        sent.cancel()
    }
}

/**
 * Writes what [enqueue] queues for [walkingPad] while [connection] lasts, one request at a time
 * with a throttle interval after each: belt control first, then settings, then reads, each in the
 * order they came. A request equal to one already queued joins it; one whose callers all gave up
 * isn't written. When the connection ends, fails whatever is still queued.
 */
internal fun transmit(walkingPad: WalkingPad, connection: CoroutineScope) {
    // A cancelled receive can drop the submission it took; its caller mustn't wait forever.
    val inbox =
        Channel<Submission>(Channel.UNLIMITED) { it.sent.completeExceptionally(disconnected()) }
    walkingPad.inbox.value = inbox
    val sendQueue = SendQueue(walkingPad.logger)
    connection.launch {
        while (true) {
            if (sendQueue.isEmpty()) sendQueue.add(inbox.receive())
            // What came during the last throttle interval competes for this write too.
            drainInbox(inbox, sendQueue)
            sendQueue.poll()?.let {
                if (walkingPad.maybeWrite(it)) delay(walkingPad.throttleInterval)
            }
        }
    }.invokeOnCompletion {
        // Also runs when the connection ended before the loop started. Closed first, so nothing
        // gets in after the drain.
        walkingPad.inbox.compareAndSet(inbox, null)
        inbox.close(disconnected())
        drainInbox(inbox, sendQueue)
        generateSequence(sendQueue::poll).forEach { item -> item.fail(disconnected()) }
    }
}

/** A caller's [request] handed to the sender, which completes [sent] once it's written. */
internal class Submission(val request: Request, val sent: CompletableDeferred<Unit>)

private fun disconnected() = IllegalStateException("Disconnected")

private fun drainInbox(inbox: ReceiveChannel<Submission>, sendQueue: SendQueue) {
    generateSequence { inbox.tryReceive().getOrNull() }.forEach(sendQueue::add)
}

// Returns whether it wrote: a request all its callers gave up on is dropped. A failed write fails
// its callers only; the connection decides whether it goes on.
private suspend fun WalkingPad.maybeWrite(item: SendQueue.Item): Boolean {
    if (item.waiters.all { it.isCancelled }) return false
    logger.atDebug {
        message = "Sent"
        payload = mapOf("hex" to hex(item.request.frame))
    }
    // FE02 only supports write without response.
    runCatching {
        peripheral.write(WRITE_CHARACTERISTIC, item.request.frame, WriteType.WithoutResponse)
    }.onSuccess {
        item.waiters.forEach { waiter -> waiter.complete(Unit) }
    }.onFailure { cause ->
        item.fail(IllegalStateException("Not written: ${item.request}", cause))
        if (cause is CancellationException) throw cause
    }
    return true
}

// That many requests queued means falling that many throttle intervals behind.
private const val PRESSURE_WARNING = 5

// Owned by the sender alone, so it needs no locking.
private class SendQueue(private val logger: KLogger) {
    /** A [request] waiting to be written, [sequence]th in line, for the callers in [waiters]. */
    class Item(val request: Request, val sequence: Long) {
        val waiters = mutableListOf<CompletableDeferred<Unit>>()

        fun fail(cause: Throwable) = waiters.forEach { it.completeExceptionally(cause) }
    }

    private val heap = PriorityQueue(compareBy<Item>({ it.request.priority.rank }, { it.sequence }))
    private val itemsByRequest = HashMap<Request, Item>()
    private var nextSequence = 0L

    fun isEmpty(): Boolean = heap.isEmpty()

    fun add(submission: Submission) {
        itemsByRequest.getOrPut(submission.request) {
            Item(submission.request, nextSequence++).also(heap::add)
        }.waiters += submission.sent
        if (heap.size >= PRESSURE_WARNING) {
            logger.warn { "${heap.size} requests queued; sending falls behind" }
        }
    }

    fun poll(): Item? = heap.poll()?.also { itemsByRequest -= it.request }
}
