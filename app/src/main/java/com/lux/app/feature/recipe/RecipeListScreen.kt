package com.lux.app.feature.recipe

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.section.AllRecipesChipsRow
import com.lux.app.feature.section.chipFor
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
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.redesign.redesignHazeSource
import com.lux.app.feature.redesign.rememberRecipeImageModel
import com.lux.app.feature.redesign.rememberRecipeLongClick
import com.lux.app.feature.redesign.subPageHeaderMetrics

/** Which full recipe list to show. */
enum class RecipeListKind {
    /** All related recipes of one recipe (YOU MIGHT ALSO LIKE). */
    RELATED,
}

@Composable
fun RecipeListRoute(
    kind: RecipeListKind,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onSeeAllResults: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: RecipeListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RecipeListScreen(
        state = state,
        title = stringResource(R.string.redesign_you_might_also_like_title),
        onBack = onBack,
        onRecipeClick = onRecipeClick,
        onSeeAllResults = onSeeAllResults,
        chrome = chrome,
        modifier = modifier,
    )
}

/**
 * Full list page for a recipe row: same layout as All recipes — red header with back, the
 * two-line row title, count, search and filter, type chips and a 2-column grid of 210-high
 * photo cards.
 */
@Composable
fun RecipeListScreen(
    state: RecipeListUiState,
    title: String,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onSeeAllResults: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        when {
            state.isLoading -> RedesignLoadingState(modifier = Modifier.fillMaxSize())
            state.loadFailed -> RedesignLoadErrorState(modifier = Modifier.fillMaxSize())
            else -> RecipeListContent(
                state = state,
                title = title,
                onBack = onBack,
                onRecipeClick = onRecipeClick,
                onSeeAllResults = onSeeAllResults,
                chrome = chrome,
            )
        }
    }
}

@Composable
private fun RecipeListContent(
    state: RecipeListUiState,
    title: String,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onSeeAllResults: (String) -> Unit,
    chrome: BottomChromeState,
) {
    val colors = RedesignTheme.colors
    val chooseCategories = stringResource(R.string.cd_choose_categories)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current
    val metrics = subPageHeaderMetrics(2)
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
    var query by rememberSaveable { mutableStateOf("") }
    var filters by rememberSaveable(stateSaver = RecipeFiltersSaver) {
        mutableStateOf(RecipeFilters())
    }
    var filterOpen by remember { mutableStateOf(false) }
    val feed = remember(state.recipes, query, filters) {
        val needle = query.trim()
        state.recipes.filter { recipe ->
            filters.matches(recipe) &&
                (needle.isEmpty() || recipe.name.contains(needle, ignoreCase = true))
        }
    }
    val selectedChip = chipFor(filters.type)
    val searchPlaceholder = stringResource(R.string.redesign_search_all_recipes)
    val subtitle = recipeCountLabel(feed.size)
    val searching = query.isNotBlank()
    val popup = SearchPopupContent(
        rows = if (searching) {
            feed.take(4).map { recipe -> SearchPopupRow.RecipeRow(recipe) { onRecipeClick(recipe.id) } }
        } else {
            emptyList()
        },
        total = if (searching) feed.size else 0,
        onSeeAll = { onSeeAllResults(query) },
        onCorrection = { query = it },
    )

    RedesignHeaderScaffold(
        metrics = metrics,
        scrollOffsetPx = scrollOffset,
        showBack = true,
        showPlus = false,
        onBack = onBack,
        onPlusClick = null,
        query = query,
        onQueryChange = { query = it },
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
                .nestedScroll(chrome.nestedScrollConnection)
                .redesignHazeSource(),
            horizontalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
            contentPadding = PaddingValues(bottom = bottomClearance),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                RedesignSubPageHeader(
                    title = title,
                    subtitle = subtitle,
                    progress = progress,
                    query = query,
                    onQueryChange = { query = it },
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
                    val noRecipes = state.recipes.isEmpty()
                    RedesignEmptyState(
                        title = stringResource(
                            if (noRecipes) R.string.section_empty_title else R.string.redesign_empty_search_title,
                        ),
                        body = stringResource(
                            if (noRecipes) R.string.section_empty_body else R.string.redesign_empty_search_body,
                        ),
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
                        onLongClick = rememberRecipeLongClick(recipe),
                        longClickLabel = chooseCategories,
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
