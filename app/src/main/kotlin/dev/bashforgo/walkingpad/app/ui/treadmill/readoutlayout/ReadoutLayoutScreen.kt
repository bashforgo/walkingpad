package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.PreviewLandscape
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutTile
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutTileSize
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutValues
import dev.bashforgo.walkingpad.app.ui.treadmill.rememberReadoutValue
import dev.bashforgo.walkingpad.app.ui.treadmill.standInReadoutValues
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * Where the user picks the readout layout: the headline, the small readouts in their order, and
 * the hidden ones. Every hide, show and new headline is stored immediately.
 */
@Composable
fun ReadoutLayoutScreen(
    modifier: Modifier = Modifier,
    viewModel: ReadoutLayoutViewModel = viewModel(),
) {
    val readoutLayoutUiState by viewModel.uiState.collectAsStateWithLifecycle()
    ReadoutLayoutContent(
        readoutLayoutUiState,
        onHide = viewModel::hide,
        onShow = viewModel::show,
        onMakeHeadline = viewModel::makeHeadline,
        modifier = modifier,
    )
}

/**
 * [ReadoutLayoutScreen] without its `ViewModel`, so it previews; nothing until the stored readout
 * layout is read. The headline's readout pill, over the small readouts', over the hidden readouts',
 * each part [Labeled]. A tap on a small readout hides it ([onHide]); a tap on a hidden one shows it
 * at the end of the small ones ([onShow]). With TalkBack, either one's action makes it the
 * headline ([onMakeHeadline]).
 */
@Composable
private fun ReadoutLayoutContent(
    readoutLayoutUiState: ReadoutLayoutUiState?,
    onHide: (Readout) -> Unit,
    onShow: (Readout) -> Unit,
    onMakeHeadline: (Readout) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (readoutLayoutUiState == null) return
    val (readoutLayout, readoutValues) = readoutLayoutUiState
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.Large),
        verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge),
    ) {
        Labeled(stringResource(R.string.readout_layout_headline)) {
            ReadoutPill(readoutLayout.headline, readoutValues, Modifier.fillMaxWidth())
        }
        Labeled(stringResource(R.string.readout_layout_shown)) {
            ReadoutPills(
                readoutLayout.smallReadouts,
                readoutValues,
                stringResource(R.string.readout_layout_hide),
                onTap = onHide,
                onMakeHeadline,
            )
        }
        val hiddenReadouts = readoutLayout.hiddenReadouts
        if (hiddenReadouts.isNotEmpty()) {
            Labeled(stringResource(R.string.readout_layout_hidden)) {
                ReadoutPills(
                    hiddenReadouts,
                    readoutValues,
                    stringResource(R.string.readout_layout_show),
                    onTap = onShow,
                    onMakeHeadline,
                )
            }
        }
    }
}

/**
 * [readouts]' readout pills, two side by side, a last one alone in the left half. A tap on one
 * calls [onTap], which TalkBack reads as [tapDescription]; TalkBack's action makes it the
 * headline. The pills sit [Spacing.Medium] apart, closer than the readout tiles, as their borders
 * already part them; [ReadoutTileSize.PILL] counts on it.
 */
@Composable
private fun ReadoutPills(
    readouts: List<Readout>,
    readoutValues: ReadoutValues,
    tapDescription: String,
    onTap: (Readout) -> Unit,
    onMakeHeadline: (Readout) -> Unit,
    modifier: Modifier = Modifier,
) {
    val makeHeadlineDescription = stringResource(R.string.readout_layout_make_headline)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        readouts.chunked(NUMBER_OF_PILLS_SIDE_BY_SIDE).forEach { sideBySideReadouts ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                sideBySideReadouts.forEach { readout ->
                    // A pill's press and TalkBack's focus stay with its readout as pills move.
                    key(readout) {
                        val makeHeadline = CustomAccessibilityAction(makeHeadlineDescription) {
                            onMakeHeadline(readout)
                            true
                        }
                        ReadoutPill(
                            readout,
                            readoutValues,
                            // Hand-built: an OutlinedCard's onClick takes no TalkBack description.
                            Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable(
                                    onClickLabel = tapDescription,
                                    role = Role.Button,
                                ) { onTap(readout) }
                                .semantics { customActions = listOf(makeHeadline) },
                        )
                    }
                }
                repeat(NUMBER_OF_PILLS_SIDE_BY_SIDE - sideBySideReadouts.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** How many readout pills sit side by side; fewer take their places, the rest left empty. */
private const val NUMBER_OF_PILLS_SIDE_BY_SIDE = 2

/**
 * [readout]'s readout tile, with its value from [readoutValues], in a pill's border [PILL_HEIGHT]
 * tall: centered from top to bottom, and padded at each side by the pill's radius, half its
 * height. Its modifiers sit on the readout tile's own node, so a click given in [modifier] merges
 * with its label and value for TalkBack.
 */
@Composable
private fun ReadoutPill(
    readout: Readout,
    readoutValues: ReadoutValues,
    modifier: Modifier = Modifier,
) {
    ReadoutTile(
        stringResource(readout.labelStringIdOf(readoutValues.unitSystem)),
        rememberReadoutValue(readout, readoutValues),
        ReadoutTileSize.PILL,
        modifier
            .height(PILL_HEIGHT)
            .border(
                SegmentedButtonDefaults.borderStroke(MaterialTheme.colorScheme.outline),
                CircleShape,
            )
            .padding(horizontal = PILL_HEIGHT / 2)
            .wrapContentHeight(),
    )
}

/**
 * A readout pill's height: [ReadoutTileSize.PILL]'s 18 sp label line and 0.6 × 32 dp value line
 * are 37.2 dp, and [Spacing.Medium] above and below make 53.2 dp, rounded up to whole 8 dp, which
 * centers them with 9.4 dp above and below. `ReadoutTileSize.PILL`'s widths count on it.
 */
private val PILL_HEIGHT = 56.dp

/** With the stand-in readout values, as with no status. */
@Composable
private fun ReadoutLayoutContentPreview(readoutLayout: ReadoutLayout) = Theme {
    Surface {
        ReadoutLayoutContent(
            ReadoutLayoutUiState(readoutLayout, standInReadoutValues(UnitSystem.METRIC)),
            onHide = {},
            onShow = {},
            onMakeHeadline = {},
        )
    }
}

@PreviewLandscape
@PreviewLightDark
@Composable
private fun SomeHiddenPreview() = ReadoutLayoutContentPreview(
    ReadoutLayout(
        Readout.SPEED,
        listOf(Readout.DURATION, Readout.DISTANCE, Readout.PACE, Readout.STEPS),
    ),
)

@PreviewLightDark
@Composable
private fun NoneHiddenPreview() = ReadoutLayoutContentPreview(ReadoutLayout.DEFAULT)
