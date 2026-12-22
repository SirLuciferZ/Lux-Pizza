package com.lux.app.feature.menu

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.navigation.ScrollToTopEffect
import com.lux.app.feature.navigation.ScrollToTopRequests
import com.lux.app.feature.navigation.TopLevelTab
import java.util.Locale

@Composable
fun MenuRoute(
    onBack: () -> Unit,
    onMenuItemClick: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
) {
    MenuScreen(
        items = MenuItems.all,
        onBack = onBack,
        onItemClick = onMenuItemClick,
        scrollToTop = scrollToTop,
        modifier = modifier,
    )
}

/**
 * Menu tab root. The shared top bar with back, then the data-driven rows.
 * The bar and the footer stay fixed on this page: the list never hides them.
 */
@Composable
fun MenuScreen(
    items: List<MenuItem>,
    onBack: () -> Unit,
    onItemClick: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val listState = rememberLazyListState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance +
        LuxDimens.footerReservedHeight

    ScrollToTopEffect(scrollToTop, TopLevelTab.MENUS, animationsEnabled) { animated ->
        if (animated) listState.animateScrollToItem(0) else listState.scrollToItem(0)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                ),
        ) {
            AppTopBar(
                showBack = true,
                onBack = onBack,
                animationsEnabled = animationsEnabled,
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                // Phones fill the screen. Tablets and landscape keep a centered column.
                val listWidth = minOf(maxWidth, LuxDimens.menuListMaxWidth)
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .width(listWidth)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(
                        top = LuxDimens.menuTop,
                        bottom = bottomClearance,
                    ),
                ) {
                    itemsIndexed(
                        items = items,
                        key = { _, item -> item.id },
                    ) { index, item ->
                        MenuRow(
                            index = index,
                            item = item,
                            animationsEnabled = animationsEnabled,
                            onClick = { onItemClick(item.route) },
                        )
                        if (index < items.lastIndex) {
                            MenuDivider(
                                index = index,
                                animationsEnabled = animationsEnabled,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    index: Int,
    item: MenuItem,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val active = pressed && animationsEnabled
    val pressScale by animateFloatAsState(
        targetValue = if (active) LuxDimens.menuRowPressScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "menuRowScale",
    )
    val nudge by animateDpAsState(
        targetValue = if (active) LuxDimens.menuRowNudge else 0.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "menuRowNudge",
    )
    val entrance = rememberEntranceProgress(
        key = "menu_${item.id}",
        enabled = animationsEnabled,
        index = index,
        stepMillis = LuxDimens.menuRowStaggerMillis,
        durationMillis = 340,
    )
    val nudgePx = with(density) { nudge.toPx() }
    val slidePx = with(density) { LuxDimens.menuRowEntranceOffset.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = LuxDimens.menuRowHeight)
            .graphicsLayer {
                alpha = entrance
                translationX = -(1f - entrance) * slidePx
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = stringResource(item.titleRes).uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.displayMedium,
            color = colors.topBarContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = LuxDimens.menuRowTextInset,
                    end = LuxDimens.menuRowEnd,
                )
                .graphicsLayer { translationX = nudgePx },
        )
    }
}

@Composable
private fun MenuDivider(
    index: Int,
    animationsEnabled: Boolean,
) {
    val colors = LuxTheme.colors
    val progress = rememberEntranceProgress(
        key = "menu_divider_$index",
        enabled = animationsEnabled,
        index = index,
        stepMillis = LuxDimens.menuRowStaggerMillis,
        durationMillis = 300,
        baseDelayMillis = 90L,
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = LuxDimens.menuDividerInset,
                end = LuxDimens.menuDividerInset,
            )
            .height(LuxDimens.menuDividerHeight)
            .graphicsLayer {
                scaleX = progress
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .background(colors.topBarContent.copy(alpha = LuxDimens.menuDividerAlpha)),
    )
}
