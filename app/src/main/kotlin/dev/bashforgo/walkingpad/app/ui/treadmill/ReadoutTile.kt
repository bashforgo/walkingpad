package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.bashforgo.walkingpad.app.ui.Theme

/**
 * A small readout: its [labelText] in small caps over its value, the [content], which takes the
 * size of the widest value a readout tile shows. The two lines are trimmed to their ink, so the
 * label sits right on the value. Read out as one.
 */
@Composable
fun ReadoutTile(labelText: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        PanelText(labelText, style = LABEL_STYLE)
        val fontSize = with(LocalDensity.current) { VALUE_FONT_SIZE.toSp() }
        ProvideTextStyle(VALUE_STYLE.copy(fontSize = fontSize), content)
    }
}

/**
 * A label's style: in small caps (`smcp`, the initial capital kept), so it reads like a panel's
 * printing. Its line, 1 em of the font's 1.2, keeps the 0.84 em ascent for the capitals and gives
 * way at the bottom: 0.16 em of the 0.36 em descent stays, for the parentheses' 0.09 em. Its size
 * fits the widest label, "Calories (kcal)", 6.4 em wide, in a tile of 172.5 dp ([VALUE_FONT_SIZE])
 * up to 27 sp; in sp, as it's text to read, so the system font size scales it.
 */
private val LABEL_STYLE = TextStyle(
    fontSize = 24.sp,
    lineHeight = 1.em,
    lineHeightStyle = tightLineGivingWayAt(LineHeightStyle.Alignment.Bottom),
    fontFeatureSettings = "smcp",
)

/**
 * A value's style: its line, 1 em of the font's 1.2, keeps the 0.36 em descent and gives way at
 * the top: 0.64 em of the 0.84 em ascent stays, just over the digits' 0.59 em, as a value is
 * numbers only.
 */
private val VALUE_STYLE = TextStyle(
    lineHeight = 1.em,
    lineHeightStyle = tightLineGivingWayAt(LineHeightStyle.Alignment.Top),
)

/**
 * A single line shorter than the font's own, trimmed at [alignment]'s side: a line shrinks only
 * when it's tight and trimmed at both ends, and its alignment then names the side that gives way.
 */
private fun tightLineGivingWayAt(alignment: LineHeightStyle.Alignment) =
    LineHeightStyle(alignment, LineHeightStyle.Trim.Both, LineHeightStyle.Mode.Tight)

/**
 * The size of a readout tile's value, so the widest one fills a tile in the treadmill screen's
 * running preview: the duration's and the current bout's "0:00:00", 3.4 em wide (five 0.6 em
 * digits, two 0.2 em colons; a pace's "000:00" is 3.2 em), in a tile of (393 dp − 2 × 16 dp of
 * screen edge − 16 dp between tiles) / 2 = 172.5 dp, gives 50.7 dp, rounded down to whole 4 dp for
 * a margin. In dp, not sp: it's sized to the width, so the system font size mustn't scale it.
 */
private val VALUE_FONT_SIZE = 48.dp

/** At a tile's width in the treadmill screen's running preview, the widest value a tile shows. */
@PreviewLightDark
@Composable
private fun ReadoutTilePreview() = Theme {
    Surface(Modifier.width(172.dp)) {
        ReadoutTile("Calories (kcal)") { PanelText("1:59:59") }
    }
}
