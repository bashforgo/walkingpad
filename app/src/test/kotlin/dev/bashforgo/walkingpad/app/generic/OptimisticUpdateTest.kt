package dev.bashforgo.walkingpad.app.generic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class OptimisticUpdateTest {
    @Test
    fun `shows the written value until its send returns`() = runTest {
        val read = MutableStateFlow(Shown(1))
        val optimisticUpdate = OptimisticUpdate<Shown>(backgroundScope) { copy(isWriting = true) }
        val shown = optimisticUpdate.over(read).stateIn(backgroundScope)
        val sent = CompletableDeferred<Unit>()

        optimisticUpdate.write({ copy(value = 2) }) { sent.await() }
        runCurrent()
        val whileWriting = shown.value
        read.value = Shown(2)
        sent.complete(Unit)
        runCurrent()

        assertEquals(Shown(2, isWriting = true), whileWriting)
        assertEquals(Shown(2), shown.value)
    }

    @Test
    fun `shows what was read after a send that returns immediately`() = runTest {
        val read = MutableStateFlow(Shown(1))
        val optimisticUpdate = OptimisticUpdate<Shown>(backgroundScope) { copy(isWriting = true) }
        val shown = optimisticUpdate.over(read).stateIn(backgroundScope)

        optimisticUpdate.write({ copy(value = 2) }) {}
        runCurrent()

        assertEquals(Shown(1), shown.value)
    }

    @Test
    fun `keeps a later write's value past an earlier write's send`() = runTest {
        val read = MutableStateFlow(Shown(1))
        val optimisticUpdate = OptimisticUpdate<Shown>(backgroundScope) { copy(isWriting = true) }
        val shown = optimisticUpdate.over(read).stateIn(backgroundScope)
        val firstSent = CompletableDeferred<Unit>()
        val secondSent = CompletableDeferred<Unit>()

        optimisticUpdate.write({ copy(value = 2) }) { firstSent.await() }
        optimisticUpdate.write({ copy(value = 3) }) { secondSent.await() }
        runCurrent()
        read.value = Shown(2)
        firstSent.complete(Unit)
        runCurrent()

        assertEquals(Shown(3, isWriting = true), shown.value)
    }

    /** A screen state: the [value] shown, and whether a write is on. */
    private data class Shown(val value: Int, val isWriting: Boolean = false)
}
