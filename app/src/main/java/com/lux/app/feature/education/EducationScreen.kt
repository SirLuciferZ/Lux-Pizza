package com.lux.app.feature.education

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LuxAccent
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxNight
import com.lux.app.core.designsystem.theme.LuxPaper
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.core.designsystem.theme.LuxWhite
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.LessonFilter
import com.lux.app.domain.model.LessonLevels
import com.lux.app.domain.model.LessonTopics
import com.lux.app.domain.model.WatchProgress
import com.lux.app.domain.model.continueWatching
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.navigation.ScrollToTopEffect
import com.lux.app.feature.navigation.ScrollToTopRequests
import com.lux.app.feature.navigation.TopLevelTab
import com.lux.app.feature.settings.SettingsHeader

@Composable
fun EducationRoute(
    onBack: () -> Unit,
    onLessonClick: (String) -> Unit,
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
    chrome: BottomChromeState,
    scrollToTop: ScrollToTopRequests,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    var panelOpen by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    ScrollToTopEffect(scrollToTop, TopLevelTab.EDUCATION, animationsEnabled) { animated ->
        if (animated) listState.animateScrollToItem(0) else listState.scrollToItem(0)
    }

    val results = lessons.filter(filter::matches)
    val featured = lessons.firstOrNull { it.featured && it.isVideo }.takeUnless { filter.isActive }
    val continuing = continueWatching(lessons, progress).takeUnless { filter.isActive }
    val videos = results.filter { it.isVideo && it.id != featured?.id }
    val articles = results.filter { !it.isVideo }
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        LuxDimens.bottomBarHeight + LuxDimens.archRise + 30.dp

    Box(
        Modifier.fillMaxSize().background(colors.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = PageWidth).fillMaxSize()) {
            SettingsHeader(onBack = onBack, title = "Learn".caps())
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = bottom),
                modifier = Modifier.fillMaxSize().nestedScroll(chrome.nestedScrollConnection),
            ) {
                item(key = "search") {
                    SearchRow(
                        query = filter.query,
                        onQueryChange = { onFilterChange(filter.copy(query = it)) },
                        filterActive = panelOpen || filter.type != null || filter.level != null,
                        onFilterClick = { panelOpen = !panelOpen },
                    )
                    AnimatedVisibility(
                        visible = panelOpen,
                        enter = if (animationsEnabled) expandVertically(tween(200)) + fadeIn(tween(200)) else expandVertically(tween(0)),
                        exit = if (animationsEnabled) shrinkVertically(tween(160)) + fadeOut(tween(160)) else shrinkVertically(tween(0)),
                    ) {
                        FilterPanel(filter, animationsEnabled) {
                            onFilterChange(it)
                            panelOpen = false
                        }
                    }
                }
                item(key = "topics") {
                    Row(
                        modifier = Modifier
                            .padding(top = 14.dp)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = Side),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (listOf<String?>(null) + LessonTopics).forEach { topic ->
                            Chip(
                                text = topic ?: "All",
                                selected = filter.topic == topic,
                                unselected = colors.cardSurface,
                                animationsEnabled = animationsEnabled,
                            ) { onFilterChange(filter.copy(topic = topic)) }
                        }
                    }
                }
                featured?.let { lesson ->
                    item(key = "featured") { FeaturedCard(lesson) { onLessonClick(lesson.id) } }
                }
                continuing?.let { (lesson, watched) ->
                    item(key = "continue") {
                        SectionHeading("Continue watching")
                        LessonRow(
                            lesson = lesson,
                            subtitle = "${watched.minutesLeft} min left",
                            progress = watched.fraction,
                            onClick = { onLessonClick(lesson.id) },
                        )
                    }
                }
                if (videos.isNotEmpty()) {
                    item(key = "videos") {
                        SectionHeading("Videos") { onFilterChange(filter.copy(type = Lesson.VIDEO)) }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = Side),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(videos, key = { it.id }) { lesson ->
                                VideoCard(lesson) { onLessonClick(lesson.id) }
                            }
                        }
                    }
                }
                if (articles.isNotEmpty()) {
                    item(key = "articlesTitle") {
                        SectionHeading("Articles") { onFilterChange(filter.copy(type = Lesson.ARTICLE)) }
                    }
                    items(articles, key = { it.id }) { lesson ->
                        Box(Modifier.padding(bottom = 10.dp)) {
                            LessonRow(
                                lesson = lesson,
                                subtitle = "${lesson.topic} · ${lesson.level} · ${lesson.length} min read",
                                onClick = { onLessonClick(lesson.id) },
                            )
                        }
                    }
                }
                if (results.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = "Nothing found".caps(),
                            style = luxStyle(24),
                            color = colors.mutedText,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Side, vertical = 32.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchRow(
    query: String,
    onQueryChange: (String) -> Unit,
    filterActive: Boolean,
    onFilterClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    Row(
        modifier = Modifier
            .padding(start = Side, end = Side, top = 8.dp)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.cardSurface)
            .padding(start = 16.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = colors.cardContent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = luxStyle(21).copy(color = colors.cardContent),
            cursorBrush = SolidColor(colors.cardContent),
            modifier = Modifier.weight(1f),
            decorationBox = { field ->
                Box {
                    if (query.isEmpty()) Text("Search".caps(), style = luxStyle(21), color = colors.cardMuted)
                    field()
                }
            },
        )
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (filterActive) LuxAccent else Color.Transparent)
                .clickable(role = Role.Button, onClick = onFilterClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.FilterList, "Filter", tint = if (filterActive) LuxWhite else colors.cardContent)
        }
    }
}

