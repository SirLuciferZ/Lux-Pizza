package com.lux.app.feature.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.feature.components.AppFooter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Hoisted state for the bottom bar and the footer.
 *
 * On sub-pages the bar and the footer hide when the user scrolls down and come back
 * when the user scrolls up. They always show again on a new page, a tab switch, back,
 * and when the keyboard closes. With "Remove animations" the change is a snap. With
 * TalkBack touch exploration on, the bar stays in place.
 */
@Stable
class BottomChromeState(
    private val animationsEnabled: Boolean,
    private val thresholdPx: Float,
    private val hideOnScrollEnabled: Boolean,
    private val scope: CoroutineScope,
) {
    private val hiddenOffset = Animatable(0f)
    private var scrollAccum = 0f

    var scrollHidden by mutableStateOf(false)
        private set
    var keyboardVisible by mutableStateOf(false)
        private set

    /** 0 = fully shown, 1 = fully moved down behind the bottom edge of the screen. */
    val hiddenFraction: Float
        get() = if (keyboardVisible) 1f else hiddenOffset.value

    /** Shows the bar and the footer again. */
    fun show() {
        scrollAccum = 0f
        scrollHidden = false
        scope.launch {
            if (animationsEnabled) {
                hiddenOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = SHOW_MILLIS, easing = FastOutSlowInEasing),
                )
            } else {
                hiddenOffset.snapTo(0f)
            }
        }
    }

    fun onKeyboardVisible(visible: Boolean) {
        if (keyboardVisible == visible) return
        keyboardVisible = visible
        scrollAccum = 0f
        if (!visible) {
            scrollHidden = false
            scope.launch { hiddenOffset.snapTo(0f) }
        }
    }

    private fun hide() {
        scrollAccum = 0f
        scrollHidden = true
        scope.launch {
            if (animationsEnabled) {
                hiddenOffset.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = HIDE_MILLIS, easing = FastOutSlowInEasing),
                )
            } else {
                hiddenOffset.snapTo(1f)
            }
        }
    }

    /** [delta] is in pixels. Negative means the content scrolls down (toward the end of the list). */
    fun onScroll(delta: Float) {
        if (!hideOnScrollEnabled || keyboardVisible || delta == 0f) return
        if (scrollHidden) {
            // Wait for enough upward scroll before the bar comes back.
            if (delta < 0f) {
                scrollAccum = 0f
                return
            }
            scrollAccum += delta
            if (scrollAccum > thresholdPx) {
                scrollAccum = 0f
                show()
            }
        } else {
            // Wait for enough downward scroll before the bar hides.
            if (delta > 0f) {
                scrollAccum = 0f
                return
            }
            scrollAccum += delta
            if (scrollAccum < -thresholdPx) hide()
        }
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (consumed.y != 0f) onScroll(consumed.y)
            return Offset.Zero
        }
    }

    private companion object {
        const val SHOW_MILLIS = 220
        const val HIDE_MILLIS = 200
    }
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
 * Bar plus footer, drawn above the page content. The whole strip moves down together,
 * so the footer stays in sync with the bar and rests just above the gesture area.
 */
@Composable
fun LuxBottomChrome(
    chrome: BottomChromeState,
    selectedTab: TopLevelTab,
    showFooter: Boolean,
    animationsEnabled: Boolean,
    onTabSelected: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    // The bar includes the bottom navigation inset, so the whole bar must move down by
    // its full height to leave the screen.
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val travelPx = with(density) {
        (LuxDimens.archRise + LuxDimens.bottomBarHeight + bottomInset).toPx()
    }
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val fraction = chrome.hiddenFraction
                    translationY = travelPx * fraction
                    alpha = 1f - LuxDimens.bottomChromeFade * fraction
                },
        ) {
            AnimatedVisibility(
                visible = showFooter,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        bottom = LuxDimens.archRise +
                            LuxDimens.bottomBarHeight +
                            LuxDimens.footerGap,
                    ),
                enter = fadeIn(
                    animationSpec = tween(durationMillis = 300, delayMillis = 240),
                ),
                exit = fadeOut(animationSpec = tween(durationMillis = 140)),
            ) {
                AppFooter(modifier = Modifier.fillMaxWidth())
            }
            LuxBottomBar(
                selectedTab = selectedTab,
                animationsEnabled = animationsEnabled,
                onTabSelected = onTabSelected,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
