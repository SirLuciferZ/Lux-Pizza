package com.lux.app.feature.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.feature.redesign.glassGradient
import com.lux.app.feature.redesign.glassSurface

/**
 * Floating frosted-glass bottom bar, shared by every page.
 *
 * 34 from each side, 20 above the system navigation area, 66 high, radius 33.
 * Icons only; the selected tab gets a 52 light circle with a dark icon and the
 * circle slides to the new tab. It never hides on scroll.
 */
@Composable
fun LuxBottomBar(
    selectedTab: TopLevelTab,
    animationsEnabled: Boolean,
    onTabSelected: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val tabs = TopLevelTab.entries
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shape = RoundedCornerShape(RedesignDimens.bottomBarRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = RedesignDimens.bottomBarSide,
                end = RedesignDimens.bottomBarSide,
                bottom = navBottom + RedesignDimens.bottomBarBottom,
            )
            .height(RedesignDimens.bottomBarHeight)
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.45f),
            )
            .glassSurface(shape)
            .background(glassGradient())
            .border(1.dp, Color.White.copy(alpha = 0.40f), shape),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val tabWidth = maxWidth / tabs.size
            val circleSize = RedesignDimens.selectedCircle
            val targetX = tabWidth * selectedTab.ordinal + (tabWidth - circleSize) / 2
            val circleX by animateDpAsState(
                targetValue = targetX,
                animationSpec = if (animationsEnabled) {
                    spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                } else {
                    snap()
                },
                label = "selectedCircleX",
            )

            // Soft top highlight inside the glass.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                        ),
                    ),
            )

            // Selected circle: 52 light circle, dark icon.
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = circleX)
                    .size(circleSize)
                    .clip(CircleShape)
                    .background(colors.light),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val selected = tab == selectedTab
                    val label = if (tab == TopLevelTab.BOOKMARKS) {
                        stringResource(R.string.tab_saved)
                    } else {
                        stringResource(tab.labelRes)
                    }
                    val tint by animateColorAsState(
                        targetValue = if (selected) colors.onLight else Color.White,
                        animationSpec = tween(if (animationsEnabled) 180 else 0),
                        label = "tabTint",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = selected,
                                onClick = { onTabSelected(tab) },
                                role = Role.Tab,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            )
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(tab.iconRes),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(RedesignDimens.tabIcon),
                        )
                    }
                }
            }
        }
    }
}
