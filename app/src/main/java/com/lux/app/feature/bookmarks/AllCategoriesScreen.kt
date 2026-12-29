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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.isSavedItemVisible
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.feature.doughmaker.DoughSnackbarHost
import com.lux.app.feature.redesign.HeaderProgress
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeFiltersSaver
import com.lux.app.feature.redesign.RedesignAddCircleButton
import com.lux.app.feature.redesign.RedesignEmptyState
import com.lux.app.feature.redesign.RedesignHeaderScaffold
import com.lux.app.feature.redesign.RedesignSubPageHeader
import com.lux.app.feature.redesign.SearchPopupContent
import com.lux.app.feature.redesign.SearchPopupRow
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.redesignHazeSource
import com.lux.app.feature.redesign.subPageHeaderMetrics
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AllCategoriesViewModel @Inject constructor(
    private val repository: BookmarkRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val categories: StateFlow<List<CategoryWithItems>> = combine(
        repository.categories,
        repository.savedItems,
        settingsRepository.settings,
    ) { categories, items, settings ->
        val visibleItems = items.filter { settings.isSavedItemVisible(it) }
        categories.map { category ->
            CategoryWithItems(
                category = category,
                items = visibleItems.filter { item -> category.id in item.categoryIds },
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun markOpened(categoryId: String) {
        viewModelScope.launch { repository.markCategoryUsed(categoryId) }
    }
}

/** All Categories sub-page: red header with back, "+", two-line title, search + filter, 2-column cards. */
@Composable
fun AllCategoriesRoute(
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AllCategoriesViewModel = hiltViewModel(),
    actionsViewModel: CategoryActionsViewModel = hiltViewModel(),
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allCategories by actionsViewModel.categories.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var dialog by remember { mutableStateOf<CategoryDialogState?>(null) }

    CategoryEventsEffect(viewModel = actionsViewModel, snackbarHostState = snackbarHostState)

    Box(modifier = modifier.fillMaxSize()) {
        AllCategoriesScreen(
            categories = categories,
            onBack = onBack,
            onOpenCategory = { categoryId ->
                viewModel.markOpened(categoryId)
                onOpenCategory(categoryId)
            },
            onCreateCategory = { dialog = CategoryDialogState.New },
            onEditCategory = { dialog = CategoryDialogState.Edit(it) },
            onMergeCategory = { category, count -> dialog = CategoryDialogState.Merge(category, count) },
            onDeleteCategory = { category, count -> dialog = CategoryDialogState.Delete(category, count) },
        )
        CategoryDialogs(
            dialog = dialog,
            categories = allCategories,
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
fun AllCategoriesScreen(
    categories: List<CategoryWithItems>,
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onCreateCategory: () -> Unit,
    onEditCategory: (Category) -> Unit,
    onMergeCategory: (Category, Int) -> Unit,
    onDeleteCategory: (Category, Int) -> Unit,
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
    var filters by rememberSaveable(stateSaver = RecipeFiltersSaver) { mutableStateOf(RecipeFilters()) }
    var filterOpen by remember { mutableStateOf(false) }
    val feed = remember(categories, query, filters, context) {
        searchAllCategories(categories, query, filters) { item -> savedItemName(context, item) }
    }
    val searchPlaceholder = stringResource(R.string.redesign_search_categories)
    val searching = query.isNotBlank()
    val popup = SearchPopupContent(
        rows = if (searching) {
            feed.categories.take(4).map { entry ->
                SearchPopupRow.CategoryRow(entry.category, entry.items) { onOpenCategory(entry.category.id) }
            }
        } else {
            emptyList()
        },
        total = if (searching) feed.categories.size else 0,
        correction = if (searching) feed.correction else null,
        onCorrection = { query = it },
    )

    RedesignHeaderScaffold(
        metrics = metrics,
        scrollOffsetPx = scrollOffset,
        showBack = true,
        showPlus = true,
        onBack = onBack,
        onPlusClick = onCreateCategory,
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
                .redesignHazeSource(),
            horizontalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
            contentPadding = PaddingValues(bottom = bottomClearance),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                RedesignSubPageHeader(
                    title = stringResource(R.string.redesign_all_categories_title),
                    subtitle = stringResource(R.string.redesign_all_categories_subtitle),
                    progress = progress,
                    query = query,
                    onQueryChange = { query = it },
                    searchPlaceholder = searchPlaceholder,
                    filterActive = !filters.isDefault,
                    onFilterClick = { filterOpen = true },
                    onFilterBounds = setFilterAnchor,
                    onBack = onBack,
                    topPadding = topPadding,
                    rightAction = { RedesignAddCircleButton(onClick = onCreateCategory) },
                )
            }

            if (feed.categories.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    RedesignEmptyState(
                        title = stringResource(R.string.redesign_empty_categories_title),
                        body = stringResource(R.string.redesign_empty_categories_body),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                    )
                }
            } else {
                itemsIndexed(
                    items = feed.categories,
                    key = { _, entry -> entry.category.id },
                ) { index, entry ->
                    RedesignCategoryCard(
                        category = entry.category,
                        items = entry.items,
                        onClick = { onOpenCategory(entry.category.id) },
                        onEdit = { onEditCategory(entry.category) },
                        onMerge = { onMergeCategory(entry.category, entry.items.size) },
                        onDelete = { onDeleteCategory(entry.category, entry.items.size) },
                        height = RedesignDimens.allCategoryHeight,
                        modifier = Modifier.padding(
                            top = if (index < 2) 20.dp else RedesignDimens.cardGap,
                            start = if (index % 2 == 0) RedesignDimens.pageHorizontal else 0.dp,
                            end = if (index % 2 == 1) RedesignDimens.pageHorizontal else 0.dp,
                        ),
                    )
                }
            }
        }
    }
}
