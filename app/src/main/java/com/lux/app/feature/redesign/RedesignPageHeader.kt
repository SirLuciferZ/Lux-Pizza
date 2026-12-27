package com.lux.app.feature.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType

/** Height of the red header block: top padding, 40 buttons, 16, title lines, 8, subtitle, 22. */
@Composable
fun redHeaderHeight(titleLines: Int): Dp {
    val top = headerTopPadding()
    return top + 40.dp + 16.dp + 42.dp * titleLines.coerceIn(1, 2) + 8.dp + 16.dp + 22.dp
}

/**
 * Scroll progress of the pinned buttons: 0 while the header buttons are at their normal place,
 * 1 once they reach the pinned spot (status bar + 8).
 */
@Composable
fun rememberPinnedProgress(scrollOffsetPx: () -> Float, buttonTop: Dp): () -> Float {
    val density = LocalDensity.current
    val statusBarPx = WindowInsets.statusBars.getTop(density).toFloat()
    val pinnedTopPx = statusBarPx + with(density) { RedesignDimens.glassTop.toPx() }
    val buttonTopPx = with(density) { buttonTop.toPx() }
    val fadePx = with(density) { 16.dp.toPx() }
    val reach = (buttonTopPx - pinnedTopPx).coerceAtLeast(0f)
    val progress = remember(scrollOffsetPx, reach, fadePx) {
        derivedStateOf {
            val start = (reach - fadePx * 0.5f).coerceAtLeast(0f)
            val end = (reach + fadePx * 0.5f).coerceAtLeast(fadePx)
            ((scrollOffsetPx() - start) / (end - start)).coerceIn(0f, 1f)
        }
    }
    return remember(progress) { { progress.value } }
}

/**
 * Page with a scrolling header and a row of round buttons that stays pinned at the top and
 * turns into glass when the header scrolls away. [pinned] is drawn at the pinned spot with
 * alpha = progress; [content] draws the scrolling page (header as its first item).
 */
@Composable
fun RedesignPinnedScaffold(
    scrollOffsetPx: () -> Float,
    buttonTop: Dp,
    modifier: Modifier = Modifier,
    pinned: @Composable (progress: () -> Float) -> Unit,
    content: @Composable (progress: () -> Float) -> Unit,
) {
    val progress = rememberPinnedProgress(scrollOffsetPx, buttonTop)
    val density = LocalDensity.current
    val statusBarPx = WindowInsets.statusBars.getTop(density).toFloat()
    val pinnedTopDp = with(density) {
        (statusBarPx + with(density) { RedesignDimens.glassTop.toPx() }).toDp()
    }
    val visible by remember(progress) { derivedStateOf { progress() > 0.01f } }
    val scrimHeight = with(density) { (statusBarPx + 56.dp.toPx()).toDp() }
    val scrimColor = RedesignTheme.colors.statusBarScrim
    Box(modifier = modifier.fillMaxSize()) {
        content(progress)
        if (visible) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(scrimHeight)
                    .graphicsLayer { alpha = progress() }
                    .background(
                        Brush.verticalGradient(
                            0f to scrimColor.copy(alpha = 0.92f),
                            0.7f to scrimColor.copy(alpha = 0.72f),
                            1f to Color.Transparent,
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(
                        start = RedesignDimens.pageHorizontal,
                        end = RedesignDimens.pageHorizontal,
                        top = pinnedTopDp,
                    )
                    .graphicsLayer { alpha = progress() },
            ) {
                pinned(progress)
            }
        }
    }
}

/**
 * Red header block: #49111C, bottom corners 36, padding 20 sides, 46 top (below the status
 * bar), 22 bottom. Row of 40dp round buttons, 16 below the title 40/900, 8 below the
 * subtitle 13/600 #D2CEC7. The buttons fade out as the pinned glass copies fade in.
 */
@Composable
fun RedesignRedHeader(
    title: String,
    subtitle: String,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    left: @Composable () -> Unit,
    right: (@Composable () -> Unit)? = null,
) {
    val colors = RedesignTheme.colors
    val top = headerTopPadding()
    val shape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.red)
            .padding(start = 20.dp, end = 20.dp, top = top, bottom = 22.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .graphicsLayer { alpha = 1f - progress() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            left()
            Spacer(modifier = Modifier.weight(1f))
            if (right != null) right()
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = RedesignType.pageTitle,
            color = colors.onRed,
            maxLines = 2,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = RedesignType.subtitle,
            color = colors.onRedMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
