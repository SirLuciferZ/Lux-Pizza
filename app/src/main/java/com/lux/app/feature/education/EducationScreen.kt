package com.lux.app.feature.education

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.LessonFilter
import com.lux.app.domain.model.WatchProgress
import com.lux.app.domain.model.continueWatching
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.navigation.ScrollToTopEffect
import com.lux.app.feature.navigation.ScrollToTopRequests
import com.lux.app.feature.navigation.TopLevelTab
import com.lux.app.feature.redesign.HeaderProgress
import com.lux.app.feature.redesign.RedesignEmptyState
import com.lux.app.feature.redesign.RedesignHeaderScaffold
import com.lux.app.feature.redesign.RedesignSectionHeading
import com.lux.app.feature.redesign.RedesignSubPageHeader
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.redesignHazeSource
import com.lux.app.feature.redesign.subPageHeaderMetrics

@Composable
fun EducationRoute(
    onBack: () -> Unit,
    onLessonClick: (String) -> Unit,
    onOpenVideos: () -> Unit,
    onOpenArticles: () -> Unit,
    chrome: BottomChromeState,
    scrollToTop: ScrollToTopRequests,
    viewModel: EducationViewModel = hiltViewModel(),
) {
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    EducationScreen(
        lessons = viewModel.lessons,
        filter = filter,
        progress = progress,
        onFilterChange = viewModel::setFilter,
        onBack = onBack,
        onLessonClick = onLessonClick,
        onOpenVideos = onOpenVideos,
        onOpenArticles = onOpenArticles,
        chrome = chrome,
        scrollToTop = scrollToTop,
    )
}

@Composable
private fun EducationScreen(
    lessons: List<Lesson>,
    filter: LessonFilter,
    progress: Map<String, WatchProgress>,
    onFilterChange: (LessonFilter) -> Unit,
    onBack: () -> Unit,
    onLessonClick: (String) -> Unit,
    onOpenVideos: () -> Unit,
    onOpenArticles: () -> Unit,
    chrome: BottomChromeState,
    scrollToTop: ScrollToTopRequests,
) {
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val listState = rememberLazyListState()
    ScrollToTopEffect(scrollToTop, TopLevelTab.EDUCATION, animationsEnabled) { animated ->
        if (animated) listState.animateScrollToItem(0) else listState.scrollToItem(0)
    }

    val results = lessons.filter(filter::matches)
    val featured = lessons.firstOrNull { it.featured && it.isVideo }.takeUnless { filter.isActive }
    val continuing = continueWatching(lessons, progress).takeUnless { filter.isActive }
    val videos = results.filter { it.isVideo && it.id != featured?.id }
    val articles = results.filter { !it.isVideo }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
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
    var filterOpen by remember { mutableStateOf(false) }
    val searchPlaceholder = stringResource(R.string.redesign_learn_search)
    val filterActive = filter.type != null || filter.level != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        RedesignHeaderScaffold(
            metrics = metrics,
            scrollOffsetPx = scrollOffset,
            showBack = true,
            showPlus = false,
            onBack = onBack,
            onPlusClick = null,
            query = filter.query,
            onQueryChange = { onFilterChange(filter.copy(query = it)) },
            searchPlaceholder = searchPlaceholder,
            filterActive = filterActive,
            onFilterClick = { filterOpen = true },
            filterOpen = filterOpen,
            modifier = Modifier.background(colors.background),
            filterPopup = { anchor ->
                LearnFilterPopup(
                    visible = filterOpen,
                    filter = filter,
                    showType = true,
                    anchorBounds = anchor,
                    onApply = {
                        onFilterChange(it)
                        filterOpen = false
                    },
                    onDismiss = { filterOpen = false },
                )
            },
        ) { headerProgress: HeaderProgress, setFilterAnchor ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .redesignHazeSource()
                    .nestedScroll(chrome.nestedScrollConnection),
                contentPadding = PaddingValues(bottom = bottomClearance),
            ) {
                item(key = "header") {
                    RedesignSubPageHeader(
                        title = stringResource(R.string.redesign_learn_title),
                        subtitle = stringResource(R.string.redesign_learn_subtitle),
                        progress = headerProgress,
                        query = filter.query,
                        onQueryChange = { onFilterChange(filter.copy(query = it)) },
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
                        selectedTopic = filter.topic,
                        onTopicSelected = { onFilterChange(filter.copy(topic = it)) },
                        modifier = Modifier.padding(
                            top = RedesignDimens.chipsTop,
                            bottom = RedesignDimens.chipsBottom,
                        ),
                    )
                }
                featured?.let { lesson ->
                    item(key = "featured") {
                        LearnFeaturedCard(
                            lesson = lesson,
                            onClick = { onLessonClick(lesson.id) },
                            modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
                        )
                    }
                }
                continuing?.let { (lesson, watched) ->
                    item(key = "continue") {
                        Column(modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop)) {
                            RedesignSectionHeading(title = stringResource(R.string.redesign_learn_continue))
                            Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingBottom))
                            LearnContinueCard(
                                lesson = lesson,
                                watched = watched,
                                onClick = { onLessonClick(lesson.id) },
                                modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
                            )
                        }
                    }
                }
                if (videos.isNotEmpty()) {
                    item(key = "videos") {
                        Column(modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop)) {
                            RedesignSectionHeading(
                                title = stringResource(R.string.redesign_learn_videos),
                                onAllClick = onOpenVideos,
                            )
                            Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingBottom))
                            key(filter) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = RedesignDimens.pageHorizontal),
                                    horizontalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
                                ) {
                                    items(items = videos, key = { it.id }) { lesson ->
                                        LearnVideoCard(
                                            lesson = lesson,
                                            onClick = { onLessonClick(lesson.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (articles.isNotEmpty()) {
                    item(key = "articlesTitle") {
                        Column(modifier = Modifier.padding(top = RedesignDimens.sectionHeadingTop)) {
                            RedesignSectionHeading(
                                title = stringResource(R.string.redesign_learn_articles),
                                onAllClick = onOpenArticles,
                            )
                            Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingBottom))
                        }
                    }
                    itemsIndexed(
                        items = articles,
                        key = { _, lesson -> lesson.id },
                    ) { index, lesson ->
                        LearnArticleRow(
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
                if (results.isEmpty()) {
                    item(key = "empty") {
                        RedesignEmptyState(
                            title = stringResource(R.string.redesign_learn_nothing_found),
                            body = stringResource(R.string.redesign_learn_nothing_found_body),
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
