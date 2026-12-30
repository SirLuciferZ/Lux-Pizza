package com.lux.app.feature.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * In-screen overlays (the search popup and filter popups) that are drawn in the page window
 * rather than in a dialog window. While any of them is open the tab swipe gesture stays off.
 */
@Stable
class OverlayBlockers {
    private val open = mutableStateMapOf<Any, Boolean>()

    val anyOpen: Boolean get() = open.isNotEmpty()

    fun update(owner: Any, isOpen: Boolean) {
        if (isOpen) open[owner] = true else open.remove(owner)
    }
}

val LocalOverlayBlockers = staticCompositionLocalOf<OverlayBlockers?> { null }
