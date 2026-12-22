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
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.clip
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
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxShapes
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

    Box(modifier = modifier.fillMaxWidth()) {
        // The dark dock. It extends behind the gesture area.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = LuxDimens.bottomBarMaxWidth)
                .fillMaxWidth()
                .padding(top = LuxDimens.archRise)
                .clip(LuxShapes.bottomBar)
                .background(colors.navSurface),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(LuxDimens.bottomBarHeight),
            )
        }

        // The raised arch and the tabs sit above the dock.
        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = LuxDimens.bottomBarMaxWidth)
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(LuxDimens.archRise + LuxDimens.bottomBarHeight),
        ) {
            val tabWidth = maxWidth / tabs.size
            val tabWidthPx = with(density) { tabWidth.toPx() }
            val archRisePx = with(density) { LuxDimens.archRise.toPx() }
            val outlinePx = with(density) { LuxDimens.archOutlineWidth.toPx() }
            // At the first and last tab the arch is as wide as the tab, minus the outline,
            // so it sits on the bar edge without being clipped.
            val archWidthPx = minOf(
                with(density) { LuxDimens.archWidth.toPx() },
                (tabWidthPx - outlinePx).coerceAtLeast(outlinePx),
            )
            val outlineExtendPx = with(density) { LuxDimens.archOutlineExtend.toPx() }
            val dividerTopPx = with(density) { LuxDimens.dividerTop.toPx() }
            val dividerBottomPx = with(density) { LuxDimens.dividerBottom.toPx() }
            val dividerWidthPx = with(density) { LuxDimens.dividerWidth.toPx() }
            val dividerClearancePx = with(density) { LuxDimens.dividerClearance.toPx() }
            val dividerFadePx = with(density) { LuxDimens.dividerFadeDistance.toPx() }

            val targetCenter = tabWidthPx * (selectedTab.ordinal + 0.5f)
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

            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = archCenter.value
                val left = center - archWidthPx / 2f
                val right = center + archWidthPx / 2f
                val radius = archWidthPx / 2f
                val totalHeight = size.height
                val arcTop = archRisePx
                val arcBottom = arcTop + archWidthPx
                val arcRect = Rect(left = left, top = arcTop, right = right, bottom = arcBottom)

                // Filled arch. The fill continues into the bar, so both read as one shape.
                val archPath = Path().apply {
                    moveTo(left, totalHeight)
                    lineTo(left, arcTop + radius)
                    arcTo(arcRect, startAngleDegrees = 180f, sweepAngleDegrees = 180f, forceMoveTo = false)
                    lineTo(right, totalHeight)
                    close()
                }
                drawPath(path = archPath, color = colors.navSurface)

                // Outline: sides and rounded top only. It ends a little below the bar's top edge.
                val outlinePath = Path().apply {
                    moveTo(left, arcTop + radius + outlineExtendPx)
                    lineTo(left, arcTop + radius)
                    arcTo(arcRect, startAngleDegrees = 180f, sweepAngleDegrees = 180f, forceMoveTo = false)
                    lineTo(right, arcTop + radius + outlineExtendPx)
                }
                drawPath(
                    path = outlinePath,
                    color = colors.navArchOutline,
                    style = Stroke(
                        width = outlinePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                // Dividers fade when the arch passes over them.
                for (boundary in 1 until tabs.size) {
                    val x = tabWidthPx * boundary
                    val distance = abs(x - center)
                    val alpha = ((distance - (archWidthPx / 2f + dividerClearancePx)) / dividerFadePx)
                        .coerceIn(0f, 1f)
                    if (alpha > 0f) {
                        drawLine(
                            color = colors.navDivider.copy(alpha = 0.7f * alpha),
                            start = Offset(x, arcTop + dividerTopPx),
                            end = Offset(x, arcTop + dividerBottomPx),
                            strokeWidth = dividerWidthPx,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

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
