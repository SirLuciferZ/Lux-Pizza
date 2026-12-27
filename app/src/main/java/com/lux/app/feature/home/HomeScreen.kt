package com.lux.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.feature.navigation.ScrollToTopEffect
import com.lux.app.feature.navigation.ScrollToTopRequests
import com.lux.app.feature.navigation.TopLevelTab
import com.lux.app.feature.redesign.HeaderProgress
import com.lux.app.feature.redesign.HomeCircle
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeFiltersSaver
import com.lux.app.feature.redesign.RedesignHeaderScaffold
import com.lux.app.feature.redesign.RedesignHomeHeader
import com.lux.app.feature.redesign.RedesignLoadErrorState
import com.lux.app.feature.redesign.RedesignLoadingState
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.homeHeaderMetrics
import com.lux.app.feature.redesign.redesignHazeSource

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
    val colors = RedesignTheme.colors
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
    onRecipeClick: (String) -> Unit,
    onSectionMore: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
) {
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val metrics = homeHeaderMetrics()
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
    var selectedCircle by rememberSaveable { mutableStateOf(HomeCircle.PIZZA) }
    var filters by rememberSaveable(stateSaver = RecipeFiltersSaver) { mutableStateOf(RecipeFilters()) }
    var filterOpen by remember { mutableStateOf(false) }
    val feed = remember(state, selectedCircle, query, filters) {
        buildHomeFeed(state = state, circle = selectedCircle, query = query, filters = filters)
    }

    ScrollToTopEffect(scrollToTop, TopLevelTab.HOME, animationsEnabled) { animated ->
        if (animated) listState.animateScrollToItem(0) else listState.scrollToItem(0)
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
        modifier = Modifier.background(colors.background),
    ) { progress: HeaderProgress, _ ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .redesignHazeSource(),
            contentPadding = PaddingValues(bottom = bottomClearance),
        ) {
            item(key = "header") {
                RedesignHomeHeader(
                    progress = progress,
                    query = query,
                    onQueryChange = { query = it },
                    topPadding = topPadding,
                )
            }

            item(key = "circles") {
                HomeCirclesRow(
                    recipes = state.allRecipes,
                    selected = selectedCircle,
                    onSelected = { selectedCircle = it },
                    modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                )
            }

            if (feed.picks.isNotEmpty()) {
                item(key = "picks") {
                    HomeTodaysPicks(
                        picks = feed.picks,
                        onRecipeClick = onRecipeClick,
                        modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                    )
                }
            }

            items(
                items = feed.rows,
                key = { row -> row.id },
            ) { row ->
                HomeRecipeRow(
                    row = row,
                    onRecipeClick = onRecipeClick,
                    onMoreClick = { onSectionMore(row.id) },
                    modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop),
                )
            }

            if (feed.isEmpty) {
                item(key = "empty") {
                    HomeEmptyState(
                        searching = query.isNotBlank() || !filters.isDefault,
                        modifier = Modifier.padding(top = RedesignDimens.emptyTop),
                    )
                }
            }
        }
    }
}
