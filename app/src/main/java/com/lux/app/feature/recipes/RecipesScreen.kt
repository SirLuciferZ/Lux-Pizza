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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.domain.ingredient.MadeIngredientCatalog
import com.lux.app.domain.ingredient.MadeIngredientDefinition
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
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.ingredientMeta
import com.lux.app.feature.redesign.recipeMeta
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.redesign.redesignHazeSource
import com.lux.app.feature.redesign.rememberIngredientLongClick
import com.lux.app.feature.redesign.rememberRecipeImageModel
import com.lux.app.feature.redesign.rememberRecipeLongClick
import com.lux.app.feature.redesign.sentenceCase
import com.lux.app.feature.redesign.subPageHeaderMetrics

@Composable
fun RecipesRoute(
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onIngredientClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    onAllRecipes: (AllRecipesChip?) -> Unit,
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
        onAllRecipes = onAllRecipes,
        scrollToTop = scrollToTop,
        modifier = modifier,
    )
}

/**
 * Recipes tab: red header with back, title, subtitle, search and filter, then one row per
 * section: Recommended, Quick bake, Easy options, All recipes, Ingredients, Drinks, Bakery
 * and any other data sections. Rows scroll vertically and clear the bottom bar.
 */
@Composable
fun RecipesScreen(
    state: RecipesUiState,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onIngredientClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    onAllRecipes: (AllRecipesChip?) -> Unit,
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
                onIngredientClick = onIngredientClick,
                onSectionMore = onSectionMore,
                onAllRecipes = onAllRecipes,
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
    onIngredientClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    onAllRecipes: (AllRecipesChip?) -> Unit,
    scrollToTop: ScrollToTopRequests,
) {
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val resources = LocalResources.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val metrics = subPageHeaderMetrics(1)
    val topPadding = headerTopPadding()
    val headerHeightPx = with(density) { metrics.headerHeight.toPx() }
    val scrollOffset = remember(listState, headerHeightPx) {
        {
            headerScrollOffsetPx(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                headerHeightPx = headerHeightPx,
            )
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var filters by rememberSaveable(stateSaver = RecipeFiltersSaver) { mutableStateOf(RecipeFilters()) }
    var filterOpen by remember { mutableStateOf(false) }
    val ingredientNames = remember(resources) {
        MadeIngredientCatalog.all.associate { it.id to resources.getString(it.nameRes) }
    }
    val feed = remember(state, query, filters, ingredientNames) {
        buildRecipesFeed(
            state = state,
            query = query,
            filters = filters,
            ingredientNames = ingredientNames,
        )
    }
    val searchPlaceholder = stringResource(R.string.redesign_search_recipes)
    val onRowAction: (RecipesRowTarget) -> Unit = { target ->
        when (target) {
            is RecipesRowTarget.Section -> onSectionMore(target.sectionId)
            is RecipesRowTarget.AllRecipes -> onAllRecipes(target.chip)
            RecipesRowTarget.None -> Unit
        }
    }

    ScrollToTopEffect(scrollToTop, TopLevelTab.RECIPES, animationsEnabled) { animated ->
        if (animated) listState.animateScrollToItem(0) else listState.scrollToItem(0)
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
        modifier = Modifier.background(colors.background),
    ) { progress: HeaderProgress, setFilterAnchor ->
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
                    subtitle = stringResource(R.string.redesign_recipes_subtitle),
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
                when (row.style) {
                    RecipesRowStyle.INGREDIENTS -> RecipesIngredientsRow(
                        row = row,
                        onIngredientClick = onIngredientClick,
                        modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                    )
                    else -> RecipesRecipeRow(
                        row = row,
                        onRecipeClick = onRecipeClick,
                        onAction = { onRowAction(row.target) },
                        modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                    )
                }
            }

            if (feed.isEmpty()) {
                item(key = "empty") {
                    val searching = query.isNotBlank() || !filters.isDefault
                    RedesignEmptyState(
                        title = stringResource(
                            if (searching) {
                                R.string.redesign_empty_search_title
                            } else {
                                R.string.redesign_empty_home_title
                            },
                        ),
                        body = stringResource(
                            if (searching) {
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

/** Ingredients row: heading without a link, 150×200 cards with the made ingredient photo, name and meta. */
@Composable
fun RecipesIngredientsRow(
    row: RecipesRowUi,
    onIngredientClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chooseCategories = stringResource(R.string.cd_choose_categories)
    val title = stringResource(row.titleRes ?: R.string.redesign_ingredients)
    Column(modifier = modifier.fillMaxWidth()) {
        RedesignSectionHeading(title = title)
        Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingBottom))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = RedesignDimens.pageHorizontal),
            horizontalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
        ) {
            items(items = row.ingredients, key = { it.id }) { ingredient ->
                RedesignIngredientCard(
                    ingredient = ingredient,
                    onClick = { onIngredientClick(ingredient.id) },
                    onLongClick = rememberIngredientLongClick(ingredient),
                    longClickLabel = chooseCategories,
                    modifier = Modifier
                        .width(RedesignDimens.rowCardWidth)
                        .height(RedesignDimens.rowCardHeight),
                )
            }
        }
    }
}

/** Made-ingredient photo card in the redesign style. */
@Composable
fun RedesignIngredientCard(
    ingredient: MadeIngredientDefinition,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    longClickLabel: String,
    modifier: Modifier = Modifier,
) {
    RedesignPhotoCard(
        title = recipeTitle(stringResource(ingredient.nameRes), uppercase = false),
        meta = ingredientMeta(ingredient),
        imageModel = ingredient.imageRef,
        onClick = onClick,
        onLongClick = onLongClick,
        longClickLabel = longClickLabel,
        modifier = modifier,
    )
}
