package com.lux.app.feature.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.feature.components.AppFooter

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
 * Bar plus footer, drawn above the page content. The bar floats 20 above the
 * system navigation area; the footer (Menu only) sits just above the bar.
 */
@Composable
fun LuxBottomChrome(
    chrome: BottomChromeState,
    selectedTab: TopLevelTab,
    showFooter: Boolean,
    animationsEnabled: Boolean,
    onTabSelected: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
    keyboardVisible: Boolean = false,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(modifier = modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = showFooter && !keyboardVisible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = navBottom +
                        RedesignDimens.bottomBarBottom +
                        RedesignDimens.bottomBarHeight +
                        10.dp,
                ),
            enter = fadeIn(animationSpec = tween(durationMillis = 300, delayMillis = 240)),
            exit = fadeOut(animationSpec = tween(durationMillis = 140)),
        ) {
            AppFooter(modifier = Modifier.fillMaxWidth())
        }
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
