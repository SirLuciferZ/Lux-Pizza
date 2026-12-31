package com.lux.app.feature.navigation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * The tab reached by a horizontal swipe from [current]. In English a left swipe goes to the next
 * tab in the bottom-bar order (Menu → Saved → Home → Recipes → Learn) and a right swipe to the
 * previous one. In Persian ([rtl], taken from the app language) the bar is mirrored, so the
 * gesture follows the pager: a right swipe goes to the next tab (Home → Recipes) and a left swipe
 * to the previous one (Home → Saved). Null past the first or last tab.
 */
fun tabAfterSwipe(current: TopLevelTab, swipeLeft: Boolean, rtl: Boolean = false): TopLevelTab? {
    val step = if (swipeLeft != rtl) 1 else -1
    return TopLevelTab.entries.getOrNull(current.ordinal + step)
}

/** True for a left swipe, false for a right swipe, null when the gesture is too short and slow. */
internal fun swipeLeftDecision(
    totalDx: Float,
    velocityX: Float,
    distanceThreshold: Float,
    velocityThreshold: Float,
): Boolean? = when {
    abs(totalDx) >= distanceThreshold -> totalDx < 0f
    abs(velocityX) >= velocityThreshold -> velocityX < 0f
    else -> null
}

/** Distance or fling speed that switches to the next tab. */
object TabSwipeThresholds {
    val distance = 72.dp
    val velocity = 420.dp
}

/**
 * Horizontal swipe on the root screens of the main tabs. While the gesture is undecided it only
 * observes: any pointer change a child consumed (horizontal rows, carousels, chips, photo pagers,
 * vertical scroll) cancels the swipe. Once a horizontal swipe is recognised, the remaining moves
 * are consumed ahead of the children so a pressed card cancels its tap instead of opening on
 * release; taps and vertical scrolling never reach that point.
 */
@Composable
fun rememberTabSwipeModifier(
    enabled: Boolean,
    onSwipe: (swipeLeft: Boolean) -> Unit,
): Modifier {
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val density = LocalDensity.current
    val distanceThreshold = with(density) { TabSwipeThresholds.distance.toPx() }
    val velocityThreshold = with(density) { TabSwipeThresholds.velocity.toPx() }
    return Modifier.pointerInput(enabled, distanceThreshold, velocityThreshold) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val pointerId = down.id
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            var totalDx = 0f
            var totalDy = 0f
            var horizontal = false
            var cancelled = false
            while (true) {
                val event = awaitPointerEvent(
                    if (horizontal) PointerEventPass.Initial else PointerEventPass.Final
                )
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                val dx = change.position.x - change.previousPosition.x
                val dy = change.position.y - change.previousPosition.y
                if (dx != 0f || dy != 0f) {
                    if (change.isConsumed) {
                        cancelled = true
                        break
                    }
                    if (horizontal) change.consume()
                    totalDx += dx
                    totalDy += dy
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (!horizontal &&
                        abs(totalDx) > viewConfiguration.touchSlop &&
                        abs(totalDx) > abs(totalDy)
                    ) {
                        horizontal = true
                    }
                }
                if (!change.pressed) break
            }
            if (cancelled || !horizontal) return@awaitEachGesture
            val velocityX = tracker.calculateVelocity().x
            val swipeLeft = swipeLeftDecision(totalDx, velocityX, distanceThreshold, velocityThreshold)
                ?: return@awaitEachGesture
            currentOnSwipe(swipeLeft)
        }
    }
}
