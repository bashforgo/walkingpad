package dev.bashforgo.walkingpad.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntSize
import dev.bashforgo.walkingpad.app.R

/**
 * [titleText] over [collapsedContent], or over [content] while [expanded]. A tap on the title, or
 * on [collapsedContent], asks [onExpandedChange] for the other. Expanded by a tap, it asks its
 * scrolling parent to bring its bottom into view once its animation settles: while it grows,
 * the parent's scroll range is still the collapsed one. Not when it shows expanded from the start
 * (a restored [expanded]). Both swap inside one shared animation, so a value can move between
 * them ([DisclosureScope.sharedElement]). [contentPadding] goes around [content], inside the
 * animation, so its gap comes and goes with it.
 */
@Composable
fun Disclosure(
    titleText: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    collapsedContent: @Composable DisclosureScope.() -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = DisclosureDefaults.ContentPadding,
    content: @Composable DisclosureScope.() -> Unit,
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var wasExpandedByTap by remember { mutableStateOf(false) }

    /** Written as it lays out, read only by the effect below: no recomposition. */
    var size by remember { mutableStateOf(IntSize.Zero) }
    val transition = updateTransition(expanded, label = "Disclosure")
    val isAnimating = transition.isRunning
    val isSettledExpanded = transition.currentState && !isAnimating
    LaunchedEffect(isSettledExpanded) {
        if (isSettledExpanded && wasExpandedByTap) {
            wasExpandedByTap = false
            bringIntoViewRequester.bringIntoView(bottomEdgeOf(size))
        }
    }
    val toggleDescription =
        stringResource(if (expanded) R.string.disclosure_collapse else R.string.disclosure_expand)
    val toggle = Modifier.clickable(onClickLabel = toggleDescription, role = Role.Button) {
        wasExpandedByTap = !expanded
        onExpandedChange(!expanded)
    }
    Column(
        modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .onSizeChanged { changedSize -> size = changedSize },
    ) {
        DisclosureHeader(titleText, expanded, toggle)
        SharedTransitionLayout {
            transition.AnimatedContent { isShowingContent ->
                val disclosureScope = remember(this@SharedTransitionLayout, this@AnimatedContent) {
                    SharedDisclosureScope(this@SharedTransitionLayout, this@AnimatedContent)
                }
                if (isShowingContent) {
                    Box(Modifier.padding(contentPadding)) { disclosureScope.content() }
                } else {
                    Box(toggle) { disclosureScope.collapsedContent() }
                }
            }
        }
    }
}

/** The defaults of [Disclosure]. */
object DisclosureDefaults {
    /** The gap between the title and the content. */
    val ContentPadding = PaddingValues(top = Spacing.Medium)
}

/**
 * The last pixel row of [size]: brought into view, a disclosure taller than its parent's viewport
 * scrolls to its end, not to its start.
 */
private fun bottomEdgeOf(size: IntSize): Rect {
    val bottom = size.height.toFloat()
    return Rect(0f, bottom - 1, size.width.toFloat(), bottom)
}

/** What a [Disclosure]'s collapsed content and content can do while they swap. */
interface DisclosureScope {
    /**
     * This element as [key]'s, moving to the place of the element with the same key in the other
     * content as they swap. A utility composable, as its shared state is remembered with the
     * caller.
     */
    @Composable
    fun Modifier.sharedElement(key: Any): Modifier
}

/** A [DisclosureScope] in [sharedTransitionScope], for one side of the swap. */
private class SharedDisclosureScope(
    private val sharedTransitionScope: SharedTransitionScope,
    private val animatedVisibilityScope: AnimatedVisibilityScope,
) : DisclosureScope {
    @Composable
    override fun Modifier.sharedElement(key: Any): Modifier = with(sharedTransitionScope) {
        sharedElement(rememberSharedContentState(key), animatedVisibilityScope)
    }
}

@PreviewLightDark
@Composable
private fun DisclosurePreview() = Theme {
    Surface {
        var expanded by remember { mutableStateOf(false) }
        Disclosure(
            stringResource(R.string.settings_speeds),
            expanded,
            onExpandedChange = { isExpanded -> expanded = isExpanded },
            collapsedContent = { Text(stringResource(R.string.settings_speeds_startup)) },
        ) {
            Text(stringResource(R.string.settings_startup_speed))
        }
    }
}
