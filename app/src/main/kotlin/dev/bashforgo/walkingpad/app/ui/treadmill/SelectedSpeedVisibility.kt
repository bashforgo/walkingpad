package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Whether the selected speed shows: from a speed button's tap or long press until 1 s after the tap
 * or the release, whichever button. The press's own callbacks show and hide it, so it shows
 * without a gap; [scope] runs the delay.
 */
class SelectedSpeedVisibility(private val scope: CoroutineScope) {
    var isShown by mutableStateOf(false)
        private set
    private var hideJob: Job? = null

    /** Shows it until a [hideLater]. */
    fun show() {
        hideJob?.cancel()
        isShown = true
    }

    /** Hides it after 1 s, unless it's shown again first. */
    fun hideLater() {
        hideJob?.cancel()
        hideJob = scope.launch {
            delay(HIDE_DELAY)
            isShown = false
        }
    }
}

/** A [SelectedSpeedVisibility] that lives in composition, its delay in the composition's scope. */
@Composable
fun rememberSelectedSpeedVisibility(): SelectedSpeedVisibility {
    val scope = rememberCoroutineScope()
    return remember(scope) { SelectedSpeedVisibility(scope) }
}

private val HIDE_DELAY = 1.seconds
