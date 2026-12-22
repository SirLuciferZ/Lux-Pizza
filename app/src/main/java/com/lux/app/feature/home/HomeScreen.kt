package com.lux.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.components.LoadErrorState
import com.lux.app.feature.components.LoadingState
import com.lux.app.feature.components.RecipeSection
import com.lux.app.feature.navigation.ScrollToTopEffect
import com.lux.app.feature.navigation.ScrollToTopRequests
import com.lux.app.feature.navigation.TopLevelTab

@Composable
fun HomeRoute(
    onRecipeClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state = uiState,
        onRecipeClick = onRecipeClick,
        onSectionMore = onSectionMore,
        scrollToTop = scrollToTop,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onRecipeClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val contentModifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
        )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        when {
            state.isLoading -> LoadingState(
                animationsEnabled = animationsEnabled,
                modifier = contentModifier,
            )
            state.loadFailed && state.sections.isEmpty() -> LoadErrorState(modifier = contentModifier)
            else -> HomeContent(
                state = state,
                animationsEnabled = animationsEnabled,
                onRecipeClick = onRecipeClick,
                onSectionMore = onSectionMore,
                scrollToTop = scrollToTop,
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    animationsEnabled: Boolean,
    onRecipeClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance
    val listState = rememberLazyListState()

    ScrollToTopEffect(scrollToTop, TopLevelTab.HOME, animationsEnabled) { animated ->
        if (animated) listState.animateScrollToItem(0) else listState.scrollToItem(0)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                ),
            ),
    ) {
        // In short landscape windows, shrink the hero so its title and dots stay above the dock.
        val heroWidthLimit: Dp = if (maxHeight < LuxDimens.compactHeightBreakpoint) {
            val room = maxHeight -
                navBottom -
                LuxDimens.bottomBarHeight -
                LuxDimens.archRise -
                LuxDimens.topBarReservedHeight
            (room * LuxDimens.heroAspectRatio).coerceIn(
                LuxDimens.heroMinWidth,
                LuxDimens.heroMaxWidth,
            )
        } else {
            LuxDimens.heroMaxWidth
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = LuxDimens.contentMaxWidth)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = bottomClearance),
            ) {
                item(key = "top_bar") {
                    val progress = rememberEntranceProgress(
                        key = "top_bar",
                        enabled = animationsEnabled,
                        index = 0,
                        stepMillis = 80L,
                    )
                    AppTopBar(
                        modifier = Modifier.entranceTransform(progress),
                        animationsEnabled = animationsEnabled,
                    )
                }

                if (state.heroRecipes.isNotEmpty()) {
                    item(key = "hero") {
                        val progress = rememberEntranceProgress(
                            key = "hero",
                            enabled = animationsEnabled,
                            index = 0,
                            stepMillis = 80L,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = LuxDimens.heroHorizontal)
                                .entranceTransform(progress),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            HeroCarousel(
                                recipes = state.heroRecipes,
                                onRecipeClick = onRecipeClick,
                                animationsEnabled = animationsEnabled,
                                modifier = Modifier
                                    .widthIn(max = heroWidthLimit)
                                    .fillMaxWidth(),
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = state.sections,
                    key = { _, section -> section.id },
                ) { index, section ->
                    val progress = rememberEntranceProgress(
                        key = "section_${section.id}",
                        enabled = animationsEnabled,
                        index = index,
                        stepMillis = 90L,
                    )
                    RecipeSection(
                        section = section,
                        animationsEnabled = animationsEnabled,
                        onMoreClick = { onSectionMore(section.id) },
                        onRecipeClick = onRecipeClick,
                        entranceIndex = index,
                        modifier = Modifier
                            .padding(
                                top = if (index == 0) {
                                    LuxDimens.sectionTopFirst
                                } else {
                                    LuxDimens.sectionTop
                                },
                            )
                            .entranceTransform(progress),
                    )
                }
            }
        }
    }
}
