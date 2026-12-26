package com.lux.app.feature.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import java.util.Locale
import kotlin.math.abs

@Composable
fun LuxBottomBar(
    selectedTab: TopLevelTab,
    animationsEnabled: Boolean,
    onTabSelected: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val density = LocalDensity.current
    val tabs = TopLevelTab.entries
    // The bar runs through the gesture area to the physical screen edge, so its height
    // includes the bottom navigation inset. In landscape the navigation bar can sit on a side
    // instead, so the bar keeps clear of it on the left and right.
    val navigationBars = WindowInsets.navigationBars
    val bottomInset = navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(navigationBars.only(WindowInsetsSides.Horizontal))
                .widthIn(max = LuxDimens.bottomBarMaxWidth)
                .fillMaxWidth()
                .height(LuxDimens.archRise + LuxDimens.bottomBarHeight + bottomInset),
        ) {
            val barTopPx = with(density) { LuxDimens.archRise.toPx() }
            val cornerPx = with(density) { LuxDimens.bottomBarCorner.toPx() }
            val archWidthPx = with(density) { LuxDimens.archWidth.toPx() }
            val outlinePx = with(density) { LuxDimens.archOutlineWidth.toPx() }
            val dividerTopPx = with(density) { LuxDimens.dividerTop.toPx() }
            val dividerBottomPx = with(density) { LuxDimens.dividerBottom.toPx() }
            val dividerWidthPx = with(density) { LuxDimens.dividerWidth.toPx() }
            val dividerClearancePx = with(density) { LuxDimens.dividerClearance.toPx() }
            val dividerFadePx = with(density) { LuxDimens.dividerFadeDistance.toPx() }

            val tabWidth = maxWidth / tabs.size
            val tabWidthPx = with(density) { tabWidth.toPx() }
            // The first and last tabs move the arch inward, so it is never cut by the screen edge.
            val widthPx = with(density) { maxWidth.toPx() }
            val edge = (archWidthPx + outlinePx) / 2f
            val targetCenter = (tabWidthPx * (selectedTab.ordinal + 0.5f)).coerceIn(edge, widthPx - edge)
            val archCenter = remember { Animatable(targetCenter) }

            LaunchedEffect(targetCenter, animationsEnabled) {
                if (animationsEnabled) {
                    archCenter.animateTo(
                        targetValue = targetCenter,
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                } else {
                    archCenter.snapTo(targetCenter)
                }
            }

            // The canvas starts at the top of the arch. The bar top sits archRise below it.
            Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
                val width = size.width
                val height = size.height
                val corner = cornerPx.coerceAtMost(minOf(width / 2f, height / 2f))

                // The dock: rounded top corners, straight sides through the gesture area
                // down to the physical screen edge.
                val dockPath = Path().apply {
                    moveTo(0f, height)
                    lineTo(0f, barTopPx + corner)
                    arcTo(
                        rect = Rect(0f, barTopPx, 2f * corner, barTopPx + 2f * corner),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                    lineTo(width - corner, barTopPx)
                    arcTo(
                        rect = Rect(width - 2f * corner, barTopPx, width, barTopPx + 2f * corner),
                        startAngleDegrees = 270f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                    lineTo(width, height)
                    close()
                }
                drawPath(path = dockPath, color = colors.navSurface)

                // The arch: a full semicircle on top and two straight sides that run down to
                // the screen edge, closed by a thin line. One closed path
                // is used for the fill and for the thin outline, so the arch moves as one piece
                // when the selected tab changes. At the first and last tab the arch is clipped
                // by the screen edge.
                val center = archCenter.value
                val radius = archWidthPx / 2f
                val left = center - radius
                val right = center + radius
                val archTop = 0f
                val circleCenterY = archTop + radius
                val archBottomY = height - outlinePx / 2f
                val archPath = Path().apply {
                    moveTo(left, archBottomY)
                    lineTo(left, circleCenterY)
                    arcTo(
                        rect = Rect(left, archTop, right, archTop + archWidthPx),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false,
                    )
                    lineTo(right, archBottomY)
                    close()
                }
                drawPath(path = archPath, color = colors.navSurface)
                drawPath(
                    path = archPath,
                    color = colors.navArchOutline,
                    style = Stroke(
                        width = outlinePx,
                        cap = StrokeCap.Butt,
                        join = StrokeJoin.Miter,
                    ),
                )

                // Dividers fade when the arch passes over them.
                for (boundary in 1 until tabs.size) {
                    val x = tabWidthPx * boundary
                    val distance = abs(x - center)
                    val alpha = ((distance - (radius + dividerClearancePx)) / dividerFadePx)
                        .coerceIn(0f, 1f)
                    if (alpha > 0f) {
                        drawLine(
                            color = colors.navDivider.copy(alpha = 0.7f * alpha),
                            start = Offset(x, barTopPx + dividerTopPx),
                            end = Offset(x, barTopPx + dividerBottomPx),
                            strokeWidth = dividerWidthPx,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // Icons and labels sit above the gesture area, inside the bar height.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(LuxDimens.archRise + LuxDimens.bottomBarHeight),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val selected = tab == selectedTab
                        val tabLabel = stringResource(tab.labelRes)
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.08f else 0.96f,
                            animationSpec = spring(
                                dampingRatio = 0.7f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            label = "tabIconScale",
                        )
                        val contentTop by animateDpAsState(
                            targetValue = if (selected) {
                                LuxDimens.archRise + LuxDimens.tabSelectedTop
                            } else {
                                LuxDimens.archRise + LuxDimens.tabUnselectedTop
                            },
                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                            label = "tabContentTop",
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .selectable(
                                    selected = selected,
                                    onClick = { onTabSelected(tab) },
                                    role = Role.Tab,
                                    interactionSource = interactionSource,
                                    indication = null,
                                )
                                .semantics { contentDescription = tabLabel },
                        ) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    // Follows the arch where it moved inward at the screen edge.
                                    .offset(
                                        x = if (selected) {
                                            with(density) { (targetCenter - tabWidthPx * (tab.ordinal + 0.5f)).toDp() }
                                        } else {
                                            0.dp
                                        },
                                    )
                                    .padding(
                                        top = contentTop,
                                        start = LuxDimens.tabLabelHorizontal,
                                        end = LuxDimens.tabLabelHorizontal,
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    painter = painterResource(tab.iconRes),
                                    contentDescription = null,
                                    tint = colors.navContent,
                                    modifier = Modifier
                                        .size(LuxDimens.tabIcon)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        },
                                )
                                AnimatedVisibility(
                                    visible = selected,
                                    enter = fadeIn(
                                        animationSpec = tween(durationMillis = 200, delayMillis = 70),
                                    ) + expandVertically(animationSpec = tween(durationMillis = 200)),
                                    exit = fadeOut(animationSpec = tween(durationMillis = 110)) +
                                        shrinkVertically(animationSpec = tween(durationMillis = 140)),
                                ) {
                                    Text(
                                        text = tabLabel.uppercase(Locale.getDefault()),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.navContent,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .padding(top = LuxDimens.tabLabelTop)
                                            .clearAndSetSemantics { },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
