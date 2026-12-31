package com.lux.app.feature.education

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LocalHazeState
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.core.locale.localizeDigits
import com.lux.app.domain.model.ArticleRow
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.LessonFilter
import com.lux.app.domain.model.LessonLevels
import com.lux.app.domain.model.LessonTopics
import com.lux.app.domain.model.WatchProgress
import com.lux.app.feature.components.highlightMatch
import com.lux.app.feature.redesign.FilterChipRow
import com.lux.app.feature.redesign.FilterGroupLabel
import com.lux.app.feature.redesign.RedesignChip
import com.lux.app.feature.redesign.RedesignFilterButton
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import kotlin.math.roundToInt

/** Topic colour used by the Learn gradients (same colours as the old Learn cards). */
internal fun learnTopicColor(topic: String): Color = when (topic) {
    "Dough" -> Color(0xFF6A5A38)
    "Sauce" -> Color(0xFF8A3526)
    "Cheese" -> Color(0xFF8A763A)
    "Cleaning" -> Color(0xFF3F5A66)
    "Tools" -> Color(0xFF4E4670)
    "Cooking" -> Color(0xFF7A4A2A)
    "Drinks" -> Color(0xFF2F5A6A)
    "Ingredients" -> Color(0xFF4A6A3A)
    else -> Color(0xFF8A5A22)
}

internal fun learnTopicBrush(topic: String): Brush =
    Brush.linearGradient(listOf(learnTopicColor(topic), Color(0xFF1E1716)))

/** Topic gradient with the YouTube thumbnail over it when the video has one. */
@Composable
internal fun LearnTopicBackground(lesson: Lesson, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(learnTopicBrush(lesson.topic)),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = lesson.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Play circle: translucent dark fill, thin white border, white triangle. */
@Composable
fun LearnPlayBadge(
    size: Dp,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 1.5.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF171213).copy(alpha = 0.35f))
            .border(borderWidth, Color.White.copy(alpha = 0.9f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/** Dark pill with the video length, top right of a video card. */
@Composable
fun LearnDurationPill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF171213).copy(alpha = 0.85f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = RedesignType.pill,
            color = Color.White,
            maxLines = 1,
        )
    }
}

/** "Video · 8 min · Easy". */
@Composable
fun learnFeaturedMeta(lesson: Lesson): String =
    stringResource(R.string.redesign_learn_meta_video, lesson.length, lessonLevelLabel(lesson.level))

/** "Dough · Easy". */
@Composable
fun learnVideoMeta(lesson: Lesson): String =
    stringResource(R.string.redesign_learn_meta_topic_level, lessonTopicLabel(lesson.topic), lessonLevelLabel(lesson.level))

/** "Dough · Normal · 5 min read". */
@Composable
fun learnArticleMeta(lesson: Lesson): String =
    stringResource(R.string.redesign_learn_meta_article, lessonTopicLabel(lesson.topic), lessonLevelLabel(lesson.level), lesson.length)

/** "4 min". */
@Composable
fun learnDuration(lesson: Lesson): String =
    stringResource(R.string.redesign_learn_min, lesson.length)

@Composable
fun learnVideoCount(count: Int): String = if (count == 1) {
    stringResource(R.string.redesign_learn_video_count_one)
} else {
    stringResource(R.string.redesign_learn_video_count_many, count)
}

@Composable
fun learnGuideCount(count: Int): String = if (count == 1) {
    stringResource(R.string.redesign_learn_guide_count_one)
} else {
    stringResource(R.string.redesign_learn_guide_count_many, count)
}

