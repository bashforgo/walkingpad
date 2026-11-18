package dev.bashforgo.walkingpad.app.ui.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.LinkState

/** [linkState] formatted for the link indicator and the link notification. */
fun formatLinkState(resources: Resources, linkState: LinkState): String = when (linkState) {
    LinkState.NotRunning -> resources.getString(R.string.link_not_running)
    LinkState.Connecting -> resources.getString(R.string.link_connecting)
    is LinkState.Down -> resources.getString(R.string.link_down, linkState.cause.message)
    LinkState.Up -> resources.getString(R.string.link_up)
}
