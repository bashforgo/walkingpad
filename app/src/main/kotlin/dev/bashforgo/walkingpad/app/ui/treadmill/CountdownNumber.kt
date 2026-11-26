package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The countdown, played by itself, a number a second down to 0, each in the panel font: it climbs
 * [COUNTDOWN_CLIMB] from where it's placed in the first 200 ms, then slowly shrinks and fades for
 * 600 ms, then finishes both in the last 200 ms. It starts at a countdown's first
 * [numberOfSecondsToStart], if that's at least 2, and then plays through without looking at the
 * statuses, as they don't come on the second and a countdown can't be canceled. A countdown first
 * seen at 1 or 0 plays nothing. The animations follow the system's animator duration scale: a
 * scale under 1 leaves the rest of each second blank, and one over 1 is cut at the second's end;
 * with animations off, each number stands, opaque, for its second. At rest it's fully faded.
 * Hidden from accessibility services: the start/stop button tells them the countdown. No preview:
 * a preview runs the animation to its end, where nothing shows.
 */
@Composable
fun CountdownNumber(numberOfSecondsToStart: Int?, modifier: Modifier = Modifier) {
    val currentNumberOfSecondsToStart by rememberUpdatedState(numberOfSecondsToStart)
    var shownNumberOfSecondsToStart by remember { mutableIntStateOf(0) }
    val climbFraction = remember { Animatable(1f) }
    val numberScale = remember { Animatable(END_SCALE) }
    val numberAlpha = remember { Animatable(0f) }

    /**
     * Plays one number for a second, timed by a delay, not by its animations, which the system's
     * animator duration scale stretches or shortens. With animations off, the number stands for
     * its second, climbed, whole and opaque, rather than jumping to its end, unseen. One still
     * running at the second's end is cut, and the number fades out at once, so a cut last number
     * doesn't stay.
     */
    suspend fun play(number: Int): Unit = coroutineScope {
        shownNumberOfSecondsToStart = number
        val areAnimationsOff = coroutineContext[MotionDurationScale]?.scaleFactor == 0f
        val animations = if (areAnimationsOff) {
            climbFraction.snapTo(1f)
            numberScale.snapTo(1f)
            numberAlpha.snapTo(1f)
            emptyList()
        } else {
            listOf(
                launch {
                    climbFraction.snapTo(0f)
                    climbFraction.animateTo(1f, CLIMB_ANIMATION)
                },
                launch {
                    numberScale.snapTo(1f)
                    numberScale.animateTo(END_SCALE, SHRINK_ANIMATION)
                },
                launch {
                    numberAlpha.snapTo(1f)
                    numberAlpha.animateTo(0f, FADE_ANIMATION)
                },
            )
        }
        delay(NUMBER_DURATION_MILLISECONDS.milliseconds)
        animations.forEach(Job::cancel)
        numberAlpha.snapTo(0f)
    }
    LaunchedEffect(Unit) {
        val numbersOfSecondsToStart = snapshotFlow { currentNumberOfSecondsToStart }
        while (true) {
            val firstNumber = numbersOfSecondsToStart.filterNotNull().first()
            if (firstNumber >= LOWEST_FIRST_NUMBER_OF_SECONDS_TO_START) {
                for (number in firstNumber downTo 0) play(number)
            }
            numbersOfSecondsToStart.first { number -> number == null }
        }
    }
    val fontSize = with(LocalDensity.current) { COUNTDOWN_FONT_SIZE.toSp() }
    PanelText(
        stringResource(R.string.treadmill_countdown, shownNumberOfSecondsToStart),
        modifier
            .clearAndSetSemantics {}
            .graphicsLayer {
                translationY = -COUNTDOWN_CLIMB.toPx() * climbFraction.value
                scaleX = numberScale.value
                scaleY = numberScale.value
                alpha = numberAlpha.value
            },
        style = TextStyle(fontSize = fontSize),
    )
}

/** A countdown first seen at less than this has under 2 s left, too short to play. */
private const val LOWEST_FIRST_NUMBER_OF_SECONDS_TO_START = 2

/** In dp, so the system font size doesn't scale it. */
private val COUNTDOWN_FONT_SIZE = 104.dp

/**
 * From the belt controls' center until the digits sit just above them: the digits' ink, about
 * 60 dp tall, clears the buttons' top by about 19 dp.
 */
private val COUNTDOWN_CLIMB = 104.dp

private const val CLIMB_DURATION_MILLISECONDS = 200
private const val SLOW_PART_END_MILLISECONDS = 800
private const val NUMBER_DURATION_MILLISECONDS = 1000

/** How small a number gets by its end. */
private const val END_SCALE = 0.5f

/** How small and how faded it is at the end of its slow part. */
private const val SLOW_PART_END_SCALE = 0.85f
private const val SLOW_PART_END_ALPHA = 0.7f

private val CLIMB_ANIMATION =
    tween<Float>(CLIMB_DURATION_MILLISECONDS, easing = FastOutSlowInEasing)

private val SHRINK_ANIMATION = keyframes {
    durationMillis = NUMBER_DURATION_MILLISECONDS
    1f at CLIMB_DURATION_MILLISECONDS
    SLOW_PART_END_SCALE at SLOW_PART_END_MILLISECONDS
}

private val FADE_ANIMATION = keyframes {
    durationMillis = NUMBER_DURATION_MILLISECONDS
    1f at CLIMB_DURATION_MILLISECONDS
    SLOW_PART_END_ALPHA at SLOW_PART_END_MILLISECONDS
}
