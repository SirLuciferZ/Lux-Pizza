package com.lux.app.feature.recipe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.components.LoadErrorState
import com.lux.app.feature.components.LoadingState
import com.lux.app.feature.components.RecipeGrid
import com.lux.app.feature.navigation.BottomChromeState
import java.util.Locale
import kotlin.math.roundToInt

/** Which full recipe list to show. */
enum class RecipeListKind {
    /** All related recipes of one recipe (YOU MIGHT ALSO LIKE). */
    RELATED,

    /** All recipes that use one made ingredient (USED IN). */
    USED_IN,
}

@Composable
fun RecipeListRoute(
    kind: RecipeListKind,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: RecipeListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RecipeListScreen(
        state = state,
        title = stringResource(
            when (kind) {
                RecipeListKind.RELATED -> R.string.recipe_you_might_also_like
                RecipeListKind.USED_IN -> R.string.recipe_used_in
            },
        ),
        onBack = onBack,
        onRecipeClick = onRecipeClick,
        chrome = chrome,
        modifier = modifier,
    )
}

/**
 * Full list page for a recipe row: top bar with back and LUX, the row title, then the same
 * recipe grid used by the section page with every recipe in the row.
 */
@Composable
fun RecipeListScreen(
    state: RecipeListUiState,
    title: String,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val gridState = rememberLazyGridState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance

    Box(
        modifier = modifier
            .nestedScroll(chrome.nestedScrollConnection)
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
                else -> BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val contentWidth = minOf(maxWidth, LuxDimens.contentMaxWidth)
                    val availableWidth = contentWidth - LuxDimens.gridHorizontal * 2
                    val columns = (
                        (availableWidth + LuxDimens.gridGapHorizontal) /
                            (LuxDimens.gridColumnTargetWidth + LuxDimens.gridGapHorizontal)
                        ).roundToInt().coerceIn(
                        LuxDimens.gridColumnsMin,
                        LuxDimens.gridColumnsMax,
                    )
                    Column(
                        modifier = Modifier
                            .widthIn(max = LuxDimens.contentMaxWidth)
                            .fillMaxWidth(),
                    ) {
                        Text(
                            text = title.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.topBarContent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                start = LuxDimens.pageTitleHorizontal,
                                end = LuxDimens.pageTitleEnd,
                                top = LuxDimens.pageTitleTop,
                                bottom = LuxDimens.pageTitleToSearch,
                            ),
                        )
                        RecipeGrid(
                            recipes = state.recipes,
                            columns = columns,
                            onRecipeClick = onRecipeClick,
                            animationsEnabled = animationsEnabled,
                            state = gridState,
                            contentPadding = PaddingValues(
                                start = LuxDimens.gridHorizontal,
                                end = LuxDimens.gridHorizontal,
                                bottom = bottomClearance,
                            ),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
