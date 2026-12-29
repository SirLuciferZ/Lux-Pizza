package com.lux.app.feature.recipes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.domain.search.RecipeSearch
import com.lux.app.feature.components.MAX_ROW_RECIPES
import com.lux.app.feature.components.rememberSectionTitle
import com.lux.app.feature.navigation.ScrollToTopEffect
import com.lux.app.feature.navigation.ScrollToTopRequests
import com.lux.app.feature.navigation.TopLevelTab
import com.lux.app.feature.redesign.AllRecipesChip
import com.lux.app.feature.redesign.HeaderProgress
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeFiltersSaver
import com.lux.app.feature.redesign.RedesignEmptyState
import com.lux.app.feature.redesign.RedesignHeaderScaffold
import com.lux.app.feature.redesign.RedesignLoadErrorState
import com.lux.app.feature.redesign.RedesignLoadingState
import com.lux.app.feature.redesign.RedesignMoreCard
import com.lux.app.feature.redesign.RedesignPhotoCard
import com.lux.app.feature.redesign.RedesignSectionHeading
import com.lux.app.feature.redesign.RedesignSubPageHeader
import com.lux.app.feature.redesign.SearchPopupContent
import com.lux.app.feature.redesign.SearchPopupRow
import com.lux.app.feature.redesign.dailyQuote
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.reasonLabel
import com.lux.app.feature.redesign.recipeMeta
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.redesign.redesignHazeSource
import com.lux.app.feature.redesign.rememberRecipeImageModel
import com.lux.app.feature.redesign.rememberRecipeLongClick
import com.lux.app.feature.redesign.sentenceCase
import com.lux.app.feature.redesign.sortRecipes
import com.lux.app.feature.redesign.subPageHeaderMetrics
import com.lux.app.feature.section.RecipeFeed
import java.time.LocalDate

@Composable
fun RecipesRoute(
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    onAllRecipes: (AllRecipesChip?) -> Unit,
    onSeeAllResults: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
    viewModel: RecipesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RecipesScreen(
        state = uiState,
        onBack = onBack,
        onRecipeClick = onRecipeClick,
        onSectionMore = onSectionMore,
        onAllRecipes = onAllRecipes,
        onSeeAllResults = onSeeAllResults,
        scrollToTop = scrollToTop,
        modifier = modifier,
    )
}

/**
 * Recipes tab: red header with back, title, a daily quote as subtitle, search and filter, then
 * one row per section: Recommended, Quick bake, Easy options, All recipes, Drinks, Bakery,
 * Desserts, Starters, Side dishes, Food, Dough, Ingredients. Rows scroll vertically and clear
 * the bottom bar. While searching, results show as a 2-column grid of cards.
 */
@Composable
fun RecipesScreen(
    state: RecipesUiState,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    onAllRecipes: (AllRecipesChip?) -> Unit,
    onSeeAllResults: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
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
            state.loadFailed && state.sections.isEmpty() && state.allRecipes.isEmpty() ->
                RedesignLoadErrorState(modifier = Modifier.fillMaxSize())
            else -> RecipesContent(
                state = state,
                onBack = onBack,
                onRecipeClick = onRecipeClick,
                onSectionMore = onSectionMore,
                onAllRecipes = onAllRecipes,
                onSeeAllResults = onSeeAllResults,
                scrollToTop = scrollToTop,
            )
        }
    }
}

