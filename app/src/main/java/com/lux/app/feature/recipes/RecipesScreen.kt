package com.lux.app.feature.recipes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.components.EmptyState
import com.lux.app.feature.components.LoadErrorState
import com.lux.app.feature.components.LoadingState
import com.lux.app.feature.components.RecipeSection
import com.lux.app.domain.ingredient.MadeIngredientCatalog
import com.lux.app.feature.ingredient.MadeIngredientsRow
import com.lux.app.feature.navigation.ScrollToTopEffect
import com.lux.app.feature.navigation.ScrollToTopRequests
import com.lux.app.feature.navigation.TopLevelTab

@Composable
fun RecipesRoute(
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onIngredientClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
    viewModel: RecipesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RecipesScreen(
        state = uiState,
        onBack = onBack,
        onRecipeClick = onRecipeClick,
        onIngredientClick = onIngredientClick,
        onSectionMore = onSectionMore,
        scrollToTop = scrollToTop,
        modifier = modifier,
    )
}

/**
 * Recipes tab: shared top bar with back, then one row per section that has `showOnRecipes = true`
 * in the JSON. The rows scroll vertically and clear the bottom bar.
 */
@Composable
fun RecipesScreen(
    state: RecipesUiState,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onIngredientClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        val showFallback = state.isLoading || state.loadFailed || state.sections.isEmpty()
        if (showFallback) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                        ),
                    ),
            ) {
                val topProgress = rememberEntranceProgress(
                    key = "top_bar",
                    enabled = animationsEnabled,
                    index = 0,
                    stepMillis = 80L,
                )
                AppTopBar(
                    modifier = Modifier.entranceTransform(topProgress),
                    showBack = true,
                    onBack = onBack,
                    animationsEnabled = animationsEnabled,
                )
                when {
                    state.isLoading -> LoadingState(
                        animationsEnabled = animationsEnabled,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    state.loadFailed -> LoadErrorState(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    else -> Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyState(
                            title = stringResource(R.string.section_empty_title),
                            body = stringResource(R.string.section_empty_body),
                            icon = Icons.Rounded.LocalPizza,
                            modifier = Modifier
                                .padding(horizontal = LuxDimens.placeholderHorizontal)
                                .padding(bottom = LuxDimens.bottomBarHeight + LuxDimens.archRise),
                        )
                    }
                }
            }
        } else {
            RecipesContent(
                sections = state.sections,
                animationsEnabled = animationsEnabled,
                onBack = onBack,
                onRecipeClick = onRecipeClick,
                onIngredientClick = onIngredientClick,
                onSectionMore = onSectionMore,
                scrollToTop = scrollToTop,
            )
        }
    }
}

@Composable
private fun RecipesContent(
    sections: List<com.lux.app.feature.components.RecipeSectionUi>,
    animationsEnabled: Boolean,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onIngredientClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance
    val listState = rememberLazyListState()

    ScrollToTopEffect(scrollToTop, TopLevelTab.RECIPES, animationsEnabled) { animated ->
        if (animated) listState.animateScrollToItem(0) else listState.scrollToItem(0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                ),
            ),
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
                    showBack = true,
                    onBack = onBack,
                    animationsEnabled = animationsEnabled,
                )
            }

            item(key = "made_ingredients") {
                val progress = rememberEntranceProgress(
                    key = "made_ingredients",
                    enabled = animationsEnabled,
                    index = 0,
                    stepMillis = 90L,
                )
                MadeIngredientsRow(
                    ingredients = MadeIngredientCatalog.all,
                    onIngredientClick = onIngredientClick,
                    animationsEnabled = animationsEnabled,
                    modifier = Modifier
                        .padding(top = LuxDimens.sectionTopFirst)
                        .entranceTransform(progress),
                )
            }

            itemsIndexed(
                items = sections,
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
