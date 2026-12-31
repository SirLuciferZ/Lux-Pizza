package com.lux.app.feature.education

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.component.KeepScreenOnEffect
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.upNext
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.recipe.RecipeStatTile
import com.lux.app.feature.recipe.RedesignRecipeControls
import com.lux.app.feature.recipe.RedesignStatTiles
import com.lux.app.feature.redesign.RedesignEmptyState
import com.lux.app.feature.redesign.RedesignLightButton
import com.lux.app.feature.redesign.RedesignSectionHeading
import com.lux.app.feature.redesign.redesignHazeSource
import kotlinx.coroutines.launch
import com.lux.app.core.locale.localizeDigits

@Composable
fun LessonRoute(
    onBack: () -> Unit,
    onLessonClick: (String) -> Unit,
    onOpenDough: () -> Unit,
    onOpenArticles: () -> Unit,
    chrome: BottomChromeState,
    viewModel: LessonViewModel = hiltViewModel(),
) {
    val colors = RedesignTheme.colors
    val isSaved by viewModel.isSaved.collectAsStateWithLifecycle()
    val startSeconds by viewModel.startSeconds.collectAsStateWithLifecycle()
    val lesson = viewModel.lesson.collectAsStateWithLifecycle().value
    val lessons by viewModel.lessons.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val animationsEnabled = rememberAnimationsEnabled()
    val handle = remember { PlayerHandle() }
    val picker = LocalCategoryPicker.current
    KeepScreenOnEffect(enabled = LocalAppSettings.current.keepScreenOn)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(chrome.nestedScrollConnection),
    ) {
        if (lesson == null) {
            RedesignEmptyState(
                title = stringResource(R.string.redesign_learn_nothing_found),
                body = stringResource(R.string.redesign_learn_nothing_found_body),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
            )
            RedesignRecipeControls(
                isSaved = false,
                scrimAlpha = 1f,
                onBack = onBack,
                onSaveClick = {},
                onSaveLongClick = {},
                modifier = Modifier.align(Alignment.TopStart),
            )
            return@Box
        }
        val density = LocalDensity.current
        val heroHeight = if (lesson.isVideo) RedesignDimens.learnHeroHeight else RedesignDimens.learnArticleHeroHeight
        val scrimDistancePx = with(density) { 300.dp.toPx() }
        val scrimAlpha by remember(scroll, scrimDistancePx) {
            derivedStateOf { (scroll.value / scrimDistancePx).coerceIn(0f, 1f) }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .redesignHazeSource()
                .verticalScroll(scroll),
        ) {
            if (lesson.isVideo) {
                VideoHero(
                    lesson = lesson,
                    startSeconds = startSeconds,
                    handle = handle,
                    onProgress = viewModel::saveProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight),
                )
                VideoLessonContent(
                    lesson = lesson,
                    lessons = lessons,
                    onOpenDough = onOpenDough,
                    onLessonClick = onLessonClick,
                    onJump = { seconds ->
                        handle.jumpTo(seconds)
                        scope.launch {
                            if (animationsEnabled) scroll.animateScrollTo(0) else scroll.scrollTo(0)
                        }
                    },
                )
            } else {
                ArticleHero(
                    lesson = lesson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight),
                )
                ArticleContent(
                    lesson = lesson,
                    lessons = lessons,
                    onLessonClick = onLessonClick,
                    onOpenArticles = onOpenArticles,
                )
            }
            Spacer(modifier = Modifier.height(bottomClearance))
        }
        RedesignRecipeControls(
            isSaved = isSaved,
            scrimAlpha = scrimAlpha,
            onBack = onBack,
            onSaveClick = viewModel::toggleSaved,
            onSaveLongClick = {
                picker(PickerRequest(SavedItemRef.lesson(lesson.id), title = lesson.title))
            },
            modifier = Modifier.align(Alignment.TopStart),
        )
    }
}

private fun formatTime(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val minutes = safe / 60
    val secs = safe % 60
    return localizeDigits("$minutes:${secs.toString().padStart(2, '0')}")
}

