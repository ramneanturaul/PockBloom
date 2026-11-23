package com.pockbloom.app.core.common

/** Stable identifiers for UI tests. */
object TestTags {
    const val BOTTOM_BAR = "bottom_bar"
    const val QUICK_ADD = "quick_add_button"
    fun tab(route: String) = "tab_$route"
    fun screen(route: String) = "screen_$route"
}
