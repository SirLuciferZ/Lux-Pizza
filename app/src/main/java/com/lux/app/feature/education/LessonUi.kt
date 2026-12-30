package com.lux.app.feature.education

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LuxAccent
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxPaper
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.core.designsystem.theme.LuxWhite
import com.lux.app.core.designsystem.theme.LocalLuxFontFamily
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest

internal val PageWidth = 600.dp
internal val Side = 20.dp

@Composable
internal fun luxStyle(size: Int, lineHeight: Float = 1.2f) = TextStyle(
    fontFamily = LocalLuxFontFamily.current,
    fontSize = size.sp,
    lineHeight = (size * lineHeight).sp,
    letterSpacing = 0.3.sp,
)

internal fun String.caps(): String = uppercase()

@Composable
internal fun SectionHeading(text: String, onClick: (() -> Unit)? = null) {
    Text(
        text = text.caps() + if (onClick != null) "  >" else "",
        style = luxStyle(28),
        color = LuxTheme.colors.mutedText,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = Side, end = Side, top = 24.dp, bottom = 10.dp),
    )
}

@Composable
internal fun PlayBadge(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(LuxAccent)
            .border(1.dp, LuxPaper, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.PlayArrow, null, tint = LuxWhite, modifier = Modifier.size(size * 0.55f))
    }
}

private fun topicColor(topic: String): Color = when (topic) {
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

/** Topic gradient, with the YouTube thumbnail over it when there is one. */
@Composable
internal fun LessonImage(lesson: Lesson, modifier: Modifier = Modifier, badge: Dp? = null) {
    Box(
        modifier = modifier.background(Brush.linearGradient(listOf(topicColor(lesson.topic), Color(0xFF1E1716)))),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = lesson.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (!lesson.isVideo) {
            Icon(Icons.AutoMirrored.Outlined.Article, null, tint = LuxWhite, modifier = Modifier.size(36.dp))
        } else if (badge != null) {
            PlayBadge(badge)
        }
    }
}

/** Card with a thumbnail on the left: Continue watching, Articles and Up next. */
@Composable
internal fun LessonRow(
    lesson: Lesson,
    subtitle: String,
    onClick: () -> Unit,
    progress: Float? = null,
) {
    val colors = LuxTheme.colors
    Row(
        modifier = Modifier
            .padding(horizontal = Side)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.cardSurface)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LessonImage(
            lesson = lesson,
            badge = 30.dp,
            modifier = Modifier
                .then(if (lesson.isVideo) Modifier.size(112.dp, 66.dp) else Modifier.size(80.dp))
                .clip(RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(lesson.title.caps(), style = luxStyle(21), color = colors.cardContent)
            Text(subtitle.caps(), style = luxStyle(16), color = colors.cardMuted)
            if (progress != null) {
                Box(
                    Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF6B6868)),
                ) {
                    Box(Modifier.fillMaxWidth(progress).height(5.dp).background(Color(0xFFB03448)))
                }
            }
        }
    }
}

/** Grid card for a lesson saved to Bookmarks. Long-press picks categories, like recipes. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SavedLessonCard(lesson: Lesson, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val picker = LocalCategoryPicker.current
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(LuxDimens.cardGridAspectRatio)
            .clip(RoundedCornerShape(9.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClickLabel = stringResource(R.string.cd_choose_categories),
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    picker(PickerRequest(SavedItemRef.lesson(lesson.id), title = lesson.title))
                },
            ),
    ) {
        LessonImage(lesson, Modifier.fillMaxSize())
        Text(
            text = lesson.title.caps(),
            style = luxStyle(18),
            color = LuxWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.7f))
                .padding(10.dp),
        )
    }
}
