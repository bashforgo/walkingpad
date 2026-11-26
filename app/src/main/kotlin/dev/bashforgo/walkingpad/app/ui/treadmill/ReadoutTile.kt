package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.text.NumberDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatCalories
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.ui.text.formatPace
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.ui.text.formatSteps
import dev.bashforgo.walkingpad.app.ui.text.formatWorkoutDuration

/**
 * [readout]'s readout tile, at [size]'s font sizes: its label in [readoutValues]' unit system over
 * its value in them, its number alone ([NumberDisplay]); a dash with no value. The durations tick
 * in composition, here, so a tick recomposes this readout tile alone, not its caller and the
 * readout tiles beside it.
 */
@Composable
fun ReadoutTile(
    readout: Readout,
    readoutValues: ReadoutValues,
    size: ReadoutTileSize,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val numberDisplay = NumberDisplay.of(readoutValues.unitSystem)
    val valueText = when (readout) {
        Readout.SPEED -> formatSpeed(resources, readoutValues.speed, numberDisplay)

        Readout.PACE -> readoutValues.unitSystem.paceOf(readoutValues.speed)?.let { pace ->
            formatPace(resources, pace, numberDisplay)
        }

        Readout.DURATION -> formatWorkoutDuration(
            resources,
            rememberWorkoutDuration(readoutValues.duration, readoutValues.workoutClock),
        )

        Readout.CURRENT_BOUT -> readoutValues.currentBout?.let { currentBout ->
            formatWorkoutDuration(resources, rememberCurrentBoutDuration(currentBout))
        }

        Readout.DISTANCE -> formatDistance(resources, readoutValues.distance, numberDisplay)

        Readout.STEPS -> formatSteps(resources, readoutValues.numberOfSteps, numberDisplay)

        Readout.CALORIES -> readoutValues.calories?.let { calories ->
            formatCalories(resources, calories, numberDisplay)
        }
    }
    ReadoutTileContent(
        stringResource(readout.labelStringIdOf(readoutValues.unitSystem)),
        valueText ?: stringResource(R.string.treadmill_no_value),
        size,
        modifier,
    )
}

/**
 * A readout tile's stateless content: its [labelText] in small caps over its [valueText], at
 * [size]'s font sizes. The two lines are trimmed to their ink, so only [Spacing.ExtraSmall] parts
 * the label from the value. Read out as one.
 */
@Composable
private fun ReadoutTileContent(
    labelText: String,
    valueText: String,
    size: ReadoutTileSize,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall),
    ) {
        PanelText(labelText, style = LABEL_STYLE.copy(fontSize = size.labelFontSize))
        val valueFontSize = with(LocalDensity.current) { size.valueFontSize.toSp() }
        PanelText(valueText, style = VALUE_STYLE.copy(fontSize = valueFontSize))
    }
}

/**
 * A readout tile's size: its label's and its value's font sizes, so the widest label, "Calories
 * (kcal)", 6.4 em wide, and the widest value any readout shows, the duration's and the current
 * bout's "0:00:00" under 10 hours, 3.4 em wide (five 0.6 em digits, two 0.2 em colons; a pace's
 * "000:00" is 3.2 em, the steps' "00000" under 100,000 3.0 em), fit its width in the treadmill
 * screen's running preview. A value's size is rounded down to whole 4 dp for a margin, in dp, not
 * sp: it's sized to the width, so the system font size mustn't scale it. A label's is in sp, as
 * it's text to read, so the system font size scales it, and it clips above its fit. Every readout
 * takes its place's size, whichever readout it is.
 */
enum class ReadoutTileSize(val labelFontSize: TextUnit, val valueFontSize: Dp) {
    /** Across 393 dp − 2 × 16 dp of screen edge = 361 dp: a value of 106.2 dp. */
    HEADLINE(24.sp, 104.dp),

    /**
     * In a small readout tile of (361 dp − 16 dp between readout tiles) / 2 = 172.5 dp: a label up
     * to 26.9 sp, a value of 50.7 dp.
     */
    SMALL(24.sp, 48.dp),

    /**
     * In a readout pill on the readout layout screen, (361 dp − 8 dp between pills) / 2 =
     * 176.5 dp wide and 56 dp tall, padded at each side by its 28 dp radius: 176.5 − 56 =
     * 120.5 dp holds the label's 115.2 dp and the value's 108.8 dp. A value of 36 dp would need
     * 122.4 dp, a label of 19 sp 121.6 dp.
     */
    PILL(18.sp, 32.dp),
}

/**
 * A label's style: in small caps (`smcp`, the initial capital kept), so it reads like a panel's
 * printing. Its line, 1 em of the font's 1.2, keeps the 0.84 em ascent for the capitals and gives
 * way at the bottom: 0.16 em of the 0.36 em descent stays, for the parentheses' 0.09 em. Its size
 * is the tile size's ([ReadoutTileSize.labelFontSize]), big: at 12 or 16 sp the dots disappear.
 */
private val LABEL_STYLE = TextStyle(
    lineHeight = 1.em,
    lineHeightStyle = tightLineGivingWayAt(LineHeightStyle.Alignment.Bottom),
    fontFeatureSettings = PanelFontFeature.SMALL_CAPS.tag,
)

/**
 * A value's style: its line hugs the ink, as a value is numbers only. Their ink, digits, colons,
 * periods and the dash alike, runs from 0.013 em to 0.587 em over the baseline (HarfBuzz's
 * extents), so the line is 0.6 em of the font's 1.2, from the baseline up: of the 0.6 em that gives
 * way, the bottom takes all of the 0.36 em descent, a 0.6 share, and the top the rest, 0.24 em of
 * the 0.84 em ascent.
 */
private val VALUE_STYLE = TextStyle(
    lineHeight = 0.6.em,
    lineHeightStyle = tightLineGivingWayAt(LineHeightStyle.Alignment(topRatio = 0.6f)),
)

/**
 * A single line shorter than the font's own, trimmed at [alignment]'s sides: a line shrinks only
 * when it's tight and trimmed at both ends, and the alignment's ratio is then the bottom's share of
 * what gives way (`LineHeightStyleSpan`): `Top`, 0, takes it all from the top, `Bottom`, 1, all
 * from the bottom.
 */
private fun tightLineGivingWayAt(alignment: LineHeightStyle.Alignment) =
    LineHeightStyle(alignment, LineHeightStyle.Trim.Both, LineHeightStyle.Mode.Tight)

/**
 * At a small readout tile's width in the treadmill screen's running preview, the widest label and
 * the widest value.
 */
@PreviewLightDark
@Composable
private fun SmallReadoutTilePreview() = Theme {
    Surface(Modifier.width(172.dp)) {
        ReadoutTileContent("Calories (kcal)", "0:00:00", ReadoutTileSize.SMALL)
    }
}

/** At the headline's width in the treadmill screen's running preview, the widest value. */
@PreviewLightDark
@Composable
private fun HeadlineReadoutTilePreview() = Theme {
    Surface(Modifier.width(361.dp)) {
        ReadoutTileContent("Nonstop part", "0:00:00", ReadoutTileSize.HEADLINE)
    }
}