@Composable
private fun FilterPanel(filter: LessonFilter, animationsEnabled: Boolean, onApply: (LessonFilter) -> Unit) {
    val colors = LuxTheme.colors
    // Choices count only after Apply.
    var type by rememberSaveable(filter.type) { mutableStateOf(filter.type) }
    var level by rememberSaveable(filter.level) { mutableStateOf(filter.level) }
    Column(
        modifier = Modifier
            .padding(start = Side, end = Side, top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.cardSurface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Type".caps(), style = luxStyle(19), color = colors.cardMuted)
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            listOf(null to "All", Lesson.VIDEO to "Videos", Lesson.ARTICLE to "Articles").forEach { (value, label) ->
                Chip(label, type == value, LuxNight, animationsEnabled) { type = value }
            }
        }
        Text("Level".caps(), style = luxStyle(19), color = colors.cardMuted)
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            (listOf<String?>(null) + LessonLevels).forEach { value ->
                Chip(value ?: "Any", level == value, LuxNight, animationsEnabled) { level = value }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(LuxAccent)
                .clickable(role = Role.Button) { onApply(filter.copy(type = type, level = level)) },
            contentAlignment = Alignment.Center,
        ) {
            Text("Apply".caps(), style = luxStyle(22), color = LuxWhite)
        }
    }
}

@Composable
private fun Chip(
    text: String,
    selected: Boolean,
    unselected: Color,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
) {
    val fill by animateColorAsState(
        targetValue = if (selected) LuxAccent else unselected,
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "chip",
    )
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(fill)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.caps(), style = luxStyle(19), color = LuxWhite)
    }
}

@Composable
private fun FeaturedCard(lesson: Lesson, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(start = Side, end = Side, top = 16.dp)
            .fillMaxWidth()
            .height(196.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        LessonImage(lesson, Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.9f)),
            ),
        )
        Box(Modifier.align(Alignment.Center)) { PlayBadge(58.dp) }
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(lesson.title.caps(), style = luxStyle(26), color = LuxWhite)
            Text("Video · ${lesson.length} min · ${lesson.level}".caps(), style = luxStyle(17), color = LuxPaper)
        }
    }
}

@Composable
private fun VideoCard(lesson: Lesson, onClick: () -> Unit) {
    val colors = LuxTheme.colors
    Column(Modifier.width(220.dp).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(124.dp).clip(RoundedCornerShape(16.dp))) {
            LessonImage(lesson, Modifier.fillMaxSize(), badge = 40.dp)
            Text(
                text = "${lesson.length} min".caps(),
                style = luxStyle(16),
                color = LuxWhite,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Text(
            text = lesson.title.caps(),
            style = luxStyle(20),
            color = colors.topBarContent,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text("${lesson.topic} · ${lesson.level}".caps(), style = luxStyle(16), color = colors.mutedText)
    }
}