/** Featured card: full width, 220 high, radius 24, "Featured" pill, play circle 56, title 32/900. */
@Composable
fun LearnFeaturedCard(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val openLabel = stringResource(R.string.redesign_learn_open_cd, lesson.title)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(RedesignDimens.learnFeaturedHeight)
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = openLabel },
    ) {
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
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF171213).copy(alpha = 0.85f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(R.string.redesign_learn_featured),
                style = RedesignType.pill,
                color = Color.White,
                maxLines = 1,
            )
        }
        LearnPlayBadge(
            size = RedesignDimens.learnPlayFeatured,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
        ) {
            Text(
                text = lesson.title,
                style = RedesignType.bigPickTitle,
                color = colors.titleOnPhoto,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = learnFeaturedMeta(lesson),
                style = RedesignType.meta,
                color = colors.metaOnPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 2-column search result card on Learn: photo or topic gradient, play badge or Article pill, title and meta. */
@Composable
fun LearnSearchCard(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlightQuery: String? = null,
) {
    val colors = RedesignTheme.colors
    val openLabel = stringResource(R.string.redesign_learn_open_cd, lesson.title)
    val title = remember(lesson.title, highlightQuery, colors.titleOnPhoto, colors.light) {
        val query = highlightQuery?.trim().orEmpty()
        if (query.isEmpty()) {
            AnnotatedString(lesson.title)
        } else {
            highlightMatch(lesson.title, query, highlight = colors.light, normal = colors.titleOnPhoto)
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(RedesignDimens.learnSearchCardHeight)
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = openLabel },
    ) {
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
        if (lesson.isVideo) {
            LearnDurationPill(
                text = learnDuration(lesson),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            )
            LearnPlayBadge(
                size = RedesignDimens.learnPlayVideo,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 30.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF171213).copy(alpha = 0.85f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.redesign_learn_article_label),
                    style = RedesignType.pill,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
        ) {
            Text(
                text = title,
                style = RedesignType.learnTitle,
                color = colors.titleOnPhoto,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (lesson.isVideo) learnVideoMeta(lesson) else learnArticleMeta(lesson),
                style = RedesignType.meta,
                color = colors.metaOnPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Sideways video card on Learn: 232×160, radius 24, duration pill, play circle 44, title 16/800. */
@Composable
fun LearnVideoCard(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val openLabel = stringResource(R.string.redesign_learn_open_cd, lesson.title)
    Box(
        modifier = modifier
            .width(RedesignDimens.learnVideoWidth)
            .height(RedesignDimens.learnVideoHeight)
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = openLabel },
    ) {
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
        LearnDurationPill(
            text = learnDuration(lesson),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
        )
        LearnPlayBadge(
            size = RedesignDimens.learnPlayVideo,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 34.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
        ) {
            Text(
                text = lesson.title,
                style = RedesignType.learnTitle,
                color = colors.titleOnPhoto,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = learnVideoMeta(lesson),
                style = RedesignType.meta,
                color = colors.metaOnPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Full-width video card on All videos: 196 high, radius 24, duration pill, play circle 56, title 24/900. */
@Composable
fun LearnWideVideoCard(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val openLabel = stringResource(R.string.redesign_learn_open_cd, lesson.title)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(RedesignDimens.learnWideVideoHeight)
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = openLabel },
    ) {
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
        LearnDurationPill(
            text = learnDuration(lesson),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
        )
        LearnPlayBadge(
            size = RedesignDimens.learnPlayWide,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 42.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
        ) {
            Text(
                text = lesson.title,
                style = RedesignType.learnWideTitle,
                color = colors.titleOnPhoto,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = learnVideoMeta(lesson),
                style = RedesignType.meta,
                color = colors.metaOnPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Square article thumbnail: 75×75, radius 18, topic gradient with a white document icon. */
@Composable
fun LearnArticleThumb(
    topic: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(learnTopicBrush(topic)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.Article,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(28.dp),
        )
    }
}

/** Article row: 95 high, radius 24, thumb 75×75, title 16/800, meta 12/600 gray. */
@Composable
fun LearnArticleRow(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val openLabel = stringResource(R.string.redesign_learn_open_cd, lesson.title)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(RedesignDimens.learnArticleRowHeight)
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = openLabel }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LearnArticleThumb(
            topic = lesson.topic,
            modifier = Modifier.size(RedesignDimens.learnArticleThumb),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = lesson.title,
                style = RedesignType.learnTitle,
                color = colors.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = learnArticleMeta(lesson),
                style = RedesignType.meta,
                color = colors.gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Featured article card: 243 high, radius 24, gradient top 140, light bottom with title 32/900. */
@Composable
fun LearnArticleFeatureCard(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val openLabel = stringResource(R.string.redesign_learn_open_cd, lesson.title)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(RedesignDimens.learnArticleFeatureHeight)
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.light)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = openLabel },
    ) {
        LearnTopicBackground(
            lesson = lesson,
            modifier = Modifier
                .fillMaxWidth()
                .height(RedesignDimens.learnArticleFeaturePhoto),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = lesson.title,
                style = RedesignType.bigPickTitle.copy(lineHeight = 28.sp),
                color = colors.onLight,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = learnArticleMeta(lesson),
                style = RedesignType.meta,
                color = colors.onLight.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Video thumbnail with a play circle: 96×68 (Continue watching) or 104×68 (Up next). */
@Composable
fun LearnVideoThumb(
    lesson: Lesson,
    modifier: Modifier = Modifier,
    playSize: Dp = RedesignDimens.learnPlayThumb,
) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(16.dp)),
    ) {
        LearnTopicBackground(lesson, Modifier.matchParentSize())
        LearnPlayBadge(
            size = playSize,
            borderWidth = 1.dp,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/** Continue watching card: 88 high, radius 24, thumb 96×68, title 16/800, "N min left", progress bar. */
@Composable
fun LearnContinueCard(
    lesson: Lesson,
    watched: WatchProgress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val openLabel = stringResource(R.string.redesign_learn_open_cd, lesson.title)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(RedesignDimens.learnContinueHeight)
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = openLabel }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LearnVideoThumb(
            lesson = lesson,
            modifier = Modifier.size(RedesignDimens.learnThumbWidth, RedesignDimens.learnThumbHeight),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = lesson.title,
                style = RedesignType.learnTitle,
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.redesign_learn_min_left, watched.minutesLeft),
                style = RedesignType.meta,
                color = colors.gray,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(RedesignDimens.learnProgressHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.dividerLine),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(watched.fraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(colors.ringProgress),
                )
            }
        }
    }
}

/** Up next row: 88 high, radius 24, thumb 104×68, title 16/800, "4 min" 12/600 gray. */
@Composable
fun LearnNextRow(
    lesson: Lesson,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val openLabel = stringResource(R.string.redesign_learn_open_cd, lesson.title)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(RedesignDimens.learnContinueHeight)
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = openLabel }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LearnVideoThumb(
            lesson = lesson,
            modifier = Modifier.size(RedesignDimens.learnNextThumbWidth, RedesignDimens.learnThumbHeight),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = lesson.title,
                style = RedesignType.learnTitle,
                color = colors.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = RedesignType.meta,
                color = colors.gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Topic chips: All + the six topics, 36 high, radius 18, sideways scroll. */
@Composable
fun LearnChipsRow(
    selectedTopic: String?,
    onTopicSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = RedesignDimens.pageHorizontal),
        horizontalArrangement = Arrangement.spacedBy(RedesignDimens.chipGap),
    ) {
        item(key = "all") {
            RedesignChip(
                label = stringResource(R.string.redesign_filter_all),
                selected = selectedTopic == null,
                onClick = { onTopicSelected(null) },
            )
        }
        items(items = LessonTopics, key = { it }) { topic ->
            RedesignChip(
                label = lessonTopicLabel(topic),
                selected = selectedTopic == topic,
                onClick = { onTopicSelected(topic) },
            )
        }
    }
}

/** One chapter row: card radius 20, red timestamp pill, chapter title 15/600. */
@Composable
fun LearnChapterRow(
    at: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val shownAt = localizeDigits(at)
    val jumpLabel = stringResource(R.string.redesign_learn_jump_cd, shownAt, label)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RedesignDimens.learnChapterHeight)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = jumpLabel }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(colors.red)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                text = shownAt,
                style = RedesignType.pill,
                color = colors.onRed,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = RedesignType.learnChapter,
            color = colors.title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Article rows card: radius 24, title 15/800 + sublabel 12/500 gray, 1dp dividers. */
@Composable
fun LearnArticleRowsCard(
    rows: List<ArticleRow>,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = RedesignDimens.pageHorizontal)
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.card)
            .padding(horizontal = 16.dp),
    ) {
        rows.forEachIndexed { index, row ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
            ) {
                LinkedText(
                    text = row.title,
                    style = RedesignType.learnRowTitle,
                    color = colors.title,
                )
                if (row.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    LinkedText(
                        text = row.text,
                        style = RedesignType.learnRowSub,
                        color = colors.gray,
                    )
                }
            }
            if (index < rows.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.dividerLine),
                )
            }
        }
    }
}

