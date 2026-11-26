package dev.bashforgo.walkingpad.app.ui.treadmill

/**
 * An OpenType feature of the panel font ([PanelText]), by its [tag]: the stylistic sets are the
 * panel font's own.
 */
enum class PanelFontFeature(val tag: String) {
    /** Small caps, the initial capital kept, for a label printed like a panel's. */
    SMALL_CAPS("smcp"),
    EXTENDED_ASCENDERS("ss01"),
    EXTENDED_CAPITALS("ss02"),
    EXTENDED_DESCENDERS("ss03"),
    CONDENSED("ss07"),
    ;

    companion object {
        /** [features] as a text style's `fontFeatureSettings`; a single one is its [tag]. */
        fun settingsOf(features: Iterable<PanelFontFeature>): String =
            features.joinToString { feature -> feature.tag }
    }
}
