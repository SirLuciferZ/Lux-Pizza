package com.lux.app.feature.bookmarks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.feature.doughmaker.DoughSnackbarHost
import com.lux.app.feature.navigation.SearchRequestEffect
import com.lux.app.feature.navigation.SearchRequests
import com.lux.app.feature.navigation.TopLevelTab
import com.lux.app.feature.redesign.HeaderProgress
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeFiltersSaver
import com.lux.app.feature.redesign.RedesignEmptyState
import com.lux.app.feature.redesign.RedesignHeaderScaffold
import com.lux.app.feature.redesign.RedesignSectionHeading
import com.lux.app.feature.redesign.RedesignSubPageHeader
import com.lux.app.feature.redesign.SearchPopupContent
import com.lux.app.feature.redesign.SearchPopupRow
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.reasonLabel
import com.lux.app.feature.redesign.redesignHazeSource
import com.lux.app.feature.redesign.savedSubtitle
import com.lux.app.feature.redesign.subPageHeaderMetrics
import kotlinx.coroutines.flow.collectLatest

/**
 * Bookmarks tab root. Red header with back, "Saved", "N recipes in M categories" and the
 * search row; "Categories" with the four most recently used categories; "All saved" with
 * every bookmarked item, newest first.
 */
@Composable
fun BookmarksRoute(
    onBack: () -> Unit,
    onOpenAllCategories: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onRecipeClick: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenDough: () -> Unit,
    modifier: Modifier = Modifier,
    searchRequests: SearchRequests? = null,
    viewModel: BookmarksViewModel = hiltViewModel(),
    actionsViewModel: CategoryActionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val categories by actionsViewModel.categories.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var dialog by remember { mutableStateOf<CategoryDialogState?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val picker = LocalCategoryPicker.current
    if (searchRequests != null) {
        SearchRequestEffect(searchRequests, TopLevelTab.BOOKMARKS) { requested -> query = requested }
    }

    LaunchedEffect(Unit) {
        viewModel.openDoughEvents.collect { onOpenDough() }
    }
    CategoryEventsEffect(viewModel = actionsViewModel, snackbarHostState = snackbarHostState)
    BookmarkEventsEffect(viewModel = viewModel, snackbarHostState = snackbarHostState)

    Box(modifier = modifier.fillMaxSize()) {
        BookmarksScreen(
            state = state,
            query = query,
            onQueryChange = { query = it },
            onBack = onBack,
            onOpenAllCategories = onOpenAllCategories,
            onOpenCategory = onOpenCategory,
            onRecipeClick = onRecipeClick,
            onOpenLesson = onOpenLesson,
            onOpenDough = viewModel::openDough,
            onEditCategory = { dialog = CategoryDialogState.Edit(it) },
            onMergeCategory = { category, count -> dialog = CategoryDialogState.Merge(category, count) },
            onDeleteCategory = { category, count -> dialog = CategoryDialogState.Delete(category, count) },
            onUnsave = viewModel::unsave,
            onPickCategories = { ref -> picker(PickerRequest(ref)) },
        )
        CategoryDialogs(
            dialog = dialog,
            categories = categories,
            viewModel = actionsViewModel,
            onDismiss = { dialog = null },
        )
        DoughSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = RedesignDimens.bottomBarHeight +
                        RedesignDimens.bottomBarBottom +
                        RedesignDimens.bottomClearanceExtra,
                ),
        )
    }
}