@Composable
private fun RecipesContent(
    state: RecipesUiState,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    onAllRecipes: (AllRecipesChip?) -> Unit,
    onSeeAllResults: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
) {
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val chooseCategories = stringResource(R.string.cd_choose_categories)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current
    val metrics = subPageHeaderMetrics(1)
    val topPadding = headerTopPadding()
    val headerHeightPx = with(density) { metrics.headerHeight.toPx() }
    var query by rememberSaveable { mutableStateOf("") }
    var filters by rememberSaveable(stateSaver = RecipeFiltersSaver) { mutableStateOf(RecipeFilters()) }
    var filterOpen by remember { mutableStateOf(false) }
    val searching = query.isNotBlank()
    val scrollOffset = remember(listState, gridState, headerHeightPx, searching) {
        {
            if (searching) {
                headerScrollOffsetPx(
                    firstVisibleItemIndex = gridState.firstVisibleItemIndex,
                    firstVisibleItemScrollOffset = gridState.firstVisibleItemScrollOffset,
                    headerHeightPx = headerHeightPx,
                )
            } else {
                headerScrollOffsetPx(
                    firstVisibleItemIndex = listState.firstVisibleItemIndex,
                    firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                    headerHeightPx = headerHeightPx,
                )
            }
        }
    }
    val feed = remember(state, query, filters) {
        buildRecipesFeed(
            state = state,
            query = query,
            filters = filters,
        )
    }
    val search = remember(state, query, filters) {
        if (query.isBlank()) {
            RecipeFeed(recipes = emptyList())
        } else {
            val base = state.allRecipes.filter { filters.matches(it) }
            val result = RecipeSearch.search(base, query, state.notes)
            RecipeFeed(
                recipes = sortRecipes(result.recipes, filters.sort),
                reasons = result.reasons,
                suggestions = result.suggestions,
                correction = result.correction,
            )
        }
    }
    val quotes = stringArrayResource(R.array.recipe_quotes)
    val subtitle = remember(quotes) { dailyQuote(quotes.toList(), LocalDate.now().dayOfYear) }
    val searchPlaceholder = stringResource(R.string.redesign_search_recipes)
    val popup = SearchPopupContent(
        rows = if (searching) {
            search.recipes.take(4).map { recipe -> SearchPopupRow.RecipeRow(recipe) { onRecipeClick(recipe.id) } }
        } else {
            emptyList()
        },
        total = if (searching) search.recipes.size else 0,
        correction = if (searching) search.correction else null,
        onSeeAll = { onSeeAllResults(query) },
        onCorrection = { query = it },
    )
    val onRowAction: (RecipesRowTarget) -> Unit = { target ->
        when (target) {
            is RecipesRowTarget.Section -> onSectionMore(target.sectionId)
            is RecipesRowTarget.AllRecipes -> onAllRecipes(target.chip)
            RecipesRowTarget.None -> Unit
        }
    }

    ScrollToTopEffect(scrollToTop, TopLevelTab.RECIPES, animationsEnabled) { animated ->
        if (animated) {
            listState.animateScrollToItem(0)
            gridState.animateScrollToItem(0)
        } else {
            listState.scrollToItem(0)
            gridState.scrollToItem(0)
        }
    }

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
        if (searching) {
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
                        title = stringResource(R.string.redesign_recipes_title),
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
                if (search.recipes.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        RedesignEmptyState(
                            title = stringResource(R.string.redesign_empty_search_title),
                            body = stringResource(R.string.redesign_empty_search_body),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = search.recipes,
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
                            reason = reasonLabel(search.reasons[recipe.id]),
                            highlightQuery = query.takeIf { it.isNotBlank() },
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
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .redesignHazeSource(),
                contentPadding = PaddingValues(bottom = bottomClearance),
            ) {
                item(key = "header") {
                    RedesignSubPageHeader(
                        title = stringResource(R.string.redesign_recipes_title),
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

                items(
                    items = feed,
                    key = { row -> row.id },
                ) { row ->
                    RecipesRecipeRow(
                        row = row,
                        onRecipeClick = onRecipeClick,
                        onAction = { onRowAction(row.target) },
                        modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                    )
                }

                if (feed.isEmpty()) {
                    item(key = "empty") {
                        val emptySearching = query.isNotBlank() || !filters.isDefault
                        RedesignEmptyState(
                            title = stringResource(
                                if (emptySearching) {
                                    R.string.redesign_empty_search_title
                                } else {
                                    R.string.redesign_empty_home_title
                                },
                            ),
                            body = stringResource(
                                if (emptySearching) {
                                    R.string.redesign_empty_search_body
                                } else {
                                    R.string.redesign_empty_home_body
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                        )
                    }
                }
            }
        }
    }
}

/** One recipe row: heading with "All →", cards (230×170 for Recommended, 150×200 otherwise) and a More card. */
@Composable
fun RecipesRecipeRow(
    row: RecipesRowUi,
    onRecipeClick: (String) -> Unit,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chooseCategories = stringResource(R.string.cd_choose_categories)
    val title = if (row.titleRes != null) {
        stringResource(row.titleRes)
    } else {
        sentenceCase(rememberSectionTitle(row.id, row.titleKey))
    }
    val recommended = row.style == RecipesRowStyle.RECOMMENDED
    val cardWidth = if (recommended) RedesignDimens.recommendedWidth else RedesignDimens.rowCardWidth
    val cardHeight = if (recommended) RedesignDimens.recommendedHeight else RedesignDimens.rowCardHeight
    val recipes = remember(row.recipes) { row.recipes.take(MAX_ROW_RECIPES) }
    val hasAction = row.target != RecipesRowTarget.None
    Column(modifier = modifier.fillMaxWidth()) {
        RedesignSectionHeading(title = title, onAllClick = if (hasAction) onAction else null)
        Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingBottom))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = RedesignDimens.pageHorizontal),
            horizontalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
        ) {
            items(items = recipes, key = { it.id }) { recipe ->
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
                        .width(cardWidth)
                        .height(cardHeight),
                )
            }
            if (hasAction) {
                item(key = "more_${row.id}") {
                    RedesignMoreCard(
                        sectionTitle = title,
                        onClick = onAction,
                        modifier = Modifier
                            .width(cardWidth)
                            .height(cardHeight),
                    )
                }
            }
        }
    }
}
