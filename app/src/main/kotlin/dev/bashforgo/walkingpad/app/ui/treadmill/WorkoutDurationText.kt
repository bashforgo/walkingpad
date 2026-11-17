package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.WorkoutClock
import dev.bashforgo.walkingpad.app.ui.Theme
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** The workout [duration] as the treadmill sent it, or ticking by [workoutClock] while it runs. */
@Composable
fun WorkoutDurationText(
    duration: Duration,
    workoutClock: WorkoutClock?,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    val shownDuration = if (workoutClock == null) {
        duration
    } else {
        remember(workoutClock) { ticks(workoutClock) }
            .collectAsStateWithLifecycle(workoutClock.durationAt(Clock.System.now()))
            .value
    }
    val text = shownDuration.toComponents { hours, minutes, seconds, _ ->
        stringResource(R.string.treadmill_duration, hours, minutes, seconds)
    }
    Text(text, modifier = modifier, style = style)
}

/** [workoutClock]'s duration now, immediately and then at every tick. */
private fun ticks(workoutClock: WorkoutClock): Flow<Duration> = flow {
    while (true) {
        val now = Clock.System.now()
        emit(workoutClock.durationAt(now))
        delay(workoutClock.untilNextTick(now))
    }
}

@PreviewLightDark
@Composable
private fun WorkoutDurationTextPreview() = Theme {
    Surface { WorkoutDurationText(23.minutes, workoutClock = null) }
}
