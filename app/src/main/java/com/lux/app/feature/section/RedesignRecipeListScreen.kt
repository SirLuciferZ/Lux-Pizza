package com.lux.app.feature.section

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.domain.model.Recipe
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.redesign.AllRecipesChip
import com.lux.app.feature.redesign.HeaderProgress
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeFiltersSaver
import com.lux.app.feature.redesign.RedesignEmptyState
import com.lux.app.feature.redesign.RedesignHeaderScaffold
import com.lux.app.feature.redesign.RedesignLoadErrorState
import com.lux.app.feature.redesign.RedesignLoadingState
import com.lux.app.feature.redesign.RedesignPhotoCard
import com.lux.app.feature.redesign.RedesignSubPageHeader
import com.lux.app.feature.redesign.SearchPopupContent
import com.lux.app.feature.redesign.SearchPopupRow
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.recipeCountLabel
import com.lux.app.feature.redesign.recipeMeta
import com.lux.app.feature.redesign.reasonLabel
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.redesign.redesignHazeSource
import com.lux.app.feature.redesign.rememberRecipeImageModel
import com.lux.app.feature.redesign.sortRecipes
import com.lux.app.feature.redesign.subPageHeaderMetrics

/**
 * History and My recipes: the All recipes layout with a different title, subtitle, search
 * placeholder and empty texts. Cards open the recipe; long press opens the action sheet.
 */
@Composable
fun RedesignRecipeListScreen(
    state: SectionUiState,
    title: String,
    searchPlaceholder: String,
    emptyTitle: String,
    emptyBody: String,
    emptyIcon: ImageVector?,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onLongClick: (Recipe) -> Unit,
    onSeeAllResults: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(chrome.nestedScrollConnection),
    ) {
        when {
            state.isLoading -> RedesignLoadingState(modifier = Modifier.fillMaxSize())
            state.loadFailed && state.allRecipes.isEmpty() ->
                RedesignLoadErrorState(modifier = Modifier.fillMaxSize())
            else -> RedesignRecipeListContent(
                state = state,
                title = title,
                searchPlaceholder = searchPlaceholder,
                emptyTitle = emptyTitle,
                emptyBody = emptyBody,
                emptyIcon = emptyIcon,
                onBack = onBack,
                onRecipeClick = onRecipeClick,
                onQueryChange = onQueryChange,
                onLongClick = onLongClick,
                onSeeAllResults = onSeeAllResults,
            )
        }
    }
}

@Composable
private fun RedesignRecipeListContent(
    state: SectionUiState,
    title: String,
    searchPlaceholder: String,
    emptyTitle: String,
    emptyBody: String,
    emptyIcon: ImageVector?,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onLongClick: (Recipe) -> Unit,
    onSeeAllResults: (String) -> Unit,
) {
    val colors = RedesignTheme.colors
    val actionsLabel = stringResource(R.string.redesign_recipe_actions_cd)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current
    val metrics = subPageHeaderMetrics(1)
    val topPadding = headerTopPadding()
    val headerHeightPx = with(density) { metrics.headerHeight.toPx() }
    val scrollOffset = remember(gridState, headerHeightPx) {
        {
            headerScrollOffsetPx(
                firstVisibleItemIndex = gridState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = gridState.firstVisibleItemScrollOffset,
                headerHeightPx = headerHeightPx,
            )
        }
    }
    var filters by rememberSaveable(stateSaver = RecipeFiltersSaver) {
        mutableStateOf(RecipeFilters())
    }
    var filterOpen by remember { mutableStateOf(false) }
    val feed = remember(state.recipes, filters) {
        sortRecipes(state.recipes.filter { filters.matches(it) }, filters.sort)
    }
    val selectedChip = chipFor(filters.type)
    val subtitle = recipeCountLabel(feed.size)
    val searching = state.query.isNotBlank()
    val popup = SearchPopupContent(
        rows = if (searching) {
            feed.take(4).map { recipe -> SearchPopupRow.RecipeRow(recipe) { onRecipeClick(recipe.id) } }
        } else {
            emptyList()
        },
        total = if (searching) feed.size else 0,
        correction = if (searching) state.correction else null,
        onSeeAll = { onSeeAllResults(state.query) },
        onCorrection = onQueryChange,
    )

    RedesignHeaderScaffold(
        metrics = metrics,
        scrollOffsetPx = scrollOffset,
        showBack = true,
        showPlus = false,
        onBack = onBack,
        onPlusClick = null,
        query = state.query,
        onQueryChange = onQueryChange,
        searchPlaceholder = searchPlaceholder,
        filterActive = !filters.isDefault,
        onFilterClick = { filterOpen = true },
        filterOpen = filterOpen,
        filters = filters,
        onApplyFilters = {
            filters = it
            filterOpen = false
        },
        onDismissFilter = { filterOpen = false },
        popup = popup,
        modifier = Modifier.background(colors.background),
    ) { progress: HeaderProgress, setFilterAnchor ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .redesignHazeSource(),
            horizontalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
            contentPadding = PaddingValues(bottom = bottomClearance),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                RedesignSubPageHeader(
                    title = title,
                    subtitle = subtitle,
                    progress = progress,
                    query = state.query,
                    onQueryChange = onQueryChange,
                    searchPlaceholder = searchPlaceholder,
                    filterActive = !filters.isDefault,
                    onFilterClick = { filterOpen = true },
                    onFilterBounds = setFilterAnchor,
                    onBack = onBack,
                    topPadding = topPadding,
                )
            }

            item(key = "chips", span = { GridItemSpan(maxLineSpan) }) {
                AllRecipesChipsRow(
                    selected = selectedChip,
                    onSelected = { chip -> filters = filters.copy(type = chip.type) },
                    modifier = Modifier.padding(
                        top = RedesignDimens.chipsTop,
                        bottom = RedesignDimens.chipsBottom,
                    ),
                )
            }

            if (feed.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    val noRecipes = state.allRecipes.isEmpty()
                    RedesignEmptyState(
                        title = if (noRecipes) emptyTitle else stringResource(R.string.redesign_empty_search_title),
                        body = if (noRecipes) emptyBody else stringResource(R.string.redesign_empty_search_body),
                        icon = if (noRecipes && emptyIcon != null) emptyIcon else Icons.Rounded.SearchOff,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                    )
                }
            } else {
                itemsIndexed(
                    items = feed,
                    key = { _, recipe -> recipe.id },
                ) { index, recipe ->
                    RedesignPhotoCard(
                        title = recipeTitle(recipe.name, uppercase = false),
                        meta = recipeMeta(recipe),
                        imageModel = rememberRecipeImageModel(recipe),
                        placeholderKind = recipe.kind,
                        placeholderSeed = recipe.id,
                        onClick = { onRecipeClick(recipe.id) },
                        onLongClick = { onLongClick(recipe) },
                        longClickLabel = actionsLabel,
                        reason = reasonLabel(state.reasons[recipe.id]),
                        highlightQuery = state.query.takeIf { it.isNotBlank() },
                        modifier = Modifier
                            .padding(
                                top = if (index < 2) 0.dp else RedesignDimens.cardGap,
                                start = if (index % 2 == 0) RedesignDimens.pageHorizontal else 0.dp,
                                end = if (index % 2 == 1) RedesignDimens.pageHorizontal else 0.dp,
                            )
                            .height(RedesignDimens.allRecipesCardHeight),
                    )
                }
            }
        }
    }
}