/** Lesson hero: the YouTube player (or the topic gradient placeholder), play circle, progress bar. */
@Composable
private fun VideoHero(
    lesson: Lesson,
    startSeconds: Int?,
    handle: PlayerHandle,
    onProgress: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(bottomStart = RedesignDimens.headerCorner, bottomEnd = RedesignDimens.headerCorner)
    var position by remember(lesson.id) { mutableIntStateOf(0) }
    var duration by remember(lesson.id) { mutableIntStateOf(0) }
    val total = if (duration > 0) duration else lesson.length * 60
    val current = if (duration > 0) position else 0
    val hasVideo = lesson.youtubeId.isNotBlank()
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF171213)),
    ) {
        if (hasVideo) {
            val start = startSeconds
            if (start != null) {
                VideoPlayer(
                    videoId = lesson.youtubeId,
                    startSeconds = start,
                    handle = handle,
                    onProgress = onProgress,
                    onPosition = { pos, dur ->
                        position = pos
                        duration = dur
                    },
                    modifier = Modifier.matchParentSize(),
                )
            }
        } else {
            LearnTopicBackground(lesson, Modifier.matchParentSize())
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            1f to Color(0xFF171213).copy(alpha = 0.92f),
                        ),
                    ),
            )
            LearnPlayBadge(
                size = RedesignDimens.learnPlayHero,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(72.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color(0xFF171213).copy(alpha = 0.85f),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatTime(current),
                style = RedesignType.meta,
                color = Color.White,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.35f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (total > 0) (current.toFloat() / total).coerceIn(0f, 1f) else 0f)
                        .fillMaxHeight()
                        .background(Color.White),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = formatTime(total),
                style = RedesignType.meta,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun VideoLessonContent(
    lesson: Lesson,
    lessons: List<Lesson>,
    onOpenDough: () -> Unit,
    onLessonClick: (String) -> Unit,
    onJump: (Int) -> Unit,
) {
    val colors = RedesignTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = lesson.title,
            style = RedesignType.recipeHeroTitle,
            color = colors.title,
            modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
        )
        if (lesson.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            LinkedText(
                text = lesson.description,
                style = RedesignType.learnHeroDescription,
                color = colors.bodyText,
                modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        RedesignStatTiles(
            tiles = listOf(
                RecipeStatTile(
                    label = stringResource(R.string.redesign_learn_length),
                    value = stringResource(R.string.redesign_learn_min, lesson.length),
                ),
                RecipeStatTile(
                    label = stringResource(R.string.redesign_learn_level),
                    value = lessonLevelLabel(lesson.level),
                    light = true,
                ),
                RecipeStatTile(
                    label = stringResource(R.string.redesign_learn_source),
                    value = stringResource(R.string.redesign_learn_source_youtube),
                ),
            ),
            height = RedesignDimens.learnTileHeight,
            valueStyle = RedesignType.learnTileValue,
        )
        if (lesson.timestamps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingTop))
            RedesignSectionHeading(
                title = stringResource(R.string.redesign_learn_in_this_video),
                trailingText = stringResource(R.string.redesign_learn_tap_to_jump),
            )
            Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingBottom))
            Column(
                modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
                verticalArrangement = Arrangement.spacedBy(RedesignDimens.learnChapterGap),
            ) {
                lesson.timestamps.forEach { stamp ->
                    LearnChapterRow(
                        at = stamp.at,
                        label = stamp.label,
                        onClick = { stamp.seconds?.let(onJump) },
                    )
                }
            }
        }
        if (lesson.doughLesson) {
            Spacer(modifier = Modifier.height(16.dp))
            RedesignLightButton(
                text = stringResource(R.string.redesign_learn_open_dough),
                onClick = onOpenDough,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = RedesignDimens.pageHorizontal),
            )
        }
        val next = upNext(lesson, lessons)
        if (next.isNotEmpty()) {
            Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingTop))
            RedesignSectionHeading(title = stringResource(R.string.redesign_learn_up_next))
            Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingBottom))
            Column(
                modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
                verticalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
            ) {
                next.forEach { item ->
                    LearnNextRow(
                        lesson = item,
                        subtitle = learnDuration(item),
                        onClick = { onLessonClick(item.id) },
                    )
                }
            }
        }
    }
}

/** Article hero: topic gradient, dark fade, title 40/900 and meta 13/600 at the bottom left. */
@Composable
private fun ArticleHero(
    lesson: Lesson,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(bottomStart = RedesignDimens.headerCorner, bottomEnd = RedesignDimens.headerCorner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.card),
    ) {
        LearnTopicBackground(lesson, Modifier.matchParentSize())
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Transparent,
                        0.72f to Color(0xFF171213).copy(alpha = 0.55f),
                        1f to Color(0xFF171213).copy(alpha = 0.96f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
        ) {
            Text(
                text = lesson.title,
                style = RedesignType.recipeHeroTitle,
                color = Color.White,
                maxLines = 2,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = learnArticleMeta(lesson),
                style = RedesignType.subtitle,
                color = colors.onRedMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ArticleContent(
    lesson: Lesson,
    lessons: List<Lesson>,
    onLessonClick: (String) -> Unit,
    onOpenArticles: () -> Unit,
) {
    val colors = RedesignTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        lesson.article.forEachIndexed { index, block ->
            when {
                block.heading != null -> {
                    Spacer(modifier = Modifier.height(if (index == 0) 24.dp else 22.dp))
                    LinkedText(
                        text = block.heading,
                        style = RedesignType.sectionTitle,
                        color = colors.title,
                        modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                block.rows.isNotEmpty() -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    LearnArticleRowsCard(rows = block.rows)
                }
                block.tip != null -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    LearnTipCard(text = block.tip)
                }
                block.text != null -> {
                    Spacer(modifier = Modifier.height(if (index == 0) 24.dp else 16.dp))
                    LinkedText(
                        text = block.text,
                        style = RedesignType.learnBody,
                        color = colors.bodyText,
                        modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
                    )
                }
                block.bullets.isNotEmpty() -> {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        block.bullets.forEach { bullet ->
                            Row {
                                Text(
                                    text = "•",
                                    style = RedesignType.learnBody,
                                    color = colors.bodyText,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                LinkedText(
                                    text = bullet,
                                    style = RedesignType.learnBody,
                                    color = colors.bodyText,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                block.image != null -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    AsyncImage(
                        model = if (block.image.startsWith("http")) {
                            block.image
                        } else {
                            "file:///android_asset/${block.image}"
                        },
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .padding(horizontal = RedesignDimens.pageHorizontal)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp)),
                    )
                }
            }
        }
        val next = upNext(lesson, lessons)
        if (next.isNotEmpty()) {
            Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingTop))
            RedesignSectionHeading(
                title = stringResource(R.string.redesign_learn_read_next),
                onAllClick = onOpenArticles,
            )
            Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingBottom))
            Column(
                modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
                verticalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
            ) {
                next.forEach { item ->
                    LearnArticleRow(
                        lesson = item,
                        onClick = { onLessonClick(item.id) },
                    )
                }
            }
        }
    }
}