/** Red Tip card: radius 24, "Tip" 15/800 + text 15/600. */
@Composable
fun LearnTipCard(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = RedesignDimens.pageHorizontal)
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.red)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.redesign_learn_tip),
            style = RedesignType.learnRowTitle,
            color = colors.onRed,
        )
        Spacer(modifier = Modifier.height(4.dp))
        LinkedText(
            text = text,
            style = RedesignType.learnTipText,
            color = colors.onRed,
            linkColor = colors.onRed,
        )
    }
}

/**
 * Learn filter popup: anchored under the filter button, dark card radius 24, "Filter" +
 * "Reset", Type (All / Videos / Articles) when [showType], Level (Any / Easy / Normal / Hard)
 * and the red "Apply · N filters" button. Blurred backdrop; the filter button stays sharp.
 */
@Composable
fun LearnFilterPopup(
    visible: Boolean,
    filter: LessonFilter,
    showType: Boolean,
    anchorBounds: Rect?,
    onApply: (LessonFilter) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    val colors = RedesignTheme.colors
    val hazeState = LocalHazeState.current
    val blurEnabled = hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurStyle = remember { HazeBlurStyle { blurRadius(16.dp) } }
    var pending by remember(filter) { mutableStateOf(filter) }
    BackHandler(onBack = onDismiss)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val panelTop = anchorBounds?.let { bounds ->
            with(density) { bounds.bottom.toDp() } + 12.dp
        } ?: 120.dp
        val arrowCenterX = anchorBounds?.let { bounds ->
            with(density) { bounds.center.x.toDp() }
        } ?: (maxWidth - RedesignDimens.glassSide - RedesignDimens.filterSize / 2)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (blurEnabled) {
                        Modifier.hazeBlur(input = HazeInput.Backdrop(hazeState), style = blurStyle)
                    } else {
                        Modifier
                    },
                )
                .background(colors.backdropScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )

        if (anchorBounds != null) {
            RedesignFilterButton(
                active = true,
                onClick = onDismiss,
                modifier = Modifier.offset {
                    IntOffset(
                        anchorBounds.left.roundToInt(),
                        anchorBounds.top.roundToInt(),
                    )
                },
            )
        }

        val arrowColor = colors.popupPanel
        Canvas(
            modifier = Modifier
                .offset(
                    x = arrowCenterX - RedesignDimens.filterArrowWidth / 2,
                    y = panelTop - RedesignDimens.filterArrowHeight,
                )
                .size(RedesignDimens.filterArrowWidth, RedesignDimens.filterArrowHeight),
        ) {
            val path = Path().apply {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path = path, color = arrowColor)
        }

        Column(
            modifier = Modifier
                .padding(top = panelTop)
                .padding(horizontal = RedesignDimens.pageHorizontal)
                .fillMaxWidth()
                .clip(RoundedCornerShape(RedesignDimens.filterPanelRadius))
                .background(colors.popupPanel)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(
                    start = RedesignDimens.filterPanelPadding,
                    end = RedesignDimens.filterPanelPadding,
                    top = RedesignDimens.filterPanelTop,
                    bottom = RedesignDimens.filterPanelBottom,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.redesign_filter_title),
                    style = RedesignType.filterTitle,
                    color = colors.title,
                    modifier = Modifier.weight(1f),
                )
                val resetLabel = stringResource(R.string.redesign_filter_reset)
                Text(
                    text = resetLabel,
                    style = RedesignType.reset,
                    color = colors.popupReset,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = { pending = pending.copy(type = null, level = null) },
                        )
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (showType) {
                FilterGroupLabel(stringResource(R.string.redesign_filter_type))
                Spacer(modifier = Modifier.height(RedesignDimens.filterLabelGap))
                FilterChipRow(
                    options = listOf(
                        null to stringResource(R.string.redesign_filter_all),
                        Lesson.VIDEO to stringResource(R.string.redesign_learn_filter_videos),
                        Lesson.ARTICLE to stringResource(R.string.redesign_learn_filter_articles),
                    ),
                    selected = pending.type,
                    onSelect = { pending = pending.copy(type = it) },
                )
                Spacer(modifier = Modifier.height(RedesignDimens.filterGroupGap))
            }

            FilterGroupLabel(stringResource(R.string.redesign_filter_level))
            Spacer(modifier = Modifier.height(RedesignDimens.filterLabelGap))
            FilterChipRow(
                options = listOf(
                    null to stringResource(R.string.redesign_filter_any),
                    LessonLevels[0] to lessonLevelLabel(LessonLevels[0]),
                    LessonLevels[1] to lessonLevelLabel(LessonLevels[1]),
                    LessonLevels[2] to lessonLevelLabel(LessonLevels[2]),
                ),
                selected = pending.level,
                onSelect = { pending = pending.copy(level = it) },
            )

            Spacer(modifier = Modifier.height(RedesignDimens.filterApplyTop))
            val activeCount = (if (showType && pending.type != null) 1 else 0) +
                (if (pending.level != null) 1 else 0)
            val applyText = when (activeCount) {
                0 -> stringResource(R.string.redesign_filter_apply)
                1 -> stringResource(R.string.redesign_filter_apply_one)
                else -> stringResource(R.string.redesign_filter_apply_many, activeCount)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(RedesignDimens.filterApplyHeight)
                    .clip(RoundedCornerShape(RedesignDimens.filterApplyRadius))
                    .background(colors.applyButton)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = {
                            onApply(
                                pending.copy(
                                    type = if (showType) pending.type else filter.type,
                                ),
                            )
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = applyText,
                    style = RedesignType.applyButton,
                    color = colors.applyButtonText,
                )
            }
        }
    }
}