@Composable
private fun BookmarkEventsEffect(
    viewModel: BookmarksViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val removedMessage = stringResource(R.string.dough_removed_message)
    val undoLabel = stringResource(R.string.dough_undo)
    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is BookmarkEvent.Removed -> {
                    val result = snackbarHostState.showSnackbar(
                        message = removedMessage,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undo(event.snapshot)
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksScreen(
    state: BookmarksUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenAllCategories: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onRecipeClick: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenDough: (DoughConfig) -> Unit,
    onEditCategory: (Category) -> Unit,
    onMergeCategory: (Category, Int) -> Unit,
    onDeleteCategory: (Category, Int) -> Unit,
    onUnsave: (SavedItemRef) -> Unit,
    onPickCategories: (SavedItemRef) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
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
    var filters by rememberSaveable(stateSaver = RecipeFiltersSaver) { mutableStateOf(RecipeFilters()) }
    var filterOpen by remember { mutableStateOf(false) }
    val feed = remember(state, query, filters, context) {
        buildSavedFeed(
            state = state,
            query = query,
            filters = filters,
            nameOf = { item -> savedItemName(context, item) },
            notes = state.notes,
        )
    }
    val searching = query.isNotBlank()
    val subtitle = savedSubtitle(state.allItems.size, state.categoryCount)
    val searchPlaceholder = stringResource(R.string.redesign_search_saved)
    val popup = SearchPopupContent(
        rows = if (searching) {
            feed.items.take(4).map { item ->
                SearchPopupRow.SavedRow(item) {
                    when (val content = item.content) {
                        is SavedItemContent.RecipeItem -> onRecipeClick(content.recipe.id)
                        is SavedItemContent.DoughItem -> onOpenDough(content.dough.config)
                        is SavedItemContent.LessonItem -> onOpenLesson(content.lesson.id)
                    }
                }
            }
        } else {
            emptyList()
        },
        total = if (searching) feed.items.size else 0,
        correction = if (searching) feed.correction else null,
        onCorrection = onQueryChange,
    )

    RedesignHeaderScaffold(
        metrics = metrics,
        scrollOffsetPx = scrollOffset,
        showBack = true,
        showPlus = false,
        onBack = onBack,
        onPlusClick = null,
        query = query,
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
                    title = stringResource(R.string.redesign_saved_title),
                    subtitle = subtitle,
                    progress = progress,
                    query = query,
                    onQueryChange = onQueryChange,
                    searchPlaceholder = searchPlaceholder,
                    filterActive = !filters.isDefault,
                    onFilterClick = { filterOpen = true },
                    onFilterBounds = setFilterAnchor,
                    onBack = onBack,
                    topPadding = topPadding,
                )
            }

            if (!searching && feed.categories.isNotEmpty()) {
                item(key = "categories_heading", span = { GridItemSpan(maxLineSpan) }) {
                    RedesignSectionHeading(
                        title = stringResource(R.string.redesign_categories),
                        onAllClick = onOpenAllCategories,
                        modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                    )
                }
                itemsIndexed(
                    items = feed.categories,
                    key = { _, entry -> "category_${entry.category.id}" },
                ) { index, entry ->
                    RedesignCategoryCard(
                        category = entry.category,
                        items = entry.items,
                        onClick = { onOpenCategory(entry.category.id) },
                        onEdit = { onEditCategory(entry.category) },
                        onMerge = { onMergeCategory(entry.category, entry.items.size) },
                        onDelete = { onDeleteCategory(entry.category, entry.items.size) },
                        modifier = Modifier.padding(
                            top = if (index < 2) RedesignDimens.sectionHeadingBottom else RedesignDimens.cardGap,
                            start = if (index % 2 == 0) RedesignDimens.pageHorizontal else 0.dp,
                            end = if (index % 2 == 1) RedesignDimens.pageHorizontal else 0.dp,
                        ),
                    )
                }
            }

            if (!searching) {
                item(key = "all_heading", span = { GridItemSpan(maxLineSpan) }) {
                    RedesignSectionHeading(
                        title = stringResource(R.string.redesign_all_saved),
                        trailingText = stringResource(R.string.redesign_newest),
                        modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                    )
                }
            }

            if (feed.items.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    val noBookmarks = state.allItems.isEmpty()
                    RedesignEmptyState(
                        title = stringResource(
                            if (noBookmarks) R.string.bookmarks_empty_title else R.string.redesign_empty_saved_title,
                        ),
                        body = stringResource(
                            if (noBookmarks) R.string.bookmarks_empty_body else R.string.redesign_empty_saved_body,
                        ),
                        icon = if (noBookmarks) Icons.Rounded.BookmarkBorder else Icons.Rounded.SearchOff,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                    )
                }
            } else {
                itemsIndexed(
                    items = feed.items,
                    key = { _, item -> "saved_${item.ref.type.name}_${item.ref.id}" },
                ) { index, item ->
                    RedesignSavedItemCard(
                        item = item,
                        onClick = {
                            when (val content = item.content) {
                                is SavedItemContent.RecipeItem -> onRecipeClick(content.recipe.id)
                                is SavedItemContent.DoughItem -> onOpenDough(content.dough.config)
                                is SavedItemContent.LessonItem -> onOpenLesson(content.lesson.id)
                            }
                        },
                        onUnsave = { onUnsave(item.ref) },
                        onLongClick = { onPickCategories(item.ref) },
                        reason = reasonLabel(feed.reasons[savedItemKey(item)]),
                        highlightQuery = query.takeIf { it.isNotBlank() },
                        modifier = Modifier.padding(
                            top = if (index < 2 && !searching) RedesignDimens.sectionHeadingBottom else if (index < 2) 0.dp else RedesignDimens.cardGap,
                            start = if (index % 2 == 0) RedesignDimens.pageHorizontal else 0.dp,
                            end = if (index % 2 == 1) RedesignDimens.pageHorizontal else 0.dp,
                        ),
                    )
                }
            }
        }
    }
}
