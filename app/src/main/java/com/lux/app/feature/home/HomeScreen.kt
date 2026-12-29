package com.lux.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.domain.model.UserProfile
import com.lux.app.domain.search.IngredientSearch
import com.lux.app.feature.bookmarks.RedesignSavedItemCard
import com.lux.app.feature.bookmarks.savedItemKey
import com.lux.app.feature.bookmarks.savedItemName
import com.lux.app.feature.components.rememberVoiceSearch
import com.lux.app.feature.education.LearnSearchCard
import com.lux.app.feature.navigation.ScrollToTopEffect
import com.lux.app.feature.navigation.ScrollToTopRequests
import com.lux.app.feature.navigation.TopLevelTab
import com.lux.app.feature.profile.EditProfileSheet
import com.lux.app.feature.profile.ProfileViewModel
import com.lux.app.feature.redesign.HeaderProgress
import com.lux.app.feature.redesign.HomeCircle
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeFiltersSaver
import com.lux.app.feature.redesign.RedesignChip
import com.lux.app.feature.redesign.RedesignDidYouMean
import com.lux.app.feature.redesign.RedesignEmptyState
import com.lux.app.feature.redesign.RedesignHeaderScaffold
import com.lux.app.feature.redesign.RedesignHomeHeader
import com.lux.app.feature.redesign.RedesignLoadErrorState
import com.lux.app.feature.redesign.RedesignLoadingState
import com.lux.app.feature.redesign.RedesignPhotoCard
import com.lux.app.feature.redesign.RedesignSectionHeading
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.homeHeaderMetrics
import com.lux.app.feature.redesign.reasonLabel
import com.lux.app.feature.redesign.recipeMeta
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.redesign.redesignHazeSource
import com.lux.app.feature.redesign.rememberRecipeImageModel
import com.lux.app.feature.redesign.rememberRecipeLongClick

