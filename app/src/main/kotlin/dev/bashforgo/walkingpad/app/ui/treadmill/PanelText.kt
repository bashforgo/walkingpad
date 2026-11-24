package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme

/**
 * [text] in the panel font: Bitcount Prop Single, condensed, its ascenders, capitals and descenders
 * extended, its digits tabular ([withTabularDigits]). The [style]'s font features, if any, are
 * added to the panel font's, and its line height, in em, suits the size it sets. One line, never
 * wrapped.
 */
@Composable
fun PanelText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    Text(
        remember(text) { withTabularDigits(text) },
        modifier = modifier,
        softWrap = false,
        maxLines = 1,
        style = style.copy(
            fontFamily = PROPORTIONAL_FONT_FAMILY,
            fontFeatureSettings = listOfNotNull(PANEL_FONT_FEATURES, style.fontFeatureSettings)
                .joinToString(),
        ),
    )
}

/**
 * [text] with its digits in Bitcount Grid Single, where every digit is one width, so a ticking
 * value doesn't shift. Bitcount Prop Single, which draws the rest, has a narrow 1, and its tabular
 * figures feature lines up only some of its digits.
 */
fun withTabularDigits(text: String): AnnotatedString = buildAnnotatedString {
    text.forEach { character ->
        if (character in '0'..'9') {
            withStyle(TABULAR_DIGIT_STYLE) { append(character) }
        } else {
            append(character)
        }
    }
}

private const val EXTENDED_ASCENDERS = "ss01"
private const val EXTENDED_CAPITALS = "ss02"
private const val EXTENDED_DESCENDERS = "ss03"
private const val CONDENSED = "ss07"

private val EXTENDED_FEATURES = listOf(EXTENDED_ASCENDERS, EXTENDED_CAPITALS, EXTENDED_DESCENDERS)

/** The panel font's stylistic sets, Bitcount Prop Single's. */
private val PANEL_FONT_FEATURES = (EXTENDED_FEATURES + CONDENSED).joinToString()

/** The panel font's stylistic sets but the condensed one, for the digits. */
private val TABULAR_DIGIT_FEATURES = EXTENDED_FEATURES.joinToString()

/**
 * The weight of both variants, set on their variable axis: declared on the face instead, it gives
 * way to the weight the text asks for. Light, so the round dots stay apart at every size.
 */
private val PANEL_FONT_VARIATION_SETTINGS =
    FontVariation.Settings(FontVariation.weight(FontWeight.Light.weight))

/** The panel font's face for all but the digits: Bitcount Prop Single. */
private val PROPORTIONAL_FONT_FAMILY = FontFamily(
    Font(R.font.bitcount_prop_single, variationSettings = PANEL_FONT_VARIATION_SETTINGS),
)

/**
 * The panel font's face for the digits: Bitcount Grid Single, where every digit is one width. Not
 * condensed: its condensed digits are thinner but keep the full width, which only widens the gaps.
 */
private val TABULAR_DIGIT_STYLE = SpanStyle(
    fontFamily = FontFamily(
        Font(R.font.bitcount_grid_single, variationSettings = PANEL_FONT_VARIATION_SETTINGS),
    ),
    fontFeatureSettings = TABULAR_DIGIT_FEATURES,
)

@PreviewLightDark
@Composable
private fun PanelTextPreview() = Theme {
    Surface {
        Column {
            PanelText("4.5 km/h", style = MaterialTheme.typography.displayLarge)
            PanelText("1:23:45", style = MaterialTheme.typography.headlineSmall)
            PanelText("12.34 km", style = MaterialTheme.typography.headlineSmall)
            PanelText("2051 steps", style = MaterialTheme.typography.headlineSmall)
            PanelText("Duration DISTANCE", style = MaterialTheme.typography.labelLarge)
        }
    }
}
