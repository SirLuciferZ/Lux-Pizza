package com.lux.app.feature.education

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.LessonFilter
import com.lux.app.domain.search.LessonSearch
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.redesign.HeaderProgress
import com.lux.app.feature.redesign.RedesignEmptyState
import com.lux.app.feature.redesign.RedesignHeaderScaffold
import com.lux.app.feature.redesign.RedesignSubPageHeader
import com.lux.app.feature.redesign.SearchPopupContent
import com.lux.app.feature.redesign.SearchPopupRow
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.redesignHazeSource
import com.lux.app.feature.redesign.subPageHeaderMetrics

@Composable
fun AllVideosRoute(
    onBack: () -> Unit,
    onLessonClick: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    initialQuery: String = "",
    viewModel: EducationViewModel = hiltViewModel(),
) {
    val lessons by viewModel.lessons.collectAsStateWithLifecycle()
    AllVideosScreen(
        lessons = lessons,
        onBack = onBack,
        onLessonClick = onLessonClick,
        chrome = chrome,
        modifier = modifier,
        initialQuery = initialQuery,
    )
}

/** All videos: red header "All videos" on two lines, real count, search, chips, full-width cards. */
@Composable
fun AllVideosScreen(
    lessons: List<Lesson>,
    onBack: () -> Unit,
    onLessonClick: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    initialQuery: String = "",
) {
    val colors = RedesignTheme.colors
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var topic by rememberSaveable { mutableStateOf<String?>(null) }
    var level by rememberSaveable { mutableStateOf<String?>(null) }
    var filterOpen by remember { mutableStateOf(false) }
    val filter = LessonFilter(query = query, topic = topic, type = Lesson.VIDEO, level = level)
    val search = remember(lessons, filter) {
        LessonSearch.search(lessons.filter { it.isVideo }, filter)
    }
    val videos = search.lessons
    val searching = query.isNotBlank()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val density = LocalDensity.current
    val metrics = subPageHeaderMetrics(2)
    val topPadding = headerTopPadding()
    val headerHeightPx = with(density) { metrics.headerHeight.toPx() }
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
    val searchPlaceholder = stringResource(R.string.redesign_learn_all_videos_search)
    val filterActive = level != null
    val popup = SearchPopupContent(
        rows = if (searching) {
            videos.take(4).map { lesson -> SearchPopupRow.LessonRow(lesson) { onLessonClick(lesson.id) } }
        } else {
            emptyList()
        },
        total = if (searching) videos.size else 0,
        correction = if (searching) search.correction else null,
        onCorrection = { query = it },
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(chrome.nestedScrollConnection),
    ) {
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
            filterActive = filterActive,
            onFilterClick = { filterOpen = true },
            filterOpen = filterOpen,
            popup = popup,
            modifier = Modifier.background(colors.background),
            filterPopup = { anchor ->
                LearnFilterPopup(
                    visible = filterOpen,
                    filter = filter,
                    showType = false,
                    anchorBounds = anchor,
                    onApply = {
                        level = it.level
                        filterOpen = false
                    },
                    onDismiss = { filterOpen = false },
                )
            },
        ) { headerProgress: HeaderProgress, setFilterAnchor ->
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
                            title = stringResource(R.string.redesign_learn_all_videos_title),
                            subtitle = learnVideoCount(videos.size),
                            progress = headerProgress,
                            query = query,
                            onQueryChange = { query = it },
                            searchPlaceholder = searchPlaceholder,
                            filterActive = filterActive,
                            onFilterClick = { filterOpen = true },
                            onFilterBounds = setFilterAnchor,
                            onBack = onBack,
                            topPadding = topPadding,
                        )
                    }
                    item(key = "chips", span = { GridItemSpan(maxLineSpan) }) {
                        LearnChipsRow(
                            selectedTopic = topic,
                            onTopicSelected = { topic = it },
                            modifier = Modifier.padding(
                                top = RedesignDimens.chipsTop,
                                bottom = RedesignDimens.chipsBottom,
                            ),
                        )
                    }
                    if (videos.isEmpty()) {
                        item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                            RedesignEmptyState(
                                title = stringResource(R.string.redesign_learn_nothing_found),
                                body = stringResource(R.string.redesign_learn_nothing_found_body),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = videos,
                            key = { _, lesson -> lesson.id },
                        ) { index, lesson ->
                            LearnSearchCard(
                                lesson = lesson,
                                onClick = { onLessonClick(lesson.id) },
                                highlightQuery = query,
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
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .redesignHazeSource(),
                    contentPadding = PaddingValues(bottom = bottomClearance),
                ) {
                    item(key = "header") {
                        RedesignSubPageHeader(
                            title = stringResource(R.string.redesign_learn_all_videos_title),
                            subtitle = learnVideoCount(videos.size),
                            progress = headerProgress,
                            query = query,
                            onQueryChange = { query = it },
                            searchPlaceholder = searchPlaceholder,
                            filterActive = filterActive,
                            onFilterClick = { filterOpen = true },
                            onFilterBounds = setFilterAnchor,
                            onBack = onBack,
                            topPadding = topPadding,
                        )
                    }
                    item(key = "chips") {
                        LearnChipsRow(
                            selectedTopic = topic,
                            onTopicSelected = { topic = it },
                            modifier = Modifier.padding(
                                top = RedesignDimens.chipsTop,
                                bottom = RedesignDimens.chipsBottom,
                            ),
                        )
                    }
                    if (videos.isEmpty()) {
                        item(key = "empty") {
                            RedesignEmptyState(
                                title = stringResource(R.string.redesign_learn_nothing_found),
                                body = stringResource(R.string.redesign_learn_nothing_found_body),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = videos,
                            key = { _, lesson -> lesson.id },
                        ) { index, lesson ->
                            LearnWideVideoCard(
                                lesson = lesson,
                                onClick = { onLessonClick(lesson.id) },
                                modifier = Modifier.padding(
                                    start = RedesignDimens.pageHorizontal,
                                    end = RedesignDimens.pageHorizontal,
                                    top = if (index == 0) 0.dp else RedesignDimens.cardGap,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArticlesRoute(
    onBack: () -> Unit,
    onLessonClick: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    initialQuery: String = "",
    viewModel: EducationViewModel = hiltViewModel(),
) {
    val lessons by viewModel.lessons.collectAsStateWithLifecycle()
    ArticlesScreen(
        lessons = lessons,
        onBack = onBack,
        onLessonClick = onLessonClick,
        chrome = chrome,
        modifier = modifier,
        initialQuery = initialQuery,
    )
}

/** Articles: red header "Articles", "N guides to read", search, chips, featured card + rows. */
@Composable
fun ArticlesScreen(
    lessons: List<Lesson>,
    onBack: () -> Unit,
    onLessonClick: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    initialQuery: String = "",
) {
    val colors = RedesignTheme.colors
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var topic by rememberSaveable { mutableStateOf<String?>(null) }
    var level by rememberSaveable { mutableStateOf<String?>(null) }
    var filterOpen by remember { mutableStateOf(false) }
    val filter = LessonFilter(query = query, topic = topic, type = Lesson.ARTICLE, level = level)
    val search = remember(lessons, filter) {
        LessonSearch.search(lessons.filter { !it.isVideo }, filter)
    }
    val articles = search.lessons
    val searching = query.isNotBlank()
    val featured = articles.firstOrNull().takeUnless { searching }
    val others = if (searching) emptyList() else articles.drop(1)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val density = LocalDensity.current
    val metrics = subPageHeaderMetrics(1)
    val topPadding = headerTopPadding()
    val headerHeightPx = with(density) { metrics.headerHeight.toPx() }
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
    val searchPlaceholder = stringResource(R.string.redesign_learn_articles_search)
    val filterActive = level != null
    val popup = SearchPopupContent(
        rows = if (searching) {
            articles.take(4).map { lesson -> SearchPopupRow.LessonRow(lesson) { onLessonClick(lesson.id) } }
        } else {
            emptyList()
        },
        total = if (searching) articles.size else 0,
        correction = if (searching) search.correction else null,
        onCorrection = { query = it },
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(chrome.nestedScrollConnection),
    ) {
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
            filterActive = filterActive,
            onFilterClick = { filterOpen = true },
            filterOpen = filterOpen,
            popup = popup,
            modifier = Modifier.background(colors.background),
            filterPopup = { anchor ->
                LearnFilterPopup(
                    visible = filterOpen,
                    filter = filter,
                    showType = false,
                    anchorBounds = anchor,
                    onApply = {
                        level = it.level
                        filterOpen = false
                    },
                    onDismiss = { filterOpen = false },
                )
            },
        ) { headerProgress: HeaderProgress, setFilterAnchor ->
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
                            title = stringResource(R.string.redesign_learn_articles_title),
                            subtitle = learnGuideCount(articles.size),
                            progress = headerProgress,
                            query = query,
                            onQueryChange = { query = it },
                            searchPlaceholder = searchPlaceholder,
                            filterActive = filterActive,
                            onFilterClick = { filterOpen = true },
                            onFilterBounds = setFilterAnchor,
                            onBack = onBack,
                            topPadding = topPadding,
                        )
                    }
                    item(key = "chips", span = { GridItemSpan(maxLineSpan) }) {
                        LearnChipsRow(
                            selectedTopic = topic,
                            onTopicSelected = { topic = it },
                            modifier = Modifier.padding(
                                top = RedesignDimens.chipsTop,
                                bottom = RedesignDimens.chipsBottom,
                            ),
                        )
                    }
                    if (articles.isEmpty()) {
                        item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                            RedesignEmptyState(
                                title = stringResource(R.string.redesign_learn_nothing_found),
                                body = stringResource(R.string.redesign_learn_nothing_found_body),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = articles,
                            key = { _, lesson -> lesson.id },
                        ) { index, lesson ->
                            LearnSearchCard(
                                lesson = lesson,
                                onClick = { onLessonClick(lesson.id) },
                                highlightQuery = query,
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
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .redesignHazeSource(),
                    contentPadding = PaddingValues(bottom = bottomClearance),
                ) {
                    item(key = "header") {
                        RedesignSubPageHeader(
                            title = stringResource(R.string.redesign_learn_articles_title),
                            subtitle = learnGuideCount(articles.size),
                            progress = headerProgress,
                            query = query,
                            onQueryChange = { query = it },
                            searchPlaceholder = searchPlaceholder,
                            filterActive = filterActive,
                            onFilterClick = { filterOpen = true },
                            onFilterBounds = setFilterAnchor,
                            onBack = onBack,
                            topPadding = topPadding,
                        )
                    }
                    item(key = "chips") {
                        LearnChipsRow(
                            selectedTopic = topic,
                            onTopicSelected = { topic = it },
                            modifier = Modifier.padding(
                                top = RedesignDimens.chipsTop,
                                bottom = RedesignDimens.chipsBottom,
                            ),
                        )
                    }
                    if (featured == null) {
                        item(key = "empty") {
                            RedesignEmptyState(
                                title = stringResource(R.string.redesign_learn_nothing_found),
                                body = stringResource(R.string.redesign_learn_nothing_found_body),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
                            )
                        }
                    } else {
                        item(key = "featured") {
                            LearnArticleFeatureCard(
                                lesson = featured,
                                onClick = { onLessonClick(featured.id) },
                                modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
                            )
                        }
                        itemsIndexed(
                            items = others,
                            key = { _, lesson -> lesson.id },
                        ) { _, lesson ->
                            LearnArticleRow(
                                lesson = lesson,
                                onClick = { onLessonClick(lesson.id) },
                                modifier = Modifier.padding(
                                    start = RedesignDimens.pageHorizontal,
                                    end = RedesignDimens.pageHorizontal,
                                    top = RedesignDimens.cardGap,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