@Composable
fun HomeRoute(
    onRecipeClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    onLessonClick: (String) -> Unit,
    onOpenDough: () -> Unit,
    onSeeAllRecipes: (String) -> Unit,
    onSeeAllLearn: (String) -> Unit,
    onSeeAllSaved: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
    profileViewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val profile by profileViewModel.profile.collectAsStateWithLifecycle()
    HomeScreen(
        state = uiState,
        recentSearches = recentSearches,
        profile = profile,
        profileViewModel = profileViewModel,
        onRecipeClick = onRecipeClick,
        onSectionMore = onSectionMore,
        onLessonClick = onLessonClick,
        onOpenDough = onOpenDough,
        onSeeAllRecipes = onSeeAllRecipes,
        onSeeAllLearn = onSeeAllLearn,
        onSeeAllSaved = onSeeAllSaved,
        onAddRecentSearch = viewModel::addRecentSearch,
        onRemoveRecentSearch = viewModel::removeRecentSearch,
        scrollToTop = scrollToTop,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    recentSearches: List<String>,
    profile: UserProfile?,
    profileViewModel: ProfileViewModel,
    onRecipeClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    onLessonClick: (String) -> Unit,
    onOpenDough: () -> Unit,
    onSeeAllRecipes: (String) -> Unit,
    onSeeAllLearn: (String) -> Unit,
    onSeeAllSaved: (String) -> Unit,
    onAddRecentSearch: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    var editProfileOpen by rememberSaveable { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        when {
            state.isLoading -> RedesignLoadingState(modifier = Modifier.fillMaxSize())
            state.loadFailed && state.sections.isEmpty() -> RedesignLoadErrorState(modifier = Modifier.fillMaxSize())
            else -> HomeContent(
                state = state,
                recentSearches = recentSearches,
                profile = profile,
                onEditProfile = { editProfileOpen = true },
                onRecipeClick = onRecipeClick,
                onSectionMore = onSectionMore,
                onLessonClick = onLessonClick,
                onOpenDough = onOpenDough,
                onSeeAllRecipes = onSeeAllRecipes,
                onSeeAllLearn = onSeeAllLearn,
                onSeeAllSaved = onSeeAllSaved,
                onAddRecentSearch = onAddRecentSearch,
                onRemoveRecentSearch = onRemoveRecentSearch,
                scrollToTop = scrollToTop,
            )
        }
        if (editProfileOpen && profile != null) {
            EditProfileSheet(
                profile = profile,
                viewModel = profileViewModel,
                onDismiss = { editProfileOpen = false },
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    recentSearches: List<String>,
    profile: UserProfile?,
    onEditProfile: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    onLessonClick: (String) -> Unit,
    onOpenDough: () -> Unit,
    onSeeAllRecipes: (String) -> Unit,
    onSeeAllLearn: (String) -> Unit,
    onSeeAllSaved: (String) -> Unit,
    onAddRecentSearch: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val animationsEnabled = rememberAnimationsEnabled()
    val chooseCategories = stringResource(R.string.cd_choose_categories)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current
    val metrics = homeHeaderMetrics()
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
    var selectedCircle by rememberSaveable { mutableStateOf(HomeCircle.PIZZA) }
    var filters by rememberSaveable(stateSaver = RecipeFiltersSaver) { mutableStateOf(RecipeFilters()) }
    var filterOpen by remember { mutableStateOf(false) }
    var ingredientMode by rememberSaveable { mutableStateOf(false) }
    val searching = query.isNotBlank()
    val voiceSearch = rememberVoiceSearch { spoken -> query = spoken }
    val feed = remember(state, selectedCircle, query, filters) {
        buildHomeFeed(state = state, circle = selectedCircle, query = query, filters = filters)
    }
    val global = remember(state, query, filters, context) {
        buildGlobalSearch(state = state, query = query, filters = filters) { item ->
            savedItemName(context, item)
        }
    }
    val ingredients = remember(state, query, filters, ingredientMode) {
        if (ingredientMode && query.isNotBlank()) {
            IngredientSearch.search(state.allRecipes.filter { filters.matches(it) }, query)
        } else {
            null
        }
    }
    val suggestions = when {
        !searching || ingredientMode -> emptyList()
        else -> global.suggestions
    }
    val onSearchSubmit: () -> Unit = {
        if (searching) onAddRecentSearch(query)
    }
    val openRecipe: (String) -> Unit = { recipeId ->
        if (searching) onAddRecentSearch(query)
        onRecipeClick(recipeId)
    }
    val openLesson: (String) -> Unit = { lessonId ->
        if (searching) onAddRecentSearch(query)
        onLessonClick(lessonId)
    }
    val openSaved: (com.lux.app.domain.model.SavedItem) -> Unit = { item ->
        if (searching) onAddRecentSearch(query)
        when (val content = item.content) {
            is SavedItemContent.RecipeItem -> onRecipeClick(content.recipe.id)
            is SavedItemContent.DoughItem -> onOpenDough()
            is SavedItemContent.LessonItem -> onLessonClick(content.lesson.id)
        }
    }

    ScrollToTopEffect(scrollToTop, TopLevelTab.HOME, animationsEnabled) { animated ->
        if (animated) gridState.animateScrollToItem(0) else gridState.scrollToItem(0)
    }

    RedesignHeaderScaffold(
        metrics = metrics,
        scrollOffsetPx = scrollOffset,
        showBack = false,
        showPlus = false,
        onBack = {},
        onPlusClick = null,
        query = query,
        onQueryChange = { query = it },
        searchPlaceholder = stringResource(R.string.redesign_search_home),
        filterActive = !filters.isDefault,
        onFilterClick = { filterOpen = true },
        filterOpen = filterOpen,
        filters = filters,
        onApplyFilters = {
            filters = it
            filterOpen = false
        },
        onDismissFilter = { filterOpen = false },
        suggestions = suggestions,
        onSuggestionClick = { query = it },
        onVoiceClick = voiceSearch,
        onSearch = onSearchSubmit,
        modifier = Modifier.background(colors.background),
    ) { progress: HeaderProgress, _ ->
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
                RedesignHomeHeader(
                    progress = progress,
                    query = query,
                    onQueryChange = { query = it },
                    topPadding = topPadding,
                    userName = profile?.displayName ?: stringResource(R.string.profile_default_name),
                    avatarPath = profile?.picturePath,
                    onEditPfp = onEditProfile,
                    onVoiceClick = voiceSearch,
                    onSearch = onSearchSubmit,
                )
            }

            item(key = "ingredient_toggle", span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = RedesignDimens.pageHorizontal,
                            end = RedesignDimens.pageHorizontal,
                            top = RedesignDimens.homeCirclesTop,
                        ),
                ) {
                    RedesignChip(
                        label = stringResource(R.string.redesign_cook_with_what_i_have),
                        selected = ingredientMode,
                        onClick = { ingredientMode = !ingredientMode },
                    )
                }
            }

            if (ingredientMode) {
                val result = ingredients
                if (result == null) {
                    item(key = "ingredient_hint", span = { GridItemSpan(maxLineSpan) }) {
                        RedesignEmptyState(
                            title = stringResource(R.string.redesign_cook_with_what_i_have),
                            body = stringResource(R.string.redesign_ingredient_hint_body),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                        )
                    }
                } else if (result.matches.isEmpty()) {
                    item(key = "ingredient_empty", span = { GridItemSpan(maxLineSpan) }) {
                        RedesignEmptyState(
                            title = stringResource(R.string.redesign_ingredient_empty_title),
                            body = stringResource(R.string.redesign_ingredient_empty_body),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = result.matches,
                        key = { _, match -> match.recipe.id },
                    ) { index, match ->
                        val recipe = match.recipe
                        val meta = if (match.missing.isEmpty()) {
                            stringResource(R.string.redesign_ingredient_all)
                        } else {
                            stringResource(R.string.redesign_ingredient_missing, match.missing.joinToString(", "))
                        }
                        RedesignPhotoCard(
                            title = recipeTitle(recipe.name, uppercase = false),
                            meta = meta,
                            imageModel = rememberRecipeImageModel(recipe),
                            placeholderKind = recipe.kind,
                            placeholderSeed = recipe.id,
                            onClick = { openRecipe(recipe.id) },
                            onLongClick = rememberRecipeLongClick(recipe),
                            longClickLabel = chooseCategories,
                            reason = stringResource(
                                R.string.redesign_ingredient_count,
                                match.matched.size,
                                match.total,
                            ),
                            highlightQuery = query.takeIf { it.isNotBlank() },
                            modifier = Modifier
                                .padding(
                                    top = if (index < 2) RedesignDimens.chipsTop else RedesignDimens.cardGap,
                                    start = if (index % 2 == 0) RedesignDimens.pageHorizontal else 0.dp,
                                    end = if (index % 2 == 1) RedesignDimens.pageHorizontal else 0.dp,
                                )
                                .height(RedesignDimens.allRecipesCardHeight),
                        )
                    }
                }
            } else if (searching) {
                if (global.isEmpty) {
                    item(key = "search_empty", span = { GridItemSpan(maxLineSpan) }) {
                        RedesignEmptyState(
                            title = stringResource(R.string.redesign_empty_search_title),
                            body = stringResource(R.string.redesign_empty_search_body),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                            action = global.correction?.let { correction ->
                                { RedesignDidYouMean(correction = correction, onApply = { query = it }) }
                            },
                        )
                    }
                } else {
                    if (global.recipeTotal > 0) {
                        item(key = "recipes_heading", span = { GridItemSpan(maxLineSpan) }) {
                            RedesignSectionHeading(
                                title = "${stringResource(R.string.redesign_global_recipes)} (${global.recipeTotal})",
                                onAllClick = { onSeeAllRecipes(query) },
                                allLabel = stringResource(R.string.redesign_see_all),
                                modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                            )
                        }
                        itemsIndexed(
                            items = global.recipes,
                            key = { _, recipe -> "recipe_${recipe.id}" },
                        ) { index, recipe ->
                            RedesignPhotoCard(
                                title = recipeTitle(recipe.name, uppercase = false),
                                meta = recipeMeta(recipe),
                                imageModel = rememberRecipeImageModel(recipe),
                                placeholderKind = recipe.kind,
                                placeholderSeed = recipe.id,
                                onClick = { openRecipe(recipe.id) },
                                onLongClick = rememberRecipeLongClick(recipe),
                                longClickLabel = chooseCategories,
                                reason = reasonLabel(global.recipeReasons[recipe.id]),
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
                    if (global.lessonTotal > 0) {
                        item(key = "learn_heading", span = { GridItemSpan(maxLineSpan) }) {
                            RedesignSectionHeading(
                                title = "${stringResource(R.string.redesign_global_learn)} (${global.lessonTotal})",
                                onAllClick = { onSeeAllLearn(query) },
                                allLabel = stringResource(R.string.redesign_see_all),
                                modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                            )
                        }
                        itemsIndexed(
                            items = global.lessons,
                            key = { _, lesson -> "lesson_${lesson.id}" },
                        ) { index, lesson ->
                            LearnSearchCard(
                                lesson = lesson,
                                onClick = { openLesson(lesson.id) },
                                highlightQuery = query,
                                modifier = Modifier.padding(
                                    top = if (index < 2) 0.dp else RedesignDimens.cardGap,
                                    start = if (index % 2 == 0) RedesignDimens.pageHorizontal else 0.dp,
                                    end = if (index % 2 == 1) RedesignDimens.pageHorizontal else 0.dp,
                                ),
                            )
                        }
                    }
                    if (global.savedTotal > 0) {
                        item(key = "saved_heading", span = { GridItemSpan(maxLineSpan) }) {
                            RedesignSectionHeading(
                                title = "${stringResource(R.string.redesign_global_saved)} (${global.savedTotal})",
                                onAllClick = { onSeeAllSaved(query) },
                                allLabel = stringResource(R.string.redesign_see_all),
                                modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                            )
                        }
                        itemsIndexed(
                            items = global.saved,
                            key = { _, item -> "saved_${savedItemKey(item)}" },
                        ) { index, item ->
                            RedesignSavedItemCard(
                                item = item,
                                onClick = { openSaved(item) },
                                onUnsave = {},
                                onLongClick = {},
                                reason = reasonLabel(global.savedReasons[savedItemKey(item)]),
                                highlightQuery = query.takeIf { it.isNotBlank() },
                                showBadge = false,
                                modifier = Modifier.padding(
                                    top = if (index < 2) 0.dp else RedesignDimens.cardGap,
                                    start = if (index % 2 == 0) RedesignDimens.pageHorizontal else 0.dp,
                                    end = if (index % 2 == 1) RedesignDimens.pageHorizontal else 0.dp,
                                ),
                            )
                        }
                    }
                }
            } else {
                if (recentSearches.isNotEmpty()) {
                    item(key = "recent", span = { GridItemSpan(maxLineSpan) }) {
                        HomeRecentSearches(
                            recent = recentSearches,
                            onSearch = { query = it },
                            onRemove = onRemoveRecentSearch,
                            modifier = Modifier.padding(top = RedesignDimens.recentTop),
                        )
                    }
                }

                item(key = "circles", span = { GridItemSpan(maxLineSpan) }) {
                    HomeCirclesRow(
                        recipes = state.allRecipes,
                        selected = selectedCircle,
                        onSelected = { selectedCircle = it },
                        modifier = Modifier.padding(top = RedesignDimens.homeCirclesTop),
                    )
                }

                if (feed.picks.isNotEmpty()) {
                    item(key = "picks", span = { GridItemSpan(maxLineSpan) }) {
                        HomeTodaysPicks(
                            picks = feed.picks,
                            onRecipeClick = openRecipe,
                            modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                        )
                    }
                }

                items(
                    count = feed.rows.size,
                    key = { index -> feed.rows[index].id },
                    span = { GridItemSpan(maxLineSpan) },
                ) { index ->
                    val row = feed.rows[index]
                    HomeRecipeRow(
                        row = row,
                        onRecipeClick = openRecipe,
                        onMoreClick = { onSectionMore(row.id) },
                        modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                    )
                }

                if (feed.isEmpty) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        HomeEmptyState(
                            searching = !filters.isDefault,
                            modifier = Modifier.padding(top = RedesignDimens.emptyTop),
                        )
                    }
                }
            }
        }
    }
}
