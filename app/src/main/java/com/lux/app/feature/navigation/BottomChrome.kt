package com.lux.app.feature.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection

/**
 * Hoisted state for the bottom chrome.
 *
 * The redesigned bottom bar never hides on scroll, so the scroll connection is a
 * no-op kept for the screens that still attach it. The footer still shows on the
 * Menu tab above the bar.
 */
@Stable
class BottomChromeState {
    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {}

    fun show() = Unit

    fun onKeyboardVisible(visible: Boolean) = Unit
}

/** Asks a tab root to scroll back to the top when the selected tab is tapped again. */
@Stable
class ScrollToTopRequests {
    var tab by mutableStateOf<TopLevelTab?>(null)
        private set
    var count by mutableIntStateOf(0)
        private set

    fun request(tab: TopLevelTab) {
        this.tab = tab
        count += 1
    }
}

/** Runs [onScrollToTop] only for a new request made for [tab], never on a plain re-entry. */
@Composable
fun ScrollToTopEffect(
    requests: ScrollToTopRequests,
    tab: TopLevelTab,
    animationsEnabled: Boolean,
    onScrollToTop: suspend (animated: Boolean) -> Unit,
) {
    var handled by remember { mutableIntStateOf(requests.count) }
    LaunchedEffect(requests.count, requests.tab) {
        if (requests.tab == tab && requests.count != handled) {
            handled = requests.count
            onScrollToTop(animationsEnabled)
        }
    }
}

/**
 * Bar drawn above the page content. The bar floats 20 above the system navigation area.
 */
@Composable
fun LuxBottomChrome(
    chrome: BottomChromeState,
    selectedTab: TopLevelTab,
    animationsEnabled: Boolean,
    onTabSelected: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
    keyboardVisible: Boolean = false,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        if (!keyboardVisible) {
            LuxBottomBar(
                selectedTab = selectedTab,
                animationsEnabled = animationsEnabled,
                onTabSelected = onTabSelected,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
